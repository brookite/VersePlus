package io.github.brookite.verseplus.datagen;

import io.github.brookite.verseplus.worldgen.SnowdriftFeature;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricDynamicRegistryProvider;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistrySetBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.placement.BiomeFilter;
import net.minecraft.world.level.levelgen.placement.HeightmapPlacement;
import net.minecraft.world.level.levelgen.placement.InSquarePlacement;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.placement.RarityFilter;

import java.util.List;
import java.util.concurrent.CompletableFuture;

public final class SnowdriftProvider extends FabricDynamicRegistryProvider {
    private static final ResourceKey<Feature> MOUND = ResourceKey.create(Registries.FEATURE, SnowdriftFeature.MOUND.identifier());
    private static final ResourceKey<Feature> PIT = ResourceKey.create(Registries.FEATURE, SnowdriftFeature.PIT.identifier());

    public SnowdriftProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries);
    }

    public static void buildRegistry(RegistrySetBuilder builder) {
        builder.add(Registries.FEATURE, context -> {
            context.register(MOUND, new SnowdriftFeature(false));
            context.register(PIT, new SnowdriftFeature(true));
        });
        builder.add(Registries.PLACED_FEATURE, context -> {
            registerPlacement(context, SnowdriftFeature.MOUND, MOUND, 32);
            registerPlacement(context, SnowdriftFeature.PIT, PIT, 48);
        });
    }

    private static void registerPlacement(BootstrapContext<PlacedFeature> context, ResourceKey<PlacedFeature> placed,
                                          ResourceKey<Feature> feature, int rarity) {
        context.register(placed, new PlacedFeature(context.lookup(Registries.FEATURE).getOrThrow(feature), List.of(
                RarityFilter.onAverageOnceEvery(rarity),
                InSquarePlacement.spread(),
                HeightmapPlacement.onHeightmap(SnowdriftFeature.SURFACE_HEIGHTMAP),
                BiomeFilter.biome()
        )));
    }

    @Override
    protected void configure(HolderLookup.Provider registries, Entries entries) {
        entries.add(registries.lookupOrThrow(Registries.FEATURE), MOUND);
        entries.add(registries.lookupOrThrow(Registries.FEATURE), PIT);
        entries.add(registries.lookupOrThrow(Registries.PLACED_FEATURE), SnowdriftFeature.MOUND);
        entries.add(registries.lookupOrThrow(Registries.PLACED_FEATURE), SnowdriftFeature.PIT);
    }

    @Override
    public String getName() {
        return "Snowdrifts";
    }
}
