package com.victoriamangles.genesis.core;

import com.victoriamangles.genesis.core.CentrifugeCore.Status;
import com.victoriamangles.genesis.core.GeneticsEnums.GeneRarity;

import java.util.List;
import java.util.Random;

/**
 * Ablauf von Inkubator, DNA Analyser und DNA Breeder ohne Minecraft-Bezug (wie {@link CentrifugeCore}).
 * Der Inkubator hat einen Temperaturregler (Pflicht, 3.2), Analyser und Breeder laufen ohne.
 */
public final class LabMachineCore {

    /** Anbindung an die Welt. */
    public interface Io {
        default boolean inputSpoiled() { return false; }
        LabRecipes.Stack input(int slot);
        boolean canOutput(List<CentrifugeRecipes.Output> outputs);
        void output(List<CentrifugeRecipes.Output> outputs);
        void consume(int slot, int count);
        float ambientTemp();
        Random random();
        double successRate(GeneRarity rarity);
    }

    private static final float REGULATE_PER_TICK = 0.05f;
    private static final float AMBIENT_PULL_PER_TICK = 0.0005f;

    public final LabRecipes.Machine machine;
    public int targetTemp = 37;
    public float temp = 20f;
    public int progress;
    public int energy;
    public boolean running;
    public double deviationSum;
    public int lastPurity = -1;
    public Status status = Status.STANDBY;
    public String program;

    public LabMachineCore(LabRecipes.Machine machine) {
        this.machine = machine;
    }

    public LabRecipes.Stack[] inputs(Io io) {
        LabRecipes.Stack[] in = new LabRecipes.Stack[machine.inputs];
        for (int i = 0; i < in.length; i++) in[i] = io.input(i);
        return in;
    }

    public void setTarget(int t) {
        targetTemp = Math.max(CentrifugeCore.MIN_TEMP, Math.min(CentrifugeCore.MAX_TEMP, t));
    }

    public boolean start(Io io) {
        String p = LabRecipes.match(machine, inputs(io), targetTemp);
        if (p == null || io.inputSpoiled()) {
            status = Status.NO_RECIPE;
            return false;
        }
        program = p;
        running = true;
        progress = 0;
        deviationSum = 0;
        status = Status.PROCESSING;
        return true;
    }

    public void stop() {
        running = false;
        progress = 0;
        deviationSum = 0;
        program = null;
        status = Status.STANDBY;
    }

    public int receiveEnergy(int max, boolean simulate) {
        int r = Math.min(Math.min(max, CentrifugeCore.MAX_RECEIVE), CentrifugeCore.CAPACITY - energy);
        if (r > 0 && !simulate) energy += r;
        return Math.max(0, r);
    }

    public void tick(Io io) {
        if (machine.temperature) {
            float diff = targetTemp - temp;
            if (Math.abs(diff) > 0.001f && energy >= 2) temp += Math.signum(diff) * Math.min(Math.abs(diff), REGULATE_PER_TICK);
            temp += (io.ambientTemp() - temp) * AMBIENT_PULL_PER_TICK;
        }
        if (!running) {
            if (status == Status.PROCESSING) status = Status.STANDBY;
            return;
        }
        if (!program.equals(LabRecipes.match(machine, inputs(io), targetTemp))) {
            stop();
            return;
        }
        if (progress >= machine.duration) {
            finish(io);
            return;
        }
        float dev = machine.temperature ? Math.abs(temp - targetTemp) : 0f;
        if (dev > CentrifugeCore.TOLERANCE) {
            status = Status.TEMPERATURE_MISMATCH;
            return;
        }
        int total = machine.energy;
        int need = (int) ((long) total * (progress + 1) / machine.duration - (long) total * progress / machine.duration);
        if (energy < need) {
            status = Status.INSUFFICIENT_POWER;
            return;
        }
        energy -= need;
        progress++;
        deviationSum += dev;
        status = Status.PROCESSING;
        if (progress >= machine.duration) finish(io);
    }

    /** Inkubator: Grundwert + Temperaturgenauigkeit; Analyser: Reinheit der Probe; Breeder: ohne Bedeutung. */
    public int currentPurity(Io io) {
        LabRecipes.Stack[] in = inputs(io);
        LabRecipes.Stack main = machine == LabRecipes.Machine.INCUBATOR ? in[1] : in[0];
        if (main.item() == null) return -1;
        int base = CentrifugeRecipes.basePurity(main.item(), main.info());
        if (!machine.temperature) return base;
        // Konzentrat: die bessere der beiden Proben zählt (Viral-Plasma allein hat nur 30)
        if (in[0].item() != null && !in[0].is("cell_medium_clean"))
            base = Math.max(base, CentrifugeRecipes.basePurity(in[0].item(), in[0].info()));
        float avg = progress == 0 ? 0f : (float) (deviationSum / progress);
        return Math.round(GenesisMath.purity(base - 30, avg, CentrifugeCore.TOLERANCE)); // Grundwert + bis zu 30 wie Zentrifuge
    }

    private void finish(Io io) {
        LabRecipes.Stack[] in = inputs(io);
        int purity = machine.temperature ? currentPurity(io) : Math.max(0, currentPurity(io));
        LabRecipes.Result r = LabRecipes.finish(machine, program, in, purity, io.random(), io::successRate);
        if (!r.outputs().isEmpty() && !io.canOutput(r.outputs())) {
            status = Status.OUTPUT_FULL;
            return;
        }
        if (!r.outputs().isEmpty()) io.output(r.outputs());
        for (int i = 0; i < r.consume().length; i++) if (r.consume()[i] > 0) io.consume(i, r.consume()[i]);
        lastPurity = purity;
        running = false;
        progress = 0;
        deviationSum = 0;
        program = null;
        status = !r.failed() ? Status.COMPLETE : machine == LabRecipes.Machine.BREEDER ? Status.BREED_FAILED : Status.PURITY_TOO_LOW;
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Ablauf von Inkubator, DNA Analyser und DNA Breeder (gemeinsamer Kern)
 */
