package com.dezz.gunmod;

public enum KnifeType {
    COMBAT("knife_combat", "Combat Knife", 3, -1.2f),
    KARAMBIT("knife_karambit", "Karambit", 2, -0.8f),
    BUTTERFLY("knife_butterfly", "Butterfly Knife", 2, -0.6f),
    BAYONET("knife_bayonet", "Bayonet", 4, -1.8f),
    DAGGER("knife_dagger", "Dagger", 3, -1.0f);

    public final String id, display; public final int damage; public final float speed;
    KnifeType(String id, String display, int damage, float speed) {
        this.id = id; this.display = display; this.damage = damage; this.speed = speed;
    }
}
