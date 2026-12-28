package dev.felnull.itts.core.discord.command;

import dev.felnull.itts.core.savedata.SaveDataManager;
import dev.felnull.itts.core.savedata.legacy.LegacySaveDataLayer;
import dev.felnull.itts.core.savedata.legacy.LegacyServerUserData;
import dev.felnull.itts.core.util.DiscordUtils;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.requests.RestAction;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.InteractionContextType;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.Commands;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import net.dv8tion.jda.api.interactions.commands.build.SlashCommandData;
import net.dv8tion.jda.api.interactions.commands.build.SubcommandData;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Objects;

/**
 * 読み上げ拒否コンフィグ
 *
 * @author MORIMORI0317
 */
public class DenyCommand extends BaseCommand {

    /**
     * コンストラクタ
     */
    public DenyCommand() {
        super("deny");
    }

    @NotNull
    @Override
    public SlashCommandData createSlashCommand() {
        return Commands.slash("deny", "読み上げ拒否関係")
                .setContexts(InteractionContextType.GUILD)
                .setDefaultPermissions(OWNERS_PERMISSIONS)
                .addSubcommands(new SubcommandData("add", "読み上げ拒否リストにユーザーを追加")
                        .addOptions(new OptionData(OptionType.USER, "user", "ユーザー指定")
                                .setRequired(true)))
                .addSubcommands(new SubcommandData("remove", "読み上げ拒否リストからユーザーを削除")
                        .addOptions(new OptionData(OptionType.USER, "user", "ユーザー指定")
                                .setRequired(true)))
                .addSubcommands(new SubcommandData("show", "読み上げ拒否リストを表示"));
    }

    @Override
    public void commandInteraction(SlashCommandInteractionEvent event) {
        switch (Objects.requireNonNull(event.getSubcommandName())) {
            case "add" -> add(event);
            case "remove" -> remove(event);
            case "show" -> show(event);
            default -> {
            }
        }
    }

    private void remove(SlashCommandInteractionEvent event) {
        Guild guild = Objects.requireNonNull(event.getGuild());
        User user = Objects.requireNonNull(event.getOption("user", OptionMapping::getAsUser));

        if (user.isBot()) {
            reply(event, DiscordUtils.getEscapedName(guild, user) + "はBOTです。", true);
            return;
        }

        LegacySaveDataLayer legacySaveDataLayer = SaveDataManager.getInstance().getLegacySaveDataLayer();
        LegacyServerUserData sud = legacySaveDataLayer.getServerUserData(guild.getIdLong(), user.getIdLong());
        if (!sud.isDeny()) {
            reply(event, "読み上げ拒否をされていないユーザです。", true);
            return;
        }

        sud.setDeny(false);
        reply(event, DiscordUtils.getEscapedName(guild, user) + "の読み上げ拒否を解除します。", true);
    }

    private void show(SlashCommandInteractionEvent event) {
        LegacySaveDataLayer legacySaveDataLayer = SaveDataManager.getInstance().getLegacySaveDataLayer();

        Guild guild = Objects.requireNonNull(event.getGuild());
        List<Long> denyUsers = legacySaveDataLayer.getAllDenyUser(guild.getIdLong());

        if (denyUsers.isEmpty()) {
            reply(event, "読み上げ拒否されたユーザは存在しません。", true);
            return;
        }

        JDA jda = event.getJDA();

        List<RestAction<User>> fetches = denyUsers.stream()
                .<RestAction<User>>map(jda::retrieveUserById)
                .toList();

        RestAction.allOf(fetches).queue(users -> {
            StringBuilder sb = new StringBuilder();

            for (User user : users) {
                if (user != null) {
                    sb.append(DiscordUtils.getEscapedName(guild, user)).append("\n");
                }
            }

            if (sb.isEmpty()) {
                reply(event, "読み上げ拒否されたユーザの情報を取得できませんでした。", true);
                return;
            }

            reply(event, "読み上げ拒否されたユーザ一覧\n```\n" + sb + "```", true);
        }, failure -> reply(event, "読み上げ拒否されたユーザの情報を取得できませんでした。", true));
    }

    private void add(SlashCommandInteractionEvent event) {
        Guild guild = Objects.requireNonNull(event.getGuild());
        User user = event.getOption("user", OptionMapping::getAsUser);
        Objects.requireNonNull(user);

        if (user.isBot()) {
            reply(event, DiscordUtils.getEscapedName(guild, user) + "はBOTです。", true);
            return;
        }

        LegacySaveDataLayer legacySaveDataLayer = SaveDataManager.getInstance().getLegacySaveDataLayer();
        LegacyServerUserData sud = legacySaveDataLayer.getServerUserData(guild.getIdLong(), user.getIdLong());
        if (sud.isDeny()) {
            reply(event, "すでに読み上げ拒否をされているユーザです。", true);
            return;
        }

        sud.setDeny(true);
        reply(event, DiscordUtils.getEscapedName(guild, user) + "の読み上げ拒否します。", true);
    }
}
