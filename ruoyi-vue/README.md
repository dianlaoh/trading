# 校园二手闲置交易平台 · 后端服务（ruoyi-vue）

基于 [RuoYi-Vue](https://gitee.com/y_project/RuoYi-Vue)（Spring Boot 3 分支，v3.9.2）二次开发的后端服务，**同时为管理后台与学生移动端提供 API**。

- 管理后台前端：`../ruoyi-vue3-frontend/`（Vue 3 + Vite + Element Plus）
- 学生移动端：`../flutter-app/`（Flutter，取代已移除的 ruoyi-app）
- 团队文档（单一事实源）：[`../docs/`](../docs/README.md)
- 协作规范与架构总览：[`../CLAUDE.md`](../CLAUDE.md)

## 技术栈

Spring Boot 3.5.11 · JDK 17 · Spring Security + JWT · MyBatis · PageHelper · Druid · Redis · springdoc-openapi（Swagger）· Quartz · dotenv-java

## 模块结构

| 模块 | 职责 |
| ---- | ---- |
| `ruoyi-admin` | 启动入口（`RuoYiApplication`）+ Controller + 配置；业务控制器位于 `web/controller/`：管理端 `trade/`、移动端 `app/` |
| `ruoyi-framework` | Spring Security / 过滤器 / AOP / 拦截器 |
| `ruoyi-system` | 系统模块 + 业务代码 `com.ruoyi.trade`（`domain` / `mapper` / `service` / `event` / `task` / `utils`） |
| `ruoyi-quartz` | 定时任务（如信用分到期解封 `CreditBanReleaseTask`） |
| `ruoyi-generator` | 代码生成器 |
| `ruoyi-common` | 工具 / Redis / JWT / 安全基类 |

## 业务模块

- **管理端 `/trade/*`、`/ai/*`**：商品分类、学生用户、闲置商品、商品审核、订单、举报、争议仲裁、统计报表、评价、AI 审核/估价记录、信用分管理。
- **移动端 `/app/*`**：注册登录、商品浏览/详情/发布、分类、收藏、订单、支付宝沙盒支付、公告。部分接口匿名放行（见 `SecurityConfig` 白名单），余需登录；管理端与移动端 Token 相互隔离。
- **学生信用分**：`tr_credit_log` 流水表 + `CreditScoreService` + `CreditChangeEvent/Listener` + 定时解封任务，管理端 `trade/credit` 页面手动调整。

> ⚠️ 学生账号存于业务表，**不得复用 `sys_user`**。业务表统一 `trade_` 前缀（信用流水例外，为 `tr_credit_log`），均含审计字段与 `del_flag` 逻辑删除。

## 快速开始

```bash
# 1. 准备环境：JDK 17、Maven、MySQL、Redis
# 2. 在 ruoyi-vue/ 下创建 .env（dotenv-java 启动时加载）
#    DB_HOST/PORT/NAME/USERNAME/PASSWORD
#    DRUID_USERNAME/PASSWORD
#    REDIS_HOST/PORT/PASSWORD/DATABASE
# 3. 初始化数据库：按顺序执行 sql/ 下脚本
#    01_ddl.sql → 02_seed.sql → quartz.sql → 04_credit.sql → 06_credit_menu.sql …
# 4. 启动（默认端口 8080）
mvn -pl ruoyi-admin -am spring-boot:run
```

启动后：

- 接口文档（唯一对接依据）：`http://localhost:8080/swagger-ui.html`
- Druid 监控：`http://localhost:8080/druid/`

## 数据库脚本（`sql/`）

| 文件 | 说明 |
| ---- | ---- |
| `01_ddl.sql` / `02_seed.sql` | 业务表结构 / 种子数据 |
| `quartz.sql` / `ry_20260417.sql` | Quartz 调度表 / 若依系统表 |
| `03_alter_slow_sql.sql` | 慢 SQL 相关变更 |
| `99_clean_trade_data.sql` | 业务数据清库脚本（工具，非迁移） |
| `04_credit.sql` / `05_credit_uk_fix.sql` / `06_credit_menu.sql` | 信用分模块：流水表、唯一键修复、菜单/权限 |
| `trade_statistics_test_data.sql` | 统计报表测试数据 |

## 状态枚举

```
商品：0-待审核  1-已上架  2-审核拒绝  3-已下架  4-已售出
订单：0-待确认  1-已确认/待支付  2-已支付/待交割  3-已完成  4-已取消  5-争议中
支付：0-未支付  1-支付中  2-已支付  3-支付失败  4-已退款/已取消
争议：0-待AI分析  1-AI分析中  2-等待人工仲裁  3-已处理
```

## 编码规范（强制）

逻辑删除、审计字段、单元测试（JUnit 5 + Mockito，`XxxServiceTest`/`XxxMapperTest`）、Swagger 注解齐全。完整规范见 [`../CLAUDE.md`](../CLAUDE.md)。

---

> 本项目基于若依（RuoYi）开源框架开发，遵循其开源协议。框架原始介绍与社区资源见 <https://gitee.com/y_project/RuoYi-Vue>。
