package com.tech.utils;

import org.testng.IRetryAnalyzer;
import org.testng.ITestResult;

import java.io.IOException;
import java.net.ConnectException;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;
import java.util.Arrays;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

public class MyRetry implements IRetryAnalyzer {

    private static final int MAX_RETRY = 2;
    private static final ConcurrentHashMap<String, AtomicInteger> ATTEMPTS = new ConcurrentHashMap<>();

    static void clearRetryState(ITestResult result) {
        ATTEMPTS.remove(stableKey(result));
    }

    private static String stableKey(ITestResult result) {
        return result.getMethod().getQualifiedName()
                + "#"
                + Arrays.deepHashCode(result.getParameters());
    }

    /**
     * 可重试：典型「偶然故障」——超时、连接失败、DNS 等。
     * 不重试：断言/业务不符（AssertionError），避免把真失败刷成偶发。
     */
    static boolean isRetryableFailure(Throwable t) {
        if (t == null) {
            return false;
        }
        for (Throwable cur = t; cur != null; cur = cur.getCause()) {
            if (cur instanceof AssertionError) {
                return false;
            }
            if (cur instanceof SocketTimeoutException
                    || cur instanceof ConnectException
                    || cur instanceof UnknownHostException) {
                return true;
            }
            if (cur instanceof javax.net.ssl.SSLException) {
                return true;
            }
            // Rest Assured / HttpClient 常见：连接池、链路中断等
            if (cur instanceof IOException && !(cur instanceof java.io.FileNotFoundException)) {
                String name = cur.getClass().getName();
                if (name.contains("Connect") || name.contains("Timeout") || name.contains("Socket")) {
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public boolean retry(ITestResult result) {
        if (result.isSuccess()) {
            return false;
        }
        Throwable err = result.getThrowable();
        if (!isRetryableFailure(err)) {
            System.out.println("⏭️ [Retry] 跳过重试（非网络类偶然故障）: "
                    + (err == null ? "null" : err.getClass().getSimpleName()));
            return false;
        }
        String key = stableKey(result);
        int attempt = ATTEMPTS.computeIfAbsent(key, k -> new AtomicInteger(0)).incrementAndGet();
        if (attempt <= MAX_RETRY) {
            System.out.println("🚩 [Retry] 正在为用例: " + result.getName() + " 发起第 " + attempt + " 次重试");
            return true;
        }
        ATTEMPTS.remove(key);
        return false;
    }
}
