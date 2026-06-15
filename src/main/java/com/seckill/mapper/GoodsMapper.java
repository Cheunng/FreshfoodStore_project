package com.seckill.mapper;

import com.seckill.entity.Goods;
import org.apache.ibatis.annotations.Param;
import java.util.List;

public interface GoodsMapper {
    // 1. 根据ID查单个商品
    Goods selectById(@Param("id") Long id);

    // 2. 查全部商品列表
    List<Goods> selectAll();

    // 3. 扣库存（WHERE goods_stock > 0，返回值是影响行数）
    int updateStock(@Param("id") Long id);
}