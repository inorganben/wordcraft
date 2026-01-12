package com.wordcraft;

import net.fabricmc.api.ClientModInitializer;
import com.wordcraft.config.CharsetManager;
import com.wordcraft.client.render.WordcraftPreviewClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class WordCraftClient implements ClientModInitializer {
    private static final Logger LOGGER = LoggerFactory.getLogger(WordCraftMod.MOD_ID + "-client");

    @Override
    public void onInitializeClient() {
        CharsetManager.init();
        WordcraftPreviewClient.register();
        LOGGER.info("WordCraft client initialized.");
    }
}
