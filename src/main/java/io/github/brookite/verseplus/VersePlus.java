package io.github.brookite.verseplus;

import io.github.brookite.verseplus.features.containerlocks.ContainerLockComponents;
import io.github.brookite.verseplus.features.containerlocks.ContainerLocksFeature;
import io.github.brookite.verseplus.features.loyalpets.LoyalPetsFeature;
import io.github.brookite.verseplus.features.nightintrusion.NightIntrusion;
import io.github.brookite.verseplus.features.reskins.ItemReskin;
import io.github.brookite.verseplus.features.wardenstaff.WardenStaffFeature;
import io.github.brookite.verseplus.features.waypoints.WaypointFeature;
import io.github.brookite.verseplus.registries.RegisterBlocks;
import io.github.brookite.verseplus.registries.RegisterEntities;
import io.github.brookite.verseplus.registries.RegisterFeatures;
import io.github.brookite.verseplus.registries.RegisterItems;
import io.github.brookite.verseplus.registries.RegisterPotions;
import io.github.brookite.verseplus.registries.RegisterReskins;
import io.github.brookite.verseplus.worldgen.SnowdriftFeature;
import io.github.brookite.verseplus.worldgen.SuspiciousPackedIceFeature;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.biome.v1.ModificationPhase;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.EmptyLootItem;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.SetCustomDataFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;

public class VersePlus implements ModInitializer {
	public static final String MOD_ID = "verseplus";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    private static final ResourceKey<LootTable> GHAST_LOOT_TABLE = ResourceKey.create(
            Registries.LOOT_TABLE,
            Identifier.withDefaultNamespace("entities/ghast")
    );

    private void changeForestTrees() {
        BiomeModifications.create(Identifier.fromNamespaceAndPath(MOD_ID, "changed_forest_trees")).add(
                ModificationPhase.REPLACEMENTS, BiomeSelectors.foundInOverworld()
                        .and((context) -> context
                                .getBiomeKey()
                                .identifier()
                                .getPath()
                                .equals("forest")
                        ),
                (selection, context) -> {
                    context.getGenerationSettings().removeFeature(ResourceKey.create(Registries.PLACED_FEATURE,
                            Identifier.withDefaultNamespace("trees_birch_and_oak_leaf_litter")));

                    context.getGenerationSettings().addFeature(GenerationStep.Decoration.VEGETAL_DECORATION,
                            ResourceKey.create(Registries.PLACED_FEATURE,
                            Identifier.fromNamespaceAndPath(MOD_ID,"trees_birch_and_oak")));
                }
        );
    }

    private void changeWindsweptSavannaClimate() {
        BiomeModifications.create(Identifier.fromNamespaceAndPath(MOD_ID, "changed_windswept_savanna_climate")).add(
                ModificationPhase.REPLACEMENTS,
                BiomeSelectors.includeByKey(Biomes.WINDSWEPT_SAVANNA),
                (selection, context) -> {
                    context.getWeather().setTemperature(1.1F);
                    context.getWeather().setDownfall(0.5F);
                }
        );
    }

    private void addWarmOceanSpongePiles() {
        BiomeModifications.create(Identifier.fromNamespaceAndPath(MOD_ID, "added_warm_ocean_sponge_piles")).add(
                ModificationPhase.ADDITIONS,
                BiomeSelectors.includeByKey(Biomes.WARM_OCEAN),
                (selection, context) -> context.getGenerationSettings().addFeature(
                        GenerationStep.Decoration.VEGETAL_DECORATION,
                        ResourceKey.create(Registries.PLACED_FEATURE,
                                Identifier.fromNamespaceAndPath(MOD_ID, "sponge_pile"))
                )
        );
    }

    private void addColdOceanSuspiciousFloorBlocks() {
        BiomeModifications.create(Identifier.fromNamespaceAndPath(MOD_ID, "added_cold_ocean_suspicious_floor_blocks")).add(
                ModificationPhase.ADDITIONS,
                BiomeSelectors.includeByKey(
                        Biomes.COLD_OCEAN,
                        Biomes.OCEAN,
                        Biomes.DEEP_COLD_OCEAN,
                        Biomes.FROZEN_OCEAN,
                        Biomes.DEEP_FROZEN_OCEAN
                ),
                (selection, context) -> context.getGenerationSettings().addFeature(
                        GenerationStep.Decoration.VEGETAL_DECORATION,
                        ResourceKey.create(Registries.PLACED_FEATURE,
                                Identifier.fromNamespaceAndPath(MOD_ID, "suspicious_ocean_floor"))
                )
        );
    }

    private void addGrassTrapPits() {
        BiomeModifications.addFeature(
                BiomeSelectors.includeByKey(Biomes.PLAINS, Biomes.SUNFLOWER_PLAINS),
                GenerationStep.Decoration.SURFACE_STRUCTURES,
                ResourceKey.create(
                        Registries.PLACED_FEATURE,
                        Identifier.fromNamespaceAndPath(MOD_ID, "grass_trap_pit")
                )
        );
    }

    private void addSnowdrifts() {
        var snowyLowlands = BiomeSelectors.includeByKey(Biomes.SNOWY_PLAINS, Biomes.ICE_SPIKES);
        BiomeModifications.addFeature(snowyLowlands, GenerationStep.Decoration.TOP_LAYER_MODIFICATION,
                SnowdriftFeature.MOUND);
        BiomeModifications.addFeature(snowyLowlands, GenerationStep.Decoration.TOP_LAYER_MODIFICATION,
                SnowdriftFeature.PIT);
    }

    private void addSuspiciousPackedIce() {
        BiomeModifications.addFeature(BiomeSelectors.includeByKey(Biomes.ICE_SPIKES),
                GenerationStep.Decoration.SURFACE_STRUCTURES, SuspiciousPackedIceFeature.PLACED);
    }

    private void extendVanillaLootTables(Map<Identifier, LootPool> pools) {
        LootTableEvents.MODIFY.register((resourceManager, lootManager, id, tableBuilder) -> {
            var lootTable = resourceManager.identifier();
            for (var pool : pools.entrySet()) {
                if (lootTable.equals(pool.getKey()) && id.isBuiltin()) {
                    lootManager.pool(pool.getValue());
                }
            }
        });
    }

    private void modifyGhastMusicDiscDrops() {
        LootTableEvents.MODIFY_DROPS.register((entry, context, drops) -> entry.unwrapKey().ifPresent(key -> {
            if (key.equals(GHAST_LOOT_TABLE)) {
                drops.removeIf(stack -> stack.is(Items.MUSIC_DISC_TEARS)
                        && context.getRandom().nextFloat() >= VersePlusChances.GHAST_MUSIC_DISC_CHANCE);
            }
        }));
    }

    private void addNetherFortressBoatLoot() {
        LootTableEvents.MODIFY_DROPS.register((entry, context, drops) -> entry.unwrapKey().ifPresent(key -> {
            if (key.equals(BuiltInLootTables.NETHER_BRIDGE)
                    && context.getRandom().nextFloat() < VersePlusChances.OBSIDIAN_BOAT_NETHER_FORTRESS_CHEST_LOOT) {
                drops.add(new ItemStack(RegisterItems.OBSIDIAN_BOAT_ITEM));
            }
        }));
    }

    private Map<Identifier, LootPool> getNewLoots() {
        var rarePearlStrongholdLoot = LootPool.lootPool()
                .setRolls(ContextIntProviders.exactly(1))
                .add(LootItem.lootTableItem(RegisterItems.RARE_ENDER_PEARL_ITEM))
                .when(LootItemRandomChanceCondition.randomChance(VersePlusChances.RARE_ENDER_PEARL_STRONGHOLD_CHEST_LOOT)).build();

        CompoundTag fireAxeTag = new CompoundTag();
        fireAxeTag.putString(ItemReskin.NBT_KEY, RegisterReskins.FIRE_AXE.toString());
        var villageAxes = LootPool.lootPool()
                .setRolls(ContextIntProviders.exactly(1))
                .add(LootItem.lootTableItem(Items.IRON_AXE).setWeight(3))
                .add(LootItem.lootTableItem(Items.IRON_AXE).apply(SetCustomDataFunction.setCustomData(fireAxeTag)))
                .add(EmptyLootItem.emptyItem().setWeight(16))
                .build();

        return Map.of(
                BuiltInLootTables.STRONGHOLD_CROSSING.identifier(), rarePearlStrongholdLoot,
                BuiltInLootTables.STRONGHOLD_CORRIDOR.identifier(), rarePearlStrongholdLoot,
                BuiltInLootTables.VILLAGE_TOOLSMITH.identifier(), villageAxes
        );
    }


    @Override
	public void onInitialize() {
        LoyalPetsFeature.initialize();
        ContainerLockComponents.initialize();
        RegisterFeatures.initialize();
        RegisterBlocks.initialize();
        RegisterItems.initialize();
        RegisterReskins.initialize();
        ContainerLocksFeature.initialize();
        NightIntrusion.initialize();
        WardenStaffFeature.initialize();
        WaypointFeature.initialize();
        RegisterPotions.initialize();
        RegisterEntities.initialize();

        extendVanillaLootTables(getNewLoots());
        modifyGhastMusicDiscDrops();
        addNetherFortressBoatLoot();

        changeForestTrees();
        changeWindsweptSavannaClimate();
        addWarmOceanSpongePiles();
        addColdOceanSuspiciousFloorBlocks();
        addGrassTrapPits();
        addSnowdrifts();
        addSuspiciousPackedIce();
    }
}
