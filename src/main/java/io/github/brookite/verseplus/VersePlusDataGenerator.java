package io.github.brookite.verseplus;

import io.github.brookite.verseplus.datagen.GrassTrapPitStructureProvider;
import io.github.brookite.verseplus.datagen.ModModelProvider;
import io.github.brookite.verseplus.datagen.SnowdriftProvider;
import io.github.brookite.verseplus.datagen.ZombieHorseStableProvider;
import net.fabricmc.fabric.api.datagen.v1.DataGeneratorEntrypoint;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.minecraft.core.RegistrySetBuilder;

public class VersePlusDataGenerator implements DataGeneratorEntrypoint {
	@Override
	public void onInitializeDataGenerator(FabricDataGenerator fabricDataGenerator) {
		FabricDataGenerator.Pack pack = fabricDataGenerator.createPack();
		pack.addProvider((FabricDataGenerator.Pack.RegistryDependentFactory<GrassTrapPitStructureProvider>)
				GrassTrapPitStructureProvider::new);
		pack.addProvider((FabricDataGenerator.Pack.RegistryDependentFactory<ZombieHorseStableProvider>)
				ZombieHorseStableProvider::new);
		pack.addProvider(SnowdriftProvider::new);
		pack.addProvider(ModModelProvider::new);
	}

	@Override
	public void buildRegistry(RegistrySetBuilder builder) {
		SnowdriftProvider.buildRegistry(builder);
	}
}
