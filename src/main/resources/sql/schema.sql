
-- 1.用户表 user
CREATE TABLE `user` (
                        id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
                        nickname VARCHAR(50) NOT NULL COMMENT '昵称',
                        phone VARCHAR(20) NOT NULL COMMENT '手机号',
                        password VARCHAR(64) NOT NULL COMMENT '密码',
                        salt VARCHAR(32) NOT NULL COMMENT '加密盐值',
                        create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
                        PRIMARY KEY (id),
                        UNIQUE INDEX uk_phone(phone) -- 手机号唯一索引
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

-- 2.商品表 goods
CREATE TABLE `goods` (
                         id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
                         goods_name VARCHAR(100) NOT NULL COMMENT '商品名称',
                         goods_title VARCHAR(200) NOT NULL COMMENT '商品标题',
                         goods_img VARCHAR(255) COMMENT '商品图片地址',
                         goods_detail TEXT COMMENT '商品详情',
                         goods_price DECIMAL(10,2) NOT NULL COMMENT '商品原价',
                         goods_stock INT NOT NULL DEFAULT 0 COMMENT '商品总库存',
                         PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='普通商品表';

-- 3.秒杀活动表 seckill_activity
CREATE TABLE `seckill_activity` (
                                    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
                                    goods_id BIGINT NOT NULL COMMENT '关联商品id',
                                    seckill_price DECIMAL(10,2) NOT NULL COMMENT '秒杀价',
                                    stock_count INT NOT NULL DEFAULT 0 COMMENT '秒杀专属库存',
                                    start_time DATETIME NOT NULL COMMENT '秒杀开始时间',
                                    end_time DATETIME NOT NULL COMMENT '秒杀结束时间',
                                    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='秒杀活动表';

-- 4.秒杀订单 seckill_order
CREATE TABLE `seckill_order` (
                                 id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
                                 user_id BIGINT NOT NULL COMMENT '用户id',
                                 goods_id BIGINT NOT NULL COMMENT '商品id',
                                 activity_id BIGINT NOT NULL COMMENT '秒杀活动id',
                                 order_id VARCHAR(32) NOT NULL COMMENT '订单编号',
                                 status TINYINT NOT NULL DEFAULT 0 COMMENT '订单状态',
                                 PRIMARY KEY (id),
                                 UNIQUE INDEX uk_user_activity(user_id, activity_id), -- 用户+活动联合唯一（一人一单）
                                 UNIQUE INDEX uk_order_id(order_id) -- 订单号唯一
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='秒杀订单表';