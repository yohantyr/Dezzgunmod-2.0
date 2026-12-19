package com.dezz.gunmod;
import java.util.*;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.*;
import net.minecraftforge.network.simple.SimpleChannel;

@Mod.EventBusSubscriber(modid = DezzGunmod.MODID)
public final class Net {
    public static final SimpleChannel CH = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(DezzGunmod.MODID, "main"), () -> "1", "1"::equals, "1"::equals);
    private static final Set<UUID> FIRING = new HashSet<>();
    private static final Map<UUID, Long> NEXT = new HashMap<>();

    public record Fire(boolean on) {}
    public record Reload() {}
    public record Shot(float kick) {}
    public record Hit(boolean kill, float dmg, boolean head) {}
    public record InspectReq() {}
    public record KillFx(int gun) {}
    public record Backstab() {}
    public record SetSkin(int skin) {}
    public record PlayAnim(int entityId, String name) {}

    public static void init() {
        CH.registerMessage(0, Fire.class, (m, b) -> b.writeBoolean(m.on()), b -> new Fire(b.readBoolean()), (m, c) -> {
            c.get().enqueueWork(() -> {
                ServerPlayer p = c.get().getSender();
                if (p == null) return;
                if (m.on()) { FIRING.add(p.getUUID()); tryShoot(p); } else FIRING.remove(p.getUUID());
            });
            c.get().setPacketHandled(true);
        });
        CH.registerMessage(1, Reload.class, (m, b) -> {}, b -> new Reload(), (m, c) -> {
            c.get().enqueueWork(() -> {
                ServerPlayer p = c.get().getSender();
                if (p != null && p.getMainHandItem().getItem() instanceof GunItem g
                        && !p.getCooldowns().isOnCooldown(g)) g.reload(p.level(), p, p.getMainHandItem());
            });
            c.get().setPacketHandled(true);
        });
        CH.registerMessage(2, Shot.class, (m, b) -> b.writeFloat(m.kick()), b -> new Shot(b.readFloat()), (m, c) -> {
            c.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientControls.shot(m.kick())));
            c.get().setPacketHandled(true);
        });
        CH.registerMessage(3, Hit.class, (m, b) -> { b.writeBoolean(m.kill()); b.writeFloat(m.dmg()); b.writeBoolean(m.head()); }, b -> new Hit(b.readBoolean(), b.readFloat(), b.readBoolean()), (m, c) -> {
            c.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientControls.hit(m.kill(), m.dmg(), m.head())));
            c.get().setPacketHandled(true);
        });
    }

    static {
        CH.registerMessage(4, InspectReq.class, (m, b) -> {}, b -> new InspectReq(), (m, c) -> {
            c.get().enqueueWork(() -> {
                ServerPlayer p = c.get().getSender();
                if (p == null) return;
                ItemStack s = p.getMainHandItem();
                if (s.getItem() instanceof GunItem g) g.anim(p, s, "inspect");
                else if (s.getItem() instanceof KnifeItem k) k.anim(p, s, "inspect");
            });
            c.get().setPacketHandled(true);
        });
    }

    static {
        CH.registerMessage(5, KillFx.class, (m, b) -> b.writeInt(m.gun()), b -> new KillFx(b.readInt()), (m, c) -> {
            c.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> KillFxClient.trigger(m.gun())));
            c.get().setPacketHandled(true);
        });
    }

    static {
        CH.registerMessage(6, Backstab.class, (m, b) -> {}, b -> new Backstab(), (m, c) -> {
            c.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> KillFxClient::backstab));
            c.get().setPacketHandled(true);
        });
    }

    static {
        CH.registerMessage(7, SetSkin.class, (m, b) -> b.writeInt(m.skin()), b -> new SetSkin(b.readInt()), (m, c) -> {
            c.get().enqueueWork(() -> {
                ServerPlayer p = c.get().getSender();
                if (p == null || m.skin() < 0) return;
                ItemStack s = p.getMainHandItem();
                if (s.getItem() instanceof GunItem && m.skin() < GunItem.SKINS.length
                        || s.getItem() instanceof KnifeItem && m.skin() < KnifeItem.SKINS.length)
                    s.getOrCreateTag().putInt("CustomModelData", m.skin());
            });
            c.get().setPacketHandled(true);
        });
    }

    static {
        CH.registerMessage(8, PlayAnim.class, (m, b) -> { b.writeInt(m.entityId()); b.writeUtf(m.name()); },
                b -> new PlayAnim(b.readInt(), b.readUtf()), (m, c) -> {
            c.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
                var mc = net.minecraft.client.Minecraft.getInstance();
                if (mc.level != null && mc.level.getEntity(m.entityId()) instanceof net.minecraft.world.entity.player.Player pl)
                    PlayerAnims.play(pl, m.name());
            }));
            c.get().setPacketHandled(true);
        });
    }

    /** Tell everyone who can see this player (and the player) to play a player-animation. */
    public static void playAnim(ServerPlayer p, String name) {
        CH.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> p), new PlayAnim(p.getId(), name));
    }

    public static void toClient(ServerPlayer p, Object msg) { CH.send(PacketDistributor.PLAYER.with(() -> p), msg); }

    private static void tryShoot(ServerPlayer p) {
        if (!p.isAlive() || p.isSpectator() || !(p.getMainHandItem().getItem() instanceof GunItem g)) return;
        long now = p.level().getGameTime();
        if (now < NEXT.getOrDefault(p.getUUID(), 0L) || p.getCooldowns().isOnCooldown(g)) return;
        NEXT.put(p.getUUID(), now + g.type.fireDelay);
        g.shoot(p, p.getMainHandItem());
    }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent e) {
        if (e.phase == TickEvent.Phase.END && e.player instanceof ServerPlayer p && FIRING.contains(p.getUUID())) tryShoot(p);
    }
}
