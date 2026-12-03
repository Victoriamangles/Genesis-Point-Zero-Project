# GLibs: eigene Sprengkopf-Nutzlast anmelden (Forge 1.20.1)

Eine andere Mod bringt einen eigenen Erreger in Raketen und Granaten. Benötigt: Genesis Point Zero, GPZ Bioweapons.

1. Erreger: `IPathogen` implementieren, `exposeByBioagent(ziel, verursacher, chance)` überschreiben (dort selbst infizieren).
2. Drei Items registrieren: Erreger-Karte, Rakete, Granate.
3. In `FMLCommonSetupEvent`:

```java
event.enqueueWork(() -> {
    GenesisRegistries.registerPathogen(new MeinErreger());          // z. B. meinemod:milzbrand
    GenesisRegistries.registerPayload(new WarheadPayload(
            new ResourceLocation("meinemod", "milzbrand"),            // ID der Nutzlast
            new ResourceLocation("meinemod", "milzbrand"),            // ID des Erregers
            0xC0B040, CARD, ROCKET, GRENADE));                       // Farbe, Items
});
```

Montagetisch, Silo, Terminal, Tooltip und Verseuchungswolke erkennen die Nutzlast dann selbst.

Noch nicht möglich: eigene 3D-Rakete im Silo, Tisch und Flug (fremde Nutzlasten sehen aus wie Corona), Granaten-Wurflogik
(die Granate ist das eigene Item der Mod), Anmeldung per Datapack/JSON.
