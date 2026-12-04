package com.victoriamangles.genesis.pathogen;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/** Was ein Wesen "erlebt hat": durchgemachte Erreger (Antikörper) und letzter Ansteckungskontakt. */
public final class Records {

    private Records() {}

    private static final String HAD = "genesis_had", CONTACT = "genesis_contact";

    public static String history(LivingEntity e) {
        return e.getPersistentData().getString(HAD);
    }

    static void recovered(LivingEntity e, String id) {
        String path = id.substring(id.indexOf(':') + 1), all = history(e);
        if (("," + all + ",").contains("," + path + ",")) return;
        e.getPersistentData().putString(HAD, all.isEmpty() ? path : all + "," + path);
    }

    static void contact(LivingEntity e, Entity source) {
        if (source != null && source != e) e.getPersistentData().putString(CONTACT, source.getName().getString());
    }

    public static String contact(LivingEntity e) {
        return e.getPersistentData().getString(CONTACT);
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Krankengeschichte und Kontakte (1.20.1)
 */
