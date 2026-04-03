package com.mc.du.api.userstorage.example.mysql.typeconversion;

import com.mc.du.api.userstorage.example.mysql.MySqlConnectExample;
import com.mc.du.api.userstorage.framework.DataSource;
import com.mc.du.api.userstorage.example.mysql.MySqlRawDataSource;
import com.mc.du.api.userstorage.framework.DataManager;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.Optional;
import java.util.UUID;

@Deprecated
public final class DirectBukkitYamlMySqlCodec implements DataSource<UUID, YamlConfiguration> {

    private final MySqlRawDataSource mysql;

    /**
     * 编码器: 从{@link MySqlRawDataSource MySQL}获取的{@link String}数据，
     * 支持{@link DirectBukkitYamlMySqlCodec#loadRawData(UUID) 反序列}和
     * {@link DirectBukkitYamlMySqlCodec#saveRawData(UUID, YamlConfiguration) 序列化}为{@link YamlConfiguration}对象。
     *
     * @see DataManager
     * @see MySqlConnectExample
     * @see MySqlRawDataSource
     * @see DataSource
     *
     * @param mySqlDataSource 需要实现{@link MySqlConnectExample}的MySQL实例对象
     */
    public DirectBukkitYamlMySqlCodec(MySqlRawDataSource mySqlDataSource) {
        this.mysql = mySqlDataSource;
    }

    @Override
    public Optional<YamlConfiguration> loadRawData(UUID key) throws SQLException, InvalidConfigurationException {
        byte[] rawBytes = mysql.getSqlData(key);
        if (rawBytes == null) {
            return Optional.of(new YamlConfiguration());
        }
        try (
            ByteArrayInputStream bais = new ByteArrayInputStream(rawBytes);
            InputStreamReader reader = new InputStreamReader(bais, StandardCharsets.UTF_8)
        ) {
            YamlConfiguration yamlConfiguration = new YamlConfiguration();
            yamlConfiguration.load(reader);
            return Optional.of(yamlConfiguration);
        } catch (InvalidConfigurationException e) {
            throw new InvalidConfigurationException(e.getMessage(), e);
        } catch (IOException e) {
            throw new SQLException(e.getMessage(), e);
        }
    }

    @Override
    public void saveRawData(UUID key, YamlConfiguration rawData) throws Exception {
        if (rawData == null) return;
        try {
            String content = rawData.saveToString();
            mysql.setSqlData(key, content.getBytes(StandardCharsets.UTF_8));
        } catch (SQLException e) {
            throw new SQLException(e.getMessage(), e);
        }
    }

    @Override
    public void deleteRawData(UUID key, YamlConfiguration rawData) throws Exception {
        mysql.deleteSqlData(key);
    }

    @Override
    public YamlConfiguration deepCopy(YamlConfiguration obj) {
        if (obj == null) {
            return createEmpty();
        }
        try {
            String rawData = obj.saveToString();
            YamlConfiguration copy = new YamlConfiguration();
            copy.loadFromString(rawData);
            return copy;
        } catch (InvalidConfigurationException e) {
            return createEmpty();
        }
    }

    @Override
    public YamlConfiguration createEmpty() {
        return new YamlConfiguration();
    }

    @Override
    public void close() throws Exception {
        mysql.close();
    }

}
