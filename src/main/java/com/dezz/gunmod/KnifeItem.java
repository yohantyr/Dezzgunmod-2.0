package com.dezz.gunmod;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.server.level.ServerPlayer;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.animatable.SingletonGeoAnimatable;
import software.bernie.geckolib.animatable.client.RenderProvider;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;
import javax.annotation.Nullable;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import org.joml.Vector3f;

public class KnifeItem extends SwordItem implements GeoItem {
    public static final String[] SKINS = {"Steel", "Crimson Web", "Doppler", "Tiger Tooth", "Damascus"};
    private static final float[][] RGB = {{.8f, .8f, .85f}, {.7f, 0f, .1f}, {.7f, .25f, 1f}, {1f, .55f, 0f}, {.45f, .45f, .5f}};
    public final KnifeType type;

    public KnifeItem(KnifeType type, Properties props) {
        super(Tiers.IRON, type.damage, type.speed, props);
        this.type = type;
        SingletonGeoAnimatable.registerSyncedAnimatable(this);
    }

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final Supplier<Object> renderProvider = GeoItem.makeRenderer(this);

    @Override
    public void createRenderer(Consumer<Object> consumer) {
        consumer.accept(new RenderProvider() {
            private KnifeRenderer renderer;
            @Override public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) renderer = new KnifeRenderer();
                return renderer;
            }
        });
    }
    @Override public Supplier<Object> getRenderProvider() { return renderProvider; }
    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        String n = "animation." + type.id + ".";
        controllers.add(new AnimationController<>(this, "main", 0, state -> PlayState.STOP)
                .triggerableAnim("inspect", RawAnimation.begin().thenPlay(n + "inspect"))
                .triggerableAnim("slash", RawAnimation.begin().thenPlay(n + "slash")));
    }

    void anim(ServerPlayer p, ItemStack stack, String name) {
        if (p.level() instanceof ServerLevel sl) triggerAnim(p, GeoItem.getOrAssignId(stack, sl), "main", name);
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack o, ItemStack n, boolean slotChanged) {
        return slotChanged || o.getItem() != n.getItem();
    }

    public static ItemStack withSkin(KnifeItem item, int skin) {
        ItemStack s = new ItemStack(item);
        s.getOrCreateTag().putInt("CustomModelData", skin);
        s.getTag().putBoolean("Unbreakable", true);
        return s;
    }

    private static int skin(ItemStack s) { return s.hasTag() ? Math.min(s.getTag().getInt("CustomModelData"), 4) : 0; }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        boolean r = super.hurtEnemy(stack, target, attacker);
        if (attacker instanceof ServerPlayer sp) anim(sp, stack, "slash");
        if (target.isDeadOrDying() && target.level() instanceof ServerLevel l) {
            int sk = skin(stack); float[] c = RGB[sk];
            l.sendParticles(new DustParticleOptions(new Vector3f(c[0], c[1], c[2]), 1.2f),
                    target.getX(), target.getY() + target.getBbHeight() / 2, target.getZ(), 40, 0.4, 0.5, 0.4, 0.05);
            if (sk > 0) l.sendParticles(ParticleTypes.CRIT, target.getX(), target.getY() + 1, target.getZ(), 15, 0.3, 0.4, 0.3, 0.3);
        }
        return r;
    }

    @Override
    public void appendHoverText(ItemStack s, @Nullable Level level, List<Component> tip, TooltipFlag f) {
        tip.add(Component.literal("Skin: " + SKINS[skin(s)]));
        tip.add(Component.literal("Hit from behind: instant kill"));
        tip.add(Component.literal("V: inspect"));
    }
}
