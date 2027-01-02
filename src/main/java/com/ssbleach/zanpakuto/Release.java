package com.ssbleach.zanpakuto;

import com.ssbleach.fx.Sounds;
import com.shadowslavemod.api.soul.PlayerSoulApi;
import com.shadowslavemod.soul.Rank;
import com.ssbleach.combat.Foes;
import com.ssbleach.SsBleach;
import com.ssbleach.combat.FlashStep;
import com.ssbleach.combat.Power;
import com.ssbleach.combat.SlashWave;
import com.ssbleach.combat.SlashWaves;
import com.ssbleach.item.Shihakusho;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import com.ssbleach.realm.Ladder;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Shikai and Bankai of the players' own blades. */
public final class Release {
    public static final int SHIKAI_COST = 20, SHIKAI_COOLDOWN = 100;
    public static final int BANKAI_COST = 60, BANKAI_TICKS = 600, BANKAI_COOLDOWN = 2400;
    static final double BANKAI_SIZE = 1.75;
    static final float BANKAI_DAMAGE = 1.5f, TRUE_DAMAGE = 2.25f;
    private static final ResourceLocation SHIKAI = SsBleach.id("own_shikai"), BANKAI = SsBleach.id("own_bankai");
    static final String BANKAI_UNTIL = "own_bankai_until", BANKAI_FROM = "own_bankai_from";
    private static final String SHIKAI_UNTIL = "own_shikai_until";
    /** Waking it. After that it's awake until it's told otherwise. */
    public static final int OPEN_COST = 10, OPEN_REST = 20;
    private static final long FOR_GOOD = Long.MAX_VALUE / 4;
    static final ResourceLocation OPEN = SsBleach.id("own_release");

    private Release() {
    }

    public static boolean inBankai(ServerPlayer sp) {
        return PlayerSoulApi.addonData(sp, SsBleach.ID).getLong(BANKAI_UNTIL) > sp.server.overworld().getGameTime();
    }

    /** Ticks of Bankai still to come. */
    static long left(ServerPlayer sp) {
        return Math.max(0, PlayerSoulApi.addonData(sp, SsBleach.ID).getLong(BANKAI_UNTIL) - sp.server.overworld().getGameTime());
    }

    public static boolean inShikai(ServerPlayer sp) {
        return PlayerSoulApi.addonData(sp, SsBleach.ID).getLong(SHIKAI_UNTIL) > sp.server.overworld().getGameTime();
    }

    /** Its shape changes at once, not with the next second. */
    private static void turn(ServerPlayer sp, Zanpakuto z) {
        net.minecraft.world.item.ItemStack s = sp.getMainHandItem();
        if (ZanpakutoItem.ownedBy(s, sp)) {
            int was = ZanpakutoItem.released(s);
            ZanpakutoItem.show(sp, s);
            if (was != ZanpakutoItem.released(s)) {
                Vec3 at = sp.getEyePosition().add(sp.getLookAngle().scale(0.8)).add(0, -0.4, 0);
                sp.serverLevel().sendParticles(com.ssbleach.fx.Spark.glow(z.color(), 2), at.x, at.y, at.z, 26, 0.35, 0.35, 0.35, 0.06);
                if (was == 0 && ZanpakutoItem.released(s) == 1) sp.serverLevel().playSound(null, sp.blockPosition(), Sounds.SHIKAI.get(), SoundSource.PLAYERS, 0.9f, 1);
            }
        }
    }

    public static float shikaiCost(Zanpakuto z) {
        return SHIKAI_COST * (z.trait() == Trait.CALM ? 0.75f : 1f);
    }

    /** How hard anything the blade does hits. */
    static float power(ServerPlayer sp) {
        return Power.scale(sp) * (inBankai(sp) ? Ace.real(sp) ? TRUE_DAMAGE : BANKAI_DAMAGE : 1f) * (ZanpakutoItem.finished(sp.getMainHandItem()) ? com.ssbleach.palace.Voice.FINISHED : 1f) * Bond.power(sp.getMainHandItem());
    }

    /** The key for it: awake if it was asleep, and asleep if it was awake. It stays that way until it's asked again. */
    static boolean toggle(ServerPlayer sp) {
        Zanpakuto z = Moves.held(sp);
        if (z == null || Scenes.in(sp)) {
            return false;
        }
        if (inBankai(sp)) {
            say(sp, "zanpakuto.ssbleach.in_bankai");
            return false;
        }
        if (inShikai(sp)) {
            sleep(sp);
            PlayerSoulApi.setCooldown(sp, OPEN, OPEN_REST);
            say(sp, "zanpakuto.ssbleach.asleep");
            sp.serverLevel().playSound(null, sp.blockPosition(), Sounds.DRAW_STEEL.get(), SoundSource.PLAYERS, 0.7f, 0.8f);
            return true;
        }
        if (!ready(sp, OPEN, Rank.SLEEPER, 0, OPEN_COST)) {
            return false;
        }
        // the first time a blade is ever released, everybody stops to look
        String met = "met_" + z.name();
        if (!com.ssbleach.realm.Realms.kept(sp).getBoolean(met) && Scenes.first(sp, z, () -> wake(sp, z))) {
            com.ssbleach.realm.Realms.kept(sp).putBoolean(met, true);
            return true;
        }
        return wake(sp, z);
    }

    private static boolean wake(ServerPlayer sp, Zanpakuto z) {
        PlayerSoulApi.spend(sp, OPEN_COST, OPEN);
        PlayerSoulApi.setCooldown(sp, OPEN, OPEN_REST);
        PlayerSoulApi.addonData(sp, SsBleach.ID).putLong(SHIKAI_UNTIL, FOR_GOOD);
        turn(sp, z);
        com.ssbleach.fx.Conjured.seal(sp.serverLevel(), sp.position(), 3, z.element().ordinal(), z.color(), 0xFFFFFF, 2, 26);
        sp.displayClientMessage(Component.literal(z.phrase() + "!").withStyle(s -> s.withColor(z.color())), true);
        return true;
    }

    /** Back to a plain sword, whatever it was. */
    static void sleep(ServerPlayer sp) {
        PlayerSoulApi.addonData(sp, SsBleach.ID).putLong(SHIKAI_UNTIL, 0);
        PlayerSoulApi.addonData(sp, SsBleach.ID).putLong(BANKAI_UNTIL, 0);
        if (ZanpakutoItem.ownedBy(sp.getMainHandItem(), sp)) {
            ZanpakutoItem.show(sp, sp.getMainHandItem());
        }
    }

    /** The key for Bankai. */
    static boolean call(ServerPlayer sp) {
        Zanpakuto z = Moves.held(sp);
        return z != null && bankai(sp, z);
    }

    /** The first move of a blade that's awake: whatever its style does. */
    static boolean shikai(ServerPlayer sp, Zanpakuto z) {
        return ready(sp, SHIKAI, Rank.SLEEPER, shikaiCost(z)) && perform(sp, z);
    }

    private static boolean perform(ServerPlayer sp, Zanpakuto z) {
        boolean bankai = inBankai(sp);
        double size = bankai ? BANKAI_SIZE : 1;
        float power = power(sp);
        ParticleOptions dust = SlashWave.dust(z.color(), 1.5f);
        ServerLevel level = sp.serverLevel();
        switch (z.style()) {
            case FANG -> SlashWaves.launch(new SlashWave(sp, new SlashWave.Shape(1.5, 16 * size, 1.6 * size, 0.9), 8 * power, z.color(), 0xFFFFFF, e -> touch(sp, e, z)));
            case BLOOM -> {
                double r = 5 * size;
                hit(sp, z, Foes.around(sp, sp.position(), r), 7 * power);
                ring(level, dust, sp.position(), r);
                com.ssbleach.fx.Conjured.seal(level, sp.position(), r, z.element().ordinal(), z.color(), 0xFFFFFF, 1.4f, 24);
            }
            case STEP -> {
                Vec3 from = sp.position();
                if (!FlashStep.dash(sp, 8 * size)) {
                    say(sp, "ability.ssbleach.flash_step.blocked");
                    return false;
                }
                Vec3 to = sp.position();
                Set<LivingEntity> crossed = new HashSet<>();
                int n = Math.max(1, (int) Math.ceil(from.distanceTo(to)));
                for (int i = 0; i <= n; i++) {
                    Vec3 at = from.lerp(to, i / (double) n);
                    crossed.addAll(Foes.around(sp, at, 2));
                    level.sendParticles(dust, at.x, at.y + 1, at.z, 6, 0.2, 0.4, 0.2, 0);
                }
                hit(sp, z, List.copyOf(crossed), 9 * power);
            }
            case WARD -> {
                double r = 4 * size;
                sp.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 80, bankai ? 1 : 0, false, false, true));
                sp.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 160, bankai ? 1 : 0, false, false, true));
                List<LivingEntity> near = Foes.around(sp, sp.position(), r);
                hit(sp, z, near, 4 * power);
                near.forEach(e -> e.knockback(1.2, sp.getX() - e.getX(), sp.getZ() - e.getZ()));
                ring(level, dust, sp.position(), r);
                com.ssbleach.fx.Conjured.seal(level, sp.position(), r, z.element().ordinal(), z.color(), 0xFFFFFF, 2.6f, 40);
            }
            case LASH -> {
                List<LivingEntity> who = Arts.front(sp, 9 * size, 60).stream().filter(sp::hasLineOfSight).sorted(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(sp))).limit(bankai ? 8 : 5).toList();
                Vec3 hand = sp.position().add(0, 0.2, 0), look = Arts.flat(sp.getLookAngle());
                if (who.isEmpty()) {
                    com.ssbleach.fx.Conjured.streak(level, sp.position().add(look.scale(9 * size)), hand, z.color(), 0xFFFFFF);
                }
                for (LivingEntity e : who) {
                    com.ssbleach.fx.Conjured.streak(level, e.position().add(0, e.getBbHeight() * 0.4 - 0.6, 0), hand, z.color(), 0xFFFFFF);
                    hit(sp, z, List.of(e), 7 * power);
                    Vec3 in = sp.position().add(look.scale(1.8)).subtract(e.position());
                    e.setDeltaMovement(e.getDeltaMovement().scale(0.3));
                    Arts.shove(e, in.scale(0.23).add(0, 0.22, 0));
                    give(sp, e, MobEffects.MOVEMENT_SLOWDOWN, 40, 2);
                }
                level.playSound(null, sp.blockPosition(), SoundEvents.CHAIN_BREAK, SoundSource.PLAYERS, 1.2f, 0.7f);
            }
            case SWARM -> {
                List<LivingEntity> who = Arts.nearest(sp, 14 * size, 8);
                if (who.isEmpty()) {
                    say(sp, "art.ssbleach.nobody");
                    return false;
                }
                int n = bankai ? 9 : 6;
                for (int i = 0; i < n; i++) {
                    double a = Math.toRadians(sp.getYRot() + 90 + 180.0 * i / (n - 1));
                    Manifest.fly(sp, z, sp.position().add(-Math.sin(a) * 1.3, 1.5 + 0.5 * Math.sin(Math.PI * i / (n - 1)), Math.cos(a) * 1.3), who.get(i % who.size()), 1.7f * power, 0.42f);
                }
            }
            case ECHO -> {
                Vec3 was = sp.position();
                float yaw = sp.getYRot();
                if (!FlashStep.dash(sp, Vec3.directionFromRotation(0, yaw).scale(-1), 5)) {
                    say(sp, "ability.ssbleach.flash_step.blocked");
                    return false;
                }
                com.ssbleach.captain.Decoy.left(sp, was, yaw, 26);
                double r = 3.6 * size;
                com.ssbleach.combat.Ongoing.start(sp, "echo", t -> {
                    if (t == 9 || t == 20) { // the cut you would have made, and then once more
                        hit(sp, z, Foes.around(sp, was, r), (t == 9 ? 7 : 3.5f) * power);
                        com.ssbleach.fx.Conjured.make(level, com.ssbleach.fx.Conjured.Kind.RIPPLE, was.add(0, 0.8, 0), 0, null, 12, (float) r, null).painted(z.color(), 0xFFFFFF, 1);
                        level.playSound(null, was.x, was.y, was.z, Sounds.SLASH.get(), SoundSource.PLAYERS, 1, Sounds.near(t == 9 ? 0.7f : 1.1f));
                    }
                    return t < 20;
                }, () -> { });
            }
            case FALL -> {
                Vec3 way = Arts.flat(sp.getLookAngle());
                LivingEntity at = Arts.target(sp, 12);
                double far = at == null ? 5 : Math.min(11, at.position().multiply(1, 0, 1).distanceTo(sp.position().multiply(1, 0, 1)));
                sp.setDeltaMovement(way.x * far * 0.085, 0.78, way.z * far * 0.085);
                sp.hurtMarked = true;
                double r = 3.8 * size;
                com.ssbleach.combat.Ongoing.start(sp, "fall", t -> {
                    sp.resetFallDistance();
                    if (t == 11 && !sp.onGround()) {
                        sp.setDeltaMovement(sp.getDeltaMovement().x, -1.3, sp.getDeltaMovement().z);
                        sp.hurtMarked = true;
                    }
                    if (t > 4 && (sp.onGround() || sp.isInWater()) || t >= 34) {
                        List<LivingEntity> under = Foes.around(sp, sp.position(), r);
                        hit(sp, z, under, 9.5f * power);
                        under.forEach(e -> Arts.shove(e, new Vec3(0, 0.45, 0)));
                        com.ssbleach.fx.Conjured.make(level, com.ssbleach.fx.Conjured.Kind.ART, sp.position(), level.random.nextFloat() * 360, null, z.element() == Element.STORM ? 11 : 22, (float) (0.9 * size), null)
                                .art(z.element().ordinal(), z.element() == Element.STORM ? com.ssbleach.fx.Conjured.STRIKE : com.ssbleach.fx.Conjured.RISE, Arts.pale(z), 0xFFFFFF);
                        com.ssbleach.fx.Conjured.make(level, com.ssbleach.fx.Conjured.Kind.RIPPLE, sp.position().add(0, 0.1, 0), 0, null, 12, (float) r, null).painted(z.color(), 0xFFFFFF, 1);
                        level.playSound(null, sp.blockPosition(), Sounds.BLAST.get(), SoundSource.PLAYERS, 0.8f, Sounds.near(0.8f));
                        return false;
                    }
                    return true;
                }, () -> { });
            }
        }
        PlayerSoulApi.spend(sp, shikaiCost(z), SHIKAI);
        PlayerSoulApi.addonData(sp, SsBleach.ID).putLong(SHIKAI_UNTIL, FOR_GOOD);
        turn(sp, z);
        if (sp.level().dimension() == com.ssbleach.palace.Palace.LEVEL) {
            com.ssbleach.palace.Voice.used(sp, SHIKAI);
        }
        int rest = bankai ? SHIKAI_COOLDOWN / 2 : SHIKAI_COOLDOWN;
        PlayerSoulApi.setCooldown(sp, SHIKAI, rest);
        sp.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
        level.playSound(null, sp.getX(), sp.getY(), sp.getZ(), Sounds.SLASH_HEAVY.get(), SoundSource.PLAYERS, 1f, Sounds.near(0.8f));
        sp.displayClientMessage(Component.translatable(z.style().key()).withStyle(s -> s.withColor(z.color())), true);
        return true;
    }

    static boolean bankai(ServerPlayer sp, Zanpakuto z) {
        if (inBankai(sp)) { // ending it is a move of its own
            say(sp, "zanpakuto.ssbleach.in_bankai");
            return false;
        }
        if (!ready(sp, BANKAI, Rank.TRANSCENDENT, BANKAI_COST)) {
            return false;
        }
        if (Scenes.in(sp)) {
            return false;
        }
        PlayerSoulApi.spend(sp, BANKAI_COST, BANKAI);
        PlayerSoulApi.setCooldown(sp, BANKAI, BANKAI_COOLDOWN);
        int film = Rarity.of(sp.getMainHandItem()).scene;
        if (!Scenes.bankai(sp, z, true, () -> awaken(sp, z, Math.round(film * (1 - Scenes.PEAK))))) {
            awaken(sp, z, 0);
        }
        return true;
    }

    /** @param more ticks on top, for whatever is left of the scene it opened in */
    private static void awaken(ServerPlayer sp, Zanpakuto z, int more) {
        PlayerSoulApi.addonData(sp, SsBleach.ID).putLong(BANKAI_UNTIL, sp.server.overworld().getGameTime() + more + Math.round(BANKAI_TICKS * (Shihakusho.wearsHaori(sp) ? Shihakusho.HAORI_BANKAI : 1f)));
        PlayerSoulApi.addonData(sp, SsBleach.ID).putLong(BANKAI_FROM, sp.server.overworld().getGameTime());
        turn(sp, z);
        com.ssbleach.kin.Kindred.changed(sp);
        Manifest.open(sp, z);
        burst(sp, z.color());
        com.ssbleach.fx.Conjured.seal(sp.serverLevel(), sp.position(), 6, z.element().ordinal(), z.color(), 0xFFFFFF, 6, 50);
        sp.serverLevel().sendParticles(SlashWave.dust(z.color(), 2f), sp.getX(), sp.getY() + 1, sp.getZ(), 120, 1, 1.4, 1, 0);
        if (more == 0) { // or its scene has already said so
            sp.serverLevel().playSound(null, sp.getX(), sp.getY(), sp.getZ(), Sounds.BANKAI.get(), SoundSource.PLAYERS, 1.2f, 1);
        }
        sp.displayClientMessage(Component.translatable("zanpakuto.ssbleach.bankai.on", Component.literal(z.name() + ", ").append(Component.translatable(Manifest.key(z)))).withStyle(s -> s.withColor(z.color())), true);
    }

    /** Everything the blade has. It takes the place of whatever Bankai there was. */
    static void unbind(ServerPlayer sp, Zanpakuto z, int ticks) {
        long now = sp.server.overworld().getGameTime();
        PlayerSoulApi.addonData(sp, SsBleach.ID).putLong(BANKAI_UNTIL, now + ticks);
        PlayerSoulApi.addonData(sp, SsBleach.ID).putLong(BANKAI_FROM, now);
        turn(sp, z);
        Manifest.open(sp, z);
        burst(sp, z.color());
    }

    static final double BURST = 13;

    /** Everything near them is pushed back as it opens. It doesn't hurt. */
    static void burst(ServerPlayer sp, int color) {
        ServerLevel w = sp.serverLevel();
        for (LivingEntity e : Foes.around(sp, sp.position(), BURST)) {
            Vec3 out = e.position().subtract(sp.position()).multiply(1, 0, 1);
            double d = out.length(), k = 0.5 + 1.5 * (1 - d / (BURST + 1));
            k *= e instanceof com.ssbleach.hollow.Hollow h && h.bossBar() != null ? 0.25 : 1; // some of them only lean into it
            Arts.shove(e, (d < 0.1 ? sp.getLookAngle().multiply(1, 0, 1) : out.scale(1 / d)).scale(k).add(0, 0.32 * k, 0));
            give(sp, e, MobEffects.MOVEMENT_SLOWDOWN, 40, 1);
        }
        for (int i = 0; i < 3; i++) {
            com.ssbleach.fx.Conjured.make(w, com.ssbleach.fx.Conjured.Kind.RIPPLE, sp.position().add(0, 0.12 + 0.22 * i, 0), 0, null, 14 + 5 * i, (float) BURST * (1 - 0.22f * i), null).painted(color, 0xFFFFFF, 1);
        }
        w.playSound(null, sp.blockPosition(), Sounds.BLAST.get(), SoundSource.PLAYERS, 1.6f, 0.5f);
    }

    /** And it's a sword again. An ordinary Bankai needs a while after that. */
    static void bind(ServerPlayer sp, int rest) {
        PlayerSoulApi.addonData(sp, SsBleach.ID).putLong(BANKAI_UNTIL, 0);
        PlayerSoulApi.setCooldown(sp, BANKAI, Math.max(rest, PlayerSoulApi.cooldown(sp, BANKAI)));
        if (ZanpakutoItem.ownedBy(sp.getMainHandItem(), sp)) {
            ZanpakutoItem.show(sp, sp.getMainHandItem());
        }
    }

    static boolean ready(ServerPlayer sp, ResourceLocation what, Rank rank, float cost) {
        return ready(sp, what, rank, what.equals(BANKAI) ? Ladder.BANKAI : Arts.after(what), cost);
    }

    static boolean ready(ServerPlayer sp, ResourceLocation what, Rank rank, int after, float cost) {
        if (com.ssbleach.palace.Voice.blocks(sp, what)) {
            return false;
        }
        if (!PlayerSoulApi.rank(sp).atLeast(rank)) {
            sp.displayClientMessage(Component.translatable("zanpakuto.ssbleach.rank", Component.translatable(rank.translationKey())), true);
            return false;
        }
        if (!sp.isCreative() && Ladder.chapter(sp) < after) {
            sp.displayClientMessage(Component.translatable("zanpakuto.ssbleach.story", Ladder.deed(after)), true);
            return false;
        }
        int cd = PlayerSoulApi.cooldown(sp, what);
        if (cd > 0) {
            sp.displayClientMessage(Component.translatable("zanpakuto.ssbleach.resting", (cd + 19) / 20), true);
            return false;
        }
        if (!PlayerSoulApi.hasEssence(sp, cost)) {
            sp.displayClientMessage(Component.translatable("zanpakuto.ssbleach.essence", (int) Math.ceil(cost)), true);
            return false;
        }
        return true;
    }

    static void hit(ServerPlayer sp, Zanpakuto z, List<LivingEntity> targets, float damage) {
        for (LivingEntity e : targets) {
            e.invulnerableTime = 0;
            if (com.ssbleach.hollow.Study.as(com.ssbleach.hollow.Study.Way.MOVES, () -> e.hurt(sp.damageSources().playerAttack(sp), damage))) {
                touch(sp, e, z);
            }
        }
    }

    /** What the element leaves on whatever it cuts. */
    static void touch(ServerPlayer sp, LivingEntity e, Zanpakuto z) {
        switch (z.element()) {
            case FLAME -> e.setSecondsOnFire(4);
            case ICE -> give(sp, e, MobEffects.MOVEMENT_SLOWDOWN, 80, 1);
            case STORM -> Foes.around(sp, e.position(), 5).stream().filter(o -> o != e).findFirst().ifPresent(o -> {
                com.ssbleach.hollow.Study.as(com.ssbleach.hollow.Study.Way.MOVES, () -> o.hurt(sp.damageSources().indirectMagic(sp, sp), 4 * Power.scale(sp)));
                Vec3 a = e.getBoundingBox().getCenter(), b = o.getBoundingBox().getCenter();
                for (int i = 0; i <= 8; i++) {
                    Vec3 p = a.lerp(b, i / 8.0);
                    sp.serverLevel().sendParticles(SlashWave.dust(z.color(), 1f), p.x, p.y, p.z, 1, 0.1, 0.1, 0.1, 0);
                }
            });
            case WIND -> {
                e.push(0, 0.45, 0);
                e.knockback(0.6, sp.getX() - e.getX(), sp.getZ() - e.getZ());
                e.hurtMarked = true;
            }
            case SHADOW -> {
                give(sp, e, MobEffects.BLINDNESS, 60, 0);
                give(sp, e, MobEffects.WEAKNESS, 80, 0);
            }
            case MOON -> sp.heal(1f);
            case BLOOD -> give(sp, e, MobEffects.WITHER, 80, 1);
            case STONE -> {
                give(sp, e, MobEffects.DIG_SLOWDOWN, 80, 1);
                sp.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 0, false, false, true));
            }
        }
    }

    private static void give(ServerPlayer sp, LivingEntity e, MobEffect effect, int ticks, int level) {
        e.addEffect(new MobEffectInstance(effect, ticks, level), sp);
    }

    private static void ring(ServerLevel level, ParticleOptions dust, Vec3 at, double r) {
        int n = (int) (r * 14);
        for (int i = 0; i < n; i++) {
            double a = i * Math.PI * 2 / n;
            for (double k : new double[]{0.45, 0.75, 1}) {
                level.sendParticles(dust, at.x + Math.cos(a) * r * k, at.y + 0.5, at.z + Math.sin(a) * r * k, 1, 0.05, 0.25, 0.05, 0);
            }
        }
    }

    private static void say(ServerPlayer sp, String key) {
        sp.displayClientMessage(Component.translatable(key), true);
    }
}
