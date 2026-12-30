package com.ssbleach.zanpakuto;

import com.shadowslavemod.api.soul.PlayerSoulApi;
import com.shadowslavemod.api.transform.TransformationApi;
import com.shadowslavemod.soul.Rank;
import com.ssbleach.SsBleach;
import com.ssbleach.combat.Foes;
import com.ssbleach.combat.Power;
import com.ssbleach.fx.Conjured;
import com.ssbleach.fx.Sounds;
import com.ssbleach.fx.Spark;
import com.ssbleach.hollow.Meridian;
import com.ssbleach.net.Net;
import com.ssbleach.realm.Realms;
import com.ssbleach.rematch.Rematches;
import com.ssbleach.squad.Squads;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Two Bankai can't both have the sky. When two people who have one open come near each other, the two push against each other, and the stronger one goes through.
 * Nobody presses anything: it's what they are, how they are at that moment, and nothing else. client/ClashView.java has what it looks like.
 */
@Mod.EventBusSubscriber(modid = SsBleach.ID)
public final class Clash {
    /** How long it takes, how far through it somebody breaks, and how near they have to be. */
    public static final int LENGTH = 120;
    public static final float BREAK = 0.78f;
    static final double NEAR = 12, APART = 5;
    /** Closer than this and neither of them wins. */
    static final float EVEN = 0.03f;
    /** Of all the health they can have. */
    static final float LOST = 0.45f, DRAWN = 0.15f, BOSS_LOST = 0.12f;
    /** How long a Bankai has been open before another can meet it, and how long everybody leaves it alone afterwards. */
    private static final int OPENED = 30, REST = 200, BOSS_REST = 1200, STRUCK = 300;
    private static final String OFF = "clashes_off", WON = "clashes_won";

    /** One side of it. */
    private record Side(LivingEntity who, float power, int color, int world, Component name, Component bankai, Vec3 at) {
    }

    private static final class Running {
        final Side a, b;
        /** 1 if the first of them wins, -1 if the second does, 0 if neither. */
        final int wins;
        final float edge;
        final Conjured one, two;
        final ServerBossEvent bar;
        int t;

        Running(Side a, Side b, ServerLevel w) {
            this.a = a;
            this.b = b;
            float more = a.power / b.power;
            wins = more > 1 + EVEN ? 1 : more < 1 / (1 + EVEN) ? -1 : 0;
            edge = Mth.clamp(Math.abs(more >= 1 ? more - 1 : 1 / more - 1) * 1.6f, 0.05f, 1);
            one = Conjured.make(w, Conjured.Kind.BEAM, a.at.add(0, 1.3, 0), 0, null, LENGTH, 0.34f, null).painted(a.color, 0xFFFFFF, 1);
            two = Conjured.make(w, Conjured.Kind.BEAM, b.at.add(0, 1.3, 0), 0, null, LENGTH, 0.34f, null).painted(b.color, 0xFFFFFF, 1);
            bar = new ServerBossEvent(Component.translatable("clash.ssbleach.bar", tint(a.bankai, a.color), tint(b.bankai, b.color)), BossEvent.BossBarColor.WHITE, BossEvent.BossBarOverlay.PROGRESS);
        }

        boolean has(LivingEntity e) {
            return a.who == e || b.who == e;
        }

        boolean broken() {
            return t >= LENGTH * BREAK;
        }

        Vec3 meets(float t) {
            return a.at.lerp(b.at, 0.5 + 0.44 * push(t, wins, edge)).add(0, 1.3, 0);
        }
    }

    private static final List<Running> NOW = new ArrayList<>();
    private static final Map<UUID, Long> SINCE = new HashMap<>(), RESTS = new HashMap<>();

    private Clash() {
    }

    /**
     * Where the two of them meet, from -1 (up against the first) to 1 (up against the second). The same here and where it's drawn.
     *
     * @param t from 0 to 1
     */
    public static float push(float t, int wins, float edge) {
        float in = ease(0.04f, 0.16f, t), k = ease(BREAK - 0.10f, BREAK, t);
        // the one who's going to lose has the best of it for a while
        float sway = 0.34f * Mth.sin(t * 15) * (1 - 0.6f * ease(0.3f, BREAK, t)) - 0.22f * wins * Mth.sin(ease(0.1f, 0.5f, t) * Mth.PI) + 0.3f * wins * edge * ease(0.4f, BREAK, t);
        return Mth.lerp(k, sway * in, wins);
    }

    static float ease(float a, float b, float t) {
        t = Mth.clamp((t - a) / (b - a), 0, 1);
        return t * t * (3 - 2 * t);
    }

    private static Component tint(Component c, int color) {
        return c.copy().withStyle(s -> s.withColor(color));
    }

    public static boolean in(LivingEntity e) {
        for (Running r : NOW) {
            if (r.has(e) && !r.broken()) {
                return true;
            }
        }
        return false;
    }

    // ---- who has one, and what it's worth

    /** An Aspect's, or their own blade's. */
    public static boolean open(ServerPlayer sp) {
        return sp.isAlive() && !sp.isSpectator() && (Scenes.worn(sp) > 0 || Release.inBankai(sp));
    }

    /** Rank, how far through the story they are, the Aspect or the blade, and how much of them is left. */
    public static float power(ServerPlayer sp) {
        int w = Scenes.worn(sp);
        float own;
        if (w > 0) {
            Rank r = w > Scenes.CALLINGS.length ? Rank.DIVINE : com.shadowslavemod.api.aspect.AspectRegistryApi.get(SsBleach.id(Scenes.CALLINGS[w - 1])).map(a -> a.rank()).orElse(Rank.SLEEPER);
            own = 1 + 0.04f * Math.max(0, r.ordinal() - Rank.SLEEPER.ordinal());
        } else {
            var held = sp.getMainHandItem();
            boolean blade = ZanpakutoItem.ownedBy(held, sp);
            own = Forms.on(sp) != null && Forms.on(sp).once() ? 2.2f : (blade ? Bond.power(held) * (1 + 0.05f * Rarity.of(held).ordinal()) : 1) * (Ace.real(sp) ? 1.5f : 1);
        }
        float health = sp.getHealth() / sp.getMaxHealth(), essence = Mth.clamp(PlayerSoulApi.essence(sp) / Math.max(1, PlayerSoulApi.maxEssence(sp)), 0, 1);
        return 100 * Power.scale(sp) * own * (0.6f + 0.4f * Mth.clamp(health, 0, 1)) * (0.85f + 0.15f * essence);
    }

    private static Side side(ServerPlayer sp, Vec3 at) {
        int w = Scenes.worn(sp);
        if (w > 0) {
            var id = TransformationApi.current(sp);
            var form = Forms.on(sp);
            if (form != null) {
                return new Side(sp, power(sp), form.color, 7 + w, sp.getDisplayName(), form.title(), at);
            }
            return new Side(sp, power(sp), Scenes.color(w), 7 + w, sp.getDisplayName(), Component.translatable("transformation.ssbleach." + id.getPath()), at);
        }
        Zanpakuto z = ZanpakutoStore.get(sp.server).of(sp.getUUID()).orElse(null);
        return z == null ? new Side(sp, power(sp), 0xFFFFFF, 5, sp.getDisplayName(), Component.translatable("transformation.ssbleach.bankai"), at)
                : new Side(sp, power(sp), z.color(), z.element().ordinal(), sp.getDisplayName(), Component.literal(z.name()), at);
    }

    /** She's what somebody of the last rank but two is, at the end of her own chapter; and she's half spent by the time she shows it. */
    private static Side side(Meridian m, Vec3 at) {
        float power = 100 * 2.25f * (Power.START + 3 * Power.CHAPTER) * (0.6f + 0.4f * m.getHealth() / m.getMaxHealth()) * Rematches.harder(Math.max(1, Rematches.level(m)));
        return new Side(m, power, 0xFF9ED2, 5, m.getDisplayName(), Component.translatable("clash.ssbleach.meridian"), at);
    }

    // ---- how it begins

    private static long time(LivingEntity e) {
        return e.getServer().overworld().getGameTime();
    }

    private static boolean rested(LivingEntity e) {
        return RESTS.getOrDefault(e.getUUID(), 0L) <= time(e);
    }

    private static boolean struck(ServerPlayer a, ServerPlayer b) {
        return a.getLastHurtByMob() == b && a.tickCount - a.getLastHurtByMobTimestamp() < STRUCK;
    }

    static boolean wanted(ServerPlayer sp) {
        return !Realms.kept(sp).getBoolean(OFF);
    }

    private static boolean ready(ServerPlayer sp) {
        return open(sp) && !in(sp) && !Scenes.in(sp) && !sp.isPassenger() && rested(sp) && wanted(sp) && time(sp) - SINCE.getOrDefault(sp.getUUID(), Long.MAX_VALUE) >= OPENED;
    }

    /** People on the same side don't, unless they've already come to blows. */
    static boolean against(ServerPlayer a, ServerPlayer b) {
        if (!Foes.is(a, b) || !Foes.is(b, a) || !a.canHarmPlayer(b) || !b.canHarmPlayer(a)) {
            return false;
        }
        return Squads.of(a) == null || Squads.of(a) != Squads.of(b) || struck(a, b) || struck(b, a);
    }

    /** @return whether it began */
    static boolean meet(ServerPlayer a, ServerPlayer b) {
        if (a == b || a.level() != b.level() || a.distanceTo(b) > NEAR || !ready(a) || !ready(b) || !against(a, b) || !a.hasLineOfSight(b)) {
            return false;
        }
        Vec3[] at = stand(a, b);
        begin(a.serverLevel(), side(a, at[0]), side(b, at[1]));
        return true;
    }

    static boolean meet(ServerPlayer a, Meridian m) {
        if (!ready(a) || in(m) || !rested(m) || !m.isAlive() || a.level() != m.level() || a.distanceTo(m) > NEAR || !m.shows() || !a.hasLineOfSight(m) || a.isCreative()) {
            return false;
        }
        Vec3[] at = stand(a, m);
        begin(a.serverLevel(), side(a, at[0]), side(m, at[1]));
        return true;
    }

    /** Face to face, a little way apart if there's room for it, or where they are if there isn't. */
    private static Vec3[] stand(LivingEntity a, LivingEntity b) {
        Vec3 mid = a.position().add(b.position()).scale(0.5), way = b.position().subtract(a.position()).multiply(1, 0, 1);
        way = way.length() < 0.2 ? Arts.flat(a.getLookAngle()) : way.normalize();
        return new Vec3[] {room(a, mid.subtract(way.scale(APART))), room(b, mid.add(way.scale(APART)))};
    }

    private static Vec3 room(LivingEntity e, Vec3 to) {
        Vec3 p = Arts.floor((ServerLevel) e.level(), new Vec3(to.x, e.getY() + 0.5, to.z), 3);
        return Math.abs(p.y - e.getY()) < 2 && e.level().noCollision(e, e.getBoundingBox().move(p.subtract(e.position())).deflate(0.02)) ? p : e.position();
    }

    private static void begin(ServerLevel w, Side a, Side b) {
        Running r = new Running(a, b, w);
        NOW.add(r);
        for (Side s : new Side[] {a, b}) {
            Side o = s == a ? b : a;
            if (s.who instanceof ServerPlayer p) { // whoever is looking has to know what they look like
                com.ssbleach.kin.Kindred.changed(p);
            }
            Vec3 back = s.at.subtract(o.at).multiply(1, 0, 1).normalize();
            for (int i = -1; i <= 1; i++) { // what they brought with them stands behind them
                Scenes.beside(w, Arts.floor(w, s.at.add(back.scale(2.6 + 1.2 * Math.abs(i))).add(back.yRot((float) Math.PI / 2).scale(i * 3.2)), 4), s.world, s.color, LENGTH, i == 0 ? 1.5 : 1.1);
            }
            Conjured.seal(w, s.at, 3.6, s.world < 8 ? s.world : 8, s.color, 0xFFFFFF, 3, LENGTH);
        }
        w.players().stream().filter(p -> p.distanceToSqr(a.at) < 64 * 64).forEach(p -> {
            r.bar.addPlayer(p);
            p.sendSystemMessage(Component.translatable("clash.ssbleach.begins", a.name, tint(a.bankai, a.color), b.name, tint(b.bankai, b.color)));
        });
        sound(w, r.meets(0), Sounds.GONG.get(), 2, 0.6f);
        sound(w, r.meets(0), Sounds.CLASH.get(), 2.4f, 0.5f);
        for (ServerPlayer p : w.players()) {
            if (p.distanceToSqr(a.at) < 96 * 96) {
                Net.clash(p, look(r));
            }
        }
    }

    private static Net.Clashing look(Running r) {
        return new Net.Clashing(r.a.who.getId(), r.b.who.getId(), LENGTH, r.wins, r.edge, r.a.color, r.b.color, r.a.world, r.b.world, Math.round(r.a.power), Math.round(r.b.power), r.a.name, r.b.name, r.a.bankai, r.b.bankai, r.a.at, r.b.at);
    }

    // ---- while it goes on

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) {
            return;
        }
        for (Running r : List.copyOf(NOW)) {
            tick(r);
        }
        if (e.getServer().getTickCount() % 5 == 0) {
            for (ServerLevel w : e.getServer().getAllLevels()) {
                look(w);
            }
        }
    }

    private static void look(ServerLevel w) {
        List<ServerPlayer> who = new ArrayList<>();
        for (ServerPlayer p : w.players()) {
            if (note(p)) {
                who.add(p);
            }
        }
        for (int i = 0; i < who.size(); i++) {
            ServerPlayer p = who.get(i);
            for (int k = i + 1; k < who.size(); k++) {
                if (meet(p, who.get(k))) {
                    break;
                }
            }
            if (!in(p)) {
                w.getEntitiesOfClass(Meridian.class, p.getBoundingBox().inflate(NEAR)).stream().findFirst().ifPresent(m -> meet(p, m));
            }
        }
    }

    /** Remembers since when. */
    static boolean note(ServerPlayer p) {
        if (!open(p)) {
            SINCE.remove(p.getUUID());
            return false;
        }
        SINCE.putIfAbsent(p.getUUID(), time(p));
        return true;
    }

    private static boolean here(Side s, ServerLevel w) {
        return s.who.isAlive() && !s.who.isRemoved() && s.who.level() == w;
    }

    private static void hold(Side s, Side o) {
        LivingEntity e = s.who;
        Vec3 d = o.at.subtract(s.at);
        float yaw = (float) (Mth.atan2(-d.x, d.z) * Mth.RAD_TO_DEG);
        e.setDeltaMovement(Vec3.ZERO);
        e.resetFallDistance();
        e.setYRot(yaw);
        e.setYHeadRot(yaw);
        e.setYBodyRot(yaw);
        if (e.position().distanceToSqr(s.at) > 0.01) {
            if (e instanceof ServerPlayer sp && sp.connection != null && !(sp instanceof net.minecraftforge.common.util.FakePlayer)) {
                sp.connection.teleport(s.at.x, s.at.y, s.at.z, yaw, 0);
            } else {
                e.setPos(s.at);
            }
        }
    }

    private static void tick(Running r) {
        ServerLevel w = (ServerLevel) r.one.level();
        int t = r.t++;
        float k = t / (float) LENGTH;
        if (!r.broken() && (!here(r.a, w) || !here(r.b, w))) { // whoever leaves has lost, and whoever's left has nothing to do but stand there
            Side gone = here(r.a, w) ? r.b : r.a, left = gone == r.a ? r.b : r.a;
            if (gone.who instanceof ServerPlayer sp) {
                shatter(sp);
            }
            if (here(left, w)) {
                w.players().stream().filter(p -> p.distanceToSqr(left.at) < 64 * 64).forEach(p -> p.sendSystemMessage(Component.translatable("clash.ssbleach.left", gone.name, left.name)));
            }
            finish(r, true);
            return;
        }
        if (t >= LENGTH) {
            finish(r, false);
            return;
        }
        Vec3 at = r.meets(k);
        r.bar.setProgress(Mth.clamp(0.5f + 0.5f * push(k, r.wins, r.edge), 0, 1));
        if (t < LENGTH * BREAK) {
            hold(r.a, r.b);
            hold(r.b, r.a);
            for (int i = 0; i < 2; i++) {
                Conjured c = i == 0 ? r.one : r.two;
                Vec3 d = at.subtract(c.position());
                c.point(d.normalize(), (float) d.length());
            }
            Vec3 along = r.b.at.subtract(r.a.at).normalize();
            for (int i = 0; i < 6; i++) { // thrown back off the place where they touch
                double a = w.random.nextDouble() * Math.PI * 2;
                Vec3 out = along.yRot((float) Math.PI / 2).scale(Math.cos(a)).add(0, Math.sin(a), 0).scale(0.3 + 0.3 * k);
                w.sendParticles(Spark.glow(i % 3 == 0 ? 0xFFFFFF : i % 2 == 0 ? r.a.color : r.b.color, 1.8f), at.x, at.y, at.z, 0, out.x, out.y, out.z, 1);
            }
            if (t % 12 == 6) {
                float loud = 1.2f + k;
                Conjured.make(w, Conjured.Kind.RIPPLE, new Vec3(at.x, r.a.at.y + 0.1, at.z), 0, null, 14, 5 + 5 * k, null).painted(t % 24 == 6 ? r.a.color : r.b.color, 0xFFFFFF, 1);
                sound(w, at, Sounds.CLASH.get(), loud, Sounds.near(0.6f + 0.5f * k));
                sound(w, at, Sounds.GALE.get(), loud * 0.7f, Sounds.near(0.6f));
            }
        } else if (t - 1 < LENGTH * BREAK) {
            broke(r, w);
        }
    }

    /** And one of them goes through. */
    private static void broke(Running r, ServerLevel w) {
        r.one.finish();
        r.two.finish();
        Vec3 at = r.meets(1);
        sound(w, at, Sounds.BLAST.get(), 2.4f, 0.5f);
        sound(w, at, SoundEvents.GLASS_BREAK, 2.4f, 0.5f);
        sound(w, at, Sounds.GONG.get(), 2, 0.4f);
        int color = r.wins == 0 ? 0xFFFFFF : r.wins > 0 ? r.a.color : r.b.color;
        for (int i = 0; i < 3; i++) {
            Conjured.make(w, Conjured.Kind.RIPPLE, at.add(0, -1.2 + 0.4 * i, 0), 0, null, 16 + 5 * i, 14 - 3 * i, null).painted(color, 0xFFFFFF, 1);
        }
        w.sendParticles(Spark.glow(color, 3.4f), at.x, at.y, at.z, 120, 1.4, 1.2, 1.4, 0.4);
        if (r.wins == 0) {
            lose(r.a, r.b, DRAWN);
            lose(r.b, r.a, DRAWN);
            tell(w, at, Component.translatable("clash.ssbleach.even"));
            return;
        }
        Side won = r.wins > 0 ? r.a : r.b, lost = won == r.a ? r.b : r.a;
        lose(lost, won, LOST);
        tell(w, at, Component.translatable("clash.ssbleach.won", tint(won.bankai, won.color), tint(lost.bankai, lost.color), won.name));
        if (won.who instanceof ServerPlayer sp) {
            int n = Realms.kept(sp).getInt(WON) + 1;
            Realms.kept(sp).putInt(WON, n);
            sp.sendSystemMessage(Component.translatable("clash.ssbleach.count", n).withStyle(ChatFormatting.GOLD));
        }
    }

    private static void tell(ServerLevel w, Vec3 at, Component c) {
        w.players().stream().filter(p -> p.distanceToSqr(at) < 64 * 64).forEach(p -> p.sendSystemMessage(c));
    }

    private static void lose(Side s, Side by, float share) {
        LivingEntity e = s.who;
        Vec3 out = s.at.subtract(by.at).multiply(1, 0, 1).normalize();
        if (e instanceof ServerPlayer sp) {
            shatter(sp);
            if (!sp.getAbilities().invulnerable) {
                // armour is no help. It's never the end of somebody who had more than this left
                sp.setHealth(Math.max(1, sp.getHealth() - sp.getMaxHealth() * share));
                sp.invulnerableTime = 0;
                sp.hurt(by.who instanceof ServerPlayer p ? sp.damageSources().playerAttack(p) : sp.damageSources().mobAttack(by.who), 1);
            }
        } else if (e instanceof Meridian m) {
            m.shut();
            if (by.who instanceof ServerPlayer p) {
                m.setHealth(Math.max(1, m.getHealth() - m.getMaxHealth() * share * BOSS_LOST / LOST));
                m.invulnerableTime = 0;
                m.hurt(p.damageSources().playerAttack(p), 1);
            }
        }
        Arts.shove(e, out.scale(1.5).add(0, 0.55, 0));
    }

    /** Whatever they had open is over, whoever it belonged to. */
    static void shatter(ServerPlayer sp) {
        Forms.shatter(sp);
        if (Scenes.worn(sp) > 0) {
            TransformationApi.end(sp, "clash");
        }
        if (Ace.real(sp)) {
            com.ssbleach.combat.Ongoing.stop(sp, Ace.WORK);
        }
        if (Release.inBankai(sp)) {
            Release.bind(sp, Release.BANKAI_COOLDOWN);
            com.ssbleach.kin.Kindred.changed(sp);
        }
        SINCE.remove(sp.getUUID());
        sp.serverLevel().sendParticles(net.minecraft.core.particles.ParticleTypes.END_ROD, sp.getX(), sp.getY() + 1, sp.getZ(), 50, 0.6, 0.9, 0.6, 0.25);
    }

    private static void finish(Running r, boolean early) {
        NOW.remove(r);
        r.one.finish();
        r.two.finish();
        r.bar.removeAllPlayers();
        for (Side s : new Side[] {r.a, r.b}) {
            RESTS.put(s.who.getUUID(), time(s.who) + (s.who instanceof Meridian ? BOSS_REST : REST));
        }
        if (early) {
            ((ServerLevel) r.one.level()).players().forEach(p -> Net.clashOver(p, r.a.who.getId()));
        }
    }

    private static void sound(ServerLevel w, Vec3 at, SoundEvent s, float loud, float pitch) {
        w.playSound(null, at.x, at.y, at.z, s, SoundSource.PLAYERS, loud, pitch);
    }

    // ---- nothing else gets in

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onAttack(LivingAttackEvent e) {
        if (NOW.isEmpty() || e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }
        if (in(e.getEntity()) || e.getSource().getEntity() instanceof LivingEntity by && in(by)) {
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onStop(net.minecraftforge.event.server.ServerStoppedEvent e) {
        NOW.clear();
        SINCE.clear();
        RESTS.clear();
    }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("ssbleach").then(Commands.literal("clashes")
                .then(Commands.literal("on").executes(c -> say(c.getSource().getPlayerOrException(), true)))
                .then(Commands.literal("off").executes(c -> say(c.getSource().getPlayerOrException(), false)))));
    }

    static int say(ServerPlayer sp, boolean yes) {
        Realms.kept(sp).putBoolean(OFF, !yes);
        sp.sendSystemMessage(Component.translatable(yes ? "clash.ssbleach.on" : "clash.ssbleach.off"));
        return 1;
    }

    /** For tests. */
    static void rest(ServerPlayer sp) {
        RESTS.remove(sp.getUUID());
        SINCE.put(sp.getUUID(), 0L);
    }

    /** For tests. @return 1, 0 or -1 for who's winning it, from their side; 2 if they aren't in one */
    static int state(ServerPlayer sp) {
        for (Running r : NOW) {
            if (r.has(sp)) {
                return r.a.who == sp ? r.wins : -r.wins;
            }
        }
        return 2;
    }
}
