package dev.felnull.itts.core;

import dev.felnull.itts.core.savedata.dao.DAO;
import dev.felnull.itts.core.savedata.dao.DAOFactory;
import dev.felnull.itts.core.savedata.repository.DataRepository;
import dev.felnull.itts.core.statistics.dao.StatisticsDAO;
import dev.felnull.itts.core.statistics.dao.StatisticsDAOFactory;
import dev.felnull.itts.core.statistics.repository.StatisticsRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.spy;

class RepositoryInitializationTest {
    @TempDir
    Path directory;

    @Test
    void closesSaveDataPoolWhenSchemaInitializationFails() throws SQLException {
        DAO dao = spy(DAOFactory.getInstance().createSQLiteDAO(directory.resolve("save.db").toFile()));
        IllegalStateException failure = new IllegalStateException();
        doThrow(failure).when(dao).serverKeyTable();
        DataRepository repo = DataRepository.create(dao);
        try {
            assertSame(failure, assertThrows(IllegalStateException.class, repo::init));
            assertThrows(SQLException.class, dao::getConnection);
        } finally {
            repo.dispose();
        }
    }

    @Test
    void closesStatisticsPoolWhenSchemaInitializationFails() throws SQLException {
        StatisticsDAO dao = spy(StatisticsDAOFactory.getInstance().createSQLiteDAO(directory.resolve("stats.db").toFile()));
        IllegalStateException failure = new IllegalStateException();
        doThrow(failure).when(dao).botKeyTable();
        StatisticsRepository repo = StatisticsRepository.create(dao);
        try {
            assertSame(failure, assertThrows(IllegalStateException.class, repo::init));
            assertThrows(SQLException.class, dao::getConnection);
        } finally {
            repo.dispose();
        }
    }
}
