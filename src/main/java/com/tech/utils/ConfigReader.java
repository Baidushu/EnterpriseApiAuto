package com.tech.utils;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public class ConfigReader {
    private static Properties props = new Properties();

    static {
        try {
            // 1. 加载默认配置文件
            InputStream is = ConfigReader.class.getClassLoader().getResourceAsStream("application.properties");
            props.load(is);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public static String getProperty(String key) {
        // 【核心修改点】：先去系统变量（命令行 -D）里找，找不到再去配置文件里找
        // 这样你执行 mvn test -Denv=prod 时，代码会优先拿 prod
        String systemValue = System.getProperty(key);
        return (systemValue != null) ? systemValue : props.getProperty(key);
    }
}