package dev.felnull.itts.core.savedata;

import dev.felnull.itts.core.ITTSRuntime;
import dev.felnull.itts.core.config.DataBaseConfig;
import dev.felnull.itts.core.savedata.dao.DAO;
import dev.felnull.itts.core.savedata.dao.DAOFactory;
import dev.felnull.itts.core.savedata.repository.DataRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.MockedStatic;

import java.io.File;
import java.lang.reflect.Constructor;
import java.nio.file.Path;
import java.sql.SQLTransientConnectionException;

import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class SaveDataManagerTest {
    @Test
    void recoveredRepositoryDoesNotInheritPreviousFailures(@TempDir Path directory) throws Exception {
        Constructor<SaveDataManager> constructor = SaveDataManager.class.getDeclaredConstructor();
        constructor.setAccessible(true);
        SaveDataManager manager = constructor.newInstance();
        DAOFactory factory = DAOFactory.getInstance();
        File db = directory.resolve("save.db").toFile();
        DAO first = spy(factory.createSQLiteDAO(db));
        DAO second = spy(factory.createSQLiteDAO(db));
        DAOFactory testFactory = mock(DAOFactory.class);
        when(testFactory.createSQLiteDAO(any())).thenReturn(first, second).thenAnswer(call -> factory.createSQLiteDAO(db));
        ITTSRuntime runtime = mock(ITTSRuntime.class, RETURNS_DEEP_STUBS);
        when(runtime.getConfigManager().getConfig().getDataBaseConfig().getType()).thenReturn(DataBaseConfig.DataBaseType.SQLITE);
        when(runtime.getAsyncWorkerExecutor()).thenReturn(Runnable::run);

        try (MockedStatic<ITTSRuntime> runtimes = mockStatic(ITTSRuntime.class);
             MockedStatic<DAOFactory> factories = mockStatic(DAOFactory.class)) {
            runtimes.when(ITTSRuntime::getInstance).thenReturn(runtime);
            factories.when(DAOFactory::getInstance).thenReturn(testFactory);
            manager.init();
            try {
                DataRepository original = manager.getRepository();
                doThrow(SQLTransientConnectionException.class).when(first).getConnection();
                for (int i = 0; i < 5; i++) {
                    assertThrows(RuntimeException.class, () -> original.getAllDenyUser(1L));
                }
                DataRepository recovered = manager.getRepository();
                assertNotSame(original, recovered);
                doThrow(SQLTransientConnectionException.class).when(second).getConnection();
                assertThrows(RuntimeException.class, () -> recovered.getAllDenyUser(1L));
                assertSame(recovered, manager.getRepository());
            } finally {
                manager.getRepository().dispose();
            }
        }
    }
}
