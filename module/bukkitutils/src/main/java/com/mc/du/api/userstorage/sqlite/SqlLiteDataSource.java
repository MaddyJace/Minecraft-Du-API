package com.mc.du.api.userstorage.sqlite;

import java.sql.SQLException;
import java.util.UUID;

public interface SqlLiteDataSource<T> {

    void setSqlData(UUID uuid, T longtext) throws SQLException;

    T getSqlData(UUID uuid) throws SQLException;

    int deleteSqlData(UUID uuid) throws SQLException;

    boolean hasSqlData(UUID uuid) throws SQLException;

}
