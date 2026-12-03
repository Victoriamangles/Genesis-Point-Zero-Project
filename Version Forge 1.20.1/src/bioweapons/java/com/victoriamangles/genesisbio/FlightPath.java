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

    /** Höchstgeschwindigkeit in Blöcken je Tick. */
    private static final double TOP_SPEED = 2.5;

    public static FlightPath between(Vec3 start, Vec3 end) {
        double distance = Math.hypot(end.x - start.x, end.z - start.z);
        double height = Mth.clamp(distance * 0.45, 30, 140);
        FlightPath draft = new FlightPath(start, end, height, 1);
        double length = 0;
        Vec3 last = start;
        for (int i = 1; i <= 40; i++) {
            Vec3 next = draft.curve(i / 40.0);
            length += next.distanceTo(last);
            last = next;
        }
        return new FlightPath(start, end, height, Math.max(90, (int) Math.ceil(length * 1.5 / TOP_SPEED)));
    }

    private Vec3 first() { return start.add(0, height, 0); }

    private Vec3 second() { return new Vec3(end.x + (start.x - end.x) * 0.15, Math.max(start.y, end.y) + height, end.z + (start.z - end.z) * 0.15); }

    private Vec3 curve(double s) {
        double r = 1 - s;
        return start.scale(r * r * r).add(first().scale(3 * r * r * s)).add(second().scale(3 * r * s * s)).add(end.scale(s * s * s));
    }

    /** Langsames Abheben, dann immer schneller. */
    private double progress(double age) { return Math.pow(Mth.clamp(age / duration, 0, 1), 1.5); }

    public Vec3 position(double age) { return curve(progress(age)); }

    /** Flugrichtung (Länge 1). */
    public Vec3 direction(double age) {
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
