package com.mc.du.api.userstorage.mysql;

import com.mc.du.api.userstorage.framework.Source;
import com.mc.du.api.userstorage.framework.StorageMetadata;

public class MySqlMetadata implements StorageMetadata {

    private final String database;
    private final String table;

    public MySqlMetadata(String database, String table) {
        this.database = database;
        this.table = table;
    }

    @Override
    public Source getSourceType() {
        return Source.MYSQL;
    }

    public String getDatabase() {
        return database;
    }

    public String getTable() {
        return table;
    }

}
