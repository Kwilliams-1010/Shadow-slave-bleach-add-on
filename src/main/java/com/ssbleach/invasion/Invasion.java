package com.ssbleach.invasion;

import com.ssbleach.SsBleach;
import com.ssbleach.fx.Conjured;
import com.ssbleach.fx.Sounds;
import com.ssbleach.fx.Spark;
import com.ssbleach.hollow.ModEntities;
import com.ssbleach.squad.Missions;
import com.ssbleach.squad.Squads;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** The sky opens over somebody, and it doesn't shut again until everything that came out of it is gone. */
final class Invasion {
    /** What comes through. The last two wait until whoever it's for can take it. */
    enum Kind {
        /** Small ones, and no end of them. */
        FLOOD(1),
        /** From above. */
        WINGS(1),
        /** Fewer, and they've picked somebody. */
        HUNT(2),
        /** The tall ones walk. */
        MARCH(3);

        final int least;

        Kind(int least) {
            this.least = least;
        }

        String key() {
            return K + name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    static final String K = "invasion.ssbleach.";
    static final int WARNING = 600, PAUSE = 100, FAR = 72, ALONE = 600, LONGEST = 14400, UP = 25, LEADERS = 10, CALLS = 240, MOST = 18;
    /** What a fall doesn't hurt. */
    static final String FALLS = "ssbleach_from_above";

    final ServerLevel w;
    final Vec3 at;
    final Kind kind;
    final int tier, waves, name;
    final UUID owner;
    private final ServerPlayer first;
    final List<Mob> foes = new ArrayList<>();
    final ServerBossEvent bar;
    /** Who was there, and for how many of the waves. */
    final Map<UUID, Integer> stood = new HashMap<>();
    private Conjured rift;
    private Mob leader;
    int age, wave, rest, empty, sent, since;

    Invasion(ServerPlayer sp, Kind kind, int tier, Vec3 at, int warning) {
        this.w = sp.serverLevel();
        this.owner = sp.getUUID();
        this.first = sp;
        this.kind = kind;
        this.tier = Mth.clamp(tier, 1, 4);
        this.at = at;
        this.waves = 3 + (this.tier + 1) / 2;
        this.name = w.random.nextInt(LEADERS);
        this.rest = warning;
        this.bar = new ServerBossEvent(Component.translatable(K + "soon"), BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.PROGRESS);
    }

    List<ServerPlayer> here() {
        return w.players().stream().filter(p -> p.isAlive() && !p.isSpectator() && p.position().multiply(1, 0, 1).distanceToSqr(at.multiply(1, 0, 1)) < FAR * FAR).toList();
    }

    boolean near(Vec3 p, double r) {
        return p.multiply(1, 0, 1).distanceToSqr(at.multiply(1, 0, 1)) < r * r;
    }

    Vec3 sky() {
        return at.add(0, UP, 0);
    }

    void begin() {
        rift = Conjured.make(w, Conjured.Kind.RIFT, sky(), 0, null, LONGEST + 2000, 3, null).painted(0x8E4CFF, 0xF2E2FF, 0);
        for (ServerPlayer p : here()) {
            p.connection.send(new ClientboundSetSubtitleTextPacket(Component.translatable(kind.key()).withStyle(ChatFormatting.GRAY)));
            p.connection.send(new ClientboundSetTitleTextPacket(Component.translatable(K + "opens").withStyle(s -> s.withColor(0xB98CFF))));
            p.sendSystemMessage(Component.translatable(K + "warning", rest / 20).withStyle(ChatFormatting.LIGHT_PURPLE));
            p.playNotifySound(Sounds.ALARM.get(), SoundSource.PLAYERS, 1, 1);
        }
        w.playSound(null, sky().x, sky().y, sky().z, Sounds.TEAR.get(), SoundSource.HOSTILE, 4, 0.6f);
    }

    /** Everything goes back where it came from. */
    void over() {
        bar.removeAllPlayers();
        for (Mob f : foes) {
            if (f.isAlive()) {
                w.sendParticles(Spark.glow(0x14121C, 2.4f), f.getX(), f.getY(0.5), f.getZ(), 20, 0.5, 0.6, 0.5, 0.05);
                f.discard();
            }
        }
        foes.clear();
        if (rift != null) {
            rift.finish(34);
            w.playSound(null, sky().x, sky().y, sky().z, Sounds.TEAR.get(), SoundSource.HOSTILE, 3, 1.3f);
        }
    }

    // ---- what comes

    private static void times(Mob e, Attribute what, float by) {
        var a = e.getAttribute(what);
        if (a != null) {
            a.setBaseValue(Math.min(1024, a.getBaseValue() * by));
        }
    }

    /** Somewhere on the ground round about, where something this big can stand. */
    private Vec3 spot(EntityType<?> type, double least, double most) {
        RandomSource r = w.random;
        Vec3 q = at;
        for (int i = 0; i < 16; i++) {
            double a = r.nextDouble() * Math.PI * 2, d = least + r.nextDouble() * (most - least);
            BlockPos b = w.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BlockPos.containing(at.add(Math.cos(a) * d, 0, Math.sin(a) * d)));
            q = Vec3.atBottomCenterOf(b);
            if (Math.abs(q.y - at.y) < 10 && w.getFluidState(b.below()).isEmpty() && w.noCollision(type.getDimensions().makeBoundingBox(q))) {
                return q;
            }
        }
        return q;
    }

    private Mob send(EntityType<? extends Mob> type, float health, float hits, boolean leads) {
        boolean tall = type == ModEntities.MENOS_GRANDE.get();
        Vec3 p = tall ? spot(type, 19, 27) : spot(type, 6, 14);
        Mob e = type.create(w);
        if (e == null) {
            return null;
        }
        double up = tall || !w.canSeeSky(BlockPos.containing(p).above()) ? 0 : 5;
        e.moveTo(p.x, p.y + up, p.z, (float) Math.toDegrees(Math.atan2(-(at.x - p.x), at.z - p.z)), 0);
        e.finalizeSpawn(w, w.getCurrentDifficultyAt(e.blockPosition()), MobSpawnType.EVENT, null, null);
        times(e, Attributes.MAX_HEALTH, health);
        times(e, Attributes.ATTACK_DAMAGE, hits);
        times(e, Attributes.FOLLOW_RANGE, 2);
        e.setHealth(e.getMaxHealth());
        e.setPersistenceRequired();
        e.getPersistentData().putBoolean(FALLS, true);
        if (leads) {
            e.setCustomName(Component.translatable(K + "leader." + name).withStyle(s -> s.withColor(0xC79BFF)));
            e.setCustomNameVisible(true);
            e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 1_000_000, 0, false, false));
            leader = e;
        }
        w.addFreshEntity(e);
        foes.add(e);
        List<ServerPlayer> who = targets();
        if (!who.isEmpty()) {
            e.setTarget(who.get(w.random.nextInt(who.size())));
        }
        Conjured.streak(w, sky().add(0, -1, 0), p.add(0, up, 0), 0x8E4CFF, 0xF2E2FF);
        Conjured.make(w, Conjured.Kind.RIPPLE, p.add(0, 0.1, 0), 0, null, 16, leads || tall ? 5 : 2.2f, null).painted(0x6A3CBC, 0xFFFFFF, 1);
        w.sendParticles(Spark.glow(0x14121C, 3), p.x, p.y + up + 1, p.z, 22, 0.4, 0.8, 0.4, 0.02);
        w.sendParticles(Spark.glow(0x9A6CFF, 1.8f), p.x, p.y + up + 1, p.z, 12, 0.4, 0.8, 0.4, 0.06);
        return e;
    }

    private List<ServerPlayer> targets() {
        return here().stream().filter(p -> !p.isCreative()).toList();
    }

    private void send(int n, EntityType<? extends Mob> type, float health, float hits) {
        for (int i = 0; i < n && foes.size() < MOST; i++) {
            send(type, health, hits, false);
        }
    }

    private float health() {
        return 1.2f * (1 + 0.5f * (tier - 1));
    }

    private float hits() {
        return 1 + 0.2f * (tier - 1);
    }

    private void wave() {
        wave++;
        since = age;
        List<ServerPlayer> here = here();
        here.forEach(p -> stood.merge(p.getUUID(), 1, Integer::sum));
        int more = Mth.clamp(here.size() - 1, 0, 4);
        boolean last = wave == waves;
        float health = health(), hits = hits(), big = 0.55f + 0.22f * tier, strong = 0.75f + 0.1f * tier;
        if (last) { // first, so that there's always room for it
            float much = 1 + 0.4f * more;
            switch (kind) {
                case WINGS -> send(ModEntities.WINGED_HOLLOW.get(), health * 6 * much, hits * 1.7f, true);
                case MARCH -> send(ModEntities.MENOS_GRANDE.get(), big * 1.5f * much, strong * 1.1f, true);
                case HUNT -> send(ModEntities.ADJUCHAS.get(), big * 1.9f * much, strong * 1.2f, true);
                default -> {
                    if (tier == 1) {
                        send(ModEntities.LESSER_HOLLOW.get(), health * 7 * much, 1.8f, true);
                    } else {
                        send(ModEntities.ADJUCHAS.get(), big * 1.6f * much, strong, true);
                    }
                }
            }
        }
        switch (kind) {
            case FLOOD -> {
                send(5 + 2 * wave + 2 * more - (last ? 5 : 0), ModEntities.LESSER_HOLLOW.get(), health * 0.8f, hits * 0.9f);
                send(wave / 2, ModEntities.WINGED_HOLLOW.get(), health, hits);
            }
            case WINGS -> {
                send(3 + wave + more - (last ? 2 : 0), ModEntities.WINGED_HOLLOW.get(), health, hits);
                send(2 + more, ModEntities.LESSER_HOLLOW.get(), health, hits);
            }
            case HUNT -> {
                send((wave + 1) / 2 + more / 2 - (last ? 1 : 0), ModEntities.ADJUCHAS.get(), big, strong);
                send(2 + wave + more, ModEntities.LESSER_HOLLOW.get(), health, hits);
            }
            case MARCH -> {
                send(last ? 1 : wave / 2, ModEntities.MENOS_GRANDE.get(), big * 0.8f, strong);
                send(3 + wave + more, ModEntities.LESSER_HOLLOW.get(), health, hits);
            }
        }
        if (tier == 4 && wave > 1) {
            send(2, ModEntities.COUNTSWORN.get(), 1, 1);
        }
        sent = foes.size();
        for (ServerPlayer p : here) {
            p.displayClientMessage((last && leader != null ? Component.translatable(K + "leads", leader.getCustomName()) : Component.translatable(K + "wave", wave, waves)).withStyle(ChatFormatting.LIGHT_PURPLE), true);
        }
        w.playSound(null, at.x, at.y + 8, at.z, Sounds.TEAR.get(), SoundSource.HOSTILE, 2.4f, Sounds.near(0.9f));
        w.playSound(null, at.x, at.y + 4, at.z, Sounds.HOLLOW_ROAR.get(), SoundSource.HOSTILE, last ? 2.6f : 1.4f, last ? 0.7f : 1);
    }

    // ---- one tick of it

    /** @return false once it's over */
    boolean go() {
        age++;
        if (rift != null && age <= 60) {
            rift.setSize(3 + 11 * age / 60f);
        }
        if (age % 10 == 1) {
            List<ServerPlayer> here = here();
            bar.getPlayers().stream().filter(p -> !here.contains(p)).toList().forEach(bar::removePlayer);
            here.forEach(bar::addPlayer);
            empty = here.isEmpty() ? empty + 10 : 0;
        }
        if (empty > ALONE || age > LONGEST) {
            return lose();
        }
        foes.removeIf(e -> !e.isAlive());
        if (wave == 0) {
            bar.setProgress(1 - Mth.clamp(rest / (float) WARNING, 0, 1));
            if (rest % 100 == 0 && rest > 0 && age > 5) {
                w.playSound(null, sky().x, sky().y, sky().z, Sounds.HEARTBEAT.get(), SoundSource.HOSTILE, 3, 0.6f);
            }
        } else {
            bar.setName(leader != null && leader.isAlive() ? Component.translatable(K + "bar.leader", leader.getCustomName()) : Component.translatable(K + "bar", Component.translatable(kind.key()), wave, waves));
            bar.setProgress(leader != null && leader.isAlive() ? Mth.clamp(leader.getHealth() / leader.getMaxHealth(), 0, 1) : sent == 0 ? 0 : Mth.clamp(foes.size() / (float) sent, 0, 1));
        }
        if (age % 20 == 0) {
            tend();
        }
        if (!foes.isEmpty()) {
            rest = PAUSE;
            if (leader != null && leader.isAlive() && (age - since) % CALLS == CALLS - 1 && foes.size() < MOST - 4) { // as long as it can call, they come
                w.playSound(null, leader.blockPosition(), Sounds.HOLLOW_ROAR.get(), SoundSource.HOSTILE, 2, 0.8f);
                send(2 + tier / 3, kind == Kind.WINGS ? ModEntities.WINGED_HOLLOW.get() : ModEntities.LESSER_HOLLOW.get(), health() * 0.8f, hits());
                here().forEach(p -> p.displayClientMessage(Component.translatable(K + "calls", leader.getCustomName()).withStyle(ChatFormatting.LIGHT_PURPLE), true));
            }
            return true;
        }
        if (wave >= waves) {
            return win();
        }
        if (--rest <= 0) {
            wave();
        }
        return true;
    }

    /** They don't get lost, and nobody has to go looking for the last of them. */
    private void tend() {
        List<ServerPlayer> who = targets();
        boolean late = age - since > 700;
        for (Mob e : foes) {
            ServerPlayer close = who.stream().min(java.util.Comparator.comparingDouble(p -> p.distanceToSqr(e))).orElse(null);
            boolean lost = !near(e.position(), 50) || e.getY() < w.getMinBuildHeight() + 2 || late && age % 200 == 0 && close != null && close.distanceTo(e) > 18;
            if (lost) {
                Vec3 p = spot(e.getType(), 4, 12);
                e.moveTo(p.x, p.y + 0.2, p.z, e.getYRot(), 0);
                e.resetFallDistance();
            }
            if (e.getTarget() == null || !e.getTarget().isAlive()) {
                e.setTarget(close);
            }
            if (late || foes.size() <= 2 && age - since > 300) {
                e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 60, 0, false, false));
            }
        }
    }

    // ---- how it ends

    private boolean win() {
        List<ServerPlayer> all = new ArrayList<>(w.players());
        if (!first.isRemoved() && first.level() == w && !all.contains(first)) {
            all.add(first);
        }
        for (ServerPlayer p : all) {
            int waited = stood.getOrDefault(p.getUUID(), 0);
            if (!p.isSpectator() && (p.getUUID().equals(owner) || waited * 2 >= waves) && near(p.position(), FAR * 2)) {
                pay(p);
            }
        }
        return false;
    }

    private void pay(ServerPlayer p) {
        int shards = 5 + 4 * tier, dust = 6 + 4 * tier, splinters = 1 + tier / 2 + (p.getRandom().nextInt(3) == 0 ? 1 : 0);
        Squads.give(p, com.ssbleach.item.ModItems.MASK_SHARD.get(), shards);
        Squads.give(p, com.ssbleach.item.ModItems.REISHI_DUST.get(), dust);
        Squads.give(p, com.ssbleach.item.ModItems.RIFT_SPLINTER.get(), splinters);
        com.ssbleach.kin.Evolution.found(p, 1 + tier / 3);
        p.giveExperiencePoints(60 + 60 * tier);
        p.connection.send(new ClientboundSetSubtitleTextPacket(Component.translatable(K + "shut.sub").withStyle(ChatFormatting.GRAY)));
        p.connection.send(new ClientboundSetTitleTextPacket(Component.translatable(K + "shut").withStyle(s -> s.withColor(0xFFE2A8))));
        p.sendSystemMessage(Component.translatable(K + "paid", shards, dust, splinters).withStyle(ChatFormatting.GREEN));
        var more = Missions.find(tier, p.getRandom());
        if (more != null) {
            Squads.give(p, more, 1);
            p.sendSystemMessage(Component.translatable("squad.ssbleach.found", more.getDescription()).withStyle(ChatFormatting.GREEN));
        }
        p.playNotifySound(Sounds.MISSION_DONE.get(), SoundSource.PLAYERS, 1, 1);
        if (Squads.of(p) != null) {
            int h = 14 + 6 * tier;
            p.sendSystemMessage(Component.translatable(K + "honor", h).withStyle(ChatFormatting.GREEN));
            Squads.honour(p, h);
        }
        Invasions.won(p);
    }

    private boolean lose() {
        ServerPlayer p = w.getServer().getPlayerList().getPlayer(owner);
        if (p != null) {
            p.sendSystemMessage(Component.translatable(K + "lost").withStyle(ChatFormatting.RED));
        }
        return false;
    }
}
