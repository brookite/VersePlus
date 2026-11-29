package io.github.brookite.verseplus.features.reskins;

import io.github.brookite.verseplus.registries.RegisterReskins;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import org.jspecify.annotations.Nullable;

/**
 * Cosmetic appearance of an item stack.
 *
 * @param texture sprite ID in the item atlas, such as `modid:item/example`
 * @param name display name, which may be translatable
 * @param equipmentTexture optional equipment texture ID relative to each equipment layer directory
 */
public record ItemReskin(Identifier texture, Component name, @Nullable Identifier equipmentTexture) {
    public static final String NBT_KEY = "verseplus:reskin";

    public ItemReskin(Identifier texture, Component name) {
        this(texture, name, null);
    }

    public static @Nullable ItemReskin resolve(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) {
            return null;
        }

        return data.copyTag().getString(NBT_KEY)
                .map(Identifier::tryParse)
                .map(RegisterReskins.REGISTRY::getValue)
                .orElse(null);
    }

    public static void apply(ItemStack stack, Identifier id) {
        if (RegisterReskins.REGISTRY.getValue(id) == null) {
            throw new IllegalArgumentException("Unknown item reskin: " + id);
        }
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putString(NBT_KEY, id.toString()));
    }

    public static void remove(ItemStack stack) {
        if (stack.has(DataComponents.CUSTOM_DATA)) {
            CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.remove(NBT_KEY));
        }
    }
}
