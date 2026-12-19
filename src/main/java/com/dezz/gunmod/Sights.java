package com.dezz.gunmod;

import net.minecraft.client.gui.GuiGraphics;

/** Aim-down-sights picture: a different sight/scope per gun, tinted to match the equipped skin. */
public final class Sights {
    private Sights() {}

    //                                        Gunmetal  Frostbite Crimson   Gilded    Void      Toxic     Inferno   Neon      Ember     Signature
    private static final int[] SKIN_COLOR = {0xFFFFFF, 0x5CE1FF, 0xFF3030, 0xFFD23C, 0xB46CFF, 0x4CFF4C, 0xFF7A1C, 0x3CFFE0, 0xFF5A00, 0xFF2AD4};

    public static int color(int skin) { return 0xFF000000 | SKIN_COLOR[Math.max(0, Math.min(skin, SKIN_COLOR.length - 1))]; }

    private static void ring(GuiGraphics g, int cx, int cy, int r, int c) {
        for (int deg = 0; deg < 360; deg += 4) {
            int x = cx + (int) Math.round(Math.cos(Math.toRadians(deg)) * r);
            int y = cy + (int) Math.round(Math.sin(Math.toRadians(deg)) * r);
            g.fill(x, y, x + 1, y + 1, c);
        }
    }

    private static void window(GuiGraphics g, int cx, int cy, int r, int w, int h) {   // black everywhere outside a square window
        g.fill(0, 0, Math.max(0, cx - r), h, 0xFF000000);
        g.fill(cx + r, 0, w, h, 0xFF000000);
        g.fill(cx - r, 0, cx + r, cy - r, 0xFF000000);
        g.fill(cx - r, cy + r, cx + r, h, 0xFF000000);
    }

    public static void draw(GuiGraphics g, GunType t, int skin, int cx, int cy, int w, int h) {
        int c = color(skin);
        switch (t) {
            case LONGSHOT -> {                                   // full scope: mil-dot reticle
                int r = h * 2 / 5;
                window(g, cx, cy, r, w, h);
                g.fill(cx - r, cy, cx + r, cy + 1, 0xFF000000);
                g.fill(cx, cy - r, cx + 1, cy + r, 0xFF000000);
                for (int i = 8; i < r; i += 8) {                  // mil dots
                    g.fill(cx + i, cy - 1, cx + i + 2, cy + 2, c); g.fill(cx - i - 2, cy - 1, cx - i, cy + 2, c);
                    g.fill(cx - 1, cy + i, cx + 2, cy + i + 2, c); g.fill(cx - 1, cy - i - 2, cx + 2, cy - i, c);
                }
                g.fill(cx - 1, cy - 1, cx + 2, cy + 2, c);
            }
            case ANVIL -> {                                      // ACOG-style: small window, chevron reticle
                int r = h / 3;
                window(g, cx, cy, r, w, h);
                for (int i = 0; i < 10; i++) {                    // inverted V
                    g.fill(cx - i - 1, cy + i, cx - i, cy + i + 1, c);
                    g.fill(cx + i, cy + i, cx + i + 1, cy + i + 1, c);
                }
                g.fill(cx - 1, cy + 12, cx + 1, cy + r - 4, c);
                g.fill(cx - r + 6, cy, cx - 10, cy + 1, c); g.fill(cx + 10, cy, cx + r - 6, cy + 1, c);
            }
            case VANGUARD -> { ring(g, cx, cy, 9, c); g.fill(cx - 1, cy - 1, cx + 1, cy + 1, c); }   // holo ring + dot
            case HORNET   -> { g.fill(cx - 2, cy - 2, cx + 2, cy + 2, c); g.fill(cx - 1, cy - 1, cx + 1, cy + 1, 0xFFFFFFFF); }  // red dot
            case BREAKER  -> { ring(g, cx, cy, 14, c & 0xB0FFFFFF); g.fill(cx - 1, cy - 1, cx + 2, cy + 2, c); }   // ghost ring + bead
            case HAMMERHEAD -> {                                  // ghost ring with post
                ring(g, cx, cy, 11, c & 0xB0FFFFFF);
                g.fill(cx - 1, cy - 4, cx + 1, cy + 8, c);
            }
            case SIDEKICK -> {                                    // classic 3-dot notch & post
                g.fill(cx - 9, cy - 3, cx - 6, cy + 5, c); g.fill(cx + 6, cy - 3, cx + 9, cy + 5, c);
                g.fill(cx - 1, cy - 4, cx + 1, cy + 4, c);
            }
        }
    }
}
