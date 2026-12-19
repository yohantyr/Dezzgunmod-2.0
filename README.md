# Dezz's Gunmod (Forge 1.20.1)
Build: `./gradlew build` (copy gradlew + gradle/ from the Forge 1.20.1 MDK if missing) -> build/libs/
Test: `./gradlew runClient`
Controls: left-click fire, right-click aim, R reload, O settings, V inspect, sprint then tap crouch to slide.
Skins use CustomModelData 0-9 (9 = each gun's signature skin with its own tracer, muzzle, impact, kill effect and kill sound). 0-8 (Gunmetal, Frostbite, Crimson, Gilded, Void, Toxic, Inferno, Neon Circuit, Emberforge [animated, with flame tracer + kill effects]); all are in the "Dezz's Gunmod" creative tab.


Knives: 5 types (Combat, Karambit, Butterfly, Bayonet, Dagger) x 5 skins (Steel, Crimson Web, Doppler, Tiger Tooth, Damascus), each with its own inspect and a skin-colored kill burst.

Gun models and animations use GeckoLib 4 (geo models in assets/dezzgunmod/geo, animations in animations). Edit them in Blockbench.


Models: every gun has ~1000 parts (signature skins ~1090) and every knife ~500, built from boxes plus rotated slats for round shapes (barrels, scopes, drums, handles). Sources: parts.py / realgun.py / realknife.py in the build scripts, output in assets/dezzgunmod/geo.

Backstab: a knife hit from behind kills any player or mob in one hit (Backstab.java; tune BEHIND at the top: 0 = whole back half, lower = narrower zone directly behind).
