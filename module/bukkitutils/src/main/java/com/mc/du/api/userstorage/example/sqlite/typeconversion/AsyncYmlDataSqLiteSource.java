package com.mc.du.api.userstorage.example.sqlite.typeconversion;

import com.mc.du.api.userstorage.example.sqlite.SqLiteRawDataSource;
import com.mc.du.api.userstorage.framework.DataContainer;
import com.mc.du.api.userstorage.framework.DataSource;
import com.mc.du.api.userstorage.sqlite.SqLiteMetadata;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

import java.sql.SQLException;
import java.util.Optional;
import java.util.UUID;

/**
 * 适用于 Bukkit/Spigot 的 YamlConfiguration 数据源！
 */
public final class AsyncYmlDataSqLiteSource implements DataSource<UUID, DataContainer<YamlConfiguration>> {
    private final SqLiteRawDataSource sqlite;
    private final SqLiteMetadata metadata;

    public AsyncYmlDataSqLiteSource(SqLiteRawDataSource sqlite, SqLiteMetadata metadata) {
        this.sqlite = sqlite;
        this.metadata = metadata;
    }

    @Override
    public Optional<DataContainer<YamlConfiguration>> loadRawData(UUID key) throws Exception {
        String rawYml = sqlite.getSqlData(key);
        if (rawYml == null || rawYml.isEmpty()) {
            return Optional.empty();
        }
        YamlConfiguration yaml = new YamlConfiguration();
        try {
            yaml.load(rawYml);
        } catch (InvalidConfigurationException e) {
            throw new RuntimeException("Failed to parse YAML content for key: " + key, e);
        }
        return Optional.of(new DataContainer<>(yaml, metadata));
    }

    @Override
    public void saveRawData(UUID key, DataContainer<YamlConfiguration> value) throws Exception {
        if (value == null || value.isNull()) return;
        value.read(yaml -> {
            try {
                // 使用 saveToString 获取内容，再转换为字节数组存入 MySQL
                String yamlContent = yaml.saveToString();
                sqlite.setSqlData(key, yamlContent);
            } catch (SQLException e) {
                throw new RuntimeException(e.getMessage(), e);
            }
            return null;
        });
    }

    @Override
    public void deleteRawData(UUID key, DataContainer<YamlConfiguration> value) throws Exception {
        sqlite.deleteSqlData(key);
    }

    @Override
    public DataContainer<YamlConfiguration> deepCopy(DataContainer<YamlConfiguration> value) {
        return value;
    }

    @Override
    public DataContainer<YamlConfiguration> createEmpty() {
        return new DataContainer<>(new YamlConfiguration(), metadata);
    }

    @Override
    public void close() throws Exception {
        sqlite.close();
    }
}
