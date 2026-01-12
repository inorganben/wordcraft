package com.wordcraft.util;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

public final class WordcraftText {
    public static final int CHAR_WIDTH = 5;
    public static final int CHAR_HEIGHT = 7;
    public static final int CHAR_SPACING = 1;
    public static final int MAX_WORD_LENGTH = 24;
    public static final int NETWORK_TEXT_LIMIT = 64;
    public static final BlockState DEFAULT_BLOCK = Blocks.WHITE_CONCRETE.defaultBlockState();
    public static final List<BlockState> PREVIEW_BLOCKS = List.of(
            Blocks.WHITE_CONCRETE.defaultBlockState(),
            Blocks.BLACK_CONCRETE.defaultBlockState(),
            Blocks.RED_CONCRETE.defaultBlockState(),
            Blocks.BLUE_CONCRETE.defaultBlockState(),
            Blocks.YELLOW_CONCRETE.defaultBlockState(),
            Blocks.GREEN_CONCRETE.defaultBlockState(),
            Blocks.ORANGE_CONCRETE.defaultBlockState(),
            Blocks.PURPLE_CONCRETE.defaultBlockState(),
            Blocks.CYAN_CONCRETE.defaultBlockState(),
            Blocks.MAGENTA_CONCRETE.defaultBlockState(),
            Blocks.LIME_CONCRETE.defaultBlockState(),
            Blocks.PINK_CONCRETE.defaultBlockState(),
            Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState(),
            Blocks.GRAY_CONCRETE.defaultBlockState(),
            Blocks.BROWN_CONCRETE.defaultBlockState(),
            Blocks.LIGHT_BLUE_CONCRETE.defaultBlockState(),
            Blocks.QUARTZ_BLOCK.defaultBlockState(),
            Blocks.EMERALD_BLOCK.defaultBlockState(),
            Blocks.GOLD_BLOCK.defaultBlockState(),
            Blocks.DIAMOND_BLOCK.defaultBlockState()
    );

    private WordcraftText() {}

    public static String blockId(BlockState state) {
        Identifier id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        return id == null ? "minecraft:white_concrete" : id.toString();
    }

    public static BlockState blockStateFromId(String id) {
        if (id == null || id.isEmpty()) {
            return DEFAULT_BLOCK;
        }
        try {
            Identifier identifier = Identifier.parse(id);
            if (BuiltInRegistries.BLOCK.containsKey(identifier)) {
                return BuiltInRegistries.BLOCK.getOptional(identifier)
                        .orElse(Blocks.WHITE_CONCRETE)
                        .defaultBlockState();
            }
        } catch (IllegalArgumentException ignored) {
            // Fallback to default block.
        }
        return DEFAULT_BLOCK;
    }

    public static String cleanWord(String text) {
        if (text == null) {
            return "";
        }
        String trimmed = text.trim();
        if (trimmed.isEmpty()) {
            return "";
        }
        StringBuilder filtered = new StringBuilder();
        for (char c : trimmed.toCharArray()) {
            if (Character.isLetterOrDigit(c) || c == ' ') {
                filtered.append(c);
            }
        }
        String result = filtered.toString();
        return result.length() > MAX_WORD_LENGTH ? result.substring(0, MAX_WORD_LENGTH) : result;
    }
}
