package io.github.brookite.verseplus.features.nightintrusion;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractBedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class NightIntrusionTest {
    private static final BlockPos BED_HEAD = new BlockPos(5, 1, 4);
    private static final BlockPos DOOR = new BlockPos(2, 1, 4);
    private static final BlockPos ORIGIN = new BlockPos(1, 1, 4);
    // A single attempt at (1, 1, 4), using a zombie and the highest permitted light roll.
    private static final long APPROACH_SEED = 6266L;
    private static final NightIntrusionConfig SETTINGS = new NightIntrusionConfig(
            true, NightIntrusionConfig.Mode.TAGGED, 1, 5, 1, 8, 1.5, 1, 0,
            false, false, List.of(Level.OVERWORLD.identifier()), false
    );

    @GameTest(maxTicks = 60)
    public void closedDoorProtectsSleeperAndOpenDoorLetsIntruderThrough(GameTestHelper test) {
        buildBedroom(test);
        test.setTime(18_000);
        test.runAfterDelay(20, () -> {
            var level = test.getLevel();
            var sleeper = test.makeMockServerPlayerInLevel();
            try {
                BlockPos bed = test.absolutePos(BED_HEAD);
                test.assertTrue(level.getDifficulty() != Difficulty.PEACEFUL, "The test needs hostile mobs");
                test.assertTrue(sleeper.startSleeping(bed), "The player should start sleeping");
                Vec3 origin = Vec3.atBottomCenterOf(test.absolutePos(ORIGIN));
                var zombie = EntityTypes.ZOMBIE.create(level, EntitySpawnReason.EVENT);
                zombie.snapTo(origin);
                test.assertTrue(IntruderSearch.fits(level, zombie, origin), "The external origin should fit the zombie");
                int originLight = level.getMaxLocalRawBrightness(test.absolutePos(ORIGIN));
                test.assertTrue(originLight <= 7, "The external origin should be dark, got light " + originLight);
                test.assertFalse(BedApproach.create(level, sleeper, bed, SETTINGS).canReach(zombie),
                        "The zombie's path should stop at the closed door");
                test.assertFalse(IntruderSearch.tryWake(level, sleeper, SETTINGS, RandomSource.create(APPROACH_SEED)),
                        "A closed door must block the route to the bed");
                test.assertTrue(sleeper.isSleeping(), "A blocked route must leave the player asleep");
                test.assertEntityNotPresent(EntityTypes.ZOMBIE);

                setDoor(test, true);
                test.assertTrue(BedApproach.create(level, sleeper, bed, SETTINGS).canReach(zombie),
                        "The open door should complete the zombie's path");
                test.assertTrue(IntruderSearch.tryWake(level, sleeper, SETTINGS, RandomSource.create(APPROACH_SEED)),
                        "The same route should reach the bed through an open door");
                test.assertFalse(sleeper.isSleeping(), "A successful intrusion should wake the player");
                test.assertEntitiesPresent(EntityTypes.ZOMBIE, BED_HEAD, 1, 3);
                test.assertFalse(test.findOneEntity(EntityTypes.ZOMBIE).getBoundingBox().intersects(sleeper.getBoundingBox()),
                        "The intruder should leave the player's wake-up space clear");
                test.succeed();
            } finally {
                level.getServer().getPlayerList().remove(sleeper);
            }
        });
    }

    private static void buildBedroom(GameTestHelper test) {
        for (BlockPos pos : BlockPos.betweenClosed(0, 0, 0, 7, 0, 7)) {
            test.setBlock(pos, Blocks.STONE);
        }
        for (BlockPos pos : BlockPos.betweenClosed(2, 1, 2, 6, 3, 6)) {
            if (pos.getY() == 3 || pos.getX() == 2 || pos.getX() == 6 || pos.getZ() == 2 || pos.getZ() == 6) {
                test.setBlock(pos, Blocks.STONE);
            }
        }
        // Enclose the surrounding corridor so that its light is independent of the test server's clock.
        for (BlockPos pos : BlockPos.betweenClosed(0, 1, 0, 7, 4, 7)) {
            if (pos.getY() == 4 || pos.getX() == 0 || pos.getX() == 7 || pos.getZ() == 0 || pos.getZ() == 7) {
                test.setBlock(pos, Blocks.STONE);
            }
        }
        var bed = Blocks.BED.red().defaultBlockState().setValue(AbstractBedBlock.FACING, Direction.EAST);
        test.setBlock(BED_HEAD, bed.setValue(AbstractBedBlock.PART, BedPart.HEAD));
        test.setBlock(BED_HEAD.west(), bed.setValue(AbstractBedBlock.PART, BedPart.FOOT));
        setDoor(test, false);
    }

    private static void setDoor(GameTestHelper test, boolean open) {
        var door = Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.WEST)
                .setValue(DoorBlock.OPEN, open);
        test.setBlock(DOOR, door.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        test.setBlock(DOOR.above(), door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
    }
}
