# Vorlage für ChatGPT: Blockmodelle von Genesis Point Zero

Alles ab der Linie kopieren, in ChatGPT einfügen, unten den Block eintragen.

---

Du entwirfst ein Blockmodell für die Minecraft-Forge-Mod "Genesis Point Zero" (Mod-ID: genesis). Stil: düstere Biotech-/Labortechnik, dunkles Metall (ca. #3C4046), Akzente in Neon-Türkis (#2EF2C8), Warnfarbe Bernstein (#FFB000). Eigenes Design, nichts aus anderen Spielen oder Mods übernehmen.

Das Ergebnis wird in Blockbench als "Java Block/Item" nachgebaut. Halte diese Regeln genau ein:
- Maße in Pixeln, ein Block = 16×16×16. Alle Teile innerhalb 0–16 auf jeder Achse.
- Nur Quader. Höchstens 25 Quader. Keine Kugeln, keine echten Rundungen.
- Drehungen nur um eine Achse und nur -45, -22.5, 0, 22.5 oder 45 Grad.
- Vorderseite zeigt nach Norden (-Z).
- Zwei Zustände mit gleicher Geometrie: aus und aktiv (nur die Front-Textur ändert sich).
- Texturen quadratisch: front und front_active 256×256, side und top 256×256, bottom 128×128, flach ohne Perspektive und ohne eingebackenen Schlagschatten, scharfe Pixelkanten.
- Texturnamen: <block_id>_front, <block_id>_front_active, <block_id>_side, <block_id>_top, <block_id>_bottom.

Liefere genau das, in dieser Reihenfolge:
1. Kurze Beschreibung des Designs (3 Sätze).
2. Tabelle aller Quader: Name | from [x,y,z] | to [x,y,z] | Drehung (Achse, Winkel, Drehpunkt) | Textur je Seite.
3. Dieselben Daten als ein vollständiges Minecraft-Java-Blockmodell-JSON mit "textures" (Pfad genesis:block/<Texturname>), "elements" und uv-Werten, die je Seite nur den passenden Ausschnitt der Textur zeigen (Standard-Projektion wie in Minecraft, niemals überall 0,0,16,16). Setze "parent": "minecraft:block/block".
4. Farbpalette mit Hex-Werten.
5. Fünf Bild-Prompts (je eine Textur) und einen Bild-Prompt für eine Vorschau-Ansicht schräg von vorne. Erzeuge danach die Bilder.

Zu erstellender Block: <block_id> – <Beschreibung>

## Blöcke zum Einsetzen

| block_id | Beschreibung |
|---|---|
| centrifuge | Laborzentrifuge mit runder Optik oben (aus Quadern), Bedienfeld vorne; aktiv: leuchtende Anzeige |
| incubator | Brutschrank mit Sichtfenster und Probenregalen; aktiv: warmes Licht im Fenster |
| dna_analyser | Analysegerät mit Bildschirm und Probenschacht; aktiv: Scan-Linie / DNA-Kurve |
| dna_breeder | Zuchtbehälter mit Glaszylinder und Doppelhelix; aktiv: leuchtende Flüssigkeit |
| desinfector | Reinigungskammer mit Klappe und Sprühdüsen; aktiv: blauviolettes Desinfektionslicht |
| galenica_table | Apotheker-Arbeitstisch mit Mörser, Fläschchen und kleiner Presse; aktiv: Kontrolllampe an |
| military_warheads_table | militärische Werkbank, olivgrau, Warnstreifen, Halterung für Hüllen; aktiv: rote Lampe |
| bioagent_dispenser | gepanzerter Werfer mit Mündung vorne und Gefahrenzeichen (nur front, side, top; kein aktiver Zustand) |

## Zurück an Claude
JSON und die Bilder in `E:\Minecraft Projekt\Blockbench-Eingang\<block_id>\` speichern und Bescheid sagen.
