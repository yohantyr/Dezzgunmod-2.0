package com.dezz.gunmod;

import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(DezzGunmod.MODID)
public class DezzGunmod {
    public static final String MODID = "dezzgunmod";

    public DezzGunmod() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ModItems.ITEMS.register(bus);
        ModTabs.TABS.register(bus);
        ModSounds.SOUNDS.register(bus);
        Net.init();
        net.minecraftforge.fml.ModLoadingContext.get().registerConfig(
                net.minecraftforge.fml.config.ModConfig.Type.CLIENT, Settings.SPEC);
    }
}
