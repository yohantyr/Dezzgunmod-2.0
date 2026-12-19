package com.dezz.gunmod;

import java.util.EnumMap;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, DezzGunmod.MODID);
    public static final Map<GunType, RegistryObject<SoundEvent>> SHOTS = new EnumMap<>(GunType.class);
    static { for (GunType t : GunType.values()) SHOTS.put(t, reg("shot_" + t.id)); }
    public static final Map<GunType, RegistryObject<SoundEvent>> KILLS = new EnumMap<>(GunType.class);
    static { for (GunType t : GunType.values()) KILLS.put(t, reg("kill_" + t.id)); }
    public static final RegistryObject<SoundEvent> RELOAD = reg("reload");
    public static final RegistryObject<SoundEvent> EMPTY = reg("empty");
    public static final RegistryObject<SoundEvent> SLIDE = reg("slide");

    private static RegistryObject<SoundEvent> reg(String n) {
        return SOUNDS.register(n, () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(DezzGunmod.MODID, n)));
    }
}
