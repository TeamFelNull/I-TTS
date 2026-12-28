package dev.felnull.itts.core.database;

import com.zaxxer.hikari.HikariConfig;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * MySQL接続設定の検証
 */
class MySQLPoolConfigTest {
    @Test
    void limitsPoolWaitAndDriverTimeouts() {
        HikariConfig config = MySQLPoolConfig.create("test", "localhost", 3306, "test", "user", "password");
        config.validate();

        assertTrue(config.getConnectionTimeout() <= 5000);
        assertTrue(config.getValidationTimeout() < config.getConnectionTimeout());
        assertTrue(config.getKeepaliveTime() > 0 && config.getKeepaliveTime() <= 30000);
        assertTrue(config.getMaxLifetime() > config.getKeepaliveTime() && config.getMaxLifetime() < 600000);
        for (String name : new String[]{"connectTimeout", "socketTimeout"}) {
            int timeout = Integer.parseInt(config.getDataSourceProperties().getProperty(name, "0"));
            assertTrue(timeout > 0 && timeout <= 10000, name);
        }
    }
}
