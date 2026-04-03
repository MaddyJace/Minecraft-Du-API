package com.mc.du.api.userstorage.local;

import com.mc.du.api.userstorage.framework.Source;
import com.mc.du.api.userstorage.framework.StorageMetadata;

import java.nio.file.Path;

public class LocalMetadata implements StorageMetadata {

    private final Path path;
    private final String extension;

    public LocalMetadata(Path path, String extension) {
        this.path = path;
        this.extension = extension;
    }

    @Override
    public Source getSourceType() {
        return Source.LOCAL;
    }

    public Path getPath() {
        return path;
    }

    public String getExtension() {
        return extension;
    }

    public String getFileName() {
        return path.getFileName().toString();
    }

}
