# 🥬 生鲜商店管理系统

基于 **Java Swing + MySQL** 的桌面端生鲜商品管理应用。

## 技术栈

| 技术 | 说明 |
|------|------|
| Java 24 | 主语言 |
| Swing | GUI 图形界面 |
| MySQL 8.0 | 数据库 |
| JDBC (mysql-connector-j 9.2) | 数据库连接 |
| Maven | 构建工具 |

## 功能模块

- **用户管理** — 管理员可增删用户、修改角色（管理员/销售员/采购员）
- **商品管理** — 商品增删改查，关联分类与规格
- **库存管理** — 库存数量 + 上下限设置 + 低库存告警
- **销售录入** — 录入销售，触发器自动扣减库存
- **操作日志** — `product_log` 表由触发器自动记录增删改
- **权限控制** — 不同角色看到不同菜单和操作权限

## 数据库设计

```
freshfood/
├── user              — 用户表（用户名 + 密码 + 角色）
├── category          — 分类表
├── product           — 商品表（名称、进价、售价、保质期、分类）
├── inventory         — 库存表（数量、上限、下限）
├── sales             — 销售表（商品、数量、金额，触发器扣库存）
├── product_log       — 商品操作日志（触发器自动记录）
├── v_product_detail  — 视图：商品详情（隐去进价）
├── v_stock_status    — 视图：库存状态
├── v_restock_alert   — 视图：低库存告警
└── v_sales_detail    — 视图：销售记录
```

## 安全设计

- ✅ **SQL 注入防护** — 全项目使用 `PreparedStatement` + `?` 占位符
- ✅ **事务保证** — 多表操作的 INSERT/DELETE 使用事务（commit/rollback）
- ✅ **密码保护** — 数据库密码存放于 `config.properties`，已加入 `.gitignore` 不会上传
- ✅ **权限校验** — 不可修改/删除自己的角色和账户

## 快速启动

```bash
# 1. 克隆项目
git clone https://github.com/Cheunng/FreshfoodStore_project.git

# 2. 配置数据库
cp src/main/resources/config.example.properties src/main/resources/config.properties
# 编辑 config.properties 填入你的 MySQL 连接信息

# 3. 导入数据库（MySQL 中执行 freshfood_backup.sql）

# 4. 编译运行
mvn compile exec:java -Dexec.mainClass="org.example.Main"
```

## 项目结构

```
src/main/java/org/example/
├── Main.java           # 入口，启动 Swing GUI
├── Database.java       # 从配置文件读取数据库连接
├── Auth.java           # 登录认证
├── LoginFrame.java     # 登录窗口
├── MainFrame.java      # 主窗口（菜单栏 + 表格）
├── Menu.java           # 控制台版菜单
├── ProductService.java # 商品/库存/销售 核心业务
├── UserService.java    # 用户管理
└── Input.java          # 控制台输入工具
```

## 作者

**Cheunng** · [GitHub](https://github.com/Cheunng)
