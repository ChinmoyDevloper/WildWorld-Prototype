package com.wildworld.client.mixin;
import com.wildworld.client.AuroraModels;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(HumanoidArmorLayer.class)
abstract class AuroraArmorMixin {
    @Inject(method="getArmorModel", at=@At("HEAD"), cancellable=true)
    private void wildworldAurora(HumanoidRenderState state, EquipmentSlot slot,
            CallbackInfoReturnable<HumanoidModel<?>> result) {
        if (state.isBaby || state.entityType != EntityTypes.PLAYER) return;
        var stack = switch (slot) {
            case HEAD -> state.headEquipment;
            case CHEST -> state.chestEquipment;
            case LEGS -> state.legsEquipment;
            case FEET -> state.feetEquipment;
            default -> null;
        };
        if (stack == null || stack.isEmpty()) return;
        var equipment = stack.get(DataComponents.EQUIPPABLE);
        if (equipment == null || equipment.assetId().isEmpty()) return;
        var id = equipment.assetId().get().identifier();
        if (!id.getNamespace().equals("wildworld") || !id.getPath().endsWith("_suit")) return;
        switch(slot){
            case HEAD -> { if (id.getPath().equals("everest_suit")) result.setReturnValue(AuroraModels.HOOD); }
            case CHEST -> result.setReturnValue(AuroraModels.CHEST);
            case LEGS -> result.setReturnValue(AuroraModels.PANTS);
            case FEET -> result.setReturnValue(AuroraModels.BOOTS);
            default -> {}
        }
    }
}
