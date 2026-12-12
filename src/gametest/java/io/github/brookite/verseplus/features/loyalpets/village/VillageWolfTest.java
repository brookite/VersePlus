package io.github.brookite.verseplus.features.loyalpets.village;

import io.github.brookite.verseplus.features.loyalpets.ai.PetOwnerResolver;
import io.github.brookite.verseplus.features.loyalpets.data.LoyalPetAttachments;
import io.github.brookite.verseplus.features.loyalpets.village.VillageWolfSavedData.VillageKey;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;

public class VillageWolfTest {
    @GameTest(maxTicks = 200)
    public void villageSpawnsAtMostThreeWolvesThatReturnToTheirYards(GameTestHelper test) {
        var level = test.getLevel();
        BlockPos home = test.absolutePos(new BlockPos(3, 16, 3));
        BlockPos floorMin = home.offset(-10, -1, -10);
        BlockPos floorMax = home.offset(38, -1, 10);
        var chunks = ChunkPos.rangeClosed(ChunkPos.containing(floorMin), ChunkPos.containing(floorMax)).toList();
        var forcedChunks = chunks.stream().filter(chunk -> level.setChunkForced(chunk.x(), chunk.z(), true)).toList();
        for (BlockPos pos : BlockPos.betweenClosed(floorMin, floorMax)) {
            level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
        }
        var resident = test.spawn(EntityTypes.VILLAGER, new BlockPos(3, 16, 3));
        resident.setNoAi(true);
        VillageKey village = selectedVillage(level, home);

        test.startSequence().thenWaitUntil(() -> test.assertTrue(chunks.stream()
                        .allMatch(chunk -> level.isPositionEntityTicking(chunk.getMiddleBlockPosition(home.getY()))),
                "The yard and the return route should tick entities")).thenExecuteAfter(2, () -> {
            test.assertTrue(VillageWolfSpawner.trySpawn(level, village, resident, home), "A selected village should get a wolf");
            var yards = new AABB(home).inflate(12.0, 2.0, 12.0);
            var wolves = level.getEntitiesOfClass(Wolf.class, yards);
            test.assertValueEqual(wolves.size(), 1, "One village wolf should be spawned");
            Wolf wolf = wolves.getFirst();
            test.assertTrue(wolf.isTame() && wolf.isOwnedBy(resident), "The wolf should have the resident as its owner");
            test.assertTrue(PetOwnerResolver.resolveFollowTarget(wolf) == null, "The wolf should not follow its owner");
            assertPlayerCannotClaim(test, wolf);

            var output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
            test.assertTrue(wolf.save(output), "The wolf should be saved");
            test.assertTrue(VillageWolfSpawner.trySpawn(level, village, resident, home), "The second wolf should spawn");
            test.assertTrue(VillageWolfSpawner.trySpawn(level, village, resident, home), "The third wolf should spawn");
            test.assertFalse(VillageWolfSpawner.trySpawn(level, village, resident, home),
                    "The village should not get a fourth wolf");
            wolves = level.getEntitiesOfClass(Wolf.class, yards);
            test.assertValueEqual(wolves.size(), 3, "The village should have exactly three wolves");
            wolves.forEach(Wolf::discard);
            test.assertFalse(VillageWolfSpawner.trySpawn(level, village, resident, home),
                    "The village should not get replacement wolves after reaching its limit");

            Wolf restored = EntityTypes.WOLF.create(level, EntitySpawnReason.LOAD);
            restored.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), output.buildResult()));
            test.assertTrue(restored.isTame() && LoyalPetAttachments.isVillageWolf(restored),
                    "The collar state and village marker should survive reloading");
            test.assertValueEqual(restored.getOwnerReference(), wolf.getOwnerReference(), "The villager owner should survive reloading");
            test.assertValueEqual(restored.getHomePosition(), wolf.getHomePosition(), "The yard position should survive reloading");
            test.assertValueEqual(restored.getHomeRadius(), wolf.getHomeRadius(), "The yard radius should survive reloading");

            restored.snapTo(restored.getHomePosition().offset(restored.getHomeRadius() + 1, 0, 0), 0.0F, 0.0F);
            test.assertTrue(level.isPositionEntityTicking(restored.blockPosition()), "The wolf's starting chunk should tick entities");
            test.assertTrue(level.addFreshEntity(restored), "The reloaded wolf should be added to the level");
            test.assertFalse(restored.isWithinHome(), "The wolf should start beyond its home radius");
            test.succeedWhen(() -> {
                test.assertTrue(restored.isWithinHome(),
                        "The wolf should walk home from " + restored.blockPosition() + " to " + restored.getHomePosition()
                                + " (entity ticks: " + restored.tickCount + ")");
                forcedChunks.forEach(chunk -> level.setChunkForced(chunk.x(), chunk.z(), false));
            });
        });
    }

    @GameTest
    public void oldVillageSaveCountsItsFirstWolf(GameTestHelper test) {
        var village = new VillageKey(Identifier.withDefaultNamespace("village_plains"), new ChunkPos(5, 9));
        var entry = new CompoundTag();
        entry.putString("structure", village.structure().toString());
        entry.put("start_chunk", ChunkPos.CODEC.encodeStart(NbtOps.INSTANCE, village.startChunk()).getOrThrow());
        var entries = new ListTag();
        entries.add(entry);
        var oldSave = new CompoundTag();
        oldSave.put("spawned_villages", entries);

        var data = VillageWolfSavedData.CODEC.parse(NbtOps.INSTANCE, oldSave).getOrThrow();
        test.assertValueEqual(data.spawnCount(village), 1, "The old village entry should count as one wolf");
        data.recordSpawn(village);
        data.recordSpawn(village);
        var encoded = VillageWolfSavedData.CODEC.encodeStart(NbtOps.INSTANCE, data).getOrThrow();
        var restored = VillageWolfSavedData.CODEC.parse(NbtOps.INSTANCE, encoded).getOrThrow();
        test.assertValueEqual(restored.spawnCount(village), 3, "The wolf count should survive reloading");
        test.succeed();
    }

    private static void assertPlayerCannotClaim(GameTestHelper test, Wolf wolf) {
        var player = test.makeMockPlayer(GameType.SURVIVAL);
        var bones = new ItemStack(Items.BONE, 3);
        player.setItemInHand(InteractionHand.MAIN_HAND, bones);
        wolf.mobInteract(player, InteractionHand.MAIN_HAND);
        test.assertValueEqual(bones.getCount(), 3, "The wolf should not accept bones");

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BEEF));
        var result = UseEntityCallback.EVENT.invoker().interact(player, test.getLevel(), InteractionHand.MAIN_HAND, wolf, null);
        test.assertValueEqual(result, InteractionResult.PASS, "The food must not start bonding with the player");
        test.assertFalse(wolf.isOwnedBy(player), "The player should not become an owner");
    }

    private static VillageKey selectedVillage(ServerLevel level, BlockPos home) {
        Identifier structure = Identifier.fromNamespaceAndPath("verseplus_gametest", "village");
        VillageWolfSavedData data = VillageWolfSavedData.get(level);
        return ChunkPos.rangeClosed(ChunkPos.containing(home), 8)
                .map(chunk -> new VillageKey(structure, chunk))
                .filter(village -> VillageWolfSpawner.isSelectedVillage(level.getSeed(), village) && data.spawnCount(village) == 0)
                .findFirst().orElseThrow();
    }
}
