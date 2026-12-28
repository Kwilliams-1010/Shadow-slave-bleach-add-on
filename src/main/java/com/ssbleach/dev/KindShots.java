package com.ssbleach.dev;

import com.mojang.blaze3d.platform.InputConstants;
import com.shadowslavemod.api.soul.PlayerSoulApi;
import com.shadowslavemod.soul.Rank;
import com.ssbleach.SsBleach;
import com.ssbleach.kin.Kin;
import com.ssbleach.kin.KinProbe;
import com.ssbleach.zanpakuto.Arts;
import com.ssbleach.zanpakuto.DevAccess;
import com.ssbleach.zanpakuto.Element;
import com.ssbleach.zanpakuto.Style;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

/** A real player uses everything a blade can do, on people who don't mind. Left out of the jar. */
final class KindShots {
    private static final AtomicInteger PENDING = new AtomicInteger();
    private static final List<Object[]> STEPS = new ArrayList<>();
    private static final List<LivingEntity> FOES = new ArrayList<>();
    private static final int[] ART = {22, 13, 8, 24, 5, 10, 8, 20}, WEAPON = {4, 5, 10, 6, 5, 6, 4, 8}, LAST = {44, 30, 25, 40, 29, 27, 34, 34};
    private static int at, waited;
    private static double y;
    private static float had, own;

    private KindShots() {
    }

    private static void server(int after, Consumer<ServerPlayer> what) {
        STEPS.add(new Object[] {after, what, null});
    }

    private static void client(int after, Consumer<Minecraft> what) {
        STEPS.add(new Object[] {after, null, what});
    }

    private static void shot(int after, String n) {
        client(after, mc -> ScreenShots.shot(mc, "k_" + n));
    }

    private static void say(String what, boolean ok, Object detail) {
        SsBleach.LOG.info("[real] {} {} - {}", ok ? "PASS" : "FAIL", what, detail);
    }

    /** Everybody back where they were, and well again. */
    private static void stage(ServerPlayer sp, int out) {
        sp.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.Entity.class, new AABB(sp.blockPosition()).inflate(60), e -> !(e instanceof ServerPlayer)).forEach(e -> e.discard());
        FOES.clear();
        var z = com.ssbleach.zanpakuto.ZanpakutoItem.of(sp.getMainHandItem());
        sp.connection.teleport(900.5, y, 900.5, 0, z != null && (z.element() == Element.MOON || z.style() == Style.FANG) ? 9 : 22);
        sp.setDeltaMovement(0, 0, 0);
        sp.removeAllEffects();
        sp.setHealth(sp.getMaxHealth() * 0.6f);
        PlayerSoulApi.setEssence(sp, 500);
        DevAccess.restArts(sp);
        DevAccess.release(sp, out);
        for (double[] p : new double[][] {{0, 6}, {-2.6, 7.5}, {2.6, 7.5}, {-3.6, 3.2}, {3.6, 3.2}}) {
            Husk h = EntityType.HUSK.create(sp.serverLevel());
            h.goalSelector.removeAllGoals(g -> true);
            h.targetSelector.removeAllGoals(g -> true);
            h.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
            h.setHealth(1000);
            h.setSilent(true);
            h.moveTo(900.5 + p[0], y, 900.5 + p[1], 180, 0);
            h.setYBodyRot(180);
            h.setYHeadRot(180);
            sp.serverLevel().addFreshEntity(h);
            FOES.add(h);
        }
        had = total();
        own = sp.getHealth();
    }

    private static void stage2(ServerPlayer sp) {
        sp.setItemInHand(InteractionHand.MAIN_HAND, DevAccess.bladeOf(sp, Element.ICE, Style.FANG, 0));
        stage(sp, 0);
        sp.setItemInHand(InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY);
    }

    private static float total() {
        float t = 0;
        for (LivingEntity e : FOES) {
            t += e.getHealth();
        }
        return t;
    }

    private static long struck() {
        return FOES.stream().filter(e -> e.getHealth() < 999.5f).count();
    }

    private static void aces() {
        server(1, sp -> {
            sp.serverLevel().setWeatherParameters(20000, 0, false, false);
            sp.serverLevel().setDayTime(3000);
            PlayerSoulApi.setRank(sp, Rank.SUPREME);
        });
        int[] blow = {56, 40, 34, 30, 32, 50, 54, 50};
        Kin[] kin = {Kin.HOLLOW, Kin.UNMASKED, Kin.WAKEFUL, Kin.KEEPSAKER, Kin.BEARER};
        int[] end = {34, 29, 36, 36, 50};
        String some = System.getProperty("ssbleach.part", "").substring(3);
        for (int i = 0; i < 13; i++) {
            if (!some.isEmpty() && !some.contains((char) ('a' + i) + "")) {
                continue;
            }
            boolean blade = i < 8;
            Kin k = blade ? Kin.REAPER : kin[i - 8];
            Element e = Element.values()[blade ? i : (i * 3) % 8];
            var m = com.ssbleach.zanpakuto.Manifest.values()[i % 4];
            String n = blade ? "true_" + e.name().toLowerCase(Locale.ROOT) : k.id();
            float[] v = new float[4];
            server(4, sp -> {
                com.ssbleach.combat.Ongoing.stop(sp, null);
                sp.removeAllEffects();
                KinProbe.become(sp, k);
                sp.setItemInHand(InteractionHand.MAIN_HAND, DevAccess.bladeFor(sp, e, m));
                stage(sp, 0);
                sp.setHealth(sp.getMaxHealth());
                DevAccess.aceRested(sp);
                DevAccess.restBankai(sp);
            });
            server(8, sp -> say(n + " can be used", com.ssbleach.zanpakuto.Ace.use(sp) && com.ssbleach.zanpakuto.Ace.on(sp), com.ssbleach.zanpakuto.Ace.title(sp).getString()));
            server(1, sp -> sp.swing(InteractionHand.MAIN_HAND, true));
            shot(21, n + "_a");
            server(1, sp -> sp.swing(InteractionHand.MAIN_HAND, true));
            server(38, sp -> {
                v[0] = had - total();
                say(n + (k == Kin.KEEPSAKER ? " slows them" : " hurts by itself"), k == Kin.KEEPSAKER ? FOES.get(0).hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN) : v[0] > 5, v[0]);
                if (k == Kin.KEEPSAKER) {
                    v[2] = sp.getHealth();
                    sp.invulnerableTime = 0;
                    sp.hurt(sp.damageSources().mobAttack(FOES.get(0)), 10);
                    say(n + " takes less", v[2] - sp.getHealth() < 5, v[2] - sp.getHealth());
                    sp.setHealth(sp.getMaxHealth());
                }
                if (k == Kin.WAKEFUL) {
                    say(n + " can fly", sp.getAbilities().mayfly, "");
                }
                v[1] = total();
                say(n + " last blow goes", com.ssbleach.zanpakuto.Ace.use(sp), "");
            });
            boolean front = k == Kin.HOLLOW;
            client(1, mc -> mc.options.setCameraType(front ? CameraType.THIRD_PERSON_FRONT : CameraType.THIRD_PERSON_BACK));
            shot(blade ? blow[i] : end[i - 8], n + "_b");
            client(1, mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
            server(60, sp -> {
                say(n + " last blow hurts", v[1] - total() > 100, v[1] - total() + " on " + struck());
                say(n + " is over, and they're tired", !com.ssbleach.zanpakuto.Ace.on(sp) && !com.ssbleach.zanpakuto.Release.inBankai(sp) && !sp.getAbilities().mayfly && sp.hasEffect(net.minecraft.world.effect.MobEffects.WEAKNESS) && DevAccess.released(sp.getMainHandItem()) < 2, "");
                say(n + " can't be used again yet", !com.ssbleach.zanpakuto.Ace.use(sp), PlayerSoulApi.cooldown(sp, com.ssbleach.zanpakuto.Ace.ACE));
            });
        }
        server(2, sp -> { // cornered
            KinProbe.become(sp, Kin.REAPER);
            sp.setItemInHand(InteractionHand.MAIN_HAND, DevAccess.bladeFor(sp, Element.FLAME, com.ssbleach.zanpakuto.Manifest.GROUND));
            stage(sp, 0);
            DevAccess.aceRested(sp);
            sp.setHealth(sp.getMaxHealth() * 0.2f);
            PlayerSoulApi.setEssence(sp, 0);
        });
        server(4, sp -> say("cornered, it's free and brings them back", com.ssbleach.zanpakuto.Ace.use(sp) && sp.getHealth() >= sp.getMaxHealth() * 0.49f, sp.getHealth() + " of " + sp.getMaxHealth()));
        server(20, sp -> com.ssbleach.combat.Ongoing.stop(sp, null));
        server(5, sp -> com.ssbleach.zanpakuto.Scenes.want(sp, true));
        for (Kin k : new Kin[] {Kin.REAPER, Kin.HOLLOW, Kin.KEEPSAKER, Kin.WAKEFUL}) {
            server(4, sp -> {
                com.ssbleach.combat.Ongoing.stop(sp, null);
                sp.removeAllEffects();
                KinProbe.become(sp, k);
                sp.setItemInHand(InteractionHand.MAIN_HAND, DevAccess.bladeFor(sp, Element.values()[k.ordinal() + 1], com.ssbleach.zanpakuto.Manifest.CROWN));
                stage(sp, 0);
                DevAccess.aceRested(sp);
            });
            int l = com.ssbleach.zanpakuto.Rarity.AGELESS.scene;
            film("ace_" + k.id(), l, sp -> say(k + " goes, with a scene", com.ssbleach.zanpakuto.Ace.use(sp) && com.ssbleach.zanpakuto.Scenes.in(sp), ""));
            server(1, sp -> com.ssbleach.combat.Ongoing.stop(sp, null));
        }
        for (Kin k : new Kin[] {Kin.REAPER, Kin.BEARER, Kin.UNMASKED, Kin.WAKEFUL, Kin.KEEPSAKER, Kin.HOLLOW}) {
            server(6, sp -> {
                KinProbe.become(sp, k);
                com.ssbleach.kin.Kindred.open(sp);
            });
            shot(14, "sheet_" + k.id());
            client(2, mc -> mc.setScreen(null));
        }
        server(1, sp -> com.ssbleach.zanpakuto.Scenes.want(sp, false));
    }

    private static void plan() {
        server(40, sp -> {
            sp.server.overworld().getChunk(900 >> 4, 900 >> 4);
            sp.setGameMode(GameType.SPECTATOR);
            y = sp.server.overworld().getHeight(Heightmap.Types.MOTION_BLOCKING, 900, 900);
            sp.teleportTo(sp.server.overworld(), 900.5, y, 900.5, 0, 0);
            sp.server.overworld().setDayTime(3000);
            sp.server.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_DOMOBSPAWNING).set(false, sp.server);
            sp.getInventory().clearContent();
            PlayerSoulApi.setRank(sp, Rank.TRANSCENDENT);
            com.ssbleach.realm.Ladder.grant(sp, 7);
            com.ssbleach.zanpakuto.Scenes.want(sp, false);
            sp.serverLevel().setDayTime(13400);
            KinProbe.become(sp, Kin.REAPER);
        });
        server(100, sp -> sp.setGameMode(GameType.SURVIVAL));
        client(5, mc -> {
            mc.setScreen(null);
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            mc.options.fov().set(80);
            mc.options.hideGui = true;
        });
        server(5, sp -> {
            sp.setItemInHand(InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY);
            stage2(sp);
            FOES.get(0).hurt(sp.damageSources().playerAttack(sp), 50);
            SsBleach.LOG.info("[real] with no blade, 50 damage gives back {} of {}", sp.getHealth() - own, had - total());
        });
        String only = System.getProperty("ssbleach.part", "");
        if (only.startsWith("ace")) {
            aces();
            client(10, Minecraft::stop);
            return;
        }
        Style[] news = {Style.LASH, Style.SWARM, Style.ECHO, Style.FALL};
        int[] look = {3, 7, 11, 17}, art = {6, 9, 9, 40, 14, 9, 11, 9};
        if (!only.equals("films")) {
        for (int i = 0; i < 8; i++) {
            Style s = news[i / 2];
            int arm = i % 2, k = i;
            Element e = Element.values()[(i * 3 + 1) % 8];
            String n = s.name().toLowerCase(Locale.ROOT) + "_" + arm;
            server(1, sp -> {
                sp.setItemInHand(InteractionHand.MAIN_HAND, DevAccess.bladeOf(sp, e, s, arm));
                stage(sp, arm == 0 ? 0 : 2);
            });
            server(1, sp -> {
                if (s == Style.ECHO || s == Style.SWARM) {
                    FOES.get(1).moveTo(898.7, y, 902.4, 180, 0);
                }
            });
            server(12, sp -> say(n + " Shikai goes" + (arm == 0 ? "" : ", in Bankai"), DevAccess.use(sp), e));
            shot(look[i / 2], n + "_shikai");
            server(56, sp -> say(n + " Shikai hurts", had - total() > 5, had - total() + " on " + struck() + ", at " + sp.position()));
            server(1, sp -> {
                stage(sp, 1);
                if (s == Style.SWARM) {
                    FOES.get(1).moveTo(898.7, y, 902.4, 180, 0);
                }
            });
            server(12, sp -> say(n + " art goes", Arts.use(sp, true), ""));
            if (n.equals("echo_0")) {
                float[] f = new float[2];
                server(20, sp -> {
                    FOES.get(0).moveTo(900.5, y, 902.6, 180, 0);
                    f[0] = FOES.get(0).getHealth();
                    sp.attack(FOES.get(0));
                    f[1] = FOES.get(0).getHealth();
                });
                server(10, sp -> say("a blow said twice", f[1] - FOES.get(0).getHealth() > 1, (f[0] - f[1]) + " then " + (f[1] - FOES.get(0).getHealth())));
            }
            shot(art[i], n + "_art");
            server(60, sp -> say(n + " art hurts", had - total() > 5, had - total() + " on " + struck() + ", at " + sp.position()));
        }
        com.ssbleach.zanpakuto.Manifest[] kinds = com.ssbleach.zanpakuto.Manifest.values();
        for (int i = 0; i < 32; i++) {
            Element e = Element.values()[i % 8];
            var m = kinds[i / 8];
            String n = m.name().toLowerCase(Locale.ROOT) + "_" + e.name().toLowerCase(Locale.ROOT);
            boolean seen = i % 8 % 4 == i / 8; // eight of them get a picture
            server(1, sp -> {
                sp.setItemInHand(InteractionHand.MAIN_HAND, DevAccess.bladeFor(sp, e, m));
                stage(sp, 0);
                DevAccess.restBankai(sp);
            });
            float[] calm = new float[1];
            server(10, sp -> {
                say(n + " opens", DevAccess.bankai(sp, com.ssbleach.zanpakuto.ZanpakutoItem.of(sp.getMainHandItem())) && com.ssbleach.zanpakuto.Release.inBankai(sp), "");
            });
            if (seen) {
                shot(8, n + "_a");
            }
            if (m == com.ssbleach.zanpakuto.Manifest.GIANT || m == com.ssbleach.zanpakuto.Manifest.HOST) {
                server(1, sp -> com.ssbleach.zanpakuto.Moves.use(sp, 0));
            }
            if (m == com.ssbleach.zanpakuto.Manifest.CROWN) {
                for (int k = 0; k < 4; k++) {
                    server(12, sp -> sp.swing(InteractionHand.MAIN_HAND, true));
                }
            }
            if (seen) {
                shot(m == com.ssbleach.zanpakuto.Manifest.GIANT ? 12 : 26, n + "_b");
            }
            server(seen ? 60 : 70, sp -> {
                say(n + " hurts", had - total() > 12, had - total() + " on " + struck() + ", self " + own + " -> " + sp.getHealth());
                DevAccess.release(sp, 0);
            });
            server(48, sp -> { // whatever was already on its way
                calm[0] = total();
            });
            server(e == Element.FLAME || e == Element.BLOOD ? 2 : 45, sp -> say(n + " stops with it", e == Element.FLAME || e == Element.BLOOD || calm[0] - total() < 8, calm[0] - total()));
        }
        }
        if (!only.equals("kinds")) {
        server(1, sp -> {
            stage(sp, 0);
            FOES.forEach(net.minecraft.world.entity.Entity::discard);
            sp.getInventory().clearContent();
            com.ssbleach.zanpakuto.Scenes.want(sp, true);
        });
        // what a blade shows, for each kind, when it's an ordinary one
        for (var m : com.ssbleach.zanpakuto.Manifest.values()) {
            film("blade_" + m.name().toLowerCase(Locale.ROOT), 60, sp -> {
                sp.setItemInHand(InteractionHand.MAIN_HAND, DevAccess.bladeFor(sp, Element.values()[m.ordinal() * 2 + 1], m));
                DevAccess.release(sp, 0);
                DevAccess.restBankai(sp);
                PlayerSoulApi.setEssence(sp, 500);
                DevAccess.bankai(sp, com.ssbleach.zanpakuto.ZanpakutoItem.of(sp.getMainHandItem()));
            });
        }
        film("first", 56, sp -> {
            sp.setItemInHand(InteractionHand.MAIN_HAND, DevAccess.bladeOf(sp, Element.WIND, Style.SWARM, 1));
            DevAccess.release(sp, 0);
            com.ssbleach.realm.Realms.kept(sp).getAllKeys().removeIf(k -> k.startsWith("met_"));
            PlayerSoulApi.setCooldown(sp, SsBleach.id("own_shikai"), 0);
            DevAccess.use(sp);
        });
        for (String who : new java.util.TreeSet<>(com.ssbleach.zanpakuto.Scenes.aspects())) {
            film("aspect_" + who, 76, sp -> {
                DevAccess.release(sp, 0);
                sp.getInventory().clearContent();
                if (who.equals("ichigo")) {
                    sp.setItemInHand(InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(com.ssbleach.item.ModItems.ZANGETSU.get()));
                }
                PlayerSoulApi.setAspect(sp, SsBleach.id(who));
                com.ssbleach.zanpakuto.Scenes.aspect(sp, who);
            });
        }
        for (String who : new java.util.TreeSet<>(com.ssbleach.zanpakuto.Scenes.bosses())) {
            film("boss_" + who, com.ssbleach.zanpakuto.Scenes.bossLength(who), sp -> {
                sp.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, sp.getBoundingBox().inflate(80)).forEach(net.minecraft.world.entity.Entity::discard);
                var m = (net.minecraft.world.entity.Mob) net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getValue(SsBleach.id(who)).create(sp.serverLevel());
                if (m instanceof com.ssbleach.hollow.GrandFisher) { // already out of the sand
                    var t = new net.minecraft.nbt.CompoundTag();
                    m.addAdditionalSaveData(t);
                    t.putBoolean("buried", false);
                    m.readAdditionalSaveData(t);
                }
                m.moveTo(900.5, y, 916.5, 180, 0);
                sp.serverLevel().addFreshEntity(m);
                say(who + " makes an entrance", DevAccess.enter(sp, m), "");
            });
        }
        }
        client(10, Minecraft::stop);
    }

    /** Three moments of a scene, and then nothing left of it. */
    private static void film(String n, int length, Consumer<ServerPlayer> begin) {
        server(6, sp -> {
            sp.connection.teleport(900.5, y, 900.5, 0, 0);
            sp.setHealth(sp.getMaxHealth());
            begin.accept(sp);
        });
        client(5, mc -> say(n + " is shown", com.ssbleach.client.SceneView.running(), ""));
        shot((int) (length * 0.30f), n + "_0");
        shot((int) (length * 0.34f), n + "_1");
        shot((int) (length * 0.18f), n + "_2");
        client((int) (length * 0.14f) + 24, mc -> say(n + " is over", !com.ssbleach.client.SceneView.running() && mc.getCameraEntity() == mc.player, ""));
    }

    @SuppressWarnings("unchecked")
    static void tick(Minecraft mc, int t) {
        if (STEPS.isEmpty()) {
            plan();
        }
        var server = mc.getSingleplayerServer();
        if (PENDING.get() > 0 || at >= STEPS.size()) {
            return;
        }
        Object[] s = STEPS.get(at);
        if (waited++ < (int) s[0]) {
            return;
        }
        waited = 0;
        at++;
        if (s[1] == null) {
            ((Consumer<Minecraft>) s[2]).accept(mc);
            return;
        }
        PENDING.incrementAndGet();
        server.execute(() -> {
            try {
                ((Consumer<ServerPlayer>) s[1]).accept(server.getPlayerList().getPlayers().get(0));
            } catch (Throwable x) {
                SsBleach.LOG.error("[real] FAIL the tour itself, step " + at, x);
            } finally {
                PENDING.decrementAndGet();
            }
        });
    }
}
