package com.mc.du.api.userstorage.local;
import java.nio.file.Path;

public interface ResourceInfo {

    Object getResource();

    void setResource(Object resource);

    Path getPath();

    String getFileName();

    String getFileExtension();

}
