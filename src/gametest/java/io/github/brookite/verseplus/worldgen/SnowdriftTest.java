package io.github.brookite.verseplus.worldgen;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.commands.FillBiomeCommand;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

import java.util.List;

public class SnowdriftTest {
    private static final String ENVIRONMENT = "verseplus_gametest:snowdrifts";
    // Keep the fixture above neighboring tests that build ground-level paths beyond their templates.
    private static final BlockPos SURFACE = new BlockPos(4, 40, 4);

    @GameTest(environment = ENVIRONMENT)
    public void moundHasPowderSnowAndSolidSteps(GameTestHelper test) {
        buildSnowyGround(test);
        test.assertTrue(place(test, SnowdriftFeature.MOUND), "The mound should fit on flat snowy ground");
        assertFootprintSize(test, SURFACE.getY(), false);
        test.assertBlockPresent(Blocks.POWDER_SNOW, SURFACE.offset(-3, 0, -3), SURFACE.offset(3, 0, 3));
        test.assertBlockPresent(Blocks.SNOW_BLOCK, SURFACE.above());

        int height = test.getBlockState(SURFACE.above(2)).is(Blocks.SNOW_BLOCK) ? 3 : 2;
        test.assertBlockPresent(Blocks.AIR, SURFACE.above(height));
        test.assertTrue(Direction.Plane.HORIZONTAL.stream().anyMatch(direction ->
                        test.getBlockState(SURFACE.relative(direction).above(height - 2)).is(Blocks.SNOW_BLOCK)
                                && test.getBlockState(SURFACE.relative(direction, 2)).is(Blocks.SNOW_BLOCK)),
                "A solid, stepped ridge should lead to the summit");
        test.succeed();
    }

    @GameTest(environment = ENVIRONMENT)
    public void pitIsFlushAndUsesVanillaPowderSnowCollision(GameTestHelper test) {
        buildSnowyGround(test);
        test.assertTrue(place(test, SnowdriftFeature.PIT), "The pit should fit on flat snowy ground");
        assertFootprintSize(test, SURFACE.getY() - 1, true);
        test.assertBlockPresent(Blocks.AIR, SURFACE);

        int depth = 0;
        while (test.getBlockState(SURFACE.below(depth + 1)).is(Blocks.POWDER_SNOW)) {
            depth++;
        }
        test.assertTrue(depth >= 4 && depth <= 8, "The powder should fill a continuous 4–8 block column");
        test.assertBlockPresent(Blocks.STONE, SURFACE.below(depth + 1));

        var level = test.getLevel();
        var player = test.makeMockPlayer(GameType.SURVIVAL);
        player.snapTo(Vec3.atBottomCenterOf(test.absolutePos(SURFACE)));
        var opening = test.absolutePos(SURFACE.below());
        var powderSnow = level.getBlockState(opening);
        test.assertTrue(powderSnow.getCollisionShape(level, opening, CollisionContext.of(player)).isEmpty(),
                "Bare feet should sink through the opening");
        player.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.LEATHER_BOOTS));
        test.assertFalse(powderSnow.getCollisionShape(level, opening, CollisionContext.of(player)).isEmpty(),
                "Leather boots should support a player at the opening");
        test.succeed();
    }

    @GameTest(environment = ENVIRONMENT)
    public void caveBlocksPlacementAndOnlySnowyLowlandsGenerateDrifts(GameTestHelper test) {
        buildSnowyGround(test);
        test.setBlock(SURFACE.below(3), Blocks.AIR);
        test.assertFalse(place(test, SnowdriftFeature.PIT), "A pit should never cut through a cave");
        test.assertBlockPresent(Blocks.GRASS_BLOCK, SURFACE.below());
        test.assertBlockNotPresent(Blocks.POWDER_SNOW, SURFACE.offset(-3, -8, -3), SURFACE.offset(3, 0, 3));

        var biomes = test.getLevel().registryAccess().lookupOrThrow(Registries.BIOME);
        for (var key : List.of(SnowdriftFeature.MOUND, SnowdriftFeature.PIT)) {
            var drift = placedFeature(test, key);
            test.assertTrue(biomes.getOrThrow(Biomes.SNOWY_PLAINS).value().getGenerationSettings().hasFeature(drift),
                    "Snowy plains should generate the drift");
            test.assertTrue(biomes.getOrThrow(Biomes.ICE_SPIKES).value().getGenerationSettings().hasFeature(drift),
                    "Ice spikes should generate the drift");
            for (var biome : List.of(Biomes.SNOWY_SLOPES, Biomes.FROZEN_PEAKS, Biomes.GROVE, Biomes.PLAINS)) {
                test.assertFalse(biomes.getOrThrow(biome).value().getGenerationSettings().hasFeature(drift),
                        biome.identifier() + " should not generate the drift");
            }
        }
        test.succeed();
    }

    private static void buildSnowyGround(GameTestHelper test) {
        var level = test.getLevel();
        BlockPos center = test.absolutePos(SURFACE);
        var snowyPlains = level.registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(Biomes.SNOWY_PLAINS);
        // Include the neighboring biome samples used by the biome manager near the edge of the fixture.
        var result = FillBiomeCommand.fill(level, center.offset(-7, -4, -7), center.offset(7, 4, 7), snowyPlains);
        test.assertTrue(result.left().isPresent(), "The fixture should be in a snowy plains biome");

        for (BlockPos pos : BlockPos.betweenClosed(SURFACE.offset(-3, -9, -3), SURFACE.offset(3, -2, 3))) {
            test.setBlock(pos, Blocks.STONE);
        }
        for (BlockPos pos : BlockPos.betweenClosed(SURFACE.offset(-3, 0, -3), SURFACE.offset(3, 0, 3))) {
            // The game test server can place the fixture beneath terrain in its randomly selected world.
            BlockPos absolute = test.absolutePos(pos);
            int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, absolute.getX(), absolute.getZ());
            for (int y = top - 1; y > absolute.getY(); y--) {
                level.setBlockAndUpdate(absolute.atY(y), Blocks.AIR.defaultBlockState());
            }
            test.setBlock(pos.below(), Blocks.GRASS_BLOCK);
            test.setBlock(pos, Blocks.SNOW);
        }
    }

    private static boolean place(GameTestHelper test, ResourceKey<PlacedFeature> key) {
        var level = test.getLevel();
        return placedFeature(test, key).feature().value().place(level, level.getChunkSource().getGenerator(),
                RandomSource.create(7), test.absolutePos(SURFACE));
    }

    private static PlacedFeature placedFeature(GameTestHelper test, ResourceKey<PlacedFeature> key) {
        return test.getLevel().registryAccess().lookupOrThrow(Registries.PLACED_FEATURE).getOrThrow(key).value();
    }

    private static void assertFootprintSize(GameTestHelper test, int y, boolean buried) {
        int minX = 8;
        int maxX = 0;
        int minZ = 8;
        int maxZ = 0;
        int snowColumns = 0;
        for (BlockPos pos : BlockPos.betweenClosed(0, y, 0, 8, y, 8)) {
            var state = test.getBlockState(pos);
            if (state.is(Blocks.POWDER_SNOW) || (!buried && state.is(Blocks.SNOW_BLOCK))) {
                snowColumns++;
                minX = Math.min(minX, pos.getX());
                maxX = Math.max(maxX, pos.getX());
                minZ = Math.min(minZ, pos.getZ());
                maxZ = Math.max(maxZ, pos.getZ());
            }
        }
        int width = maxX - minX + 1;
        int length = maxZ - minZ + 1;
        test.assertTrue(width >= 4 && width <= 7 && length >= 4 && length <= 7 && width != length,
                "The footprint should have distinct axes between 4 and 7 blocks");

        int ellipseColumns = 0;
        for (int x = 0; x < width; x++) {
            for (int z = 0; z < length; z++) {
                double dx = (2.0 * x + 1 - width) / width;
                double dz = (2.0 * z + 1 - length) / length;
                if (dx * dx + dz * dz <= 1.0) {
                    ellipseColumns++;
                }
            }
        }
        test.assertTrue(snowColumns < ellipseColumns, "The edge should have at least one irregular indentation");
    }
}
