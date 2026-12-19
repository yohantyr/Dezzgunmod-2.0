package com.dezz.gunmod;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;

/** Knife hit from behind = instant kill, whatever the victim's health, armor or absorption. */
@Mod.EventBusSubscriber(modid = DezzGunmod.MODID)
public final class Backstab {
    private static final double BEHIND = 0.0;           // 0 = anywhere behind the line across their shoulders (their whole back half)

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onHurt(LivingHurtEvent e) {
        if (!(e.getSource().getEntity() instanceof ServerPlayer p) || e.getSource().getDirectEntity() != p) return;
        if (!(p.getMainHandItem().getItem() instanceof KnifeItem)) return;
        LivingEntity v = e.getEntity();
        if (v == p || !isBehind(p, v)) return;
        e.setAmount(1_000_000f);                         // far above health + absorption
        if (p.level() instanceof ServerLevel l) {
            Vec3 c = v.position().add(0, v.getBbHeight() * 0.6, 0);
            l.sendParticles(new DustParticleOptions(new Vector3f(0.8f, 0f, 0.05f), 1.4f), c.x, c.y, c.z, 45, 0.35, 0.5, 0.35, 0.05);
            l.sendParticles(ParticleTypes.CRIT, c.x, c.y, c.z, 30, 0.4, 0.5, 0.4, 0.4);
            l.playSound(null, v.getX(), v.getY(), v.getZ(), SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 1.4f, 0.7f);
            l.playSound(null, v.getX(), v.getY(), v.getZ(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.5f, 1.6f);
        }
        Net.toClient(p, new Net.Backstab());
    }

    static boolean isBehind(LivingEntity attacker, LivingEntity victim) {
        Vec3 vFace = Vec3.directionFromRotation(0, victim.getYHeadRot());
        Vec3 toAttacker = new Vec3(attacker.getX() - victim.getX(), 0, attacker.getZ() - victim.getZ());
        if (toAttacker.lengthSqr() < 1.0E-4) return true;
        toAttacker = toAttacker.normalize();
        return toAttacker.dot(vFace) < BEHIND;
    }
}
