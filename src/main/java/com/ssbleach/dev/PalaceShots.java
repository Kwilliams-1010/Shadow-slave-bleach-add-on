package com.ssbleach.dev;

import com.shadowslavemod.api.soul.PlayerSoulApi;
import com.shadowslavemod.soul.Rank;
import com.ssbleach.SsBleach;
import com.ssbleach.palace.*;
import com.ssbleach.palace.Skyhold.Isle;
import com.ssbleach.seireitei.*;
import com.ssbleach.plummet.Plummet;
import com.ssbleach.fx.Conjured;
import com.ssbleach.hollow.Murmur;
import com.ssbleach.hollow.Reflection;
import com.ssbleach.hollow.Toi;
import com.ssbleach.hollow.Hollow;
import com.ssbleach.hollow.ModEntities;
import com.ssbleach.hueco.ModBlocks;
import com.ssbleach.item.ModItems;
import com.ssbleach.realm.Realms;
import java.util.EnumSet;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Up to the Falling Palace with a real player, and pictures of what's there. Left out of the jar. */
final class PalaceShots {
    private static final AtomicInteger PENDING = new AtomicInteger();
    private static final Set<Toi.Move> SEEN = EnumSet.noneOf(Toi.Move.class), SHOT = EnumSet.noneOf(Toi.Move.class);
    private static final Set<Murmur.Move> DRILL = EnumSet.noneOf(Murmur.Move.class);
    private static Vec3 from;
    private static int held, still;
    private static Object AIMED = "";
    private static Mob victim, mob;
    private static Toi her;

    private PalaceShots() {
    }

    private static void run(Minecraft mc, Consumer<ServerPlayer> what) {
        var server = mc.getSingleplayerServer();
        PENDING.incrementAndGet();
        server.execute(() -> {
            try {
                what.accept(server.getPlayerList().getPlayers().get(0));
            } catch (Throwable t) {
                SsBleach.LOG.error("[real] FAIL the tour itself", t);
            } finally {
                PENDING.decrementAndGet();
            }
        });
    }

    private static void say(String what, boolean ok, Object detail) {
        SsBleach.LOG.info("[real] {} {} - {}", ok ? "PASS" : "FAIL", what, detail);
    }

    private static void shot(Minecraft mc, String n) {
        ScreenShots.shot(mc, "p_" + n);
    }

    private static void stand(Minecraft mc, double x, double y, double z, float yaw, float pitch) {
        run(mc, sp -> {
            sp.setGameMode(GameType.CREATIVE);
            sp.getAbilities().flying = true;
            sp.onUpdateAbilities();
            sp.teleportTo(sp.serverLevel(), x, y, z, yaw, pitch);
        });
    }

    private static boolean aim(Object m) {
        boolean fresh = !AIMED.equals(m);
        AIMED = m;
        return fresh;
    }

    private static Mob scarecrow(ServerPlayer sp, double x, double y, double z) {
        Mob v = EntityType.HUSK.create(sp.serverLevel());
        v.setNoAi(true);
        v.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1024);
        v.setHealth(1024);
        v.moveTo(x, y, z, 180, 0);
        sp.serverLevel().addFreshEntity(v);
        return v;
    }

    private static final AABB ALL = new AABB(-130, 40, -182, 130, 210, 68);
    private static final Object[][] VIEWS = {
        {"arrival", 0.5, 129.0, 52.0, 180f, 2f}, {"castle", 34.0, 150.0, 74.0, 152f, 14f}, {"whole", 58.0, 178.0, 40.0, 150f, 26f}, {"side", 66.0, 158.0, -48.0, 78f, 14f}, {"springs", -76.0, 134.0, 26.0, 124f, 18f}, {"feast", 74.0, 142.0, 26.0, 236f, 18f}, {"forge", -80.0, 131.0, -52.0, 124f, 16f}, {"loom", 78.0, 142.0, -46.0, 226f, -8f}, {"quiet", 0.5, 134.0, -138.5, 180f, 4f}, {"bridge", -41.0, 129.0, 14.5, 90f, 4f}, {"hall", 0.5, 129.5, 11.5, 180f, 0f}, {"library", 0.5, 129.0, -19.0, 180f, 4f}, {"kings_room", 0.5, 133.5, -45.5, 180f, 4f}, {"dome", 14.0, 133.0, -50.0, 130f, -34f}, {"under", 40.0, 84.0, 40.0, 146f, -28f}};
    private static final Set<Object> TAKEN = new java.util.HashSet<>();
    private static Mob twin;

    static void tick(Minecraft mc, int t) {
        t -= held;
        if (PENDING.get() > 0 || t == 80 && mc.level.dimension() != Palace.LEVEL && still++ < 1800) {
            held++;
            return;
        }
        if (mc.screen != null && t != 0 && !(mc.screen instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen) && !talk) {
            mc.setScreen(null);
        }
        int views = 200 + VIEWS.length * 80;
        if (t >= 200 && t < views) {
            Object[] v = VIEWS[(t - 200) / 80];
            int at = (t - 200) % 80;
            if (at == 0) {
                stand(mc, (double) v[1], (double) v[2], (double) v[3], (float) v[4], (float) v[5]);
            } else if (at == 78) {
                shot(mc, (String) v[0]);
            }
            return;
        }
        if (t >= views) {
            later(mc, t - views);
            return;
        }
        switch (t) {
            case 40 -> run(mc, sp -> {
                sp.server.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, sp.server);
                sp.server.setDifficulty(net.minecraft.world.Difficulty.NORMAL, true);
                sp.removeAllEffects();
                for (String f : new String[] {"omoshi", "palace", "toi", "vouched", "met_eleventh", "springs", "feast", "forge", "loom", "quiet"}) {
                    Realms.kept(sp).getCompound("ssbleach").remove(f);
                }
                Voice.feed(sp);
                sp.setGameMode(GameType.SURVIVAL);
                sp.teleportTo(sp.server.overworld(), 900.5, sp.server.overworld().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, 900, 900), 900.5, 0, 0);
                String here = Palace.refuses(sp);
                Realms.rememberHome(sp);
                Plummet.enter(sp);
                String no = Palace.refuses(sp);
                Realms.mark(sp, "omoshi");
                PlayerSoulApi.setRank(sp, Rank.SUPREME);
                String low = Palace.refuses(sp);
                PlayerSoulApi.setRank(sp, Rank.SACRED);
                say("the way up asks for the Plummet, then Omoshi, then Sacred", here.endsWith("no_chains") && no.endsWith("held") && low.endsWith("sacred") && Palace.refuses(sp) == null, here + " " + no + " " + low);
                say("and leads up", Palace.climb(sp) && sp.level().dimension() == Palace.LEVEL && Realms.done(sp, "palace"), sp.position());
                sp.setGameMode(GameType.CREATIVE);
            });
            case 90 -> {
                mc.options.renderDistance().set(14);
                mc.options.hideGui = true;
                mc.options.setCameraType(CameraType.FIRST_PERSON);
            }
            default -> { }
        }
    }

    private static boolean talk;

    private static void tough(ServerPlayer sp) {
        sp.setGameMode(GameType.SURVIVAL);
        sp.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, 9000, 4, false, false));
        sp.setHealth(sp.getMaxHealth());
    }

    private static void at(ServerPlayer sp, Isle i, double dx, double dz, float yaw) {
        sp.connection.teleport(i.x + 0.5 + dx, i.y + 0.1, i.z + 0.5 + dz, yaw, 4);
    }

    private static Townsfolk keeper(ServerPlayer sp, Role r) {
        return sp.serverLevel().getEntitiesOfClass(Townsfolk.class, ALL, f -> f.role() == r).stream().findFirst().orElse(null);
    }

    private static void begin(ServerPlayer sp, Isle i, Role r) {
        Townsfolk k = keeper(sp, r);
        say("the keeper of " + r + " is there", k != null, k);
        var no = Trials.begin(sp, i);
        say(r + " starts", no == null, no);
    }

    private static void killAll(ServerPlayer sp, Isle i) {
        for (Mob m : PalaceProbe.mobs(i)) {
            m.setHealth(1);
            m.invulnerableTime = 0;
            m.hurt(sp.damageSources().playerAttack(sp), 3);
        }
    }

    private static void look(ServerPlayer sp, Vec3 eye, Vec3 to) {
        Vec3 d = to.subtract(eye.add(0, 1.6, 0));
        sp.connection.teleport(eye.x, eye.y, eye.z, (float) Math.toDegrees(Math.atan2(-d.x, d.z)), (float) -Math.toDegrees(Math.atan2(d.y, d.horizontalDistance())));
    }

    private static void later(Minecraft mc, int t) {
        switch (t) {
            case 0 -> run(mc, sp -> {
                var w = sp.serverLevel();
                var l = w.getEntitiesOfClass(Murmur.class, ALL);
                say("the hall has its guards", l.size() >= 5, l.size() + " of " + PalaceProbe.count());
                long stuck = l.stream().filter(c -> !w.noCollision(c)).peek(c -> SsBleach.LOG.info("[real] stuck {}", c.position())).count();
                say("and none of them is stuck", stuck == 0, stuck);
                sp.setGameMode(GameType.SURVIVAL);
                boolean dug = sp.gameMode.destroyBlock(new BlockPos(0, Skyhold.G - 1, 40));
                say("nobody can dig here", !dug, "");
                sp.connection.teleport(0.5, Skyhold.G, 19.5, 180, 0);
                PalaceProbe.knock(sp);
                say("the door is shut to strangers", sp.getZ() > 17, sp.position());
                sp.connection.teleport(-60.5, 80, 14.5, 0, 0);
            });
            case 20 -> run(mc, sp -> {
                say("the wind puts you back", sp.getY() > 110 && sp.isAlive(), sp.position());
                tough(sp);
                at(sp, Isle.SPRINGS, 3, 6, 160);
                begin(sp, Isle.SPRINGS, Role.SPRINGS);
            });
            case 90, 330, 570 -> run(mc, sp -> say("wave", PalaceProbe.look(Isle.SPRINGS) != null && !PalaceProbe.mobs(Isle.SPRINGS).isEmpty(), java.util.Arrays.toString(PalaceProbe.look(Isle.SPRINGS))));
            case 110 -> run(mc, sp -> look(sp, Isle.SPRINGS.middle().add(17, 1, 7), Isle.SPRINGS.middle().add(0, 1, 0)));
            case 130 -> shot(mc, "steam");
            case 200 -> run(mc, sp -> at(sp, Isle.SPRINGS, 11.3, 6.5, 100));
            case 235 -> run(mc, sp -> killAll(sp, Isle.SPRINGS));
            case 460 -> run(mc, sp -> killAll(sp, Isle.SPRINGS));
            case 700 -> run(mc, sp -> killAll(sp, Isle.SPRINGS));
            case 800 -> run(mc, sp -> {
                say("the springs are won", Realms.done(sp, "springs"), java.util.Arrays.toString(PalaceProbe.look(Isle.SPRINGS)));
                at(sp, Isle.FEAST, 0, 3, 180);
                begin(sp, Isle.FEAST, Role.FEAST);
                say("six baskets are out", PalaceProbe.full(Isle.FEAST).size() == 6, PalaceProbe.full(Isle.FEAST));
                BlockPos p = PalaceProbe.full(Isle.FEAST).stream().filter(q -> q.getY() > Isle.FEAST.y).findFirst().get();
                look(sp, Vec3.atBottomCenterOf(p).add(-2.5, 0.2, 1.5), Vec3.atCenterOf(p));
            });
            case 840 -> shot(mc, "basket");
            case 841 -> run(mc, sp -> {
                for (BlockPos p : PalaceProbe.full(Isle.FEAST)) {
                    use(sp, p);
                }
                at(sp, Isle.FEAST, 0, 3, 180);
            });
            case 860 -> run(mc, sp -> {
                say("the feast is won", Realms.done(sp, "feast") && sp.getMaxHealth() >= 26, sp.getMaxHealth());
                sp.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.KOTAE.get()));
                at(sp, Isle.FORGE, 6, 0, 90);
                begin(sp, Isle.FORGE, Role.FORGE);
                twin = PalaceProbe.mobs(Isle.FORGE).stream().findFirst().orElse(null);
                say("the forge makes a copy of what you hold", twin instanceof Reflection && twin.getMainHandItem().is(ModItems.KOTAE.get()), twin);
                victim = scarecrow(sp, Isle.FORGE.x + 0.5, Isle.FORGE.y, Isle.FORGE.z + 0.5);
                sp.setGameMode(GameType.CREATIVE);
                if (twin != null) {
                    twin.setTarget(victim);
                }
            });
            case 1010, 1080 -> run(mc, sp -> victim.moveTo(twin.getX() + (twin.getX() > Isle.FORGE.x ? -7.5 : 7.5), Isle.FORGE.y, Isle.FORGE.z + 0.5));
            case 1160 -> run(mc, sp -> {
                say("it uses everything it has", TAKEN.containsAll(EnumSet.of(Reflection.Move.CUTS, Reflection.Move.THRUST, Reflection.Move.GUARD)), TAKEN);
                victim.discard();
                tough(sp);
                for (int i = 0; i < 4; i++) {
                    twin.invulnerableTime = 0;
                    twin.hurt(sp.damageSources().magic(), 1000);
                }
            });
            case 1190 -> run(mc, sp -> {
                say("the forge is won", Realms.done(sp, "forge"), "");
                sp.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, ALL).forEach(k -> say("the copy leaves nothing", !k.getItem().is(ModItems.KOTAE.get()), k.getItem()));
                at(sp, Isle.LOOM, -9, 6, 230);
                begin(sp, Isle.LOOM, Role.LOOM);
                look(sp, Isle.LOOM.middle().add(-13, 0, 11), Isle.LOOM.middle().add(0, 8, 0));
            });
            case 1236 -> shot(mc, "cloth");
            case 1240 -> run(mc, sp -> {
                long there = Skyhold.cloths().stream().filter(s -> sp.level().getBlockState(s.get(4)).is(ModBlocks.LOOM_CLOTH.get())).count();
                say("two sheets in three are out", there == 24, there);
                Vec3 top = PalaceProbe.loomTop();
                sp.connection.teleport(top.x, top.y, top.z, 60, 20);
            });
            case 1244 -> shot(mc, "loom_top");
            case 1260 -> run(mc, sp -> {
                long there = Skyhold.cloths().stream().filter(s -> sp.level().getBlockState(s.get(4)).is(ModBlocks.LOOM_CLOTH.get())).count();
                say("the loom is won, and winds in", Realms.done(sp, "loom") && there == 0, there);
                say("and you get a cloak", sp.getInventory().items.stream().anyMatch(s -> s.is(ModItems.CLOAK_OF_THREADS.get())), "");
                at(sp, Isle.QUIET, 0, 8, 180);
                begin(sp, Isle.QUIET, Role.QUIET);
                say("nothing answers in there", Voice.sealed(sp), "");
            });
            case 1340 -> run(mc, sp -> look(sp, Isle.QUIET.middle().add(9, 0.2, 9.5), Isle.QUIET.middle().add(0, 1, 0)));
            case 1350 -> shot(mc, "hush");
            case 1351, 1470, 1600 -> run(mc, sp -> killAll(sp, Isle.QUIET));
            case 1700 -> run(mc, sp -> {
                say("the quiet room is won", Realms.done(sp, "quiet") && !Voice.sealed(sp), java.util.Arrays.toString(PalaceProbe.look(Isle.QUIET)));
                sp.connection.teleport(0.5, Skyhold.G, 19.5, 180, 0);
                PalaceProbe.knock(sp);
                say("now the door lets you in", sp.getZ() < 14, sp.position());
                sp.setGameMode(GameType.CREATIVE);
                Townsfolk h = keeper(sp, Role.ELEVENTH);
                say("the eleventh name is in the library", h != null, h);
                sp.connection.teleport(0.5, Skyhold.G, -28.8, 180, 6);
            });
            case 1740 -> {
                shot(mc, "eleventh");
                talk = true;
                run(mc, sp -> keeper(sp, Role.ELEVENTH).interact(sp, InteractionHand.MAIN_HAND));
            }
            case 1765 -> shot(mc, "eleventh_talks");
            case 1766 -> {
                talk = false;
                mc.setScreen(null);
                run(mc, sp -> {
                    say("she counts as found", Realms.done(sp, "met_eleventh"), "");
                    var w = sp.serverLevel();
                    w.getEntitiesOfClass(Murmur.class, ALL).forEach(Mob::discard);
                    victim = scarecrow(sp, 0.5, Skyhold.G, 5.5);
                    Murmur m = ModEntities.MURMUR.get().create(w);
                    m.moveTo(0.5, Skyhold.G, -1.5, 0, 0);
                    m.size(2);
                    m.setTarget(victim);
                    w.addFreshEntity(m);
                    mob = m;
                });
            }
            case 2060 -> run(mc, sp -> {
                say("a Murmur uses everything it has", TAKEN.containsAll(EnumSet.of(Murmur.Move.CLAW, Murmur.Move.WAIL, Murmur.Move.RUSH)), TAKEN);
                mob.discard();
                victim.discard();
                tough(sp);
                sp.connection.teleport(0.5, Skyhold.KING, -50.5, 180, -6);
            });
            case 2110 -> run(mc, sp -> {
                var l = sp.serverLevel().getEntitiesOfClass(Toi.class, ALL);
                say("the robe stands up", l.size() == 1, l);
                if (l.isEmpty()) {
                    return;
                }
                her = l.get(0);
                sp.setGameMode(GameType.CREATIVE);
                sp.getAbilities().flying = true;
                sp.onUpdateAbilities();
                victim = scarecrow(sp, 0.5, Skyhold.KING, -54.5);
                her.setTarget(victim);
            });
            case 2700 -> run(mc, sp -> {
                say("Toi uses what it has", SEEN.containsAll(EnumSet.of(Toi.Move.HANDS, Toi.Move.LINE, Toi.Move.VOLLEY)), SEEN);
                her.setTarget(victim);
                her.now(Toi.Move.SILENCE);
            });
            case 2800 -> run(mc, sp -> her.now(Toi.Move.RINGS));
            case 2920 -> run(mc, sp -> {
                Voice.used(sp, com.ssbleach.ichigo.Ichigo.GETSUGA);
                her.robs(sp);
            });
            case 3010 -> run(mc, sp -> her.now(Toi.Move.DOWN));
            case 3110 -> run(mc, sp -> {
                victim.discard();
                tough(sp);
                Vec3 d = Vec3.directionFromRotation(0, her.getYRot());
                look(sp, her.position().add(d.scale(9)), her.position().add(0, 2.4, 0));
                her.now(Toi.Move.IDLE);
                her.invulnerableTime = 0;
                her.hurt(sp.damageSources().playerAttack(sp), 100000);
            });
            case 3180 -> {
                mc.options.hideGui = false;
            }
            case 3200 -> shot(mc, "it_asks");
            case 3201 -> run(mc, sp -> {
                say("it kneels and asks", her.isAlive() && her.state() == Toi.Move.KNEEL, her.state());
                say("and you can answer", Toi.answer(sp, 3) && Realms.done(sp, "toi"), "");
            });
            case 3275 -> shot(mc, "it_goes");
            case 3390 -> run(mc, sp -> {
                say("then it's gone", her.isRemoved(), "");
                var left = sp.serverLevel().getEntitiesOfClass(Conjured.class, ALL);
                say("nothing is left in the air", left.isEmpty(), left.stream().map(k -> k.kind().name()).toList());
                var drops = sp.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, ALL);
                say("and it left something", !drops.isEmpty() || sp.getInventory().items.stream().anyMatch(s -> s.is(ModItems.DAWN_THREAD.get())), drops.size());
                say("the glass is yours", sp.getInventory().items.stream().anyMatch(s -> s.is(ModItems.REMEMBERING_GLASS.get())), "");
                sp.setGameMode(GameType.CREATIVE);
                sp.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.KOTAE.get()));
                sp.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, new ItemStack(ModItems.CLOAK_OF_THREADS.get()));
                sp.setItemSlot(net.minecraft.world.entity.EquipmentSlot.LEGS, new ItemStack(ModItems.HAKAMA.get()));
                sp.setItemSlot(net.minecraft.world.entity.EquipmentSlot.FEET, new ItemStack(ModItems.SANDALS.get()));
                sp.connection.teleport(0.5, Skyhold.G, 33.5, 180, 4);
            });
            case 3430 -> shot(mc, "kotae");
            case 3431 -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            case 3450 -> shot(mc, "cloak_front");
            case 3451 -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            case 3470 -> shot(mc, "cloak_back");
            case 3471 -> run(mc, sp -> {
                sp.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.REMEMBERING_GLASS.get()));
                mc.execute(() -> mc.options.setCameraType(CameraType.FIRST_PERSON));
            });
            case 3495 -> shot(mc, "glass");
            case 3500 -> run(mc, sp -> {
                say("the line leads home", Palace.climb(sp) && sp.level().dimension() == net.minecraft.world.level.Level.OVERWORLD, sp.level().dimension().location());
            });
            case 3530 -> mc.stop();
            default -> { }
        }
        if (t > 862 && t < 1158 && twin instanceof Reflection c) {
            run(mc, sp -> film(mc, sp, c, c.state(), switch (c.state()) {
                case CUTS -> 28;
                case THRUST -> 17;
                case GUARD -> 14;
                case STANCE -> 5;
                default -> -1;
            }, c.moveTicks(), "twin_", 3.6, 1.1));
        }
        if (t > 1768 && t < 2058 && mob instanceof Murmur c) {
            run(mc, sp -> {
                film(mc, sp, c, c.state(), switch (c.state()) {
                    case CLAW -> 8;
                    case WAIL -> 27;
                    case RUSH -> 16;
                    case DRIFT -> 6;
                    default -> -1;
                }, c.moveTicks(), "murmur_", 3.8, 1.4);
                if (t % 90 == 0) {
                    c.moveTo(0.5, Skyhold.G, -3.5, 0, 0);
                    victim.moveTo(0.5, Skyhold.G, 4.5);
                }
            });
        }
        if (t > 2112 && t < 3108 && her != null) {
            run(mc, sp -> {
                var m = her.state();
                SEEN.add(m);
                film(mc, sp, her, m, switch (m) {
                    case HANDS -> 38;
                    case LINE -> 48;
                    case VOLLEY -> 34;
                    case SILENCE -> 58;
                    case RINGS -> 54;
                    case TAKE -> 60;
                    case DOWN -> 40;
                    case IDLE -> 10;
                    default -> -1;
                }, her.moveTicks(), "it_", 11, 3.2);
                if (victim != null && victim.isAlive()) {
                    victim.setHealth(1000);
                }
            });
        }
    }

    /** Gets in front of it a few ticks early, and takes one picture of each thing it does. */
    private static void film(Minecraft mc, ServerPlayer sp, Mob c, Enum<?> m, int at, int now, String name, double far, double high) {
        if (at < 0 || TAKEN.contains(m)) {
            return;
        }
        if (now >= Math.max(1, at - 9) && now < at - 4 && aim(m) || now == 1 && aim(m)) {
            Vec3 d = Vec3.directionFromRotation(0, c.getYRot()).yRot(-0.55f).scale(far), eye = c.position().add(d).add(0, 0.2, 0);
            look(sp, eye, c.position().add(0, high, 0));
        }
        if (now >= at && now < at + 4 && TAKEN.add(m)) {
            mc.execute(() -> shot(mc, name + m.name().toLowerCase()));
        }
    }

    private static void use(ServerPlayer sp, BlockPos p) {
        sp.serverLevel().getBlockState(p).use(sp.serverLevel(), sp, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(p), net.minecraft.core.Direction.UP, p, false));
    }
}
