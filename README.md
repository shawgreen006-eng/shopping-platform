# GOOD CAMPUS LIFE —— 校园生活购物商城

## 一、个人信息

- 姓名：肖叶青
- 学号：202430391755
- 课程名称：网络应用架构设计与开发
- 实验题目：设计并实现一个在线购物网站
- 项目名称：GOOD CAMPUS LIFE 校园生活购物商城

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
| Docker | 应用容器化部署 |
| Docker Compose | 多容器服务编排与管理 |
| Nginx | 静态资源服务及反向代理 |
| 阿里云 ECS | 云服务器部署 |
| Alibaba Cloud Linux 3 | 服务器操作系统 |
| HTTPS | 网站加密访问 |
| Let's Encrypt | SSL/TLS 证书签发 |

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
#### 身份认证与权限管理

- 根据用户角色区分普通顾客与销售人员
- 销售人员登录成功后自动跳转至销售管理后台
- 普通顾客登录后进入个人中心或返回原业务页面
- 后端对销售管理接口进行权限验证
- 限制普通顾客访问销售管理功能

## 五、系统架构

本系统采用前后端分离的架构设计，通过 Docker Compose
统一管理前端、后端及数据库服务，并部署在阿里云 ECS 云服务器上。

```text
用户浏览器
    ↓ HTTPS
阿里云 ECS 云服务器
    ↓
Nginx
    ├── Vue 3 前端静态资源
    └── /api 接口反向代理
              ↓
       Spring Boot 后端
              ↓ JDBC
         MySQL 数据库
```

### 各层职责

- 前端展示层：负责页面展示、用户交互以及路由管理。
- 反向代理层：负责静态资源访问、HTTPS 连接及 API 请求转发。
- 后端业务层：负责身份认证、权限控制、商品管理、订单处理及销售统计。
- 数据存储层：负责用户、商品、分类、订单及邮件等数据的持久化存储。
- 容器部署层：通过 Docker Compose 管理各服务的运行环境及服务间通信。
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
### 6.4 部署相关文件

| 文件名 | 功能说明 |
|--------|----------|
| deploy/compose.yaml | 定义前端、后端及数据库容器服务 |
| deploy/prepare.sh | 构建项目并生成部署压缩包 |
| deploy/start.sh | 服务启动及 HTTPS 证书管理 |
| deploy/web/Dockerfile | 构建前端 Nginx 镜像 |
| deploy/web/nginx.conf | Nginx 基础配置 |
| deploy/web/https.template | HTTPS 及反向代理配置模板 |
| deploy/database/01-init.sql | 数据库初始化脚本 |
| deploy/database/02-life.sql | 校园生活商品数据初始化 |
| deploy/README.md | 云服务器部署操作说明 |

### 6.5 其他重要文件

| 文件名 | 功能说明 |
|--------|----------|
| shopfronted/package.json | 前端依赖及运行脚本 |
| shopfronted/public/products/ | 商品图片静态资源 |
| shopbackend/pom.xml | 后端 Maven 依赖管理 |
| .gitignore | 排除本地配置、密钥及构建产物 |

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

### 10.1 GitHub 源代码仓库

[shopping-platform](https://github.com/shawgreen006-eng/shopping-platform)

### 10.2 在线访问地址

- [商城首页](https://8.217.230.73/)
- [用户登录与个人中心](https://8.217.230.73/account)
- [销售管理后台](https://8.217.230.73/seller)

普通顾客可以自行注册账号进行购物体验。

销售人员使用具有 SELLER 权限的账号登录后，
系统将自动跳转至销售管理后台。

课程验收所需的测试账号及密码详见实验报告。

## 十一、云服务器部署

### 11.1 部署环境

| 配置项目 | 具体配置 |
|----------|----------|
| 云服务商 | 阿里云 |
| 服务器类型 | ECS 云服务器 |
| 服务器地域 | 中国香港 |
| 操作系统 | Alibaba Cloud Linux 3 |
| 部署方式 | Docker Compose |
| Web 服务器 | Nginx |
| 后端框架 | Spring Boot |
| 数据库 | MySQL 8.4 |
| 访问协议 | HTTPS |

### 11.2 容器服务

| 服务名称 | 功能 |
|----------|------|
| web | 提供前端页面、静态资源及反向代理 |
| api | 提供后端业务接口 |
| db | 提供 MySQL 数据库服务 |

### 11.3 部署说明

项目使用 Docker Compose 管理多个容器服务，
通过 Nginx 统一提供网站访问入口。

数据库采用 Docker 数据卷进行持久化存储，
前端更新时可以独立重新构建 Web 服务。

详细部署步骤请参考：

[云服务器部署说明](./deploy/README.md)

## 十二、测试情况

项目已部署至阿里云 ECS 云服务器，
并通过校园网及不同设备进行访问测试。

| 测试模块 | 测试结果 |
|----------|----------|
| 校园网访问 | 通过 |
| HTTPS 访问 | 通过 |
| 用户注册、登录及注销 | 通过 |
| 商品浏览及搜索 | 通过 |
| 商品分类及收藏 | 通过 |
| 购物车管理 | 通过 |
| 订单提交及模拟支付 | 通过 |
| 订单状态及历史查询 | 通过 |
| 发货及到货邮件通知 | 通过 |
| 销售人员登录自动跳转 | 通过 |
| 商品增删改查 | 通过 |
| 商品分类管理 | 通过 |
| 销售订单管理 | 通过 |
| 销售统计及报表 | 通过 |

## 十三、项目说明

本项目为网络空间架构课程大作业，
用于在线购物系统的设计、开发及部署实践。

- 支付功能采用模拟支付，不涉及真实资金交易。
- 邮件功能采用站内模拟邮件，不向外部邮箱发送邮件。
- 用户密码经过加盐哈希处理。
- 数据库密码通过环境变量配置。
- 销售管理功能通过用户角色进行权限控制。
- 网站采用 HTTPS 加密访问。
- 测试账号及密码仅在实验报告中提供。