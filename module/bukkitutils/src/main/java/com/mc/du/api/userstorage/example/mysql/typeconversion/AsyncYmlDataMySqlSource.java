package com.mc.du.api.userstorage.example.mysql.typeconversion;

import com.mc.du.api.userstorage.example.mysql.MySqlRawDataSource;
import com.mc.du.api.userstorage.framework.DataContainer;
import com.mc.du.api.userstorage.framework.DataSource;
import com.mc.du.api.userstorage.mysql.MySqlMetadata;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.Optional;
import java.util.UUID;

/**
 * 适用于 Bukkit/Spigot 的 YamlConfiguration 数据源！
 */
public final class AsyncYmlDataMySqlSource implements DataSource<UUID, DataContainer<YamlConfiguration>> {

    private final MySqlRawDataSource mysql;
    private final MySqlMetadata metadata;

    public AsyncYmlDataMySqlSource(MySqlRawDataSource mysql, MySqlMetadata metadata) {
        this.mysql = mysql;
        this.metadata = metadata;
    }

    @Override
    public Optional<DataContainer<YamlConfiguration>> loadRawData(UUID key) throws Exception {
        byte[] rawData = mysql.getSqlData(key);
        if (rawData == null || rawData.length == 0) return Optional.empty();

        // 将数据库读取的字节数组转换为字符串
        String yamlContent = new String(rawData, StandardCharsets.UTF_8);
        YamlConfiguration yaml = new YamlConfiguration();
        try {
            yaml.loadFromString(yamlContent);
        } catch (InvalidConfigurationException e) {
            throw new RuntimeException("Failed to parse YAML content for key: " + key, e);
        }

        return Optional.of(new DataContainer<>(yaml, metadata));
    }

    @Override
    public void saveRawData(UUID key, DataContainer<YamlConfiguration> value) throws SQLException {
        if (value == null || value.isNull()) return;

        value.read(yaml -> {
            try {
                // 使用 saveToString 获取内容，再转换为字节数组存入 MySQL
                String yamlContent = yaml.saveToString();
                byte[] bytes = yamlContent.getBytes(StandardCharsets.UTF_8);
                mysql.setSqlData(key, bytes);
            } catch (SQLException e) {
                throw new RuntimeException(e.getMessage(), e);
            }
            return null;
        });
    }

    @Override
    public void deleteRawData(UUID key, DataContainer<YamlConfiguration> value) throws SQLException {
        mysql.deleteSqlData(key);
    }

    @Override
    public DataContainer<YamlConfiguration> deepCopy(DataContainer<YamlConfiguration> value) {
        if (value == null || value.isNull()) return null;

        YamlConfiguration copiedYaml = value.read(originalYaml -> {
            YamlConfiguration newConfig = new YamlConfiguration();
            try {
                // 使用字符串中转实现安全深拷贝，可以保留数据和注释
                String yamlContent = originalYaml.saveToString();
                newConfig.loadFromString(yamlContent);
                return newConfig;
            } catch (InvalidConfigurationException e) {
                throw new RuntimeException("Failed to deep copy YamlConfiguration", e);
            }
        });

        return new DataContainer<>(copiedYaml, metadata);
    }

    @Override
    public DataContainer<YamlConfiguration> createEmpty() {
        return new DataContainer<>(new YamlConfiguration(), metadata);
    }

    @Override
    public void close() throws Exception {
        mysql.close();
    }
}