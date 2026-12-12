package io.github.brookite.verseplus.mixin.client;

import io.github.brookite.verseplus.registries.RegisterBlocks;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.ShulkerBoxRenderer;
import net.minecraft.client.renderer.blockentity.state.ShulkerBoxRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ShulkerBoxRenderer.class)
abstract class ShulkerBoxRendererMixin {
    @Unique
    private static final RenderStateDataKey<SpriteId> verseplus$texture = RenderStateDataKey.create();

    @Unique
    private static final SpriteId verseplus$netheriteTexture = Sheets.SHULKER_MAPPER.apply(
            RegisterBlocks.NETHERITE_SHULKER_BOX_ID);

    @Inject(method = "extractRenderState(Lnet/minecraft/world/level/block/entity/ShulkerBoxBlockEntity;"
            + "Lnet/minecraft/client/renderer/blockentity/state/ShulkerBoxRenderState;F"
            + "Lnet/minecraft/world/phys/Vec3;"
            + "Lnet/minecraft/client/renderer/feature/ModelFeatureRenderer$CrumblingOverlay;)V", at = @At("TAIL"))
    private void verseplus$extractTexture(ShulkerBoxBlockEntity box, ShulkerBoxRenderState state, float partialTick,
            Vec3 cameraPosition, ModelFeatureRenderer.CrumblingOverlay overlay, CallbackInfo ci) {
        state.setData(verseplus$texture, box.getBlockState().is(RegisterBlocks.NETHERITE_SHULKER_BOX)
                ? verseplus$netheriteTexture : null);
    }

    @ModifyVariable(method = "submit(Lnet/minecraft/client/renderer/blockentity/state/ShulkerBoxRenderState;"
            + "Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;"
            + "Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V", at = @At("STORE"))
    private SpriteId verseplus$selectTexture(SpriteId original, ShulkerBoxRenderState state) {
        return state.getDataOrDefault(verseplus$texture, original);
    }
}
