package com.seckill.service;

import com.seckill.config.RabbitMQConfig;
import com.seckill.dto.SeckillMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;

@Component
@Slf4j
public class SeckillConsumer {
    @Resource
    private SeckillService seckillService;

    @RabbitListener(queues= RabbitMQConfig.SECKILL_QUEUE)
    public void onMessage(SeckillMessage message) {
        log.info("收到消息：userId={}, activityId={}", message.getUserId(),
                message.getActivityId());

        seckillService.doSeckillInDB(
                message.getUserId(),      // 从消息里取用户ID
                message.getActivityId(),  // 从消息里取活动ID
                message.getGoodsId(),// 从消息里取商品ID
                message.getOrderId()
        );
    }
}