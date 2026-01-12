package com.wordcraft.network;

import com.wordcraft.WordCraftMod;
import com.wordcraft.util.WordcraftText;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record SaveWordPayload(BlockPos pos, String word, String blockId, int direction2d) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<SaveWordPayload> TYPE =
            new CustomPacketPayload.Type<>(WordCraftMod.id("save_word"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SaveWordPayload> CODEC =
            StreamCodec.of(SaveWordPayload::write, SaveWordPayload::read);

    private static SaveWordPayload read(RegistryFriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        String word = buf.readUtf(WordcraftText.NETWORK_TEXT_LIMIT);
        String blockId = buf.readUtf(WordcraftText.NETWORK_TEXT_LIMIT);
        int direction2d = buf.readVarInt();
        return new SaveWordPayload(pos, word, blockId, direction2d);
    }

    private static void write(RegistryFriendlyByteBuf buf, SaveWordPayload payload) {
        buf.writeBlockPos(payload.pos);
        buf.writeUtf(payload.word, WordcraftText.NETWORK_TEXT_LIMIT);
        buf.writeUtf(payload.blockId, WordcraftText.NETWORK_TEXT_LIMIT);
        buf.writeVarInt(payload.direction2d);
    }

    @Override
    public Type<SaveWordPayload> type() {
        return TYPE;
    }
}
