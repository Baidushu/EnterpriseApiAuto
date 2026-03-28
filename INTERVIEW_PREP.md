# 面试话术 & 项目亮点梳理
> 字节测开暑期实习 | EnterpriseApiAuto 项目

---

# 一、项目介绍

**开场白（30 秒版，埋钩子引导追问）：**

> "我做了一个企业级接口自动化测试框架的 demo，技术栈是 Java + RestAssured + TestNG，
> 模拟的是电商下单核心链路。
>
> 框架上我做了几个我觉得比较有意思的设计：
> 一个是测试数据隔离，用 UUID 批次号解决多人共用测试环境时的数据污染问题；
> 一个是数据库闭环校验，不只断言接口返回值，还会直接查库验证数据是否真的落盘；
> 还有就是把 Allure 报告和 Trace-ID 做了集成，测试失败时开发可以直接拿 ID 去查链路日志。
>
> 整体分了五层：base 层放公共配置，client 层封装各模块 API，pojo 层是数据模型，
> utils 层放工具类，testcases 层写用例。这样加新业务模块只需要加 client 和 testcases，
> 公共配置不用动。"

**说完停顿一下，等面试官问。** 上面三个"有意思的设计"是三个钩子，面试官大概率会挑一个追问，正好是你准备好的亮点。

---

**框架分层结构（展示代码时用）：**
```
base/       → BaseClient（公共配置，所有模块共用）
client/     → OrderClient（业务 API 封装，一个模块一个 Client）
pojo/       → Order（数据模型）
utils/      → DBUtil、ConfigReader、MyRetry（工具类）
testcases/  → OrderTest（测试用例）
```

---

# 二、项目亮点（主动说，被追问时展开）

## 亮点 1：测试数据隔离 —— batchLabel 精准清理

> "@BeforeClass 里用 UUID 生成本次运行的唯一批次号，比如 AUTO_3f2a1b9c，每条测试数据的 status 字段都带上这个标签。@AfterClass 只删带这个标签的数据，不会误删环境里其他人的数据，解决了多人共用测试环境时的数据污染问题。"

**追问：测试中途崩溃，AfterClass 没执行怎么办？**
> "@AfterClass 加了 alwaysRun=true，用例失败也会执行清理。更完善的方案是 CI 里加定时清理 Job，定期删除超过 24 小时的 AUTO_% 数据作为兜底。"

## 亮点 2：多环境配置切换

> "ConfigReader 优先级：JVM -D 参数 > 环境变量 > 配置文件。Jenkins 上切 staging 只需要 mvn test -Denv.base_url=xxx，不改代码。"

**追问：敏感信息怎么管理？**
> "密码没有硬编码，ConfigReader 把 key 转成大写下划线格式去读环境变量，比如 db.password 对应 DB_PASSWORD。Jenkins 通过 Credentials 注入，不会出现密码提交到 git 的情况。"

## 亮点 3：失败重试机制

> "实现了 TestNG 的 IRetryAnalyzer 接口，失败后最多重试 2 次，应对网络抖动导致的偶发失败。重试次数用实例变量，因为 TestNG 每个测试方法都会新建一个 RetryAnalyzer 实例，实例变量保证各方法的重试计数互相独立。"

## 亮点 4：JSON Schema 校验

> "光断言状态码 200 不够，加了 JSON Schema 校验，验证响应体字段类型和必填字段是否符合契约。能发现后端悄悄改了字段类型但状态码还是 200 的问题，这类 bug 纯状态码断言发现不了。"

## 亮点 5：Allure 报告 + Trace-ID 集成

> "BaseClient 里加了自定义 Filter，每次请求完成后从响应头拿 X-Trace-Id，有就附加到 Allure 报告里。测试失败时开发可以直接拿 Trace-ID 去日志系统查链路，不用手动复现。"

## 亮点 6：数据库闭环校验

> "纯接口断言只能验证 API 层，加了 testCreateOrderWithDBCheck，调完接口后直接查数据库，验证数据是否真的落盘、字段值是否正确。能发现接口返回 200 但数据库没写进去的问题。"

**⚠️ 这个亮点有硬伤，必须有话术：**
> "这个靶场是公开的 Swagger Petstore API，我没有后端权限，数据库是本地搭的，所以用模拟落盘来演示 DB 校验的思路。真实项目里调完接口直接查公司测试库，不需要手动 INSERT，闭环是：接口返回 200 → 查库验证字段 → 断言一致。我演示的是这个验证链路的代码结构。"

**追问：真实项目里 DB 校验怎么做？**
> "拿接口返回的 ID 直接查测试库，断言 quantity、status 等关键字段。有些字段接口不返回但数据库有，比如 create_time、operator_id，这些只能通过 DB 校验覆盖。"

---

# 三、深度知识点（被追问时用）

## ITestContext 是什么，在项目里怎么用

TestNG 提供的跨用例共享黑板，生命周期绑定 `<test>` 标签，同一个 test 里所有用例都能读写。

**项目里的用法：**
```
testCreateOrder  →  成功时 context.setAttribute("global_order_id", orderId)  // 写
testQueryOrder   →  context.getAttribute("global_order_id")                   // 读
```

**为什么不用成员变量？**
> "testCreateOrder 是参数化用例，跑 3 次，每次都可能覆盖成员变量。ITestContext 语义更清晰，而且能跨类共享数据，成员变量做不到。"

**细节（主动说）：**
> "3 组数据只有第一组（200 场景）会写入 orderId，后两组是异常场景不写。所以 testQueryOrder 里加了 null 判断，避免上游异常场景没写数据导致误报失败。"

## 并行测试

**当前是串行的**，testng.xml 没配置 parallel。

**如果面试官问支不支持并行：**
> "目前串行。batchLabel 是实例变量，每个测试类实例独立，天然支持并行数据隔离。开并行只需要 testng.xml 加 parallel="classes" thread-count="3"。但 testQueryOrder 依赖 testCreateOrder 的 ITestContext 数据，有依赖关系的用例不能并行。"

**并行的坑（加分项）：**
> "最大的坑是共享状态：静态变量多线程写有竞争要用 ThreadLocal 隔离；数据库连接不能共用一个 Connection 对象，这也是我后续要引入连接池的原因；ITestContext 是 test 级别共享的，多线程同时写同一个 key 会有竞争条件。"

## 测试用例设计方法论

**你的 3 个场景对应的方法论：**
```
{ 8899, 2, 200 }  →  有效等价类：正常商品ID + 正常数量，主流程
{ 9999, 0, 400 }  →  无效等价类 + 边界值：数量为 0，最小有效值是 1
{ -1,   5, 400 }  →  无效等价类：商品ID为负数，非法输入
```

> "用了等价类划分和边界值分析，3 个场景覆盖了有效输入、边界值、非法输入三个分支。"

**追问：还有哪些场景没覆盖？**
> "数量超大值测库存上限、商品 ID 不存在测 404、并发下单测超卖、缺少必填字段测参数校验。这些后续通过 DataProvider 外置数据文件来扩展。"

---

# 四、高频问题 Q&A

**Q: TestNG 和 JUnit5 怎么选？**
> "TestNG 的 DataProvider、dependsOnMethods、IRetryAnalyzer 在接口测试场景更方便；JUnit5 生态更活跃，Spring Boot 项目一般用 JUnit5。纯接口自动化选 TestNG 更合适。"

**Q: 接口测试和单元测试、UI 测试的区别？**
> "测试金字塔：单元测试量最多最快成本最低；接口测试在中间，验证服务间契约和业务逻辑；UI 测试量最少最慢最脆。接口测试的价值是 UI 没做好时就能验证后端逻辑，比 UI 测试稳定得多。"

**Q: 怎么判断一个接口测试用例写得好不好？**
> "三个标准：独立性（可以单独跑）、幂等性（反复跑结果一致）、断言充分（不只断状态码，还要断响应体字段和业务规则）。"

**Q: 如果要测试需要登录的接口怎么做？**
> "@BeforeSuite 登录一次把 token 存静态变量复用；或者在 BaseClient 的 Filter 里拦截 401 自动刷新 token，对用例透明，适合长时间跑的回归测试。"

**Q: 接口依赖怎么处理（A 接口返回值是 B 接口入参）？**
> "用 ITestContext 在用例间传递数据。更通用的方案是 @BeforeClass 提前造好依赖数据，避免用例之间形成强依赖链。"

**Q: 如果接口没有文档怎么测？**
> "先抓包用 Charles/Fiddler 看真实请求响应，再看 Swagger 页面，然后用等价类和边界值设计用例，最后和开发确认异常场景的预期行为。"

**Q: 你的测试用例之间有依赖吗？**
> "testQueryOrder 用了 dependsOnMethods，依赖 testCreateOrder 写入 orderId。其他用例互相独立。有依赖的用例要谨慎，依赖链断了会导致下游全部 skip。"

**Q: 怎么保证测试幂等性？**
> "batchLabel 机制，每次运行用唯一 UUID 标记数据，AfterClass 精准清理，保证每次都是干净的初始状态。"

---

# 五、最近优化 & 后续计划

## 最近做了什么（主动提）

> "最近又做了几个优化：
> 1. 修了 pom.xml 里 maven-surefire-plugin 重复配置的问题，之前 Allure 的 systemPropertyVariables 实际上没生效。
> 2. 把数据库密码从配置文件里移出去，改成优先读环境变量，避免敏感信息提交到 git。
> 3. 补全了 testQueryOrder，之前创建订单后把 orderId 存到 ITestContext 里但查询用例没写完，现在链路完整了。"

## 后续打算做什么（展示思考深度）

- **引入 HikariCP 连接池**：当前 DBUtil 每次新建连接，用例多时性能差，用连接池复用。
- **测试数据外置**：DataProvider 数据硬编码在代码里，业务人员无法维护，改用 YAML 文件驱动，测试代码和数据分离。
- **接入 CI/CD**：写 Jenkinsfile，代码 push 后自动触发测试，结果推送飞书群。
- **Lombok 简化 POJO**：Order.java 手写了大量 getter/setter，用 @Data + @Builder 消除样板代码。
