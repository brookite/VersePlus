package io.github.brookite.verseplus.registries;

import io.github.brookite.verseplus.VersePlus;
import io.github.brookite.verseplus.features.containerlocks.KeyItem;
import io.github.brookite.verseplus.features.containerlocks.LockItem;
import io.github.brookite.verseplus.features.containerlocks.LockMaterial;
import io.github.brookite.verseplus.features.obsidianboat.ObsidianBoatEntity;
import io.github.brookite.verseplus.features.obsidianboat.ObsidianBoatItem;
import io.github.brookite.verseplus.features.wardenstaff.WardenStaffItem;
import io.github.brookite.verseplus.items.ChargedRareEnderPearlItem;
import io.github.brookite.verseplus.items.FireEnderPearlItem;
import io.github.brookite.verseplus.items.ShulkerBulletItem;
import io.github.brookite.verseplus.items.ThrowableFireballItem;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.dispenser.DispenseBehavior;
import net.minecraft.core.dispenser.DispenseBehaviorIds;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;

import java.util.List;
import java.util.function.Function;

public class RegisterItems {
    private static final ResourceKey<List<DispenseBehavior>> THROWABLE_FIREBALL_DISPENSE_BEHAVIOR =
            ResourceKey.create(Registries.DISPENSE_BEHAVIOR,
                    Identifier.fromNamespaceAndPath(VersePlus.MOD_ID, "throwable_fireball"));

    private static Item register(String name, Function<Item.Properties, Item> itemFactory, Item.Properties settings) {
        ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(VersePlus.MOD_ID, name));
        Item item = itemFactory.apply(settings.setId(itemKey));
        Registry.register(BuiltInRegistries.ITEM, itemKey, item);
        return item;
    }

    public static final Item THROWABLE_FIREBALL_ITEM = register("throwable_fireball_item",
            ThrowableFireballItem::new, new Item.Properties().useCooldown(3)
                    .delayedComponent(DataComponents.DISPENSE_BEHAVIOR, registries ->
                            registries.get(THROWABLE_FIREBALL_DISPENSE_BEHAVIOR)
                                    .orElseGet(() -> registries.getOrThrow(DispenseBehaviorIds.DEFAULT_PROJECTILE)))
    );
    public static final Item SHULKER_BULLET = register("shulker_bullet",
            ShulkerBulletItem::new, new Item.Properties().stacksTo(16));
    public static final Item FIRE_ENDER_PEARL_ITEM = register("fire_ender_pearl_item",
            FireEnderPearlItem::new,
            new Item.Properties().useCooldown(1).stacksTo(16).rarity(Rarity.RARE));
    public static final Item RARE_ENDER_PEARL_ITEM = register("rare_ender_pearl_item",
            EnderpearlItem::new,
            new Item.Properties().useCooldown(1).stacksTo(16).rarity(Rarity.EPIC));
    public static final Item CHARGED_RARE_ENDER_PEARL_ITEM = register("charged_rare_ender_pearl_item",
            ChargedRareEnderPearlItem::new,
            new Item.Properties().useCooldown(120).stacksTo(16).rarity(Rarity.EPIC));
    public static final Item FROSTED_ICE_ITEM = register("frosted_ice",
            properties -> new BlockItem(Blocks.FROSTED_ICE, properties),
            new Item.Properties());
    public static final Item WARDEN_HEART = register("warden_heart", Item::new,
            new Item.Properties().rarity(Rarity.RARE));
    public static final Item WARDEN_STAFF = register("warden_staff", WardenStaffItem::new,
            new Item.Properties()
                    .durability(64)
                    .enchantable(1)
                    .repairable(Items.ECHO_SHARD)
                    .rarity(Rarity.EPIC)
                    .useCooldown(5));
    public static final Item OBSIDIAN_BOAT_ITEM = register("obsidian_boat",
            properties -> new ObsidianBoatItem(RegisterEntities.OBSIDIAN_BOAT_ENTITY, properties),
            new Item.Properties()
                    .durability((int)ObsidianBoatEntity.MAX_TRAVEL_DISTANCE)
                    .rarity(Rarity.RARE)
                    .fireResistant());
    public static final Item COPPER_LOCK = register("copper_lock",
            properties -> new LockItem(LockMaterial.COPPER, properties),
            new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON));
    public static final Item IRON_LOCK = register("iron_lock",
            properties -> new LockItem(LockMaterial.IRON, properties),
            new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON));
    public static final Item GOLDEN_LOCK = register("golden_lock",
            properties -> new LockItem(LockMaterial.GOLD, properties),
            new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON));
    public static final Item COPPER_KEY = register("copper_key",
            properties -> new KeyItem(LockMaterial.COPPER, properties),
            new Item.Properties());
    public static final Item IRON_KEY = register("iron_key",
            properties -> new KeyItem(LockMaterial.IRON, properties),
            new Item.Properties());
    public static final Item GOLDEN_KEY = register("golden_key",
            properties -> new KeyItem(LockMaterial.GOLD, properties),
            new Item.Properties());

    public static void initialize() {
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.NATURAL_BLOCKS).register(entries ->
                entries.insertAfter(Items.ICE, RegisterItems.FROSTED_ICE_ITEM));
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.INGREDIENTS).register(entries ->
                entries.insertAfter(Items.FIRE_CHARGE, RegisterItems.THROWABLE_FIREBALL_ITEM));
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.COMBAT).register(entries ->
                entries.accept(RegisterItems.SHULKER_BULLET));
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.INGREDIENTS).register(entries ->
                entries.insertAfter(Items.ENDER_PEARL, RegisterItems.FIRE_ENDER_PEARL_ITEM));
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.INGREDIENTS).register(entries ->
                entries.insertAfter(RegisterItems.FIRE_ENDER_PEARL_ITEM, RegisterItems.RARE_ENDER_PEARL_ITEM));
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.INGREDIENTS).register(entries ->
                entries.insertAfter(RegisterItems.RARE_ENDER_PEARL_ITEM, RegisterItems.CHARGED_RARE_ENDER_PEARL_ITEM));
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.INGREDIENTS).register(entries ->
                entries.insertAfter(Items.ECHO_SHARD, RegisterItems.WARDEN_HEART));
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(entries ->
                entries.accept(RegisterItems.WARDEN_STAFF));
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(entries ->
                entries.insertAfter(Items.OAK_BOAT, RegisterItems.OBSIDIAN_BOAT_ITEM));
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(entries -> {
            entries.accept(COPPER_LOCK.getDefaultInstance());
            entries.accept(IRON_LOCK.getDefaultInstance());
            entries.accept(GOLDEN_LOCK.getDefaultInstance());
            entries.accept(COPPER_KEY.getDefaultInstance());
            entries.accept(IRON_KEY.getDefaultInstance());
            entries.accept(GOLDEN_KEY.getDefaultInstance());
        });
    }
}
