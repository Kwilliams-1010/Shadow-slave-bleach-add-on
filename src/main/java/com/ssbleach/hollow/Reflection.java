package com.ssbleach.hollow;

import com.ssbleach.fx.Sounds;
import com.ssbleach.fx.Spark;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** What Kanagu's forge makes of the weapon you bring: somebody the same height as you, holding the same thing, who has had longer to practise. */
public final class Reflection extends Fighter {
    public enum Move { STANCE, CUTS, THRUST, GUARD, RIPOSTE, STEP }

    public static final int CUT_ONE = 8, CUT_TWO = 17, CUT_THREE = 30, CUTS = 42, THRUST_GO = 14, THRUST = 34, GUARD = 34, RIPOSTE_HIT = 6, RIPOSTE = 22, STEP = 10;
    private static final int GOLD = 0xFFD890;

    private int rest = 20, guardRest = 80, thrustRest = 50;
    private boolean struck;

    public Reflection(EntityType<? extends Reflection> type, Level level) {
        super(type, level);
        xpReward = 80;
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 320).add(Attributes.ATTACK_DAMAGE, 18).add(Attributes.MOVEMENT_SPEED, 0.34).add(Attributes.FOLLOW_RANGE, 40).add(Attributes.KNOCKBACK_RESISTANCE, 0.6).add(Attributes.ARMOR, 10);
    }

    @Override
    protected void registerGoals() {
        targets();
    }

    /** Takes up whatever they're holding. The better the weapon, the harder this is. */
    public void copy(Player p) {
        setItemSlot(EquipmentSlot.MAINHAND, p.getMainHandItem().copyWithCount(1));
        for (EquipmentSlot s : EquipmentSlot.values()) {
            setDropChance(s, 0);
        }
        double hits = p.getAttributeValue(Attributes.ATTACK_DAMAGE);
        // its own arm is fixed: the weapon's modifiers come on top of that
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(Mth.clamp(9 + hits * 0.35, 12, 22));
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(Mth.clamp(180 + hits * 9, 240, 640));
        setHealth(getMaxHealth());
    }

    /** What one of its blows is worth, whatever odd attributes the weapon has. */
    private float share(float k) {
        return k * (float) (Mth.clamp(getAttributeBaseValue(Attributes.ATTACK_DAMAGE), 12, 22) / Math.max(1, getAttributeValue(Attributes.ATTACK_DAMAGE)));
    }

    public Move state() {
        return Move.values()[Math.floorMod(move(), Move.values().length)];
    }

    @Override
    protected AABB mask() {
        Vec3 c = position().add(0, 1.62, 0);
        return new AABB(c, c).inflate(0.26);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        ServerLevel sl = (ServerLevel) level();
        LivingEntity t = getTarget();
        rest--;
        guardRest--;
        thrustRest--;
        switch (state()) {
            case STANCE -> stance(t);
            case CUTS -> {
                getNavigation().stop();
                boolean hit = ticks == CUT_ONE || ticks == CUT_TWO || ticks == CUT_THREE;
                if (t != null && !hit) {
                    face(t.position(), 13);
                    if (ticks < CUT_THREE && horizontal(t) > 2.2) {
                        Vec3 f = forward().scale(0.2);
                        setDeltaMovement(f.x, getDeltaMovement().y, f.z);
                    }
                }
                if (hit) {
                    playSound(Sounds.SLASH.get(), 1, Sounds.near(ticks == CUT_THREE ? 0.7f : 1.1f));
                    boolean last = ticks == CUT_THREE;
                    near(position().add(forward().scale(1.5)), last ? 2 : 1.7).forEach(e -> {
                        e.invulnerableTime = 0;
                        strike(e, share(last ? 1.25f : 0.7f), last ? 0.9 : 0.15, last ? 0.3 : 0.05);
                    });
                    Vec3 at = position().add(forward().scale(1.6)).add(0, 1.1, 0);
                    sl.sendParticles(Spark.glow(GOLD, 1.3f), at.x, at.y, at.z, 8, 0.6, 0.2, 0.6, 0.04);
                }
                if (ticks >= CUTS) {
                    rest = 16 + random.nextInt(14);
                    go(Move.STANCE);
                }
            }
            case THRUST -> {
                getNavigation().stop();
                if (t != null && ticks < THRUST_GO) {
                    face(t.position(), 14);
                }
                if (ticks == THRUST_GO) {
                    struck = false;
                    playSound(Sounds.WAVE.get(), 1, Sounds.near(1.3f));
                    Vec3 f = forward().scale(1.5);
                    setDeltaMovement(f.x, 0.12, f.z);
                    hasImpulse = true;
                }
                if (ticks >= THRUST_GO && ticks < THRUST_GO + 8 && !struck) {
                    for (LivingEntity e : near(position().add(forward().scale(1.2)), 1.2)) {
                        struck |= strike(e, share(1.4f), 0.8, 0.25);
                    }
                }
                if (ticks >= THRUST) {
                    thrustRest = 90;
                    rest = 18;
                    go(Move.STANCE);
                }
            }
            case GUARD -> {
                getNavigation().stop();
                if (t != null) {
                    face(t.position(), 12);
                }
                if (ticks % 6 == 0) {
                    Vec3 at = position().add(forward().scale(0.7)).add(0, 1.3, 0);
                    sl.sendParticles(Spark.glow(GOLD, 1.1f), at.x, at.y, at.z, 2, 0.2, 0.3, 0.2, 0.01);
                }
                if (ticks >= GUARD) {
                    guardRest = 110;
                    go(Move.STANCE);
                }
            }
            case RIPOSTE -> {
                if (ticks == RIPOSTE_HIT) {
                    playSound(SoundEvents.PLAYER_ATTACK_CRIT, 1.2f, 0.8f);
                    near(position().add(forward().scale(1.5)), 1.9).forEach(e -> strike(e, share(1.1f), 0.7, 0.25));
                }
                if (ticks >= RIPOSTE) {
                    guardRest = 130;
                    rest = 14;
                    go(Move.STANCE);
                }
            }
            case STEP -> {
                if (ticks >= STEP) {
                    go(Move.STANCE);
                }
            }
        }
    }

    private void stance(LivingEntity t) {
        if (t == null || !t.isAlive()) {
            return;
        }
        double far = horizontal(t);
        face(t.position(), 16);
        getLookControl().setLookAt(t, 40, 40);
        boolean sees = getSensing().hasLineOfSight(t);
        if (sees && far < 3 && rest <= 0) {
            go(Move.CUTS);
        } else if (sees && far > 4.5 && far < 11 && thrustRest <= 0) {
            go(Move.THRUST);
        } else if (sees && far < 5 && guardRest <= 0) {
            playSound(SoundEvents.ARMOR_EQUIP_IRON, 1, 1.4f);
            go(Move.GUARD);
        } else if (far < 2.4 && rest > 8 && random.nextInt(30) == 0) {
            springBack(t, 0.7);
            go(Move.STEP);
        } else if (far > 2.6 && tickCount % 4 == 0) {
            getNavigation().moveTo(t, far > 8 ? 1.25 : 1);
        } else if (far <= 2.6) {
            getNavigation().stop();
        }
    }

    @Override
    public boolean hurt(DamageSource s, float amount) {
        if (state() == Move.GUARD && s.getSourcePosition() != null && !s.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            Vec3 from = s.getSourcePosition().subtract(position()).multiply(1, 0, 1).normalize();
            if (from.dot(forward()) > 0.2) { // go round it, or wait
                playSound(Sounds.CLASH.get(), 1.2f, Sounds.near(1.1f));
                if (s.getEntity() instanceof LivingEntity e && horizontal(e) < 4) {
                    go(Move.RIPOSTE);
                }
                return false;
            }
        }
        return super.hurt(s, amount * Might.felt(this, s, Might.MIRRORED));
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected void dropEquipment() { // it was never real
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource s, int looting, boolean player) {
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return null;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource s) {
        return SoundEvents.AMETHYST_BLOCK_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.AMETHYST_BLOCK_BREAK;
    }
}
