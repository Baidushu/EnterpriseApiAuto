# EnterpriseApiAuto — 知识点与项目亮点总结

面向企业接口自动化（REST）的示例工程，技术选型与工程化点可直接用于简历与面试表述。

---

## 一、技术栈一览

| 类别 | 选型 | 说明 |
|------|------|------|
| 语言 | Java 11 | `pom.xml` 中 `maven.compiler.source/target` |
| 测试框架 | TestNG 7.x | 套件、`DataProvider`、依赖、`ITestContext`、重试、监听器 |
| HTTP 客户端 | REST Assured 5.x | 链式断言、RequestSpec、Filter、JSON Schema |
| 断言 | AssertJ | 流式断言、可读错误信息 |
| 报告 | Allure 2.x + AspectJ | `allure-testng`、`allure-rest-assured`、`@argLine` 注入 aspectjweaver |
| 数据绑定 | Jackson | POJO 序列化为请求体 |
| 数据库 | MySQL + JDBC | 可选：本地无库时跳过 DB 用例与清理 |
| 构建 | Maven + Surefire | `testng.xml` 驱动执行 |

---

## 二、目录与核心类职责

| 路径 | 作用 |
|------|------|
| `com.tech.base.BaseClient` | 统一 `RequestSpecification`：BaseURL、JSON、日志、Allure、Trace/Curl 附件、**故障注入 Filter** |
| `com.tech.client.OrderClient` | 订单 API 封装：`POST /store/order`、`GET /store/order/{orderId}` |
| `com.tech.utils.ConfigReader` | 配置读取优先级：**JVM `-D`** > **环境变量** > `application.properties` |
| `com.tech.utils.DBUtil` | JDBC 执行 SQL、按 id 查询；`isAvailable()` 探测库是否可用 |
| `com.tech.utils.MyRetry` | TestNG `IRetryAnalyzer`：仅对**可恢复失败**重试，带次数上限与稳定 key |
| `com.tech.utils.RetryCleanupListener` | 用例**成功**后清理重试计数，避免下一轮用例沿用旧计数 |
| `com.tech.utils.FaultInjectionFilter` | 客户端侧延迟 / 概率 503，用于韧性演练（默认关闭） |
| `com.tech.testcases.OrderTest` | 参数化创建、**ITestContext 场景 key**、查询、Schema、DB 闭环、批次清理 |
| `com.tech.testcases.OrderConcurrencyTest` | 线程池并发下单，**独立业务标识**，与 Context 单 key 解耦 |
| `src/test/resources/testng.xml` | 默认套件 + `RetryCleanupListener` |
| `src/test/resources/testng-parallel.xml` | `parallel="classes"` 类级并行（多线程跑不同类） |
| `src/test/resources/schema/order_schema.json` | JSON Schema 校验响应结构 |

---

## 三、知识点（可背诵）

### 1. TestNG

- **`@DataProvider`**：多组数据驱动同一测试方法；参数含 `scenarioId` 便于区分场景。
- **`ITestContext`**：test 级「共享黑板」，适合用例间传值；**同一 key 并发写会竞态**，本项目用 `orderId_<scenarioId>`（如 `orderId_ok`）避免覆盖。
- **`dependsOnMethods`**：保证「先创建后查询」顺序；与 **parallel="methods"** 混用时需谨慎，依赖链建议保持可预期顺序。
- **`IRetryAnalyzer`**：失败时是否再跑；需与 **失败类型**、**计数存储** 设计结合。
- **`IInvokedMethodListener`**：在 `afterInvocation` 里做成功后的清理（与重试状态配合）。

### 2. REST Assured

- **`RequestSpecBuilder`**：复用 BaseURI、Header、Content-Type、Filter。
- **Filter**：请求前后横切能力（日志、Allure、Trace、故障注入）。
- **`JsonSchemaValidator.matchesJsonSchemaInClasspath`**：契约/结构校验，与状态码断言互补。

### 3. 稳定性与工程化

- **重试语义**：应对网络抖动、超时；**不应**对断言失败（`AssertionError`）无差别重试，否则掩盖真实缺陷。
- **稳定 key**：`qualifiedName + deepHashCode(parameters)`，避免 DataProvider/并行下实例字段错乱。
- **Flaky 与外部依赖**：公开 Swagger Petstore 对「非法参数」仍可能返回 200，断言用**区间或宽松策略**，并在注释中说明环境限制。
- **故障注入**：在客户端侧模拟延迟、503，验证超时、重试、降级等策略（**不**替代服务端混沌工程，但便于本地演示）。

### 4. 配置与安全

- **敏感信息**：密码等优先环境变量 / `DB_PASSWORD` 形式映射（见 `ConfigReader` 与 `application.properties` 注释）。
- **多环境**：`env.base_url` 可通过 `-D` 覆盖，便于 CI 指向不同环境。

### 5. 数据库（可选）

- **`DBUtil.isAvailable()`**：无库时 **Skip** DB 用例、跳过 `@AfterClass` 清理，避免本地/CI 因未装 MySQL 整批失败。
- **批次号 `batchLabel`**：写入 `status` 等可区分字段，`DELETE ... LIKE '%batch%'` 做**精准清理**，减少误删共享环境数据。

---

## 四、项目亮点（简历/面试话术）

1. **统一 HTTP 基座**：`BaseClient` 集中管理规范、可观测性（日志、Allure、Trace/Curl），新增接口客户端只关心业务路径与 body。
2. **智能重试 `MyRetry`**：仅当异常链为**超时、连接、DNS、SSL、部分 IOException** 等可恢复原因时重试；**断言失败不重试**；次数用 `ConcurrentHashMap` + 稳定 key；`RetryCleanupListener` 成功时清状态。
3. **ITestContext 使用规范**：场景维度 key（`orderId_ok`），避免多线程或多行 DataProvider 覆盖同一 attribute。
4. **并发用例 `OrderConcurrencyTest`**：多线程 + 每请求唯一 `status` 后缀，体现**数据隔离**意识，不依赖单 key 传参。
5. **客户端故障注入 `FaultInjectionFilter`**：可配置延迟与概率 503，与 `application.properties` / `-D` 联动，用于讲解**韧性测试与偶然故障**。
6. **DB 闭环与降级**：有库则「接口 → 落库 → 查库 → 清理」；无库则跳过，体现**环境自适应**。
7. **并行套件**：`testng-parallel.xml` 提供类级并行入口，便于扩展更多测试类时做并行回归。

---

## 五、运行与常用命令

```text
# 默认套件
mvn test

# 指定并行套件（需在 Surefire 中配置 suiteXmlFiles 或 IDE 指定）
mvn test -Dsurefire.suiteXmlFiles=src/test/resources/testng-parallel.xml

# 覆盖环境与故障注入（示例）
mvn test -Denv.base_url=https://petstore.swagger.io/v2 -Dfault.inject.enabled=true -Dfault.inject.latency.ms=500 -Dfault.inject.error.rate=0.1

# 数据库（若需跑 DB 用例）
mvn test -Ddb.user=root -Ddb.password=你的密码
```

Allure 报告：`mvn` 已配置 `allure.results.directory`，生成后可用 Allure CLI 打开报告（具体命令以团队规范为准）。

---

## 六、已知限制（面试加分：诚实边界）

- **Petstore 公开环境**：订单 id 可能复用或查询返回与预期不一致的演示行为；强一致、负向严格校验需自建 Mock/私有环境。
- **HTTP 503 由故障注入直接返回时**：若用例仍用「状态码 + 断言」判断失败，通常表现为 **`AssertionError`**，当前 **MyRetry 不会重试**——与「仅网络异常重试」的设计一致；若要对 503 响应做重试，需在业务层封装「可重试异常」或单独策略。
- **并行粒度**：`parallel="classes"` 相对安全；`parallel="methods"` 需重新审视 `dependsOnMethods` 与共享状态。

---

## 七、一句话项目描述（可直接贴简历）

基于 **TestNG + REST Assured** 的接口自动化项目，封装统一请求规范与 Allure 报告，实现**基于异常类型的智能重试**、**ITestContext 场景化传参**、**线程池并发与批次数据隔离**、**可选 JDBC 校验与精准清理**，并支持**客户端故障注入**用于韧性验证。

---

*文档与当前代码同步；若你新增用例或改配置 key，请同步更新本节中的命令与类名。*
