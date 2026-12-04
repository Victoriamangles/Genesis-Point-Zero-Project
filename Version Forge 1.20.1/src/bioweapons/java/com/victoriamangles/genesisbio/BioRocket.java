package com.victoriamangles.genesisbio;

import com.victoriamangles.genesis.core.PathogenDefinitions;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.phys.AABB;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

import javax.annotation.Nullable;
import java.util.UUID;

public class BioRocket extends Entity {

    private static final EntityDataAccessor<Boolean> FALLING = SynchedEntityData.defineId(BioRocket.class, EntityDataSerializers.BOOLEAN);

    private static final EntityDataAccessor<Integer> AGENT = SynchedEntityData.defineId(BioRocket.class, EntityDataSerializers.INT);
    /** Sorten der Rakete; Nummer 1 bis 6, passend zur Anzeige in der Startanlage. */
    public static final String[] AGENTS = {"herpes", "zombie", "corona", "spore", "frost", "ender"};

    public static int agentOf(String pathogen) {
        String name = com.victoriamangles.genesis.core.BioagentRules.agentName(pathogen);
        for (int i = 0; i < AGENTS.length; i++) if (AGENTS[i].equals(name)) return i + 1;
        return 3;
    }

    /** Bogenflug: Bahn (leer = senkrechter Flug) und Flugalter. */
    private static final EntityDataAccessor<CompoundTag> PATH = SynchedEntityData.defineId(BioRocket.class, EntityDataSerializers.COMPOUND_TAG);
    private static final EntityDataAccessor<Integer> AGE = SynchedEntityData.defineId(BioRocket.class, EntityDataSerializers.INT);
    /** Halbe Länge der Rakete: Abstand von der Entity-Position (Düse) zur Mitte. */
    public static final double HALF = 2.25;

    private static final EntityDataAccessor<Integer> FAT = SynchedEntityData.defineId(BioRocket.class, EntityDataSerializers.INT);
    private FlightPath path;
    /** Nur Client: bei Salven weniger Partikel je Rakete, sonst bricht die Bildrate ein. */
    private static long crowdTick;
    private static int crowdNow, crowdLast;
    private int age;

    private String pathogen = "";
    /** Nur Anzeige: Höhe beim Abheben, dort entsteht die Rauchwalze. */
    private Double startY;
    private UUID owner;
    /** Faktor auf die Wirkung beim Einschlag. */
    private float power = 1f;

    public BioRocket(EntityType<? extends BioRocket> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    public static BioRocket ascending(Level level, double x, double y, double z, int agent) {
        BioRocket r = new BioRocket(BioweaponsMod.ROCKET_ENTITY.get(), level);
        r.setPos(x, y, z);
        r.entityData.set(AGENT, agent);
        return r;
    }

    public static BioRocket falling(Level level, double x, double y, double z, String pathogen, @Nullable UUID owner) {
        BioRocket r = ascending(level, x, y, z, agentOf(pathogen));
        r.pathogen = pathogen;
        r.owner = owner;
        r.entityData.set(FALLING, true);
        return r;
    }

    /** Sichtbarer Flug im Bogen bis zum Ziel; {@code nozzle} ist die Düse in der Startanlage. */
    public static BioRocket arc(Level level, Vec3 nozzle, Vec3 target, String pathogen, @Nullable UUID owner) {
        BioRocket r = ascending(level, nozzle.x, nozzle.y, nozzle.z, agentOf(pathogen));
        r.pathogen = pathogen;
        r.owner = owner;
        r.path = FlightPath.between(nozzle.add(0, HALF, 0), target);
        r.entityData.set(PATH, r.path.save());
        return r;
    }

    /** So viele Ticks steht die Rakete noch im Silo, bevor sie zündet. */
    public BioRocket wait(int ticks) {
        age = -Math.max(0, ticks);
        entityData.set(AGE, age);
        return this;
    }

    public int age() { return age; }

    /** Nach dem Verlassen des Silos wächst die Rakete. */
    public float grow(float partial) {
        if (isFalling()) return GROWN;
        return 1f + (GROWN - 1f) * net.minecraft.util.Mth.clamp((age + partial - FlightPath.LIFT_TICKS) / 10f, 0f, 1f);
    }

    private static final float GROWN = 1.6f;

    /** Alter weiterzählen; der Client zählt selbst (flüssig) und gleicht nur bei Abweichung an. */
    private void advanceAge() {
        age++;
        if (!level().isClientSide) {
            entityData.set(AGE, age);
            if (age == 1) RocketSounds.play((ServerLevel) level(), position(), RocketSounds.IGNITE, 5f, 10);
        } else if (Math.abs(entityData.get(AGE) - age) > 2) age = entityData.get(AGE);
        if (age == FlightPath.LIFT_TICKS) boost();
    }

    /** Der Stoß am Ende des Aufstiegs: Knall, Rauchring und Flammenstoß. */
    private void boost() {
        if (!level().isClientSide) {
            RocketSounds.play((ServerLevel) level(), position(), RocketSounds.BOOST, 6f, 6);
            return;
        }
        for (int i = 0; i < 48; i++) {
            double a = i * Math.PI / 24, v = 0.5 + random.nextDouble() * 0.25;
            particle(i % 3 == 0 ? ParticleTypes.FLAME : ParticleTypes.CLOUD, getX(), getY() + HALF * 0.3, getZ(),
                    Math.cos(a) * v, -0.05, Math.sin(a) * v);
        }
        particle(ParticleTypes.FLASH, getX(), getY(), getZ(), 0, 0, 0);
    }

    /** Dampfstöße aus den Seiten der Anlage kurz vor der Zündung. */
    private void vent(double x, double y, double z) {
        for (int i = 0; i < 4; i++) {
            double dx = i < 2 ? (i * 2 - 1) : 0, dz = i < 2 ? 0 : (i * 2 - 5);
            particle(ParticleTypes.CLOUD, x + dx * 0.8, y + 0.3, z + dz * 0.8, dx * 0.25, 0.04, dz * 0.25);
        }
    }

    public BioRocket fat(int level) {
        entityData.set(FAT, level);
        return this;
    }

    public int fat() { return entityData.get(FAT); }

    public BioRocket power(float factor) {
        power = factor;
        return this;
    }

    @Nullable
    public FlightPath path() {
        if (path == null) {
            CompoundTag tag = entityData.get(PATH);
            if (!tag.isEmpty()) path = FlightPath.load(tag);
        }
        return path;
    }

    /** Wohin die Spitze gerade zeigt. */
    public Vec3 heading(float partial) {
        if (path() != null) return path.direction(age + partial);
        return new Vec3(0, isFalling() ? -1 : 1, 0);
    }

    public int agent() { return entityData.get(AGENT); }

    public boolean isFalling() { return entityData.get(FALLING); }

    @Override
    protected void defineSynchedData() {
        entityData.define(FALLING, false);
        entityData.define(AGENT, 1);
        entityData.define(PATH, new CompoundTag());
        entityData.define(AGE, 0);
        entityData.define(FAT, 0);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) countCrowd();
        if (path() != null) {
            flyArc();
            return;
        }
        boolean down = isFalling();
        if (!down) {
            advanceAge();
            if (age <= 0) {
                if (level().isClientSide && age > -20) {
                    groundSmoke(getX(), getY(), getZ());
                    vent(getX(), getY(), getZ());
                }
                return;
            }
        }
        double speed = down ? -1.2 : age <= FlightPath.LIFT_TICKS
                ? FlightPath.LIFT_SPEED * age / FlightPath.LIFT_TICKS
                : Math.min(6.0, FlightPath.LIFT_SPEED + (age - FlightPath.LIFT_TICKS) * 1.5);
        Vec3 next = position().add(0, speed, 0);
        if (level().isClientSide) {
            Vec3 heading = heading(0);
            if (!down && startY == null) startY = getY();
            exhaust(position().add(0, HALF, 0), heading, Math.abs(speed), down ? 8 : 40);
            if (!down && age < 60) groundSmoke(getX(), startY, getZ());
        } else if (down) {
            BlockPos below = BlockPos.containing(next);
            if (!level().getBlockState(below).getCollisionShape(level(), below).isEmpty()
                    || !level().getFluidState(below).isEmpty() || next.y < level().getMinBuildHeight()) {
                impact((ServerLevel) level(), position());
                return;
            }
        } else if (age > FlightPath.LIFT_TICKS + 110) {
            discard();
            return;
        }
        setPos(next.x, next.y, next.z);
    }

    private void countCrowd() {
        long now = level().getGameTime();
        if (now != crowdTick) {
            crowdTick = now;
            crowdLast = crowdNow;
            crowdNow = 0;
        }
        crowdNow++;
    }

    private void flyArc() {
        boolean client = level().isClientSide;
        advanceAge();
        if (age <= 0) {
            if (client && age > -20) {
                groundSmoke(path.start().x, path.start().y - HALF, path.start().z);
                vent(path.start().x, path.start().y - HALF, path.start().z);
            }
            return;
        }
        Vec3 before = path.position(age - 1);
        Vec3 centre = path.position(age);
        Vec3 heading = path.direction(age);
        setPos(centre.x, centre.y - HALF, centre.z);
        if (client) {
            exhaust(centre, heading, centre.distanceTo(before), age < path.duration() / 2 ? 40 : 16);
            if (age < 60) groundSmoke(path.start().x, path.start().y - HALF, path.start().z);
            return;
        }
        ServerLevel level = (ServerLevel) level();
        if (age % 5 == 1) {
            for (int ahead = 0; ahead <= 18; ahead += 6) keepLoaded(level, path.position(age + ahead));
            keepLoaded(level, path.end());
        }
        // erst weg von der eigenen Anlage auf Hindernisse achten
        boolean clear = Math.hypot(centre.x - path.start().x, centre.z - path.start().z) > 6 || age > path.duration() * 0.7;
        Vec3 nose = centre.add(heading.scale(HALF));
        if (clear) {
            BlockHitResult hit = level.clip(new ClipContext(before.add(heading.scale(HALF)), nose,
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, this));
            if (hit.getType() != HitResult.Type.MISS) {
                impact(level, hit.getLocation());
                return;
            }
        }
        if (age >= path.duration()) impact(level, path.end());
    }

    private static void keepLoaded(ServerLevel level, Vec3 at) {
        BlockPos pos = BlockPos.containing(at);
        level.getChunkSource().addRegionTicket(TicketType.PORTAL, new ChunkPos(pos), 3, pos);
    }

    /** Die Bahn rechnet der Client selbst; Positionspakete würden nur ruckeln. */
    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps, boolean teleport) {
        if (path() == null) super.lerpTo(x, y, z, yRot, xRot, steps, teleport);
    }

    /** Feuerstrahl, Funken und Rauchfahne, entgegen der Flugrichtung. */
    private void exhaust(Vec3 centre, Vec3 heading, double speed, int amount) {
        Vec3 tail = centre.subtract(heading.scale(HALF * grow(0)));
        Vec3 back = heading.scale(-1);
        for (int i = 0; i < amount; i++) {
            Vec3 at = tail.add(back.scale(random.nextDouble() * (speed + 1.5)));
            double push = 0.35 + random.nextDouble() * 0.4;
            particle(i % 5 == 0 ? ParticleTypes.LARGE_SMOKE : ParticleTypes.FLAME,
                    at.x + random.nextGaussian() * 0.22, at.y + random.nextGaussian() * 0.1, at.z + random.nextGaussian() * 0.22,
                    back.x * push + random.nextGaussian() * 0.05, back.y * push, back.z * push + random.nextGaussian() * 0.05);
        }
        for (int i = 0; i < 8; i++) {
            Vec3 at = tail.add(back.scale(2 + random.nextDouble() * (speed + 2)));
            particle(ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, at.x + random.nextGaussian() * 0.4, at.y, at.z + random.nextGaussian() * 0.4,
                    random.nextGaussian() * 0.02, 0.01, random.nextGaussian() * 0.02);
        }
        if (heading.y > 0) particle(ParticleTypes.LAVA, tail.x, tail.y - 0.5, tail.z, 0, 0, 0);
    }

    /** Rauchwalze am Boden beim Abheben. */
    private void groundSmoke(double x, double y, double z) {
        for (int i = 0; i < 30; i++) {
            double a = random.nextDouble() * Math.PI * 2, v = 0.15 + random.nextDouble() * 0.45;
            particle(i % 4 == 0 ? ParticleTypes.FLAME : i % 2 == 0 ? ParticleTypes.CLOUD : ParticleTypes.LARGE_SMOKE,
                    x, y + 0.1, z, Math.cos(a) * v, 0.01 + random.nextDouble() * 0.05, Math.sin(a) * v);
        }
    }

    private void particle(ParticleOptions type, double x, double y, double z, double dx, double dy, double dz) {
        if (crowdLast > 4 && random.nextInt(crowdLast) >= 4) return;
        level().addAlwaysVisibleParticle(type, true, x, y, z, dx, dy, dz);
    }

    private void impact(ServerLevel level, Vec3 at) {
        Strikes.impact(level, at, pathogen, owner, this, power);
        discard();
    }

    @Override
    public AABB getBoundingBoxForCulling() { return getBoundingBox().inflate(8); }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) { return distance < 256 * 256; }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        entityData.set(FALLING, tag.getBoolean("falling"));
        entityData.set(AGENT, tag.getInt("agent"));
        pathogen = tag.getString("pathogen");
        owner = tag.hasUUID("owner") ? tag.getUUID("owner") : null;
        entityData.set(PATH, tag.getCompound("path"));
        path = null;
        age = tag.getInt("age");
        power = tag.contains("power") ? tag.getFloat("power") : 1f;
        entityData.set(FAT, tag.getInt("fat"));
        entityData.set(AGE, age);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putBoolean("falling", isFalling());
        tag.putInt("agent", agent());
        tag.putString("pathogen", pathogen);
        if (owner != null) tag.putUUID("owner", owner);
        tag.put("path", entityData.get(PATH));
        tag.putInt("age", age);
        tag.putFloat("power", power);
        tag.putInt("fat", fat());
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() { return NetworkHooks.getEntitySpawningPacket(this); }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Sichtbare Rakete: Bogenflug, steigend oder stuerzend
 */
