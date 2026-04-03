package com.mc.du.api.userstorage.example.local.typeconversion;

import dev.dejvokep.boostedyaml.YamlDocument;
import dev.dejvokep.boostedyaml.settings.dumper.DumperSettings;
import dev.dejvokep.boostedyaml.settings.general.GeneralSettings;
import dev.dejvokep.boostedyaml.settings.loader.LoaderSettings;
import dev.dejvokep.boostedyaml.settings.updater.UpdaterSettings;

import com.mc.du.api.userstorage.example.local.LocalRawDataSource;
import com.mc.du.api.userstorage.framework.DataContainer;
import com.mc.du.api.userstorage.framework.DataSource;
import com.mc.du.api.userstorage.local.LocalMetadata;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.UUID;

public class AsyncYamlDataLocalSource implements DataSource<UUID, DataContainer<YamlDocument>> {

    private final LocalRawDataSource localRawDataSource;
    private final LocalMetadata localMetadata;
    private final String suffix = ".yaml";
    public boolean recursiveSearch;

    // 配置 BoostedYaml 的默认
    private static final GeneralSettings GENERAL_SETTINGS = GeneralSettings.DEFAULT;
    private static final LoaderSettings LOADER_SETTINGS = LoaderSettings.builder().setAutoUpdate(true).build();
    private static final DumperSettings DUMPER_SETTINGS = DumperSettings.DEFAULT;
    private static final UpdaterSettings UPDATER_SETTINGS = UpdaterSettings.DEFAULT;

    public AsyncYamlDataLocalSource(Path folderPath, String suffix, boolean createDir, boolean recursiveSearch) throws IOException {
        this.recursiveSearch = recursiveSearch;
        this.localRawDataSource = new LocalRawDataSource(folderPath, suffix, createDir);
        this.localMetadata = new LocalMetadata(localRawDataSource.getDataSourcePath(), suffix);
    }

    @Override
    public Optional<DataContainer<YamlDocument>> loadRawData(UUID key) throws IOException {
        LocalMetadata localMetadata = localRawDataSource.getData(key.toString(), recursiveSearch);

        if (localMetadata == null) {
            Path newPath = localRawDataSource.getDataSourcePath().resolve(key + this.suffix);
            YamlDocument emptyDoc = YamlDocument.create(
                    new ByteArrayInputStream("".getBytes(StandardCharsets.UTF_8)),
                    GENERAL_SETTINGS, LOADER_SETTINGS, DUMPER_SETTINGS, UPDATER_SETTINGS
            );
            return Optional.of(new DataContainer<>(emptyDoc, new LocalMetadata(newPath, this.suffix)));
        }

        YamlDocument doc = YamlDocument.create(
                localMetadata.getPath().toFile(),
                GENERAL_SETTINGS, LOADER_SETTINGS, DUMPER_SETTINGS, UPDATER_SETTINGS
        );
        return Optional.of(new DataContainer<>(doc, localMetadata));
    }

    @Override
    public void saveRawData(UUID key, DataContainer<YamlDocument> value) throws Exception {
        if (value == null || value.isNull()) return;

        File tempFile = File.createTempFile(key.toString(), ".tmp");
        try {
            value.read(doc -> {
                try {
                    doc.save(tempFile);
                } catch (IOException e) {
                    throw new RuntimeException("BoostedYaml failed to save to temp file", e);
                }
                return null;
            });

            LocalMetadata metadata = (value.getMetadata() instanceof LocalMetadata)
                    ? (LocalMetadata) value.getMetadata()
                    : new LocalMetadata(localRawDataSource.getDataSourcePath(), this.suffix);

            localRawDataSource.saveData(tempFile, metadata);
        } finally {
            Files.deleteIfExists(tempFile.toPath());
        }
    }

    @Override
    public void deleteRawData(UUID key, DataContainer<YamlDocument> value) throws Exception {
        LocalMetadata metadata = (value.getMetadata() instanceof LocalMetadata)
                ? (LocalMetadata) value.getMetadata()
                : new LocalMetadata(localRawDataSource.getDataSourcePath(), this.suffix);
        localRawDataSource.deleteData(metadata);
    }

    @Override
    public DataContainer<YamlDocument> deepCopy(DataContainer<YamlDocument> value) {
        if (value == null || value.isNull()) return null;

        YamlDocument copiedDoc = value.read(originalDoc -> {
            try {
                String content = originalDoc.dump();
                return YamlDocument.create(
                        new ByteArrayInputStream(content.getBytes(StandardCharsets.UTF_8)),
                        GENERAL_SETTINGS, LOADER_SETTINGS, DUMPER_SETTINGS, UPDATER_SETTINGS
                );
            } catch (IOException e) {
                throw new RuntimeException("Failed to deep copy YamlDocument", e);
            }
        });
        return new DataContainer<>(copiedDoc, localMetadata);
    }

    @Override
    public DataContainer<YamlDocument> createEmpty() {
        try {
            YamlDocument emptyDoc = YamlDocument.create(
                    new ByteArrayInputStream("".getBytes(StandardCharsets.UTF_8)),
                    GENERAL_SETTINGS, LOADER_SETTINGS, DUMPER_SETTINGS, UPDATER_SETTINGS
            );
            return new DataContainer<>(emptyDoc, localMetadata);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public void close() throws Exception {
        localRawDataSource.close();
    }
}