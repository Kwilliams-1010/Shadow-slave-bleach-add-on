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
final class ArtShots {
    private static final AtomicInteger PENDING = new AtomicInteger();
    private static final List<Object[]> STEPS = new ArrayList<>();
    private static final List<LivingEntity> FOES = new ArrayList<>();
    private static final int[] ART = {22, 13, 8, 24, 5, 10, 8, 20}, WEAPON = {4, 5, 10, 6, 5, 6, 4, 8}, LAST = {44, 30, 25, 40, 29, 27, 34, 34};
    private static int at, waited;
    private static double y;
    private static float had, own;

    private ArtShots() {
    }

    private static void server(int after, Consumer<ServerPlayer> what) {
        STEPS.add(new Object[] {after, what, null});
    }

    private static void client(int after, Consumer<Minecraft> what) {
        STEPS.add(new Object[] {after, null, what});
    }

    private static void shot(int after, String n) {
        client(after, mc -> ScreenShots.shot(mc, "a_" + n));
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
        for (Element e : Element.values()) {
            int i = e.ordinal();
            String n = e.name().toLowerCase(Locale.ROOT);
            Style s = Style.values()[i % 4];
            String wn = s.name().toLowerCase(Locale.ROOT) + "_" + i / 4;
            server(1, sp -> {
                sp.setItemInHand(InteractionHand.MAIN_HAND, DevAccess.bladeOf(sp, e, s, i / 4));
                stage(sp, 0);
                say(n + ": asleep, there are no arts", !Arts.use(sp, false), "");
                stage(sp, 1);
            });
            if (i == 0) { // the way a player would
                client(12, mc -> KeyMapping.click(InputConstants.Type.KEYSYM.getOrCreate(96)));
                server(4, sp -> say("the key reaches the blade", PlayerSoulApi.cooldown(sp, SsBleach.id("own_art")) > 0, PlayerSoulApi.cooldown(sp, SsBleach.id("own_art"))));
            } else {
                server(12, sp -> say(n + " art goes", Arts.use(sp, false), ""));
            }
            shot(ART[i], "art_" + n);
            server(84, sp -> say(n + " art hurts", had - total() > 5, had - total() + " on " + struck() + ", self " + own + " -> " + sp.getHealth()));
            server(1, sp -> stage(sp, 1));
            server(12, sp -> say(wn + " art goes", Arts.use(sp, true), ""));
            if (wn.equals("ward_0")) {
                server(6, sp -> {
                    float was = sp.getHealth();
                    sp.invulnerableTime = 0;
                    sp.hurt(sp.damageSources().mobAttack(FOES.get(0)), 20);
                    say("a closed gate holds, and answers", DevAccess.gated(sp) && was - sp.getHealth() < 5 && FOES.get(0).getHealth() < 1000, was + " -> " + sp.getHealth());
                });
            }
            shot(wn.equals("ward_1") ? 24 : WEAPON[i], "weapon_" + wn);
            server(90, sp -> say(wn + " art hurts", had - total() > 5, had - total() + " on " + struck() + ", back at " + sp.position()));
            server(1, sp -> {
                stage(sp, 1);
                DevAccess.fourth(sp, FOES.get(0));
            });
            shot(9, "fourth_" + n);
            server(10, sp -> say(n + " fourth hurts", had - total() > 2, had - total()));
            server(1, sp -> stage(sp, 2));
            server(12, sp -> say(n + " last act goes", DevAccess.last(sp), ""));
            shot(LAST[i], "last_" + n);
            server(95 - LAST[i], sp -> say(n + " last act hurts, and ends the Bankai", had - total() > 60 && DevAccess.released(sp.getMainHandItem()) == 0, had - total() + " on " + struck() + ", self " + own + " -> " + sp.getHealth() + ", " + DevAccess.released(sp.getMainHandItem())));
        }
        for (Object[] v : new Object[][] {{"bow", Kin.WAKEFUL, 26}, {"claw", Kin.HOLLOW, 5}}) {
            server(1, sp -> {
                sp.setItemInHand(InteractionHand.MAIN_HAND, DevAccess.bladeOf(sp, Element.MOON, Style.FANG, 0));
                KinProbe.become(sp, (Kin) v[1]);
                stage(sp, 1);
                if (v[1] == Kin.HOLLOW) {
                    FOES.get(0).moveTo(900.5, y, 903.4, 180, 0);
                }
            });
            server(30, sp -> say(v[0] + " art goes", Arts.use(sp, true), DevAccess.form(sp.getMainHandItem())));
            shot((int) v[2], "weapon_" + v[0]);
            server(50, sp -> say(v[0] + " art hurts", had - total() > 5, had - total() + " on " + struck()));
        }
        // four real cuts
        server(1, sp -> {
            KinProbe.become(sp, Kin.REAPER);
            sp.setItemInHand(InteractionHand.MAIN_HAND, DevAccess.bladeOf(sp, Element.SHADOW, Style.FANG, 0));
            stage(sp, 1);
            FOES.get(0).moveTo(900.5, y, 902.6, 180, 0);
        });
        float[] each = new float[5];
        for (int k = 0; k < 4; k++) {
            int c = k;
            server(28, sp -> {
                each[c] = FOES.get(0).getHealth();
                sp.attack(FOES.get(0));
            });
        }
        server(28, sp -> {
            each[4] = FOES.get(0).getHealth();
            float one = each[2] - each[3], four = each[3] - each[4];
            say("every fourth cut does more", four > one + 4, one + " then " + four);
        });
        client(1, mc -> {
            mc.options.hideGui = false;
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player));
        });
        client(10, Minecraft::stop);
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
