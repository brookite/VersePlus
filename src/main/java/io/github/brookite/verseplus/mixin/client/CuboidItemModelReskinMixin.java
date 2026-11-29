package io.github.brookite.verseplus.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.brookite.verseplus.features.reskins.ItemReskin;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.renderer.item.CuboidItemModelWrapper;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.ItemQuads;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.data.AtlasIds;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.util.HashMap;
import java.util.Map;

@Mixin(CuboidItemModelWrapper.class)
abstract class CuboidItemModelReskinMixin {
    @Unique
    private Map<TextureAtlasSprite, ItemQuads> verseplus$reskinnedQuads;

    @WrapOperation(method = "update", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/client/renderer/item/ItemStackRenderState$LayerRenderState;setQuads(Lnet/minecraft/client/resources/model/geometry/ItemQuads;)V"))
    private void verseplus$applyReskin(ItemStackRenderState.LayerRenderState layer, ItemQuads quads,
                                     Operation<Void> original, @Local(argsOnly = true) ItemStack stack,
                                     @Local(argsOnly = true) ItemStackRenderState state) {
        ItemReskin reskin = ItemReskin.resolve(stack);
        if (reskin == null || quads.isEmpty()) {
            original.call(layer, quads);
            return;
        }

        TextureAtlas atlas = Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.ITEMS);
        TextureAtlasSprite sprite = atlas.getSprite(reskin.texture());
        if (sprite == atlas.missingSprite()) {
            original.call(layer, quads);
            return;
        }

        // Each baked model has its own cache and is replaced when resources reload.
        if (verseplus$reskinnedQuads == null) {
            verseplus$reskinnedQuads = new HashMap<>();
        }
        ItemQuads replacement = verseplus$reskinnedQuads.computeIfAbsent(sprite,
                texture -> verseplus$replaceBaseSprite(quads, texture));
        state.appendModelIdentityElement(sprite);
        if (sprite.isAnimated()) {
            state.setAnimated();
        }
        layer.setParticleMaterial(new Material.Baked(sprite, false));
        original.call(layer, replacement);
    }

    @Unique
    private static ItemQuads verseplus$replaceBaseSprite(ItemQuads quads, TextureAtlasSprite sprite) {
        TextureAtlasSprite base = quads.all().getFirst().materialInfo().sprite();
        // Block item layers must move together when switching from the block atlas to the item atlas.
        boolean switchAtlas = !base.atlasLocation().equals(sprite.atlasLocation());
        return ItemQuads.split(quads.all().stream()
                .map(quad -> switchAtlas || quad.materialInfo().sprite() == base
                        ? verseplus$replaceSprite(quad, sprite)
                        : quad)
                .toList());
    }

    @Unique
    private static BakedQuad verseplus$replaceSprite(BakedQuad quad, TextureAtlasSprite sprite) {
        BakedQuad.MaterialInfo original = quad.materialInfo();
        TextureAtlasSprite previous = original.sprite();
        if (previous == sprite) {
            return quad;
        }

        Material.Baked material = new Material.Baked(sprite, original.itemRenderType().hasBlending());
        BakedQuad.MaterialInfo replacement = BakedQuad.MaterialInfo.of(
                material, sprite.transparency(), original.tintIndex(), original.shadeDirectionOverride(),
                original.lightEmission());
        return new BakedQuad(quad.position0(), quad.position1(), quad.position2(), quad.position3(),
                verseplus$remapUv(quad.packedUV0(), previous, sprite),
                verseplus$remapUv(quad.packedUV1(), previous, sprite),
                verseplus$remapUv(quad.packedUV2(), previous, sprite),
                verseplus$remapUv(quad.packedUV3(), previous, sprite), quad.direction(), replacement);
    }

    @Unique
    private static long verseplus$remapUv(long packedUv, TextureAtlasSprite previous, TextureAtlasSprite sprite) {
        float u = (UVPair.unpackU(packedUv) - previous.getU0()) / (previous.getU1() - previous.getU0());
        float v = (UVPair.unpackV(packedUv) - previous.getV0()) / (previous.getV1() - previous.getV0());
        return UVPair.pack(sprite.getU(u), sprite.getV(v));
    }
}
