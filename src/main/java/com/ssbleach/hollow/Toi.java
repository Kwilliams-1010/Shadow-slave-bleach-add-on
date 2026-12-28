package com.ssbleach.hollow;

import com.ssbleach.fx.Sounds;
import com.shadowslavemod.api.ShadowSlaveApi;
import com.shadowslavemod.api.soul.PlayerSoulApi;
import com.shadowslavemod.lore.LoreBooks;
import com.ssbleach.SsBleach;
import com.ssbleach.fx.Conjured;
import com.ssbleach.fx.Spark;
import com.ssbleach.item.ModItems;
import com.ssbleach.palace.Palace;
import com.ssbleach.palace.Voice;
import com.ssbleach.realm.Realms;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Toi, Who Asks: the voice from the desert, in a dead king's robe. It listens to what you do most, and then it takes that.
 * It can't be killed by hitting it. It can be made to stop and ask, and then somebody has to answer.
 */
public final class Toi extends Fighter {
    public enum Move { IDLE, ARRIVE, HANDS, LINE, RINGS, SILENCE, TAKE, VOLLEY, DOWN, KNEEL, DYING }

    public static final int ARRIVE = 70, HANDS = 92, LINE_FROM = 26, LINE_TO = 76, LINE = 90, RINGS = 104, SILENCE_HIT = 66, SILENCE = 84, TAKE_AT = 30, TAKE = 220, VOLLEY = 84, DOWN = 120, DYING = 130, ANSWERS = 3;
    public static final int[] BEATS = {26, 48, 70};
    /** How long it keeps what it took, how much of its health the orb is worth, and what gets through its robe. */
    static final int KEEPS = 900, PATIENCE = 1200;
    static final float ORB = 0.035f, ROBE = 0.6f, SHIELD = 0.15f, OPEN = 1.3f;
    /** How far from the middle of the room it goes. */
    static final double ROAM = 11, REACH = 34;
    private static final int GOLD = 0xFFD678, WHITE = 0xFFF8E6, NIGHT = 0x6A78D8;

    private record Wave(int from, Conjured ring, Set<UUID> hit) {
    }

    private final ServerBossEvent bar = new ServerBossEvent(Component.translatable("entity.ssbleach.toi"), BossEvent.BossBarColor.WHITE, BossEvent.BossBarOverlay.NOTCHED_20);
    private final Set<UUID> fighters = new HashSet<>();
    private final Set<UUID> told = new HashSet<>();
    private final Map<UUID, Integer> answered = new HashMap<>();
    private final List<Wave> waves = new ArrayList<>();
    private final List<Vec3> safe = new ArrayList<>();
    private Vec3 middle;
    private int rest = 20, takeRest = 160, silenceRest = 320, ringRest, alone, turnWay = 1;
    private float held;
    private boolean second;
    private Move last = Move.IDLE;
    private Conjured orb, box;
    private ServerPlayer robbed;

    public Toi(EntityType<? extends Toi> type, Level level) {
        super(type, level);
        xpReward = 1200;
        noCulling = true;
        setNoGravity(true);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 1024).add(Attributes.ATTACK_DAMAGE, 46).add(Attributes.MOVEMENT_SPEED, 0).add(Attributes.FOLLOW_RANGE, 64).add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.ARMOR, 14).add(Attributes.ARMOR_TOUGHNESS, 8);
    }

    @Override
    protected void registerGoals() {
        targets();
    }

    public Move state() {
        return Move.values()[Math.floorMod(move(), Move.values().length)];
    }

    /** The middle of the room it fights in. */
    public void settle(Vec3 at) {
        middle = at;
    }

    public void arrive() {
        begin(Move.ARRIVE);
    }

    /** For tests: makes it do one thing now. */
    public void now(Move m) {
        begin(m);
    }

    /** For tests: takes from this player now. */
    public void robs(ServerPlayer p) {
        robbed = p;
        begin(Move.TAKE);
    }

    private void begin(Move m) {
        for (Conjured c : new Conjured[] {orb, box}) {
            if (c != null) {
                c.finish();
            }
        }
        orb = box = null;
        if (m != Move.RINGS) {
            waves.forEach(w -> w.ring().finish());
            waves.clear();
        }
        last = m == Move.IDLE ? last : m;
        go(m);
    }

    @Override
    protected AABB mask() { // the light in its chest
        double low = state() == Move.DOWN || state() == Move.KNEEL ? 2.6 : 4.1;
        Vec3 c = position().add(forward().scale(0.6)).add(0, low, 0);
        return new AABB(c, c).inflate(0.8, 0.95, 0.8);
    }

    private Vec3 heart() {
        return position().add(forward().scale(1.2)).add(0, 4.1, 0);
    }

    @Override
    public void move(MoverType type, Vec3 by) { // it goes where it likes
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    private void glide(LivingEntity t) {
        if (t == null) {
            return;
        }
        Vec3 way = position().subtract(t.position()).multiply(1, 0, 1), want = t.position().add((way.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : way.normalize()).yRot(0.10f * turnWay).scale(7)), off = want.subtract(middle).multiply(1, 0, 1);
        if (off.length() > ROAM) {
            off = off.normalize().scale(ROAM);
        }
        Vec3 to = middle.add(off).subtract(position()), by = to.multiply(1, 0, 1);
        double most = second ? 0.24 : 0.17;
        by = by.length() > most ? by.normalize().scale(most) : by;
        setPos(getX() + by.x, middle.y, getZ() + by.z);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        ServerLevel sl = (ServerLevel) level();
        if (middle == null) {
            middle = position();
        }
        setDeltaMovement(Vec3.ZERO);
        bar.setProgress(state() == Move.KNEEL ? 0 : getHealth() / getMaxHealth());
        if (tickCount % 3 == 0 && state() != Move.ARRIVE) { // where to hit it
            Vec3 at = mask().getCenter().add(forward().scale(0.45));
            sl.sendParticles(Spark.glow(WHITE, 2.2f), at.x, at.y, at.z, 1, 0.12, 0.2, 0.12, 0);
        }
        LivingEntity t = getTarget();
        rest--;
        takeRest--;
        silenceRest--;
        ringRest--;
        if (!second && getHealth() < getMaxHealth() * 0.5f && state() != Move.KNEEL) {
            second = true;
            silenceRest = Math.min(silenceRest, 40);
            say("entity.ssbleach.toi.half");
        }
        alone = (t == null || !t.isAlive() || horizontal(t) > 60) && state() != Move.KNEEL ? alone + 1 : 0;
        if (alone > 400) {
            say("entity.ssbleach.toi.waits");
            discard();
            return;
        }
        switch (state()) {
            case IDLE -> choose(t);
            case ARRIVE -> {
                if (ticks % 4 == 0) {
                    gather(sl, heart(), ticks / (float) ARRIVE, GOLD, 1.4f);
                }
                if (ticks >= ARRIVE) {
                    begin(Move.IDLE);
                }
            }
            case HANDS -> hands(sl, t);
            case LINE -> line(sl, t);
            case RINGS -> rings(sl);
            case SILENCE -> silence(sl);
            case TAKE -> take(sl);
            case VOLLEY -> volley(sl, t);
            case DOWN -> {
                if (ticks % 5 == 0) {
                    Vec3 at = mask().getCenter();
                    sl.sendParticles(Spark.glow(GOLD, 2), at.x, at.y, at.z, 4, 0.3, 0.3, 0.3, 0.05);
                }
                if (ticks >= DOWN) {
                    rest = 14;
                    begin(Move.IDLE);
                }
            }
            case KNEEL -> kneel(sl);
            default -> { }
        }
        waves.forEach(this::wave);
    }

    private void choose(LivingEntity t) {
        if (t == null || !t.isAlive()) {
            return;
        }
        face(t.position(), 7);
        glide(t);
        if (tickCount % 90 == 0) {
            turnWay = -turnWay;
        }
        if (rest > 0) {
            return;
        }
        double far = horizontal(t);
        if (takeRest <= 0 && t instanceof ServerPlayer sp) {
            takeRest = second ? 420 : 560;
            robbed = sp;
            begin(Move.TAKE);
        } else if (second && silenceRest <= 0) {
            silenceRest = 520;
            begin(Move.SILENCE);
        } else if (second && ringRest <= 0) {
            ringRest = 300;
            begin(Move.RINGS);
        } else {
            Move m = last == Move.HANDS ? far > 9 || random.nextBoolean() ? Move.LINE : Move.VOLLEY : last == Move.LINE ? random.nextBoolean() ? Move.HANDS : Move.VOLLEY : Move.HANDS;
            turnWay = random.nextBoolean() ? 1 : -1;
            begin(m);
        }
    }

    /** Four hands, one after another. Each comes down where you're going to be. */
    private void hands(ServerLevel sl, LivingEntity t) {
        int each = second ? 12 : 17, first = 12;
        if (t != null) {
            face(t.position(), 5);
        }
        if (ticks >= first && ticks < HANDS - 26 && (ticks - first) % each == 0) {
            List<LivingEntity> all = near(middle, REACH);
            for (LivingEntity e : all.isEmpty() && t != null ? List.of(t) : all) {
                Vec3 lead = e.getDeltaMovement().multiply(1, 0, 1).scale(7), at = new Vec3(e.getX() + lead.x, middle.y, e.getZ() + lead.z);
                playSound(SoundEvents.EVOKER_PREPARE_ATTACK, 2, 1.4f);
                Conjured.make(sl, Conjured.Kind.MARK, at, 0, null, 22, 2.3f, k -> {
                    if (k.tickCount == 21) {
                        sl.playSound(null, at.x, at.y, at.z, SoundEvents.ANVIL_LAND, getSoundSource(), 1.6f, 1.2f);
                        sl.sendParticles(Spark.glow(GOLD, 2.4f), at.x, at.y + 0.3, at.z, 30, 1, 0.2, 1, 0.16);
                        Conjured.make(sl, Conjured.Kind.RIPPLE, at.add(0, 0.08, 0), 0, null, 10, 2.6f, null).painted(GOLD, WHITE, 1);
                        if (isAlive() && state() != Move.KNEEL) {
                            near(at, 2.2).forEach(x -> strike(x, 1.1f, 0.6, 0.5));
                        }
                    }
                    return true;
                }).painted(GOLD, WHITE, 0);
            }
        }
        if (ticks >= HANDS) {
            rest = second ? 10 : 20;
            begin(Move.IDLE);
        }
    }

    /** Which way the line points, in degrees from straight ahead. */
    public static float swing(float t) {
        float k = Mth.clamp((t - LINE_FROM) / (LINE_TO - LINE_FROM), 0, 1);
        return -80 + 160 * k;
    }

    /** A line drawn low across the room. Jump it, or have a column between you and it. */
    private void line(ServerLevel sl, LivingEntity t) {
        Vec3 from = position().add(0, 0.55, 0);
        if (ticks < LINE_FROM) {
            if (t != null) {
                face(t.position(), 8);
            }
            gather(sl, from.add(Vec3.directionFromRotation(0, yBodyRot + swing(0) * turnWay)), ticks / (float) LINE_FROM, GOLD, 0.6f);
        }
        if (ticks == LINE_FROM) {
            playSound(SoundEvents.BEACON_POWER_SELECT, 4, 1.5f);
        }
        if (ticks >= LINE_FROM && ticks <= LINE_TO) {
            Vec3 dir = Vec3.directionFromRotation(0, yBodyRot + swing(ticks) * turnWay);
            beam(sl, from.add(dir.scale(1.4)), dir, 24, 0.3f, GOLD, (float) getAttributeValue(Attributes.ATTACK_DAMAGE) * 0.9f);
        }
        if (ticks >= LINE) {
            rest = second ? 10 : 20;
            begin(Move.IDLE);
        }
    }

    /** The crown comes down three times, and each time a ring goes out. */
    private void rings(ServerLevel sl) {
        for (int k : BEATS) {
            if (ticks == k) {
                playSound(Sounds.GONG.get(), 6, Sounds.near(0.6f));
                playSound(SoundEvents.AMETHYST_BLOCK_RESONATE, 4, 0.6f);
                near(position(), 3.4).forEach(e -> strike(e, 1, 1.2, 0.5));
                waves.add(new Wave(tickCount, Conjured.make(sl, Conjured.Kind.TREMOR, position().add(0, 0.06, 0), 0, null, 60, 1, null).painted(GOLD, WHITE, 2), new HashSet<>()));
            }
        }
        if (ticks >= RINGS) {
            rest = 20;
            begin(Move.IDLE);
        }
    }

    private void wave(Wave w) {
        double r = 2 + (tickCount - w.from()) * 0.55;
        if (w.ring().isRemoved() || r > REACH) {
            return;
        }
        w.ring().setTall((float) r);
        for (LivingEntity e : near(w.ring().position(), r + 1)) {
            double far = e.position().subtract(w.ring().position()).horizontalDistance();
            if (Math.abs(far - r) < 0.7 && e.getY() < middle.y + 0.45 && w.hit().add(e.getUUID())) {
                strike(e, 0.8f, 0.7, 0.5);
            }
        }
    }

    /** Everything goes quiet except in three places. Be in one of them. */
    private void silence(ServerLevel sl) {
        if (ticks == 1) {
            safe.clear();
            double a = random.nextDouble() * Math.PI * 2;
            for (int k = 0; k < 3; k++) {
                Vec3 at = middle.add(Math.cos(a + k * Math.PI * 2 / 3) * 9.5, 0, Math.sin(a + k * Math.PI * 2 / 3) * 9.5);
                safe.add(at);
                Conjured.make(sl, Conjured.Kind.MARK, at, 0, null, SILENCE_HIT, 2.6f, null).painted(GOLD, WHITE, 0);
            }
            say("entity.ssbleach.toi.silence");
            playSound(Sounds.CERO_CHARGE.get(), 5, Sounds.near(1.3f));
        }
        if (ticks < SILENCE_HIT) {
            for (Vec3 at : safe) {
                sl.sendParticles(Spark.glow(GOLD, 1.8f), at.x, at.y + 0.2 + random.nextDouble() * 3, at.z, 2, 0.9, 0.4, 0.9, 0.01);
            }
            for (int i = 0; i < 6; i++) { // and the dark comes in from the walls
                double b = random.nextDouble() * Math.PI * 2, r = 20 * (1 - ticks / (double) SILENCE_HIT) + 1.5;
                sl.sendParticles(Spark.glow(NIGHT, 3.4f), middle.x + Math.cos(b) * r, middle.y + 0.6 + random.nextDouble() * 2, middle.z + Math.sin(b) * r, 1, 0.2, 0.3, 0.2, 0);
            }
        }
        if (ticks == SILENCE_HIT) {
            playSound(Sounds.CERO.get(), 5, Sounds.near(0.7f));
            Conjured.make(sl, Conjured.Kind.RIPPLE, middle.add(0, 0.1, 0), 0, null, 16, 20, null).painted(NIGHT, WHITE, 1);
            for (LivingEntity e : near(middle, REACH)) {
                if (safe.stream().noneMatch(s -> e.position().subtract(s).horizontalDistance() < 2.9) && strike(e, 1.6f, 0.3, 0.2) && e instanceof ServerPlayer p) {
                    PlayerSoulApi.setEssence(p, PlayerSoulApi.essence(p) * 0.75f);
                }
            }
        }
        if (ticks >= SILENCE) {
            rest = 16;
            begin(Move.IDLE);
        }
    }

    /** It takes the thing you do most, and holds it out where you can see it. */
    private void take(ServerLevel sl) {
        ServerPlayer p = robbed;
        if (p == null || !p.isAlive() || p.level() != level()) {
            begin(Move.IDLE);
            return;
        }
        if (ticks < TAKE_AT) {
            face(p.position(), 9);
            if (ticks == 1) {
                playSound(SoundEvents.EVOKER_PREPARE_SUMMON, 4, 0.7f);
            }
            for (int i = 0; i < 3; i++) { // a thread of light, from you to it
                Vec3 at = p.getEyePosition().lerp(heart(), random.nextDouble());
                sl.sendParticles(Spark.glow(GOLD, 1.3f), at.x, at.y, at.z, 1, 0.1, 0.1, 0.1, 0);
            }
            return;
        }
        if (ticks == TAKE_AT) {
            ResourceLocation what = Voice.favourite(p);
            if (what == null) {
                p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, KEEPS, 1), this);
                p.sendSystemMessage(Component.translatable("entity.ssbleach.toi.takes_strength").withStyle(ChatFormatting.GOLD));
            } else {
                Voice.take(p, what, KEEPS);
                p.sendSystemMessage(Component.translatable("entity.ssbleach.toi.takes", Voice.name(what)).withStyle(ChatFormatting.GOLD));
            }
            Vec3 at = position().add(forward().scale(3.9)).add(0, 0.5, 0);
            held = getHealth();
            orb = Conjured.make(sl, Conjured.Kind.ORB, at.add(0, 1, 0), 0, this, TAKE, 0.95f, k -> isAlive() && state() == Move.TAKE).painted(GOLD, WHITE, 1);
            box = Conjured.make(sl, Conjured.Kind.WEAK, at, 0, this, TAKE, 2, k -> isAlive() && state() == Move.TAKE);
            playSound(SoundEvents.ENCHANTMENT_TABLE_USE, 4, 0.6f);
            return;
        }
        if (ticks % 4 == 0 && box != null) {
            sl.sendParticles(Spark.glow(WHITE, 1.4f), box.getX(), box.getY() + 1, box.getZ(), 3, 0.5, 0.5, 0.5, 0.03);
        }
        if (held - getHealth() >= getMaxHealth() * ORB) {
            playSound(SoundEvents.GLASS_BREAK, 4, 0.6f);
            if (box != null) {
                sl.sendParticles(Spark.glow(GOLD, 3), box.getX(), box.getY() + 1, box.getZ(), 40, 0.6, 0.6, 0.6, 0.2);
            }
            Voice.giveBack(p);
            p.removeEffect(MobEffects.WEAKNESS);
            say("entity.ssbleach.toi.broken");
            begin(Move.DOWN);
        } else if (ticks >= TAKE) { // it keeps it, and uses it
            say("entity.ssbleach.toi.kept");
            rest = 0;
            last = Move.LINE;
            begin(Move.VOLLEY);
        }
    }

    /** Small lights that come after you. They're slow to turn. */
    private void volley(ServerLevel sl, LivingEntity t) {
        if (t != null) {
            face(t.position(), 6);
        }
        int each = second ? 6 : 9;
        if (ticks >= 14 && ticks < 58 && ticks % each == 0) {
            List<LivingEntity> all = near(middle, REACH);
            LivingEntity e = all.isEmpty() ? t : all.get(random.nextInt(all.size()));
            if (e != null) {
                float a = (random.nextFloat() - 0.5f) * 2.4f;
                Vec3 from = heart().add(forward().yRot(a).scale(1.8)).add(0, random.nextDouble() * 1.6, 0);
                Vec3[] way = {forward().yRot(a).add(0, 0.25, 0).normalize()};
                playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 3, 0.8f + random.nextFloat() * 0.5f);
                Conjured.make(sl, Conjured.Kind.ORB, from, 0, this, 70, 0.34f, k -> {
                    way[0] = turn(way[0], e.getBoundingBox().getCenter().subtract(k.position()).normalize(), k.tickCount < 34 ? 7 : 0);
                    k.setDeltaMovement(way[0].scale(0.62));
                    boolean wall = !sl.getBlockState(k.blockPosition()).getCollisionShape(sl, k.blockPosition()).isEmpty();
                    LivingEntity hit = isAlive() && state() != Move.KNEEL ? sl.getEntitiesOfClass(LivingEntity.class, new AABB(k.position(), k.position()).inflate(0.4), this::fair).stream().findFirst().orElse(null) : null;
                    if (hit != null) {
                        hit.hurt(cero(), (float) getAttributeValue(Attributes.ATTACK_DAMAGE) * 0.55f);
                    }
                    if (hit != null || wall) {
                        sl.sendParticles(Spark.glow(GOLD, 1.6f), k.getX(), k.getY(), k.getZ(), 12, 0.15, 0.15, 0.15, 0.1);
                    }
                    return hit == null && !wall;
                }).painted(GOLD, WHITE, 1);
            }
        }
        if (ticks >= VOLLEY) {
            rest = second ? 10 : 20;
            begin(Move.IDLE);
        }
    }

    // ---- the end

    private List<ServerPlayer> asked(ServerLevel sl) {
        return sl.players().stream().filter(p -> fighters.contains(p.getUUID()) && p.isAlive() && p.distanceToSqr(this) < 96 * 96).toList();
    }

    private void kneel(ServerLevel sl) {
        for (ServerPlayer p : asked(sl)) {
            if (ticks >= 40 && told.add(p.getUUID())) {
                p.sendSystemMessage(Component.translatable("entity.ssbleach.toi.asks").withStyle(ChatFormatting.GOLD));
                for (int k = 1; k <= ANSWERS; k++) {
                    String cmd = "/ssbleach answer " + k;
                    p.sendSystemMessage(Component.translatable("entity.ssbleach.toi.answer." + k).withStyle(s -> s.withColor(ChatFormatting.WHITE).withUnderlined(true)
                            .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, cmd)).withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.translatable("entity.ssbleach.toi.answer.hint")))));
                }
            }
        }
        if (ticks > 40) {
            List<ServerPlayer> all = asked(sl);
            // if they're all dead or gone it waits a while for somebody to come back
            boolean done = all.isEmpty() ? !answered.isEmpty() : all.stream().allMatch(p -> answered.containsKey(p.getUUID()));
            if (done || ticks > PATIENCE) {
                all.stream().filter(p -> !answered.containsKey(p.getUUID())).forEach(p -> reply(p, 0)); // saying nothing is an answer as well
                setHealth(0);
                super.die(damageSources().generic());
                begin(Move.DYING);
                Palace.beaten(sl);
            }
        }
    }

    /** A player clicked one of the answers. */
    public static boolean answer(ServerPlayer p, int n) {
        for (Toi t : p.level().getEntitiesOfClass(Toi.class, p.getBoundingBox().inflate(96), Toi::isAlive)) {
            if (t.state() == Move.KNEEL && t.ticks >= 40 && t.fighters.contains(p.getUUID()) && !t.answered.containsKey(p.getUUID())) {
                t.reply(p, n);
                return true;
            }
        }
        return false;
    }

    private void reply(ServerPlayer p, int n) {
        answered.put(p.getUUID(), n);
        p.sendSystemMessage(Component.translatable("entity.ssbleach.toi.reply." + n).withStyle(ChatFormatting.GOLD));
        Voice.forget(p);
        boolean first = !Realms.done(p, "toi");
        ShadowSlaveApi.grantMemory(p, Palace.MEMORY, 1);
        Realms.mark(p, "toi");
        Realms.kept(p).putInt("ssbleach_answer", n);
        if (first) {
            com.ssbleach.rematch.Rematches.glass(p, true);
        }
        p.sendSystemMessage(Component.translatable("entity.ssbleach.toi.beaten"));
        try {
            var id = SsBleach.id("toi/the_answer");
            LoreBooks.Book b = LoreBooks.get(id);
            if (b != null && !LoreBooks.hasSeen(p, id)) {
                give(p, LoreBooks.stack(b));
            }
        } catch (LinkageError changed) {
            SsBleach.LOG.warn("Shadow Slave's lore has changed: no book from Toi", changed);
        }
    }

    private static void give(ServerPlayer p, ItemStack s) {
        if (!p.getInventory().add(s)) {
            p.drop(s, false);
        }
    }

    private void say(String key) {
        if (level() instanceof ServerLevel sl) {
            sl.players().stream().filter(p -> p.distanceToSqr(this) < 80 * 80).forEach(p -> p.displayClientMessage(Component.translatable(key), true));
        }
    }

    @Override
    public boolean isInvulnerableTo(DamageSource s) {
        if (s.is(DamageTypes.GENERIC_KILL)) {
            return false;
        }
        return s.is(DamageTypes.IN_WALL) || s.is(DamageTypes.FALL) || state() == Move.ARRIVE || state() == Move.KNEEL || state() == Move.DYING || super.isInvulnerableTo(s);
    }

    @Override
    public boolean hurt(DamageSource s, float amount) {
        float k = s.is(DamageTypes.GENERIC_KILL) ? 1 : state() == Move.DOWN ? OPEN : state() == Move.TAKE && ticks >= TAKE_AT ? SHIELD : ROBE;
        return super.hurt(s, amount * k * Might.felt(this, s, Might.TOI));
    }

    @Override
    protected void actuallyHurt(DamageSource s, float amount) {
        super.actuallyHurt(s, amount);
        if (s.getEntity() instanceof ServerPlayer p) {
            fighters.add(p.getUUID());
        }
    }

    @Override
    public ServerBossEvent bossBar() {
        return bar;
    }

    @Override
    public void die(DamageSource s) {
        if (level() instanceof ServerLevel sl && !s.is(DamageTypes.GENERIC_KILL) && !s.is(DamageTypes.FELL_OUT_OF_WORLD)) {
            setHealth(1);
            fighters.forEach(id -> {
                if (sl.getPlayerByUUID(id) instanceof ServerPlayer p) {
                    Voice.giveBack(p);
                    p.removeEffect(MobEffects.WEAKNESS);
                }
            });
            playSound(Sounds.GONG.get(), 5, Sounds.near(0.6f));
            say("entity.ssbleach.toi.kneels");
            begin(Move.KNEEL);
            com.ssbleach.rematch.Rematches.beaten(this);
            return;
        }
        super.die(s);
        begin(Move.DYING);
    }

    @Override
    protected void tickDeath() {
        deathTime++;
        if (level() instanceof ServerLevel sl) {
            Vec3 at = position().add(0, 1 + deathTime * 0.03, 0);
            sl.sendParticles(Spark.glow(deathTime % 2 == 0 ? GOLD : WHITE, 2.6f), at.x, at.y, at.z, 5, 0.9, 1.1, 0.9, 0.05);
            if (deathTime % 26 == 0) {
                playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 4, 0.5f + deathTime * 0.008f);
            }
            if (deathTime >= DYING && !isRemoved()) {
                sl.sendParticles(Spark.glow(WHITE, 5), getX(), getY() + 3, getZ(), 120, 2, 3, 2, 0.25);
                playSound(SoundEvents.BEACON_ACTIVATE, 5, 1.4f);
                remove(RemovalReason.KILLED);
            }
        }
    }

    @Override
    public void remove(RemovalReason why) {
        waves.forEach(w -> w.ring().discard());
        for (Conjured c : new Conjured[] {orb, box}) {
            if (c != null) {
                c.discard();
            }
        }
        super.remove(why);
    }

    @Override
    public void startSeenByPlayer(ServerPlayer p) {
        super.startSeenByPlayer(p);
        bar.addPlayer(p);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer p) {
        super.stopSeenByPlayer(p);
        bar.removePlayer(p);
    }

    @Override
    public boolean canChangeDimensions() {
        return false;
    }

    @Override
    protected float getSoundVolume() {
        return 2.5f;
    }

    @Override
    public float getVoicePitch() {
        return 0.7f;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.AMETHYST_BLOCK_RESONATE;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource s) {
        return SoundEvents.AMETHYST_CLUSTER_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.AMETHYST_CLUSTER_BREAK;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag t) {
        super.addAdditionalSaveData(t);
        t.putBoolean("second", second);
        if (middle != null) {
            t.putDouble("midX", middle.x);
            t.putDouble("midY", middle.y);
            t.putDouble("midZ", middle.z);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag t) {
        super.readAdditionalSaveData(t);
        second = t.getBoolean("second");
        if (t.contains("midX")) {
            middle = new Vec3(t.getDouble("midX"), t.getDouble("midY"), t.getDouble("midZ"));
        }
        setNoGravity(true);
    }
}
