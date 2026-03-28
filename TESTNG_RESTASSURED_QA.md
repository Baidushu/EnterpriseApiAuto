# TestNG + RestAssured 知识点 Q&A
> 只针对本项目代码，不扩展

---

## 一、TestNG 注解与执行机制

**Q: @BeforeClass 和 @BeforeMethod 的区别？**
> `@BeforeClass` 整个类只执行一次，本项目用它生成 batchLabel 和初始化环境，适合全局准备工作。
> `@BeforeMethod` 每个 @Test 前都执行一次，适合每个用例需要独立准备数据的场景。
> 本项目用 `@BeforeClass` 是因为 batchLabel 是整批用例共享的，没必要每个用例都生成一次。

**Q: @AfterClass 加 alwaysRun=true 是什么意思？**
> TestNG 默认如果有用例失败，AfterClass 可能不执行。
> `alwaysRun=true` 强制保证即使用例失败，清理逻辑也一定执行，避免脏数据留在环境里。
> 本项目的 tearDown 删除 batchLabel 数据，必须加这个属性。

**Q: dependsOnMethods 有什么风险？**
> `testQueryOrder` 依赖 `testCreateOrder`，如果上游用例全部失败（比如三个参数化场景全是异常场景），
> orderId 取不到，下游会 skip 或者静默通过。
> 本项目用 `ITestContext` 传 orderId，上游失败时 orderId 为 null，查询用例会提前退出。
> 风险：依赖链一断，下游全部 skip，调试时容易误判。

**Q: @DataProvider 怎么用的？**
> 本项目的 `orderScenarios` 返回二维数组，每行是一组参数 `{productId, qty, expectedStatusCode}`。
> `@Test(dataProvider = "orderScenarios")` 挂上之后，TestNG 自动把每行数据作为一个用例跑，
> 3 行数据就是 3 个独立用例，各自有自己的结果和日志。

**Q: ITestContext 是什么？用在哪？**
> TestNG 提供的上下文对象，作用域是整个 `<test>` 标签内所有用例共享。
> 本项目用它在 `testCreateOrder` 里把 orderId 存进去：
> `context.setAttribute("global_order_id", dynamicOrderId)`
> 然后在 `testQueryOrder` 里取出来：
> `context.getAttribute("global_order_id")`
> 这样两个方法之间传递数据，不需要静态变量，也不需要成员变量。

**Q: IRetryAnalyzer 是什么？为什么用实例变量不用静态变量？**
> TestNG 的重试接口，失败时回调 `retry()` 方法，返回 true 就再跑一次。
> 本项目 `MyRetry` 的 `count` 是实例变量，因为 TestNG 每个测试方法都会 new 一个新的 RetryAnalyzer 实例。
> 如果用静态变量，多个用例共享同一个计数器，A 用例重试 2 次之后，B 用例的计数器起点就已经是 2 了，
> 直接不重试，逻辑错误。实例变量保证每个用例的计数独立。

---

## 二、RestAssured 核心用法

**Q: RequestSpecBuilder 有什么用？**
> 把公共配置（baseUrl、ContentType、日志 Filter、Allure Filter）抽到 BaseClient，
> 每个 Client 方法用 `.spec(BaseClient.getBaseSpec())` 套用模板，只写业务差异部分。
> 好处：baseUrl 变了只改一个地方，所有请求自动生效。

**Q: given / when / then 三段分别是什么？**
> `given()` —— 准备请求：设置 spec、header、body、pathParam
> `when()` —— 发请求：get / post / put / delete + URL
> `then()` —— 断言响应：statusCode、body 内容、JSON Schema
> 本项目 testQueryOrder 没有 then() 链式调用，断言用的是 AssertJ 的 assertThat，两种方式都可以。

**Q: pathParam 怎么用的？**
> `OrderClient.getOrderById` 里：
> `.pathParam("orderId", orderId).get("/store/order/{orderId}")`
> RestAssured 自动把 `{orderId}` 替换成实际值，不需要手动拼字符串，避免 URL 拼接错误。

**Q: body(orderPayload) 为什么可以直接传 Java 对象？**
> RestAssured 内部用 Jackson 把 Order 对象序列化成 JSON 字符串。
> 前提是 BaseClient 里设置了 `ContentType.JSON`，RestAssured 才知道用 JSON 序列化。
> 如果没设 ContentType，body 会按字符串处理，发出去的不是合法 JSON。

**Q: Filter 接口是什么？本项目怎么用的？**
> RestAssured 的拦截器，每次请求都经过 Filter 链，可以在请求前后插入逻辑。
> 本项目在 BaseClient 里加了三个 Filter：
> 1. 自定义 Lambda Filter —— 从响应头取 X-Trace-Id 附到 Allure 报告
> 2. `RequestLoggingFilter` —— 打印请求详情到控制台
> 3. `ResponseLoggingFilter` —— 打印响应详情到控制台
> 4. `AllureRestAssured` —— 把每次请求/响应附到 Allure 报告里
> Filter 的执行顺序就是 addFilter 的顺序。

---

## 三、JSON Schema 校验

**Q: 为什么要加 JSON Schema 校验，状态码 200 不够吗？**
> 状态码只验证 HTTP 层，Schema 验证契约层。
> 后端可能改了字段类型（比如 id 从 Long 变成 String），或者悄悄删了必填字段，
> 状态码还是 200，但客户端解析会崩。
> JSON Schema 能发现这类 bug，纯状态码断言发现不了。

**Q: matchesJsonSchemaInClasspath 怎么用？**
> `response.then().assertThat().body(matchesJsonSchemaInClasspath("schema/order_schema.json"))`
> Schema 文件放在 `src/test/resources/schema/` 下，定义了每个字段的类型和 required 约束。
> 本项目 Schema 里 required 是 `["id", "petId", "quantity", "complete"]`。

---

## 四、Allure 报告

**Q: AllureRestAssured 做了什么？**
> 是一个 Filter，把每次 HTTP 请求的 URL、header、body 和响应全部附到 Allure 报告里，
> 测试失败时直接在报告里看到完整的请求响应，不需要再去翻日志。

**Q: Allure.addAttachment 是什么？**
> 手动往 Allure 报告里附内容。本项目用来附 X-Trace-Id，
> 失败时开发可以直接拿这个 ID 去日志系统查调用链，省去手动复现的步骤。

---

## 五、ConfigReader 配置优先级

**Q: 为什么要做三级优先级？**
> 本地开发用 `application.properties` 默认值，不需要改任何东西；
> Jenkins 跑 staging 环境只传 `-Denv.base_url=xxx`，不需要改代码；
> 敏感信息（密码）从环境变量读，不提交到 git。
> 三种场景互不干扰，同一套代码适配所有环境。

**Q: 怎么把 `db.password` 变成环境变量 key？**
> `key.toUpperCase().replace(".", "_")`
> `db.password` → `DB_PASSWORD`，对应系统环境变量 `DB_PASSWORD`。

---

## 六、DBUtil 数据库操作

**Q: 为什么 getOrderFromDB 用 PreparedStatement，executeSQL 用 Statement？**
> `PreparedStatement` 用占位符 `?` 防 SQL 注入，适合有外部入参的查询。
> `executeSQL` 传的是内部拼好的 SQL（来自测试代码，不来自用户输入），
> 但更好的做法是统一用 `PreparedStatement`，这是项目里可以优化的点。

**Q: try-with-resources 是什么？**
> Java 7 的语法，`try (Connection conn = ...)` 块结束后自动调用 `conn.close()`，
> 不需要手动写 finally 块，不会因为忘记关闭连接导致连接泄漏。

**Q: 现在 DBUtil 的问题是什么？**
> 每次调用都 `DriverManager.getConnection()` 新建连接，用例多时开销大，
> 应该用 HikariCP 连接池维护一个静态 DataSource 复用连接，这是后续要优化的点。

---

## 七、数据隔离机制

**Q: batchLabel 是什么，为什么要用 UUID？**
> `"AUTO_" + UUID.randomUUID().toString().substring(0, 8)` 生成一个本次运行的唯一标识，
> 存入每条测试数据的 status 字段。
> UUID 保证每次运行的标签不重复，多人并行跑测试时各自的数据不会互相覆盖。

**Q: 清理 SQL 为什么用 LIKE 而不是精确匹配？**
> `DELETE FROM orders WHERE status LIKE '%AUTO_3f2a1b9c%'`
> 因为 status 字段存的是 `"placed_AUTO_3f2a1b9c"`，前面还有业务前缀，用精确匹配删不到。
> LIKE 只要包含 batchLabel 就删除，但要注意 batchLabel 足够唯一，不能误匹配其他数据。

**Q: 如果 AfterClass 没执行（进程被 kill），脏数据怎么办？**
> 目前靠 `alwaysRun=true` 保证 TestNG 层面的执行。
> 更完善的方案是 CI 里加定时清理 Job，定期删除超过 24 小时的 `AUTO_%` 数据，作为兜底。
