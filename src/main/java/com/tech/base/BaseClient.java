package com.tech.base;

import com.tech.utils.ConfigReader;
import com.tech.utils.FaultInjectionFilter;
import io.qameta.allure.Allure;
import io.qameta.allure.restassured.AllureRestAssured;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.filter.log.RequestLoggingFilter;
import io.restassured.filter.log.ResponseLoggingFilter;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;
import io.restassured.response.Response;

public class BaseClient {

    public static RequestSpecification getBaseSpec() {
        String baseUrl = ConfigReader.getProperty("env.base_url");

        return new RequestSpecBuilder()
                .setBaseUri(baseUrl)
                // 1. 显式设置请求和响应都必须是 JSON
                .setContentType(ContentType.JSON)
                .addHeader("Accept", "application/json")
                .addFilter(new FaultInjectionFilter())
                // 2. 亮点实装：Trace-ID 拦截器
                .addFilter((requestSpec, responseSpec, ctx) -> {
                    Response response = ctx.next(requestSpec, responseSpec);
                    // 尝试从响应头拿 Trace-ID，有则附到 Allure 报告，方便开发查链路
                    String traceId = response.getHeader("X-Trace-Id");
                    if (traceId != null) {
                        Allure.addAttachment("System-Trace-ID", traceId);
                    } else {
                        // 降级兜底：没有 Trace-ID 时附上可复现的 Curl 命令
                        String curl = String.format("curl -X %s '%s'",
                                requestSpec.getMethod(), requestSpec.getURI());
                        Allure.addAttachment("Curl-Command", curl);
                    }
                    return response;
                })
                .addFilter(new RequestLoggingFilter())
                .addFilter(new ResponseLoggingFilter())
                .addFilter(new AllureRestAssured())
                .build();
    }
}