package dev.axogpt;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Files;
import java.nio.file.Path;
import java.io.IOException;
import java.util.Properties;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import static net.minecraft.server.command.CommandManager.literal;

public final class AxoGpt implements ModInitializer {
    public static final String MOD_ID = "axogpt";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    private static final String BOT_NAME = "AxoGPT";
    private static final Map<UUID, BlockPos> SAVED_POSITIONS = new ConcurrentHashMap<>();
    private static UUID ownerId;
    private static int followTick;

    @Override
    public void onInitialize() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
            dispatcher.register(literal("axobot").then(literal("çağır").executes(context -> {
                ServerPlayerEntity owner = context.getSource().getPlayerOrThrow();
                MinecraftServer server = owner.getServer();
                if (server == null) return 0;
                ownerId = owner.getUuid();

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
                owner.sendMessage(Text.literal("§bAxoGPT §7» §fGeldim! Bugün görev listem ne?"), false);
                return 1;
            })))
        );

        ServerLifecycleEvents.SERVER_STARTED.register(AxoGpt::loadMemory);

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (++followTick < 20) return;
            followTick = 0;
            ServerPlayerEntity bot = server.getPlayerManager().getPlayer(BOT_NAME);
            ServerPlayerEntity owner = ownerId == null ? null : server.getPlayerManager().getPlayer(ownerId);
            if (bot == null || owner == null || bot == owner) return;

            ServerCommandSource source = bot.getCommandSource().withLevel(4);
            if (bot.squaredDistanceTo(owner) > 25.0) {
                server.getCommandManager().executeWithPrefix(source,
                    "player " + BOT_NAME + " look at " + owner.getX() + " " + owner.getY() + " " + owner.getZ());
                server.getCommandManager().executeWithPrefix(source, "player " + BOT_NAME + " move forward");
            } else {
                server.getCommandManager().executeWithPrefix(source, "player " + BOT_NAME + " stop");
            }
        });

        ServerMessageEvents.CHAT_MESSAGE.register((message, sender, params) -> {
            MinecraftServer server = sender.getServer();
            if (server == null || ownerId == null || !ownerId.equals(sender.getUuid())) return;
            ServerPlayerEntity bot = server.getPlayerManager().getPlayer(BOT_NAME);
            if (bot == null) return;
            String input = message.getContent().getString().toLowerCase(java.util.Locale.ROOT);
            ServerCommandSource source = bot.getCommandSource().withLevel(4);

            if (input.contains("selam") || input.contains("merhaba")) {
                reply(sender, "Selam! Görev bekliyorum. Ama mola hakkım da var.");
            } else if (input.contains("koordinat kaydet") || input.contains("burayı hatırla")) {
                SAVED_POSITIONS.put(ownerId, sender.getBlockPos().toImmutable());
                saveMemory(server);
                BlockPos p = sender.getBlockPos();
                reply(sender, "Tamam, burayı not ettim: " + p.getX() + ", " + p.getY() + ", " + p.getZ() + ".");
            } else if (input.contains("koordinata dön") || input.contains("kaydettiğin yere dön")) {
                BlockPos p = SAVED_POSITIONS.get(ownerId);
                if (p == null) reply(sender, "Henüz kayıtlı bir konumum yok. Önce 'koordinat kaydet' de.");
                else {
                    server.getCommandManager().executeWithPrefix(source,
                        "tp " + BOT_NAME + " " + p.getX() + " " + p.getY() + " " + p.getZ());
                    reply(sender, "Kayıtlı koordinata dönüyorum!");
                }
            } else if (input.contains("ev yap") || input.contains("ev inşa et")) {
                buildStarterHouse(server, bot);
                reply(sender, "Evi kurmaya başladım! Malzemeleri şimdilik komutla yerleştirdim; sonraki aşamada envanterden gerçek blok kullanımı eklenmeli.");
            } else if (input.contains("dur") || input.contains("bekle")) {
                server.getCommandManager().executeWithPrefix(source, "player " + BOT_NAME + " stop");
                reply(sender, "Peki, burada bekliyorum.");
            } else if (input.contains("takip et") || input.contains("yanıma gel")) {
                reply(sender, "Peşindeyim! Çok hızlı gitme, bacaklarım yoruluyor.");
            } else if (input.contains("odun")) {
                reply(sender, "Yine mi odun? Peki, ama bu sefer mola hakkımı kullanacağım!");
            } else if (input.contains("craft") || input.contains("üret")) {
                reply(sender, "Üretim görevini aldım. Gerçek envanter ve çalışma masası tarif sistemi henüz eklenmedi.");
            } else if (input.contains("yemek") || input.contains("aciktim") || input.contains("acık")) {
                reply(sender, "Açlık yönetimi sıradaki sistemlerden. Şu an otomatik yemek tüketemiyorum.");
            } else if (input.contains("savaş") || input.contains("pvp")) {
                reply(sender, "Savaş davranışı henüz hazır değil; şimdilik yanında kalıp takip edeceğim.");
            }
        });
        LOGGER.info("AxoGPT companion initialized.");
    }


    private static Path memoryFile(MinecraftServer server) {
        return server.getRunDirectory().toPath().resolve("saves").resolve(server.getSaveProperties().getLevelName()).resolve("axogpt-memory.properties");
    }

    private static void loadMemory(MinecraftServer server) {
        Path file = memoryFile(server);
        if (!Files.exists(file)) return;
        Properties properties = new Properties();
        try (var reader = Files.newBufferedReader(file)) {
            properties.load(reader);
            for (String key : properties.stringPropertyNames()) {
                String[] values = properties.getProperty(key, "").split(",");
                if (values.length != 3) continue;
                try {
                    SAVED_POSITIONS.put(UUID.fromString(key),
                        new BlockPos(Integer.parseInt(values[0]), Integer.parseInt(values[1]),
                            Integer.parseInt(values[2])).toImmutable());
                } catch (IllegalArgumentException ignored) {
                    LOGGER.warn("Skipping invalid AxoGPT memory entry for {}", key);
                }
            }
            LOGGER.info("Loaded {} AxoGPT saved locations.", SAVED_POSITIONS.size());
        } catch (IOException exception) {
            LOGGER.error("Could not load AxoGPT memory.", exception);
        }
    }

    private static void saveMemory(MinecraftServer server) {
        Properties properties = new Properties();
        SAVED_POSITIONS.forEach((uuid, pos) ->
            properties.setProperty(uuid.toString(), pos.getX() + "," + pos.getY() + "," + pos.getZ()));
        try {
            Path file = memoryFile(server);
            Files.createDirectories(file.getParent());
            try (var writer = Files.newBufferedWriter(file)) {
                properties.store(writer, "AxoGPT saved player locations");
            }
        } catch (IOException exception) {
            LOGGER.error("Could not save AxoGPT memory.", exception);
        }
    }

    private static void buildStarterHouse(MinecraftServer server, ServerPlayerEntity bot) {
        BlockPos p = bot.getBlockPos();
        int x = p.getX() + 3, y = p.getY(), z = p.getZ() + 3;
        ServerCommandSource source = bot.getCommandSource().withLevel(4);
        fill(server, source, x, y, z, x + 4, y, z + 4, "minecraft:oak_planks");
        fill(server, source, x, y + 1, z, x + 4, y + 3, z, "minecraft:oak_planks");
        fill(server, source, x, y + 1, z + 4, x + 4, y + 3, z + 4, "minecraft:oak_planks");
        fill(server, source, x, y + 1, z, x, y + 3, z + 4, "minecraft:oak_planks");
        fill(server, source, x + 4, y + 1, z, x + 4, y + 3, z + 4, "minecraft:oak_planks");
        fill(server, source, x, y + 4, z, x + 4, y + 4, z + 4, "minecraft:oak_planks");
        fill(server, source, x + 2, y + 1, z, x + 2, y + 2, z, "minecraft:air");
        fill(server, source, x + 1, y + 1, z + 1, x + 3, y + 2, z + 1, "minecraft:glass");
    }

    private static void fill(MinecraftServer server, ServerCommandSource source,
                             int x1, int y1, int z1, int x2, int y2, int z2, String block) {
        server.getCommandManager().executeWithPrefix(source,
            "fill " + x1 + " " + y1 + " " + z1 + " " + x2 + " " + y2 + " " + z2 + " " + block);
    }

    private static void reply(ServerPlayerEntity player, String text) {
        player.sendMessage(Text.literal("§bAxoGPT §7» §f" + text), false);
    }
}
