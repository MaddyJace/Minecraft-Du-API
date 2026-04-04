package com.mc.du.api.userstorage.example.sqlite.typeconversion;

import com.mc.du.api.userstorage.example.sqlite.SqLiteRawDataSource;
import com.mc.du.api.userstorage.framework.DataContainer;
import com.mc.du.api.userstorage.framework.DataSource;
import com.mc.du.api.userstorage.sqlite.SqLiteMetadata;
import dev.dejvokep.boostedyaml.YamlDocument;
import dev.dejvokep.boostedyaml.settings.dumper.DumperSettings;
import dev.dejvokep.boostedyaml.settings.general.GeneralSettings;
import dev.dejvokep.boostedyaml.settings.loader.LoaderSettings;
import dev.dejvokep.boostedyaml.settings.updater.UpdaterSettings;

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
public final class AsyncYamlDataSqLiteSource implements DataSource<UUID, DataContainer<YamlDocument>> {
    private final SqLiteRawDataSource sqlite;
    private final SqLiteMetadata metadata;

    // BoostedYaml 配置
    private static final GeneralSettings GENERAL_SETTINGS = GeneralSettings.DEFAULT;
    private static final LoaderSettings LOADER_SETTINGS = LoaderSettings.builder().setAutoUpdate(true).build();
    private static final DumperSettings DUMPER_SETTINGS = DumperSettings.DEFAULT;
    private static final UpdaterSettings UPDATER_SETTINGS = UpdaterSettings.DEFAULT;

    public AsyncYamlDataSqLiteSource(SqLiteRawDataSource sqlite, SqLiteMetadata metadata) {
        this.sqlite = sqlite;
        this.metadata = metadata;
    }

    @Override
    public Optional<DataContainer<YamlDocument>> loadRawData(UUID key) throws Exception {
        String rawYaml = sqlite.getSqlData(key);
        if (rawYaml == null || rawYaml.isEmpty()) return Optional.empty();
        try (InputStream stream = new ByteArrayInputStream(rawYaml.getBytes(StandardCharsets.UTF_8))) {
            YamlDocument document = YamlDocument.create(stream, GENERAL_SETTINGS, LOADER_SETTINGS, DUMPER_SETTINGS, UPDATER_SETTINGS);
            return Optional.of(new DataContainer<>(document, metadata));
        }
    }

    @Override
    public void saveRawData(UUID key, DataContainer<YamlDocument> value) throws Exception {
        if (value == null || value.isNull()) return;
        value.read(doc -> {
            try {
                String yamlContent = doc.dump();
                sqlite.setSqlData(key, yamlContent);
            } catch (SQLException e) {
                throw new RuntimeException("Failed to save SQL data for key: " + key, e);
            }
            return null;
        });
    }

    @Override
    public void deleteRawData(UUID key, DataContainer<YamlDocument> value) throws Exception {
        sqlite.deleteSqlData(key);
    }

    @Override
    public DataContainer<YamlDocument> deepCopy(DataContainer<YamlDocument> value) {
        return value;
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
        sqlite.close();
    }
}
