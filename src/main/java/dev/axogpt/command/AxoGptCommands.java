package dev.axogpt.command;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;

import static net.minecraft.server.command.CommandManager.literal;

public final class AxoGptCommands {
    private AxoGptCommands() {}

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher) {
        dispatcher.register(literal("axogpt")
            .then(literal("durum").executes(context -> {
                context.getSource().sendFeedback(() -> Text.literal("§bAxoGPT §7» §aÇalışıyor. İnatçılık: §eOrta"), false);
                return 1;
            }))
            .then(literal("merhaba").executes(context -> {
                context.getSource().sendFeedback(() -> Text.literal("§bAxoGPT §7» §fSelam! Hazırım."), false);
                return 1;
            }))
            .executes(context -> {
                context.getSource().sendFeedback(() -> Text.literal("§bAxoGPT §7» §fKomutlar: /axogpt durum, /axogpt merhaba"), false);
                return 1;
            })
        );
    }
}
