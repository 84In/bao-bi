package com.stapimex.baobi.config;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Properties;

public final class DatabaseConnection {

    private static final Properties FILE_PROPS = loadFileProperties();
    private static volatile HikariDataSource dataSource;
    private static String activeSignature = "";

    private DatabaseConnection() {
    }

    private static Properties loadFileProperties() {
        Properties props = new Properties();
        try (InputStream in = DatabaseConnection.class.getResourceAsStream("/db.properties")) {
            if (in != null) {
                props.load(in);
            }
        } catch (IOException ignored) {
        }
        return props;
    }

    public static String getHost() {
        return resolve("db.host", "DB_HOST", "localhost");
    }

    public static String getPort() {
        return resolve("db.port", "DB_PORT", "3306");
    }

    public static String getDatabaseName() {
        return resolve("db.name", "DB_NAME", "bao_bi_tan_long_demo");
    }

    public static String getUsername() {
        return resolve("db.user", "DB_USER", "user");
    }

    public static String getPassword() {
        return resolve("db.password", "DB_PASSWORD", "LAN@xntl2025");
    }

    public static String buildJdbcUrl(String host, String port, String dbName) {
        return "jdbc:mariadb://" + host + ":" + port + "/" + dbName
                + "?useUnicode=true&characterEncoding=UTF-8"
                + "&serverTimezone=Asia/Ho_Chi_Minh&allowPublicKeyRetrieval=true";
    }

    public static Connection getConnection() throws SQLException {
        return getDataSource().getConnection();
    }

    public static HikariDataSource getDataSource() {
        String sig = currentSignature();
        HikariDataSource current = dataSource;
        if (current != null && !current.isClosed() && sig.equals(activeSignature)) {
            return current;
        }
        synchronized (DatabaseConnection.class) {
            sig = currentSignature();
            current = dataSource;
            if (current != null && !current.isClosed() && sig.equals(activeSignature)) {
                return current;
            }
            closeInternal();
            dataSource = createPool();
            activeSignature = sig;
            return dataSource;
        }
    }

    public static boolean testConnection(String host, String port, String dbName, String user, String pass)
            throws SQLException {
        HikariConfig cfg = baseConfig(host, port, dbName, user, pass);
        cfg.setPoolName("baobi-test-pool");
        cfg.setMaximumPoolSize(1);
        cfg.setMinimumIdle(0);
        cfg.setConnectionTimeout(5000);
        try (HikariDataSource testDs = new HikariDataSource(cfg);
             Connection conn = testDs.getConnection()) {
            return conn != null && !conn.isClosed();
        }
    }

    public static void applyServerConfig(String host, String port, String dbName, String user, String password) {
        if (host != null && !host.isBlank()) {
            System.setProperty("db.host", host.trim());
        }
        if (port != null && !port.isBlank()) {
            System.setProperty("db.port", port.trim());
        }
        if (dbName != null && !dbName.isBlank()) {
            System.setProperty("db.name", dbName.trim());
        }
        if (user != null && !user.isBlank()) {
            System.setProperty("db.user", user.trim());
        }
        if (password != null) {
            System.setProperty("db.password", password);
        }
        synchronized (DatabaseConnection.class) {
            closeInternal();
            activeSignature = "";
        }
    }

    private static String currentSignature() {
        return getHost() + "|" + getPort() + "|" + getDatabaseName() + "|" + getUsername() + "|" + getPassword();
    }

    public static void close() {
        synchronized (DatabaseConnection.class) {
            closeInternal();
            activeSignature = "";
        }
    }

    private static void closeInternal() {
        if (dataSource != null && !dataSource.isClosed()) {
            dataSource.close();
        }
        dataSource = null;
    }

    private static HikariDataSource createPool() {
        HikariConfig cfg = baseConfig(
                getHost(), getPort(), getDatabaseName(), getUsername(), getPassword()
        );
        cfg.setPoolName("baobi-hikari-pool");
        cfg.setMaximumPoolSize(10);
        cfg.setMinimumIdle(2);
        cfg.setConnectionTimeout(10000);
        cfg.setIdleTimeout(300_000);
        cfg.setMaxLifetime(1_800_000);
        cfg.setKeepaliveTime(120_000);
        return new HikariDataSource(cfg);
    }

    private static HikariConfig baseConfig(String host, String port, String dbName, String user, String pass) {
        HikariConfig cfg = new HikariConfig();
        cfg.setJdbcUrl(buildJdbcUrl(host, port, dbName));
        cfg.setUsername(user);
        cfg.setPassword(pass);
        cfg.setDriverClassName("org.mariadb.jdbc.Driver");
        cfg.addDataSourceProperty("cachePrepStmts", "true");
        cfg.addDataSourceProperty("prepStmtCacheSize", "250");
        cfg.addDataSourceProperty("prepStmtCacheSqlLimit", "2048");
        return cfg;
    }

    private static String resolve(String sysKey, String envKey, String fallback) {
        String sysVal = System.getProperty(sysKey);
        if (sysVal != null && !sysVal.isBlank()) {
            return sysVal.trim();
        }
        String envVal = System.getenv(envKey);
        if (envVal != null && !envVal.isBlank()) {
            return envVal.trim();
        }
        String fileVal = FILE_PROPS.getProperty(sysKey);
        if (fileVal != null && !fileVal.isBlank()) {
            return fileVal.trim();
        }
        return fallback;
    }
}