package io.github.brookite.verseplus.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import io.github.brookite.verseplus.VersePlus;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

import java.util.ArrayList;
import java.util.List;

public record SnowdriftFeature(boolean buried) implements Feature {
    public static final MapCodec<SnowdriftFeature> CODEC = Codec.BOOL.fieldOf("buried")
            .xmap(SnowdriftFeature::new, SnowdriftFeature::buried);
    public static final ResourceKey<PlacedFeature> MOUND = ResourceKey.create(
            Registries.PLACED_FEATURE, Identifier.fromNamespaceAndPath(VersePlus.MOD_ID, "snowdrift_mound"));
    public static final ResourceKey<PlacedFeature> PIT = ResourceKey.create(
            Registries.PLACED_FEATURE, Identifier.fromNamespaceAndPath(VersePlus.MOD_ID, "snowdrift_pit"));
    public static final Heightmap.Types SURFACE_HEIGHTMAP = Heightmap.Types.MOTION_BLOCKING_NO_LEAVES;

    @Override
    public MapCodec<SnowdriftFeature> codec() {
        return CODEC;
    }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator chunkGenerator, RandomSource random, BlockPos origin) {
        int width = 4 + random.nextInt(4);
        int length = 4 + random.nextInt(3);
        if (length >= width) {
            length++;
        }

        int depth = buried ? 4 + random.nextInt(5) : 0;
        int height = buried ? 0 : 2 + random.nextInt(2);
        if (level.isOutsideBuildHeight(origin.getY() - depth - 1)
                || level.isOutsideBuildHeight(origin.getY() + height - 1)) {
            return false;
        }

        boolean swapAxes = random.nextBoolean();
        List<BlockPos> footprint = createFootprint(origin, random, width, length, swapAxes);
        var biome = level.getBiome(origin);
        for (BlockPos surface : footprint) {
            if (!level.ensureCanWrite(surface)
                    || level.getHeight(SURFACE_HEIGHTMAP, surface.getX(), surface.getZ()) != surface.getY()
                    || !level.getBiome(surface).equals(biome)
                    || !canPlaceColumn(level, surface, depth, height)) {
                return false;
            }
        }

        if (buried) {
            placePit(level, footprint, depth);
        } else {
            boolean slopeAlongX = swapAxes ? length > width : width > length;
            Direction slope = slopeAlongX ? Direction.EAST : Direction.SOUTH;
            if (random.nextBoolean()) {
                slope = slope.getOpposite();
            }
            placeMound(level, origin, footprint, height, slope);
        }
        return true;
    }

    private static List<BlockPos> createFootprint(BlockPos origin, RandomSource random, int width, int length,
                                                  boolean swapAxes) {
        List<BlockPos> footprint = new ArrayList<>();
        List<BlockPos> edges = new ArrayList<>();
        for (int x = 0; x < width; x++) {
            int centeredX = 2 * x + 1 - width;
            double dx = (double) centeredX / width;
            double outerX = (Math.abs(centeredX) + 2.0) / width;
            for (int z = 0; z < length; z++) {
                int centeredZ = 2 * z + 1 - length;
                double dz = (double) centeredZ / length;
                if (dx * dx + dz * dz > 1.0) {
                    continue;
                }

                int offsetX = x - width / 2;
                int offsetZ = z - length / 2;
                BlockPos surface = origin.offset(swapAxes ? offsetZ : offsetX, 0, swapAxes ? offsetX : offsetZ);
                footprint.add(surface);
                // Keep the central rows and columns intact so the drift retains both axes and its steps.
                if (Math.abs(centeredX) > 1 && Math.abs(centeredZ) > 1 && outerX * outerX + dz * dz > 1.0) {
                    edges.add(surface);
                }
            }
        }

        int indentations = Math.min(edges.size(), 1 + random.nextInt(2));
        for (int i = 0; i < indentations; i++) {
            footprint.remove(edges.remove(random.nextInt(edges.size())));
        }
        return footprint;
    }

    private static boolean canPlaceColumn(WorldGenLevel level, BlockPos surface, int depth, int height) {
        BlockState top = level.getBlockState(surface);
        BlockState ground = level.getBlockState(surface.below());
        if (!(top.isAir() || top.is(Blocks.SNOW)) || !isSurfaceGround(ground)) {
            return false;
        }

        for (int dy = 1; dy < height; dy++) {
            if (!level.isEmptyBlock(surface.above(dy))) {
                return false;
            }
        }
        for (int dy = 2; dy <= depth; dy++) {
            BlockState state = level.getBlockState(surface.below(dy));
            if (!isSurfaceGround(state) && !state.is(BlockTags.BASE_STONE_OVERWORLD)) {
                return false;
            }
        }

        BlockPos floor = surface.below(depth + 1);
        return level.getBlockState(floor).isFaceSturdy(level, floor, Direction.UP);
    }

    private static boolean isSurfaceGround(BlockState state) {
        return state.is(BlockTags.GRASS_BLOCKS) || state.is(BlockTags.DIRT) || state.is(Blocks.SNOW_BLOCK);
    }

    private void placePit(WorldGenLevel level, List<BlockPos> footprint, int depth) {
        for (BlockPos surface : footprint) {
            if (level.getBlockState(surface).is(Blocks.SNOW)) {
                setBlock(level, surface, Blocks.AIR.defaultBlockState());
            }
            for (int dy = depth; dy >= 1; dy--) {
                setBlock(level, surface.below(dy), Blocks.POWDER_SNOW.defaultBlockState());
            }
        }
    }

    private void placeMound(WorldGenLevel level, BlockPos origin, List<BlockPos> footprint, int height, Direction slope) {
        for (BlockPos surface : footprint) {
            int dx = surface.getX() - origin.getX();
            int dz = surface.getZ() - origin.getZ();
            int columnHeight = Math.max(1, height - Math.abs(dx) - Math.abs(dz));

            // A ridge along the long axis gives players a route of one-block steps in any boots.
            boolean onRidge = dx * slope.getStepZ() == dz * slope.getStepX()
                    && dx * slope.getStepX() + dz * slope.getStepZ() >= 0;
            BlockState snow = (onRidge ? Blocks.SNOW_BLOCK : Blocks.POWDER_SNOW).defaultBlockState();
            for (int dy = 0; dy < columnHeight; dy++) {
                setBlock(level, surface.above(dy), snow);
            }
        }
    }
}
