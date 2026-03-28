package com.tech.utils;

import org.testng.IInvokedMethod;
import org.testng.IInvokedMethodListener;
import org.testng.ITestResult;

/**
 * 与 {@link MyRetry} 配套：用例成功时清掉重试计数，避免下一轮执行沿用旧计数。
 */
public class RetryCleanupListener implements IInvokedMethodListener {

    @Override
    public void afterInvocation(IInvokedMethod method, ITestResult testResult) {
        if (testResult.isSuccess()) {
            MyRetry.clearRetryState(testResult);
        }
    }
}
