package com.mc.du.api.userstorage.example.mysql.typeconversion;

import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;
import com.mc.du.api.userstorage.framework.DataSource;
import com.mc.du.api.userstorage.example.mysql.MySqlConnectExample;
import com.mc.du.api.userstorage.example.mysql.MySqlRawDataSource;
import com.google.gson.JsonObject;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.Optional;
import java.util.UUID;

@Deprecated
public final class DirectJsonDataSource implements DataSource<UUID, JsonObject> {

    private final MySqlRawDataSource mysql;
    private final Gson gson = new Gson();
    private static final Method GSON_DEEP_COPY_METHOD;

    static {
        Method method = null;
        try {
            method = JsonObject.class.getDeclaredMethod("deepCopy");
            method.setAccessible(true);
        } catch (NoSuchMethodException e) {
            LoggerFactory.getLogger(DirectJsonDataSource.class).warn("Gson JsonObject.deepCopy() not found, using fallback.");
        }
        GSON_DEEP_COPY_METHOD = method;
    }

    public DirectJsonDataSource(MySqlConnectExample connect) {
        this.mysql = new MySqlRawDataSource(connect);
    }

    @Override
    public Optional<JsonObject> loadRawData(UUID key) throws SQLException {
        byte[] rawBytes = mysql.getSqlData(key);
        if (rawBytes == null)  {
            return Optional.empty();
        }
        try (
            ByteArrayInputStream bais = new ByteArrayInputStream(rawBytes);
            InputStreamReader reader = new InputStreamReader(bais, StandardCharsets.UTF_8)
        ) {
            JsonObject json = gson.fromJson(reader, JsonObject.class);
            return Optional.ofNullable(json);
        } catch (JsonSyntaxException e) {
            throw new JsonSyntaxException(e.getMessage(), e);
        } catch (IOException e) {
            throw new SQLException(e.getMessage(), e);
        }
    }

    @Override
    public void saveRawData(UUID key, JsonObject rawData) throws SQLException {
        if (rawData == null) return;
        try (
            ByteArrayOutputStream bas = new ByteArrayOutputStream();
            OutputStreamWriter writer = new OutputStreamWriter(bas, StandardCharsets.UTF_8)
        ) {
            gson.toJson(rawData, writer);
            mysql.setSqlData(key, bas.toByteArray());
        } catch (SQLException e) {
            throw new SQLException(e.getMessage(), e);
        } catch (IOException e) {
            throw new RuntimeException("Stream processing error for key: " + key, e);
        }
    }

    @Override
    public void deleteRawData(UUID key, JsonObject rawData) throws SQLException {
        mysql.deleteSqlData(key);
    }

    @Override
    public JsonObject deepCopy(JsonObject json) {
        if (json == null) return null;

        if (GSON_DEEP_COPY_METHOD != null) {
            try {
                return (JsonObject) GSON_DEEP_COPY_METHOD.invoke(json);
            } catch (Exception ignored) {}
        }
        return gson.toJsonTree(json).getAsJsonObject();
    }

    @Override
    public JsonObject createEmpty() {
        return new JsonObject();
    }

    @Override
    public void close() throws Exception {
        mysql.close();
    }

}
