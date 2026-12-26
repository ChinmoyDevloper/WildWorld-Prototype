package com.wildworld.client;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.world.entity.EquipmentSlot;

/** Separate left sleeve and padded legs. Keep vanilla pivots, posing and equipment passes. */
public final class AuroraModels {
    private static final CubeDeformation OUTER = new CubeDeformation(1f);
    private static final CubeDeformation INNER = new CubeDeformation(0.5f);
    private static final net.minecraft.client.renderer.entity.ArmorModelSet<net.minecraft.client.model.geom.builders.MeshDefinition> MODELS = HumanoidModel.createArmorMeshSet(INNER, OUTER);

    public static final HumanoidModel<HumanoidRenderState> HOOD = bake(EquipmentSlot.HEAD);
    public static final HumanoidModel<HumanoidRenderState> CHEST = bake(EquipmentSlot.CHEST);
    public static final HumanoidModel<HumanoidRenderState> PANTS = bake(EquipmentSlot.LEGS);
    public static final HumanoidModel<HumanoidRenderState> BOOTS = bake(EquipmentSlot.FEET);

    private static HumanoidModel<HumanoidRenderState> bake(EquipmentSlot slot) {
        var root = MODELS.get(slot).getRoot();
        if (slot == EquipmentSlot.HEAD) {
            root.getChild("head").clearChild("hat");
            // Narrow fabric rim around the open Everest hood, outside the skin.
            var rim = CubeListBuilder.create();
            for (float x : new float[]{-5.65f, 4.65f})
                rim.texOffs(56,16).addBox(x,-6.7f,-5,1,6,1,new CubeDeformation(-.35f,.42f,0));
            rim.texOffs(56,24).addBox(-2.5f,.65f,-5,5,1,1,new CubeDeformation(.62f,-.35f,0));
            root.getChild("head").addOrReplaceChild("rim",rim,PartPose.ZERO);
        } else if (slot == EquipmentSlot.CHEST) {
            root.addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(32,0)
                    .addBox(-1,-2,-2,4,12,4,OUTER), PartPose.offset(5,2,0));
        } else {
            if (slot == EquipmentSlot.LEGS) root.clearChild("body");
            for (boolean left : new boolean[]{false,true}) {
                String name = left ? "left_leg" : "right_leg";
                root.clearChild(name);
                var leg = root.getChild(name);
                var cubes = CubeListBuilder.create().mirror(left);
                // One reference pixel per model unit, at quarter scale. Offset outwards
                // from each knee so the inner seams meet without overlapping faces.
                float x = left ? -7.5f : -12.5f;
                if (slot == EquipmentSlot.LEGS) {
                    cubes.texOffs(0,0).addBox(x,-1,-10,20,24,20,new CubeDeformation(0,1,0));
                    cubes.texOffs(84,0).addBox(left ? 5.5f : -14.5f,3,-11,7,13,12);
                } else {
                    cubes.texOffs(192,0).addBox(x,19,-6,20,32,12,new CubeDeformation(0,-3,5));
                }
                leg.addOrReplaceChild("aurora", cubes, PartPose.ZERO.withScale(0.25f));
            }
        }
        return new HumanoidModel<>(root.bake(slot==EquipmentSlot.CHEST || slot==EquipmentSlot.HEAD?64:256,slot==EquipmentSlot.CHEST || slot==EquipmentSlot.HEAD?32:128));
    }
}

