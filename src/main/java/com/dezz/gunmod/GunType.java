package com.dezz.gunmod;

import java.util.function.Supplier;
import net.minecraft.world.item.Item;

public enum GunType {
    //        id            dmg   delay spread mag  reload range pellets ammo
    VANGUARD ("vanguard_ar",  5f,  3, 0.020f, 30, 50, 80, 1, () -> ModItems.RIFLE_AMMO.get()),
    HORNET   ("hornet_smg",   3.5f,2, 0.035f, 35, 40, 50, 1, () -> ModItems.SMG_AMMO.get()),
    LONGSHOT ("longshot_sniper",20f,25,0.001f, 5, 70,150, 1, () -> ModItems.SNIPER_AMMO.get()),
    BREAKER  ("breaker_shotgun",2.5f,18,0.090f, 6, 60, 25, 8, () -> ModItems.SHELLS.get()),
    ANVIL    ("anvil_lmg",    5.5f,3, 0.030f, 75, 90, 80, 1, () -> ModItems.RIFLE_AMMO.get()),
    HAMMERHEAD("hammerhead_pump",4f,22,0.05f,5,70,22,10, () -> ModItems.SHELLS.get()),
    SIDEKICK ("sidekick_pistol",4.5f,6,0.015f, 12, 30, 50, 1, () -> ModItems.PISTOL_AMMO.get());

    public final String id; public final float damage; public final int fireDelay;
    public final float spread; public final int magSize; public final int reloadTicks;
    public final double range; public final int pellets; public final Supplier<Item> ammo;

    GunType(String id, float damage, int fireDelay, float spread, int magSize,
            int reloadTicks, double range, int pellets, Supplier<Item> ammo) {
        this.id = id; this.damage = damage; this.fireDelay = fireDelay; this.spread = spread;
        this.magSize = magSize; this.reloadTicks = reloadTicks; this.range = range;
        this.pellets = pellets; this.ammo = ammo;
    }
}
