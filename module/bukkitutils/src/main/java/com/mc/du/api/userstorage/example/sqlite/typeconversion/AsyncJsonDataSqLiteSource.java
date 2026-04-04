package com.mc.du.api.userstorage.example.sqlite.typeconversion;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import com.mc.du.api.userstorage.example.mysql.typeconversion.AsyncJsonDataMySqlSource;
import com.mc.du.api.userstorage.example.sqlite.SqLiteRawDataSource;
import com.mc.du.api.userstorage.framework.DataContainer;
import com.mc.du.api.userstorage.framework.DataSource;
import com.mc.du.api.userstorage.sqlite.SqLiteMetadata;
import com.mc.du.api.userstorage.utils.JsonUtils;
import org.slf4j.LoggerFactory;
import java.lang.reflect.Method;
import java.sql.SQLException;
import java.util.Optional;
import java.util.UUID;

/**
 * 适用于跨平台的 JsonObject 数据源！
 */
public final class AsyncJsonDataSqLiteSource implements DataSource<UUID, DataContainer<JsonObject>> {
    private final SqLiteRawDataSource sqlite;
    private final SqLiteMetadata metadata;

    private static Gson gson;
    private static final Method GSON_DEEP_COPY_METHOD;

    static {
        Method method = null;
        try {
            method = JsonObject.class.getDeclaredMethod("deepCopy");
            method.setAccessible(true);
        } catch (NoSuchMethodException e) {
            gson = new Gson();
            LoggerFactory.getLogger(AsyncJsonDataMySqlSource.class).warn("Gson JsonObject.deepCopy() not found, using fallback.");
        }
        GSON_DEEP_COPY_METHOD = method;
    }

    public AsyncJsonDataSqLiteSource(SqLiteRawDataSource sqlite, SqLiteMetadata metadata) {
        this.sqlite = sqlite;
        this.metadata = metadata;
    }

    @Override
    public Optional<DataContainer<JsonObject>> loadRawData(UUID key) throws Exception {
        try {
            String rawJson = sqlite.getSqlData(key);
            if (rawJson == null ||  rawJson.isEmpty()) return Optional.empty();
            DataContainer<JsonObject> container = new DataContainer<>(JsonUtils.checkJson(rawJson), metadata);
            return Optional.of(container);
        } catch (JsonSyntaxException e) {
            throw new JsonSyntaxException(e.getMessage() ,e);
        } catch (SQLException e) {
            throw new RuntimeException(e.getMessage(), e);
        }
    }

    @Override
    public void saveRawData(UUID key, DataContainer<JsonObject> value) throws Exception {
        if (value == null || value.isNull()) return;
        try {
            JsonObject jsonObject = value.read(json -> json);
            sqlite.setSqlData(key, jsonObject.toString());
        } catch (SQLException e) {
            throw new RuntimeException(e.getMessage() ,e);
        }
    }

    @Override
    public void deleteRawData(UUID key, DataContainer<JsonObject> value) throws Exception {
        sqlite.deleteSqlData(key);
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
        return new DataContainer<>(copiedJson, metadata);
    }

    @Override
    public DataContainer<JsonObject> createEmpty() {
        return new DataContainer<>(new JsonObject(), metadata);
    }

    @Override
    public void close() throws Exception {
        sqlite.close();
    }
}
