# Activity 模块详解

Activity 是 Android 应用的页面控制器，类似于 Web 开发中的 Controller。LabNex 共有 **26 个 Activity**
，每个对应一个独立的功能页面。

---

## 一、Activity 继承体系

```
AppCompatActivity (Android SDK)
    └── BaseActivity (项目基类)
        ├── SignInActivity
        ├── MainActivity
        ├── ProjectsActivity
        ├── IssuesActivity
        ├── MergeRequestsActivity
        ├── CommitsActivity
        ├── FileViewActivity
        ├── ... (其他 20+ Activity)
```

---

## 二、BaseActivity — 所有 Activity 的基类

**文件位置**：`app/src/main/java/com/labnex/app/activities/BaseActivity.java`

BaseActivity 承担了所有公共功能的封装：

### 2.1 核心职责

| 职责                    | 实现                                   |
|-----------------------|--------------------------------------|
| **主题管理**              | 根据用户设置动态切换暗黑/亮色/动态色彩主题               |
| **语言切换**              | 支持多语言，通过 `attachBaseContext` 注入本地化配置 |
| **生物识别锁**             | `onResume()` 时检测是否需要弹出指纹/面部解锁        |
| **账户访问**              | 提供 `getAccount()` 获取当前活跃账户上下文        |
| **SharedPreferences** | 初始化 `sharedPrefDB` 单例                |

### 2.2 主题切换代码解析

```java
@Override
public void onCreate(Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);
    // 根据用户设置选择主题
    switch (Integer.parseInt(AppSettingsInit.getSettingsValue(...))) {
        case 0: setTheme(R.style.AppThemeDark); break;
        case 1: setTheme(R.style.AppThemeLight); break;
        case 2: setTheme(R.style.AppTheme); break;
        case 3: setTheme(R.style.AppThemeDynamicColors); break;
    }
}
```

> **学习点**：Android 主题必须在 `setContentView()` 之前设置，因此放在 `onCreate` 最开始。

### 2.3 生物识别锁

```java
@Override
public void onResume() {
    super.onResume();
    if (支持生物识别 && 用户开启了生物识别锁 && 未在当前生命周期解锁过) {
        启动 BiometricLockActivity;
    }
}
```

> **学习点**：利用 `onResume` 生命周期实现应用切回时的安全验证。

---

## 三、关键 Activity 分析

### 3.1 SignInActivity — 登录入口

**功能**：GitLab 实例登录

| 特性   | 说明                                          |
|------|---------------------------------------------|
| 登录方式 | Personal Access Token                       |
| 流程   | 输入实例 URL + Token → 验证 Token → 获取用户信息 → 保存账户 |
| 多账户  | 支持添加多个 GitLab 实例账户                          |
| 技术点  | `CheckAuthorizationStatus` 异步验证、Room 持久化    |

**代码结构要点**：

- 使用 `MaterialButton` 和 `TextInputLayout` 构建表单
- 异步调用 GitLab API 验证 Token 有效性
- 成功后通过 `UserAccountsApi` 写入数据库

---

### 3.2 MainActivity — 主界面

**功能**：应用主入口，承载底部导航和 Fragment 切换

| 组件   | 说明                                                                 |
|------|--------------------------------------------------------------------|
| 导航方式 | BottomNavigationView                                               |
| 页面结构 | HomeFragment / ExploreFragment / ActivitiesFragment / TodoFragment |
| 数据传递 | 通过 ViewModel 或 Intent 传递账户信息                                       |

---

### 3.3 ProjectDetailActivity — 项目详情

**文件大小**：28.9 KB（最大的 Activity 之一）

**功能**：展示单个项目的完整信息

| 模块                     | 内容                            |
|------------------------|-------------------------------|
| 项目信息                   | 名称、描述、星标数、Fork 数、语言统计         |
| 代码浏览                   | 进入 FilesBrowserActivity 浏览文件树 |
| Issues                 | 查看项目 Issue 列表                 |
| Merge Requests         | 查看项目 MR 列表                    |
| Releases               | 查看发布版本                        |
| Wikis                  | 查看 Wiki 页面                    |
| Members                | 查看项目成员                        |
| Labels/Milestones/Tags | 项目管理属性                        |

**技术特点**：

- 大量使用 `ViewPager2` + `TabLayout` 组织子页面
- 通过 `ProjectsContext` 传递项目上下文
- 使用 `BottomSheet` 进行快捷操作

---

### 3.4 MergeRequestDetailActivity — MR 详情

**文件大小**：31.2 KB（最大的 Activity）

**功能**：合并请求的完整生命周期管理

| 功能             | 说明                          |
|----------------|-----------------------------|
| MR 信息          | 标题、描述、作者、状态、分支信息            |
| 审批             | 查看审批规则、执行 Approve/Unapprove |
| Commits        | 查看关联的提交记录                   |
| Changes (Diff) | 查看代码变更差异                    |
| Notes          | 评论和讨论                       |
| 合并操作           | 执行 Merge                    |

**技术特点**：

- Diff 展示使用 `CommitDiffsAdapter` + `DiffParser`
- 支持 Markdown 渲染（MR 描述）
- 状态管理复杂（Opened/Closed/Merged）

---

### 3.5 IssueDetailActivity — Issue 详情

**功能**：Issue 的查看和交互

| 功能       | 说明                |
|----------|-------------------|
| Issue 信息 | 标题、描述、状态、标签、里程碑   |
| 状态变更     | Open/Close/Reopen |
| 评论       | 查看和添加评论           |
| 标签管理     | 动态添加/移除标签         |

---

### 3.6 FileViewActivity — 文件查看

**功能**：代码文件内容展示

| 特性   | 说明                                         |
|------|--------------------------------------------|
| 代码高亮 | 通过 `SyntaxHighlightedArea` + `CodeView` 实现 |
| 字体切换 | 支持自定义代码字体（Hack Regular）                    |
| 文件操作 | 查看 Raw 内容、分享、复制                            |
| 图片预览 | 图片文件使用 `PhotoView` 展示                      |

---

### 3.7 CodeEditorActivity — 代码编辑

**功能**：在线编辑代码文件

| 特性   | 说明             |
|------|----------------|
| 语法高亮 | 支持 15+ 种编程语言   |
| 主题   | 支持多种代码编辑器主题    |
| 编辑操作 | 创建文件、编辑文件、提交更改 |
| 分支选择 | 可选择目标分支        |

---

### 3.8 DeepLinksActivity — 深度链接处理

**功能**：处理外部 GitLab URL 跳转

**技术点**：

- 通过 `AndroidManifest.xml` 注册 `intent-filter`
- 解析 GitLab Web URL，映射到对应 Activity
- 支持项目、Issue、MR、文件等链接类型

---

## 四、Activity 间的数据传递

### 4.1 Intent 传参（常规方式）

```java
Intent intent = new Intent(context, IssueDetailActivity.class);
intent.putExtra("projectId", projectId);
intent.putExtra("issueIid", issueIid);
startActivity(intent);
```

### 4.2 全局账户上下文（项目特有方式）

由于所有 Activity 继承 `BaseActivity`，通过 `getAccount()` 即可获取当前账户：

```java
// 在任何 Activity 中获取当前账户
AccountContext account = getAccount();
String token = account.getAuthorization();
String url = account.getAccount().getInstanceUrl();
```

> **设计优点**：避免每个页面都传递账户信息，通过 Application 级状态管理。

---

## 五、生命周期管理要点

| 生命周期方法                | 用途                |
|-----------------------|-------------------|
| `onCreate()`          | 初始化主题、绑定视图、加载初始数据 |
| `onResume()`          | 生物识别锁检测、数据刷新      |
| `attachBaseContext()` | 注入本地化配置（语言切换）     |

---

## 六、学习要点总结

对于 Java 后端开发者：

1. **Activity ≈ Controller**：但生命周期由系统管理，需理解 `onCreate`/`onResume`/`onDestroy`
2. **Context 概念**：Android 中无处不在的上下文对象，用于访问系统资源和服务
3. **UI 线程约束**：网络请求必须在子线程，UI 更新必须在主线程（Retrofit 已自动处理）
4. **Intent 机制**：类似于 HTTP 请求，用于页面跳转和数据传递
5. **资源分离**：布局(XML)、样式(theme)、字符串(strings) 与代码分离
