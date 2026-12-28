package dev.felnull.itts.core.discord.command;

import dev.felnull.itts.core.ITTSRuntimeUse;
import net.dv8tion.jda.api.Permission;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.events.interaction.command.CommandAutoCompleteInteractionEvent;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.DefaultMemberPermissions;
import net.dv8tion.jda.api.interactions.commands.build.SlashCommandData;
import net.dv8tion.jda.api.requests.restaction.WebhookMessageCreateAction;
import org.jetbrains.annotations.NotNull;

/**
 * 全コマンドのベース
 *
 * @author MORIMORI0317
 */
public abstract class BaseCommand implements ITTSRuntimeUse {
    /**
     * メンバーのデフォルト権限
     */
    protected static final DefaultMemberPermissions MEMBERS_PERMISSIONS = DefaultMemberPermissions.enabledFor(Permission.VOICE_CONNECT, Permission.MESSAGE_SEND);

    /**
     * オーナーのデフォルト権限
     */
    protected static final DefaultMemberPermissions OWNERS_PERMISSIONS = DefaultMemberPermissions.enabledFor(Permission.MANAGE_SERVER);

    /**
     * 時間を相対的に表示するフォーマット
     */
    protected static final String RELATIVE_TIME_FORMAT = "<t:%d:R>";

    /**
     * コマンド名
     */
    @NotNull
    protected final String name;

    /**
     * コンストラクタ
     *
     * @param name コマンド名
     */
    protected BaseCommand(@NotNull String name) {
        this.name = name;
    }

    /**
     * このコマンドを実行しようとしているスラッシュコマンドイベントかどうか確認
     *
     * @param event スラッシュコマンドイベント
     * @return このコマンドを実行しようとしているかどうか
     */
    public boolean isCommandMatch(SlashCommandInteractionEvent event) {
        return name.equals(event.getName()) && event.getGuild() != null && event.getMember() != null;
    }

    /**
     * このコマンドの自動補完イベントかどうか確認
     *
     * @param event 自動補完イベント
     * @return このコマンドの自動補完イベントかどうか
     */
    public boolean isAutoCompleteMatch(CommandAutoCompleteInteractionEvent event) {
        return name.equals(event.getName()) && event.getGuild() != null && event.getMember() != null;
    }

    /**
     * このコマンドのスラッシュコマンドを作成
     *
     * @return スラッシュコマンド
     */
    @NotNull
    public abstract SlashCommandData createSlashCommand();

    /**
     * スラッシュコマンドイベントからこのコマンドを実行
     *
     * @param event スラッシュコマンドイベント
     */
    public abstract void commandInteraction(SlashCommandInteractionEvent event);

    static void reply(SlashCommandInteractionEvent event, String text, boolean ephemeral) {
        if (ephemeral) {
            event.getHook().editOriginal(text).queue();
        } else {
            publish(event, event.getHook().sendMessage(text));
        }
    }

    static void replyEmbed(SlashCommandInteractionEvent event, MessageEmbed embed, boolean ephemeral) {
        if (ephemeral) {
            event.getHook().editOriginalEmbeds(embed).setContent("").queue();
        } else {
            publish(event, event.getHook().sendMessageEmbeds(embed));
        }
    }

    static void publish(SlashCommandInteractionEvent event, WebhookMessageCreateAction<Message> message) {
        message.setEphemeral(false).queue(sent -> event.getHook().deleteOriginal().queue(),
                failure -> event.getHook().editOriginal("結果を送信できませんでした。").queue());
    }

    /**
     * 自動補完イベントからコマンドを実行
     *
     * @param event 自動補完イベント
     */
    public void autoCompleteInteraction(CommandAutoCompleteInteractionEvent event) {
    }
}
