# Daten-Erreger und Stämme (1.20.1)

Eingebaut: `src/main/resources/genesis_pathogens.json`. Eigene: `config/genesis/pathogens/<name>.json`
(ein Objekt je Datei, gleiche Felder, Neustart nötig; auf Server und Client gleich ablegen).

Felder: `id`, `en`, `stages` (Minuten je Stufe, 0 = unbegrenzt), `incubation` [min, max] Minuten,
`spread` (`droplet`/`contact`), `contagion` 0–1, `range` Blöcke, `cure` (Item-Pfad), `ending`
(`recover`/`lethal`/`chronic`), `symptoms` je Stufe (`effects`, `damage`, `cough`), `sources`
(`type`: mob, wound, eat, water, biome, cave; `ids` als Teiltext; `chance`), optional `teleport`, `freeze`.

Stämme: Faktoren für Ansteckung, Tempo, Schwere (0,25–3). Bei Übertragung zwischen Spielern 15 % Mutation.
Test: `/genesis pathogen infect <spieler> genesis:rabies`, dann
`/genesis pathogen strain <spieler> 2 2 1.5 genesis:rabies`, Anzeige mit `/genesis status`.

Offen: Stämme im Labor züchten/analysieren, Mob-Infektion mit Daten-Erregern, Warhead-Karten für neue
Erreger, 26.3.
