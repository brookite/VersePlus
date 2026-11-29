package io.github.brookite.verseplus.features.nightintrusion;

import io.github.brookite.verseplus.VersePlus;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;

import java.util.List;

final class IntruderSearch {
    private static final TagKey<EntityType<?>> INTRUDERS = TagKey.create(
            Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(VersePlus.MOD_ID, "night_intruders")
    );
    private static final TagKey<EntityType<?>> EXCLUDED_INTRUDERS = TagKey.create(
            Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(VersePlus.MOD_ID, "excluded_night_intruders")
    );
    private static final EntitySpawnReason SPAWN_REASON = EntitySpawnReason.EVENT;

    private IntruderSearch() {
    }

    static boolean tryWake(ServerLevel level, ServerPlayer player, NightIntrusionConfig config, RandomSource random) {
        BlockPos bed = player.getSleepingPos().orElse(null);
        if (bed == null || !level.isLoaded(bed) || random.nextDouble() >= config.extraChanceMultiplier()) {
            return false;
        }
        BedApproach approach = BedApproach.create(level, player, bed, config);
        if (approach == null) {
            return false;
        }

        List<EntityType<?>> taggedTypes = config.mode() == NightIntrusionConfig.Mode.TAGGED
                ? BuiltInRegistries.ENTITY_TYPE.get(INTRUDERS).stream().flatMap(HolderSet::stream)
                        .map(Holder::value).filter(type -> canUseType(level, type)).toList()
                : List.of();
        if (config.mode() == NightIntrusionConfig.Mode.TAGGED && taggedTypes.isEmpty()) {
            return false;
        }

        for (int attempt = 0; attempt < config.attemptsPerPlayer(); attempt++) {
            int dx = offset(random, config.horizontalRadius());
            int dz = offset(random, config.horizontalRadius());
            int dy = offset(random, config.verticalRadius());
            int distance = Math.max(Math.abs(dx), Math.abs(dz));
            if (distance < NightIntrusionConfig.MIN_APPROACH_DISTANCE || distance >= config.pathRange()) {
                continue;
            }
            int y = Math.clamp(bed.getY() + dy, level.getMinY() + 1, level.getMaxY() - 1);
            BlockPos sample = new BlockPos(bed.getX() + dx, y, bed.getZ() + dz);
            if (!level.isLoaded(sample) || !level.getWorldBorder().isWithinBounds(sample)) {
                continue;
            }
            BlockPos origin = findStandingPosition(level, sample, config.verticalRadius());
            if (origin == null) {
                continue;
            }
            EntityType<?> type = config.mode() == NightIntrusionConfig.Mode.TAGGED
                    ? taggedTypes.get(random.nextInt(taggedTypes.size())) : pickBiomeType(level, origin, random);
            if (type != null && tryOrigin(level, player, approach, origin, type, config, random)) {
                return true;
            }
        }
        return false;
    }

    private static int offset(RandomSource random, int radius) {
        return random.nextInt(radius) - random.nextInt(radius);
    }

    private static BlockPos findStandingPosition(ServerLevel level, BlockPos sample, int verticalRadius) {
        BlockPos.MutableBlockPos feet = sample.mutable();
        while (feet.getY() > level.getMinY() + 1 && !hasSolidFloor(level, feet)) {
            feet.move(Direction.DOWN);
        }
        int limit = Math.min(sample.getY() + verticalRadius, level.getMaxY());
        for (; feet.getY() < limit; feet.move(Direction.UP)) {
            BlockPos head = feet.above();
            if (hasSolidFloor(level, feet)
                    && !level.getBlockState(feet).isCollisionShapeFullBlock(level, feet)
                    && !level.getBlockState(head).isCollisionShapeFullBlock(level, head)
                    && level.getFluidState(feet).isEmpty() && level.getFluidState(head).isEmpty()) {
                return feet.immutable();
            }
        }
        return null;
    }

    private static boolean hasSolidFloor(ServerLevel level, BlockPos feet) {
        BlockPos floor = feet.below();
        return level.getBlockState(floor).isFaceSturdy(level, floor, Direction.UP);
    }

    private static boolean canUseType(ServerLevel level, EntityType<?> type) {
        return type.getCategory() == MobCategory.MONSTER && type.canSummon() && type.canSpawn(level);
    }

    private static EntityType<?> pickBiomeType(ServerLevel level, BlockPos pos, RandomSource random) {
        var biomeSpawns = level.environmentAttributes().getValue(EnvironmentAttributes.NATURAL_MOB_SPAWNS, pos)
                .getMobsToSpawn(MobCategory.MONSTER);
        var candidates = biomeSpawns.<EntityType<?>>map(entry -> entry.type()).unwrap().stream()
                .filter(entry -> canUseType(level, entry.value()) && !entry.value().builtInRegistryHolder().is(EXCLUDED_INTRUDERS))
                .toList();
        return WeightedList.<EntityType<?>>of(candidates).getRandom(random).orElse(null);
    }

    private static boolean tryOrigin(
            ServerLevel level, ServerPlayer player, BedApproach approach, BlockPos origin,
            EntityType<?> type, NightIntrusionConfig config, RandomSource random
    ) {
        if (!hasSpawnLight(level, origin, config.mode(), random)
                || !(type.create(level, SPAWN_REASON) instanceof Mob mob) || !(mob instanceof Enemy)) {
            return false;
        }
        Vec3 originPosition = Vec3.atBottomCenterOf(origin);
        mob.snapTo(originPosition, random.nextFloat() * 360, 0);
        if (!fits(level, mob, originPosition)
                || (config.mode() == NightIntrusionConfig.Mode.BIOME
                        && (!SpawnPlacements.isSpawnPositionOk(type, level, origin)
                        || !mob.checkSpawnRules(level, SPAWN_REASON) || !mob.checkSpawnObstruction(level)))
                || !approach.canReach(mob)) {
            return false;
        }

        Vec3 destination = approach.findPlacement(mob, originPosition);
        float yaw = (float) (Mth.atan2(player.getZ() - destination.z, player.getX() - destination.x) * Mth.RAD_TO_DEG) - 90;
        mob.snapTo(destination, yaw, 0);
        mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), SPAWN_REASON, null);
        // Spawn initialization can change dimensions or add passengers.
        if (!fits(level, mob, destination)) {
            if (!fits(level, mob, originPosition)) {
                return false;
            }
            mob.snapTo(originPosition, yaw, 0);
        }
        if (!level.addFreshEntity(mob)) {
            return false;
        }
        mob.getIndirectPassengers().forEach(level::addFreshEntity);
        player.stopSleepInBed(true, true);
        if (config.setTargetOnPlayer()) {
            mob.setTarget(player);
        }
        mob.playAmbientSound();
        if (config.announce()) {
            player.sendOverlayMessage(Component.translatableWithFallback(
                    "message.verseplus.night_intrusion", "A monster found you in your sleep!"
            ));
            level.playSound(null, player.blockPosition(), SoundEvents.AMBIENT_CAVE.value(), SoundSource.HOSTILE, 0.7F, 1.0F);
        }
        return true;
    }

    private static boolean hasSpawnLight(
            ServerLevel level, BlockPos pos, NightIntrusionConfig.Mode mode, RandomSource random
    ) {
        if (mode == NightIntrusionConfig.Mode.BIOME) {
            return Monster.isDarkEnoughToSpawn(level, pos, random);
        }
        return level.getBrightness(LightLayer.SKY, pos) <= random.nextInt(32)
                && (level.isThundering() ? level.getMaxLocalRawBrightness(pos, 10) : level.getMaxLocalRawBrightness(pos))
                <= random.nextInt(8);
    }

    static boolean fits(ServerLevel level, Mob mob, Vec3 pos) {
        AABB box = mob.getBoundingBox().move(pos.subtract(mob.position()));
        if (box.minY < level.getMinY() || box.maxY > level.getMaxY() + 1
                || !level.getWorldBorder().isWithinBounds(box) || !hasLoadedChunks(level, box)) {
            return false;
        }
        return level.noCollision(mob, box) && !level.containsAnyLiquid(box)
                && level.isUnobstructed(mob, Shapes.create(box));
    }

    private static boolean hasLoadedChunks(ServerLevel level, AABB box) {
        ChunkPos first = ChunkPos.containing(BlockPos.containing(box.minX, box.minY, box.minZ));
        ChunkPos last = ChunkPos.containing(BlockPos.containing(box.maxX, box.maxY, box.maxZ));
        return ChunkPos.rangeClosed(first, last)
                .allMatch(chunk -> level.getChunkSource().getChunkNow(chunk.x(), chunk.z()) != null);
    }
}
