package dev.felnull.itts.core.discord;

import dev.felnull.itts.core.discord.command.StatCommand;
import dev.felnull.itts.core.statistics.StatisticsManager;
import dev.felnull.itts.core.statistics.dao.StatisticsDAO;
import dev.felnull.itts.core.statistics.repository.StatisticsRepository;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.InteractionHook;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/** 統計の取得に失敗した場合の表示を検証する。 */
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
        InteractionHook hook = mock(InteractionHook.class, RETURNS_DEEP_STUBS);
        when(event.getHook()).thenReturn(hook);
        try (MockedStatic<StatisticsManager> stats = mockStatic(StatisticsManager.class)) {
            stats.when(StatisticsManager::getInstance).thenReturn(manager);
            StatCommand command = new StatCommand();
            command.commandInteraction(event);
            verify(hook).editOriginal("統計機能は無効になっています");
            when(manager.isEnabled()).thenReturn(true);
            command.commandInteraction(event);
            verify(hook).editOriginal("現在、統計を取得できません。しばらくしてから再度お試しください。");
        }
    }
}
