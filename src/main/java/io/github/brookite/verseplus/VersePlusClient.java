package io.github.brookite.verseplus;

import io.github.brookite.verseplus.enums.SpiderVariant;
import io.github.brookite.verseplus.features.obsidianboat.client.ObsidianBoatRenderer;
import io.github.brookite.verseplus.features.waypoints.client.WaypointClientSession;
import io.github.brookite.verseplus.registries.CustomEntityModelLayers;
import io.github.brookite.verseplus.registries.RegisterBlocks;
import io.github.brookite.verseplus.registries.RegisterEntities;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.BlockColorRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.color.block.BlockTintSources;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.model.geom.builders.MeshTransformer;
import net.minecraft.client.model.monster.spider.SpiderModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.Registry;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;

import java.util.List;

public class VersePlusClient  implements ClientModInitializer {
    private void registerSpiders() {
        ModelLayerRegistry.registerModelLayer(
                CustomEntityModelLayers.SPIDER_TINY_LAYER,
                () -> SpiderModel.createSpiderBodyLayer().apply(
                        MeshTransformer.scaling(SpiderVariant.TINY.getScale()))
        );
        ModelLayerRegistry.registerModelLayer(
                CustomEntityModelLayers.SPIDER_SMALL_LAYER,
                () -> SpiderModel.createSpiderBodyLayer().apply(
                        MeshTransformer.scaling(SpiderVariant.SMALL.getScale()))
        );
        ModelLayerRegistry.registerModelLayer(
                CustomEntityModelLayers.SPIDER_MEDIUM_LAYER,
                () -> SpiderModel.createSpiderBodyLayer().apply(
                        MeshTransformer.scaling(SpiderVariant.MEDIUM.getScale()))
        );
    }

    @Override
    public void onInitializeClient() {
        WaypointClientSession.initialize();
        registerSpiders();
        EntityRendererProvider<AbstractBoat> boatRenderer = ObsidianBoatRenderer::new;
        Registry.register(BuiltInClientRegistries.ENTITY_RENDERER,
                EntityType.getKey(RegisterEntities.OBSIDIAN_BOAT_ENTITY), boatRenderer);
        BlockColorRegistry.register(List.of(BlockTintSources.grass()), RegisterBlocks.GRASS_TRAP);
    }
}
