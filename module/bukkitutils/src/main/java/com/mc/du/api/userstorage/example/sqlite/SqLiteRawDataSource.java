package com.mc.du.api.userstorage.example.sqlite;
import com.mc.du.api.userstorage.mysql.MySqlDataSource;
import com.mc.du.api.userstorage.sqlite.SqLiteConnect;
import com.mc.du.api.userstorage.sqlite.SqlLiteDataSource;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.UUID;

public final class SqLiteRawDataSource implements SqlLiteDataSource<String>, AutoCloseable {

    private final SqLiteConnect sqlite; // 接口复用
    private final String tableName;

    public SqLiteRawDataSource(SqLiteConnect connect) {
        this.sqlite = connect;
        this.tableName = connect.getTableName();
    }

    @Override
    public void setSqlData(UUID uuid, String data) throws SQLException {
        String sql = String.format("INSERT OR REPLACE INTO `%s` (uuid, data) VALUES (?, ?);", tableName);
        try (
            Connection conn = sqlite.getConnection();
            PreparedStatement ps = conn.prepareStatement(sql)
        ) {
            ps.setString(1, uuid.toString());
            ps.setString(2, data);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new SQLException("Failed to save SQLite data for " + uuid, e);
        }
    }

    @Override
    public String getSqlData(UUID uuid) throws SQLException {
        String sql = String.format("SELECT data FROM `%s` WHERE uuid = ?;", tableName);
        try (
            Connection conn = sqlite.getConnection();
            PreparedStatement ps = conn.prepareStatement(sql)
        ) {
            ps.setString(1, uuid.toString());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getString("data");
                }
                return null;
            }
        }
    }

    @Override
    public int deleteSqlData(UUID uuid) throws SQLException {
        String sql = String.format("DELETE FROM `%s` WHERE uuid = ?;", tableName);
        try (
            Connection conn = sqlite.getConnection();
            PreparedStatement ps = conn.prepareStatement(sql)
        ) {
            ps.setString(1, uuid.toString());
            return ps.executeUpdate();
        }
    }

    @Override
    public boolean hasSqlData(UUID uuid) throws SQLException {
        String sql = String.format("SELECT 1 FROM `%s` WHERE uuid = ? LIMIT 1;", tableName);
        try (
            Connection conn = sqlite.getConnection();
            PreparedStatement ps = conn.prepareStatement(sql)
        ) {
            ps.setString(1, uuid.toString());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    @Override
    public void close() throws Exception {
        sqlite.close();
    }
}
