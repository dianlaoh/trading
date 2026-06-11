# 生产部署指南（后端 + 前端 + Redis，镜像拉取模式）

把 `ruoyi-admin` 后端与 `ruoyi-vue3-frontend` 管理后台分别打成镜像，由 **Gitee Go 流水线构建并推到镜像仓库**，部署到**已装 Docker 的公网 Linux 服务器**，对接你**已有的 MySQL**。服务器只负责拉镜像重启，不在本机编译。

> **当前场景：只有静态 IP、无域名 → 走 HTTP。**
> 公网 CA 不给纯 IP 签发证书，所以没有受信任的 HTTPS。支付宝沙盒
> `notify` 是服务器到服务器、允许 http，能完整跑通。以后有域名了再加 TLS。

## 架构

```
                          ┌─ /prod-api/* → backend:8080  (管理后台 API，去前缀)
公网 ──HTTP(80)──> web    ├─ /app/*      → backend:8080  (Flutter + 支付宝 notify)
        (nginx,前端dist)  ├─ /profile/*  → backend:8080  (上传图片)
                          └─ /           → 管理后台 SPA
                              backend:8080 ──> 你的 MySQL（已有）
                                           └─> redis（compose 自带）
```

- 一个 `web` 容器（前端镜像内置 nginx）同时托管管理后台 + 反代后端 API，路由见 `ruoyi-vue3-frontend/nginx.conf`。
- 后端 **不** 对宿主机暴露 8080，只有同网络的 web 能访问。
- 上传文件 / 日志 / redis 数据都挂了数据卷，重启不丢。

## 前置准备

1. **镜像仓库**：开通阿里云容器镜像服务 ACR 个人版（免费）或 Gitee 容器镜像，拿到 registry 地址、命名空间、用户名/密码。
2. 服务器安全组 + 防火墙放行 **80** 端口；**22** 端口对 Gitee Go 云端 runner 放行（否则流水线部署步骤连不上）。
3. 你已有的 MySQL 里已导入建表/种子数据（`ruoyi-vue/sql/` 下脚本）。
4. 记下服务器的**公网 IP**，回调地址要用。

## 首次部署步骤（服务器上手动跑一次）

```bash
# 1. 把仓库拉到服务器
git clone <仓库地址> && cd trading/deploy

# 2. 后端应用配置（含密钥，被 gitignore，不进流水线）
cp .env.production.example .env.production
vim .env.production    # 填 DB_HOST/密码、支付宝密钥、把回调地址里的 IP 换成你的

# 3. compose 变量替换文件（指定镜像仓库地址）—— 注意与 .env.production 是两个不同文件
cat > .env <<'EOF'
REGISTRY=registry.cn-hangzhou.aliyuncs.com
NAMESPACE=你的命名空间
EOF

# 4. 登录镜像仓库
docker login registry.cn-hangzhou.aliyuncs.com

# 5. 拉镜像启动（镜像需先由流水线构建推送，或本地 docker build 推一次）
docker compose pull && docker compose up -d

# 6. 看日志确认起来了
docker compose logs -f backend
```

启动成功后访问 `http://你的IP/` 看管理后台，`http://你的IP/swagger-ui.html` 验证后端在线。

## CI/CD（Gitee Go 流水线）

流水线定义见仓库 `.workflow/develop-cicd.yml`，push 到 `develop` 自动触发：

1. 构建 `trading-backend` 镜像（`ruoyi-vue/Dockerfile`）并推仓库；
2. 构建 `trading-web` 镜像（`ruoyi-vue3-frontend/Dockerfile`）并推仓库；
3. SSH 到服务器执行 `git pull && docker compose pull && docker compose up -d`。

在 Gitee Go 配以下环境变量/密钥：`REGISTRY`、`NAMESPACE`、`REGISTRY_USER`、`REGISTRY_PASSWORD`（密码设为加密），以及一个指向本服务器的主机组 `trading-prod`（用 SSH 密钥）。

## 支付宝沙盒对接（关键）

1. `.env.production` 里：
   ```
   ALIPAY_NOTIFY_URL=http://你的服务器公网IP/app/order/alipay/notify
   ALIPAY_RETURN_URL=http://你的服务器公网IP/app/order/payResult
   ```
   （web 在 80 端口，URL 不用带 `:8080`。）
2. 去**支付宝开放平台沙盒后台**，把应用网关 / 授权回调地址也改成上面的 IP 地址，两边必须一致。
3. `/app/order/alipay/notify` 已在 `SecurityConfig` 放行（匿名回调），nginx 走 `/app/` 转发，无需额外配置。

## 关键注意点

- **两个 .env 别混**：`.env.production` 是后端应用配置（挂进容器 /app/.env）；`.env` 是 compose 的变量替换文件（提供 REGISTRY/NAMESPACE）。
- **DB_HOST 别写 localhost**：容器里的 localhost 是容器自己。MySQL 在宿主机就填 `host.docker.internal`（compose 已加 extra_hosts）。
- **回调地址改了要重启**：改完 `.env.production` 执行 `docker compose up -d`（重建 backend 容器重新加载 .env）。
- **已有 Redis**：删掉 compose 里的 `redis` service，把 `.env.production` 的 `REDIS_HOST` 指向你现有 Redis。
- **以后有域名想上 HTTPS**：在 `ruoyi-vue3-frontend/nginx.conf` 加 `listen 443 ssl` 段、compose 挂证书与 443 端口，回调地址改成 `https://域名/...`。

## 常用命令

```bash
docker compose ps                 # 看状态
docker compose logs -f backend    # 后端日志
docker compose logs -f web        # 前端/nginx 日志
docker compose pull && docker compose up -d   # 拉新镜像发布（流水线自动做这步）
docker compose restart backend    # 重启后端
docker compose down               # 停止（数据卷保留）
```
