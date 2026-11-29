package io.github.brookite.verseplus.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ShulkerBullet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ShulkerBullet.class)
public class ShulkerBulletMixin {
    @WrapWithCondition(method = "checkDespawn", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/projectile/ShulkerBullet;discard()V"))
    private boolean despawnNonPlayerBulletsInPeaceful(ShulkerBullet bullet) {
        return !(bullet.getOwner() instanceof Player);
    }
}
