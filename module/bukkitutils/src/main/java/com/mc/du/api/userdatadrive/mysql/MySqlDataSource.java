package com.mc.du.api.userdatadrive.mysql;

import com.mc.du.api.userdatadrive.framework.DataSource;
import com.mc.du.api.userdatadrive.utils.OfflinePlayer;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;
import java.util.UUID;

public final class MySqlDataSource implements DataSource {

    private final MySqlConnectDrive mysql;
    private final String database;
    private final String tableName;

    public MySqlDataSource(MySqlConnectDrive connect) {
        this.mysql = connect;
        database = connect.getDatabaseName();
        tableName = connect.getTableName();
    }

    @Override
    public Optional<String> loadRawData(UUID uuid) throws SQLException {
        try {
            return getSqlData(uuid);
        } catch (SQLException e) {
            String name = OfflinePlayer.getName(uuid);
            throw new SQLException("Failed to fetch " + name + "(" + uuid + ") from " +
                    database + "." + tableName + ". Please verify MySQL connection status.", e);
        }
    }

    @Override
    public void saveRawData(UUID uuid, String rawData) throws SQLException {
        try {
            setSqlData(uuid, rawData);
        } catch (SQLException e) {
            throw new SQLException("Failed to save " + uuid + " from " +
                    database + "." + tableName + ". Please verify MySQL connection status.", e);
        }
    }

    @Override
    public void deleteData(UUID uuid) throws SQLException {
        try {
            deleteSqlData(uuid);
        } catch (SQLException e) {
            String name = OfflinePlayer.getName(uuid);
            throw new SQLException("Failed to delete " + name + "(" + uuid + ") to " +
                    database + "." + tableName + ". Please verify MySQL connection status.", e);
        }
    }

    @Override
    public void close() {
        try {
            mysql.close();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    // ---------------------------------------------------------------------------------
    // 核心业务功能(同步方法，建议调用时异步包裹)
    // ---------------------------------------------------------------------------------

    /**
     * 保存或更新玩家数据(Upsert逻辑)
     */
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
        }
    }

    /**
     * 获取玩家数据
     */
    public Optional<String> getSqlData(UUID uuid) throws SQLException {
        String sql = String.format("SELECT data FROM `%s` WHERE uuid = ? LIMIT 1;", tableName);

        try (Connection conn = mysql.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, uuid.toString());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.ofNullable(rs.getString("data"));
                }
            }
        }
        return Optional.empty();
    }

    /**
     * 删除指定玩家的数据
     */
    public int deleteSqlData(UUID uuid) throws SQLException {
        String sql = String.format("DELETE FROM `%s` WHERE uuid = ?;", tableName);
        try (Connection conn = mysql.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, uuid.toString());
            return ps.executeUpdate();
        }
    }

    /**
     * 检查玩家数据是否存在
     */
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

}
