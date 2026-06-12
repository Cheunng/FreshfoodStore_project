package org.example;

import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * 负责数据库连接
 *
 * 从 classpath 下的 config.properties 读取数据库连接信息。
 * 若 config.properties 不存在（比如新 clone 的仓库），
 * 则回退读取 config.example.properties 并提示用户修改。
 */
public class Database {

    private static final String CONFIG_FILE = "config.properties";
    private static final String EXAMPLE_FILE = "config.example.properties";

    private String url;
    private String user;
    private String password;
    private Connection conn;

    public void connect() {
        Properties props = loadConfig();
        url = props.getProperty("db.url");
        user = props.getProperty("db.user");
        password = props.getProperty("db.password");

        try {
            conn = DriverManager.getConnection(url, user, password);
            System.out.println("数据库连接成功！");
        } catch (SQLException e) {
            System.out.println("数据库连接失败: " + e.getMessage());
            System.exit(1);
        }
    }

    /** 加载配置，优先 config.properties，否则回退到模板并提示 */
    private Properties loadConfig() {
        Properties props = new Properties();

        // 1) 先尝试加载真实配置
        try (InputStream in = getClass().getClassLoader().getResourceAsStream(CONFIG_FILE)) {
            if (in != null) {
                props.load(in);
                return props;
            }
        } catch (Exception ignored) {
        }

        // 2) 回退到示例配置
        try (InputStream in = getClass().getClassLoader().getResourceAsStream(EXAMPLE_FILE)) {
            if (in != null) {
                props.load(in);
                System.out.println("⚠ 正在使用 config.example.properties，请复制为 config.properties 并填入真实信息。");
                return props;
            }
        } catch (Exception ignored) {
        }

        System.out.println("❌ 找不到数据库配置文件！");
        System.exit(1);
        return null;
    }

    public Connection getConnection() {
        return conn;
    }
}
