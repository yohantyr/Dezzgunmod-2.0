package com.dezz.gunmod;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public class ModTabs {
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, DezzGunmod.MODID);

    public static final RegistryObject<CreativeModeTab> MAIN = TABS.register("main", () ->
        CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.dezzgunmod"))
            .icon(() -> new ItemStack(ModItems.GUNS.get(0).get()))
            .displayItems((params, out) -> {
                // one entry per gun (70 heavy 3D models in one tab made the inventory crawl); pick other skins with the Skin Menu key (K)
                for (var g : ModItems.GUNS)
                    out.accept(GunItem.withSkin(g.get(), 0));
                for (var k : ModItems.KNIVES)
                    out.accept(KnifeItem.withSkin(k.get(), 0));
                out.accept(ModItems.RIFLE_AMMO.get());
                out.accept(ModItems.SMG_AMMO.get());
                out.accept(ModItems.SNIPER_AMMO.get());
                out.accept(ModItems.SHELLS.get());
                out.accept(ModItems.PISTOL_AMMO.get());
            }).build());
}
