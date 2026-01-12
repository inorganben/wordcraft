package com.wordcraft.block.entity;

import com.wordcraft.WordCraftMod;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class WordGeneratorBlockEntity extends BlockEntity {
    private String storedWord = "";
    private String previewWord = "";
    private String blockId = "minecraft:white_concrete";
    private int direction2d = 2;

    public WordGeneratorBlockEntity(BlockPos pos, BlockState state) {
        super(WordCraftMod.WORD_GENERATOR_BLOCK_ENTITY, pos, state);
    }

    public String getStoredWord() {
        return storedWord;
    }

    public String getPreviewWord() {
        return previewWord;
    }

    public String getBlockId() {
        return blockId;
    }

    public int getDirection2d() {
        return direction2d;
    }

    public void setData(String stored, String preview, String blockId, int direction2d) {
        this.storedWord = stored == null ? "" : stored;
        this.previewWord = preview == null ? "" : preview;
        if (blockId != null && !blockId.isBlank()) {
            this.blockId = blockId;
        }
        this.direction2d = direction2d;
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    public void clearPreview() {
        setData(storedWord, "", blockId, direction2d);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putString("StoredWord", storedWord);
        output.putString("PreviewWord", previewWord);
        output.putString("BlockId", blockId);
        output.putInt("Direction2d", direction2d);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        storedWord = input.getStringOr("StoredWord", "");
        previewWord = input.getStringOr("PreviewWord", "");
        blockId = input.getStringOr("BlockId", "minecraft:white_concrete");
        direction2d = input.getIntOr("Direction2d", 2);
    }

    @Override
    public CompoundTag getUpdateTag(net.minecraft.core.HolderLookup.Provider lookup) {
        return saveCustomOnly(lookup);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
