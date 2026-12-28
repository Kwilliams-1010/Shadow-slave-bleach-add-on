package com.ssbleach.dev;

import com.shadowslavemod.api.soul.PlayerSoulApi;
import com.shadowslavemod.soul.Rank;
import com.ssbleach.SsBleach;
import com.ssbleach.client.TalkScreen;
import com.ssbleach.item.ModItems;
import com.ssbleach.realm.Ladder;
import com.ssbleach.realm.Realms;
import com.ssbleach.seireitei.Role;
import com.ssbleach.seireitei.Seireitei;
import com.ssbleach.seireitei.Townsfolk;
import com.ssbleach.squad.Squad;
import com.ssbleach.squad.SquadProbe;
import com.ssbleach.squad.Squads;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;

/** A real player signs up, holds the gate and takes the exam. Left out of the jar. */
final class SquadShots {
    private static final AtomicInteger PENDING = new AtomicInteger();
    private static final List<Object[]> STEPS = new ArrayList<>();
    private static int at, waited, waves;
    private static boolean named;

    private static void server(int after, Consumer<ServerPlayer> what) {
        STEPS.add(new Object[]{after, what, null});
    }

    private static void client(int after, Consumer<Minecraft> what) {
        STEPS.add(new Object[]{after, null, what});
    }

    private static void shot(int after, String n) {
        client(after, mc -> ScreenShots.shot(mc, "q_" + n));
    }

    private static void say(String what, boolean ok, Object detail) {
        SsBleach.LOG.info("[real] {} {} - {}", ok ? "PASS" : "FAIL", what, detail);
    }

    private static void press(int after, int row) {
        client(after, mc -> {
            if (mc.screen != null) {
                var all = mc.screen.children().stream().filter(AbstractButton.class::isInstance).map(AbstractButton.class::cast).toList();
                if (row < all.size()) {
                    all.get(row).onPress();
                }
            }
        });
    }

    private static void talk(int after) {
        server(after, sp -> {
            sp.connection.teleport(-7.5, sp.getY() < 63 ? 64 : 64, 53.5, 90, 0);
            Townsfolk who = sp.serverLevel().getEntitiesOfClass(Townsfolk.class, sp.getBoundingBox().inflate(9), e -> e.role() == Role.CLERK).stream().findFirst().orElse(null);
            say("the registrar is there", who != null, who);
            if (who != null) {
                who.interact(sp, InteractionHand.MAIN_HAND);
            }
        });
    }

    private static void fight(String n, int waves_, boolean pictures) {
        server(30, sp -> {
            waves = 0;
            named = false;
            say(n + ": it starts", SquadProbe.fighting(sp) && SquadProbe.person(sp) != null, SquadProbe.wave(sp));
            sp.connection.teleport(0.5, 65.5, 33.5, 0, 4);
        });
        for (int w = 1; w <= waves_; w++) {
            int k = w;
            server(w == 1 ? 24 : 75, sp -> {
                waves = Math.max(waves, SquadProbe.wave(sp));
                say(n + ": wave " + k + " comes through", SquadProbe.wave(sp) == k && !SquadProbe.foes(sp).isEmpty(), SquadProbe.foes(sp).size() + " at " + (SquadProbe.foes(sp).isEmpty() ? "" : SquadProbe.foes(sp).get(0).blockPosition()));
                named |= SquadProbe.foes(sp).stream().anyMatch(net.minecraft.world.entity.Entity::hasCustomName);
            });
            if (pictures) {
                shot(8, n + "_wave" + w + "a");
                shot(45, n + "_wave" + w + "b");
            }
            server(pictures ? 40 : 10, sp -> {
                if (k == 1) {
                    say(n + ": the line holds by itself for a bit", SquadProbe.person(sp) != null && SquadProbe.person(sp).isAlive(), SquadProbe.person(sp) == null ? "" : SquadProbe.person(sp).getHealth() + "/" + SquadProbe.person(sp).getMaxHealth());
                }
                for (Mob m : SquadProbe.foes(sp)) {
                    for (int i = 0; i < 40 && m.isAlive(); i++) {
                        m.invulnerableTime = 0;
                        m.hurt(sp.damageSources().playerAttack(sp), 100000);
                    }
                }
            });
        }
    }

    private static void plan() {
        server(1, sp -> {
            sp.removeAllEffects();
            Realms.kept(sp).remove("ssbleach_squad");
            Realms.kept(sp).remove("ssbleach");
            Ladder.grant(sp, 0);
            sp.getInventory().clearContent();
            PlayerSoulApi.setRank(sp, Rank.ASCENDED);
            sp.server.getCommands().performPrefixedCommand(sp.createCommandSourceStack().withPermission(4), "ssbleach quiz reset @s");
            sp.setGameMode(GameType.CREATIVE);
            sp.serverLevel().setWeatherParameters(20000, 0, false, false);
            sp.server.overworld().setDayTime(3000);
            if (sp.level().dimension() != Seireitei.LEVEL) {
                sp.teleportTo(sp.server.getLevel(Seireitei.LEVEL), 0.5, 64, 50.5, 0, 0);
            }
        });
        client(100, mc -> mc.options.renderDistance().set(8));
        for (int i = 0; i < 6; i++) { // the quiz
            press(i == 0 ? 60 : 4, i % 3);
        }
        client(20, mc -> mc.setScreen(null));
        server(200, sp -> sp.connection.teleport(-4.5, 64.5, 53.5, 90, 6));
        client(5, mc -> mc.options.hideGui = true);
        shot(30, "registrar");
        client(1, mc -> mc.options.hideGui = false);
        talk(5);
        client(170, mc -> say("she talks", mc.screen instanceof TalkScreen, mc.screen));
        shot(20, "talk_first");
        press(2, 3);
        shot(190, "talk_about");
        press(2, 0);
        shot(20, "talk_joined");
        server(2, sp -> say("joined", Squads.of(sp) == Squad.WHETSTONE && sp.getInventory().countItem(ModItems.SQUAD_BADGE.get()) == 1, Squads.of(sp)));
        press(2, 0);
        shot(190, "talk_mission");
        server(2, sp -> { // now the one we want
            CompoundTag m = SquadProbe.make("gate", 2, sp);
            SquadProbe.set(sp, m);
            sp.closeContainer();
        });
        client(2, mc -> mc.setScreen(null));
        talk(5);
        shot(40, "talk_gate");
        press(2, 1); // I'm ready
        client(5, mc -> mc.setScreen(null));
        fight("gate", 4, true);
        server(20, sp -> say("gate: won and paid", !SquadProbe.active(sp) && Squads.honour(sp) == 29 && named, Squads.honour(sp) + " waves " + waves));
        shot(10, "gate_won");
        server(5, sp -> {
            SquadProbe.honour(sp, 671);
            sp.getInventory().setItem(0, new ItemStack(ModItems.SQUAD_BADGE.get()));
            sp.getInventory().selected = 0;
            sp.connection.send(new net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket(0));
            say("lieutenant", Squads.seat(sp) == 4, Squads.seat(sp));
        });
        client(20, mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
        shot(10, "badge");
        server(2, sp -> {
            sp.connection.teleport(0.5, 64.5, 44.5, 180, 8);
            sp.setYRot(180);
            say("the squad comes", SquadProbe.call(sp), "");
        });
        client(2, mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
        shot(16, "mates");
        client(1, mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
        talk(20);
        shot(30, "talk_exam");
        press(2, 0);
        client(5, mc -> mc.setScreen(null));
        fight("exam", 6, false);
        server(40, sp -> say("captain", Squads.seat(sp) == 5 && named && sp.getInventory().countItem(ModItems.CAPTAINS_HAORI.get()) == 1, Squads.seat(sp) + " waves " + waves));
        shot(5, "captain");
        server(5, sp -> { // and one out in the open
            sp.getInventory().setItem(0, ItemStack.EMPTY);
            sp.teleportTo(sp.server.overworld(), 900.5, sp.server.overworld().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, 900, 900) + 1, 900.5, 0, 10);
            CompoundTag m = SquadProbe.make("rescue", 2, sp);
            m.putBoolean("desert", false);
            SquadProbe.set(sp, m);
        });
        shot(160, "rescue_way");
        server(5, sp -> {
            CompoundTag m = SquadProbe.current(sp);
            say("a place is found", m.contains("x"), m);
            sp.connection.teleport(m.getInt("x") + 0.5, m.getInt("y") + 2, m.getInt("z") - 6.5, 0, 14);
        });
        server(40, sp -> say("somebody's there", SquadProbe.person(sp) != null, SquadProbe.person(sp)));
        shot(70, "rescue_a");
        shot(60, "rescue_b");
        server(200, sp -> say("they last a while on their own", SquadProbe.person(sp) != null && SquadProbe.person(sp).isAlive(), SquadProbe.person(sp) == null ? "gone" : SquadProbe.person(sp).getHealth() + "/" + SquadProbe.person(sp).getMaxHealth()));
        server(2, SquadProbe::drop);
        client(20, Minecraft::stop);
    }

    @SuppressWarnings("unchecked")
    static void tick(Minecraft mc, int t) {
        if (STEPS.isEmpty()) {
            plan();
        }
        var server = mc.getSingleplayerServer();
        if (PENDING.get() > 0 || at >= STEPS.size() || waited++ < (int) STEPS.get(at)[0]) {
            return;
        }
        Object[] s = STEPS.get(at++);
        waited = 0;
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

    private SquadShots() {
    }
}
