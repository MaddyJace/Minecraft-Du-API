package com.mc.du.api.userstorage.example.local;

import com.mc.du.api.userstorage.local.LocalConnect;
import com.mc.du.api.userstorage.local.LocalMetadata;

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

public final class LocalRawDataSource implements AutoCloseable, LocalConnect {

    private final Path dataSourcePath;
    private final List<String> supportedExtensions;

    /**
     * 本地存储 <p>
     * {@code 说明}: 用户数据文件请用此构造器，遵守核心数据放在一个目录中！
     */
    public LocalRawDataSource(Path folderPath, String suffix, boolean createDir) throws IOException {
        this(folderPath, Collections.singletonList(suffix), createDir);
    }

    /**
     * 本地存储 <p>
     * {@code 说明}: 仅于读取配置文件请用此构造器，同类型但不同扩展名！<p>
     * {@code 查找}: 多扩展名将按照{@link List}的顺序依次查找，找到将终止查找。
     */
    public LocalRawDataSource(Path folderPath, List<String> suffix, boolean createDir) throws IOException {
        this.dataSourcePath = folderPath;
        this.supportedExtensions = Optional.ofNullable(suffix)
                .orElse(Collections.emptyList())
                .stream()
                .map(ext -> ext.startsWith(".") ? ext : "." + ext)
                .collect(Collectors.toList());
        if (createDir && Files.notExists(folderPath)) {
            Files.createDirectories(folderPath);
        }
    }

    /**
     * 数据源路径
     */
    @Override
    public Path getDataSourcePath() {
        return this.dataSourcePath;
    }

    /**
     * 文件扩展名
     */
    @Override
    public List<String> getSupportedExtensions() {
        return this.supportedExtensions;
    }


    /**
     * 数据路径 <p>
     * {@code 说明}: 该方法获取文件的路径和扩展名并封装为{@link LocalMetadata}。<p>
     * {@code 用途}: 通常用于有唯一性的用户数据文件，即同一个目录中不会出现两份一样的文件。<p>
     * {@code 警告}: 若在目录文件夹中没有找到数据文件，将返回一个{@code null}对象，由调用者处理！
     */
    @Override
    public LocalMetadata getData(String fileName) throws IOException {
        return getData(fileName, false);
    }

    /**
     * 数据路径 <p>
     * {@code 说明}: 该方法可以决定是否启用递归获取文件的路径和扩展名并封装为{@link LocalMetadata}。<p>
     * {@code 用途}: 通常用于无需唯一性的配置文件读取，{@code 危险}用户数据使用递归获取顺序由系统决定.<p>
     * {@code 警告}: 若在目录文件夹中没有找到数据文件，将返回一个{@code null}对象，由调用者处理.
     */
    @Override
    public LocalMetadata getData(String fileName, boolean recursive) throws IOException {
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
                    return new LocalMetadata(match.get(), ext);
                }
            }
            return null;
        }
    }

    /**
     * 数据保存 <p>
     * {@code 说明}: 该方法将按照获取时的路径，原路保存回系统文件目录中。<p>
     */
    @Override
    public void saveData(File sourceFile, LocalMetadata localMetadata) throws IOException {
        /*
         * 1. 若原路径不存在保存回dataSourcePath目录中，否则原路保存！
         * 2. 保存的目录有同名同类型文件将强制覆盖，若系统权限问题将抛出异常。
         * 3. 无用注释，MaddyJace写的不是AI，因为要设计不同的存储架构闹心情。
         */
        Path targetPath;
        if (localMetadata == null || localMetadata.getPath() == null) {
            targetPath = dataSourcePath.resolve(sourceFile.getName());
        } else targetPath = localMetadata.getPath();

        try {
            Files.move(sourceFile.toPath(), targetPath, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new IOException(String.format(
                    "Could not save source file (%s) to target path (%s). Details: %s",
                    targetPath.getFileName(), targetPath, e.getMessage()), e);
        }
    }

    /**
     * 删除文件
     */
    @Override
    public void deleteData(LocalMetadata resource) throws IOException {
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

    @Override
    public void close() throws Exception {
        supportedExtensions.clear();
    }

}
