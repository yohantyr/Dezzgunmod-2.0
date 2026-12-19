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
                // every gun in every skin
                for (var g : ModItems.GUNS)
                    for (int skin = 0; skin < GunItem.SKINS.length; skin++)
                        out.accept(GunItem.withSkin(g.get(), skin));
                for (var k : ModItems.KNIVES)
                    for (int skin = 0; skin < KnifeItem.SKINS.length; skin++)
                        out.accept(KnifeItem.withSkin(k.get(), skin));
                out.accept(ModItems.RIFLE_AMMO.get());
                out.accept(ModItems.SMG_AMMO.get());
                out.accept(ModItems.SNIPER_AMMO.get());
                out.accept(ModItems.SHELLS.get());
                out.accept(ModItems.PISTOL_AMMO.get());
            }).build());
}
