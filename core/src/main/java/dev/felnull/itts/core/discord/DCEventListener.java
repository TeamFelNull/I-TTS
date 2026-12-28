package dev.felnull.itts.core.discord;

import dev.felnull.itts.core.ITTSRuntimeUse;
import dev.felnull.itts.core.discord.command.BaseCommand;
import net.dv8tion.jda.api.entities.channel.unions.AudioChannelUnion;
import net.dv8tion.jda.api.events.guild.voice.GuildVoiceUpdateEvent;
import net.dv8tion.jda.api.events.interaction.command.CommandAutoCompleteInteractionEvent;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import net.dv8tion.jda.api.interactions.InteractionHook;
import org.jetbrains.annotations.NotNull;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/**
 * Discordのイベントリスナー
 *
 * @author MORIMORI0317
 */
public class DCEventListener extends ListenerAdapter implements ITTSRuntimeUse {
    /**
     * BOT
     */
    private final Bot bot;

    /**
     * コンストラクタ
     *
     * @param bot BOT
     */
    public DCEventListener(@NotNull Bot bot) {
        this.bot = bot;
    }

    @Override
    public void onSlashCommandInteraction(@NotNull SlashCommandInteractionEvent event) {
        this.bot.baseCommands.stream()
                .filter(n -> n.isCommandMatch(event))
                .findFirst()
                .ifPresent(command -> dispatchCommand(event, command));
    }

    private void dispatchCommand(SlashCommandInteractionEvent event, BaseCommand command) {
        CompletableFuture<InteractionHook> reply = event.reply("処理中です…").setEphemeral(true).submit().orTimeout(5, TimeUnit.SECONDS);
        boolean accepted = bot.getConnectControl().events().submit(event.getGuild().getIdLong(), () -> {
            InteractionHook hook = reply.join();
            try {
                command.commandInteraction(event);
            } catch (RuntimeException ex) {
                hook.editOriginal("処理に失敗しました。しばらくしてから再度お試しください。").queue();
                throw ex;
            }
        });
        if (!accepted) {
            reply.thenAccept(hook -> hook.editOriginal("混雑しています。しばらくしてから再度お試しください。").queue());
        }
    }

    @Override
    public void onCommandAutoCompleteInteraction(@NotNull CommandAutoCompleteInteractionEvent event) {
        this.bot.baseCommands.stream()
                .filter(n -> n.isAutoCompleteMatch(event))
                .findFirst()
                .ifPresent(command -> {
                    if (!bot.getConnectControl().events().submit(event.getGuild().getIdLong(), () -> command.autoCompleteInteraction(event))) {
                        event.replyChoices().queue();
                    }
                });
    }

    @Override
    public void onMessageReceived(@NotNull MessageReceivedEvent event) {
        if (!event.isFromGuild()) {
            return;
        }

        bot.getConnectControl().events().submit(event.getGuild().getIdLong(), () -> handleMessage(event));
    }

    private void handleMessage(MessageReceivedEvent event) {
        if (getTTSManager().canSpeak(event.getGuild())) {
            getTTSManager().sayChat(event.getGuild(), event.getChannel(), event.getMember(), event.getMessage());
            getTTSManager().sayUploadFile(event.getGuild(), event.getChannel(), event.getMember(), event.getMessage().getAttachments());
        }
    }

    @Override
    public void onGuildVoiceUpdate(@NotNull GuildVoiceUpdateEvent event) {
        ConnectControl control = bot.getConnectControl();
        control.events().submit(event.getGuild().getIdLong(), () -> {
            try {
                handleVoiceUpdate(event);
            } finally {
                control.getAdaptor().handleVoiceUpdate(event);
            }
        });
    }

    private void handleVoiceUpdate(GuildVoiceUpdateEvent event) {
        AudioChannelUnion join = event.getChannelJoined();
        AudioChannelUnion left = event.getChannelLeft();

        if (event.getMember().getUser().getIdLong() == bot.getJDA().getSelfUser().getIdLong()) {
            if (left != null) {
                getTTSManager().disconnect(event.getGuild());
            }

            if (join != null) {
                getTTSManager().connect(event.getGuild(), join);
            }
        }

        getTTSManager().onVCEvent(event.getGuild(), event.getMember(), join, left);
    }
}
