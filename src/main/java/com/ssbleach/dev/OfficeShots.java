package com.ssbleach.dev;

import com.mojang.blaze3d.platform.InputConstants;
import com.shadowslavemod.api.soul.PlayerSoulApi;
import com.shadowslavemod.soul.Rank;
import com.ssbleach.SsBleach;
import com.ssbleach.kin.Kin;
import com.ssbleach.kin.KinProbe;
import com.shadowslavemod.memory.Memories;
import com.ssbleach.office.Calling;
import com.ssbleach.office.Offices;
import com.ssbleach.zanpakuto.ZanpakutoItem;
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

/** A real player tries the town's nine Aspects, and calls a blade out of the Soul Sea. Left out of the jar. */
final class OfficeShots {
    private static final AtomicInteger PENDING = new AtomicInteger();
    private static final List<Object[]> STEPS = new ArrayList<>();
    private static final List<LivingEntity> FOES = new ArrayList<>();
    private static final int[] ART = {22, 13, 8, 24, 5, 10, 8, 20}, WEAPON = {4, 5, 10, 6, 5, 6, 4, 8}, LAST = {44, 30, 25, 40, 29, 27, 34, 34};
    private static int at, waited;
    private static double y;
    private static float had, own;

    private OfficeShots() {
    }

    private static void server(int after, Consumer<ServerPlayer> what) {
        STEPS.add(new Object[] {after, what, null});
    }

    private static void client(int after, Consumer<Minecraft> what) {
        STEPS.add(new Object[] {after, null, what});
    }

    private static void shot(int after, String n) {
        client(after, mc -> ScreenShots.shot(mc, "o_" + n));
    }

    private static void say(String what, boolean ok, Object detail) {
        SsBleach.LOG.info("[real] {} {} - {}", ok ? "PASS" : "FAIL", what, detail);
    }

    /** Everybody back where they were, and well again. */
    private static void stage(ServerPlayer sp, int out) {
        sp.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.Entity.class, new AABB(sp.blockPosition()).inflate(60), e -> !(e instanceof ServerPlayer)).forEach(e -> e.discard());
        FOES.clear();
        var z = com.ssbleach.zanpakuto.ZanpakutoItem.of(sp.getMainHandItem());
        sp.connection.teleport(900.5, y, 900.5, 0, z != null && (z.element() == Element.MOON || z.style() == Style.FANG) ? 14 : 14);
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
            sp.server.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_DAYLIGHT).set(false, sp.server);
            sp.getInventory().clearContent();
            PlayerSoulApi.setRank(sp, Rank.SUPREME);
            com.ssbleach.realm.Ladder.grant(sp, 7);
            com.ssbleach.zanpakuto.Scenes.want(sp, false);
            KinProbe.become(sp, Kin.REAPER);
        });
        server(100, sp -> sp.setGameMode(GameType.SURVIVAL));
        // ---- the Memory
        server(5, sp -> {
            sp.getInventory().setItem(3, DevAccess.bladeOf(sp, Element.STORM, Style.STEP, 0));
            sp.getInventory().selected = 3;
        });
        server(80, sp -> {
            say("the sword in hand turned into a Memory", memory(sp) && ZanpakutoItem.of(sp.getMainHandItem()) != null && ZanpakutoItem.ownedBy(sp.getMainHandItem(), sp), sp.getMainHandItem().getHoverName().getString() + " " + sp.getMainHandItem().getTag());
            sp.setHealth(sp.getMaxHealth());
        });
        shot(20, "memory_hand");
        server(5, sp -> Memories.dismiss(sp, at(sp)));
        server(70, sp -> {
            say("put away, it stays away", !com.ssbleach.zanpakuto.ZanpakutoEvents.carries(sp), "");
            Memories.summon(sp, at(sp));
            say("and comes when called", com.ssbleach.zanpakuto.ZanpakutoEvents.carries(sp), "");
            var all = com.shadowslavemod.api.ShadowSlaveApi.soul(sp).orElseThrow().getMemories();
            all.add(0, all.remove(at(sp)));
            for (int i = 0; i < 3; i++) {
                com.shadowslavemod.memory.Accretion.add(sp, all.get(0), 60);
            }
            com.shadowslavemod.api.ShadowSlaveApi.sync(sp);
        });
        client(10, mc -> mc.setScreen(new com.shadowslavemod.client.SoulSeaScreen()));
        shot(20, "soul_sea");
        client(1, mc -> mc.setScreen(null));
        server(5, sp -> say("it has grown", com.ssbleach.zanpakuto.Bond.grown(sp.getInventory().items.stream().filter(i -> ZanpakutoItem.ownedBy(i, sp)).findFirst().orElseThrow()) > 0, ""));
        client(5, mc -> mc.setScreen(new Tip(mc.player.getInventory().items.stream().filter(i -> ZanpakutoItem.ownedBy(i, mc.player)).findFirst().orElseThrow())));
        shot(5, "tip");
        client(1, mc -> mc.setScreen(null));
        server(5, sp -> sp.kill());
        client(30, mc -> mc.player.respawn());
        client(30, mc -> mc.setScreen(null));
        server(40, sp -> say("it's there again after dying", com.ssbleach.zanpakuto.ZanpakutoEvents.carries(sp) && memory(sp), sp.getInventory().items.stream().filter(i -> !i.isEmpty()).toList()));
        server(5, sp -> {
            sp.getInventory().clearContent();
            sp.setItemInHand(InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(com.ssbleach.item.ModItems.ASAUCHI.get()));
            PlayerSoulApi.setRank(sp, Rank.ASCENDED);
        });
        client(20, mc -> com.ssbleach.client.ClientQuiz.openAsauchi());
        client(10, mc -> pick(mc, 8));
        shot(6, "asauchi");
        client(1, mc -> pick(mc, 13));
        shot(6, "asauchi_weak");
        client(1, mc -> mc.setScreen(null));
        client(5, mc -> {
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            mc.options.fov().set(80);
            mc.options.hideGui = true;
        });
        // ---- the Aspects
        /* when each looks its best */ int[][] when = {{15, 6, 40, 7, 63}, {5, 6, 30, 22, 47}, {5, 14, 14, 14, 47}, {4, 40, 5, 5, 31}, {8, 8, 25, 12, 38}, {4, 5, 24, 74, 40}, {6, 9, 30, 40, 40}, {10, 6, 8, 16, 32}, {6, 8, 40, 18, 40}, {5, 9, 40, 9, 59}, {8, 7, 40, 14, 55}, {6, 5, 20, 12, 46}, {5, 6, 14, 14, 30}, {6, 6, 40, 6, 64}, {6, 5, 40, 34, 66},
            {5, 8, 20, 18, 55}, {5, 5, 16, 15, 64}, {8, 12, 30, 30, 50}, {8, 16, 20, 24, 72}, {10, 24, 20, 20, 72}, {8, 14, 10, 16, 64}};
        for (int k = 0; k < Offices.ALL.size(); k++) {
            Calling c = Offices.ALL.get(k);
            int[] at = when[k];
            String n = c.id.getPath();
            if (!("," + System.getProperty("ssbleach.office", "true") + ",").matches(".*,(true|" + n + ")?,.*")) {
                continue;
            }
            server(1, sp -> {
                PlayerSoulApi.setRank(sp, Rank.SUPREME);
                say(n + " can be carried", PlayerSoulApi.setAspect(sp, c.id), PlayerSoulApi.aspect(sp));
                sp.setItemInHand(InteractionHand.MAIN_HAND, DevAccess.bladeOf(sp, Element.values()[(Offices.ALL.indexOf(c) + 3) % 8], Style.FANG, 0));
            });
            for (int slot = 0; slot < 5; slot++) {
                int s = slot;
                server(5, sp -> {
                    stage(sp, 0);
                    if (s == 1 && n.equals("lamplighter")) { // it needs one to go to
                        com.shadowslavemod.aspect.Abilities.tryUse(sp, 0);
                    }
                });
                server(14, sp -> {
                    float had = PlayerSoulApi.essence(sp);
                    com.shadowslavemod.aspect.Abilities.tryUse(sp, s);
                    say(n + " " + s + " goes", PlayerSoulApi.essence(sp) < had, had + " -> " + PlayerSoulApi.essence(sp));
                    if (n.equals("bell_ringer") && s == 3 || n.equals("wirewalker") && s == 3 || n.equals("weighmaster") && s == 2 || n.equals("gravekeeper") && s == 1) {
                        sp.invulnerableTime = 0;
                        float was = sp.getHealth();
                        sp.hurt(sp.damageSources().mobAttack(FOES.get(0)), 20);
                        say(n + " " + s + " takes some of it", was - sp.getHealth() < 14, was - sp.getHealth());
                    }
                });
                shot(at[slot], n + "_" + slot);
                server(150 - at[slot], sp -> {
                    boolean harmless = n.equals("lamplighter") && s == 2 || n.equals("kite_runner") && s == 1 || n.equals("tidewright") && s == 1 || n.equals("swordstorm") && s == 2 || n.equals("hydra") && (s == 1 || s == 2);
                    say(n + " " + s + " hurts", harmless || OfficeShots.had - total() > 5, Math.round(OfficeShots.had - total()) + " on " + struck() + ", self " + own + " -> " + sp.getHealth());
                });
            }
            server(5, sp -> {
                stage(sp, 0);
                PlayerSoulApi.setCooldown(sp, new net.minecraft.resources.ResourceLocation("shadowslave", "addon_form"), 0);
                say(n + " Bankai", com.shadowslavemod.api.transform.TransformationApi.start(sp, c.bankai).toString(), com.shadowslavemod.api.transform.TransformationApi.current(sp));
            });
            shot(128, n + "_bankai");
            server(1, sp -> { // the opening throws them a long way, and these don't walk back
                for (int i = 0; i < FOES.size(); i++) {
                    FOES.get(i).moveTo(sp.getX() - 4 + 2 * i, sp.getY(), sp.getZ() + 4, 180, 0);
                }
            });
            server(110, sp -> {
                say(n + " Bankai hurts", OfficeShots.had - total() > 10, Math.round(OfficeShots.had - total()) + " on " + struck());
                com.shadowslavemod.api.transform.TransformationApi.end(sp, "test");
            });
        }
        client(10, Minecraft::stop);
    }

    private static final class Tip extends net.minecraft.client.gui.screens.Screen {
        private final net.minecraft.world.item.ItemStack s;

        Tip(net.minecraft.world.item.ItemStack s) {
            super(net.minecraft.network.chat.Component.empty());
            this.s = s;
        }

        @Override
        public void render(net.minecraft.client.gui.GuiGraphics g, int x, int y, float t) {
            renderBackground(g);
            g.renderTooltip(font, s, 10, 30);
        }
    }

    private static void say(String what, String result, Object detail) {
        SsBleach.LOG.info("[real] {} - {} {}", what, result, detail);
    }

    private static void pick(Minecraft mc, int n) {
        int k = 0;
        for (var w : mc.screen.children()) {
            if (w instanceof net.minecraft.client.gui.components.AbstractButton b && !(w instanceof net.minecraft.client.gui.components.Button) && k++ == n) {
                b.onPress();
                return;
            }
        }
    }

    private static int at(ServerPlayer sp) {
        var all = com.shadowslavemod.api.ShadowSlaveApi.soul(sp).orElseThrow().getMemories();
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).id.equals(com.ssbleach.zanpakuto.Bond.ID)) {
                return i;
            }
        }
        return -1;
    }

    private static boolean memory(ServerPlayer sp) {
        return sp.getInventory().items.stream().anyMatch(s -> com.ssbleach.zanpakuto.Bond.ID.equals(com.shadowslavemod.memory.MemoryDef.memoryId(s)));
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
