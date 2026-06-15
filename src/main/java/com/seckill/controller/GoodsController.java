package com.seckill.controller;


import com.seckill.dto.Result;
import com.seckill.entity.Goods;
import com.seckill.entity.SeckillActivity;
import com.seckill.service.GoodsService;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.List;

@RestController
@RequestMapping("/goods")
public class GoodsController {
    @Resource
    private GoodsService goodsService;

    @GetMapping("/activity/{id}")
    public Result<SeckillActivity> getActivity(@PathVariable Long id) {
        SeckillActivity activity=goodsService.getActivity(id);
        return Result.ok(activity);
    }

    @GetMapping("/list")
    public Result<List<Goods>>listAll() {
        List<Goods> list=goodsService.listAll();
        return Result.ok(list);
    }
}
