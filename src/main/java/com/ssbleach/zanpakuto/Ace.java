package com.ssbleach.zanpakuto;

import com.ssbleach.fx.Sounds;
import com.shadowslavemod.api.soul.PlayerSoulApi;
import com.shadowslavemod.soul.Rank;
import com.ssbleach.SsBleach;
import com.ssbleach.combat.Foes;
import com.ssbleach.combat.Ongoing;
import com.ssbleach.combat.Power;
import com.ssbleach.combat.SlashWave;
import com.ssbleach.combat.SlashWaves;
import com.ssbleach.fx.Conjured;
import com.ssbleach.fx.Spark;
import com.ssbleach.kin.Kin;
import com.ssbleach.kin.Kindred;
import com.ssbleach.realm.Ladder;
import com.ssbleach.realm.Realms;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.IntPredicate;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The card nobody shows until they have to. A Reaper's is their blade's true Bankai; every other race has one of its own. It's rarely ready, it's worth more
 * the closer they are to losing, asking for it again ends it in one last blow, and either way they pay for it afterwards.
 */
@Mod.EventBusSubscriber(modid = SsBleach.ID)
public final class Ace {
    public static final ResourceLocation ACE = SsBleach.id("own_ace");
    public static final int TICKS = 500, REST = 14400, COST = 80;
    /** How long before it can be ended by a last blow, and how long they're worn out afterwards. */
    static final int LEAST = 50, TIRED = 300;
    /** Under this much of their health they're cornered: it costs nothing, brings them back to half, and hits harder. */
    static final float LOW = 0.35f, CORNERED = 1.2f, LOOSE = 1.5f, TAKES = 0.4f;
    /** What a last blow does, before power: a true Bankai's, and everybody else's (theirs is multiplied by LOOSE on its way). */
    static final float BLOW = 45, OTHER = 62;
    /** For a Hollow: how much longer each meal makes it, and the most that can add up to. */
    static final int MEAL = 40, MEALS = 400;
    private static final String UNTIL = "ace_until", FROM = "ace_from", WHO = "ace_kin", WAS_LOW = "ace_low", MORE = "ace_more", FLIES = "ace_flies", TOLD = "ace_told", RESTING = "ace_resting", FINAL = "ace final";
    static final String WORK = "ace";
    /** What a Keepsaker has been keeping. */
    private static final Map<UUID, Float> KEPT = new HashMap<>();

    private Ace() {
    }

    // ---- what's going on

    private static CompoundTag tag(ServerPlayer sp) {
        return PlayerSoulApi.addonData(sp, SsBleach.ID);
    }

    private static long now(ServerPlayer sp) {
        return sp.server.overworld().getGameTime();
    }

    public static boolean on(ServerPlayer sp) {
        return tag(sp).getLong(UNTIL) > now(sp);
    }

    private static Kin who(ServerPlayer sp) {
        return Kin.at(tag(sp).getInt(WHO));
    }

    private static boolean reaper(Kin k) {
        return k == Kin.REAPER || k == Kin.BEARER;
    }

    /** In their blade's true Bankai. */
    public static boolean real(ServerPlayer sp) {
        return on(sp) && reaper(who(sp));
    }

    private static boolean low(ServerPlayer sp) {
        return sp.getHealth() < sp.getMaxHealth() * LOW;
    }

    /** Thirty-two of these too. */
    public static String trueKey(Zanpakuto z) {
        return "true.ssbleach." + Manifest.of(z).name().toLowerCase(Locale.ROOT) + "_" + z.element().name().toLowerCase(Locale.ROOT);
    }

    /** What theirs is called. */
    public static Component title(ServerPlayer sp) {
        Kin k = Kindred.of(sp);
        Zanpakuto z = ZanpakutoStore.get(sp.server).of(sp.getUUID()).orElse(null);
        return reaper(k) ? z == null ? Component.translatable("ace.ssbleach.true") : Component.translatable("ace.ssbleach.true.named", Component.translatable(trueKey(z))) : Component.translatable("ace.ssbleach." + k.id());
    }

    // ---- the key

    /** @return whether anything came of it */
    public static boolean use(ServerPlayer sp) {
        Kin k = Kindred.of(sp);
        if (sp.isSpectator() || !sp.isAlive()) {
            return false;
        }
        if (on(sp)) {
            return finish(sp);
        }
        if (Forms.on(sp) != null) {
            Arts.say(sp, "form.ssbleach.one");
            return false;
        }
        if (k == Kin.NONE) {
            Arts.say(sp, "ace.ssbleach.none");
            return false;
        }
        Zanpakuto held = ZanpakutoItem.ownedBy(sp.getMainHandItem(), sp) ? ZanpakutoItem.of(sp.getMainHandItem()) : null;
        if (reaper(k) && held == null) {
            Arts.say(sp, "art.ssbleach.hold");
            return false;
        }
        boolean low = low(sp);
        float cost = low ? 0 : COST;
        if (Scenes.in(sp) || !Release.ready(sp, ACE, Rank.SUPREME, cost)) {
            return false;
        }
        if (cost > 0) {
            PlayerSoulApi.spend(sp, cost, ACE);
        }
        PlayerSoulApi.setCooldown(sp, ACE, Math.round(REST * (Kindred.master(sp) ? Kindred.MASTERY : 1)));
        tag(sp).putBoolean(RESTING, true);
        Zanpakuto z = held != null ? held : ZanpakutoStore.get(sp.server).of(sp.getUUID()).orElse(null);
        Ongoing.stop(sp, "last");
        int film = Math.round(Rarity.AGELESS.scene * (1 - Scenes.PEAK));
        String own = "ace.ssbleach." + k.id();
        boolean shown = reaper(k)
                ? Scenes.ace(sp, z.element(), z.color(), z.name(), trueKey(z), "true.ssbleach.says." + z.element().name().toLowerCase(Locale.ROOT), k == Kin.BEARER ? "ace.ssbleach.true.both" : "ace.ssbleach.true", () -> begin(sp, k, z, low, film))
                : Scenes.ace(sp, z == null ? null : z.element(), k.color, own, own + ".short", own + ".says", "ace.ssbleach.tag", () -> begin(sp, k, z, low, film));
        if (!shown) {
            begin(sp, k, z, low, 0);
        }
        return true;
    }

    private static void begin(ServerPlayer sp, Kin k, Zanpakuto z, boolean low, int more) {
        CompoundTag t = tag(sp);
        ServerLevel w = sp.serverLevel();
        int ticks = TICKS + more;
        t.putLong(UNTIL, now(sp) + ticks);
        t.putLong(FROM, now(sp) + more);
        t.putInt(WHO, k.ordinal());
        t.putBoolean(WAS_LOW, low);
        t.putInt(MORE, 0);
        KEPT.remove(sp.getUUID());
        if (low) {
            sp.setHealth(Math.max(sp.getHealth(), sp.getMaxHealth() * 0.5f));
            sp.sendSystemMessage(Component.translatable("ace.ssbleach.cornered").withStyle(ChatFormatting.GOLD));
        }
        for (var bad : List.of(MobEffects.WEAKNESS, MobEffects.MOVEMENT_SLOWDOWN, MobEffects.BLINDNESS, MobEffects.WITHER, MobEffects.POISON, MobEffects.DARKNESS)) {
            sp.removeEffect(bad);
        }
        int color = reaper(k) ? z.color() : k.color;
        if (reaper(k)) {
            Kindred.lend(sp, ticks);
            Release.unbind(sp, z, ticks);
        }
        if (k == Kin.WAKEFUL && !sp.getAbilities().mayfly) {
            t.putBoolean(FLIES, true);
            sp.getAbilities().mayfly = true;
            sp.onUpdateAbilities();
        }
        Conjured aura = Conjured.make(w, Conjured.Kind.AURA, sp.position(), 0, sp, ticks + MEALS, 1, null).painted(color, 0xFFFFFF, k.ordinal());
        Conjured.seal(w, sp.position(), 9, z == null ? 8 : z.element().ordinal(), color, 0xFFFFFF, 9, 60);
        w.sendParticles(Spark.glow(color, 3), sp.getX(), sp.getY() + 1, sp.getZ(), 140, 1.2, 1.6, 1.2, 0.2);
        sound(sp, sp.position(), Sounds.ULTIMATE.get(), 1.3f, 1);
        Kindred.changed(sp);
        IntPredicate each = form(sp, k, color);
        Ongoing.stop(sp, WORK);
        Ongoing.start(sp, WORK, n -> {
            if (n % 4 == 0) {
                w.sendParticles(Spark.glow(n % 12 == 0 ? 0xFFFFFF : color, 1.8f), sp.getX(), sp.getY() + 0.9, sp.getZ(), 3, 0.7, 0.9, 0.7, 0.04);
            }
            return (n < 3 || on(sp)) && each.test(n);
        }, () -> {
            aura.finish();
            over(sp);
        });
        sp.displayClientMessage(title(sp).copy().withStyle(s -> s.withColor(color).withBold(true)), true);
        sp.sendSystemMessage(Component.translatable("ace.ssbleach.again", Component.keybind("key.ssbleach.ace")).withStyle(ChatFormatting.GRAY));
    }

    /** It always costs something. */
    private static void over(ServerPlayer sp) {
        CompoundTag t = tag(sp);
        boolean blade = reaper(who(sp));
        t.putLong(UNTIL, 0);
        KEPT.remove(sp.getUUID());
        if (blade) {
            Release.bind(sp, 1200);
        }
        ground(sp);
        if (sp.isAlive() && !sp.isRemoved()) {
            if (!sp.isCreative()) {
                sp.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, TIRED, 1, false, false, true));
                sp.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, TIRED, 1, false, false, true));
            }
            Arts.say(sp, "ace.ssbleach.over");
            sound(sp, sp.position(), SoundEvents.BEACON_DEACTIVATE, 1.4f, 0.6f);
            Kindred.changed(sp);
        }
    }

    /** Whoever was lent wings gives them back, and comes down gently. */
    private static void ground(ServerPlayer sp) {
        if (tag(sp).getBoolean(FLIES)) {
            tag(sp).remove(FLIES);
            if (!sp.isCreative() && !sp.isSpectator()) {
                sp.getAbilities().mayfly = false;
                sp.getAbilities().flying = false;
                sp.onUpdateAbilities();
                sp.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 200, 0, false, false, true));
            }
        }
    }

    // ---- while it lasts

    private static float power(ServerPlayer sp) {
        return Power.scale(sp);
    }

    private static IntPredicate form(ServerPlayer sp, Kin k, int color) {
        ServerLevel w = sp.serverLevel();
        return switch (k) {
            case HOLLOW -> { // every swing is a mouthful, and whoever is near is drawn in
                boolean[] was = {false};
                int[] cut = {-20};
                yield t -> {
                    boolean now = sp.swinging && !busy(sp);
                    if (now && (!was[0] || sp.swingTime <= 0) && t - cut[0] >= 6) {
                        cut[0] = t;
                        for (int m = -1; m <= 1; m += 2) {
                            SlashWaves.launch(new SlashWave(sp, sp.getLookAngle().yRot((float) Math.toRadians(8 * m)), new SlashWave.Shape(1.6, 12, 1.8, 0.9), 4.5f * power(sp), color, 0xFFFFFF, e -> { }));
                        }
                    }
                    was[0] = now;
                    if (t % 60 == 30 && !busy(sp)) {
                        List<LivingEntity> near = Foes.around(sp, sp.position(), 11);
                        near.forEach(e -> Arts.shove(e, sp.position().subtract(e.position()).scale(0.16).add(0, 0.2, 0)));
                        hit(sp, near, 4 * power(sp));
                        ripple(w, sp.position(), 11, color);
                        sound(sp, sp.position(), Sounds.HOLLOW_ROAR.get(), 1.2f, Sounds.near(0.6f));
                    }
                    return true;
                };
            }
            case UNMASKED -> t -> { // lances come down on whoever is nearest
                if (t % 10 == 0) {
                    sp.heal(1);
                }
                if (t % 22 == 11 && !busy(sp)) {
                    Arts.nearest(sp, 18, 3).forEach(e -> {
                        Vec3 p = Arts.floor(w, e.position(), 8);
                        beam(w, p.add(0, 16, 0), p, 8, 0.24f, color);
                        ripple(w, p, 2.4, color);
                        hit(sp, List.of(e), 6 * power(sp));
                        sound(sp, p, SoundEvents.TRIDENT_HIT_GROUND, 0.9f, 0.8f);
                    });
                }
                return true;
            };
            case WAKEFUL -> t -> { // they can't look away, and they don't have to aim
                float most = PlayerSoulApi.maxEssence(sp);
                if (t % 10 == 0 && PlayerSoulApi.essence(sp) < most) {
                    PlayerSoulApi.setEssence(sp, Math.min(most, PlayerSoulApi.essence(sp) + most * 0.1f));
                }
                if (t % 9 == 4 && !busy(sp)) {
                    double a = Math.toRadians(sp.getYRot());
                    int[] i = {0};
                    Arts.nearest(sp, 28, 4).forEach(e -> {
                        int side = i[0]++ % 2 == 0 ? 1 : -1;
                        Vec3 from = sp.position().add(Math.cos(a) * 1.1 * side, 0.9, Math.sin(a) * 1.1 * side);
                        Conjured.streak(w, from, e.getBoundingBox().getCenter().add(0, -1, 0), color, 0xFFFFFF);
                        hit(sp, List.of(e), 2.1f * power(sp));
                    });
                    if (i[0] > 0) {
                        sound(sp, sp.position(), Sounds.MOONLIGHT.get(), 1, Sounds.near(1.8f));
                    }
                }
                return true;
            };
            case KEEPSAKER -> t -> { // it all slows down, and nothing that's thrown at them is lost
                if (t % 5 == 0 && !busy(sp)) {
                    Foes.around(sp, sp.position(), 14).forEach(e -> {
                        e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 15, 3, false, false), sp);
                        e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 15, 0, false, false), sp);
                    });
                    for (Projectile p : w.getEntitiesOfClass(Projectile.class, sp.getBoundingBox().inflate(9), p -> p.getOwner() != sp)) {
                        p.setDeltaMovement(p.getDeltaMovement().scale(0.25));
                        p.hurtMarked = true;
                    }
                }
                if (t % 40 == 0) {
                    ripple(w, sp.position(), 14, color);
                    sound(sp, sp.position(), Sounds.CLOCK.get(), 1.4f, Sounds.near(t % 80 == 0 ? 0.8f : 1));
                }
                return true;
            };
            default -> t -> true; // the blade does it all: see Manifest
        };
    }

    private static boolean busy(ServerPlayer sp) {
        return Scenes.in(sp);
    }

    // ---- the last blow

    static boolean ending(ServerPlayer sp) {
        return Ongoing.running(sp, FINAL);
    }

    static boolean finish(ServerPlayer sp) {
        if (Scenes.in(sp) || Ongoing.running(sp, FINAL) || now(sp) - tag(sp).getLong(FROM) < LEAST) {
            return false;
        }
        Kin k = who(sp);
        Zanpakuto z = ZanpakutoItem.ownedBy(sp.getMainHandItem(), sp) ? ZanpakutoItem.of(sp.getMainHandItem()) : null;
        if (reaper(k) && z == null) {
            Arts.say(sp, "art.ssbleach.hold");
            return false;
        }
        CompoundTag t = tag(sp);
        long end = now(sp) + 100; // it holds until that's done
        t.putLong(UNTIL, end);
        if (reaper(k)) {
            t.putLong(Release.BANKAI_UNTIL, end);
        }
        int color = reaper(k) ? z.color() : k.color;
        String key = reaper(k) ? "true.ssbleach.blow." + z.element().name().toLowerCase(Locale.ROOT) : "ace.ssbleach." + k.id() + ".blow";
        sp.displayClientMessage(Component.translatable(key).withStyle(s -> s.withColor(color).withBold(true)), true);
        sp.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 90, 3, false, false));
        sound(sp, sp.position(), Sounds.GONG.get(), 2, Sounds.near(0.5f));
        Scenes.finish(sp, color, key, reaper(k) ? z.name() : "");
        IntPredicate act = reaper(k) ? blow(sp, z, Release.power(sp)) : other(sp, k, color, power(sp));
        Ongoing.start(sp, FINAL, act, () -> Ongoing.stop(sp, WORK));
        return true;
    }

    /** Where it should come down: on whoever they look at, or on the ground there. */
    private static Vec3 goal(ServerPlayer sp) {
        LivingEntity e = Arts.target(sp, 26);
        if (e == null) {
            e = Arts.nearest(sp, 12, 1).stream().findFirst().orElse(null);
        }
        if (e == null) {
            return Arts.aim(sp, 18);
        }
        Vec3 sum = Vec3.ZERO; // the middle of whoever stands together with them
        List<LivingEntity> with = Foes.around(sp, e.position(), 9);
        for (LivingEntity o : with) {
            sum = sum.add(o.position());
        }
        return Arts.floor(sp.serverLevel(), with.isEmpty() ? e.position() : e.position().lerp(sum.scale(1.0 / with.size()), 0.6), 10);
    }

    /** Which way a mouth goes: to whoever is in front of them, or else where they look, but never into the ground at their feet. */
    private static Vec3 mouthward(ServerPlayer sp) {
        LivingEntity e = Arts.target(sp, 40);
        if (e == null) {
            e = Arts.front(sp, 20, 30).stream().filter(sp::hasLineOfSight).min(Comparator.comparingDouble(x -> x.distanceToSqr(sp))).orElse(null);
        }
        Vec3 look = sp.getLookAngle();
        return e != null ? e.getBoundingBox().getCenter().subtract(sp.getEyePosition()).normalize() : sp.onGround() && look.y < -0.05 && look.y > -0.6 ? new Vec3(look.x, -0.05, look.z).normalize() : look;
    }

    private static IntPredicate blow(ServerPlayer sp, Zanpakuto z, float power) {
        ServerLevel w = sp.serverLevel();
        RandomSource rnd = sp.getRandom();
        Vec3 at = goal(sp), mid = sp.position();
        return switch (z.element()) {
            case FLAME -> { // a small sun, and then it isn't up there any more
                Conjured sun = Conjured.make(w, Conjured.Kind.ORB, at.add(0, 13, 0), 0, null, 56, 0.4f, null).painted(z.color(), 0xFFF3C8, 1);
                Arts.mark(sp, z, at, 50, 11);
                yield t -> {
                    if (t <= 36) {
                        sun.setSize(0.4f + t * 0.085f);
                        if (t % 6 == 0) {
                            sound(sp, at, Sounds.FIRE.get(), 2, Sounds.near(0.4f + t * 0.012f));
                            List<LivingEntity> near = Foes.around(sp, at, 14);
                            hit(sp, z, near, 1.5f * power);
                            near.forEach(e -> Arts.shove(e, at.subtract(e.position()).multiply(0.12, 0, 0.12).add(0, 0.1, 0))); // it has a pull of its own
                        }
                    } else if (t <= 50) {
                        double k = (t - 36) / 14.0;
                        sun.setPos(at.x, at.y + 13 * (1 - k * k), at.z);
                    }
                    if (t == 50) {
                        sun.discard();
                        List<LivingEntity> who = Foes.around(sp, at, 12);
                        hit(sp, z, who, BLOW * power);
                        who.forEach(e -> e.setSecondsOnFire(10));
                        for (int i = 0; i < 13; i++) {
                            double a = i * Math.PI * 2 / 12, r = i == 12 ? 0 : 7.5;
                            Vec3 p = Arts.floor(w, at.add(Math.cos(a) * r, 0, Math.sin(a) * r), 6);
                            Arts.show(sp, z, p, 44, i == 12 ? 3.2 : 1.5);
                            Conjured.make(w, Conjured.Kind.FLAMES, p, (float) Math.toDegrees(a) + 90, null, 44, 2.4f, null).painted(z.color(), 0xFFFFFF, 3);
                        }
                        Conjured.make(w, Conjured.Kind.TREMOR, at.add(0, 0.05, 0), 0, null, 22, 16, null).painted(z.color(), 0xFFFFFF, 14);
                        boom(sp, at);
                    }
                    if (t > 50 && t % 8 == 0) {
                        hit(sp, z, Foes.around(sp, at, 10), 1.5f * power);
                    }
                    return t < 88;
                };
            }
            case ICE -> { // nothing moves; and then it breaks
                List<LivingEntity> held = new ArrayList<>();
                yield t -> {
                    if (t == 4) {
                        Conjured.make(w, Conjured.Kind.FROST, mid, 0, null, 82, 20, null);
                        held.addAll(Foes.around(sp, mid, 22));
                        sound(sp, mid, Sounds.ICE.get(), 2, Sounds.near(0.4f));
                    }
                    if (t >= 4 && t < 60 && t % 6 == 4) {
                        held.forEach(e -> {
                            com.ssbleach.captain.Captains.freeze(sp, e, 16, false);
                            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20, 9, false, false), sp);
                            e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 20, 4, false, false), sp);
                        });
                        double r = 4 + t * 0.26;
                        for (int i = 0; i < 9; i++) {
                            double a = i * Math.PI * 2 / 9 + t;
                            Arts.show(sp, z, Arts.floor(w, mid.add(Math.cos(a) * r, 0, Math.sin(a) * r), 6), 78 - t, 1 + t * 0.022);
                        }
                        sound(sp, mid, Sounds.ICE.get(), 1.2f, Sounds.near(0.4f + t * 0.01f));
                    }
                    if (t == 66) {
                        held.removeIf(e -> !e.isAlive() || e.level() != w);
                        held.forEach(e -> w.sendParticles(Spark.flake(0xEAF8FF, 2.4f), e.getX(), e.getY(0.5), e.getZ(), 50, 0.8, 1.1, 0.8, 0.2));
                        hit(sp, z, held, BLOW * 1.1f * power);
                        ripple(w, mid, 22, z.color());
                        sound(sp, mid, Sounds.ICE.get(), 2, Sounds.near(0.3f));
                        boom(sp, mid);
                    }
                    return t < 72;
                };
            }
            case STORM -> { // all of it, at once
                Map<UUID, Integer> had = new HashMap<>();
                yield t -> {
                    if (t % 12 == 0) {
                        sound(sp, mid, Sounds.STORM.get(), 2, Sounds.near(0.8f + 0.01f * t));
                    }
                    if (t >= 6 && t < 70) {
                        List<LivingEntity> who = Foes.around(sp, mid, 22).stream().filter(e -> had.getOrDefault(e.getUUID(), 0) < 9).toList();
                        LivingEntity e = who.isEmpty() ? null : who.get(rnd.nextInt(who.size()));
                        if (e != null) {
                            had.merge(e.getUUID(), 1, Integer::sum);
                            Arts.bolt(sp, z, e, BLOW * 1.05f / 9 * power, 1.3);
                        }
                        if (t % 3 == 0) {
                            double a = rnd.nextDouble() * Math.PI * 2, r = 4 + rnd.nextDouble() * 15;
                            Arts.show(sp, z, Element.STORM.ordinal(), Conjured.STRIKE, Arts.floor(w, mid.add(Math.cos(a) * r, 0, Math.sin(a) * r), 8), 11, 1.8);
                        }
                    }
                    if (t == 70) {
                        boom(sp, mid);
                    }
                    return t < 74;
                };
            }
            case WIND -> { // everybody goes up, and nobody is holding them
                List<LivingEntity> up = new ArrayList<>();
                yield t -> {
                    if (t == 2) {
                        up.addAll(Foes.around(sp, mid, 18));
                        for (int i = 0; i < 6; i++) {
                            double a = i * Math.PI / 3;
                            Arts.show(sp, z, Element.WIND.ordinal(), Conjured.SPIN, Arts.floor(w, mid.add(Math.cos(a) * 9, 0, Math.sin(a) * 9), 6), 56, 1.9);
                        }
                        Arts.show(sp, z, Element.WIND.ordinal(), Conjured.SPIN, mid, 60, 3.4);
                        sound(sp, mid, Sounds.WAVE.get(), 2, Sounds.near(0.5f));
                    }
                    if (t > 2 && t < 42) {
                        for (LivingEntity e : up) {
                            double k = Arts.give(e);
                            if (k > 0 && e.isAlive()) {
                                Vec3 v = e.getDeltaMovement();
                                e.setDeltaMovement(v.x * 0.8, e.getY() < mid.y + 11 ? 0.42 * k : 0.04, v.z * 0.8);
                                e.hurtMarked = true;
                                e.resetFallDistance();
                            }
                        }
                        if (t % 10 == 0) {
                            hit(sp, z, up.stream().filter(LivingEntity::isAlive).toList(), 1.5f * power);
                        }
                    }
                    if (t == 44) {
                        up.forEach(e -> {
                            e.setDeltaMovement(0, -2.6 * Arts.give(e), 0);
                            e.hurtMarked = true;
                        });
                        sound(sp, mid, Sounds.GALE.get(), 2, Sounds.near(0.4f));
                    }
                    if (t == 52) {
                        List<LivingEntity> left = up.stream().filter(e -> e.isAlive() && e.level() == w).toList();
                        left.forEach(e -> ripple(w, Arts.floor(w, e.position(), 12), 3, z.color()));
                        hit(sp, z, left, BLOW * power);
                        boom(sp, mid);
                    }
                    return t < 62;
                };
            }
            case SHADOW -> { // somebody has put the light out, and somebody is in here with them
                List<LivingEntity> in = new ArrayList<>();
                yield t -> {
                    if (t == 2) {
                        in.addAll(Foes.around(sp, mid, 20));
                        for (int i = 0; i < 12; i++) {
                            double a = i * Math.PI / 6;
                            Arts.show(sp, z, Arts.floor(w, mid.add(Math.cos(a) * 13, 0, Math.sin(a) * 13), 6), 70, 2);
                        }
                        in.forEach(e -> e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 80, 0), sp));
                        sp.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 60, 0, false, false));
                        sound(sp, mid, Sounds.HEARTBEAT.get(), 2, Sounds.near(0.6f));
                    }
                    if (t >= 12 && t <= 48 && t % 4 == 0) {
                        in.removeIf(e -> !e.isAlive() || e.level() != w);
                        for (LivingEntity e : in) {
                            double a = rnd.nextDouble() * Math.PI * 2;
                            Vec3 d = new Vec3(Math.cos(a), 0, Math.sin(a)).scale(e.getBbWidth() + 2.4), c = e.position().add(0, e.getBbHeight() * 0.5 - 1, 0);
                            Conjured.streak(w, c.add(d), c.subtract(d), z.color(), 0xFFFFFF);
                        }
                        hit(sp, z, in, BLOW * 0.078f * power);
                        sound(sp, mid, Sounds.SLASH.get(), 1.5f, Sounds.near(0.5f + 0.02f * t));
                    }
                    if (t == 60) { // whoever is nearly gone, is gone
                        in.removeIf(e -> !e.isAlive() || e.level() != w);
                        for (LivingEntity e : in) {
                            boolean done = e.getHealth() < e.getMaxHealth() * 0.25f && e.getMaxHealth() < 300 && !(e instanceof Player);
                            hit(sp, z, List.of(e), done ? e.getHealth() * 4 + 40 : BLOW * 0.3f * power);
                        }
                        boom(sp, mid);
                    }
                    return t < 66;
                };
            }
            case MOON -> { // it's been there the whole time
                Arts.mark(sp, z, at, 46, 13);
                Arts.show(sp, z, Element.MOON.ordinal(), Conjured.FALL, at, 56, 4.4);
                yield t -> {
                    if (t % 10 == 0 && t < 46) {
                        sound(sp, at, Sounds.MOONLIGHT.get(), 2, Sounds.near(0.4f + t * 0.01f));
                    }
                    if (t == 46) {
                        hit(sp, z, Foes.around(sp, at, 13.5), BLOW * power);
                        ripple(w, at, 14, z.color());
                        for (Player p : w.getEntitiesOfClass(Player.class, sp.getBoundingBox().inflate(26), p -> p == sp || !Foes.is(sp, p))) {
                            p.heal(p.getMaxHealth());
                            w.sendParticles(Spark.glow(z.color(), 2.2f), p.getX(), p.getY() + 1, p.getZ(), 30, 0.5, 0.9, 0.5, 0.05);
                        }
                        boom(sp, at);
                    }
                    return t < 62;
                };
            }
            case BLOOD -> { // everybody they've been fighting owes them
                List<LivingEntity> owe = new ArrayList<>(Foes.around(sp, mid, 21));
                yield t -> {
                    if (t == 6 || t == 20 || t == 34) {
                        owe.removeIf(e -> !e.isAlive() || e.level() != w);
                        owe.forEach(e -> Conjured.streak(w, e.position().add(0, e.getBbHeight() * 0.5 - 1, 0), sp.position(), z.color(), 0xFFFFFF));
                        sp.heal(Math.min(sp.getMaxHealth() * 0.3f, Arts.strike(sp, z, owe, BLOW * 0.24f * power) * 0.3f));
                        sound(sp, mid, Sounds.HEARTBEAT.get(), 2, Sounds.near(0.8f));
                    }
                    if (t == 50) {
                        owe.removeIf(e -> !e.isAlive() || e.level() != w);
                        owe.stream().limit(14).forEach(e -> Arts.show(sp, z, Arts.floor(w, e.position(), 8), 38, Mth.clamp(e.getBbHeight() * 0.9, 1.4, 3.6)));
                        for (int i = 0; i < 12; i++) {
                            double a = i * Math.PI / 6;
                            Arts.show(sp, z, Arts.floor(w, mid.add(Math.cos(a) * 10, 0, Math.sin(a) * 10), 6), 36, 1.6);
                        }
                        hit(sp, z, owe, BLOW * 0.34f * power);
                        boom(sp, mid);
                    }
                    return t < 66;
                };
            }
            case STONE -> { // a fence first, so that nobody misses it
                yield t -> {
                    if (t == 2) {
                        for (int i = 0; i < 12; i++) {
                            double a = i * Math.PI / 6;
                            Arts.show(sp, z, Arts.floor(w, at.add(Math.cos(a) * 10, 0, Math.sin(a) * 10), 6), 76, 1.5);
                        }
                        Arts.mark(sp, z, at, 46, 10);
                        sound(sp, at, Sounds.STONE.get(), 2, Sounds.near(0.4f));
                        sp.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 400, 4, false, false, true));
                    }
                    if (t < 46 && t % 5 == 0) {
                        Foes.around(sp, at, 12).forEach(e -> Arts.shove(e, Arts.flat(at.subtract(e.position())).scale(Math.min(0.5, e.position().distanceTo(at) * 0.07))));
                    }
                    if (t == 8) {
                        Arts.show(sp, z, Element.STONE.ordinal(), Conjured.FALL, at, 48, 4.6);
                    }
                    if (t == 46) {
                        List<LivingEntity> who = Foes.around(sp, at, 12);
                        hit(sp, z, who, BLOW * power);
                        who.forEach(e -> e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 5), sp));
                        ripple(w, at, 14, z.color());
                        ripple(w, at, 9, z.color());
                        boom(sp, at);
                    }
                    return t < 66;
                };
            }
        };
    }

    private static IntPredicate other(ServerPlayer sp, Kin k, int color, float power) {
        ServerLevel w = sp.serverLevel();
        return switch (k) {
            case HOLLOW -> { // they open their mouth, and all of it comes out again
                Conjured mouth = Conjured.make(w, Conjured.Kind.ORB, sp.getEyePosition(), 0, null, 24, 0.2f, null).painted(color, 0xFFFFFF, 1);
                Conjured[] ray = {null};
                yield t -> {
                    Vec3 look = mouthward(sp), from = sp.getEyePosition().add(look.scale(1.3)).add(0, -0.25, 0);
                    if (t <= 18) {
                        mouth.setPos(from);
                        mouth.setSize(0.2f + t * 0.05f);
                        if (t % 6 == 0) {
                            sound(sp, from, Sounds.CERO_CHARGE.get(), 1.4f, Sounds.near(0.8f));
                        }
                        return true;
                    }
                    Vec3 end = w.clip(new ClipContext(from, from.add(look.scale(44)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, sp)).getLocation();
                    float far = (float) from.distanceTo(end);
                    if (ray[0] == null) {
                        mouth.finish();
                        ray[0] = Conjured.make(w, Conjured.Kind.BEAM, from, 0, null, 48, 1.15f, null).painted(color, 0xFFFFFF, far);
                        sound(sp, from, Sounds.CERO.get(), 3, Sounds.near(0.6f));
                    }
                    ray[0].setPos(from);
                    ray[0].point(look, Math.max(1, far));
                    if (t % 4 == 0) {
                        hit(sp, Foes.around(sp, from.lerp(end, 0.5), far / 2 + 4).stream().filter(e -> e.getBoundingBox().inflate(1.6).clip(from, end).isPresent() || e.getBoundingBox().inflate(1.6).contains(from)).toList(), OTHER / 10 * power);
                        w.sendParticles(Spark.glow(color, 3), end.x, end.y, end.z, 16, 0.8, 0.8, 0.8, 0.2);
                        sound(sp, end, Sounds.BLAST.get(), 0.8f, Sounds.near(1.2f));
                    }
                    return t < 58;
                };
            }
            case UNMASKED -> { // one lance, as long as a street
                Vec3[] to = {null};
                Conjured held = Conjured.make(w, Conjured.Kind.BEAM, sp.position().add(0, 3.4, 0), 0, null, 24, 0.34f, null).painted(color, 0xFFFFFF, 7);
                yield t -> {
                    Vec3 hand = sp.position().add(0, 3.4, 0);
                    if (t < 20) {
                        Vec3 way = goal(sp).subtract(hand).normalize();
                        held.setPos(hand.subtract(way.scale(3.5)));
                        held.point(way, 7);
                        if (t % 5 == 0) {
                            sound(sp, hand, SoundEvents.BEACON_POWER_SELECT, 1.6f, 0.7f + t * 0.04f);
                        }
                    }
                    if (t == 20) {
                        held.discard();
                        to[0] = goal(sp);
                        beam(w, hand, to[0], 12, 0.5f, color);
                        Conjured.streak(w, hand.add(0, -1, 0), to[0], color, 0xFFFFFF);
                        sound(sp, hand, Sounds.WAVE.get(), 2, Sounds.near(0.4f));
                    }
                    if (t == 26) {
                        beam(w, to[0].add(0, 30, 0), to[0], 30, 2.6f, color);
                        for (int i = 1; i <= 3; i++) {
                            ripple(w, to[0], 4 * i, color);
                        }
                        List<LivingEntity> who = Foes.around(sp, to[0], 10);
                        hit(sp, who, OTHER * power);
                        who.forEach(e -> Arts.shove(e, Arts.flat(e.position().subtract(to[0])).scale(1.1).add(0, 0.7, 0)));
                        boom(sp, to[0]);
                    }
                    return t < 40;
                };
            }
            case WAKEFUL -> { // every one of them is looked at, and it's morning
                List<LivingEntity> seen = new ArrayList<>(Foes.around(sp, sp.position(), 30).stream().sorted(Comparator.comparingDouble(e -> e.distanceToSqr(sp))).limit(18).toList());
                yield t -> {
                    if (t == 2) {
                        seen.forEach(e -> Conjured.make(w, Conjured.Kind.MARK, Arts.floor(w, e.position(), 12).add(0, 0.05, 0), 0, null, 30, Math.max(1.4f, e.getBbWidth()), null).painted(color, 0xFFFFFF, 0));
                        sound(sp, sp.position(), Sounds.GONG.get(), 2, Sounds.near(0.6f));
                    }
                    if (t == 32) {
                        seen.removeIf(e -> !e.isAlive() || e.level() != w);
                        seen.forEach(e -> {
                            Vec3 p = Arts.floor(w, e.position(), 12);
                            beam(w, p.add(0, 28, 0), p, 26, Math.max(0.7f, e.getBbWidth() * 0.6f), color);
                            ripple(w, p, 4, color);
                        });
                        hit(sp, seen, OTHER * power);
                        boom(sp, sp.position());
                    }
                    return t < 50;
                };
            }
            default -> { // it was never lost: it was only put away
                yield t -> {
                    if (t < 30 && t % 6 == 0) {
                        ripple(w, sp.position(), 14 - t * 0.4, color); // it all comes back in first
                        sound(sp, sp.position(), Sounds.CLOCK.get(), 2, Sounds.near(0.6f + t * 0.03f));
                    }
                    if (t == 32) {
                        Vec3 mid = sp.position();
                        float back = OTHER * 0.62f * power + Math.min(OTHER * 0.6f * power, 2 * KEPT.getOrDefault(sp.getUUID(), 0f));
                        List<LivingEntity> who = Foes.around(sp, mid, 16);
                        hit(sp, who, back);
                        who.forEach(e -> Arts.shove(e, Arts.flat(e.position().subtract(mid)).scale(1.3).add(0, 0.6, 0)));
                        ripple(w, mid, 10, color);
                        for (int i = 0; i < 12; i++) {
                            double a = i * Math.PI / 6;
                            Vec3 p = mid.add(Math.cos(a) * 3, 0, Math.sin(a) * 3);
                            Conjured.streak(w, p, mid.add(Math.cos(a) * 15, 0, Math.sin(a) * 15), color, 0xFFFFFF);
                        }
                        ripple(w, mid, 16, color);
                        boom(sp, mid);
                    }
                    return t < 46;
                };
            }
        };
    }

    // ---- small things

    private static void hit(ServerPlayer sp, Zanpakuto z, List<LivingEntity> who, float damage) {
        Release.hit(sp, z, who, damage);
    }

    private static void hit(ServerPlayer sp, List<LivingEntity> who, float damage) {
        for (LivingEntity e : List.copyOf(who)) {
            e.invulnerableTime = 0;
            com.ssbleach.hollow.Study.as(com.ssbleach.hollow.Study.Way.MOVES, () -> e.hurt(sp.damageSources().playerAttack(sp), damage));
        }
    }

    private static void sound(ServerPlayer sp, Vec3 at, SoundEvent s, float loud, float pitch) {
        sp.serverLevel().playSound(null, at.x, at.y, at.z, s, SoundSource.PLAYERS, loud, pitch);
    }

    private static void boom(ServerPlayer sp, Vec3 at) {
        sound(sp, at, Sounds.LAST_BLOW.get(), 1.6f, 1);
    }

    private static void ripple(ServerLevel w, Vec3 at, double r, int color) {
        Conjured.make(w, Conjured.Kind.RIPPLE, at.add(0, 0.1, 0), 0, null, 16, (float) r, null).painted(color, 0xFFFFFF, 1);
    }

    static void beam(ServerLevel w, Vec3 from, Vec3 to, int life, float wide, int color) {
        Vec3 d = to.subtract(from);
        Conjured.make(w, Conjured.Kind.BEAM, from, 0, null, life, wide, null).painted(color, 0xFFFFFF, 1).point(d.normalize(), (float) d.length());
    }

    // ---- events

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent e) {
        if (e.getSource().getEntity() instanceof ServerPlayer sp && e.getEntity() != sp && on(sp)) {
            Kin k = who(sp);
            float by = (reaper(k) ? 1 : LOOSE) * (tag(sp).getBoolean(WAS_LOW) ? CORNERED : 1);
            e.setAmount(e.getAmount() * by);
            if (k == Kin.HOLLOW) {
                sp.heal(Math.min(4, e.getAmount() * 0.1f));
            }
        }
        if (e.getEntity() instanceof ServerPlayer sp && on(sp) && who(sp) == Kin.KEEPSAKER) {
            KEPT.merge(sp.getUUID(), e.getAmount(), Float::sum);
            e.setAmount(e.getAmount() * TAKES);
        }
    }

    @SubscribeEvent
    public static void onKill(LivingDeathEvent e) {
        if (e.getSource().getEntity() instanceof ServerPlayer sp && e.getEntity() instanceof Enemy && !e.isCanceled() && on(sp) && who(sp) == Kin.HOLLOW && !Ongoing.running(sp, FINAL)) {
            CompoundTag t = tag(sp);
            int more = Math.min(MEAL, MEALS - t.getInt(MORE));
            if (more > 0) {
                t.putInt(MORE, t.getInt(MORE) + more);
                t.putLong(UNTIL, t.getLong(UNTIL) + more);
            }
        }
    }

    /** Nothing of it is left over from the last time the world was open. */
    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp) {
            if (tag(sp).getLong(UNTIL) > 0) {
                tag(sp).putLong(UNTIL, 0);
                if (reaper(who(sp))) {
                    Release.bind(sp, 1200);
                }
            }
            ground(sp);
        }
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer sp) || sp.tickCount % 20 != 11 || !sp.isAlive()) {
            return;
        }
        if (!Realms.kept(sp).getBoolean(TOLD) && Kindred.of(sp) != Kin.NONE && Ladder.chapter(sp) >= Ladder.ACE && PlayerSoulApi.rank(sp).atLeast(Rank.SUPREME)) {
            Realms.kept(sp).putBoolean(TOLD, true);
            sp.sendSystemMessage(Component.translatable("ace.ssbleach.learned", title(sp), Component.keybind("key.ssbleach.ace")).withStyle(ChatFormatting.GOLD));
            sp.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1, 0.8f);
        }
        if (tag(sp).getBoolean(RESTING) && !on(sp) && PlayerSoulApi.cooldown(sp, ACE) <= 0) {
            tag(sp).remove(RESTING);
            sp.displayClientMessage(Component.translatable("ace.ssbleach.ready", Component.keybind("key.ssbleach.ace")).withStyle(ChatFormatting.GOLD), true);
            sp.playNotifySound(Sounds.MOONLIGHT.get(), SoundSource.PLAYERS, 1.5f, Sounds.near(0.7f));
        }
    }
}
