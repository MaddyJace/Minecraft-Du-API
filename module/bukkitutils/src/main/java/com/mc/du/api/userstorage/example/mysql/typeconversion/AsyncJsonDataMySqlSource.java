package com.mc.du.api.userstorage.example.mysql.typeconversion;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.mc.du.api.userstorage.example.mysql.MySqlConnectExample;
import com.mc.du.api.userstorage.example.mysql.MySqlRawDataSource;
import com.mc.du.api.userstorage.framework.DataContainer;
import com.mc.du.api.userstorage.framework.DataSource;
import com.mc.du.api.userstorage.mysql.MySqlMetadata;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.Optional;
import java.util.UUID;

/**
 * 该类是线程安全的用户数{@link JsonObject}据源！
 */
public final class AsyncJsonDataMySqlSource implements DataSource<UUID, DataContainer<JsonObject>> {

    private final MySqlRawDataSource mysql;
    private final Gson gson = new Gson();
    private final MySqlMetadata metadata;

    private static final Method GSON_DEEP_COPY_METHOD;

    static {
        Method method = null;
        try {
            method = JsonObject.class.getDeclaredMethod("deepCopy");
            method.setAccessible(true);
        } catch (NoSuchMethodException e) {
            LoggerFactory.getLogger(AsyncJsonDataMySqlSource.class).warn("Gson JsonObject.deepCopy() not found, using fallback.");
        }
        GSON_DEEP_COPY_METHOD = method;
    }

    public AsyncJsonDataMySqlSource(MySqlConnectExample connect) {
        this.mysql = new MySqlRawDataSource(connect);
        this.metadata = new MySqlMetadata(connect.getDatabaseName(), connect.getTableName());
    }

    @Override
    public Optional<DataContainer<JsonObject>> loadRawData(UUID key) throws SQLException {
        byte[] rawBytes = mysql.getSqlData(key);
        if (rawBytes == null) {
            return Optional.empty();
        }
        try (
            ByteArrayInputStream bais = new ByteArrayInputStream(rawBytes);
            InputStreamReader reader = new InputStreamReader(bais, StandardCharsets.UTF_8)
        ) {
            DataContainer<JsonObject> container = new DataContainer<>(gson.fromJson(reader, JsonObject.class), metadata);
            return Optional.of(container);
        } catch (IOException e) {
            throw new SQLException(e.getMessage(), e);
        }
    }

    @Override
    public void saveRawData(UUID key, DataContainer<JsonObject> value) throws SQLException {
        if (value == null || value.isNull()) return;
        try (
            ByteArrayOutputStream bas = new ByteArrayOutputStream();
            OutputStreamWriter writer = new OutputStreamWriter(bas, StandardCharsets.UTF_8)
        ) {
            value.read(json -> {
                gson.toJson(json, writer);
                return null;
            });
            mysql.setSqlData(key, bas.toByteArray());
        } catch (SQLException e) {
            throw new SQLException(e.getMessage(), e);
        } catch (IOException e) {
            throw new RuntimeException(e.getMessage(), e);
        }
    }

    @Override
    public void deleteRawData(UUID key, DataContainer<JsonObject> value) throws SQLException {
        mysql.deleteSqlData(key);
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
        mysql.close();
    }
}
