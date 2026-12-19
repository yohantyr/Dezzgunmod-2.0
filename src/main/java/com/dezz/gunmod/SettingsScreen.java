package com.dezz.gunmod;
import java.util.function.Function;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraftforge.common.ForgeConfigSpec;

public class SettingsScreen extends Screen {
    private static final String[] COLORS = {"White", "Green", "Red", "Cyan", "Yellow"};
    private int row;

    public SettingsScreen() { super(Component.literal("Gun Settings")); }

    private int x() { return width / 2 - 155 + (row % 2) * 160; }
    private int y() { return 32 + (row / 2) * 24; }

    private void toggle(String name, ForgeConfigSpec.BooleanValue v, String on, String off) {
        addRenderableWidget(CycleButton.booleanBuilder(Component.literal(on), Component.literal(off))
                .withInitialValue(v.get()).create(x(), y(), 150, 20, Component.literal(name), (b, val) -> v.set(val)));
        row++;
    }

    private void slider(String name, double min, double max, double now, Function<Double, String> set) {
        addRenderableWidget(new AbstractSliderButton(x(), y(), 150, 20, Component.empty(), (now - min) / (max - min)) {
            { updateMessage(); }
            @Override protected void updateMessage() {
                setMessage(Component.literal(name + ": " + set.apply(min + value * (max - min))));
            }
            @Override protected void applyValue() {}
        });
        row++;
    }

    @Override
    protected void init() {
        row = 0;
        toggle("Aim (ADS)", Settings.TOGGLE_ADS, "Tap", "Hold");
        toggle("Auto reload", Settings.AUTO_RELOAD, "On", "Off");
        toggle("Hit marker", Settings.HITMARKER, "On", "Off");
        toggle("Hit sound", Settings.HITSOUND, "On", "Off");
        toggle("Ammo counter", Settings.AMMO_HUD, "On", "Off");
        toggle("Slide", Settings.SLIDE, "On", "Off");
        toggle("Damage counter", Settings.DMG_COUNTER, "On", "Off");
        slider("ADS sensitivity", 0.1, 1.0, Settings.ADS_SENS.get(), d -> {
            Settings.ADS_SENS.set(d); return Math.round(d * 100) + "%"; });
        slider("Recoil", 0, 1, Settings.RECOIL.get(), d -> {
            Settings.RECOIL.set(d); return Math.round(d * 100) + "%"; });
        slider("Crosshair color", 0, 4, Settings.CROSS_COLOR.get(), d -> {
            int i = (int) Math.round(d); Settings.CROSS_COLOR.set(i); return COLORS[i]; });
        slider("Crosshair gap", 1, 10, Settings.CROSS_GAP.get(), d -> {
            int i = (int) Math.round(d); Settings.CROSS_GAP.set(i); return "" + i; });
        addRenderableWidget(Button.builder(Component.literal("Done"), b -> onClose())
                .bounds(width / 2 - 75, y() + 8, 150, 20).build());
    }

    @Override public void onClose() { Settings.SPEC.save(); super.onClose(); }
    @Override public boolean isPauseScreen() { return false; }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g);
        g.drawCenteredString(font, title, width / 2, 14, 0xFFFFFF);
        super.render(g, mx, my, pt);
    }
}
