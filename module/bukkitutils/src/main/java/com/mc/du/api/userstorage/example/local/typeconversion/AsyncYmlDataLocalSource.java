package com.mc.du.api.userstorage.example.local.typeconversion;

import com.google.gson.*;
import com.mc.du.api.userstorage.example.local.LocalRawDataSource;
import com.mc.du.api.userstorage.framework.DataContainer;
import com.mc.du.api.userstorage.framework.DataSource;
import com.mc.du.api.userstorage.local.LocalMetadata;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * 该类仅用于读取，
 */
public class AsyncYmlDataLocalSource implements DataSource<UUID, DataContainer<YamlConfiguration>> {

    private final LocalRawDataSource localRawDataSource;
    private final LocalMetadata localMetadata;
    private final String suffix = ".yml";
    public boolean recursiveSearch;

    /**
     * 引用{@link LocalRawDataSource LocalStorage(Path, String，boolean)}的构造器。
     * @see LocalRawDataSource
     */
    public AsyncYmlDataLocalSource(Path folderPath, String suffix, boolean createDir, boolean recursiveSearch) throws IOException {
        this.recursiveSearch = recursiveSearch;
        this.localRawDataSource = new LocalRawDataSource(folderPath, suffix, createDir);
        this.localMetadata = new LocalMetadata(localRawDataSource.getDataSourcePath(), suffix);
    }

    /**
     * 引用{@link LocalRawDataSource LocalStorage(Path, List<String>, boolean)}的构造器。
     * @see LocalRawDataSource
     */
    public AsyncYmlDataLocalSource(Path folderPath, List<String> suffix, boolean createDir, boolean recursiveSearch) throws IOException {
        this.recursiveSearch = recursiveSearch;
        this.localRawDataSource = new LocalRawDataSource(folderPath, suffix, createDir);
        this.localMetadata = new LocalMetadata(localRawDataSource.getDataSourcePath(), this.suffix);
    }


    @Override
    public Optional<DataContainer<YamlConfiguration>> loadRawData(UUID key) throws InvalidConfigurationException, IOException {
        LocalMetadata localMetadata = localRawDataSource.getData(key.toString(), recursiveSearch);
        if (localMetadata == null) {
            Path newPath = localRawDataSource.getDataSourcePath().resolve(key + this.suffix);
            return Optional.of(new DataContainer<>(new YamlConfiguration(), new LocalMetadata(newPath, this.suffix)));
        }

        try (Reader reader = Files.newBufferedReader(localMetadata.getPath())) {
            YamlConfiguration yaml = new YamlConfiguration();
            yaml.load(reader);
            return Optional.of(new DataContainer<>(yaml, localMetadata));
        }
    }

    @Override
    public void saveRawData(UUID key, DataContainer<YamlConfiguration> value) throws Exception {
        if (value == null || value.isNull() ) return;

        File tempFile = File.createTempFile(key.toString(), ".tmp");
        try {
            value.read(yaml -> {
                try {
                    yaml.save(tempFile);
                } catch (IOException e) {
                    throw new RuntimeException("Failed to save YAML to temp file", e);
                }
                return null;
            });
            LocalMetadata localMetadata;
            if (value.getMetadata() instanceof LocalMetadata) {
                localMetadata = (LocalMetadata) value.getMetadata();
            }  else {
                localMetadata = new LocalMetadata(localRawDataSource.getDataSourcePath(), this.suffix);
            }
            localRawDataSource.saveData(tempFile, localMetadata);
        } finally {
            Files.deleteIfExists(tempFile.toPath());
        }
    }

    @Override
    public void deleteRawData(UUID key, DataContainer<YamlConfiguration> value) throws Exception {
        LocalMetadata localMetadata;
        if ( value.getMetadata() instanceof LocalMetadata ) {
            localMetadata = (LocalMetadata) value.getMetadata();
        } else {
            localMetadata = new LocalMetadata(localRawDataSource.getDataSourcePath(), this.suffix);
        }
        localRawDataSource.deleteData(localMetadata);
    }

    @Override
    public DataContainer<YamlConfiguration> deepCopy(DataContainer<YamlConfiguration> value) {
        if (value == null || value.isNull()) return null;
        YamlConfiguration copiedYaml = value.read(originalYaml -> {
            YamlConfiguration newConfig = new YamlConfiguration();
            try {
                String yamlContent = originalYaml.saveToString();
                newConfig.loadFromString(yamlContent);
                return newConfig;
            } catch (InvalidConfigurationException e) {
                throw new RuntimeException(e.getMessage(), e);
            }
        });
        return new DataContainer<>(copiedYaml, localMetadata);
    }

    @Override
    public DataContainer<YamlConfiguration> createEmpty() {
        return new DataContainer<>(new YamlConfiguration(), localMetadata);
    }

    @Override
    public void close() throws Exception {
        localRawDataSource.close();
    }
}
