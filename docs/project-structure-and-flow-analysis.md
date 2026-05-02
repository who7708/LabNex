# LabNex 项目结构与流程分析文档

## 1. 项目整体结构

```
LabNex/
├── app/src/main/java/com/labnex/app/
│   ├── activities/          # 26 个 Activity — UI 控制器
│   ├── adapters/            # 24 个 RecyclerView Adapter
│   ├── bottomsheets/        # 18 个 BottomSheet Dialog
│   ├── clients/             # Retrofit 客户端
│   ├── contexts/            # 5 个业务上下文对象
│   ├── core/                # Application 核心类
│   ├── database/            # Room 数据库层
│   │   ├── api/             # 数据库操作 API（5 个）
│   │   ├── dao/             # Room DAO（4 个）
│   │   ├── db/              # Database 实例
│   │   └── models/          # 本地实体模型（4 个）
│   ├── fragments/           # 5 个 Fragment
│   ├── helpers/             # 工具类（15+ 个）
│   ├── interfaces/          # Retrofit 接口定义
│   ├── models/              # 远程 API 数据模型（24 个包）
│   ├── notifications/       # 通知相关
│   ├── viewmodels/          # 20 个 ViewModel
│   └── views/               # 自定义视图
├── res/
│   ├── layout/              # 106 个布局文件
│   ├── drawable/            # 177+ 个图标资源
│   ├── menu/                # 4 个菜单
│   ├── navigation/          # 底部导航配置
│   └── values/              # 字符串、颜色、主题等
```

---

## 2. 应用启动流程

```
┌─────────────────────────────────────────────────────────────────────────────┐
│                              应用启动流程                                    │
├─────────────────────────────────────────────────────────────────────────────┤
│                                                                             │
│  1. Android 系统启动                                                        │
│        │                                                                    │
│        ▼                                                                    │
│  2. CoreApplication.onCreate()                                              │
│        ├── 初始化 SharedPrefDB（键值存储）                                  │
│        ├── 恢复当前活跃账户（currentActiveAccountId）                       │
│        ├── AccountContext.fromId() 加载账户上下文                           │
│        └── AppSettingsInit.initDefaultSettings() 初始化默认设置             │
│        │                                                                    │
│        ▼                                                                    │
│  3. MainActivity（LAUNCHER）                                                │
│        ├── BaseActivity.onCreate()                                          │
│        │   └── 应用主题 / 语言 / 生物识别检查                               │
│        ├── 检查本地账户数量                                                 │
│        │   ├── 无账户 ──→ 跳转 SignInActivity                               │
│        │   └── 有账户 ──→ 继续初始化                                        │
│        ├── CheckAuthorizationStatus.checkTokenExpiryWarning()               │
│        ├── checkPersonalAccessToken()（调用 /personal_access_tokens/self）  │
│        ├── gitlabVersion()（调用 /metadata 获取版本并更新 DB）              │
│        └── 初始化 4 个 Fragment 并加载默认首页                              │
│                                                                             │
└─────────────────────────────────────────────────────────────────────────────┘
```

### 2.1 BaseActivity 基类职责

所有 Activity 继承 `BaseActivity`，它负责：

| 职责 | 实现 |
|------|------|
| **主题切换** | 根据 `APP_THEME_KEY` 设置 4 种主题：Dark/Light/System/DynamicColors |
| **语言切换** | `attachBaseContext()` 中调用 `Utils.setLocale()` 动态切换 |
| **生物识别锁** | `onResume()` 检查生物识别状态，需要时启动 `BiometricLockActivity` |
| **账户获取** | `getAccount()` 返回 `CoreApplication.currentAccount` |

---

## 3. 用户认证与登录流程

```
┌─────────────────────────────────────────────────────────────────────────────┐
│                              登录流程                                        │
├─────────────────────────────────────────────────────────────────────────────┤
│                                                                             │
│  SignInActivity                                                             │
│       │                                                                     │
│       ▼                                                                     │
│  1. 用户输入实例 URL + Personal Access Token                                │
│       │                                                                     │
│       ▼                                                                     │
│  2. 输入校验（空值、格式、空格、URL 合法性）                                │
│       │                                                                     │
│       ▼                                                                     │
│  3. 构建 API Base URL: https://<url>/api/v4/                                │
│       │                                                                     │
│       ▼                                                                     │
│  4. versionCheck(token)                                                     │
│       ├── 调用 GET /metadata（带 Bearer Token）                             │
│       ├── 解析 GitLab 版本号                                                │
│       ├── 版本校验：16.6 <= version <= 19.0                                 │
│       │   ├── 版本过低 ──→ 弹窗警告（仍可继续）                             │
│       │   ├── 版本过高 ──→ Snackbar 提示（仍可继续）                        │
│       │   └── 正常版本 ──→ 继续                                             │
│       │                                                                     │
│       ▼                                                                     │
│  5. getTokenExpiry(token)                                                   │
│       ├── 调用 GET /personal_access_tokens/self                             │
│       └── 获取 Token 过期时间                                               │
│       │                                                                     │
│       ▼                                                                     │
│  6. setupAccount(token)                                                     │
│       ├── 调用 GET /user 获取当前用户信息                                   │
│       ├── 检查账户是否已存在（accountName = username@instanceUrl）          │
│       ├── 不存在 ──→ UserAccountsApi.createNewAccount() 插入 Room DB        │
│       ├── 存在 ──→ 更新现有账户 Token                                       │
│       ├── Utils.switchToAccount() 切换为当前活跃账户                        │
│       └── 跳转 MainActivity                                                 │
│                                                                             │
└─────────────────────────────────────────────────────────────────────────────┘
```

### 3.1 多账户管理流程

```
CoreApplication
    └── currentAccount: AccountContext
            ├── UserAccount (Room DB 实体)
            │       ├── accountId (主键)
            │       ├── instanceUrl (GitLab 实例地址)
            │       ├── token (Personal Access Token)
            │       ├── serverVersion (GitLab 版本)
            │       └── ...
            ├── getAuthorization() → "Bearer " + token
            └── getServerVersion() → Version 对象
```

**账户切换**：
1. `Utils.switchToAccount(context, userAccount)`
2. → `CoreApplication.switchToAccount()`
3. → 更新 `currentAccount` + 写入 `SharedPrefDB.currentActiveAccountId`
4. → 下次启动自动恢复该账户

---

## 4. 主界面导航结构

### 4.1 MainActivity — 底部导航托管 4 个 Fragment

```
┌─────────────────────────────────────────────────────────────┐
│                         MainActivity                         │
│  ┌─────────────────────────────────────────────────────────┐│
│  │                    Fragment 容器区                       ││
│  │  ┌─────────────┐ ┌─────────────┐ ┌─────────────┐      ││
│  │  │ HomeFragment│ │Activities   │ │ Explore     │ ...  ││
│  │  │  (首页)     │ │Fragment     │ │Fragment     │      ││
│  │  │             │ │(活动流)     │ │(探索)       │      ││
│  │  └─────────────┘ └─────────────┘ └─────────────┘      ││
│  └─────────────────────────────────────────────────────────┘│
│  ┌─────────┬─────────┬─────────┬─────────┐                 │
│  │  🏠 首页 │ 📋 活动 │ 🔍 探索 │ ✅ 待办 │  BottomNav    │
│  └─────────┴─────────┴─────────┴─────────┘                 │
└─────────────────────────────────────────────────────────────┘
```

| Fragment | 功能 | 数据来源 |
|----------|------|----------|
| `HomeFragment` | 用户仪表盘：头像、快捷入口、最近访问项目、Todo 列表、广播消息 | API + Room DB |
| `ActivitiesFragment` | 活动流（Events） | API |
| `ExploreFragment` | 搜索项目/Issue/MR/用户 | API |
| `TodoFragment` | 待办事项列表 | API |

### 4.2 Fragment 切换机制

```java
// MainActivity 使用 show/hide 而非 replace
FragmentTransaction transaction = getSupportFragmentManager().beginTransaction();
if (fragment.isAdded()) {
    transaction.show(fragment);
} else {
    transaction.add(R.id.nav_host_fragment_activity_main, fragment);
}
// 隐藏其他 Fragment
for (Fragment frag : getSupportFragmentManager().getFragments()) {
    if (frag != fragment) transaction.hide(frag);
}
transaction.commit();
```

**特点**：Fragment 实例常驻内存，切换时保留状态。

---

## 5. 核心数据流架构

### 5.1 网络请求数据流

```
┌─────────────┐     ┌─────────────┐     ┌─────────────────┐     ┌─────────────┐
│   Activity  │────▶│  ViewModel  │────▶│  RetrofitClient │────▶│ GitLab API  │
│  /Fragment  │◀────│  (LiveData) │◀────│   (ApiInterface)│◀────│   (v4)      │
└─────────────┘     └─────────────┘     └─────────────────┘     └─────────────┘
       │                                        │
       │         ┌─────────────────┐            │
       └────────▶│   OkHttp Cache  │◀───────────┘
                 │  (离线缓存 30天) │
                 └─────────────────┘
```

**RetrofitClient 设计**：
- 单例缓存：以 `token@url` 作为 key 缓存 `ApiInterface` 实例
- 支持多账户：不同账户拥有独立的 Retrofit 实例
- 离线缓存：无网络时使用缓存数据（max-stale = 30 天）
- 认证拦截器：自动附加 `Authorization: Bearer <token>` Header

### 5.2 本地数据持久化流

```
┌─────────────┐     ┌─────────────┐     ┌─────────────┐     ┌─────────────┐
│   Activity  │────▶│   BaseApi   │────▶│  Room DAO   │────▶│  SQLite DB  │
│  /Fragment  │◀────│  (单例模式) │◀────│  (异步操作) │◀────│  (labnex)   │
└─────────────┘     └─────────────┘     └─────────────┘     └─────────────┘
                           │
                    ┌──────┴──────┐
                    ▼             ▼
            ┌──────────┐  ┌──────────┐
            │SharedPref│  │ LiveData │
            │   DB     │  │(可观察)  │
            └──────────┘  └──────────┘
```

**BaseApi 单例工厂**：
```java
BaseApi.getInstance(context, UserAccountsApi.class)
BaseApi.getInstance(context, ProjectsApi.class)
BaseApi.getInstance(context, AppSettingsApi.class)
BaseApi.getInstance(context, NotesApi.class)
```

### 5.3 Room 数据库结构

```
LabNexDatabase (version = 1, name = "labnex")
├── UserAccount (userAccounts 表)
│       ├── accountId (PK, autoGenerate)
│       ├── accountName, instanceUrl, userName, token
│       ├── serverVersion, tokenExpiry, userId
│       └── maxResponseItems, defaultPagingNumber
├── Projects (projects 表)
│       ├── projectAutoId (PK)
│       ├── projectAccountId, projectId, projectName, projectPath
│       └── mostVisited (访问计数)
├── Notes (notes 表)
│       └── 笔记缓存
└── AppSettings (appSettings 表)
        ├── settingId (PK)
        ├── settingKey, settingValue, defaultValue
```

---

## 6. 核心业务模块交互流程

### 6.1 项目详情页流程

```
ProjectDetailActivity
       │
       ├── 接收 ProjectsContext（通过 Intent Serializable）
       │
       ├── 展示项目基础信息（名称、描述、Star 数等）
       │
       ├── 加载 README（调用 /projects/{id}/repository/files/README.md）
       │
       ├── 加载语言统计（调用 /projects/{id}/languages）
       │
       └── 提供 9 个功能入口：
               │
               ├── 文件浏览 ──→ FilesBrowserActivity
               ├── 提交记录 ──→ CommitsActivity
               ├── Issues ──→ IssuesActivity
               ├── 合并请求 ──→ MergeRequestsActivity
               ├── Releases ──→ ProjectReleasesBottomSheet
               ├── Tags ──→ ProjectTagsBottomSheet
               ├── Labels ──→ ProjectLabelsBottomSheet
               ├── Milestones ──→ ProjectMilestonesBottomSheet
               ├── Members ──→ ProjectMembersBottomSheet
               └── Wiki ──→ ProjectWikisBottomSheet
```

### 6.2 Issue 详情页交互

```
IssueDetailActivity
       │
       ├── 接收 IssueContext（projectId + issueIid）
       │
       ├── 调用 GET /projects/{id}/issues/{iid} 获取详情
       │
       ├── Markdown 渲染描述内容
       │
       ├── 显示标签（LabelStylingHelper 着色）
       │
       ├── 调用 GET /projects/{id}/issues/{iid}/notes 加载评论
       │
       └── 底部操作栏：
               ├── 关闭/重新打开 Issue
               ├── 添加评论 ──→ CommentOnIssueBottomSheet
               └── 编辑 Issue ──→ 更新 API 调用
```

### 6.3 合并请求详情页交互

```
MergeRequestDetailActivity
       │
       ├── 接收 MergeRequestContext
       │
       ├── 调用 GET /projects/{id}/merge_requests/{iid} 获取详情
       │
       ├── 显示 MR 状态（detailed_merge_status）
       │
       ├── 调用 GET /projects/{id}/merge_requests/{iid}/commits
       │
       ├── 调用 GET /projects/{id}/merge_requests/{iid}/notes 加载评论
       │
       ├── 调用 GET /projects/{id}/merge_requests/{iid}/approvals
       │
       └── 底部操作栏：
               ├── 合并 MR（调用 PUT /merge）
               ├── 批准/撤销批准
               ├── 添加评论
               └── 关闭/重新打开 MR
```

### 6.4 文件浏览与代码查看

```
FilesBrowserActivity
       │
       ├── 接收 projectId + branch + path
       │
       ├── 调用 GET /projects/{id}/repository/tree 获取文件列表
       │
       ├── 文件图标识别（FileIcon / Utils.FileType）
       │
       └── 点击文件：
               │
               ├── 文本文件 ──→ FileViewActivity（代码高亮 / Markdown 渲染）
               ├── 图片文件 ──→ FileViewActivity（PhotoView 缩放）
               └── 可编辑文件 ──→ CodeEditorActivity（编辑 + 提交）
```

---

## 7. 上下文对象传递模式（Context Pattern）

LabNex 使用自定义 Context 对象在 Activity 之间传递业务数据：

| Context 类 | 用途 | 传递方式 |
|-----------|------|---------|
| `AccountContext` | 当前账户信息（Token、URL、版本） | Application 全局持有 |
| `ProjectsContext` | 项目信息（ID、名称、路径、分支） | Intent Serializable |
| `IssueContext` | Issue 信息（projectId、issueIid） | Intent Serializable |
| `MergeRequestContext` | MR 信息（projectId、mrIid） | Intent Serializable |
| `GroupsContext` | 群组信息 | Intent Serializable |

**ProjectsContext 示例**：
```java
// 发送方
ProjectsContext project = new ProjectsContext(projectsModel, context);
Intent intent = project.getIntent(context, FilesBrowserActivity.class);
startActivity(intent);

// 接收方
ProjectsContext projectsContext = ProjectsContext.fromIntent(getIntent());
int projectId = projectsContext.getProjectId();
```

---

## 8. ViewModel 数据流模式

### 8.1 标准 ViewModel 工作流

以 `ProjectsViewModel` 为例：

```
ProjectsActivity
       │
       ├── ViewModelProvider 获取 ProjectsViewModel
       │
       ├── viewModel.getProjects(ctx, source, mode, id, limit, page, activity, bottomAppBar)
       │   │
       │   └── 创建 MutableLiveData<List<Projects>>
       │   │
       │   └── RetrofitClient.getApiInterface(ctx).getProjects(limit, page)
       │       │
       │       └── 异步回调 → projectsList.postValue(response.body())
       │
       └── LiveData.observe(this, projects -> adapter.updateList(projects))
```

### 8.2 分页加载机制

```
首次加载：page = 1
       │
       ▼
下拉/上拉加载更多：page++
       │
       ▼
loadMoreProjects() ──→ 追加数据到现有 List ──→ adapter.updateList()
       │
       ▼
返回空列表 ──→ adapter.setMoreDataAvailable(false)（停止加载）
```

---

## 9. 深度链接（Deep Link）处理流程

### 9.1 自定义 URL Scheme：`labnex://`

```
外部应用打开 labnex://gitlab.com/user/project/-/issues/123
       │
       ▼
DeepLinksActivity（exported=true, singleTask）
       │
       ├── 解析 URI 获取 host（gitlab.com）
       │
       ├── 检查是否已登录（currentActiveAccountId > -1）
       │   ├── 未登录 ──→ 跳转 SignInActivity（预填 instanceUrl）
       │   └── 已登录 ──→ 继续
       │
       ├── 遍历本地账户，匹配 host
       │   ├── 无匹配 ──→ 显示"账户未找到"UI
       │   └── 有匹配 ──→ 切换账户 + processDeepLink()
       │
       └── processDeepLink() 解析路径：
               │
               ├── /user/project/-/issues/{id} ──→ IssueDetailActivity
               ├── /user/project/-/merge_requests/{id} ──→ MergeRequestDetailActivity
               └── /user/project ──→ ProjectDetailActivity
```

---

## 10. 设置与配置管理

### 10.1 应用设置初始化

```
CoreApplication.onCreate()
       │
       └── AppSettingsInit.initDefaultSettings(ctx)
               │
               ├── 主题 (APP_THEME_KEY) → 默认值 "2" (System)
               ├── 语言 (APP_LOCALE_KEY) → 默认值 "0|sys" (跟随系统)
               ├── 生物识别 (APP_BIOMETRIC_KEY) → 默认 false
               ├── 生物识别生命周期 (APP_BIOMETRIC_LIFE_CYCLE_KEY) → 默认 false
               └── 首页 (APP_HOME_SCREEN_KEY) → 默认 "0" (Home)
```

### 10.2 设置存储位置

| 设置项 | 存储位置 | 说明 |
|--------|---------|------|
| 当前账户 ID | SharedPrefDB | `currentActiveAccountId` |
| 主题/语言/生物识别 | Room DB (appSettings) | AppSettingsApi 管理 |
| 项目访问记录 | Room DB (projects) | ProjectsApi 管理（mostVisited 计数）|
| Token/账户信息 | Room DB (userAccounts) | UserAccountsApi 管理 |

---

## 11. 安全流程

### 11.1 生物识别锁

```
BaseActivity.onResume()
       │
       ├── BiometricManager.canAuthenticate() == BIOMETRIC_SUCCESS ?
       │   │
       │   ├── 生物识别开启（APP_BIOMETRIC_KEY = true）？
       │   │   │
       │   │   └── 生命周期标记未通过（APP_BIOMETRIC_LIFE_CYCLE_KEY = false）？
       │   │       │
       │   │       └── 启动 BiometricLockActivity
       │   │
       │   └── 验证通过后设置生命周期标记为 true
       │       （防止同一生命周期内重复弹窗）
```

### 11.2 Token 认证流程

```
每次 HTTP 请求
       │
       └── OkHttp Interceptor (ApiKeyAuth)
               │
               └── 自动附加 Header: Authorization: Bearer <token>
```

---

## 12. 数据备份与恢复

```
SignInActivity
       │
       ├── 导出：直接复制 SQLite 数据库文件（labnex）
       │
       └── 导入（Restore）：
               ├── 关闭数据库连接
               ├── 用 SAF（Storage Access Framework）选择备份文件
               ├── 文件通道复制覆盖本地数据库
               ├── 重新打开数据库
               ├── 读取第一个账户并切换
               └── 重启应用
```

---

## 13. 核心类依赖关系图

```
CoreApplication
    ├── AccountContext ──→ UserAccount (Room)
    └── SharedPrefDB

BaseActivity
    ├── getAccount() ──→ CoreApplication.currentAccount
    ├── Theme/Language/Biometric
    └── 被所有 Activity 继承

MainActivity
    ├── 托管 4 个 Fragment
    │       ├── HomeFragment ──→ TodoViewModel + API 调用
    │       ├── ActivitiesFragment ──→ ActivitiesViewModel
    │       ├── ExploreFragment ──→ ExploreViewModel
    │       └── TodoFragment ──→ TodoViewModel
    └── 底部导航控制

RetrofitClient
    ├── ApiInterface ──→ GitLab REST API (70+ 端点)
    └── OkHttp + Cache + Auth Interceptor

BaseApi (单例工厂)
    ├── UserAccountsApi ──→ UserAccountsDao
    ├── ProjectsApi ──→ ProjectsDao
    ├── AppSettingsApi ──→ AppSettingsDao
    └── NotesApi ──→ NotesDao
```

---

## 14. 总结

LabNex 采用经典的 **Android MVC/MVVM 混合架构**：

| 层次 | 组件 | 职责 |
|------|------|------|
| **表现层** | Activity / Fragment / BottomSheet | UI 渲染、用户交互、导航 |
| **适配层** | Adapter / ViewModel | 数据绑定、列表展示、生命周期管理 |
| **业务层** | Context / Helper / Api | 业务逻辑、数据转换、工具函数 |
| **数据层** | RetrofitClient / BaseApi | 网络请求、本地数据库、缓存 |
| **模型层** | Model (Remote + Local) | 数据结构定义 |

**架构特点**：
- 清晰的职责分离，每个模块边界明确
- 单例模式管理网络客户端和数据库 API
- Context 对象简化 Activity 间数据传递
- 离线缓存提升用户体验
- 多账户架构支持同时管理多个 GitLab 实例
