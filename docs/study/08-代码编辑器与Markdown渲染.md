# 代码编辑器与 Markdown 渲染详解

LabNex 作为 GitLab 客户端，必须支持代码查看、编辑和 Markdown 渲染两大核心功能。本章节深入分析这两个模块的实现。

---

## 一、代码编辑器模块

### 1.1 涉及文件

| 文件                            | 位置                    | 职责              |
|-------------------------------|-----------------------|-----------------|
| `CodeEditorActivity.java`     | `activities/`         | 代码编辑页面 Activity |
| `FileViewActivity.java`       | `activities/`         | 代码查看页面 Activity |
| `SyntaxHighlightedArea.java`  | `helpers/`            | 语法高亮封装          |
| `CustomCodeViewAdapter.java`  | `helpers/codeeditor/` | 代码视图适配          |
| `SourcePositionListener.java` | `helpers/codeeditor/` | 滚动位置监听          |
| `languages/`                  | `helpers/codeeditor/` | 15+ 语言语法定义      |
| `theme/`                      | `helpers/codeeditor/` | 编辑器主题           |

### 1.2 技术选型：CodeView

项目使用 **CodeView** 库实现代码高亮，这是一个轻量级的 Android 代码高亮组件。

### 1.3 语法高亮语言支持

`helpers/codeeditor/languages/` 目录包含：

| 语言         | 文件                        |
|------------|---------------------------|
| Java       | `JavaLanguage.java`       |
| Kotlin     | `KotlinLanguage.java`     |
| Python     | `PythonLanguage.java`     |
| JavaScript | `JavaScriptLanguage.java` |
| TypeScript | `TypeScriptLanguage.java` |
| C/C++      | `CppLanguage.java`        |
| Go         | `GoLanguage.java`         |
| Rust       | `RustLanguage.java`       |
| PHP        | `PhpLanguage.java`        |
| Ruby       | `RubyLanguage.java`       |
| Swift      | `SwiftLanguage.java`      |
| Shell      | `ShellLanguage.java`      |
| SQL        | `SqlLanguage.java`        |
| XML/HTML   | `XmlLanguage.java`        |
| Markdown   | `MarkdownLanguage.java`   |

### 1.4 主题系统

`helpers/codeeditor/theme/` 目录包含 5 种主题：

| 主题             | 风格           |
|----------------|--------------|
| GitHub         | 经典白底         |
| Darcula        | JetBrains 暗色 |
| Monokai        | 经典暗色         |
| Solarized      | 护眼配色         |
| Tomorrow Night | 深夜模式         |

**主题切换逻辑**：

```java
public void applyTheme(CodeView codeView, String themeName) {
    switch (themeName) {
        case "github":
            codeView.setBackgroundColor(Color.WHITE);
            codeView.setTextColor(Color.BLACK);
            // ... 设置各语法元素颜色
            break;
        case "darcula":
            codeView.setBackgroundColor(Color.parseColor("#2B2B2B"));
            codeView.setTextColor(Color.parseColor("#A9B7C6"));
            // ...
            break;
    }
}
```

### 1.5 文件查看流程 (FileViewActivity)

```
用户点击文件
    │
    ▼
判断文件类型
    │
    ├── 文本文件 ──→ 下载内容 ──→ SyntaxHighlightedArea 高亮展示
    │                                    │
    │                                    ▼
    │                              CodeView 渲染
    │                              + 行号显示
    │                              + 主题应用
    │
    ├── 图片文件 ──→ PhotoView 展示（支持缩放）
    │
    └── Markdown ──→ Markdown 渲染（见下文）
```

### 1.6 文件编辑流程 (CodeEditorActivity)

```
进入编辑页面
    │
    ▼
加载原始文件内容
    │
    ▼
CodeView 初始化（可编辑模式）
    │
    ▼
用户编辑内容
    │
    ▼
提交更改 ──→ 组装 CrudeFile DTO
    │            （内容、分支、提交消息）
    ▼
调用 API ──→ PUT 更新文件 / POST 创建文件
```

---

## 二、Markdown 渲染模块

### 2.1 技术选型：Markwon

**Markwon** 是 Android 平台最流行的 Markdown 渲染库，本项目使用了其完整插件生态。

### 2.2 渲染能力矩阵

| Markdown 特性 | 支持 | 插件                |
|-------------|----|-------------------|
| 标题 (H1-H6)  | ✅  | core              |
| 粗体/斜体       | ✅  | core              |
| 链接          | ✅  | core              |
| 图片          | ✅  | image + glide     |
| 引用块         | ✅  | core              |
| 代码块         | ✅  | core + highlight  |
| 表格          | ✅  | ext-tables        |
| 任务列表        | ✅  | ext-tasklist      |
| 删除线         | ✅  | ext-strikethrough |
| LaTeX 公式    | ✅  | ext-latex         |
| HTML 标签     | ✅  | html              |
| 自动链接        | ✅  | linkify           |
| Emoji       | ✅  | emoji-java        |

### 2.3 Markdown Helper 架构

```
Markdown.java (封装层)
    │
    ├── Markwon 实例构建
    │       ├── CorePlugin
    │       ├── TablesPlugin
    │       ├── TaskListPlugin
    │       ├── GlideImagesPlugin
    │       ├── HtmlPlugin
    │       └── ...
    │
    └── 对外接口
            ├── setMarkdown(TextView, String)  ← 基础渲染
            └── setMarkdownRecycler(...)        ← RecyclerView 中的渲染
```

### 2.4 图片加载集成

Markwon 与 Glide 集成，支持 Markdown 中的图片：

```java
Markwon.builder(context)
    .usePlugin(GlideImagesPlugin.create(context))
    .build();
```

**处理流程**：

1. Markwon 解析 `![alt](url)` 语法
2. 创建 AsyncDrawable 占位
3. 调用 Glide 异步加载图片
4. 图片下载完成后，自动刷新 TextView 尺寸

### 2.5 代码高亮集成

Markdown 中的代码块支持语法高亮：

```markdown
```java
public class Hello {
    public static void main(String[] args) {
        System.out.println("Hello");
    }
}
```

```

Markwon 的 `recycler` 插件配合 `SyntaxHighlightedArea` 实现代码块的高亮展示。

---

## 三、实际应用场景

### 3.1 Issue / MR 描述渲染

`IssueDetailActivity` 和 `MergeRequestDetailActivity` 中：

```java
// 加载 Issue 描述（Markdown 格式）
markdown.setMarkdown(descriptionTextView, issue.getDescription());
```

### 3.2 评论渲染

`IssueNotesAdapter` 中每条评论都是 Markdown：

```java
@Override
public void onBindViewHolder(ViewHolder holder, int position) {
    Notes note = data.get(position);
    markdown.setMarkdown(holder.noteContent, note.getBody());
}
```

### 3.3 Wiki 页面渲染

`Wiki` 内容通常是大段 Markdown：

```java
// 完整渲染 Wiki 页面
markdown.setMarkdown(wikiContentView, wiki.getContent());
```

### 3.4 README 文件渲染

`FileViewActivity` 检测到 `README.md` 时：

```java
if (fileName.equalsIgnoreCase("README.md")) {
    // 使用 Markdown 渲染而非纯文本展示
    markdown.setMarkdown(contentView, fileContent);
} else {
    // 普通文本文件使用代码高亮
    syntaxHighlighter.loadCode(fileContent, language);
}
```

---

## 四、与后端渲染的对比

| 功能          | Android (本项目)      | 后端/Web                  |
|-------------|--------------------|-------------------------|
| Markdown 渲染 | Markwon (客户端)      | marked.js / markdown-it |
| 代码高亮        | CodeView + Markwon | highlight.js / Prism    |
| 图片处理        | Glide 异步加载         | `<img>` 标签              |
| LaTeX       | Markwon ext-latex  | MathJax / KaTeX         |
| 表格          | Markwon ext-tables | 原生 HTML table           |

---

## 五、学习要点

1. **第三方库选型**：Markwon 是 Android Markdown 渲染的首选，插件生态完善
2. **性能优化**：大段 Markdown 使用 RecyclerView 分段渲染，避免内存问题
3. **图片加载**：Markdown 图片必须与 Glide 集成，处理异步加载和缓存
4. **主题一致性**：代码编辑器主题需与应用主题（暗黑/亮色）保持协调
5. **语言识别**：根据文件扩展名自动选择语法高亮语言
