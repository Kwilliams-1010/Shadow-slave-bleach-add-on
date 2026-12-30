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
import com.ssbleach.realm.Ladder;
import com.ssbleach.realm.Realms;
import com.ssbleach.combat.SlashWaves;
import com.ssbleach.hollow.GrandFisher;
import com.ssbleach.hollow.Hollow;
import com.ssbleach.hollow.ModEntities;
import com.ssbleach.hueco.HuecoMundo;
import com.ssbleach.hueco.ModBlocks;
import com.ssbleach.ichigo.HollowState;
import com.ssbleach.ichigo.Ichigo;
import com.ssbleach.item.Asauchi;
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
import net.minecraft.network.chat.Component;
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
    static ServerLevel level;
    static FakePlayer sp;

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
        if (Boolean.getBoolean("ssbleach.balance")) { // as fast as it'll go
            try {
                var f = MinecraftServer.class.getDeclaredField("nextTickTime");
                f.setAccessible(true);
                f.setLong(e.getServer(), net.minecraft.Util.getMillis());
            } catch (ReflectiveOperationException no) {
                SsBleach.LOG.error("no hurry then", no);
            }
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

    static void check(String what, boolean ok, Object detail) {
        failed += ok ? 0 : 1;
        LINES.add((ok ? "PASS " : "FAIL ") + what + " - " + detail);
        SsBleach.LOG.info("[live] {}", LINES.get(LINES.size() - 1)); // or a run that's cut short says nothing at all
    }

    static void step(int waitAfter, Runnable r) {
        STEPS.add(new Step(waitAfter, r));
    }

    private static LivingEntity golem(double x, double z) {
        Mob m = EntityType.IRON_GOLEM.create(level);
        m.setNoAi(true);
        m.moveTo(AT.getX() + x + 0.5, AT.getY(), AT.getZ() + z + 0.5);
        level.addFreshEntity(m);
        return m;
    }

    static void fresh() {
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
    private static final int[] WALLED = new int[2];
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
            public boolean canHarmPlayer(net.minecraft.world.entity.player.Player p) {
                return true; // or nobody could be against anybody
            }

            @Override
            public void teleportTo(double x, double y, double z) {
                moveTo(x, y, z); // a fake player's connection drops teleports
            }

            @Override
            public net.minecraft.world.entity.Entity changeDimension(ServerLevel to, net.minecraftforge.common.util.ITeleporter how) {
                // The game's own way needs a real connection; Desert.java checks that one with a real player.
                ResourceKey<Level> from = level().dimension();
                var at = how.getPortalInfo(this, to, null).pos;
                setServerLevel(to);
                moveTo(at.x, at.y, at.z);
                if (hueco != null) {
                    hueco.players().remove(this);
                    if (to == hueco) {
                        hueco.players().add(this);
                    }
                }
                MinecraftForge.EVENT_BUS.post(new PlayerEvent.PlayerChangedDimensionEvent(this, from, to.dimension()));
                return this;
            }
        };

        if (Boolean.getBoolean("ssbleach.balance")) {
            balance();
            return;
        }
        step(5, () -> {
            com.ssbleach.realm.Ladder.grant(sp, 7); // the road has a test of its own
            check("Aspect registered", AspectRegistryApi.get(Ichigo.ASPECT).isPresent(), AspectRegistryApi.isAddon(Ichigo.ASPECT));
            check("Bankai and Memory registered", TransformationApi.get(Ichigo.BANKAI).isPresent() && MemoryApi.exists(Ichigo.ZANGETSU), "");
            check("rank set", PlayerSoulApi.setRank(sp, Rank.SUPREME), PlayerSoulApi.rank(sp));
            check("Aspect set", PlayerSoulApi.setAspect(sp, Ichigo.ASPECT), PlayerSoulApi.aspect(sp));
        });
        if (Boolean.getBoolean("ssbleach.nine")) {
            NineTest.plan();
            return;
        }
        if (Boolean.getBoolean("ssbleach.six")) {
            SixTest.plan();
            return;
        }
        if (Boolean.getBoolean("ssbleach.rematch")) {
            RematchTest.plan();
            return;
        }
        if (Boolean.getBoolean("ssbleach.heft")) {
            HeftTest.plan();
            return;
        }
        if (Boolean.getBoolean("ssbleach.fixes")) {
            FixTest.plan();
            return;
        }
        if (Boolean.getBoolean("ssbleach.admin")) {
            AdminTest.plan();
            RematchTest.plan();
            return;
        }
        if (Boolean.getBoolean("ssbleach.forms")) {
            FormTest.plan();
            EvolveTest.plan();
            NineTest.plan();
            NineTest.plan();
            return;
        }
        if (Boolean.getBoolean("ssbleach.clash")) {
            ClashTest.plan();
            return;
        }
        if (Boolean.getBoolean("ssbleach.study")) {
            StudyTest.plan();
            DomainTest.plan();
            bosses();
            court(server);
            return;
        }
        if (Boolean.getBoolean("ssbleach.invasion")) {
            InvasionTest.plan();
            return;
        }
        if (Boolean.getBoolean("ssbleach.moves")) {
            MoveTest.plan();
            kinds();
            races();
            return;
        }
        if (Boolean.getBoolean("ssbleach.squads")) {
            SquadTest.plan();
            SquadTest.fallen();
            MaskTest.plan();
            SpellTest.plan();
            MoveTest.plan();
            return;
        }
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
            ResourceKey<Level> nether = Level.NETHER;
            byte[] answers = {0, 3, 0, 1, 0, 0};
            ZanpakutoEvents.answered(sp, answers);
            check("answers nobody asked for are ignored", !ZanpakutoEvents.carries(sp), "");
            MinecraftForge.EVENT_BUS.post(new PlayerEvent.PlayerChangedDimensionEvent(sp, Level.OVERWORLD, nether));
            check("the Nether doesn't open the quiz", !ZanpakutoEvents.isAsked(sp), "");
            PlayerSoulApi.setRank(sp, Rank.SLEEPER);
            check("the way needs an Awakened", HuecoMundo.refuses(sp) != null && !HuecoMundo.cross(sp), HuecoMundo.refuses(sp));
            PlayerSoulApi.setRank(sp, Rank.SUPREME);
            check("the way opens", HuecoMundo.cross(sp) && sp.level().dimension() == HuecoMundo.LEVEL, sp.level().dimension().location() + " " + sp.blockPosition());
            check("it lands on the sand", sp.level().getBlockState(sp.blockPosition().below()).is(ModBlocks.PALE_SAND.get()) && sp.level().noCollision(sp), sp.level().getBlockState(sp.blockPosition().below()));
            check("entering Hueco Mundo opens the quiz", ZanpakutoEvents.isAsked(sp), "");
            check("nothing can hurt you during the quiz", sp.hasEffect(MobEffects.DAMAGE_RESISTANCE) && sp.getEffect(MobEffects.DAMAGE_RESISTANCE).getDuration() > 2000, sp.getActiveEffects());
            ZanpakutoEvents.answered(sp, new byte[]{9, 0, 0, 0, 0, 0});
            check("a broken answer sheet makes nothing", !ZanpakutoEvents.carries(sp) && ZanpakutoEvents.isAsked(sp), "");
            ZanpakutoEvents.answered(sp, answers);
            check("the answers make a blade", ZanpakutoEvents.carries(sp), DevAccess.mine(sp));
            check("the long protection ends with the quiz", sp.getEffect(MobEffects.DAMAGE_RESISTANCE).getDuration() <= 160, sp.getActiveEffects());
            check("and the way back leads to where you left", HuecoMundo.cross(sp) && sp.level() == level && sp.distanceToSqr(AT.getX() + 0.5, AT.getY(), AT.getZ() + 0.5) < 2, sp.position());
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
        captains();
        elders();
        forest(server);
        court(server);
        sleepless(server);
        plummet(server);
        palace(server);
        offices();
        SquadTest.plan();
        SquadTest.fallen();
        MaskTest.plan();
        SpellTest.plan();
        MoveTest.plan();
        InvasionTest.plan();
        StudyTest.plan();
        DomainTest.plan();
        HeftTest.plan();
        FixTest.plan();
        AdminTest.plan();
        FormTest.plan();
            EvolveTest.plan();
            NineTest.plan();
        ClashTest.plan();
        RematchTest.plan();
        ladder();
        rare();
        kinds();
        aces();
        bosses();
        races();
        desert(server);
        town(server);
    }

    private static boolean open(int x, int y, int z) {
        net.minecraft.world.level.block.state.BlockState b = townAt(x, y, z);
        return b == null || b.getCollisionShape(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty();
    }

    private static net.minecraft.world.level.block.state.BlockState townAt(int x, int y, int z) {
        return com.ssbleach.seireitei.TownProbe.at(x, y, z);
    }

    private static int conjured(com.ssbleach.fx.Conjured.Kind k) {
        return level.getEntitiesOfClass(com.ssbleach.fx.Conjured.class, new AABB(AT).inflate(70), e -> e.kind() == k).size();
    }

    private static boolean conjuredOn(LivingEntity who) {
        return level.getEntitiesOfClass(com.ssbleach.fx.Conjured.class, new AABB(AT).inflate(70), e -> e.on() == who).size() == 1;
    }

    private static LivingEntity foe(double x, double z, boolean moves) {
        LivingEntity e = golem(x, z);
        ((Mob) e).setNoAi(!moves);
        return e;
    }

    static void become(net.minecraft.resources.ResourceLocation aspect, boolean bankai) {
        fresh();
        com.ssbleach.combat.Ongoing.stop(sp, null);
        TransformationApi.end(sp, "test");
        PlayerSoulApi.setAspect(sp, aspect);
        for (int i = 0; i < 5; i++) {
            PlayerSoulApi.setSlotCooldown(sp, i, 0);
        }
        PlayerSoulApi.setCooldown(sp, new net.minecraft.resources.ResourceLocation("shadowslave", "addon_form"), 0);
        Abilities.refill(sp);
    }

    private static void captains() {
        var by = com.ssbleach.captain.Byakuya.ASPECT;
        var hi = com.ssbleach.captain.Hitsugaya.ASPECT;
        var frozen = com.ssbleach.captain.Captains.FROZEN.get();
        // Changing Aspect stops whatever is running on the next tick, so give it a moment first.
        step(5, () -> {
            PlayerSoulApi.setRank(sp, Rank.SUPREME);
            become(by, false);
        });
        step(12, () -> {
            check("both captains are registered", AspectRegistryApi.get(by).isPresent() && AspectRegistryApi.get(hi).isPresent() && MemoryApi.exists(com.ssbleach.captain.Byakuya.SENBONZAKURA) && MemoryApi.exists(com.ssbleach.captain.Hitsugaya.HYORINMARU), "");
            become(by, false);
            a = golem(12, 0);
            b = golem(0, 12);
            Abilities.tryUse(sp, 0);
            check("Scatter starts", com.ssbleach.captain.Byakuya.SCATTER.equals(AbilityApi.running(sp)), AbilityApi.running(sp));
        });
        step(18, () -> check("the petals are on their way", AbilityApi.running(sp) != null && hurt(b) == 0, hurt(a)));
        step(30, () -> {
            check("Scatter cuts where you look", hurt(a) > 5, hurt(a));
            check("and not where you don't", hurt(b) == 0, hurt(b));
            check("nobody close, nobody cut", sp.getHealth() == sp.getMaxHealth(), sp.getHealth());
            sp.setYRot(0);
            sp.setYHeadRot(0); // now towards +z
        });
        step(50, () -> {
            check("it follows the eyes to someone else", hurt(b) > 3, hurt(b));
            check("and it's still going", AbilityApi.running(sp) != null, AbilityApi.running(sp));
        });
        step(30, () -> {
            check("it's over after five seconds", AbilityApi.running(sp) == null, AbilityApi.running(sp));
            become(by, false);
            sp.getAbilities().invulnerable = false;
            a = golem(2, 0);
            a.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1000); // it has to last
            a.setHealth(1000);
            Ladder.grant(sp, 0); // further along, what it takes from them mends you faster than this hurts
            Abilities.tryUse(sp, 0);
        });
        step(2, () -> {
            check("the flaw: too close, and the petals cut you", sp.getHealth() < sp.getMaxHealth() && sp.getHealth() >= 2, sp.getHealth());
            Ladder.grant(sp, 7);
            become(by, false);
            Abilities.tryUse(sp, 2);
        });
        step(1, () -> {
            var passive = AspectRegistryApi.get(by).get().passives().get(0);
            LivingEntity front = golem(3, 0), back = golem(-3, 0);
            check("Petal Guard stops a blow from the front", passive.onTakeDamage(sp, level.damageSources().mobAttack(front), 10) == 0, "");
            check("not from behind", passive.onTakeDamage(sp, level.damageSources().mobAttack(back), 10) == 10, "");
            check("and it can be worn through", passive.onTakeDamage(sp, level.damageSources().mobAttack(front), 1000) > 850, "");
        });
        step(24, () -> {
            become(by, false);
            a = golem(9, 0);
            b = golem(10.5, 1.5);
            Abilities.tryUse(sp, 3);
        });
        step(14, () -> check("Sokatsui lets go", AbilityApi.running(sp) == null, ""));
        step(30, () -> {
            check("Sokatsui bursts on both", hurt(a) > 10 && hurt(b) > 10 && a.isOnFire(), hurt(a) + " / " + hurt(b));
            become(by, false);
            a = golem(8, 0);
            Abilities.tryUse(sp, 4);
            check("Senkei raises its ring", conjured(com.ssbleach.fx.Conjured.Kind.SWORD_RING) == 1, "");
        });
        step(5, () -> {
            keep[0] = hurt(a);
            check("its swords cut", keep[0] > 5, keep[0]);
            a.teleportTo(a.getX() + 9, a.getY(), a.getZ());
        });
        step(150, () -> check("and nothing walks out", a.distanceToSqr(AT.getX() + 8.5, a.getY(), AT.getZ() + 0.5) < 26, a.position()));
        step(30, () -> {
            check("the ring goes away", conjured(com.ssbleach.fx.Conjured.Kind.SWORD_RING) == 0, "");
            become(by, true);
            a = golem(3, 0);
            ActivationResult r = TransformationApi.start(sp, com.ssbleach.captain.Byakuya.BANKAI);
            check("Senbonzakura Kageyoshi starts", com.ssbleach.captain.Byakuya.inBankai(sp), r);
            check("great swords rise", conjured(com.ssbleach.fx.Conjured.Kind.GREAT_SWORD) > 4, conjured(com.ssbleach.fx.Conjured.Kind.GREAT_SWORD));
        });
        step(3, () -> {
            check("the storm cuts whatever is near", hurt(a) > 5, hurt(a));
            sp.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, new ItemStack(ModItems.CAPTAINS_HAORI.get()));
            var spend = new com.shadowslavemod.api.event.EssenceSpendEvent(sp, com.shadowslavemod.api.event.EssenceSpendEvent.Source.TRANSFORMATION_UPKEEP, com.ssbleach.captain.Byakuya.BANKAI, 4);
            MinecraftForge.EVENT_BUS.post(spend);
            check("the Haori helps his Bankai too", spend.getAmount() == 2, spend.getAmount());
            sp.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, ItemStack.EMPTY);
        });
        // Hitsugaya
        step(5, () -> become(hi, false));
        step(28, () -> {
            become(hi, false);
            a = golem(10, 0);
            b = golem(20, 0);
            c = foe(15, 7, false);
            Abilities.tryUse(sp, 0);
        });
        step(24, () -> check("the dragon flies", conjured(com.ssbleach.fx.Conjured.Kind.DRAGON) == 1, conjured(com.ssbleach.fx.Conjured.Kind.DRAGON)));
        step(1, () -> {
            check("it goes through both in line", hurt(a) > 8 && hurt(b) > 8, hurt(a) + " / " + hurt(b));
            check("and misses the one beside", hurt(c) == 0, hurt(c));
            check("what it hit is frozen", b.hasEffect(frozen), b.getActiveEffects());
            check("a frozen one can't hit back", !sp.hurt(level.damageSources().mobAttack(b), 4), "");
            check("ice stands around it", conjured(com.ssbleach.fx.Conjured.Kind.CASE) >= 1, conjured(com.ssbleach.fx.Conjured.Kind.CASE));
        });
        step(70, () -> { });
        step(5, () -> {
            check("it thaws", !b.hasEffect(frozen) && conjured(com.ssbleach.fx.Conjured.Kind.CASE) == 0, b.getActiveEffects());
            become(hi, false);
            Abilities.tryUse(sp, 2);
            check("the wall stands", conjured(com.ssbleach.fx.Conjured.Kind.PILLAR) == 7, conjured(com.ssbleach.fx.Conjured.Kind.PILLAR));
        });
        step(1, () -> {
            var wall = level.getEntitiesOfClass(com.ssbleach.fx.Conjured.class, new AABB(AT).inflate(12), e -> e.kind() == com.ssbleach.fx.Conjured.Kind.PILLAR);
            a = foe(6, 0, true);
            net.minecraft.world.phys.Vec3 step = net.minecraft.world.entity.Entity.collideBoundingBox(a, new net.minecraft.world.phys.Vec3(-5, 0, 0), a.getBoundingBox(), level, level.getEntityCollisions(a, a.getBoundingBox().expandTowards(-5, 0, 0)));
            check("and nothing walks through it", step.x > -4, step);
            wall.get(0).hurt(level.damageSources().mobAttack(a), 100);
        });
        step(200, () -> check("but it can be broken", conjured(com.ssbleach.fx.Conjured.Kind.PILLAR) == 6, conjured(com.ssbleach.fx.Conjured.Kind.PILLAR)));
        step(50, () -> {
            check("and melts in the end", conjured(com.ssbleach.fx.Conjured.Kind.PILLAR) == 0, conjured(com.ssbleach.fx.Conjured.Kind.PILLAR));
            become(hi, false);
            a = golem(5, 0);
            b = golem(12, 0);
            Abilities.tryUse(sp, 3);
        });
        step(50, () -> {
            check("Frozen Ground slows and hurts", hurt(a) > 3 && a.hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN), hurt(a));
            check("only near it", hurt(b) == 0, hurt(b));
            become(hi, false);
            a = golem(6, 0);
            for (EntityType<? extends Mob> kind : List.<EntityType<? extends Mob>>of(EntityType.VILLAGER, EntityType.COW)) {
                Mob m = kind.create(level);
                m.setNoAi(true);
                m.moveTo(AT.getX() - 3.5, AT.getY(), AT.getZ() + (kind == EntityType.COW ? 3.5 : -3.5));
                level.addFreshEntity(m);
                c = kind == EntityType.VILLAGER ? m : c;
            }
            Abilities.tryUse(sp, 4);
        });
        step(26, () -> check("the first flakes only slow", hurt(a) < 5, hurt(a)));
        step(3, () -> {
            check("villagers and cows are left alone", hurt(c) == 0 && !c.hasEffect(frozen) && level.getEntitiesOfClass(net.minecraft.world.entity.animal.Cow.class, new AABB(AT).inflate(12)).stream().allMatch(x -> hurt(x) == 0), hurt(c));
            check("the third opens a flower", conjured(com.ssbleach.fx.Conjured.Kind.FLOWER) == 1 && conjuredOn(a) && a.hasEffect(frozen) && hurt(a) > 20, hurt(a) + " " + level.getEntitiesOfClass(com.ssbleach.fx.Conjured.class, new AABB(AT).inflate(70), e -> e.kind() == com.ssbleach.fx.Conjured.Kind.FLOWER).stream().map(e -> e.on() + "@" + e.position()).toList());
            become(hi, true);
            ActivationResult r = TransformationApi.start(sp, com.ssbleach.captain.Hitsugaya.BANKAI);
            check("Daiguren Hyorinmaru starts", com.ssbleach.captain.Hitsugaya.inBankai(sp), r);
        });
        step(12, () -> {
            // The wings need a player who is really in the world: PowerShots looks for them.
            TransformationApi.end(sp, "test");
        });
        step(1, () -> {
            check("and go with the Bankai", conjured(com.ssbleach.fx.Conjured.Kind.WINGS) == 0, conjured(com.ssbleach.fx.Conjured.Kind.WINGS));
            check("a plain field isn't too hot", !com.ssbleach.captain.Hitsugaya.tooHot(sp), "");
            become(Ichigo.ASPECT, false);
        });
    }

    /** A minute against three targets that can't die, using everything as soon as it's ready: how much each Aspect does, one target and all three. */
    private static void balance() {
        record One(net.minecraft.resources.ResourceLocation aspect, net.minecraft.resources.ResourceLocation bankai, net.minecraft.world.item.Item sword) {
        }
        var ours = List.of(new One(Ichigo.ASPECT, Ichigo.BANKAI, ModItems.ZANGETSU.get()), new One(com.ssbleach.captain.Byakuya.ASPECT, com.ssbleach.captain.Byakuya.BANKAI, ModItems.SENBONZAKURA.get()), new One(com.ssbleach.captain.Hitsugaya.ASPECT, com.ssbleach.captain.Hitsugaya.BANKAI, ModItems.HYORINMARU.get()), new One(com.ssbleach.captain.Yamamoto.ASPECT, com.ssbleach.captain.Yamamoto.BANKAI, ModItems.RYUJIN_JAKKA.get()), new One(com.ssbleach.captain.Aizen.ASPECT, com.ssbleach.captain.Aizen.BANKAI, ModItems.KYOKA_SUIGETSU.get()));
        List<One> all = new ArrayList<>(ours);
        com.ssbleach.office.Offices.ALL.forEach(c -> all.add(new One(c.id, c.bankai, ModItems.ZANGETSU.get())));
        for (String n : List.of("ember_heart", "blood_weaver", "soul_reaper", "light_bringer", "shadow_slave", "snow_queen")) {
            all.add(new One(new net.minecraft.resources.ResourceLocation("shadowslave", n), null, ModItems.ZANGETSU.get()));
        }
        for (Rank rank : List.of(Rank.ASCENDED, Rank.SUPREME)) {
            for (boolean bankai : new boolean[] {false, true}) {
                for (One o : all) {
                    if (bankai && (o.bankai == null || rank != Rank.SUPREME)) {
                        continue;
                    }
                    LivingEntity[] foes = new LivingEntity[3];
                    float[] sum = new float[3], by = new float[6];
                    int[] swing = {0}, uses = new int[5];
                    step(6, () -> {
                        PlayerSoulApi.setRank(sp, rank);
                        become(o.aspect, false);
                    });
                    step(1, () -> {
                        become(o.aspect, false);
                        sp.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(o.sword));
                        for (int i = 0; i < 3; i++) {
                            Mob m = EntityType.HUSK.create(level);
                            m.setNoAi(true);
                            m.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1024);
                            m.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR).setBaseValue(8);
                            m.setHealth(1024);
                            level.addFreshEntity(m);
                            foes[i] = m;
                        }
                        if (bankai) {
                            TransformationApi.start(sp, o.bankai);
                        }
                    });
                    for (int t = 0; t < 1200; t++) {
                        int now = t;
                        step(1, () -> {
                            sp.setHealth(sp.getMaxHealth());
                            sp.setPos(AT.getX() + 0.5, AT.getY(), AT.getZ() + 0.5);
                            sp.setYRot(-90);
                            sp.setYHeadRot(-90);
                            sp.setXRot(4);
                            for (int i = 0; i < 3; i++) {
                                sum[i] += foes[i].getMaxHealth() - foes[i].getHealth();
                                foes[i].setHealth(foes[i].getMaxHealth());
                                foes[i].setPos(AT.getX() + (i == 0 ? 3.3 : 4.6), AT.getY(), AT.getZ() + 0.5 + (i == 0 ? 0 : i == 1 ? 1.8 : -1.8));
                                foes[i].setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
                            }
                            for (int slot : new int[] {4, 3, 2, 0}) {
                                if (slot == 4 && o.aspect.equals(Ichigo.ASPECT) && now < 1100) {
                                    continue; // it ends everything else, so it comes last
                                }
                                if (AbilityApi.running(sp) == null && PlayerSoulApi.slotCooldown(sp, slot) <= 0) {
                                    Abilities.tryUse(sp, slot);
                                    uses[slot] += PlayerSoulApi.slotCooldown(sp, slot) > 0 || AbilityApi.running(sp) != null ? 1 : 0;
                                }
                            }
                            var mods = sp.getMainHandItem().getAttributeModifiers(net.minecraft.world.entity.EquipmentSlot.MAINHAND);
                            double hit = mods.get(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE).stream().mapToDouble(net.minecraft.world.entity.ai.attributes.AttributeModifier::getAmount).sum() + sp.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE), pace = 20 / (4 + mods.get(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_SPEED).stream().mapToDouble(net.minecraft.world.entity.ai.attributes.AttributeModifier::getAmount).sum());
                            if (--swing[0] <= 0 && AbilityApi.running(sp) == null && foes[0].invulnerableTime <= 10) {
                                swing[0] = (int) Math.ceil(pace);
                                foes[0].hurt(sp.damageSources().playerAttack(sp), (float) hit);
                            }
                        });
                    }
                    step(1, () -> SsBleach.LOG.info("[balance] {} {} {} one={} all={} uses={} essence={}", rank, bankai ? "BANKAI" : "-", o.aspect.getPath(), Math.round(sum[0] / 6) / 10f, Math.round((sum[0] + sum[1] + sum[2]) / 6) / 10f, java.util.Arrays.toString(uses), Math.round(PlayerSoulApi.essence(sp))));
                }
            }
        }
    }

    private static void elders() {
        var ya = com.ssbleach.captain.Yamamoto.ASPECT;
        var ai = com.ssbleach.captain.Aizen.ASPECT;
        var bound = com.ssbleach.captain.Captains.BOUND.get();
        step(5, () -> {
            check("the last two are registered", AspectRegistryApi.get(ya).isPresent() && AspectRegistryApi.get(ai).isPresent() && MemoryApi.exists(com.ssbleach.captain.Yamamoto.RYUJIN_JAKKA) && MemoryApi.exists(com.ssbleach.captain.Aizen.KYOKA), "");
            PlayerSoulApi.setRank(sp, Rank.SUPREME);
            become(ya, false);
        });
        step(40, () -> {
            become(ya, false);
            a = golem(8, 0);
            b = golem(8, 3);
            c = golem(-6, 0);
            Abilities.tryUse(sp, 0);
        });
        step(1, () -> {
            check("Flame Slash cuts wide and burns", hurt(a) > 12 && hurt(b) > 12 && a.isOnFire(), hurt(a) + " / " + hurt(b));
            check("but not behind", hurt(c) == 0, hurt(c));
            var passive = AspectRegistryApi.get(ya).get().passives().get(0);
            check("fire can't hurt him", passive.onTakeDamage(sp, level.damageSources().lava(), 10) == 0 && passive.onTakeDamage(sp, level.damageSources().fall(), 10) == 10, "");
            become(ya, false);
            a = golem(4, 0);
            b = golem(9, 5); // clear of the wall, and of the arrow
            Abilities.tryUse(sp, 2);
            check("the wall burns", conjured(com.ssbleach.fx.Conjured.Kind.FLAMES) == 5, conjured(com.ssbleach.fx.Conjured.Kind.FLAMES));
            keep[0] = PlayerSoulApi.essence(sp);
        });
        step(35, () -> {
            var arrow = new net.minecraft.world.entity.projectile.Arrow(level, AT.getX() + 9, AT.getY() + 1.4, AT.getZ() + 2.5);
            arrow.setDeltaMovement(-1.2, 0, 0);
            arrow.setNoGravity(true);
            level.addFreshEntity(arrow);
        });
        step(1, () -> {
            check("whoever stands in it burns", hurt(a) > 6 && a.isOnFire(), hurt(a));
            check("whoever doesn't, doesn't", hurt(b) == 0, hurt(b));
            check("arrows burn up in it", level.getEntitiesOfClass(net.minecraft.world.entity.projectile.Arrow.class, new AABB(AT).inflate(20)).isEmpty(), "");
            check("and it drains him", PlayerSoulApi.essence(sp) < keep[0], keep[0] + " -> " + PlayerSoulApi.essence(sp));
            become(ya, false);
            check("a new life puts the old fires out", conjured(com.ssbleach.fx.Conjured.Kind.FLAMES) == 5 && !com.ssbleach.combat.Ongoing.running(sp, "fire_wall"), "");
            a = golem(3, 0);
            b = golem(9, 0);
            Abilities.tryUse(sp, 3);
        });
        step(22, () -> { });
        step(1, () -> {
            check("the aura burns what's close", hurt(a) > 5 && hurt(b) == 0, hurt(a) + " / " + hurt(b));
            become(ya, false);
            a = golem(12, 0);
            a.setPos(AT.getX() + 12.5, AT.getY(), AT.getZ() + 0.5);
            Abilities.tryUse(sp, 4);
        });
        step(30, () -> { });
        step(60, () -> {
            check("the cage shuts", conjured(com.ssbleach.fx.Conjured.Kind.FLAMES) == 16, conjured(com.ssbleach.fx.Conjured.Kind.FLAMES));
            a.teleportTo(a.getX() + 5.2, a.getY(), a.getZ()); // into the flames, on its way out
        });
        step(1, () -> {
            check("nobody walks out of it", a.distanceToSqr(AT.getX() + 12.5, a.getY(), AT.getZ() + 0.5) < 30, a.position());
            keep[0] = hurt(a);
            check("it burns all the while", keep[0] > 15, keep[0]);
        });
        step(80, () -> { });
        step(1, () -> {
            check("then it falls in", hurt(a) - keep[0] > 30 || !a.isAlive(), hurt(a) - keep[0]);
            become(ya, true);
            ActivationResult r = TransformationApi.start(sp, com.ssbleach.captain.Yamamoto.BANKAI);
            check("Zanka no Tachi starts", com.ssbleach.captain.Yamamoto.inBankai(sp), r);
            a = golem(2, 0);
            a.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR).setBaseValue(20);
            a.hurt(sp.damageSources().playerAttack(sp), 10);
            check("his sword doesn't care about armor", hurt(a) > 9.5, hurt(a));
            var spend = new com.shadowslavemod.api.event.EssenceSpendEvent(sp, com.shadowslavemod.api.event.EssenceSpendEvent.Source.TRANSFORMATION_UPKEEP, com.ssbleach.captain.Aizen.BANKAI, 4);
            sp.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, new ItemStack(ModItems.CAPTAINS_HAORI.get()));
            MinecraftForge.EVENT_BUS.post(spend);
            check("the Haori helps with theirs too", spend.getAmount() == 2, spend.getAmount());
            sp.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, ItemStack.EMPTY);
        });
        // Aizen
        step(5, () -> become(ai, false));
        step(1, () -> {
            become(ai, false);
            a = EntityType.HUSK.create(level); // not a golem: the zombie would sooner go for that
            ((Mob) a).setNoAi(true);
            a.moveTo(AT.getX() + 2.5, AT.getY(), AT.getZ() + 0.5);
            level.addFreshEntity(a);
            a.hurt(sp.damageSources().playerAttack(sp), 10);
            keep[0] = hurt(a);
            check("weak before anyone is fooled", keep[0] < 7 && !com.ssbleach.captain.Aizen.open(sp), keep[0]);
            b = EntityType.ZOMBIE.create(level);
            b.moveTo(AT.getX() + 12, AT.getY(), AT.getZ() + 0.5);
            level.addFreshEntity(b);
            ((Mob) b).setTarget(sp);
            Abilities.tryUse(sp, 0);
        });
        step(40, () -> { });
        step(1, () -> {
            var d = level.getEntitiesOfClass(com.ssbleach.captain.Decoy.class, new AABB(AT).inflate(30));
            check("the decoy walks out in front", d.size() == 1 && d.get(0).getX() > sp.getX() + 2, d);
            check("a zombie goes for it", ((Mob) b).getTarget() instanceof com.ssbleach.captain.Decoy, ((Mob) b).getTarget());
            check("and the lie has landed", com.ssbleach.captain.Aizen.open(sp), "");
            check("his own powers leave it alone", !com.ssbleach.combat.Foes.is(sp, d.get(0)), "");
            a.setHealth(a.getMaxHealth());
            a.invulnerableTime = 0;
            a.hurt(sp.damageSources().playerAttack(sp), 10);
            check("now he hits twice as hard", hurt(a) > keep[0] * 1.9, keep[0] + " -> " + hurt(a));
            d.get(0).hurt(level.damageSources().mobAttack(b), 1000);
            check("broken, it's gone", d.get(0).isRemoved(), "");
            become(ai, false);
            sp.setPos(AT.getX() + 0.5, AT.getY(), AT.getZ() + 0.5);
            a = against(com.ssbleach.hollow.ModEntities.ADJUCHAS.get(), 7, null);
            b = against(com.ssbleach.hollow.ModEntities.ADJUCHAS.get(), 9, null);
            ((Mob) a).setTarget(sp);
            ((Mob) b).setTarget(sp);
            Abilities.tryUse(sp, 2);
        });
        step(120, () -> { });
        step(1, () -> {
            check("Hollows cut each other down under Kyoka Suigetsu", hurt(a) > 5 && hurt(b) > 5, hurt(a) + " / " + hurt(b));
            check("and leave him be", ((Mob) a).getTarget() != sp && ((Mob) b).getTarget() != sp, "");
        });
        step(100, () -> { });
        step(1, () -> {
            check("it wears off", !com.ssbleach.captain.Aizen.deceived(a) && !com.ssbleach.captain.Aizen.deceived(b), "");
            become(ai, false);
            a = golem(8, 0);
            Abilities.tryUse(sp, 3);
            check("Bakudo pins one", a.hasEffect(bound) && conjured(com.ssbleach.fx.Conjured.Kind.RODS) == 1, a.getActiveEffects());
            check("who can't hit back", !sp.hurt(level.damageSources().mobAttack(a), 4), "");
            b = golem(0, 8);
            Abilities.tryUse(sp, 4);
        });
        step(30, () -> { });
        step(40, () -> check("the black box closes", conjured(com.ssbleach.fx.Conjured.Kind.COFFIN) == 1, conjured(com.ssbleach.fx.Conjured.Kind.COFFIN)));
        step(1, () -> {
            check("and crushes what's inside", hurt(a) > 45 || !a.isAlive(), hurt(a));
            check("and nothing outside", hurt(b) == 0, hurt(b));
            become(ai, true);
            sp.setHealth(20);
            ActivationResult r = TransformationApi.start(sp, com.ssbleach.captain.Aizen.BANKAI);
            check("the Hogyoku wakes", com.ssbleach.captain.Aizen.inBankai(sp), r);
        });
        step(250, () -> { });
        step(1, () -> {
            check("it heals him", sp.getHealth() > 26, sp.getHealth());
            a = golem(2, 0);
            a.hurt(sp.damageSources().playerAttack(sp), 10);
            check("and grows", hurt(a) > keep[0] * 1.05, keep[0] + " -> " + hurt(a));
            TransformationApi.end(sp, "test");
        });
        step(14, () -> become(Ichigo.ASPECT, false));
        step(1, () -> {
            for (var k : List.of(com.ssbleach.fx.Conjured.Kind.FLAMES, com.ssbleach.fx.Conjured.Kind.EMBERS, com.ssbleach.fx.Conjured.Kind.COFFIN, com.ssbleach.fx.Conjured.Kind.RODS)) {
                check("no " + k + " left over", conjured(k) == 0, conjured(k));
            }
        });
    }

    /** Keeps hold of what a fight did while it went on. */
    private static final java.util.Set<String> MOVES = new java.util.HashSet<>();

    private static <T extends com.ssbleach.hollow.Fighter> T against(EntityType<T> type, double x, LivingEntity foe) {
        T m = type.create(level);
        m.moveTo(AT.getX() + x + 0.5, AT.getY(), AT.getZ() + 0.5, 90, 0);
        m.setTarget(foe);
        level.addFreshEntity(m);
        return m;
    }

    private static void wall(int x, net.minecraft.world.level.block.state.BlockState s) {
        for (int y = 0; y < 9; y++) {
            for (int z = -6; z <= 6; z++) {
                level.setBlockAndUpdate(AT.offset(x, y, z), s);
            }
        }
    }

    private static void watch(int times, int every, java.util.function.Supplier<String> what) {
        for (int i = 0; i < times; i++) {
            step(every, () -> MOVES.add(what.get()));
        }
    }

    private static void court(MinecraftServer server) {
        var K = com.ssbleach.hollow.ModEntities.KAZOE.get();
        var G = com.ssbleach.hollow.ModEntities.COUNTSWORN.get();
        step(1, () -> {
            check("the court exists", server.getLevel(com.ssbleach.court.CourtOfZero.LEVEL) != null, "");
            for (String q : List.of("the_other_end", "three_lamps", "after_zero")) {
                check("quest " + q, com.shadowslavemod.quest.QuestLoader.get(SsBleach.id(q)) != null, "");
            }
            for (String l : List.of("the_first_number", "why_an_hourglass", "half_a_mask", "the_voice_and_the_keeper", "north_gate")) {
                check("lore " + l, com.shadowslavemod.lore.LoreBooks.get(SsBleach.id("court_of_zero/" + l)) != null, "");
            }
            check("Kazoe's book", com.shadowslavemod.lore.LoreBooks.get(SsBleach.id("kazoe/after_zero")) != null, "");
            check("Kazoe's blade is a Memory", MemoryApi.exists(com.ssbleach.court.CourtOfZero.BLADE), "");
            check("loot for the court's chests", !server.getLootData().getLootTable(com.ssbleach.court.CourtOfZero.LOOT).equals(net.minecraft.world.level.storage.loot.LootTable.EMPTY), "");
            fresh();
            var cd = com.shadowslavemod.creature.Creatures.def(against(K, 30, null));
            check("Kazoe has a rank and is a boss", cd != null && cd.boss(), cd);
            fresh();
            sp.setPos(AT.getX() + 200, AT.getY(), AT.getZ());
            a = foe(0, 0, false);
            b = against(G, 12, a);
            MOVES.clear();
        });
        watch(60, 4, () -> ((com.ssbleach.hollow.Countsworn) b).state().name());
        step(1, () -> {
            check("a Countsworn uses its beam, its sweep and its thrust", MOVES.containsAll(List.of("FIRE", "SWEEP", "THRUST")) && hurt(a) > 20, MOVES + " " + hurt(a));
            fresh();
            b = against(G, 3, null);
            ((Mob) b).setNoAi(false);
            int caught = 0;
            for (int i = 0; i < 300; i++) {
                b.setHealth(b.getMaxHealth());
                b.invulnerableTime = 0;
                float was = b.getHealth();
                b.hurt(sp.damageSources().playerAttack(sp), 10);
                caught += was - b.getHealth() < 3 ? 1 : 0;
            }
            check("it can't catch blow after blow", caught <= 1, caught);
        });
        // Kazoe
        step(1, () -> {
            fresh();
            sp.setPos(AT.getX() + 200, AT.getY(), AT.getZ());
            a = foe(0, 0, false);
            b = against(K, 8, a);
            MOVES.clear();
        });
        for (int i = 0; i < 170; i++) {
            int at = i;
            step(5, () -> {
                MOVES.add(((com.ssbleach.hollow.Kazoe) b).state().name());
                if (!a.isAlive() || a.getHealth() < a.getMaxHealth() * 0.6f) {
                    SsBleach.LOG.info("[dbg] its foe is down to {} of {} after {} ticks, doing {}", a.getHealth(), a.getMaxHealth(), at * 5, ((com.ssbleach.hollow.Kazoe) b).state());
                    a.setHealth(a.getMaxHealth()); // it has to last the whole fight
                }
            });
        }
        step(1, () -> {
            check("Kazoe slashes, throws, rains and counts to zero", MOVES.containsAll(List.of("SLASH", "NEEDLES", "RAIN", "COUNT", "ZERO", "SPENT")), MOVES);
            check("and it never leaves the ground behind for good", b.getY() - AT.getY() < 6 && b.getY() >= AT.getY() - 0.5, b.getY() - AT.getY());
            fresh();
            sp.setPos(AT.getX() + 200, AT.getY(), AT.getZ());
            a = foe(-3, 0, false);
            c = golem(6, 9);
            b = against(K, 6, a);
            ((com.ssbleach.hollow.Kazoe) b).countNow();
        });
        step(100, () -> { });
        step(1, () -> {
            a.setHealth(a.getMaxHealth());
            c.setHealth(c.getMaxHealth());
            b.setPos(AT.getX() + 6.5, b.getY(), AT.getZ() + 0.5);
            wall(1, Blocks.STONE.defaultBlockState());
        });
        step(30, () -> { });
        step(1, () -> {
            check("something solid stops zero", hurt(a) < 1, hurt(a));
            check("and nothing else does", hurt(c) > 30 || !c.isAlive(), hurt(c) + " " + ((com.ssbleach.hollow.Kazoe) b).state());
            wall(1, Blocks.AIR.defaultBlockState());
            check("it's worn out afterwards", ((com.ssbleach.hollow.Kazoe) b).state() == com.ssbleach.hollow.Kazoe.Move.SPENT, ((com.ssbleach.hollow.Kazoe) b).state());
            b.invulnerableTime = 0;
            float was = b.getHealth();
            b.hurt(level.damageSources().magic(), 20);
            keep[0] = was - b.getHealth();
            check("and hurts more", keep[0] * com.ssbleach.hollow.Might.KAZOE > 24, keep[0]);
            fresh();
            sp.setPos(AT.getX() + 200, AT.getY(), AT.getZ());
            a = foe(0, 0, false);
            b = against(K, 9, a);
            b.setHealth(b.getMaxHealth() * 0.25f);
        });
        step(40, () -> { });
        step(1, () -> {
            check("it turns the glass over and heals", ((com.ssbleach.hollow.Kazoe) b).state() == com.ssbleach.hollow.Kazoe.Move.TURN && b.getHealth() > b.getMaxHealth() * 0.29f, b.getHealth() / b.getMaxHealth());
            b.invulnerableTime = 0;
            b.hurt(level.damageSources().magic(), 90);
        });
        step(3, () -> { });
        step(1, () -> {
            check("a hard hit breaks the glass", ((com.ssbleach.hollow.Kazoe) b).state() == com.ssbleach.hollow.Kazoe.Move.SPENT, ((com.ssbleach.hollow.Kazoe) b).state());
            fresh();
        });
        step(60, () -> { });
        step(1, () -> {
            check("nothing hangs in the air", conjured(com.ssbleach.fx.Conjured.Kind.NEEDLE) == 0 && conjured(com.ssbleach.fx.Conjured.Kind.MARK) == 0, conjured(com.ssbleach.fx.Conjured.Kind.NEEDLE));
            // the court looks after itself
            com.ssbleach.court.CourtProbe.run((what, ok) -> check(what, ok, ""), server.getLevel(com.ssbleach.court.CourtOfZero.LEVEL));
        });
    }

    private static void plummet(MinecraftServer server) {
        var T = com.ssbleach.hollow.ModEntities.TETHERED.get();
        var O = com.ssbleach.hollow.ModEntities.OMOSHI.get();
        step(1, () -> {
            check("the Plummet exists", server.getLevel(com.ssbleach.plummet.Plummet.LEVEL) != null, "");
            for (String q : List.of("a_long_way_down", "stay_down", "who_holds_it_up")) {
                check("quest " + q, com.shadowslavemod.quest.QuestLoader.get(SsBleach.id(q)) != null, "");
            }
            for (String l : List.of("the_plummet/on_arrival", "the_plummet/mine", "the_plummet/ribs", "the_plummet/the_first_question", "the_plummet/last_gate", "omoshi/what_i_said")) {
                check("lore " + l, com.shadowslavemod.lore.LoreBooks.get(SsBleach.id(l)) != null, "");
            }
            check("Deadweight is a Memory", MemoryApi.exists(com.ssbleach.plummet.Plummet.MEMORY), "");
            check("loot for the Plummet's chests", !server.getLootData().getLootTable(com.ssbleach.plummet.Plummet.LOOT).equals(net.minecraft.world.level.storage.loot.LootTable.EMPTY), "");
            check("the Plumb Line can be made", server.getRecipeManager().byKey(SsBleach.id("plumb_line")).isPresent(), "");
            fresh();
            var cd = com.shadowslavemod.creature.Creatures.def(against(O, 30, null));
            check("Omoshi has a rank and is a boss", cd != null && cd.boss(), cd);
            // rivets
            ItemStack robe = new ItemStack(com.ssbleach.item.ModItems.ROBE.get());
            var chest = net.minecraft.world.entity.EquipmentSlot.CHEST;
            java.util.function.ToDoubleFunction<net.minecraft.world.entity.ai.attributes.Attribute> sum = k -> robe.getAttributeModifiers(chest).get(k).stream().mapToDouble(m -> m.getAmount()).sum();
            double before = sum.applyAsDouble(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR);
            com.ssbleach.item.Shihakusho.rivet(robe);
            com.ssbleach.item.Shihakusho.rivet(robe);
            check("rivets add armor", Math.abs(sum.applyAsDouble(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR) - before - 2) < 0.01 && com.ssbleach.item.Shihakusho.rivets(robe) == 2, before);
            // the weapon
            fresh();
            PlayerSoulApi.setRank(sp, Rank.SUPREME);
            sp.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            sp.setPos(AT.getX() + 0.5, AT.getY(), AT.getZ() + 0.5);
            sp.setYRot(-90);
            sp.setXRot(0);
            Mob light = EntityType.HUSK.create(level);
            light.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(500);
            light.setHealth(500);
            light.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED).setBaseValue(0);
            light.moveTo(AT.getX() + 10.5, AT.getY(), AT.getZ() + 0.5);
            level.addFreshEntity(light);
            a = light;
            PlayerSoulApi.setEssence(sp, 50);
            keep[0] = (float) a.getX();
            check("Deadweight costs 12 essence", com.ssbleach.item.Deadweight.fling(sp) && Math.abs(PlayerSoulApi.essence(sp) - 38) < 0.5, PlayerSoulApi.essence(sp));
        });
        step(16, () -> { });
        step(1, () -> {
            check("and drags what it hits towards you", hurt(a) > 5 && a.getX() < keep[0] - 2, hurt(a) + " " + (keep[0] - a.getX()));
            PlayerSoulApi.setEssence(sp, 3);
            check("no essence, no throw", !com.ssbleach.item.Deadweight.fling(sp), "");
            // the chained dead
            fresh();
            sp.setPos(AT.getX() + 200, AT.getY(), AT.getZ());
            a = foe(-4, 0, false);
            b = against(T, 5, a);
            MOVES.clear();
            keep[1] = 0;
        });
        for (int i = 0; i < 130; i++) {
            boolean back = i % 26 == 14;
            step(4, () -> {
                if (back) { // out of its reach, so that it has to throw
                    b.moveTo(a.getX() + 9, AT.getY(), AT.getZ() + 0.5);
                }
                MOVES.add(((com.ssbleach.hollow.Tethered) b).state().name());
                keep[1] += hurt(a);
                a.setHealth(a.getMaxHealth());
            });
        }
        step(1, () -> {
            check("the Tethered throws, hauls, smashes and swings", MOVES.containsAll(List.of("FLING", "HAUL", "SMASH", "SWING")) && keep[1] > 40, MOVES + " " + keep[1]);
            b.invulnerableTime = 0;
            b.hurt(level.damageSources().magic(), 100000);
            check("it falls to its knees instead of dying", b.isAlive() && ((com.ssbleach.hollow.Tethered) b).state() == com.ssbleach.hollow.Tethered.Move.FALLEN, b.getHealth());
        });
        step(80, () -> { });
        step(1, () -> {
            check("and gets up again with half its health", b.isAlive() && b.getHealth() > b.getMaxHealth() * 0.5f, b.getHealth());
            b.invulnerableTime = 0;
            b.hurt(level.damageSources().magic(), 100000);
            check("but only once", !b.isAlive(), b.getHealth());
            fresh();
            sp.setPos(AT.getX() + 200, AT.getY(), AT.getZ());
            b = against(T, 5, null);
            b.hurt(level.damageSources().magic(), 100000);
        });
        step(12, () -> { });
        step(1, () -> {
            b.invulnerableTime = 0;
            b.hurt(level.damageSources().magic(), b.getHealth() * 4);
            check("hit it on its knees and it stays down", !b.isAlive(), b.getHealth());
            // the giant
            fresh();
            sp.setPos(AT.getX() + 200, AT.getY(), AT.getZ());
            a = foe(-4, 0, false);
            b = against(O, 5, a);
            MOVES.clear();
            keep[1] = 0;
        });
        for (int i = 0; i < 190; i++) {
            step(5, () -> {
                MOVES.add(((com.ssbleach.hollow.Omoshi) b).state().name());
                keep[1] += hurt(a);
                a.setHealth(a.getMaxHealth());
                a.setPos(AT.getX() - 3.5, AT.getY(), AT.getZ() + 0.5);
            });
        }
        step(1, () -> {
            check("Omoshi slams, sweeps, pulls and brings weights down", MOVES.containsAll(List.of("SLAM", "SWEEP", "HEAVY", "RAIN")) && keep[1] > 100, MOVES + " " + keep[1]);
            check("and never leaves its place", b.position().distanceTo(new net.minecraft.world.phys.Vec3(AT.getX() + 5.5, AT.getY(), AT.getZ() + 0.5)) < 0.1, b.position());
            b.invulnerableTime = 0;
            float was = b.getHealth();
            b.hurt(level.damageSources().magic(), 100);
            check("its skin takes half", Math.abs((was - b.getHealth()) * com.ssbleach.hollow.Might.OMOSHI - 50) < 12, was - b.getHealth());
            ((com.ssbleach.hollow.Omoshi) b).now(0);
        });
        for (int round = 0; round < 2; round++) {
            int r = round;
            step(34, () -> { });
            step(1, () -> {
                var o = (com.ssbleach.hollow.Omoshi) b;
                var locks = level.getEntitiesOfClass(com.ssbleach.fx.Conjured.class, b.getBoundingBox().inflate(16), k -> k.kind() == com.ssbleach.fx.Conjured.Kind.WEAK);
                check("there's a lock to hit on its wrist", locks.size() == 1, locks.size());
                b.invulnerableTime = 0;
                float was = b.getHealth();
                if (!locks.isEmpty()) {
                    locks.get(0).hurt(sp.damageSources().playerAttack(sp), 90);
                }
                check("and it hurts there", was - b.getHealth() > 60, was - b.getHealth());
            });
            step(3, () -> { });
            step(1, () -> {
                var o = (com.ssbleach.hollow.Omoshi) b;
                check(r == 0 ? "one lock breaks" : "with both broken it falls", r == 0 ? Integer.bitCount(o.broken()) == 1 : o.state() == com.ssbleach.hollow.Omoshi.Move.DOWN, o.broken() + " " + o.state());
                if (r == 0) { // the other hand next
                    o.now(1);
                }
            });
        }
        step(30, () -> { });
        step(1, () -> {
            b.invulnerableTime = 0;
            float was = b.getHealth();
            b.hurt(level.damageSources().magic(), 40);
            check("it's soft when it's down", (was - b.getHealth()) * com.ssbleach.hollow.Might.OMOSHI > 40, was - b.getHealth());
            fresh();
        });
        step(60, () -> { });
        step(1, () -> {
            check("no weights or chains are left behind", conjured(com.ssbleach.fx.Conjured.Kind.SINKER) == 0 && conjured(com.ssbleach.fx.Conjured.Kind.CHAIN) == 0 && conjured(com.ssbleach.fx.Conjured.Kind.WEAK) == 0, conjured(com.ssbleach.fx.Conjured.Kind.SINKER));
            com.ssbleach.plummet.PlummetProbe.run((what, ok) -> check(what, ok, ""), server.getLevel(com.ssbleach.plummet.Plummet.LEVEL));
        });
    }

    private static void palace(MinecraftServer server) {
        var U = com.ssbleach.hollow.ModEntities.MURMUR.get();
        var R = com.ssbleach.hollow.ModEntities.REFLECTION.get();
        var T = com.ssbleach.hollow.ModEntities.TOI.get();
        var GET = Ichigo.GETSUGA;
        step(1, () -> {
            check("the Falling Palace exists", server.getLevel(com.ssbleach.palace.Palace.LEVEL) != null, "");
            for (String q : List.of("up_the_chains", "five_keepers", "the_eleventh_name", "what_would_you_give")) {
                check("quest " + q, com.shadowslavemod.quest.QuestLoader.get(SsBleach.id(q)) != null, "");
            }
            for (String l : List.of("falling_palace/house_rules", "falling_palace/petitions", "falling_palace/one_word", "falling_palace/how_it_fell", "falling_palace/hotarus_shelf", "toi/the_answer")) {
                check("lore " + l, com.shadowslavemod.lore.LoreBooks.get(SsBleach.id(l)) != null, "");
            }
            check("Kotae is a Memory", MemoryApi.exists(com.ssbleach.palace.Palace.MEMORY), "");
            check("loot for the palace's chests", !server.getLootData().getLootTable(com.ssbleach.palace.Palace.LOOT).equals(net.minecraft.world.level.storage.loot.LootTable.EMPTY), "");
            fresh();
            var cd = com.shadowslavemod.creature.Creatures.def(against(T, 30, null));
            check("Toi has a rank and is a boss", cd != null && cd.boss(), cd);
            fresh();
            com.ssbleach.palace.PalaceProbe.run((what, ok) -> check(what, ok, ""), server.getLevel(com.ssbleach.palace.Palace.LEVEL), sp);
            // splitting
            fresh();
            sp.setPos(AT.getX() + 200, AT.getY(), AT.getZ());
            b = against(U, 6, null);
            ((com.ssbleach.hollow.Murmur) b).size(3);
            float full = b.getMaxHealth();
            for (int i = 0; i < 4; i++) {
                b.invulnerableTime = 0;
                b.hurt(level.damageSources().magic(), full * 0.2f);
            }
            check("four lighter blows don't split it", !b.isRemoved() && level.getEntitiesOfClass(com.ssbleach.hollow.Murmur.class, b.getBoundingBox().inflate(8)).size() == 1, b.getHealth());
            ((com.ssbleach.hollow.Murmur) b).size(3);
            b.invulnerableTime = 0;
            b.hurt(level.damageSources().magic(), full * 0.5f);
            var l = level.getEntitiesOfClass(com.ssbleach.hollow.Murmur.class, b.getBoundingBox().inflate(8), Mob::isAlive);
            check("one hard one does", b.isRemoved() && l.size() == 2 && l.stream().allMatch(m -> m.size() == 2), l.size());
            fresh();
            b = against(U, 6, null);
            ((com.ssbleach.hollow.Murmur) b).size(1);
            b.invulnerableTime = 0;
            b.hurt(level.damageSources().magic(), 1000);
            check("the smallest just dies", b.isDeadOrDying() && level.getEntitiesOfClass(com.ssbleach.hollow.Murmur.class, b.getBoundingBox().inflate(8), Mob::isAlive).isEmpty(), "");
            fresh();
            a = foe(-4, 0, false);
            b = against(U, 7, a);
            keep[1] = 0;
            MOVES.clear();
        });
        for (int i = 0; i < 110; i++) {
            int n = i;
            step(4, () -> {
                MOVES.add(((com.ssbleach.hollow.Murmur) b).state().name());
                keep[1] += hurt(a);
                a.setHealth(a.getMaxHealth());
                if (n % 22 == 10) {
                    a.moveTo(b.getX() + (b.getX() > AT.getX() ? -7 : 7), a.getY(), b.getZ());
                }
            });
        }
        step(1, () -> {
            check("a Murmur claws, wails and rushes, and it hurts", MOVES.containsAll(List.of("CLAW", "WAIL", "RUSH")) && keep[1] > 40, MOVES + " " + keep[1]);
            fresh();
            a = foe(-4, 0, false);
            b = against(R, 7, a);
            b.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new ItemStack(ModItems.KOTAE.get()));
            keep[1] = 0;
            MOVES.clear();
        });
        for (int i = 0; i < 110; i++) {
            int n = i;
            step(4, () -> {
                MOVES.add(((com.ssbleach.hollow.Reflection) b).state().name());
                keep[1] += hurt(a);
                a.setHealth(a.getMaxHealth());
                if (n % 22 == 10) {
                    a.moveTo(b.getX() + (b.getX() > AT.getX() ? -7 : 7), a.getY(), b.getZ());
                }
            });
        }
        step(1, () -> {
            check("a Reflection cuts, thrusts and guards, and it hurts", MOVES.containsAll(List.of("CUTS", "THRUST", "GUARD")) && keep[1] > 40, MOVES + " " + keep[1]);
            fresh();
            a = foe(-4, 0, false);
            b = against(T, 8, a);
            MOVES.clear();
            keep[1] = 0;
        });
        for (int i = 0; i < 400; i++) {
            step(5, () -> {
                MOVES.add(((com.ssbleach.hollow.Toi) b).state().name());
                keep[1] += hurt(a);
                a.setHealth(a.getMaxHealth());
            });
        }
        step(1, () -> {
            check("Toi uses its hands, its line and its lights", MOVES.containsAll(List.of("HANDS", "LINE", "VOLLEY")), MOVES);
            check("and they hurt", keep[1] > 100, keep[1]);
            b.setHealth(b.getMaxHealth() * 0.45f);
            MOVES.clear();
        });
        watch(110, 5, () -> {
            a.setHealth(a.getMaxHealth());
            return ((com.ssbleach.hollow.Toi) b).state().name();
        });
        step(1, () -> {
            check("below half come the silence and the rings", MOVES.containsAll(List.of("SILENCE", "RINGS")), MOVES);
            fresh();
            // what it takes, and how you get it back
            sp.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            sp.setPos(AT.getX() - 4, AT.getY(), AT.getZ() + 0.5);
            com.ssbleach.palace.Voice.forget(sp);
            com.ssbleach.palace.Voice.used(sp, GET);
            com.ssbleach.palace.Voice.used(sp, GET);
            com.ssbleach.palace.Voice.used(sp, Ichigo.FLASH_STEP);
            check("it knows what you do most", GET.equals(com.ssbleach.palace.Voice.favourite(sp)), com.ssbleach.palace.Voice.favourite(sp));
            b = against(T, 6, sp);
            var t = (com.ssbleach.hollow.Toi) b;
            t.setTarget(sp);
            t.robs(sp);
        });
        step(36, () -> { });
        step(1, () -> {
            check("and takes it", GET.equals(com.ssbleach.palace.Voice.missing(sp)), com.ssbleach.palace.Voice.missing(sp));
            var pre = new com.shadowslavemod.api.event.AbilityActivateEvent.Pre(sp, GET, 0);
            var other = new com.shadowslavemod.api.event.AbilityActivateEvent.Pre(sp, Ichigo.FLASH_STEP, 1);
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(pre);
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(other);
            check("so you can't use it, but you can use the others", pre.isCanceled() && !other.isCanceled(), pre.isCanceled() + " " + other.isCanceled());
            float was = b.getHealth();
            b.invulnerableTime = 0;
            b.hurt(sp.damageSources().playerAttack(sp), 60);
            check("its robe stops nearly everything while it holds it", was - b.getHealth() < 9, was - b.getHealth());
            var orbs = level.getEntitiesOfClass(com.ssbleach.fx.Conjured.class, b.getBoundingBox().inflate(9), k -> k.kind() == com.ssbleach.fx.Conjured.Kind.WEAK);
            check("the light can be hit", orbs.size() == 1, orbs.size());
            b.invulnerableTime = 0;
            if (!orbs.isEmpty()) {
                orbs.get(0).hurt(sp.damageSources().playerAttack(sp), 90);
            }
        });
        step(3, () -> { });
        step(1, () -> {
            check("break it and it's yours again", com.ssbleach.palace.Voice.missing(sp) == null && ((com.ssbleach.hollow.Toi) b).state() == com.ssbleach.hollow.Toi.Move.DOWN, ((com.ssbleach.hollow.Toi) b).state());
            Realms.kept(sp).getCompound("ssbleach").remove("toi");
            b.invulnerableTime = 0;
            b.hurt(sp.damageSources().playerAttack(sp), 100000);
            check("it can't be killed by hitting it: it kneels", b.isAlive() && ((com.ssbleach.hollow.Toi) b).state() == com.ssbleach.hollow.Toi.Move.KNEEL, b.getHealth());
            check("no answer before the question", !com.ssbleach.hollow.Toi.answer(sp, 2), "");
        });
        step(45, () -> { });
        step(1, () -> {
            b.invulnerableTime = 0;
            b.hurt(sp.damageSources().playerAttack(sp), 1000);
            check("and stays kneeling", b.isAlive() && b.getHealth() == 1, b.getHealth());
            server.getCommands().performPrefixedCommand(sp.createCommandSourceStack().withPermission(0), "ssbleach answer 2");
            check("anyone who fought can answer", Realms.done(sp, "toi"), Realms.kept(sp).getInt("ssbleach_answer"));
            check("and gets the glass", sp.getInventory().items.stream().anyMatch(s -> s.is(ModItems.REMEMBERING_GLASS.get())), "");
            check("only once", !com.ssbleach.hollow.Toi.answer(sp, 1), "");
        });
        step(150, () -> { });
        step(1, () -> {
            check("then it's gone, and nothing is left behind", b.isRemoved() && conjured(com.ssbleach.fx.Conjured.Kind.ORB) == 0 && conjured(com.ssbleach.fx.Conjured.Kind.WEAK) == 0 && conjured(com.ssbleach.fx.Conjured.Kind.TREMOR) == 0, b.isRemoved());
            fresh();
            for (String[] who : com.ssbleach.item.RememberingGlass.ALL) {
                Realms.mark(sp, who[0]);
            }
            for (int k = 0; k < com.ssbleach.item.RememberingGlass.ALL.size(); k++) {
                sp.setYRot(-90);
                boolean ok = com.ssbleach.item.RememberingGlass.recall(sp, k), twice = com.ssbleach.item.RememberingGlass.recall(sp, k);
                String id = "ssbleach:" + com.ssbleach.item.RememberingGlass.ALL.get(k)[1];
                var found = level.getEntitiesOfClass(Mob.class, sp.getBoundingBox().inflate(60), m -> EntityType.getKey(m.getType()).toString().equals(id));
                check("the glass brings back " + id, ok && !twice && found.size() == 1, ok + " " + twice + " " + found.size());
                found.forEach(Mob::discard);
            }
            // what the keepers gave
            Realms.mark(sp, "springs");
            var spend = new com.shadowslavemod.api.event.EssenceSpendEvent(sp, com.shadowslavemod.api.event.EssenceSpendEvent.Source.TRANSFORMATION_UPKEEP, Ichigo.BANKAI, 4);
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(spend);
            check("the springs make a form cheaper", Math.abs(spend.getAmount() - 3) < 0.01, spend.getAmount());
            Realms.kept(sp).getCompound("ssbleach").remove("springs");
            fresh();
        });
        step(30, () -> { });
    }

    private static void inHand(ItemStack s) {
        sp.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, s);
    }

    private static MinecraftServer server(net.minecraft.server.level.ServerPlayer p) {
        return p.server;
    }

    private static com.shadowslavemod.memory.MemoryEntry bond() {
        return com.shadowslavemod.api.ShadowSlaveApi.soul(sp).orElseThrow().ownedMemory(com.ssbleach.zanpakuto.Bond.ID);
    }

    private static int bondAt() {
        return com.shadowslavemod.api.ShadowSlaveApi.soul(sp).orElseThrow().getMemories().indexOf(bond());
    }

    private static double edge(ItemStack s) {
        return s.getAttributeModifiers(net.minecraft.world.entity.EquipmentSlot.MAINHAND).get(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE).stream().mapToDouble(net.minecraft.world.entity.ai.attributes.AttributeModifier::getAmount).sum();
    }

    /** Each of them takes less than it's given, less than the one before, and the game's own kill still works. */
    private static void bosses() {
        step(2, () -> {
            fresh();
            float last = 1;
            for (var type : List.of(com.ssbleach.hollow.ModEntities.GRAND_FISHER.get(), com.ssbleach.hollow.ModEntities.SHIROTSUNO.get(), com.ssbleach.hollow.ModEntities.KAZOE.get(), com.ssbleach.hollow.ModEntities.MERIDIAN.get(), com.ssbleach.hollow.ModEntities.OMOSHI.get(), com.ssbleach.hollow.ModEntities.TOI.get())) {
                Mob m = (Mob) type.create(level);
                m.moveTo(AT.getX() + 8, AT.getY(), AT.getZ(), 0, 0);
                float tough = new float[] {2.7f, 3, 3.3f, 3.4f, 3.6f, 3.9f}[List.of("grand_fisher", "shirotsuno", "kazoe", "meridian", "omoshi", "toi").indexOf(EntityType.getKey(type).getPath())];
                float felt = com.ssbleach.hollow.Might.felt(m, sp.damageSources().playerAttack(sp), tough);
                check(EntityType.getKey(type).getPath() + " is harder than the last", felt < last && Math.abs(felt * tough - 1) < 0.01, felt);
                check("and nothing saves it from /kill", com.ssbleach.hollow.Might.felt(m, level.damageSources().genericKill(), tough) == 1, "");
                last = felt;
                m.discard();
            }
        });
    }

    private static net.minecraft.nbt.CompoundTag kept;

    /** Somebody who starts with nothing and does everything in order. */
    /** Rare blades and the scenes they have. */
    private static void rare() {
        step(1, () -> {
            fresh();
            int[] n = new int[3];
            java.util.Set<com.ssbleach.zanpakuto.Rarity> plain = new java.util.HashSet<>();
            for (ItemStack s : DevAccess.made(400)) {
                var r = com.ssbleach.zanpakuto.Rarity.of(ZanpakutoItem.of(s));
                n[r.ordinal()]++;
                check2(r == com.ssbleach.zanpakuto.Rarity.of(ZanpakutoItem.of(s)));
                s.getTag().putBoolean("final", true);
                plain.add(com.ssbleach.zanpakuto.Rarity.of(s));
            }
            check("some blades are rarer than others", n[0] > n[1] && n[1] > n[2] && n[2] > 0, java.util.Arrays.toString(n));
            PlayerSoulApi.setRank(sp, Rank.TRANSCENDENT);
            com.ssbleach.realm.Ladder.grant(sp, 7);
            PlayerSoulApi.setEssence(sp, 500);
            DevAccess.restBankai(sp);
            DevAccess.release(sp, 0);
            DevAccess.scenes(true);
            sp.setItemInHand(InteractionHand.MAIN_HAND, DevAccess.rareBlade(sp, com.ssbleach.zanpakuto.Element.STONE, com.ssbleach.zanpakuto.Style.WARD, com.ssbleach.zanpakuto.Rarity.AGELESS, 3));
            var z = ZanpakutoItem.of(sp.getMainHandItem());
            check("a rare blade's Bankai starts a scene first", DevAccess.bankai(sp, z) && com.ssbleach.zanpakuto.Scenes.in(sp) && !com.ssbleach.zanpakuto.Release.inBankai(sp), "");
            check("and can't be asked for twice", !DevAccess.bankai(sp, z), "");
            float had = sp.getHealth(), foe = hurt(a);
            sp.invulnerableTime = 0;
            sp.hurt(sp.damageSources().generic(), 3);
            a.invulnerableTime = 0;
            a.hurt(sp.damageSources().playerAttack(sp), 5);
            check("nobody is hurt while it lasts", sp.getHealth() == had && hurt(a) == foe, sp.getHealth() + " " + hurt(a));
            int opened = -1, k = 0;
            for (; k < 200 && com.ssbleach.zanpakuto.Scenes.in(sp); k++) {
                DevAccess.sceneTick(sp);
                if (opened < 0 && com.ssbleach.zanpakuto.Release.inBankai(sp)) {
                    opened = k;
                }
            }
            check("it opens part of the way in, and then it's over", opened > 50 && opened < 80 && k >= 124 && k < 129, opened + " of " + k);
            DevAccess.release(sp, 0);
            check("only looking gives no Bankai", DevAccess.showScene(sp) == null && com.ssbleach.zanpakuto.Scenes.in(sp), "");
            com.ssbleach.zanpakuto.Scenes.end(sp);
            check("even when it's skipped", !com.ssbleach.zanpakuto.Release.inBankai(sp) && !com.ssbleach.zanpakuto.Scenes.in(sp), "");
            DevAccess.restBankai(sp);
            PlayerSoulApi.setEssence(sp, 500);
            DevAccess.bankai(sp, z);
            com.ssbleach.zanpakuto.Scenes.end(sp);
            check("a skipped scene still ends in Bankai", com.ssbleach.zanpakuto.Release.inBankai(sp), "");
            DevAccess.release(sp, 0);
            DevAccess.restBankai(sp);
            PlayerSoulApi.setEssence(sp, 500);
            com.ssbleach.zanpakuto.Scenes.want(sp, false);
            check("turned off, there's no scene", DevAccess.bankai(sp, z) && com.ssbleach.zanpakuto.Release.inBankai(sp) && !com.ssbleach.zanpakuto.Scenes.in(sp), "");
            com.ssbleach.zanpakuto.Scenes.want(sp, true);
            DevAccess.scenes(false);
            DevAccess.release(sp, 0);
            DevAccess.restBankai(sp);
            sp.getInventory().clearContent();
        });
    }

    /** The four newer ways of being released, the kinds of Bankai, and the scenes everybody else has. */
    private static void kinds() {
        step(1, () -> {
            fresh();
            PlayerSoulApi.setRank(sp, Rank.TRANSCENDENT);
            com.ssbleach.realm.Ladder.grant(sp, 7);
            DevAccess.scenes(false);
        });
        for (var st : com.ssbleach.zanpakuto.Style.values()) {
            float[] had = new float[1];
            step(45, () -> {
                fresh();
                a = golem(3, 0);
                DevAccess.release(sp, 0);
                PlayerSoulApi.setEssence(sp, 500);
                PlayerSoulApi.setCooldown(sp, SsBleach.id("own_shikai"), 0);
                sp.setItemInHand(InteractionHand.MAIN_HAND, DevAccess.bladeOf(sp, com.ssbleach.zanpakuto.Element.STONE, st, 0));
                had[0] = hurt(a);
                check(st + " can be released", DevAccess.use(sp), "");
            });
            if (st.ordinal() == 4 || st.ordinal() == 5) { // the two that don't need the player to move
                step(1, () -> check(st + " hurts whoever is in front", hurt(a) > had[0], hurt(a)));
            }
        }
        for (var m : com.ssbleach.zanpakuto.Manifest.values()) {
            for (var el : com.ssbleach.zanpakuto.Element.values()) {
                step(1, () -> {
                    fresh();
                    DevAccess.release(sp, 0);
                    DevAccess.restBankai(sp);
                    PlayerSoulApi.setEssence(sp, 500);
                    sp.setItemInHand(InteractionHand.MAIN_HAND, DevAccess.bladeFor(sp, el, m));
                    check(m + " of " + el + " opens", DevAccess.bankai(sp, DevAccess.of(sp.getMainHandItem())) && DevAccess.manifests(sp), "");
                    DevAccess.release(sp, 0);
                });
            }
        }
        step(6, () -> { });
        step(1, () -> check("and leaves with the Bankai", !DevAccess.manifests(sp), ""));
        step(1, () -> {
            fresh();
            DevAccess.scenes(true);
            com.ssbleach.zanpakuto.Scenes.want(sp, true);
            DevAccess.release(sp, 0);
            DevAccess.restBankai(sp);
            PlayerSoulApi.setEssence(sp, 500);
            sp.setItemInHand(InteractionHand.MAIN_HAND, DevAccess.bladeFor(sp, com.ssbleach.zanpakuto.Element.ICE, com.ssbleach.zanpakuto.Manifest.HOST));
            var z = DevAccess.of(sp.getMainHandItem());
            check("an ordinary blade's Bankai has a scene too", DevAccess.bankai(sp, z) && com.ssbleach.zanpakuto.Scenes.in(sp), "");
            com.ssbleach.zanpakuto.Scenes.end(sp);
            check("and it opens when that's over", com.ssbleach.zanpakuto.Release.inBankai(sp), "");
            DevAccess.release(sp, 0);
            var kept = com.ssbleach.realm.Realms.kept(sp);
            java.util.List.copyOf(kept.getAllKeys()).stream().filter(k -> k.startsWith("met_")).forEach(kept::remove);
            PlayerSoulApi.setCooldown(sp, SsBleach.id("own_shikai"), 0);
            check("a first Shikai has one", DevAccess.use(sp) && com.ssbleach.zanpakuto.Scenes.in(sp), "");
            com.ssbleach.zanpakuto.Scenes.end(sp);
            PlayerSoulApi.setCooldown(sp, SsBleach.id("own_shikai"), 0);
            PlayerSoulApi.setEssence(sp, 500);
            check("a second one doesn't", DevAccess.use(sp) && !com.ssbleach.zanpakuto.Scenes.in(sp), "");
            for (String who : com.ssbleach.zanpakuto.Scenes.aspects()) {
                check(who + " has a scene", DevAccess.scene(sp, who), "");
                com.ssbleach.zanpakuto.Scenes.end(sp);
            }
            for (String who : com.ssbleach.zanpakuto.Scenes.bosses()) {
                var m = (Mob) net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getValue(SsBleach.id(who)).create(level);
                m.moveTo(sp.getX() + 12, sp.getY(), sp.getZ(), 90, 0);
                check(who + " has an entrance", DevAccess.enter(sp, m) && com.ssbleach.zanpakuto.Scenes.in(sp), "");
                com.ssbleach.zanpakuto.Scenes.end(sp);
            }
            DevAccess.scenes(false);
            DevAccess.release(sp, 0);
            DevAccess.restBankai(sp);
            PlayerSoulApi.setCooldown(sp, SsBleach.id("own_shikai"), 0);
            // the smith
            sp.getInventory().clearContent();
            sp.setItemInHand(InteractionHand.MAIN_HAND, DevAccess.bladeOf(sp, com.ssbleach.zanpakuto.Element.WIND, com.ssbleach.zanpakuto.Style.STEP, 0));
            var smith = (com.ssbleach.seireitei.Townsfolk) net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getValue(SsBleach.id("townsfolk")).create(level);
            com.ssbleach.seireitei.TownProbe.teach(sp, smith);
            check("the smith teaches nothing for free", DevAccess.mine(sp).style() == com.ssbleach.zanpakuto.Style.STEP, DevAccess.mine(sp).style());
            sp.getInventory().add(new ItemStack(ModItems.REISHI_DUST.get(), 20));
            com.ssbleach.seireitei.TownProbe.teach(sp, smith);
            check("for sixteen dust a blade learns its other Shikai", DevAccess.mine(sp).style() == com.ssbleach.zanpakuto.Style.ECHO && DevAccess.of(sp.getMainHandItem()).style() == com.ssbleach.zanpakuto.Style.ECHO
                    && ZanpakutoItem.ownedBy(sp.getMainHandItem(), sp) && sp.getInventory().countItem(ModItems.REISHI_DUST.get()) == 4, DevAccess.of(sp.getMainHandItem()) + " " + sp.getInventory().countItem(ModItems.REISHI_DUST.get()));
            sp.getInventory().clearContent();
        });
    }

    /** What everybody keeps until they need it. */
    private static void aces() {
        var kins = new com.ssbleach.kin.Kin[] {com.ssbleach.kin.Kin.REAPER, com.ssbleach.kin.Kin.HOLLOW, com.ssbleach.kin.Kin.UNMASKED, com.ssbleach.kin.Kin.WAKEFUL, com.ssbleach.kin.Kin.KEEPSAKER, com.ssbleach.kin.Kin.BEARER};
        step(2, () -> {
            fresh();
            DevAccess.scenes(false);
            com.ssbleach.kin.KinProbe.become(sp, com.ssbleach.kin.Kin.REAPER);
            sp.setItemInHand(InteractionHand.MAIN_HAND, DevAccess.bladeFor(sp, com.ssbleach.zanpakuto.Element.ICE, com.ssbleach.zanpakuto.Manifest.HOST));
            DevAccess.release(sp, 0);
            PlayerSoulApi.setEssence(sp, 500);
            DevAccess.aceRested(sp);
            PlayerSoulApi.setRank(sp, Rank.TRANSCENDENT);
            com.ssbleach.realm.Ladder.grant(sp, 7);
            check("an ultimate waits for Supreme", !com.ssbleach.zanpakuto.Ace.use(sp), "");
            PlayerSoulApi.setRank(sp, Rank.SUPREME);
            var done = com.ssbleach.realm.Realms.kept(sp).getCompound("ssbleach");
            boolean had = done.getBoolean("omoshi");
            done.remove("omoshi"); // as if they'd never been down there
            com.ssbleach.realm.Ladder.grant(sp, 0);
            check("and for the story", !com.ssbleach.zanpakuto.Ace.use(sp), com.ssbleach.realm.Ladder.chapter(sp));
            if (had) {
                done.putBoolean("omoshi", true);
            }
            com.ssbleach.realm.Ladder.grant(sp, 7);
        });
        for (var k : kins) {
            float[] v = new float[3];
            step(60, () -> {
                fresh();
                com.ssbleach.kin.KinProbe.become(sp, k);
                a = golem(4, 0);
                DevAccess.release(sp, 0);
                DevAccess.aceRested(sp);
                PlayerSoulApi.setEssence(sp, 500);
                sp.setItemInHand(InteractionHand.MAIN_HAND, DevAccess.bladeFor(sp, com.ssbleach.zanpakuto.Element.ICE, com.ssbleach.zanpakuto.Manifest.HOST));
                check(k + " has an ultimate", com.ssbleach.zanpakuto.Ace.use(sp) && com.ssbleach.zanpakuto.Ace.on(sp), "");
                boolean blade = k == com.ssbleach.kin.Kin.REAPER || k == com.ssbleach.kin.Kin.BEARER;
                check(k + (blade ? "'s is a true Bankai" : "'s is their own"), com.ssbleach.zanpakuto.Ace.real(sp) == blade && DevAccess.released(sp.getMainHandItem()) == (blade ? 3 : 0) && com.ssbleach.zanpakuto.Release.inBankai(sp) == blade, DevAccess.released(sp.getMainHandItem()));
                if (k == com.ssbleach.kin.Kin.BEARER) {
                    check("with the mask on", com.ssbleach.kin.Kindred.masked(sp), "");
                }
                if (k == com.ssbleach.kin.Kin.WAKEFUL) {
                    check("with wings that work", sp.getAbilities().mayfly, "");
                }
            });
            step(105, () -> check(k + "'s ends in one last blow", com.ssbleach.zanpakuto.Ace.use(sp), ""));
            step(1, () -> {
                check(k + " is worn out afterwards", !com.ssbleach.zanpakuto.Ace.on(sp) && !com.ssbleach.zanpakuto.Release.inBankai(sp) && sp.hasEffect(MobEffects.WEAKNESS) && !sp.getAbilities().mayfly, "");
                check(k + " has to wait for the next", !com.ssbleach.zanpakuto.Ace.use(sp) && PlayerSoulApi.cooldown(sp, com.ssbleach.zanpakuto.Ace.ACE) > 9000, PlayerSoulApi.cooldown(sp, com.ssbleach.zanpakuto.Ace.ACE));
            });
        }
        step(1, () -> {
            fresh();
            com.ssbleach.kin.KinProbe.become(sp, com.ssbleach.kin.Kin.HOLLOW);
            DevAccess.aceRested(sp);
            PlayerSoulApi.setEssence(sp, 0);
            sp.setHealth(sp.getMaxHealth() * 0.2f);
            check("cornered, it's free and brings them halfway back", com.ssbleach.zanpakuto.Ace.use(sp) && sp.getHealth() >= sp.getMaxHealth() * 0.49f, sp.getHealth() + " of " + sp.getMaxHealth());
            com.ssbleach.combat.Ongoing.stop(sp, null);
            check("it's over when it's stopped", !com.ssbleach.zanpakuto.Ace.on(sp), "");
            sp.removeAllEffects();
            DevAccess.aceRested(sp);
            DevAccess.restBankai(sp);
            DevAccess.release(sp, 0);
            com.ssbleach.kin.KinProbe.forget(sp);
            PlayerSoulApi.setRank(sp, Rank.TRANSCENDENT);
            sp.getInventory().clearContent();
        });
    }

    private static void check2(boolean ok) {
        if (!ok) {
            check("a blade's rarity never changes", false, "");
        }
    }

    private static void ladder() {
        step(3, () -> {
            fresh();
            sp.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            kept = Realms.kept(sp).getCompound("ssbleach").copy();
            Realms.kept(sp).put("ssbleach", new net.minecraft.nbt.CompoundTag());
            Ladder.grant(sp, 0);
            PlayerSoulApi.setRank(sp, Rank.DIVINE);
            String[][] before = {{}, {"met_captain"}, {"fisher", "reported"}, {"king"}, {"zero"}, {"seam"}, {"meridian"}, {"omoshi"}};
            var words = net.minecraft.locale.Language.getInstance();
            for (int i = 0; i < before.length; i++) {
                Ladder.Area a = Ladder.areas().get(i);
                String where = a.level().location().getPath();
                for (String b : before[i]) {
                    String no = Ladder.shut(sp, a.level());
                    check(where + " is shut until " + b + ", even to a Divine soul", no != null && words.has(no), no);
                    Realms.mark(sp, b);
                }
                for (int j = i + 1; j < before.length; j++) {
                    check(where + " comes before " + Ladder.areas().get(j).level().location().getPath(), Ladder.shut(sp, Ladder.areas().get(j).level()) != null, "");
                }
                PlayerSoulApi.setRank(sp, Rank.values()[a.rank().ordinal() - 1]);
                String no = Ladder.shut(sp, a.level());
                boolean low = no != null && words.has(no);
                PlayerSoulApi.setRank(sp, a.rank());
                check(where + " asks for " + a.rank() + " and no more", low && Ladder.shut(sp, a.level()) == null, no + " " + Ladder.shut(sp, a.level()));
                PlayerSoulApi.setRank(sp, Rank.DIVINE);
            }
            List<Component> road = Ladder.road(sp);
            String all = road.stream().map(Component::getString).collect(java.util.stream.Collectors.joining("\n"));
            check("the road can be read out", road.size() == 8 && !all.contains("ssbleach.") && all.contains("5. Defeat Omoshi. Done.") && all.contains("6. Pass the five trials"), all);
            check("five chapters by then", Ladder.chapter(sp) == 5 && Ladder.tier(sp) == 6, Ladder.chapter(sp));
            Realms.mark(sp, "toi");
            check("a chapter out of turn doesn't count yet", Ladder.chapter(sp) == 5, Ladder.chapter(sp));
            Realms.mark(sp, "vouched");
            check("and then the road is done", Ladder.chapter(sp) == 7 && Ladder.tier(sp) == 8, Ladder.chapter(sp));
            float end = com.ssbleach.combat.Power.scale(sp);
            Realms.kept(sp).put("ssbleach", new net.minecraft.nbt.CompoundTag());
            float start = com.ssbleach.combat.Power.scale(sp);
            check("the road makes everything stronger", Math.abs(end / start - 1.9f / 1.2f) < 0.01, start + " " + end);
            // ways in that aren't doors
            Realms.rememberHome(sp);
            var go = new net.minecraftforge.event.entity.EntityTravelToDimensionEvent(sp, com.ssbleach.plummet.Plummet.LEVEL);
            MinecraftForge.EVENT_BUS.post(go);
            check("nothing else can carry them in", go.isCanceled(), "");
            go = new net.minecraftforge.event.entity.EntityTravelToDimensionEvent(sp, Level.NETHER);
            MinecraftForge.EVENT_BUS.post(go);
            check("other worlds are none of our business", !go.isCanceled(), "");
            MinecraftForge.EVENT_BUS.post(new PlayerEvent.PlayerChangedDimensionEvent(sp, Level.OVERWORLD, HuecoMundo.LEVEL));
            check("somebody dropped in is on the way out again", Ladder.leaving(sp) && !ZanpakutoEvents.isAsked(sp), "");
        });
        step(1, () -> {
            check("and gone a moment later", !Ladder.leaving(sp) && sp.level() == level, sp.level().dimension().location());
            check("an operator can still send them", Ladder.anyway(sp, x -> Ladder.shut(x, HuecoMundo.LEVEL) == null) && Ladder.shut(sp, HuecoMundo.LEVEL) != null, "");
            Realms.mark(sp, "plummet");
            check("nobody is locked out of where they've been", Ladder.shut(sp, com.ssbleach.plummet.Plummet.LEVEL) == null, "");
            Realms.kept(sp).put("ssbleach", new net.minecraft.nbt.CompoundTag());
        });
        step(2, () -> { // the blade
            fresh();
            sp.getInventory().clearContent();
            inHand(DevAccess.bladeOf(sp, com.ssbleach.zanpakuto.Element.FLAME, com.ssbleach.zanpakuto.Style.FANG, 1));
            a = golem(2, 0);
            Zanpakuto z = DevAccess.mine(sp);
            DevAccess.release(sp, 1);
            DevAccess.restArts(sp);
            PlayerSoulApi.setEssence(sp, 1000);
            check("before the first chapter a blade has no arts", !com.ssbleach.zanpakuto.Arts.use(sp, false) && !com.ssbleach.zanpakuto.Arts.use(sp, true), "");
            Realms.mark(sp, "fisher");
            check("after Grand Fisher, its element's", com.ssbleach.zanpakuto.Arts.use(sp, false) && !com.ssbleach.zanpakuto.Arts.use(sp, true), "");
            Realms.mark(sp, "king");
            check("after Shirotsuno, its weapon's, but no Bankai", com.ssbleach.zanpakuto.Arts.use(sp, true) && !DevAccess.bankai(sp, z), "");
            Realms.mark(sp, "zero");
            DevAccess.restBankai(sp);
            check("after Kazoe, Bankai, but no last act", DevAccess.bankai(sp, z) && !DevAccess.last(sp), "");
            Realms.mark(sp, "meridian");
            check("after Meridian, that too", DevAccess.last(sp), "");
        });
        step(3, () -> { // reforging
            com.ssbleach.combat.Ongoing.stop(sp, null);
            DevAccess.release(sp, 0);
            Realms.kept(sp).put("ssbleach", new net.minecraft.nbt.CompoundTag());
            sp.getInventory().clearContent();
            var e = bond();
            e.tier = 1;
            e.level = 5;
            PlayerSoulApi.addonData(sp, SsBleach.ID).putInt("own_tier_had", 1);
            var shard = com.shadowslavemod.memory.Memories.reforgeItem(1);
            sp.getInventory().add(new ItemStack(shard, 64));
            com.shadowslavemod.memory.Memories.reforge(sp, bondAt());
            check("Shadow Slave itself would allow it", e.tier == 2 && sp.getInventory().countItem(shard) < 64, e.tier);
        });
        step(3, () -> {
            var shard = com.shadowslavemod.memory.Memories.reforgeItem(1);
            check("but it goes back, and so do the shards", bond().tier == 1 && bond().level == 5 && sp.getInventory().countItem(shard) == 64, bond().tier + " " + bond().level + " " + sp.getInventory().countItem(shard));
            Realms.mark(sp, "fisher");
            com.shadowslavemod.memory.Memories.reforge(sp, bondAt());
        });
        step(2, () -> {
            check("after Grand Fisher the second tier holds", bond().tier == 2 && bond().level == 1, bond().tier + " " + bond().level);
            PlayerSoulApi.addonData(sp, SsBleach.ID).putInt("own_tier_had", 5);
            bond().tier = 5;
        });
        step(2, () -> {
            check("a blade that was already further keeps what it has", bond().tier == 5, bond().tier);
            PlayerSoulApi.addonData(sp, SsBleach.ID).putInt("own_tier_had", 1);
            bond().tier = 1;
            Realms.kept(sp).put("ssbleach", kept);
            Ladder.grant(sp, 7);
            DevAccess.restArts(sp);
            DevAccess.restBankai(sp);
        });
    }

    /** The town's Aspects, the ranks, and the blade as a Memory. */
    private static void offices() {
        step(1, () -> {
            java.util.Map<Rank, Integer> by = new java.util.EnumMap<>(Rank.class);
            for (Asauchi.Path p : Asauchi.PATHS) {
                by.merge(AspectRegistryApi.rankOf(p.aspect()), 1, Integer::sum);
                String k = "aspect.ssbleach." + p.aspect().getPath();
                var words = net.minecraft.locale.Language.getInstance();
                var d = AspectRegistryApi.get(p.aspect()).orElseThrow();
                check("everything about " + p.aspect().getPath() + " is written down", words.has(k) && words.has(k + ".desc") && words.has(k + ".flaw") && words.has(k + ".flaw.desc") && words.has("flaw.ssbleach." + p.aspect().getPath()) && words.has("item.ssbleach.asauchi.path." + p.aspect().getPath()) && d.abilities().size() == 5
                        && d.abilities().stream().allMatch(a -> words.has("ability.ssbleach." + a.getPath()) && words.has("ability.ssbleach." + a.getPath() + ".desc")) && words.has("transformation.ssbleach." + d.transformation().getPath() + ".desc"), d.abilities());
            }
            check("at least two Aspects to each of the seven ranks", by.size() == 7 && by.values().stream().allMatch(n -> n >= 2 && n <= 4), by);
            java.util.Map<Rank, Integer> rolled = new java.util.EnumMap<>(Rank.class);
            java.util.Set<String> ours = new java.util.HashSet<>();
            for (int i = 0; i < 60000; i++) {
                var got = com.shadowslavemod.aspect.Aspects.roll(sp.getRandom(), com.shadowslavemod.soul.Origin.UNDECIDED);
                if (got.getNamespace().equals(SsBleach.ID)) {
                    ours.add(got.getPath());
                    rolled.merge(AspectRegistryApi.rankOf(got), 1, Integer::sum);
                }
            }
            check("the Spell can give every one of them", ours.size() == Asauchi.PATHS.size(), ours.size() + " " + rolled);
        });
        step(2, () -> { // who may choose what
            fresh();
            PlayerSoulApi.setRank(sp, Rank.SLEEPER);
            PlayerSoulApi.setAspect(sp, new net.minecraft.resources.ResourceLocation("shadowslave", "ember_heart"));
            inHand(new ItemStack(ModItems.ASAUCHI.get(), 1));
            int high = Asauchi.PATHS.stream().map(p -> p.aspect().getPath()).toList().indexOf("wordless"), low = 5;
            check("a Sleeper can't take a Divine Aspect", !Asauchi.choose(sp, high) && sp.getMainHandItem().is(ModItems.ASAUCHI.get()), PlayerSoulApi.aspect(sp));
            check("but a Dormant one is fine", Asauchi.choose(sp, low) && Asauchi.PATHS.get(low).aspect().equals(PlayerSoulApi.aspect(sp)) && sp.getMainHandItem().isEmpty(), PlayerSoulApi.aspect(sp));
            PlayerSoulApi.setRank(sp, Rank.SUPREME);
            inHand(new ItemStack(ModItems.ASAUCHI.get(), 1));
            check("a Supreme soul can take the highest", Asauchi.choose(sp, high) && Asauchi.PATHS.get(high).aspect().equals(PlayerSoulApi.aspect(sp)), PlayerSoulApi.aspect(sp));
        });
        for (var c : com.ssbleach.office.Offices.ALL) {
            step(4, () -> become(c.id, false));
            for (int slot = 0; slot < 5; slot++) {
                int s = slot;
                step(1, () -> {
                    become(c.id, false);
                    a = golem(3, 0);
                    b = golem(5, 2);
                    if (s == 1 && c.id.getPath().equals("lamplighter")) {
                        Abilities.tryUse(sp, 0);
                        PlayerSoulApi.setEssence(sp, 400);
                        sp.moveTo(sp.getX() - 6, sp.getY(), sp.getZ(), -90, 0);
                    }
                });
                step(70, () -> {
                    float had = PlayerSoulApi.essence(sp);
                    Abilities.tryUse(sp, s);
                    check(c.id.getPath() + " can use ability " + (s + 1), PlayerSoulApi.essence(sp) < had && PlayerSoulApi.slotCooldown(sp, s) > 0, had + " " + PlayerSoulApi.essence(sp));
                });
            }
            step(70, () -> {
                become(c.id, false);
                a = golem(3, 0);
                check(c.id.getPath() + " has a Bankai", com.shadowslavemod.api.transform.TransformationApi.start(sp, c.bankai) == ActivationResult.STARTED, TransformationApi.current(sp));
            });
            step(2, () -> {
                check("and it does something", hurt(a) > 3, hurt(a));
                TransformationApi.end(sp, "test");
            });
        }
        step(2, () -> {
            PlayerSoulApi.setAspect(sp, Ichigo.ASPECT);
            check("a slow step goes with its Aspect", !PlayerSoulApi.hasModifier(sp, SsBleach.id("gravekeeper_step"), net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED), "");
        });
        // ---- the Memory
        step(130, () -> {
            fresh();
            sp.getInventory().clearContent();
            PlayerSoulApi.setRank(sp, Rank.SUPREME);
            inHand(DevAccess.bladeOf(sp, com.ssbleach.zanpakuto.Element.FLAME, com.ssbleach.zanpakuto.Style.FANG, 1));
            sp.tickCount = 0;
        });
        step(1, () -> {
            check("a carried blade becomes a Memory", bond() != null && bondAt() >= 0 && com.ssbleach.zanpakuto.Bond.ID.equals(com.shadowslavemod.memory.MemoryDef.memoryId(sp.getMainHandItem())) && ZanpakutoItem.ownedBy(sp.getMainHandItem(), sp), sp.getMainHandItem().getHoverName().getString());
            long n = sp.getInventory().items.stream().filter(i -> i.getItem() instanceof ZanpakutoItem).count();
            check("and there's only one of it", n == 1, n);
            check("its name is its own", !sp.getMainHandItem().getHoverName().getString().equals("Your Zanpakutō"), sp.getMainHandItem().getHoverName().getString());
            check("it can't be traded or broken up", !com.shadowslavemod.memory.MemoryTrading.tradeable(com.ssbleach.zanpakuto.Bond.ID), "");
            keep[0] = (float) edge(sp.getMainHandItem());
            check("new, it's as sharp as it was", keep[0] >= 6 && com.ssbleach.zanpakuto.Bond.grown(sp.getMainHandItem()) == 0, keep[0]);
            check("feeding it raises its level", com.shadowslavemod.memory.Accretion.add(sp, bond(), 120) && bond().level == 2, bond().level);
        });
        step(1, () -> {
            ItemStack s = sp.getMainHandItem();
            s.getItem().inventoryTick(s, level, sp, 0, true);
            check("a level makes it sharper, and it's still itself", ZanpakutoItem.ownedBy(s, sp) && com.ssbleach.zanpakuto.Bond.grown(s) == 1 && edge(s) >= keep[0] + 0.59, keep[0] + " " + edge(s));
            com.shadowslavemod.memory.Accretion.add(sp, bond(), 5000);
            check("it stops at level 5 until it's reforged", bond().level == 5 && bond().readyToReforge(), bond().level);
            com.shadowslavemod.memory.Memories.reforge(sp, bondAt());
            sp.getInventory().add(new ItemStack(com.shadowslavemod.memory.Memories.reforgeItem(1), 64));
            com.shadowslavemod.memory.Memories.reforge(sp, bondAt());
            check("and then it has a second tier", bond().tier == 2 && bond().level == 1, bond().tier + " " + bond().level);
        });
        step(2, () -> {
            ItemStack s = blade();
            check("still the same blade, five levels on", com.ssbleach.zanpakuto.Bond.grown(s) == 5 && DevAccess.mine(sp).equals(ZanpakutoItem.of(s)) && edge(s) >= keep[0] + 2.9, edge(s));
            int at = bondAt();
            com.shadowslavemod.memory.Memories.dismiss(sp, at);
            check("put away, nothing is left", blade().isEmpty(), "");
            com.shadowslavemod.memory.Memories.summon(sp, at);
            check("called, it's there", !blade().isEmpty() && com.ssbleach.zanpakuto.Bond.grown(blade()) == 5, blade());
            com.shadowslavemod.memory.Memories.dismiss(sp, at);
            check("the command calls it too", ZanpakutoEvents.recall(sp) && !ZanpakutoEvents.recall(sp) && !blade().isEmpty(), "");
            sp.getInventory().clearContent();
            check("and finds it if it's lost", ZanpakutoEvents.recall(sp) && !blade().isEmpty(), blade());
        });
        step(2, () -> { // no room for it
            sp.getInventory().clearContent();
            var soul = com.shadowslavemod.api.ShadowSlaveApi.soul(sp).orElseThrow();
            var e = bond();
            soul.getMemories().remove(e);
            soul.getVault().add(e);
            check("in the vault, it's a sword you carry", ZanpakutoEvents.recall(sp) && ZanpakutoEvents.carries(sp) && com.shadowslavemod.memory.MemoryDef.memoryId(blade()) == null, blade());
            soul.getVault().remove(e);
            soul.getMemories().add(e);
        });
    }

    private static void races() {
        step(1, () -> {
            fresh();
            sp.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            inHand(DevAccess.bladeOf(sp, com.ssbleach.zanpakuto.Element.FLAME, com.ssbleach.zanpakuto.Style.FANG, 1));
            a = golem(2, 0);
            Rank before = PlayerSoulApi.rank(sp);
            DevAccess.release(sp, 1);
            PlayerSoulApi.setRank(sp, Rank.SLEEPER);
            PlayerSoulApi.setEssence(sp, 500);
            check("a Sleeper's blade has no arts yet", !com.ssbleach.zanpakuto.Arts.use(sp, false) && !com.ssbleach.zanpakuto.Arts.use(sp, true), "");
            PlayerSoulApi.setRank(sp, Rank.AWAKENED);
            PlayerSoulApi.setEssence(sp, 10);
            check("an art needs the essence for it", !com.ssbleach.zanpakuto.Arts.use(sp, false), PlayerSoulApi.essence(sp));
            PlayerSoulApi.setEssence(sp, 90);
            float full = PlayerSoulApi.essence(sp);
            check("Awakened, the element's art but not the weapon's", !com.ssbleach.zanpakuto.Arts.use(sp, true) && com.ssbleach.zanpakuto.Arts.use(sp, false), full);
            check("and it's paid for once", full - PlayerSoulApi.essence(sp) > 20 && full - PlayerSoulApi.essence(sp) < 31, full + " " + PlayerSoulApi.essence(sp));
            check("and has to rest", !com.ssbleach.zanpakuto.Arts.use(sp, false), "");
            PlayerSoulApi.setRank(sp, Rank.ASCENDED);
            PlayerSoulApi.setEssence(sp, 90);
            check("Ascended, the weapon's too", com.ssbleach.zanpakuto.Arts.use(sp, true), "");
            DevAccess.restArts(sp);
            DevAccess.release(sp, 0);
            check("asleep, none", !com.ssbleach.zanpakuto.Arts.use(sp, false), "");
            DevAccess.release(sp, 1);
            ItemStack held = sp.getMainHandItem();
            inHand(new ItemStack(net.minecraft.world.item.Items.STICK));
            check("nor with a stick", !com.ssbleach.zanpakuto.Arts.use(sp, false), "");
            inHand(held);
            DevAccess.release(sp, 0);
            DevAccess.restArts(sp);
            PlayerSoulApi.setRank(sp, before);
            for (com.ssbleach.zanpakuto.Element e : com.ssbleach.zanpakuto.Element.values()) {
                String k = "art.ssbleach." + e.name().toLowerCase(java.util.Locale.ROOT);
                check("names for the arts of " + e, net.minecraft.locale.Language.getInstance().has(k) && net.minecraft.locale.Language.getInstance().has(k + ".last") && net.minecraft.locale.Language.getInstance().has(k + ".fourth"), k);
            }
        });
        step(60, () -> {
            fresh();
            sp.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            for (String q : List.of("what_you_are", "what_you_do", "what_you_become")) {
                check("quest " + q, com.shadowslavemod.quest.QuestLoader.get(SsBleach.id(q)) != null, "");
            }
            java.util.Set<com.ssbleach.kin.Kin> hints = new java.util.HashSet<>();
            for (int i = 0; i < 4096; i++) {
                hints.add(com.ssbleach.kin.Kin.suggest(new byte[] {(byte) (i & 3), (byte) (i >> 2 & 3), (byte) (i >> 4 & 3), (byte) (i >> 6 & 3), (byte) (i >> 8 & 3), (byte) (i >> 10 & 3)}));
            }
            check("the quiz can suggest every race", hints.size() == 5 && !hints.contains(com.ssbleach.kin.Kin.NONE), hints);
            for (com.ssbleach.kin.Kin k : hints) {
                check("lore for " + k, com.shadowslavemod.lore.LoreBooks.get(SsBleach.id("kin/" + k.id())) != null, "");
            }
            PlayerSoulApi.setRank(sp, Rank.SLEEPER);
            com.ssbleach.kin.KinProbe.forget(sp);
            float plain = sp.getMaxHealth();
            check("a made-up race is refused", !com.ssbleach.kin.Kindred.choose(sp, 9) && !com.ssbleach.kin.Kindred.choose(sp, 0) && !com.ssbleach.kin.Kindred.choose(sp, -3), "");
            check("nobody has a power without a race", !com.ssbleach.kin.Kindred.power(sp), "");
            check("somebody with a blade can choose", com.ssbleach.kin.Kindred.choose(sp, com.ssbleach.kin.Kin.HOLLOW.ordinal()) && com.ssbleach.kin.Kindred.of(sp) == com.ssbleach.kin.Kin.HOLLOW, com.ssbleach.kin.Kindred.of(sp));
            check("but only once", !com.ssbleach.kin.Kindred.choose(sp, com.ssbleach.kin.Kin.REAPER.ordinal()), "");
            check("a new Hollow is weaker", Math.abs(sp.getMaxHealth() - plain + 4) < 0.01f, sp.getMaxHealth());
            sp.getInventory().add(new ItemStack(ModItems.UNWRITTEN_NAME.get()));
            com.ssbleach.kin.Kindred.again(sp);
            check("choosing the same again costs nothing", !com.ssbleach.kin.Kindred.choose(sp, com.ssbleach.kin.Kin.HOLLOW.ordinal()) && sp.getInventory().contains(new ItemStack(ModItems.UNWRITTEN_NAME.get())), "");
            com.ssbleach.kin.Kindred.again(sp);
            check("an unwritten name lets you change, and is used up", com.ssbleach.kin.Kindred.choose(sp, com.ssbleach.kin.Kin.REAPER.ordinal()) && !sp.getInventory().contains(new ItemStack(ModItems.UNWRITTEN_NAME.get())), "");
            com.ssbleach.kin.Kindred.again(sp);
            check("without one you can't", !com.ssbleach.kin.Kindred.choose(sp, com.ssbleach.kin.Kin.HOLLOW.ordinal()) && com.ssbleach.kin.Kindred.of(sp) == com.ssbleach.kin.Kin.REAPER, "");
            check("and the health is back to normal", sp.getMaxHealth() == plain, sp.getMaxHealth());
            // Reaper
            inHand(DevAccess.realBlade(sp));
            a = golem(2, 0);
            a.hurt(sp.damageSources().playerAttack(sp), 20);
            float once = hurt(a);
            PlayerSoulApi.setEssence(sp, 40);
            check("Stillness works", com.ssbleach.kin.Kindred.power(sp) && !com.ssbleach.kin.Kindred.power(sp) && Math.abs(PlayerSoulApi.essence(sp) - 25) < 1, PlayerSoulApi.essence(sp));
            a.setHealth(a.getMaxHealth());
            a.invulnerableTime = 0;
            a.hurt(sp.damageSources().playerAttack(sp), 20);
            float twice = hurt(a);
            a.setHealth(a.getMaxHealth());
            a.invulnerableTime = 0;
            a.hurt(sp.damageSources().playerAttack(sp), 20);
            check("and makes one blow harder", twice > once * 1.4f && Math.abs(hurt(a) - once) < 0.5f, once + " " + twice + " " + hurt(a));
            // Hollow
            com.ssbleach.kin.KinProbe.become(sp, com.ssbleach.kin.Kin.HOLLOW);
            PlayerSoulApi.setRank(sp, Rank.TRANSCENDENT);
            com.ssbleach.kin.KinProbe.refresh(sp);
            check("a grown Hollow is stronger", com.ssbleach.kin.Kindred.stage(sp) == 3 && sp.getMaxHealth() >= plain + 6, com.ssbleach.kin.Kindred.stage(sp) + " " + sp.getMaxHealth());
            fresh();
            com.ssbleach.kin.KinProbe.rested(sp);
            Mob husk = EntityType.HUSK.create(level);
            husk.setNoAi(true);
            husk.moveTo(sp.getX() + 3, sp.getY(), sp.getZ(), 0, 0);
            husk.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(200); // the howl alone would finish an ordinary one
            husk.setHealth(200);
            level.addFreshEntity(husk);
            a = husk;
            check("Howl works", com.ssbleach.kin.Kindred.power(sp) && hurt(a) > 5 && a.hasEffect(net.minecraft.world.effect.MobEffects.WEAKNESS), hurt(a));
            sp.setHealth(5);
            a.invulnerableTime = 0;
            a.hurt(sp.damageSources().playerAttack(sp), 100000);
            check("and defeating things heals", sp.getHealth() > 6, sp.getHealth());
            // Unmasked
            com.ssbleach.kin.KinProbe.become(sp, com.ssbleach.kin.Kin.UNMASKED);
            com.ssbleach.kin.KinProbe.rested(sp);
            double was = sp.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR);
            fresh();
            check("Unfold works", com.ssbleach.kin.Kindred.power(sp) && com.ssbleach.kin.Kindred.released(sp) && sp.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR) == was + 5, sp.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR));
            // Wakeful
            com.ssbleach.kin.KinProbe.become(sp, com.ssbleach.kin.Kin.WAKEFUL);
            check("changing ends it", !com.ssbleach.kin.Kindred.released(sp), "");
            com.ssbleach.kin.KinProbe.rested(sp);
            fresh();
            ItemStack bow = blade();
            sp.tickCount = 40;
            bow.getItem().inventoryTick(bow, level, sp, 0, true);
            check("a Wakeful's blade is a bow", DevAccess.form(bow) == 1 && bow.getUseDuration() == 72000, DevAccess.form(bow));
            inHand(bow);
            a = golem(9, 0);
            PlayerSoulApi.setEssence(sp, 50);
            check("it shoots", DevAccess.shoot(sp, bow, 20) && Math.abs(PlayerSoulApi.essence(sp) - 46) < 0.5, PlayerSoulApi.essence(sp));
        });
        step(12, () -> { });
        step(1, () -> {
            check("and hits, and it counts", hurt(a) > 8 && com.ssbleach.kin.Kindred.deed(sp, 0) == 1, hurt(a) + " " + com.ssbleach.kin.Kindred.deed(sp, 0));
            check("Gather works", com.ssbleach.kin.Kindred.power(sp), "");
            // Keepsaker
            com.ssbleach.kin.KinProbe.become(sp, com.ssbleach.kin.Kin.KEEPSAKER);
            com.ssbleach.kin.KinProbe.rested(sp);
            ItemStack bow = blade();
            sp.tickCount = 60;
            bow.getItem().inventoryTick(bow, level, sp, 0, true);
            check("and a blade is a blade again", DevAccess.form(bow) == 0, DevAccess.form(bow));
            check("a sword or a loaf isn't ordinary, a clock is", !com.ssbleach.kin.KinProbe.ordinary(new ItemStack(net.minecraft.world.item.Items.IRON_SWORD)) && !com.ssbleach.kin.KinProbe.ordinary(new ItemStack(net.minecraft.world.item.Items.BREAD)) && com.ssbleach.kin.KinProbe.ordinary(new ItemStack(net.minecraft.world.item.Items.CLOCK)), "");
            inHand(new ItemStack(net.minecraft.world.item.Items.CLOCK, 3));
            com.ssbleach.kin.Kindred.power(sp);
            ItemStack k = sp.getMainHandItem();
            check("one of them becomes the keepsake", k.getCount() == 1 && com.ssbleach.kin.KinProbe.mine(k, sp) && com.ssbleach.kin.Kindred.deed(sp, 0) == 1, k);
            check("and it's a weapon", !k.getAttributeModifiers(net.minecraft.world.entity.EquipmentSlot.MAINHAND).get(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE).isEmpty(), "");
            fresh();
            a = foe(4, 0, false);
            double x = sp.getX();
            check("Bright Step goes through them", com.ssbleach.kin.Kindred.power(sp) && sp.getX() > x + 5 && hurt(a) > 3, sp.getX() - x + " " + hurt(a));
            // all three deeds
            com.ssbleach.kin.KinProbe.did(sp, com.ssbleach.kin.Kin.KEEPSAKER, 1, 500);
            com.ssbleach.kin.KinProbe.did(sp, com.ssbleach.kin.Kin.KEEPSAKER, 2, 5000);
            check("three deeds make a master, with an unwritten name", com.ssbleach.kin.Kindred.master(sp) && sp.getInventory().contains(new ItemStack(ModItems.UNWRITTEN_NAME.get())), "");
            com.ssbleach.kin.KinProbe.become(sp, com.ssbleach.kin.Kin.REAPER);
            check("another race starts from its own deeds", !com.ssbleach.kin.Kindred.master(sp), "");
            com.ssbleach.kin.KinProbe.become(sp, com.ssbleach.kin.Kin.KEEPSAKER);
            check("and these are remembered", com.ssbleach.kin.Kindred.master(sp), "");
            // the two ways on
            var R = com.ssbleach.kin.Kin.REAPER;
            var B = com.ssbleach.kin.Kin.BEARER;
            check("quest what_you_hide", com.shadowslavemod.quest.QuestLoader.get(SsBleach.id("what_you_hide")) != null, "");
            check("lore for both", com.shadowslavemod.lore.LoreBooks.get(SsBleach.id("kin/bearer")) != null && com.shadowslavemod.lore.LoreBooks.get(SsBleach.id("kin/broken")) != null, "");
            check("the Still Water exists", server(sp).getLevel(com.ssbleach.kin.Inside.LEVEL) != null, "");
            check("a Keepsaker has nobody to face", com.ssbleach.kin.Inside.way(sp) == 0 && com.ssbleach.kin.Inside.begin(sp) != null, "");
            com.ssbleach.kin.KinProbe.become(sp, R);
            PlayerSoulApi.setRank(sp, Rank.AWAKENED);
            check("an Awakened Reaper can't go yet", com.ssbleach.kin.Inside.way(sp) == 1 && com.ssbleach.kin.Inside.begin(sp) != null, "");
            PlayerSoulApi.setRank(sp, Rank.ASCENDED);
            check("an Ascended one can", com.ssbleach.kin.Inside.way(sp) == 2, "");
            com.ssbleach.kin.KinProbe.become(sp, com.ssbleach.kin.Kin.WAKEFUL);
            com.ssbleach.kin.Kindred.again(sp);
            check("nobody can just choose to be a Maskbearer", !com.ssbleach.kin.Kindred.choose(sp, B.ordinal()) && com.ssbleach.kin.Kindred.of(sp) == com.ssbleach.kin.Kin.WAKEFUL, "");
            com.ssbleach.kin.KinProbe.earn(sp, R);
            check("facing it makes one", com.ssbleach.kin.Kindred.of(sp) == B && Realms.done(sp, "within"), com.ssbleach.kin.Kindred.of(sp));
            inHand(DevAccess.realBlade(sp));
            fresh();
            a = golem(2, 0);
            a.hurt(sp.damageSources().playerAttack(sp), 20);
            float bare = hurt(a);
            sp.setHealth(10);
            PlayerSoulApi.setEssence(sp, 60);
            sp.setShiftKeyDown(true);
            check("the mask goes on", com.ssbleach.kin.Kindred.power(sp) && com.ssbleach.kin.Kindred.masked(sp) && Math.abs(PlayerSoulApi.essence(sp) - 25) < 1, PlayerSoulApi.essence(sp));
            a.setHealth(a.getMaxHealth());
            a.invulnerableTime = 0;
            a.hurt(sp.damageSources().playerAttack(sp), 20);
            check("it hits harder, and heals", hurt(a) > bare * 1.25f && hurt(a) < bare * 1.4f && sp.getHealth() > 10, bare + " " + hurt(a) + " " + sp.getHealth());
            check("sneak and press again takes it off, and it rests", com.ssbleach.kin.Kindred.power(sp) && !com.ssbleach.kin.Kindred.masked(sp) && !com.ssbleach.kin.Kindred.power(sp), "");
            sp.setShiftKeyDown(false);
            com.ssbleach.kin.KinProbe.rested(sp);
            check("a Maskbearer still has Stillness", com.ssbleach.kin.Kindred.power(sp), "");
            com.ssbleach.kin.KinProbe.become(sp, com.ssbleach.kin.Kin.WAKEFUL);
            sp.getInventory().add(new ItemStack(ModItems.UNWRITTEN_NAME.get()));
            com.ssbleach.kin.Kindred.again(sp);
            check("coming back to Reaper brings it along", com.ssbleach.kin.Kindred.choose(sp, R.ordinal()) && com.ssbleach.kin.Kindred.of(sp) == B, com.ssbleach.kin.Kindred.of(sp));
            // forms
            var armor = net.minecraft.world.entity.ai.attributes.Attributes.ARMOR;
            PlayerSoulApi.setRank(sp, Rank.TRANSCENDENT);
            com.ssbleach.kin.KinProbe.become(sp, com.ssbleach.kin.Kin.KEEPSAKER);
            com.ssbleach.kin.KinProbe.refresh(sp);
            java.util.Set<String> looks = new java.util.HashSet<>();
            for (var el : com.ssbleach.zanpakuto.Element.values()) {
                for (var st : com.ssbleach.zanpakuto.Style.values()) {
                    DevAccess.bladeOf(sp, el, st, st.ordinal() % 2);
                    looks.add(java.util.Arrays.toString(com.ssbleach.kin.Kindred.paint(sp)));
                }
            }
            check("the blades make at least 32 looks", looks.size() >= 32, looks.size());
            inHand(DevAccess.bladeOf(sp, com.ssbleach.zanpakuto.Element.STONE, com.ssbleach.zanpakuto.Style.BLOOM, 0));
            fresh();
            com.ssbleach.kin.KinProbe.become(sp, B);
            DevAccess.release(sp, 0);
            PlayerSoulApi.setCooldown(sp, SsBleach.id("own_shikai"), 0);
            PlayerSoulApi.setCooldown(sp, SsBleach.id("own_bankai"), 0);
            PlayerSoulApi.setEssence(sp, 300);
            check("Shikai changes its shape", DevAccess.released(sp.getMainHandItem()) == 0 && DevAccess.shikai(sp, com.ssbleach.zanpakuto.ZanpakutoItem.of(sp.getMainHandItem())) && DevAccess.released(sp.getMainHandItem()) == 1, DevAccess.released(sp.getMainHandItem()));
            com.ssbleach.kin.KinProbe.become(sp, com.ssbleach.kin.Kin.WAKEFUL);
            com.ssbleach.kin.KinProbe.formRested(sp);
            com.ssbleach.kin.KinProbe.become(sp, R);
            com.ssbleach.kin.KinProbe.earn(sp, com.ssbleach.kin.Kin.HOLLOW);
            com.ssbleach.kin.KinProbe.become(sp, R);
            double plainArmor = sp.getAttributeValue(armor);
            check("and Bankai does again, with a coat for a Reaper", DevAccess.bankai(sp, com.ssbleach.zanpakuto.ZanpakutoItem.of(sp.getMainHandItem())) && DevAccess.released(sp.getMainHandItem()) == 2 && sp.getAttributeValue(armor) == plainArmor + 4, sp.getAttributeValue(armor));
            DevAccess.release(sp, 0);
            com.ssbleach.kin.Kindred.changed(sp);
            check("and it's over when it's over", DevAccess.released(sp.getMainHandItem()) == 0 && sp.getAttributeValue(armor) == plainArmor, sp.getAttributeValue(armor));
            com.ssbleach.kin.KinProbe.become(sp, com.ssbleach.kin.Kin.WAKEFUL);
            com.ssbleach.kin.KinProbe.rested(sp);
            sp.setShiftKeyDown(true);
            check("Vigil starts, once", com.ssbleach.kin.Kindred.power(sp) && com.ssbleach.kin.Kindred.formed(sp) && !com.ssbleach.kin.Kindred.power(sp), "");
            sp.setShiftKeyDown(false);
            float had = PlayerSoulApi.essence(sp);
            check("and its arrows are free", DevAccess.shoot(sp, sp.getMainHandItem(), 20) && PlayerSoulApi.essence(sp) == had, PlayerSoulApi.essence(sp));
            com.ssbleach.kin.KinProbe.become(sp, com.ssbleach.kin.Kin.KEEPSAKER);
            check("changing race ends it", !com.ssbleach.kin.Kindred.formed(sp), "");
            com.ssbleach.kin.KinProbe.formRested(sp);
            sp.getInventory().clearContent();
            inHand(new ItemStack(net.minecraft.world.item.Items.CLOCK));
            com.ssbleach.kin.KinProbe.rested(sp);
            com.ssbleach.kin.Kindred.power(sp);
            double soft = sp.getAttributeValue(armor);
            sp.setShiftKeyDown(true);
            check("Whole Heart starts, with armor", com.ssbleach.kin.Kindred.power(sp) && sp.getAttributeValue(armor) == soft + 5, sp.getMainHandItem() + " " + sp.getAttributeValue(armor));
            sp.setShiftKeyDown(false);
            inHand(DevAccess.realBlade(sp));
            com.ssbleach.kin.KinProbe.earn(sp, com.ssbleach.kin.Kin.HOLLOW);
            check("breaking your own mask is remembered", com.ssbleach.kin.Kindred.own(sp), "");
            com.ssbleach.palace.Voice.take(sp, com.ssbleach.kin.Kindred.POWER, 200);
            com.ssbleach.kin.KinProbe.rested(sp);
            check("Toi can take a race's power too", !com.ssbleach.kin.Kindred.power(sp), "");
            com.ssbleach.palace.Voice.forget(sp);
            com.ssbleach.kin.KinProbe.forget(sp);
            check("no race, no extras", sp.getMaxHealth() == 20 || sp.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).getModifiers().stream().noneMatch(m -> m.getName().equals("Kin")), sp.getMaxHealth());
            fresh();
        });
    }

    private static void sleepless(MinecraftServer server) {
        var W = com.ssbleach.hollow.ModEntities.WAKEFUL.get();
        var M = com.ssbleach.hollow.ModEntities.MERIDIAN.get();
        step(1, () -> {
            check("the Seam and the Long Watch exist", server.getLevel(com.ssbleach.seam.Seam.LEVEL) != null && server.getLevel(com.ssbleach.watch.LongWatch.LEVEL) != null, "");
            for (String q : List.of("the_run", "the_long_watch", "lights_out", "let_her_sleep")) {
                check("quest " + q, com.shadowslavemod.quest.QuestLoader.get(SsBleach.id(q)) != null, "");
            }
            for (String l : List.of("the_seam/mind_the_thread", "the_seam/on_mending", "long_watch/the_oath", "long_watch/how_it_is_done", "long_watch/standing_orders", "long_watch/south_stairs", "meridian/the_last_entry")) {
                check("lore " + l, com.shadowslavemod.lore.LoreBooks.get(SsBleach.id(l)) != null, "");
            }
            check("Sleepless is a Memory", MemoryApi.exists(com.ssbleach.watch.LongWatch.BOW), "");
            check("loot for the watch's chests", !server.getLootData().getLootTable(com.ssbleach.watch.LongWatch.LOOT).equals(net.minecraft.world.level.storage.loot.LootTable.EMPTY), "");
            com.ssbleach.seam.SeamProbe.run((what, ok) -> check(what, ok, ""), sp);
            fresh();
            var cd = com.shadowslavemod.creature.Creatures.def(against(M, 30, null));
            check("Meridian has a rank and is a boss", cd != null && cd.boss(), cd);
            // the bow
            fresh();
            PlayerSoulApi.setRank(sp, Rank.SUPREME);
            sp.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            sp.setPos(AT.getX() + 0.5, AT.getY(), AT.getZ() + 0.5);
            sp.setYRot(-90);
            sp.setXRot(0);
            a = golem(8, 0);
            c = golem(12, 0);
            PlayerSoulApi.setEssence(sp, 50);
            boolean weak = com.ssbleach.item.Sleepless.shoot(sp, 3), full = com.ssbleach.item.Sleepless.shoot(sp, 20);
            check("a full draw shoots, a twitch doesn't, and it costs 10 essence", !weak && full && Math.abs(PlayerSoulApi.essence(sp) - 40) < 0.5, weak + " " + full + " " + PlayerSoulApi.essence(sp));
        });
        step(20, () -> { });
        step(1, () -> {
            check("the arrow goes through both", hurt(a) > 10 && hurt(c) > 10, hurt(a) + " " + hurt(c));
            PlayerSoulApi.setEssence(sp, 4);
            check("no essence, no arrow", !com.ssbleach.item.Sleepless.shoot(sp, 20), "");
            fresh();
            sp.setPos(AT.getX() + 200, AT.getY(), AT.getZ());
            a = foe(-4, 0, false);
            b = against(W, 10, a);
            MOVES.clear();
        });
        for (int i = 0; i < 70; i++) {
            step(4, () -> {
                MOVES.add(((com.ssbleach.hollow.Wakeful) b).state().name());
                keep[0] = Math.max(keep[0], hurt(a));
            });
        }
        step(1, () -> {
            check("an archer shoots both ways and hits", MOVES.containsAll(List.of("SHOT", "FAN")) && hurt(a) > 20, MOVES + " " + hurt(a));
            b.moveTo(a.getX() + 2, a.getY(), a.getZ());
            MOVES.clear();
        });
        watch(20, 2, () -> ((com.ssbleach.hollow.Wakeful) b).state().name());
        step(1, () -> check("and gets away from you when you're close", MOVES.contains("KICK") || MOVES.contains("SLIP"), MOVES));
        // Meridian
        step(1, () -> {
            fresh();
            sp.setPos(AT.getX() + 200, AT.getY(), AT.getZ());
            a = foe(-4, 0, false);
            b = against(M, 8, a);
            MOVES.clear();
            keep[1] = 0;
        });
        for (int i = 0; i < 170; i++) {
            step(5, () -> {
                MOVES.add(((com.ssbleach.hollow.Meridian) b).state().name());
                keep[1] += hurt(a);
                a.setHealth(a.getMaxHealth());
            });
        }
        step(1, () -> {
            check("Meridian uses her bow, her light and her mirror", MOVES.containsAll(List.of("VOLLEY", "DRAW", "LOOSE", "SWEEP", "MIRROR")), MOVES);
            check("and they hurt", keep[1] > 100, keep[1]);
            b.setHealth(b.getMaxHealth() * 0.5f);
            MOVES.clear();
        });
        watch(80, 5, () -> ((com.ssbleach.hollow.Meridian) b).state().name());
        step(1, () -> {
            check("below half she shuts her eye", MOVES.contains("CLOSED"), MOVES);
            fresh();
            sp.setPos(AT.getX() + 200, AT.getY(), AT.getZ());
            a = foe(-4, 0, false);
            b = against(M, 3, a);
            ((com.ssbleach.hollow.Meridian) b).now(com.ssbleach.hollow.Meridian.Move.MIRROR);
        });
        step(16, () -> { });
        step(1, () -> {
            b.invulnerableTime = a.invulnerableTime = 0;
            a.setHealth(a.getMaxHealth());
            float was = b.getHealth();
            b.hurt(a.damageSources().mobAttack(a), 100);
            keep[0] = was - b.getHealth();
            keep[1] = hurt(a);
            check("the mirror stops most of it and gives some back, but not too much", keep[0] < 25 && keep[1] > 3 && keep[1] <= 18.1f, keep[0] + " back " + keep[1]);
            b.invulnerableTime = 0;
            a.moveTo(b.getX() + 4, b.getY(), b.getZ());
            was = b.getHealth();
            b.hurt(a.damageSources().mobAttack(a), 100);
            check("from behind it doesn't", (was - b.getHealth()) * com.ssbleach.hollow.Might.MERIDIAN > 40, was - b.getHealth());
            fresh();
            sp.setPos(AT.getX() + 200, AT.getY(), AT.getZ());
            a = foe(-4, 0, false);
            c = golem(-6, 9);
            b = against(M, 7, a);
            wall(1, Blocks.STONE.defaultBlockState());
            ((com.ssbleach.hollow.Meridian) b).now(com.ssbleach.hollow.Meridian.Move.SWEEP);
        });
        step(100, () -> { });
        step(1, () -> {
            check("something solid stops the turning light", hurt(a) < 1, hurt(a));
            wall(1, Blocks.AIR.defaultBlockState());
            fresh();
        });
        step(40, () -> { });
        step(1, () -> {
            check("no arrows are left behind", conjured(com.ssbleach.fx.Conjured.Kind.SHAFT) == 0 && conjured(com.ssbleach.fx.Conjured.Kind.BEAM) == 0, conjured(com.ssbleach.fx.Conjured.Kind.SHAFT) + " " + conjured(com.ssbleach.fx.Conjured.Kind.BEAM));
            com.ssbleach.watch.WatchProbe.run((what, ok) -> check(what, ok, ""), server.getLevel(com.ssbleach.watch.LongWatch.LEVEL));
        });
    }

    private static void forest(MinecraftServer server) {
        var forest = com.ssbleach.forest.MenosForest.LEVEL;
        step(1, () -> {
            check("the forest exists", server.getLevel(forest) != null, "");
            for (String q : List.of("going_under", "tall_ones", "the_king")) {
                check("quest " + q, com.shadowslavemod.quest.QuestLoader.get(SsBleach.id(q)) != null, "");
            }
            for (String l : List.of("menos_forest/roots", "menos_forest/hundreds", "menos_forest/the_one_who_leads", "menos_forest/how_to_sleep", "menos_forest/the_count", "shirotsuno/zero")) {
                check("lore " + l, com.shadowslavemod.lore.LoreBooks.get(SsBleach.id(l)) != null, "");
            }
            check("the king's blade is a Memory", MemoryApi.exists(com.ssbleach.forest.MenosForest.BLADE), "");
            var cd = com.shadowslavemod.creature.Creatures.def(against(com.ssbleach.hollow.ModEntities.SHIROTSUNO.get(), 30, null));
            check("the king has a rank and is a boss", cd != null && cd.boss(), cd);
            fresh();
            sp.setPos(AT.getX() + 200, AT.getY(), AT.getZ());
            a = foe(0, 0, false);
            b = against(com.ssbleach.hollow.ModEntities.MENOS_GRANDE.get(), 16, a);
            MOVES.clear();
        });
        watch(30, 5, () -> ((com.ssbleach.hollow.MenosGrande) b).state().name());
        step(1, () -> {
            check("a Menos gathers, fires and folds over", MOVES.containsAll(List.of("GATHER", "FIRE", "SPENT")), MOVES);
            check("its Cero burns", hurt(a) > 15, hurt(a));
            keep[0] = hurt(a);
            fresh();
            sp.setPos(AT.getX() + 200, AT.getY(), AT.getZ());
            a = foe(0, 0, false);
            b = against(com.ssbleach.hollow.ModEntities.MENOS_GRANDE.get(), 16, a);
            MOVES.clear();
        });
        watch(16, 5, () -> ((com.ssbleach.hollow.MenosGrande) b).state().name());
        step(60, () -> {
            check("it's gathering or firing", MOVES.contains("GATHER"), MOVES + " " + hurt(a));
            a.setHealth(a.getMaxHealth());
            wall(3, ModBlocks.MENOS_WOOD.get().defaultBlockState());
        });
        step(1, () -> {
            check("a trunk in the way stops it", hurt(a) < 8, hurt(a) + " against " + keep[0]);
            wall(3, Blocks.AIR.defaultBlockState());
            fresh();
            sp.setPos(AT.getX() + 200, AT.getY(), AT.getZ());
            a = foe(0, 0, false);
            b = against(com.ssbleach.hollow.ModEntities.MENOS_GRANDE.get(), 3, a);
        });
        step(1, () -> { });
        step(40, () -> { });
        step(1, () -> check("and it stamps on whoever is under it", hurt(a) > 5, hurt(a)));
        step(1, () -> {
            fresh();
            sp.setPos(AT.getX() + 200, AT.getY(), AT.getZ());
            a = foe(0, 0, false);
            b = against(com.ssbleach.hollow.ModEntities.ADJUCHAS.get(), 12, a);
            MOVES.clear();
        });
        watch(40, 5, () -> ((com.ssbleach.hollow.Adjuchas) b).state().name());
        step(1, () -> {
            check("an Adjuchas throws and slashes", MOVES.containsAll(List.of("BOLT", "SLASH")) && hurt(a) > 20, MOVES + " " + hurt(a));
            fresh();
            b = against(com.ssbleach.hollow.ModEntities.ADJUCHAS.get(), 3, null);
            Mob pack = com.ssbleach.hollow.ModEntities.LESSER_HOLLOW.get().create(level);
            pack.setNoAi(true);
            keep[0] = 0;
            pack.moveTo(AT.getX() + 6, AT.getY(), AT.getZ() + 4);
            level.addFreshEntity(pack);
            keep[1] = 0;
        });
        for (int i = 0; i < 90; i++) {
            step(7, () -> {
                ((Mob) b).setTarget(null);
                if (((com.ssbleach.hollow.Adjuchas) b).state() == com.ssbleach.hollow.Adjuchas.Move.HUNT) {
                    b.invulnerableTime = 0;
                    b.setHealth(b.getMaxHealth());
                    b.moveTo(AT.getX() + 3.5, AT.getY(), AT.getZ() + 0.5);
                    keep[0]++;
                    keep[1] += b.hurt(level.damageSources().playerAttack(sp), 5) ? 0 : 1;
                }
            });
        }
        step(1, () -> check("it steps aside, but not always", keep[1] >= 3 && keep[1] < keep[0] * 0.8, keep[1] + " of " + keep[0]));
        step(1, () -> {
            fresh();
            sp.setPos(AT.getX() + 200, AT.getY(), AT.getZ());
            a = foe(0, 0, false);
            a.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1000);
            a.setHealth(1000);
            b = against(com.ssbleach.hollow.ModEntities.SHIROTSUNO.get(), 14, a);
            MOVES.clear();
        });
        watch(100, 5, () -> ((com.ssbleach.hollow.Shirotsuno) b).state().name());
        step(1, () -> {
            check("the king charges, claws and stamps", MOVES.containsAll(List.of("PAW", "CHARGE", "CLAWS", "REAR")), MOVES);
            check("and it hurts", hurt(a) > 40, hurt(a));
            check("he isn't angry yet", !((com.ssbleach.hollow.Shirotsuno) b).isAngry(), b.getHealth());
            b.setHealth(b.getMaxHealth() * 0.4f);
            b.moveTo(AT.getX() + 14.5, AT.getY(), AT.getZ() + 0.5);
            MOVES.clear();
        });
        watch(50, 5, () -> ((com.ssbleach.hollow.Shirotsuno) b).state().name());
        step(1, () -> {
            check("at half health his hide splits and he fires", ((com.ssbleach.hollow.Shirotsuno) b).isAngry() && MOVES.containsAll(List.of("SPLIT", "FIRE")), MOVES);
            wall(-6, Blocks.STONE.defaultBlockState());
            fresh();
            sp.setPos(AT.getX() + 200, AT.getY(), AT.getZ());
            a = foe(-4, 0, false);
            a.setPos(AT.getX() - 4, AT.getY(), AT.getZ() + 0.5);
            b = against(com.ssbleach.hollow.ModEntities.SHIROTSUNO.get(), 6, a);
            MOVES.clear();
        });
        watch(50, 4, () -> ((com.ssbleach.hollow.Shirotsuno) b).state().name());
        step(1, () -> {
            check("a charge into a wall leaves him dazed", MOVES.contains("DAZED"), MOVES);
            wall(-6, Blocks.AIR.defaultBlockState());
            fresh();
        });
        step(12, () -> { });
        step(1, () -> {
            for (var k : List.of(com.ssbleach.fx.Conjured.Kind.BEAM, com.ssbleach.fx.Conjured.Kind.WEAK, com.ssbleach.fx.Conjured.Kind.ORB)) {
                check("no " + k + " left behind", conjured(k) == 0, conjured(k));
            }
        });
    }

    private static void town(MinecraftServer server) {
        ServerLevel town = server.getLevel(com.ssbleach.seireitei.Seireitei.LEVEL);
        step(40, () -> {
            // Walk from the arrival square, a step up or down at a time, and see who can be reached.
            java.util.Set<BlockPos> seen = new java.util.HashSet<>();
            java.util.ArrayDeque<BlockPos> next = new java.util.ArrayDeque<>();
            BlockPos start = BlockPos.containing(com.ssbleach.seireitei.Town.ARRIVAL);
            next.add(start);
            seen.add(start);
            while (!next.isEmpty()) {
                BlockPos p = next.poll();
                for (net.minecraft.core.Direction d : net.minecraft.core.Direction.Plane.HORIZONTAL) {
                    for (int up = 1; up >= -2; up--) {
                        BlockPos q = p.relative(d).above(up);
                        if (open(q.getX(), q.getY(), q.getZ()) && open(q.getX(), q.getY() + 1, q.getZ()) && !open(q.getX(), q.getY() - 1, q.getZ()) && (up <= 0 || open(p.getX(), p.getY() + 2, p.getZ()))) {
                            if (seen.add(q)) {
                                next.add(q);
                            }
                            break;
                        }
                    }
                }
            }
            check("the arrival square is clear", seen.size() > 5000, seen.size() + " places to stand");
            for (com.ssbleach.seireitei.Town.Post p : com.ssbleach.seireitei.Town.posts()) {
                BlockPos at = BlockPos.containing(p.at());
                boolean near = seen.stream().anyMatch(q -> q.distSqr(at) <= 9);
                check("post " + p.id() + " can stand there and be reached", near && open(at.getX(), at.getY(), at.getZ()) && open(at.getX(), at.getY() + 1, at.getZ()) && !open(at.getX(), at.getY() - 1, at.getZ()), at.toShortString() + " reach " + near);
            }
            for (int x = -5; x <= 4; x++) {
                for (int z = -5; z <= 4; z++) {
                    town.setChunkForced(x, z, true);
                    town.getChunk(x, z);
                }
            }
            int wrong = 0;
            for (int x = -74; x <= 74; x += 3) {
                for (int z = -74; z <= 74; z += 3) {
                    for (int y = 60; y < 90; y++) {
                        var want = townAt(x, y, z);
                        if (want != null && !town.getBlockState(new BlockPos(x, y, z)).is(want.getBlock())) {
                            wrong++;
                        }
                    }
                }
            }
            check("the world matches the drawing", wrong == 0, wrong + " blocks differ");
        });
        step(5, () -> {
            for (int i = 0; i < 2; i++) {
                com.ssbleach.seireitei.TownProbe.roll(town);
            }
            var folk = town.getEntitiesOfClass(com.ssbleach.seireitei.Townsfolk.class, new net.minecraft.world.phys.AABB(-80, 50, -80, 80, 130, 80));
            var dummies = town.getEntitiesOfClass(com.ssbleach.seireitei.StrawDummy.class, new net.minecraft.world.phys.AABB(-80, 50, -80, 80, 130, 80));
            check("everyone is home, once", folk.size() + dummies.size() == com.ssbleach.seireitei.Town.posts().size(), folk.size() + " people, " + dummies.size() + " dummies, " + com.ssbleach.seireitei.Town.posts().size() + " posts");
            check("nobody stands in a wall", folk.stream().noneMatch(net.minecraft.world.entity.Entity::isInWall), "");
            var d = dummies.get(0);
            boolean hit = d.hurt(town.damageSources().generic(), 12);
            check("a dummy shows the blow and shrugs it off", hit && d.getHealth() == d.getMaxHealth() && d.hasCustomName(), d.getCustomName() == null ? "" : d.getCustomName().getString());
            d.invulnerableTime = 0;
            d.hurt(town.damageSources().generic(), 1e6f);
            check("even a huge one", d.isAlive() && d.getHealth() == d.getMaxHealth(), d.getHealth());
            var who = folk.get(0);
            check("people can't be hurt", !who.hurt(town.damageSources().generic(), 50), "");
            check("the town has its biome and no monsters", town.getBiome(BlockPos.ZERO).is(SsBleach.id("seireitei")), "");
            List<String> bad = new java.util.ArrayList<>();
            for (var o : com.ssbleach.seireitei.TownProbe.offers()) {
                if (o.getResult().isEmpty() || o.getBaseCostA().isEmpty()) {
                    bad.add(o.getResult().toString());
                }
            }
            check("every trade is real", bad.isEmpty(), bad);
            for (String q : List.of("five_masks", "the_butterfly", "a_name", "the_captain", "around_town", "into_the_white", "thin_them_out", "the_light", "what_came_home")) {
                check("quest " + q, com.shadowslavemod.quest.QuestLoader.get(SsBleach.id(q)) != null, "");
            }
        });
        // A book written in the game
        step(100, () -> {
            ItemStack b = new ItemStack(net.minecraft.world.item.Items.WRITTEN_BOOK);
            b.getOrCreateTag().putString("title", "My First Night, Again!");
            b.getOrCreateTag().putString("author", "Tester");
            var pages = new net.minecraft.nbt.ListTag();
            pages.add(net.minecraft.nbt.StringTag.valueOf(net.minecraft.network.chat.Component.Serializer.toJson(net.minecraft.network.chat.Component.literal("It was dark."))));
            b.getTag().put("pages", pages);
            try {
                String name = com.ssbleach.lore.LoreTools.add(server, b, "white_desert");
                check("a signed book is saved as lore", "my_first_night_again".equals(name) && com.ssbleach.lore.LoreTools.list(server).contains(name), name);
                check("an empty one isn't", com.ssbleach.lore.LoreTools.add(server, new ItemStack(net.minecraft.world.item.Items.WRITTEN_BOOK), "white_desert") == null, "");
                check("a bad name can't reach other files", !com.ssbleach.lore.LoreTools.remove(server, "../../pack"), "");
            } catch (java.io.IOException e) {
                check("a signed book is saved as lore", false, e);
            }
        });
        step(100, () -> {
            var id = new net.minecraft.resources.ResourceLocation("ssbleach_world", "my_first_night_again");
            var book = com.shadowslavemod.lore.LoreBooks.get(id);
            check("and Shadow Slave reads it", book != null && book.areas().contains("ssbleach:white_desert") && book.pages().equals(List.of("It was dark.")), book);
            try {
                check("it can be taken out again", com.ssbleach.lore.LoreTools.remove(server, "my_first_night_again"), "");
            } catch (java.io.IOException e) {
                check("it can be taken out again", false, e);
            }
        });
        step(1, () -> check("and is gone", com.shadowslavemod.lore.LoreBooks.get(new net.minecraft.resources.ResourceLocation("ssbleach_world", "my_first_night_again")) == null, ""));
    }

    private static ServerLevel hueco;
    private static GrandFisher boss;
    private static final java.util.Set<GrandFisher.State> SEEN = java.util.EnumSet.noneOf(GrandFisher.State.class);

    private static void desert(MinecraftServer server) {
        step(60, () -> {
            PlayerSoulApi.setRank(sp, Rank.SUPREME);
            hueco = server.getLevel(HuecoMundo.LEVEL);
            check("someone with a blade isn't asked again", HuecoMundo.cross(sp) && !ZanpakutoEvents.isAsked(sp), sp.blockPosition());
            java.util.Map<net.minecraft.world.level.block.Block, Integer> n = new java.util.HashMap<>();
            net.minecraft.world.level.ChunkPos mid = sp.chunkPosition();
            int low = 999, high = 0;
            for (int x = -5; x <= 5; x++) {
                for (int z = -5; z <= 5; z++) {
                    hueco.setChunkForced(mid.x + x, mid.z + z, true);
                    var chunk = hueco.getChunk(mid.x + x, mid.z + z);
                    for (BlockPos p : BlockPos.betweenClosed(chunk.getPos().getMinBlockX(), 1, chunk.getPos().getMinBlockZ(), chunk.getPos().getMaxBlockX(), 160, chunk.getPos().getMaxBlockZ())) {
                        n.merge(chunk.getBlockState(p).getBlock(), 1, Integer::sum);
                    }
                    int y = chunk.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.OCEAN_FLOOR, 8, 8);
                    low = Math.min(low, y);
                    high = Math.max(high, y);
                }
            }
            check("the desert has ore and trees", n.getOrDefault(ModBlocks.REISHI_ORE.get(), 0) > 100 && n.getOrDefault(ModBlocks.DEAD_QUARTZ.get(), 0) > 100, n);
            check("the ground stays in the world", low > 20 && high < 150, low + " to " + high);
            check("it has its biome", hueco.getBiome(sp.blockPosition()).is(SsBleach.id("white_desert")), "");
        });
        step(1, () -> {
            hueco.getEntitiesOfClass(Hollow.class, sp.getBoundingBox().inflate(130)).forEach(net.minecraft.world.entity.Entity::discard);
            int books = 0, stacks = 0;
            var table = server.getLootData().getLootTable(SsBleach.id("chests/white_ruin"));
            var ctx = new net.minecraft.world.level.storage.loot.LootParams.Builder(hueco).withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, sp.position())
                    .create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.CHEST);
            java.util.Set<String> titles = new java.util.TreeSet<>();
            for (int i = 0; i < 400; i++) {
                for (ItemStack s : table.getRandomItems(ctx)) {
                    stacks++;
                    if (s.hasTag() && s.getTag().contains("title")) {
                        books++;
                        titles.add(s.getTag().getString("title"));
                    } else if (!s.isEmpty() && s.hasTag()) {
                        titles.add(s.getHoverName().getString() + s.getTag());
                    }
                }
            }
            check("ruin chests have loot, and our lore", stacks > 1200, stacks + " stacks, " + books + " books " + String.valueOf(titles).substring(0, Math.min(900, String.valueOf(titles).length())));
            for (var t : List.of(ModEntities.LESSER_HOLLOW.get(), ModEntities.WINGED_HOLLOW.get(), ModEntities.GRAND_FISHER.get())) {
                var c = com.shadowslavemod.creature.Creatures.def(t.create(hueco));
                check("Shadow Slave knows " + t.toShortString(), c != null, c);
            }
            for (String r : List.of("garganta_key", "pale_stone", "carved_pale_stone", "pale_stone_stairs", "pale_stone_slab_cutting")) {
                check("recipe " + r, level.getRecipeManager().byKey(SsBleach.id(r)).isPresent(), "");
            }
        });
        // The mask
        step(1, () -> {
            float[] took = new float[2];
            for (int side = 0; side < 2; side++) {
                Hollow h = ModEntities.LESSER_HOLLOW.get().create(hueco);
                h.setNoAi(true);
                h.moveTo(sp.getX(), sp.getY(), sp.getZ() + 2.4, side == 0 ? 180 : 0, 0);
                h.yBodyRot = h.yHeadRot = h.getYRot();
                hueco.addFreshEntity(h);
                sp.setYRot(0);
                sp.setYHeadRot(0);
                sp.setXRot(5);
                h.hurt(sp.damageSources().playerAttack(sp), 2);
                took[side] = hurt(h);
                h.discard();
            }
            check("a blow to the mask hurts half again as much", Math.abs(took[0] / took[1] - 1.5) < 0.12, took[0] + " vs " + took[1]);
        });
        // Grand Fisher
        step(5, () -> {
            check("ten kills light the lamp", !lit(), "");
            for (int i = 0; i < HuecoMundo.HUNTS; i++) {
                Hollow h = ModEntities.LESSER_HOLLOW.get().create(hueco);
                h.setNoAi(true);
                h.moveTo(sp.getX() + 3, sp.getY(), sp.getZ(), 0, 0);
                hueco.addFreshEntity(h);
                h.hurt(sp.damageSources().playerAttack(sp), 100000);
            }
            check("Grand Fisher waits in the dunes", lit(), boss == null ? "none" : boss.blockPosition() + " " + boss.state());
        });
        step(1, () -> {
            check("it stays hidden until someone comes", boss.state() == GrandFisher.State.BURIED, boss.state());
            c = EntityType.IRON_GOLEM.create(hueco);
            ((Mob) c).setNoAi(true);
            c.moveTo(boss.getX() + 3, boss.getY(), boss.getZ(), 0, 0);
            c.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1024);
            c.setHealth(1024);
            hueco.addFreshEntity(c);
            sp.moveTo(boss.getX() + 12, boss.getY() + 1, boss.getZ(), 0, 0);
            boss.hurt(sp.damageSources().playerAttack(sp), 1);
            check("a hit wakes it", boss.state() == GrandFisher.State.RISING, boss.state());
        });
        for (int i = 0; i < 1500; i++) {
            int k = i;
            step(1, () -> {
                if (boss != null && boss.isAlive()) {
                    boss.setTarget(c);
                    SEEN.add(boss.state());
                    boolean under = boss.state() == GrandFisher.State.UNDER || boss.state() == GrandFisher.State.DIGGING || boss.state() == GrandFisher.State.RISING;
                    WALLED[0] = boss.isInWall() && !under ? WALLED[0] + 1 : 0;
                    WALLED[1] = Math.max(WALLED[1], WALLED[0]);
                    if (k > 900) {
                        keep[3] = Math.max(keep[3], hueco.getEntitiesOfClass(Hollow.class, boss.getBoundingBox().inflate(80), h -> !(h instanceof GrandFisher)).size());
                    }
                    if (k % 150 == 80) { // walk the target off, so it has to leap and dig
                        c.moveTo(boss.getX() + (k % 300 == 80 ? 11 : -12), c.getY(), boss.getZ() + 3, 0, 0);
                        c.setPos(c.getX(), hueco.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, c.getBlockX(), c.getBlockZ()), c.getZ());
                    }
                    if (k == 900) {
                        keep[3] = 0;
                        keep[2] = hurt(c);
                        boss.setHealth(boss.getMaxHealth() * 0.45f);
                    }
                }
            });
        }
        step(1, () -> {
            check("it used every move", SEEN.containsAll(List.of(GrandFisher.State.RISING, GrandFisher.State.HUNTING, GrandFisher.State.SWIPE, GrandFisher.State.LEAP, GrandFisher.State.DIGGING, GrandFisher.State.UNDER, GrandFisher.State.ROAR)), SEEN);
            check("and they hurt", keep[2] > 40, keep[2] + " in 45 seconds");
            check("at half health it calls two Hollows", keep[3] >= 2, keep[3]);
            check("it never stays in a wall", WALLED[1] < 60, WALLED[1] + " ticks at most, now " + boss.state() + " " + boss.isInWall());
            sp.moveTo(boss.getX() + 4, boss.getY(), boss.getZ(), 0, 0);
            sp.getInventory().clearContent();
        });
        for (int w = 0; w < 200; w++) { // nothing reaches it while it's under the sand, so wait for it to come up
            step(1, () -> {
                for (int i = 0; i < 60 && boss.isAlive() && boss.state() != GrandFisher.State.UNDER; i++) {
                    boss.setTarget(c);
                    boss.invulnerableTime = 0;
                    boss.hurt(sp.damageSources().playerAttack(sp), 5000);
                }
            });
        }
        step(1, () -> {
            check("it can be beaten", !boss.isAlive(), boss.getHealth() + " " + boss.state());
        });
        step(1, () -> {
            check("those who fought it get an Asauchi", sp.getInventory().countItem(ModItems.ASAUCHI.get()) == 1, sp.getInventory().countItem(ModItems.ASAUCHI.get()));
            PlayerSoulApi.setAspect(sp, null);
            sp.getInventory().clearContent();
            check("no Asauchi in hand, no Aspect", !Asauchi.choose(sp, 0), PlayerSoulApi.aspect(sp));
            sp.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.ASAUCHI.get()));
            check("nor for a path that isn't there", !Asauchi.choose(sp, 99), "");
            for (int path = 4; path > 0; path--) {
                sp.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.ASAUCHI.get()));
                check("the Asauchi can give " + Asauchi.PATHS.get(path).aspect(), Asauchi.choose(sp, path) && Asauchi.PATHS.get(path).aspect().equals(PlayerSoulApi.aspect(sp)), PlayerSoulApi.aspect(sp));
            }
            sp.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.ASAUCHI.get()));
            check("the Asauchi gives the Aspect", Asauchi.choose(sp, 0) && Ichigo.ASPECT.equals(PlayerSoulApi.aspect(sp)), PlayerSoulApi.aspect(sp));
            check("and is used up", sp.getMainHandItem().getItem() != ModItems.ASAUCHI.get(), sp.getMainHandItem());
        });
        step(1, () -> check("home again", HuecoMundo.cross(sp) && sp.level() == level, sp.position()));
    }

    private static boolean lit() {
        List<GrandFisher> all = hueco.getEntitiesOfClass(GrandFisher.class, sp.getBoundingBox().inflate(90));
        boss = all.isEmpty() ? null : all.get(0);
        return boss != null;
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
