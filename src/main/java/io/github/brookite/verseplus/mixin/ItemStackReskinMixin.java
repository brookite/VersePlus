package io.github.brookite.verseplus.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.brookite.verseplus.features.reskins.ItemReskin;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ItemStack.class)
abstract class ItemStackReskinMixin {
    @ModifyReturnValue(method = "getItemName", at = @At("RETURN"))
    private Component verseplus$reskinName(Component original) {
        ItemReskin reskin = ItemReskin.resolve((ItemStack) (Object) this);
        return reskin == null ? original : reskin.name();
    }
}
