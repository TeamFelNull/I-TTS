package dev.felnull.itts.core.database;

import dev.felnull.itts.core.ITTSRuntime;
import dev.felnull.itts.core.config.Config;
import dev.felnull.itts.core.config.DataBaseConfig;
import dev.felnull.itts.core.savedata.SaveDataManager;
import dev.felnull.itts.core.savedata.dao.DAO;
import dev.felnull.itts.core.savedata.dao.DAOFactory;
import dev.felnull.itts.core.savedata.legacy.LegacyMigrator;
import dev.felnull.itts.core.savedata.repository.DataRepository;
import dev.felnull.itts.core.statistics.StatisticsManager;
import dev.felnull.itts.core.statistics.dao.StatisticsDAO;
import dev.felnull.itts.core.statistics.dao.StatisticsDAOFactory;
import dev.felnull.itts.core.statistics.repository.StatisticsRepository;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.sql.SQLException;
import java.sql.SQLTransientConnectionException;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

/**
 * MySQLの接続取得失敗時に既存のリポジトリを維持する。
 */
class MySQLRecoveryTest {
    /** 実DBを使用しないランタイム */
    private final ITTSRuntime runtime = mock(ITTSRuntime.class, RETURNS_DEEP_STUBS);

    /** テストごとの接続設定 */
    private final Config config = runtime.getConfigManager().getConfig();

    @Test
    void keepsSaveRepositoryAfterConnectionFailures() throws SQLException {
        SaveDataManager manager = mock(SaveDataManager.class, withSettings().useConstructor().defaultAnswer(CALLS_REAL_METHODS));
        DAO dao = mock(DAO.class, RETURNS_DEEP_STUBS);
        DAOFactory factory = mock(DAOFactory.class);
        when(config.getDataBaseConfig().getType()).thenReturn(DataBaseConfig.DataBaseType.MYSQL);
        when(factory.createMysqlDAO(any(), anyInt(), any(), any(), any())).thenReturn(dao);
        try (MockedStatic<ITTSRuntime> app = mockStatic(ITTSRuntime.class);
             MockedStatic<LegacyMigrator> migration = mockStatic(LegacyMigrator.class);
             MockedStatic<DAOFactory> factories = mockStatic(DAOFactory.class)) {
            app.when(ITTSRuntime::getInstance).thenReturn(runtime);
            factories.when(DAOFactory::getInstance).thenReturn(factory);
            manager.init();
            DataRepository repository = manager.getRepository();
            when(dao.getConnection()).thenThrow(new SQLTransientConnectionException());
            for (int i = 0; i < 5; i++) {
                assertThrows(RuntimeException.class, () -> repository.getAllDenyUser(1L));
            }
            assertSame(repository, manager.getRepository());
            verify(dao, never()).dispose();
        }
    }

    @Test
    void keepsStatisticsRepositoryAfterConnectionFailures() throws SQLException {
        StatisticsManager manager = mock(StatisticsManager.class, withSettings().useConstructor().defaultAnswer(CALLS_REAL_METHODS));
        StatisticsDAO dao = mock(StatisticsDAO.class, RETURNS_DEEP_STUBS);
        StatisticsDAOFactory factory = mock(StatisticsDAOFactory.class);
        when(config.getStatisticsConfig().isEnable()).thenReturn(true);
        when(config.getStatisticsConfig().getDataBase().getType()).thenReturn(DataBaseConfig.DataBaseType.MYSQL);
        when(config.getDataBaseConfig().getType()).thenReturn(DataBaseConfig.DataBaseType.SQLITE);
        when(factory.createMysqlDAO(any(), anyInt(), any(), any(), any())).thenReturn(dao);
        try (MockedStatic<ITTSRuntime> app = mockStatic(ITTSRuntime.class);
             MockedStatic<StatisticsDAOFactory> factories = mockStatic(StatisticsDAOFactory.class)) {
            app.when(ITTSRuntime::getInstance).thenReturn(runtime);
            factories.when(StatisticsDAOFactory::getInstance).thenReturn(factory);
            manager.init();
            StatisticsRepository repository = manager.getRepository();
            when(dao.getConnection()).thenThrow(new SQLTransientConnectionException());
            for (int i = 0; i < 5; i++) {
                assertThrows(RuntimeException.class, () -> repository.increment(1L, 1L, null, null, LocalDate.EPOCH, 1, 1));
            }
            assertSame(repository, manager.getRepository());
            verify(dao, never()).dispose();
        }
    }
}
