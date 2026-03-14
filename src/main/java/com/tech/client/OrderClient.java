package com.tech.client;

import com.tech.base.BaseClient;
import com.tech.pojo.Order; // 导入刚刚写的 POJO
import io.restassured.RestAssured;
import io.restassured.response.Response;

public class OrderClient {

    /**
     * @param orderPayload 这里不再接收 String，而是直接接收 Order 对象！
     */
    public static Response createOrder(Order orderPayload) {
        return RestAssured.given()
                .spec(BaseClient.getBaseSpec()) // 套用全局模板 (包含域名、日志拦截)
                .body(orderPayload)             // ⚠️ 核心：直接把 Java 对象塞进去！
                .when()
                // 我们依然用公开的 swagger 靶场模拟一个创建订单的动作
                .post("/store/order");
    }
    /**
     * 根据订单 ID 查询订单信息
     */
    public static Response getOrderById(String orderId) {
        return RestAssured.given()
                .spec(BaseClient.getBaseSpec())
                // 核心 API：注入 RESTful 路径参数，它会自动替换 URL 里的 {orderId}
                .pathParam("orderId", orderId)
                .when()
                .get("/store/order/{orderId}");
    }
}