package com.victoriamangles.genesis.pathogen;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.victoriamangles.genesis.core.GenesisIds;
import com.victoriamangles.genesis.core.GeneticsEnums.TransmissionType;
import com.victoriamangles.genesis.core.PathogenDefinitions;
import com.victoriamangles.genesis.core.PathogenState;
import com.victoriamangles.genesis.core.Strain;
import com.victoriamangles.genesis.gene.GeneManager;
import com.victoriamangles.genesis.player.GenesisPlayerData;
import com.victoriamangles.genesis.player.PlayerDataEvents;
import com.victoriamangles.genesis.GenesisConfig;
import com.victoriamangles.genesislib.IGene;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;

/**
 * Ein Erreger aus einer JSON-Datei. Verlauf, Heilung und Übertragung laufen wie bei den Launch-Erregern,
 * Symptome, Quellen und Ende stehen in den Daten.
 */
public class DataPathogen extends LaunchPathogen {

    private static final int MIN = 1200;

    /** Ansteckung aus der Welt: mob, wound, eat, water, biome, cave. */
    public record Source(String type, List<String> ids, float chance) {}

    public final String nameEn;
    public final List<Source> sources = new ArrayList<>();
    private final float contagion;
    private final double range;
    /** recover = heilt von selbst, lethal = tötet, chronic = bleibt */
    private final String ending;
    private final boolean teleport, freeze;
    /** virus, bacterium, fungus, parasite */
    private final String kind;
    private final boolean vaccinable;
    final boolean lastingImmunity;
    final String kindName;

    /** virus, bacterium, fungus oder parasite */
    public String kind() {
        return kindName;
    }

    private final JsonObject symptoms;

    private DataPathogen(PathogenDefinitions.Def def, JsonObject o) {
        super(def);
        nameEn = text(o, "en", def.path());
        contagion = number(o, "contagion", 0f);
        range = number(o, "range", 2f);
        ending = text(o, "ending", "recover");
        kind = text(o, "kind", "virus");
        vaccinable = o.has("vaccine") && o.get("vaccine").getAsBoolean();
        lastingImmunity = o.has("immunity") && o.get("immunity").getAsBoolean();
        kindName = kind;
        teleport = o.has("teleport") && o.get("teleport").getAsBoolean();
        freeze = o.has("freeze") && o.get("freeze").getAsBoolean();
        symptoms = o.has("symptoms") ? o.getAsJsonObject("symptoms") : new JsonObject();
        if (o.has("sources")) for (JsonElement e : o.getAsJsonArray("sources")) {
            JsonObject s = e.getAsJsonObject();
            List<String> ids = new ArrayList<>();
            if (s.has("ids")) s.getAsJsonArray("ids").forEach(x -> ids.add(x.getAsString()));
            sources.add(new Source(s.get("type").getAsString(), ids, number(s, "chance", 0.1f)));
        }
    }

    public static DataPathogen parse(JsonObject o) {
        String id = o.get("id").getAsString();
        if (!id.matches("[a-z0-9_]+")) throw new IllegalArgumentException("bad id " + id);
        JsonArray minutes = o.getAsJsonArray("stages");
        if (minutes.isEmpty() || minutes.size() > 10) throw new IllegalArgumentException("1 to 10 stages: " + id);
        int[] stages = new int[minutes.size()];
        for (int i = 0; i < stages.length; i++) stages[i] = (int) (minutes.get(i).getAsFloat() * MIN);
        JsonArray inc = o.getAsJsonArray("incubation");
        TransmissionType way = "droplet".equals(text(o, "spread", "contact")) ? TransmissionType.DROPLET : TransmissionType.CONTACT;
        return new DataPathogen(new PathogenDefinitions.Def(id, way, stages.length, stages,
                (int) (inc.get(0).getAsFloat() * MIN), (int) (inc.get(1).getAsFloat() * MIN), false,
                o.has("cure") ? o.get("cure").getAsString() : null, "cure_special", 0.30f), o);
    }

    private static String text(JsonObject o, String key, String fallback) {
        return o.has(key) ? o.get(key).getAsString() : fallback;
    }

    private static float number(JsonObject o, String key, float fallback) {
        return o.has(key) ? o.get(key).getAsFloat() : fallback;
    }

    public String ending() { return ending; }

    /** Durch einen Mehrfach-Impfstoff geschützt? */
    boolean immune(net.minecraft.world.entity.player.Player p) {
        return vaccinable && PreventionItem.immune(p, kind)
                || lastingImmunity && PreventionItem.remembers(p, getId().toString());
    }

    @Override
    public Component getDisplayName() {
        return Component.translatableWithFallback("pathogen." + GenesisIds.MODID + "." + def().path(), nameEn);
    }

    @Override
    public float getInfectionChance(double distance, List<IGene> genes) {
        return contagion <= 0 || distance > range ? 0f : contagion * geneMultiplier(genes);
    }

    /** Ansteckung aus der Welt, mit Genen und Schutzanzug verrechnet. */
    public void expose(ServerPlayer p, float chance, net.minecraft.world.entity.Entity source) {
        if (p.isCreative() || p.isSpectator() || PathogenManager.stage(p, getId().toString()) >= 0) return;
        chance *= geneMultiplier(GeneManager.genes(p)) * BioSeal.factor(p, false);
        if (p.getRandom().nextFloat() < chance) PathogenManager.infect(p, this, source);
    }

    /** Mobs tragen keinen Verlauf: ein Kampfstoff wirkt eine Minute lang mit den Zeichen der schwersten Stufe. */
    public void afflict(LivingEntity mob) {
        JsonObject worst = null;
        for (int s = 1; s <= 10; s++) if (symptoms.has(Integer.toString(s))) worst = symptoms.getAsJsonObject(Integer.toString(s));
        if (worst == null) return;
        if (worst.has("effects")) for (JsonElement e : worst.getAsJsonArray("effects")) {
            MobEffect effect = ForgeRegistries.MOB_EFFECTS.getValue(ResourceLocation.tryParse(e.getAsString()));
            if (effect != null) mob.addEffect(new MobEffectInstance(effect, MIN, 1));
        }
        mob.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.POISON, 200, 0));
        if (freeze) mob.setTicksFrozen(mob.getTicksRequiredToFreeze() + MIN);
    }

    @Override
    public void onTick(LivingEntity entity, int stage) {
        if (!(entity instanceof ServerPlayer p) || p.isCreative()) return;
        GenesisPlayerData d = PlayerDataEvents.get(p);
        CompoundTag tag = d == null ? null : d.activePathogens.get(getId().toString());
        if (tag == null) return;
        Strain strain = Strains.read(tag);
        PathogenState state = PathogenManager.read(tag);
        int interval = GenesisConfig.INFECTION_CHECK_INTERVAL.get();
        // die höchste Symptom-Stufe, die schon erreicht ist
        JsonObject now = null;
        for (int s = 1; s <= stage; s++) if (symptoms.has(Integer.toString(s))) now = symptoms.getAsJsonObject(Integer.toString(s));
        boolean suppressed = d.symptomsSuppressedExpiry > p.level().getGameTime();
        if (now != null && !suppressed) {
            if (now.has("effects")) for (JsonElement e : now.getAsJsonArray("effects")) {
                MobEffect effect = ForgeRegistries.MOB_EFFECTS.getValue(ResourceLocation.tryParse(e.getAsString()));
                if (effect != null) p.addEffect(new MobEffectInstance(effect, interval * 3 + 20,
                        strain.severity() >= 1.8f ? 1 : 0, true, false, true));
            }
            if (now.has("cough") && p.getRandom().nextFloat() < 0.08f)
                p.level().playSound(null, p.blockPosition(), com.victoriamangles.genesis.GenesisMod.CORONA_COUGH.get(),
                        net.minecraft.sounds.SoundSource.PLAYERS, 1f, 1f);
            if (teleport && p.getRandom().nextFloat() < 0.04f * strain.severity())
                p.randomTeleport(p.getX() + (p.getRandom().nextDouble() - 0.5) * 12, p.getY() + p.getRandom().nextInt(5) - 2,
                        p.getZ() + (p.getRandom().nextDouble() - 0.5) * 12, true);
            if (freeze) p.setTicksFrozen(Math.min(p.getTicksRequiredToFreeze() + 40, p.getTicksFrozen() + interval * 3));
        }
        // Schaden: aus der Stufe, bei tödlichem Ende zusätzlich nach Ablauf der letzten Stufe
        float damage = now != null && now.has("damage") ? now.get("damage").getAsFloat() : 0f;
        if (state.expired && "lethal".equals(ending)) damage = Math.max(damage, 2f) * 2f;
        if (damage > 0 && com.victoriamangles.genesis.core.DiseaseRules.due(p.level().getGameTime(), 200, interval))
            p.hurt(ZombieManager.source(p, ZombieManager.INFECTION), damage * strain.severity());
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Erreger aus JSON-Daten (1.20.1)
 */
