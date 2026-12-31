# Ember · 智学刷题系统

三端项目：Flutter 客户端 + Spring Boot 服务端 + Vue 3 后台管理端。

```
Ember/
├── Ember/          # 客户端（Flutter：Android 手机/平板、Windows、Linux、macOS、Web）
├── ember_server/   # 服务端（Spring Boot 4 + JPA + JWT，SQLite/PG）
├── ember_web/      # 后台管理端（Vue 3 + Vite + TS + Element Plus）
├── docs/           # 项目文档（需求 / 架构 / 接口 / 数据模型 / 权限 / 进度）
└── 刷题系统项目企划书.docx
```

> 项目文档入口：[docs/README.md](./docs/README.md)

## 环境要求

| 组件           | 版本                                        |
| -------------- | ------------------------------------------- |
| Flutter / Dart | 3.47.x / 3.13.x                             |
| JDK            | 25                                          |
| Gradle         | 通过 `ember_server/gradlew` 使用（9.9.2） |
| Node.js / pnpm | 22.x / 10.x                                 |

## 客户端（Ember）

```powershell
cd Ember
flutter pub get
flutter run -d macos --dart-define-from-file=config/dev.json   # 指定环境运行
```

### 环境配置（开发 / 测试 / 生产）

环境差异全部放在 `config/*.json`，用 `--dart-define-from-file` 注入，不用改代码：

| 配置文件 | 环境 | 说明 |
| --- | --- | --- |
| `config/dev.json` | 开发 | 本机服务端 `http://localhost:8080`，默认不自动检查更新 |
| `config/test.json` | 测试 | 填测试环境地址（当前为示例域名，需替换） |
| `config/prod.json` | 生产 | 填正式环境地址（当前为示例域名，需替换） |

可配置字段：

| 字段 | 说明 |
| --- | --- |
| `APP_ENV` | `dev` / `test` / `prod`，决定环境名称与标题栏角标（DEV / TEST，生产不显示角标） |
| `API_BASE_URL` | 服务端接口地址 |
| `UPDATE_MANIFEST_URL` | 可选，更新清单地址；缺省为 `${API_BASE_URL}/api/client/app/update` |
| `UPDATE_AUTO_CHECK` | 是否在启动后自动检查更新（默认 `true`） |
| `APP_VERSION` | 版本号（也可单独用 `--dart-define=APP_VERSION=x.y.z` 覆盖） |

构建示例：

```powershell
flutter build macos --release --dart-define-from-file=config/prod.json --dart-define=APP_VERSION=1.0.1
flutter build windows --release --dart-define-from-file=config/prod.json
flutter build linux --release --dart-define-from-file=config/prod.json
```

> 不传 `--dart-define-from-file` 时按开发环境兜底（本机 localhost，Android 模拟器走 `10.0.2.2`）。
> 设置页「关于」会显示当前环境与接口地址，避免测试/生产混淆。

已预置依赖：

| 用途              | 依赖                                                      |
| ----------------- | --------------------------------------------------------- |
| 网络请求          | `http`                                                  |
| 状态管理          | `provider`                                              |
| 路由              | `go_router`                                             |
| 键值存储          | `shared_preferences`                                    |
| 本地 SQLite       | `sqflite` + `sqflite_common_ffi`                      |
| 文件路径/文件操作 | `path_provider` + `path`（配合 `dart:io` 读写文件） |

> 桌面端与单元测试中，`sqflite` 需要先启用 FFI 实现：
> `sqfliteFfiInit(); databaseFactory = databaseFactoryFfi;`（来自 `sqflite_common_ffi`，见 `lib/main.dart`）。

### 目录结构

```
lib/
├── main.dart                 # 初始化（SQLite FFI / 数据库 / SharedPreferences）并启动 App
├── app.dart                  # 依赖注入与 MaterialApp.router
├── core/
│   ├── config/api_config.dart      # 接口地址（--dart-define=API_BASE_URL 可覆盖）
│   ├── network/                    # ApiClient（统一处理 {code,message,data}）+ ApiException
│   ├── storage/                    # AppDatabase（sqflite）、PreferenceKeys、OfflineCache
│   ├── theme/                      # AppTheme、ThemeController（主题持久化）
│   └── router/app_router.dart      # go_router 路由表
├── features/
│   ├── home/{data,domain,presentation}      # 首页：学习概览与快捷入口
│   ├── practice/{data,domain,presentation}  # 随机练习、按题计时、键盘快捷键、答题历史
│   ├── review/{data,domain,presentation}    # SRS 复习（到期/错题/冲刺）
│   ├── recitation/{data,domain,presentation}# 外语背诵（翻转卡片、拼写、双向翻译）
│   ├── report/{data,domain,presentation}    # 学习报告（趋势、正确率、薄弱题、离线缓存）
│   └── settings/presentation/               # 设置：主题切换
└── shared/widgets/                 # 通用组件
```

已接入：登录注册、随机练习（按题计时、桌面 ←/→ 切题与 Enter 提交）、今日复习（模式切换）、
外语背诵、学习报告（离线缓存）、答题历史。

新增业务模块时按 `features/<模块>/{data,domain,presentation}` 组织，网络请求统一走 `ApiClient`，
新页面在 `AppRouter` 中注册。

## 后台管理端（ember_web）

```powershell
cd ember_web
pnpm install
pnpm dev            # http://localhost:3333，/api 代理到 http://localhost:8080
pnpm run build      # 类型检查 + 生产构建，产物在 dist/
```

- 模板来源与二次改造记录见 [docs/10-前端模板说明.md](./docs/10-前端模板说明.md)（MIT 协议，`ember_web/LICENSE` 保留）
- 默认账号：`admin` / `Admin@123`（服务端首次启动时创建，可通过环境变量覆盖）
- 已接入：登录鉴权、工作台、科目/分类/题库/统计/日志/系统管理；系统管理包含管理员账号、科目授权、角色与权限点管理、SRS 复习参数配置
- 登录连续失败默认锁定 15 分钟（`LOGIN_MAX_FAILURES` / `LOGIN_LOCK_DURATION` 可配置），管理员可在系统管理页解锁或强制下线

## 服务端（ember_server）

数据库按环境区分：

| 环境        | 数据库                                                      | 配置文件                        |
| ----------- | ----------------------------------------------------------- | ------------------------------- |
| dev（默认） | SQLite，文件 `ember_server/data/ember.db`（已 gitignore） | `application-dev.yml`  |
| prod        | PostgreSQL                                                  | `application-prod.yml` |

```powershell
cd ember_server
.\gradlew.bat test          # 单元测试
.\gradlew.bat bootRun       # 以 dev 环境启动，默认 http://localhost:8080
```

生产环境启动（通过环境变量注入连接信息）：

```powershell
$env:SPRING_PROFILES_ACTIVE="prod"
$env:DB_URL="jdbc:postgresql://localhost:5432/ember"
$env:DB_USERNAME="postgres"
$env:DB_PASSWORD="your-password"
.\gradlew.bat bootRun
```

其他可用环境变量：`JPA_DDL_AUTO`（默认 `update`，正式上线建议改为 `validate`）。

### 依赖说明

- `spring-boot-starter-webmvc` / `-websocket` / `-data-jpa` / `-restclient`
- `org.xerial:sqlite-jdbc` + `org.hibernate.orm:hibernate-community-dialects`：dev/test 使用 SQLite
- `org.postgresql:postgresql`：prod 使用 PostgreSQL

测试使用 H2 内存库（`src/test/resources/application-test.yml`），无需外部数据库。

### 代码结构

```
src/main/java/ember/server/
├── EmberServerApplication.java
├── common/
│   ├── api/ApiResponse.java              # 统一响应 {code, message, data}
│   ├── exception/                        # BusinessException / ResourceNotFoundException / GlobalExceptionHandler
│   └── persistence/BaseEntity.java       # 自增主键 + createdAt/updatedAt 审计字段
├── config/                               # WebConfig(CORS)、JpaConfig(审计)
└── system/                               # HealthController：GET /api/health
```

新增业务模块时按 `feature/<模块>/{controller,service,repository,entity,dto}` 组织在同一基包下，
异常直接抛 `BusinessException` / `ResourceNotFoundException`，由全局处理器统一转换为 `ApiResponse`。

### 接口约定

所有接口返回统一结构：

```json
{ "code": 0, "message": "ok", "data": { } }
```

`code` 为 0 表示成功；非 0 为业务错误码（HTTP 状态码同步反映错误类型）。

| 方法 | 路径            | 说明                         |
| ---- | --------------- | ---------------------------- |
| GET  | `/api/health` | 服务健康检查，客户端首页调用 |
