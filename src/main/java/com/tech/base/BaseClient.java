package com.tech.base;

import com.tech.utils.ConfigReader;
import io.qameta.allure.restassured.AllureRestAssured; // 导入 Allure 过滤器
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.filter.log.RequestLoggingFilter;
import io.restassured.filter.log.ResponseLoggingFilter;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;

public class BaseClient {

    public static RequestSpecification getBaseSpec() {
        String baseUrl = ConfigReader.getProperty("env.base_url");

        return new RequestSpecBuilder()
                .setBaseUri(baseUrl)
                .setContentType(ContentType.JSON)
                .addFilter(new RequestLoggingFilter())
                .addFilter(new ResponseLoggingFilter())
                // 核心优化：将底层所有的请求和响应数据，自动格式化并塞进 Allure 网页报告中
                .addFilter(new AllureRestAssured())
                .build();
    }
}