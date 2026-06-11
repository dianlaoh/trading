# 校园二手闲置交易平台

基于 [RuoYi](https://gitee.com/y_project/RuoYi-Vue) 框架开发的校园二手闲置交易平台，分三端：管理后台、移动端（学生）、后端服务。支持商品发布/审核、下单/支付宝沙盒支付、收藏、举报、AI 商品审核与 AI 争议仲裁、学生信用分、实时聊天等功能。

## 技术栈

| 目录 | 技术栈 | 说明 |
| ---- | ------ | ---- |
| `ruoyi-vue/` | Spring Boot 3.5 · MyBatis · Druid · Redis · JWT · RabbitMQ | 后端（管理端 + 移动端 API） |
| `ruoyi-vue3-frontend/` | Vue 3.5 · Vite 6 · Pinia 3 · Element Plus 2 | 管理后台前端 |
| `flutter-app/` | Flutter（Dart SDK ≥ 3.0） | 学生移动端（App / H5） |

后端同时服务管理端与移动端：管理端走 `ruoyi-vue3-frontend`，移动端走 `flutter-app`。

## 模块结构（后端）

- `ruoyi-common` — 工具 / Redis / JWT / 安全
- `ruoyi-system` — 系统模块 + 业务代码（`com.ruoyi.trade`）
- `ruoyi-framework` — Security / 过滤器 / AOP / WebSocket
- `ruoyi-quartz` — 定时任务
- `ruoyi-generator` — 代码生成器
- `ruoyi-admin` — 入口 + Controller + 配置

业务接口前缀：管理端 `/trade/*`、`/ai/*`（需管理员权限）；移动端 `/app/*`。接口文档以 `/swagger-ui.html` 为准。

## 主要功能

- 学生注册 / 登录（手机号 + 短信验证码）
- 商品发布 → 管理员审核（可借助 AI）→ 上架 → 浏览 / 收藏 / 搜索
- 下单 → 支付宝沙盒支付 → 线下交割 → 确认收货 / 超时自动确认 → 评价
- 交割前退款、AI 争议仲裁 + 管理员处理
- 学生信用分（违约 / 争议扣分、定时解封）
- 实时聊天（WebSocket + STOMP + RabbitMQ，未读数缓存于 Redis）

## 快速开始

### 后端 `ruoyi-vue/`

1. 准备 MySQL、Redis、RabbitMQ；导入 `ruoyi-vue/sql/01_ddl.sql`（及 `02_seed.sql` 与增量脚本 `0x_*.sql`）。
2. 复制 `ruoyi-vue/ruoyi-admin/src/main/resources/.env.example` 为同目录 `.env`，填写数据库 / Redis / RabbitMQ / 第三方密钥等配置。
3. 构建并运行：

   ```bash
   cd ruoyi-vue
   mvn -pl ruoyi-admin -am spring-boot:run
   ```

   服务默认监听 `:8080`。

### 管理后台 `ruoyi-vue3-frontend/`

```bash
cd ruoyi-vue3-frontend
npm install
npm run dev          # 开发环境，代理 /dev-api → localhost:8080
```

### 移动端 `flutter-app/`

```bash
cd flutter-app
flutter pub get
flutter run          # 或 flutter build apk / web
```

## 配置

后端启动时通过 `dotenv-java` 加载 `.env`，主要配置项：

- 数据库：`DB_HOST/PORT/NAME/USERNAME/PASSWORD`
- Redis：`REDIS_HOST/PORT/PASSWORD/DATABASE`
- RabbitMQ：`RABBITMQ_HOST/PORT/USERNAME/PASSWORD/VHOST`、`IM_ENABLED`
- Druid 监控：`DRUID_USERNAME/PASSWORD`
- 第三方：阿里云 OSS / 短信、支付宝沙盒、DashScope（通义千问）等

> `.env` 含真实密钥，已在 `.gitignore` 中忽略，切勿提交。

## 部署

生产采用 Docker 镜像拉取模式，编排见 `deploy/docker-compose.yml`（backend + web/nginx + rabbitmq + watchtower 自动更新）。

## 测试

```bash
cd ruoyi-vue
mvn -pl ruoyi-system -am test            # 后端单元测试（JUnit 5 + Mockito）
```

## 许可证

本项目基于 RuoYi 开发，遵循其开源许可证。
