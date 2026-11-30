# Genesis Point Zero – Mob-Registry v1.0 (geprüft)

Stand 27.11.2026. Grundlage: `GPZ_Mob_Registry.xlsx`. Alle IDs von Alex's Mobs 1.22.9, Naturalist 2.0.9, Critters and Companions 2.7.1, Untitled Duck Mod 1.7.0 und The Knocker 1.5.2 wurden gegen die **echten Mod-Dateien (Forge 1.20.1)** geprüft.

- Mob beschwören: `/summon <id>` (nicht `/give`).
- **Version:** Alle Nicht-Vanilla-Mobs gibt es nur in **1.20.1**. Für Forge 26.3 existieren diese Mods nicht. Dort gelten die Vanilla-Quellen.
- Spalten „DNA-Extrakt“ und „Notizen“ sind wie im Original zum Selbst-Ausfüllen frei.
- Die Zuordnung wird später als Datapack-JSON (`data/genesis/gene_sources/`) umgesetzt.


## Vanilla Minecraft (1.20.1 + 26.3) – 77 Mobs

| ID | Name | GPZ-Nutzung | DNA-Extrakt ✏ | Notizen ✏ |
|---|---|---|---|---|
| `minecraft:allay` | Allay |  |  |  |
| `minecraft:axolotl` | Axolotl | gene_regeneration + gene_water_breath |  |  |
| `minecraft:bat` | Fledermaus | gene_corona_immunity |  |  |
| `minecraft:bee` | Biene |  |  |  |
| `minecraft:blaze` | Blaze | gene_fire_resistance (geplant) |  |  |
| `minecraft:camel` | Kamel | gene_fever_tolerance |  |  |
| `minecraft:cat` | Katze | gene_herpes_suppression + gene_fall_damage |  |  |
| `minecraft:cave_spider` | Höhlenspinne |  |  |  |
| `minecraft:chicken` | Huhn | gene_fall_damage (alternativ) |  |  |
| `minecraft:cod` | Kabeljau |  |  |  |
| `minecraft:cow` | Kuh |  |  |  |
| `minecraft:creeper` | Creeper | Cerebrospinalflüssigkeit |  |  |
| `minecraft:dolphin` | Delfin | gene_swim_speed (geplant) |  |  |
| `minecraft:donkey` | Esel |  |  |  |
| `minecraft:drowned` | Ertrunkener | Zombievirus-Probe |  |  |
| `minecraft:elder_guardian` | Älterer Wächter | gene_broad_immunity (Vanilla-Quelle) |  |  |
| `minecraft:ender_dragon` | Enderdrache | Legendär-Gen (geplant) |  |  |
| `minecraft:enderman` | Endermann | gene_invisibility (geplant) |  |  |
| `minecraft:endermite` | Endermite |  |  |  |
| `minecraft:evoker` | Evokator |  |  |  |
| `minecraft:fox` | Fuchs | gene_temperature_adapt (alternativ) |  |  |
| `minecraft:frog` | Frosch |  |  |  |
| `minecraft:ghast` | Ghast |  |  |  |
| `minecraft:glow_squid` | Leuchttintenfisch |  |  |  |
| `minecraft:goat` | Ziege | gene_jump_boost (Vanilla-Quelle) |  |  |
| `minecraft:guardian` | Wächter |  |  |  |
| `minecraft:hoglin` | Hoglin | gene_zombie_resistance (alternativ) |  |  |
| `minecraft:horse` | Pferd | gene_speed_boost (Vanilla-Quelle) |  |  |
| `minecraft:husk` | Husk | Zombievirus-Probe (Wüste) |  |  |
| `minecraft:iron_golem` | Eisengolem |  |  |  |
| `minecraft:llama` | Lama |  |  |  |
| `minecraft:magma_cube` | Magmawürfel |  |  |  |
| `minecraft:mooshroom` | Mooshroom |  |  |  |
| `minecraft:mule` | Maultier |  |  |  |
| `minecraft:ocelot` | Ozelot | gene_herpes_suppression (alternativ) |  |  |
| `minecraft:panda` | Panda |  |  |  |
| `minecraft:parrot` | Papagei |  |  |  |
| `minecraft:phantom` | Phantom |  |  |  |
| `minecraft:pig` | Schwein | gene_zombie_resistance |  |  |
| `minecraft:piglin` | Piglin |  |  |  |
| `minecraft:piglin_brute` | Piglin-Barbar |  |  |  |
| `minecraft:pillager` | Plünderer |  |  |  |
| `minecraft:polar_bear` | Eisbär | gene_temperature_adapt / gene_temperature_adapt + gene_strength (Vanilla-Quelle) |  |  |
| `minecraft:pufferfish` | Kugelfisch |  |  |  |
| `minecraft:rabbit` | Hase | gene_jump_boost (Vanilla-Quelle) |  |  |
| `minecraft:ravager` | Verwüster |  |  |  |
| `minecraft:salmon` | Lachs |  |  |  |
| `minecraft:sheep` | Schaf |  |  |  |
| `minecraft:shulker` | Shulker |  |  |  |
| `minecraft:silverfish` | Silberfisch |  |  |  |
| `minecraft:skeleton` | Skelett | Knochen-Probe |  |  |
| `minecraft:skeleton_horse` | Skelettpferd |  |  |  |
| `minecraft:slime` | Schleim |  |  |  |
| `minecraft:sniffer` | Sniffer | gene_mining_speed (Vanilla-Quelle) |  |  |
| `minecraft:snow_golem` | Schneegolem |  |  |  |
| `minecraft:spider` | Spinne | gene_climbing (geplant) |  |  |
| `minecraft:squid` | Tintenfisch | gene_invisibility (geplant) |  |  |
| `minecraft:stray` | Stray |  |  |  |
| `minecraft:strider` | Strider |  |  |  |
| `minecraft:tadpole` | Kaulquappe |  |  |  |
| `minecraft:trader_llama` | Händler-Lama |  |  |  |
| `minecraft:tropical_fish` | Tropenfisch |  |  |  |
| `minecraft:turtle` | Schildkröte | gene_extra_hearts (geplant) |  |  |
| `minecraft:vex` | Vex |  |  |  |
| `minecraft:villager` | Dorfbewohner | Blutabnahme / Impfziel |  |  |
| `minecraft:vindicator` | Vindikator |  |  |  |
| `minecraft:wandering_trader` | Wandernder Händler |  |  |  |
| `minecraft:warden` | Warden |  |  |  |
| `minecraft:witch` | Hexe |  |  |  |
| `minecraft:wither` | Wither | Hochvirales Plasma (Boss) |  |  |
| `minecraft:wither_skeleton` | Witherskelett | Cerebrospinalflüssigkeit |  |  |
| `minecraft:wolf` | Wolf | gene_pathogen_detect |  |  |
| `minecraft:zoglin` | Zoglin |  |  |  |
| `minecraft:zombie` | Zombie | Zombievirus-Probe (40% Kontamination) |  |  |
| `minecraft:zombie_horse` | Zombiepferd |  |  |  |
| `minecraft:zombie_villager` | Zombiedorfbewohner | Zombievirus-Probe |  |  |
| `minecraft:zombified_piglin` | Verzombter Piglin |  |  |  |

## Alex's Mobs (nur 1.20.1) – 40 Mobs

| ID | Name | GPZ-Nutzung | DNA-Extrakt ✏ | Notizen ✏ |
|---|---|---|---|---|
| `alexsmobs:anaconda` | Anakonda |  |  |  |
| `alexsmobs:anteater` | Ameisenbär |  |  |  |
| `alexsmobs:bald_eagle` | Weißkopfseeadler |  |  |  |
| `alexsmobs:bison` | Bison |  |  |  |
| `alexsmobs:blobfish` | Blobfisch |  |  |  |
| `alexsmobs:cachalot_whale` | Pottwal | Hochwertige Lymphflüssigkeit |  |  |
| `alexsmobs:caiman` | Kaiman |  |  |  |
| `alexsmobs:capuchin_monkey` | Kapuzineraffe |  |  |  |
| `alexsmobs:centipede_head` | Hundertfüßer |  |  | korrigiert aus `alexsmobs:centipede` |
| `alexsmobs:cockroach` | Kakerlake |  |  |  |
| `alexsmobs:crimson_mosquito` | Mücke | Überträger (geplant) |  | korrigiert aus `alexsmobs:mosquito` |
| `alexsmobs:crocodile` | Krokodil |  |  |  |
| `alexsmobs:crow` | Krähe |  |  |  |
| `alexsmobs:elephant` | Elefant | Hochwertige Lymphflüssigkeit |  |  |
| `alexsmobs:emu` | Emu |  |  |  |
| `alexsmobs:frilled_shark` | Kragenhai | gene_broad_immunity |  |  |
| `alexsmobs:gazelle` | Gazelle |  |  |  |
| `alexsmobs:gorilla` | Gorilla | gene_strength (alternativ) |  |  |
| `alexsmobs:grizzly_bear` | Braunbär | gene_strength (primär) / gene_strength (alternativ) |  | korrigiert aus `alexsmobs:brown_bear` |
| `alexsmobs:hammerhead_shark` | Hammerhai | gene_broad_immunity (alternativ) |  |  |
| `alexsmobs:hummingbird` | Kolibri | gene_xp_boost (geplant) |  |  |
| `alexsmobs:kangaroo` | Känguru | gene_jump_boost (primär) |  |  |
| `alexsmobs:komodo_dragon` | Komodowaran | Bakterien-Probe |  |  |
| `alexsmobs:lobster` | Hummer |  |  |  |
| `alexsmobs:maned_wolf` | Mähnenwolf |  |  |  |
| `alexsmobs:mantis_shrimp` | Fangschreckenkreb |  |  |  |
| `alexsmobs:mimic_octopus` | Mimik-Oktopus | gene_invisibility (geplant) |  |  |
| `alexsmobs:moose` | Elch | Seltene DNA |  |  |
| `alexsmobs:orca` | Orca | Hochwertige Lymphflüssigkeit |  |  |
| `alexsmobs:platypus` | Schnabeltier |  |  |  |
| `alexsmobs:potoo` | Tagschläfer | gene_night_vision (alternativ) |  | neu ergänzt |
| `alexsmobs:raccoon` | Waschbär |  |  |  |
| `alexsmobs:rattlesnake` | Tigerklapperschlange | Toxin-Probe |  | korrigiert aus `alexsmobs:tiger_rattlesnake` |
| `alexsmobs:rhinoceros` | Nashorn |  |  |  |
| `alexsmobs:seal` | Robbe |  |  |  |
| `alexsmobs:snow_leopard` | Schneeleopard | gene_speed_boost (alternativ) |  |  |
| `alexsmobs:sugar_glider` | Gleitbeutler | gene_fall_damage (alternativ) |  |  |
| `alexsmobs:tasmanian_devil` | Tasmanischer Teufel |  |  |  |
| `alexsmobs:tiger` | Tiger | gene_speed_boost (alternativ) |  |  |
| `alexsmobs:toucan` | Tukan |  |  |  |

## Naturalist (nur 1.20.1) – 27 Mobs

| ID | Name | GPZ-Nutzung | DNA-Extrakt ✏ | Notizen ✏ |
|---|---|---|---|---|
| `naturalist:alligator` | Alligator |  |  |  |
| `naturalist:bear` | Bär | gene_strength (alternativ) |  |  |
| `naturalist:black_bear` | Schwarzbär | gene_strength (alternativ) |  | neu ergänzt |
| `naturalist:boar` | Wildschwein | gene_zombie_resistance (primär) |  |  |
| `naturalist:butterfly` | Schmetterling | gene_xp_boost (geplant) |  |  |
| `naturalist:capybara` | Capybara | gene_broad_immunity (alternativ) |  | korrigiert aus `crittersandcompanions:capybara` |
| `naturalist:caterpillar` | Raupe |  |  |  |
| `naturalist:catfish` | Wels |  |  |  |
| `naturalist:crab` | Krabbe |  |  | korrigiert aus `alexsmobs:crab` |
| `naturalist:deer` | Hirsch |  |  |  |
| `naturalist:desert_scorpion` | Skorpion | Toxin-Probe |  | korrigiert aus `alexsmobs:scorpion` |
| `naturalist:dragonfly` | Libelle |  |  |  |
| `naturalist:duck` | Ente |  |  |  |
| `naturalist:firefly` | Glühwürmchen |  |  |  |
| `naturalist:giraffe` | Giraffe | gene_jump_boost (alternativ) |  |  |
| `naturalist:great_white_shark` | Weißer Hai | gene_broad_immunity (primär) |  | neu ergänzt |
| `naturalist:hedgehog` | Igel |  |  | korrigiert aus `alexsmobs:hedgehog` |
| `naturalist:hippo` | Nilpferd |  |  |  |
| `naturalist:lion` | Löwe | gene_strength (alternativ) |  |  |
| `naturalist:mole` | Maulwurf | gene_mining_speed (primär) |  | neu ergänzt |
| `naturalist:rat` | Ratte | Seuchen-Träger (geplant) |  | korrigiert aus `alexsmobs:rat` |
| `naturalist:rhino` | Nashorn |  |  |  |
| `naturalist:snail` | Schnecke |  |  |  |
| `naturalist:snake` | Schlange | Toxin-Probe |  |  |
| `naturalist:tiger` | Tiger (Naturalist) | gene_speed_boost (alternativ) |  | neu ergänzt |
| `naturalist:vulture` | Geier |  |  |  |
| `naturalist:zebra` | Zebra |  |  | korrigiert aus `alexsmobs:zebra` |

## Critters and Companions (nur 1.20.1) – 5 Mobs

| ID | Name | GPZ-Nutzung | DNA-Extrakt ✏ | Notizen ✏ |
|---|---|---|---|---|
| `crittersandcompanions:ferret` | Frettchen |  |  |  |
| `crittersandcompanions:koi_fish` | Koi |  |  | korrigiert aus `crittersandcompanions:koi` |
| `crittersandcompanions:leaf_insect` | Gespenstschrecke |  |  |  |
| `crittersandcompanions:otter` | Otter | gene_swim_speed (geplant) |  |  |
| `crittersandcompanions:red_panda` | Roter Panda |  |  |  |

## Untitled Duck Mod (nur 1.20.1) – 2 Mobs

| ID | Name | GPZ-Nutzung | DNA-Extrakt ✏ | Notizen ✏ |
|---|---|---|---|---|
| `untitledduckmod:duck` | Ente |  |  |  |
| `untitledduckmod:goose` | Gans | Viren-Probe |  |  |

## Horror: The Knocker (nur 1.20.1) – 1 Mobs

| ID | Name | GPZ-Nutzung | DNA-Extrakt ✏ | Notizen ✏ |
|---|---|---|---|---|
| `the_knocker:knocker` | The Knocker | Horror-Event bei Infektion Stufe 5 |  |  |

## Entfernt (ID existiert in der Mod nicht)

- `alexsmobs:alligator_gar` (Alligator Gar) – gibt es nicht
- `alexsmobs:bear` (Bär) – gibt es nicht
- `alexsmobs:blood_spider` (Blutspinne) – gibt es nicht
- `alexsmobs:coral_snake` (Korallenschlange) – gibt es nicht
- `alexsmobs:eel` (Aal) – gibt es nicht
- `alexsmobs:falcon` (Falke) – gibt es nicht
- `alexsmobs:jaguar` (Jaguar) – gibt es nicht
- `alexsmobs:polar_bear` (Eisbär (Alex)) – gibt es nicht
- `alexsmobs:spider_monkey` (Klammeraffe) – gibt es nicht
- `alexsmobs:viper` (Viper) – gibt es nicht
- `alexsmobs:walrus` (Walross) – gibt es nicht
- `alexsmobs:wasp` (Wespe) – gibt es nicht
- `alexsmobs:woodpecker` (Specht) – gibt es nicht
- `naturalist:fox` (Fuchs (weiß)) – gibt es nicht
- `naturalist:frog` (Frosch) – gibt es nicht
- `crittersandcompanions:hamster` (Hamster) – gibt es nicht
- `crittersandcompanions:kookaburra` (Lachender Hans) – gibt es nicht
- `crittersandcompanions:mantis` (Gottesanbeterin) – gibt es nicht
- `crittersandcompanions:penguin` (Pinguin) – gibt es nicht
- `crittersandcompanions:yak` (Yak) – gibt es nicht

## Nicht prüfbar (Mod nicht frei verfügbar oder ohne eigene Entity)

| ID laut Original | Name | Geplante Nutzung | Stand |
|---|---|---|---|
| `thesmiler:smiler` | The Smiler | Horror-Event bei Zombifizierung | ID im Pack-Ordner prüfen (Mod-Datei nicht auf Modrinth gefunden bzw. ohne eigene Entity). |
| `fromthefog:from_the_fog_monster` | From The Fog Entity | Fog-Effekt bei Zombifizierung | ID im Pack-Ordner prüfen (Mod-Datei nicht auf Modrinth gefunden bzw. ohne eigene Entity). |
| `horror_element_mod:creepy_entity` | Horror-Kreatur | Sound-Event bei Erreger-Ausbruch | ID im Pack-Ordner prüfen (Mod-Datei nicht auf Modrinth gefunden bzw. ohne eigene Entity). |
| `eyesinthedarkness:eyes_in_the_darkness` | Augen in der Dunkelheit |  | ID im Pack-Ordner prüfen (Mod-Datei nicht auf Modrinth gefunden bzw. ohne eigene Entity). |
| `customnpcs:npc_bard` | NPC Barde | Infizierbar, immunisierbar, heilbar | Custom NPCs hat **einen** Entity-Typ (vermutlich `customnpcs:customnpc`), Rollen wie Barde/Wache sind keine eigenen IDs. Erkennung über den Namespace `customnpcs`. |
| `customnpcs:npc_smith` | NPC Schmied | Infizierbar, heilbar | Custom NPCs hat **einen** Entity-Typ (vermutlich `customnpcs:customnpc`), Rollen wie Barde/Wache sind keine eigenen IDs. Erkennung über den Namespace `customnpcs`. |
| `customnpcs:npc_guard` | NPC Wache | Infizierbar – greift bei Zombifizierung an | Custom NPCs hat **einen** Entity-Typ (vermutlich `customnpcs:customnpc`), Rollen wie Barde/Wache sind keine eigenen IDs. Erkennung über den Namespace `customnpcs`. |
| `customnpcs:npc_farmer` | NPC Bauer | Infizierbar, immunisierbar | Custom NPCs hat **einen** Entity-Typ (vermutlich `customnpcs:customnpc`), Rollen wie Barde/Wache sind keine eigenen IDs. Erkennung über den Namespace `customnpcs`. |
| `customnpcs:npc_custom` | Eigener NPC | Alle GPZ-Interaktionen möglich | Custom NPCs hat **einen** Entity-Typ (vermutlich `customnpcs:customnpc`), Rollen wie Barde/Wache sind keine eigenen IDs. Erkennung über den Namespace `customnpcs`. |

## Neue Vanilla-Mobs in 26.3 (seit 1.20.1)

Armadillo (`minecraft:armadillo`, Quelle für gene_mining_speed), Breeze, Bogged, Creaking, Happy Ghast, Copper Golem u. a. Vollständige Liste wird beim ersten 26.3-Testlauf aus dem Spiel gelesen.


---
*author: Victoriamangles · coding: Victoriamangles · description: Geprüfte Mob-Registry mit Gen-Quellen für beide Versionen*
