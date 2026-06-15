package com.seckill.mapper;

import com.seckill.entity.SeckillActivity;
import org.apache.ibatis.annotations.Param;
import java.util.List;

public interface SeckillActivityMapper {
    // 1. 只查活动表自己（用于后台校验时间等）
    SeckillActivity selectById(@Param("id") Long id);

    // 2. 连表查所有活动 + 商品信息
    List<SeckillActivity> selectAllWithGoods();

    // 3. 连表查单个活动详情
    SeckillActivity selectByIdWithGoods(@Param("id") Long id);

    // 4. 核心：乐观锁扣秒杀库存
    int reduceStock(@Param("activityId") Long activityId);
}