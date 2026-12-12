package io.github.brookite.verseplus;

import io.github.brookite.verseplus.datagen.GrassTrapPitStructureProvider;
import io.github.brookite.verseplus.datagen.ModBlockLootTables;
import io.github.brookite.verseplus.datagen.ModBlockTagsProvider;
import io.github.brookite.verseplus.datagen.ModModelProvider;
import io.github.brookite.verseplus.datagen.ModRecipeProvider;
import io.github.brookite.verseplus.datagen.SnowdriftProvider;
import io.github.brookite.verseplus.datagen.SuspiciousPackedIceProvider;
import io.github.brookite.verseplus.datagen.ZombieHorseStableProvider;
import net.fabricmc.fabric.api.datagen.v1.DataGeneratorEntrypoint;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.minecraft.core.RegistrySetBuilder;
import net.minecraft.core.registries.Registries;

public class VersePlusDataGenerator implements DataGeneratorEntrypoint {
	@Override
	public void onInitializeDataGenerator(FabricDataGenerator fabricDataGenerator) {
		FabricDataGenerator.Pack pack = fabricDataGenerator.createPack();
		pack.addProvider((FabricDataGenerator.Pack.RegistryDependentFactory<GrassTrapPitStructureProvider>)
				GrassTrapPitStructureProvider::new);
		pack.addProvider((FabricDataGenerator.Pack.RegistryDependentFactory<ZombieHorseStableProvider>)
				ZombieHorseStableProvider::new);
		pack.addProvider(SnowdriftProvider::new);
		pack.addProvider(SuspiciousPackedIceProvider::new);
		pack.addProvider(ModModelProvider::new);
		pack.addProvider(ModBlockLootTables::new);
		pack.addProvider(ModBlockTagsProvider::new);
		pack.addProvider(ModRecipeProvider::new);
	}

	@Override
	public void buildRegistry(RegistrySetBuilder builder) {
		builder.add(Registries.FEATURE, context -> {
			SnowdriftProvider.bootstrapFeatures(context);
			SuspiciousPackedIceProvider.bootstrapFeatures(context);
		});
		builder.add(Registries.PLACED_FEATURE, context -> {
			SnowdriftProvider.bootstrapPlacements(context);
			SuspiciousPackedIceProvider.bootstrapPlacements(context);
		});
	}
}
