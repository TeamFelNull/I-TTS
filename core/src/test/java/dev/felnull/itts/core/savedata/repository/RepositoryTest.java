package dev.felnull.itts.core.savedata.repository;

import dev.felnull.itts.core.dict.DictionaryUseEntry;
import dev.felnull.itts.core.savedata.MySQLTestOperation;
import dev.felnull.itts.core.savedata.dao.DAO;
import dev.felnull.itts.core.tts.TTSChannelPair;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.sql.Connection;
import java.sql.SQLTransientConnectionException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.AdditionalAnswers.delegatesTo;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;

public class RepositoryTest extends RepoBaseTest {

    @Test
    void readsUncachedDataWithOneAvailableConnection() throws Exception {
        TTSChannelPair channels = new TTSChannelPair(123L, 456L);
        DataRepository seed = createRepository();
        try {
            seed.getBotStateData(101L, 303L).setConnectedChannelPair(channels);
        } finally {
            seed.dispose();
        }

        DAO database = createDAO();
        DAO limited = mock(DAO.class, delegatesTo(database));
        AtomicReference<Connection> last = new AtomicReference<>();
        doAnswer(invocation -> {
            Connection previous = last.get();
            if (previous != null && !previous.isClosed()) {
                throw new SQLTransientConnectionException("No free connection");
            }
            Connection connection = database.getConnection();
            last.set(connection);
            return connection;
        }).when(limited).getConnection();

        DataRepository repo = DataRepository.create(limited);
        try {
            repo.init();
            assertEquals(channels, repo.getAllBotStateData(303L).get(101L).getConnectedChannelPair());
            ServerUserData user = repo.getServerUserData(101L, 202L);
            user.setVoiceType("test");
            assertEquals("test", user.getVoiceType());
        } finally {
            repo.dispose();
        }
    }

    @Test
    @EnabledIfEnvironmentVariable(named = "I_TTS_MYSQL_TEST", matches = "ENABLE")
    void testMySQL() throws Exception {

        DAO dao1 = MySQLTestOperation.createDAO();
        dao1.init();
        try (Connection connection = dao1.getConnection()) {
            MySQLTestOperation.clearDataBase(connection);
        }
        dao1.dispose();

        DataRepository repo = DataRepository.create(MySQLTestOperation.createDAO());
        repo.init();

        ServerData serverData = repo.getServerData(114514);
        serverData.setIgnoreRegex("イキスギ");
        assertEquals("イキスギ", serverData.getIgnoreRegex());

        repo.dispose();

        DAO dao2 = MySQLTestOperation.createDAO();
        dao2.init();
        try (Connection connection = dao2.getConnection()) {
            MySQLTestOperation.clearDataBase(connection);
        }
        dao2.dispose();
    }

    @Test
    void testGetAllConnectedChannel() {
        DataRepository repo = createRepository();

        BotStateData botStateData1 = repo.getBotStateData(114L, 514L);
        BotStateData botStateData2 = repo.getBotStateData(364L, 514L);
        BotStateData botStateData3 = repo.getBotStateData(114L, 810L);
        BotStateData botStateData4 = repo.getBotStateData(110L, 810L);

        botStateData1.setConnectedChannelPair(new TTSChannelPair(10L, 20L));
        botStateData2.setConnectedChannelPair(new TTSChannelPair(30L, 40L));
        botStateData3.setConnectedChannelPair(new TTSChannelPair(50L, 60L));
        botStateData4.setConnectedChannelPair(null);

        Map<Long, TTSChannelPair> ret1 = repo.getAllConnectedChannel(514L);
        Map<Long, TTSChannelPair> ret2 = repo.getAllConnectedChannel(810L);

        assertEquals(2, ret1.size());
        assertEquals(new TTSChannelPair(10L, 20L), ret1.get(114L));
        assertEquals(new TTSChannelPair(30L, 40L), ret1.get(364L));

        assertEquals(1, ret2.size());
        assertEquals(new TTSChannelPair(50L, 60L), ret2.get(114L));

        repo.dispose();
    }

    @Test
    void testGetAllDenyUser() {
        DataRepository repo = createRepository();

        ServerUserData serverUserData1 = repo.getServerUserData(114L, 1919L);
        ServerUserData serverUserData2 = repo.getServerUserData(514L, 810L);
        ServerUserData serverUserData3 = repo.getServerUserData(114L, 364364L);
        ServerUserData serverUserData4 = repo.getServerUserData(114L, 110L);

        serverUserData1.setDeny(true);
        serverUserData2.setDeny(true);
        serverUserData3.setDeny(true);
        serverUserData4.setDeny(false);

        List<Long> ret = repo.getAllDenyUser(114L);
        assertEquals(2, ret.size());
        assertTrue(ret.contains(1919L));
        assertTrue(ret.contains(364364L));

        repo.dispose();
    }

    @Test
    void testGetAllDictionaryUseData() {
        DataRepository repo = createRepository();

        DictionaryUseData dictionaryUseData1 = repo.getDictionaryUseData(114L, "abbreviation");
        DictionaryUseData dictionaryUseData2 = repo.getDictionaryUseData(514L, "global");
        DictionaryUseData dictionaryUseData3 = repo.getDictionaryUseData(114L, "romaji");
        DictionaryUseData dictionaryUseData4 = repo.getDictionaryUseData(114L, "server");

        dictionaryUseData1.setEnable(true);
        dictionaryUseData1.setPriority(5);

        dictionaryUseData2.setEnable(true);
        dictionaryUseData2.setPriority(2);

        dictionaryUseData3.setEnable(false);
        dictionaryUseData3.setPriority(6);

        dictionaryUseData4.setEnable(null);
        dictionaryUseData4.setPriority(null);

        List<DictionaryUseEntry> ret = repo.getAllDictionaryUseData(114L);
        assertEquals(3, ret.size());
        assertTrue(ret.contains(new DictionaryUseEntry("abbreviation", true, 5)));
        assertTrue(ret.contains(new DictionaryUseEntry("romaji", false, 6)));
        assertTrue(ret.contains(new DictionaryUseEntry("server", null, null)));

        repo.dispose();
    }

    @Test
    void testGetAllBotStateData() {
        DataRepository repo = createRepository();
        long botId1 = 364;
        long botId2 = 114;

        assertTrue(repo.getAllBotStateData(botId1).isEmpty());
        assertTrue(repo.getAllBotStateData(botId2).isEmpty());

        long server1 = 13;
        long server2 = 24;

        repo.getBotStateData(server1, botId1).setConnectedChannelPair(new TTSChannelPair(10L, 20L));

        assertEquals(1, repo.getAllBotStateData(botId1).size());
        Map.Entry<Long, BotStateData> ret1 = repo.getAllBotStateData(botId1).entrySet().stream().findFirst().orElseThrow();
        assertEquals(server1, ret1.getKey());
        assertEquals(new TTSChannelPair(10L, 20L), ret1.getValue().getConnectedChannelPair());
        assertTrue(repo.getAllBotStateData(botId2).isEmpty());

        repo.getBotStateData(server2, botId1).setReconnectChannelPair(new TTSChannelPair(20L, 30L));
        repo.getBotStateData(server2, botId2).setConnectedChannelPair(new TTSChannelPair(40L, 50L));

        assertEquals(2, repo.getAllBotStateData(botId1).size());
        assertEquals(1, repo.getAllBotStateData(botId2).size());
        Map<Long, BotStateData> ret2 = repo.getAllBotStateData(botId1);
        Map.Entry<Long, BotStateData> ret3 = repo.getAllBotStateData(botId2).entrySet().stream().findFirst().orElseThrow();

        assertTrue(ret2.containsKey(server1));
        assertTrue(ret2.containsKey(server2));
        assertEquals(new TTSChannelPair(10L, 20L), ret2.get(server1).getConnectedChannelPair());
        assertEquals(new TTSChannelPair(20L, 30L), ret2.get(server2).getReconnectChannelPair());

        assertEquals(server2, ret3.getKey());
        assertEquals(new TTSChannelPair(40L, 50L), ret3.getValue().getConnectedChannelPair());

        repo.dispose();
    }
}
