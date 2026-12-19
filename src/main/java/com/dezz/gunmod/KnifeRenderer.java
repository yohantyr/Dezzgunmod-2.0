package com.dezz.gunmod;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import software.bernie.geckolib.renderer.GeoItemRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

public class KnifeRenderer extends GeoItemRenderer<KnifeItem> {
    public KnifeRenderer() { super(new KnifeModel()); addRenderLayer(new AutoGlowingGeoLayer<>(this)); }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext ctx, PoseStack ps, MultiBufferSource buf, int light, int overlay) {
        KnifeModel.CURRENT = stack;
        super.renderByItem(stack, ctx, ps, buf, light, overlay);
    }

    @Override public ResourceLocation getTextureLocation(KnifeItem k) { return KnifeModel.tex(); }
}
