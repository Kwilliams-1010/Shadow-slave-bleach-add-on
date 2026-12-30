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
import com.ssbleach.kin.Kin;
import com.ssbleach.squad.Squad;
import com.ssbleach.squad.SquadProbe;
import com.ssbleach.squad.Squads;
import com.ssbleach.zanpakuto.Element;
import com.ssbleach.zanpakuto.Forms;
import com.ssbleach.zanpakuto.Forms.Form;
import com.ssbleach.zanpakuto.Style;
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

    private static CameraType side(float yaw) {
        return CameraType.THIRD_PERSON_FRONT;
    }

    private static com.ssbleach.hollow.Hollow boss(ServerPlayer sp) {
        return sp.serverLevel().getEntitiesOfClass(com.ssbleach.hollow.Hollow.class, sp.getBoundingBox().inflate(90), m -> com.ssbleach.rematch.Rematches.level(m) > 0).stream().findFirst().orElse(null);
    }

    private static void sweep(ServerPlayer sp) {
        com.ssbleach.rematch.RematchProbe.clear();
        sp.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.Entity.class, sp.getBoundingBox().inflate(90), e -> !(e instanceof net.minecraft.world.entity.player.Player)).forEach(net.minecraft.world.entity.Entity::discard);
        sp.connection.teleport(900.5, sp.serverLevel().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, 900, 900), 900.5, 0, 24);
        sp.setHealth(sp.getMaxHealth());
        sp.removeAllEffects();
    }

    private static void rematch() {
        server(1, sp -> {
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(net.minecraftforge.eventbus.api.EventPriority.LOWEST, true, (net.minecraftforge.event.entity.living.LivingAttackEvent e) -> {
                if (e.getEntity() instanceof ServerPlayer q) {
                    com.ssbleach.SsBleach.LOG.info("[trace] attack {} by {} cancelled {} health {} inv {}", e.getAmount(), e.getSource().getEntity(), e.isCanceled(), q.getHealth(), q.invulnerableTime);
                }
            });
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(net.minecraftforge.eventbus.api.EventPriority.LOWEST, true, (net.minecraftforge.event.entity.living.LivingDamageEvent e) -> {
                if (e.getEntity() instanceof ServerPlayer q) {
                    com.ssbleach.SsBleach.LOG.info("[trace] damage {} cancelled {} health {}", e.getAmount(), e.isCanceled(), q.getHealth());
                }
            });
            sweep(sp);
            var w = sp.server.overworld();
            w.getChunk(56, 56);
            w.setWeatherParameters(100000, 0, false, false);
            w.setDayTime(4000);
            sp.setGameMode(GameType.SURVIVAL);
            sp.setInvulnerable(false);
            sp.getInventory().clearContent();
            PlayerSoulApi.setAspect(sp, null);
            PlayerSoulApi.setRank(sp, Rank.DIVINE);
            Ladder.grant(sp, 7);
            com.ssbleach.kin.KinProbe.become(sp, com.ssbleach.kin.Kin.REAPER);
            com.ssbleach.zanpakuto.DevAccess.scenes(false);
            com.ssbleach.zanpakuto.Scenes.want(sp, false);
            for (String b : com.ssbleach.zanpakuto.Scenes.bosses()) {
                com.ssbleach.realm.Realms.kept(sp).putBoolean("saw_" + b, true);
            }
            var t = com.ssbleach.rematch.RematchProbe.tag(sp);
            int[] best = {4, 2, 1, 3, 0, 0};
            for (int k = 0; k < 6; k++) {
                com.ssbleach.realm.Realms.mark(sp, com.ssbleach.item.RememberingGlass.ALL.get(k)[0]);
                t.putInt("best_" + k, best[k]);
                for (int i = 1; i <= best[k]; i++) {
                    t.putInt("time_" + k + "_" + i, 2000 + 900 * i + 170 * k);
                }
            }
            sp.teleportTo(w, 900.5, w.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, 900, 900), 900.5, 0, 24);
            sp.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.REMEMBERING_GLASS.get()));
        });
        client(100, mc -> {
            mc.setScreen(null);
            mc.gui.getChat().clearMessages(true);
            mc.options.setCameraType(CameraType.FIRST_PERSON);
        });
        server(4, sp -> {
            for (var x : sp.serverLevel().getAllEntities()) {
                if (x instanceof com.ssbleach.hollow.Hollow m && m.bossBar() != null) {
                    com.ssbleach.SsBleach.LOG.info("[trace] left over {} level {} players {} removed {}", m, com.ssbleach.rematch.Rematches.level(m), m.bossBar().getPlayers().size(), m.getRemovalReason());
                }
            }
        });
        server(4, sp -> sp.getMainHandItem().use(sp.level(), sp, InteractionHand.MAIN_HAND));
        shot(60, "again_menu");
        client(2, mc -> {
            say("the glass opens", mc.screen instanceof com.ssbleach.client.GlassScreen, mc.screen);
            com.ssbleach.client.GlassProbe.pick(1, 3);
        });
        shot(12, "again_menu_king");
        client(2, mc -> com.ssbleach.client.GlassProbe.pick(3, 4));
        shot(12, "again_menu_meridian");
        client(2, mc -> com.ssbleach.client.GlassProbe.pick(5, 1));
        shot(12, "again_menu_toi");
        client(2, mc -> com.ssbleach.client.GlassProbe.pick(4, 1));
        shot(12, "again_menu_omoshi");
        client(2, mc -> {
            com.ssbleach.net.Net.again(0, 5);
            mc.setScreen(null);
        });
        shot(24, "again_begins");
        server(4, sp -> say("a click brings it", boss(sp) != null && com.ssbleach.rematch.Rematches.level(boss(sp)) == 5, boss(sp)));
        client(1, mc -> {
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            mc.options.hideGui = true;
        });
        int[][] when = {{26, 24}, {4, 14}, {20, 12}, {24, 12}, {24, 22}, {20, 14}, {24, 12}, {20, 16}, {24, 20}, {24, 16}, {24, 24}, {24, 16}};
        for (int i = 0; i < 12; i++) {
            int k = i / 2, which = i % 2;
            String n = com.ssbleach.item.RememberingGlass.ALL.get(k)[1] + "_" + which;
            float[] had = new float[1];
            server(10, SquadShots::sweep);
            server(6, sp -> {
                com.ssbleach.rematch.RematchProbe.start(sp, k, 4);
                var b = boss(sp);
                b.setNoAi(true);
                b.moveTo(900.5, sp.getY(), 908.5, 180, 0);
                sp.connection.teleport(900.5, sp.getY(), 900.5, 0, 24);
                had[0] = sp.getHealth();
            });
            server(20, sp -> say(n + " begins", com.ssbleach.rematch.RematchProbe.twist(boss(sp), which, 4), com.ssbleach.rematch.RematchProbe.waiting()));
            shot(when[i][0], "again_" + n + "_a");
            shot(when[i][1], "again_" + n + "_b");
            server(60, sp -> say(n + " lands", which == 1 && k == 0 ? sp.serverLevel().getEntitiesOfClass(com.ssbleach.hollow.Hollow.class, sp.getBoundingBox().inflate(40)).size() > 1 : sp.getHealth() < had[0], had[0] + " -> " + sp.getHealth() + ", " + com.ssbleach.rematch.RematchProbe.waiting() + " left, at " + sp.position() + ", " + sp.getMaxHealth() + ", " + sp.getActiveEffects()));
        }
        // and one that's allowed to move: does it use them by itself, and what do three falls do?
        server(10, SquadShots::sweep);
        server(4, sp -> {
            com.ssbleach.rematch.RematchProbe.start(sp, 1, 5);
            boss(sp).hurt(sp.damageSources().playerAttack(sp), 20);
            sp.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.REGENERATION, 2000, 9));
        });
        int[] most = new int[1];
        for (int i = 0; i < 24; i++) {
            server(10, sp -> {
                most[0] = Math.max(most[0], com.ssbleach.rematch.RematchProbe.waiting());
                if (sp.isAlive()) {
                    sp.setHealth(sp.getMaxHealth());
                }
            });
        }
        server(2, sp -> {
            say("it uses them by itself", most[0] > 0, most[0]);
            for (int i = 0; i < 2; i++) {
                net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(new net.minecraftforge.event.entity.living.LivingDeathEvent(sp, sp.damageSources().generic()));
            }
            say("two falls and it stays", boss(sp) != null && com.ssbleach.rematch.RematchProbe.falls(boss(sp)) == 1, "");
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(new net.minecraftforge.event.entity.living.LivingDeathEvent(sp, sp.damageSources().generic()));
            say("three and it's gone", boss(sp) == null, "");
        });
        // winning one, properly
        server(10, SquadShots::sweep);
        server(4, sp -> com.ssbleach.rematch.RematchProbe.start(sp, 1, 3));
        for (int i = 0; i < 60; i++) {
            server(1, sp -> {
                var b = boss(sp);
                if (b != null && b.isAlive()) {
                    sp.setHealth(sp.getMaxHealth());
                    b.invulnerableTime = 0;
                    b.hurt(sp.damageSources().playerAttack(sp), 4000);
                }
            });
        }
        server(5, sp -> say("beaten, it counts", com.ssbleach.rematch.Rematches.best(sp, 1) == 3 && sp.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE).getModifiers().stream().anyMatch(m -> m.getName().contains("king")), com.ssbleach.rematch.Rematches.best(sp, 1)));
        client(10, Minecraft::stop);
    }

    private static void study() {
        com.ssbleach.hollow.Hollow[] boss = new com.ssbleach.hollow.Hollow[1];
        server(1, sp -> {
            var w = sp.server.overworld();
            w.getChunk(56, 56);
            w.setWeatherParameters(100000, 0, false, false);
            w.setDayTime(4000);
            sp.setGameMode(GameType.SURVIVAL);
            sp.setInvulnerable(false);
            sp.getInventory().clearContent();
            PlayerSoulApi.setAspect(sp, null);
            PlayerSoulApi.setRank(sp, Rank.DIVINE);
            Ladder.grant(sp, 7);
            com.ssbleach.kin.KinProbe.become(sp, com.ssbleach.kin.Kin.REAPER);
            com.ssbleach.zanpakuto.DevAccess.scenes(false);
            com.ssbleach.zanpakuto.Scenes.want(sp, false);
            sp.teleportTo(w, 900.5, w.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, 900, 900), 900.5, 0, 6);
            sp.setItemInHand(InteractionHand.MAIN_HAND, com.ssbleach.zanpakuto.DevAccess.bladeOf(sp, Element.STORM, Style.FANG, 0));
        });
        client(100, mc -> {
            mc.setScreen(null);
            mc.gui.getChat().clearMessages(true);
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        });
        for (var w : com.ssbleach.hollow.Study.Way.values()) {
            String n = w.name().toLowerCase(java.util.Locale.ROOT);
            float[] had = new float[1];
            server(6, sp -> {
                sp.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.Entity.class, sp.getBoundingBox().inflate(60), e -> !(e instanceof net.minecraft.world.entity.player.Player)).forEach(net.minecraft.world.entity.Entity::discard);
                sp.connection.teleport(900.5, sp.serverLevel().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, 900, 900), 900.5, 0, 10);
                sp.setHealth(sp.getMaxHealth());
                sp.removeAllEffects();
                boss[0] = com.ssbleach.hollow.ModEntities.SHIROTSUNO.get().create(sp.serverLevel());
                boss[0].setNoAi(true);
                boss[0].moveTo(900.5, sp.getY(), 907.5, 180, 0);
                sp.serverLevel().addFreshEntity(boss[0]);
            });
            server(10, sp -> {
                for (int i = 0; i < 14; i++) {
                    com.ssbleach.hollow.StudyProbe.teach(boss[0], sp, w, 0.02f);
                }
                had[0] = sp.getHealth();
            });
            shot(w == com.ssbleach.hollow.Study.Way.HEALING ? 6 : 22, "study_" + n + "_tell");
            shot(12, "study_" + n + "_hit");
            server(20, sp -> say(n + " is answered", w == com.ssbleach.hollow.Study.Way.HEALING || sp.getHealth() < had[0], had[0] + " -> " + sp.getHealth() + " of " + sp.getMaxHealth()));
        }
        // a real fight, as well as a machine can have one: how long do they last, and what do they do to somebody?
        for (int kind = 0; kind < 3; kind++) {
            int k = kind;
            long[] t = new long[2];
            float[] f = new float[3];
            server(20, sp -> {
                sp.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.Entity.class, sp.getBoundingBox().inflate(60), e -> !(e instanceof net.minecraft.world.entity.player.Player)).forEach(net.minecraft.world.entity.Entity::discard);
                sp.connection.teleport(900.5, sp.getY(), 900.5, 0, 0);
                boss[0] = com.ssbleach.hollow.ModEntities.SHIROTSUNO.get().create(sp.serverLevel());
                boss[0].setNoAi(true);
                boss[0].moveTo(900.5, sp.getY(), 904.5, 180, 0);
                sp.serverLevel().addFreshEntity(boss[0]);
                t[0] = sp.serverLevel().getGameTime();
                f[0] = 0;
            });
            for (int i = 0; i < 60; i++) {
                int turn = i;
                server(8, sp -> {
                    if (boss[0] == null || !boss[0].isAlive() || boss[0].isDeadOrDying()) {
                        t[1] = t[1] == 0 ? sp.serverLevel().getGameTime() : t[1];
                        return;
                    }
                    sp.setHealth(sp.getMaxHealth());
                    PlayerSoulApi.setEssence(sp, 5000);
                    boss[0].invulnerableTime = 0;
                    var way = k == 0 ? com.ssbleach.hollow.Study.Way.MOVES : com.ssbleach.hollow.Study.Way.values()[turn % 3];
                    com.ssbleach.hollow.Study.as(way, () -> boss[0].hurt(sp.damageSources().playerAttack(sp), k == 2 ? 200 : 60));
                });
            }
            server(2, sp -> SsBleach.LOG.info("[real] sixty blows of {} {}: {} of {} left, after {} ticks", k == 2 ? 200 : 60, k == 0 ? "all alike" : "taking turns", boss[0].getHealth(), boss[0].getMaxHealth(), (t[1] == 0 ? sp.serverLevel().getGameTime() : t[1]) - t[0]));
        }
        client(10, Minecraft::stop);
    }

    private static void invasion() {
        server(1, sp -> {
            var w = sp.server.overworld();
            w.getChunk(56, 56);
            w.setWeatherParameters(100000, 0, false, false);
            w.setDayTime(18000);
            sp.setGameMode(GameType.SURVIVAL);
            sp.setInvulnerable(true);
            sp.getInventory().clearContent();
            PlayerSoulApi.setAspect(sp, null);
            PlayerSoulApi.setRank(sp, Rank.TRANSCENDENT);
            Ladder.grant(sp, 7);
            com.ssbleach.zanpakuto.DevAccess.scenes(false);
            sp.teleportTo(w, 900.5, w.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, 900, 900), 900.5, 0, -22);
        });
        client(100, mc -> {
            mc.setScreen(null);
            mc.gui.getChat().clearMessages(true);
            mc.options.setCameraType(CameraType.FIRST_PERSON);
        });
        int[] hours = {18000, 13400, 18000, 23000};
        for (int k = 0; k < com.ssbleach.invasion.InvasionProbe.kinds(); k++) {
            int kind = k;
            String n = com.ssbleach.invasion.InvasionProbe.name(k).toLowerCase(java.util.Locale.ROOT);
            server(30, sp -> {
                sp.serverLevel().setDayTime(hours[kind]);
                // whoever looks at a hole in the sky stands a little way off from it
                sp.connection.teleport(900.5, sp.getY(), 900.5, 0, -22);
                if (kind == 0) {
                    sp.setItemInHand(InteractionHand.MAIN_HAND, com.ssbleach.zanpakuto.DevAccess.bladeOf(sp, Element.ICE, Style.FANG, 0));
                }
                say(n + " begins", com.ssbleach.invasion.InvasionProbe.start(sp, kind, 4, 130) == null, "");
                sp.connection.teleport(900.5, sp.getY(), 874.5, 0, -18);
            });
            shot(16, "sky_" + n + "_title");
            client(70, mc -> mc.options.hideGui = true);
            shot(20, "sky_" + n + "_tear");
            client(1, mc -> mc.options.hideGui = false);
            server(50, sp -> say(n + " sends them", !com.ssbleach.invasion.InvasionProbe.foes().isEmpty(), com.ssbleach.invasion.InvasionProbe.foes().size()));
            shot(3, "sky_" + n + "_wave");
            client(1, mc -> say(n + " has its tune", com.ssbleach.client.Tunes.playing().equals("the_opening"), com.ssbleach.client.Tunes.playing()));
            for (int i = 0; i < 4; i++) {
                server(6, sp -> com.ssbleach.invasion.InvasionProbe.foes().forEach(net.minecraft.world.entity.Entity::discard));
                server(6, sp -> com.ssbleach.invasion.InvasionProbe.hurry());
            }
            server(2, sp -> sp.connection.teleport(900.5, sp.getY(), 878.5, 0, -17));
            client(1, mc -> mc.options.hideGui = true);
            shot(18, "sky_" + n + "_last");
            shot(24, "sky_" + n + "_last2");
            client(1, mc -> mc.options.hideGui = false);
            server(4, sp -> com.ssbleach.invasion.InvasionProbe.foes().forEach(net.minecraft.world.entity.Entity::discard));
            shot(12, "sky_" + n + "_shut");
            server(30, sp -> say(n + " is over", !com.ssbleach.invasion.InvasionProbe.on(), sp.getInventory().countItem(ModItems.RIFT_SPLINTER.get())));
        }
        server(10, sp -> {
            sp.getInventory().clearContent();
            int i = 0;
            for (var x : List.of(ModItems.RIFT_SPLINTER.get(), ModItems.HOLLOW_BAIT.get(), ModItems.SKY_PIN.get())) {
                sp.getInventory().setItem(i++, new ItemStack(x));
            }
            sp.serverLevel().setDayTime(6000);
        });
        for (int i = 0; i < 3; i++) {
            int k = i;
            client(4, mc -> mc.player.getInventory().selected = k);
            shot(20, "sky_item_" + i);
        }
        client(4, mc -> mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player)));
        shot(20, "sky_items");
        client(10, Minecraft::stop);
    }

    private static final int[] DIGITS = {49, 50, 51, 52, 53};

    /** A key goes down and comes up, with the one that has to be held with it. */
    private static void tap(int wait, int glfw, boolean hold) {
        client(wait, mc -> {
            com.ssbleach.client.MoveHudProbe.hold(hold);
            com.ssbleach.client.MoveHudProbe.tap(glfw);
        });
    }

    private static void husks(ServerPlayer sp) {
        com.ssbleach.combat.Ongoing.stop(sp, null);
        sp.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.Entity.class, sp.getBoundingBox().inflate(60), e -> !(e instanceof net.minecraft.world.entity.player.Player)).forEach(net.minecraft.world.entity.Entity::discard);
        int y = sp.serverLevel().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, 900, 900);
        sp.connection.teleport(900.5, y, 900.5, 0, 14);
        sp.removeAllEffects();
        com.ssbleach.zanpakuto.DevAccess.restMoves(sp);
        com.ssbleach.zanpakuto.DevAccess.restBankai(sp);
        com.ssbleach.zanpakuto.DevAccess.release(sp, 0);
        PlayerSoulApi.setEssence(sp, 5000);
        sp.setHealth(sp.getMaxHealth());
        targets(sp);
    }

    /** Only them, and nothing of what the player has is touched. */
    private static void look(double x, double y, double z, float yaw, float pitch) {
        server(1, sp -> {
            sp.setGameMode(GameType.SPECTATOR);
            sp.connection.teleport(x, y, z, yaw, pitch);
        });
    }

    private static net.minecraft.world.entity.LivingEntity prey;

    private static void bait(ServerPlayer sp, double x, double y, double z) {
        var h = net.minecraft.world.entity.EntityType.HUSK.create(sp.serverLevel());
        h.setNoAi(true);
        h.setInvisible(true);
        h.setSilent(true);
        h.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1000);
        h.setHealth(1000);
        h.moveTo(x, y, z, 0, 0);
        sp.serverLevel().addFreshEntity(h);
        prey = h;
    }

    /** The two places, and everything that happens in them, with somebody really there. */
    private static void nine(String only) {
        var hall = com.ssbleach.nine.Hall.LEVEL;
        var room = com.ssbleach.nine.Room.LEVEL;
        client(5, mc -> {
            mc.options.hideGui = true;
            mc.options.fov().set(75);
            mc.options.renderDistance().set(10);
            mc.options.setCameraType(CameraType.FIRST_PERSON);
        });
        if (!only.contains("ninroom")) {
            server(120, sp -> {
                com.ssbleach.zanpakuto.DevAccess.scenes(false);
                for (String f : new String[] {"hall", "hall_few", "hitotsu", "hall_name", "side_ren"}) {
                    Realms.kept(sp).getCompound("ssbleach").remove(f);
                }
                Realms.mark(sp, "side_ren");
                PlayerSoulApi.setRank(sp, Rank.TRANSCENDENT);
                Realms.mark(sp, "fisher");
                Realms.mark(sp, "king");
                sp.setGameMode(GameType.CREATIVE);
                com.ssbleach.nine.NineProbe.shut(sp.server.getLevel(hall));
                say("into the hall", com.ssbleach.nine.Hall.enter(sp) && sp.level().dimension() == hall, sp.position());
            });
            client(60, mc -> mc.setScreen(null));
            shot(160, "hall_door");
            Object[][] v = {{"way", 0.5, 64.0, 74.0, 180f, 2f}, {"round", 0.5, 66.0, 22.0, 180f, 8f}, {"seats", 0.5, 72.0, 14.0, 180f, 22f}, {"back", 0.5, 63.0, -14.0, 0f, -4f}, {"names", -19.5, 61.6, 30.5, 90f, 4f}};
            for (Object[] a : v) {
                look((double) a[1], (double) a[2], (double) a[3], (float) a[4], (float) a[5]);
                shot(16, "hall_" + a[0]);
            }
            server(10, sp -> {
                sp.setGameMode(GameType.SURVIVAL);
                sp.setInvulnerable(true);
                sp.connection.teleport(0.5, 60, 40.5, 0, 0);
                say("nobody's walking yet", com.ssbleach.nine.Hall.stage(sp.serverLevel()) == 0, "");
            });
            server(60, sp -> say("they start when somebody comes in", com.ssbleach.nine.Hall.stage(sp.serverLevel()) == 1 && com.ssbleach.nine.Hall.walkers(sp.serverLevel()).size() == 6, com.ssbleach.nine.Hall.walkers(sp.serverLevel()).size()));
            shot(1, "hall_line");
            server(1, sp -> sp.connection.teleport(8.5, 62, 60.5, 60, 10));
            shot(8, "hall_line2");
            for (int i = 0; i < 26; i++) {
                server(40, sp -> { });
            }
            server(1, sp -> say("the first of them sit down", com.ssbleach.nine.Hall.seated(sp.serverLevel()) >= 3, com.ssbleach.nine.Hall.seated(sp.serverLevel()) + " " + com.ssbleach.nine.Hall.walkers(sp.serverLevel()).stream().map(h -> h.blockPosition().toShortString()).toList()));
            look(0.5, 68, 12, 180, 14);
            shot(12, "hall_seated");
            server(2, sp -> {
                sp.setGameMode(GameType.SURVIVAL);
                sp.connection.teleport(0.5, 60, 14.5, 180, 0);
            });
            for (int i = 0; i < 30; i++) { // and the rest don't
                server(30, sp -> {
                    var w = sp.serverLevel();
                    if (com.ssbleach.nine.Hall.stage(w) < 4) {
                        w.getEntitiesOfClass(com.ssbleach.hollow.Hollow.class, new net.minecraft.world.phys.AABB(-40, 50, -40, 40, 100, 110)).forEach(h -> h.hurt(sp.damageSources().playerAttack(sp), 1e6f));
                    }
                });
            }
            server(5, sp -> {
                var he = sp.serverLevel().getEntitiesOfClass(com.ssbleach.hollow.Hitotsu.class, new net.minecraft.world.phys.AABB(-40, 50, -40, 40, 100, 110));
                say("then he gets up, as big as he's been fed", he.size() == 1 && he.get(0).fed() == com.ssbleach.nine.Hall.seated(sp.serverLevel()), he.size() + " fed " + (he.isEmpty() ? 0 : he.get(0).fed()));
                he.forEach(h -> h.discard());
                sp.setGameMode(GameType.SPECTATOR);
                bait(sp, 0.5, 60, 4.5);
            });
            var M = com.ssbleach.hollow.Hitotsu.Move.values();
            int[][] when = {{0, 10}, {1, 20}, {2, 13, 12, 14}, {3, 20, 8, 10}, {4, 22, 10}, {5, 24, 24}, {6, 20, 40}, {7, 30}, {8, 24, 18}};
            for (int[] k : when) {
                server(8, sp -> {
                    sp.serverLevel().getEntitiesOfClass(com.ssbleach.hollow.Hollow.class, new net.minecraft.world.phys.AABB(-40, 50, -40, 40, 100, 110)).forEach(net.minecraft.world.entity.Entity::discard);
                });
                server(6, sp -> {
                    var he = com.ssbleach.hollow.ModEntities.HITOTSU.get().create(sp.serverLevel());
                    he.moveTo(0.5, 60, -5.5, 0, 0);
                    he.setTarget(prey);
                    sp.serverLevel().addFreshEntity(he);
                    sp.connection.teleport(4.5, 60.6, 1.5, 150, -8);
                    if (k[0] > 0) {
                        he.now(M[k[0]]);
                    }
                });
                for (int i = 1; i < k.length; i++) {
                    shot(k[i], "hito_" + M[k[0]].name().toLowerCase() + "_" + i);
                }
            }
            server(5, sp -> sp.connection.teleport(4.5, 60.6, -12.5, 30, -2));
            shot(5, "hito_back");
            server(5, sp -> {
                sp.setGameMode(GameType.SURVIVAL);
                sp.connection.teleport(0.5, 60, 3.5, 180, 0);
                var he = sp.serverLevel().getEntitiesOfClass(com.ssbleach.hollow.Hitotsu.class, sp.getBoundingBox().inflate(60)).get(0);
                he.now(com.ssbleach.hollow.Hitotsu.Move.IDLE);
                he.hurt(sp.damageSources().playerAttack(sp), 5);
                he.setHealth(1);
                he.invulnerableTime = 0;
                he.hurt(sp.damageSources().playerAttack(sp), 5000);
                say("he can be beaten, and it's noted", Realms.done(sp, "hitotsu") && !he.isAlive(), he.getHealth());
            });
            shot(50, "hito_dying");
            server(2, sp -> sp.connection.teleport(com.ssbleach.nine.NineProbe.names().x + 2, 60, com.ssbleach.nine.NineProbe.names().z, 90, 0));
            server(12, sp -> { });
            server(1, sp -> {
                say("there's a name on the wall", Realms.done(sp, "hall_name"), "");
                sp.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(com.ssbleach.item.ModItems.INTACT_MASK.get(), 2));
                sp.getMainHandItem().finishUsingItem(sp.level(), sp);
                say("a mask takes them home, and they keep it", sp.level().dimension() != hall && sp.getMainHandItem().getCount() == 2, sp.level().dimension().location() + " " + sp.getMainHandItem());
            });
        }
        if (only.contains("ninhall")) {
            return;
        }
        server(100, sp -> {
            com.ssbleach.zanpakuto.DevAccess.scenes(false);
            for (String f : new String[] {"room", "room_piece", "room_memories", "kudaki"}) {
                Realms.kept(sp).getCompound("ssbleach").remove(f);
            }
            for (String f : new String[] {"fisher", "king", "zero", "meridian", "omoshi", "hitotsu"}) {
                Realms.mark(sp, f);
            }
            PlayerSoulApi.setRank(sp, Rank.SUPREME);
            sp.setGameMode(GameType.CREATIVE);
            sp.setInvulnerable(true);
            com.ssbleach.nine.NineProbe.shut(sp.server.getLevel(room));
            com.ssbleach.realm.Ladder.invite(sp);
            com.ssbleach.plummet.Plummet.enter(sp);
        });
        server(60, sp -> sp.connection.teleport(18.5, 52, 0.5, 90, 0));
        server(20, sp -> {
            say("the line goes on from the bottom", com.ssbleach.nine.Room.below(sp), sp.position());
            sp.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(com.ssbleach.item.ModItems.PLUMB_LINE.get()));
            sp.setShiftKeyDown(false);
            sp.getMainHandItem().finishUsingItem(sp.level(), sp);
            say("into the room", sp.level().dimension() == room, sp.level().dimension().location());
        });
        client(80, mc -> mc.setScreen(null));
        shot(160, "room_in");
        Object[][] v = {{"all", 62.0, 124.0, 62.0, 135f, 28f}, {"under", 40.0, 70.0, 58.0, 145f, -22f}, {"middle", 0.5, 112.0, 22.0, 180f, 24f}};
        for (Object[] a : v) {
            look((double) a[1], (double) a[2], (double) a[3], (float) a[4], (float) a[5]);
            shot(90, "room_" + a[0]);
        }
        for (int k = 0; k < 8; k++) {
            int n = k;
            server(1, sp -> {
                var p = com.ssbleach.nine.NineProbe.piece(n);
                double a = Math.toRadians(90 + 45 * n);
                sp.setGameMode(GameType.SPECTATOR);
                sp.connection.teleport(p.x - Math.cos(a) * 13, p.y + 4, p.z - Math.sin(a) * 13, (float) Math.toDegrees(Math.atan2(-Math.cos(a), Math.sin(a))), 14);
            });
            shot(26, "room_p" + k);
        }
        server(4, sp -> {
            sp.setGameMode(GameType.SURVIVAL);
            sp.connection.teleport(com.ssbleach.nine.NineProbe.piece(1).x, com.ssbleach.nine.NineProbe.height(1), com.ssbleach.nine.NineProbe.piece(1).z, 0, 0);
        });
        server(30, sp -> {
            say("it's kept", com.ssbleach.nine.Room.found(sp.serverLevel()) == 0 && !sp.serverLevel().getEntitiesOfClass(com.ssbleach.hollow.Tethered.class, sp.getBoundingBox().inflate(14)).isEmpty(), com.ssbleach.nine.Room.found(sp.serverLevel()));
        });
        for (int k = 0; k < 8; k++) {
            int n = k;
            server(24, sp -> {
                var p = com.ssbleach.nine.NineProbe.piece(n);
                sp.connection.teleport(p.x, p.y, p.z, 0, 0);
            });
            server(24, sp -> sp.serverLevel().getEntitiesOfClass(com.ssbleach.hollow.Tethered.class, sp.getBoundingBox().inflate(30)).forEach(net.minecraft.world.entity.Entity::discard));
            server(14, sp -> say("piece " + (n + 1) + " is picked up", com.ssbleach.nine.Room.found(sp.serverLevel()) == n + 1, com.ssbleach.nine.Room.found(sp.serverLevel())));
        }
        server(10, sp -> say("all eight, and it's noted", Realms.done(sp, "room_memories"), ""));
        look(20, 112, -10, 100, 28);
        shot(24, "room_bridge");
        server(4, sp -> {
            sp.setGameMode(GameType.SURVIVAL);
            sp.connection.teleport(0.5, 102, 0.5, 0, 0);
        });
        server(6, sp -> sp.connection.teleport(28.5, 101, 2.5, 0, 0));
        server(50, sp -> say("whoever falls is put back", sp.getY() > 95, sp.position()));
        server(6, sp -> sp.connection.teleport(0.5, 102, 10.5, 180, 0));
        server(20, sp -> {
            var it = sp.serverLevel().getEntitiesOfClass(com.ssbleach.hollow.Kudaki.class, sp.getBoundingBox().inflate(60));
            say("he's in the middle", it.size() == 1, it.size());
            it.forEach(net.minecraft.world.entity.Entity::discard);
            sp.setGameMode(GameType.SPECTATOR);
            bait(sp, 0.5, 102, 8.5);
        });
        var K = com.ssbleach.hollow.Kudaki.Move.values();
        int[][] when = {{0, 12}, {1, 30}, {2, 20, 12, 12}, {3, 24, 14}, {4, 40, 36}, {5, 14, 10}, {6, 36, 14}, {8, 30, 20}};
        for (int[] k : when) {
            server(8, sp -> sp.serverLevel().getEntitiesOfClass(com.ssbleach.hollow.Kudaki.class, sp.getBoundingBox().inflate(80)).forEach(net.minecraft.world.entity.Entity::discard));
            server(6, sp -> {
                var it = com.ssbleach.hollow.ModEntities.KUDAKI.get().create(sp.serverLevel());
                it.moveTo(0.5, 103.3, -4.5, 0, 0);
                it.setTarget(prey);
                sp.serverLevel().addFreshEntity(it);
                boolean wide = k[0] == 2 || k[0] == 3 || k[0] == 4 || k[0] == 6;
                sp.connection.teleport(wide ? 8.5 : 4.5, wide ? 106.5 : 103, wide ? 9.5 : 1.5, wide ? 149 : 146, wide ? 17 : -8);
                if (k[0] > 0) {
                    it.now(K[k[0]]);
                }
            });
            for (int i = 1; i < k.length; i++) {
                shot(k[i], "kuda_" + K[k[0]].name().toLowerCase() + "_" + i);
            }
        }
        server(5, sp -> sp.connection.teleport(4.5, 103, -11.5, 30, 0));
        shot(5, "kuda_back");
        server(5, sp -> {
            sp.setGameMode(GameType.SURVIVAL);
            sp.connection.teleport(0.5, 102, 3.5, 180, 0);
            var it = sp.serverLevel().getEntitiesOfClass(com.ssbleach.hollow.Kudaki.class, sp.getBoundingBox().inflate(60)).get(0);
            it.hurt(sp.damageSources().playerAttack(sp), 5);
            it.setHealth(1);
            it.invulnerableTime = 0;
            it.hurt(sp.damageSources().playerAttack(sp), 5000);
            say("he can be let go, and it's noted", Realms.done(sp, "kudaki") && !it.isAlive(), it.getHealth());
        });
        shot(90, "kuda_dying");
        server(60, sp -> {
            sp.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(com.ssbleach.item.ModItems.GATHERED_FACES.get()));
            sp.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(com.ssbleach.item.ModItems.TENTH_PIECE.get()));
        });
        client(1, mc -> mc.options.hideGui = false);
        shot(10, "nine_hands");
        client(1, mc -> mc.options.hideGui = true);
        client(1, mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
        server(1, com.ssbleach.nine.Gathered::call);
        shot(14, "nine_faces");
        client(1, mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
        server(5, sp -> {
            com.ssbleach.rematch.Rematches.grant(sp, 3);
            com.ssbleach.net.Net.glass(sp, com.ssbleach.rematch.Rematches.look(sp));
        });
        client(20, mc -> mc.options.hideGui = false);
        shot(10, "nine_glass");
        client(1, mc -> mc.setScreen(null));
    }

    private static void targets(ServerPlayer sp) {
        int y = sp.serverLevel().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, 900, 900);
        for (double[] p : new double[][]{{0, 3.4}, {-2.4, 7}, {2.4, 7}, {-1, 11}, {3.6, 6}}) {
            var h = net.minecraft.world.entity.EntityType.HUSK.create(sp.serverLevel());
            h.goalSelector.removeAllGoals(g -> true);
            h.targetSelector.removeAllGoals(g -> true);
            h.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(640);
            h.setHealth(640);
            h.moveTo(sp.getX() + p[0], y, sp.getZ() + p[1], 180, 0);
            sp.serverLevel().addFreshEntity(h);
        }
    }

    private static void one(String n, int state, int slot, int first, int second, java.util.function.Function<ServerPlayer, net.minecraft.world.item.ItemStack> blade) {
        server(24, sp -> {
            sp.setItemInHand(InteractionHand.MAIN_HAND, blade.apply(sp));
            husks(sp);
            com.ssbleach.magic.SpellProbe.rest(sp);
        });
        client(4, mc -> com.ssbleach.client.MoveHudProbe.hold(false));
        if (state > 0) {
            tap(8, state == 1 ? 96 : 89, false);
            server(6, sp -> say(n + ": the key releases it", com.ssbleach.zanpakuto.Moves.state(sp) == state, com.ssbleach.zanpakuto.Moves.state(sp)));
        }
        client(12, mc -> com.ssbleach.client.MoveHudProbe.hold(true));
        tap(2, DIGITS[slot], true);
        shot(first, "move_" + n + "_a");
        shot(second, "move_" + n + "_b");
        client(1, mc -> com.ssbleach.client.MoveHudProbe.hold(false));
        server(30, sp -> {
            var all = sp.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.monster.Husk.class, sp.getBoundingBox().inflate(40)).stream().map(h -> Math.round(640 - h.getHealth())).toList();
            say(n + " works", n.equals("guard") || all.stream().mapToInt(i -> i).sum() > 5, all);
        });
    }

    private static long since;

    /** How long a picture takes with a true Bankai open, both ways. */
    private static void lag() {
        for (String what : new String[] {"none", "ground", "host", "aspect", "creatures"}) {
            if (System.getProperty("ssbleach.domain").equals("lag2") && !what.equals("creatures") || System.getProperty("ssbleach.domain").equals("lag4") && !what.equals("aspect")) {
                continue;
            }
            server(20, sp -> {
                sp.setInvulnerable(true);
                PlayerSoulApi.setRank(sp, Rank.DIVINE);
                PlayerSoulApi.setEssence(sp, 9999);
                sp.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.Entity.class, sp.getBoundingBox().inflate(60), e -> !(e instanceof net.minecraft.world.entity.player.Player)).forEach(net.minecraft.world.entity.Entity::discard);
                com.ssbleach.zanpakuto.DevAccess.scenes(false);
                com.ssbleach.zanpakuto.Scenes.want(sp, false);
                com.shadowslavemod.api.transform.TransformationApi.end(sp, "test");
                com.ssbleach.combat.Ongoing.stop(sp, "ace");
                com.ssbleach.zanpakuto.DevAccess.release(sp, 0);
                sp.connection.teleport(900.5, sp.getY(), 900.5, 0, 14);
                if (what.equals("creatures")) {
                    double x = -7.5;
                    for (String n : new String[] {"lesser_hollow", "adjuchas", "countsworn", "meridian", "kazoe", "wakeful", "tethered"}) {
                        var m = (net.minecraft.world.entity.Mob) net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getValue(com.ssbleach.SsBleach.id(n)).create(sp.serverLevel());
                        m.setNoAi(true);
                        m.moveTo(900.5 + x, sp.getY(), 911.5, 180, 0);
                        m.setYBodyRot(180);
                        m.setYHeadRot(180);
                        sp.serverLevel().addFreshEntity(m);
                        x += 2.6;
                    }
                    for (int i = 0; i < 3; i++) {
                        var v = com.ssbleach.hollow.ModEntities.COMRADE.get().create(sp.serverLevel());
                        v.setNoAi(true);
                        v.moveTo(898.5 + i * 2, sp.getY(), 905.5, 180, 0);
                        v.setYBodyRot(180);
                        v.setYHeadRot(180);
                        sp.serverLevel().addFreshEntity(v);
                    }
                } else if (what.equals("aspect")) {
                    PlayerSoulApi.setAspect(sp, com.ssbleach.SsBleach.id("bone_colossus"));
                    PlayerSoulApi.setCooldown(sp, new net.minecraft.resources.ResourceLocation("shadowslave", "addon_form"), 0);
                    com.shadowslavemod.api.transform.TransformationApi.start(sp, com.shadowslavemod.api.aspect.AspectRegistryApi.get(com.ssbleach.SsBleach.id("bone_colossus")).orElseThrow().transformation());
                } else if (!what.equals("none")) {
                    PlayerSoulApi.setAspect(sp, null);
                    sp.setItemInHand(InteractionHand.MAIN_HAND, com.ssbleach.zanpakuto.DevAccess.bladeFor(sp, Element.FLAME, what.equals("host") ? com.ssbleach.zanpakuto.Manifest.HOST : com.ssbleach.zanpakuto.Manifest.GROUND));
                    PlayerSoulApi.setCooldown(sp, com.ssbleach.SsBleach.id("own_ace"), 0);
                    say(what + " opens", com.ssbleach.zanpakuto.Ace.use(sp), "");
                }
            });
            client(40, mc -> {
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                mc.options.framerateLimit().set(260);
                mc.options.enableVsync().set(false);
            });
            if (System.getProperty("ssbleach.domain").equals("lag4")) {
                client(1, mc -> net.minecraftforge.client.ClientCommandHandler.runCommand("bleachgraphics auto"));
                client(1, mc -> say("starts high", com.ssbleach.client.CardProbe.at() == 3, mc.isWindowActive() + ""));
                client(400, mc -> { });
                client(1, mc -> say("goes down by itself", com.ssbleach.client.CardProbe.at() < 3, com.ssbleach.client.CardProbe.at() + " at " + mc.getFps()));
                shot(2, "lag_auto");
                client(1, mc -> net.minecraftforge.client.ClientCommandHandler.runCommand("bleachgraphics medium"));
                client(1, mc -> say("does as it's told", com.ssbleach.client.CardProbe.at() == 2, ""));
                client(1, mc -> net.minecraftforge.client.ClientCommandHandler.runCommand("bleachgraphics"));
                shot(60, "lag_medium");
                client(1, mc -> net.minecraftforge.client.ClientCommandHandler.runCommand("bleachgraphics high"));
                continue;
            }
            for (int off = 1; off >= 0; off--) {
                int o = off;
                boolean levels = System.getProperty("ssbleach.domain").equals("lag3");
                client(20, mc -> {
                    com.ssbleach.client.CardProbe.off(o == 1 && !levels);
                    if (levels) {
                        com.ssbleach.client.CardProbe.level(o == 1 ? 3 : 1);
                    }
                });
                client(levels ? 60 : 0, mc -> { });
                client(1, mc -> {
                    since = System.nanoTime();
                    FRAMES[0] = 0;
                });
                client(60, mc -> SsBleach.LOG.info("[real] lag {} {}: {} ms a picture, {} pictures", what, o == 1 ? "before" : "after", String.format("%.1f", (System.nanoTime() - since) / 1e6 / Math.max(1, FRAMES[0])), FRAMES[0]));
                shot(2, "lag_" + what + (o == 1 ? "_before" : "_after"));
            }
        }
    }

    private static final int[] FRAMES = {0};

    static {
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.TickEvent.RenderTickEvent e) -> {
            if (e.phase == net.minecraftforge.event.TickEvent.Phase.END) {
                FRAMES[0]++;
            }
        });
    }

    private static net.minecraftforge.common.util.FakePlayer other;

    /** Somebody to push against: a blade each, an Aspect each, and then a boss. */
    private static void clash() {
        for (int round = 0; round < 3; round++) {
            int k = round;
            server(20, sp -> {
                var w = sp.serverLevel();
                w.getEntitiesOfClass(net.minecraft.world.entity.Entity.class, sp.getBoundingBox().inflate(60), e -> !(e instanceof net.minecraft.world.entity.player.Player)).forEach(net.minecraft.world.entity.Entity::discard);
                sp.setInvulnerable(true);
                sp.removeAllEffects();
                sp.setHealth(k == 1 ? sp.getMaxHealth() * 0.3f : sp.getMaxHealth());
                PlayerSoulApi.setEssence(sp, 9999);
                PlayerSoulApi.setRank(sp, k == 1 ? Rank.SUPREME : Rank.SACRED);
                sp.connection.teleport(900.5, sp.getY(), 900.5, 0, 0);
                com.ssbleach.zanpakuto.DevAccess.scenes(false);
                com.ssbleach.zanpakuto.Scenes.want(sp, false);
                com.ssbleach.zanpakuto.DevAccess.release(sp, 0);
                com.ssbleach.zanpakuto.DevAccess.restBankai(sp);
                PlayerSoulApi.setCooldown(sp, new net.minecraft.resources.ResourceLocation("shadowslave", "addon_form"), 0);
                if (k == 1) {
                    PlayerSoulApi.setAspect(sp, com.ssbleach.SsBleach.id("lamplighter"));
                    com.shadowslavemod.api.transform.TransformationApi.start(sp, com.shadowslavemod.api.aspect.AspectRegistryApi.get(com.ssbleach.SsBleach.id("lamplighter")).orElseThrow().transformation());
                } else {
                    PlayerSoulApi.setAspect(sp, null);
                    sp.setItemInHand(InteractionHand.MAIN_HAND, com.ssbleach.zanpakuto.DevAccess.bladeOf(sp, k == 0 ? Element.FLAME : Element.STORM, Style.FANG, 0));
                    com.ssbleach.zanpakuto.DevAccess.bankai(sp, com.ssbleach.zanpakuto.DevAccess.of(sp.getMainHandItem()));
                }
                com.ssbleach.kin.Kindred.changed(sp);
            });
            server(30, sp -> {
                var w = sp.serverLevel();
                if (k == 2) {
                    other.moveTo(930.5, sp.getY(), 930.5, 0, 0);
                    var m = com.ssbleach.hollow.ModEntities.MERIDIAN.get().create(w);
                    m.moveTo(900.5, sp.getY(), 909.5, 180, 0);
                    m.setHealth(m.getMaxHealth() * 0.5f);
                    w.addFreshEntity(m);
                    return;
                }
                if (other == null) {
                    other = new net.minecraftforge.common.util.FakePlayer(w, new com.mojang.authlib.GameProfile(java.util.UUID.fromString("22222222-2222-3333-4444-555555555555"), "Rival")) {
                        @Override
                        public boolean canHarmPlayer(net.minecraft.world.entity.player.Player p) {
                            return true;
                        }
                    };
                    sp.server.getPlayerList().broadcastAll(net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket.createPlayerInitializing(java.util.List.of(other)));
                    other.moveTo(900.5, sp.getY(), 909.5, 180, 0);
                    w.addNewPlayer(other);
                }
                other.moveTo(900.5, sp.getY(), 909.5, 180, 0);
                Ladder.grant(other, 7);
                PlayerSoulApi.setRank(other, Rank.SUPREME);
                PlayerSoulApi.setEssence(other, 9999);
                if (k == 1) {
                    com.ssbleach.zanpakuto.DevAccess.release(other, 0);
                    PlayerSoulApi.setAspect(other, com.ssbleach.SsBleach.id("night_terror"));
                    com.shadowslavemod.api.transform.TransformationApi.start(other, com.shadowslavemod.api.aspect.AspectRegistryApi.get(com.ssbleach.SsBleach.id("night_terror")).orElseThrow().transformation());
                } else {
                    other.setItemInHand(InteractionHand.MAIN_HAND, com.ssbleach.zanpakuto.DevAccess.bladeOf(other, Element.ICE, Style.STEP, 0));
                    com.ssbleach.zanpakuto.DevAccess.bankai(other, com.ssbleach.zanpakuto.DevAccess.of(other.getMainHandItem()));
                }
                net.minecraftforge.event.ForgeEventFactory.onPlayerPostTick(other); // nothing else does it for somebody who isn't there
                com.ssbleach.kin.Kindred.changed(other);
            });
            server(50, sp -> {
                com.ssbleach.zanpakuto.Scenes.want(sp, true);
                sp.connection.teleport(900.5, sp.getY(), 900.5, 0, 0);
                com.ssbleach.zanpakuto.DevAccess.clashNow(sp);
                boolean on;
                if (k == 2) {
                    var m = sp.serverLevel().getEntitiesOfClass(com.ssbleach.hollow.Meridian.class, sp.getBoundingBox().inflate(40)).get(0);
                    m.moveTo(900.5, sp.getY(), 908.5, 180, 0);
                    m.now(com.ssbleach.hollow.Meridian.Move.STALK);
                    on = com.ssbleach.zanpakuto.DevAccess.clash(sp, m);
                } else {
                    other.moveTo(900.5, sp.getY(), 908.5, 180, 0);
                    com.ssbleach.zanpakuto.DevAccess.clashNow(other);
                    on = com.ssbleach.zanpakuto.DevAccess.clash(sp, other);
                }
                say("clash " + k + " begins", on || com.ssbleach.zanpakuto.DevAccess.clashState(sp) != 2, com.ssbleach.zanpakuto.DevAccess.clashState(sp));
            });
            int[] when = {14, 26, 32, 10, 6, 6};
            for (int i = 0; i < when.length; i++) {
                shot(when[i], "clash" + k + "_" + i);
            }
            server(40, sp -> say("clash " + k + " is over", com.ssbleach.zanpakuto.DevAccess.clashState(sp) == 2, com.ssbleach.zanpakuto.Clash.open(sp)));
        }
    }

    private static void domain() {
        server(1, sp -> {
            var w = sp.server.overworld();
            w.getChunk(56, 56);
            w.setDayTime(5000);
            w.setWeatherParameters(100000, 0, false, false);
            sp.setGameMode(GameType.SURVIVAL);
            sp.setInvulnerable(true);
            sp.getInventory().clearContent();
            PlayerSoulApi.setAspect(sp, null);
            PlayerSoulApi.setRank(sp, Rank.TRANSCENDENT);
            Ladder.grant(sp, 7);
            com.ssbleach.kin.KinProbe.become(sp, com.ssbleach.kin.Kin.REAPER);
            com.ssbleach.zanpakuto.Scenes.want(sp, true);
            com.ssbleach.zanpakuto.DevAccess.scenes(true);
            sp.serverLevel().getEntitiesOfClass(com.ssbleach.hollow.Hollow.class, new net.minecraft.world.phys.AABB(800, 100, 800, 1000, 319, 1000)).forEach(net.minecraft.world.entity.Entity::discard);
            sp.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, new ItemStack(net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(SsBleach.id("shihakusho_robe"))));
            sp.setItemSlot(net.minecraft.world.entity.EquipmentSlot.LEGS, new ItemStack(net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(SsBleach.id("shihakusho_hakama"))));
            sp.teleportTo(w, 900.5, w.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, 900, 900), 900.5, 0, 0);
        });
        client(100, mc -> {
            mc.setScreen(null);
            mc.gui.getChat().clearMessages(true);
            mc.options.setCameraType(CameraType.FIRST_PERSON);
        });
        String only = System.getProperty("ssbleach.domain");
        if (only.equals("clash")) {
            clash();
            client(10, Minecraft::stop);
            return;
        }
        if (only.startsWith("lag")) {
            lag();
            client(10, Minecraft::stop);
            return;
        }
        for (Element e : Element.values()) {
            String n = e.name().toLowerCase(java.util.Locale.ROOT);
            if (!only.equals("true") && !only.contains(n)) {
                continue;
            }
            double[] far = new double[1];
            server(10, sp -> {
                sp.removeAllEffects();
                sp.setHealth(sp.getMaxHealth());
                PlayerSoulApi.setEssence(sp, 9999);
                sp.setItemInHand(InteractionHand.MAIN_HAND, com.ssbleach.zanpakuto.DevAccess.bladeOf(sp, e, Style.values()[e.ordinal() % 4], 0));
                husks(sp);
                sp.connection.teleport(900.5, sp.getY(), 900.5, 0, 0);
                far[0] = sp.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.monster.Husk.class, sp.getBoundingBox().inflate(16)).stream().mapToDouble(h -> h.distanceTo(sp)).average().orElse(0);
                say(n + " opens", com.ssbleach.zanpakuto.DevAccess.bankai(sp, com.ssbleach.zanpakuto.DevAccess.of(sp.getMainHandItem())), "");
            });
            shot(34, "dom_" + n + "_a");
            shot(23, "dom_" + n + "_b");
            shot(8, "dom_" + n + "_c");
            shot(9, "dom_" + n + "_d");
            server(20, sp -> {
                double is = sp.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.monster.Husk.class, sp.getBoundingBox().inflate(30)).stream().mapToDouble(h -> h.distanceTo(sp)).average().orElse(0);
                say(n + " pushes them back", is > far[0] + 1.5, far[0] + " -> " + is);
            });
            poses("dom_" + n);
            client(1, mc -> {
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                mc.options.hideGui = false;
            });
            shot(6, "dom_" + n + "_own");
            server(2, sp -> say(n + " ends it", com.ssbleach.zanpakuto.Moves.use(sp, 4) && com.ssbleach.zanpakuto.Scenes.in(sp), ""));
            for (int q = 0; q < 6; q++) {
                client(3, mc -> SsBleach.LOG.info("[trace] {} f1 camera {} {} player {} {}", n, mc.gameRenderer.getMainCamera().getPosition(), mc.gameRenderer.getMainCamera().getXRot(), mc.player.position(), mc.getFrameTime()));
            }
            shot(1, "dom_" + n + "_f1");
            shot(26, "dom_" + n + "_f2");
            client(1, mc -> SsBleach.LOG.info("[trace] {} camera {} player {} invisible {} seen {}", n, mc.gameRenderer.getMainCamera().getPosition(), mc.player.position(), mc.player.isInvisible(), mc.getCameraEntity()));
            server(70, sp -> say(n + " is over", !com.ssbleach.zanpakuto.Release.inBankai(sp) && !com.ssbleach.zanpakuto.Scenes.in(sp), ""));
            client(40, mc -> say(n + ": and the sky's as it was", com.ssbleach.client.GlassProbe.sky() < 0.01f, com.ssbleach.client.GlassProbe.sky()));
        }
        for (int c = 0; c < com.ssbleach.zanpakuto.Scenes.CALLINGS.length; c++) {
            String n = com.ssbleach.zanpakuto.Scenes.CALLINGS[c];
            int world = c + 1;
            server(2, sp -> sp.serverLevel().getEntitiesOfClass(com.ssbleach.hollow.Hollow.class, new net.minecraft.world.phys.AABB(800, -64, 800, 1000, 319, 1000)).forEach(net.minecraft.world.entity.Entity::discard));
            if (!only.contains("aspects") && !only.contains(n)) {
                continue;
            }
            double[] far = new double[1];
            server(10, sp -> {
                sp.removeAllEffects();
                PlayerSoulApi.setRank(sp, Rank.SUPREME);
                PlayerSoulApi.setAspect(sp, SsBleach.id(n));
                sp.setHealth(sp.getMaxHealth());
                PlayerSoulApi.setEssence(sp, 9999);
                sp.setItemInHand(InteractionHand.MAIN_HAND, com.ssbleach.zanpakuto.DevAccess.bladeOf(sp, Element.values()[world % 8], Style.values()[world % 4], 0));
                husks(sp);
                com.ssbleach.zanpakuto.DevAccess.release(sp, 0);
                sp.connection.teleport(900.5, sp.getY(), 900.5, 0, 0);
                far[0] = sp.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.monster.Husk.class, sp.getBoundingBox().inflate(16)).stream().mapToDouble(h -> h.distanceTo(sp)).average().orElse(0);
                PlayerSoulApi.setCooldown(sp, new net.minecraft.resources.ResourceLocation("shadowslave", "addon_form"), 0);
                var form = com.shadowslavemod.api.aspect.AspectRegistryApi.get(SsBleach.id(n)).orElseThrow().transformation();
                var r = com.shadowslavemod.api.transform.TransformationApi.start(sp, form);
                say(n + " opens", form.equals(com.shadowslavemod.api.transform.TransformationApi.current(sp)) && com.ssbleach.zanpakuto.Scenes.in(sp) && com.ssbleach.zanpakuto.Scenes.worn(sp) == 0, r);
            });
            shot(64, "dom_" + n + "_b");
            shot(9, "dom_" + n + "_c");
            shot(9, "dom_" + n + "_d");
            server(20, sp -> say(n + " has its world", com.ssbleach.zanpakuto.Scenes.worn(sp) == world, com.ssbleach.zanpakuto.Scenes.worn(sp)));
            poses("dom_" + n);
            client(1, mc -> {
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                mc.options.hideGui = false;
            });
            server(14, sp -> {
                PlayerSoulApi.setEssence(sp, 9999);
                sp.getCooldowns();
                PlayerSoulApi.setCooldown(sp, com.shadowslavemod.api.aspect.AspectRegistryApi.get(SsBleach.id(n)).orElseThrow().ability(4), 0);
                com.shadowslavemod.aspect.Abilities.tryUse(sp, 4);
                say(n + " is filmed", com.ssbleach.zanpakuto.Scenes.in(sp), "");
            });
            shot(1, "dom_" + n + "_f1");
            shot(20, "dom_" + n + "_f2");
            server(60, sp -> com.shadowslavemod.api.transform.TransformationApi.end(sp, "test"));
            server(40, sp -> say(n + " is over", com.ssbleach.zanpakuto.Scenes.worn(sp) == 0, ""));
            client(10, mc -> say(n + ": and the sky's as it was", com.ssbleach.client.GlassProbe.sky() < 0.01f, com.ssbleach.client.GlassProbe.sky()));
        }
        if (only.contains("creative")) { // the way somebody would open it: with E
            server(10, sp -> sp.setGameMode(net.minecraft.world.level.GameType.CREATIVE));
            client(10, mc -> mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player)));
            client(10, mc -> {
                say("it opens", mc.screen instanceof net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen, mc.screen);
                for (var m : net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen.class.getDeclaredMethods()) {
                    if (m.getParameterCount() == 1 && m.getParameterTypes()[0] == net.minecraft.world.item.CreativeModeTab.class && m.getReturnType() == void.class) {
                        try {
                            m.setAccessible(true);
                            m.invoke(mc.screen, com.ssbleach.item.ModItems.TAB.get());
                        } catch (ReflectiveOperationException x) {
                            say("our tab", false, x);
                        }
                    }
                }
            });
            shot(20, "creative");
            client(5, mc -> mc.setScreen(null));
        }
        if (only.contains("nine")) {
            nine(only);
        }
        if (only.contains("evolve")) {
            Object[][] who = {{Kin.REAPER, 0}, {Kin.REAPER, 1}, {Kin.REAPER, 2}, {Kin.REAPER, 3}, {Kin.HOLLOW, 3}, {Kin.UNMASKED, 3}, {Kin.WAKEFUL, 3}, {Kin.KEEPSAKER, 3}, {Kin.BEARER, 3}};
            for (int i = 0; i < who.length; i++) {
                Object[] v = who[i];
                String n = "evo_" + i;
                server(20, sp -> {
                    husks(sp);
                    sp.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.monster.Husk.class, sp.getBoundingBox().inflate(90)).forEach(net.minecraft.world.entity.Entity::discard);
                    PlayerSoulApi.setAspect(sp, null);
                    PlayerSoulApi.setRank(sp, Rank.TRANSCENDENT);
                    com.ssbleach.kin.KinProbe.become(sp, (Kin) v[0]);
                    com.ssbleach.kin.Evolution.set(sp, (int) v[1]);
                    sp.setItemInHand(InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(v[1].equals(0) ? com.ssbleach.item.ModItems.HOGYOKU.get() : com.ssbleach.item.ModItems.HOGYOKU_FRAGMENT.get()));
                });
                client(1, mc -> {
                    mc.setScreen(null);
                    mc.options.fov().set(34);
                    mc.options.hideGui = true;
                    mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                });
                shot(40, n + "_front");
                client(1, mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
                shot(6, n + "_back");
                if (i == 0) {
                    server(1, sp -> {
                        com.ssbleach.kin.Evolution.use(sp, sp.getMainHandItem());
                        com.ssbleach.kin.Evolution.use(sp, sp.getMainHandItem());
                    });
                    client(1, mc -> {
                        mc.options.fov().set(60);
                        mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                    });
                    shot(16, n + "_go1");
                    shot(18, n + "_go2");
                    shot(8, n + "_go3");
                }
            }
            client(1, mc -> {
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                mc.options.fov().set(70);
                mc.options.hideGui = false;
            });
            shot(10, "evo_hand");
            server(5, com.ssbleach.kin.Kindred::open);
            shot(10, "evo_sheet");
        }
        for (Form f : Form.values()) {
            String n = f.id();
            if (!only.contains("forms") && !(only.contains("once") && f.once()) && !only.contains(n)) {
                continue;
            }
            server(30, sp -> {
                sp.removeAllEffects();
                PlayerSoulApi.setAspect(sp, null);
                PlayerSoulApi.setRank(sp, Rank.SUPREME);
                com.ssbleach.kin.KinProbe.become(sp, f == Form.VASTO_LORDE ? com.ssbleach.kin.Kin.HOLLOW : f == Form.SEGUNDA || f == Form.CHO ? com.ssbleach.kin.Kin.UNMASKED : f == Form.HAKUYOKU ? com.ssbleach.kin.Kin.WAKEFUL : f == Form.GATTAI ? com.ssbleach.kin.Kin.BEARER : com.ssbleach.kin.Kin.REAPER);
                com.ssbleach.kin.KinProbe.rested(sp);
                com.ssbleach.zanpakuto.DevAccess.formsRest(sp);
                com.ssbleach.zanpakuto.DevAccess.giveHell(sp, f == Form.HELL);
                sp.setHealth(sp.getMaxHealth());
                PlayerSoulApi.setEssence(sp, 9999);
                sp.setItemInHand(InteractionHand.MAIN_HAND, com.ssbleach.zanpakuto.DevAccess.bladeOf(sp, Element.values()[(f.ordinal() + 3) % 8], Style.values()[f.ordinal() % 3], 0));
                sp.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.monster.Husk.class, sp.getBoundingBox().inflate(90)).forEach(net.minecraft.world.entity.Entity::discard);
                com.ssbleach.zanpakuto.DevAccess.release(sp, 0);
                sp.connection.teleport(900.5, sp.getY(), 900.5, 0, 0);
            });
            client(40, mc -> mc.setScreen(null));
            client(1, mc -> mc.setScreen(null));
            server(1, sp -> {
                if (f == Form.SEGUNDA) {
                    com.ssbleach.kin.Kindred.power(sp);
                }
                if (f == Form.VASTO_LORDE) {
                    sp.setInvulnerable(false);
                    sp.invulnerableTime = 0;
                    sp.hurt(sp.damageSources().generic(), 100000);
                    sp.setInvulnerable(true);
                } else {
                    if (f.once()) {
                        com.ssbleach.zanpakuto.DevAccess.give(sp, f, true);
                        com.ssbleach.zanpakuto.DevAccess.pick(sp, f);
                        com.ssbleach.zanpakuto.DevAccess.sure(sp);
                    }
                    Forms.press(sp);
                }
                say(n + " opens, with no scene", Forms.on(sp) == f && !com.ssbleach.zanpakuto.Scenes.in(sp), "");
            });
            client(1, mc -> {
                mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                mc.options.hideGui = true;
                mc.options.fov().set(40);
            });
            client(1, mc -> com.ssbleach.SsBleach.LOG.info("[real] looking at {}", mc.screen));
            client(1, mc -> mc.setScreen(null));
            shot(8, "form_" + n + "_a");
            shot(6, "form_" + n + "_b");
            if (f == Form.CHO) {
                shot(30, "form_" + n + "_c");
                shot(50, "form_" + n + "_d");
                shot(4, "form_" + n + "_e");
            }
            server(20, sp -> say(n + " has its world", com.ssbleach.zanpakuto.Scenes.worn(sp) == com.ssbleach.zanpakuto.Scenes.CALLINGS.length + 1 + f.ordinal(), ""));
            poses("form_" + n);
            server(12, SquadShots::targets);
            server(1, sp -> say(n + " strikes", Forms.press(sp), ""));
            shot(f == Form.VASTO_LORDE ? 24 : f == Form.HELL ? 22 : f == Form.HAKUYOKU ? 66 : f == Form.SAIGO ? 17 : f == Form.GATTAI ? 24 : f == Form.CHO ? 40 : 11, "form_" + n + "_blow");
            client(1, mc -> {
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                mc.options.hideGui = false;
            });
            shot(10, "form_" + n + "_eyes");
            server(50, sp -> com.ssbleach.zanpakuto.DevAccess.endForm(sp));
        }
        client(10, Minecraft::stop);
    }

    /** Standing, running, crouching, and from behind. */
    private static void poses(String n) {
        server(1, sp -> sp.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.monster.Husk.class, sp.getBoundingBox().inflate(60)).forEach(net.minecraft.world.entity.Entity::discard));
        client(1, mc -> {
            mc.options.fov().set(34);
            mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            mc.options.hideGui = true;
        });
        shot(10, n + "_front");
        client(1, mc -> {
            mc.options.keyUp.setDown(true);
            mc.options.keySprint.setDown(true);
        });
        shot(11, n + "_run1");
        shot(3, n + "_run2");
        client(1, mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
        shot(3, n + "_run3");
        client(1, mc -> {
            mc.options.keyUp.setDown(false);
            mc.options.keySprint.setDown(false);
            mc.options.keyShift.setDown(true);
        });
        shot(14, n + "_low1");
        client(1, mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
        shot(6, n + "_low2");
        client(1, mc -> {
            mc.options.keyShift.setDown(false);
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        });
        shot(10, n + "_back");
        client(1, mc -> mc.options.fov().set(70));
    }

    private static void moves() {
        server(1, sp -> {
            var w = sp.server.overworld();
            w.getChunk(56, 56);
            w.setDayTime(3000);
            w.setWeatherParameters(100000, 0, false, false);
            sp.setGameMode(GameType.SURVIVAL);
            sp.setInvulnerable(true);
            sp.getInventory().clearContent();
            PlayerSoulApi.setAspect(sp, null);
            PlayerSoulApi.setRank(sp, Rank.TRANSCENDENT);
            Ladder.grant(sp, 7);
            com.ssbleach.kin.KinProbe.become(sp, com.ssbleach.kin.Kin.REAPER);
            com.ssbleach.zanpakuto.Scenes.want(sp, false);
            com.ssbleach.zanpakuto.DevAccess.scenes(false);
            sp.teleportTo(w, 900.5, w.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, 900, 900), 900.5, 0, 14);
        });
        client(100, mc -> {
            mc.setScreen(null);
            mc.gui.getChat().clearMessages(true);
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            com.ssbleach.client.MoveHudProbe.mode(false);
            for (var k : mc.options.keyMappings) { // the pack leaves these two alone, and Shadow Slave by itself doesn't
                int c = k.getKey().getValue();
                if ((c == 89 || c == 74) && !k.getName().startsWith("key.ssbleach")) {
                    SsBleach.LOG.info("[real] also on that key: {}", k.getName());
                    k.setKey(com.mojang.blaze3d.platform.InputConstants.UNKNOWN);
                }
            }
            net.minecraft.client.KeyMapping.resetMapping();
        });
        one("step", 0, 0, 2, 4, sp -> com.ssbleach.zanpakuto.DevAccess.bladeOf(sp, Element.ICE, Style.FANG, 0));
        one("guard", 0, 1, 2, 4, sp -> com.ssbleach.zanpakuto.DevAccess.bladeOf(sp, Element.ICE, Style.FANG, 0));
        server(20, sp -> { // and a real blow on a real person
            husks(sp);
            sp.setInvulnerable(false);
        });
        client(8, mc -> com.ssbleach.client.MoveHudProbe.hold(true));
        tap(2, DIGITS[1], true);
        server(4, sp -> {
            var h = sp.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.monster.Husk.class, sp.getBoundingBox().inflate(5)).get(0);
            float had = sp.getHealth();
            h.doHurtTarget(sp);
            say("a turned blade stops it", sp.getHealth() == had, had + " -> " + sp.getHealth());
        });
        server(6, sp -> {
            var h = sp.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.monster.Husk.class, sp.getBoundingBox().inflate(9)).stream().min(java.util.Comparator.comparingDouble(net.minecraft.world.entity.monster.Husk::getHealth)).orElseThrow();
            say("and gives one back", h.getHealth() < 640, h.getHealth());
            h.removeAllEffects(); // it was too weak to matter
            sp.invulnerableTime = 0;
            float had = sp.getHealth();
            h.doHurtTarget(sp);
            say("without it, it hurts", sp.getHealth() < had, had + " -> " + sp.getHealth());
            sp.setInvulnerable(true);
        });
        client(1, mc -> com.ssbleach.client.MoveHudProbe.hold(false));
        client(1, mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
        int[][] second = {{8, 8}, {6, 30}, {12, 16}, {4, 6}, {10, 8}, {12, 6}, {4, 10}, {4, 8}};
        for (Element e : Element.values()) {
            one("second_" + e.name().toLowerCase(java.util.Locale.ROOT), 1, 3, second[e.ordinal()][0], second[e.ordinal()][1], sp -> com.ssbleach.zanpakuto.DevAccess.bladeOf(sp, e, Style.values()[e.ordinal()], 0));
        }
        int[][] kind = {{8, 8}, {10, 14}, {6, 6}, {10, 20}, {7, 6}, {4, 4}, {3, 4}, {2, 5}};
        var kinds = com.ssbleach.zanpakuto.Manifest.values();
        for (int i = 0; i < 8; i++) {
            var m = kinds[i / 2];
            int slot = i % 2;
            Element e = Element.values()[(i * 3 + 1) % 8];
            one(m.name().toLowerCase(java.util.Locale.ROOT) + "_" + slot, 2, slot, kind[i][0], kind[i][1], sp -> com.ssbleach.zanpakuto.DevAccess.bladeFor(sp, e, m));
        }
        int[][] deep = {{8, 8}, {14, 12}, {12, 10}, {8, 30}, {4, 5}, {3, 4}, {4, 6}, {12, 14}, {8, 20}, {20, 32}, {8, 14}, {12, 30}, {3, 4}, {3, 5}, {6, 10}, {12, 12}};
        for (int i = 0; i < 16; i++) {
            Element e = Element.values()[i / 2];
            int slot = 2 + i % 2;
            one("deep_" + e.name().toLowerCase(java.util.Locale.ROOT) + "_" + i % 2, 2, slot, deep[i][0], deep[i][1], sp -> com.ssbleach.zanpakuto.DevAccess.bladeFor(sp, e, kinds[(e.ordinal() + 1) % 4]));
        }
        // the switch, and what the numbers do when nothing is held
        server(10, sp -> com.ssbleach.magic.SpellProbe.learn(sp, com.ssbleach.magic.Spell.NEEDLE));
        tap(10, 74, false);
        client(4, mc -> say("a key from long ago is put right", com.ssbleach.client.MoveHudProbe.old(), ""));
        shot(4, "spell_list");
        client(4, mc -> say("the switch means spells", com.ssbleach.client.MoveHudProbe.spells(), ""));
        client(2, mc -> com.ssbleach.client.MoveHudProbe.hold(true));
        shot(12, "move_spells");
        server(1, sp -> say("and the same key says one", com.ssbleach.magic.Spells.saying(sp), ""));
        client(4, mc -> com.ssbleach.client.MoveHudProbe.hold(false));
        tap(10, 74, false);
        client(4, mc -> say("and back again", !com.ssbleach.client.MoveHudProbe.spells(), ""));
        tap(4, 51, false);
        client(6, mc -> {
            say("alone, a number is a number", mc.player.getInventory().selected == 2, mc.player.getInventory().selected);
            mc.player.getInventory().selected = 0;
        });
        server(6, sp -> {
            sp.setItemInHand(InteractionHand.MAIN_HAND, com.ssbleach.zanpakuto.DevAccess.bladeFor(sp, Element.FLAME, com.ssbleach.zanpakuto.Manifest.GIANT));
        });
        client(6, mc -> mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player)));
        client(10, mc -> {
            var s = mc.player.getMainHandItem();
            s.getTooltipLines(mc.player, net.minecraft.world.item.TooltipFlag.NORMAL).forEach(c -> SsBleach.LOG.info("[real] tip {}", c.getString()));
            mc.setScreen(null);
        });
        client(10, Minecraft::stop);
    }

    private static void spells() {
        server(1, sp -> {
            sp.teleportTo(sp.server.getLevel(Seireitei.LEVEL), -28.5, 64, -12.5, 90, 4);
            sp.setGameMode(GameType.SURVIVAL);
            sp.setInvulnerable(true);
            sp.getInventory().clearContent();
            PlayerSoulApi.setAspect(sp, null);
            com.ssbleach.magic.SpellProbe.forget(sp);
            Ladder.grant(sp, 7);
            PlayerSoulApi.setRank(sp, Rank.TRANSCENDENT);
            sp.server.overworld().setDayTime(6000);
        });
        client(120, mc -> mc.setScreen(null));
        server(2, sp -> {
            Townsfolk who = sp.serverLevel().getEntitiesOfClass(Townsfolk.class, sp.getBoundingBox().inflate(12), e -> e.role() == Role.ARCHIVIST).stream().findFirst().orElse(null);
            say("Fumi is in", who != null, who);
            if (who != null) {
                sp.connection.teleport(who.getX() + 2, who.getY(), who.getZ(), 90, 4);
                who.interact(sp, InteractionHand.MAIN_HAND);
            }
        });
        press(40, 0);
        shot(170, "spell_shelf");
        press(2, 0);
        shot(170, "spell_about");
        press(2, 0);
        server(20, sp -> say("learned from her", com.ssbleach.magic.Spells.knows(sp, com.ssbleach.magic.Spell.NEEDLE), ""));
        client(2, mc -> mc.setScreen(null));
        server(5, sp -> {
            PlayerSoulApi.setRank(sp, Rank.DIVINE);
            for (var s : com.ssbleach.magic.Spell.values()) {
                if (!com.ssbleach.magic.Spells.knows(sp, s)) {
                    com.ssbleach.magic.SpellProbe.learn(sp, s);
                }
            }
            var w = sp.server.overworld();
            w.getChunk(56, 56);
            w.setDayTime(3000);
            sp.teleportTo(w, 900.5, w.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, 900, 900), 900.5, 0, 12);
        });
        client(100, mc -> {
            mc.gui.getChat().clearMessages(true);
            mc.options.setCameraType(CameraType.FIRST_PERSON);
        });
        int[][] when = {{1, 4}, {12, 14}, {4, 10}, {8, 14}, {13, 16}, {30, 27}, {8, 20}, {4, 20}, {10, 30}, {3, 8}, {14, 16}, {12, 30}, {3, 8}, {10, 20}};
        for (var s : com.ssbleach.magic.Spell.values()) {
            server(20, sp -> {
                com.ssbleach.combat.Ongoing.stop(sp, null);
                sp.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.Entity.class, sp.getBoundingBox().inflate(60), e -> !(e instanceof net.minecraft.world.entity.player.Player)).forEach(net.minecraft.world.entity.Entity::discard);
                sp.connection.teleport(900.5, sp.serverLevel().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, 900, 900), 900.5, 0, s.way == com.ssbleach.magic.Spell.Way.MENDING ? 24 : 12);
                com.ssbleach.magic.SpellProbe.rest(sp);
                PlayerSoulApi.setEssence(sp, 5000);
                sp.setHealth(sp.getMaxHealth() * 0.4f);
                if (s.way != com.ssbleach.magic.Spell.Way.MENDING) {
                    for (double[] p : new double[][]{{0, 8}, {-2.4, 9.5}, {2.4, 9.5}, {-1, 12}, {3.6, 7}}) {
                        var h = net.minecraft.world.entity.EntityType.HUSK.create(sp.serverLevel());
                        h.goalSelector.removeAllGoals(g -> true);
                        h.targetSelector.removeAllGoals(g -> true);
                        h.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(240);
                        h.setHealth(240);
                        h.moveTo(900.5 + p[0], sp.getY(), 900.5 + p[1], 180, 0);
                        sp.serverLevel().addFreshEntity(h);
                    }
                }
            });
            client(12, mc -> {
                com.ssbleach.client.SpellHudProbe.pick(s);
                com.ssbleach.client.SpellHudProbe.hold(true);
            });
            shot(Math.round(s.chant * 0.6f), "spell_" + s.id() + "_say");
            server(1, sp -> say(s.id() + " is being said", com.ssbleach.magic.Spells.saying(sp), ""));
            client(Math.round(s.chant * 0.4f) + 6, mc -> com.ssbleach.client.SpellHudProbe.hold(false));
            shot(when[s.ordinal()][0], "spell_" + s.id() + "_a");
            shot(when[s.ordinal()][1], "spell_" + s.id() + "_b");
            server(20, sp -> say(s.id() + " works", com.ssbleach.magic.SpellProbe.casts(sp, s) == 1, sp.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.monster.Husk.class, sp.getBoundingBox().inflate(40)).stream().map(h -> Math.round(240 - h.getHealth())).toList() + " " + Math.round(100 * sp.getHealth() / sp.getMaxHealth()) + "%"));
        }
        client(10, Minecraft::stop);
    }

    private static void masks() {
        server(1, sp -> {
            sp.teleportTo(sp.server.getLevel(Seireitei.LEVEL), 0.5, 64, 50.5, 180, 6);
            PlayerSoulApi.setRank(sp, Rank.TRANSCENDENT);
            sp.setGameMode(GameType.SURVIVAL);
            sp.setInvulnerable(true);
            sp.getInventory().clearContent();
            sp.setItemInHand(InteractionHand.MAIN_HAND, com.ssbleach.zanpakuto.DevAccess.realBlade(sp));
            com.ssbleach.kin.KinProbe.become(sp, com.ssbleach.kin.Kin.BEARER);
            com.ssbleach.kin.KinProbe.mask(sp, 3);
            com.ssbleach.kin.KinProbe.maskRested(sp);
            PlayerSoulApi.setEssence(sp, 200);
            sp.setShiftKeyDown(true);
            say("mask on", com.ssbleach.kin.Kindred.power(sp), "");
            sp.setShiftKeyDown(false);
        });
        client(60, mc -> {
            mc.setScreen(null);
            mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
        });
        shot(8, "mask_on");
        client(1, mc -> {
            mc.options.hideGui = true;
            mc.options.fov().set(30);
        });
        client(1, mc -> {
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(net.minecraftforge.eventbus.api.EventPriority.LOWEST, true, net.minecraftforge.event.entity.living.LivingAttackEvent.class, e -> {
                if (e.getEntity() instanceof ServerPlayer s) {
                    SsBleach.LOG.info("[real] attack {} {} cancelled {} at {} health {}", e.getSource().getMsgId(), e.getAmount(), e.isCanceled(), s.tickCount, s.getHealth());
                }
            });
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(net.minecraftforge.eventbus.api.EventPriority.LOWEST, true, net.minecraftforge.event.entity.living.LivingDamageEvent.class, e -> {
                if (e.getEntity() instanceof ServerPlayer s) {
                    SsBleach.LOG.info("[real] damage {} {} cancelled {} at {} health {}", e.getSource().getMsgId(), e.getAmount(), e.isCanceled(), s.tickCount, s.getHealth());
                }
            });
        });
        server(4, sp -> { // hurt until it comes
            com.ssbleach.kin.KinProbe.mask(sp, 7);
            sp.setShiftKeyDown(true);
            com.ssbleach.kin.Kindred.power(sp);
            sp.setShiftKeyDown(false);
            sp.connection.teleport(0.5, 64.5, 50.5, 180, 6);
            sp.setHealth(sp.getMaxHealth());
            sp.setInvulnerable(false);
        });
        shot(60, "rot_none");
        server(2, sp -> {
            say("no mask to begin with", !com.ssbleach.kin.Kindred.masked(sp), "");
            sp.invulnerableTime = 0;
            float had = sp.getHealth();
            say("hit", sp.hurt(sp.damageSources().generic(), sp.getMaxHealth() * 0.2f), had + " of " + sp.getMaxHealth() + " -> " + sp.getHealth());
            say("one blow isn't enough", !com.ssbleach.kin.Kindred.masked(sp), sp.getHealth());
        });
        for (int i = 0; i < 4; i++) {
            server(14, sp -> {
                if (!com.ssbleach.kin.Kindred.masked(sp)) {
                    sp.invulnerableTime = 0;
                    var from = sp.damageSources().generic();
                    boolean attack = net.minecraftforge.common.ForgeHooks.onPlayerAttack(sp, from, 9);
                    SsBleach.LOG.info("[real] try {} {} attack {} safe {} dead {} fire {}", sp.hurt(from, sp.getMaxHealth() * 0.2f), sp.getHealth(), attack, sp.isInvulnerableTo(from), sp.isDeadOrDying(), sp.isSleeping());
                }
            });
        }
        server(0, sp -> {
            say("a few more are", com.ssbleach.kin.Kindred.masked(sp), sp.getHealth());
            sp.setInvulnerable(true);
        });
        for (int i = 0; i < 6; i++) {
            shot(3, "rot_on" + i);
        }
        server(30, sp -> {
            sp.setShiftKeyDown(true);
            com.ssbleach.kin.Kindred.power(sp);
            sp.setShiftKeyDown(false);
        });
        for (int i = 0; i < 6; i++) {
            shot(4, "rot_off" + i);
        }
        server(30, sp -> {
            sp.setShiftKeyDown(true);
            com.ssbleach.kin.Kindred.power(sp);
            sp.setShiftKeyDown(false);
        });
        client(30, mc -> { });
        for (int i = 0; i < 6; i++) {
            var st = com.ssbleach.zanpakuto.Style.values()[i < 4 ? i : 0];
            int lvl = i < 4 ? 7 : i == 4 ? 3 : 1;
            for (int side = 0; side < 2; side++) {
                float yaw = side * 60;
                server(4, sp -> {
                    com.ssbleach.kin.KinProbe.mask(sp, lvl);
                    sp.setItemInHand(InteractionHand.MAIN_HAND, com.ssbleach.zanpakuto.DevAccess.bladeOf(sp, com.ssbleach.zanpakuto.Element.values()[st.ordinal() * 2 % 8], st, 0));
                    com.ssbleach.kin.Kindred.changed(sp);
                    sp.connection.teleport(0.5, 64.5, 50.5, 180 + yaw, 6);
                    sp.setYHeadRot(180 + yaw);
                });
                client(12, mc -> { });
                client(1, mc -> mc.options.setCameraType(side(yaw)));
                shot(3, "face" + lvl + "_" + st.name().toLowerCase(java.util.Locale.ROOT) + (yaw > 0 ? 1 : 0));
            }
        }
        server(4, sp -> {
            com.ssbleach.kin.KinProbe.become(sp, com.ssbleach.kin.Kin.REAPER);
            com.ssbleach.kin.KinProbe.mask(sp, 5);
            sp.connection.teleport(0.5, 64.5, 50.5, 180, 6);
            PlayerSoulApi.setAspect(sp, com.ssbleach.ichigo.Ichigo.ASPECT);
            PlayerSoulApi.setEssence(sp, 500);
            PlayerSoulApi.setSlotCooldown(sp, 3, 0);
            com.shadowslavemod.aspect.Abilities.tryUse(sp, 3);
        });
        client(20, mc -> say("the Hollow Mask can be seen", com.ssbleach.ichigo.HollowState.masked(mc.getSingleplayerServer().getPlayerList().getPlayers().get(0)), ""));
        shot(4, "face_ichigo");
        server(4, sp -> {
            com.shadowslavemod.aspect.Abilities.tryUse(sp, 3);
            com.ssbleach.kin.KinProbe.become(sp, com.ssbleach.kin.Kin.BEARER);
            com.ssbleach.kin.KinProbe.mask(sp, 3);
            com.ssbleach.kin.KinProbe.maskRested(sp);
            PlayerSoulApi.setEssence(sp, 200);
            sp.setShiftKeyDown(true);
            com.ssbleach.kin.Kindred.power(sp);
            sp.setShiftKeyDown(false);
        });
        client(1, mc -> {
            mc.options.hideGui = false;
            mc.options.fov().set(70);
        });
        server(2, com.ssbleach.kin.Kindred::open);
        shot(20, "mask_sheet");
        client(2, mc -> mc.setScreen(null));
        server(2, sp -> com.ssbleach.kin.KinProbe.wear(sp, 100000));
        shot(12, "mask_ever");
        server(2, com.ssbleach.kin.Kindred::open);
        shot(20, "mask_sheet_ever");
        client(2, mc -> mc.setScreen(null));
        server(2, sp -> sp.kill());
        client(40, mc -> {
            if (mc.player.isDeadOrDying()) {
                mc.player.respawn();
                mc.setScreen(null);
            }
        });
        server(60, sp -> say("it's still on after dying", sp.isAlive() && com.ssbleach.kin.Kindred.masked(sp), sp.getHealth()));
        shot(20, "mask_after");
        client(10, Minecraft::stop);
    }

    @SuppressWarnings("unchecked")
    static void tick(Minecraft mc, int t) {
        if (STEPS.isEmpty() && System.getProperty("ssbleach.domain") != null) {
            domain();
        } else if (STEPS.isEmpty() && Boolean.getBoolean("ssbleach.rematch")) {
            rematch();
        } else if (STEPS.isEmpty() && Boolean.getBoolean("ssbleach.study")) {
            study();
        } else if (STEPS.isEmpty() && Boolean.getBoolean("ssbleach.invasion")) {
            invasion();
        } else if (STEPS.isEmpty() && Boolean.getBoolean("ssbleach.moves")) {
            moves();
        } else if (STEPS.isEmpty() && Boolean.getBoolean("ssbleach.spells")) {
            spells();
        } else if (STEPS.isEmpty() && Boolean.getBoolean("ssbleach.masks")) {
            masks();
        } else if (STEPS.isEmpty()) {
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
