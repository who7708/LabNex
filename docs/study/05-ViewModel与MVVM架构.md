# ViewModel 与 MVVM 架构详解

ViewModel 是 Android Jetpack 架构组件的核心，在 LabNex 中承担了业务逻辑层和数据管理层的职责。项目共有
**20 个 ViewModel**，每个对应一个主要的数据列表或业务场景。

---

## 一、ViewModel 的作用

在 MVVM 架构中，ViewModel 的职责：

| 职责           | 说明                       |
|--------------|--------------------------|
| **数据持有者**    | 通过 `LiveData` 持有 UI 数据   |
| **生命周期感知**   | 自动处理配置变更（屏幕旋转等），数据不丢失    |
| **业务逻辑封装**   | 将网络请求、数据转换从 Activity 中剥离 |
| **UI 与数据解耦** | View 只观察数据变化，不直接操作数据来源   |

---

## 二、ViewModel 列表与分工

**目录**：`app/src/main/java/com/labnex/app/viewmodels/`

| ViewModel                | 职责               | 对应页面                                   |
|--------------------------|------------------|----------------------------------------|
| `ActivitiesViewModel`    | 用户活动事件列表         | ActivitiesFragment                     |
| `BranchesViewModel`      | 项目分支列表           | BranchesBottomSheet                    |
| `CommitDiffsViewModel`   | Commit 的 Diff 列表 | CommitDiffsBottomSheet                 |
| `CommitsViewModel`       | 提交记录列表           | CommitsActivity                        |
| `ExploreViewModel`       | 探索页面综合数据         | ExploreFragment                        |
| `FilesViewModel`         | 仓库文件树            | FilesBrowserActivity                   |
| `GroupsViewModel`        | 群组列表             | GroupsActivity                         |
| `IssueMrNotesViewModel`  | Issue/MR 的评论     | IssueDetailActivity / MRDetailActivity |
| `IssuesViewModel`        | Issue 列表         | IssuesActivity                         |
| `LabelsViewModel`        | 标签列表             | Label 管理页面                             |
| `MembersViewModel`       | 成员列表             | 项目/群组成员页                               |
| `MergeRequestsViewModel` | 合并请求列表           | MergeRequestsActivity                  |
| `MilestonesViewModel`    | 里程碑列表            | Milestones 页面                          |
| `ProjectStarsViewModel`  | 项目星标者列表          | ProjectDetailActivity                  |
| `ProjectsViewModel`      | 项目列表             | ProjectsActivity / HomeFragment        |
| `ReleasesViewModel`      | 发布版本列表           | Releases 页面                            |
| `SnippetsViewModel`      | 代码片段列表           | SnippetsActivity                       |
| `TagsViewModel`          | 标签列表             | Tags 页面                                |
| `TodoViewModel`          | 待办事项列表           | TodoFragment                           |
| `WikisViewModel`         | Wiki 页面列表        | Wikis 页面                               |

---

## 三、典型 ViewModel 结构分析

以 `IssuesViewModel.java` 为例：

```java
public class IssuesViewModel extends ViewModel {

    private MutableLiveData<List<Issues>> issuesList;
    private MutableLiveData<String> errorMessage;

    public LiveData<List<Issues>> getIssuesList() {
        if (issuesList == null) {
            issuesList = new MutableLiveData<>();
        }
        return issuesList;
    }

    public void loadIssues(Context context, int projectId, String state,
                           String search, int perPage, int page) {

        Call<List<Issues>> call = RetrofitClient.getApiInterface(context)
            .getProjectIssues(projectId, state, search, perPage, page);

        call.enqueue(new Callback<List<Issues>>() {
            @Override
            public void onResponse(Call<List<Issues>> call,
                                   Response<List<Issues>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    issuesList.setValue(response.body());
                }
            }

            @Override
            public void onFailure(Call<List<Issues>> call, Throwable t) {
                errorMessage.setValue(t.getMessage());
            }
        });
    }
}
```

### 3.1 设计要点

1. **`MutableLiveData` vs `LiveData`**
    - `MutableLiveData`：在 ViewModel 内部可修改
    - `LiveData`：对外暴露只读接口，防止外部随意修改

2. **懒加载初始化**
   ```java
   if (issuesList == null) {
       issuesList = new MutableLiveData<>();
   }
   ```

3. **Context 传递**
    - ViewModel 本身不持有 Context，通过方法参数传入
    - 避免内存泄漏，符合生命周期规范

---

## 四、ViewModel 与 Activity 的协作

### 4.1 典型使用模式

```java
public class IssuesActivity extends BaseActivity {

    private IssuesViewModel viewModel;
    private IssuesAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_issues);

        // 1. 获取 ViewModel 实例
        viewModel = new ViewModelProvider(this).get(IssuesViewModel.class);

        // 2. 观察 LiveData
        viewModel.getIssuesList().observe(this, issues -> {
            adapter.setData(issues);
            adapter.notifyDataSetChanged();
        });

        viewModel.getErrorMessage().observe(this, error -> {
            showErrorSnackbar(error);
        });

        // 3. 触发数据加载
        viewModel.loadIssues(this, projectId, "opened", "", 20, 1);
    }
}
```

### 4.2 生命周期优势

当屏幕旋转时：

- **旧 Activity** 被销毁，但 **ViewModel 存活**
- 新 Activity 创建后，通过 `ViewModelProvider` 获取同一 ViewModel 实例
- LiveData 自动将最新数据分发给新 Activity
- **无需重新发起网络请求**

---

## 五、分页加载实现

LabNex 采用 **底部加载更多** 的分页策略：

```java
public class ProjectsViewModel extends ViewModel {

    private List<Projects> allProjects = new ArrayList<>();
    private int currentPage = 1;
    private boolean isLoading = false;
    private boolean hasMore = true;

    public void loadMore(Context context) {
        if (isLoading || !hasMore) return;

        isLoading = true;
        Call<List<Projects>> call = RetrofitClient.getApiInterface(context)
            .getProjects(perPage, currentPage);

        call.enqueue(new Callback<List<Projects>>() {
            @Override
            public void onResponse(Call<List<Projects>> call,
                                   Response<List<Projects>> response) {
                isLoading = false;
                if (response.isSuccessful() && response.body() != null) {
                    List<Projects> newData = response.body();
                    if (newData.isEmpty()) {
                        hasMore = false;
                    } else {
                        allProjects.addAll(newData);
                        projectsList.setValue(new ArrayList<>(allProjects));
                        currentPage++;
                    }
                }
            }

            @Override
            public void onFailure(Call<List<Projects>> call, Throwable t) {
                isLoading = false;
            }
        });
    }
}
```

---

## 六、ExploreViewModel — 复杂业务示例

**文件大小**：14.3 KB（最复杂的 ViewModel）

`ExploreViewModel` 管理探索页面的多种数据类型：

| 数据类型       | LiveData                        |
|------------|---------------------------------|
| 项目搜索结果     | `LiveData<List<Projects>>`      |
| Issue 搜索结果 | `LiveData<List<Issues>>`        |
| MR 搜索结果    | `LiveData<List<MergeRequests>>` |
| 用户搜索结果     | `LiveData<List<User>>`          |
| 搜索类型切换     | 通过参数控制                          |

**设计特点**：

- 一个 ViewModel 管理多个相关 LiveData
- 通过方法参数区分搜索范围
- 统一错误处理和加载状态

---

## 七、与后端 MVC 的对比

| 概念        | Android MVVM           | 后端 MVC               |
|-----------|------------------------|----------------------|
| View      | Activity / Fragment    | JSP / Thymeleaf      |
| ViewModel | ViewModel + LiveData   | Controller / Service |
| Model     | Room + Retrofit Models | Entity / DTO / DAO   |
| 数据绑定      | LiveData 观察模式          | ModelAndView / JSON  |
| 生命周期      | 系统管理 Activity 生命周期     | HTTP 请求-响应           |

---

## 八、学习要点

1. **ViewModel 不持有 View 引用**：避免内存泄漏
2. **LiveData 自动处理生命周期**：只有活跃的观察者才接收数据更新
3. **配置变更安全**：屏幕旋转不会丢失数据
4. **单一职责**：一个 ViewModel 管理一个页面的数据逻辑
5. **状态管理**：通过 `isLoading` / `hasMore` 等标志管理 UI 状态
