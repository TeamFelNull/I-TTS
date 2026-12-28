package dev.felnull.itts.core;

import dev.felnull.itts.core.savedata.dao.DAO;
import dev.felnull.itts.core.savedata.dao.DAOFactory;
import dev.felnull.itts.core.statistics.dao.StatisticsDAO;
import dev.felnull.itts.core.statistics.dao.StatisticsDAOFactory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SQLiteForeignKeysTest {

    @Test
    void saveDataEnablesForeignKeysOnConcurrentConnections(@TempDir Path dir) throws SQLException {
        DAO dao = DAOFactory.getInstance().createSQLiteDAO(dir.resolve("test.db").toFile());
        try {
            dao.init();
            try (Connection first = dao.getConnection(); Connection second = dao.getConnection()) {
                assertForeignKeysEnabled(first);
                assertForeignKeysEnabled(second);
            }
        } finally {
            dao.dispose();
        }
    }

    @Test
    void statisticsEnablesForeignKeysOnConcurrentConnections(@TempDir Path dir) throws SQLException {
        StatisticsDAO dao = StatisticsDAOFactory.getInstance().createSQLiteDAO(dir.resolve("test.db").toFile());
        try {
            dao.init();
            try (Connection first = dao.getConnection(); Connection second = dao.getConnection()) {
                assertForeignKeysEnabled(first);
                assertForeignKeysEnabled(second);
            }
        } finally {
            dao.dispose();
        }
    }

    private static void assertForeignKeysEnabled(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement(); ResultSet result = statement.executeQuery("PRAGMA foreign_keys")) {
            assertTrue(result.next());
            assertEquals(1, result.getInt(1));
        }
    }
}
