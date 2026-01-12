package com.wordcraft.network;

import com.wordcraft.WordCraftMod;
import com.wordcraft.util.WordcraftText;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record PreviewWordPayload(BlockPos pos, String word, String blockId, int direction2d) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<PreviewWordPayload> TYPE =
            new CustomPacketPayload.Type<>(WordCraftMod.id("preview_word"));
    public static final StreamCodec<RegistryFriendlyByteBuf, PreviewWordPayload> CODEC =
            StreamCodec.of(PreviewWordPayload::write, PreviewWordPayload::read);

    private static PreviewWordPayload read(RegistryFriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        String word = buf.readUtf(WordcraftText.NETWORK_TEXT_LIMIT);
        String blockId = buf.readUtf(WordcraftText.NETWORK_TEXT_LIMIT);
        int direction2d = buf.readVarInt();
        return new PreviewWordPayload(pos, word, blockId, direction2d);
    }

    private static void write(RegistryFriendlyByteBuf buf, PreviewWordPayload payload) {
        buf.writeBlockPos(payload.pos);
        buf.writeUtf(payload.word, WordcraftText.NETWORK_TEXT_LIMIT);
        buf.writeUtf(payload.blockId, WordcraftText.NETWORK_TEXT_LIMIT);
        buf.writeVarInt(payload.direction2d);
    }

    @Override
    public Type<PreviewWordPayload> type() {
        return TYPE;
    }
}
