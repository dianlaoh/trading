# CLAUDE.md

本文件为 Claude Code 在本仓库工作时的项目指南。

## 项目概览

**校园二手闲置交易平台**，基于若依（RuoYi）框架开发，分三端：

| 目录 | 技术栈 | 说明 |
| ---- | ------ | ---- |
| `ruoyi-vue/` | Spring Boot 3.5.11 + MyBatis + Druid + Redis + JWT | 后端（含管理端 + 移动端 API） |
| `ruoyi-vue3-frontend/` | Vue 3.5 + Vite 6 + Pinia 3 + Element Plus 2 | 管理后台前端 |
| `flutter-app/` | Flutter（Dart SDK ≥ 3.0） | 学生移动端（App/H5），取代已移除的 ruoyi-app |

后端 `ruoyi-vue` 同时服务两个前端——管理端走 `ruoyi-vue3-frontend`，移动端走 `flutter-app`；`ruoyi-vue` 自带的旧 Vue2 前端已废弃。

> **移动端技术演进**：原 `ruoyi-app`（UniApp）已从仓库移除，移动端改由 `flutter-app`（Flutter）实现，目前已建认证、商品列表/详情/发布、分类、收藏、订单、聊天等页面（见 `flutter-app/lib/screens/`）。

## 文档库与维护规范（必读）

团队共享文档全部位于 `docs/`，作为单一事实源。**任何对实现产生事实影响的改动落 develop 后，必须同步更新对应文档**——不要让代码与文档分裂。

| 文档 | 内容 | 触发更新的事件 |
| ---- | ---- | -------------- |
| `docs/项目进度清单.md` | 后端/前端模块级完成度（✅/⚠️/⏳/❌）+ 风险技术债 | 任一模块状态变化、新增/完成/废弃任务、修复一项严重问题 |
| `docs/后端代码审查与修复记录.md` | 历次后端审查发现的问题与修复附录 | 完成一轮代码审查、批量修复缺陷、新发现严重 bug 时追加附录（不重写） |
| `docs/功能列表与逻辑流程.md` | 需求/设计文档（功能清单、流程图、状态机、接口路径） | 接口路径/状态枚举/业务流程发生变更时同步；该文档不标"完成度"（去看进度清单）|
| `docs/开发计划与团队分工.md` | 团队分工、工作量评估、按周计划、老师要求对照 | 分工调整、范围扩缩、新增老师要求时 |
| `docs/团队成员Git协作指南.md` | Git workflow / 仓库地址 / 分支规范 | 仓库地址变更、PR 流程调整时 |
| `docs/flutter-app开发环境配置.md` | Flutter 端环境配置 | Flutter 端环境/依赖变更时 |
| `docs/校园二手闲置交易平台需求分析.docx` | 原始需求 | 几乎不变 |
| `ruoyi-vue/doc/若依环境使用手册.docx` | RuoYi 环境手册 | 几乎不变 |

**Claude Code 在此项目中的额外职责**：每完成一组功能/修复并合并到 develop 后，主动检查"项目进度清单"和（若是后端代码审查相关）"后端代码审查与修复记录"，按需更新。不要等用户提醒。

## 角色分工（按职责，不含个人信息）

| 角色 | 主要职责 |
| ---- | -------- |
| 后端（组长） | 数据库设计 + 代码生成 + 统计接口 + 导入导出 |
| 后端（副组长 / 技术负责） | 管理端接口（trade/\*）+ Spring Security |
| 后端 | 移动端商品/订单接口 + 支付宝沙盒支付 + 收藏接口 |
| 后端 / 运维 | 移动端认证 + AI商品审核 + AI争议仲裁 + 运维部署 |
| 管理端前端 | 复杂页：商品管理、商品审核、统计报表、争议仲裁管理 |
| 管理端前端（支援） | 简单页：分类、学生用户、订单、举报、公告、AI记录 |
| 用户端前端 | 首页/分类/列表/我的发布/我的订单 + 支付流程 + 我的收藏 |
| 用户端前端 | 商品详情/发布/举报/个人中心/公告 + 收藏按钮 + 争议提交 |
| 测试 | 测试用例设计 + 单元测试代码 + 测试报告 |
| 文档 | 全部文档（Swagger 接口文档 + 用户手册 + 归档） |

## 当前开发状态

| 层 | 状态 | 说明 |
| -- | ---- | ---- |
| RuoYi 基础框架 | 已完成 | 用户/角色/菜单/日志/代码生成等系统功能可用 |
| 业务数据库表 | 已建表 | DDL 见 `ruoyi-vue/sql/01_ddl.sql`，种子数据 `02_seed.sql` |
| 后端业务接口 | 已完成 | `trade/*`、`app/*` 控制器已建（约 24 个） |
| 管理端交易页面 | 已完成 | `views/trade/` 下 14 个页面已建 |
| 移动端交易页面 | 进行中 | `flutter-app/lib/screens/` 已建认证/商品/分类/收藏/订单/聊天等页面 |
| 单元测试 | 进行中 | 部分 Service 已有测试，仍需补齐 |

## 强制编码规范（所有人必须遵守）

1. **逻辑删除**：业务表必含 `del_flag char(1)`（默认 `'0'`，删除置 `'2'`）；严禁 `DELETE FROM`；查询默认带 `del_flag = '0'`。继承 `BaseEntity` 即内置。
2. **审计字段**：业务表必含 `create_by` / `create_time` / `update_by` / `update_time` / `del_flag` / `remark`（可选）。继承 `BaseEntity` 自动获得，Mapper XML 引用 `BaseEntity.create_time` 等可自动填充。
3. **单元测试**：Service / Mapper 层必须与功能同步编写，置于 `src/test/java/` 对应包，命名 `XxxServiceTest` / `XxxMapperTest`；框架 JUnit 5 + Mockito + Spring Boot Test；报告 `mvn surefire-report:report`。
4. **接口文档**：Swagger UI（springdoc-openapi），地址 `/swagger-ui.html`；每个接口须补齐 `@Tag` / `@Operation` / `@Parameter`；前端以 Swagger 为唯一对接依据，禁止口头约定。

## Git 协作规范（必读）

分支结构：`main`（受保护）← PR ← `develop` ← PR ← 个人功能分支。**禁止**直接 push `main` / `develop`，必须经 PR 合并（base 选 `develop`）。

```bash
git checkout develop && git pull origin develop   # 每天开始前同步
git checkout -b dev/商品审核接口                    # 功能分支：标识/功能名
git commit -m "feat: 实现商品审核接口"               # 前缀：feat / fix / test / docs
git fetch origin && git rebase origin/develop      # 定期同步，减少冲突
git push -u origin dev/商品审核接口                  # 推送后发 PR
```

## 后端架构

模块分层：`ruoyi-common`（工具/Redis/JWT/安全）、`ruoyi-system`（系统模块 + 业务代码 `com.ruoyi.trade`）、`ruoyi-quartz`（定时任务）、`ruoyi-generator`（代码生成器）、`ruoyi-framework`（Security/过滤器/AOP）、`ruoyi-admin`（入口 + Controller + 配置）。

**业务代码位置**：

- 控制器 → `ruoyi-admin/.../web/controller/`：管理端 `trade/` 子目录，移动端 `app/` 子目录
- Service / Mapper / domain → `ruoyi-system` 模块 `com.ruoyi.trade` 包（含 `domain` `mapper` `service` `utils` 子包）
- 单元测试 → `ruoyi-system/src/test/java/` 或 `ruoyi-admin/src/test/java/`

**关键机制**：

- 管理端认证：无状态 JWT，`JwtAuthenticationTokenFilter` 解析 `Authorization: Bearer <token>`，用 `sys_user` 表
- 移动端认证：独立 `/app/login`、`/app/register`，用学生用户表，Token 与管理端分离
- 匿名放行：`SecurityConfig` 白名单含 `/app/login`、`/app/register`、`/app/goods/list`、`/app/goods/detail/**`、`/app/notice/list`、`/app/order/alipay/notify`（支付宝回调必须放行）、`/ws/**`（WebSocket 握手，鉴权在 STOMP CONNECT 帧内做）
- 权限：`@PreAuthorize("@ss.hasPermi('trade:goods:audit')")` 方法级控制
- 操作日志：`@Log` 注解记录至 `sys_operlog`，管理端写操作必须添加
- 实时聊天：WebSocket(STOMP) 端点 `/ws`，握手复用 `TokenService` 校验 JWT；RabbitMQ 做跨节点路由 + 异步落库（两段式：持久化队列竞争消费恰好一次落库 + fanout 每节点本地推送）；未读数缓存 Redis `im_unread:*`；配置类在 `ruoyi-framework`（`com.ruoyi.framework.websocket`）+ 业务在 `ruoyi-system`（`com.ruoyi.trade.im`）；`im.enabled=false` 可整套关闭并回退 REST。详见 `docs/功能列表与逻辑流程.md`「实时聊天」
- 其他：Redis 缓存 Token/字典/验证码；Druid 数据源（`application-druid.yml`，监控 `/druid/*`）；启动时 `dotenv-java` 加载 `.env`；文件上传开发用本地存储

`.env` 配置项：`DB_HOST/PORT/NAME/USERNAME/PASSWORD`、`DRUID_USERNAME/PASSWORD`、`REDIS_HOST/PORT/PASSWORD/DATABASE`、`RABBITMQ_HOST/PORT/USERNAME/PASSWORD/VHOST`、`IM_ENABLED`。

## 业务数据库与接口

表结构定义于 `ruoyi-vue/sql/01_ddl.sql`（种子数据 `02_seed.sql`），含学生用户、商品分类、闲置商品、商品图片、订单、收藏、举报、争议仲裁、评价、AI 记录等表。所有业务表以 `trade_` 前缀命名、含审计字段与 `del_flag`；**不得复用 `sys_user` 存储学生账号**。订单表含支付宝字段 `payment_status` / `alipay_trade_no` / `payment_amount` / `payment_time`，及退款字段 `refund_status` / `refund_amount` / `refund_reason` / `refund_apply_time` / `refund_time` / `alipay_refund_no`（闲鱼模式改造新增，增量 SQL 见 `ruoyi-vue/sql/07_order_xianyu.sql`）。学生信用分模块新增 `tr_credit_log` 流水表（前缀为 `tr_`），配套管理端 `trade/credit` 页面、`trade:credit:list` / `trade:credit:adjust` 权限，以及 `CreditBanReleaseTask` 定时解封任务；信用相关增量 SQL 见 `ruoyi-vue/sql/04_credit.sql`、`06_credit_menu.sql`。实时聊天升级为 `tr_trade_message` 增列 `client_msg_id`（幂等键，唯一索引 `uk_client_msg`）/ `deliver_status`（送达状态），增量 SQL 见 `ruoyi-vue/sql/10_im_websocket.sql`。

状态枚举：

```
商品：0-待审核  1-已上架  2-审核拒绝  3-已下架  4-已售出
订单：0-待支付  2-待收货/待交割  3-已完成  4-已取消  5-争议中  6-退款中  7-已退款（闲鱼模式：下单免卖家确认，旧值 1 已废弃）
支付：0-未支付  1-支付中  2-已支付  3-支付失败  4-已退款/已取消
退款：0-无退款  1-买家申请待卖家处理  2-已同意退款中  3-已退款  4-卖家拒绝（refund_status，仅退款中订单有意义）
争议：0-待AI分析  1-AI分析中  2-等待人工仲裁  3-已处理
```

接口前缀：管理端 `/trade/*`、`/ai/*`（需管理员权限）；移动端 `/app/*`（部分匿名见上方白名单，余需登录）。**完整接口清单与参数以 `/swagger-ui.html` 为准。**

业务流程（闲鱼模式）：注册登录 → 发布商品(待审核) → 管理员审核(可借助 AI) → 上架 → 浏览/收藏/搜索 → 买家下单(待支付，无需卖家确认) → 支付宝沙盒支付(待收货) → 线下交割 → 买家确认完成 / 超时自动确认(已完成) → 双方评价 / 可举报。交割前可退款：买家申请(卖家同意/拒绝)或卖家主动退 → 调支付宝退款(已退款)；退款被卖家拒绝、或订单已完成后如有争议 → AI仲裁 + 管理员处理(争议中)，判退款则调支付宝退款(已退款)。两个定时任务兜底：`OrderPaymentTimeoutTask`(待支付超时自动取消) / `OrderAutoConfirmTask`(待收货超时自动确认)，阈值见 `application.yml` 的 `trade.order.*`。

## 管理端前端架构 (`ruoyi-vue3-frontend/src/`)

- `api/trade/` 交易 API 请求；`views/trade/` 交易页面（已建 14 个：商品分类、学生用户、闲置商品、商品审核、订单、举报、争议仲裁、统计报表、商品图片、订单日志、消息、评价、AI 审核记录、AI 估价记录）
- `components/` 全局组件；`router/` `constantRoutes` + `dynamicRoutes`；`store/modules/` Pinia 模块；`utils/request.js` Axios 实例（含拦截器）
- 动态路由：登录后调 `/getRouters`，`permission.js` 经 `import.meta.glob` 解析组件路径
- 请求代理：开发环境 `/dev-api` → `localhost:8080`（Vite proxy）
- 权限控制：`auth.hasPermi('trade:goods:audit')` 控制按钮显隐

## 行为准则

### 1. 先思考，再编码

**不要臆测。不要隐藏困惑。把权衡摆到台面上。**

实现之前：

- 明确陈述你的假设。若不确定，先提问。
- 若存在多种解读，全部列出——不要默默选定一种。
- 若存在更简单的方案，说出来。必要时提出反对意见。
- 若有不清楚的地方，停下来。指出困惑所在。提问。

### 2. 简洁优先

**用解决问题的最少代码。不做任何投机性设计。**

- 不实现超出需求范围的功能。
- 不为一次性代码做抽象。
- 不添加未被要求的「灵活性」或「可配置性」。
- 不为不可能发生的场景做错误处理。
- 若写了 200 行而其实 50 行就够，重写它。

自问：「资深工程师会觉得这过度复杂吗？」若是，就简化。

### 3. 外科手术式修改

**只改你必须改的。只清理你自己制造的烂摊子。**

修改既有代码时：

- 不「顺手优化」相邻代码、注释或格式。
- 不重构没坏的东西。
- 沿用既有风格，即便你会用别的写法。
- 若发现无关的死代码，提出来——不要删除它。

当你的改动产生了孤儿代码时：

- 移除因你的改动而不再被使用的 import / 变量 / 函数。
- 除非被要求，不要移除原本就存在的死代码。

检验标准：每一行被修改的代码都应能直接追溯到用户的需求。

### 4. 目标驱动执行

**定义成功标准。循环直至验证通过。**

把任务转化为可验证的目标：

- 「加校验」→「为非法输入写测试，再让它们通过」
- 「修复 bug」→「写一个复现该 bug 的测试，再让它通过」
- 「重构 X」→「确保重构前后测试都通过」

对于多步骤任务，先简述计划：

```
1. [步骤] → 验证：[检查项]
2. [步骤] → 验证：[检查项]
3. [步骤] → 验证：[检查项]
```

强的成功标准让你能独立循环推进；弱的标准（「让它能用」）则需要不断澄清。
