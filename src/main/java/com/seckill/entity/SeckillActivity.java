package com.seckill.entity;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class SeckillActivity {
        private Long id;
        private Long goodsId;
        private BigDecimal seckillPrice;
        private Integer stockCount;
        private LocalDateTime startTime;
        private LocalDateTime endTime;
        private String goodsName;
        private String goodsImg;
        private BigDecimal goodsPrice;
        private LocalDateTime createTime;
}
