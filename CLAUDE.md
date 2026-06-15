# 简易秒杀系统 - 项目说明

## 项目信息
- **路径：** `C:\Users\zhang\Desktop\seckill`
- **技术栈：** SpringBoot 2.7.18 + MyBatis + Redis + RabbitMQ + MySQL + Lombok
- **Java 版本：** 1.8
- **描述：** 简易秒杀系统教学项目，渐进式构建

## 项目结构
```
seckill/
├── pom.xml
├── CLAUDE.md
└── src/main/
    ├── java/com/seckill/
    │   ├── config/
    │   │   ├── RabbitMQConfig.java    # MQ队列/交换机/绑定配置
    │   │   ├── RedisConfig.java       # Redis序列化配置
    │   │   └── StockWarmUpRunner.java # 启动时库存预热到Redis
    │   ├── dto/
    │   │   ├── LoginDTO.java          # 登录请求体
    │   │   ├── Result.java            # 统一响应 {code, msg, data}
    │   │   └── SeckillMessage.java    # MQ消息体
    │   ├── entity/
    │   │   ├── User.java
    │   │   ├── Goods.java
    │   │   ├── SeckillActivity.java
    │   │   └── SeckillOrder.java
    │   ├── exception/
    │   │   ├── BizException.java
    │   │   └── GlobalExceptionHandler.java
    │   ├── mapper/
    │   │   ├── UserMapper.java
    │   │   ├── GoodsMapper.java
    │   │   ├── SeckillActivityMapper.java
    │   │   └── SeckillOrderMapper.java
    │   ├── service/
    │   │   ├── UserService.java       # 注册完成，登录未写
    │   │   ├── GoodsService.java      # 商品+活动缓存
    │   │   ├── SeckillService.java    # 秒杀核心逻辑
    │   │   └── SeckillConsumer.java   # MQ消费者
    │   └── util/
    │       ├── MD5Util.java
    │       └── SnowflakeIdGenerator.java
    └── resources/
        ├── application.yml
        ├── mapper/                    # MyBatis XML
        └── sql/schema.sql             # 建表语句
```

## 核心秒杀流程
```
用户请求 → Controller → SeckillService.seckill()
  1. 校验活动是否存在
  2. 校验活动时间（start_time ~ end_time）
  3. 一人一单校验（Redis Set）
  4. Redis 预扣库存（decrement）
  5. 标记用户已购买（Redis Set add）
  6. 发送MQ消息 → 返回"排队中"
  7. MQ消费者 → doSeckillInDB()
     a. MySQL乐观锁扣库存
     b. 雪花ID生成订单号
     c. 插入订单
     d. 失败则恢复Redis库存
```

## 待完成事项
1. **【优先级高】创建启动类** `SeckillApplication.java`（@SpringBootApplication）
2. **【优先级高】写 Controller 层**：
   - `UserController` — 注册 + 登录接口
   - `GoodsController` — 商品列表 + 活动详情
   - `SeckillController` — 秒杀入口 + 订单查询
3. **【优先级高】UserService 补充 login 方法**（手机号+密码校验）
4. **登录态管理** — Cookie/Session 或 JWT
5. **SeckillService.seckill() 返回值** — 目前固定返回0L
6. **测试**

## 环境依赖
- MySQL 8.x（数据库 seckill，用户名root/密码root）
- Redis（localhost:6379）
- RabbitMQ（localhost:5672，guest/guest）
- 运行端口：8080
