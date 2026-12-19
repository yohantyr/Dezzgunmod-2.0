package com.dezz.gunmod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = DezzGunmod.MODID, value = Dist.CLIENT)
public final class ClientControls {
    public static final KeyMapping RELOAD = new KeyMapping("key.dezzgunmod.reload", GLFW.GLFW_KEY_R, "key.categories.dezzgunmod");
    public static final KeyMapping MENU = new KeyMapping("key.dezzgunmod.settings", GLFW.GLFW_KEY_O, "key.categories.dezzgunmod");
    public static final KeyMapping SKIN_MENU = new KeyMapping("key.dezzgunmod.skins", GLFW.GLFW_KEY_K, "key.categories.dezzgunmod");
    public static final KeyMapping INSPECT = new KeyMapping("key.dezzgunmod.inspect", GLFW.GLFW_KEY_V, "key.categories.dezzgunmod");
    public static boolean isAiming() { return aiming; }
    private static final int[] COLORS = {0xFFFFFFFF, 0xFF00FF66, 0xFFFF3030, 0xFF00E5FF, 0xFFFFEE00};
    private static boolean aiming, firing, useWasDown;
    private static Double savedSens;
    private static int hitTicks, autoWait;
    private static boolean hitKill, dmgHead;
    private static float dmgTotal;
    private static int dmgTicks;

    @Mod.EventBusSubscriber(modid = DezzGunmod.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class Keys {
        @SubscribeEvent
        public static void register(RegisterKeyMappingsEvent e) { e.register(RELOAD); e.register(MENU); e.register(INSPECT); e.register(SKIN_MENU); }
    }

    private static GunItem gun() {
        LocalPlayer p = Minecraft.getInstance().player;
        return p != null && p.getMainHandItem().getItem() instanceof GunItem g ? g : null;
    }

    /** Lets chests and other block entities still open while holding a gun. */
    private static boolean lookingAtContainer() {
        Minecraft mc = Minecraft.getInstance();
        return mc.hitResult instanceof BlockHitResult b && b.getType() == HitResult.Type.BLOCK
                && mc.level.getBlockEntity(b.getBlockPos()) != null;
    }

    @SubscribeEvent
    public static void cancelVanilla(InputEvent.InteractionKeyMappingTriggered e) {
        if (gun() != null && (e.isAttack() || e.isUseItem() && !lookingAtContainer())) {
            e.setCanceled(true);
            e.setSwingHand(false);
        }
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) { aim(false); firing = false; return; }
        while (MENU.consumeClick()) mc.setScreen(new SettingsScreen());
        while (SKIN_MENU.consumeClick()) if (gun() != null && mc.screen == null) mc.setScreen(new SkinScreen());
        boolean active = gun() != null && mc.screen == null;
        boolean use = mc.options.keyUse.isDown();
        if (!active || lookingAtContainer()) aim(false);
        else if (!Settings.TOGGLE_ADS.get()) aim(use);
        else if (use && !useWasDown) aim(!aiming);
        useWasDown = use;

        if (active && !aiming && mc.player.tickCount % 6 == 0 && mc.player.getMainHandItem().hasTag()
                && mc.player.getMainHandItem().getTag().getInt("CustomModelData") == SignatureFx.SKIN) {
            var look = mc.player.getLookAngle(); var pos = mc.player.getEyePosition().add(look.scale(0.9)).add(0, -0.35, 0);
            mc.level.addParticle(SignatureFx.main(gun().type), pos.x, pos.y, pos.z, 0, 0.01, 0);
        }
        boolean want = active && mc.options.keyAttack.isDown();
        if (want != firing) { firing = want; Net.CH.sendToServer(new Net.Fire(want)); }

        while (RELOAD.consumeClick()) if (active) Net.CH.sendToServer(new Net.Reload());
        if (autoWait > 0) autoWait--;
        if (active && Settings.AUTO_RELOAD.get() && autoWait == 0 && GunItem.getAmmo(mc.player.getMainHandItem()) == 0) {
            Net.CH.sendToServer(new Net.Reload());
            autoWait = 20;
        }
        if (hitTicks > 0) hitTicks--;
        if (dmgTicks > 0 && --dmgTicks == 0) dmgTotal = 0;
    }

    private static void aim(boolean on) {
        if (on == aiming) return;
        aiming = on;
        var sens = Minecraft.getInstance().options.sensitivity();
        if (on) { savedSens = sens.get(); sens.set(savedSens * Settings.ADS_SENS.get()); }
        else if (savedSens != null) { sens.set(savedSens); savedSens = null; }
    }

    private static double zoom(GunType t) {
        return switch (t) {
            case LONGSHOT -> 4.0;
            case VANGUARD, ANVIL -> 1.6;
            default -> 1.25;
        };
    }

    @SubscribeEvent
    public static void fov(ViewportEvent.ComputeFov e) {
        if (aiming && gun() != null && e.usedConfiguredFov()) e.setFOV(e.getFOV() / zoom(gun().type));
    }

    @SubscribeEvent
    public static void hand(RenderHandEvent e) {
        if (!aiming || gun() == null) return;
        if (e.getHand() == InteractionHand.OFF_HAND || gun().type == GunType.LONGSHOT) e.setCanceled(true);
        else e.getPoseStack().translate(-0.3, 0.08, 0);
    }

    public static void shot(float kick) {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null) return;
        float k = (float) (kick * Settings.RECOIL.get() * (aiming ? 0.6 : 1.0));
        p.setXRot(Math.max(-90f, p.getXRot() - k));
    }

    public static void hit(boolean kill, float dmg, boolean head) {
        dmgTotal = dmgTicks > 0 ? dmgTotal + dmg : dmg;   // pellets / burst hits add up while the counter is showing
        dmgHead = head;
        dmgTicks = 40;
        hitKill = kill || hitKill && hitTicks > 0;
        hitTicks = 6;
        if (Settings.HITSOUND.get())
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.ARROW_HIT_PLAYER, kill ? 0.7f : 1.4f));
    }

    @SubscribeEvent
    public static void hud(RenderGuiOverlayEvent.Pre e) {
        if (!e.getOverlay().id().equals(VanillaGuiOverlay.CROSSHAIR.id()) || gun() == null) return;
        e.setCanceled(true);
        Minecraft mc = Minecraft.getInstance();
        if (!mc.options.getCameraType().isFirstPerson()) return;
        GuiGraphics g = e.getGuiGraphics();
        int w = g.guiWidth(), h = g.guiHeight(), cx = w / 2, cy = h / 2;
        int c = COLORS[Settings.CROSS_COLOR.get()], gap = Settings.CROSS_GAP.get();
        if (aiming && gun().type == GunType.LONGSHOT) {          // scope
            int r = h * 2 / 5;
            g.fill(0, 0, cx - r, h, 0xFF000000);
            g.fill(cx + r, 0, w, h, 0xFF000000);
            g.fill(cx - r, 0, cx + r, cy - r, 0xFF000000);
            g.fill(cx - r, cy + r, cx + r, h, 0xFF000000);
            g.fill(cx - r, cy, cx + r, cy + 1, 0xFF000000);
            g.fill(cx, cy - r, cx + 1, cy + r, 0xFF000000);
        } else if (aiming) {
            g.fill(cx - 1, cy - 1, cx + 1, cy + 1, c);
        } else {
            g.fill(cx - gap - 5, cy, cx - gap, cy + 1, c);
            g.fill(cx + gap + 1, cy, cx + gap + 6, cy + 1, c);
            g.fill(cx, cy - gap - 5, cx + 1, cy - gap, c);
            g.fill(cx, cy + gap + 1, cx + 1, cy + gap + 6, c);
        }
        if (Settings.HITMARKER.get() && hitTicks > 0) {
            int hc = hitKill ? 0xFFFF2020 : 0xFFFFFFFF;
            for (int i = 3; i < 8; i++)
                for (int sx = -1; sx <= 1; sx += 2)
                    for (int sy = -1; sy <= 1; sy += 2) g.fill(cx + sx * i, cy + sy * i, cx + sx * i + 1, cy + sy * i + 1, hc);
        }
        if (Settings.DMG_COUNTER.get() && dmgTicks > 0) {
            String t = (dmgTotal == Math.floor(dmgTotal) ? String.valueOf((int) dmgTotal) : String.format("%.1f", dmgTotal));
            int col = hitKill ? 0xFFFF2020 : dmgHead ? 0xFFFFDD33 : 0xFFFFFFFF;
            int alpha = Math.min(255, dmgTicks * 12) << 24;
            g.drawString(mc.font, t, cx + 12, cy - 16 - (40 - dmgTicks) / 4, (col & 0xFFFFFF) | alpha, true);
        }
        if (Settings.AMMO_HUD.get()) {
            ItemStack s = mc.player.getMainHandItem();
            g.drawString(mc.font, GunItem.getAmmo(s) + " / " + gun().type.magSize, w - 70, h - 30, 0xFFFFFFFF);
        }
    }
}
