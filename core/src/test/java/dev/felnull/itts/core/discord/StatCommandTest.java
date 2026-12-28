package dev.felnull.itts.core.discord;

import dev.felnull.itts.core.discord.command.StatCommand;
import dev.felnull.itts.core.statistics.StatisticsManager;
import dev.felnull.itts.core.statistics.dao.StatisticsDAO;
import dev.felnull.itts.core.statistics.repository.StatisticsRepository;
import java.sql.SQLException;
import static org.junit.jupiter.api.Assertions.*;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.requests.restaction.interactions.ReplyCallbackAction;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import static org.mockito.Mockito.*;

class StatCommandTest {
    @Test
    void connectionFailureDoesNotProduceZeroCounts() throws SQLException {
        StatisticsDAO dao = mock(StatisticsDAO.class);
        SQLException failure = new SQLException("connection unavailable");
        when(dao.getConnection()).thenThrow(failure);
        StatisticsRepository repository = StatisticsRepository.create(dao);
        IllegalStateException error = assertThrows(IllegalStateException.class, () -> repository.sumCount(1, 2L, null, null));
        assertSame(failure, error.getCause());
    }

    @Test
    void reportsRecoverySeparatelyFromDisabledStatistics() {
        StatisticsManager manager = mock(StatisticsManager.class);
        SlashCommandInteractionEvent event = mock(SlashCommandInteractionEvent.class);
        ReplyCallbackAction reply = mock(ReplyCallbackAction.class, RETURNS_SELF);
        when(event.reply(anyString())).thenReturn(reply);
        try (MockedStatic<StatisticsManager> stats = mockStatic(StatisticsManager.class)) {
            stats.when(StatisticsManager::getInstance).thenReturn(manager);
            StatCommand command = new StatCommand();
            command.commandInteraction(event);
            verify(event).reply("統計機能は無効になっています");
            when(manager.isEnabled()).thenReturn(true);
            command.commandInteraction(event);
            verify(event).reply("現在、統計を取得できません。しばらくしてから再度お試しください。");
        }
    }
}
