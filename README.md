# GOOD CAMPUS LIFE · 校园生活购物商城

**肖叶青 · 202430391755**

课程：网络应用架构设计与开发

实验题目：设计并实现一个在线购物网站

[商城首页](https://8.217.230.73/) · [登录与注册](https://8.217.230.73/account) · [销售管理后台](https://8.217.230.73/seller) · [部署说明](deploy/README.md)

## 一、项目简介

商城面向大学生日常购物场景，支持顾客下单、销售人员发货和顾客确认收货。支付采用模拟流程，发货和到货通知发送到站内收件箱。

| 角色 | 主要功能 |
| --- | --- |
| 顾客 | 注册、登录与注销，分类浏览、搜索、收藏，购物车、下单与模拟支付，查看订单和邮件、确认收货 |
| 销售人员 | 查看数据概览，管理商品、库存和分类，处理订单，查询销售趋势并导出 CSV 报表 |

顾客可自行注册。销售人员使用实验报告中的测试账号登录后，会自动进入管理后台。验收用的顾客及销售人员账号和密码均见实验报告。

## 二、技术与部署

前端使用 Vue 3、Vue Router 和 Vite，后端使用 Java 21、Spring Boot 和 Spring JDBC，数据存储在 MySQL 8.4 中。

网站部署在阿里云香港 ECS 上，使用 Docker Compose 管理前端、后端和数据库。Nginx 提供 HTTPS 访问，并将 `/api` 请求转发给后端。

## 三、源代码说明

### 前端

目录为 [shopfronted/src/](shopfronted/src/)。

| 文件 | 用途 |
| --- | --- |
| `main.js`、`App.vue`、`router.js` | 启动应用、组织页面布局和配置路由 |
| `account.js`、`views/AccountView.vue` | 管理登录状态、角色跳转、个人中心、订单和站内邮件 |
| `views/CatalogView.vue`、`views/ProductView.vue` | 展示商品目录、搜索结果和商品详情 |
| `cart.js`、`cartFeedback.js`、`views/CartView.vue` | 保存购物车、显示加购反馈和计算总价 |
| `views/PaymentView.vue` | 处理模拟支付 |
| `views/SellerView.vue`、`views/Seller/` | 验证后台访问权限，展示数据概览、商品、分类、订单和销售报表 |

### 后端

目录为 [shopbackend/src/main/java/com/example/shopbackend/](shopbackend/src/main/java/com/example/shopbackend/)。

| 文件 | 用途 |
| --- | --- |
| `ShopbackendApplication.java` | 启动 Spring Boot 服务 |
| `AccountController.java` | 处理注册、登录、注销和权限校验 |
| `ProductController.java` | 提供商品列表查询接口 |
| `OrderController.java` | 处理下单、支付、取消订单和确认收货 |
| `MailController.java` | 查询站内邮件和更新已读状态 |
| `SellerController.java` | 管理商品、分类和订单，汇总销售数据 |

### 数据库与部署

| 路径 | 用途 |
| --- | --- |
| [shopbackend/src/main/resources/](shopbackend/src/main/resources/) | 应用配置、数据表结构和演示数据 |
| [deploy/database/](deploy/database/) | 初始化商品表和商品数据 |
| [database/](database/) | 商品目录扩展脚本 |
| [deploy/](deploy/) | 打包与启动脚本、Docker Compose 和 Nginx 配置 |

## 四、本地运行

准备 JDK 21、Node.js 22.12 或兼容版本、npm 和 MySQL 8.4。

1. 在本机 MySQL 中创建字符集为 `utf8mb4` 的空数据库 `shop`，依次执行 `deploy/database/01-init.sql` 和 `deploy/database/02-life.sql`。已有数据的库请跳过初始化。
2. 用 IntelliJ IDEA 打开 `shopbackend`。后端默认连接 `127.0.0.1:3306`，用户名为 `root`。在运行配置中设置环境变量 `SHOP_DB_PASSWORD`，运行 `ShopbackendApplication.java`，默认端口为 `8080`。
3. 在项目根目录打开终端，启动前端。

```bash
cd shopfronted
npm ci
npm run dev
```

打开 [本地商城](http://localhost:5173/)。本地与线上账号相互独立。测试销售后台时，先在本地注册专用账号，再将该账号在本地 `shop.shop_users` 表中的 `role` 设为 `SELLER`，退出后重新登录。
