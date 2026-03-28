# 我的答案自查记录
> 对着项目代码核对，标注哪里可以说、哪里要注意别说漏

---

## Q1：为什么用 TestNG？不用行不行？

### 我的答案里 ✅ 对的部分

**@DataProvider 数据驱动**
> 项目里实际用了，`orderScenarios` 返回三组参数，一个用例方法跑三个场景，说这个没问题。

**dependsOnMethods 依赖控制**
> `testQueryOrder` 确实用了 `dependsOnMethods = "testCreateOrder"`，上游失败下游 skip，说这个没问题。

**IRetryAnalyzer 失败重试**
> `MyRetry` 实现了 `IRetryAnalyzer`，挂在 `@Test(retryAnalyzer = MyRetry.class)` 上，可以补充进来。

---

### ⚠️ 要注意的地方

**smoke / regression 分组 —— 项目里没有！**
> 你答案里提到"区分 smoke 和 regression，CI 里只跑关键路径"。
> 但代码里没有用 `@Test(groups = "smoke")` 这类注解，testng.xml 里也没有分组配置。
> **说这个会被追问，面试官问你怎么配置的，你答不上来。**
>
> **改成这样说：**
> "我在 testng.xml 里配置了用例的执行顺序和类的范围，目前还没有做 smoke/regression 分组，
> 这是后续打算加的，通过 `@Test(groups)` + testng.xml 的 `<groups>` 标签来实现，
> CI 里用 `-Dgroups=smoke` 参数控制跑哪个分组。"

---

### 推荐话术（整合版）

> "我选 TestNG 主要看中三点：
> 第一是 DataProvider，一套接口逻辑可以跑多种参数组合，本项目里订单创建用了三个场景，
> 正常下单、数量为 0、商品 ID 非法，都是一个方法驱动的。
> 第二是 dependsOnMethods，查询订单依赖创建订单返回的 orderId，上游失败下游自动 skip，
> 不会产生干扰性的失败结果。
> 第三是 IRetryAnalyzer，接口偶发网络抖动时自动重试最多 2 次，减少误报。
> 如果不用 TestNG，这些功能得自己实现，代码量大而且容易出问题。"

---

## Q2：有没有做封装？怎么设计的？

### 我的答案里 ✅ 对的部分

**三层分层结构（思路完全正确）**
> BaseClient → OrderClient → OrderTest 这个分层在项目里是真实存在的，说这个没问题。

**BaseClient 统一处理 baseURI、header、日志 Filter**
> 代码里确实有：`setBaseUri`、`setContentType`、`addHeader("Accept",...)`、
> `RequestLoggingFilter`、`ResponseLoggingFilter`，都是真实的。

**Filter 做请求响应日志拦截**
> 项目里用的是 `RequestLoggingFilter` 和 `ResponseLoggingFilter`，说这个没问题。

---

### ⚠️ 要注意的地方

**"封装 GET/POST/PUT/DELETE 方法" —— 项目里没有！**
> 你说 BaseClient 封装了 GET/POST/PUT/DELETE 方法，但实际上 BaseClient 只有一个方法：
> `getBaseSpec()` 返回 `RequestSpecification`。
> 真正的 `.post()` / `.get()` 是在 `OrderClient` 里调的：
> `RestAssured.given().spec(BaseClient.getBaseSpec()).post("/store/order")`
> **说"BaseClient 封装了 HTTP 方法"会被追问，让你展示代码，然后对不上。**
>
> **改成这样说：**
> "BaseClient 不直接发请求，它的职责是生成一个公共的 `RequestSpecification`，
> 把 baseUrl、Content-Type、日志 Filter、Allure Filter 这些公共配置打包好。
> 业务层的 OrderClient 用 `.spec(BaseClient.getBaseSpec())` 套用这个模板，
> 然后只写自己的接口路径和参数，比如 `.post("/store/order")`。
> 这样公共配置改一处，所有 Client 自动生效。"

**"UserAPI.login()" —— 项目里没有！**
> 你举例用了 `UserAPI.login()`，但项目里只有 `OrderClient`，没有 User 相关的模块。
> 举例举项目里没有的东西，面试官如果追问"登录怎么实现的"会被动。
>
> **改成举项目里真实存在的：**
> "比如 `OrderClient.createOrder(Order order)` 和 `OrderClient.getOrderById(String id)`，
> 方法签名清晰，用例层调用时不需要关心 URL 拼接和参数格式。"

---

### 推荐话术（整合版）

> "有做封装，分三层。
>
> 最底层是 BaseClient，它只做一件事：生成公共的 RequestSpecification，
> 把 baseUrl、JSON 格式、日志 Filter、Allure Filter 都打包进去。
> 它不直接发请求，只提供模板。
>
> 中间层是 OrderClient，每个方法对应一个接口，
> 比如 `createOrder` 里 `.spec(BaseClient.getBaseSpec()).post('/store/order')`，
> 套用模板之后只写业务差异的部分，路径、参数、请求方式。
>
> 最上层是 OrderTest，只关心调哪个方法、断言什么，
> 不会出现 URL 字符串、ContentType 这类细节。
>
> 好处是：接口 URL 变了只改 OrderClient，BaseUrl 变了只改 BaseClient，
> 用例层完全不用动。"
