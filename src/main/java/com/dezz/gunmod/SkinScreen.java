package com.dezz.gunmod;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Pick a skin for the held gun, with a live preview. Opened with the "Skin Menu" key (default K). */
public class SkinScreen extends Screen {
    private final ItemStack held;
    private int selected;
    private final ItemStack preview;
    private final String[] names;

    public SkinScreen() {
        super(Component.literal("Choose Skin"));
        held = Minecraft.getInstance().player.getMainHandItem();
        names = held.getItem() instanceof KnifeItem ? KnifeItem.SKINS : GunItem.SKINS;
        selected = held.hasTag() ? held.getTag().getInt("CustomModelData") : 0;
        preview = held.copy();
        setPreview(selected);
    }

    private void setPreview(int skin) {
        selected = skin;
        preview.getOrCreateTag().putInt("CustomModelData", skin);
    }

    @Override
    protected void init() {
        int cols = 2, bw = 110, bh = 20, left = 10, top = 34;
        for (int i = 0; i < names.length; i++) {
            final int skin = i;
            addRenderableWidget(Button.builder(Component.literal(names[i]), b -> setPreview(skin))
                    .bounds(left + (i % cols) * (bw + 4), top + (i / cols) * (bh + 4), bw, bh).build());
        }
        int by = top + (names.length / cols) * (bh + 4) + 6;
        addRenderableWidget(Button.builder(Component.literal("Equip"), b -> {
            Net.CH.sendToServer(new Net.SetSkin(selected));
            onClose();
        }).bounds(left, by, bw, bh).build());
        addRenderableWidget(Button.builder(Component.literal("Cancel"), b -> onClose())
                .bounds(left + bw + 4, by, bw, bh).build());
    }

    @Override public boolean isPauseScreen() { return false; }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g);
        g.drawString(font, title, 10, 14, 0xFFFFFF);
        // big preview on the right (the item draws 16x16, so scale the pose up)
        int cx = width * 2 / 3 + 20, cy = height / 2;
        float s = Math.min(width / 3f, height / 1.6f) / 16f * 1.4f;
        g.pose().pushPose();
        g.pose().translate(cx, cy, 0);
        g.pose().scale(s, s, 1f);
        g.renderItem(preview, -8, -8);
        g.pose().popPose();
        g.drawCenteredString(font, names[selected], cx, height - 30, 0xFFFFFF);
        super.render(g, mx, my, pt);
    }
}
