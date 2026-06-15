package com.seckill.config;

import com.seckill.entity.SeckillActivity;
import com.seckill.mapper.SeckillActivityMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.List;

@Slf4j
@Component
public class StockWarmUpRunner implements CommandLineRunner {

    @Resource
    private SeckillActivityMapper activityMapper;
    @Resource
    private RedisTemplate<String, Object> redisTemplate;

    private static final String STOCK_KEY_PREFIX = "seckill:stock:";

    @Override
    public void run(String... args) {
        log.info("========== 开始预热秒杀库存到 Redis ==========");
        List<SeckillActivity> activities = activityMapper.selectAllWithGoods();

        for (SeckillActivity activity : activities) {
            String key = STOCK_KEY_PREFIX + activity.getId();
            // 只在 Redis 中没有时才写入
            if (Boolean.FALSE.equals(redisTemplate.hasKey(key))) {
                redisTemplate.opsForValue().set(key, activity.getStockCount());
                log.info("预热库存: activityId={}, stock={}", activity.getId(),
                        activity.getStockCount());
            }
        }
        log.info("========== 预热完成 ==========");
    }
}