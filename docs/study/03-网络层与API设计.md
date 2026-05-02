# 网络层与 API 设计详解

LabNex 的网络层设计非常规范，采用 **Retrofit2 + OkHttp3 + Gson** 的经典组合，与后端开发中的
OpenFeign / RestTemplate 概念类似。

---

## 一、整体架构

```
┌─────────────────────────────────────────────────────┐
│                   ApiInterface                      │
│  (定义所有 GitLab REST API 端点，类似 Controller 层)  │
└─────────────────────────────────────────────────────┘
                           │
                           ▼
┌─────────────────────────────────────────────────────┐
│                  RetrofitClient                     │
│  (创建 Retrofit 实例，配置 OkHttp、缓存、认证拦截器)    │
└─────────────────────────────────────────────────────┘
                           │
                           ▼
┌─────────────────────────────────────────────────────┐
│                    OkHttpClient                     │
│  (HTTP 客户端：认证拦截器 + 日志拦截器 + 缓存策略)       │
└─────────────────────────────────────────────────────┘
                           │
                           ▼
┌─────────────────────────────────────────────────────┐
│                   GitLab API Server                 │
└─────────────────────────────────────────────────────┘
```

---

## 二、ApiInterface — API 接口定义

**文件位置**：`app/src/main/java/com/labnex/app/interfaces/ApiInterface.java`

**规模**：499 行，定义了约 60+ 个 API 端点

### 2.1 接口组织方式

按功能模块分组定义：

| 模块           | 端点数量 | 涵盖功能                             |
|--------------|------|----------------------------------|
| User         | 5    | 当前用户、用户列表、Token 信息、项目列表          |
| Group        | 10   | 群组 CRUD、成员、Issue、MR、Label        |
| Project      | 20+  | 项目详情、分支、文件、Commits、Releases、Wiki |
| MergeRequest | 12   | MR 列表、详情、审批、合并、Commits、Notes     |
| Issue        | 7    | Issue CRUD、Notes                 |
| Search       | 4    | 项目/Issue/MR/用户搜索                 |
| Snippet      | 5    | 代码片段 CRUD                        |
| Todo         | 2    | 待办事项管理                           |
| Tags         | 3    | 标签管理                             |

### 2.2 Retrofit 注解详解

```java
// GET 请求，无参数
@GET("user")
Call<User> getCurrentUser();

// GET 请求，路径参数
@GET("projects/{id}")
Call<Projects> getProjectInfo(@Path("id") long id);

// GET 请求，查询参数（分页）
@GET("projects/{id}/issues")
Call<List<Issues>> getProjectIssues(
    @Path("id") int id,
    @Query("state") String state,
    @Query("per_page") int per_page,
    @Query("page") int page);

// POST 请求，请求体为 JSON
@POST("projects/{id}/issues")
Call<Issues> createIssue(@Path("id") int id, @Body CrudeIssue body);

// PUT 请求，用于更新
@PUT("projects/{id}/issues/{issue_iid}")
Call<Issues> updateIssue(
    @Path("id") int id,
    @Path("issue_iid") int issue_iid,
    @Body CrudeIssue body);

// DELETE 请求
@DELETE("groups/{id}/labels/{label_id}")
Call<Void> deleteGroupLabel(@Path("id") int id, @Path("label_id") int label_id);
```

> **与后端对比**：Retrofit 的接口定义类似于 Spring 的 `@FeignClient`，但注解在方法上而非类上。

### 2.3 特殊请求处理

**带 Body 的 DELETE 请求**（GitLab API 要求）：

```java
@HTTP(method = "DELETE", path = "projects/{id}/repository/files/{filename}", hasBody = true)
Call<Void> deleteFile(@Path("id") int id, @Path("filename") String filename, @Body CrudeFile body);
```

**原始响应体**（用于获取文件原始内容）：

```java
@GET("snippets/{id}/files/{ref}/{file_path}/raw")
@Headers("Accept: text/plain")
Call<ResponseBody> getSnippetFileContent(...);
```

---

## 三、RetrofitClient — 客户端封装

**文件位置**：`app/src/main/java/com/labnex/app/clients/RetrofitClient.java`

### 3.1 核心设计

RetrofitClient 是一个**工厂类**，负责：

1. 创建和配置 Retrofit 实例
2. 管理 API 接口缓存（按账户维度）
3. 配置 HTTP 缓存策略
4. 配置认证拦截器

### 3.2 多账户隔离设计

```java
// 使用 ConcurrentHashMap 缓存不同账户的 API 接口
private static final Map<String, ApiInterface> apiInterfaces = new ConcurrentHashMap<>();

public static ApiInterface getApiInterface(Context context, String url, String token) {
    String key = token.hashCode() + "@" + url;  // 唯一标识

    if (!apiInterfaces.containsKey(key)) {
        synchronized (RetrofitClient.class) {
            if (!apiInterfaces.containsKey(key)) {
                ApiInterface apiInterface = createRetrofit(context, url, token)
                    .create(ApiInterface.class);
                apiInterfaces.put(key, apiInterface);
            }
        }
    }
    return apiInterfaces.get(key);
}
```

> **设计优点**：双检锁保证线程安全，不同账户的 Retrofit 实例完全隔离。

### 3.3 OkHttp 配置详解

```java
OkHttpClient okHttpClient = new OkHttpClient.Builder()
    .addInterceptor(auth)           // 认证拦截器（添加 Authorization Header）
    .addInterceptor(logging)        // 日志拦截器
    .cache(cache)                   // HTTP 缓存（500KB）
    .addInterceptor(offlineInterceptor)      // 离线缓存拦截器
    .addNetworkInterceptor(onlineInterceptor) // 在线缓存控制
    .build();
```

### 3.4 缓存策略

**在线缓存**：

```java
// 有网络时，缓存 60 秒
response.newBuilder()
    .removeHeader("Pragma")
    .header("Cache-Control", "public, max-age=60")
    .build();
```

**离线缓存**：

```java
// 无网络时，使用缓存，最长 30 天
request.newBuilder()
    .removeHeader("Pragma")
    .header("Cache-Control", "public, only-if-cached, max-stale=" + (60 * 60 * 24 * 30))
    .build();
```

> **学习点**：通过 OkHttp 拦截器实现智能缓存策略，提升弱网体验。

### 3.5 认证方式

**API 请求认证**（Bearer Token）：

```java
// ApiKeyAuth 拦截器自动添加
Authorization: Bearer <token>
```

**Web 请求认证**（Basic Auth）：

```java
// AccountContext 提供
Credentials.basic("", account.getToken());
// 结果：Basic :<token>
```

---

## 四、异步请求与回调

### 4.1 典型调用模式

```java
// ViewModel 中发起请求
Call<List<Issues>> call = RetrofitClient.getApiInterface(context)
    .getProjectIssues(projectId, state, search, perPage, page);

call.enqueue(new Callback<List<Issues>>() {
    @Override
    public void onResponse(Call<List<Issues>> call, Response<List<Issues>> response) {
        if (response.isSuccessful() && response.body() != null) {
            // 成功，更新 LiveData
            issuesLiveData.setValue(response.body());
        }
    }

    @Override
    public void onFailure(Call<List<Issues>> call, Throwable t) {
        // 失败处理
        errorLiveData.setValue(t.getMessage());
    }
});
```

### 4.2 分页处理

GitLab API 使用 **offset pagination**：

```java
@GET("projects/{id}/issues")
Call<List<Issues>> getProjectIssues(
    @Path("id") int id,
    @Query("state") String state,
    @Query("search") String search,
    @Query("per_page") int perPage,  // 每页数量
    @Query("page") int page);        // 页码
```

部分接口使用 **keyset pagination**（如文件树）：

```java
@GET("projects/{id}/repository/tree")
Call<Tree> getProjectTree(
    @Path("id") int id,
    @Query("ref") String ref,
    @Query("pagination") String pagination,  // "keyset"
    @Query("per_page") int per_page,
    @Query("page_token") String page_token); // 游标
```

---

## 五、错误处理

### 5.1 模型层错误封装

**文件位置**：`app/src/main/java/com/labnex/app/models/error/`

GitLab API 返回的错误信息被封装为模型类，统一处理 HTTP 4xx/5xx 错误。

### 5.2 网络状态检测

```java
// Utils.isNetworkAvailable(context)
// 在发起请求前检测网络状态，决定是否使用缓存
```

---

## 六、与后端开发的对比

| 概念   | Android (Retrofit)     | 后端 (Spring)                    |
|------|------------------------|--------------------------------|
| 接口定义 | `@GET`/`@POST` 注解      | `@RequestMapping`              |
| 客户端  | `Retrofit.create()`    | `FeignClient` / `RestTemplate` |
| 序列化  | `GsonConverterFactory` | `Jackson` / `Gson`             |
| 拦截器  | `OkHttp Interceptor`   | `HandlerInterceptor`           |
| 异步   | `Call.enqueue()`       | `@Async` / `CompletableFuture` |
| 缓存   | `OkHttp Cache`         | `Redis` / `Caffeine`           |

---

## 七、学习要点

1. **接口驱动开发**：先定义 API 接口，Retrofit 自动生成实现
2. **拦截器模式**：认证、日志、缓存都通过拦截器实现，符合开闭原则
3. **泛型与模型**：`Call<T>` 的泛型设计使类型安全得到保障
4. **生命周期绑定**：网络请求应在 ViewModel 中管理，避免内存泄漏
5. **多实例管理**：多账户场景下需要隔离 Retrofit 实例，避免 Token 混淆
