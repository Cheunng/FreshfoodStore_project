package com.seckill.controller;

import com.seckill.context.UserContext;
import com.seckill.dto.Result;
import com.seckill.entity.SeckillOrder;
import com.seckill.service.SeckillService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

@RestController
@RequestMapping("/seckill")
public class SeckillController {
    @Resource
    private SeckillService seckillService;

    @PostMapping("/do")
    public Result<Long> doSeckill(Long activityId) {
        Long userId = UserContext.getUserId();
        long orderId=seckillService.seckill(activityId, userId);
        return Result.ok(orderId);
    }
    @GetMapping("/result")
    public Result<SeckillOrder> getOrder(Long activityId) {
        Long userId = UserContext.getUserId();
        SeckillOrder order = seckillService.getSeckillOrder(userId, activityId);
        return Result.ok(order);
    }
}
