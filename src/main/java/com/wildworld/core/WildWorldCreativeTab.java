package com.wildworld.core;

import com.wildworld.WildWorldMod;
import java.util.List;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.item.equipment.Equippable;

/**
 * Adds all 5 WildWorld Thermal Suits (20 pieces) directly to the Creative Mode
 * Combat tab (after Netherite Boots) and Search tab using vanilla iron armor
 * bases with WildWorld DataComponents for full Bedrock/Geyser compatibility.
 */
public final class WildWorldCreativeTab {
    private static final String COLD_LORE = "Protects against lethal Everest cold (1/4)";

    private WildWorldCreativeTab() {
    }

    public static void register() {
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.COMBAT).register(output ->
                output.insertAfter(Items.NETHERITE_BOOTS, createThermalSuitStacks())
        );
    }

    private static List<ItemStack> createThermalSuitStacks() {
        return List.of(
                // 1. Summit Yellow (3D puffy hood + headlamp + goggles + O2 mask)
                thermalPiece(Items.IRON_HELMET, "yellow_hardshell_hood", EquipmentSlot.HEAD, null, "Summit Yellow Hood"),
                thermalPiece(Items.IRON_CHESTPLATE, "yellow_hardshell_jacket", EquipmentSlot.CHEST, "yellow_hardshell_suit", "Summit Yellow Hardshell"),
                thermalPiece(Items.IRON_LEGGINGS, "yellow_hardshell_pants", EquipmentSlot.LEGS, "yellow_hardshell_suit", "Summit Yellow Snow Pants"),
                thermalPiece(Items.IRON_BOOTS, "yellow_hardshell_boots", EquipmentSlot.FEET, "yellow_hardshell_suit", "Summit Yellow Boots"),

                // 2. Rescue Red (3D puffy hood + headlamp + goggles + O2 mask)
                thermalPiece(Items.IRON_HELMET, "rescue_down_hood", EquipmentSlot.HEAD, null, "Rescue Down Hood"),
                thermalPiece(Items.IRON_CHESTPLATE, "rescue_down_jacket", EquipmentSlot.CHEST, "rescue_down_suit", "Rescue Down Jacket"),
                thermalPiece(Items.IRON_LEGGINGS, "rescue_down_pants", EquipmentSlot.LEGS, "rescue_down_suit", "Rescue Down Pants"),
                thermalPiece(Items.IRON_BOOTS, "rescue_down_boots", EquipmentSlot.FEET, "rescue_down_suit", "Rescue Down Boots"),

                // 3. Glacier White (3D puffy hood + headlamp + goggles + O2 mask)
                thermalPiece(Items.IRON_HELMET, "white_hardshell_hood", EquipmentSlot.HEAD, null, "Glacier White Hood"),
                thermalPiece(Items.IRON_CHESTPLATE, "white_hardshell_jacket", EquipmentSlot.CHEST, "white_hardshell_suit", "Glacier White Hardshell"),
                thermalPiece(Items.IRON_LEGGINGS, "white_hardshell_pants", EquipmentSlot.LEGS, "white_hardshell_suit", "Glacier White Snow Pants"),
                thermalPiece(Items.IRON_BOOTS, "white_hardshell_boots", EquipmentSlot.FEET, "white_hardshell_suit", "Glacier White Boots"),

                // 4. Alpine Stealth (3D puffy hood + headlamp + goggles + O2 mask)
                thermalPiece(Items.IRON_HELMET, "alpine_stealth_hood", EquipmentSlot.HEAD, null, "Alpine Stealth Hood"),
                thermalPiece(Items.IRON_CHESTPLATE, "alpine_stealth_puffer", EquipmentSlot.CHEST, "stealth_suit", "Alpine Stealth Puffer"),
                thermalPiece(Items.IRON_LEGGINGS, "alpine_stealth_pants", EquipmentSlot.LEGS, "stealth_suit", "Alpine Stealth Pants"),
                thermalPiece(Items.IRON_BOOTS, "alpine_stealth_boots", EquipmentSlot.FEET, "stealth_suit", "Alpine Stealth Boots"),

                // 5. Red Everest (original fur parka)
                thermalPiece(Items.IRON_HELMET, "everest_thermal_hood", EquipmentSlot.HEAD, "everest_suit", "Everest Thermal Hood"),
                thermalPiece(Items.IRON_CHESTPLATE, "everest_thermal_parka", EquipmentSlot.CHEST, "everest_suit", "Everest Thermal Parka"),
                thermalPiece(Items.IRON_LEGGINGS, "everest_snow_pants", EquipmentSlot.LEGS, "everest_suit", "Everest Snow Pants"),
                thermalPiece(Items.IRON_BOOTS, "everest_snow_boots", EquipmentSlot.FEET, "everest_suit", "Everest Snow Boots")
        );
    }

    private static ItemStack thermalPiece(
            Item baseItem,
            String modelPath,
            EquipmentSlot slot,
            String assetPath,
            String displayName
    ) {
        ItemStack stack = new ItemStack(baseItem);
        stack.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath(WildWorldMod.MOD_ID, modelPath));

        Equippable.Builder equippable = Equippable.builder(slot);
        if (assetPath != null) {
            equippable.setAsset(ResourceKey.create(
                    EquipmentAssets.ROOT_ID,
                    Identifier.fromNamespaceAndPath(WildWorldMod.MOD_ID, assetPath)
            ));
        }
        stack.set(DataComponents.EQUIPPABLE, equippable.build());
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(displayName));
        stack.set(DataComponents.LORE, new ItemLore(List.of(Component.literal(COLD_LORE))));

        CompoundTag tag = new CompoundTag();
        tag.putBoolean(EverestColdSystem.THERMAL_TAG, true);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        return stack;
    }
}
