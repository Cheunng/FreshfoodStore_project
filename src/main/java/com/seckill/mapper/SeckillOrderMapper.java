package com.seckill.mapper;

import com.seckill.entity.SeckillOrder;
import org.apache.ibatis.annotations.Param;
import java.util.List;

public interface SeckillOrderMapper {
    int insert(SeckillOrder order);
    SeckillOrder selectByUserAndActivity(@Param("userId") Long userId,
                                         @Param("activityId") Long activityId);
    List<SeckillOrder> selectByUserId(@Param("userId") Long userId);
    int updateStatus(@Param("orderId") Long orderId, @Param("status") Integer
            status);
}