package com.wordcraft.world;

import com.wordcraft.config.CharsetManager;
import com.wordcraft.util.WordcraftText;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

public final class WordPlacer {
    private WordPlacer() {}

    public static void place(String word, ServerLevel world, BlockPos origin, Direction direction, BlockState blockState) {
        int stepX = direction.getStepX();
        int stepZ = direction.getStepZ();
        int offsetX = 0;
        for (char c : word.toCharArray()) {
            boolean[][] pattern = CharsetManager.getPattern(c);
            if (pattern != null) {
                placeCharacter(pattern, world, origin, offsetX, stepX, stepZ, blockState);
            }
            offsetX += WordcraftText.CHAR_WIDTH + WordcraftText.CHAR_SPACING;
        }
    }

    private static void placeCharacter(boolean[][] pattern, ServerLevel world, BlockPos origin, int offsetX, int stepX, int stepZ, BlockState blockState) {
        for (int row = 0; row < WordcraftText.CHAR_HEIGHT; row++) {
            for (int col = 0; col < WordcraftText.CHAR_WIDTH; col++) {
                if (!pattern[row][col]) {
                    continue;
                }
                int distance = offsetX + col;
                BlockPos target = origin.offset(stepX * distance, WordcraftText.CHAR_HEIGHT - 1 - row, stepZ * distance);
                world.setBlock(target, blockState, 3);
            }
        }
    }
}
