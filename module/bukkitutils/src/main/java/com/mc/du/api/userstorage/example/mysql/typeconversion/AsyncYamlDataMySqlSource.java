package com.mc.du.api.userstorage.example.mysql.typeconversion;

import dev.dejvokep.boostedyaml.YamlDocument;
import dev.dejvokep.boostedyaml.settings.dumper.DumperSettings;
import dev.dejvokep.boostedyaml.settings.general.GeneralSettings;
import dev.dejvokep.boostedyaml.settings.loader.LoaderSettings;
import dev.dejvokep.boostedyaml.settings.updater.UpdaterSettings;

import com.mc.du.api.userstorage.example.mysql.MySqlRawDataSource;
import com.mc.du.api.userstorage.framework.DataContainer;
import com.mc.du.api.userstorage.framework.DataSource;
import com.mc.du.api.userstorage.mysql.MySqlMetadata;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.Optional;
import java.util.UUID;

/**
 * 适用于跨平台的 BoostedYaml 数据源！
 */
public final class AsyncYamlDataMySqlSource implements DataSource<UUID, DataContainer<YamlDocument>> {

    private final MySqlRawDataSource mysql;
    private final MySqlMetadata metadata;

    // BoostedYaml 配置
    private static final GeneralSettings GENERAL_SETTINGS = GeneralSettings.DEFAULT;
    private static final LoaderSettings LOADER_SETTINGS = LoaderSettings.builder().setAutoUpdate(true).build();
    private static final DumperSettings DUMPER_SETTINGS = DumperSettings.DEFAULT;
    private static final UpdaterSettings UPDATER_SETTINGS = UpdaterSettings.DEFAULT;

    public AsyncYamlDataMySqlSource(MySqlRawDataSource mysql, MySqlMetadata metadata) {
        this.mysql = mysql;
        this.metadata = metadata;
    }

    @Override
    public Optional<DataContainer<YamlDocument>> loadRawData(UUID key) throws IOException, SQLException {
        String rawYaml = mysql.getSqlData(key);
        if (rawYaml == null || rawYaml.isEmpty()) return Optional.empty();
        try (InputStream stream = new ByteArrayInputStream(rawYaml.getBytes(StandardCharsets.UTF_8))) {
            YamlDocument document = YamlDocument.create(stream, GENERAL_SETTINGS, LOADER_SETTINGS, DUMPER_SETTINGS, UPDATER_SETTINGS);
            return Optional.of(new DataContainer<>(document, metadata));
        }
    }

    @Override
    public void saveRawData(UUID key, DataContainer<YamlDocument> value) throws SQLException {
        if (value == null || value.isNull()) return;

        value.read(doc -> {
            try {
                String yamlContent = doc.dump();
                mysql.setSqlData(key, yamlContent);
            } catch (SQLException e) {
                throw new RuntimeException("Failed to save SQL data for key: " + key, e);
            }
            return null;
        });
    }

    @Override
    public void deleteRawData(UUID key, DataContainer<YamlDocument> value) throws SQLException {
        mysql.deleteSqlData(key);
    }

    /**
     * {@code 开发者: MaddyJace} 认为传回MySQL时会转为String无需高昂的深拷贝，但该类有copy的实现！
     */
    @Override
    public DataContainer<YamlDocument> deepCopy(DataContainer<YamlDocument> value) {
        return value;
    }

    public DataContainer<YamlDocument> copy(DataContainer<YamlDocument> value) {
        if (value == null || value.isNull()) return null;
        YamlDocument copiedDoc = value.read(originalDoc -> {
            try {
                String yamlContent = originalDoc.dump();
                return YamlDocument.create(new ByteArrayInputStream(yamlContent.getBytes(StandardCharsets.UTF_8)),
                        GENERAL_SETTINGS, LOADER_SETTINGS, DUMPER_SETTINGS, UPDATER_SETTINGS
                );
            } catch (IOException e) {
                throw new RuntimeException(e.getMessage(), e);
            }
        });
        return new DataContainer<>(copiedDoc, metadata);
    }

    @Override
    public DataContainer<YamlDocument> createEmpty() {
        try {
            YamlDocument emptyDoc = YamlDocument.create(
                    new ByteArrayInputStream("".getBytes(StandardCharsets.UTF_8)),
                    GENERAL_SETTINGS, LOADER_SETTINGS, DUMPER_SETTINGS, UPDATER_SETTINGS
            );
            return new DataContainer<>(emptyDoc, metadata);
        } catch (IOException e) {
            throw new RuntimeException("Failed to create empty YamlDocument", e);
        }
    }

    @Override
    public void close() throws Exception {
        mysql.close();
    }
}