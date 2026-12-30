package com.ssbleach.client;

import com.ssbleach.item.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

/** Picks the model for each piece of the robes. */
public final class RobeClient implements IClientItemExtensions {
    private static RobeModel robe, hakama, haori;

    /** Also runs after a resource reload, which makes the old parts stale. */
    static void bake(EntityRenderersEvent.AddLayers e) {
        EntityModelSet set = Minecraft.getInstance().getEntityModels();
        robe = new RobeModel(set.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR), RobeModel.Piece.ROBE);
        hakama = new RobeModel(set.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR), RobeModel.Piece.HAKAMA);
        haori = new RobeModel(set.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR), RobeModel.Piece.HAORI);
    }

    @Override
    public HumanoidModel<?> getHumanoidArmorModel(LivingEntity who, ItemStack s, EquipmentSlot slot, HumanoidModel<?> original) {
        RobeModel m = s.is(ModItems.CAPTAINS_HAORI.get()) || s.is(ModItems.CLOAK_OF_THREADS.get()) ? haori : slot == EquipmentSlot.LEGS ? hakama : robe;
        if (m == null) {
            return original;
        }
        m.under = Shed.coat(who.getUUID());
        return m;
    }
}
