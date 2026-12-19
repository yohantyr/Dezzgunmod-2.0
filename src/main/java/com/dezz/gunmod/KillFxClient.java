package com.dezz.gunmod;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Screen flash, camera shake and kill banner for signature kills. */
@Mod.EventBusSubscriber(modid = DezzGunmod.MODID, value = Dist.CLIENT)
public final class KillFxClient {
    private static final int[] COL = {0x4FA3FF, 0xFFB81C, 0xC9A8FF, 0xFF2A2A, 0x2AE8D0, 0x8CFF2A, 0xFF9EC8};
    private static int flash, shake, banner, color;
    private static String text = "";

    public static void trigger(int gun) {
        GunType t = GunType.values()[Math.floorMod(gun, GunType.values().length)];
        if (true) return;   // screen flash / shake / banner disabled for all signature kills
        color = COL[Math.floorMod(gun, COL.length)];
        text = SignatureFx.name(t).toUpperCase();
        flash = 8; shake = 10; banner = 50;
    }

    public static void backstab() {
        // screen flash / shake / "BACKSTAB" banner removed (the kill itself, particles and sound are unchanged)
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        LocalPlayer p = Minecraft.getInstance().player;
        if (p != null && shake > 0) {
            p.setXRot(p.getXRot() + (float) (Math.random() - .5) * shake * .22f);
            p.setYRot(p.getYRot() + (float) (Math.random() - .5) * shake * .22f);
        }
        if (shake > 0) shake--;
        if (flash > 0) flash--;
        if (banner > 0) banner--;
    }

    @SubscribeEvent
    public static void hud(RenderGuiOverlayEvent.Post e) {
        if (!e.getOverlay().id().equals(VanillaGuiOverlay.HOTBAR.id())) return;
        GuiGraphics g = e.getGuiGraphics(); Minecraft mc = Minecraft.getInstance();
        int w = g.guiWidth(), h = g.guiHeight();
        if (flash > 0) g.fill(0, 0, w, h, (Math.min(110, flash * 14) << 24) | color);
        if (banner > 0) {
            int a = Math.min(255, banner * 12);
            if (a > 4) {
                g.pose().pushPose();
                g.pose().translate(w / 2f, h / 4f, 0);
                g.pose().scale(2f, 2f, 1f);
                g.drawCenteredString(mc.font, text, 0, 0, (a << 24) | color);
                g.pose().scale(.5f, .5f, 1f);
                g.drawCenteredString(mc.font, "E L I M I N A T E D", 0, 22, (a << 24) | 0xFFFFFF);
                g.pose().popPose();
            }
        }
    }
}
