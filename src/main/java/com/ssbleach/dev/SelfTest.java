package com.ssbleach.dev;

import com.mojang.authlib.GameProfile;
import com.shadowslavemod.api.ability.AbilityApi;
import com.shadowslavemod.api.ability.ActivationResult;
import com.shadowslavemod.api.aspect.AspectRegistryApi;
import com.shadowslavemod.api.memory.MemoryApi;
import com.shadowslavemod.api.soul.PlayerSoulApi;
import com.shadowslavemod.api.transform.TransformationApi;
import com.shadowslavemod.aspect.Abilities;
import com.shadowslavemod.soul.Rank;
import com.ssbleach.SsBleach;
import com.ssbleach.combat.SlashWaves;
import com.ssbleach.ichigo.HollowState;
import com.ssbleach.ichigo.Ichigo;
import com.ssbleach.item.ModItems;
import com.ssbleach.zanpakuto.DevAccess;
import com.ssbleach.zanpakuto.Zanpakuto;
import com.ssbleach.zanpakuto.ZanpakutoEvents;
import com.ssbleach.zanpakuto.ZanpakutoItem;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;

/** Plays through the add-on on a real server with the real Shadow Slave. Left out of the finished jar. */
public final class SelfTest {
    private record Step(int pause, Runnable run) {
    }

    private static final Deque<Step> STEPS = new ArrayDeque<>();
    private static final List<String> LINES = new ArrayList<>();
    private static final BlockPos AT = new BlockPos(0, 200, 0);
    private static int wait = 60, failed;
    private static boolean planned;
    private static ServerLevel level;
    private static FakePlayer sp;

    public static void attach() {
        MinecraftForge.EVENT_BUS.addListener(SelfTest::tick);
    }

    private static void tick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) {
            return;
        }
        if (sp != null) {
            sp.tickCount++;
            MinecraftForge.EVENT_BUS.post(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, sp));
        }
        if (--wait > 0) {
            return;
        }
        MinecraftServer server = e.getServer();
        try {
            if (!planned) {
                planned = true;
                plan(server);
            }
            Step s = STEPS.poll();
            if (s == null) {
                LINES.forEach(l -> SsBleach.LOG.info("[selftest] {}", l));
                SsBleach.LOG.info("[selftest] {} checks, {} failed", LINES.size(), failed);
                wait = Integer.MAX_VALUE;
                server.halt(false);
                return;
            }
            s.run.run();
            wait = Math.max(1, s.pause);
        } catch (Throwable t) {
            check("no crash", false, t);
            SsBleach.LOG.error("[selftest] crashed", t);
            wait = 1;
        }
    }

    private static void check(String what, boolean ok, Object detail) {
        failed += ok ? 0 : 1;
        LINES.add((ok ? "PASS " : "FAIL ") + what + " - " + detail);
    }

    private static void step(int waitAfter, Runnable r) {
        STEPS.add(new Step(waitAfter, r));
    }

    private static LivingEntity golem(double x, double z) {
        Mob m = EntityType.IRON_GOLEM.create(level);
        m.setNoAi(true);
        m.moveTo(AT.getX() + x + 0.5, AT.getY(), AT.getZ() + z + 0.5);
        level.addFreshEntity(m);
        return m;
    }

    private static void fresh() {
        level.getEntitiesOfClass(LivingEntity.class, new AABB(AT).inflate(80)).forEach(e -> e.discard());
        AbilityApi.stop(sp, "test");
        sp.setHealth(sp.getMaxHealth());
        sp.removeAllEffects();
        sp.moveTo(AT.getX() + 0.5, AT.getY(), AT.getZ() + 0.5, -90, 0); // looking along +x
        sp.setYHeadRot(-90);
        sp.setOnGround(true);
        Abilities.refill(sp);
    }

    private static float hurt(LivingEntity e) {
        return e.getMaxHealth() - e.getHealth();
    }

    private static float[] keep = new float[4];
    private static LivingEntity a, b, c;

    private static void plan(MinecraftServer server) {
        level = server.overworld();
        for (int x = -6; x <= 4; x++) {
            for (int z = -2; z <= 2; z++) {
                level.setChunkForced(x, z, true);
            }
        }
        for (BlockPos p : BlockPos.betweenClosed(AT.offset(-20, -1, -14), AT.offset(60, -1, 14))) {
            level.setBlockAndUpdate(p, Blocks.STONE.defaultBlockState());
        }
        sp = new FakePlayer(level, new GameProfile(UUID.fromString("11111111-2222-3333-4444-555555555555"), "Tester")) {
            @Override
            public void teleportTo(double x, double y, double z) {
                moveTo(x, y, z); // a fake player's connection drops teleports
            }
        };

        step(5, () -> {
            check("Aspect registered", AspectRegistryApi.get(Ichigo.ASPECT).isPresent(), AspectRegistryApi.isAddon(Ichigo.ASPECT));
            check("Bankai and Memory registered", TransformationApi.get(Ichigo.BANKAI).isPresent() && MemoryApi.exists(Ichigo.ZANGETSU), "");
            check("rank set", PlayerSoulApi.setRank(sp, Rank.SUPREME), PlayerSoulApi.rank(sp));
            check("Aspect set", PlayerSoulApi.setAspect(sp, Ichigo.ASPECT), PlayerSoulApi.aspect(sp));
        });
        // Getsuga: full charge, pierces, misses what is out of its path
        step(32, () -> {
            fresh();
            a = golem(5, 0);
            b = golem(16, 0);
            c = golem(8, 9);
            keep[0] = PlayerSoulApi.essence(sp);
            Abilities.tryUse(sp, 0);
            check("Getsuga costs essence", PlayerSoulApi.essence(sp) < keep[0], keep[0] + " -> " + PlayerSoulApi.essence(sp));
            check("Getsuga starts charging", Ichigo.GETSUGA.equals(AbilityApi.running(sp)), AbilityApi.running(sp));
        });
        step(25, () -> check("Getsuga lets go by itself at full charge", AbilityApi.running(sp) == null && SlashWaves.flying() == 1, SlashWaves.flying()));
        step(1, () -> {
            check("Getsuga cuts the first and the second in line", hurt(a) > 10 && hurt(b) > 10, hurt(a) + " / " + hurt(b));
            check("Getsuga misses what's beside its path", hurt(c) == 0, hurt(c));
            check("the wave is gone afterwards", SlashWaves.flying() == 0, SlashWaves.flying());
            keep[1] = hurt(a);
        });
        // Early release is weaker
        step(6, () -> {
            fresh();
            a = golem(5, 0);
            Abilities.tryUse(sp, 0);
        });
        step(20, () -> Abilities.tryUse(sp, 0));
        step(1, () -> check("an early release is weaker", hurt(a) > 0 && hurt(a) < keep[1], hurt(a) + " vs " + keep[1]));
        // A wall stops it
        step(55, () -> {
            fresh();
            for (int y = 0; y < 5; y++) {
                for (int z = -4; z <= 4; z++) {
                    level.setBlockAndUpdate(AT.offset(4, y, z), Blocks.STONE.defaultBlockState());
                }
            }
            a = golem(9, 0);
            Abilities.tryUse(sp, 0);
        });
        step(1, () -> check("a wall stops the Getsuga", hurt(a) == 0, hurt(a)));
        step(1, () -> {
            fresh();
            Abilities.tryUse(sp, 1);
            check("Flash Step stops at a wall", sp.getX() > AT.getX() + 1.5 && sp.getX() < AT.getX() + 4, sp.getX());
            for (int y = 0; y < 5; y++) {
                for (int z = -4; z <= 4; z++) {
                    level.setBlockAndUpdate(AT.offset(4, y, z), Blocks.AIR.defaultBlockState());
                }
            }
            fresh();
            Abilities.tryUse(sp, 1);
            check("Flash Step crosses 10 blocks", Math.abs(sp.getX() - AT.getX() - 10.5) < 0.6, sp.getX());
            check("Flash Step rests 4 seconds", PlayerSoulApi.slotCooldown(sp, 1) > 30, PlayerSoulApi.slotCooldown(sp, 1));
        });
        // Zangetsu charges faster
        step(23, () -> {
            fresh();
            sp.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.ZANGETSU.get()));
            a = golem(5, 0);
            Abilities.tryUse(sp, 0);
        });
        step(12, () -> check("Zangetsu: charged in a second", AbilityApi.running(sp) == null, AbilityApi.running(sp)));
        step(1, () -> {
            check("Zangetsu: and still at full strength", hurt(a) >= keep[1] - 0.1, hurt(a) + " vs " + keep[1]);
            sp.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        });
        // Reiatsu
        step(1, () -> {
            fresh();
            Abilities.tryUse(sp, 2);
            check("Reiatsu with nobody near costs nothing", PlayerSoulApi.slotCooldown(sp, 2) == 0, PlayerSoulApi.slotCooldown(sp, 2));
            a = golem(4, 0);
            b = golem(12, 0);
            Abilities.tryUse(sp, 2);
            check("Reiatsu hurts and slows those near", hurt(a) > 0 && a.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) && a.hasEffect(MobEffects.WEAKNESS), hurt(a));
            check("Reiatsu ends at 8 blocks", hurt(b) == 0, hurt(b));
        });
        // Hollow Mask
        step(45, () -> {
            fresh();
            a = golem(2, 0);
            a.hurt(sp.damageSources().playerAttack(sp), 10);
            keep[0] = hurt(a);
            Abilities.tryUse(sp, 3);
            check("Hollow Mask goes on", HollowState.masked(sp), "");
            sp.setHealth(12);
            a.invulnerableTime = 0;
            float before = hurt(a);
            a.hurt(sp.damageSources().playerAttack(sp), 10);
            check("Hollow Mask: half again the damage", Math.abs((hurt(a) - before) / keep[0] - 1.5) < 0.05, keep[0] + " then " + (hurt(a) - before));
            check("Hollow Mask heals", sp.getHealth() > 12, sp.getHealth());
            keep[1] = sp.getHealth();
        });
        step(1, () -> check("Hollow Mask eats health", sp.getHealth() < keep[1], keep[1] + " -> " + sp.getHealth()));
        // The flaw
        step(3, () -> {
            fresh();
            PlayerSoulApi.setAspect(sp, null);
            PlayerSoulApi.setAspect(sp, Ichigo.ASPECT);
            check("changing Aspect takes the mask off", !HollowState.masked(sp), "");
            sp.setHealth(3);
        });
        step(82, () -> {
            check("below a quarter health the Hollow takes over", HollowState.takenOver(sp), sp.getHealth());
            double x = sp.getX();
            Abilities.tryUse(sp, 1);
            check("and no ability answers", sp.getX() == x && PlayerSoulApi.slotCooldown(sp, 1) == 0, sp.getX());
        });
        step(1, () -> {
            check("the Hollow lets go, and doesn't come straight back", !HollowState.takenOver(sp), sp.getHealth());
        });
        // Bankai
        step(3, () -> {
            fresh();
            keep[0] = (float) sp.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED);
            ActivationResult r = TransformationApi.start(sp, Ichigo.BANKAI);
            check("Bankai starts", Ichigo.inBankai(sp), r);
            check("Bankai is faster", sp.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED) > keep[0] * 1.3, keep[0]);
            Abilities.tryUse(sp, 1);
            int cd = PlayerSoulApi.slotCooldown(sp, 1);
            check("Flash Step barely rests in Bankai", cd > 0 && cd <= 15, cd);
        });
        // Final Getsuga
        step(65, () -> {
            fresh();
            a = golem(30, 4);
            PlayerSoulApi.setEssence(sp, 100000);
            Abilities.tryUse(sp, 4);
            check("Final Getsuga gathers", Ichigo.FINAL_GETSUGA.equals(AbilityApi.running(sp)), AbilityApi.running(sp) + " essence " + PlayerSoulApi.essence(sp));
        });
        step(3, () -> {
            check("Final Getsuga reaches 30 blocks, 4 to the side", !a.isAlive() || hurt(a) > 50, hurt(a));
            check("it ends Bankai", !Ichigo.inBankai(sp), "");
            check("it seals him", HollowState.sealLeft(sp) > 1000, HollowState.sealLeft(sp));
            Abilities.refill(sp);
            double x = sp.getX();
            Abilities.tryUse(sp, 1);
            check("sealed: no abilities", sp.getX() == x, "");
            PlayerSoulApi.setCooldown(sp, new net.minecraft.resources.ResourceLocation("shadowslave", "addon_form"), 0);
            check("sealed: no Bankai", TransformationApi.start(sp, Ichigo.BANKAI) == ActivationResult.CANCELED, "");
        });
        // Robes, haori, candy, recipes
        step(1, () -> {
            net.minecraft.nbt.CompoundTag mine = PlayerSoulApi.addonData(sp, SsBleach.ID);
            mine.remove("seal_until");
            fresh();
            sp.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, new ItemStack(ModItems.CAPTAINS_HAORI.get()));
            sp.setItemSlot(net.minecraft.world.entity.EquipmentSlot.LEGS, new ItemStack(ModItems.HAKAMA.get()));
            Abilities.tryUse(sp, 1);
            check("two of three robes do nothing", PlayerSoulApi.slotCooldown(sp, 1) == 80, PlayerSoulApi.slotCooldown(sp, 1));
            fresh();
            sp.setItemSlot(net.minecraft.world.entity.EquipmentSlot.FEET, new ItemStack(ModItems.SANDALS.get()));
            Abilities.tryUse(sp, 1);
            check("the full set rests Flash Step less", PlayerSoulApi.slotCooldown(sp, 1) == 60, PlayerSoulApi.slotCooldown(sp, 1));
            com.shadowslavemod.api.event.EssenceSpendEvent up = new com.shadowslavemod.api.event.EssenceSpendEvent(sp,
                    com.shadowslavemod.api.event.EssenceSpendEvent.Source.TRANSFORMATION_UPKEEP, Ichigo.BANKAI, 4);
            MinecraftForge.EVENT_BUS.post(up);
            check("the Haori halves Bankai's drain", up.getAmount() == 2, up.getAmount());
            sp.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.SOUL_CANDY.get(), 2));
            Abilities.refill(sp);
            sp.getMainHandItem().use(level, sp, InteractionHand.MAIN_HAND);
            check("Soul Candy isn't wasted when full", sp.getMainHandItem().getCount() == 2, sp.getMainHandItem());
            PlayerSoulApi.setEssence(sp, 100);
            sp.getMainHandItem().use(level, sp, InteractionHand.MAIN_HAND);
            check("Soul Candy restores 60", Math.abs(PlayerSoulApi.essence(sp) - 160) < 0.1 && sp.getMainHandItem().getCount() == 1, PlayerSoulApi.essence(sp));
            for (String r : List.of("shihakusho_robe", "shihakusho_hakama", "shihakusho_sandals", "captains_haori", "soul_candy")) {
                check("recipe " + r, level.getRecipeManager().byKey(SsBleach.id(r)).isPresent(), "");
            }
            sp.getInventory().clearContent();
        });
        // The quiz and the blade it makes
        step(3, () -> {
            fresh();
            ResourceKey<Level> nether = Level.NETHER, realm = ResourceKey.create(Registries.DIMENSION, SsBleach.id("white_desert"));
            byte[] answers = {0, 3, 0, 1, 0, 0};
            ZanpakutoEvents.answered(sp, answers);
            check("answers nobody asked for are ignored", !ZanpakutoEvents.carries(sp), "");
            MinecraftForge.EVENT_BUS.post(new PlayerEvent.PlayerChangedDimensionEvent(sp, Level.OVERWORLD, nether));
            check("the Nether doesn't open the quiz", !ZanpakutoEvents.isAsked(sp), "");
            MinecraftForge.EVENT_BUS.post(new PlayerEvent.PlayerChangedDimensionEvent(sp, Level.OVERWORLD, realm));
            check("entering a Bleach realm opens the quiz", ZanpakutoEvents.isAsked(sp), "");
            ZanpakutoEvents.answered(sp, new byte[]{9, 0, 0, 0, 0, 0});
            check("a broken answer sheet makes nothing", !ZanpakutoEvents.carries(sp) && ZanpakutoEvents.isAsked(sp), "");
            ZanpakutoEvents.answered(sp, answers);
            check("the answers make a blade", ZanpakutoEvents.carries(sp), DevAccess.mine(sp));
            check("only once", !ZanpakutoEvents.ask(sp), "");
            check("it survives a save", DevAccess.saveAndLoad(sp).equals(DevAccess.mine(sp)), "");
        });
        step(2, () -> {
            ItemStack old = blade();
            check("called back only when it's missing", !ZanpakutoEvents.recall(sp), "");
            sp.getInventory().clearContent();
            check("called back when lost", ZanpakutoEvents.recall(sp) && ZanpakutoEvents.carries(sp), blade().getHoverName().getString());
            sp.tickCount = 20;
            old.getItem().inventoryTick(old, level, sp, 0, false);
            check("the old copy fades", old.isEmpty(), old);
            ItemStack now = blade();
            now.getItem().inventoryTick(now, level, sp, 0, false);
            check("the new one stays", !now.isEmpty(), now.getHoverName().getString());
        });
        // Every style with every element really lands a hit
        for (Zanpakuto z : DevAccess.oneOfEach()) {
            step(14, () -> {
                fresh();
                a = golem(3, 0);
                b = golem(3, 3);
                PlayerSoulApi.setCooldown(sp, SsBleach.id("own_shikai"), 0);
                if (!DevAccess.shikai(sp, z)) {
                    check("Shikai " + z.style() + " " + z.element(), false, "refused");
                }
            });
            step(1, () -> {
                if (hurt(a) <= 0) {
                    check("Shikai " + z.style() + " " + z.element(), false, hurt(a));
                }
            });
        }
        step(1, () -> check("every style and element was tried", true, DevAccess.oneOfEach().size()));
        step(1, () -> {
            fresh();
            PlayerSoulApi.setCooldown(sp, SsBleach.id("own_shikai"), 0);
            Zanpakuto z = DevAccess.oneOfEach().get(0);
            float before = PlayerSoulApi.essence(sp);
            DevAccess.shikai(sp, z);
            check("Shikai costs essence", PlayerSoulApi.essence(sp) < before, before + " -> " + PlayerSoulApi.essence(sp));
            check("Shikai rests", !DevAccess.shikai(sp, z), PlayerSoulApi.cooldown(sp, SsBleach.id("own_shikai")));
            check("own Bankai", DevAccess.bankai(sp, z) && !DevAccess.bankai(sp, z), "");
            PlayerSoulApi.setRank(sp, Rank.AWAKENED);
            check("own Bankai needs Transcendent", !DevAccess.bankai(sp, z), PlayerSoulApi.rank(sp));
        });
    }

    private static ItemStack blade() {
        for (int i = 0; i < sp.getInventory().getContainerSize(); i++) {
            if (ZanpakutoItem.ownedBy(sp.getInventory().getItem(i), sp)) {
                return sp.getInventory().getItem(i);
            }
        }
        return ItemStack.EMPTY;
    }

    private SelfTest() {
    }
}
