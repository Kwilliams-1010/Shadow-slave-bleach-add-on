package com.ssbleach.hollow;

import com.shadowslavemod.api.soul.PlayerSoulApi;
import com.ssbleach.SsBleach;
import com.ssbleach.fx.Conjured;
import com.ssbleach.fx.Sounds;
import com.ssbleach.fx.Spark;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * What a boss makes of whoever it's fighting. It hits the well armoured harder, it won't be cut down in a moment by somebody who's far too strong for it,
 * and it learns: the more somebody leans on one way of fighting, the less that does, and the sooner it has an answer. Doing something else makes it lose its place.
 */
@Mod.EventBusSubscriber(modid = SsBleach.ID)
public final class Study {
    /** The ways there are to fight. Healing isn't one, but it can be leaned on like the rest. */
    public enum Way {
        BLADE(0xFFE0B0), MOVES(0xFF8A5C), SPELLS(0x9FC4FF), SHOTS(0xB8FFB0), POWERS(0xD79CFF), FRIENDS(0xFFF0A0), HEALING(0xFF6A7A);

        final int color;

        Way(int color) {
            this.color = color;
        }

        String key() {
            return K + name().toLowerCase(Locale.ROOT);
        }
    }

    private static final String K = "study.ssbleach.";
    /** How long each of them means to last, in seconds, against one person who is as strong as they should be; and how much that person can take, next to somebody bare. */
    private static final Map<String, float[]> MEANS = Map.of("grand_fisher", new float[] {90, 1.8f}, "shirotsuno", new float[] {110, 2.4f}, "kazoe", new float[] {130, 3.2f}, "meridian", new float[] {145, 4}, "omoshi", new float[] {160, 5}, "toi", new float[] {180, 6}, "hitotsu", new float[] {135, 3.4f}, "kudaki", new float[] {165, 5.2f});
    /** The most that can be known, how much of its health it takes to learn most of that, and what it has to know before it does anything about it. */
    static final float MOST = 0.5f, QUICK = 0.13f, KNOWS = 0.27f, FORGOT = 0.12f;
    /** In ticks: how fast what it knows fades, and over how long it judges how fast it's losing. */
    static final float FADES = 900, PACE = 240;
    static final float LEAST = 0.12f, HARDEST = 1.9f, BLOW = 0.1f, PAST = 0.4f, WOUND = 0.55f;
    static final int EVERY = 170, TELLS = 24, FRESH = 200, WOUNDED = 120;

    /** What it knows about one person. */
    private static final class Page {
        final float[] seen = new float[Way.values().length];
        final boolean[] told = new boolean[Way.values().length];
        long at;
    }

    private static final class Book {
        final Map<UUID, Page> pages = new HashMap<>();
        float lost;
        long since, last, answered;
        boolean counts;
    }

    /** What's landing just now, for the few things that know better than the blow itself does. */
    private static Way now;
    private static final Map<Mob, Book> BOOKS = new WeakHashMap<>();
    private static final Map<UUID, int[]> SWUNG = new HashMap<>();
    private static final Map<UUID, Long> WOUNDS = new HashMap<>();

    private Study() {
    }

    /** Whatever is hurt in the middle of this, was hurt like this. */
    public static boolean as(Way way, java.util.function.BooleanSupplier blow) {
        Way was = now;
        now = way;
        try {
            return blow.getAsBoolean();
        } finally {
            now = was;
        }
    }

    private static float[] means(Entity e) {
        return e instanceof Hollow && EntityType.getKey(e.getType()).getNamespace().equals(SsBleach.ID) ? MEANS.get(EntityType.getKey(e.getType()).getPath()) : null;
    }

    private static Book book(Mob m) {
        return BOOKS.computeIfAbsent(m, k -> new Book());
    }

    /** Whose doing it was, or null. */
    private static ServerPlayer whose(DamageSource s) {
        Entity by = s.getEntity();
        return by instanceof ServerPlayer p ? p : by instanceof net.minecraft.world.entity.OwnableEntity o && o.getOwner() instanceof ServerPlayer p ? p : null;
    }

    /** Which way it was done. */
    static Way way(DamageSource s) {
        if (!(s.getEntity() instanceof Player p)) {
            return Way.FRIENDS;
        }
        if (now != null) {
            return now;
        }
        if (s.getDirectEntity() instanceof Projectile || s.is(DamageTypeTags.IS_PROJECTILE)) {
            return Way.SHOTS;
        }
        int[] swing = SWUNG.get(p.getUUID());
        return s.getDirectEntity() == p && swing != null && swing[1] == p.tickCount ? Way.BLADE : Way.POWERS;
    }

    /** From the third level on, one that's remembered has seen all this before. */
    private static boolean sharp(Mob m) {
        return com.ssbleach.rematch.Rematches.level(m) >= 3;
    }

    /** Whether anybody has hurt it, or been hurt by it, in the last few seconds. */
    public static boolean fighting(Mob m) {
        Book b = BOOKS.get(m);
        return b != null && b.last != 0 && m.level().getGameTime() - b.last < FRESH;
    }

    /** Whether this one had any part in it. */
    public static boolean fought(Mob m, Player p) {
        Book b = BOOKS.get(m);
        return b != null && b.pages.containsKey(p.getUUID());
    }

    // ---- what it does with that

    private static Page page(Book b, UUID who, long time) {
        Page p = b.pages.computeIfAbsent(who, k -> new Page());
        if (p.at != 0 && time > p.at) {
            float f = (float) Math.exp(-(time - p.at) / FADES);
            for (int i = 0; i < p.seen.length; i++) {
                p.seen[i] *= f;
            }
        }
        p.at = time;
        return p;
    }

    /** From 0 to {@link #MOST}. */
    private static float knows(Page p, Way w) {
        return MOST * (1 - (float) Math.exp(-p.seen[w.ordinal()] / QUICK));
    }

    public static float knows(Mob m, Player who, Way w) {
        Book b = BOOKS.get(m);
        return b == null || !b.pages.containsKey(who.getUUID()) ? 0 : knows(page(b, who.getUUID(), m.level().getGameTime()), w);
    }

    private static float lately = 1;

    /** What the last blow was multiplied by. */
    static float lately() {
        return lately;
    }

    /** What to multiply a blow by, on top of how tough it is anyway. */
    static float felt(Mob m, DamageSource s, int here) {
        lately = 1;
        float[] means = means(m);
        if (means == null || whose(s) == null && !(s.getEntity() instanceof LivingEntity)) {
            return 1;
        }
        Book b = book(m);
        b.counts = true;
        long time = m.level().getGameTime();
        ServerPlayer who = whose(s);
        float known = who == null ? 0 : knows(page(b, who.getUUID(), time), way(s));
        return lately = (1 - known) * pace(b, m, time, means[0], here);
    }

    /** One person who is twice as strong as they should be still wins, and still sooner than anybody else; only not twice as soon. */
    private static float pace(Book b, Mob m, long time, float means, int here) {
        float rate = b.lost * (float) Math.exp(-(time - b.since) / PACE) / PACE, should = m.getMaxHealth() / (means * 20 * com.ssbleach.rematch.Rematches.more(Math.max(1, com.ssbleach.rematch.Rematches.level(m)))) * here / (1 + Might.FRIEND * (here - 1));
        return rate <= should ? 1 : Math.max(LEAST, should / rate);
    }

    /** How much somebody can take, next to a person with nothing on. */
    public static float toughness(LivingEntity e) {
        float after = CombatRules.getDamageAfterAbsorb(20, e.getArmorValue(), (float) e.getAttributeValue(Attributes.ARMOR_TOUGHNESS)) / 20;
        int guard = EnchantmentHelper.getDamageProtection(e.getArmorSlots(), e.damageSources().generic());
        after *= CombatRules.getDamageAfterMagicAbsorb(1, guard);
        return e.getMaxHealth() / 20 / Math.max(0.05f, after);
    }

    /** How much harder this one hits somebody because of that. Never softer. */
    public static float weight(Mob m, LivingEntity e) {
        float[] means = means(m);
        return means == null ? 1 : Mth.clamp(Mth.sqrt(toughness(e) / means[1]), 1, HARDEST);
    }

    @SubscribeEvent
    public static void onSwing(AttackEntityEvent e) {
        if (!e.getEntity().level().isClientSide) {
            SWUNG.put(e.getEntity().getUUID(), new int[] {e.getTarget().getId(), e.getEntity().tickCount});
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onHurt(LivingHurtEvent e) {
        if (e.getEntity() instanceof Mob m && means(m) != null && !e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            float most = m.getMaxHealth() * BLOW; // no one blow is the end of it
            if (e.getAmount() > most) {
                e.setAmount(most + (e.getAmount() - most) * PAST);
            }
        } else if (e.getEntity() instanceof Player p && e.getSource().getEntity() instanceof Mob m && means(m) != null) {
            e.setAmount(e.getAmount() * weight(m, p));
            Book b = book(m);
            b.last = m.level().getGameTime();
            if (p instanceof ServerPlayer sp && knows(page(b, sp.getUUID(), b.last), Way.HEALING) >= KNOWS) {
                WOUNDS.put(sp.getUUID(), b.last + WOUNDED);
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDamage(LivingDamageEvent e) {
        if (!(e.getEntity() instanceof Mob m) || means(m) == null || e.getAmount() <= 0) {
            return;
        }
        Book b = book(m);
        long time = m.level().getGameTime();
        float took = Math.min(e.getAmount(), m.getHealth());
        if (b.counts) { // what a broken lock or a broken star costs it isn't held against anybody
            b.lost = b.lost * (float) Math.exp(-(time - b.since) / PACE) + took;
            b.since = time;
        }
        b.counts = false;
        ServerPlayer who = whose(e.getSource());
        if (who != null) {
            b.last = time;
            learn(m, b, who, way(e.getSource()), took / m.getMaxHealth() * (sharp(m) ? 1.4f : 1));
        }
    }

    /** @param share how much of what matters it was: of its health, or of what they've healed */
    static void learn(Mob m, Book b, ServerPlayer who, Way w, float share) {
        Page p = page(b, who.getUUID(), m.level().getGameTime());
        if (w != Way.HEALING) {
            for (Way o : Way.values()) { // it can't watch everything at once
                if (o != w && o != Way.HEALING) {
                    p.seen[o.ordinal()] = Math.max(0, p.seen[o.ordinal()] - share);
                }
            }
        }
        p.seen[w.ordinal()] = Math.min(QUICK * 5, p.seen[w.ordinal()] + share);
        for (Way o : Way.values()) {
            float k = knows(p, o);
            if (!p.told[o.ordinal()] && k >= KNOWS) {
                p.told[o.ordinal()] = true;
                who.sendSystemMessage(Component.translatable(K + "learned", m.getType().getDescription(), Component.translatable(o.key())).withStyle(s -> s.withColor(o.color)));
                who.sendSystemMessage(Component.translatable(o.key() + ".hint").withStyle(ChatFormatting.GRAY));
                who.playNotifySound(Sounds.HEARTBEAT.get(), SoundSource.HOSTILE, 1, 0.8f);
                Conjured.make((ServerLevel) m.level(), Conjured.Kind.RIPPLE, m.position().add(0, 0.2, 0), 0, null, 20, m.getBbWidth() + 4, null).painted(o.color, 0xFFFFFF, 1);
            } else if (p.told[o.ordinal()] && k < FORGOT) {
                p.told[o.ordinal()] = false;
                who.displayClientMessage(Component.translatable(K + "lost", m.getType().getDescription(), Component.translatable(o.key())).withStyle(ChatFormatting.GREEN), true);
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onHeal(LivingHealEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || BOOKS.isEmpty() && WOUNDS.isEmpty()) {
            return;
        }
        long time = p.level().getGameTime();
        if (WOUNDS.getOrDefault(p.getUUID(), 0L) > time) {
            e.setAmount(e.getAmount() * WOUND);
        }
        float got = Math.min(e.getAmount(), p.getMaxHealth() - p.getHealth());
        if (got > 0) {
            BOOKS.forEach((m, b) -> {
                if (m.isAlive() && m.level() == p.level() && time - b.last < FRESH && m.distanceToSqr(p) < Might.NEAR * Might.NEAR) {
                    learn(m, b, p, Way.HEALING, got / p.getMaxHealth() * 0.045f); // three times their own health is most of it
                }
            });
        }
    }

    // ---- and what it does about it

    /** What somebody has leaned on most, if it knows it well enough. */
    static Way worst(Page p) {
        Way most = null;
        for (Way w : Way.values()) {
            if (w != Way.HEALING && knows(p, w) >= KNOWS && (most == null || p.seen[w.ordinal()] > p.seen[most.ordinal()])) {
                most = w;
            }
        }
        return most;
    }

    @SubscribeEvent
    public static void onTick(LivingEvent.LivingTickEvent e) {
        if (!(e.getEntity() instanceof Mob m) || m.tickCount % 10 != 0 || !(m.level() instanceof ServerLevel w) || !BOOKS.containsKey(m) || !m.isAlive()) {
            return;
        }
        Book b = BOOKS.get(m);
        long time = w.getGameTime();
        if (time - b.last > FRESH || time - b.answered < (sharp(m) ? EVERY * 3 / 5 : EVERY)) {
            return;
        }
        List<ServerPlayer> who = new ArrayList<>(w.players());
        who.removeIf(p -> !p.isAlive() || p.isCreative() || p.isSpectator() || !b.pages.containsKey(p.getUUID()) || p.distanceToSqr(m) > 48 * 48);
        java.util.Collections.shuffle(who, new java.util.Random(time));
        for (ServerPlayer p : who) {
            Way worst = worst(page(b, p.getUUID(), time));
            if (worst != null) {
                b.answered = time;
                answer(m, p, worst);
                return;
            }
        }
    }

    /** It can always be seen coming, and always be stepped out of. */
    static void answer(Mob m, ServerPlayer p, Way way) {
        ServerLevel w = (ServerLevel) m.level();
        boolean round = way == Way.BLADE || way == Way.FRIENDS; // whoever comes close is sent away; whoever doesn't is found where they stand
        double r = round ? m.getBbWidth() / 2 + 4.2 : way == Way.SHOTS ? 2.4 : 2.9;
        Vec3 at = round ? com.ssbleach.zanpakuto.Arts.floor(w, m.position(), 8) : com.ssbleach.zanpakuto.Arts.floor(w, p.position(), 8);
        Conjured.make(w, Conjured.Kind.MARK, at.add(0, 0.06, 0), 0, null, TELLS, (float) r, null).painted(way.color, 0xFFFFFF, 0);
        w.playSound(null, at.x, at.y, at.z, Sounds.CERO_CHARGE.get(), SoundSource.HOSTILE, 1.2f, 1.5f);
        p.displayClientMessage(Component.translatable(way.key() + ".answer").withStyle(s -> s.withColor(way.color)), true);
        DUE.add(new Due(w.getGameTime() + TELLS, m, at, r, way));
    }

    /** Something that's on its way down. */
    private record Due(long when, Mob m, Vec3 at, double r, Way way) {
    }

    private static final List<Due> DUE = new ArrayList<>();

    @SubscribeEvent
    public static void onServerTick(net.minecraftforge.event.TickEvent.ServerTickEvent e) {
        if (e.phase == net.minecraftforge.event.TickEvent.Phase.END && !DUE.isEmpty()) {
            for (Due d : List.copyOf(DUE)) {
                if (d.m.level().getGameTime() >= d.when) {
                    DUE.remove(d);
                    if (d.m.isAlive()) {
                        land(d.m, (ServerLevel) d.m.level(), d.at, d.r, d.way);
                    }
                }
            }
        }
    }

    private static void land(Mob m, ServerLevel w, Vec3 at, double r, Way way) {
        Conjured.make(w, Conjured.Kind.RIPPLE, at.add(0, 0.1, 0), 0, null, 14, (float) r + 0.6f, null).painted(way.color, 0xFFFFFF, 1);
        if (way != Way.BLADE && way != Way.FRIENDS) {
            Conjured.make(w, Conjured.Kind.ART, at, w.random.nextFloat() * 360, null, way == Way.SHOTS ? 12 : 22, way == Way.SHOTS ? 1.3f : 1, null).art(way == Way.SHOTS ? 2 : 4, way == Way.SHOTS ? Conjured.STRIKE : Conjured.RISE, way.color, 0xFFFFFF);
        }
        w.sendParticles(Spark.glow(way.color, 2), at.x, at.y + 0.8, at.z, 30, r * 0.4, 0.5, r * 0.4, 0.08);
        w.playSound(null, at.x, at.y, at.z, Sounds.BLAST.get(), SoundSource.HOSTILE, 1, 1.1f);
        float hit = (float) m.getAttributeValue(Attributes.ATTACK_DAMAGE) * (way == Way.SHOTS || way == Way.BLADE ? 0.5f : 0.4f);
        for (LivingEntity e : w.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(at, at).inflate(r, 3.5, r), e -> e != m && e.isAlive() && !(e instanceof Hollow) && e.position().subtract(at).horizontalDistance() < r + e.getBbWidth() / 2)) {
            boolean friend = !(e instanceof Player);
            if (!e.hurt(m.damageSources().mobAttack(m), way == Way.FRIENDS && friend ? hit * 2.5f : hit)) {
                continue;
            }
            Vec3 away = e.position().subtract(at).multiply(1, 0, 1);
            switch (way) {
                case BLADE, FRIENDS -> {
                    Vec3 push = (away.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : away.normalize()).scale(1.5);
                    e.push(push.x, 0.45, push.z);
                    e.hurtMarked = true;
                }
                case SPELLS -> {
                    if (e instanceof ServerPlayer p) {
                        com.ssbleach.magic.Spells.hush(p);
                    }
                }
                case MOVES, POWERS -> {
                    if (e instanceof ServerPlayer p) { // it takes back some of what they've been spending
                        PlayerSoulApi.setEssence(p, Math.max(0, PlayerSoulApi.essence(p) - PlayerSoulApi.maxEssence(p) * 0.08f));
                    }
                }
                default -> { }
            }
        }
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent e) {
        BOOKS.clear();
        DUE.clear();
        SWUNG.clear();
        WOUNDS.clear();
    }

    // ---- for the tests

    static void teach(Mob m, ServerPlayer p, Way w, float share) {
        Book b = book(m);
        b.last = m.level().getGameTime();
        learn(m, b, p, w, share);
    }

    static void forget(Mob m) {
        BOOKS.remove(m);
    }

    static Way read(Mob m, ServerPlayer p) {
        Book b = BOOKS.get(m);
        return b == null ? null : worst(page(b, p.getUUID(), m.level().getGameTime()));
    }
}
