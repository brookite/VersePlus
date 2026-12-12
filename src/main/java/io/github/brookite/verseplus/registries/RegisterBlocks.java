package io.github.brookite.verseplus.registries;

import io.github.brookite.verseplus.VersePlus;
import io.github.brookite.verseplus.blocks.GrassTrapBlock;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.level.block.entity.BlockEntityTypes;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

import java.util.function.Function;

public final class RegisterBlocks {
    public static final Identifier NETHERITE_SHULKER_BOX_ID =
            Identifier.fromNamespaceAndPath(VersePlus.MOD_ID, "netherite_shulker_box");

    public static final Block GRASS_TRAP = register(
            "grass_trap",
            GrassTrapBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.GRASS)
                    .strength(0.6F)
                    .sound(BlockSoundSets.GRASS)
                    .noOcclusion(),
            new Item.Properties()
    );
    public static final Block SUSPICIOUS_PACKED_ICE = register(
            "suspicious_packed_ice",
            Block::new,
            BlockBehaviour.Properties.ofFullCopy(Blocks.PACKED_ICE),
            new Item.Properties()
    );
    public static final Block NETHERITE_SHULKER_BOX = register(
            NETHERITE_SHULKER_BOX_ID.getPath(),
            properties -> new ShulkerBoxBlock(null, properties),
            BlockBehaviour.Properties.ofFullCopy(Blocks.SHULKER_BOX).mapColor(MapColor.COLOR_BLACK),
            new Item.Properties().stacksTo(1).component(DataComponents.CONTAINER, ItemContainerContents.EMPTY)
                    .fireResistant()
    );

    private RegisterBlocks() {
    }

    private static Block register(
            String name,
            Function<BlockBehaviour.Properties, Block> blockFactory,
            BlockBehaviour.Properties properties,
            Item.Properties itemProperties
    ) {
        Identifier id = Identifier.fromNamespaceAndPath(VersePlus.MOD_ID, name);
        ResourceKey<Block> blockKey = ResourceKey.create(Registries.BLOCK, id);
        Block block = blockFactory.apply(properties.setId(blockKey));
        Registry.register(BuiltInRegistries.BLOCK, blockKey, block);

        ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, id);
        BlockItem item = new BlockItem(
                block,
                itemProperties.setId(itemKey).useBlockDescriptionPrefix()
        );
        Registry.register(BuiltInRegistries.ITEM, itemKey, item);
        return block;
    }

    public static void initialize() {
        BlockEntityTypes.SHULKER_BOX.addValidBlock(NETHERITE_SHULKER_BOX);
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS).register(entries ->
                entries.insertAfter(Blocks.SHULKER_BOX, NETHERITE_SHULKER_BOX));
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.NATURAL_BLOCKS).register(entries -> {
            entries.insertAfter(Blocks.GRASS_BLOCK, GRASS_TRAP);
            entries.insertAfter(Blocks.PACKED_ICE, SUSPICIOUS_PACKED_ICE);
        });
    }
}
