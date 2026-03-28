package com.tech.utils;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public class ConfigReader {
    private static Properties props = new Properties();

    static {
        try (InputStream is = ConfigReader.class.getClassLoader().getResourceAsStream("application.properties")) {
            props.load(is);
        } catch (IOException e) {
            throw new RuntimeException("无法加载配置文件 application.properties", e);
        }
    }

    public static String getProperty(String key) {
        // 优先级：JVM -D 参数 > 环境变量 > 配置文件
        String systemValue = System.getProperty(key);
        if (systemValue != null) return systemValue;

        // 支持敏感配置从环境变量读取，key 转大写下划线格式，如 db.password -> DB_PASSWORD
        String envKey = key.toUpperCase().replace(".", "_");
        String envValue = System.getenv(envKey);
        if (envValue != null) return envValue;

        return props.getProperty(key);
    }
}