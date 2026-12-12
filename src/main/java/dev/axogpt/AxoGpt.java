package dev.axogpt;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import static net.minecraft.server.command.CommandManager.literal;

public final class AxoGpt implements ModInitializer {
    public static final String MOD_ID = "axogpt";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    private static final String BOT_NAME = "AxoGPT";
    private static int followTick = 0;

    @Override
    public void onInitialize() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
            dispatcher.register(literal("axobot").then(literal("çağır").executes(context -> {
                ServerPlayerEntity owner = context.getSource().getPlayerOrThrow();
                MinecraftServer server = owner.getServer();
                if (server == null) return 0;

                ServerPlayerEntity bot = server.getPlayerManager().getPlayer(BOT_NAME);
                if (bot == null) {
                    ServerCommandSource carpetSource = owner.getCommandSource().withLevel(4);
                    server.getCommandManager().executeWithPrefix(carpetSource, "player " + BOT_NAME + " spawn");
                    bot = server.getPlayerManager().getPlayer(BOT_NAME);
                }

                if (bot == null) {
                    owner.sendMessage(Text.literal("§bAxoGPT §7» Carpet oyuncusu oluşturulamadı. Carpet 1.21.1 kurulumunu kontrol et."), false);
                    return 0;
                }
                owner.sendMessage(Text.literal("§bAxoGPT §7» §fBuradayım! Artık kurt değil, Carpet oyuncusuyum."), false);
                return 1;
            })))
        );

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (++followTick < 20) return;
            followTick = 0;
            ServerPlayerEntity bot = server.getPlayerManager().getPlayer(BOT_NAME);
            if (bot == null) return;

            ServerPlayerEntity owner = null;
            double nearest = Double.MAX_VALUE;
            for (ServerPlayerEntity candidate : server.getPlayerManager().getPlayerList()) {
                if (candidate == bot) continue;
                double distance = bot.squaredDistanceTo(candidate);
                if (distance < nearest) {
                    nearest = distance;
                    owner = candidate;
                }
            }
            if (owner == null) return;

            ServerCommandSource source = bot.getCommandSource().withLevel(4);
            if (nearest > 16.0) {
                server.getCommandManager().executeWithPrefix(source,
                    "player " + BOT_NAME + " look at " + owner.getX() + " " + owner.getY() + " " + owner.getZ());
                server.getCommandManager().executeWithPrefix(source, "player " + BOT_NAME + " move forward");
            } else {
                server.getCommandManager().executeWithPrefix(source, "player " + BOT_NAME + " stop");
            }
        });

        ServerMessageEvents.CHAT_MESSAGE.register((message, sender, params) -> {
            MinecraftServer server = sender.getServer();
            if (server == null || server.getPlayerManager().getPlayer(BOT_NAME) == null) return;
            String text = message.getContent().getString().toLowerCase(java.util.Locale.ROOT);
            if (text.contains("merhaba") || text.contains("selam")) {
                sender.sendMessage(Text.literal("§bAxoGPT §7» §fSelam! Bugün ne yapıyoruz?"), false);
            } else if (text.contains("odun")) {
                sender.sendMessage(Text.literal("§bAxoGPT §7» §fYine mi odun? Tamam, ama mola hakkım var!"), false);
            } else if (text.contains("ev yap") || text.contains("ev inşa et")) {
                sender.sendMessage(Text.literal("§bAxoGPT §7» §fİnşa ve kaynak planlama sistemim hâlâ geliştiriliyor."), false);
            } else if (text.contains("takip et") || text.contains("yanıma gel")) {
                sender.sendMessage(Text.literal("§bAxoGPT §7» §fPeşindeyim!"), false);
            }
        });
        LOGGER.info("AxoGPT initialized with Carpet fake-player integration.");
    }
}
