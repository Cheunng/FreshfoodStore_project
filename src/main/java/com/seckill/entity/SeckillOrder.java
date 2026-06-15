package com.seckill.entity;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class SeckillOrder {
    private Long id;
    private Long userId;
    private Long goodsId;
    private Long activityId;
    private String goodsName;
    private Long orderId;
    private Integer status;
    private BigDecimal seckillPrice;
    private LocalDateTime createTime;
}
