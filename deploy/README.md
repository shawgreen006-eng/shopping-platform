# 校园商城单机部署

在 Mac 项目根目录执行 `bash deploy/prepare.sh`。需要 Java 21、Node 和 Maven Wrapper。生成包只含程序、图片、初始化 SQL 和部署配置，不含本地账户、数据库内容和服务器密钥。

## 首次上线

使用带固定公网 IPv4 的 Ubuntu 24.04 服务器，建议至少 2 核 2 GB。确保[安装 Docker Engine 和 Compose 插件](https://docs.docker.com/engine/install/ubuntu/)，以及 curl、openssl、python3 和 systemd。公网开放 TCP 80、443，SSH 仅允许管理来源。不要公开 3306 和 8080。确认服务商允许网站访问且 IP 未被其他服务占用。

Mac 上将用户名与 IP 换为实际值，核对首次连接的主机指纹后上传。

```bash
scp shop-release.tar.gz ubuntu@公网IP:~/
```

登录云服务器，在服务器终端执行。最后一行替换为实际公网 IPv4 和证书联系邮箱。首次签发使用 Let's Encrypt 服务，需要同意其订户协议。脚本会创建专用的自动续期定时任务。

```bash
sudo mkdir -p /opt/coursework-shop
sudo tar --no-same-owner -xzf ~/shop-release.tar.gz -C /opt/coursework-shop
cd /opt/coursework-shop/deploy
sudo bash start.sh 公网IP 证书联系邮箱
```

仅 HTTPS 提供商城。80 端口用于验证 IP 以及跳转。证书有效期短，须持续运行定时任务。首次空库自动导入演示商品，账号需重新注册。请先注册专用顾客及销售测试账号，核对邮箱归属后只提权自己注册的销售账号。使用以下命令进入数据库，按需替换邮箱。

```bash
sudo docker compose exec db sh -c 'MYSQL_PWD="$MYSQL_PASSWORD" mysql --default-character-set=utf8mb4 -u "$MYSQL_USER" "$MYSQL_DATABASE"'
```

```sql
SELECT id,email,role FROM shop_users;
UPDATE shop_users SET role='SELLER' WHERE email='替换为销售测试邮箱' AND role='CUSTOMER';
```

重新登录。从校园网测试首页、顾客下单、模拟付款、销售后台发货与到货、收件箱、收货和报表。报告中写明 HTTPS 网址及两个演示账号，密码不要上传 GitHub。保持服务至少到报告提交后三个月。

## 运维

在服务器的 /opt/coursework-shop/deploy 运行以下命令查看状态。

```bash
sudo docker compose ps
sudo docker compose logs --tail=80 api
sudo systemctl list-timers coursework-renew.timer
sudo journalctl -u coursework-renew.service -n 30
```

更新前备份数据库和 .env。上传新包、覆盖解压、重复 start.sh 命令。保留 runtime、.env 和 mysql_data 卷，不执行 down -v。旧数据库不会重跑建库脚本。
