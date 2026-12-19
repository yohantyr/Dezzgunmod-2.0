package com.dezz.gunmod;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Per-gun tracer, muzzle, impact and multi-stage kill effects for the signature skins (CustomModelData 9). */
public final class SignatureFx {
    public static final int SKIN = 9;

    public static String name(GunType t) {
        return switch (t) {
            case VANGUARD -> "Stormbreaker";
            case HORNET -> "Royal Swarm";
            case LONGSHOT -> "Celestial";
            case BREAKER -> "Bloodmoon";
            case HAMMERHEAD -> "Abyssal Tide";
            case ANVIL -> "Meltdown";
            case SIDEKICK -> "Sakura";
        };
    }

    private static ParticleOptions dust(float r, float g, float b, float size) { return new DustParticleOptions(new Vector3f(r, g, b), size); }

    public static ParticleOptions main(GunType t) {
        return switch (t) {
            case VANGUARD -> ParticleTypes.ELECTRIC_SPARK;
            case HORNET -> dust(1f, 0.7f, 0.05f, 0.9f);
            case LONGSHOT -> ParticleTypes.END_ROD;
            case BREAKER -> dust(0.65f, 0f, 0.03f, 1.1f);
            case HAMMERHEAD -> dust(0.1f, 0.9f, 0.8f, 1.0f);
            case ANVIL -> dust(0.45f, 1f, 0.1f, 1.2f);
            case SIDEKICK -> ParticleTypes.CHERRY_LEAVES;
        };
    }

    private static ParticleOptions second(GunType t) {
        return switch (t) {
            case VANGUARD -> ParticleTypes.GLOW;
            case HORNET -> ParticleTypes.WAX_ON;
            case LONGSHOT -> ParticleTypes.FIREWORK;
            case BREAKER -> ParticleTypes.SOUL_FIRE_FLAME;
            case HAMMERHEAD -> ParticleTypes.BUBBLE_POP;
            case ANVIL -> ParticleTypes.SPORE_BLOSSOM_AIR;
            case SIDEKICK -> ParticleTypes.GLOW;
        };
    }

    private static void puff(ServerLevel l, ParticleOptions p, Vec3 v, int n, double spread, double speed) {
        l.sendParticles(p, v.x, v.y, v.z, n, spread, spread, spread, speed);
    }

    private static void burst(ServerLevel l, ParticleOptions p, Vec3 o, Vec3 dir, int n, double cone, double speed) {
        for (int i = 0; i < n; i++) {
            Vec3 d = dir.add((Math.random() - .5) * cone, (Math.random() - .5) * cone, (Math.random() - .5) * cone).normalize().scale(speed);
            l.sendParticles(p, o.x, o.y, o.z, 0, d.x, d.y, d.z, 1.0);   // count 0 = directional particle
        }
    }

    public static void muzzle(ServerLevel l, GunType t, Vec3 eye, Vec3 look) {
        Vec3 o = eye.add(look.scale(1.3)).add(0, -0.15, 0);
        burst(l, main(t), o, look, 14, 0.7, 0.35);
        burst(l, second(t), o, look, 6, 1.1, 0.2);
        puff(l, ParticleTypes.SMOKE, o, 2, 0.05, 0.02);
    }

    public static void tracer(ServerLevel l, GunType t, Vec3 eye, Vec3 dir, double dist) {
        if (t.pellets > 1) {
            for (double d = 2; d < dist; d += 3.5) puff(l, main(t), eye.add(dir.scale(d)).add(0, -0.1, 0), 1, 0.02, 0);
            return;
        }
        Vec3 right = dir.cross(new Vec3(0, 1, 0)).normalize();
        Vec3 up = right.cross(dir).normalize();
        int i = 0;
        for (double d = 2; d < dist; d += 0.7, i++) {          // double helix around the bullet path
            double a = d * 2.3;
            Vec3 base = eye.add(dir.scale(d)).add(0, -0.1, 0);
            Vec3 h1 = base.add(right.scale(Math.cos(a) * 0.16)).add(up.scale(Math.sin(a) * 0.16));
            puff(l, main(t), h1, 1, 0, 0);
            if (i % 2 == 0) puff(l, main(t), base.add(right.scale(-Math.cos(a) * 0.16)).add(up.scale(-Math.sin(a) * 0.16)), 1, 0, 0);
            if (i % 6 == 0) puff(l, second(t), base, 1, 0.03, 0.01);
        }
    }

    public static void impact(ServerLevel l, GunType t, Vec3 at) {
        puff(l, main(t), at, t.pellets > 1 ? 4 : 12, 0.14, 0.1);
        puff(l, second(t), at, 3, 0.1, 0.05);
    }

    private static void ring(ServerLevel l, ParticleOptions p, Vec3 c, double radius, int n) {
        for (int i = 0; i < n; i++) {
            double a = i * 2 * Math.PI / n;
            puff(l, p, c.add(Math.cos(a) * radius, 0, Math.sin(a) * radius), 1, 0, 0);
        }
    }

    private static void column(ServerLevel l, ParticleOptions p, Vec3 base, double h0, double h1, double step, int n, double spread) {
        for (double h = h0; h < h1; h += step) puff(l, p, base.add(0, h, 0), n, spread, 0.02);
    }

    public static void kill(ServerLevel l, GunType t, LivingEntity e) { kill(l, t, e, null); }

    public static void kill(ServerLevel l, GunType t, LivingEntity e, LivingEntity killer) {
        Vec3 feet = e.position().add(0, 0.1, 0);
        Vec3 mid = e.position().add(0, e.getBbHeight() / 2, 0);
        ParticleOptions m = main(t);
        l.playSound(null, e.getX(), e.getY(), e.getZ(), ModSounds.KILLS.get(t).get(), SoundSource.PLAYERS, 1.6f, 1f);
        if (killer instanceof ServerPlayer sp) Net.toClient(sp, new Net.KillFx(t.ordinal()));
        switch (t) {
            case VANGUARD -> {
                LightningBolt b = EntityType.LIGHTNING_BOLT.create(l);
                if (b != null) { b.moveTo(feet); b.setVisualOnly(true); l.addFreshEntity(b); }
                column(l, m, feet, 0, 8, 0.25, 4, 0.12);
                puff(l, ParticleTypes.FLASH, mid, 1, 0, 0);
                for (int w = 1; w <= 3; w++) { final int k = w; ServerTasks.after(k * 3, () -> ring(l, m, feet, k * 1.1, 28)); }
            }
            case HORNET -> {
                for (int i = 0; i < 12; i++) { final int k = i;
                    ServerTasks.after(k * 2 + 1, () -> { for (int s = 0; s < 3; s++) {
                        double a = k * 0.9 + s * 2.09; puff(l, m, feet.add(Math.cos(a) * 0.9, k * 0.16, Math.sin(a) * 0.9), 2, 0.04, 0); } }); }
                puff(l, ParticleTypes.WAX_ON, mid, 50, 0.7, 1.0);
                puff(l, ParticleTypes.FALLING_HONEY, mid.add(0, 1, 0), 25, 0.6, 0);
            }
            case LONGSHOT -> {
                column(l, ParticleTypes.END_ROD, feet, 0, 20, 0.3, 2, 0.04);
                puff(l, ParticleTypes.FIREWORK, mid, 70, 0.2, 0.3);
                ServerTasks.after(4, () -> puff(l, ParticleTypes.FIREWORK, feet.add(0, 14, 0), 90, 0.3, 0.45));
                for (int w = 1; w <= 3; w++) { final int k = w; ServerTasks.after(k * 3, () -> ring(l, ParticleTypes.END_ROD, mid, k * 1.0, 20)); }
            }
            case BREAKER -> {
                puff(l, ParticleTypes.EXPLOSION, mid, 1, 0, 0);
                puff(l, ParticleTypes.SOUL, mid, 25, 0.4, 0.06);
                for (int w = 0; w < 5; w++) { final int k = w; ServerTasks.after(k * 2 + 1, () -> ring(l, m, feet, 0.6 + k * 0.7, 30)); }
                ServerTasks.after(8, () -> puff(l, ParticleTypes.SOUL_FIRE_FLAME, mid, 40, 0.5, 0.15));
            }
            case HAMMERHEAD -> {
                for (int i = 0; i < 9; i++) { final int k = i;
                    ServerTasks.after(k + 1, () -> ring(l, m, feet.add(0, k * 0.4, 0), 1.3 - k * 0.1, 22)); }
                puff(l, ParticleTypes.SPLASH, mid, 140, 0.6, 0.3);
                puff(l, ParticleTypes.BUBBLE_POP, mid, 40, 0.6, 0.25);
                puff(l, ParticleTypes.NAUTILUS, mid, 30, 0.5, 0.6);
            }
            case ANVIL -> {
                puff(l, ParticleTypes.EXPLOSION_EMITTER, mid, 1, 0, 0);
                for (int i = 0; i < 9; i++) { final int k = i; ServerTasks.after(k + 1, () -> puff(l, m, feet.add(0, k * 0.4, 0), 10, 0.18, 0)); }
                ServerTasks.after(10, () -> { for (double r = 0.4; r < 2.4; r += 0.4) ring(l, m, feet.add(0, 3.8, 0), r, 24);
                    puff(l, ParticleTypes.LARGE_SMOKE, feet.add(0, 3.8, 0), 30, 0.9, 0.04); });
            }
            case SIDEKICK -> {
                for (int w = 0; w < 3; w++) { final int k = w; ServerTasks.after(k * 4 + 1, () -> puff(l, ParticleTypes.CHERRY_LEAVES, mid.add(0, 0.8, 0), 60, 0.8 + k * 0.3, 0.12)); }
                puff(l, ParticleTypes.HEART, mid.add(0, 1, 0), 6, 0.4, 0);
                ring(l, dust(1f, 0.6f, 0.8f, 1f), feet, 1.1, 24);
            }
        }
    }
}
