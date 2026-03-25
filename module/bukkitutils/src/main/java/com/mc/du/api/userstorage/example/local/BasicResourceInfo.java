package com.mc.du.api.userstorage.example.local;

import com.mc.du.api.userstorage.example.local.typeconversion.JsonLocalCodec;
import com.mc.du.api.userstorage.local.ResourceInfo;

import java.nio.file.Path;

public class BasicResourceInfo implements ResourceInfo {

    private Object resource;
    private final Path path;
    private final String extension;

    public BasicResourceInfo(Path path, String fileExtension) {
        this.path = path;
        this.extension = fileExtension;
    }

    public BasicResourceInfo(Object resource, Path path, String extension) {
        this.resource = resource;
        this.path = path;
        this.extension = extension;
    }

    /**
     * 获取数据对象
     * @see JsonLocalCodec
     */
    public Object getResource() {
        return resource;
    }

    /**
     * 赋值数据对象
     * @see JsonLocalCodec
     */
    public void setResource(Object resource) {
        this.resource = resource;
    }

    /**
     * 获取完整文件路径
     */
    @Override
    public Path getPath() {
        return path;
    }

    /**
     * 获取完整文件名称
     */
    @Override
    public String getFileName() {
        return path.getFileName().toString();
    }

    /**
     * 获取完整文件后缀
     */
    @Override
    public String getFileExtension() {
        return extension;
    }

}
