package com.ssbleach.seireitei;

import com.ssbleach.net.Net;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Someone who lives here. Nothing can hurt them, and they stay by their place. */
public class Townsfolk extends PathfinderMob {
    private static final EntityDataAccessor<Integer> ROLE = SynchedEntityData.defineId(Townsfolk.class, EntityDataSerializers.INT);
    private String post = "";
    private Vec3 place;
    private float faces;
    private int roam;

    /** Somebody who isn't from any one place. */
    protected final void looks(Role r) {
        entityData.set(ROLE, r.ordinal());
    }

    public Townsfolk(EntityType<? extends Townsfolk> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder attributes() {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 40).add(Attributes.MOVEMENT_SPEED, 0.22).add(Attributes.KNOCKBACK_RESISTANCE, 1);
    }

    public void settle(Town.Post p) {
        post = p.id();
        place = p.at();
        faces = p.yaw();
        roam = p.roam();
        entityData.set(ROLE, p.role().ordinal());
        setCustomName(null);
        moveTo(place.x, place.y, place.z, faces, 0);
        yBodyRot = yHeadRot = faces;
        restrictTo(BlockPos.containing(place), Math.max(1, roam));
    }

    public String post() {
        return post;
    }

    public Role role() {
        return Role.values()[Math.floorMod(entityData.get(ROLE), Role.values().length)];
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(ROLE, Role.GUARD.ordinal());
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new LookAtPlayerGoal(this, Player.class, 7, 1));
        goalSelector.addGoal(2, new MoveTowardsRestrictionGoal(this, 0.9) {
            @Override
            public boolean canUse() {
                return roam > 0 && super.canUse();
            }
        });
        goalSelector.addGoal(3, new WaterAvoidingRandomStrollGoal(this, 0.8, 0.002f) {
            @Override
            public boolean canUse() {
                return roam > 0 && super.canUse();
            }
        });
        goalSelector.addGoal(4, new RandomLookAroundGoal(this) {
            @Override
            public boolean canUse() {
                return roam > 0 && super.canUse();
            }
        });
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (roam == 0 && place != null) {
            // Someone on duty turns their head to you, and their body back to where it was.
            yBodyRot = net.minecraft.util.Mth.approachDegrees(yBodyRot, faces, 4);
            if (position().distanceToSqr(place) > 0.6) {
                moveTo(place.x, place.y, place.z, faces, 0);
            }
        }
    }

    @Override
    public int getMaxHeadYRot() {
        return 65;
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND || player.isSpectator()) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer sp) {
            getLookControl().setLookAt(sp);
            Talk.Page page = Talk.greet(sp, this);
            Net.openTalk(sp, getId(), page);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public Component getName() {
        return Component.translatable(role().key());
    }

    @Override
    public boolean isInvulnerableTo(DamageSource s) {
        return !s.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && !(s.getEntity() instanceof Player p && p.isCreative() && p.isShiftKeyDown());
    }

    @Override
    public boolean removeWhenFarAway(double d) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity e) {
    }

    @Override
    public boolean canBeLeashed(Player p) {
        return false;
    }

    @Override
    public boolean canChangeDimensions() {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag t) {
        super.addAdditionalSaveData(t);
        t.putString("post", post);
        t.putInt("role", role().ordinal());
        t.putFloat("faces", faces);
        t.putInt("roam", roam);
        if (place != null) {
            t.putDouble("px", place.x);
            t.putDouble("py", place.y);
            t.putDouble("pz", place.z);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag t) {
        super.readAdditionalSaveData(t);
        post = t.getString("post");
        entityData.set(ROLE, t.getInt("role"));
        faces = t.getFloat("faces");
        roam = t.getInt("roam");
        if (t.contains("px")) {
            place = new Vec3(t.getDouble("px"), t.getDouble("py"), t.getDouble("pz"));
            restrictTo(BlockPos.containing(place), Math.max(1, roam));
        }
    }
}
