package com.wordcraft;

import com.wordcraft.block.WordGeneratorBlock;
import com.wordcraft.block.entity.WordGeneratorBlockEntity;
import com.wordcraft.config.CharsetManager;
import com.wordcraft.network.WordcraftNetworking;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.network.chat.Component;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class WordCraftMod implements ModInitializer {
    public static final String MOD_ID = "wordcraft";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static final Identifier WORD_GENERATOR_ID = id("word_generator");
    public static final Identifier WORDCRAFT_TAB_ID = id("wordcraft");
    public static final Identifier WORD_GENERATOR_BE_ID = id("word_generator");
    public static final Block WORD_GENERATOR = new WordGeneratorBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL)
            .strength(3.0f, 6.0f)
            .sound(SoundType.METAL)
            .setId(ResourceKey.create(Registries.BLOCK, WORD_GENERATOR_ID)));
    public static final BlockEntityType<WordGeneratorBlockEntity> WORD_GENERATOR_BLOCK_ENTITY =
            FabricBlockEntityTypeBuilder.create(WordGeneratorBlockEntity::new, WORD_GENERATOR).build();
    public static final CreativeModeTab WORDCRAFT_TAB = FabricItemGroup.builder()
            .icon(() -> new ItemStack(WORD_GENERATOR))
            .title(Component.translatable("itemGroup.wordcraft.wordcraft"))
            .displayItems((params, output) -> output.accept(WORD_GENERATOR))
            .build();

    @Override
    public void onInitialize() {
        CharsetManager.init();
        WordcraftNetworking.registerTypes();
        Registry.register(BuiltInRegistries.BLOCK, WORD_GENERATOR_ID, WORD_GENERATOR);
        Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, WORD_GENERATOR_BE_ID, WORD_GENERATOR_BLOCK_ENTITY);
        Registry.register(BuiltInRegistries.ITEM, WORD_GENERATOR_ID, new BlockItem(WORD_GENERATOR, new Item.Properties()
                .rarity(Rarity.UNCOMMON)
                .setId(ResourceKey.create(Registries.ITEM, WORD_GENERATOR_ID))));
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, WORDCRAFT_TAB_ID, WORDCRAFT_TAB);
        WordcraftNetworking.registerServer();
        LOGGER.info("WordCraft loaded. Word generator and default charset ready.");
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }
}
