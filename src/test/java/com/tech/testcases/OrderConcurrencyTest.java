package com.tech.testcases;

import com.tech.client.OrderClient;
import com.tech.pojo.Order;
import com.tech.utils.DBUtil;
import io.restassured.response.Response;
import org.testng.annotations.AfterClass;
import org.testng.annotations.Test;

import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 并发创建订单：验证「多线程 + 独立业务标识」下的行为，与 ITestContext 单 key 传递解耦。
 */
public class OrderConcurrencyTest {

    private final String batchLabel = "AUTO_CONC_" + UUID.randomUUID().toString().substring(0, 8);

    @Test(description = "多线程并发下单：全部应成功（依赖外部服务可用）")
    public void parallelCreatesShouldSucceed() throws InterruptedException {
        int threads = 10;
        ExecutorService pool = Executors.newFixedThreadPool(5);
        CountDownLatch latch = new CountDownLatch(threads);
        AtomicInteger ok = new AtomicInteger();

        for (int i = 0; i < threads; i++) {
            final int idx = i;
            pool.submit(() -> {
                try {
                    Order order = new Order(8899, 1);
                    order.setStatus("placed_" + batchLabel + "_" + idx);
                    Response response = OrderClient.createOrder(order);
                    if (response.statusCode() == 200) {
                        ok.incrementAndGet();
                    }
                } finally {
                    latch.countDown();
                }
            });
        }

        assertThat(latch.await(90, TimeUnit.SECONDS)).as("并发任务应在时限内结束").isTrue();
        pool.shutdown();
        assertThat(ok.get()).as("并发成功数应等于请求数").isEqualTo(threads);
    }

    @AfterClass(alwaysRun = true)
    public void tearDown() {
        if (!DBUtil.isAvailable()) {
            System.out.println("⚠️ [OrderConcurrencyTest] 数据库不可用，跳过清理");
            return;
        }
        System.out.println("🧹 [OrderConcurrencyTest] 清理批次 " + batchLabel);
        String cleanupSql = "DELETE FROM orders WHERE status LIKE '%" + batchLabel + "%'";
        DBUtil.executeSQL(cleanupSql);
    }
}
