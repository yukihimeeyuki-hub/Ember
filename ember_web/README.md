# ember_web · 智学刷题后台管理端

基于开源模板 [v3-admin-vite](https://github.com/un-pany/v3-admin-vite)（MIT）二次开发。

- 技术栈：Vue 3.5 + Vite 7 + TypeScript + Element Plus + Pinia + Vue Router + UnoCSS
- 项目文档：[../docs/README.md](../docs/README.md)
- 模板来源与改造记录：[../docs/10-前端模板说明.md](../docs/10-前端模板说明.md)

## 开发

```powershell
pnpm install
pnpm dev        # http://localhost:3333，/api 代理到 http://localhost:8080
```

需先启动服务端（`cd ../ember_server && .\gradlew.bat bootRun`），默认账号 `admin` / `Admin@123`。

## 构建

```powershell
pnpm run build  # vue-tsc 类型检查 + 生产构建，产物 dist/
pnpm run lint   # ESLint 修复
```

## 目录

```
src/
├── http/axios.ts        # 请求封装：Bearer Token、统一响应解包、401 自动登出
├── router/              # 常驻路由 + 动态路由（roles / permissions）
├── pinia/stores/        # user / permission / app / settings / tags-view
├── layouts/             # 侧边栏、导航栏、标签页、页脚
├── common/apis/         # 按模块的接口定义（system / users / subjects）
└── pages/               # dashboard / subject / question / analytics / system / login
```

## 许可证

模板原版权与许可声明保留在 [LICENSE](./LICENSE)（MIT）。
