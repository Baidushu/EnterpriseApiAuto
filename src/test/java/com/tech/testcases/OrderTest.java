package com.tech.testcases;

import com.tech.client.OrderClient;
import com.tech.pojo.Order;
import com.tech.utils.DBUtil;
import io.restassured.response.Response;
import org.testng.ITestContext;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.util.Map;

import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.assertj.core.api.Assertions.assertThat;

public class OrderTest {

    /**
     * 核心优化：数据提供者 (Data Provider)
     * 这里是一个二维数组，每一行代表一次独立的测试场景。
     * 字段依次为：商品ID, 购买数量, 预期的 HTTP 状态码
     */
    @DataProvider(name = "orderScenarios")
    public Object[][] getOrderData() {
        return new Object[][] {
                { 8899, 2, 200 },    // 场景1：正常下单
                { 9999, 0, 400 },    // 场景2：购买数量为0的边界测试 (假设业务要求拦截并返回400)
                { -1,   5, 400 }     // 场景3：非法的商品ID
        };
    }

    @Test(description = "步骤1：参数化执行订单创建", dataProvider = "orderScenarios")
    public void testCreateOrder(Integer productId, Integer qty, int expectedStatusCode, ITestContext context) {

        Order newOrder = new Order(productId, qty);
        Response response = OrderClient.createOrder(newOrder);

        // 校验状态码
        assertThat(response.statusCode())
                .as("校验不同场景下的状态码拦截")
                .isEqualTo(expectedStatusCode);

        // 👇 新增核心逻辑：如果是正向成功场景（200），则对其进行严格的契约结构扫描
        if (expectedStatusCode == 200) {
            response.then().assertThat()
                    .body(matchesJsonSchemaInClasspath("schema/order_schema.json"));

            // 提取 ID 供下游使用
            String dynamicOrderId = response.jsonPath().getString("id");
            context.setAttribute("global_order_id", dynamicOrderId);
        }
    }

    @Test(description = "步骤2：查询订单（演示狙击枪只查单个数据）", dependsOnMethods = "testCreateOrder",alwaysRun = true)
    public void testQueryOrder(ITestContext context) {
        // 1. 从上下文中取出刚刚下单成功生成的 动态订单号
        String savedOrderId = (String) context.getAttribute("global_order_id");

        if (savedOrderId != null) {
            // 2. 发起查询请求，拿到响应报文 (这个报文里可能有十几个字段)
            Response response = OrderClient.getOrderById(savedOrderId);

            // 3. 基础防线：先确保接口通了
            assertThat(response.statusCode()).isEqualTo(200);

            // 👇 核心修改：狙击枪模式启动！
            // 目标：我根本不管其他字段长什么样，我只要精确校验 "complete" 这个字段是不是等于 false

            // 动作 A：用 jsonPath() 像剥洋葱一样，把 complete 字段按布尔值(Boolean)提取出来
            boolean isComplete = response.jsonPath().getBoolean("complete");

            // 动作 B：用 AssertJ 进行极简断言
            assertThat(isComplete)
                    .as("精准校验新生成的订单，其完成状态必须是 false")
                    .isFalse();

            // 如果你想提取 petId 这个整数，狙击枪就是这样的：
            // int extractedPetId = response.jsonPath().getInt("petId");
            // assertThat(extractedPetId).isEqualTo(8899);
        }
    }

    @Test(description = "数据库闭环校验：下单 -> 模拟落盘 -> 校验库数据")
    public void testCreateOrderWithDBCheck() {
        // 1. 发请求拿到动态 ID
        Response response = OrderClient.createOrder(new Order(8899, 2));
        assertThat(response.statusCode()).isEqualTo(200);

        // 提取 ID (注意这里只定义一次！)
        long orderId = response.jsonPath().getLong("id");
        System.out.println("🚀 准备操作的订单 ID 是: " + orderId);

        // 2. 模拟后端落盘（演示用）
        String mockSql = String.format(
                "INSERT INTO orders (id, petId, quantity, status) VALUES (%d, 8899, 2, 'placed') " +
                        "ON DUPLICATE KEY UPDATE status='placed'",
                orderId
        );
        DBUtil.executeSQL(mockSql);

        // 3. 执行数据库查询
        Map<String, Object> dbData = DBUtil.getOrderFromDB(orderId);

        // 4. 关键：先断言 Map 不为空，否则后面拿不到 quantity 必然报 null
        assertThat(dbData).as("检查数据库中是否存在该订单记录").isNotEmpty();

        // 5. 终极断言
        // 注意：有些 JDBC 驱动返回的 Key 是大写的 "QUANTITY"，建议调试时打印一下 dbData 看看
        assertThat(dbData.get("quantity").toString())
                .as("校验数据库落盘数量是否一致")
                .isEqualTo("2");
    }
}