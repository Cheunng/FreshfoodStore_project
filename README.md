# ⚡ 简易秒杀系统

基于 **SpringBoot + MyBatis + Redis + RabbitMQ** 的高并发秒杀教学项目。

## 技术栈

| 技术 | 版本 | 说明 |
|------|------|------|
| SpringBoot | 2.7.18 | 主框架 |
| MyBatis | 2.3.1 | ORM |
| MySQL | 8.0 | 持久化存储 |
| Redis | — | 库存预筛 + 用户去重 |
| RabbitMQ | — | 异步下单削峰 |
| JWT | 0.9.1 | 登录态管理 |
| Lombok | 1.18 | 简化代码 |
| Maven | — | 构建工具 |

## 秒杀核心流程

```
用户请求
  │
  ├─ ① 校验活动是否存在
  ├─ ② 校验活动时间（start_time ~ end_time）
  ├─ ③ 一人一单校验（Redis Set）
  ├─ ④ Redis 预扣库存（DECR 原子操作）
  ├─ ⑤ 标记用户已购买
  └─ ⑥ 发送 MQ 消息 → 返回"排队中"
         │
         ▼
  RabbitMQ Consumer
         │
         ├─ ⑦ MySQL 乐观锁扣库存（WHERE stock_count > 0）
         ├─ ⑧ 雪花ID生成订单号
         └─ ⑨ 插入订单（失败则恢复 Redis）
```

## 核心亮点

- 🚀 **Redis 预筛** — 库存和用户去重都在内存完成，不查 MySQL
- 📦 **MQ 削峰** — 下单请求异步入队，DB 不会被瞬间打爆
- 🔒 **乐观锁** — `UPDATE ... WHERE stock_count > 0` 防止超卖
- 👤 **一人一单** — `uk_user_activity` 联合唯一索引 + Redis 双重保障
- ❄️ **雪花ID** — 分布式唯一订单号生成
- 🔑 **JWT 认证** — 无状态登录，拦截器校验

## 数据库设计

```
seckill/
├── user               — 用户表（手机号 + 密码 + 盐值）
├── goods              — 普通商品表
├── seckill_activity   — 秒杀活动表（商品ID + 秒杀价 + 库存 + 时间段）
└── seckill_order      — 秒杀订单表（用户活动联合唯一索引）
```

## 快速启动

```bash
# 1. 克隆
git clone https://github.com/Cheunng/seckill.git

# 2. 配置 application.yml 中的 MySQL / Redis / RabbitMQ 连接

# 3. 执行建表 SQL
mysql -u root -p < src/main/resources/sql/schema.sql

# 4. 启动 Redis 和 RabbitMQ

# 5. 运行
mvn spring-boot:run
# 服务运行在 http://localhost:8080
```

## 项目结构

```
src/main/java/com/seckill/
├── config/             # RabbitMQ / Redis / 库存预热配置
├── controller/         # 用户 / 商品 / 秒杀接口
├── dto/                # 登录DTO、统一响应、MQ消息体
├── entity/             # User、Goods、SeckillActivity、SeckillOrder
├── exception/          # 业务异常 + 全局异常处理
├── interceptor/        # JWT 登录拦截器
├── mapper/             # MyBatis 映射接口
├── service/            # 秒杀核心 + MQ消费者 + 用户/商品服务
├── util/               # JWT工具 + MD5 + 雪花ID生成器
└── SeckillApplication.java  # 启动类
```

## 接口 API

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | `/user/register` | 用户注册 |
| POST | `/user/login` | 用户登录（返回 JWT） |
| GET | `/goods/list` | 商品列表 |
| GET | `/goods/activity/{activityId}` | 活动详情 |
| POST | `/seckill/{activityId}` | 🔥 秒杀入口（需登录） |
| GET | `/seckill/result/{activityId}` | 查询秒杀结果 |

## 作者

**Cheunng** · [GitHub](https://github.com/Cheunng)
