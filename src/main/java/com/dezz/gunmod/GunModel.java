package com.dezz.gunmod;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import software.bernie.geckolib.model.GeoModel;

public class GunModel extends GeoModel<GunItem> {
    public static final int FRAMES = 4;
    public static ItemStack CURRENT = ItemStack.EMPTY;   // set by GunRenderer right before each draw

    public static int skin() { return CURRENT.hasTag() ? CURRENT.getTag().getInt("CustomModelData") : 0; }

    // ResourceLocations are cached: tex()/getModelResource() run every frame for every gun drawn
    private static final java.util.Map<String, ResourceLocation> CACHE = new java.util.HashMap<>();
    private static ResourceLocation rl(String path) {
        return CACHE.computeIfAbsent(path, k -> new ResourceLocation(DezzGunmod.MODID, k));
    }

    public static ResourceLocation tex(GunType t, int skin) {
        if (skin == SignatureFx.SKIN) {
            long time = Minecraft.getInstance().level != null ? Minecraft.getInstance().level.getGameTime() : 0;
            return rl("textures/gun/" + t.id + "_s9_f" + (int) ((time / 3) % FRAMES) + ".png");
        }
        return rl("textures/gun/" + t.id + "_s" + Math.max(0, Math.min(skin, 8)) + ".png");
    }
    @Override public ResourceLocation getModelResource(GunItem g) {
        return rl("geo/" + g.type.id + (skin() == SignatureFx.SKIN ? "_sig" : "") + ".geo.json");
    }
    @Override public ResourceLocation getTextureResource(GunItem g) { return tex(g.type, skin()); }
    @Override public ResourceLocation getAnimationResource(GunItem g) { return rl("animations/" + g.type.id + ".animation.json"); }
}
