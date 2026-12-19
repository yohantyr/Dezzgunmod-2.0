package com.dezz.gunmod;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.animatable.SingletonGeoAnimatable;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;
import net.minecraft.util.RandomSource;

public class GunItem extends Item implements GeoItem {
    public static final String[] SKINS = {"Gunmetal", "Frostbite", "Crimson", "Gilded", "Void", "Toxic", "Inferno", "Neon Circuit", "Emberforge", "Signature"};
    public final GunType type;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public GunItem(GunType type, Properties props) {
        super(props);
        this.type = type;
        SingletonGeoAnimatable.registerSyncedAnimatable(this);
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            private GunRenderer renderer;
            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) renderer = new GunRenderer();
                return renderer;
            }
        });
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        String n = "animation." + type.id + ".";
        controllers.add(new AnimationController<>(this, "main", 0, state -> PlayState.STOP)
                .triggerableAnim("shoot", RawAnimation.begin().thenPlay(n + "shoot"))
                .triggerableAnim("reload", RawAnimation.begin().thenPlay(n + "reload"))
                .triggerableAnim("inspect", RawAnimation.begin().thenPlay(n + "inspect")));
        controllers.add(new AnimationController<>(this, "idle", 0, state -> state.setAndContinue(RawAnimation.begin().thenLoop(n + "idle"))));
    }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }

    /** Plays a GeckoLib animation for everyone watching (server side). */
    void anim(ServerPlayer p, ItemStack stack, String name) {
        if (p.level() instanceof ServerLevel sl) triggerAnim(p, GeoItem.getOrAssignId(stack, sl), "main", name);
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack o, ItemStack n, boolean slotChanged) {
        return slotChanged || o.getItem() != n.getItem();   // ammo/NBT changes must not restart the equip bob or animation
    }

    public static ItemStack withSkin(GunItem item, int skin) {
        ItemStack s = new ItemStack(item);
        s.getOrCreateTag().putInt("CustomModelData", skin);
        s.getOrCreateTag().putInt("Ammo", item.type.magSize);
        return s;
    }

    public static int getAmmo(ItemStack s) {
        return s.hasTag() && s.getTag().contains("Ammo") ? s.getTag().getInt("Ammo") : 0;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        return InteractionResultHolder.pass(p.getItemInHand(hand));   // firing and ADS are handled by ClientControls
    }

    void reload(Level level, Player p, ItemStack gun) {
        int need = type.magSize - getAmmo(gun);
        if (need <= 0) return;
        if (p.getAbilities().instabuild) {   // creative: reload for free, no ammo item needed
            if (p instanceof ServerPlayer sp) { anim(sp, gun, "reload"); Net.playAnim(sp, "reload"); }
            gun.getOrCreateTag().putInt("Ammo", type.magSize);
            p.getCooldowns().addCooldown(this, type.reloadTicks);
            level.playSound(null, p.blockPosition(), ModSounds.RELOAD.get(), SoundSource.PLAYERS, 1f, 1f);
            return;
        }
        java.util.List<ItemStack> sources = new java.util.ArrayList<>(p.getInventory().items);
        sources.addAll(p.getInventory().offhand);
        for (ItemStack inv : sources) {
            if (inv.is(type.ammo.get())) {
                inv.shrink(1);
                if (p instanceof ServerPlayer sp) { anim(sp, gun, "reload"); Net.playAnim(sp, "reload"); }
                gun.getOrCreateTag().putInt("Ammo", type.magSize);
                p.getCooldowns().addCooldown(this, type.reloadTicks);
                level.playSound(null, p.blockPosition(), ModSounds.RELOAD.get(),
                        SoundSource.PLAYERS, 1f, 1f);
                return;
            }
        }
        p.displayClientMessage(Component.literal("No ammo - need " + type.ammo.get().getDescription().getString()), true);
    }

    void shoot(ServerPlayer p, ItemStack stack) {
        Level level = p.level();
        int ammo = getAmmo(stack);
        if (ammo <= 0) {
            level.playSound(null, p.blockPosition(), ModSounds.EMPTY.get(), SoundSource.PLAYERS, 1f, 1f);
            return;
        }
        stack.getOrCreateTag().putInt("Ammo", ammo - 1);
        anim(p, stack, "shoot");
        Net.playAnim(p, "shoot");
        if (skin(stack) == SignatureFx.SKIN)
            SignatureFx.muzzle(p.serverLevel(), type, p.getEyePosition(), p.getLookAngle());
        for (int i = 0; i < type.pellets; i++) fire(level, p, stack);
        level.playSound(null, p.blockPosition(), ModSounds.SHOTS.get(type).get(), SoundSource.PLAYERS, 1.4f, 1f);
        Net.toClient(p, new Net.Shot(Math.min(6f, type.damage * type.pellets * 0.2f)));
    }

    private static int skin(ItemStack s) {
        return s.hasTag() ? s.getTag().getInt("CustomModelData") : 0;
    }

    private static void killEffect(ServerLevel sl, LivingEntity e) {
        double x = e.getX(), y = e.getY() + e.getBbHeight() / 2, z = e.getZ();
        sl.sendParticles(ParticleTypes.FLAME, x, y, z, 60, 0.4, 0.6, 0.4, 0.12);
        sl.sendParticles(ParticleTypes.LAVA, x, y, z, 20, 0.4, 0.5, 0.4, 0.0);
        sl.sendParticles(ParticleTypes.LARGE_SMOKE, x, y, z, 15, 0.3, 0.5, 0.3, 0.03);
        sl.sendParticles(ParticleTypes.EXPLOSION, x, y, z, 1, 0, 0, 0, 0);
        sl.playSound(null, x, y, z, SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1.2f, 0.7f);
        sl.playSound(null, x, y, z, SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 1f, 0.8f);
    }

    private void fire(Level level, Player p, ItemStack gun) {
        boolean ember = gun.hasTag() && gun.getTag().getInt("CustomModelData") == 8;
        RandomSource r = p.getRandom();
        Vec3 eye = p.getEyePosition();
        Vec3 dir = p.getLookAngle().add(r.nextGaussian() * type.spread,
                r.nextGaussian() * type.spread, r.nextGaussian() * type.spread).normalize();
        Vec3 end = eye.add(dir.scale(type.range));
        BlockHitResult bhr = level.clip(new ClipContext(eye, end,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        double dist = bhr.getType() == HitResult.Type.MISS ? type.range : bhr.getLocation().distanceTo(eye);
        Vec3 stop = eye.add(dir.scale(dist));
        if (ember && level instanceof ServerLevel tl)
            for (double d = 1.5; d < dist; d += 1.6)
                tl.sendParticles(ParticleTypes.FLAME, eye.x + dir.x * d, eye.y + dir.y * d - 0.1, eye.z + dir.z * d, 1, 0.02, 0.02, 0.02, 0.0);
        boolean sig = skin(gun) == SignatureFx.SKIN;
        if (sig && level instanceof ServerLevel sfx) {
            SignatureFx.tracer(sfx, type, eye, dir, dist);
            if (bhr.getType() != HitResult.Type.MISS) SignatureFx.impact(sfx, type, bhr.getLocation());
        }
        AABB box = p.getBoundingBox().expandTowards(dir.scale(dist)).inflate(1);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(p, eye, stop, box,
                en -> !en.isSpectator() && en.isPickable(), dist * dist);
        if (hit != null) {
            boolean head = hit.getLocation().y > hit.getEntity().getEyeY() - 0.25;
            hit.getEntity().invulnerableTime = 0;
            LivingEntity victim = hit.getEntity() instanceof LivingEntity lv ? lv : null;
            boolean wasAlive = victim != null && victim.isAlive();
            float dealt = head ? type.damage * 1.5f : type.damage;
            hit.getEntity().hurt(p.damageSources().playerAttack(p), dealt);
            if (sig && level instanceof ServerLevel hl) {
                SignatureFx.impact(hl, type, hit.getLocation());
                if (wasAlive && !victim.isAlive()) SignatureFx.kill(hl, type, victim, p);
            }
            if (wasAlive && p instanceof ServerPlayer sp) Net.toClient(sp, new Net.Hit(!victim.isAlive(), dealt, head));
            if (ember && wasAlive && !victim.isAlive() && level instanceof ServerLevel kl) killEffect(kl, victim);
        }
    }

    @Override
    public void appendHoverText(ItemStack s, Level l, List<Component> tip, TooltipFlag f) {
        int skin = s.hasTag() ? s.getTag().getInt("CustomModelData") : 0;
        tip.add(Component.literal("Skin: " + (skin == SignatureFx.SKIN ? SignatureFx.name(type) : SKINS[Math.min(skin, SKINS.length - 1)])));
        tip.add(Component.literal("Ammo: " + getAmmo(s) + "/" + type.magSize));
        tip.add(Component.literal("Left: fire | Right: aim | R: reload | O: settings | V: inspect"));
    }
}
