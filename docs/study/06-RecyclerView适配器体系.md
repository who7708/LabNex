# RecyclerView 适配器体系详解

LabNex 使用 **RecyclerView** 作为核心列表组件，共有 **24 个 Adapter**，每个对应一种数据展示场景。RecyclerView
类似于 Web 开发中的表格或列表渲染组件。

---

## 一、RecyclerView 核心概念

```
┌──────────────────────────────────────────┐
│           RecyclerView                    │
│  ┌────────────────────────────────────┐  │
│  │           LayoutManager               │  │
│  │  (LinearLayoutManager / GridLayout)  │  │
│  └────────────────────────────────────┘  │
│  ┌────────────────────────────────────┐  │
│  │            Adapter                    │  │
│  │  (数据绑定 + ViewHolder 创建/复用)     │  │
│  └────────────────────────────────────┘  │
│  ┌────────────────────────────────────┐  │
│  │         ViewHolder                    │  │
│  │  (单个列表项的视图缓存)                 │  │
│  └────────────────────────────────────┘  │
└──────────────────────────────────────────┘
```

| 组件            | 类比后端        |
|---------------|-------------|
| RecyclerView  | 表格容器        |
| Adapter       | 数据渲染逻辑      |
| ViewHolder    | 单行模板        |
| LayoutManager | 布局策略（列表/网格） |

---

## 二、Adapter 体系总览

**目录**：`app/src/main/java/com/labnex/app/adapters/`

### 2.1 按功能分类

| 分类         | Adapter                  | 数据源                   |
|------------|--------------------------|-----------------------|
| **项目管理**   | ProjectsAdapter          | `List<Projects>`      |
|            | MostVisitedAdapter       | 最近访问项目                |
|            | StarsAdapter             | 项目星标者                 |
| **Issue**  | IssuesAdapter            | `List<Issues>`        |
|            | IssueNotesAdapter        | Issue/MR 评论           |
| **合并请求**   | MergeRequestsAdapter     | `List<MergeRequests>` |
| **代码浏览**   | FilesAdapter             | `List<Tree>`          |
|            | CommitsAdapter           | `List<Commits>`       |
|            | CommitDiffsAdapter       | `List<Diff>`          |
|            | BranchesAdapter          | `List<Branches>`      |
| **群组**     | GroupsAdapter            | `List<GroupsItem>`    |
|            | MembersAdapter           | `List<User>`          |
| **标签/里程碑** | LabelsAdapter            | `List<Labels>`        |
|            | ProjectLabelsAdapter     | 项目标签                  |
|            | ProjectMilestonesAdapter | 项目里程碑                 |
|            | ProjectTagsAdapter       | 项目标签(Tag)             |
|            | ProjectReleasesAdapter   | 项目发布                  |
| **其他**     | ActivitiesAdapter        | 用户活动                  |
|            | NotesAdapter             | 笔记                    |
|            | SnippetsAdapter          | 代码片段                  |
|            | TodoAdapter              | 待办事项                  |
|            | UserAccountsAdapter      | 用户账户                  |
|            | WikisAdapter             | Wiki 页面               |
|            | SnippetFilePagerAdapter  | 代码片段文件分页              |

---

## 三、典型 Adapter 结构分析

### 3.1 ProjectsAdapter — 项目列表适配器

```java
public class ProjectsAdapter extends RecyclerView.Adapter<ProjectsAdapter.ProjectViewHolder> {

    private List<Projects> dataList = new ArrayList<>();
    private Context context;

    // ViewHolder 定义：缓存子视图引用
    public static class ProjectViewHolder extends RecyclerView.ViewHolder {
        TextView projectName;
        TextView projectDescription;
        ImageView projectAvatar;
        TextView starCount;
        TextView forkCount;

        public ProjectViewHolder(View itemView) {
            super(itemView);
            projectName = itemView.findViewById(R.id.project_name);
            projectDescription = itemView.findViewById(R.id.project_description);
            projectAvatar = itemView.findViewById(R.id.project_avatar);
            starCount = itemView.findViewById(R.id.star_count);
            forkCount = itemView.findViewById(R.id.fork_count);
        }
    }

    @Override
    public ProjectViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context)
            .inflate(R.layout.list_project_item, parent, false);
        return new ProjectViewHolder(view);
    }

    @Override
    public void onBindViewHolder(ProjectViewHolder holder, int position) {
        Projects project = dataList.get(position);
        holder.projectName.setText(project.getName());
        holder.projectDescription.setText(project.getDescription());
        holder.starCount.setText(String.valueOf(project.getStarCount()));

        // 使用 Glide 加载项目头像
        Glide.with(context)
            .load(project.getAvatarUrl())
            .into(holder.projectAvatar);

        // 点击跳转项目详情
        holder.itemView.setOnClickListener(v -> {
            Intent intent = new Intent(context, ProjectDetailActivity.class);
            intent.putExtra("projectId", project.getId());
            context.startActivity(intent);
        });
    }

    @Override
    public int getItemCount() {
        return dataList.size();
    }

    public void setData(List<Projects> newData) {
        this.dataList = newData;
    }
}
```

### 3.2 核心方法说明

| 方法                     | 调用时机     | 职责                                |
|------------------------|----------|-----------------------------------|
| `onCreateViewHolder()` | 需要新列表项时  | 加载布局 XML，创建 ViewHolder            |
| `onBindViewHolder()`   | 列表项进入屏幕时 | 将数据绑定到视图                          |
| `getItemCount()`       | 计算列表长度时  | 返回数据总量                            |
| `setData()`            | 数据更新时    | 刷新数据源，调用 `notifyDataSetChanged()` |

---

## 四、DiffUtil 与列表更新优化

对于 `CommitDiffsAdapter` 等需要精细更新的场景，项目可能使用 DiffUtil：

```java
public void updateData(List<Diff> newData) {
    DiffUtil.DiffResult diffResult = DiffUtil.calculateDiff(
        new DiffCallback(this.dataList, newData));
    this.dataList = new ArrayList<>(newData);
    diffResult.dispatchUpdatesTo(this);
}
```

**优势**：只刷新变更的项，避免全局闪烁，提升性能。

---

## 五、多类型列表项

部分 Adapter 需要支持多种列表项类型：

```java
@Override
public int getItemViewType(int position) {
    if (dataList.get(position).isHeader()) {
        return TYPE_HEADER;
    }
    return TYPE_NORMAL;
}

@Override
public RecyclerView.ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
    if (viewType == TYPE_HEADER) {
        return new HeaderViewHolder(...);
    }
    return new NormalViewHolder(...);
}
```

---

## 六、Adapter 与 ViewModel 的协作

```
Activity
    ├── ViewModel (数据持有者)
    │       └── LiveData<List<T>>
    ├── Adapter (数据渲染)
    │       └── onBindViewHolder()
    └── RecyclerView (视图容器)
```

**数据流**：

1. Activity 创建 Adapter 并设置给 RecyclerView
2. Activity 观察 ViewModel 的 LiveData
3. 数据变化时，调用 `adapter.setData()` + `notifyDataSetChanged()`
4. RecyclerView 自动复用 ViewHolder，调用 `onBindViewHolder()` 刷新可见项

---

## 七、ViewBinding 在 Adapter 中的应用

LabNex 启用了 ViewBinding，Adapter 中可能这样使用：

```java
public class ProjectsAdapter extends RecyclerView.Adapter<ProjectsAdapter.ViewHolder> {

    private List<Projects> dataList;
    private Context context;

    public static class ViewHolder extends RecyclerView.ViewHolder {
        private final ListProjectItemBinding binding;

        public ViewHolder(ListProjectItemBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        public void bind(Projects project) {
            binding.projectName.setText(project.getName());
            binding.projectDescription.setText(project.getDescription());
        }
    }

    @Override
    public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        ListProjectItemBinding binding = ListProjectItemBinding.inflate(
            LayoutInflater.from(context), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(ViewHolder holder, int position) {
        holder.bind(dataList.get(position));
    }
}
```

> **学习点**：ViewBinding 消除了 `findViewById`，类型安全且编译时检查。

---

## 八、底部加载更多实现

通过 `RecyclerView.OnScrollListener` 实现无限滚动：

```java
recyclerView.addOnScrollListener(new RecyclerView.OnScrollListener() {
    @Override
    public void onScrolled(RecyclerView recyclerView, int dx, int dy) {
        LinearLayoutManager layoutManager =
            (LinearLayoutManager) recyclerView.getLayoutManager();

        int lastVisible = layoutManager.findLastVisibleItemPosition();
        int totalCount = adapter.getItemCount();

        // 滚动到底部前 5 项时触发加载
        if (!isLoading && lastVisible >= totalCount - 5) {
            viewModel.loadMore(context);
        }
    }
});
```

---

## 九、学习要点

1. **ViewHolder 模式**：复用视图，避免频繁 inflate，提升列表性能
2. **数据驱动 UI**：Adapter 只负责渲染，数据变更由外部驱动
3. **图片加载**：列表中的图片必须使用 Glide 等库异步加载
4. **点击事件**：在 `onBindViewHolder` 中设置，注意闭包捕获 position
5. **局部刷新**：大数据量列表应使用 DiffUtil 或 `notifyItemChanged()`
