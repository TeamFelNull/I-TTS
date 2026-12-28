package dev.felnull.itts.core.discord;

import dev.felnull.itts.core.discord.command.BaseCommand;
import dev.felnull.itts.core.discord.command.SkipCommand;
import dev.felnull.itts.core.tts.TTSInstance;
import dev.felnull.itts.core.tts.TTSManager;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.requests.restaction.WebhookMessageCreateAction;
import java.util.function.Consumer;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import net.dv8tion.jda.api.interactions.InteractionHook;
import net.dv8tion.jda.api.requests.restaction.interactions.ReplyCallbackAction;
import org.junit.jupiter.api.Test;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/** DB待機中のイベント順序と返信先を検証する。 */
class DCEventListenerTest {
    @Test
    void slowCommandKeepsGuildOrderWithoutBlockingReceptionOrAnotherGuild() throws Exception {
        Bot bot = new Bot();
        BaseCommand command = mock(BaseCommand.class);
        bot.baseCommands.add(command);
        Guild guild = mock(Guild.class);
        Guild other = mock(Guild.class);
        when(other.getIdLong()).thenReturn(1L);
        SlashCommandInteractionEvent event = mock(SlashCommandInteractionEvent.class);
        when(event.getGuild()).thenReturn(guild);
        when(command.isCommandMatch(event)).thenReturn(true);
        ReplyCallbackAction reply = mock(ReplyCallbackAction.class, RETURNS_SELF);
        when(event.reply(anyString())).thenReturn(reply);
        CompletableFuture<InteractionHook> acknowledged = new CompletableFuture<>();
        when(reply.submit()).thenReturn(acknowledged);
        CountDownLatch started = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        doAnswer(invocation -> {
            started.countDown();
            release.await(10, TimeUnit.SECONDS);
            return null;
        }).when(command).commandInteraction(event);
        DCEventListener listener = spy(new DCEventListener(bot));
        TTSManager tts = mock(TTSManager.class);
        doReturn(tts).when(listener).getTTSManager();
        MessageReceivedEvent sameGuildMessage = message(guild);
        MessageReceivedEvent otherGuildMessage = message(other);
        try {
            CompletableFuture.runAsync(() -> listener.onSlashCommandInteraction(event)).get(3, TimeUnit.SECONDS);
            verify(reply).setEphemeral(true);
            verify(reply).submit();
            assertEquals(1, started.getCount());
            acknowledged.complete(mock(InteractionHook.class));
            assertTrue(started.await(3, TimeUnit.SECONDS));
            listener.onMessageReceived(sameGuildMessage);
            listener.onMessageReceived(otherGuildMessage);
            verify(tts, timeout(3000)).canSpeak(other);
            verify(tts, never()).canSpeak(guild);
        } finally {
            release.countDown();
        }
        verify(tts, timeout(3000)).canSpeak(guild);
    }

    @Test
    @SuppressWarnings("unchecked")
    void publicSkipResultReplacesPrivateProgressNoticeWithFollowup() {
        SkipCommand skip = spy(new SkipCommand());
        TTSManager tts = mock(TTSManager.class);
        doReturn(tts).when(skip).getTTSManager();
        TTSInstance instance = mock(TTSInstance.class);
        when(tts.getTTSInstance(0L)).thenReturn(instance);
        when(instance.skipAll()).thenReturn(2);
        SlashCommandInteractionEvent event = mock(SlashCommandInteractionEvent.class);
        when(event.getGuild()).thenReturn(mock(Guild.class));
        InteractionHook hook = mock(InteractionHook.class, RETURNS_DEEP_STUBS);
        when(event.getHook()).thenReturn(hook);
        WebhookMessageCreateAction<Message> followup = mock(WebhookMessageCreateAction.class, RETURNS_SELF);
        when(hook.sendMessage(anyString())).thenReturn(followup);
        doAnswer(invocation -> {
            invocation.<Consumer<Message>>getArgument(0).accept(mock(Message.class));
            return null;
        }).when(followup).queue(any(), any());
        skip.commandInteraction(event);
        verify(hook).sendMessage("2個の読み上げをスキップしました。");
        verify(followup).setEphemeral(false);
        verify(hook.deleteOriginal()).queue();
    }

    private MessageReceivedEvent message(Guild guild) {
        MessageReceivedEvent event = mock(MessageReceivedEvent.class);
        when(event.getGuild()).thenReturn(guild);
        when(event.isFromGuild()).thenReturn(true);
        return event;
    }
}
