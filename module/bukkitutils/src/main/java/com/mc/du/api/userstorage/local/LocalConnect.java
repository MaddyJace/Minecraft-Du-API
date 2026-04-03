package com.mc.du.api.userstorage.local;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;


public interface LocalConnect {

    /**
     * 数据源路径
     */
    Path getDataSourcePath();

    /**
     * 文件扩展名
     */
    List<String> getSupportedExtensions();

    /**
     * 数据路径 <p>
     */
    LocalMetadata getData(String fileName) throws IOException;

    /**
     * 数据路径 <p>
     */
    LocalMetadata getData(String fileName, boolean recursive) throws IOException;

    /**
     * 数据保存 <p>
     */
    void saveData(File sourceFile, LocalMetadata localMetadata) throws IOException;

    /**
     * 删除文件
     */
    void deleteData(LocalMetadata resource) throws IOException;

    /**
     * 关闭资源
     */
    void close() throws Exception;

}
