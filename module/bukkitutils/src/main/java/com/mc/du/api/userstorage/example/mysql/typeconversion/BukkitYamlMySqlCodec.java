package com.mc.du.api.userstorage.example.mysql.typeconversion;

import com.mc.du.api.userstorage.example.mysql.MySqlConnectExample;
import com.mc.du.api.userstorage.framework.DataSource;
import com.mc.du.api.userstorage.example.mysql.MySqlRawDataSource;
import com.mc.du.api.userstorage.framework.UserDataManager;
import com.mc.du.api.userstorage.utils.YmlUtils;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

import java.sql.SQLException;
import java.util.Optional;
import java.util.UUID;

public final class BukkitYamlMySqlCodec implements DataSource<YamlConfiguration> {

    private final MySqlRawDataSource mysql;

    /**
     * 编码器: 从{@link MySqlRawDataSource MySQL}获取的{@link String}数据，
     * 支持{@link BukkitYamlMySqlCodec#loadRawData(UUID) 反序列}和
     * {@link BukkitYamlMySqlCodec#saveRawData(UUID, YamlConfiguration) 序列化}为{@link YamlConfiguration}对象。
     *
     * @see UserDataManager
     * @see MySqlConnectExample
     * @see MySqlRawDataSource
     * @see DataSource
     *
     * @param mySqlDataSource 需要实现{@link MySqlConnectExample}的MySQL实例对象
     */
    public BukkitYamlMySqlCodec(MySqlRawDataSource mySqlDataSource) {
        this.mysql = mySqlDataSource;
    }

    @Override
    public Optional<YamlConfiguration> loadRawData(UUID uuid) throws Exception {
        try {
            String rawData = mysql.getSqlData(uuid);
            return Optional.of(YmlUtils.checkJson(rawData));
        } catch (InvalidConfigurationException e) {
            throw new InvalidConfigurationException(e.getMessage(), e);
        } catch (SQLException e) {
            throw new SQLException(e.getMessage(), e);
        }
    }

    @Override
    public void saveRawData(UUID uuid, YamlConfiguration rawData) throws Exception {
        try {
            String jsonString = rawData.saveToString();
            mysql.setSqlData(uuid, jsonString);
        } catch (SQLException e) {
            throw new SQLException(e.getMessage(), e);
        }
    }

    @Override
    public void deleteData(UUID uuid, YamlConfiguration rawData) throws Exception {
        try {
            mysql.deleteSqlData(uuid);
        } catch (SQLException e) {
            throw new SQLException(e.getMessage(), e);
        }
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
