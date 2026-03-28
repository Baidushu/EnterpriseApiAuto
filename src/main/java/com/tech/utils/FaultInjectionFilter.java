package com.tech.utils;

import io.restassured.builder.ResponseBuilder;
import io.restassured.filter.Filter;
import io.restassured.filter.FilterContext;
import io.restassured.response.Response;
import io.restassured.specification.FilterableRequestSpecification;
import io.restassured.specification.FilterableResponseSpecification;

import java.util.concurrent.ThreadLocalRandom;

/**
 * 客户端侧故障注入：用于演练超时、下游不可用等场景（面试可讲「可控混沌 / 韧性验证」）。
 * 默认关闭，通过 fault.inject.* 配置开启。
 */
public class FaultInjectionFilter implements Filter {

    @Override
    public Response filter(
            FilterableRequestSpecification requestSpec,
            FilterableResponseSpecification responseSpec,
            FilterContext ctx) {
        if (!isEnabled()) {
            return ctx.next(requestSpec, responseSpec);
        }

        int latencyMs = parseInt("fault.inject.latency.ms", 0);
        if (latencyMs > 0) {
            try {
                Thread.sleep(latencyMs);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return ctx.next(requestSpec, responseSpec);
            }
        }

        double rate = parseDouble("fault.inject.error.rate", 0.0);
        if (rate > 0 && ThreadLocalRandom.current().nextDouble() < rate) {
            return new ResponseBuilder()
                    .setStatusCode(503)
                    .setHeader("Content-Type", "application/json")
                    .setBody("{\"message\":\"injected 503\"}")
                    .build();
        }

        return ctx.next(requestSpec, responseSpec);
    }

    private static boolean isEnabled() {
        String v = ConfigReader.getProperty("fault.inject.enabled");
        return v != null && Boolean.parseBoolean(v.trim());
    }

    private static int parseInt(String key, int defaultValue) {
        String v = ConfigReader.getProperty(key);
        if (v == null || v.isBlank()) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(v.trim());
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    private static double parseDouble(String key, double defaultValue) {
        String v = ConfigReader.getProperty(key);
        if (v == null || v.isBlank()) {
            return defaultValue;
        }
        try {
            return Double.parseDouble(v.trim());
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }
}
