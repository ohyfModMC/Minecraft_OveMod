package com.ove;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Ove implements ModInitializer {
    public static final String MOD_ID = "ove";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        LOGGER.info("Initializing Ove mod...");

        try {
            EndRodHandler.register();
            LOGGER.info("EndRodHandler registered");

            EnchantmentRegistry.register();
            LOGGER.info("EnchantmentRegistry registered");

            InstantKillHandler.register();
            LOGGER.info("InstantKillHandler registered");

            // 注册命令
            CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
                com.ove.command.BucketSoundCommand.register(dispatcher);
                LOGGER.info("Commands registered");
            });

            LOGGER.info("Ove mod initialized successfully!");
        } catch (Exception e) {
            LOGGER.error("Failed to initialize Ove mod", e);
            throw e;
        }
    }
}