package io.github.brookite.verseplus.registries;

import io.github.brookite.verseplus.VersePlus;
import io.github.brookite.verseplus.features.reskins.ItemReskin;
import net.fabricmc.fabric.api.event.registry.FabricRegistryBuilder;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;

public final class RegisterReskins {
    public static final ResourceKey<Registry<ItemReskin>> KEY = ResourceKey.createRegistryKey(
            Identifier.fromNamespaceAndPath(VersePlus.MOD_ID, "reskin"));
    public static final Registry<ItemReskin> REGISTRY = FabricRegistryBuilder.create(KEY).buildAndRegister();
    public static final Identifier FIRE_AXE = Identifier.fromNamespaceAndPath(VersePlus.MOD_ID, "fire_axe");

    private RegisterReskins() {
    }

    public static void initialize() {
        Registry.register(REGISTRY, FIRE_AXE, new ItemReskin(
                Identifier.fromNamespaceAndPath(VersePlus.MOD_ID, "item/fire_axe"),
                Component.translatable("reskin.verseplus.fire_axe")));
    }
}
