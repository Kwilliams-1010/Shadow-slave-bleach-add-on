package com.ssbleach.dev;

import com.ssbleach.SsBleach;
import com.ssbleach.client.QuizScreen;
import com.ssbleach.item.ModItems;
import com.ssbleach.zanpakuto.DevAccess;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;

/** Pictures of the add-on's screens, for checking them by eye. Left out of the finished jar. */
public final class ScreenShots {
    private static int ticks;

    public static void attach() {
        MinecraftForge.EVENT_BUS.addListener(ScreenShots::tick);
    }

    private static void tick(TickEvent.ClientTickEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (e.phase != TickEvent.Phase.END || mc.getOverlay() != null && ticks < 142 || ticks == 0 && mc.screen == null) {
            return;
        }
        switch (++ticks) {
            case 40 -> {
                if (Boolean.getBoolean("ssbleach.sounds") || Boolean.getBoolean("ssbleach.squads") || Boolean.getBoolean("ssbleach.kinds") || Boolean.getBoolean("ssbleach.gallery") || Boolean.getBoolean("ssbleach.scenes") || Boolean.getBoolean("ssbleach.road") || Boolean.getBoolean("ssbleach.spawns") || Boolean.getBoolean("ssbleach.offices") || Boolean.getBoolean("ssbleach.arts") || Boolean.getBoolean("ssbleach.forms") || Boolean.getBoolean("ssbleach.within") || Boolean.getBoolean("ssbleach.races") || Boolean.getBoolean("ssbleach.palace") || Boolean.getBoolean("ssbleach.plummet") || Boolean.getBoolean("ssbleach.watch") || Boolean.getBoolean("ssbleach.court") || Boolean.getBoolean("ssbleach.elders") || Boolean.getBoolean("ssbleach.forest") || Boolean.getBoolean("ssbleach.powers") || Boolean.getBoolean("ssbleach.desert") || Boolean.getBoolean("ssbleach.town")) {
                    ticks = 140;
                } else {
                    mc.setScreen(new QuizScreen());
                }
            }
            case 60 -> shot(mc, "quiz1");
            case 61 -> ((AbstractButton) mc.screen.children().get(0)).onPress();
            case 80 -> shot(mc, "quiz2");
            case 81 -> mc.setScreen(new Blades());
            case 100 -> shot(mc, "blades");
            case 101 -> com.shadowslavemod.client.GuideScreen.open();
            case 120 -> shot(mc, "guide");
            case 121 -> openHandbook();
            case 140 -> shot(mc, "handbook");
            case 141 -> mc.createWorldOpenFlows().loadLevel(new TitleScreen(), "shots");
            default -> inWorld(mc);
        }
    }

    private static int world;

    /** Dresses the player up and takes pictures from the front, the back and their own eyes. */
    private static void inWorld(Minecraft mc) {
        if (ticks < 142) {
            return;
        }
        if (mc.player == null || mc.getSingleplayerServer() == null) {
            if (ticks % 40 == 0 && mc.screen != null) {
                SsBleach.LOG.info("[screens] waiting on {}", mc.screen);
                if (mc.screen instanceof net.minecraft.client.gui.screens.BackupConfirmScreen || mc.screen instanceof net.minecraft.client.gui.screens.ConfirmScreen) {
                    int skip = mc.screen instanceof net.minecraft.client.gui.screens.BackupConfirmScreen ? 1 : 0;
                    mc.screen.children().stream().filter(AbstractButton.class::isInstance).map(AbstractButton.class::cast).skip(skip).findFirst().ifPresent(AbstractButton::onPress);
                }
            }
            return;
        }
        mc.options.pauseOnLostFocus = false;
        mc.gui.getChat().clearMessages(true);
        mc.getToasts().clear();
        if (Boolean.getBoolean("ssbleach.spawns")) {
            SpawnShots.tick(mc, ++world);
            return;
        }
        if (mc.player != null && mc.player.isDeadOrDying()) { // left over from an earlier tour
            mc.player.respawn();
            mc.setScreen(null);
            return;
        }
        if (Boolean.getBoolean("ssbleach.scenes")) {
            SceneShots.tick(mc, ++world);
            return;
        }
        if (Boolean.getBoolean("ssbleach.gallery") && Boolean.getBoolean("ssbleach.fixes")) {
            FixShots.tick(mc, ++world);
            return;
        }
        if (Boolean.getBoolean("ssbleach.gallery") && Boolean.getBoolean("ssbleach.wide")) {
            WideShots.tick(mc, ++world);
            return;
        }
        if (Boolean.getBoolean("ssbleach.gallery") && Boolean.getBoolean("ssbleach.sizes")) {
            SizeShots.tick(mc, ++world);
            return;
        }
        if (Boolean.getBoolean("ssbleach.gallery")) {
            Gallery.tick(mc, ++world);
            return;
        }
        if (Boolean.getBoolean("ssbleach.road")) {
            RoadShots.tick(mc, ++world);
            return;
        }
        if (Boolean.getBoolean("ssbleach.offices")) {
            OfficeShots.tick(mc, ++world);
            return;
        }
        if (Boolean.getBoolean("ssbleach.sounds")) {
            SoundShots.tick(mc, ++world);
            return;
        }
        if (Boolean.getBoolean("ssbleach.squads")) {
            SquadShots.tick(mc, ++world);
            return;
        }
        if (Boolean.getBoolean("ssbleach.kinds")) {
            KindShots.tick(mc, ++world);
            return;
        }
        if (Boolean.getBoolean("ssbleach.arts")) {
            ArtShots.tick(mc, ++world);
            return;
        }
        if (Boolean.getBoolean("ssbleach.forms")) {
            FormShots.tick(mc, ++world);
            return;
        }
        if (Boolean.getBoolean("ssbleach.within")) {
            WithinShots.tick(mc, ++world);
            return;
        }
        if (Boolean.getBoolean("ssbleach.races")) {
            KinShots.tick(mc, ++world);
            return;
        }
        if (Boolean.getBoolean("ssbleach.palace")) {
            PalaceShots.tick(mc, ++world);
            return;
        }
        if (Boolean.getBoolean("ssbleach.plummet")) {
            PlummetShots.tick(mc, ++world);
            return;
        }
        if (Boolean.getBoolean("ssbleach.watch")) {
            WatchShots.tick(mc, ++world);
            return;
        }
        if (Boolean.getBoolean("ssbleach.court")) {
            CourtShots.tick(mc, ++world);
            return;
        }
        if (Boolean.getBoolean("ssbleach.elders")) {
            ElderShots.tick(mc, ++world);
            return;
        }
        if (Boolean.getBoolean("ssbleach.forest")) {
            ForestShots.tick(mc, ++world);
            return;
        }
        if (Boolean.getBoolean("ssbleach.powers")) {
            PowerShots.tick(mc, ++world);
            return;
        }
        if (Boolean.getBoolean("ssbleach.town")) {
            TownShots.tick(mc, ++world);
            return;
        }
        if (++world > 1 && Boolean.getBoolean("ssbleach.desert")) {
            Desert.tick(mc, world);
            return;
        }
        switch (world) {
            case 60 -> dress(mc, ModItems.ROBE.get(), 0);
            case 61, 122 -> mc.setScreen(null);
            case 90 -> shot(mc, "world_robe_hand");
            case 91, 151 -> mc.setScreen(new Mannequin());
            case 110 -> shot(mc, "model_robe");
            case 121 -> dress(mc, ModItems.CAPTAINS_HAORI.get(), 1);
            case 150 -> shot(mc, "world_haori_hand");
            case 170 -> shot(mc, "model_haori");
            case 171 -> mc.setScreen(new Solids());
            case 190 -> shot(mc, "solids");
            case 191 -> mc.setScreen(new Poses(true));
            case 210 -> shot(mc, "poses_haori");
            case 211 -> mc.setScreen(new Poses(false));
            case 235 -> shot(mc, "poses_robe");
            case 236 -> mc.setScreen(new Rack(0));
            case 250 -> shot(mc, "rack_1");
            case 251 -> mc.setScreen(new Rack(8));
            case 265 -> shot(mc, "rack_2");
            case 270 -> mc.stop();
            default -> { }
        }
    }

    /** The player from four sides, the last in the middle of a stride. */
    private static final class Mannequin extends Screen {
        private Mannequin() {
            super(Component.literal("mannequin"));
        }

        @Override
        public void render(GuiGraphics g, int mx, int my, float t) {
            g.fill(0, 0, width, height, 0xFF59616E);
            var p = minecraft.player;
            float[] turn = {180 + 25, 20, 180 - 88, 180 - 60};
            for (int i = 0; i < 4; i++) {
                p.yBodyRot = p.yBodyRotO = turn[i];
                p.setYRot(turn[i]);
                p.yRotO = turn[i];
                p.yHeadRot = p.yHeadRotO = turn[i];
                p.walkAnimation.setSpeed(i < 3 ? 0 : 0.9f);
                p.walkAnimation.update(i < 3 ? 0 : 0.9f, 1);
                net.minecraft.client.gui.screens.inventory.InventoryScreen.renderEntityInInventory(g, width / 8 + i * width / 4, height - 14, 98,
                        new org.joml.Quaternionf().rotateZ((float) Math.PI), null, p);
            }
        }
    }

    /** Close-ups of the hand on the grip, a swing and a crouch. */
    private static final class Poses extends Screen {
        private final boolean haori;

        private Poses(boolean haori) {
            super(Component.literal("poses"));
            this.haori = haori;
        }

        @Override
        public void render(GuiGraphics g, int mx, int my, float t) {
            g.fill(0, 0, width, height, 0xFF59616E);
            var p = new net.minecraft.client.player.RemotePlayer(minecraft.level, new com.mojang.authlib.GameProfile(new java.util.UUID(7, 7), "Model"));
            p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, new ItemStack(haori ? ModItems.CAPTAINS_HAORI.get() : ModItems.ROBE.get()));
            p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.LEGS, new ItemStack(ModItems.HAKAMA.get()));
            p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.FEET, new ItemStack(ModItems.SANDALS.get()));
            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, haori ? new ItemStack(ModItems.ZANGETSU.get()) : DevAccess.stacks().get(1));
            float[] turn = {180 - 88, 180 - 50, 180 - 80, 180 + 160};
            for (int i = 0; i < 4; i++) {
                p.yBodyRot = p.yBodyRotO = turn[i];
                p.setYRot(turn[i]);
                p.yRotO = turn[i];
                p.yHeadRot = p.yHeadRotO = turn[i];
                p.attackAnim = p.oAttackAnim = i == 1 ? 0.35f : 0;
                p.setPose(i >= 2 ? net.minecraft.world.entity.Pose.CROUCHING : net.minecraft.world.entity.Pose.STANDING);
                net.minecraft.client.gui.screens.inventory.InventoryScreen.renderEntityInInventory(g, i == 0 ? 50 : 70 + i * width / 4 - (i == 1 ? 0 : 20), i == 0 ? 330 : height - 14, i == 0 ? 210 : 92,
                        new org.joml.Quaternionf().rotateZ((float) Math.PI), null, p);
                g.flush();
            }
        }
    }

    /** Eight blades in 3D, one under the other, big enough to read the engravings. */
    private static final class Rack extends Screen {
        private final int from;

        private Rack(int from) {
            super(Component.literal("rack"));
            this.from = from;
        }

        @Override
        public void render(GuiGraphics g, int mx, int my, float t) {
            g.fill(0, 0, width, height, 0xFF59616E);
            List<ItemStack> all = DevAccess.made(16);
            for (int i = 0; i < 8; i++) {
                g.pose().pushPose();
                g.pose().translate(width / 2f - 16, 22 + i * 28, 200);
                g.pose().scale(290, -290, 290);
                g.pose().mulPose(com.mojang.math.Axis.ZP.rotationDegrees(-45));
                g.pose().mulPose(com.mojang.math.Axis.YP.rotationDegrees(180));
                minecraft.getItemRenderer().renderStatic(all.get(from + i), net.minecraft.world.item.ItemDisplayContext.FIXED, 0xF000F0, net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY,
                        g.pose(), g.bufferSource(), minecraft.level, 0);
                g.flush();
                g.pose().popPose();
            }
        }
    }

    /** The 3D models at an angle, large. */
    private static final class Solids extends Screen {
        private Solids() {
            super(Component.literal("solids"));
        }

        @Override
        public void render(GuiGraphics g, int mx, int my, float t) {
            g.fill(0, 0, width, height, 0xFF59616E);
            List<ItemStack> all = new java.util.ArrayList<>(List.of(new ItemStack(ModItems.ZANPAKUTO.get()), new ItemStack(ModItems.ZANGETSU.get())));
            for (int i : new int[]{0, 9, 18, 27, 5, 6}) {
                all.add(DevAccess.stacks().get(i));
            }
            for (var i : List.of(ModItems.INTACT_MASK, ModItems.MASK_SHARD, ModItems.SOUL_CANDY, ModItems.MENOS_CLOTH)) {
                all.add(new ItemStack(i.get()));
            }
            for (int i = 0; i < all.size(); i++) {
                g.pose().pushPose();
                g.pose().translate(52 + i % 4 * 106, 40 + i / 4 * 80, 200);
                g.pose().scale(92, -92, 92);
                g.pose().mulPose(com.mojang.math.Axis.YP.rotationDegrees(180 + 38));
                g.pose().mulPose(com.mojang.math.Axis.XP.rotationDegrees(-12));
                minecraft.getItemRenderer().renderStatic(all.get(i), net.minecraft.world.item.ItemDisplayContext.FIXED, 0xF000F0, net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY,
                        g.pose(), g.bufferSource(), minecraft.level, 0);
                g.flush();
                g.pose().popPose();
            }
        }
    }

    private static void dress(Minecraft mc, net.minecraft.world.item.Item chest, int sword) {
        mc.options.fov().set(60);
        mc.options.hideGui = false;
        var server = mc.getSingleplayerServer();
        server.execute(() -> {
            var p = server.getPlayerList().getPlayers().get(0);
            server.overworld().setDayTime(6000);
            p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
            p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, new ItemStack(chest));
            p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.LEGS, new ItemStack(ModItems.HAKAMA.get()));
            p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.FEET, new ItemStack(ModItems.SANDALS.get()));
            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, sword == 0 ? DevAccess.realBlade(p) : new ItemStack(ModItems.ZANGETSU.get()));
        });
    }

    /** Picks our book the way GuideScreen's own constructor does: by its place on the shelf. */
    private static void openHandbook() {
        try {
            java.lang.reflect.Method books = com.shadowslavemod.client.GuideScreen.class.getDeclaredMethod("books");
            books.setAccessible(true);
            List<?> all = (List<?>) books.invoke(null);
            for (int i = 0; i < all.size(); i++) {
                if (all.get(i).toString().contains("Shinigami")) {
                    SsBleach.LOG.info("[screens] handbook is book {} of {}", i + 1, all.size());
                    Minecraft.getInstance().setScreen(new com.shadowslavemod.client.GuideScreen(i));
                }
            }
        } catch (ReflectiveOperationException e) {
            SsBleach.LOG.error("[screens] no handbook", e);
        }
    }

    static void shot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), c -> SsBleach.LOG.info("[screens] {}", c.getString()));
    }

    private static final class Blades extends Screen {
        private Blades() {
            super(Component.literal("blades"));
        }

        @Override
        public void render(GuiGraphics g, int mx, int my, float t) {
            g.fill(0, 0, width, height, 0xFF30343C);
            g.pose().pushPose();
            g.pose().scale(2, 2, 1);
            List<ItemStack> all = DevAccess.made(32);
            for (int i = 0; i < all.size(); i++) {
                g.renderItem(all.get(i), 4 + i % 8 * 18, 4 + i / 8 * 18);
            }
            g.renderItem(new ItemStack(ModItems.ZANPAKUTO.get()), 4 + 9 * 18, 4);
            g.renderItem(new ItemStack(ModItems.ZANGETSU.get()), 4 + 9 * 18, 22);
            List<net.minecraft.world.item.Item> rest = List.of(ModItems.ROBE.get(), ModItems.HAKAMA.get(), ModItems.SANDALS.get(), ModItems.CAPTAINS_HAORI.get(), ModItems.SOUL_CANDY.get(),
                    ModItems.MASK_SHARD.get(), ModItems.REISHI_DUST.get(), ModItems.MENOS_CLOTH.get(), ModItems.INTACT_MASK.get());
            for (int i = 0; i < rest.size(); i++) {
                g.renderItem(new ItemStack(rest.get(i)), 4 + i * 20, 84);
            }
            g.pose().popPose();
        }
    }

    private ScreenShots() {
    }
}
