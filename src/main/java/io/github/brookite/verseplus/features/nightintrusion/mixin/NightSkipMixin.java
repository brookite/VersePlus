package io.github.brookite.verseplus.features.nightintrusion.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.brookite.verseplus.features.nightintrusion.NightIntrusion;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.SleepStatus;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

@Mixin(ServerLevel.class)
abstract class NightSkipMixin {
    @Unique
    private final NightIntrusion verseplus$nightIntrusion = new NightIntrusion();

    @WrapOperation(method = "tick", at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/server/players/SleepStatus;areEnoughDeepSleeping(ILjava/util/List;)Z"
    ))
    private boolean verseplus$checkNightIntrusion(
            SleepStatus status, int percentage, List<ServerPlayer> players, Operation<Boolean> original
    ) {
        return original.call(status, percentage, players)
                && verseplus$nightIntrusion.allowsNightSkip((ServerLevel) (Object) this, players);
    }
}
