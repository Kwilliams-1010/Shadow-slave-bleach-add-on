package com.ssbleach.zanpakuto;

import com.ssbleach.SsBleach;
import com.ssbleach.combat.Foes;
import com.ssbleach.fx.Spark;
import com.ssbleach.fx.Sounds;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * What a weapon is like to fight with: how hard it hits, how fast, how far it reaches, how it's held and swung, and what a full swing does besides.
 * The slow ones hit much harder and the light ones much more often, and over a whole fight it comes to about the same.
 */
@Mod.EventBusSubscriber(modid = SsBleach.ID)
public enum Heft {
    KATANA(1, 0, 0, Swing.CUT, Edge.NONE),
    /** In {@link Style}'s order, two for each. */
    FANG_0(1.08f, 0, 0.3, Swing.CUT, Edge.BLEED), FANG_1(1.15f, -0.25, 1, Swing.SWEEP, Edge.SWEEP), BLOOM_0(0.85f, 0.5, 0, Swing.SWEEP, Edge.SWEEP), BLOOM_1(0.85f, 0.45, 0.3, Swing.LIGHT, Edge.TWICE),
    STEP_0(0.78f, 0.85, 0.3, Swing.THRUST, Edge.QUICK), STEP_1(1.32f, -0.5, 1.2, Swing.SWEEP, Edge.SWEEP), WARD_0(1.3f, -0.5, 0.3, Swing.HEAVY, Edge.GUARD), WARD_1(1.35f, -0.5, 0, Swing.HEAVY, Edge.CRUSH),
    LASH_0(0.95f, 0.15, 1, Swing.LIGHT, Edge.PULL), LASH_1(0.92f, 0.15, 1.6, Swing.SWEEP, Edge.PULL), SWARM_0(0.82f, 0.6, 0, Swing.THRUST, Edge.BLEED), SWARM_1(0.92f, 0.35, 0.3, Swing.CUT, Edge.BLEED),
    ECHO_0(1.02f, 0.05, 0.3, Swing.PAIR, Edge.TWICE), ECHO_1(0.95f, 0.3, 0.6, Swing.SPIN, Edge.TWICE), FALL_0(1.65f, -0.75, 0.4, Swing.SLAM, Edge.CRUSH), FALL_1(1.5f, -0.65, 0.5, Swing.SLAM, Edge.SWEEP),
    CLAW(0.9f, 0.4, 0, Swing.LIGHT, Edge.BLEED), BOW(0.7f, 0, 0, Swing.LIGHT, Edge.NONE);

    /** How it moves. Drawn by client/Stance.java. */
    public enum Swing {
        CUT(true), SWEEP(true), HEAVY(true), SLAM(true), SPIN(true), THRUST(false), LIGHT(false),
        /** One in each hand, if the other one's empty. */
        PAIR(false);

        /** Both hands, if the other one's empty. */
        public final boolean both;

        Swing(boolean both) {
            this.both = both;
        }
    }

    /** What a full swing does besides. */
    public enum Edge {
        NONE, SWEEP, CRUSH, TWICE, QUICK, GUARD, PULL, BLEED;

        public String key() {
            return "heft.ssbleach." + name().toLowerCase(Locale.ROOT);
        }
    }

    static final float SWEEPS = 0.5f, AGAIN = 0.22f, WOUND = 0.06f, CRUSHES = 0.15f;
    static final double GUARDS = 5;
    private static final Heft[] ALL = values();

    public final float damage;
    /** Added to 1.6 swings a second, and to how far a hand reaches. */
    public final double speed, reach;
    public final Swing swing;
    public final Edge edge;

    Heft(float damage, double speed, double reach, Swing swing, Edge edge) {
        this.damage = damage;
        this.speed = speed;
        this.reach = reach;
        this.swing = swing;
        this.edge = edge;
    }

    /** A sleeping blade is a sword, whoever's it is. @return null for anything that isn't somebody's blade */
    public static Heft of(ItemStack s) {
        Zanpakuto z = ZanpakutoItem.of(s);
        if (z == null) {
            return null;
        }
        return ZanpakutoItem.form(s) == ZanpakutoItem.BLADE_FORM && ZanpakutoItem.released(s) == 0 ? KATANA : awake(s);
    }

    /** Two swords, and not one. */
    public boolean pair() {
        return swing == Swing.PAIR;
    }

    /** What it is once it's released, whether or not it is now. Only for somebody's blade. */
    static Heft awake(ItemStack s) {
        Zanpakuto z = ZanpakutoItem.of(s);
        int form = ZanpakutoItem.form(s);
        return form == ZanpakutoItem.BOW_FORM ? BOW : form == ZanpakutoItem.CLAW_FORM ? CLAW : ALL[1 + z.style().ordinal() * 2 + Design.of(z).arm()];
    }

    String title() {
        return "heft.ssbleach.name." + name().toLowerCase(Locale.ROOT);
    }

    // ---- a full swing

    private record Blow(LivingEntity who, int at) {
    }

    private record Later(ServerPlayer by, LivingEntity who, float damage, int at, boolean wound) {
    }

    private static final Map<UUID, Blow> SWUNG = new HashMap<>();
    private static final List<Later> LATER = new ArrayList<>();

    @SubscribeEvent
    public static void onSwing(AttackEntityEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp && e.getTarget() instanceof LivingEntity who && sp.getAttackStrengthScale(0.5f) > 0.9f && ZanpakutoItem.ownedBy(sp.getMainHandItem(), sp)) {
            SWUNG.put(sp.getUUID(), new Blow(who, sp.tickCount));
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDamage(LivingDamageEvent e) {
        if (e.isCanceled() || !(e.getSource().getEntity() instanceof ServerPlayer sp) || e.getSource().getDirectEntity() != sp) {
            return;
        }
        Blow b = SWUNG.remove(sp.getUUID()); // only the swing itself, and only once
        Heft h = b == null || b.who != e.getEntity() || b.at != sp.tickCount ? null : of(sp.getMainHandItem());
        if (h != null) {
            h.lands(sp, b.who, e);
        }
    }

    private void lands(ServerPlayer sp, LivingEntity who, LivingDamageEvent e) {
        float d = e.getAmount();
        Vec3 way = Arts.flat(who.position().subtract(sp.position()));
        switch (edge) {
            case SWEEP -> { // whoever's beside them
                int n = 0;
                for (LivingEntity o : Foes.around(sp, sp.position(), 3.4 + reach)) {
                    if (o != who && n < 4 && Arts.flat(o.position().subtract(sp.position())).dot(Arts.flat(sp.getLookAngle())) > 0.2) {
                        LATER.add(new Later(sp, o, d * SWEEPS, sp.server.getTickCount(), false));
                        n++;
                    }
                }
            }
            case CRUSH -> {
                e.setAmount(d * (1 + CRUSHES * Mth.clamp(who.getArmorValue() / 10f, 0, 2))); // the more they have on, the worse it is for them
                who.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 1), sp);
                Arts.shove(who, way.scale(0.7).add(0, 0.18, 0));
                sp.serverLevel().playSound(null, who.blockPosition(), Sounds.STONE.get(), SoundSource.PLAYERS, 0.7f, Sounds.near(0.8f));
            }
            case TWICE -> LATER.add(new Later(sp, who, d * AGAIN, sp.server.getTickCount() + 4, false));
            case QUICK -> sp.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 40, 0, false, false, false));
            case PULL -> {
                if (who.distanceTo(sp) > 2.6) {
                    Arts.shove(who, way.scale(-0.55).add(0, 0.1, 0));
                }
            }
            case BLEED -> {
                for (int i = 1; i <= 3; i++) {
                    LATER.add(new Later(sp, who, d * WOUND, sp.server.getTickCount() + 14 * i, true));
                }
            }
            default -> { }
        }
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || LATER.isEmpty()) {
            return;
        }
        int now = e.getServer().getTickCount();
        List<Later> due = LATER.stream().filter(l -> l.at <= now).toList();
        LATER.removeAll(due);
        for (Later l : due) {
            if (l.who.isAlive() && !l.who.isRemoved() && !l.by.isRemoved() && l.by.isAlive() && l.by.level() == l.who.level()) {
                int rest = l.who.invulnerableTime;
                l.who.invulnerableTime = 0;
                l.who.hurt(l.by.damageSources().playerAttack(l.by), l.damage);
                l.who.invulnerableTime = Math.max(rest, l.wound ? 0 : 4);
                Vec3 at = l.who.getBoundingBox().getCenter();
                Zanpakuto z = ZanpakutoItem.of(l.by.getMainHandItem());
                l.by.serverLevel().sendParticles(Spark.glow(l.wound ? 0xD02030 : z == null ? 0xFFFFFF : z.color(), 1.1f), at.x, at.y, at.z, 5, 0.25, 0.3, 0.25, 0.05);
            }
        }
    }

    @SubscribeEvent
    public static void onStopped(net.minecraftforge.event.server.ServerStoppedEvent e) {
        SWUNG.clear();
        LATER.clear();
    }
}
