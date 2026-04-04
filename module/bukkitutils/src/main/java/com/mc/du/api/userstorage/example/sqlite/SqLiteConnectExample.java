package com.mc.du.api.userstorage.example.sqlite;

import com.mc.du.api.userstorage.sqlite.SqLiteConnect;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import java.io.File;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

public final class SqLiteConnectExample implements AutoCloseable, SqLiteConnect {

    private final String tableName;
    private final HikariDataSource dataSource;

    public SqLiteConnectExample(File folder, String fileName, String table) throws SQLException {
        if (!folder.exists()) folder.mkdirs();

        File dbFile = new File(folder, fileName);
        this.tableName = table;

        // 初始化 HikariCP
        HikariConfig config = new HikariConfig();
        // SQLite 连接字符串格式: jdbc:sqlite:文件绝对路径
        config.setJdbcUrl("jdbc:sqlite:" + dbFile.getAbsolutePath());
        config.setDriverClassName("org.sqlite.JDBC");
        // 优化参数(建议限制连接数，因为SQLite的文件锁特性)
        config.setMaximumPoolSize(1);
        config.setPoolName("SQLitePool-" + fileName);
        this.dataSource = new HikariDataSource(config);
        createTableIfNotExists();
    }

    private void createTableIfNotExists() throws SQLException {
        String sql = String.format(
                "CREATE TABLE IF NOT EXISTS %s (" +
                        "  uuid VARCHAR(36) NOT NULL PRIMARY KEY," +
                        "  data TEXT" +
                        ");", tableName);
        try (Connection conn = dataSource.getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.executeUpdate(sql);
        }
    }

    @Override
    public String getDatabaseName() {
        return "main"; // SQLite 默认数据库名为 main
    }

    @Override
    public String getTableName() {
        return tableName;
    }

    @Override
    public Connection getConnection() throws SQLException {
        return dataSource.getConnection();
    }

    @Override
    public void close() {
        if (dataSource != null && !dataSource.isClosed()) {
            dataSource.close();
        }
    }
}
