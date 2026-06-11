# 校园闲置交易平台 · 管理后台

面向高校学生的二手闲置交易平台管理端，提供商品发布审核、订单与支付状态跟踪、争议仲裁、用户与举报管理、AI 商品审核与争议分析等能力。

后端服务见 [`../ruoyi-vue/`](../ruoyi-vue/README.md)，移动端见 [`../flutter-app/`](../flutter-app/)（Flutter，已取代 ruoyi-app）；团队文档见 [`../docs/`](../docs/README.md)。

## 技术栈

- Vue 3.5 + Vite 6
- Pinia 3
- Element Plus 2
- Vue Router 4
- Axios + ECharts + Sass

## 环境要求

- Node.js 18+
- yarn（推荐）或 npm

## 本地开发

```bash
yarn install
yarn dev          # 端口 80，/dev-api 代理到 localhost:8080
```

开发环境默认将 `/dev-api` 代理到本地后端 `http://localhost:8080`，配置见 `vite.config.js`。

## 构建

```bash
yarn build:prod   # 生产构建，输出至 dist/
yarn build:stage  # 预发布构建
yarn preview      # 本地预览构建产物
```

## 目录约定

| 目录 | 说明 |
|------|------|
| `src/api/trade/` | 交易业务接口请求 |
| `src/views/trade/` | 交易业务页面 |
| `src/components/` | 通用组件 |
| `src/store/modules/` | Pinia 模块 |
| `src/utils/request.js` | Axios 实例（含 token 拦截、错误提示） |

## 接口对接

后端接口文档以 Swagger UI 为唯一对接依据：`http://localhost:8080/swagger-ui.html`。
