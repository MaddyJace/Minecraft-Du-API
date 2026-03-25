package com.mc.du.api.userstorage.example.mysql.typeconversion;

import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;
import com.mc.du.api.userstorage.framework.DataSource;
import com.mc.du.api.userstorage.example.mysql.MySqlConnectExample;
import com.mc.du.api.userstorage.example.mysql.MySqlRawDataSource;
import com.mc.du.api.userstorage.utils.JsonUtils;
import com.google.gson.JsonObject;

import java.lang.reflect.Method;
import java.sql.SQLException;
import java.util.Optional;
import java.util.UUID;

public final class JsonMySqlCodec implements DataSource<JsonObject> {

    private final MySqlRawDataSource mysql;

    public JsonMySqlCodec(MySqlConnectExample connect) {
        this.mysql = new MySqlRawDataSource(connect);
    }

    @Override
    public Optional<JsonObject> loadRawData(UUID uuid) throws JsonSyntaxException, SQLException {
        try {
            String rawData = mysql.getSqlData(uuid);
            return Optional.ofNullable(JsonUtils.checkJson(rawData));
        } catch (JsonSyntaxException e) {
            throw new JsonSyntaxException(e.getMessage(), e);
        } catch (SQLException e) {
            throw new SQLException(e.getMessage(), e);
        }
    }

    @Override
    public void saveRawData(UUID uuid, JsonObject rawData) throws SQLException {
        try {
            String jsonString = rawData.toString();
            mysql.setSqlData(uuid, jsonString);
        } catch (SQLException e) {
            throw new SQLException(e.getMessage(), e);
        }
    }

    @Override
    public void deleteData(UUID uuid, JsonObject rawData) throws SQLException {
        try {
            mysql.deleteSqlData(uuid);
        } catch (SQLException e) {
            throw new SQLException(e.getMessage(), e);
        }
    }

    @Override
    public JsonObject deepCopy(JsonObject json) {
        if (json == null) return null;
        try {
            Method method = JsonObject.class.getDeclaredMethod("deepCopy");
            method.setAccessible(true);
            return (JsonObject) method.invoke(json);
        } catch (Exception e) {
            return new Gson().toJsonTree(json).getAsJsonObject();
        }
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
