package com.mc.du.api.userdatadrive.mysql;

import java.sql.Connection;
import java.sql.SQLException;

public interface MySqlConnectDrive {

    /** 数据库名称 */
    String getDatabaseName();

    /** 表格名称 */
    String getTableName();

    /**
     * 获取MySQl连接
     */
    Connection getConnection() throws SQLException;

    /**
     * 关闭连接池 <p>
     */
    void close() throws Exception;

}
