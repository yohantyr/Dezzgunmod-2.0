package com.dezz.gunmod;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, DezzGunmod.MODID);

    public static final RegistryObject<Item> RIFLE_AMMO  = ITEMS.register("rifle_ammo",  () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> SMG_AMMO    = ITEMS.register("smg_ammo",    () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> SNIPER_AMMO = ITEMS.register("sniper_ammo", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> SHELLS      = ITEMS.register("shells",      () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> PISTOL_AMMO = ITEMS.register("pistol_ammo", () -> new Item(new Item.Properties()));

    public static final List<RegistryObject<KnifeItem>> KNIVES = new ArrayList<>();
    static {
        for (KnifeType t : KnifeType.values())
            KNIVES.add(ITEMS.register(t.id, () -> new KnifeItem(t, new Item.Properties().stacksTo(1))));
    }

    public static final List<RegistryObject<GunItem>> GUNS = new ArrayList<>();
    static {
        for (GunType t : GunType.values())
            GUNS.add(ITEMS.register(t.id, () -> new GunItem(t, new Item.Properties().stacksTo(1))));
    }
}
