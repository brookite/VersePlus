package io.github.brookite.verseplus.worldgen;

import io.github.brookite.verseplus.registries.RegisterBlocks;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.commands.FillBiomeCommand;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class SuspiciousPackedIceTest {
    @GameTest
    public void requiresEmptyHandOrSilkTouch(GameTestHelper test) {
        var player = (ServerPlayer) test.makeMockServerPlayer(GameType.SURVIVAL);
        var pickaxe = new ItemStack(Items.DIAMOND_PICKAXE);
        var silkTouch = test.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                .getOrThrow(Enchantments.SILK_TOUCH);
        var silkTouchPickaxe = new ItemStack(Items.DIAMOND_PICKAXE);
        silkTouchPickaxe.enchant(silkTouch, 1);

        var pos = new BlockPos(1, 2, 1);
        assertFind(test, breakIce(test, pos, player, ItemStack.EMPTY));
        test.assertTrue(breakIce(test, pos, player, pickaxe).isEmpty(), "A plain pickaxe must yield no finds");
        test.assertTrue(breakIce(test, pos, player, new ItemStack(Items.STICK)).isEmpty(),
                "Holding an item must not count as breaking with an empty hand");
        assertFind(test, breakIce(test, pos, player, silkTouchPickaxe));

        test.setBlock(pos, RegisterBlocks.SUSPICIOUS_PACKED_ICE);
        test.getLevel().destroyBlock(test.absolutePos(pos), true);
        test.assertTrue(test.getEntities(EntityTypes.ITEM, pos, 1).isEmpty(), "Breaking without a player must yield no finds");
        test.succeed();
    }

    @GameTest
    public void iceBallFindsRangeFromThreeToSeven(GameTestHelper test) {
        var level = test.getLevel();
        var state = RegisterBlocks.SUSPICIOUS_PACKED_ICE.defaultBlockState();
        var lootTable = level.getServer().reloadableRegistries()
                .getLootTable(state.getBlock().getLootTable().orElseThrow());
        var params = new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(test.absolutePos(BlockPos.ZERO)))
                .withParameter(LootContextParams.BLOCK_STATE, state)
                .withParameter(LootContextParams.TOOL, ItemStack.EMPTY)
                .withParameter(LootContextParams.THIS_ENTITY, test.makeMockPlayer(GameType.SURVIVAL))
                .create(LootContextParamSets.BLOCK);
        var random = RandomSource.create(7);
        Set<Integer> iceBallCounts = new HashSet<>();
        for (int roll = 0; roll < 256; roll++) {
            var finds = lootTable.getRandomItems(params, random);
            assertFind(test, finds);
            ItemStack find = finds.getFirst();
            if (find.is(Items.ICE_BALL)) {
                iceBallCounts.add(find.count());
            }
        }
        test.assertTrue(iceBallCounts.equals(Set.of(3, 4, 5, 6, 7)), "Every ice ball stack size must be available");
        test.succeed();
    }

    @GameTest
    public void generatesInsideVanillaSpikesAndSkipsFlatIce(GameTestHelper test) {
        var level = test.getLevel();
        var registries = level.registryAccess();
        var biomes = registries.lookupOrThrow(Registries.BIOME);
        var iceSpikes = biomes.getOrThrow(Biomes.ICE_SPIKES);
        var placedFeatures = registries.lookupOrThrow(Registries.PLACED_FEATURE);
        var suspiciousIce = placedFeatures.getOrThrow(SuspiciousPackedIceFeature.PLACED);
        var iceSpike = placedFeatures.getOrThrow(ResourceKey.create(Registries.PLACED_FEATURE,
                Identifier.withDefaultNamespace("ice_spike")));
        var surfaces = iceSpikes.value().getGenerationSettings().features()
                .get(GenerationStep.Decoration.SURFACE_STRUCTURES.ordinal()).stream().toList();
        test.assertTrue(surfaces.contains(iceSpike) && surfaces.indexOf(suspiciousIce) > surfaces.indexOf(iceSpike),
                "The suspicious ice feature must run after the vanilla spikes");
        for (var biome : List.of(Biomes.SNOWY_PLAINS, Biomes.FROZEN_PEAKS, Biomes.FROZEN_OCEAN)) {
            test.assertFalse(biomes.getOrThrow(biome).value().getGenerationSettings().hasFeature(suspiciousIce.value()),
                    "The feature must only be added to Ice Spikes");
        }

        BlockPos ground = ChunkPos.containing(test.absolutePos(BlockPos.ZERO))
                .getMiddleBlockPosition(level.getMaxY() - 64);
        var filled = FillBiomeCommand.fill(level, ground.offset(-8, -8, -8), ground.offset(8, 16, 8), iceSpikes);
        test.assertTrue(filled.left().isPresent(), "The fixture must be in Ice Spikes");
        var generator = level.getChunkSource().getGenerator();
        var feature = suspiciousIce.value().feature().value();

        BlockPos patch = ground.offset(-5, 0, -5);
        for (BlockPos pos : BlockPos.betweenClosed(patch.offset(-1, -2, -1), patch.offset(1, 0, 1))) {
            level.setBlock(pos, Blocks.PACKED_ICE.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        test.assertFalse(feature.place(level, generator, RandomSource.create(7), ground),
                "A three-block-thick ice patch must have no candidates");

        level.setBlockAndUpdate(ground, Blocks.SNOW_BLOCK.defaultBlockState());
        test.assertTrue(iceSpike.value().feature().value().place(level, generator, RandomSource.create(7), ground.above()),
                "The vanilla spike should generate on the snow block");
        test.assertTrue(feature.place(level, generator, RandomSource.create(7), ground),
                "The vanilla spike should contain a suspicious block");

        var hidden = BlockPos.betweenClosedStream(ground.offset(-3, -8, -3), ground.offset(3, 16, 3))
                .filter(pos -> level.getBlockState(pos).is(RegisterBlocks.SUSPICIOUS_PACKED_ICE))
                .map(BlockPos::immutable).toList();
        test.assertTrue(hidden.size() == 1, "The spike must contain one suspicious block per placement");
        for (Direction side : Direction.values()) {
            test.assertTrue(level.getBlockState(hidden.getFirst().relative(side)).is(Blocks.PACKED_ICE),
                    "The suspicious block must be surrounded by packed ice");
        }
        test.succeed();
    }

    private static List<ItemStack> breakIce(GameTestHelper test, BlockPos pos, ServerPlayer player, ItemStack held) {
        test.setBlock(pos, RegisterBlocks.SUSPICIOUS_PACKED_ICE);
        player.setItemInHand(InteractionHand.MAIN_HAND, held);
        test.assertTrue(player.gameMode.destroyBlock(test.absolutePos(pos)), "The player must be able to break the ice");
        test.assertBlockPresent(Blocks.AIR, pos);
        var drops = test.getEntities(EntityTypes.ITEM, pos, 1);
        var finds = drops.stream().map(ItemEntity::getItem).toList();
        drops.forEach(ItemEntity::discard);
        return finds;
    }

    private static void assertFind(GameTestHelper test, List<ItemStack> finds) {
        test.assertTrue(finds.size() == 1, "A successful break must drop one stack");
        ItemStack find = finds.getFirst();
        if (find.is(Items.ICE_BALL)) {
            test.assertTrue(find.count() >= 3 && find.count() <= 7, "An ice ball find must contain three to seven balls");
        } else {
            test.assertTrue(find.count() == 1 && Set.of(Items.COD, Items.SALMON, Items.LEATHER, Items.FEATHER,
                    Items.SEAGRASS, Items.NAUTILUS_SHELL).contains(find.getItem()), "Unexpected suspicious ice drop");
        }
    }
}
