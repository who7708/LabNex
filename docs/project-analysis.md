# LabNex 项目分析文档

## 1. 项目概述

**LabNex** 是一款开源的 Android 客户端应用，用于连接和管理 GitLab 实例（支持 GitLab.com 及自建实例）。应用采用 GPLv3 许可证，支持多账户管理、项目浏览、Issue 跟踪、合并请求处理等完整的 GitLab 工作流。

| 属性 | 值 |
|------|-----|
| 应用包名 | `com.labnex.app` |
| 当前版本 | `8.0.0-dev` (versionCode: 795) |
| 最低 SDK | 26 (Android 8.0) |
| 目标/编译 SDK | 36 |
| 编程语言 | Java |
| 构建工具 | Gradle (AGP 9.0.0) |
| 许可证 | GPLv3 |

---

## 2. 技术栈分析

### 2.1 Android 官方组件

| 库 | 版本 | 用途 |
|-----|------|------|
| AndroidX AppCompat | 1.7.1 | 向后兼容支持 |
| AndroidX Fragment | 1.8.9 | Fragment 管理 |
| AndroidX Navigation | 2.9.6 | 导航组件 |
| AndroidX Lifecycle | 2.10.0 | ViewModel / LiveData |
| AndroidX Room | 2.8.4 | 本地数据库 |
| AndroidX Biometric | 1.1.0 | 生物识别认证 |
| AndroidX Browser | 1.9.0 | 内置浏览器 |
| AndroidX SplashScreen | 1.2.0 | 启动屏 |
| Material Components | 1.13.0 | Material Design 组件 |
| Material3 | 1.4.0 | Material You 动态主题 |
| ViewPager2 | 1.1.0 | 页面滑动切换 |
| SwipeRefreshLayout | 1.2.0 | 下拉刷新 |

### 2.2 网络与数据

| 库 | 版本 | 用途 |
|-----|------|------|
| Retrofit2 | 3.0.0 | REST API 客户端 |
| OkHttp3 | 5.3.2 | HTTP 客户端 |
| Gson | 2.13.2 | JSON 序列化/反序列化 |
| Glide | 5.0.5 | 图片加载与缓存 |

### 2.3 文本渲染与 Markdown

| 库 | 版本 | 用途 |
|-----|------|------|
| Markwon (core + 扩展) | 4.6.2 | Markdown 渲染 |
| Markwon LaTeX 扩展 | 4.6.2 | 数学公式支持 |
| Markwon 表格扩展 | 4.6.2 | 表格渲染 |
| Markwon 任务列表扩展 | 4.6.2 | GitHub 风格任务列表 |
| Markwon HTML | 4.6.2 | HTML 标签支持 |
| Markwon Linkify | 4.6.2 | 自动链接识别 |

### 2.4 其他第三方库

| 库 | 版本 | 用途 |
|-----|------|------|
| PrettyTime | 5.0.8.Final | 相对时间格式化 |
| ColorPickerView | 2.4.0 | 颜色选择器 |
| CodeView | 1.3.9 | 代码高亮显示 |
| PhotoView | 2.3.0 | 图片手势缩放 |
| AndroidSVG | 1.4 | SVG 渲染 |
| Android-Gif-Drawable | 1.2.30 | GIF 动画支持 |
| Emoji-Java | 5.1.2 | Emoji 处理 |
| Commons IO | 2.19.0 | IO 工具类 |
| Commons Lang3 | 3.20.0 | 字符串/集合工具 |
| Stormpot | 2.4.2 | 对象池 |
| URLBuilder | 2.0.9 | URL 构建 |

---

## 3. 项目架构

LabNex 采用经典的 **MVC/MVVM 混合架构**，以 Activity + Fragment 为核心，结合 ViewModel 与 LiveData 实现数据驱动 UI。

```
┌─────────────────────────────────────────────────────────────┐
│                        UI 层                                 │
│  ┌─────────────┐  ┌─────────────┐  ┌─────────────────────┐  │
│  │  Activities │  │  Fragments  │  │  BottomSheets       │  │
│  │  (26)       │  │  (5)        │  │  (18)               │  │
│  └──────┬──────┘  └──────┬──────┘  └──────────┬──────────┘  │
│         │                │                     │             │
│  ┌──────┴────────────────┴─────────────────────┴──────────┐ │
│  │                     Adapters (24)                       │ │
│  └─────────────────────────────────────────────────────────┘ │
├─────────────────────────────────────────────────────────────┤
│                      业务逻辑层                               │
│  ┌─────────────────┐  ┌─────────────────────────────────┐   │
│  │   ViewModels    │  │         Helpers / Utils         │   │
│  │     (20)        │  │    (Markdown, DiffParser, ...)  │   │
│  └─────────────────┘  └─────────────────────────────────┘   │
├─────────────────────────────────────────────────────────────┤
│                       数据层                                 │
│  ┌─────────────┐  ┌─────────────┐  ┌─────────────────────┐  │
│  │  API Client │  │    Room     │  │    SharedPrefDB     │  │
│  │  (Retrofit) │  │  (Database) │  │  (Key-Value Store)  │  │
│  └─────────────┘  └─────────────┘  └─────────────────────┘  │
├─────────────────────────────────────────────────────────────┤
│                      模型层                                  │
│  ┌─────────────────────────────────────────────────────────┐│
│  │              Data Models (24 个包, 100+)                ││
│  └─────────────────────────────────────────────────────────┘│
└─────────────────────────────────────────────────────────────┘
```

---

## 4. 模块结构详解

### 4.1 Activities (26 个)

| Activity | 功能说明 |
|----------|----------|
| `MainActivity` | 主入口，底部导航管理 4 个 Fragment |
| `SignInActivity` | 用户登录/添加账户 |
| `AppSettingsActivity` | 应用全局设置 |
| `BiometricLockActivity` | 生物识别锁屏 |
| `BaseActivity` | 所有 Activity 的基类，处理主题/语言/生物识别 |
| `ProjectsActivity` | 项目列表 |
| `ProjectDetailActivity` | 项目详情 |
| `CreateProjectActivity` | 创建新项目 |
| `GroupsActivity` | 群组列表 |
| `GroupDetailActivity` | 群组详情 |
| `IssuesActivity` | Issue 列表 |
| `IssueDetailActivity` | Issue 详情 |
| `CreateIssueActivity` | 创建 Issue |
| `MergeRequestsActivity` | 合并请求列表 |
| `MergeRequestDetailActivity` | 合并请求详情 |
| `CreateMergeRequestActivity` | 创建合并请求 |
| `CommitsActivity` | 提交记录列表 |
| `FilesBrowserActivity` | 文件浏览器 |
| `FileViewActivity` | 文件查看 |
| `CreateFileActivity` | 创建/编辑文件 |
| `CodeEditorActivity` | 代码编辑器 |
| `SnippetsActivity` | 代码片段列表 |
| `SnippetDetailActivity` | 代码片段详情 |
| `NotesActivity` | 笔记/评论 |
| `ProfileActivity` | 用户资料 |
| `DeepLinksActivity` | 自定义 URL Scheme 处理 (`labnex://`) |

### 4.2 Fragments (5 个)

| Fragment | 功能说明 |
|----------|----------|
| `HomeFragment` | 首页仪表盘 |
| `ActivitiesFragment` | 活动流 |
| `ExploreFragment` | 探索/搜索 |
| `TodoFragment` | 待办事项 |
| `SnippetFileFragment` | 代码片段文件展示 |

### 4.3 ViewModels (20 个)

每个 ViewModel 对应一个主要数据列表，负责：
- 数据分页加载
- LiveData 数据暴露
- 业务逻辑处理

覆盖范围：Activities、Branches、Commits、Issues、MergeRequests、Projects、Groups、Releases、Snippets、Todos、Wikis、Files、Labels、Members、Milestones、Tags、Stars、Explore 等。

### 4.4 Adapters (24 个)

RecyclerView Adapter 列表，每个对应一种数据类型的列表展示。

### 4.5 BottomSheets (18 个)

用于执行操作的底部弹窗，如：分支选择、评论、标签操作、里程碑操作、成员管理、发布管理等。

### 4.6 数据模型 (24 个包)

| 包名 | 模型数量 | 说明 |
|------|----------|------|
| `approvals` | 2 | 合并请求审批 |
| `branches` | 2 | 分支信息 |
| `commits` | 2 | 提交记录与 Diff |
| `events` | 3 | 活动事件 |
| `groups` | 3 | 群组 |
| `issues` | 7 | Issue 及 CRUD 模型 |
| `labels` | 2 | 标签 |
| `merge_requests` | 6 | 合并请求 |
| `notes` | 3 | 笔记/评论 |
| `projects` | 5 | 项目信息 |
| `release` | 7 | 发布版本 |
| `repository` | 2 | 仓库文件/树 |
| `snippets` | 4 | 代码片段 |
| `user/users` | 3 | 用户信息 |
| `wikis` | 2 | Wiki 页面 |
| ... | ... | 其他辅助模型 |

---

## 5. 核心功能分析

### 5.1 多账户管理

- 基于 Room 数据库的 `UserAccount` 实体存储
- 支持多个 GitLab 实例同时登录
- 通过 `AccountContext` 管理当前活动账户
- `CoreApplication` 持有全局账户状态
- 账户切换时自动更新 Retrofit 客户端

### 5.2 GitLab API 集成

`ApiInterface` 定义了约 **70+ 个 API 端点**，覆盖：

| 模块 | 端点数量 | 支持操作 |
|------|----------|----------|
| 用户 | 4 | 获取用户信息、搜索用户、Token 信息 |
| 项目 | 15+ | CRUD、Star、Fork、分支、文件、语言统计 |
| 群组 | 8+ | 列表、详情、子组、成员、Issue、MR |
| Issue | 7 | 列表、详情、创建、更新、评论 |
| 合并请求 | 10+ | 列表、详情、创建、合并、审批、评论、提交 |
| 仓库文件 | 5 | 浏览、读取、创建、更新、删除 |
| 标签 | 6 | 项目/群组标签 CRUD |
| 里程碑 | 3 | 列表、创建、删除 |
| 发布 | 2 | 列表、删除 |
| Wiki | 4 | 列表、创建、更新、删除 |
| 代码片段 | 5 | 列表、详情、创建、删除、文件内容 |
| 搜索 | 4 | 项目、Issue、MR、用户搜索 |
| Todo | 3 | 列表、标记完成、全部完成 |
| 模板 | 2 | 获取模板列表和内容 |

### 5.3 网络层设计

`RetrofitClient` 关键特性：
- **单例缓存**：按 `token@url` 作为 key 缓存 ApiInterface/WebInterface 实例
- **离线缓存**：OkHttp Cache + 自定义 Interceptor，离线时支持 30 天缓存
- **在线缓存**：响应头设置 max-age=60 秒
- **认证拦截器**：`ApiKeyAuth` 自动附加 `Authorization` Header
- **双接口模式**：`ApiInterface`（完整 API）和 `WebInterface`（特殊 Web 请求）

### 5.4 本地数据层

**Room 数据库**：
- `UserAccount` - 账户信息
- `AppSettings` - 应用设置
- `Projects` - 项目缓存
- `Notes` - 笔记缓存

**SharedPreferences 封装 (`SharedPrefDB`)**：
- 当前活跃账户 ID
- 主题设置
- 语言设置
- 生物识别开关
- 首页默认屏幕

### 5.5 Markdown 渲染

`Markdown` Helper 类整合了 Markwon 库，支持：
- 标准 Markdown 语法
- LaTeX 数学公式
- 表格
- 任务列表
- HTML 标签
- 自动链接
- 图片加载（Glide 集成）
- 代码高亮

### 5.6 代码查看与编辑

- `CodeEditorActivity` 提供代码编辑功能
- `SyntaxHighlightedArea` 提供语法高亮
- `DiffParser` 解析 Git Diff 格式并渲染
- 支持 `codeview` 库进行代码展示
- 文件类型识别系统（`Utils.FileType`）：图片、音频、视频、文档、可执行文件、文本、字体、密钥库等

### 5.7 安全特性

- **生物识别锁**：基于 AndroidX Biometric，支持指纹/面部识别
- **Token 管理**：Personal Access Token 认证
- **Token 过期检测**：启动时检查 Token 有效性
- **Base64 编码**：文件内容传输使用 Base64

### 5.8 主题与国际化

- **4 种主题模式**：Dark、Light、System Default、Dynamic Colors (Material You)
- **多语言支持**：德语、西班牙语、法语、俄语、简体中文、繁体中文
- **动态语言切换**：`Utils.setLocale()` 运行时切换

---

## 6. 构建配置分析

### 6.1 Product Flavors

| Flavor | Application ID | 说明 |
|--------|----------------|------|
| `free` | `com.labnex.app.free` | 免费版 |
| `premium` | `com.labnex.app.premium` | 付费版 |

### 6.2 代码质量工具

**Spotless** (8.2.0)：
- Google Java Format (AOSP 风格)
- 自动导入排序
- 移除未使用导入
- 前导空格转 Tab
- 注解格式化

### 6.3 仓库配置

使用阿里云镜像加速：
- `maven.aliyun.com/repository/google`
- `maven.aliyun.com/repository/public`
- `maven.aliyun.com/repository/gradle-plugin`
- Google Maven
- Maven Central
- JitPack

---

## 7. 权限说明

| 权限 | 用途 |
|------|------|
| `INTERNET` | 访问 GitLab API |
| `ACCESS_NETWORK_STATE` | 网络状态检测 |
| `ACCESS_DOWNLOAD_MANAGER` | 文件下载 |
| `POST_NOTIFICATIONS` | 下载通知 |

---

## 8. 自定义 URL Scheme

应用支持 `labnex://` 自定义协议，可深度链接打开：
- Issues
- Merge Requests
- Projects

配合第三方应用（如 URL Check）可实现 GitLab 链接一键跳转。

---

## 9. 关键类依赖关系

```
CoreApplication
    ├── AccountContext (当前账户)
    ├── SharedPrefDB (配置存储)
    └── AppSettingsInit (默认设置初始化)

BaseActivity
    ├── 主题切换 (AppSettingsInit.APP_THEME_KEY)
    ├── 语言切换 (Utils.setLocale)
    ├── 生物识别检查 (BiometricLockActivity)
    └── getAccount() → CoreApplication.currentAccount

MainActivity
    ├── HomeFragment
    ├── ActivitiesFragment
    ├── ExploreFragment
    └── TodoFragment

RetrofitClient
    ├── ApiInterface (GitLab REST API)
    ├── WebInterface (特殊 Web 请求)
    └── ApiKeyAuth (Header 认证拦截器)

BaseApi (Room Database)
    ├── UserAccountsApi
    ├── AppSettingsApi
    ├── ProjectsApi
    └── NotesApi
```

---

## 10. 总结

LabNex 是一个架构清晰、功能完整的 GitLab Android 客户端：

**优势：**
- 完整的 GitLab API 覆盖，支持项目、Issue、MR、Wiki、Snippet 等核心工作流
- 多账户支持，适合管理多个 GitLab 实例
- Material Design 3 + Dynamic Colors 现代 UI
- 离线缓存机制提升用户体验
- 完善的 Markdown 和代码查看支持
- 生物识别安全保护
- 多语言国际化

**架构特点：**
- 采用经典 Android 架构，适合 Java 开发者理解和维护
- Room + Retrofit + ViewModel + LiveData 标准技术栈
- Spotless 保证代码风格一致性
- 清晰的包结构和职责分离

**技术债务/注意点：**
- 源码兼容性 Java 17，目标兼容性 Java 21，需要较新的 JDK
- AGP 9.0.0 为预览版/较新版本
- 部分依赖使用了较新的 Retrofit 3.0.0 和 OkHttp 5.3.2
- 代码中混合使用了回调模式（Callback），未全面采用协程/RxJava
