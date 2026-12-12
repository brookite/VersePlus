package io.github.brookite.verseplus.blocks;

import io.github.brookite.verseplus.features.containerlocks.ContainerLockComponents;
import io.github.brookite.verseplus.features.containerlocks.LockData;
import io.github.brookite.verseplus.features.containerlocks.LockMaterial;
import io.github.brookite.verseplus.registries.RegisterBlocks;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.UUID;

public class NetheriteShulkerBoxTest {
    @GameTest
    public void preservesShulkerDataThroughSmithingAndBlockDrops(GameTestHelper test) {
        var level = test.getLevel();
        var player = test.makeMockServerPlayer(GameType.SURVIVAL);
        var table = new BlockPos(1, 1, 1);
        test.setBlock(table, Blocks.SMITHING_TABLE);
        var menu = new SmithingMenu(0, player.getInventory(), ContainerLevelAccess.create(level, test.absolutePos(table)));
        var box = new ItemStack(Items.DYED_SHULKER_BOX.blue());
        var contents = ItemContainerContents.fromItems(List.of(new ItemStack(Items.DIAMOND, 3)));
        var name = Component.literal("Test supplies");
        var lock = new LockData(LockMaterial.IRON, UUID.randomUUID(), true, false);
        box.set(DataComponents.CONTAINER, contents);
        box.set(DataComponents.CUSTOM_NAME, name);
        box.set(ContainerLockComponents.LOCK_DATA, lock);
        menu.getSlot(0).set(new ItemStack(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE));
        menu.getSlot(1).set(box);
        menu.getSlot(2).set(new ItemStack(Items.NETHERITE_INGOT));

        var result = menu.getSlot(3).getItem().copy();
        var upgraded = RegisterBlocks.NETHERITE_SHULKER_BOX.asItem();
        test.assertTrue(result.is(upgraded), "The smithing menu should upgrade a dyed shulker box");
        test.assertValueEqual(result.get(DataComponents.CONTAINER), contents, "Upgraded contents");
        test.assertValueEqual(result.get(DataComponents.CUSTOM_NAME), name, "Upgraded name");
        test.assertValueEqual(result.get(ContainerLockComponents.LOCK_DATA), lock, "Upgraded lock");
        test.assertFalse(result.canBeHurtBy(level.damageSources().lava()), "The dropped item should resist lava");

        var support = new BlockPos(2, 1, 1);
        var pos = support.above();
        test.setBlock(support, Blocks.STONE);
        player.setItemInHand(InteractionHand.MAIN_HAND, result);
        var hit = new BlockHitResult(Vec3.atBottomCenterOf(test.absolutePos(pos)), Direction.UP,
                test.absolutePos(support), false);
        result.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
        test.assertBlockPresent(RegisterBlocks.NETHERITE_SHULKER_BOX, pos);
        var blockEntity = test.getBlockEntity(pos, ShulkerBoxBlockEntity.class);
        test.assertTrue(blockEntity.getType().isValid(blockEntity.getBlockState()), "The box should support its block entity");
        test.assertTrue(blockEntity.getItem(0).is(Items.DIAMOND) && blockEntity.getItem(0).count() == 3,
                "The placed box should contain its upgraded inventory");

        level.destroyBlock(test.absolutePos(pos), true);
        var drops = test.getEntities(EntityTypes.ITEM, pos, 1);
        test.assertValueEqual(drops.size(), 1, "Dropped box count");
        var drop = drops.getFirst().getItem();
        test.assertTrue(drop.is(upgraded), "Breaking the box should drop the upgraded item");
        test.assertValueEqual(drop.get(DataComponents.CONTAINER), contents, "Dropped contents");
        test.assertValueEqual(drop.get(DataComponents.CUSTOM_NAME), name, "Dropped name");
        test.assertValueEqual(drop.get(ContainerLockComponents.LOCK_DATA), lock, "Dropped lock");
        test.succeed();
    }
}
