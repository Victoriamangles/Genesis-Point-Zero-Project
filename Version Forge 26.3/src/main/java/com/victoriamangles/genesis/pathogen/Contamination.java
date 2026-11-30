package com.victoriamangles.genesis.pathogen;

import com.victoriamangles.genesis.core.DiseaseRules;
import com.victoriamangles.genesislib.GenesisRegistries;
import com.victoriamangles.genesislib.IPathogen;
import com.victoriamangles.genesislib.event.WeaponContaminateEvent;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Waffen-Kontamination (4.6): Daten nur am Item („kontaminiert mit Erreger seit Spielzeit“), Prüfung jede Minute
 * im Inventar. 2 h getragen → „Infiziert“ Stufe 1; 2 h außerhalb → von selbst sauber. Reinigung mit Seife.
 */
public final class Contamination {

    private Contamination() {}

    private static final String ROOT = "genesis_contamination";

    public static DiseaseRules.Contamination read(ItemStack stack) {
        DiseaseRules.Contamination c = new DiseaseRules.Contamination();
        CustomData cd = stack.get(DataComponents.CUSTOM_DATA);
        if (cd == null) return c;
        CompoundTag t = cd.copyTag().getCompoundOrEmpty(ROOT);
        c.pathogen = t.getStringOr("pathogen", "");
        c.since = t.getLongOr("since", 0L);
        c.invTicks = t.getIntOr("inv", 0);
        c.lastSeen = t.getLongOr("seen", 0L);
        return c;
    }

    public static void write(ItemStack stack, DiseaseRules.Contamination c) {
        if (!c.active()) {
            clean(stack);
            return;
        }
        CompoundTag t = new CompoundTag();
        t.putString("pathogen", c.pathogen);
        t.putLong("since", c.since);
        t.putInt("inv", c.invTicks);
        t.putLong("seen", c.lastSeen);
        CustomData.update(DataComponents.CUSTOM_DATA, stack, root -> root.put(ROOT, t));
    }

    public static void clean(ItemStack stack) {
        if (stack.get(DataComponents.CUSTOM_DATA) != null)
            CustomData.update(DataComponents.CUSTOM_DATA, stack, root -> root.remove(ROOT));
    }

    public static boolean contaminated(ItemStack stack) {
        return !stack.isEmpty() && read(stack).active();
    }

    /** Nur Waffen und Werkzeuge (beschädigbare Items) nehmen Erreger auf; die bloße Hand überträgt nichts. */
    public static boolean contaminate(LivingEntity holder, ItemStack weapon, IPathogen pathogen) {
        if (weapon.isEmpty() || !weapon.isDamageableItem() || contaminated(weapon)) return false;
        if (WeaponContaminateEvent.BUS.post(new WeaponContaminateEvent(holder, weapon, pathogen))) return false;
        DiseaseRules.Contamination c = new DiseaseRules.Contamination();
        c.pathogen = pathogen.getId().toString();
        c.since = holder.level().getGameTime();
        c.lastSeen = c.since;
        write(weapon, c);
        return true;
    }

    /** Inventar-Prüfung (jede Minute aus dem Erreger-Tick). */
    public static void scan(ServerPlayer player) {
        long now = player.level().getGameTime();
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack s = player.getInventory().getItem(i);
            if (s.isEmpty()) continue;
            DiseaseRules.Contamination c = read(s);
            if (!c.active()) continue;
            switch (DiseaseRules.scan(c, now)) {
                case CLEAN -> clean(s);
                case INFECT -> {
                    IPathogen p = GenesisRegistries.pathogen(c.pathogen);
                    if (p != null && !player.isCreative()) PathogenManager.infect(player, p, null);
                    c.invTicks = 0;
                    write(s, c);
                }
                default -> write(s, c);
            }
        }
    }

    /** Tooltip-Zeilen für jedes Item mit Kontamination. */
    public static List<Component> tooltip(ItemStack stack) {
        List<Component> out = new ArrayList<>();
        DiseaseRules.Contamination c = read(stack);
        if (!c.active()) return out;
        String[] id = c.pathogen.split(":", 2);
        out.add(Component.translatable("tooltip.genesis.contaminated",
                Component.translatable("pathogen.genesis." + (id.length > 1 ? id[1] : id[0]))).withStyle(ChatFormatting.DARK_GREEN));
        out.add(Component.translatable("tooltip.genesis.contaminated_time", (c.ticksUntilInfection() + 1199) / 1200).withStyle(ChatFormatting.GRAY));
        return out;
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Waffen-Kontamination: Item-Daten, Inventar-Prüfung, Tooltip (26.3)
 */
