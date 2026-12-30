package com.ssbleach.rematch;

import com.ssbleach.SsBleach;
import com.ssbleach.fx.Conjured;
import com.ssbleach.fx.Sounds;
import com.ssbleach.fx.Spark;
import com.ssbleach.hollow.Hollow;
import com.ssbleach.hollow.ModEntities;
import com.ssbleach.hollow.Study;
import com.ssbleach.zanpakuto.Arts;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** What they do in somebody's memory that they never did. Two each: one from the second level, and the other from the fourth. Everything is drawn on the ground first. */
@Mod.EventBusSubscriber(modid = SsBleach.ID)
public final class Twists {
    public static final int FIRST = 2, SECOND = 4;
    private static final int[] COLOR = {0x7FE8F0, 0xFF5A48, 0xF0B45A, 0xC8D2FF, 0xD08A5A, 0xFFE28A, 0xB48CFF, 0xC8B4FF};
    /** Which element each of them borrows the look of. */
    private static final int[] ART = {4, 6, 0, 5, 7, 2, 28, 1};
    private static final int LIGHT = 0x9CFFB0;

    /** One place on the ground: when it shows, when it lands, and how hard. */
    private record Mark(Hollow m, Vec3 at, double r, long shows, long lands, float share, boolean[] shown) {
    }

    /** Somewhere to be, when everywhere else isn't. */
    private record Dark(Hollow m, List<Vec3> safe, double r, double wide, long lands) {
    }

    private static final List<Mark> MARKS = new ArrayList<>();
    private static final List<Dark> DARKS = new ArrayList<>();
    /** When the next is due, and how many there have been. */
    private static final Map<Hollow, long[]> NEXT = new WeakHashMap<>();

    private Twists() {
    }

    /** Ticks between two of them. */
    static int every(int level, boolean low) {
        int e = new int[] {0, 0, 240, 200, 170, 140}[level];
        return low && level == Rematches.LEVELS ? e * 2 / 3 : e;
    }

    private static int tell(int level) {
        return level >= SECOND ? 24 : 28;
    }

    @SubscribeEvent
    public static void onTick(LivingEvent.LivingTickEvent e) {
        if (!(e.getEntity() instanceof Hollow m) || m.tickCount % 5 != 0 || !(m.level() instanceof ServerLevel w)) {
            return;
        }
        int level = Rematches.level(m);
        if (level < 1) {
            return;
        }
        if (m.tickCount % 100 == 0) {
            Rematches.title(m, level); // it may have been away and come back
        }
        if (level < FIRST || !m.isAlive() || m.getHealth() <= 1 || !Study.fighting(m)) {
            return;
        }
        long now = w.getGameTime();
        long[] n = NEXT.computeIfAbsent(m, k -> new long[] {now + 80, 0});
        if (now >= n[0]) {
            boolean low = m.getHealth() < m.getMaxHealth() * 0.35f;
            n[0] = now + every(level, low);
            int which = level >= SECOND ? (int) (n[1] % 2) : 0;
            n[1]++;
            go(m, which, level);
        }
    }

    private static List<ServerPlayer> who(Hollow m) {
        return Rematches.near(m).stream().filter(p -> p.isAlive() && !p.isCreative() && p.distanceToSqr(m) < 60 * 60).toList();
    }

    private static void mark(Hollow m, Vec3 at, double r, int in, int tell, float share) {
        long now = m.level().getGameTime();
        MARKS.add(new Mark(m, Arts.floor((ServerLevel) m.level(), at, 8), r, now + in, now + in + tell, share, new boolean[1]));
    }

    /** @return whether there was anybody to do it to */
    static boolean go(Hollow m, int which, int level) {
        ServerLevel w = (ServerLevel) m.level();
        List<ServerPlayer> who = who(m);
        int boss = Rematches.which(m);
        if (who.isEmpty() || boss < 0) {
            return false;
        }
        RandomSource rnd = m.getRandom();
        ServerPlayer one = who.get(rnd.nextInt(who.size()));
        Vec3 mid = m.position(), to = one.position().subtract(mid).multiply(1, 0, 1);
        Vec3 way = to.lengthSqr() < 0.01 ? Vec3.directionFromRotation(0, m.getYRot()) : to.normalize(), side = way.yRot((float) Math.PI / 2);
        int tell = tell(level);
        float f = 0.4f;
        switch (boss * 2 + which) {
            case 0 -> { // Something Under the Sand: it follows
                for (ServerPlayer p : who) {
                    for (int i = 0; i < 6; i++) {
                        FOLLOW.add(new Follow(m, p, w.getGameTime() + i * 11L, 2.3, tell, f));
                    }
                }
            }
            case 1 -> { // Little Fishers
                for (int i = 0; i < 2 + who.size(); i++) {
                    double a = rnd.nextDouble() * Math.PI * 2;
                    Vec3 p = Arts.floor(w, one.position().add(Math.cos(a) * 7, 0, Math.sin(a) * 7), 8);
                    if (w.getEntitiesOfClass(Hollow.class, m.getBoundingBox().inflate(50)).size() > 8) {
                        break;
                    }
                    Hollow h = ModEntities.LESSER_HOLLOW.get().create(w);
                    h.moveTo(p.x, p.y, p.z, rnd.nextFloat() * 360, 0);
                    h.finalizeSpawn(w, w.getCurrentDifficultyAt(h.blockPosition()), MobSpawnType.EVENT, null, null);
                    h.getAttribute(Attributes.MAX_HEALTH).setBaseValue(40 + 15 * level);
                    h.setHealth(h.getMaxHealth());
                    h.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(m.getAttributeValue(Attributes.ATTACK_DAMAGE) * 0.35);
                    h.setTarget(one);
                    h.getPersistentData().putInt("ssbleach_brood", m.getId());
                    w.addFreshEntity(h);
                    w.sendParticles(Spark.glow(COLOR[0], 2), p.x, p.y + 0.5, p.z, 18, 0.4, 0.4, 0.4, 0.05);
                }
            }
            case 2 -> { // Hoofbeats: a road of them, straight through somebody
                for (int i = 0; i < 9; i++) {
                    mark(m, mid.add(way.scale(3 + 3 * i)), 2.2, i * 3, tell, f);
                }
            }
            case 3 -> { // Antlers: branches off the same road, both ways
                for (int i = 0; i < 6; i++) {
                    Vec3 on = mid.add(way.scale(4 + 3.4 * i));
                    mark(m, on, 1.9, i * 3, tell, f);
                    for (int s = -1; s <= 1; s += 2) {
                        mark(m, on.add(side.scale(s * 3.2)).add(way.scale(1.8)), 1.9, i * 3 + 5, tell, f);
                        mark(m, on.add(side.scale(s * 6.2)).add(way.scale(4)), 1.9, i * 3 + 10, tell, f);
                    }
                }
            }
            case 4 -> { // The Long Hand goes round once
                double from = Math.atan2(way.z, way.x) + 0.7;
                for (int h = 0; h < 18; h++) {
                    double a = from + h * Math.PI * 2 / 18;
                    for (int i = 0; i < 4; i++) { // wider further out, so there's nowhere between two of them
                        mark(m, mid.add(Math.cos(a) * (3 + 3.4 * i), 0, Math.sin(a) * (3 + 3.4 * i)), 1.8 + 0.25 * i, h * 5, tell, f);
                    }
                }
            }
            case 5 -> { // Every Hour at Once: twelve lines, then what's between them
                for (int half = 0; half < 2; half++) {
                    for (int h = 0; h < 6; h++) {
                        double a = h * Math.PI / 3 + half * Math.PI / 6;
                        for (int i = 0; i < 4; i++) {
                            mark(m, mid.add(Math.cos(a) * (3.2 + 3.4 * i), 0, Math.sin(a) * (3.2 + 3.4 * i)), 1.9, half * 22, tell, f);
                        }
                    }
                }
            }
            case 6 -> { // Bars of Daylight: rows, with room between
                int off = rnd.nextInt(2);
                for (int row = -2; row <= 2; row++) {
                    for (int i = -4; i <= 4; i++) {
                        mark(m, one.position().add(side.scale(row * 5 + off * 1.2)).add(way.scale(i * 2.8)), 1.6, (row + 2) * 5, tell, f);
                    }
                }
            }
            case 7 -> { // The Night Closes: from the outside in, all the way
                Vec3 c = one.position();
                for (int ring = 0; ring < 3; ring++) {
                    double r = 12 - 4 * ring;
                    int n = 14 - 4 * ring;
                    for (int i = 0; i < n; i++) {
                        double a = i * Math.PI * 2 / n + ring * 0.3;
                        mark(m, c.add(Math.cos(a) * r, 0, Math.sin(a) * r), 2.2, ring * 13, tell, f);
                    }
                }
                mark(m, c, 3, 46, tell, f); // and then the middle, once there's somewhere else to be
            }
            case 8 -> { // Come Down Here: it pulls, and then it lands
                for (ServerPlayer p : who) {
                    Vec3 in = mid.subtract(p.position()).multiply(1, 0, 1);
                    if (in.length() > 5) {
                        p.push(in.normalize().x * 1.5, 0.35, in.normalize().z * 1.5);
                        p.hurtMarked = true;
                    }
                }
                mark(m, mid, m.getBbWidth() / 2 + 5.5, 6, tell + 10, f * 1.3f);
            }
            case 9 -> { // Loose Weights
                for (ServerPlayer p : who) {
                    for (int i = 0; i < 7; i++) {
                        double a = rnd.nextDouble() * Math.PI * 2, d = i == 0 ? 0 : 3 + rnd.nextDouble() * 6;
                        mark(m, p.position().add(Math.cos(a) * d, 0, Math.sin(a) * d), 2.8, i * 5, tell + 4, f);
                    }
                }
            }
            case 10 -> { // Where Will You Stand
                List<Vec3> safe = new ArrayList<>();
                double turn = rnd.nextDouble() * Math.PI * 2;
                for (int i = 0; i < 2; i++) {
                    double a = turn + i * Math.PI;
                    safe.add(Arts.floor(w, one.position().add(Math.cos(a) * 5.5, 0, Math.sin(a) * 5.5), 8));
                }
                int in = 58 - 4 * level;
                DARKS.add(new Dark(m, safe, 2.6, 24, w.getGameTime() + in));
                for (Vec3 s : safe) {
                    Conjured.make(w, Conjured.Kind.MARK, s.add(0, 0.07, 0), 0, null, in, 2.6f, null).painted(LIGHT, 0xFFFFFF, 0);
                }
                Conjured.make(w, Conjured.Kind.MARK, Arts.floor(w, one.position(), 8).add(0, 0.04, 0), 0, null, in, 15, null).painted(0xFF5A48, 0xFFFFFF, 0);
            }
            case 12 -> { // Room for One More: hands come up in a line behind everybody, and then where they'd run to
                for (ServerPlayer p : who) {
                    Vec3 back = p.position().subtract(mid).multiply(1, 0, 1);
                    back = back.lengthSqr() < 0.01 ? way : back.normalize();
                    Vec3 over = back.yRot((float) Math.PI / 2);
                    for (int i = -2; i <= 2; i++) {
                        mark(m, p.position().add(back.scale(3.4)).add(over.scale(i * 3)), 1.9, 0, tell, f);
                        mark(m, p.position().add(over.scale(i * 3)), 1.9, 16, tell, f);
                    }
                }
            }
            case 13 -> { // They All Want to Go Home: outwards along nine roads
                double from = rnd.nextDouble() * Math.PI * 2;
                for (int road = 0; road < 9; road++) {
                    double a = from + road * Math.PI * 2 / 9;
                    for (int i = 0; i < 7; i++) {
                        mark(m, mid.add(Math.cos(a) * (3 + 3 * i), 0, Math.sin(a) * (3 + 3 * i)), 1.7, i * 4, tell, f);
                    }
                }
            }
            case 14 -> { // Four Walls: a square round somebody, shut, and then the floor of it
                Vec3 c = one.position();
                for (int s = 0; s < 4; s++) {
                    Vec3 o = way.yRot((float) (s * Math.PI / 2)), l = o.yRot((float) Math.PI / 2);
                    for (int i = -2; i <= 2; i++) {
                        mark(m, c.add(o.scale(6.5)).add(l.scale(i * 2.8)), 1.7, s * 5, tell, f);
                    }
                }
                mark(m, c, 4, 30, tell + 6, f * 1.3f);
            }
            case 15 -> { // It Asked Me First: rings of three, each somewhere else
                for (int n = 0; n < 5; n++) {
                    double a = rnd.nextDouble() * Math.PI * 2, d = n == 0 ? 0 : 3 + rnd.nextDouble() * 5;
                    Vec3 c = one.position().add(Math.cos(a) * d, 0, Math.sin(a) * d);
                    for (int i = 0; i < 3; i++) {
                        double b = a + i * Math.PI * 2 / 3;
                        mark(m, c.add(Math.cos(b) * 2.6, 0, Math.sin(b) * 2.6), 1.8, n * 9 + i * 2, tell, f);
                    }
                }
            }
            default -> { // Every Answer You've Given: outwards, like a spring
                double from = rnd.nextDouble() * Math.PI * 2;
                for (int arm = 0; arm < 3; arm++) {
                    for (int i = 0; i < 9; i++) {
                        double a = from + arm * Math.PI * 2 / 3 + i * 0.42, d = 3 + 1.7 * i;
                        mark(m, mid.add(Math.cos(a) * d, 0, Math.sin(a) * d), 1.9, i * 4, tell, f);
                    }
                }
            }
        }
        for (ServerPlayer p : who) {
            p.displayClientMessage(Component.translatable(Rematches.K + "twist." + com.ssbleach.item.RememberingGlass.ALL.get(boss)[1] + "." + which + ".say").withStyle(s -> s.withColor(COLOR[boss])), true);
        }
        w.playSound(null, m.blockPosition(), Sounds.CERO_CHARGE.get(), SoundSource.HOSTILE, 2, 0.7f);
        return true;
    }

    /** One that waits until it shows before it knows where. */
    private record Follow(Hollow m, ServerPlayer p, long when, double r, int tell, float share) {
    }

    private static final List<Follow> FOLLOW = new ArrayList<>();

    private static boolean gone(Hollow m) {
        return !m.isAlive() || m.getHealth() <= 1 || m.isRemoved();
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) {
            return;
        }
        for (Follow f : List.copyOf(FOLLOW)) {
            if (gone(f.m) || !f.p.isAlive()) {
                FOLLOW.remove(f);
            } else if (f.m.level().getGameTime() >= f.when) {
                FOLLOW.remove(f);
                mark(f.m, f.p.position(), f.r, 0, f.tell, f.share);
            }
        }
        for (Mark k : List.copyOf(MARKS)) {
            long now = k.m.level().getGameTime();
            if (gone(k.m)) {
                MARKS.remove(k);
                continue;
            }
            ServerLevel w = (ServerLevel) k.m.level();
            int boss = Rematches.which(k.m);
            if (!k.shown[0] && now >= k.shows) {
                k.shown[0] = true;
                Conjured.make(w, Conjured.Kind.MARK, k.at.add(0, 0.05, 0), 0, null, (int) (k.lands - k.shows), (float) k.r, null).painted(COLOR[boss], 0xFFFFFF, 0);
            }
            if (now >= k.lands) {
                MARKS.remove(k);
                boolean strike = ART[boss] == 2;
                Conjured.make(w, Conjured.Kind.ART, k.at, w.random.nextFloat() * 360, null, strike ? 11 : 16, (float) k.r * 0.42f, null).art(ART[boss], strike ? Conjured.STRIKE : Conjured.RISE, COLOR[boss], 0xFFFFFF);
                if (w.random.nextInt(3) == 0 || k.r > 4) {
                    w.playSound(null, k.at.x, k.at.y, k.at.z, Sounds.BLAST.get(), SoundSource.HOSTILE, 0.7f, Sounds.near(1.2f));
                }
                hit(k.m, w.getEntitiesOfClass(LivingEntity.class, new AABB(k.at, k.at).inflate(k.r + 1, 3, k.r + 1), x -> prey(x) && x.position().subtract(k.at).horizontalDistance() < k.r + x.getBbWidth() / 2), k.share);
            }
        }
        for (Dark d : List.copyOf(DARKS)) {
            if (gone(d.m)) {
                DARKS.remove(d);
            } else if (d.m.level().getGameTime() >= d.lands) {
                DARKS.remove(d);
                ServerLevel w = (ServerLevel) d.m.level();
                Vec3 c = d.safe.get(0).add(d.safe.get(1)).scale(0.5);
                for (int i = 0; i < 9; i++) {
                    double a = i * Math.PI * 2 / 9;
                    Vec3 p = Arts.floor(w, c.add(Math.cos(a) * 9, 0, Math.sin(a) * 9), 8);
                    Conjured.make(w, Conjured.Kind.ART, p, 0, null, 11, 1.5f, null).art(2, Conjured.STRIKE, COLOR[5], 0xFFFFFF);
                }
                w.playSound(null, c.x, c.y, c.z, Sounds.GONG.get(), SoundSource.HOSTILE, 2, 1.2f);
                hit(d.m, w.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(d.wide, 8, d.wide), x -> prey(x) && d.safe.stream().noneMatch(s -> x.position().subtract(s).horizontalDistance() < d.r)), 0.7f);
            }
        }
    }

    private static boolean prey(LivingEntity x) {
        return x.isAlive() && !(x instanceof Hollow) && (x instanceof Player || x instanceof com.ssbleach.squad.Comrade || x instanceof net.minecraft.world.entity.monster.Husk);
    }

    private static void hit(Hollow m, List<LivingEntity> who, float share) {
        for (LivingEntity e : who) {
            e.hurt(m.damageSources().mobAttack(m), (float) m.getAttributeValue(Attributes.ATTACK_DAMAGE) * share);
        }
    }

    static int waiting() {
        return MARKS.size() + DARKS.size() + FOLLOW.size();
    }

    static void clear() {
        MARKS.clear();
        DARKS.clear();
        FOLLOW.clear();
        NEXT.clear();
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent e) {
        clear();
    }
}
