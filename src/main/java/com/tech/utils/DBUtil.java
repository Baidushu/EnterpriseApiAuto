package com.tech.utils;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

public class DBUtil {

    /** 无库或凭证未配时返回 false，便于用例跳过 DB 断言与清理 */
    public static boolean isAvailable() {
        try (Connection ignored = getConnection()) {
            return true;
        } catch (SQLException e) {
            return false;
        }
    }

    // 1. 获取连接：去 application.properties 拿钥匙开门
    public static Connection getConnection() throws SQLException {
        String url = ConfigReader.getProperty("db.url");
        String user = ConfigReader.getProperty("db.user");
        String password = ConfigReader.getProperty("db.password");
        return DriverManager.getConnection(url, user, password);
    }

    // 2. 模拟落盘：在演示时，手动往库里塞数据
    public static void executeSQL(String sql) {
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement()) {
            System.out.println("🔧 [DBUtil] 正在执行 SQL: " + sql);
            stmt.execute(sql);
            System.out.println("✅ [DBUtil] SQL 执行成功！");
        } catch (SQLException e) {
            throw new RuntimeException("[DBUtil] SQL 执行失败: " + sql, e);
        }
    }

    // 3. 查库断言：看看后端（或模拟脚本）存的数据对不对
    public static Map<String, Object> getOrderFromDB(long orderId) {
        String sql = "SELECT * FROM orders WHERE id = ?";
        Map<String, Object> result = new HashMap<>();

        try (Connection conn = getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setLong(1, orderId);
            System.out.println("🔍 [DBUtil] 正在查询 ID 为 " + orderId + " 的订单...");

            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    // 只要查到了，就把字段塞进 Map
                    result.put("id", rs.getLong("id"));
                    result.put("petId", rs.getInt("petId"));
                    result.put("quantity", rs.getInt("quantity"));
                    result.put("status", rs.getString("status"));
                    System.out.println("🎯 [DBUtil] 查询成功，库中 quantity 为: " + result.get("quantity"));
                } else {
                    System.err.println("⚠️ [DBUtil] 警告：数据库中找不到 ID 为 " + orderId + " 的记录！这就是导致 null 的原因。");
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("[DBUtil] 查询 orderId=" + orderId + " 时发生异常", e);
        }
        return result;
    }
}