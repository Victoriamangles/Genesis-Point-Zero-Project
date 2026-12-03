# Genesis Point Zero – Spezifikation v1.0 (bereinigt und geprüft)

**Stand:** 27.11.2026 · **Autor:** Victoriamangles · **Grundlage:** `GPZ_Master_Designdokument_v0.7.docx`, `GPZ_Item_Block_Registry.docx`, `GPZ_Mob_Registry.xlsx` (Originale bleiben unverändert in `E:\Minecraft Projekt\`).

Dieses Dokument ersetzt die drei Ausgangsdateien als **Single Source of Truth**. Alle Inhalte der Originale sind übernommen. Geändert wurde nur, was widersprüchlich, technisch nicht umsetzbar oder in einer der beiden Zielversionen nicht verfügbar war. Jede Änderung steht in **Abschnitt 13 (Entscheidungsprotokoll)** mit Begründung. Die Vorschläge mit Bestätigungsbedarf hat der Entwickler am 27.11.2026 alle angenommen (markiert mit **[BESTÄTIGT]**).

---

## 0. Zielversionen und Grundlagen

| | Version A | Version B |
|---|---|---|
| Minecraft | **1.20.1** | **26.3** (neues Zählschema seit 2026, kein „1.26“) |
| Forge | **47.4.10** | **66.1.9** (empfohlen, Stand 18.11.2026) |
| Java | 17 | **25** |
| ForgeGradle / Gradle | 6.x / 8.8 | 7.x / 9.7.1 |
| Mappings | Mojang official | Mojang (seit 26.1 unverschleiert) |
| Ressourcen-Format | pack_format 15 | pack format 121 |
| Status | Gerüst baut ✅ | Gerüst baut ✅ (siehe 12) |

- **Mod-ID / Namespace:** `genesis` (alle IDs `genesis:<id>`), Anzeigename **Genesis Point Zero**. „QZMod“ war nur Arbeitstitel.
- **Pakete:** `com.victoriamangles.genesis` (Mod), `com.victoriamangles.genesislib` (GLibs-API), `com.victoriamangles.genesis.core` (gemeinsamer Kern, reines Java).
- **Config:** `genesis-common.toml` (Kommentare DE + EN).
- **Sprachen:** Deutsch (primär), Englisch (Pflicht), weitere über `lang/xx_xx.json`.
- **Modpack:** TechnoKalypse (Horror + Technik).
- **Energie:** Forge Energy (RF/FE). In **beiden** Versionen vorhanden (`net.minecraftforge.energy.IEnergyStorage`, geprüft), kompatibel mit Mekanism, IE, Create usw., soweit diese für die Version existieren.

### 0.1 Was es in welcher Version gibt (geprüft am 27.11.2026)

| Abhängigkeit | Forge 1.20.1 | Forge 26.3 | Folge für GPZ |
|---|---|---|---|
| JEI | ✅ 15.75 | ❌ (nur NeoForge/Fabric) | 1.20.1: JEI-Plugin optional. 26.3: Rezepte im eigenen Buch. |
| Curios API | ✅ 5.14 | ❌ (nur NeoForge) | 1.20.1: Handschuhe/Filter in Curios-Slots, wenn installiert. 26.3: 4-teiliger Anzug, siehe 1.2. |
| Patchouli | ✅ | ❌ (nur NeoForge/Fabric) | **Eigenes Buch** in beiden Versionen (siehe 7). |
| Serene Seasons (+GlitchCore) | ✅ 9.1 | ✅ 26.1.2.0.7 | Optional in beiden. |
| Alex's Mobs (+Citadel) | ✅ 1.22.9 | ❌ | Tier-Quellen nur 1.20.1, für 26.3 Vanilla-Ersatz (5.4). |
| Naturalist | ✅ 2.0.9 | ❌ (nur NeoForge/Fabric) | wie oben |
| Critters and Companions | ✅ 2.7.1 | ❌ | wie oben |
| Custom NPCs, Horror-Mods | 1.20.1 | ❌ | Integration nur 1.20.1, weich (nur wenn geladen). |
| Capabilities, `PlayerEvent.Clone`, `LivingEquipmentChangeEvent` | ✅ | ✅ (geprüft in Forge 66.1.9) | Spieler-Daten gleich gelöst. |

**Grundregel:** Alle Fremd-Mods sind **optional** (weiche Abhängigkeit). Genesis Point Zero läuft in beiden Versionen allein. Ist eine Mod geladen, wird die Integration aktiv.

---

## 1. Projekt-Aufbau

```
Genesis-Point-Zero-Project/          (ein Repository)
├── core/            gemeinsamer Kern, reines Java 17, KEINE Minecraft-Klassen
│                    (ID-Liste, Enums, Rechenlogik: Zentrifuge, Ansteckung, BioSeal, Fieber)
├── forge-1.20.1/    eigener Gradle-Build (Gradle 8.8, FG 6, Java 17)
├── forge-26.3/      eigener Gradle-Build (Gradle 9.7, FG 7, Java 25)
├── tools/           generate_resources.py (Übersetzungen, Modelle, Blockstates, Platzhalter-Texturen)
└── docs/            diese Spezifikation + Mob-Registry
```

- Beide Builds binden `core/src/main/java` als zusätzliche Quelle ein. Damit sind IDs, Werte und Formeln in beiden Versionen identisch.
- **Warum zwei Builds statt einem:** FG 6 braucht Gradle 8, FG 7 braucht Gradle 9. Beide lassen sich nicht in einem Gradle-Build mischen.
- **GLibs:** Jeder Build erzeugt zwei Dateien: `Genesis_Point_Zero-<ver>.jar` (die Mod) und `GLibs-<ver>.jar` (nur API-Paket + Kern). Addon-Entwickler kompilieren gegen GLibs (`compileOnly`), zur Laufzeit liefert die Mod selbst die Klassen. GLibs ist **kein eigener Laufzeit-Mod**. Damit entfällt das im Original genannte Erkennungsproblem ausgelagerter Teile.
- GLibs gibt es pro Minecraft-Version, weil die Schnittstellen Minecraft-Typen benutzen (`ResourceLocation` in 1.20.1, `Identifier` in 26.3).

### 1.1 Wichtige API-Unterschiede 1.20.1 → 26.3 (für die Umsetzung)

| Thema | 1.20.1 | 26.3 |
|---|---|---|
| ID-Klasse | `ResourceLocation` | `Identifier` |
| Event-Bus | `MinecraftForge.EVENT_BUS`, `@SubscribeEvent` | EventBus 7: `Event.BUS.addListener`, Mod-Bus über `getModBusGroup()` |
| Item-/Block-Registrierung | `new Item.Properties()` | zusätzlich `.setId(ITEMS.key(id))` Pflicht |
| Daten an Items | NBT (`stack.getTag()`) | **Data Components** (eigener Component-Typ `genesis:sample` usw.) |
| NBT lesen | `getInt(k)` | `getIntOr(k, def)`, `getCompoundOrEmpty(k)` |
| Capability-Registrierung | `RegisterCapabilitiesEvent` | automatisch |
| Item-Modelle | `models/item/*.json` | zusätzlich `items/*.json` (Item-Model-Definition) |
| Rüstungs-Texturen | `textures/models/armor/bioseal_layer_1/2.png` | `equipment/bioseal.json` + `textures/entity/equipment/humanoid(_leggings)/bioseal.png` |
| Loot/Tags-Ordner | `loot_tables/`, `tags/blocks/` | `loot_table/`, `tags/block/` |
| GUI-Zeichnen | `GuiGraphics.blit(...)`, `pose().mulPose` | `GuiGraphics.blit(RenderPipelines.GUI_TEXTURED, ...)`, Pose ist 2D-Matrix (Drehung weiter möglich) |

Die Item-Daten (Blutprobe, Gen-Material, Kontamination) werden im Kern als neutrale Daten-Klasse beschrieben. Jede Version speichert sie auf ihre Art (NBT bzw. Data Component).

---

## 2. Items

Spawn-Befehl: `/give @p genesis:<id> 1`. Textur: `assets/genesis/textures/item/<id>.png`. Registrierungs-Konstante = ID in GROSSBUCHSTABEN.

### 2.1 Medizin
| ID | Name (DE) | Stapel | Funktion |
|---|---|---|---|
| `syringe_empty` | Leere Spritze | 16 | Rechtsklick auf Spieler/Mob in Reichweite `syringe_interaction_range` (2,5): Blutabnahme, kostet Ziel 1 Herz. Ergibt Spieler- oder Tierprobe. Zustimmung nur bei `blood_sample_requires_consent=true`. |
| `blood_sample_player` | Spieler-Blutprobe | 1 | Daten: Quelle-UUID, Erreger + Stufe, Zeitpunkt. Eingang Zentrifuge. |
| `blood_sample_mob` | Tier-/Mob-Probe | 1 | Daten: Entity-Typ, Gen-Potenzial. Direkt in DNA Analyser **oder** über Zentrifuge 30 °C (höhere Reinheit, siehe 3.1). |
| `vaccine` | Impfung | 16 | Rechtsklick auf sich/anderen Spieler: 12 h Corona-Vollschutz (Spielzeit, siehe 13 Nr. 17). Galenica Table. |
| `medkit_normal` | Normales Medi Kit | 16 | +5 Herzen, unterdrückt Symptome (Husten, Atemnot, Müdigkeit) für 5 Min., heilt **„Infiziert“ Stufe 1–4**. Heilt **nicht** Corona und Herpes. |
| `cure_special` | Spezial-Heilmittel | 16 | 30 % Chance, „Infiziert“ bzw. Corona Stufe 5 zu heilen. Sonst verbraucht ohne Wirkung. |
| `cure_corona` | Corona-Medikament | 16 | Heilt Corona Stufe 1–4 zu 100 %. Galenica Table. |
| `antipyretic` | Fiebersenker | 16 | Senkt Körpertemperatur 5 Min. um bis zu 1,5 °C. Heilt nichts. |
| `thermometer` | Fiebermessgerät | 1 | Zeigt Körpertemperatur (°C) von sich/anderem Spieler. Kein Verbrauch. |
| `pill_capsule` | Pillenhülle | 64 | Bauteil für orale Medikamente. Rezept: aus `kelp_shell_dried`. |
| `soap` | Desinfektionsseife | 16 | 5 Min. −Ansteckung; reinigt eine kontaminierte Waffe (Waffe in Nebenhand). |
| `kelp_shell_raw` / `kelp_shell_dried` | Kelp Shell roh/getrocknet | 64 | Rohstoff Pillenhülle (Seetang → Ofen). |
| `sterile_fabric` | Sterile Fabric | 64 | Herstellung und Amboss-Reparatur aller BioSeal-Teile. Galenica Table. |

### 2.2 Schutzausrüstung
| ID | Name | Slot | Haltbarkeit | Schutz |
|---|---|---|---|---|
| `mask` | Schutzmaske | Kopf | 30 Min. **Tragezeit** (nicht Schaden), Anzeige als Haltbarkeitsbalken | Corona −80 % |
| `bioseal_helmet` | BioSeal Helm | Kopf | 210 | Atemwege/Aerosol −100 %; in 26.3 inkl. Atemfilter-Funktion |
| `bioseal_chest` | BioSeal Torso | Brust | 210 | Kontakt −100 %; in 26.3 inkl. Handschuh-Funktion |
| `bioseal_legs` | BioSeal Hose | Beine | 210 | Kontakt −100 % |
| `bioseal_boots` | BioSeal Stiefel | Füße | 210 | Boden-Kontamination −100 % |
| `bioseal_gloves` | BioSeal Handschuhe | Curios `hands` | 210 | sichere Blutabnahme. **Nur 1.20.1 mit Curios** |
| `bioseal_filter` | BioSeal Atemfilter | Curios `head` | 210 | Zusatz-Partikelschutz. **Nur 1.20.1 mit Curios** |

**Integrität** = Summe(Haltbarkeit/Max der getragenen Teile) ÷ Anzahl Pflichtteile. Pflichtteile: 6 (1.20.1 mit Curios), sonst 4. Fehlende Teile zählen 0. Neuberechnung nur bei `LivingEquipmentChangeEvent` bzw. Curios-Wechsel, gespeichert in den Spieler-Daten.

| Integrität | Wirksamer Schutz |
|---|---|
| 100 % | 100 % (Superviren: Restrisiko `bioseal_supervirus_chance` = 0,02) |
| 90–99 % | 95–99,5 % |
| 50–89 % | entspricht Integrität |
| unter 50 % | Hälfte der Integrität (praktisch wirkungslos) |

Der Masken-Tick-Handler prüft **ausschließlich** `genesis:mask` (nie BioSeal-Helm, nie fremde Helme).

### 2.3 Plasma, Seren, Proben (alles Items, keine Flüssigkeiten)
| ID | Name | Herkunft | Farbe | Verwendung |
|---|---|---|---|---|
| `plasma_clean` | Reines Blutplasma | Zentrifuge 20 °C, gesunder Spieler | #F5E6A3 | Inkubator → Basis-Serum |
| `plasma_infected` | Infiziertes Plasma | Zentrifuge 37/39 °C, Spieler Stufe 1–4 | #C8A050 | Inkubator → Viren-Probe |
| `plasma_viral_high` | Hochvirales Plasma | Spieler Stufe 5 / zombifiziert, Wither | #3D0A0A | Kampfstoffe. Wer es 30 Min. im Inventar trägt, wird infiziert (Countdown im Tooltip). |
| `plasma_concentrate` | Plasma-Konzentrat | Zentrifuge 4 °C mit `plasma_clean` | #D4A000 | seltene Medikamente, LEGENDARY-Gene |
| `serum_base` | Basis-Serum | Inkubator aus `plasma_clean` + Zellmedium | #F0F0F0 | Impfstoffe, Medikamente |
| `cerebrospinal_fluid` | Rückenmarksflüssigkeit | Zentrifuge 39 °C mit Zombie-/Witherskelett-Probe | #B8C8D8 | DNA Analyser: Zombievirus-Analyse |
| `lymph_fluid` | Lymphflüssigkeit | Zentrifuge 30 °C mit Säugetier-Probe | #E8E0C0 | DNA Analyser: Immun-Gene mit höherer Reinheit |
| `cell_medium_clean` | Zellmedium | Galenica Table | – | Inkubator Slot 1 |
| `pathogen_sample_viral` | Viren-Probe | Inkubator | – | DNA Analyser |
| `pathogen_sample_bacterial` | Bakterien-Probe | Inkubator | – | **Reserviert** für bakterielle Erreger (V2.0/Addons). Die 3 Launch-Erreger sind Viren. |
| `pathogen_concentrate` | Erreger-Konzentrat | Inkubator, Viren-Probe + hochvirales Plasma | – | Military Warheads Table |

### 2.4 DNA und Gene
| ID | Name | Funktion |
|---|---|---|
| `gene_material_raw` | Rohes Gen-Material | Daten: Gen-ID, Reinheit. Stapelt nur mit gleichem Gen. |
| `plasmid_carrier` | Plasmid-Träger | Bauteil DNA Breeder |
| `plasmid_syringe_empty` | Plasmid-Spritze (leer) | Bauteil |
| `plasmid_syringe_filled` | Plasmid-Spritze (gefüllt) | **Allgemeine** Spritze für Addon-Gene (Daten: Gen-ID) |
| `gene_<name>` (16×) | Gen-Spritzen der Launch-Gene | Rechtsklick: Gen injizieren. Eigene Texturen je Gen. |

### 2.5 Biologische Kampfstoffe
3 Erreger × 3 Formen + 3 leere Hüllen. Farben: **Herpes lila, Zombie grün, Corona orange**.

| Form | IDs | Verhalten | V1.0? |
|---|---|---|---|
| Pfeil | `bioagent_arrow_<erreger>` | Vanilla-Bogen/-Armbrust. Treffer infiziert. Corona-Pfeil erzeugt beim Blocktreffer eine Gaswolke. Schütze infiziert sich nicht. Stapel 16. | ✅ |
| Granate | `bioagent_grenade_<erreger>` | Werfen wie Schneeball, Aufprall = Wolke (alle 3 Erreger). | ✅ |
| RPG | `bioagent_rpg_<erreger>` | **Braucht einen Werfer, der im Original fehlt.** [BESTÄTIGT 27.11.] eigener `bioagent_launcher` in V1.x. | V1.x |
| Hüllen | `bioagent_casing_arrow/grenade/rpg` | Eingang Warheads Table | ✅ |

`allow_pvp_bioweapons=false` (Standard): Herstellung und Einsatz möglich, aber **keine** Infektion bei Spielern. Mobs/NPCs werden infiziert.

---

## 3. Maschinen (7 Maschinen + Dispenser)

Alle Maschinen: BlockEntity, Forge Energy, eigene GUI, Ausrichtung (Vorderseite zum Spieler), Zustand `active` (aktive Front-Textur). Abbau gibt Eingänge zurück, Fortschritt geht verloren. GUI offen/zu ändert nichts am Prozess.

| Block-ID | Name | RF gesamt | Dauer | GUI-Stil |
|---|---|---|---|---|
| `centrifuge` | Zentrifuge | 1000 + \|T\|×100 | 3600 t (3 Min.) | Terminal 512×256 |
| `incubator` | Inkubator | 1000 | 3600 t | MC-Stil 256×256 |
| `dna_analyser` | DNA Analyser | 1000 | 3600 t | Terminal 512×256 |
| `dna_breeder` | DNA Breeder | 2000 | 6000 t (5 Min.) | MC-Stil |
| `desinfector` | Desinfector | 500 | 2400 t | MC-Stil |
| `galenica_table` | Galenica Table | 100 je Herstellung | je Rezept | MC-Stil |
| `military_warheads_table` | Military Warheads Table | 500 | 2400 t | MC-Stil, militärisch |
| `bioagent_dispenser` | Bioagent Dispenser | – (Redstone) | – | 1 Slot |

### 3.1 Zentrifuge
**Temperatur:** Die Maschine hat eine eigene Temperatur. Der Spieler stellt am Regler eine Zieltemperatur (−10 … +60 °C) ein. Die Maschine heizt bzw. kühlt mit 1 °C/s darauf zu. Biom, Jahreszeit (Serene Seasons, optional), Prozesswärme (+0,5 °C je 10 % Fortschritt) und Energiewärme verschieben die Ist-Temperatur. Der Prozess läuft **nur**, solange |Ist − Ziel| ≤ 2 °C. Sonst **pausiert** er mit `TEMPERATURE MISMATCH`, ohne Verlust.

**Start-Regel:** Passt die Zieltemperatur nicht zur Probe (Tabelle), startet der Prozess **nicht** (kein Verlust, kein Ausgang).

| Eingang | Ziel-Ausgang | Ziel-°C | RF gesamt |
|---|---|---|---|
| Spieler-Probe gesund | `plasma_clean` | 20 | 3000 |
| `plasma_clean` | `plasma_concentrate` | 4 | 1400 |
| beliebige Probe | Kryokonservierung (Probe verliert keine Frische) | −5 | 1500 | 
| Spieler-Probe Corona | `plasma_infected` (Corona) | 37 | 4700 |
| Spieler-Probe Herpes | `plasma_infected` (Herpes) | 37 | 4700 |
| Säugetier-Probe | `lymph_fluid` | 30 | 4000 |
| Zombie-/Infiziert-Probe | `cerebrospinal_fluid` / `plasma_viral_high` | 39 | 4900 |
| Tier-Probe (seltene Gene) | `gene_material_raw` RARE+ | 45 | 5500 |
| `gene_material_raw` | PCR: 1 → 2 Stück (gleiches Gen, −10 Reinheit) | 55 | 6500 |

Die RF-Werte folgen genau der Formel `1000 + |T| × 100` (in `core/GenesisMath.centrifugeEnergy` umgesetzt und geprüft).

**Genetic Purity (0–100):** Grundwert der Probe (rein 70, infiziert 50, hochviral 30) + bis zu 30 für Temperatur-Genauigkeit, gemittelt über den Lauf. ≥ 90: seltene Gene möglich. 50–89: Standard. < 50: Ausgang wird vernichtet (`centrifuge_low_purity_destroys`).

**GUI** (Terminal, schwarz/industriell, Neon): Titel „CENTRIFUGE CONTROL v0.1 | GENESIS POINT ZERO SYSTEMS“, 1 Eingang links, 3 Ausgänge rechts (DNA/Biohazard/Virus-Hintergrund), drehendes Rad Mitte (eigene PNG, per Matrix gedreht, 3°/Frame), Klappe fährt bei Start zu, Temperatur-Regler, Ist-Temperatur (blinkt rot außerhalb der Toleranz), Purity, RF-Anzeige, Status-Laufband (STANDBY / PROCESSING / TEMPERATURE MISMATCH / INSUFFICIENT POWER / COMPLETE), Warnbereich. Partikel (Dampf) optional per Config. Ist in beiden Versionen umsetzbar.

**Texturen:** `centrifuge_front.png`, `centrifuge_front_active.png` (+ `.mcmeta`), `_side`, `_top`, `_bottom`, `textures/gui/centrifuge.png` (512×256), `textures/gui/centrifuge_wheel.png`.

### 3.2 Inkubator
Slot 1 Zellmedium, Slot 2 Plasma/Probe. Eigene Zieltemperatur wie Zentrifuge (Pflicht). Ausgang: Viren-Probe / Basis-Serum / Erreger-Konzentrat. GUI: Status-Panel (RF, Temperatur, Live-Linien-Graph der Erreger-Konzentration), Regler mit −/+, Knöpfe KULTIVIERUNG STARTEN / GEN-ISOLIERUNG STARTEN, Fortschrittsbalken, Ergebnis-Panel, Meldungszeile. V2.0: Mutation durch längere Inkubation.

| Eingang | Ausgang | °C |
|---|---|---|
| Zellmedium + `plasma_clean` | `serum_base` | 37 |
| Zellmedium + `plasma_infected` | `pathogen_sample_viral` (Erreger übernommen) | 37 |
| `pathogen_sample_viral` + `plasma_viral_high` | `pathogen_concentrate` | 39 |

### 3.3 DNA Analyser
Eingang: Viren-Probe → **Erregerprofil** (Daten-Item, z. B. für Impfstoff-Rezepte). Tier-Probe / Lymphe / Rückenmark → `gene_material_raw` des passenden Gens (Mob-Zuordnung 5.4). Reinheit der Probe bestimmt die Chance auf seltene Gene.

### 3.4 DNA Breeder
Eingang: `gene_material_raw` (Menge je Seltenheit) + `plasmid_carrier` + `plasmid_syringe_empty` → Gen-Spritze.

| Seltenheit | Menge | Erfolg | Config |
|---|---|---|---|
| COMMON | 16 | 100 % | `breed_success_common` |
| UNCOMMON | 16 | 80 % | `breed_success_uncommon` |
| RARE | 8 | 40 % | `breed_success_rare` |
| EPIC | 4 | 10 % | `breed_success_epic` |
| LEGENDARY | 4 | 2 % | `breed_success_legendary` |

Misserfolg: Gen-Material vernichtet, Träger und Spritze bleiben. **Kombination:** 2 Gen-Spritzen → 1 Kombi-Spritze mit beiden Genen (Erfolg = Produkt der beiden Raten). Alle Gene sind kombinierbar.

### 3.5 Desinfector
Kontaminierte Waffe + Seife → saubere Waffe (2 Min.). Rechtsklick mit leerer Hand: 5 Min. Händedesinfektion.

### 3.6 Galenica Table
Herstellung aller Medikamente, Impfungen, Zellmedium, Sterile Fabric, Pillenhüllen-Rezepte. 100 RF je Herstellung. Rezepte als Datapack-JSON (eigener Rezepttyp `genesis:galenica`), in beiden Versionen gleich aufgebaut.

### 3.7 Military Warheads Table
Erreger-Konzentrat bzw. hochvirales Plasma + Hülle → Kampfstoff (Daten: Erreger, Wolkenradius, Dauer). Immer herstellbar. PvP-Wirkung nur mit `allow_pvp_bioweapons=true`.

### 3.8 Bioagent Dispenser
1 Slot, feuert bei Redstone-Signal einen Kampfstoff-Pfeil geradeaus (wie Vanilla-Dispenser, Richtung = Platzierung). Für Fallen und Horror-Szenarien.

### 3.9 Corona-Gaswolke
Kugel, **Radius 2,5** (5 Blöcke Durchmesser, `bioagent_cloud_radius`), Dauer zufällig 60–120 s, orange halbtransparente Partikel (`genesis:bioagent_cloud`). Jede Sekunde: 30 % Infektionschance für jede ungeschützte Entity im Radius. BioSeal verringert nach Integrität. Umsetzung: eigene Entity auf Basis `AreaEffectCloud`.

---

## 4. Krankheitssystem

Prüfungen laufen **nie jeden Tick**, sondern im Intervall `infection_check_interval_ticks` (20). Nähe-Suche nur um Spieler herum (Performance bei 50+ Spielern).

### 4.1 „Infiziert“ (allgemein, Zombie-Wunden, verseuchte Waffen)
| Stufe | Dauer | Schaden | Heilung |
|---|---|---|---|
| 1 | 10 Min. | – (ansteckend) | Medi Kit |
| 2 | 10 Min. | 0,5 Herz / 10 s | Medi Kit |
| 3 | 20 Min. | 1,5 Herzen / 20 s | Medi Kit |
| 4 | 5 Min. | – (letzte Chance) | Medi Kit |
| 5 | 5 Min. | 3 Herzen / Min. | Spezial-Heilmittel (30 %) – sonst **Zombifizierung** |

Auslöser: Zombie-Angriff (99 %, `zombie_bite_infection_chance`), Angriff mit kontaminierter Waffe, Kontakt mit Zombifizierten.

### 4.2 Corona (SARS-CoV-2)
Inkubation 3–5 Min. (zufällig), schon in der Inkubation ansteckend. 5 Stufen mit den Dauern aus 4.1. Ansteckung pro Prüfung: 1–2 Blöcke 30 %, 3–5 Blöcke 10 %, darüber 0,5 %. Maske −80 % (nah also 6 %). Impfung: 0 % für 12 h. Gene wirken multiplikativ (Summe gedeckelt bei −95 %). Symptome: Husten-Sound, Atemnot (Langsamkeit, weniger Sprungkraft), Fieber, Müdigkeit (Abbau-/Angriffs-Malus). Heilung Stufe 1–4: Corona-Medikament. Stufe 5: Spezial-Heilmittel 30 %, sonst Fiebertod. Serene Seasons: Kälte −30 %, Hitze +20 % Fieberanstieg.

### 4.3 Fieber
| Corona-Stufe | Temperatur | Effekt |
|---|---|---|
| 1 | 36,6 °C | – |
| 2 | 37,0 °C | – |
| 3 | 39,0 °C | Müdigkeit (Abbau −1) |
| 4 | 41,0 °C | Schwäche, Langsamkeit, Hunger |
| 5 | 41,9 → 44,0 °C in 5 Min. | ab 44,0 °C Tod (mit `gene_fever_tolerance` erst ab 45,0 °C, siehe 13 Nr. 21) |

Die Temperatur nähert sich dem Stufenwert langsam an (0,1 °C pro Prüfung). Alle 10 Min. 5 % Chance auf ±0,2 °C Schwankung. Fiebersenker senkt temporär.

### 4.4 Herpes (HSV)
- **Lebenslang**, bleibt nach dem Tod (`herpesPresent` persistent). Entfernung **nur** über `gene_dna_cleanse_herpes`. Config `herpes_cleared_on_death` (Standard `false`) erlaubt Servern die alte Variante „Tod entfernt Herpes“.
- Ausbruch: tägliche Prüfung je Minecraft-Tag (24.000 Ticks), 15 %. Auslöser zusätzlich: Kampf, Hunger < 3, Fieber > 39 °C.
- Stufe 1: alle 10 Min. 2 s Betäubung + Kratz-Sound. Stufe 2 (chronisch): alle 5 Min.
- Während Ausbruch: Abbau −20 %, Gen-Effekte Speed/Mining aus (siehe 5.5).
- Silent Spread: 5 % pro Sekunde bei Nahkontakt ohne Ausbruch. Kampfstoff: 100 %.
- Infizierbar: Spieler, Dorfbewohner, NPCs, Tiere. Gespeichert als Capability an `LivingEntity` (nur wenn tatsächlich infiziert, um Speicher zu sparen).
- `gene_herpes_suppression`: Ausbrüche −80 %.

### 4.5 Zombifiziert
- Auslöser: „Infiziert“ Stufe 5 ohne Heilung nach 5 Min. Event `ZombificationEvent` (abbrechbar).
- Dauer 1 h Spielzeit, danach Tod. Keine Heilung.
- 100 % Ansteckung bei Kontakt (Radius `zombie_contact_radius` 1,5, Pflichtwert).
- **Umsetzung für Spieler** (Spieler haben keine KI): Vanilla-Zombies greifen Zombifizierte nicht an, Dorfbewohner/NPCs fliehen bzw. Wachen greifen an, der Spieler bekommt Stärke + Hunger + Sonnenschaden, jeder seiner Treffer infiziert. Infizierte Mobs/NPCs (nicht Spieler) bekommen eine KI-Erweiterung: Sie greifen Nicht-Infizierte an.
- Server-Nachricht (`zombie_broadcast_message`).
- **Anti-Exploit:** max. 5 Zombie-Tode, beim 6. eine Zwangspause von 60 Min. Umgesetzt als **Zuschauer-Modus** bis Ablauf (der Respawn-Knopf lässt sich nicht sauber sperren). Danach Rückkehr in den vorherigen Spielmodus, Zähler auf 0.
- NPCs (Custom NPCs, nur 1.20.1): Infektion nur durch Spieler, nie von allein. Impf- und heilbar.

### 4.6 Waffen-Kontamination
Zombie töten: 40 %. Infizierte Entity schlagen: 100 %. Waffe trägt Daten „kontaminiert mit <Erreger> seit <Spielzeit>“, Tooltip mit Restzeit. Liegt sie 2 h im eigenen Inventar → „Infiziert“ Stufe 1. Auto-Reinigung nach 2 h außerhalb des Inventars (wird beim Aufheben anhand der Spielzeit geprüft). Reinigung: Desinfector oder Seife. Bloße Hand überträgt nichts. Speicherung nur am Item (die doppelte UUID-Liste in den Spieler-Daten entfällt).

---

## 5. DNA- und Gen-System

- Gene werden aus Tierproben gewonnen, im DNA Breeder aufbereitet und injiziert.
- **Gen-Limit** `gene_limit_default` 10, absolutes Maximum 20. Überschreitung: `REJECT` (Standard, Meldung) oder `REPLACE_OLDEST`.
- **Alle Gene sind mit allen kombinierbar.** `isCompatibleWith()` gibt standardmäßig `true` zurück, Addons dürfen einschränken.
- **Gene nach dem Tod:** bleiben erhalten (`genes_kept_on_death=true`). [BESTÄTIGT 27.11.]
- **Gen entfernen:** Im Original fehlt ein Weg, die REJECT-Meldung verweist aber darauf. Vorschlag: Item `plasmid_syringe_purge` („Gen-Löscher“), entfernt das zuletzt injizierte Gen (Galenica Table, teuer). [BESTÄTIGT 27.11.]
- Gen-Registry: eigene Registry im GLibs-Paket. Addons registrieren in `FMLCommonSetupEvent`, danach wird sie eingefroren. In beiden Versionen gleich.
- Langfristig 100–1000 Gene, über Addons.

### 5.1 Kategorien und Seltenheiten
Kategorien: `IMMUNITY`, `ABILITY`, `MODIFIER`, `SPECIAL`. Seltenheiten: `COMMON`, `UNCOMMON`, `RARE`, **`EPIC`** (neu, vom DNA Breeder benutzt), `LEGENDARY`.

### 5.2 Die 16 Launch-Gene
| Gen | Effekt | Seltenheit | Reales Vorbild |
|---|---|---|---|
| `gene_corona_immunity` | Corona-Ansteckung −70 % | RARE | Fledermaus: starke Interferon-Antwort |
| `gene_herpes_suppression` | Herpes-Ausbruch −80 % | UNCOMMON | Katze: NK-Zellen halten Herpes latent |
| `gene_zombie_resistance` | Zombievirus-Infektion −50 % | UNCOMMON | Schwein: ACE2-Varianten |
| `gene_fever_tolerance` | Fiebertod erst ab 45 °C, Fieberschaden verzögert | UNCOMMON | Kamel: Kerntemperatur bis 41 °C |
| `gene_broad_immunity` | alle Infektionen −25 % | LEGENDARY | Hai: IgNAR-Antikörper |
| `gene_night_vision` | dauerhafte Nachtsicht | COMMON | Tapetum lucidum |
| `gene_speed_boost` | Speed I (aus bei Herpes-Ausbruch) | RARE | Gepard |
| `gene_water_breath` | Wasseratmung | COMMON | Axolotl: Kiemen + Lunge |
| `gene_jump_boost` | Sprungkraft (aus bei Corona-Atemnot) | UNCOMMON | Känguru: Sehnen-Energiespeicher |
| `gene_mining_speed` | Eile I (bei Herpes-Ausbruch −20 % überlagert) | COMMON | Maulwurf |
| `gene_strength` | Stärke I (aus ab „Infiziert“ Stufe 3) | RARE | Bär: Muskelquerschnitt |
| `gene_regeneration` | Regeneration (1 Herz / 10 s), Stufenschaden −50 % | RARE | Axolotl: Blastema |
| `gene_fall_damage` | kein Fallschaden | COMMON | Katze: Umkehrreflex |
| `gene_dna_cleanse_herpes` | entfernt Herpes einmalig und dauerhaft | LEGENDARY | CRISPR-Gentherapie (synthetisch) |
| `gene_pathogen_detect` | Anzeige: infizierte Entities in 15 Blöcken leuchten | UNCOMMON | Hund: 300× Geruchsrezeptoren |
| `gene_temperature_adapt` | Fieberanstieg −50 % | UNCOMMON | Eisbär + Wüstenfuchs |

(`gene_dna_cleanse_herpes` ist ein Einmal-Effekt und zählt nicht zum Gen-Limit.)

### 5.3 Wechselwirkungs-Matrix
| Gen | Corona | Herpes | Zombievirus | Infiziert allg. |
|---|---|---|---|---|
| corona_immunity | −70 % | – | – | – |
| herpes_suppression | – | Ausbruch −80 % | – | – |
| zombie_resistance | – | – | −50 % | – |
| fever_tolerance | Tod erst 45 °C | – | – | – |
| broad_immunity | −25 % | Ausbruch −25 % | −25 % | −25 % |
| speed_boost | – | aus bei Ausbruch | – | – |
| jump_boost | aus bei Atemnot | – | – | – |
| mining_speed | – | −20 % bei Ausbruch | – | – |
| strength | – | – | aus ab Stufe 3 | – |
| regeneration | Stufenschaden −50 % | – | – | Schaden −50 % |
| dna_cleanse_herpes | – | entfernt | – | – |
| pathogen_detect | zeigt an | zeigt an | zeigt an | zeigt an |
| temperature_adapt | Fieber −50 % | – | – | – |
| night_vision, water_breath, fall_damage | – | – | – | – |

### 5.4 Tier-Quellen (Mob → Gen)
Jedes Gen hat eine **Vanilla-Quelle**, damit es auch in 26.3 ohne Tier-Mods funktioniert. In 1.20.1 kommen die Pack-Tiere als bevorzugte Quellen dazu. Vollständige, gegen die echten Mod-Dateien geprüfte Liste: `docs/GPZ_Mob_Registry_v1.0.md`.

| Gen | Vanilla (beide Versionen) | Zusätzlich 1.20.1 (Pack) |
|---|---|---|
| corona_immunity | `minecraft:bat` | – |
| herpes_suppression | `minecraft:cat`, `minecraft:ocelot` | – |
| zombie_resistance | `minecraft:pig`, `minecraft:hoglin` | `naturalist:boar` (primär) |
| fever_tolerance | `minecraft:camel` | – |
| broad_immunity | `minecraft:elder_guardian` | `naturalist:great_white_shark` (primär), `alexsmobs:frilled_shark`, `alexsmobs:hammerhead_shark`, `naturalist:capybara` |
| night_vision | `minecraft:cat` | `alexsmobs:potoo` |
| speed_boost | `minecraft:horse` | `alexsmobs:tiger`, `alexsmobs:snow_leopard`, `naturalist:tiger` |
| water_breath | `minecraft:axolotl` | – |
| jump_boost | `minecraft:goat`, `minecraft:rabbit` | `alexsmobs:kangaroo` (primär), `naturalist:giraffe` |
| mining_speed | `minecraft:sniffer` (26.3 zusätzlich `minecraft:armadillo`) | `naturalist:mole` (primär) |
| strength | `minecraft:polar_bear` | `alexsmobs:grizzly_bear`, `naturalist:bear`, `naturalist:black_bear`, `alexsmobs:gorilla`, `naturalist:lion` |
| regeneration | `minecraft:axolotl` | – |
| fall_damage | `minecraft:cat`, `minecraft:chicken` | `alexsmobs:sugar_glider` |
| pathogen_detect | `minecraft:wolf` | – |
| temperature_adapt | `minecraft:polar_bear`, `minecraft:fox` | – |
| dna_cleanse_herpes | synthetisch (DNA Breeder aus Herpes-DNA + Enzym-Träger) | – |

Die Zuordnung liegt als Datapack-JSON vor (`data/genesis/gene_sources/*.json`). Packs und Addons können sie erweitern, ohne Code.

---

## 6. GLibs-API (eingefroren ab v1.0)

**IPathogen:** `getId()`, `getMaxStage()` (5), `getTransmissionType()` (DROPLET/CONTACT/BIOLOGICAL_WEAPON), `getInfectionChance(distance, genes)`, `onTick(LivingEntity, stage)`, `canHeal(LivingEntity, stage, ItemStack)`, `rollIncubationTicks(random)`, `isContagiousDuringIncubation()`, `getDisplayName()`. Arbeitet mit `LivingEntity` statt nur `ServerPlayer`, weil Herpes und Zombievirus auch Tiere und NPCs infizieren.

**IGene:** `getId()`, `getCategory()`, `getRarity()`, `getSourceKey()`, `onApply(ServerPlayer)`, `onRemove(ServerPlayer, RemoveReason)`, `onTick(ServerPlayer)` (im Intervall), `getPathogenInteractions()` (Erreger-ID → Multiplikator), `isCompatibleWith()` (Standard `true`), `getDisplayName()`.

**RemoveReason:** `DEATH`, `DNA_CLEANSE`, `INCOMPATIBLE`, `REPLACED` (neu), `ADMIN` (neu).

**Events** (abbrechbar außer GeneRemove): `PathogenInfectEvent`, `PathogenStageChangeEvent`, `ZombificationEvent`, `GeneApplyEvent`, `GeneRemoveEvent`, `PlayerBloodSampleEvent`, `WeaponContaminateEvent`, `FeverChangeEvent` (nur bei Änderung ≥ 0,1 °C, nicht jeden Tick), `HerpesOutbreakEvent`. 1.20.1: über `MinecraftForge.EVENT_BUS`. 26.3: EventBus-7-Events mit eigenem `BUS`.

**Registries:** `GenesisRegistries.GENES` / `.PATHOGENS` (Text-ID → Objekt, Kern-Klasse `GenesisRegistry`). Launch-Inhalte trägt die Mod im Konstruktor ein, Addons in `FMLCommonSetupEvent`, eingefroren wird in `FMLLoadCompleteEvent`. In `getPathogenInteractions()` steht `genesis:all` für „gilt für alle Erreger“.

**Testbefehl** (Stufe 2): `/genesis registry`, `/genesis status [spieler]`, `/genesis temp <spieler> <°C>`, `/genesis gene list|add|remove|clear <spieler> [gen]`, `/genesis pathogen infect|cure <spieler> <erreger>`, `/genesis pathogen stage <spieler> <stufe> <erreger>`.

**BookAPI:** `registerManualEntry(category, entry)` für Addon-Seiten. Erreger-, Gen- und Maschinenseiten erzeugt das Buch selbst aus den Registries.

### 6.1 Spieler-Daten (umgesetzt in beiden Versionen)
| Feld | Typ | Nach Tod |
|---|---|---|
| activePathogens | Erreger-ID → {stage, timer, incubation} | gelöscht |
| activeGenes | Liste Gen-IDs | bleibt (Config) |
| bodyTemperature | float, 36,6 | zurückgesetzt |
| zombificationDeathCount | int | bleibt |
| zombificationCooldownEnd | long (Spielzeit) | bleibt |
| vaccineExpiry | long (Spielzeit) | gelöscht |
| herpesPresent | boolean | **bleibt** |
| herpesOutbreakStage | int | gelöscht |
| disinfectionExpiry | long | gelöscht |
| bioseal_integrity | float | neu berechnet |

`PlayerEvent.Clone` ist in beiden Versionen umgesetzt (`player/PlayerDataEvents.java`): Beim Tod werden nur die „bleibt“-Felder kopiert, beim Dimensionswechsel alles.

---

## 7. Buch „Genesis Kodex“ (eigene Umsetzung)

Patchouli gibt es für Forge 26.3 nicht. Deshalb bekommt Genesis Point Zero ein **eigenes Buch-Item mit eigener Oberfläche**, gleich in beiden Versionen:
- Zwei Bücher wie geplant: **Erreger-Buch** (eine Seite je Erreger, echte medizinische Infos) und **DNA-Buch** (eine Seite je Gen mit Tier-Quelle, Vorbild, Effekt, Wechselwirkung).
- Seiten werden zur Laufzeit **direkt aus den Registries** erzeugt (das war mit Patchouli so nicht möglich). Neue Addon-Gene erscheinen automatisch.
- Manuelle Kapitel (Lore, Infektionsschutz, Maschinen, Glossar) als JSON in `assets/genesis/kodex/<sprache>/`.
- Rezepte stehen im Buch. Das ersetzt in 26.3 die fehlende JEI-Anzeige.
- Sprachen über die normalen Lang-Dateien, Fallback `en_us`.

---

## 8. Erreger-Wertetabellen Real vs. MC
Unverändert aus dem Original übernommen (Abschnitt 8.1–8.3 mit Quellen: NCBI PMC7553786, PMC7543342, PMC7323562, PMC5117635, PMC7975959, WHO Fact Sheets). Alle MC-Werte sind in der Config einstellbar.

---

## 9. Config `genesis-common.toml`
Alle Schlüssel aus dem Original, Präfix-Gruppen `[infection]`, `[seasons]`, `[machines]`, `[genes]`, `[server]`. Neu bzw. geändert:

| Schlüssel | Standard | Grund |
|---|---|---|
| `herpes_cleared_on_death` | false | Widerspruch Tod/Herpes aufgelöst |
| `genes_kept_on_death` | true | im Original offen |
| `zombie_bite_infection_chance` | 0.99 | Wert aus 8.3 als Config |
| `bioseal_supervirus_chance` | 0.02 | in 9 gefehlt |
| `bioagent_cloud_radius` | 2.5 | einheitlich |
| `breed_success_epic` | 0.10 | EPIC ergänzt |
| `vaccine_duration_ticks` | 864000 (12 h) | Einheit festgelegt |
| `vaccine_requires_consent`, `blood_sample_requires_consent` | false | einheitlich (2 von 3 Stellen) |
| ~~`centrifuge_wrong_temp_destroys_input`~~ | – | entfernt (wie im Original beschlossen) |

Bereits umgesetzt: Infektions-Grundwerte, Zombie-Radius, Gen-Limit, Gene-nach-Tod, PvP- und Zustimmungs-Schalter.

---

## 10. Texturen

| Typ | Empfehlung | Hinweis |
|---|---|---|
| Items | **128×128** (bis 512×512 möglich) | ~70 Items × 512² ≈ 70 MB Grafikspeicher plus Mipmaps. 128 sieht 8× schärfer aus als Vanilla und bleibt leicht. [BESTÄTIGT 27.11.] |
| Maschinen-Front | 256 oder 512 | animiert über `.mcmeta` |
| Maschinen-Seiten/Deckel | 256, Boden 128 | – |
| GUI Terminal | 512×256 | per `blit` mit Texturgröße |
| GUI MC-Stil | 256×256 | – |
| Rüstung am Spieler | 64×32 (oder Vielfache, z. B. 128×64) | 1.20.1: `textures/models/armor/bioseal_layer_1.png` (Helm, Brust, Stiefel) + `_layer_2.png` (Hose). 26.3: `equipment/bioseal.json`. **Korrektur:** Im Original war Layer 1/2 falsch zugeordnet. |
| Projektile | 256×256 | `textures/entity/` |
| DNA-Helix (`gene_material_raw`) | wie Items | Gold/Bronze |

`tools/generate_resources.py` erzeugt für alles 16×16-Platzhalter in Gruppenfarben. **Vorhandene Texturen werden nie überschrieben**, echte PNGs einfach mit gleichem Namen ablegen.

---

## 11. Roadmap

### V1.0 (Pflicht, Reihenfolge)
1. ✅ Projekt-Gerüst beider Versionen, gemeinsamer Kern, alle 64 Items + 8 Blöcke registriert, Creative Tab, DE/EN.
2. ✅ Spieler-Daten + `PlayerEvent.Clone` (beide Versionen).
3. ✅ GLibs-Grundschnittstellen `IGene`, `IPathogen` + API-Jar.
4. ✅ Registries (Gen, Erreger) + 9 Events + Gen-Verwaltung (Limit, REJECT/REPLACE_OLDEST, Gen-Löscher) + Dauer-Effekte der Gene + Testbefehl `/genesis` (beide Versionen, 27.11.).
5. ✅ Corona inkl. Fieber, Maske (30 Min. Tragezeit), Impfung, Thermometer, Medi Kit, Corona-Medikament, Spezial-Heilmittel, Fiebersenker, Fiebertod (eigener Schadenstyp), Testbefehle `/genesis status|temp|pathogen` (beide Versionen, 28.11.). Serene Seasons folgt mit Schritt 12.
6. ✅ Zentrifuge (BlockEntity, Forge Energy, Temperatur-Regler, 9 Rezepte, Reinheit, Terminal-GUI, Automatisierung oben/Seite rein, unten raus) + Spritze/Blutabnahme + Proben-Daten mit Tooltip (beide Versionen, 29.11.).
7. ✅ Inkubator (Temperaturregler, 37/39 °C), DNA Analyser (Erregerprofil, Gen-Material), DNA Breeder (Gen-Spritzen, Kombi-Spritzen, Erfolgsraten per Config), gemeinsame Terminal-GUI, Gen-Spritzen injizierbar (beide Versionen, 29.11.).
8. ✅ „Infiziert“ (Zombie-Biss 99 %, Schaden je Stufe), Zombifizierung (1 h, Stärke/Hunger/Sonnenbrand, Kontakt 100 %, Golems greifen an, Zombies nicht), Herpes (Ausbrüche, Betäubung, Silent Spread), Waffen-Kontamination (Tooltip, 2 h Regel, Seife), Hochvirales Plasma 30 Min., Anti-Exploit-Pause als Zuschauer – nur Spieler (beide Versionen, 29.11.).
9. ✅ BioSeal Suit: 4 Rüstungsteile (210 Haltbarkeit, Reparatur mit Sterile Fabric), in 1.20.1 Handschuhe/Atemfilter in Curios-Slots (optional, ohne Pflicht-Abhängigkeit), Integrität → Schutz laut Tabelle auf alle Ansteckungswege, sichere Blutabnahme, `bioseal_supervirus_chance` (beide Versionen, 29.11.).
10. ✅ Kampfstoffe Pfeil + Granate (Vanilla-Entities mit Erreger-Markierung), Gaswolke (60–120 s, Radius `bioagent_cloud_radius` 2,5, 30 %/s), Bioagent Dispenser (Werfer-Basis), Military Warheads Table (Konzentrat/Viral-Plasma + Hülle, Pfeil ×4), Mobs/Tiere/Dorfbewohner infizierbar (beide Versionen, 29.11.).
11. ✅ Galenica Table (Datapack-Rezepte `data/genesis/galenica/`), Desinfector, Genesis Kodex (2 Bücher) (beide Versionen, 03.12.).
12. ✅ Integrationen: Serene Seasons (beide), Tier-Mods/NPCs/Horror (1.20.1) fertig (03.12.), ungetestet mit den Mods. JEI-Anzeige (1.20.1, nur zur Compile-Zeit eingebunden) fertig, im Spiel ungetestet.
13. ✅ Rezepte: Werkbank und Ofen für alle nicht aus Maschinen stammenden Items und alle 8 Blöcke (aus `tools/generate_resources.py`, beide Versionen, 03.12.; im Spiel zu prüfen).

Nachtrag 03.12. (V1.0-Lücken geschlossen, beide Versionen, im Spiel ungetestet): Erreger-Erkennung (Glimmen nur für Gen-Träger), DNA-Reinigung züchtbar (Herpes-Erregerprofil = Herpes-DNA, Plasmid-Träger = Enzym-Träger, leere Plasmid-Spritze, Rate LEGENDARY), infizierte Mobs greifen an, Dorfbewohner fliehen vor Zombifizierten, Inkubator-Graph, Kodex mit Vorbild und Wechselwirkung, Abbau-Malus per Marker-Effekt auf Client und Server, Regeneration halbiert den Infiziert-Schaden.

### V1.x
RPG + Werfer, Gen-Löscher (falls bestätigt), Tier-Gen-Mapping erweitern, Impfung mit Zustimmungs-Chat, Kryo-Funktion ausbauen.

Stand 03.12.: V1.x umgesetzt (beide Versionen, im Spiel ungetestet): `bioagent_launcher` (verschießt RPG-Munition, Wolke ×2,5, 3 s Abklingzeit, 128 Schüsse), Zustimmung per Chat (`/genesisconsent`, 60 s; Schleichen gilt weiter), Kryo mit Wirkung über Config `sample_spoil_minutes` (Standard 0 = aus), 10 weitere Vanilla-Genquellen. Gen-Löscher bestand schon.

### V2.0
Erreger-Mutation, 50–100+ Gene, Gene für Mobs, weitere (bakterielle) Erreger, Addon-Dokumentation + Template-Repo `Victoriamangles/GPZ-Addon-Template`, weitere Sprachen.

### Verworfen (wie im Original)
Morphing als Spieler-Eigenschaft; Krankheit als NBT auf Tränken.

---

## 12. Code-Richtlinien (unverändert)
- Kommentare Deutsch, JavaDoc an jeder Methode, Klassen-JavaDoc an Schnittstellen/Registries (Zweck, wer implementiert, was nicht hinein gehört).
- Block-Kommentar vor komplexer Logik (warum, Fallstricke, Performance).
- NBT-Schlüssel als Konstanten mit Kommentar (Typ, Inhalt, persistent über Tod?).
- `// TODO [Victoriamangles]: …`
- Author-Block am Ende **jeder** Datei:
```
/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: <kurze Info>
 */
```

### 12.1 Bauen
- 1.20.1: JDK 17 (`C:\Users\666\.gradle\jdks\eclipse_adoptium-17-amd64-windows\jdk-17.0.18+8`, in `gradle.properties` eingetragen). `.\gradlew.bat build` in `forge-1.20.1`.
- 26.3: Gradle lädt JDK 25 selbst (Toolchain). Gradle selbst mit JDK 17 starten. `.\gradlew.bat build` in `forge-26.3`.
- Ergebnis jeweils in `build/libs/`: Mod-Jar + GLibs-Jar.
- Testen: `.\gradlew.bat runClient`.

---

## 13. Entscheidungsprotokoll (was gegenüber den Originalen geändert wurde)

| Nr. | Thema | Original | Jetzt | Grund |
|---|---|---|---|---|
| 1 | Namespace | `genesis:` (Design, Mobs) vs `qzmod:` (Registry) | `genesis` | Mehrheit + Paketname + Creative Tab. [BESTÄTIGT 27.11.] |
| 2 | Proben-IDs | `syringe_filled_player/mob` vs `blood_sample_player/mob` | `blood_sample_*` | Registry ist die ausführliche ID-Liste |
| 3 | Gen-Kombination | „alle kombinierbar“ vs „nur wenn kompatibel“ | alle, `isCompatibleWith()` Standard `true` | Designentscheidung 11.3 |
| 4 | EPIC | im Breeder, nicht im Enum | ergänzt | – |
| 5 | Zustimmung | false/false/true | false | 2 von 3 Stellen |
| 6 | Herpes und Tod | „Tod entfernt“ vs „bleibt nach Tod“ | bleibt, Config-Schalter | Realismus (lebenslange Latenz) |
| 7 | Maschinenzahl | 6 bzw. 7 | 7 + Dispenser | Warheads Table ist definiert |
| 8 | Gradle-Aufbau | Multi-Module glibs + qzmod | je Version ein Build, GLibs als API-Jar | zwei MC-Versionen, Gradle 8 vs 9 |
| 9 | Gaswolke | 3 Blöcke vs 2,5 | Radius 2,5 | Config-Wert |
| 10 | Mob-IDs | 33 nicht existierende IDs | korrigiert | gegen Mod-Jars geprüft |
| 11 | Buch | Patchouli, „auto-generiert“ | eigenes Buch | Patchouli fehlt in Forge 26.3; Laufzeit-Generierung mit Patchouli nicht möglich |
| 12 | Versionen | v0.2 / v0.4 / v0.7 | v1.0 | – |
| 13 | Medi Kit | „heilt keine Erreger“ vs „heilt Stufe 1–4“ | heilt „Infiziert“, nicht Corona/Herpes | beides vereinbar |
| 14 | Zombifizierter Spieler „KI“ | KI-Änderung am Spieler | Verhalten über Effekte + Mob-KI | Spieler haben keine KI |
| 15 | Respawn sperren | „Respawn blockiert“ | Zuschauer-Modus bis Ablauf | sauber umsetzbar |
| 16 | Gen entfernen | fehlt | Vorschlag Gen-Löscher | REJECT-Meldung braucht einen Weg. [BESTÄTIGT 27.11.] |
| 17 | Impfdauer „12 h“ | Einheit offen | 12 h Spielzeit (864.000 Ticks) | vorhersehbar, server-unabhängig. [BESTÄTIGT 27.11.] |
| 18 | Item-Daten | NBT | NBT (1.20.1) / Data Components (26.3) | NBT an Items gibt es seit 1.20.5 nicht mehr |
| 19 | Rüstungs-Layer | Layer 1 „Torso + Beine“ | Layer 1 Helm/Brust/Stiefel, Layer 2 Hose | Minecraft-Standard |
| 20 | Curios | 6 Teile, Fallback Nebenhand | 6 Teile mit Curios (1.20.1), sonst 4 Teile mit eingebauter Funktion | Curios fehlt in 26.3, Nebenhand unpraktisch |
| 21 | Fieber-Toleranz-Gen | „Fieberschaden ab 43 °C“ | Tod erst 45 °C, Schaden verzögert | 43 °C liegt unter der Todesgrenze 44 °C und hätte so keine Wirkung |
| 22 | Tier-Quellen | nur Pack-Mobs teils | jedes Gen mit Vanilla-Quelle | 26.3 hat die Tier-Mods nicht |
| 23 | RPG | Item ohne Werfer | V1.x mit Werfer | fehlende Abschussmöglichkeit |
| 24 | Waffen-Kontamination | NBT + UUID-Map im Spieler | nur am Item | doppelte Speicherung unnötig |
| 25 | Bakterien-Probe | im Workflow | reserviert für V2.0 | Launch-Erreger sind alle Viren |
| 26 | Zentrifugen-Ausgänge 4 °C/−5 °C/45 °C/55 °C | ohne Item | festgelegt (Tabelle 3.1) | sonst nicht baubar |
| 27 | Item-Texturen 512 | Pflicht | Empfehlung 128 | Grafikspeicher. [BESTÄTIGT 27.11.] |
| 28 | Mob-Tabelle Spawn-Befehl | `/give genesis:<mob>` | Mobs: `/summon <id>` | `/give` gilt nur für Items |
| 29 | Anzahl Launch-Gene | „14“ | 16 | Die Tabellen des Originals enthalten 16 Gene (5 Immunität, 8 Fähigkeiten, 3 Sonder) |
| 30 | Erreger „Zombievirus“ vs „Infiziert“ | zwei Spalten in der Matrix, aber ein Stufensystem (4.1) | ein Erreger `genesis:infected` (Zombievirus-Infektion, alle Auslöser aus 4.1) | Matrix-Spalten beschreiben dieselbe Infektion; `gene_zombie_resistance` −50 % und `gene_broad_immunity` −25 % wirken beide darauf |
| 31 | Atemnot schaltet `gene_jump_boost` ab | Stufe offen | ab Corona-Stufe 3 | Stufe 3 = 39 °C Fieber, erste spürbare Symptome |
| 32 | Gen-Kategorien je Gen | nur Anzahl genannt | Immunität: corona, herpes, zombie, fever_tolerance, broad · Sonder: regeneration, dna_cleanse_herpes, temperature_adapt · Rest Fähigkeit | passt zur Aufteilung 5/8/3; `MODIFIER` bleibt für Addons |
| 33 | Zustimmung beim Impfen (`vaccine_requires_consent=true`) | Ablauf offen | Ziel stimmt zu, indem es beim Impfen schleicht | ohne Chat-Dialog sofort spielbar; Zustimmungs-Chat bleibt V1.x |
| 34 | Corona-Fernansteckung „über 5 Blöcke 0,5 %“ | ohne Obergrenze | bis `corona_max_distance` 16 Blöcke | Leistung: Suche nur im Umkreis |
| 35 | Husten-Sound | ohne Datei | eigenes Sound-Event `genesis:corona_cough`, vorerst Vanilla-Klang (Panda-Niesen, tiefer) | eigene .ogg später ohne Code-Änderung |
| 36 | Corona-Symptome je Stufe | nur Liste | ab 2 Husten, ab 3 Langsamkeit + Abbaulähmung (Atemnot, Müdigkeit), ab 4 zusätzlich Schwäche + Hunger | passt zur Fiebertabelle 4.3 |
| 37 | Medi Kit / Fiebersenker / Spezial-Heilmittel | Wirkung beschrieben | Medi Kit heilt nur „Infiziert“ 1–4; Spezial-Heilmittel nur auf Stufe 5 (sonst nicht verbraucht); Fiebersenker senkt das Ziel 5 Min. um 1,5 °C, nie unter 36,6 °C | eindeutige Regeln |
| 38 | Zentrifugen-Temperatur | Einflüsse ohne Zahlen | Regler 1 °C/s (nur mit Strom); Umgebung = Biom-Grundtemperatur × 25 °C, zieht 1 %/s; Prozesswärme +0,05 °C/s je 10 % Fortschritt | ohne Zahlen nicht baubar; Simulation: Lauf bleibt beherrschbar |
| 39 | Zentrifugen-Energie | RF gesamt | Speicher 20.000 RF, Eingang 200 RF/t, Verbrauch gleichmäßig über 3600 t; Regler ohne Extrakosten | Tabellenwerte werden exakt verbraucht (simuliert) |
| 40 | Rezeptwahl | Eingang + Temperatur | genau eine Zieltemperatur je Rezept; 39 °C: Spieler „Infiziert“ → `plasma_viral_high`, Zombie-Mob → `cerebrospinal_fluid`; 45 °C: Reinheit ≥ 90 → RARE+-Gen, sonst häufiges Gen des Tiers | Tabelle 3.1 eindeutig gemacht |
| 41 | Blutabnahme an sich selbst | fehlt | Schleichen + Rechtsklick in die Luft | sonst keine eigene Probe möglich |
| 42 | Zentrifugen-GUI | 512×256-Textur | 256×222, vorerst ohne Textur gezeichnet (Terminal-Stil, Rad, Laufband) | Textur kann später ohne Logik-Änderung kommen |
| 43 | Analyse-Ausbeute | fehlt | `gene_material_raw` je Analyse: häufig/ungewöhnlich 4, selten 2, episch/legendär 1; Lymphe +10 Reinheit | Breeder braucht 16/16/8/4/4 – mehrere Analysen nötig |
| 44 | Erregerprofil | fehlt | neues Item `pathogen_profile` aus Viren-Probe, infiziertem Plasma oder Liquor (Liquor ohne Daten = „Infiziert“) | Ausgang des Analysers für Erreger |
| 45 | Kombi-Fehlschlag | offen | Erfolg = Produkt aller Raten; Misserfolg: zweite Spritze verloren, erste bleibt | Risiko ohne Totalverlust |
| 46 | Breeder-Ausgang | – | Launch-Gen → eigenes Item `gene_<name>`; Addon-Gen und Kombi → `plasmid_syringe_filled` mit Gen-Daten | passt zu 1.4 |
| 47 | Labor-GUI | je Maschine eigene Textur | eine gemeinsame Terminal-GUI 256×222 für Inkubator/Analyser/Breeder (Regler nur Inkubator) | weniger Code, Textur später |
| 48 | Inkubator-Reinheit | fehlt | Grundwert der Probe −30 + bis 30 je Temperaturgenauigkeit (wie Zentrifuge); unter 50 → Proben verloren | gleiche Regel wie Zentrifuge |
| 49 | Eigene Blockmodelle | – | neue Maschinenmodelle später mit Blockbench (MCP); Generator überschreibt Modelle mit `elements` nicht | Wunsch 29.11. |
| 50 | Herpes-Ausbruch | Dauer offen | 1 Minecraft-Tag; chronisch (Stufe 2) ab dem 3. Ausbruch; Zusatz-Auslöser würfeln höchstens alle 10 Min. | Werte fehlten |
| 51 | Abbau −20 % bei Ausbruch | – | per BreakSpeed-Event nur serverseitig; spürbar erst mit Client-Sync (HUD-Schritt) | 1.20.1 hat kein Abbau-Attribut |
| 52 | Herpes-Betäubung | „2 s Betäubung“ | Langsamkeit V + Schwäche II für 2 s, Kratz-Sound (Platzhalter) | eindeutig |
| 53 | Seife | „−Ansteckung“ | 5 Min. Händedesinfektion halbiert Kontakt-Ansteckungen (Zombifizierte, Herpes, Waffen); Waffe in Nebenhand → gereinigt | Wert fehlte |
| 54 | Ansteckung durch Infizierte | Stufe 1 „ansteckend“ | nicht zombifizierte Infizierte stecken nur über kontaminierte Waffen an; Zombifizierte über Kontakt (1,5) und Treffer | sonst Doppelung mit 4.5 |
| 55 | PvP | – | kontaminierte Waffe gegen Spieler nur mit `allow_pvp_bioweapons`; Treffer von Zombifizierten immer | Krankheit, keine Waffe |
| 56 | Mobs/NPCs/Tiere | infizierbar | vorerst nur Spieler; Infektion von Mobs, Herpes bei Dorfbewohnern/Tieren, Fluchtverhalten folgen mit Roadmap 10 (Kampfstoffe) | Capability an LivingEntity erst dort nötig |
| 57 | Schadenstypen | – | eigene Typen `genesis:infection` und `genesis:zombification` mit Todesnachricht | wie Fiebertod |
| 58 | Herpes-Gen | „Ausbruch −80 %“ | wirkt auf Ausbrüche und Ansteckung (gleiche Gen-Wechselwirkung) | eine Regel für alle Erreger |
| 59 | BioSeal-Rüstungswerte | fehlten | wie Leder (1/3/2/1), keine Härte | Schutzanzug, keine Kampfrüstung |
| 60 | Schutz-Wirkung | je Teil eigene Rolle | die Integrität wirkt als ein Faktor auf alle Ansteckungswege (Tröpfchen, Kontakt, Biss, Waffe, Herpes); Maske zusätzlich multiplikativ; Tragen im Inventar (Waffe, Viral-Plasma) nicht geschützt | Tabelle 2.2 rechnet ohnehin über die Gesamt-Integrität |
| 61 | „Sichere Blutabnahme“ | Risiko offen | Blutabnahme an Infizierten (Spieler mit Erreger, Zombie-Mobs) ohne Handschutz: 10 % Ansteckung; Handschutz = Handschuhe (Curios) bzw. Torso | Wert fehlte |
| 62 | Curios-Anbindung | API-Abhängigkeit | über Reflection und Daten-Tags (`curios:hands`, `curios:head`), keine Compile-Abhängigkeit; ohne Curios 4 Pflichtteile; Neuberechnung mit Curios zusätzlich alle 5 s | kein zusätzlicher Download nötig |
| 63 | 26.3: Handschuhe/Filter | – | Items bleiben, ohne Funktion (Torso bzw. Helm übernehmen sie) | Item-Liste gleich für beide Versionen |
| 64 | Kampfstoff-Entities | eigene Entities | Vanilla-Pfeil, Schneeball-Geschoss (mit Kampfstoff-Item-Bild) und `AreaEffectCloud` ohne Trank; Erreger als Markierung `genesis_bioagent` in den Persistent Data; Partikel in Erreger-Farbe statt eigener Partikel | weniger Code, keine eigenen Renderer, beide Versionen gleich |
| 65 | Warheads-Ausbeute | offen | 1 Konzentrat (oder Viral-Plasma hoch) + 1 Hülle → 4 Pfeile bzw. 1 Granate; 500 RF/t, 2 Min.; ohne Erreger-Daten gilt „Infiziert“ | Wert fehlte |
| 66 | Mobs/NPCs infizierbar | offen | Erreger-Daten nur an wirklich infizierten Mobs (Persistent Data); Untote und Golems immun; Infiziert: Schaden je Stufe, am Ende Dorfbewohner → Zombie-Dorfbewohner, andere sterben; Corona: Langsamkeit ab Stufe 3, am Ende Tod; Herpes latent; Ansteckung über Kampfstoffe und kontaminierte Waffen; Treffer auf infizierte Mobs kontaminiert die Waffe; Blutprobe zeigt den Erreger. Mob-KI (Flucht, Verhalten) später | einfache, speichersparende Lösung |
| 67 | Bioagent Dispenser | eigene GUI | Vanilla-Werfer als Basis (3×3-Inventar, Redstone-Flanke, 6 Richtungen); schießt nur Kampfstoff-Pfeile geradeaus, sonst Klick; Trichter füllen nur Kampfstoff-Pfeile ein | Vanilla-Verhalten bekannt, wenig Code |
| 68 | Kampfstoff-Pfeile | Aufheben offen | nicht wieder aufhebbar, keine Unendlichkeit; Schütze wird nicht infiziert | sonst Vervielfältigung |
| 69 | Spieler-Schutz bei Kampfstoffen | – | nur mit `allow_pvp_bioweapons`; Faktor BioSeal (Superviren-Restrisiko) × Gene; Corona zusätzlich Maske und Impfung | wie 2.2/2.5 |
| 70 | Galenica-Rezepte | Rezepttyp `genesis:galenica` | JSON in `data/<ns>/galenica/` (Zutaten, Ergebnis, Anzahl) mit eigenem Lader; 3 Slots, Reihenfolge egal; fest 100 RF und 10 s; Ergebnis nur genesis-Items | gleich in beiden Versionen, viel weniger Code als ein Vanilla-Rezepttyp |
| 71 | Desinfector-Handdesinfektion | „Rechtsklick mit leerer Hand“ | schleichend + leere Hand; normaler Rechtsklick öffnet die GUI | sonst nicht unterscheidbar |
| 72 | Genesis Kodex | zwei Bücher | `genesis_kodex_pathogen` und `genesis_kodex_dna`, herstellbar am Galenica Table (Buch + leere Spritze bzw. Plasmid-Spritze); Rezeptliste vom Generator ins Buch geschrieben | Client kennt Server-Datapacks nicht |
| 73 | Jahreszeiten | nur Fieber beziffert | Fieberanstieg Winter ×0,7, Sommer ×1,2; Maschinen-Umgebung Winter −8, Herbst −2, Sommer +6 °C; Anbindung per Reflection; Config `seasons_enabled` | keine Compile-Abhängigkeit |
| 74 | Horror-Ereignis | „bei Stufe 5“ | The Knocker erscheint einmal 12 Blöcke hinter dem Spieler beim Erreichen der letzten „Infiziert“-Stufe; Config `horror_events` | Werte fehlten |
| 75 | Custom NPCs | eigene Integration | keine eigene Anbindung nötig: NPCs sind LivingEntities und damit schon infizierbar (nur durch Spieler) | bestehende Mob-Infektion reicht |
| 76 | Rezeptzutaten | offen | Vanilla-Materialien (Eisen, Glas, Redstone u. a.), Tabelle `CRAFTING` im Generator | Balancing später |

---

*Genesis Point Zero Spezifikation v1.0 · TechnoKalypse · Forge 1.20.1 + 26.3 · Victoriamangles*
