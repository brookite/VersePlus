package io.github.brookite.verseplus.features.reskins;

import io.github.brookite.verseplus.registries.RegisterReskins;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

public class ItemReskinTest {
    @GameTest
    public void toolsmithChestsCanDropEitherAxe(GameTestHelper test) {
        var level = test.getLevel();
        var table = level.getServer().reloadableRegistries().getLootTable(BuiltInLootTables.VILLAGE_TOOLSMITH);
        var params = new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(test.absolutePos(BlockPos.ZERO)))
                .create(LootContextParamSets.CHEST);
        var random = RandomSource.create(7);
        var fireAxe = RegisterReskins.REGISTRY.getValue(RegisterReskins.FIRE_AXE);
        boolean foundIronAxe = false;
        boolean foundFireAxe = false;
        boolean foundChestWithoutAxe = false;
        for (int roll = 0; roll < 256; roll++) {
            var axes = table.getRandomItems(params, random).stream().filter(stack -> stack.is(Items.IRON_AXE)).toList();
            test.assertTrue(axes.size() <= 1, "A toolsmith chest should roll at most one axe");
            if (axes.isEmpty()) {
                foundChestWithoutAxe = true;
                continue;
            }

            ItemStack axe = axes.getFirst();
            if (ItemStack.matches(axe, Items.IRON_AXE.getDefaultInstance())) {
                foundIronAxe = true;
            } else {
                test.assertTrue(fireAxe != null && ItemReskin.resolve(axe) == fireAxe,
                        "The cosmetic drop should resolve to the Fire Axe");
                ItemReskin.remove(axe);
                test.assertTrue(ItemStack.matches(axe, Items.IRON_AXE.getDefaultInstance()),
                        "The Fire Axe should differ from an iron axe only by the reskin ID");
                foundFireAxe = true;
            }
        }
        test.assertTrue(foundIronAxe && foundFireAxe && foundChestWithoutAxe,
                "Toolsmith chests should offer both axes as optional drops");
        test.succeed();
    }

    @GameTest
    public void reskinSurvivesNbtRoundTrip(GameTestHelper test) {
        ItemStack original = new ItemStack(Items.IRON_AXE);
        original.setDamageValue(32);
        CustomData.update(DataComponents.CUSTOM_DATA, original, tag -> tag.putInt("other_data", 7));
        ItemStack stack = original.copy();
        ItemReskin.apply(stack, RegisterReskins.FIRE_AXE);

        var ops = test.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE);
        var saved = ItemStack.CODEC.encodeStart(ops, stack).getOrThrow();
        ItemStack loaded = ItemStack.CODEC.parse(ops, saved).getOrThrow();
        var reskinTag = loaded.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        test.assertTrue(reskinTag.getStringOr("verseplus:reskin", "").equals("verseplus:fire_axe"),
                "Only the reskin ID should be stored under verseplus:reskin");
        test.assertTrue(loaded.getHoverName().equals(Component.translatable("reskin.verseplus.fire_axe")),
                "The stack should resolve its localized name from the registry");
        test.assertTrue(loaded.getDamageValue() == original.getDamageValue() && loaded.is(Items.IRON_AXE),
                "Applying a reskin should preserve the item and its damage");

        ItemReskin.remove(loaded);
        test.assertTrue(ItemStack.matches(original, loaded),
                "Removing the reskin should preserve the original item's components and other NBT");
        test.succeed();
    }

    @GameTest
    public void invalidIdsAndCustomNamesKeepVanillaNaming(GameTestHelper test) {
        ItemStack stack = new ItemStack(Items.IRON_AXE);
        Component originalName = stack.getHoverName();
        for (String id : new String[]{"verseplus:gilded_blade", "verseplus:gilded_leggings", "invalid reskin"}) {
            CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putString("verseplus:reskin", id));
            test.assertTrue(ItemReskin.resolve(stack) == null && stack.getHoverName().equals(originalName),
                    "An unknown or invalid ID should fall back to the original item");
        }

        ItemReskin.apply(stack, RegisterReskins.FIRE_AXE);
        Component customName = Component.literal("Anvil name");
        stack.set(DataComponents.CUSTOM_NAME, customName);
        test.assertTrue(stack.getHoverName().equals(customName), "An anvil name should override the reskin name");
        test.succeed();
    }
}
