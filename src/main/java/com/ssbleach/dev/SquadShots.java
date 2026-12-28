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

    private static CameraType side(float yaw) {
        return CameraType.THIRD_PERSON_FRONT;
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
        if (STEPS.isEmpty() && Boolean.getBoolean("ssbleach.spells")) {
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
