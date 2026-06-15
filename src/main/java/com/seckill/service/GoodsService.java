package com.seckill.service;

import com.seckill.entity.Goods;
import com.seckill.entity.SeckillActivity;
import com.seckill.mapper.GoodsMapper;
import com.seckill.mapper.SeckillActivityMapper;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Service

public class GoodsService {
    @Resource
    private GoodsMapper goodsMapper;
    @Resource
    private SeckillActivityMapper activityMapper;
    @Resource
    private RedisTemplate<String, Object> redisTemplate;
    public List<Goods> listAll() {
        return goodsMapper.selectAll();
    }

    public Goods getById(Long id) {
        return goodsMapper.selectById(id);
    }
    public SeckillActivity getActivity(Long activityId) {
        String key = "seckill:activity:" + activityId;

        // ① 从 Redis 取
        SeckillActivity activity = (SeckillActivity)
                redisTemplate.opsForValue().get(key);

        if (activity == null) {
            // ② 缓存没命中 → 查 MySQL
            activity = activityMapper.selectByIdWithGoods(activityId);
            if (activity != null) {
                // ③ 查到就写回 Redis，10 分钟过期
                redisTemplate.opsForValue().set(key, activity, 10, TimeUnit.MINUTES);
            }
        }
        return activity;
    }

}
