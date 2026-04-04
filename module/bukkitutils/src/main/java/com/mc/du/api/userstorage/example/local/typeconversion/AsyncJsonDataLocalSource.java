package com.mc.du.api.userstorage.example.local.typeconversion;

import com.google.gson.*;
import com.mc.du.api.userstorage.framework.DataContainer;
import com.mc.du.api.userstorage.framework.DataSource;
import com.mc.du.api.userstorage.local.LocalMetadata;
import com.mc.du.api.userstorage.example.local.LocalRawDataSource;
import org.slf4j.LoggerFactory;

import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.io.Reader;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class AsyncJsonDataLocalSource implements DataSource<UUID, DataContainer<JsonObject>> {

    private final LocalRawDataSource localRawDataSource;
    private final LocalMetadata localMetadata;
    public boolean recursiveSearch;

    private static Gson gson;
    /**
     * {@code 缓存} 反射调用 JsonObject 的 deepCopy 方法
     */
    private static final Method GSON_DEEP_COPY_METHOD;
    static {
        Method method = null;
        try {
            method = JsonObject.class.getDeclaredMethod("deepCopy");
            method.setAccessible(true);
        } catch (NoSuchMethodException e) {
            gson = new Gson();
            LoggerFactory.getLogger(AsyncJsonDataLocalSource.class).warn("Gson JsonObject.deepCopy() not found, using fallback.");
        }
        GSON_DEEP_COPY_METHOD = method;
    }

    /**
     * 引用{@link LocalRawDataSource LocalStorage(Path, String，boolean)}的构造器。
     * @see LocalRawDataSource
     */
    public AsyncJsonDataLocalSource(Path folderPath, String suffix, boolean createDir, boolean recursiveSearch) throws IOException {
        this.recursiveSearch = recursiveSearch;
        this.localRawDataSource = new LocalRawDataSource(folderPath, suffix, createDir);
        this.localMetadata = new LocalMetadata(localRawDataSource.getDataSourcePath(), ".json");
    }

    /**
     * 引用{@link LocalRawDataSource LocalStorage(Path, List<String>, boolean)}的构造器。
     * @see LocalRawDataSource
     */
    public AsyncJsonDataLocalSource(Path folderPath, List<String> suffix, boolean createDir, boolean recursiveSearch) throws IOException {
        this.recursiveSearch = recursiveSearch;
        this.localRawDataSource = new LocalRawDataSource(folderPath, suffix, createDir);
        this.localMetadata = new LocalMetadata(localRawDataSource.getDataSourcePath(), ".json");
    }


    @Override
    public Optional<DataContainer<JsonObject>> loadRawData(UUID key) throws JsonIOException, JsonSyntaxException, IOException {
        LocalMetadata localMetadata = localRawDataSource.getData(key.toString(), recursiveSearch);
        if (localMetadata == null) {
            Path newPath = localRawDataSource.getDataSourcePath().resolve(key + ".json");
            return Optional.of(new DataContainer<>(new JsonObject(), new LocalMetadata(newPath, ".json")));
        }

        try (Reader reader = Files.newBufferedReader(localMetadata.getPath())) {
            JsonParser jsonParser = new JsonParser();
            return Optional.of(new DataContainer<>(jsonParser.parse(reader).getAsJsonObject(), localMetadata));
        }
    }

    @Override
    public void saveRawData(UUID key, DataContainer<JsonObject> value) throws Exception {
        if (value == null || value.isNull() ) return;

        File tempFile = File.createTempFile(key.toString(), ".tmp");
        try {
            try (BufferedWriter writer = Files.newBufferedWriter(tempFile.toPath())) {
                value.read(json -> {
                    gson.toJson(json, writer);
                    return null;
                });
                LocalMetadata localMetadata;
                if (value.getMetadata() instanceof LocalMetadata) {
                    localMetadata = (LocalMetadata) value.getMetadata();
                }  else {
                    localMetadata = new LocalMetadata(localRawDataSource.getDataSourcePath(), ".json");
                }
                localRawDataSource.saveData(tempFile, localMetadata);
            }
        } finally {
            Files.deleteIfExists(tempFile.toPath());
        }
    }

    @Override
    public void deleteRawData(UUID key, DataContainer<JsonObject> value) throws Exception {
        LocalMetadata localMetadata;
        if ( value.getMetadata() instanceof LocalMetadata ) {
            localMetadata = (LocalMetadata) value.getMetadata();
        } else {
            localMetadata = new LocalMetadata(localRawDataSource.getDataSourcePath(), ".json");
        }
        localRawDataSource.deleteData(localMetadata);
    }

    @Override
    public DataContainer<JsonObject> deepCopy(DataContainer<JsonObject> value) {
        if (value == null || value.isNull()) return null;
        JsonObject copiedJson = value.read(json -> {
            if (GSON_DEEP_COPY_METHOD != null) {
                try {
                    return (JsonObject) GSON_DEEP_COPY_METHOD.invoke(json);
                } catch (Exception ignored) {}
            }
            return gson.toJsonTree(json).getAsJsonObject();
        });
        return new DataContainer<>(copiedJson, localMetadata);
    }

    @Override
    public DataContainer<JsonObject> createEmpty() {
        return new DataContainer<>(new JsonObject(), localMetadata);
    }

    @Override
    public void close() throws Exception {
        localRawDataSource.close();
    }
}
