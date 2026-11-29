package io.github.brookite.verseplus.worldgen;

import com.mojang.serialization.MapCodec;
import io.github.brookite.verseplus.VersePlus;
import io.github.brookite.verseplus.registries.RegisterBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

public record SuspiciousPackedIceFeature() implements Feature {
    public static final MapCodec<SuspiciousPackedIceFeature> CODEC = MapCodec.unit(SuspiciousPackedIceFeature::new);
    public static final ResourceKey<PlacedFeature> PLACED = ResourceKey.create(Registries.PLACED_FEATURE,
            Identifier.fromNamespaceAndPath(VersePlus.MOD_ID, "suspicious_packed_ice"));

    @Override
    public MapCodec<SuspiciousPackedIceFeature> codec() {
        return CODEC;
    }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        ChunkPos chunk = ChunkPos.containing(origin);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        BlockPos chosen = null;
        int candidates = 0;
        for (int x = chunk.getMinBlockX(); x <= chunk.getMaxBlockX(); x++) {
            for (int z = chunk.getMinBlockZ(); z <= chunk.getMaxBlockZ(); z++) {
                pos.set(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) - 1, z);
                int iceAbove = 0;
                while (pos.getY() >= level.getMinY() + 2 && level.getBlockState(pos).is(Blocks.PACKED_ICE)) {
                    // Five vertical blocks distinguish the spike from the biome's three-block-thick ice patches.
                    if (iceAbove >= 2 && isInsideSpike(level, pos)) {
                        candidates++;
                        if (random.nextInt(candidates) == 0) {
                            chosen = pos.immutable();
                        }
                    }
                    iceAbove++;
                    pos.move(Direction.DOWN);
                }
            }
        }
        return chosen != null && level.setBlock(chosen, RegisterBlocks.SUSPICIOUS_PACKED_ICE.defaultBlockState(),
                Block.UPDATE_CLIENTS);
    }

    private static boolean isInsideSpike(WorldGenLevel level, BlockPos pos) {
        if (!level.getBlockState(pos.below()).is(Blocks.PACKED_ICE)
                || !level.getBlockState(pos.below(2)).is(Blocks.PACKED_ICE)) {
            return false;
        }
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (!level.getBlockState(pos.relative(side)).is(Blocks.PACKED_ICE)) {
                return false;
            }
        }
        return level.getBiome(pos).is(Biomes.ICE_SPIKES);
    }
}
