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
import net.minecraft.item.ItemStack;
import net.minecraft.item.BlockItem;
import net.minecraft.util.math.Direction;
import net.minecraft.recipe.CraftingRecipe;
import net.minecraft.recipe.RecipeEntry;
import net.minecraft.recipe.RecipeType;
import net.minecraft.recipe.ShapedRecipe;
import net.minecraft.recipe.Ingredient;
import net.minecraft.recipe.input.CraftingRecipeInput;
import net.minecraft.util.collection.DefaultedList;
import net.minecraft.registry.Registries;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.WorldSavePath;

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
    private static int survivalTick;
    private static boolean followEnabled = true;
    private static boolean miningMode = false;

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
            if (++survivalTick >= 5) {
                survivalTick = 0;
                tryEat(bot, server);
            }
            if (miningMode) {
                if (bot.squaredDistanceTo(owner) > 144.0) {
                    miningMode = false;
                    server.getCommandManager().executeWithPrefix(bot.getCommandSource().withLevel(4), "player " + BOT_NAME + " stop");
                    reply(owner, "Senden uzaklaştım; güvenlik için kazmayı durdurdum.");
                    return;
                }
                BlockPos target = findNearbyOre(bot);
                ServerCommandSource miningSource = bot.getCommandSource().withLevel(4);
                if (target != null) {
                    server.getCommandManager().executeWithPrefix(miningSource,
                        "player " + BOT_NAME + " look at " + (target.getX() + 0.5) + " " + (target.getY() + 0.5) + " " + (target.getZ() + 0.5));
                    server.getCommandManager().executeWithPrefix(miningSource, "player " + BOT_NAME + " attack continuous");
                } else {
                    server.getCommandManager().executeWithPrefix(miningSource, "player " + BOT_NAME + " stop");
                }
                return;
            }
            if (!followEnabled) return;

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
                miningMode = false;
                followEnabled = false;
                String houseResult = buildStarterHouse(bot);
                reply(sender, houseResult);
            } else if (input.contains("madencilik") || input.contains("maden kaz") || input.contains("kazı yap")) {
                miningMode = true;
                followEnabled = false;
                server.getCommandManager().executeWithPrefix(source, "player " + BOT_NAME + " look at " + sender.getX() + " " + (sender.getY() - 1) + " " + sender.getZ());
                server.getCommandManager().executeWithPrefix(source, "player " + BOT_NAME + " attack continuous");
                reply(sender, "Madencilik moduna geçtim. Carpet saldırı eylemiyle önündeki bloğu kazmayı deneyeceğim; senden 12 blok uzaklaşırsam duracağım.");
            } else if (input.contains("odun topla") || input.contains("kaynak topla")) {
                miningMode = true;
                followEnabled = false;
                server.getCommandManager().executeWithPrefix(source, "player " + BOT_NAME + " look at " + sender.getX() + " " + (sender.getY() + 1) + " " + sender.getZ());
                server.getCommandManager().executeWithPrefix(source, "player " + BOT_NAME + " attack continuous");
                reply(sender, "Kaynak toplama modundayım; erişebildiğim hedefleri kırmayı deneyeceğim.");
            } else if (input.contains("dur") || input.contains("bekle")) {
                miningMode = false;
                followEnabled = false;
                server.getCommandManager().executeWithPrefix(source, "player " + BOT_NAME + " stop");
                reply(sender, "Peki, bütün hareketleri durdurdum.");
            } else if (input.contains("takip et") || input.contains("yanıma gel")) {
                miningMode = false;
                followEnabled = true;
                server.getCommandManager().executeWithPrefix(source, "player " + BOT_NAME + " stop");
                reply(sender, "Peşindeyim! Çok hızlı gitme, bacaklarım yoruluyor.");
            } else if (input.contains("odun")) {
                reply(sender, "Yine mi odun? Peki, ama bu sefer mola hakkımı kullanacağım!");
            } else if ((input.contains("crafting table") || input.contains("crafting_table")
                    || input.contains("çalışma masası") || input.contains("çalışma tezgahı"))
                    && (input.contains("koy") || input.contains("yerleştir"))) {
                BlockPos target = findPlacementPosition(bot);
                if (target != null && placeBlockFromInventory(bot, "crafting_table", target)) {
                    lookAtAndUseBlock(server, bot, target);
                    reply(sender, "Crafting table'ı envanterimden alıp yere koydum.");
                } else {
                    reply(sender, "Crafting table koyamadım. Envanterimde olmalı ve önümde boş yer bulunmalı.");
                }
            } else if (input.endsWith(" koy") || input.endsWith(" yerleştir") || input.contains("blok koy")) {
                String requested = input.replace("blok", "").replace("yerleştir", "").replace("koy", "").trim();
                BlockPos target = findPlacementPosition(bot);
                if (target != null && placeBlockFromInventory(bot, requested, target)) {
                    reply(sender, "İstediğin bloğu envanterimden kullanarak yerleştirdim.");
                } else {
                    reply(sender, "Bloğu koyamadım. İstenen blok envanterimde olmalı ve önümde uygun boşluk bulunmalı.");
                }
            } else if (input.contains("craft") || input.contains("üret")) {
                reply(sender, craftFromVanillaRecipes(bot, input));
            } else if (input.contains("envanter") || input.contains("çantam") || input.contains("ne taşı")) {
                reply(sender, inventorySummary(bot));
            } else if (input.contains("nasılsın") || input.contains("durum") || input.contains("kaç can")) {
                reply(sender, "Durum raporu: " + bot.getHealth() + " can, açlık " + bot.getHungerManager().getFoodLevel()
                    + "/20. " + (miningMode ? "Şu an madencilik görevindeyim." : followEnabled ? "Seni takip ediyorum." : "Bekleme modundayım."));
            } else if (input.contains("ne yap") || input.contains("yardım") || input.contains("komut")) {
                reply(sender, "Beni yönlendirebilirsin: 'beni takip et', 'dur', 'madencilik yap', 'kaynak topla', 'craft meşale', 'envanterim', 'koordinat kaydet', 'koordinata dön' veya 'ev yap'.");
            } else if (input.contains("yemek") || input.contains("aciktim") || input.contains("acık")) {
                tryEat(bot, server);
                reply(sender, "Açlığımı kontrol ettim; hızlı çubukta yiyecek varsa yemeyi deniyorum.");
            } else if (input.contains("savaş") || input.contains("pvp")) {
                reply(sender, "Gelişmiş kalkan ve PvP karar sistemi henüz tamamlanmadı.");
            }
        });
        LOGGER.info("AxoGPT companion initialized.");
    }


    private static BlockPos findNearbyOre(ServerPlayerEntity bot) {
        net.minecraft.block.Block[] ores = {
            net.minecraft.block.Blocks.COAL_ORE, net.minecraft.block.Blocks.DEEPSLATE_COAL_ORE,
            net.minecraft.block.Blocks.IRON_ORE, net.minecraft.block.Blocks.DEEPSLATE_IRON_ORE,
            net.minecraft.block.Blocks.COPPER_ORE, net.minecraft.block.Blocks.DEEPSLATE_COPPER_ORE,
            net.minecraft.block.Blocks.GOLD_ORE, net.minecraft.block.Blocks.DEEPSLATE_GOLD_ORE,
            net.minecraft.block.Blocks.REDSTONE_ORE, net.minecraft.block.Blocks.DEEPSLATE_REDSTONE_ORE,
            net.minecraft.block.Blocks.LAPIS_ORE, net.minecraft.block.Blocks.DEEPSLATE_LAPIS_ORE,
            net.minecraft.block.Blocks.DIAMOND_ORE, net.minecraft.block.Blocks.DEEPSLATE_DIAMOND_ORE,
            net.minecraft.block.Blocks.EMERALD_ORE, net.minecraft.block.Blocks.DEEPSLATE_EMERALD_ORE
        };
        BlockPos origin = bot.getBlockPos();
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;
        for (int x = -8; x <= 8; x++) {
            for (int y = -4; y <= 4; y++) {
                for (int z = -8; z <= 8; z++) {
                    BlockPos candidate = origin.add(x, y, z);
                    double distance = bot.squaredDistanceTo(candidate.getX() + 0.5, candidate.getY() + 0.5, candidate.getZ() + 0.5);
                    if (distance >= bestDistance) continue;
                    net.minecraft.block.Block block = bot.getWorld().getBlockState(candidate).getBlock();
                    for (net.minecraft.block.Block ore : ores) {
                        if (block == ore) {
                            best = candidate.toImmutable();
                            bestDistance = distance;
                            break;
                        }
                    }
                }
            }
        }
        return best;
    }

    private static void tryEat(ServerPlayerEntity bot, MinecraftServer server) {
        if (bot.getHungerManager().getFoodLevel() > 14) return;
        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = bot.getInventory().getStack(slot);
            if (!stack.isEmpty() && stack.get(DataComponentTypes.FOOD) != null) {
                bot.getInventory().selectedSlot = slot;
                server.getCommandManager().executeWithPrefix(bot.getCommandSource().withLevel(4),
                    "player " + BOT_NAME + " use once");
                return;
            }
        }
    }

    private static BlockPos findPlacementPosition(ServerPlayerEntity bot) {
        Direction[] directions = {bot.getHorizontalFacing(), bot.getHorizontalFacing().getOpposite(),
            bot.getHorizontalFacing().rotateYClockwise(), bot.getHorizontalFacing().rotateYCounterclockwise()};
        for (Direction direction : directions) {
            BlockPos candidate = bot.getBlockPos().offset(direction);
            if (bot.getWorld().getBlockState(candidate).isReplaceable()
                    && !bot.getWorld().getBlockState(candidate.down()).isAir()) {
                return candidate.toImmutable();
            }
        }
        return null;
    }

    private static BlockPos findNearbyCraftingTable(ServerPlayerEntity bot) {
        BlockPos origin = bot.getBlockPos();
        for (int x = -4; x <= 4; x++) {
            for (int y = -2; y <= 2; y++) {
                for (int z = -4; z <= 4; z++) {
                    BlockPos pos = origin.add(x, y, z);
                    if (bot.getWorld().getBlockState(pos).isOf(net.minecraft.block.Blocks.CRAFTING_TABLE)) {
                        return pos.toImmutable();
                    }
                }
            }
        }
        return null;
    }

    private static boolean placeBlockFromInventory(ServerPlayerEntity bot, String requested, BlockPos target) {
        if (target == null || !bot.getWorld().getBlockState(target).isReplaceable()) return false;
        String wanted = requested == null ? "" : requested.toLowerCase(java.util.Locale.ROOT).trim()
            .replace('ı', 'i').replace('ş', 's').replace('ç', 'c').replace('ğ', 'g')
            .replace('ö', 'o').replace('ü', 'u').replace(' ', '_');
        if (wanted.equals("tas")) wanted = "cobblestone";
        if (wanted.equals("tahta") || wanted.equals("tahta_blok")) wanted = "oak_planks";
        if (wanted.equals("cam")) wanted = "glass";
        if (wanted.equals("calisma_masasi") || wanted.equals("calisma_tezgahi")) wanted = "crafting_table";

        int chosenSlot = -1;
        BlockItem chosenItem = null;
        int selected = bot.getInventory().selectedSlot;
        if (wanted.isBlank() && selected >= 0 && selected < 9
                && bot.getInventory().getStack(selected).getItem() instanceof BlockItem selectedBlock) {
            chosenSlot = selected;
            chosenItem = selectedBlock;
        } else {
            for (int slot = 0; slot < bot.getInventory().size(); slot++) {
                ItemStack stack = bot.getInventory().getStack(slot);
                if (stack.isEmpty() || !(stack.getItem() instanceof BlockItem blockItem)) continue;
                String id = Registries.ITEM.getId(stack.getItem()).getPath();
                if (wanted.isBlank() || id.contains(wanted)) {
                    chosenSlot = slot;
                    chosenItem = blockItem;
                    break;
                }
            }
        }
        if (chosenSlot < 0 || chosenItem == null) return false;
        ItemStack stack = bot.getInventory().getStack(chosenSlot);
        boolean placed = bot.getWorld().setBlockState(target, chosenItem.getBlock().getDefaultState());
        if (!placed) return false;
        stack.decrement(1);
        if (stack.isEmpty()) bot.getInventory().setStack(chosenSlot, ItemStack.EMPTY);
        return true;
    }

    private static void lookAtAndUseBlock(MinecraftServer server, ServerPlayerEntity bot, BlockPos target) {
        ServerCommandSource source = bot.getCommandSource().withLevel(4);
        server.getCommandManager().executeWithPrefix(source, "player " + BOT_NAME + " look at "
            + (target.getX() + 0.5) + " " + (target.getY() + 0.5) + " " + (target.getZ() + 0.5));
        server.getCommandManager().executeWithPrefix(source, "player " + BOT_NAME + " use once");
    }

    private static String craftFromVanillaRecipes(ServerPlayerEntity bot, String request) {
        String wanted = request.replace("craft", "").replace("üret", "").trim()
            .toLowerCase(java.util.Locale.ROOT);
        MinecraftServer server = bot.getServer();
        if (server == null) return "Tarif defterine şu an erişemiyorum.";
        BlockPos table = findNearbyCraftingTable(bot);
        if (table == null) {
            BlockPos placement = findPlacementPosition(bot);
            if (placement == null || !placeBlockFromInventory(bot, "crafting_table", placement)) {
                return "Crafting table bulamadım. Önce envanterime bir crafting table koymalısın.";
            }
            table = placement;
        }
        lookAtAndUseBlock(server, bot, table);

        for (RecipeEntry<CraftingRecipe> entry : server.getRecipeManager().listAllOfType(RecipeType.CRAFTING)) {
            CraftingRecipe recipe = entry.value();
            int width = recipe instanceof ShapedRecipe shaped ? shaped.getWidth() : 3;
            int height = recipe instanceof ShapedRecipe shaped ? shaped.getHeight() : 3;
            if (width > 3 || height > 3) continue;

            java.util.List<ItemStack> grid = new java.util.ArrayList<>(
                java.util.Collections.nCopies(width * height, ItemStack.EMPTY));
            Map<Integer, Integer> used = new java.util.HashMap<>();
            DefaultedList<Ingredient> ingredients = recipe.getIngredients();
            boolean enough = true;

            for (int i = 0; i < ingredients.size(); i++) {
                Ingredient ingredient = ingredients.get(i);
                if (ingredient.isEmpty()) continue;
                int foundSlot = -1;
                for (int slot = 0; slot < bot.getInventory().size(); slot++) {
                    ItemStack stack = bot.getInventory().getStack(slot);
                    if (!stack.isEmpty() && stack.getCount() > used.getOrDefault(slot, 0)
                            && ingredient.test(stack)) {
                        foundSlot = slot;
                        break;
                    }
                }
                if (foundSlot < 0) { enough = false; break; }
                ItemStack source = bot.getInventory().getStack(foundSlot);
                grid.set(i, new ItemStack(source.getItem(), 1));
                used.put(foundSlot, used.getOrDefault(foundSlot, 0) + 1);
            }
            if (!enough) continue;

            CraftingRecipeInput input = CraftingRecipeInput.create(width, height, grid);
            if (!recipe.matches(input, bot.getWorld())) continue;
            ItemStack preview = recipe.getResult(bot.getWorld().getRegistryManager());
            if (preview.isEmpty()) continue;
            String itemId = Registries.ITEM.getId(preview.getItem()).getPath();
            String itemName = preview.getName().getString().toLowerCase(java.util.Locale.ROOT);
            if (!wanted.isBlank() && !itemId.contains(wanted.replace(' ', '_'))
                    && !itemName.contains(wanted)) continue;

            ItemStack output = recipe.craft(input, bot.getWorld().getRegistryManager());
            if (output.isEmpty()) continue;
            DefaultedList<ItemStack> remainder = recipe.getRemainder(input);
            used.forEach((slot, amount) -> bot.getInventory().getStack(slot).decrement(amount));
            for (ItemStack stack : remainder) {
                if (!stack.isEmpty()) {
                    ItemStack copy = stack.copy();
                    if (!bot.getInventory().insertStack(copy)) bot.dropItem(copy, false);
                }
            }
            String name = output.getName().getString();
            int count = output.getCount();
            if (!bot.getInventory().insertStack(output)) bot.dropItem(output, false);
            return "Gerçek oyun tarifini kullandım: " + count + " adet " + name + " ürettim.";
        }
        return wanted.isBlank()
            ? "Envanterimde tamamlayabildiğim bir crafting tarifi yok."
            : wanted + " için tarif bulamadım veya malzemem yetmiyor.";
    }

    private static String inventorySummary(ServerPlayerEntity bot) {
        Map<String, Integer> counts = new java.util.LinkedHashMap<>();
        for (int i = 0; i < bot.getInventory().size(); i++) {
            ItemStack stack = bot.getInventory().getStack(i);
            if (!stack.isEmpty()) {
                String name = stack.getName().getString();
                counts.put(name, counts.getOrDefault(name, 0) + stack.getCount());
            }
        }
        if (counts.isEmpty()) return "Envanterim boş. Önce kaynak toplamam gerek.";
        StringBuilder result = new StringBuilder("Envanterim: ");
        int shown = 0;
        for (Map.Entry<String, Integer> item : counts.entrySet()) {
            if (shown == 8) { result.append(" ve diğer eşyalar"); break; }
            if (shown++ > 0) result.append(", ");
            result.append(item.getValue()).append(" ").append(item.getKey());
        }
        return result.toString();
    }

    private static int countItem(ServerPlayerEntity player, String id) {
        net.minecraft.item.Item item = net.minecraft.registry.Registries.ITEM.get(
            net.minecraft.util.Identifier.of(id));
        int count = 0;
        for (int i = 0; i < player.getInventory().size(); i++) {
            ItemStack stack = player.getInventory().getStack(i);
            if (stack.isOf(item)) count += stack.getCount();
        }
        return count;
    }

    private static void removeItem(ServerPlayerEntity player, String id, int amount) {
        net.minecraft.item.Item item = net.minecraft.registry.Registries.ITEM.get(
            net.minecraft.util.Identifier.of(id));
        for (int i = 0; i < player.getInventory().size() && amount > 0; i++) {
            ItemStack stack = player.getInventory().getStack(i);
            if (!stack.isOf(item)) continue;
            int removed = Math.min(amount, stack.getCount());
            stack.decrement(removed);
            amount -= removed;
        }
    }

    private static Path memoryFile(MinecraftServer server) {
        return server.getSavePath(WorldSavePath.ROOT).resolve("axogpt-memory.properties");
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

    private static int countItemPath(ServerPlayerEntity player, String path) {
        int total = 0;
        for (int i = 0; i < player.getInventory().size(); i++) {
            ItemStack stack = player.getInventory().getStack(i);
            if (!stack.isEmpty() && Registries.ITEM.getId(stack.getItem()).getPath().equals(path)) total += stack.getCount();
        }
        return total;
    }

    private static boolean consumeItemPath(ServerPlayerEntity player, String path, int amount) {
        if (countItemPath(player, path) < amount) return false;
        for (int i = 0; i < player.getInventory().size() && amount > 0; i++) {
            ItemStack stack = player.getInventory().getStack(i);
            if (stack.isEmpty() || !Registries.ITEM.getId(stack.getItem()).getPath().equals(path)) continue;
            int used = Math.min(amount, stack.getCount());
            stack.decrement(used);
            amount -= used;
        }
        return amount == 0;
    }

    private static String buildStarterHouse(ServerPlayerEntity bot) {
        final int planksNeeded = 96;
        final int glassNeeded = 2;
        if (countItemPath(bot, "oak_planks") < planksNeeded || countItemPath(bot, "glass") < glassNeeded) {
            return "Ev için en az 96 meşe tahta ve 2 cam gerekiyor. Envanterimde yeterli malzeme yok; hiçbir şeyi harcamadım.";
        }
        BlockPos p = bot.getBlockPos();
        int x = p.getX() + 3, y = p.getY(), z = p.getZ() + 3;
        var world = bot.getWorld();
        var planks = net.minecraft.block.Blocks.OAK_PLANKS.getDefaultState();
        var glass = net.minecraft.block.Blocks.GLASS.getDefaultState();

        for (int dx = 0; dx < 5; dx++) for (int dz = 0; dz < 5; dz++)
            world.setBlockState(new BlockPos(x + dx, y, z + dz), planks);
        for (int dy = 1; dy <= 3; dy++) {
            for (int i = 0; i < 5; i++) {
                if (!(i == 2 && dy <= 2)) world.setBlockState(new BlockPos(x + i, y + dy, z), planks);
                world.setBlockState(new BlockPos(x + i, y + dy, z + 4), planks);
                if (i != 0 && i != 4) {
                    world.setBlockState(new BlockPos(x, y + dy, z + i), planks);
                    world.setBlockState(new BlockPos(x + 4, y + dy, z + i), planks);
                }
            }
        }
        for (int dx = 0; dx < 5; dx++) for (int dz = 0; dz < 5; dz++)
            world.setBlockState(new BlockPos(x + dx, y + 4, z + dz), planks);
        world.setBlockState(new BlockPos(x + 1, y + 2, z), glass);
        world.setBlockState(new BlockPos(x + 3, y + 2, z), glass);

        consumeItemPath(bot, "oak_planks", planksNeeded);
        consumeItemPath(bot, "glass", glassNeeded);
        return "Başlangıç evini envanterimdeki 96 meşe tahta ve 2 camı kullanarak kurdum.";
    }

    private static void reply(ServerPlayerEntity player, String text) {
        player.sendMessage(Text.literal("§bAxoGPT §7» §f" + text), false);
    }
}
