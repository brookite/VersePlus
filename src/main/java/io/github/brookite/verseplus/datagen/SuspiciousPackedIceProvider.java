package io.github.brookite.verseplus.datagen;

import io.github.brookite.verseplus.worldgen.SuspiciousPackedIceFeature;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricDynamicRegistryProvider;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.placement.RarityFilter;

import java.util.List;
import java.util.concurrent.CompletableFuture;

public final class SuspiciousPackedIceProvider extends FabricDynamicRegistryProvider {
    private static final ResourceKey<Feature> FEATURE = ResourceKey.create(Registries.FEATURE,
            SuspiciousPackedIceFeature.PLACED.identifier());

    public SuspiciousPackedIceProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries);
    }

    public static void bootstrapFeatures(BootstrapContext<Feature> context) {
        context.register(FEATURE, new SuspiciousPackedIceFeature());
    }

    public static void bootstrapPlacements(BootstrapContext<PlacedFeature> context) {
        context.register(SuspiciousPackedIceFeature.PLACED, new PlacedFeature(
                context.lookup(Registries.FEATURE).getOrThrow(FEATURE),
                List.of(RarityFilter.onAverageOnceEvery(3))));
    }

    @Override
    protected void configure(HolderLookup.Provider registries, Entries entries) {
        entries.add(registries.lookupOrThrow(Registries.FEATURE), FEATURE);
        entries.add(registries.lookupOrThrow(Registries.PLACED_FEATURE), SuspiciousPackedIceFeature.PLACED);
    }

    @Override
    public String getName() {
        return "Suspicious packed ice";
    }
}
