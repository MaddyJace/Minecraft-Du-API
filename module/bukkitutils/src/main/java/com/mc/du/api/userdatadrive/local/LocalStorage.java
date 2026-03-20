package com.mc.du.api.userdatadrive.local;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class LocalStorage implements AutoCloseable {

    private final Path dataSourcePath;
    private final List<String> supportedExtensions;

    @Override
    public void close() throws Exception {

    }

    public static class StorageResource {
        private final Path fullPath;
        private final String uuid;
        private final String extension;

        public StorageResource(Path fullPath, String uuid, String extension) {
            this.fullPath = fullPath;
            this.uuid = uuid;
            this.extension = extension;
        }

        public File getFile() { return fullPath.toFile(); }
        public Path getParent() { return fullPath.getParent(); }
        public String getFileName() { return fullPath.getFileName().toString(); }
    }

    public LocalStorage(Path dataSourcePath, String fileExtensionName, boolean createDirectories) throws IOException {
        this(dataSourcePath, Collections.singletonList(fileExtensionName), createDirectories);
    }

    /**
     * 接受多种文件扩展名，{@link LocalStorage#getDataSourceResource}方法查找文件时将根据{@link List}顺序依次降序查找。
     */
    public LocalStorage(Path dataSourcePath, List<String> supportedExtensions, boolean createDirectories) throws IOException {
        this.dataSourcePath = dataSourcePath;
        this.supportedExtensions = Optional.ofNullable(supportedExtensions)
                .orElse(Collections.emptyList())
                .stream()
                .map(ext -> ext.startsWith(".") ? ext : "." + ext)
                .collect(Collectors.toList());

        if (createDirectories && Files.notExists(dataSourcePath)) {
            Files.createDirectories(dataSourcePath);
        }
    }

    /**
     * 获取文件资源
     * <p>{@code 注意}:  递归模式仅用于读取，重要数据文件可能存在不同目录但同文件的读取顺序风险。
     */
    public StorageResource getDataSourceResource(String uuid, boolean recursive) throws IOException {
        int maxDepth = recursive ? Integer.MAX_VALUE : 1;
        try (Stream<Path> stream = Files.find(dataSourcePath, maxDepth, (path, attr) -> {
            if (!attr.isRegularFile()) {
                return false;
            }
            String name = path.getFileName().toString();
            return supportedExtensions.stream().anyMatch(ext -> name.equals(uuid + ext));
        })) {
            List<Path> candidates = stream.collect(Collectors.toList());

            for (String ext : supportedExtensions) {
                String targetName = uuid + ext;
                Optional<Path> match = candidates.stream()
                        .filter(p -> p.getFileName().toString().equals(targetName))
                        .findFirst();
                if (match.isPresent()) {
                    return new StorageResource(match.get(), uuid, ext);
                }
            }
            throw new FileNotFoundException(String.format("Could not find file %s!", uuid));
        }
    }

    /**
     * 保存逻辑：原路存回
     * @param sourceFile 源文件
     * @param originalResource 之前通过 get 拿到的资源对象（如果为 null，则存入根目录）
     */
    public void setDataSourceFile(File sourceFile, StorageResource originalResource) throws IOException {
        String fileName = sourceFile.getName();
        checkExtension(fileName);

        // 如果提供了原始资源，使用原始目录；否则使用根目录
        Path targetDir = (originalResource != null) ? originalResource.getParent() : dataSourcePath;
        Path targetPath = targetDir.resolve(fileName);

        Files.copy(sourceFile.toPath(), targetPath, StandardCopyOption.REPLACE_EXISTING);
    }

    /**
     * 场景 A：精确删除（最安全）
     * 直接根据读取时拿到的资源对象进行删除，物理路径唯一，无视系统差异。
     */
    public void deleteDataSourceFile(StorageResource resource) throws IOException {
        if (resource != null && resource.fullPath != null) {
            Files.deleteIfExists(resource.fullPath);
        }
    }

    /**
     * 删除逻辑
     * @param uuid 文件名
     * @param allExtensions 是否删除该 UUID 下的所有支持后缀文件
     */
    public void deleteDataSourceFile(String uuid, boolean allExtensions) throws IOException {
        try (Stream<Path> stream = Files.walk(dataSourcePath)) {
            List<Path> targets = stream
                    .filter(Files::isRegularFile)
                    .filter(path -> {
                        String name = path.getFileName().toString();
                        if (allExtensions) {
                            return supportedExtensions.stream().anyMatch(ext -> name.equals(uuid + ext));
                        } else {
                            // 仅匹配优先级最高的那一个（这里复用查找逻辑）
                            try {
                                StorageResource res = getDataSourceResource(uuid, true);
                                return path.equals(res.fullPath);
                            } catch (IOException e) { return false; }
                        }
                    })
                    .collect(Collectors.toList());

            for (Path path : targets) {
                Files.deleteIfExists(path);
            }
        }
    }

    private void checkExtension(String fileName) {
        boolean isValid = supportedExtensions.stream().anyMatch(fileName::endsWith);
        if (!isValid) throw new IllegalArgumentException("不支持的后缀: " + fileName);
    }
}
