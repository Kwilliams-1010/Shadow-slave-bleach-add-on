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

/** A real player at the start of the road, in the middle of it and at the end. Left out of the jar. */
final class RoadShots {
    private static final AtomicInteger PENDING = new AtomicInteger();
    private static final List<Object[]> STEPS = new ArrayList<>();
    private static final List<LivingEntity> FOES = new ArrayList<>();
    private static final int[] ART = {22, 13, 8, 24, 5, 10, 8, 20}, WEAPON = {4, 5, 10, 6, 5, 6, 4, 8}, LAST = {44, 30, 25, 40, 29, 27, 34, 34};
    private static int at, waited;
    private static double y;
    private static float had, own;

    private RoadShots() {
    }

    private static void server(int after, Consumer<ServerPlayer> what) {
        STEPS.add(new Object[] {after, what, null});
    }

    private static void client(int after, Consumer<Minecraft> what) {
        STEPS.add(new Object[] {after, null, what});
    }

    private static void shot(int after, String n) {
        client(after, mc -> ScreenShots.shot(mc, "r_" + n));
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
            sp.setGameMode(GameType.SURVIVAL);
            sp.server.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_DOMOBSPAWNING).set(false, sp.server);
            sp.teleportTo(sp.server.overworld(), 900.5, sp.server.overworld().getHeight(Heightmap.Types.MOTION_BLOCKING, 900, 900), 900.5, 0, 0);
            sp.getInventory().clearContent();
            PlayerSoulApi.setRank(sp, Rank.SUPREME);
            com.ssbleach.realm.Realms.kept(sp).put("ssbleach", new net.minecraft.nbt.CompoundTag());
            com.ssbleach.realm.Ladder.grant(sp, 0);
            sp.getInventory().setItem(0, DevAccess.bladeOf(sp, Element.STORM, Style.STEP, 0));
            sp.getInventory().selected = 0;
        });
        for (int ch : new int[] {0, 2, 7}) {
            server(5, sp -> com.ssbleach.realm.Ladder.grant(sp, ch));
            client(90, mc -> mc.setScreen(new Tip(mc.player.getInventory().items.stream().filter(i -> ZanpakutoItem.ownedBy(i, mc.player)).findFirst().orElseThrow())));
            shot(5, "tip_" + ch);
            client(1, mc -> mc.setScreen(null));
        }
        server(5, sp -> com.ssbleach.realm.Ladder.grant(sp, 1));
        client(5, mc -> mc.player.connection.sendCommand("ssbleach story"));
        client(5, mc -> mc.setScreen(new net.minecraft.client.gui.screens.ChatScreen("")));
        shot(10, "story");
        client(1, mc -> mc.setScreen(null));
        for (var to : List.of(com.ssbleach.plummet.Plummet.LEVEL, com.ssbleach.court.CourtOfZero.LEVEL, com.ssbleach.seam.Seam.LEVEL)) {
            server(5, sp -> sp.teleportTo(sp.server.getLevel(to), 0.5, 120, 0.5, 0, 0)); // the way another mod would
            server(60, sp -> say("thrown into " + to.location().getPath() + ", they're home again", sp.level().dimension() == net.minecraft.world.level.Level.OVERWORLD, sp.level().dimension().location() + " " + sp.position()));
        }
        shot(1, "shut");
        server(5, sp -> sp.server.getCommands().performPrefixedCommand(sp.createCommandSourceStack().withPermission(2), "ssbleach court"));
        server(80, sp -> say("an operator's command still goes there", sp.level().dimension() == com.ssbleach.court.CourtOfZero.LEVEL, sp.level().dimension().location()));
        server(5, sp -> com.ssbleach.realm.Realms.goHome(sp));
        client(60, Minecraft::stop);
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
