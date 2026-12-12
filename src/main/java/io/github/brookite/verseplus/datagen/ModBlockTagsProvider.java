package io.github.brookite.verseplus.datagen;

import io.github.brookite.verseplus.registries.RegisterBlocks;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricTagsProvider;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;

import java.util.concurrent.CompletableFuture;

public final class ModBlockTagsProvider extends FabricTagsProvider<Block> {
    public ModBlockTagsProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, Registries.BLOCK, registries);
    }

    @Override
    protected void addTags(HolderLookup.Provider registries) {
        var shulker = RegisterBlocks.NETHERITE_SHULKER_BOX.builtInRegistryHolder().key();
        builder(BlockTags.MINEABLE_WITH_PICKAXE)
                .add(RegisterBlocks.SUSPICIOUS_PACKED_ICE.builtInRegistryHolder().key())
                .add(shulker);
        builder(BlockTags.SHULKER_BOXES).add(shulker);
    }
}
