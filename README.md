# GOOD CAMPUS LIFE —— 校园生活购物商城

## 一、个人信息

- 姓名：填写你的姓名
- 学号：填写你的学号
- 课程名称：网络空间架构
- 实验题目：设计并实现一个在线购物网站

## 二、项目简介

GOOD CAMPUS LIFE 是一个面向大学生日常生活需求的在线购物商城。

本项目采用前后端分离的架构，使用 Vue 3 开发前端页面，
使用 Spring Boot 实现后端业务逻辑，使用 MySQL 存储商品、
用户、订单以及邮件等数据。

系统分为顾客端和销售管理端，通过用户角色区分不同的操作权限，
实现从商品浏览、加入购物车、提交订单、模拟支付、
商品发货到确认收货的完整购物流程。

## 三、技术栈

| 技术 | 用途 |
|------|------|
| Vue 3 | 前端页面开发 |
| Vue Router | 前端路由管理 |
| Vite | 前端开发和构建 |
| Java 21 | 后端开发语言 |
| Spring Boot | 后端应用框架 |
| Spring JDBC | 数据库访问 |
| MySQL 8.4 | 数据持久化 |
| Git | 版本控制 |
| GitHub | 源代码托管 |

## 四、系统功能

### 4.1 顾客端

#### 用户管理

- 用户注册
- 用户登录
- 退出登录
- 注销账号
- 个人中心

#### 商品管理与浏览

- 商品列表展示
- 商品分类浏览
- 商品关键词搜索
- 商品价格排序
- 商品详情查看
- 商品收藏

#### 购物车

- 添加商品
- 修改商品数量
- 删除购物车商品
- 自动计算商品总金额
- 购物车本地持久化

#### 订单管理

- 提交订单
- 模拟支付
- 取消待付款订单
- 查看订单状态
- 查看历史订单
- 确认收货

#### 邮件通知

- 模拟发货邮件
- 模拟到货邮件
- 站内收件箱
- 邮件已读与未读管理

### 4.2 销售管理端

#### 数据概览

- 商品总数统计
- 订单数量统计
- 销售额统计
- 库存预警
- 近期订单趋势

#### 商品管理

- 新增商品
- 修改商品
- 删除商品
- 商品搜索及分页
- 商品库存管理

#### 分类管理

- 新增分类
- 修改分类名称
- 删除空分类
- 调整商品所属分类

#### 订单管理

- 查看顾客订单
- 查询订单详情
- 按订单状态筛选
- 模拟商品发货
- 模拟商品到货

#### 销售统计

- 销售金额统计
- 商品销量统计
- 平均客单价统计
- 每日销售趋势图
- 商品销售排行榜
- 自定义日期查询
- CSV 销售报表导出

## 五、系统架构

系统采用前后端分离的设计方式。

```text
用户浏览器
    ↓
Vue 前端页面
    ↓ HTTP / REST API
Spring Boot 后端
    ↓ JDBC
MySQL 数据库
```

前端负责页面展示和用户交互，后端负责业务逻辑处理、
身份认证、权限控制和数据库操作。

数据库保存商品信息、用户信息、订单信息以及站内邮件。
商品图片存放在前端静态资源目录中，
数据库保存对应的图片访问路径。

## 六、项目目录结构及源代码说明

```text
shopping-platform
├── shopbackend/          Spring Boot 后端
├── shopfronted/          Vue 前端
├── database/             数据库扩展脚本
├── deploy/               部署配置及数据库初始化脚本
├── .gitignore            Git 忽略文件配置
└── README.md             项目说明文档
```

### 6.1 后端主要文件

后端 Java 源代码位于：

shopbackend/src/main/java/com/example/shopbackend/

| 文件名 | 功能说明 |
|--------|----------|
| ShopbackendApplication.java | Spring Boot 项目启动入口 |
| AccountController.java | 用户注册、登录、注销及权限验证 |
| ProductController.java | 商品查询及商品列表接口 |
| OrderController.java | 订单创建、支付、取消及收货 |
| SellerController.java | 销售管理及销售统计接口 |
| MailController.java | 站内邮件查询及已读管理 |
| application.properties | 数据库连接及应用配置 |
| schema.sql | 数据库表结构初始化 |
| data.sql | 演示商品及分类数据初始化 |
| pom.xml | Maven 依赖及构建配置 |

### 6.2 前端主要文件

前端源代码位于：

shopfronted/src/

| 文件名 | 功能说明 |
|--------|----------|
| main.js | 前端应用启动入口 |
| App.vue | 应用根组件 |
| router.js | 页面路由配置 |
| account.js | 用户登录状态及账号相关请求 |
| cart.js | 购物车数据及操作逻辑 |
| cartFeedback.js | 加入购物车动态反馈 |
| CatalogView.vue | 商城首页及商品目录 |
| ProductView.vue | 商品详情页面 |
| CartView.vue | 购物车页面 |
| AccountView.vue | 个人中心、订单及收件箱 |
| PaymentView.vue | 模拟支付页面 |
| SellerView.vue | 销售管理后台整体布局 |

### 6.3 销售管理端文件

目录：shopfronted/src/views/Seller/

| 文件名 | 功能说明 |
|--------|----------|
| Dashboard.vue | 数据概览 |
| Products.vue | 商品管理 |
| Categories.vue | 分类管理 |
| Orders.vue | 订单管理 |
| Statistics.vue | 销售统计报表 |
| seller.js | 后台公共请求及数据处理 |
| seller.css | 后台公共样式 |

## 七、数据库设计

数据库名称为 shop。

| 数据表 | 功能说明 |
|--------|----------|
| shop_users | 保存用户信息及角色 |
| products | 保存商品信息、价格及库存 |
| shop_categories | 保存商品分类 |
| shop_orders | 保存订单信息及订单状态 |
| shop_order_items | 保存订单商品明细 |
| shop_order_mail | 保存模拟邮件及阅读状态 |
| shop_seed_history | 记录演示数据初始化情况 |

### 用户角色

- CUSTOMER：普通顾客
- SELLER：销售管理员
- CLOSED：已注销账号

### 订单状态

| 状态 | 含义 |
|------|------|
| PENDING_PAYMENT | 待付款 |
| PAID | 已付款，待发货 |
| SHIPPED | 已发货 |
| ARRIVED | 已到货 |
| COMPLETED | 已完成 |
| CANCELLED | 已取消 |

## 八、本地运行方法

### 8.1 环境准备

- JDK 21
- Node.js 22.12 或更高兼容版本
- npm
- MySQL 8.4
- IntelliJ IDEA

### 8.2 数据库初始化

首次安装时，在 MySQL 中创建空数据库。

```sql
CREATE DATABASE shop
CHARACTER SET utf8mb4;

USE shop;
```

在空数据库中依次执行以下脚本。

1. deploy/database/01-init.sql
2. deploy/database/02-life.sql

启动后端时，Spring Boot 会进一步执行 schema.sql
和 data.sql 完成相关数据表及演示数据初始化。

### 8.3 启动后端

使用 IntelliJ IDEA 打开 shopbackend 文件夹。

在运行配置中设置环境变量 SHOP_DB_PASSWORD，
填写本机 MySQL 数据库密码。

运行 ShopbackendApplication.java。

后端默认地址为 http://localhost:8080

### 8.4 启动前端

在项目根目录打开终端，执行以下命令。

```bash
cd shopfronted
npm ci
npm run dev
```

浏览器访问 http://localhost:5173

### 8.5 创建销售管理员

首先通过商城注册一个测试账号，
然后在 MySQL 中将该账号的角色修改为 SELLER。

```sql
UPDATE shop.shop_users
SET role = 'SELLER'
WHERE email = 'seller@example.com'
  AND role = 'CUSTOMER';
```

请将示例邮箱替换为实际注册的测试账号邮箱。

重新登录后即可访问销售管理后台。

## 九、主要页面

| 页面 | 本地访问路径 |
|------|-------------|
| 商城首页 | / |
| 购物车 | /cart |
| 个人中心 | /account |
| 我的订单 | /account/orders |
| 站内收件箱 | /account/mail |
| 销售管理后台 | /seller |
| 商品管理 | /seller/products |
| 分类管理 | /seller/categories |
| 订单管理 | /seller/orders |
| 销售统计 | /seller/statistics |

## 十、项目地址

GitHub 仓库：

https://github.com/shawgreen006-eng/shopping-platform

在线访问地址：

待云服务器部署完成后补充。

## 十一、项目说明

本项目用于课程实验及功能演示。

支付功能采用模拟支付，不涉及真实资金交易。

电子邮件功能采用站内模拟邮件，不向外部邮箱发送邮件。

用户密码经过加盐哈希处理，数据库密码通过环境变量配置。