package com.wordcraft.network;

import com.wordcraft.block.entity.WordGeneratorBlockEntity;
import com.wordcraft.util.WordcraftText;
import com.wordcraft.world.WordPlacer;
import net.minecraft.core.Direction;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;

public final class WordcraftNetworking {
    private WordcraftNetworking() {}

    public static void registerTypes() {
        PayloadTypeRegistry.playC2S().register(GenerateWordPayload.TYPE, GenerateWordPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(PreviewWordPayload.TYPE, PreviewWordPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(SaveWordPayload.TYPE, SaveWordPayload.CODEC);
    }

    public static void registerServer() {
        ServerPlayNetworking.registerGlobalReceiver(GenerateWordPayload.TYPE, (payload, context) -> {
            ServerPlayer player = context.player();
            var server = player.level().getServer();
            if (server != null) {
                server.execute(() -> handleGenerate(player, payload));
            }
        });
        ServerPlayNetworking.registerGlobalReceiver(PreviewWordPayload.TYPE, (payload, context) -> {
            ServerPlayer player = context.player();
            var server = player.level().getServer();
            if (server != null) {
                server.execute(() -> handlePreview(player, payload));
            }
        });
        ServerPlayNetworking.registerGlobalReceiver(SaveWordPayload.TYPE, (payload, context) -> {
            ServerPlayer player = context.player();
            var server = player.level().getServer();
            if (server != null) {
                server.execute(() -> handleSave(player, payload));
            }
        });
    }

    private static void handleGenerate(ServerPlayer player, GenerateWordPayload payload) {
        var world = player.level();
        String sanitized = WordcraftText.cleanWord(payload.word());
        if (sanitized.isEmpty()) {
            return;
        }
        Direction direction = Direction.from2DDataValue(payload.direction2d());
        var blockState = WordcraftText.blockStateFromId(payload.blockId());
        WordPlacer.place(sanitized, world, payload.pos().above(), direction, blockState);
        updateWords(world.getBlockEntity(payload.pos()), sanitized, "", payload.blockId(), payload.direction2d());
    }

    private static void handlePreview(ServerPlayer player, PreviewWordPayload payload) {
        var world = player.level();
        String sanitized = WordcraftText.cleanWord(payload.word());
        updateWords(world.getBlockEntity(payload.pos()), sanitized, sanitized, payload.blockId(), payload.direction2d());
    }

    private static void handleSave(ServerPlayer player, SaveWordPayload payload) {
        var world = player.level();
        String sanitized = WordcraftText.cleanWord(payload.word());
        updateWords(world.getBlockEntity(payload.pos()), sanitized, "", payload.blockId(), payload.direction2d());
    }

    private static void updateWords(net.minecraft.world.level.block.entity.BlockEntity be, String stored, String preview, String blockId, int direction2d) {
        if (be instanceof WordGeneratorBlockEntity generator) {
            generator.setData(stored, preview, blockId, direction2d);
        }
    }
}
