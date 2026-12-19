package com.dezz.gunmod;

import dev.kosmx.playerAnim.api.layered.IAnimation;
import dev.kosmx.playerAnim.api.layered.KeyframeAnimationPlayer;
import dev.kosmx.playerAnim.api.layered.ModifierLayer;
import dev.kosmx.playerAnim.core.data.AnimationFormat;
import dev.kosmx.playerAnim.core.data.KeyframeAnimation;
import dev.kosmx.playerAnim.core.util.Ease;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationAccess;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationFactory;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/**
 * Third-person / other-player animations, built on the playerAnimator library:
 * gun hold pose, shoot recoil, reload, slide and knife stab.
 * Animations are built in code (no JSON), values are arm/torso rotations in radians.
 */
public final class PlayerAnims {
    private static final ResourceLocation LAYER = new ResourceLocation(DezzGunmod.MODID, "main");
    private static final Map<String, KeyframeAnimation> ANIMS = new HashMap<>();
    private static final Map<UUID, Integer> BUSY = new HashMap<>();      // ticks left of a one-shot animation
    private static final Map<UUID, String> CURRENT = new HashMap<>();    // what we last started on that player
    private static final Map<UUID, Boolean> SWUNG = new HashMap<>();

    private PlayerAnims() {}

    @Mod.EventBusSubscriber(modid = DezzGunmod.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class Setup {
        @SubscribeEvent
        public static void setup(FMLClientSetupEvent e) {
            PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(LAYER, 1000, p -> new ModifierLayer<>());
            ANIMS.put("hold", hold(false));
            ANIMS.put("hold_aim", hold(true));
            ANIMS.put("shoot", shoot());
            ANIMS.put("reload", reload());
            ANIMS.put("slide", slide());
            ANIMS.put("stab", stab());
            ANIMS.put("knife_hold", knifeHold());
        }
    }

    // ---- building ------------------------------------------------------------------------------------
    private static KeyframeAnimation.AnimationBuilder base(int ticks, boolean loop) {
        KeyframeAnimation.AnimationBuilder b = new KeyframeAnimation.AnimationBuilder(AnimationFormat.JSON_EMOTECRAFT);
        b.beginTick = 0; b.endTick = ticks; b.stopTick = ticks; b.isLooped = loop; b.returnTick = 0;
        return b;
    }

    private static void rot(KeyframeAnimation.AnimationBuilder b, String part, int tick, float pitch, float yaw, float roll) {
        var p = b.getOrCreatePart(part);
        p.pitch.addKeyFrame(tick, pitch, Ease.INOUTSINE);
        p.yaw.addKeyFrame(tick, yaw, Ease.INOUTSINE);
        p.roll.addKeyFrame(tick, roll, Ease.INOUTSINE);
    }

    /** Both arms up on the gun; aim = tucked in tighter, head slightly down the sights. */
    private static KeyframeAnimation hold(boolean aim) {
        KeyframeAnimation.AnimationBuilder b = base(2, true);
        float up = aim ? -1.62f : -1.35f;
        rot(b, "rightArm", 0, up, aim ? -0.12f : -0.2f, 0f);
        rot(b, "leftArm", 0, up - 0.05f, aim ? 0.75f : 0.95f, 0f);
        b.fullyEnableParts();
        return b.build();
    }

    private static KeyframeAnimation shoot() {
        KeyframeAnimation.AnimationBuilder b = base(4, false);
        rot(b, "rightArm", 0, -1.35f, -0.2f, 0f);  rot(b, "leftArm", 0, -1.4f, 0.95f, 0f);
        rot(b, "rightArm", 1, -1.15f, -0.2f, 0f);  rot(b, "leftArm", 1, -1.2f, 0.95f, 0f);   // recoil kick
        rot(b, "torso", 1, -0.06f, 0f, 0f);
        rot(b, "rightArm", 4, -1.35f, -0.2f, 0f);  rot(b, "leftArm", 4, -1.4f, 0.95f, 0f);
        rot(b, "torso", 4, 0f, 0f, 0f);
        b.fullyEnableParts();
        return b.build();
    }

    private static KeyframeAnimation reload() {
        KeyframeAnimation.AnimationBuilder b = base(40, false);
        rot(b, "rightArm", 0, -1.35f, -0.2f, 0f);  rot(b, "leftArm", 0, -1.4f, 0.95f, 0f);
        rot(b, "rightArm", 8, -0.9f, 0.1f, 0f);    rot(b, "leftArm", 8, -0.5f, 0.5f, 0f);    // gun tilts, mag hand drops
        rot(b, "leftArm", 18, -0.2f, 0.4f, 0f);                                                // pull mag
        rot(b, "leftArm", 28, -0.7f, 0.6f, 0f);                                                // insert
        rot(b, "rightArm", 32, -1.0f, 0f, 0f);
        rot(b, "rightArm", 40, -1.35f, -0.2f, 0f); rot(b, "leftArm", 40, -1.4f, 0.95f, 0f);
        rot(b, "torso", 12, 0.12f, 0.15f, 0f);     rot(b, "torso", 40, 0f, 0f, 0f);
        b.fullyEnableParts();
        return b.build();
    }

    private static KeyframeAnimation slide() {
        KeyframeAnimation.AnimationBuilder b = base(16, false);
        for (int t : new int[]{0, 16}) { /* ease in/out of the lean */ }
        rot(b, "torso", 0, 0f, 0f, 0f);       rot(b, "torso", 3, -0.7f, 0f, 0f);  rot(b, "torso", 13, -0.7f, 0f, 0f); rot(b, "torso", 16, 0f, 0f, 0f);
        rot(b, "rightLeg", 3, -1.1f, 0f, 0f); rot(b, "rightLeg", 13, -1.1f, 0f, 0f); rot(b, "rightLeg", 16, 0f, 0f, 0f);
        rot(b, "leftLeg", 3, 0.1f, 0f, 0f);   rot(b, "leftLeg", 13, 0.1f, 0f, 0f);   rot(b, "leftLeg", 16, 0f, 0f, 0f);
        b.getOrCreatePart("torso").y.addKeyFrame(3, 0.45f, Ease.INOUTSINE);
        b.getOrCreatePart("torso").y.addKeyFrame(13, 0.45f, Ease.INOUTSINE);
        b.getOrCreatePart("torso").y.addKeyFrame(16, 0f, Ease.INOUTSINE);
        b.fullyEnableParts();
        return b.build();
    }

    private static KeyframeAnimation knifeHold() {
        KeyframeAnimation.AnimationBuilder b = base(2, true);
        rot(b, "rightArm", 0, -0.9f, -0.15f, 0f);
        b.fullyEnableParts();
        return b.build();
    }

    private static KeyframeAnimation stab() {
        KeyframeAnimation.AnimationBuilder b = base(8, false);
        rot(b, "rightArm", 0, -0.9f, -0.15f, 0f);
        rot(b, "rightArm", 2, -0.5f, -0.1f, 0f);     // wind up
        rot(b, "rightArm", 4, -1.6f, 0.1f, 0f);      // thrust
        rot(b, "torso", 4, -0.1f, 0.25f, 0f);
        rot(b, "rightArm", 8, -0.9f, -0.15f, 0f);    rot(b, "torso", 8, 0f, 0f, 0f);
        b.fullyEnableParts();
        return b.build();
    }

    // ---- playing -------------------------------------------------------------------------------------
    @SuppressWarnings("unchecked")
    private static ModifierLayer<IAnimation> layer(AbstractClientPlayer p) {
        return (ModifierLayer<IAnimation>) PlayerAnimationAccess.getPlayerAssociatedData(p).get(LAYER);
    }

    private static void start(AbstractClientPlayer p, String name) {
        KeyframeAnimation a = ANIMS.get(name);
        ModifierLayer<IAnimation> l = layer(p);
        if (a == null || l == null) return;
        l.setAnimation(new KeyframeAnimationPlayer(a));
        CURRENT.put(p.getUUID(), name);
    }

    /** One-shot animation (shoot / reload / slide / stab); the hold pose resumes afterwards. */
    public static void play(Player pl, String name) {
        if (!(pl instanceof AbstractClientPlayer p)) return;
        KeyframeAnimation a = ANIMS.get(name);
        if (a == null) return;
        start(p, name);
        BUSY.put(p.getUUID(), a.endTick + 1);
    }

    @Mod.EventBusSubscriber(modid = DezzGunmod.MODID, value = Dist.CLIENT)
    public static final class Ticker {
        @SubscribeEvent
        public static void tick(TickEvent.ClientTickEvent e) {
            if (e.phase != TickEvent.Phase.END) return;
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null || ANIMS.isEmpty()) return;
            for (AbstractClientPlayer p : mc.level.players()) {
                UUID id = p.getUUID();
                boolean gun = p.getMainHandItem().getItem() instanceof GunItem;
                boolean knife = p.getMainHandItem().getItem() instanceof KnifeItem;

                // knife swing -> stab (rising edge of the vanilla swing)
                boolean sw = p.swinging;
                if (knife && sw && !SWUNG.getOrDefault(id, false)) play(p, "stab");
                SWUNG.put(id, sw);

                int busy = BUSY.getOrDefault(id, 0);
                if (busy > 0) { BUSY.put(id, busy - 1); continue; }

                String want = gun ? (p == mc.player && ClientControls.isAiming() ? "hold_aim" : "hold")
                        : knife ? "knife_hold" : null;
                String cur = CURRENT.get(id);
                if (want == null) {
                    if (cur != null) { ModifierLayer<IAnimation> l = layer(p); if (l != null) l.setAnimation(null); CURRENT.remove(id); }
                } else if (!want.equals(cur)) start(p, want);
            }
        }
    }
}
