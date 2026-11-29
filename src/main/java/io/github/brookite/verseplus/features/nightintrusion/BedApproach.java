package io.github.brookite.verseplus.features.nightintrusion;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.PathNavigationRegion;
import net.minecraft.world.level.block.AbstractBedBlock;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.pathfinder.PathFinder;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

final class BedApproach {
    private final ServerLevel level;
    private final Vec3 sleeperPosition;
    private final BlockPos head;
    private final BlockPos foot;
    private final AABB wakeBox;
    private final PathNavigationRegion region;
    private final PathFinder finder;
    private final float range;
    private final double tolerance;

    static BedApproach create(ServerLevel level, ServerPlayer player, BlockPos bed, NightIntrusionConfig config) {
        var state = level.getBlockState(bed);
        if (!(state.getBlock() instanceof AbstractBedBlock)) {
            return null;
        }
        Direction facing = state.getValue(AbstractBedBlock.FACING);
        BlockPos head = state.getValue(AbstractBedBlock.PART) == BedPart.HEAD ? bed : bed.relative(facing);
        return new BedApproach(level, player, head, facing, config.pathRange(), config.reachTolerance());
    }

    private BedApproach(ServerLevel level, ServerPlayer player, BlockPos head, Direction facing, float range, double tolerance) {
        this.level = level;
        this.sleeperPosition = player.position();
        this.head = head;
        this.foot = head.relative(facing.getOpposite());
        this.range = range;
        this.tolerance = tolerance;
        int padding = Mth.ceil(range) + 8;
        this.region = new PathNavigationRegion(
                level, head.offset(-padding, -padding, -padding), head.offset(padding, padding, padding)
        );
        this.wakeBox = AbstractBedBlock.findStandUpPosition(EntityTypes.PLAYER, region, head, facing, player.getYRot())
                .map(EntityTypes.PLAYER::getSpawnAABB)
                .orElseGet(() -> EntityTypes.PLAYER.getSpawnAABB(Vec3.atBottomCenterOf(head.above())));
        var evaluator = new WalkNodeEvaluator();
        // In this version canPassDoors also controls open doors. Opening closed doors is separate.
        evaluator.setCanPassDoors(true);
        evaluator.setCanOpenDoors(false);
        evaluator.setCanFloat(false);
        this.finder = new PathFinder(evaluator, Mth.floor(range * 16));
    }

    boolean canReach(Mob mob) {
        mob.setOnGround(true);
        try {
            var path = finder.findPath(region, mob, Set.of(head), range, 1, 1.0F);
            if (path == null || !path.canReach() || path.getNodeCount() <= 1) {
                return false;
            }
            var end = path.getEndNode();
            return Math.abs(end.x + 0.5 - sleeperPosition.x) < tolerance
                    && Math.abs(end.y - sleeperPosition.y) < tolerance
                    && Math.abs(end.z + 0.5 - sleeperPosition.z) < tolerance;
        } finally {
            mob.setOnGround(false);
        }
    }

    Vec3 findPlacement(Mob mob, Vec3 origin) {
        Set<BlockPos> candidates = new LinkedHashSet<>();
        for (BlockPos half : List.of(head, foot)) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    candidates.add(half.offset(dx, 0, dz));
                }
            }
        }
        for (BlockPos candidate : candidates) {
            BlockPos floor = candidate.below();
            Vec3 position = Vec3.atBottomCenterOf(candidate);
            AABB spawnBox = mob.getBoundingBox().move(position.subtract(mob.position()));
            if (!spawnBox.intersects(wakeBox)
                    && region.getBlockState(floor).isFaceSturdy(region, floor, Direction.UP)
                    && IntruderSearch.fits(level, mob, position)) {
                return position;
            }
        }
        return origin;
    }
}
