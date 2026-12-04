package com.victoriamangles.genesisbio;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Flugbahn im Bogen (kubische Bézierkurve): senkrecht abheben, in die Flugrichtung neigen, leicht schräg
 * ins Ziel stürzen. Server und Client rechnen damit dieselbe Bahn aus.
 *
 * @param start    Mitte der Rakete beim Start
 * @param end      Ziel am Boden
 * @param height   Höhe der Stützpunkte; der Scheitel liegt bei etwa drei Vierteln davon
 * @param duration Flugzeit in Ticks
 */
public record FlightPath(Vec3 start, Vec3 end, double height, int duration) {

    /** Startphase: so lange hebt die Rakete langsam senkrecht aus dem Silo, und so hoch kommt sie dabei. */
    public static final int LIFT_TICKS = 40;
    public static final double LIFT_HEIGHT = 8;
    /** Tempo am Ende der Startphase, damit der Schub ohne Ruck anschließt. */
    public static final double LIFT_SPEED = 2 * LIFT_HEIGHT / LIFT_TICKS;

    /** Höchstgeschwindigkeit in Blöcken je Tick. */
    private static final double TOP_SPEED = 6.0;
    /** So viele Ticks braucht der Schub bis zur vollen Geschwindigkeit. */
    private static final int RAMP = 4;

    public static FlightPath between(Vec3 start, Vec3 end) {
        double distance = Math.hypot(end.x - start.x, end.z - start.z);
        double height = Mth.clamp(distance * 0.3, 20, 100);
        FlightPath draft = new FlightPath(start, end, height, 1);
        double length = 0;
        Vec3 last = draft.base();
        for (int i = 1; i <= 40; i++) {
            Vec3 next = draft.curve(i / 40.0);
            length += next.distanceTo(last);
            last = next;
        }
        return new FlightPath(start, end, height, LIFT_TICKS + Math.max(12, (int) Math.ceil(length / TOP_SPEED) + RAMP / 2));
    }

    /** Hier endet die Startphase und der Bogen beginnt. */
    private Vec3 base() { return start.add(0, LIFT_HEIGHT, 0); }

    /** Zeigt schon schräg zum Ziel, damit der Schub sofort in dessen Richtung geht. */
    private Vec3 first() {
        Vec3 flat = new Vec3(end.x - start.x, 0, end.z - start.z);
        double reach = Math.min(flat.length() * 0.35, height);
        return base().add(flat.normalize().scale(reach)).add(0, height * 0.6, 0);
    }

    private Vec3 second() { return new Vec3(end.x + (start.x - end.x) * 0.15, Math.max(base().y, end.y) + height, end.z + (start.z - end.z) * 0.15); }

    private Vec3 curve(double s) {
        double r = 1 - s;
        return base().scale(r * r * r).add(first().scale(3 * r * r * s)).add(second().scale(3 * r * s * s)).add(end.scale(s * s * s));
    }

    /** Anteil des Bogens: kurzer harter Schub, danach gleichbleibend schnell. */
    private double progress(double age) {
        double ticks = Math.max(1, duration - LIFT_TICKS);
        double x = Mth.clamp((age - LIFT_TICKS) / ticks, 0, 1);
        double ramp = Math.min(0.5, RAMP / ticks);
        return (x < ramp ? x * x / (2 * ramp) : x - ramp / 2) / (1 - ramp / 2);
    }

    /** {@code age} unter 0: die Rakete wartet noch im Silo. */
    public Vec3 position(double age) {
        if (age >= LIFT_TICKS) return curve(progress(age));
        double up = Math.max(0, age) / LIFT_TICKS;
        return start.add(0, LIFT_HEIGHT * up * up, 0);
    }

    /** Flugrichtung (Länge 1). */
    public Vec3 direction(double age) {
        if (age <= LIFT_TICKS) return new Vec3(0, 1, 0);
        double s = Mth.clamp(progress(age), 0.001, 0.999);
        return curve(s + 0.001).subtract(curve(s - 0.001)).normalize();
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putDouble("sx", start.x);
        tag.putDouble("sy", start.y);
        tag.putDouble("sz", start.z);
        tag.putDouble("ex", end.x);
        tag.putDouble("ey", end.y);
        tag.putDouble("ez", end.z);
        tag.putDouble("height", height);
        tag.putInt("duration", duration);
        return tag;
    }

    public static FlightPath load(CompoundTag tag) {
        return new FlightPath(new Vec3(tag.getDouble("sx"), tag.getDouble("sy"), tag.getDouble("sz")),
                new Vec3(tag.getDouble("ex"), tag.getDouble("ey"), tag.getDouble("ez")),
                tag.getDouble("height"), Math.max(1, tag.getInt("duration")));
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Flugbahn der Rakete im Bogen
 */
