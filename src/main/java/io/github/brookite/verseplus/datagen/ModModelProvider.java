package io.github.brookite.verseplus.datagen;

import io.github.brookite.verseplus.registries.RegisterBlocks;
import io.github.brookite.verseplus.registries.RegisterItems;
import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.model.ItemModelUtils;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.data.models.model.TexturedModel;
import net.minecraft.client.renderer.blockentity.ShulkerBoxRenderer;
import net.minecraft.client.renderer.special.ShulkerBoxSpecialRenderer;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;

public class ModModelProvider extends FabricModelProvider {
    public ModModelProvider(FabricPackOutput output) {
        super(output);
    }

    @Override
    public void generateBlockStateModels(BlockModelGenerators blockModels) {
        blockModels.createTrivialBlock(RegisterBlocks.SUSPICIOUS_PACKED_ICE, TexturedModel.CUBE);
        var shulker = RegisterBlocks.NETHERITE_SHULKER_BOX;
        blockModels.createParticleOnlyBlock(shulker, Blocks.NETHERITE_BLOCK);
        var item = shulker.asItem();
        var baseModel = ModelTemplates.SHULKER_BOX_INVENTORY.create(item,
                TextureMapping.particle(Blocks.NETHERITE_BLOCK), blockModels.modelOutput);
        blockModels.itemModelOutput.accept(item, ItemModelUtils.specialModel(baseModel,
                ShulkerBoxRenderer.modelTransform(Direction.UP),
                new ShulkerBoxSpecialRenderer.Unbaked(RegisterBlocks.NETHERITE_SHULKER_BOX_ID, 0)));
    }

    @Override
    public void generateItemModels(ItemModelGenerators itemModels) {
        itemModels.generateFlatItem(RegisterItems.SHULKER_BULLET, ModelTemplates.FLAT_ITEM);
    }
}
