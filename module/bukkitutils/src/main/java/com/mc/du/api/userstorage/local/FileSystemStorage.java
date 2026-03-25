package com.mc.du.api.userstorage.local;

import java.io.File;
import java.io.IOException;

public interface FileSystemStorage {

    ResourceInfo getData(String fileName, boolean recursive) throws IOException;

    void saveData(File sourceFile, ResourceInfo originalResource) throws IOException;

    void deleteData(ResourceInfo resource) throws IOException;

    void close() throws Exception;

}
