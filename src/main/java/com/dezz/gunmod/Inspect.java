package com.dezz.gunmod;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Procedural inspect animation. Every gun x skin and knife x skin gets its own choreography:
 * the weapon type picks the base move, the skin seeds spin direction, turn count, wobble, easing, tilt and length.
 */
@Mod.EventBusSubscriber(modid = DezzGunmod.MODID, value = Dist.CLIENT)
public final class Inspect {
    // axis (0 pitch flip, 1 yaw turn, 2 roll), turns (0 = slow showcase tilt), forward thrust, hop
    private static final double[][] GUN = {
        {1, 1, 0, 0}, {2, 2, 0, 0}, {1, 0, 0, .05}, {0, 1, 0, 0}, {1, 2, 0, 0}, {2, 1, 0, .04}, {0, 2, 0, 0}};
    private static final double[][] KNIFE = {
        {0, 1, 0, 0}, {2, 3, 0, 0}, {0, 2, 0, .05}, {1, 0, -.3, 0}, {2, 2, 0, .08}};

    private static final class Pose {
        int axis, axis2, ease, dur, skin; boolean knife, sig;
        double sign, turns, amp, amp2, cycles, thrust, hop; double[] tilt = new double[3];
        ParticleOptions fx;
    }
    private static Pose pose;
    private static int age, slot;

    private static Pose make(boolean knife, int idx, int skin, GunType gt) {
        double[][] t = knife ? KNIFE : GUN;
        double[] b = t[idx % t.length];
        Random r = new Random((knife ? 7777L : 1000L) * (idx + 3) + skin * 7919L);
        Pose p = new Pose();
        p.knife = knife; p.skin = skin; p.axis = (int) b[0]; p.thrust = b[2]; p.hop = b[3];
        p.sign = r.nextBoolean() ? 1 : -1;
        p.turns = b[1] == 0 ? 0 : Math.max(1, (int) Math.round(b[1]) + r.nextInt(3) - 1);
        p.axis2 = (p.axis + 1 + r.nextInt(2)) % 3;
        p.amp = 120 + r.nextInt(80);
        p.amp2 = 10 + r.nextInt(40);
        p.cycles = 1 + r.nextInt(2);
        p.ease = r.nextInt(3);
        p.sig = !knife && skin == SignatureFx.SKIN;
        p.dur = 50 + r.nextInt(30) + (p.sig ? 20 : 0);
        for (int i = 0; i < 3; i++) p.tilt[i] = r.nextInt(51) - 25;
        if (p.sig) p.fx = SignatureFx.main(gt);
        else if (knife && skin > 0) p.fx = ParticleTypes.CRIT;
        return p;
    }

    private static double smooth(double a, double b, double x) {
        double v = Math.max(0, Math.min(1, (x - a) / (b - a)));
        return v * v * (3 - 2 * v);
    }

    private static double ease(int type, double w) {
        return switch (type) {
            case 0 -> w * w * (3 - 2 * w);
            case 1 -> w < .5 ? 4 * w * w * w : 1 - Math.pow(-2 * w + 2, 3) / 2;
            default -> { double c = 1.70158, v = w - 1; yield 1 + (c + 1) * v * v * v + c * v * v; }
        };
    }

    private static void play(SoundEvent s, float pitch) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(s, pitch, 0.7f));
    }

    public static boolean active() { return pose != null; }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) { pose = null; return; }
        ItemStack s = mc.player.getMainHandItem();
        boolean gun = s.getItem() instanceof GunItem, knife = s.getItem() instanceof KnifeItem;
        while (ClientControls.INSPECT.consumeClick()) {
            if (mc.screen != null || !(gun || knife) || ClientControls.isAiming()) continue;
            int skin = s.hasTag() ? s.getTag().getInt("CustomModelData") : 0;
            GunType gt = gun ? ((GunItem) s.getItem()).type : null;
            int idx = gun ? gt.ordinal() : ((KnifeItem) s.getItem()).type.ordinal();
            Net.CH.sendToServer(new Net.InspectReq());
            pose = make(knife, idx, skin, gt);
            age = 0; slot = mc.player.getInventory().selected;
            play(knife ? SoundEvents.ARMOR_EQUIP_CHAIN : SoundEvents.ARMOR_EQUIP_IRON, 1.2f);
        }
        if (pose == null) return;
        if (!(gun || knife) || mc.screen != null || slot != mc.player.getInventory().selected || ClientControls.isAiming()
                || ClientControls.RELOAD.isDown() || mc.options.keyAttack.isDown()) { pose = null; return; }
        age++;
        if (age == pose.dur / 2) play(pose.knife ? SoundEvents.ARMOR_EQUIP_GOLD : SoundEvents.CHAIN_PLACE, 1.5f);
        if (pose.fx != null && age % 2 == 0) {
            Vec3 look = mc.player.getLookAngle(), right = look.cross(new Vec3(0, 1, 0)).normalize();
            int side = mc.options.mainHand().get() == HumanoidArm.RIGHT ? 1 : -1;
            Vec3 p = mc.player.getEyePosition().add(look.scale(0.8)).add(right.scale(0.3 * side)).add(0, -0.35, 0);
            mc.level.addParticle(pose.fx, p.x, p.y, p.z, 0, 0.02, 0);
        }
        if (age >= pose.dur) pose = null;
    }

    @SubscribeEvent
    public static void hand(RenderHandEvent e) {
        if (pose == null || e.getHand() != InteractionHand.MAIN_HAND) return;
        PoseStack ps = e.getPoseStack();
        int side = Minecraft.getInstance().options.mainHand().get() == HumanoidArm.RIGHT ? 1 : -1;
        double u = Math.min(1, (age + e.getPartialTick()) / pose.dur);
        double env = smooth(0, .15, u) * (1 - smooth(.85, 1, u));
        double w = Math.max(0, Math.min(1, (u - .15) / .7)), k = ease(pose.ease, w);
        double[] a = new double[3];
        if (pose.turns > 0) a[pose.axis] += pose.sign * pose.turns * 360 * k;
        else a[pose.axis] += pose.sign * pose.amp * Math.sin(Math.PI * k);
        a[pose.axis2] += pose.amp2 * Math.sin(w * Math.PI * 2 * pose.cycles);
        for (int i = 0; i < 3; i++) a[i] += pose.tilt[i] * env;
        ps.translate(-0.18 * side * env, 0.18 * env + pose.hop * Math.sin(Math.PI * w),
                0.2 * env + pose.thrust * Math.abs(Math.sin(w * Math.PI * 3)));
        double px = 0.56 * side, py = -0.52, pz = -0.72;
        ps.translate(px, py, pz);
        ps.mulPose(Axis.XP.rotationDegrees((float) a[0]));
        ps.mulPose(Axis.YP.rotationDegrees((float) a[1]));
        ps.mulPose(Axis.ZP.rotationDegrees((float) a[2]));
        ps.translate(-px, -py, -pz);
    }
}
