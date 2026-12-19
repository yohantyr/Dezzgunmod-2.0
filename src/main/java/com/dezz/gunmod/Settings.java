package com.dezz.gunmod;
import net.minecraftforge.common.ForgeConfigSpec;

/** Saved to config/dezzgunmod-client.toml */
public final class Settings {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.BooleanValue TOGGLE_ADS, AUTO_RELOAD, HITMARKER, HITSOUND, AMMO_HUD, SLIDE, DMG_COUNTER;
    public static final ForgeConfigSpec.DoubleValue ADS_SENS, RECOIL;
    public static final ForgeConfigSpec.IntValue CROSS_COLOR, CROSS_GAP;
    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        TOGGLE_ADS = b.define("toggleAds", false);
        AUTO_RELOAD = b.define("autoReload", true);
        HITMARKER = b.define("hitMarker", true);
        HITSOUND = b.define("hitSound", true);
        AMMO_HUD = b.define("ammoHud", true);
        SLIDE = b.define("slide", true);
        DMG_COUNTER = b.define("damageCounter", true);
        ADS_SENS = b.defineInRange("adsSensitivity", 0.7, 0.1, 1.0);
        RECOIL = b.defineInRange("recoil", 0.5, 0.0, 1.0);
        CROSS_COLOR = b.defineInRange("crosshairColor", 0, 0, 4);
        CROSS_GAP = b.defineInRange("crosshairGap", 3, 1, 10);
        SPEC = b.build();
    }
}
