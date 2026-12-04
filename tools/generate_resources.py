# -*- coding: utf-8 -*-
"""
Erzeugt alle Standard-Ressourcen für BEIDE Minecraft-Versionen aus der zentralen Liste
core/.../GenesisIds.java: Übersetzungen (de_de, en_us), Item-/Block-Modelle, Blockstates,
Loot-Tables und Platzhalter-Texturen (16x16, werden später durch echte Texturen ersetzt –
vorhandene PNGs werden NIE überschrieben).

Aufruf:  python tools/generate_resources.py

author:      Victoriamangles
coding:      Victoriamangles
description: Ressourcen-Generator für Forge 1.20.1 und 26.3
"""
import json, re, struct, zlib

import kodex_texts as kodex
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / "core/src/main/java/com/victoriamangles/genesis/core/GenesisIds.java"
NS = "genesis"
VERSIONS = {"1.20.1": ROOT / "forge-1.20.1/src/main/resources",
            "26.3": ROOT / "forge-26.3/src/main/resources"}

# Platzhalterfarben je Gruppe (Erreger-Farben laut Design: Herpes lila, Zombie grün, Corona orange)
COLORS = {"COMPONENT": (150, 160, 175), "MEDICAL": (220, 220, 230), "PROTECTION": (240, 240, 240), "PLASMA": (245, 230, 163),
          "DNA": (212, 160, 0), "GENE": (90, 200, 220), "BIOAGENT": (200, 60, 60), "MACHINE": (60, 64, 70)}
SPECIAL = {"herpes": (150, 70, 200), "zombie": (70, 170, 60), "corona": (240, 140, 30),
           "plasma_infected": (200, 160, 80), "plasma_viral_high": (61, 10, 10),
           "cerebrospinal_fluid": (184, 200, 216), "lymph_fluid": (232, 224, 192)}


# Zusätzliche Texte (Meldungen, Erreger). Gen-Namen entstehen aus den Gen-Items ohne "Gen: "-Vorsilbe.
EXTRA = {
    "message.genesis.gene.applied": ("Gen injiziert: %s", "Gene injected: %s"),
    "message.genesis.gene.removed": ("Gen entfernt: %s", "Gene removed: %s"),
    "message.genesis.gene.none": ("Du hast keine aktiven Gene.", "You have no active genes."),
    "message.genesis.gene.limit": ("Gen-Limit erreicht (%s). Entferne zuerst ein Gen mit dem Gen-Löscher.",
                                   "Gene limit reached (%s). Remove a gene with the Gene Purge Syringe first."),
    "message.genesis.gene.incompatible": ("%s ist nicht mit %s kombinierbar.", "%s cannot be combined with %s."),
    "message.genesis.cmd.registry": ("Registries: %s Gene, %s Erreger", "Registries: %s genes, %s pathogens"),
    "message.genesis.cmd.list": ("%s hat %s/%s Gene:", "%s has %s/%s genes:"),
    "message.genesis.cmd.result": ("Ergebnis: %s", "Result: %s"),
    "message.genesis.cmd.unknown_gene": ("Unbekanntes Gen: %s", "Unknown gene: %s"),
    "message.genesis.cmd.unknown_pathogen": ("Unbekannter Erreger: %s", "Unknown pathogen: %s"),
    "message.genesis.cmd.status": ("%s: %s, Impfschutz noch %s Min.", "%s: %s, vaccine protection %s min left"),
    "message.genesis.thermometer": ("Temperatur von %s: %s", "Temperature of %s: %s"),
    "message.genesis.mask.worn_out": ("Deine Schutzmaske ist durchgefeuchtet und unbrauchbar.", "Your face mask is soaked through and useless."),
    "message.genesis.medicine.vaccinated": ("Du bist jetzt 12 Stunden gegen Corona geschützt.", "You are now protected against corona for 12 hours."),
    "message.genesis.medicine.medkit": ("Wunden versorgt, Symptome für 5 Minuten gelindert.", "Wounds treated, symptoms eased for 5 minutes."),
    "message.genesis.medicine.medkit_cured": ("Die Infektion ist geheilt.", "The infection is cured."),
    "message.genesis.medicine.cured": ("Die Krankheit ist geheilt.", "The illness is cured."),
    "message.genesis.medicine.failed": ("Das Mittel hat nicht angeschlagen.", "The medicine did not work."),
    "message.genesis.medicine.no_effect": ("Dieses Mittel hilft hier nicht.", "This medicine does not help here."),
    "message.genesis.medicine.special_wrong_stage": ("Das Spezial-Heilmittel wirkt nur im Endstadium.", "The special cure only works in the final stage."),
    "message.genesis.medicine.antipyretic": ("Das Fieber sinkt für 5 Minuten.", "The fever drops for 5 minutes."),
    "message.genesis.medicine.applied_to": ("Angewendet bei %s.", "Applied to %s."),
    "message.genesis.medicine.consent": ("%s muss zustimmen (dabei schleichen).", "%s has to agree (sneak while being treated)."),
    "message.genesis.medicine.consent_request": ("%s möchte dich impfen. Schleiche, um zuzustimmen.", "%s wants to vaccinate you. Sneak to agree."),
    "message.genesis.corona.stage1": ("Dein Hals kratzt.", "Your throat feels scratchy."),
    "message.genesis.corona.stage2": ("Du musst husten und fühlst dich schlapp.", "You start coughing and feel weak."),
    "message.genesis.corona.stage3": ("Fieber! Du bekommst schlecht Luft und bist müde.", "Fever! Breathing is hard and you feel tired."),
    "message.genesis.corona.stage4": ("Hohes Fieber. Nimm sofort ein Corona-Medikament!", "High fever. Take corona medication now!"),
    "message.genesis.corona.stage5": ("Dein Körper glüht. Nur noch ein Spezial-Heilmittel kann helfen.", "Your body is burning up. Only a special cure can help now."),
    "message.genesis.infected.stage1": ("Die Wunde brennt und färbt sich dunkel.", "The wound burns and turns dark."),
    "message.genesis.infected.stage2": ("Die Infektion breitet sich aus.", "The infection is spreading."),
    "message.genesis.infected.stage3": ("Starke Schmerzen, die Infektion frisst sich weiter.", "Severe pain, the infection keeps eating its way through."),
    "message.genesis.infected.stage4": ("Letzte Chance: Medi Kit benutzen!", "Last chance: use a medkit!"),
    "message.genesis.infected.stage5": ("Du verwandelst dich. Nur ein Spezial-Heilmittel kann das aufhalten.", "You are turning. Only a special cure can stop it."),
    "message.genesis.herpes.stage1": ("Herpes bricht aus.", "Herpes breaks out."),
    "message.genesis.herpes.stage2": ("Der Herpes ist chronisch geworden.", "The herpes has become chronic."),
    "message.genesis.herpes.outbreak1": ("Herpes bricht aus: Juckreiz und Brennen.", "Herpes breaks out: itching and burning."),
    "message.genesis.herpes.outbreak2": ("Chronischer Herpes-Ausbruch.", "Chronic herpes outbreak."),
    "message.genesis.herpes.outbreak_end": ("Der Herpes-Ausbruch klingt ab.", "The herpes outbreak subsides."),
    "message.genesis.zombified.self": ("Du bist zombifiziert. In einer Stunde ist es vorbei.", "You are zombified. In one hour it will be over."),
    "message.genesis.zombified.broadcast": ("%s hat sich in einen Zombie verwandelt!", "%s has turned into a zombie!"),
    "message.genesis.zombified.pause": ("Zu viele Zombie-Tode: Zwangspause als Zuschauer für %s Min.", "Too many zombie deaths: forced break as spectator for %s min."),
    "message.genesis.zombified.pause_end": ("Die Zwangspause ist vorbei.", "The forced break is over."),
    "message.genesis.soap.cleaned": ("Waffe gereinigt.", "Weapon cleaned."),
    "message.genesis.soap.disinfected": ("Hände desinfiziert (5 Minuten).", "Hands disinfected (5 minutes)."),
    "tooltip.genesis.contaminated": ("Kontaminiert: %s", "Contaminated: %s"),
    "tooltip.genesis.contaminated_time": ("Ansteckung beim Tragen in %s Min.", "Infects the carrier in %s min"),
    "death.attack.genesis.infection": ("%1$s ist an einer Infektion gestorben", "%1$s died of an infection"),
    "death.attack.genesis.infection.player": ("%1$s ist an einer Infektion gestorben", "%1$s died of an infection"),
    "death.attack.genesis.zombification": ("%1$s ist als Zombie zerfallen", "%1$s decayed as a zombie"),
    "death.attack.genesis.zombification.player": ("%1$s ist als Zombie zerfallen", "%1$s decayed as a zombie"),
    "subtitles.genesis.herpes_scratch": ("Kratzen", "Scratching"),
    "death.attack.genesis.fever": ("%1$s ist an hohem Fieber gestorben", "%1$s died of a high fever"),
    "death.attack.genesis.fever.player": ("%1$s ist an hohem Fieber gestorben", "%1$s died of a high fever"),
    "subtitles.genesis.corona_cough": ("Husten", "Coughing"),
    "message.genesis.syringe.drawn": ("Blutprobe von %s entnommen.", "Blood sample taken from %s."),
    "message.genesis.syringe.too_far": ("Zu weit entfernt (max. 2,5 Blöcke).", "Too far away (max 2.5 blocks)."),
    "tooltip.genesis.pathogen": ("Erreger: %s", "Pathogen: %s"),
    "tooltip.genesis.pathogen_stage": ("Erreger: %s, Stufe %s", "Pathogen: %s, stage %s"),
    "tooltip.genesis.healthy": ("Gesund", "Healthy"),
    "tooltip.genesis.mob": ("Quelle: %s", "Source: %s"),
    "tooltip.genesis.donor": ("Spender: %s", "Donor: %s"),
    "tooltip.genesis.gene": ("Gen: %s", "Gene: %s"),
    "tooltip.genesis.purity": ("Reinheit: %s", "Purity: %s"),
    "tooltip.genesis.cryo": ("Kryokonserviert", "Cryopreserved"),
    "gui.genesis.start": ("START", "START"),
    "gui.genesis.stop": ("STOPP", "STOP"),
    "gui.genesis.temp_now": ("IST: %s", "ACTUAL: %s"),
    "gui.genesis.purity": ("PURITY: %s", "PURITY: %s"),
    "gui.genesis.cost": ("%s RF", "%s RF"),
    "gui.genesis.status.standby": ("STANDBY", "STANDBY"),
    "gui.genesis.status.processing": ("PROCESSING", "PROCESSING"),
    "gui.genesis.status.temperature_mismatch": ("TEMPERATURE MISMATCH", "TEMPERATURE MISMATCH"),
    "gui.genesis.status.insufficient_power": ("INSUFFICIENT POWER", "INSUFFICIENT POWER"),
    "gui.genesis.status.complete": ("COMPLETE", "COMPLETE"),
    "gui.genesis.status.no_recipe": ("KEIN PASSENDES PROGRAMM FÜR PROBE + TEMPERATUR", "NO PROGRAM FOR SAMPLE + TEMPERATURE"),
    "gui.genesis.status.output_full": ("AUSGANG VOLL", "OUTPUT FULL"),
    "gui.genesis.status.purity_too_low": ("REINHEIT ZU GERING – PROBE VERNICHTET", "PURITY TOO LOW – SAMPLE DESTROYED"),
    "gui.genesis.status.breed_failed": ("ZÜCHTUNG FEHLGESCHLAGEN – GEN-MATERIAL VERLOREN", "BREEDING FAILED – GENE MATERIAL LOST"),
    "gui.genesis.missing_dna": ("Fehlt: %s Gen-Material", "Missing: %s gene material"),
    "pathogen.genesis.corona": ("Corona (SARS-CoV-2)", "Corona (SARS-CoV-2)"),
    "pathogen.genesis.infected": ("Infiziert (Zombievirus)", "Infected (Zombie Virus)"),
    "pathogen.genesis.herpes": ("Herpes (HSV)", "Herpes (HSV)"),
}

# Maschinen mit Richtung + Zustand active (fertig umgesetzt)
ORIENTED = {"centrifuge", "incubator", "dna_analyser", "dna_breeder", "military_warheads_table", "desinfector", "galenica_table"}

ENTRY = re.compile(r'new Entry\("([a-z0-9_]+)", Group\.([A-Z]+), (\d+), "([^"]*)", "([^"]*)"\)')


# Galenica-Rezepte (3.6): Ergebnis, Anzahl, Zutaten (Item, Anzahl)
GALENICA = {
    "vaccine": (1, [("genesis:serum_base", 1), ("genesis:pathogen_profile", 1), ("genesis:syringe_empty", 1)]),
    "medkit_normal": (1, [("genesis:sterile_fabric", 1), ("genesis:serum_base", 1), ("genesis:pill_capsule", 2)]),
    "cure_corona": (1, [("genesis:serum_base", 1), ("genesis:pathogen_profile", 1), ("genesis:pill_capsule", 1)]),
    "cure_special": (1, [("genesis:serum_base", 1), ("genesis:plasma_concentrate", 1), ("minecraft:golden_apple", 1)]),
    "antipyretic": (4, [("genesis:pill_capsule", 4), ("minecraft:snowball", 4), ("minecraft:sugar", 2)]),
    "pill_capsule": (4, [("genesis:kelp_shell_dried", 1)]),
    "soap": (2, [("minecraft:honeycomb", 1), ("minecraft:bone_meal", 2)]),
    "sterile_fabric": (2, [("minecraft:white_wool", 1), ("genesis:soap", 1)]),
    "cell_medium_clean": (2, [("minecraft:sugar", 2), ("minecraft:slime_ball", 1), ("minecraft:glass_bottle", 1)]),
    "plasmid_syringe_purge": (1, [("genesis:plasmid_syringe_empty", 1), ("genesis:plasma_concentrate", 1), ("minecraft:fermented_spider_eye", 2)]),
    "genesis_kodex_pathogen": (1, [("minecraft:book", 1), ("genesis:syringe_empty", 1)]),
    "genesis_kodex_dna": (1, [("minecraft:book", 1), ("genesis:plasmid_syringe_empty", 1)]),
}


VANILLA_DE = {"golden_apple": "Goldener Apfel", "snowball": "Schneeball", "sugar": "Zucker", "honeycomb": "Honigwabe",
              "bone_meal": "Knochenmehl", "white_wool": "Weiße Wolle", "slime_ball": "Schleimball", "glass_bottle": "Glasflasche",
              "fermented_spider_eye": "Fermentiertes Spinnenauge", "book": "Buch"}


# Tier-Quellen der Pack-Mods (Spezifikation 5.4, geprüfte IDs)
PACK_SOURCES = {mob: [f"gene_{g}"] for g, mobs in {
    "zombie_resistance": ["naturalist:boar"],
    "broad_immunity": ["naturalist:great_white_shark", "alexsmobs:frilled_shark", "alexsmobs:hammerhead_shark", "naturalist:capybara"],
    "night_vision": ["alexsmobs:potoo"],
    "speed_boost": ["alexsmobs:tiger", "alexsmobs:snow_leopard", "naturalist:tiger"],
    "jump_boost": ["alexsmobs:kangaroo", "naturalist:giraffe"],
    "mining_speed": ["naturalist:mole"],
    "strength": ["alexsmobs:grizzly_bear", "naturalist:bear", "naturalist:black_bear", "alexsmobs:gorilla", "naturalist:lion"],
    "fall_damage": ["alexsmobs:sugar_glider"],
}.items() for mob in mobs}
PACK_MAMMALS = ["naturalist:boar", "naturalist:capybara", "alexsmobs:tiger", "alexsmobs:snow_leopard", "naturalist:tiger",
                "alexsmobs:kangaroo", "naturalist:giraffe", "naturalist:mole", "alexsmobs:grizzly_bear", "naturalist:bear",
                "naturalist:black_bear", "alexsmobs:gorilla", "naturalist:lion", "alexsmobs:sugar_glider"]


# Werkbank-Rezepte (Roadmap 13): Ergebnis -> (Anzahl, Muster, Schlüssel). Muster None = formlos (Schlüssel = Zutatenliste)
_I, _R, _G, _P = "iron_ingot", "redstone", "glass", "glass_pane"
CRAFTING = {
    "syringe_empty": (4, [" I ", " G ", " G "], {"I": "iron_nugget", "G": _P}),
    "thermometer": (1, [" G ", " R ", " I "], {"G": _P, "R": _R, "I": _I}),
    "mask": (1, ["S S", "WWW"], {"S": "string", "W": "white_wool"}),
    "kelp_shell_raw": (2, None, ["kelp", "kelp", "kelp", "bone_meal"]),
    "bioseal_helmet": (1, ["FFF", "FGF"], {"F": "genesis:sterile_fabric", "G": _P}),
    "bioseal_chest": (1, ["F F", "FIF", "FFF"], {"F": "genesis:sterile_fabric", "I": _I}),
    "bioseal_legs": (1, ["FFF", "F F", "F F"], {"F": "genesis:sterile_fabric"}),
    "bioseal_boots": (1, ["F F", "I I"], {"F": "genesis:sterile_fabric", "I": _I}),
    "bioseal_gloves": (1, ["F F", "L L"], {"F": "genesis:sterile_fabric", "L": "leather"}),
    "bioseal_filter": (1, [" F ", "FCF", " F "], {"F": "genesis:sterile_fabric", "C": "charcoal"}),
    "plasmid_carrier": (2, None, ["slime_ball", "bone_meal", "gold_nugget"]),
    "plasmid_syringe_empty": (1, None, ["genesis:syringe_empty", "gold_ingot"]),
    "bioagent_casing_arrow": (4, [" G ", " S ", " F "], {"G": _P, "S": "stick", "F": "feather"}),
    "bioagent_casing_grenade": (2, [" I ", "IGI", " I "], {"I": _I, "G": _P}),
    "bioagent_launcher": (1, ["III", "GRI", "  I"], {"I": _I, "G": _P, "R": _R}),
    "bioagent_casing_rpg": (1, ["III", "TGT", "III"], {"I": _I, "T": "gunpowder", "G": _P}),
    "centrifuge": (1, ["IGI", "RCR", "III"], {"I": _I, "G": _P, "R": _R, "C": "compass"}),
    "incubator": (1, ["IGI", "GFG", "IRI"], {"I": _I, "G": _G, "F": "furnace", "R": _R}),
    "dna_analyser": (1, ["IGI", "RDR", "IQI"], {"I": _I, "G": _P, "R": _R, "D": "diamond", "Q": "quartz"}),
    "dna_breeder": (1, ["IGI", "DCD", "IRI"], {"I": _I, "G": _G, "D": "diamond", "C": "cauldron", "R": _R}),
    "desinfector": (1, ["IBI", "GCG", "IRI"], {"I": _I, "B": "bucket", "G": _P, "C": "cauldron", "R": _R}),
    "galenica_table": (1, ["GBG", "PPP", "IRI"], {"G": _P, "B": "brewing_stand", "P": "smooth_stone", "I": _I, "R": _R}),
    "military_warheads_table": (1, ["ITI", "OCO", "IRI"], {"I": _I, "T": "tnt", "O": "obsidian", "C": "crafting_table", "R": _R}),
    "bioagent_dispenser": (1, ["III", "ODO", "IRI"], {"I": _I, "O": "obsidian", "D": "dispenser", "R": _R}),
}


# 0.3: Bauteile und Labor-Reihenfolge (ersetzt die Rezepte oben)
CRAFTING.update({'lab_steel_plate': (4, ['III', 'ICI', 'III'], {'I': 'iron_ingot', 'C': 'charcoal'}), 'sterile_glass': (4, [' G ', 'GSG', ' G '], {'G': 'glass', 'S': 'genesis:soap'}), 'circuit_board': (2, ['GRG', 'PPP'], {'G': 'gold_nugget', 'R': 'redstone', 'P': 'genesis:lab_steel_plate'}), 'micro_pump': (1, [' P ', 'ICI', ' R '], {'P': 'piston', 'I': 'genesis:lab_steel_plate', 'C': 'copper_ingot', 'R': 'redstone'}), 'hepa_filter': (2, ['SFS', 'SCS', 'SFS'], {'S': 'genesis:lab_steel_plate', 'F': 'genesis:sterile_fabric', 'C': 'charcoal'}), 'sensor_module': (1, [' G ', 'QCQ', ' R '], {'G': 'glass_pane', 'Q': 'quartz', 'C': 'genesis:circuit_board', 'R': 'redstone'}), 'rapid_test': (4, ['PFP'], {'P': 'paper', 'F': 'genesis:sterile_fabric'}), 'diagnostic_scanner': (1, ['SGS', 'SNS', 'SCS'], {'S': 'genesis:lab_steel_plate', 'G': 'glass_pane', 'N': 'genesis:sensor_module', 'C': 'genesis:circuit_board'}), 'galenica_table': (1, ['GBG', 'PPP', 'S S'], {'G': 'glass_pane', 'B': 'brewing_stand', 'P': 'smooth_stone', 'S': 'genesis:lab_steel_plate'}), 'centrifuge': (1, ['SGS', 'RCR', 'SSS'], {'S': 'genesis:lab_steel_plate', 'G': 'glass_pane', 'R': 'redstone', 'C': 'compass'}), 'incubator': (1, ['SGS', 'GFG', 'SCS'], {'S': 'genesis:lab_steel_plate', 'G': 'genesis:sterile_glass', 'F': 'furnace', 'C': 'genesis:circuit_board'}), 'desinfector': (1, ['SHS', 'GPG', 'SCS'], {'S': 'genesis:lab_steel_plate', 'H': 'genesis:hepa_filter', 'G': 'glass_pane', 'P': 'genesis:micro_pump', 'C': 'genesis:circuit_board'}), 'dna_analyser': (1, ['SGS', 'NDN', 'SCS'], {'S': 'genesis:lab_steel_plate', 'G': 'genesis:sterile_glass', 'N': 'genesis:sensor_module', 'D': 'diamond', 'C': 'genesis:circuit_board'}), 'dna_breeder': (1, ['SGS', 'PNP', 'DCD'], {'S': 'genesis:lab_steel_plate', 'G': 'genesis:sterile_glass', 'P': 'genesis:micro_pump', 'N': 'genesis:sensor_module', 'D': 'diamond', 'C': 'cauldron'})})


# Machine recipes for the JEI display: (machine, inputs, output, temperature or None)
def jei_rows():
    G = lambda n: f"genesis:{n}"
    rows = []
    for inp, out, t in [("blood_sample_player", "plasma_clean", 20), ("plasma_clean", "plasma_concentrate", 4),
                        ("blood_sample_player", "plasma_infected", 37), ("blood_sample_mob", "lymph_fluid", 30),
                        ("blood_sample_player", "plasma_viral_high", 39), ("blood_sample_mob", "cerebrospinal_fluid", 39),
                        ("blood_sample_mob", "gene_material_raw", 45), ("gene_material_raw", "gene_material_raw", 55)]:
        rows.append(("centrifuge", [(G(inp), 1)], (G(out), 1), t))
    for a, b, out, t in [("cell_medium_clean", "plasma_clean", "serum_base", 37), ("cell_medium_clean", "plasma_infected", "pathogen_sample_viral", 37),
                         ("pathogen_sample_viral", "plasma_viral_high", "pathogen_concentrate", 39)]:
        rows.append(("incubator", [(G(a), 1), (G(b), 1)], (G(out), 1), t))
    rows.append(("dna_analyser", [(G("plasma_infected"), 1)], (G("pathogen_profile"), 1), None))
    rows.append(("dna_analyser", [(G("blood_sample_mob"), 1)], (G("gene_material_raw"), 1), None))
    rows.append(("dna_breeder", [(G("gene_material_raw"), 1), (G("plasmid_carrier"), 1), (G("plasmid_syringe_empty"), 1)], (G("plasmid_syringe_filled"), 1), None))
    rows.append(("dna_breeder", [(G("pathogen_profile"), 1), (G("plasmid_carrier"), 1), (G("plasmid_syringe_empty"), 1)], (G("gene_dna_cleanse_herpes"), 1), None))
    for form, n in [("arrow", 4), ("grenade", 1), ("rpg", 1)]:
        rows.append(("military_warheads_table", [(G("pathogen_concentrate"), 1), (G("bioagent_casing_" + form), 1)], (G(f"bioagent_{form}_zombie"), n), None))
    for result, (count, parts) in GALENICA.items():
        rows.append(("galenica_table", list(parts), (G(result), count), None))
    return [{"machine": m, "inputs": [{"item": i, "count": n} for i, n in p], "result": o[0], "count": o[1],
             **({} if t is None else {"temp": t})} for m, p, o, t in rows]


def recipes(res, ver):
    new = ver == "26.3"
    folder = res / f"data/{NS}/{'recipe' if new else 'recipes'}"
    full = lambda i: i if ":" in i else f"minecraft:{i}"
    ing = lambda i: full(i) if new else {"item": full(i)}
    out = lambda i, n: {("id" if new else "item"): f"{NS}:{i}", "count": n}
    for result, (count, pattern, key) in CRAFTING.items():
        if pattern is None:
            r = {"type": "minecraft:crafting_shapeless", "ingredients": [ing(i) for i in key], "result": out(result, count)}
        else:
            r = {"type": "minecraft:crafting_shaped", "pattern": pattern,
                 "key": {k: ing(v) for k, v in key.items()}, "result": out(result, count)}
        write_json(folder / f"{result}.json", r)
    write_json(folder / "kelp_shell_dried.json", {
        "type": "minecraft:smelting", "ingredient": ing(f"{NS}:kelp_shell_raw"),
        "result": {"id": f"{NS}:kelp_shell_dried"} if new else f"{NS}:kelp_shell_dried",
        "experience": 0.1, "cookingtime": 200})


def read_entries():
    text = SRC.read_text(encoding="utf-8")
    items_part, blocks_part = text.split("BLOCKS = List.of(")
    return ([m.groups() for m in ENTRY.finditer(items_part)],
            [m.groups() for m in ENTRY.finditer(blocks_part)])


def custom_model(path):
    """Eigenes Modell (z. B. aus Blockbench, erkennbar an "elements") nie überschreiben."""
    if not path.exists():
        return False
    try:
        model = json.loads(path.read_text(encoding="utf-8"))
        return "elements" in model or "loader" in model
    except ValueError:
        return True


def png(path, rgb, frame=True, w=16, h=16):
    """Schreibt eine 16x16-PNG (einfarbig mit dunklem Rand) ohne Zusatzbibliotheken."""
    if path.exists():
        return
    path.parent.mkdir(parents=True, exist_ok=True)
    dark = tuple(max(0, c - 70) for c in rgb)
    rows = b""
    for y in range(h):
        rows += b"\x00" + b"".join(bytes(dark if frame and (x in (0, w - 1) or y in (0, h - 1)) else rgb) + b"\xff"
                                   for x in range(w))
    def chunk(t, d): return struct.pack(">I", len(d)) + t + d + struct.pack(">I", zlib.crc32(t + d) & 0xffffffff)
    data = b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", w, h, 8, 6, 0, 0, 0)) \
        + chunk(b"IDAT", zlib.compress(rows)) + chunk(b"IEND", b"")
    path.write_bytes(data)


def color_for(id_, group):
    for k, c in SPECIAL.items():
        if k in id_:
            return c
    return COLORS[group]


def write_json(path, obj):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(obj, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")


def main():
    items, blocks = read_entries()
    de, en = {"itemGroup.genesis.main": "Genesis Point Zero"}, {"itemGroup.genesis.main": "Genesis Point Zero"}
    for id_, group, _, n_de, n_en in items:
        de[f"item.{NS}.{id_}"], en[f"item.{NS}.{id_}"] = n_de, n_en
    for id_, group, _, n_de, n_en in blocks:
        de[f"block.{NS}.{id_}"], en[f"block.{NS}.{id_}"] = n_de, n_en
    for id_, group, _, n_de, n_en in items:
        if group == "GENE":
            de[f"gene.{NS}.{id_}"] = n_de.removeprefix("Gen: ")
            en[f"gene.{NS}.{id_}"] = n_en.removeprefix("Gene: ")
    for k, (t_de, t_en) in EXTRA.items():
        de[k], en[k] = t_de, t_en

    for k, (t_de, t_en) in kodex.LANG.items():
        de[k], en[k] = t_de, t_en

    for ver, res in VERSIONS.items():
        a = res / "assets" / NS
        write_json(a / "lang/de_de.json", de)
        write_json(a / "lang/en_us.json", en)
        for id_, group, *_ in items:
            write_json(a / f"models/item/{id_}.json", {"parent": "minecraft:item/generated",
                                                      "textures": {"layer0": f"{NS}:item/{id_}"}})
            png(a / f"textures/item/{id_}.png", color_for(id_, group))
            if ver == "26.3":  # ab 1.21.4: Item-Model-Definition unter assets/<ns>/items/
                write_json(a / f"items/{id_}.json", {"model": {"type": "minecraft:model", "model": f"{NS}:item/{id_}"}})
        for id_, group, *_ in blocks:
            t = f"{NS}:block/{id_}"
            if not custom_model(a / f"models/block/{id_}.json"):
                write_json(a / f"models/block/{id_}.json", {"parent": "minecraft:block/orientable", "textures": {
                    "front": t + "_front", "side": t + "_side", "top": t + "_top", "bottom": t + "_bottom"}})
            if id_ in ORIENTED:  # Richtung + Aktiv-Front
                if not custom_model(a / f"models/block/{id_}_active.json"):
                    write_json(a / f"models/block/{id_}_active.json", {"parent": "minecraft:block/orientable", "textures": {
                        "front": t + "_front_active", "side": t + "_side", "top": t + "_top", "bottom": t + "_bottom"}})
                rot = {"north": 0, "east": 90, "south": 180, "west": 270}
                write_json(a / f"blockstates/{id_}.json", {"variants": {
                    f"active={act},facing={f}": ({"model": f"{NS}:block/{id_}" + ("_active" if act == "true" else "")} | ({"y": r} if r else {}))
                    for f, r in rot.items() for act in ("false", "true")}})
                png(a / f"textures/block/{id_}_front_active.png", (90, 255, 220))
            elif id_ == "bioagent_dispenser":  # wie Vanilla-Werfer: 6 Richtungen x ausgelöst
                if not custom_model(a / f"models/block/{id_}_vertical.json"):
                    write_json(a / f"models/block/{id_}_vertical.json", {"parent": "minecraft:block/orientable_vertical",
                                                                       "textures": {"front": t + "_front", "side": t + "_top"}})
                rot = {"north": {}, "east": {"y": 90}, "south": {"y": 180}, "west": {"y": 270}, "up": None, "down": {"x": 180}}
                write_json(a / f"blockstates/{id_}.json", {"variants": {
                    f"facing={f},triggered={tr}": ({"model": f"{NS}:block/{id_}"} | v) if v is not None or f != "up"
                    else {"model": f"{NS}:block/{id_}_vertical"}
                    for f, v in rot.items() for tr in ("false", "true")} | {
                    f"facing={f},triggered={tr}": {"model": f"{NS}:block/{id_}_vertical"} | ({"x": 180} if f == "down" else {})
                    for f in ("up", "down") for tr in ("false", "true")}})
            else:
                write_json(a / f"blockstates/{id_}.json", {"variants": {"": {"model": f"{NS}:block/{id_}"}}})
            for face, rgb in (("front", (30, 200, 180)), ("side", (60, 64, 70)), ("top", (80, 84, 90)), ("bottom", (40, 42, 46))):
                png(a / f"textures/block/{id_}_{face}.png", rgb)
            if ver == "26.3":
                write_json(a / f"items/{id_}.json", {"model": {"type": "minecraft:model", "model": f"{NS}:block/{id_}"}})
            else:
                write_json(a / f"models/item/{id_}.json", {"parent": f"{NS}:block/{id_}"})
            loot_dir = "loot_table" if ver == "26.3" else "loot_tables"
            write_json(res / f"data/{NS}/{loot_dir}/blocks/{id_}.json", {"type": "minecraft:block", "pools": [{
                "rolls": 1, "entries": [{"type": "minecraft:item", "name": f"{NS}:{id_}"}],
                "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
        if ver == "1.20.1":  # Pack-Tiere (nur wirksam, wenn die Mod installiert ist)
            write_json(res / f"data/{NS}/gene_sources/pack.json", {"sources": PACK_SOURCES, "mammals": PACK_MAMMALS})
        recipes(res, ver)
        write_json(a / "jei_recipes.json", {"recipes": jei_rows()})
        for result, (count, parts) in GALENICA.items():
            write_json(res / f"data/{NS}/galenica/{result}.json", {
                "ingredients": [{"item": i, "count": n} for i, n in parts], "result": f"{NS}:{result}", "count": count})
        for li, lang in enumerate(("de_de", "en_us")):
            for book, pages in kodex.CHAPTERS.items():
                text = [{"title": p[li][0], "text": p[li][1]} for p in pages]
                names = de if lang == "de_de" else en
                if book == "pathogen":  # Rezepte (ersetzt JEI in 26.3)
                    lines = []
                    for result, (count, parts) in GALENICA.items():
                        src = " + ".join(f"{n}x " + (names.get("item." + i.replace(":", ".")) or (VANILLA_DE[i.split(":")[1]] if li == 0 else i.split(":")[1].replace("_", " ").title()))
                                         for i, n in parts)
                        lines.append(f"{count}x {names['item.' + NS + '.' + result]}: {src}")
                    text.append({"title": ("Galenica-Rezepte", "Galenica recipes")[li], "text": "\n\n".join(lines)})
                write_json(a / f"kodex/{lang}/{book}.json", {"pages": text})
        # Husten-Sound: Platzhalter aus Vanilla, eigene Datei später als assets/genesis/sounds/corona_cough.ogg
        write_json(a / "sounds.json", {"corona_cough": {"subtitle": "subtitles.genesis.corona_cough", "sounds": [
            {"name": "minecraft:mob/panda/sneeze1", "pitch": 0.6}, {"name": "minecraft:mob/panda/sneeze2", "pitch": 0.6},
            {"name": "minecraft:mob/panda/sneeze3", "pitch": 0.6}]},
            # Kratzen: Platzhalter aus Vanilla (Beerenstrauch), eigene Datei später als herpes_scratch.ogg
            "herpes_scratch": {"subtitle": "subtitles.genesis.herpes_scratch", "sounds": [
                {"name": "minecraft:block/sweet_berry_bush/break1", "pitch": 1.4}, {"name": "minecraft:block/sweet_berry_bush/break2", "pitch": 1.4}]}})
        # Schadenstyp Fiebertod
        for dt in ("fever", "infection", "zombification"):
            write_json(res / f"data/{NS}/damage_type/{dt}.json", {"message_id": f"{NS}.{dt}", "exhaustion": 0.0, "scaling": "never"})
        # BioSeal-Anzug: Rüstungs-Texturen (Platzhalter 64x32, weiß-grau) und Reparatur-Tag
        suit = (225, 232, 228)
        if ver == "26.3":
            write_json(a / "equipment/bioseal.json", {"layers": {
                "humanoid": [{"texture": f"{NS}:bioseal"}], "humanoid_leggings": [{"texture": f"{NS}:bioseal"}]}})
            png(a / "textures/entity/equipment/humanoid/bioseal.png", suit, False, 64, 32)
            png(a / "textures/entity/equipment/humanoid_leggings/bioseal.png", suit, False, 64, 32)
            write_json(res / f"data/{NS}/tags/item/repairs_bioseal.json", {"values": [f"{NS}:sterile_fabric"]})
        else:
            png(a / "textures/models/armor/bioseal_layer_1.png", suit, False, 64, 32)
            png(a / "textures/models/armor/bioseal_layer_2.png", suit, False, 64, 32)
            # Curios (optional): Slots für Spieler anfordern und Teile zuordnen; ohne Curios wirkungslos
            write_json(res / f"data/{NS}/curios/entities/{NS}.json", {"entities": ["player"], "slots": ["hands", "head"]})
            write_json(res / "data/curios/tags/items/hands.json", {"replace": False, "values": [f"{NS}:bioseal_gloves"]})
            write_json(res / "data/curios/tags/items/head.json", {"replace": False, "values": [f"{NS}:bioseal_filter"]})
        # Kampfstoff-Pfeile für Bogen/Armbrust (Vanilla-Tag)
        write_json(res / f"data/minecraft/{'tags/item' if ver == '26.3' else 'tags/items'}/arrows.json",
                   {"replace": False, "values": [f"{NS}:bioagent_arrow_{p}" for p in ("herpes", "zombie", "corona")]})
        # Maschinen mit Spitzhacke abbaubar
        tag_dir = "tags/block" if ver == "26.3" else "tags/blocks"
        write_json(res / f"data/minecraft/{tag_dir}/mineable/pickaxe.json",
                   {"replace": False, "values": [f"{NS}:{b[0]}" for b in blocks]})
        print(f"{ver}: {len(items)} Items, {len(blocks)} Bloecke -> {res}")


if __name__ == "__main__":
    main()
