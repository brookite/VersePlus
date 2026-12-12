package io.github.brookite.verseplus.features.loyalpets.village;

import io.github.brookite.verseplus.features.loyalpets.data.LoyalPetAttachments;
import io.github.brookite.verseplus.features.loyalpets.village.VillageWolfSavedData.VillageKey;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.StructureTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomSupport;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.Shapes;
import org.jspecify.annotations.Nullable;

public final class VillageWolfSpawner {
    private static final int CHECK_INTERVAL = 1_200;
    private static final int VILLAGE_CHANCE_DENOMINATOR = 4;
    private static final int MAX_WOLVES_PER_VILLAGE = 3;
    private static final long VILLAGE_WOLF_SALT = 0x749A0E48B6FFD525L;
    private static final int HOME_RADIUS = 24;
    private static final int YARD_ATTEMPTS = 12;

    private VillageWolfSpawner() {
    }

    public static void initialize() {
        ServerTickEvents.END_LEVEL_TICK.register(VillageWolfSpawner::tick);
    }

    private static void tick(ServerLevel level) {
        if (level.getGameTime() % CHECK_INTERVAL != 0 || !level.getGameRules().get(GameRules.SPAWN_MOBS)) {
            return;
        }
        ServerPlayer player = level.getRandomPlayer();
        if (player == null) {
            return;
        }

        AABB area = player.getBoundingBox().inflate(48.0, 24.0, 48.0);
        for (Villager resident : level.getEntitiesOfClass(Villager.class, area, villager -> villager.isAlive() && !villager.isBaby())) {
            GlobalPos home = resident.getBrain().getMemory(MemoryModuleType.HOME).orElse(null);
            if (home == null || !home.dimension().equals(level.dimension())) {
                continue;
            }
            VillageKey village = findVillage(level, home.pos());
            if (village != null && trySpawn(level, village, resident, home.pos())) {
                return;
            }
        }
    }

    private static @Nullable VillageKey findVillage(ServerLevel level, BlockPos home) {
        var chunkSource = level.getChunkSource();
        ChunkPos homeChunk = ChunkPos.containing(home);
        LevelChunk chunk = chunkSource.getChunkNow(homeChunk.x(), homeChunk.z());
        if (chunk == null || !chunk.getBlockState(home).is(BlockTags.BEDS)) {
            return null;
        }

        var structures = level.registryAccess().lookupOrThrow(Registries.STRUCTURE);
        // Structure references let us use village starts that are already loaded.
        for (var reference : chunk.getAllReferences().entrySet()) {
            var structure = reference.getKey();
            if (!structures.wrapAsHolder(structure).is(StructureTags.VILLAGE)) {
                continue;
            }
            for (long packedStart : reference.getValue()) {
                ChunkPos startChunk = ChunkPos.unpack(packedStart);
                LevelChunk start = chunkSource.getChunkNow(startChunk.x(), startChunk.z());
                if (start == null) {
                    continue;
                }
                var village = start.getStartForStructure(structure);
                if (village != null && level.structureManager().structureHasPieceAt(home, village)) {
                    return new VillageKey(structures.getKey(structure), startChunk);
                }
            }
        }
        return null;
    }

    static boolean isSelectedVillage(long seed, VillageKey village) {
        long hash = RandomSupport.mixStafford13(seed ^ village.startChunk().pack() ^ VILLAGE_WOLF_SALT
                ^ (long) village.structure().toString().hashCode());
        return Long.remainderUnsigned(hash, VILLAGE_CHANCE_DENOMINATOR) == 0;
    }

    static boolean trySpawn(ServerLevel level, VillageKey village, Villager resident, BlockPos home) {
        if (!isSelectedVillage(level.getSeed(), village)) {
            return false;
        }
        VillageWolfSavedData data = VillageWolfSavedData.get(level);
        if (data.spawnCount(village) >= MAX_WOLVES_PER_VILLAGE) {
            return false;
        }

        BlockPos yard = findYard(level, home);
        if (yard == null) {
            return false;
        }

        Wolf wolf = EntityTypes.WOLF.create(level, EntitySpawnReason.EVENT);
        if (wolf == null) {
            return false;
        }
        wolf.snapTo(yard, 0.0F, 0.0F);
        wolf.finalizeSpawn(level, level.getCurrentDifficultyAt(yard), EntitySpawnReason.EVENT, null);
        wolf.setOwner(resident);
        wolf.setTame(true, true);
        wolf.setHomeTo(yard, HOME_RADIUS);
        wolf.setPersistenceRequired();
        LoyalPetAttachments.markVillageWolf(wolf);
        if (!level.addFreshEntity(wolf)) {
            return false;
        }
        data.recordSpawn(village);
        return true;
    }

    private static @Nullable BlockPos findYard(ServerLevel level, BlockPos home) {
        RandomSource random = level.getRandom();
        for (int attempt = 0; attempt < YARD_ATTEMPTS; attempt++) {
            int xOffset = random.nextIntBetweenInclusive(-10, 10);
            int zOffset = random.nextIntBetweenInclusive(-10, 10);
            if (Math.max(Math.abs(xOffset), Math.abs(zOffset)) < 3) {
                continue;
            }
            BlockPos column = home.offset(xOffset, 0, zOffset);
            if (!level.isPositionEntityTicking(column)) {
                continue;
            }
            BlockPos yard = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
            // Keep the spawn near the house's ground floor.
            if (yard.getY() < home.getY() - 3 || yard.getY() > home.getY() + 1
                    || !level.canSeeSky(yard)
                    || !SpawnPlacements.isSpawnPositionOk(EntityTypes.WOLF, level, yard)) {
                continue;
            }
            var bounds = EntityTypes.WOLF.getSpawnAABB(yard.getX() + 0.5, yard.getY(), yard.getZ() + 0.5);
            if (level.noCollision(bounds) && level.isUnobstructed(null, Shapes.create(bounds))) {
                return yard;
            }
        }
        return null;
    }
}
