package com.ssbleach.dev;

import com.shadowslavemod.api.soul.PlayerSoulApi;
import com.shadowslavemod.soul.Rank;
import com.ssbleach.SsBleach;
import com.ssbleach.kin.Inside;
import com.ssbleach.kin.Kin;
import com.ssbleach.kin.KinProbe;
import com.ssbleach.kin.Kindred;
import com.ssbleach.kin.Within;
import com.ssbleach.zanpakuto.DevAccess;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** A real player goes into their own sword: wins as a Reaper, wins as a Hollow, loses, and walks out. Left out of the jar. */
final class WithinShots {
    private static final AtomicInteger PENDING = new AtomicInteger();
    private static final Set<Within.Move> TAKEN = EnumSet.noneOf(Within.Move.class);
    private static final Set<Within.Move> SHOT = EnumSet.noneOf(Within.Move.class);
    private static final List<Object[]> STEPS = new ArrayList<>();
    private static float lost;
    private static int at, waited;
    private static boolean watching;

    private WithinShots() {
    }

    private static void server(int after, Consumer<ServerPlayer> what) {
        STEPS.add(new Object[] {after, what, null});
    }

    private static void client(int after, Consumer<Minecraft> what) {
        STEPS.add(new Object[] {after, null, what});
    }

    private static void shot(int after, String n) {
        client(after, mc -> ScreenShots.shot(mc, "w_" + n));
    }

    private static void say(String what, boolean ok, Object detail) {
        SsBleach.LOG.info("[real] {} {} - {}", ok ? "PASS" : "FAIL", what, detail);
    }

    private static void look(ServerPlayer sp, Within w) {
        sp.lookAt(EntityAnchorArgument.Anchor.EYES, w.position().add(0, w.kneeling() ? 1.1 : 1.6, 0));
    }

    /** One very hard blow, from in front, at its face or somewhere else. */
    private static float hit(ServerPlayer sp, boolean face) {
        Within w = KinProbe.facing(sp);
        Vec3 f = Vec3.directionFromRotation(0, w.yBodyRot).scale(face ? 2.2 : -2.2);
        sp.teleportTo(w.getX() + f.x, w.getY(), w.getZ() + f.z);
        look(sp, w);
        w.invulnerableTime = 0;
        float was = w.getHealth();
        w.hurt(sp.damageSources().playerAttack(sp), 4000);
        return was - w.getHealth();
    }

    private static void start(ServerPlayer sp, Kin k) {
        PlayerSoulApi.setRank(sp, Rank.ASCENDED);
        KinProbe.become(sp, k);
        KinProbe.again(sp);
        sp.setGameMode(GameType.SURVIVAL);
        sp.setHealth(sp.getMaxHealth());
        sp.getFoodData().setFoodLevel(20);
        sp.setItemInHand(InteractionHand.MAIN_HAND, DevAccess.realBlade(sp));
    }

    private static boolean ready(ServerPlayer sp) {
        Within w = KinProbe.facing(sp);
        return w != null && (w.state() == Within.Move.STANCE || w.state() == Within.Move.CUTS || w.state() == Within.Move.LUNGE || w.state() == Within.Move.HOWL);
    }

    private static void plan() {
        server(40, sp -> {
            sp.server.overworld().getChunk(900 >> 4, 900 >> 4);
            sp.teleportTo(sp.server.overworld(), 900.5, sp.server.overworld().getHeight(Heightmap.Types.MOTION_BLOCKING, 900, 900), 900.5, 200, 0);
            sp.server.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_DOMOBSPAWNING).set(false, sp.server);
            SsBleach.LOG.info("[real] at first {}", sp.position());
            sp.setGameMode(GameType.SPECTATOR);
        });
        server(100, sp -> {
            sp.setGameMode(GameType.SURVIVAL);
            sp.connection.teleport(900.5, sp.serverLevel().getHeight(Heightmap.Types.MOTION_BLOCKING, 900, 900), 900.5, 200, 0);
        });
        server(20, sp -> {
            KinProbe.forget(sp);
            start(sp, Kin.REAPER);
            Kindred.open(sp);
        });
        server(28, sp -> SsBleach.LOG.info("[real] and then {}", sp.position()));
        shot(2, "button");
        client(2, mc -> {
            double w = mc.screen.width, h = mc.screen.height;
            mc.screen.mouseClicked(w / 2 + 60, h / 2 + 105, 0);
            mc.screen.mouseClicked(w / 2 + 60, h / 2 + 105, 0);
        });
        server(30, sp -> say("the button takes you in", sp.level().dimension() == Inside.LEVEL && KinProbe.facing(sp) != null, sp.level().dimension().location()));
        shot(40, "arrive");
        server(1, sp -> {
            TAKEN.clear();
            lost = 0;
            watching = true;
        });
        for (int i = 0; i < 9; i++) { // keep some distance now and then
            server(70, sp -> {
                Within w = KinProbe.facing(sp);
                Vec3 d = sp.position().subtract(w.position()).multiply(1, 0, 1).normalize().scale(7);
                Vec3 c = new Vec3(0.5, 65, 0.5), p = w.position().add(d);
                p = p.distanceTo(c) > 11 ? c.add(c.subtract(w.position()).normalize().scale(5)) : p;
                sp.teleportTo(p.x, 65.1, p.z);
                look(sp, w);
            });
        }
        server(5, sp -> {
            watching = false;
            say("it uses everything it has", TAKEN.containsAll(EnumSet.of(Within.Move.CUTS, Within.Move.LUNGE, Within.Move.HOWL, Within.Move.SINK, Within.Move.EMERGE)), TAKEN);
            say("and it hurts", lost > 20, lost + " in 32 seconds, of " + sp.getMaxHealth());
        });
        server(0, sp -> { });
        STEPS.get(STEPS.size() - 1)[2] = "ready";
        server(0, sp -> {
            Within w = KinProbe.facing(sp);
            float one = hit(sp, true);
            say("one blow can't finish it", one > 0 && one <= w.getMaxHealth() * 0.1f, one + " of " + w.getMaxHealth());
            for (int i = 0; i < 4; i++) {
                hit(sp, true);
            }
            hit(sp, true);
            hit(sp, true);
            say("the mask goes on at half", w.masked() && w.state() == Within.Move.HOWL, w.getHealth() + " " + w.state());
        });
        shot(16, "masked");
        server(30, sp -> {
            for (int i = 0; i < 14 && !KinProbe.facing(sp).kneeling(); i++) {
                hit(sp, true);
            }
            say("it kneels", KinProbe.facing(sp).kneeling(), KinProbe.facing(sp).state());
        });
        server(22, sp -> look(sp, KinProbe.facing(sp)));
        shot(4, "kneels");
        server(1, sp -> {
            hit(sp, true);
            say("strike it now and it gets up", KinProbe.facing(sp).state() == Within.Move.UP && KinProbe.facing(sp).getHealth() > 20, KinProbe.facing(sp).getHealth());
        });
        server(40, sp -> {
            for (int i = 0; i < 14 && !KinProbe.facing(sp).kneeling(); i++) {
                hit(sp, true);
            }
            KinProbe.facing(sp).interact(sp, InteractionHand.MAIN_HAND);
            say("a hand is taken", KinProbe.facing(sp).state() == Within.Move.FADE, KinProbe.facing(sp).state());
        });
        shot(14, "taken");
        server(48, sp -> SsBleach.LOG.info("[real] just back {} {}", sp.position(), sp.level().dimension().location()));
        server(42, sp -> say("a Maskbearer, back where they were", Kindred.of(sp) == Kin.BEARER && sp.level().dimension() == Level.OVERWORLD && Math.abs(sp.getX() - 900.5) < 2 && sp.getY() > -62, Kindred.of(sp) + " " + sp.position()));
        server(1, Kindred::open);
        shot(20, "bearer_sheet");
        client(1, mc -> mc.setScreen(null));
        // the Hollow
        server(5, sp -> {
            start(sp, Kin.HOLLOW);
            say("a Hollow can go too", Inside.begin(sp) == null, "");
        });
        shot(50, "hollow");
        server(20, sp -> {
            Within w = KinProbe.facing(sp);
            float back = hit(sp, false), max = sp.getHealth();
            float front = hit(sp, true);
            say("its face is what counts", front > 0 && back < front * 0.5f && w.getHealth() > w.getMaxHealth() * 0.6f, back + " " + front);
            for (int i = 0; i < 6 && w.cracks() < 1; i++) {
                hit(sp, true);
            }
            say("the first crack, and it costs you too", w.cracks() == 1 && sp.getHealth() < max * 0.8f, w.cracks() + " " + sp.getHealth() + " of " + max);
        });
        shot(12, "crack");
        for (int c = 2; c <= 3; c++) {
            int n = c;
            server(50, sp -> {
                sp.setHealth(sp.getMaxHealth());
                Within w = KinProbe.facing(sp);
                for (int i = 0; i < 9 && w.cracks() < n; i++) {
                    hit(sp, true);
                }
                say("crack " + n, w.cracks() == n, w.cracks() + " " + w.state());
            });
        }
        server(24, sp -> look(sp, KinProbe.facing(sp)));
        shot(4, "last_piece");
        server(1, sp -> KinProbe.facing(sp).interact(sp, InteractionHand.MAIN_HAND));
        server(110, sp -> say("Unmasked, by their own hand", Kindred.own(sp) && sp.level().dimension() == Level.OVERWORLD, Kindred.of(sp)));
        server(1, Kindred::open);
        shot(20, "own_sheet");
        client(1, mc -> mc.setScreen(null));
        // losing, and leaving
        server(5, sp -> {
            start(sp, Kin.REAPER);
            Inside.begin(sp);
        });
        server(30, sp -> {
            sp.invulnerableTime = 0;
            sp.hurt(sp.damageSources().mobAttack(KinProbe.facing(sp)), 100000);
        });
        server(40, sp -> say("losing puts you back, alive", sp.isAlive() && sp.getHealth() > 1 && sp.level().dimension() == Level.OVERWORLD && Kindred.of(sp) == Kin.REAPER, sp.getHealth()));
        server(10, sp -> say("and it won't have you straight back", Inside.begin(sp) != null, ""));
        server(1, sp -> {
            KinProbe.again(sp);
            Inside.begin(sp);
        });
        server(40, sp -> {
            sp.teleportTo(0.5, 65.1, 17.5);
            sp.connection.teleport(0.5, 65.1, 13.5, 0, 0);
        });
        shot(12, "door");
        server(1, sp -> sp.connection.teleport(0.5, 65.1, 19.8, 0, 0));
        server(20, sp -> {
            say("the door lets you out", sp.level().dimension() == Level.OVERWORLD && Kindred.of(sp) == Kin.REAPER, sp.level().dimension().location());
            KinProbe.again(sp);
            Inside.begin(sp);
            sp.setGameMode(GameType.SPECTATOR);
            sp.connection.teleport(15, 82, 34, 158, 22);
        });
        client(40, mc -> mc.options.hideGui = true);
        shot(5, "place");
        server(1, sp -> sp.connection.teleport(-12, 66.5, 6, -140, -6));
        server(60, sp -> {
            int n = sp.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.Display.ItemDisplay.class, sp.getBoundingBox().inflate(80)).size();
            say("nine swords, after five visits", n == 9, n);
        });
        shot(5, "swords");
        client(5, Minecraft::stop);
    }

    @SuppressWarnings("unchecked")
    static void tick(Minecraft mc, int t) {
        if (STEPS.isEmpty()) {
            plan();
        }
        if (mc.level != null) {
            mc.level.entitiesForRendering().forEach(e -> {
                if (watching && e instanceof Within w && !SHOT.contains(w.state())) {
                    int want = switch (w.state()) {
                        case CUTS -> Within.CUT_ONE;
                        case LUNGE -> Within.LUNGE_GO + 2;
                        case HOWL -> Within.HOWL_HIT + 3;
                        case SINK -> 9;
                        case EMERGE -> 7;
                        default -> -1;
                    };
                    if (want >= 0 && w.moveTicks() >= want) {
                        SHOT.add(w.state());
                        ScreenShots.shot(mc, "w_" + w.state().name().toLowerCase(java.util.Locale.ROOT));
                    }
                }
            });
        }
        var server = mc.getSingleplayerServer();
        if (watching) {
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayers().get(0);
                Within w = KinProbe.facing(sp);
                if (w != null) {
                    TAKEN.add(w.state());
                    look(sp, w);
                }
                lost += Math.max(0, sp.getMaxHealth() - sp.getHealth());
                sp.setHealth(sp.getMaxHealth());
            });
        }
        if (PENDING.get() > 0 || at >= STEPS.size()) {
            return;
        }
        Object[] s = STEPS.get(at);
        if ("ready".equals(s[2])) {
            ServerPlayer sp = server.getPlayerList().getPlayers().get(0);
            if (!ready(sp)) {
                return;
            }
        }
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
