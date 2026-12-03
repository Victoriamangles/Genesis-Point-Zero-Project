package com.victoriamangles.genesis.core;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Chat consent for vaccination and blood sampling: request, accept via /genesisconsent, valid 60 s, used once. */
public final class ConsentRules {

    private ConsentRules() {}

    public static final int VALID_TICKS = 1200;

    private record Request(UUID user, String kind, long expiry) {}

    private static final Map<UUID, Request> PENDING = new HashMap<>();
    private static final Map<String, Long> GRANTED = new HashMap<>();

    private static String key(UUID target, UUID user, String kind) {
        return target + "|" + user + "|" + kind;
    }

    /** The newest request per target wins. */
    public static void request(UUID target, UUID user, String kind, long now) {
        PENDING.put(target, new Request(user, kind, now + VALID_TICKS));
    }

    /** Target accepts; returns the asking player or null if nothing is open. */
    public static UUID accept(UUID target, long now) {
        Request r = PENDING.remove(target);
        if (r == null || r.expiry < now) return null;
        GRANTED.put(key(target, r.user, r.kind), now + VALID_TICKS);
        return r.user;
    }

    public static boolean consume(UUID target, UUID user, String kind, long now) {
        Long expiry = GRANTED.remove(key(target, user, kind));
        return expiry != null && expiry >= now;
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Zustimmung per Chat (gemeinsamer Kern)
 */
