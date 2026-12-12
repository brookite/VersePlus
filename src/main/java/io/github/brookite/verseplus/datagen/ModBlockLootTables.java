package io.github.brookite.verseplus.datagen;

import io.github.brookite.verseplus.registries.RegisterBlocks;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.SimpleFabricLootTableSubProvider;
import net.minecraft.advancements.predicates.ItemPredicate;
import net.minecraft.advancements.predicates.MinMaxBounds;
import net.minecraft.advancements.predicates.entity.EntityPredicate;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.CopyComponentsFunction;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.AnyOfCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemEntityPropertyCondition;
import net.minecraft.world.level.storage.loot.predicates.LootPredicates;
import net.minecraft.world.level.storage.loot.predicates.MatchTool;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;

import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;

public final class ModBlockLootTables extends SimpleFabricLootTableSubProvider {
    private final CompletableFuture<HolderLookup.Provider> registries;

    public ModBlockLootTables(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries, LootContextParamSets.BLOCK);
        this.registries = registries;
    }

    @Override
    public void generate(BiConsumer<ResourceKey<LootTable>, LootTable.Builder> consumer) {
        var shulker = RegisterBlocks.NETHERITE_SHULKER_BOX;
        consumer.accept(shulker.getLootTable().orElseThrow(), LootTable.lootTable()
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(shulker)
                        .apply(CopyComponentsFunction.copyComponentsFromBlockEntity(LootContextParams.BLOCK_ENTITY)
                                .include(DataComponents.CUSTOM_NAME)
                                .include(DataComponents.CONTAINER)
                                .include(DataComponents.LOCK)
                                .include(DataComponents.CONTAINER_LOOT)))));

        var lookup = registries.join();
        var player = EntityPredicate.Builder.entity().of(lookup.lookupOrThrow(Registries.ENTITY_TYPE), EntityTypes.PLAYER);
        var emptyHand = MatchTool.toolMatches(ItemPredicate.Builder.item().withCount(MinMaxBounds.Ints.exactly(0)));
        var silkTouch = lookup.lookupOrThrow(Registries.PREDICATE).getOrThrow(LootPredicates.TOOL_CAN_SILK_TOUCH);
        consumer.accept(RegisterBlocks.SUSPICIOUS_PACKED_ICE.getLootTable().orElseThrow(), LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .setRolls(ContextIntProviders.exactly(1))
                        .when(LootItemEntityPropertyCondition.hasProperties(LootContext.EntityTarget.THIS, player))
                        .when(AnyOfCondition.anyOf(emptyHand).or(silkTouch))
                        .add(LootItem.lootTableItem(Items.COD).setWeight(20))
                        .add(LootItem.lootTableItem(Items.SALMON).setWeight(15))
                        .add(LootItem.lootTableItem(Items.LEATHER).setWeight(16))
                        .add(LootItem.lootTableItem(Items.FEATHER).setWeight(16))
                        .add(LootItem.lootTableItem(Items.SEAGRASS).setWeight(12))
                        .add(LootItem.lootTableItem(Items.NAUTILUS_SHELL).setWeight(3))
                        .add(LootItem.lootTableItem(Items.ICE_BALL).setWeight(18)
                                .apply(SetItemCountFunction.setCount(ContextIntProviders.between(3, 7))))));
    }
}
