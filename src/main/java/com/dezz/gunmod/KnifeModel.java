package com.dezz.gunmod;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import software.bernie.geckolib.model.GeoModel;

public class KnifeModel extends GeoModel<KnifeItem> {
    public static ItemStack CURRENT = ItemStack.EMPTY;
    public static ResourceLocation tex() {
        int s = CURRENT.hasTag() ? Math.max(0, Math.min(4, CURRENT.getTag().getInt("CustomModelData"))) : 0;
        return new ResourceLocation(DezzGunmod.MODID, "textures/knife/s" + s + ".png");
    }
    @Override public ResourceLocation getModelResource(KnifeItem k) { return new ResourceLocation(DezzGunmod.MODID, "geo/" + k.type.id + ".geo.json"); }
    @Override public ResourceLocation getTextureResource(KnifeItem k) { return tex(); }
    @Override public ResourceLocation getAnimationResource(KnifeItem k) { return new ResourceLocation(DezzGunmod.MODID, "animations/" + k.type.id + ".animation.json"); }
}
