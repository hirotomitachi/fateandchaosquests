package pl.fcquests.server;

import com.mojang.brigadier.CommandDispatcher;
import dev.ftb.mods.ftbquests.api.FTBQuestsAPI;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

/** /fcq reload | validate | here */
public final class JournalCommands {
    private JournalCommands() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("fcq")
                .then(Commands.literal("reload")
                        .requires(s -> s.hasPermission(2))
                        .executes(ctx -> {
                            MissionRegistry.reload();
                            int usable = MissionRegistry.usable(FTBQuestsAPI.api().getQuestFile(false)).size();
                            JournalService.resyncAll(ctx.getSource().getServer());
                            ctx.getSource().sendSuccess(() -> Component.translatable("command.fcquests.reloaded", usable), true);
                            return usable;
                        }))
                .then(Commands.literal("validate")
                        .requires(s -> s.hasPermission(2))
                        .executes(ctx -> {
                            MissionRegistry.usable(FTBQuestsAPI.api().getQuestFile(false));
                            List<String> problems = MissionRegistry.problems();
                            if (problems.isEmpty()) {
                                ctx.getSource().sendSuccess(() -> Component.translatable("command.fcquests.valid"), false);
                            } else {
                                ctx.getSource().sendSuccess(() -> Component.translatable("command.fcquests.problems", problems.size())
                                        .withStyle(ChatFormatting.YELLOW), false);
                                for (String p : problems) {
                                    ctx.getSource().sendSuccess(() -> Component.literal(" - " + p).withStyle(ChatFormatting.RED), false);
                                }
                            }
                            return problems.size();
                        }))
                .then(Commands.literal("here")
                        .executes(ctx -> {
                            ServerPlayer p = ctx.getSource().getPlayerOrException();
                            String snippet = "\"marker\": { \"pos\": [" + p.getBlockX() + ", " + p.getBlockY() + ", " + p.getBlockZ()
                                    + "], \"dim\": \"" + p.level().dimension().location() + "\" }";
                            ctx.getSource().sendSuccess(() -> Component.translatable("command.fcquests.here"), false);
                            ctx.getSource().sendSuccess(() -> Component.literal(snippet)
                                    .withStyle(s -> s.withColor(ChatFormatting.GREEN)
                                            .withClickEvent(new ClickEvent(ClickEvent.Action.COPY_TO_CLIPBOARD, snippet))), false);
                            return 1;
                        })));
    }
}
