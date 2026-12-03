# Konzept: Optik, Gene/Viren, Add-on-Aufteilung (Entwurf, noch nicht freigegeben)

Grundlage: `GPZ_Master_Designdokument_v0.7.docx`, `GPZ_Item_Block_Registry.docx`, Wünsche vom 03.12.

## 1. Wunsch
- Realistische Texturen statt Pixelzeichnungen.
- Animationen mit Inhalt: Flüssigkeit schwappt, Viren bewegen sich auf Plättchen. Kein Glanz-Streifen.
- Gene und Viren sind keine eigenen Gegenstände, sondern Inhalt von Plättchen oder Spritzen.
- Kampfstoffe raus aus der Hauptmod, später eigenes Add-on mit Partner-Mod.
- Mod in Bibliothek und Add-ons aufteilen.

## 2. Abweichungen zur Originalliste (Stichprobe der gelesenen Abschnitte)
| Vorgabe | Heute | Vorschlag |
|---|---|---|
| Plasmafarben: rein hellgelb, infiziert trüb gelb-orange, hochviral fast schwarzrot, Liquor blaugrau, Lymphe milchig | rot, grün, violett | nach Liste |
| Zentrifuge: Klappe schließt über dem Reagenzglas-Rad, Dampfpartikel | fehlt | umsetzen |
| Blöcke: Zentrifuge dreht, Inkubator blubbert | Lampen pulsieren | echte Bewegung |
| Inkubator-Fenster im hellen Minecraft-Stil mit Konzentrations-Graph, Meldungen, Ergebnisfeld | dunkles Terminal | Frage offen: Liste oder neues Design |
| Kampfstoffe mit eigenen Entities und Texturen | Vanilla-Pfeil/Schneeball | ins Add-on |
| GLibs enthält nur Schnittstellen, Registries, Events, Buch-API | API-Jar neben Gesamt-Jar | eigenständiges Pflicht-Jar |

Vor der Umsetzung folgt ein Abgleich Zeile für Zeile über das ganze Dokument (hier nur Stichprobe).

## 3. Gene und Viren
Ersetzt die Vorgabe „14 Gene als einzelne Plasmid-Spritzen“.
- Die 16 Gen-Items entfallen. Es bleibt **eine** gefüllte Plasmid-Spritze; das Gen steht in den Daten, die Flüssigkeit trägt die Genfarbe.
- Rohes Gen-Material = **Gen-Plättchen** (Objektträger), Viren-/Bakterienprobe = **Virus-Plättchen** (Petrischale), darauf bewegt sich der Erreger.
- Übersicht aller Gene und Erreger: Liste im Kodex und im Analyser-Fenster, nicht als Items.
- Alte Welten: vorhandene Gen-Items werden beim Laden in Spritzen mit Gen-Daten umgewandelt.

## 4. Texturen: Wege
- **A (Empfehlung): in Blender rendern.** 3D-Modelle mit Glas, Metall, Flüssigkeit; Bilder und Animationsbilder werden gerendert. Realistisch, einheitliches Licht, Schwappen echt berechnet. Mehr Aufwand je Objekt.
- B: Fototexturen (CC0) auf die heutigen Formen. Schneller, Items bleiben flach.
- C: weiter per Skript zeichnen. Hat nicht überzeugt.
Größe: Items 64×64 oder 128×128, Blöcke 128×128.

## 5. Aufteilung
| Jar | Inhalt | Pflicht |
|---|---|---|
| GLibs | Schnittstellen, Registries, Events, Buch-API | ja |
| Genesis Point Zero | Krankheiten, Gene, Labor, Medizin, Schutz | ja |
| GPZ Bioweapons | Warheads Table, Dispenser, Pfeile, Granaten, RPG, Werfer, Wolke | nein, braucht GLibs + GPZ |
Partner-Mod für Raketen: später. Bis dahin werden die Kampfstoffe aus der Hauptmod ausgeklammert, der Code wandert unverändert in das Add-on-Projekt.
Größe heute: Hauptjar ca. 2,4 MB, davon 2 MB Blocktexturen.

## 6. Reihenfolge
1. Textur-Muster (4 Items, 1 Block) zur Freigabe.
2. Abgleich mit der ganzen Originalliste.
3. Aufteilung in Jars, Kampfstoffe auslagern.
4. Gene/Viren umbauen.
5. Texturen und Animationen für alles.

## Offen
- Texturweg A, B oder C.
- Inkubator-Fenster: Originalliste (hell) oder neues dunkles Design.
- Partner-Mod für Kampfstoffe.
