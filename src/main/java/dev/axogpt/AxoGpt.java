package dev.axogpt;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.minecraft.entity.Entity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.passive.WolfEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.block.Blocks;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import static net.minecraft.server.command.CommandManager.literal;

public final class AxoGpt implements ModInitializer {
    public static final String MOD_ID = "axogpt";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
            dispatcher.register(literal("axobot").then(literal("çağır").executes(context -> {
                ServerPlayerEntity player = context.getSource().getPlayerOrThrow();
                ServerWorld world = player.getServerWorld();
                WolfEntity bot = net.minecraft.entity.EntityType.WOLF.create(world, SpawnReason.COMMAND);
                if (bot == null) {
                    player.sendMessage(Text.literal("§bAxoGPT §7» Şu an gelemiyorum!"), false);
                    return 0;
                }
                bot.refreshPositionAndAngles(player.getX() + 1.5, player.getY(), player.getZ() + 1.5, player.getYaw(), 0);
                bot.setOwner(player);
                bot.setTamed(true, true);
                bot.setCustomName(Text.literal("§bAxoGPT"));
                bot.setCustomNameVisible(true);
                bot.setPersistent();
                world.spawnEntity(bot);
                player.sendMessage(Text.literal("§bAxoGPT §7» §fGeldim! Orta seviyede inatçıyım; hadi maceraya!"), false);
                return 1;
            })))
        );

        ServerMessageEvents.CHAT_MESSAGE.register((message, sender, params) -> {
            String text = message.getContent().getString().toLowerCase(java.util.Locale.ROOT);
            if (text.contains("ev yap") || text.contains("ev inşa et")) {
                buildStarterHut(sender);
                sender.sendMessage(Text.literal("§bAxoGPT §7» §fEv işini hallettim! Çatıyı da yaptım, yağmurda kalmayız."), false);
            } else if (text.contains("merhaba") || text.contains("selam")) {
                sender.sendMessage(Text.literal("§bAxoGPT §7» §fSelam! Bugün ne yapıyoruz? Yalnız yine odun toplatacaksan biraz söylenebilirim."), false);
            } else if (text.contains("takip et") || text.contains("yanıma gel")) {
                sender.sendMessage(Text.literal("§bAxoGPT §7» §fZaten peşindeyim! Kaybolursan sahibimi bulmak için geri döneceğim."), false);
            } else if (text.contains("odun")) {
                sender.sendMessage(Text.literal("§bAxoGPT §7» §fYine mi odun? Tamam tamam, ama bu sefer ağacı sen de kes!"), false);
            }
        });
        LOGGER.info("AxoGPT initialized for Minecraft 1.21.1");
    }

    private static void buildStarterHut(ServerPlayerEntity player) {
        ServerWorld world = player.getServerWorld();
        BlockPos origin = player.getBlockPos().offset(player.getHorizontalFacing(), 5);
        int width = 5;
        int depth = 5;
        for (int x = 0; x < width; x++) {
            for (int z = 0; z < depth; z++) {
                world.setBlockState(origin.add(x, 0, z), Blocks.OAK_PLANKS.getDefaultState());
                for (int y = 1; y <= 3; y++) {
                    boolean edge = x == 0 || x == width - 1 || z == 0 || z == depth - 1;
                    if (edge) {
                        world.setBlockState(origin.add(x, y, z), y == 2 && (x == 2 || z == 2)
                            ? Blocks.GLASS.getDefaultState() : Blocks.OAK_PLANKS.getDefaultState());
                    }
                }
                world.setBlockState(origin.add(x, 4, z), Blocks.OAK_PLANKS.getDefaultState());
            }
        }
        // Simple doorway opening on the wall facing the player.
        world.setBlockState(origin.add(2, 1, 0), Blocks.AIR.getDefaultState());
        world.setBlockState(origin.add(2, 2, 0), Blocks.AIR.getDefaultState());
    }
}
