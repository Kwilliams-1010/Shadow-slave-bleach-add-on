package com.ssbleach.fx;

import com.ssbleach.hollow.Hollow;
import com.ssbleach.hollow.ModEntities;
import java.util.function.Predicate;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

/** Something a power brings into the world for a while: ice, a ring of swords, a dragon. It's never saved, and it cleans up after itself. */
public final class Conjured extends Entity {
    public enum Kind {
        PILLAR, CASE, FLOWER, WINGS, DRAGON, FROST, SWORD_RING, GREAT_SWORD, WAVE, BEAM, ORB, ANTLER, WEAK, FLAMES, FLAME_RING, EMBERS, EMBERS_STILL, BLADE_FIRE, RIPPLE, RODS, COFFIN, HALO, NEEDLE, MARK, SHAFT, SPOT, SINKER, CHAIN, TREMOR, ART, SEAL, STREAK, HOST, THROWN, GIANT, CLEAVE, CREST, AURA, RIFT;

        /** Follows whoever it is on. */
        boolean follows() {
            return this == CASE || this == FLOWER || this == WINGS || this == FLAME_RING || this == EMBERS || this == BLADE_FIRE || this == RODS || this == HALO || this == HOST || this == GIANT || this == CREST || this == AURA;
        }
    }

    /** Its colours come a moment after it does. Until then it isn't drawn. */
    private static final int UNPAINTED = -1;
    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(Conjured.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ON = SynchedEntityData.defineId(Conjured.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> LIFE = SynchedEntityData.defineId(Conjured.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(Conjured.class, EntityDataSerializers.FLOAT);

    private static final EntityDataAccessor<Integer> EDGE = SynchedEntityData.defineId(Conjured.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> CORE = SynchedEntityData.defineId(Conjured.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> TALL = SynchedEntityData.defineId(Conjured.class, EntityDataSerializers.FLOAT);

    private static final EntityDataAccessor<Float> TURN = SynchedEntityData.defineId(Conjured.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> TILT = SynchedEntityData.defineId(Conjured.class, EntityDataSerializers.FLOAT);

    /** For drawing a beam between two ticks. */
    public float turnO, tiltO, tallO;
    /** Only where it's drawn: whether its landing has been felt, and its sparks have flown. */
    public boolean felt, sparked;

    /** Only where it's drawn: the blade it's a copy of, and when it last changed its mind. */
    public net.minecraft.world.item.ItemStack like = net.minecraft.world.item.ItemStack.EMPTY;
    public float since, before;

    private Predicate<Conjured> each;
    private float strength = 24;

    public Conjured(EntityType<? extends Conjured> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    /**
     * @param on   who it follows or belongs to, or null
     * @param life ticks until it goes
     * @param size how big: 1 is as it was made; for frost and rings, the radius
     * @param each runs every tick on the server; false ends it. May be null
     */
    public static Conjured make(ServerLevel level, Kind kind, Vec3 at, float yaw, Entity on, int life, float size, Predicate<Conjured> each) {
        Conjured c = ModEntities.CONJURED.get().create(level);
        c.entityData.set(KIND, kind.ordinal());
        c.entityData.set(ON, on == null ? -1 : on.getId());
        c.entityData.set(LIFE, life);
        c.entityData.set(SIZE, size);
        c.each = each;
        c.refreshDimensions();
        c.moveTo(at.x, at.y, at.z, yaw, 0);
        level.addFreshEntity(c);
        return c;
    }

    /** For waves: the colour outside, the colour inside and half its height. */
    public Conjured painted(int edge, int core, float tall) {
        entityData.set(EDGE, edge);
        entityData.set(CORE, core);
        entityData.set(TALL, tall);
        return this;
    }

    public boolean waits() {
        return edge() == UNPAINTED && switch (kind()) {
            case WAVE, BEAM, ORB, ANTLER, FLAMES, FLAME_RING, RIPPLE, RODS, COFFIN, HALO, MARK, SHAFT, SPOT, SINKER, CHAIN, TREMOR, ART, SEAL, STREAK, HOST, THROWN, GIANT, CLEAVE, CREST, AURA, RIFT -> true;
            default -> false;
        };
    }

    /** For waves: made of fire. */
    public Conjured burning() {
        entityData.set(TURN, 1f);
        return this;
    }

    public int edge() {
        return entityData.get(EDGE);
    }

    public int core() {
        return entityData.get(CORE);
    }

    public float tall() {
        return entityData.get(TALL);
    }

    /** The shapes of an ART, and how it comes: out of the ground, down from the sky, or spinning flat or upright. */
    public static final String[] ARTS = {"flame", "ice", "storm", "wind", "shadow", "moon", "blood", "stone", "ring", "lantern", "grave", "kite", "bell", "scales", "page", "star", "guillotine", "boil", "wail", "hole", "maw", "legs", "web", "spikes", "sword", "serpents", "puppet", "ribs", "bonehand", "claw", "eye", "chains", "plume", "scythe", "tomb", "tentacles", "fault", "mask"};
    public static final int RISE = 0, FALL = 1, FLAT = 2, SPIN = 3, STRIKE = 4, LAND = 5, DROP = 6;
    /** How many ticks a piece that LANDs is in the air. It comes down at a slant, and then it stays where it fell. */
    public static final int LANDS = 12, DROPS = 5;

    /** @param which one of {@link #ARTS} */
    public Conjured art(int which, int how, int color, int light) {
        entityData.set(TURN, (float) which);
        entityData.set(TILT, (float) how);
        return painted(color, light, 0);
    }

    /** A ring on the ground, r across from the middle, with an element's sign in it (or none, past the last). */
    public static Conjured seal(ServerLevel level, Vec3 at, double r, int element, int color, int light, float tall, int life) {
        Conjured c = make(level, Kind.SEAL, at, 0, null, life, (float) r, null);
        c.entityData.set(TURN, (float) element);
        return c.painted(color, light, tall);
    }

    /** A line of light along a dash. */
    public static void streak(ServerLevel level, Vec3 from, Vec3 to, int color, int light) {
        Vec3 d = to.subtract(from);
        if (d.lengthSqr() > 0.5) {
            Conjured c = make(level, Kind.STREAK, from.add(0, 1, 0), 0, null, 11, 1, null).painted(color, light, 0);
            c.point(d.normalize(), (float) d.length());
        }
    }

    /** For beams: which way, and how far. Angles in radians, exact, since a degree is a block at this length. */
    public void point(Vec3 dir, float length) {
        entityData.set(TURN, (float) Mth.atan2(dir.x, dir.z));
        entityData.set(TILT, (float) Math.asin(Mth.clamp(dir.y, -1, 1)));
        entityData.set(TALL, length);
    }

    /** Bigger, or smaller, while it's there. */
    public void setSize(float s) {
        entityData.set(SIZE, s);
    }

    public void setTall(float t) {
        entityData.set(TALL, t);
    }

    public float turn() {
        return entityData.get(TURN);
    }

    public float tilt() {
        return entityData.get(TILT);
    }

    /** Turns to face the way it's going. */
    public void aim(Vec3 dir) {
        setYRot((float) (Mth.atan2(-dir.x, dir.z) * Mth.RAD_TO_DEG));
        setXRot((float) (-Mth.atan2(dir.y, dir.horizontalDistance()) * Mth.RAD_TO_DEG));
    }

    public Kind kind() {
        return Kind.values()[Math.floorMod(entityData.get(KIND), Kind.values().length)];
    }

    public Entity on() {
        return level().getEntity(entityData.get(ON));
    }

    public int life() {
        return entityData.get(LIFE);
    }

    public float size() {
        return entityData.get(SIZE);
    }

    /** Ends early, but still gets to melt or fade. */
    public void finish() {
        entityData.set(LIFE, Math.min(life(), tickCount + 8));
    }

    /** And this many ticks to do it in. */
    public void finish(int in) {
        entityData.set(LIFE, Math.min(life(), tickCount + in));
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(KIND, 0);
        entityData.define(ON, -1);
        entityData.define(LIFE, 100);
        entityData.define(SIZE, 1f);
        entityData.define(EDGE, UNPAINTED);
        entityData.define(CORE, 0xFFFFFF);
        entityData.define(TALL, 1f);
        entityData.define(TURN, 0f);
        entityData.define(TILT, 0f);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (KIND.equals(key) || SIZE.equals(key)) {
            refreshDimensions();
        }
    }

    @Override
    public EntityDimensions getDimensions(Pose p) {
        return kind() == Kind.WEAK ? EntityDimensions.fixed(size(), size()) : kind() == Kind.PILLAR ? EntityDimensions.fixed(1.05f, 3.1f) : EntityDimensions.fixed(0.4f, 0.4f);
    }

    @Override
    public void tick() {
        super.tick();
        turnO = turn();
        tiltO = tilt();
        tallO = tall();
        Entity on = kind().follows() ? on() : null;
        if (on != null) {
            setPos(on.position());
        } else {
            Vec3 v = getDeltaMovement();
            if (v.lengthSqr() > 0) {
                setPos(position().add(v));
            }
        }
        if (level() instanceof ServerLevel sl) {
            boolean lost = kind().follows() && (on() == null || !on().isAlive());
            if (tickCount > life() || lost || each != null && !each.test(this)) {
                if (kind() == Kind.PILLAR || kind() == Kind.CASE || kind() == Kind.FLOWER) {
                    Vec3 mid = getBoundingBox().getCenter();
                    sl.sendParticles(Spark.flake(0xDDF4FF, 1.4f), mid.x, mid.y, mid.z, 14, 0.4, 0.6, 0.4, 0.05);
                    playSound(SoundEvents.GLASS_BREAK, 0.4f, 1.3f);
                }
                discard();
            }
        }
    }

    @Override
    public boolean hurt(DamageSource s, float amount) {
        if (kind() == Kind.WEAK) {
            // The mask of something too tall to reach any other way: what hits it, hits its owner.
            return !level().isClientSide && on() instanceof Hollow h && h.isAlive() && h.hurtMask(s, amount);
        }
        if (kind() != Kind.PILLAR || level().isClientSide || isRemoved()) {
            return false;
        }
        strength -= amount;
        playSound(SoundEvents.GLASS_HIT, 1, 0.9f);
        ((ServerLevel) level()).sendParticles(Spark.flake(0xDDF4FF, 1.2f), getX(), getY() + 1.4, getZ(), 6, 0.4, 0.7, 0.4, 0.04);
        if (strength <= 0) {
            entityData.set(LIFE, 0);
        }
        return true;
    }

    @Override
    public boolean canBeCollidedWith() {
        return kind() == Kind.PILLAR && isAlive();
    }

    @Override
    public boolean isPickable() {
        return (kind() == Kind.PILLAR || kind() == Kind.WEAK) && isAlive();
    }

    @Override
    public boolean isAttackable() {
        return kind() == Kind.PILLAR || kind() == Kind.WEAK;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(switch (kind()) {
            case FROST, SWORD_RING, GREAT_SWORD, WAVE -> size() + 6;
            case DRAGON -> 9;
            case GIANT, CLEAVE -> size() * 1.6f + 3;
            case ART -> size() * 7 + (tilt() == LAND || tilt() == DROP ? 24 : 2);
            case ORB, AURA -> size() * 3 + 5;
            case RIFT -> size() * 2 + 4;
            case BEAM, SHAFT, SPOT, CHAIN, TREMOR, STREAK, SEAL -> tall() + size() + 2;
            case FLAMES, EMBERS, EMBERS_STILL, RIPPLE, COFFIN -> size() + tall() + 2;
            default -> 4;
        });
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double d) {
        return d < (kind() == Kind.RIFT ? 200 * 200 : 128 * 128);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag t) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag t) {
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
