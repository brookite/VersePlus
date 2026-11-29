package io.github.brookite.verseplus.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.brookite.verseplus.features.reskins.ItemReskin;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.layers.EquipmentLayerRenderer;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.ArrayList;
import java.util.List;

@Mixin(EquipmentLayerRenderer.class)
abstract class EquipmentLayerReskinMixin {
    @ModifyExpressionValue(method = "renderLayers(Lnet/minecraft/client/resources/model/EquipmentClientInfo$LayerType;"
            + "Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/client/model/Model;Ljava/lang/Object;"
            + "Lnet/minecraft/world/item/ItemStack;Lcom/mojang/blaze3d/vertex/PoseStack;"
            + "Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/resources/Identifier;II)I",
            at = @At(value = "INVOKE", target =
            "Lnet/minecraft/client/resources/model/EquipmentClientInfo;getLayers(Lnet/minecraft/client/resources/model/EquipmentClientInfo$LayerType;)Ljava/util/List;"))
    private List<EquipmentClientInfo.Layer> verseplus$reskinEquipment(List<EquipmentClientInfo.Layer> layers,
            @Local(argsOnly = true) EquipmentClientInfo.LayerType layerType, @Local(argsOnly = true) ItemStack stack) {
        ItemReskin reskin = ItemReskin.resolve(stack);
        if (reskin == null || reskin.equipmentTexture() == null || layers.isEmpty()) {
            return layers;
        }

        EquipmentClientInfo.Layer base = layers.getFirst();
        var replacement = new EquipmentClientInfo.Layer(reskin.equipmentTexture(), base.dyeable(), base.usePlayerTexture());
        if (Minecraft.getInstance().getResourceManager().getResource(replacement.getTextureLocation(layerType)).isEmpty()) {
            return layers;
        }

        // Keep the equipment asset and all of its additional layers for dye, trim and glint.
        var reskinned = new ArrayList<>(layers);
        reskinned.set(0, replacement);
        return reskinned;
    }
}
