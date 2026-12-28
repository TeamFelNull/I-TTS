package dev.felnull.itts.core.database;

import com.zaxxer.hikari.HikariConfig;

/**
 * 保存データと統計に共通のMySQL接続設定
 */
public final class MySQLPoolConfig {
    private MySQLPoolConfig() {
    }

    /**
     * MySQLの接続プール設定を作成する。
     *
     * @param poolName プール名
     * @param host ホスト名
     * @param port ポート番号
     * @param databaseName データベース名
     * @param user ユーザー名
     * @param password パスワード
     * @return 接続プール設定
     */
    public static HikariConfig create(String poolName, String host, int port, String databaseName, String user, String password) {
        HikariConfig config = new HikariConfig();
        config.setPoolName(poolName);
        config.setConnectionTestQuery("SELECT 1");
        config.setDriverClassName("com.mysql.cj.jdbc.Driver");
        config.setJdbcUrl(String.format("jdbc:mysql://%s:%d/%s", host, port, databaseName));
        config.setUsername(user);
        config.setPassword(password);
        config.setConnectionTimeout(5_000);
        config.setValidationTimeout(2_000);
        config.setKeepaliveTime(30_000);
        config.setMaxLifetime(300_000);
        config.addDataSourceProperty("connectTimeout", "5000");
        config.addDataSourceProperty("socketTimeout", "10000");
        config.addDataSourceProperty("tcpKeepAlive", "true");
        return config;
    }
}
