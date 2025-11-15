package com.census.util;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Properties;

/**
 * 数据库连接管理器 - 统一的ORM层
 * 使用HikariCP连接池管理数据库连接
 */
public class DatabaseConnectionManager {
    private static final Logger logger = LoggerFactory.getLogger(DatabaseConnectionManager.class);
    private static HikariDataSource dataSource;
    private static final String CONFIG_FILE = "database.properties";

    static {
        initializeDataSource();
    }

    private static void initializeDataSource() {
        try {
            Properties props = loadProperties();
            HikariConfig config = new HikariConfig();
            
            config.setDriverClassName(props.getProperty("db.driver"));
            config.setJdbcUrl(props.getProperty("db.url"));
            config.setUsername(props.getProperty("db.username"));
            config.setPassword(props.getProperty("db.password"));
            
            config.setMaximumPoolSize(Integer.parseInt(props.getProperty("db.pool.maxActive", "20")));
            config.setMinimumIdle(Integer.parseInt(props.getProperty("db.pool.minIdle", "5")));
            config.setConnectionTimeout(Long.parseLong(props.getProperty("db.pool.maxWait", "5000")));
            
            config.setConnectionTestQuery("SELECT 1");
            config.setPoolName("CensusSystemPool");
            
            dataSource = new HikariDataSource(config);
            logger.info("数据库连接池初始化成功");
        } catch (Exception e) {
            logger.error("数据库连接池初始化失败", e);
            throw new RuntimeException("无法初始化数据库连接池", e);
        }
    }

    private static Properties loadProperties() throws IOException {
        Properties props = new Properties();
        try (InputStream input = DatabaseConnectionManager.class.getClassLoader()
                .getResourceAsStream(CONFIG_FILE)) {
            if (input == null) {
                throw new IOException("无法找到配置文件: " + CONFIG_FILE);
            }
            props.load(input);
        }
        return props;
    }

    public static Connection getConnection() throws SQLException {
        if (dataSource == null) {
            throw new SQLException("数据源未初始化");
        }
        return dataSource.getConnection();
    }

    public static void closeConnection(Connection conn) {
        if (conn != null) {
            try {
                conn.close();
            } catch (SQLException e) {
                logger.error("关闭连接失败", e);
            }
        }
    }

    public static void shutdown() {
        if (dataSource != null && !dataSource.isClosed()) {
            dataSource.close();
            logger.info("数据库连接池已关闭");
        }
    }

    public static String getPoolStatus() {
        if (dataSource != null) {
            return String.format("连接池状态 - 活跃连接: %d, 空闲连接: %d, 总连接: %d",
                    dataSource.getHikariPoolMXBean().getActiveConnections(),
                    dataSource.getHikariPoolMXBean().getIdleConnections(),
                    dataSource.getHikariPoolMXBean().getTotalConnections());
        }
        return "连接池未初始化";
    }
}