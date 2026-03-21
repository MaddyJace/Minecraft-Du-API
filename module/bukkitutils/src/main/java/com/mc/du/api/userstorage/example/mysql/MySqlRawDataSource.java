package com.mc.du.api.userstorage.example.mysql;

import com.mc.du.api.userstorage.mysql.MySqlConnect;
import com.mc.du.api.userstorage.mysql.MySqlDataSource;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.UUID;

public final class MySqlRawDataSource implements MySqlDataSource<String>, AutoCloseable {

    private final MySqlConnect mysql;
    private final String database;
    private final String tableName;

    public MySqlRawDataSource(MySqlConnect connect) {
        this.mysql = connect;
        database = connect.getDatabaseName();
        tableName = connect.getTableName();
    }

    /**
     * 保存或更新玩家数据(Upsert逻辑)
     */
    @Override
    public void setSqlData(UUID uuid, String longtext) throws SQLException {
        // 使用 ON DUPLICATE KEY UPDATE 确保数据存在时更新，不存在时插入
        String sql = String.format(
                "INSERT INTO `%s` (uuid, data) VALUES (?, ?) " +
                        "ON DUPLICATE KEY UPDATE data = ?;", tableName);

        try (Connection conn = mysql.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, uuid.toString());
            ps.setString(2, longtext);
            ps.setString(3, longtext);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new SQLException(String.format("Failed to save %s from %s.%s. " +
                    "Please verify MySQL connection status.", uuid, database, tableName), e);
        }
    }

    /**
     * 获取玩家数据
     */
    @Override
    public String getSqlData(UUID uuid) throws SQLException {
        String sql = String.format("SELECT data FROM `%s` WHERE uuid = ? LIMIT 1;", tableName);
        try (Connection conn = mysql.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, uuid.toString());
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return rs.getString("data");
            } else {
                return null;
            }
        } catch (SQLException e) {
            throw new SQLException(String.format("Failed to fetch %s from %s.%s. " +
                    "Please verify MySQL connection status.", uuid, database, tableName), e);
        }
    }

    /**
     * 删除指定玩家的数据
     */
    @Override
    public int deleteSqlData(UUID uuid) throws SQLException {
        String sql = String.format("DELETE FROM `%s` WHERE uuid = ?;", tableName);
        try (Connection conn = mysql.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, uuid.toString());
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new SQLException(String.format("Failed to delete %s to %s.%s. " +
                    "Please verify MySQL connection status.", uuid, database, tableName), e);
        }
    }

    /**
     * 检查玩家数据是否存在
     */
    @Override
    public boolean hasSqlData(UUID uuid) throws SQLException {
        String sql = String.format("SELECT 1 FROM `%s` WHERE uuid = ? LIMIT 1;", tableName);
        try (Connection conn = mysql.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, uuid.toString());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    @Override
    public void close() throws Exception {
        mysql.close();
    }
}
