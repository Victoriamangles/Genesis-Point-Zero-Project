package com.victoriamangles.genesis.core;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Einfache, einfrierbare Registry für Gene und Erreger (GLibs, Spezifikation 5 und 6).
 * Schlüssel ist die volle ID als Text ("namespace:pfad"), damit der Kern ohne Minecraft auskommt.
 * Addons registrieren in FMLCommonSetupEvent (läuft parallel, daher synchronisiert);
 * in FMLLoadCompleteEvent wird eingefroren, danach wirft register() eine Ausnahme.
 *
 * @param <T> IGene oder IPathogen der jeweiligen Minecraft-Version
 */
public final class GenesisRegistry<T> {

    private final String name;
    private final Map<String, T> entries = new LinkedHashMap<>();
    private volatile boolean frozen;

    public GenesisRegistry(String name) {
        this.name = name;
    }

    /**
     * Trägt einen Eintrag ein.
     *
     * @throws IllegalStateException    wenn die Registry schon eingefroren ist
     * @throws IllegalArgumentException wenn die ID ungültig oder schon vergeben ist
     */
    public synchronized T register(String id, T value) {
        if (frozen) throw new IllegalStateException("Registry '" + name + "' ist eingefroren, " + id + " kam zu spät (in FMLCommonSetupEvent registrieren)");
        if (id == null || !id.matches("[a-z0-9_.-]+:[a-z0-9_./-]+")) throw new IllegalArgumentException("Ungültige ID für '" + name + "': " + id);
        if (entries.putIfAbsent(id, value) != null) throw new IllegalArgumentException("Doppelte ID in '" + name + "': " + id);
        return value;
    }

    /** Eintrag oder null. */
    public synchronized T get(String id) {
        return entries.get(id);
    }

    public synchronized boolean contains(String id) {
        return entries.containsKey(id);
    }

    /** Alle Einträge in Registrier-Reihenfolge (nach dem Einfrieren unveränderlich). */
    public synchronized Collection<T> values() {
        return Collections.unmodifiableCollection(entries.values());
    }

    public synchronized Set<String> ids() {
        return Collections.unmodifiableSet(entries.keySet());
    }

    public synchronized int size() {
        return entries.size();
    }

    public void freeze() {
        frozen = true;
    }

    public boolean isFrozen() {
        return frozen;
    }

    public String name() {
        return name;
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Einfrierbare Registry für Gene und Erreger (gemeinsamer Kern)
 */
