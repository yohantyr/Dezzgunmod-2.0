package com.dezz.gunmod;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Sprint, then tap crouch to slide. */
@Mod.EventBusSubscriber(modid = DezzGunmod.MODID, value = Dist.CLIENT)
public class SlideHandler {
    private static int cooldown, slideTicks;
    private static boolean wasShift;
    private static Vec3 slideDir = Vec3.ZERO;
    private static double speed;

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.START) return;
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null) return;
        boolean shift = Minecraft.getInstance().options.keyShift.isDown();
        if (cooldown > 0) cooldown--;

        if (Settings.SLIDE.get() && shift && !wasShift && p.isSprinting() && p.onGround() && cooldown == 0) {
            Vec3 look = p.getLookAngle();
            slideDir = new Vec3(look.x, 0, look.z).normalize();
            slideTicks = 14; speed = 0.55; cooldown = 40;
            PlayerAnims.play(p, "slide");
            p.level().playLocalSound(p.getX(), p.getY(), p.getZ(), ModSounds.SLIDE.get(),
                    net.minecraft.sounds.SoundSource.PLAYERS, 0.8f, 1f, false);
        }
        if (slideTicks > 0 && p.onGround()) {
            slideTicks--; speed *= 0.92;
            p.setDeltaMovement(slideDir.x * speed, p.getDeltaMovement().y, slideDir.z * speed);
        } else slideTicks = 0;
        wasShift = shift;
    }
}
