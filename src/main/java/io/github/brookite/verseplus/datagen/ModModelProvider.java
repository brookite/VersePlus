package io.github.brookite.verseplus.datagen;

import io.github.brookite.verseplus.registries.RegisterBlocks;
import io.github.brookite.verseplus.registries.RegisterItems;
import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TexturedModel;

public class ModModelProvider extends FabricModelProvider {
    public ModModelProvider(FabricPackOutput output) {
        super(output);
    }

    @Override
    public void generateBlockStateModels(BlockModelGenerators blockModels) {
        blockModels.createTrivialBlock(RegisterBlocks.SUSPICIOUS_PACKED_ICE, TexturedModel.CUBE);
    }

    @Override
    public void generateItemModels(ItemModelGenerators itemModels) {
        itemModels.generateFlatItem(RegisterItems.SHULKER_BULLET, ModelTemplates.FLAT_ITEM);
    }
}
