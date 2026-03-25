package com.mc.du.api.userstorage.example.local.typeconversion;

import com.google.gson.*;
import com.mc.du.api.userstorage.example.local.BasicResourceInfo;
import com.mc.du.api.userstorage.example.local.LocalStorage;
import com.mc.du.api.userstorage.framework.DataSource;
import com.mc.du.api.userstorage.local.ResourceInfo;

import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.io.Reader;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.UUID;

public class JsonReadOnlyLocalCodec implements DataSource<BasicResourceInfo> {

    private final LocalStorage localStorage;
    private boolean recursive;

    /**
     * 适用于普通数据文件
     */
    public JsonReadOnlyLocalCodec(LocalStorage localStorage) {
        this.localStorage = localStorage;
        this.recursive = false;
    }

    /**
     * 可以决定是否启用递归模式！
     */
    public JsonReadOnlyLocalCodec(LocalStorage localStorage, boolean recursiveSearch) {
        this.localStorage = localStorage;
        this.recursive = recursiveSearch;
    }

    public void setRecursive(boolean recursiveSearch) {
        this.recursive = recursiveSearch;
    }

    public boolean isRecursive() {
        return this.recursive;
    }

    /**
     * 加载本地路径的数据信息
     * @see LocalStorage#getData(String, boolean)
     */
    @Override
    public Optional<BasicResourceInfo> loadRawData(UUID uuid) throws IOException, JsonIOException, JsonSyntaxException {
        BasicResourceInfo info = (BasicResourceInfo) localStorage.getData(uuid.toString(), recursive);
        if (info == null) {
            Path newPath = localStorage.dataSourcePath.resolve(uuid + ".json");
            return Optional.of(new BasicResourceInfo(new JsonObject(), newPath, ".json"));
        }
        try (Reader reader = Files.newBufferedReader(info.getPath())) {
            JsonParser jsonParser = new JsonParser();
            info.setResource(jsonParser.parse(reader).getAsJsonObject());
            return Optional.of(info);
        } catch (JsonSyntaxException e) {
            throw new JsonSyntaxException(
                    String.format("Invalid JSON syntax in file (%s): %s", uuid, e.getMessage()), e);
        } catch (JsonIOException e) {
            throw new JsonIOException(
                    String.format("Failed to read JSON data from file (%s) due to an I/O error.", uuid), e);
        }
    }

    /**
     * 保存数据到本地路径
     * @see LocalStorage#saveData(File, ResourceInfo)
     */
    @Override
    public void saveRawData(UUID uuid, BasicResourceInfo rawData) throws Exception {
        File tempFile = File.createTempFile(uuid.toString(), ".tmp");
        Gson gson = new GsonBuilder().setPrettyPrinting().create();
        try {
            try (BufferedWriter writer = Files.newBufferedWriter(tempFile.toPath())) {
                JsonObject jsonObject = (JsonObject) rawData.getResource();
                gson.toJson(jsonObject, writer);
            }
            localStorage.saveData(tempFile, rawData);
        } finally {
            Files.deleteIfExists(tempFile.toPath());
        }
    }

    /**
     * 删除本地路径上的文件
     * @see LocalStorage#deleteData(ResourceInfo)
     */
    @Override
    public void deleteData(UUID uuid, BasicResourceInfo rawData) throws Exception {
        localStorage.deleteData(rawData);
    }

    /** 深拷贝(使用反射调用) */
    @Override
    public BasicResourceInfo deepCopy(BasicResourceInfo obj) {
        if (obj == null) return null;
        if (!(obj.getResource() instanceof JsonObject)) return obj;
        JsonObject jsonObject = (JsonObject) obj.getResource();
        try {
            Method method = JsonObject.class.getDeclaredMethod("deepCopy");
            method.setAccessible(true);
            JsonObject copy = (JsonObject) method.invoke(jsonObject);
            obj.setResource(copy);
            return obj;
        } catch (Exception e) {
            obj.setResource(new Gson().toJsonTree(jsonObject).getAsJsonObject());
            return obj;
        }
    }

    @Override
    public BasicResourceInfo createEmpty() {
        return null;
    }

    @Override
    public void close() throws Exception {
        localStorage.close();
    }

}
