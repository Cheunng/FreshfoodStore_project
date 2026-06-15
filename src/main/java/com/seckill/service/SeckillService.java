package com.seckill.service;

import com.seckill.dto.SeckillMessage;
import com.seckill.entity.SeckillActivity;
import com.seckill.entity.SeckillOrder;
import com.seckill.exception.BizException;
import com.seckill.mapper.SeckillActivityMapper;
import com.seckill.mapper.SeckillOrderMapper;
import com.seckill.util.SnowflakeIdGenerator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.time.LocalDateTime;

import static com.seckill.config.RabbitMQConfig.SECKILL_EXCHANGE;
import static com.seckill.config.RabbitMQConfig.SECKILL_ROUTING;

@Slf4j
@Service
public class SeckillService {

    @Resource private SeckillActivityMapper activityMapper;
    @Resource private SeckillOrderMapper orderMapper;
    @Resource private SnowflakeIdGenerator idGenerator;
    @Resource private RedisTemplate<String, Object> redisTemplate;
   @Resource private RabbitTemplate rabbitTemplate;

    private static final String STOCK_KEY_PREFIX  = "seckill:stock:";
    private static final String USER_SET_PREFIX   = "seckill:user:";

    /**
     * 秒杀入口：Redis预筛 → MQ异步下单
     */
    public long seckill(Long activityId, Long userId) {
        // ① 活动是否存在
        SeckillActivity activity = activityMapper.selectById(activityId);
        if (activity == null) {
            throw new BizException("活动不存在");
        }

        // ② 时间校验
        LocalDateTime now = LocalDateTime.now();
        if (now.isBefore(activity.getStartTime())) {
            throw new BizException("秒杀尚未开始");
        }
        if (now.isAfter(activity.getEndTime())) {
            throw new BizException("秒杀已结束");
        }

        // ③ 一人一单
        String userSetKey = USER_SET_PREFIX + activityId;
        Boolean alreadyBought = redisTemplate.opsForSet().isMember(userSetKey,
                userId);
        if (Boolean.TRUE.equals(alreadyBought)) {
            throw new BizException("您已参与过该活动，请勿重复下单");
        }

        // ④ Redis 预扣库存
        String stockKey = STOCK_KEY_PREFIX + activityId;
        Long remaining = redisTemplate.opsForValue().decrement(stockKey);
        if (remaining == null || remaining < 0) {
            redisTemplate.opsForValue().increment(stockKey);  // 恢复
            throw new BizException("秒杀商品已售罄");
        }

        // ⑤ 标记用户已购买
        redisTemplate.opsForSet().add(userSetKey, userId);

        // ⑥ 发 MQ 消息
        long orderId = idGenerator.nextId();
        SeckillMessage message = new SeckillMessage(userId, activityId,
                activity.getGoodsId(),orderId);
        log.info("准备发送MQ消息: {}", message);
        rabbitTemplate.convertAndSend(SECKILL_EXCHANGE, SECKILL_ROUTING, message);
        log.info("MQ消息已发送");

        // ⑦ 返回排队中
        return orderId;
    }

    /**
     * MySQL 下单（MQ 消费者调用）
     */
    @Transactional(rollbackFor = Exception.class)
    public void doSeckillInDB(Long userId, Long activityId, Long goodsId,Long orderId) {
        // A. MySQL 乐观锁扣库存
        int rows = activityMapper.reduceStock(activityId);
        if (rows <= 0) {
            restoreRedis(activityId, userId);   // 扣失败，恢复 Redis
            return;
        }

        // C. 插入订单
        SeckillOrder order = new SeckillOrder();
        order.setUserId(userId);
        order.setGoodsId(goodsId);
        order.setActivityId(activityId);
        order.setOrderId(orderId);
        order.setStatus(0);

        try {
            orderMapper.insert(order);
        } catch (Exception e) {
            restoreRedis(activityId, userId);   // 插入失败，恢复 Redis
        }
    }

    public boolean hasBought(Long activityId, Long userId) {
        String key = USER_SET_PREFIX + activityId;
        return Boolean.TRUE.equals(redisTemplate.opsForSet().isMember(key, userId));
    }

    /**
     * 恢复 Redis 库存和用户标记
     */
    private void restoreRedis(Long activityId, Long userId) {
        String stockKey = STOCK_KEY_PREFIX + activityId;
        String userSetKey = USER_SET_PREFIX + activityId;
        redisTemplate.opsForValue().increment(stockKey);
        redisTemplate.opsForSet().remove(userSetKey, userId);
    }

    public SeckillOrder getSeckillOrder(Long userId, Long activityId) {
        return orderMapper.selectByUserAndActivity(userId, activityId);
    }
}