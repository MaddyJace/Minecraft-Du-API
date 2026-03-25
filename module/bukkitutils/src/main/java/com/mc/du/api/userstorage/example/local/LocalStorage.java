package com.mc.du.api.userstorage.example.local;

import com.mc.du.api.userstorage.local.FileSystemStorage;
import com.mc.du.api.userstorage.local.ResourceInfo;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public final class LocalStorage implements AutoCloseable, FileSystemStorage {

    public Path dataSourcePath;
    public List<String> supportedExtensions;

    @Override
    public void close() throws Exception {
        supportedExtensions.clear();
    }

    /**
     * 接受多种文件扩展名，{@link LocalStorage#getData}方法查找文件时将根据{@link List}顺序依次降序查找。
     */
    public LocalStorage(Path dataFolderPath, List<String> extensions, boolean createDirectories) throws IOException {
        this.dataSourcePath = dataFolderPath;
        this.supportedExtensions = Optional.ofNullable(extensions)
                .orElse(Collections.emptyList())
                .stream()
                .map(ext -> ext.startsWith(".") ? ext : "." + ext)
                .collect(Collectors.toList());

        if (createDirectories && Files.notExists(dataFolderPath)) {
            Files.createDirectories(dataFolderPath);
        }
    }

    public LocalStorage(Path dataFolderPath, String extension, boolean createDirectories) throws IOException {
        this(dataFolderPath, Collections.singletonList(extension), createDirectories);
    }

    /**
     * 获取文件资源
     * <p>{@code 注意}: 递归模式仅用于读取，重要数据文件可能存在不同目录但同文件的读取顺序风险。
     *
     * @see BasicResourceInfo
     */
    @Override
    public ResourceInfo getData(String fileName, boolean recursive) throws IOException {
        int maxDepth = recursive ? Integer.MAX_VALUE : 1;
        try (Stream<Path> stream = Files.find(dataSourcePath, maxDepth, (path, attr) -> {
            if (!attr.isRegularFile()) {
                return false;
            }
            String name = path.getFileName().toString();
            return supportedExtensions.stream().anyMatch(ext -> name.equals(fileName + ext));
        })) {
            List<Path> candidates = stream.collect(Collectors.toList());
            for (String ext : supportedExtensions) {
                String targetName = fileName + ext;
                Optional<Path> match = candidates.stream().
                        filter(p -> p.getFileName().toString().equals(targetName)).findFirst();
                if (match.isPresent()) {
                    return new BasicResourceInfo(match.get(), ext);
                }
            }
            return null;
            // throw new IOException(String.format("Cannot find the (%s) file in the (%s) directory! ", dataSourcePath, fileName));
        }
    }

    /**
     * 保存文件资源
     */
    @Override
    public void saveData(File sourceFile, ResourceInfo originalResource) throws IOException {
        Path targetPath;

        if (originalResource != null && originalResource.getPath() != null) {
            // 【原路保存逻辑】：直接使用 ResourceInfo 记录的原始路径
            targetPath = originalResource.getPath();
        } else {
            // 【新建保存逻辑】：如果没有原始信息，则保存在根目录下，并保留源文件名
            targetPath = dataSourcePath.resolve(sourceFile.getName());
        }
        try {
            Files.move(sourceFile.toPath(), targetPath, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new IOException(String.format(
                    "Could not save source file (%s) to target path (%s). Details: %s",
                    targetPath.getFileName(), targetPath, e.getMessage()), e);
        }
    }

    /**
     * 删除资源文件
     */
    @Override
    public void deleteData(ResourceInfo resource) throws IOException {
        if (resource != null && resource.getPath() != null) {
            try {
                Files.deleteIfExists(resource.getPath());
            } catch (IOException e) {
                throw new IOException(String.format(
                        "Failed to delete file (%s) at path (%s). Reason: %s",
                        resource.getFileName(), resource.getPath(), e.getMessage()), e);
            }
        }
    }

}
