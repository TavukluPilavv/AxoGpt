package dev.axogpt;

import dev.axogpt.command.AxoGptCommands;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class AxoGpt implements ModInitializer {
    public static final String MOD_ID = "axogpt";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> AxoGptCommands.register(dispatcher));
        LOGGER.info("AxoGPT loaded for Minecraft 1.21.1");
    }
}
