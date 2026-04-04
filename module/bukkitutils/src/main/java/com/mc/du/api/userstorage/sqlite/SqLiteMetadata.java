package com.mc.du.api.userstorage.sqlite;

import com.mc.du.api.userstorage.framework.Source;
import com.mc.du.api.userstorage.framework.StorageMetadata;
import java.io.File;

public class SqLiteMetadata implements StorageMetadata {

    private final File dbFile;
    private final String table;

    public SqLiteMetadata(File dbFile, String table) {
        this.dbFile = dbFile;
        this.table = table;
    }

    @Override
    public Source getSourceType() {
        return Source.SQLITE;
    }

    public File getDbFile() {
        return dbFile;
    }

    public String getTable() {
        return table;
    }
}
