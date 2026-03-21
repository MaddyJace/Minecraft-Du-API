package com.mc.du.api.userstorage.example.mysql;

import com.mc.du.api.userstorage.framework.UserDataManager;
import com.mc.du.api.userstorage.mysql.MySqlConnect;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import java.sql.*;
import java.util.function.Consumer;

/**
 * 此类仅负责维护 {@code MySQL} 连接池。如需现成的玩家 JSON 缓存管理，请参阅 {@link UserDataManager}。
 */
public final class MySqlConnectExample implements AutoCloseable, MySqlConnect {

    private final String address;
    private final int port;
    private final String userName;
    private final String password;
    public final String database;
    public final String tableName;
    private final String parameter;
    private final String createDatabaseSql;
    private final String createTableSql;
    private final HikariDataSource dataSource;

    /**
     * 该构造器使用默认参数(简单场景)
     * <p>仅用于简单开发场景复杂的{@code database}和{@code table}SQL语句不适用该构造器。
     * <p>具体的SQL语句:
     * <blockquote><pre>
     *     String database = db;
     *     String databaseSql = String.format("CREATE DATABASE IF NOT EXISTS `%s` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci", database);
     * </pre></blockquote><p>
     * <blockquote><pre>
     *     String tableName = db_v1;
     *     String tableSql = String.format("CREATE TABLE IF NOT EXISTS `%s` (  uuid VARCHAR(36) NOT NULL,  name VARCHAR(255) NOT NULL,  data LONGTEXT,  PRIMARY KEY (uuid)) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;", tableName);
     * </pre></blockquote><p>
     * <p>名称检查:
     * 关于{@code databaseName}和{@code tableName}命名规则({@code 最长64},{@code ^[a-z_][a-z0-9_]*$},不含[{@code select},
     * {@code delete}, {@code update}, {@code insert}, {@code create}, {@code drop}, {@code table}, {@code database},
     * {@code from}, {@code where}, {@code order}, {@code group", "by}, {@code as}, {@code join}, {@code left},
     * {@code right}, {@code inner}, {@code outer}, {@code union}, {@code limit}, {@code offset}, {@code and},
     * {@code or}, {@code not}, {@code null}, {@code true}, {@code false}, {@code index}, {@code key}]关键字。
     *
     *
     * @param address        数据库地址
     * @param port           端口号
     * @param userName       用户名
     * @param password       密码
     * @param database       数据库名
     * @param tableName      表名
     * @param parameter      连接参数
     * @param createDatabase 是否创建数据库(需要权限)
     */
    @SuppressWarnings("all")
    public MySqlConnectExample(String address, int port, String userName, String password,
                               String database, String tableName, String parameter, boolean createDatabase) throws SQLException {
        this.address = address;
        this.port = port;
        this.userName = userName;
        this.password = password;
        this.database = database;
        this.tableName = tableName;
        this.parameter = parameter;
        this.createDatabaseSql = String.format("CREATE DATABASE IF NOT EXISTS `%s` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci", database);
        this.createTableSql = null;

        // 检查数据库名和表名是否符合MyQSL规范
        if (!(isValidIdentifier(database))) {
            throw new SQLException("Invalid database name: " + database + "(Strictly follow MySQL naming conventions!)");
        } else if (!(isValidIdentifier(tableName))) {
            throw new SQLException("Invalid table name: " + tableName + "(Strictly follow MySQL naming conventions!)");
        }

        // 是否需要创建数据库(需要MyQSL拥有创建数据库权限)
        if (createDatabase) {
            setupDatabase();
        }

        // 初始化 HikariCP 线程池
        HikariConfig config = getHikariConfig(userName, password);
        dataSource = new HikariDataSource(config);

        // 3. 检查并创建表
        createTableIfNotExists();
    }

    /**
     * 该构造器使用自定义{@code HikariCP}参数(简单场景)
     * <p>仅用于简单开发场景复杂的{@code database}和{@code table}SQL语句不适用该构造器。
     * <p>具体的SQL语句:
     * <blockquote><pre>
     *     String database = db;
     *     String databaseSql = String.format("CREATE DATABASE IF NOT EXISTS `%s` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci", database);
     * </pre></blockquote><p>
     * <blockquote><pre>
     *     String tableName = db_v1;
     *     String tableSql = String.format("CREATE TABLE IF NOT EXISTS `%s` (  uuid VARCHAR(36) NOT NULL,  name VARCHAR(255) NOT NULL,  data LONGTEXT,  PRIMARY KEY (uuid)) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;", tableName);
     * </pre></blockquote><p>
     * <p>名称检查:
     * 关于{@code databaseName}和{@code tableName}命名规则({@code 最长64},{@code ^[a-z_][a-z0-9_]*$},不含[{@code select},
     * {@code delete}, {@code update}, {@code insert}, {@code create}, {@code drop}, {@code table}, {@code database},
     * {@code from}, {@code where}, {@code order}, {@code group", "by}, {@code as}, {@code join}, {@code left},
     * {@code right}, {@code inner}, {@code outer}, {@code union}, {@code limit}, {@code offset}, {@code and},
     * {@code or}, {@code not}, {@code null}, {@code true}, {@code false}, {@code index}, {@code key}]关键字。
     *
     *
     * @param address        数据库地址
     * @param port           端口号
     * @param userName       用户名
     * @param password       密码
     * @param database       数据库名
     * @param tableName      表名
     * @param parameter      连接参数
     * @param createDatabase 是否创建数据库(需要权限)
     */
    @SuppressWarnings("all")
    public MySqlConnectExample(String address, int port, String userName, String password, String database, String tableName,
                               String parameter, boolean createDatabase, Consumer<HikariConfig> configConsumer) throws SQLException {
        this.address = address;
        this.port = port;
        this.userName = userName;
        this.password = password;
        this.database = database;
        this.tableName = tableName;
        this.parameter = parameter;
        this.createDatabaseSql = String.format("CREATE DATABASE IF NOT EXISTS `%s` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci", database);
        this.createTableSql = null;

        // 检查数据库名和表名是否符合MyQSL规范
        if (!(isValidIdentifier(database))) {
            throw new SQLException("Invalid database name: " + database + "(Strictly follow MySQL naming conventions!)");
        } else if (!(isValidIdentifier(tableName))) {
            throw new SQLException("Invalid table name: " + tableName + "(Strictly follow MySQL naming conventions!)");
        }
        if (createDatabase) {
            setupDatabase();
        }
        HikariConfig config = getHikariConfig(userName, password);
        if (configConsumer != null) {
            configConsumer.accept(config);
        }
        this.dataSource = new HikariDataSource(config);
        createTableIfNotExists();
    }

    /**
     * 该构造器使用自定义参数
     * <p>只负责维护{@code MySQL}连接，具体的{@code HikariCP}配置和{@code SQL}创建及增删改查需要自己实现！
     * <p>名称检查:
     * 关于{@code databaseName}和{@code tableName}命名规则({@code 最长64},{@code ^[a-z_][a-z0-9_]*$},不含[{@code select},
     * {@code delete}, {@code update}, {@code insert}, {@code create}, {@code drop}, {@code table}, {@code database},
     * {@code from}, {@code where}, {@code order}, {@code group", "by}, {@code as}, {@code join}, {@code left},
     * {@code right}, {@code inner}, {@code outer}, {@code union}, {@code limit}, {@code offset}, {@code and},
     * {@code or}, {@code not}, {@code null}, {@code true}, {@code false}, {@code index}, {@code key}]关键字。
     *
     * @param address           数据库地址
     * @param port              端口号
     * @param userName          用户名
     * @param password          密码
     * @param database          数据库名
     * @param tableName         表名
     * @param parameter         连接参数
     * @param createDatabaseSql 创建数据库的SQL(需要权限，传入{@code null}表示不创建)
     * @param createTableSql    创建表的SQL语句(建议判断{@code IF NOT EXISTS}, 传入{@code null}表示不创建)
     * @param configConsumer    配置HikariCP线程池
     */
    @SuppressWarnings("all")
    public MySqlConnectExample(String address, int port, String userName, String password, String database, String tableName,
                               String parameter, String createDatabaseSql, String createTableSql, Consumer<HikariConfig> configConsumer) throws SQLException {
        this.address = address;
        this.port = port;
        this.userName = userName;
        this.password = password;
        this.database = database;
        this.tableName = tableName;
        this.parameter = parameter;
        this.createDatabaseSql = createDatabaseSql;
        this.createTableSql = createTableSql;

        // 检查数据库名和表名是否符合MyQSL规范
        if (!(isValidIdentifier(database))) {
            throw new SQLException("Invalid database name: " + database + "(Strictly follow MySQL naming conventions!)");
        } else if (!(isValidIdentifier(tableName))) {
            throw new SQLException("Invalid table name: " + tableName + "(Strictly follow MySQL naming conventions!)");
        }

        if (this.createDatabaseSql != null && !this.createDatabaseSql.isEmpty()) {
            setupDatabase();
        }

        HikariConfig config = getHikariConfig(userName, password);
        if (configConsumer != null) {
            configConsumer.accept(config);
        }
        this.dataSource = new HikariDataSource(config);

        try (Connection conn = dataSource.getConnection(); Statement stmt = conn.createStatement()) {
            stmt.executeUpdate(this.createTableSql);
        }
    }

    /**
     * 校验 MySQL 标识符(数据库名/表名)是否安全
     */
    private static boolean isValidIdentifier(String name) {
        // 不能是空字符串或者字符串长度超出64
        if (name == null || name.isEmpty() || name.length() > 64) {
            return false;
        }
        // 必须以字母或下划线开头，只能包含小写字母、数字、下划线
        if (!name.matches("^[a-z_][a-z0-9_]*$")) {
            return false;
        }
        // 关键字
        String[] keywords = {
                "select", "delete", "update", "insert", "create", "drop", "table",
                "database", "from", "where", "order", "group", "by", "as", "join",
                "left", "right", "inner", "outer", "union", "limit", "offset",
                "and", "or", "not", "null", "true", "false", "index", "key"
        };
        for (String kw : keywords) {
            if (name.equals(kw)) {
                return false;
            }
        }
        return true;
    }

    /** HikariCP */
    private HikariConfig getHikariConfig(String userName, String password) {
        HikariConfig config = new HikariConfig();
        String url = "jdbc:mysql://" + this.address + ":" + this.port + "/" + this.database;
        if (this.parameter != null && !this.parameter.isEmpty()) {
            url += "?" + this.parameter;
        }
        config.setJdbcUrl(url);
        config.setUsername(userName);
        config.setPassword(password);
        return config;
        /*
        config.setDriverClassName("com.mysql.cj.jdbc.Driver"); // 显式指定驱动

        // 连接池优化参数
        config.setConnectionTimeout(30000);
        config.setMinimumIdle(5);
        config.setMaximumPoolSize(10);
        config.setMaxLifetime(1800000);
        config.setPoolName("MySqlData");
        config.setAutoCommit(true);
        config.setIdleTimeout(120000);
        config.addDataSourceProperty("cachePrepStmts", "true");
        config.addDataSourceProperty("prepStmtCacheSize", "250");
        config.addDataSourceProperty("prepStmtCacheSqlLimit", "2048");
         */
    }

    /**
     * 关闭连接池 <p>
     */
    @Override
    public void close() {
        if (dataSource != null && !dataSource.isClosed()) {
            dataSource.close();
        }
    }

    @Override
    public String getDatabaseName() {
        return database;
    }

    @Override
    public String getTableName() {
        return tableName;
    }

    /**
     * 获取MySQl连接
     */
    @Override
    public Connection getConnection() throws SQLException {
        return dataSource.getConnection();
    }

    /**
     * 创建数据库(需要权限)
     */
    private void setupDatabase() throws SQLException {
        if (this.createDatabaseSql == null || this.createDatabaseSql.isEmpty()) {
            return;
        }
        String url = "jdbc:mysql://" + address + ":" + port;
        if (parameter != null && !parameter.isEmpty()) {
            url += "?" + parameter;
        }
        try (Connection connection = DriverManager.getConnection(url, userName, password);
             Statement statement = connection.createStatement() ) {
            statement.execute(this.createDatabaseSql);
        } catch (SQLException e) {
            throw new SQLException(e.getMessage());
        }
    }

    /** 不存在就创建表 */
    private void createTableIfNotExists() throws SQLException {
        String sql = String.format(
                "CREATE TABLE IF NOT EXISTS %s (" +
                        "  uuid VARCHAR(36) NOT NULL," +
                        "  data LONGTEXT," +
                        "  PRIMARY KEY (uuid)" +
                        ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;", tableName);
        try (Connection conn = dataSource.getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.executeUpdate(sql);
        }
    }

}
