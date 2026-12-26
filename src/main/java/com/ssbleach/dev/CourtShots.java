package com.ssbleach.dev;

import com.shadowslavemod.api.soul.PlayerSoulApi;
import com.shadowslavemod.soul.Rank;
import com.ssbleach.SsBleach;
import com.ssbleach.court.Court;
import com.ssbleach.court.CourtOfZero;
import com.ssbleach.forest.MenosForest;
import com.ssbleach.fx.Conjured;
import com.ssbleach.hollow.Countsworn;
import com.ssbleach.hollow.Hollow;
import com.ssbleach.hollow.Kazoe;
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

/** Round the Court of Zero with a real player, and pictures of what's there. Left out of the jar. */
final class CourtShots {
    private static final AtomicInteger PENDING = new AtomicInteger();
    private static final Set<Kazoe.Move> SEEN = EnumSet.noneOf(Kazoe.Move.class), SHOT = EnumSet.noneOf(Kazoe.Move.class);
    private static final Set<Countsworn.Move> DRILL = EnumSet.noneOf(Countsworn.Move.class);
    private static int held, still;
    private static Object AIMED = "";
    private static Mob victim, mob;
    private static Kazoe kazoe;

    private CourtShots() {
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
        ScreenShots.shot(mc, "c_" + n);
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

    private static final Object[][] VIEWS = {
        {"front", 0.5, 74.0, 134.0, 180f, 4f}, {"avenue", 0.5, 65.0, 104.0, 180f, -8f}, {"above", 62.0, 112.0, 96.0, 142f, 28f}, {"hall", 0.5, 66.0, 79.0, 180f, -8f}, {"hall_up", 9.0, 65.0, 66.0, 155f, -42f}, {"ring", 21.0, 66.0, 60.0, 170f, 0f},
        {"lamp_room", 22.0, 65.5, 46.5, -90f, 4f}, {"books", 17.5, 65.5, 63.5, -45f, 4f}, {"treasure", -17.5, 65.5, 28.5, 135f, 4f}, {"neck", 0.5, 65.5, 12.0, 180f, -4f}, {"throne", 0.5, 67.0, -18.0, 180f, -4f}, {"throne_near", 6.0, 67.0, -60.0, 152f, -8f}, {"north_up", 10.0, 65.0, -34.0, 150f, -45f}};

    static void tick(Minecraft mc, int t) {
        t -= held;
        if (PENDING.get() > 0 || t == 80 && mc.level.dimension() != CourtOfZero.LEVEL && still++ < 1800) {
            held++;
            return;
        }
        if (mc.screen != null) {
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
                sp.setGameMode(GameType.CREATIVE);
                sp.removeAllEffects();
                PlayerSoulApi.setRank(sp, Rank.TRANSCENDENT);
                // The way in, as a player finds it: from the forest, crouching
                Realms.rememberHome(sp);
                MenosForest.descend(sp);
                sp.setGameMode(GameType.SURVIVAL);
                Realms.kept(sp).getAllKeys();
                sp.setShiftKeyDown(true);
                String no = com.ssbleach.hueco.HuecoMundo.refuses(sp);
                Realms.mark(sp, "king");
                String yes = com.ssbleach.hueco.HuecoMundo.refuses(sp);
                PlayerSoulApi.setRank(sp, Rank.ASCENDED);
                String low = com.ssbleach.hueco.HuecoMundo.refuses(sp);
                PlayerSoulApi.setRank(sp, Rank.TRANSCENDENT);
                say("the key asks for a high enough rank", low != null && low.endsWith("transcendent"), low);
                say("and opens once the king is dead", yes == null, no + " / " + yes);
                boolean in = com.ssbleach.hueco.HuecoMundo.cross(sp);
                say("sneaking in the forest leads to the court", in && sp.level().dimension() == CourtOfZero.LEVEL, sp.level().dimension().location());
                sp.setGameMode(GameType.CREATIVE);
            });
            case 90 -> {
                mc.options.renderDistance().set(12);
                mc.options.hideGui = true;
                mc.options.setCameraType(CameraType.FIRST_PERSON);
            }
            default -> { }
        }
    }

    private static void later(Minecraft mc, int t) {
        switch (t) {
            case 0 -> run(mc, sp -> {
                var w = sp.serverLevel();
                int n = w.getEntitiesOfClass(Countsworn.class, new AABB(-60, 40, -100, 60, 140, 135)).size();
                say("every post has a guard", n >= Court.posts().size() - 2 && n <= Court.posts().size(), n + " of " + Court.posts().size());
                long stuck = w.getEntitiesOfClass(Countsworn.class, new AABB(-60, 40, -100, 60, 140, 135)).stream().filter(c -> !w.noCollision(c)).peek(c -> SsBleach.LOG.info("[real] stuck {}", c.position())).count();
                say("and none of them is stuck in a wall", stuck == 0, stuck);
                long chests = Court.chests().stream().filter(p -> w.getBlockEntity(p) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity).count();
                say("the chests are there", chests == Court.chests().size() && chests == 6, chests);
                sp.setGameMode(GameType.SURVIVAL);
                sp.teleportTo(w, 24.5, 64, 46.5, -90, 0);
                sp.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, 4000, 4, false, false));
                BlockPos lamp = new BlockPos(31, 65, 46);
                w.getBlockState(lamp).use(w, sp, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(lamp), net.minecraft.core.Direction.WEST, lamp, false));
                say("a guarded lamp can't be put out", w.getBlockState(lamp).getValue(com.ssbleach.court.TallyLamp.LIT), "");
                boolean broke = sp.gameMode.destroyBlock(new BlockPos(24, 63, 46));
                say("nobody can dig here", !broke && !w.getBlockState(new BlockPos(24, 63, 46)).isAir(), "");
            });
            case 20 -> run(mc, sp -> {
                var w = sp.serverLevel();
                w.getEntitiesOfClass(Countsworn.class, new AABB(-60, 40, 4, 60, 140, 90)).forEach(c -> c.hurt(sp.damageSources().playerAttack(sp), 100000));
            });
            case 60 -> stand(mc, 26.5, 65.2, 48.5, -115, 4);
            case 80 -> run(mc, sp -> {
                var w = sp.serverLevel();
                for (BlockPos l : new BlockPos[] {new BlockPos(31, 65, 46), new BlockPos(-31, 65, 46), new BlockPos(0, 65, 33)}) {
                    say("the door holds", !w.getBlockState(new BlockPos(0, 65, -1)).isAir(), l);
                    w.getBlockState(l).use(w, sp, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(l), net.minecraft.core.Direction.WEST, l, false));
                }
                say("and goes when all three lamps are out", w.getBlockState(new BlockPos(0, 65, -1)).isAir() && w.getBlockState(new BlockPos(2, 69, -1)).isAir(), "");
            });
            case 100 -> shot(mc, "lamp_out");
            case 101 -> stand(mc, 0.5, 65.5, 10, 180, -2);
            case 175 -> shot(mc, "door_open");
            // A guard at work
            case 176 -> run(mc, sp -> {
                sp.setGameMode(GameType.CREATIVE);
                sp.getAbilities().flying = true;
                sp.onUpdateAbilities();
                var w = sp.serverLevel();
                victim = scarecrow(sp, -5.5, 64, 104.5);
                Countsworn c = ModEntities.COUNTSWORN.get().create(w);
                c.moveTo(4.5, 64, 104.5, 90, 0);
                c.setTarget(victim);
                w.addFreshEntity(c);
                mob = c;
                sp.teleportTo(w, 0.5, 65.4, 112.0, 180, 8);
            });
            // Kazoe
            case 480 -> {
                for (Countsworn.Move m : new Countsworn.Move[] {Countsworn.Move.SWEEP, Countsworn.Move.THRUST, Countsworn.Move.GATHER, Countsworn.Move.FIRE}) {
                    say("a guard uses " + m, DRILL.contains(m), DRILL);
                }
                run(mc, sp -> {
                    say("and it hurts", victim.getHealth() < 1000, victim.getHealth());
                    victim.discard();
                    mob.discard();
                    sp.setGameMode(GameType.SURVIVAL);
                    sp.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, 4000, 4, false, false));
                    sp.teleportTo(sp.serverLevel(), 0.5, 64, -30.5, 180, 0);
                });
            }
            case 530 -> run(mc, sp -> {
                var l = sp.serverLevel().getEntitiesOfClass(Kazoe.class, new AABB(-60, 40, -100, 60, 140, 20));
                say("Kazoe is waiting behind the door", l.size() == 1, l);
                if (l.isEmpty()) {
                    return;
                }
                kazoe = l.get(0);
                victim = scarecrow(sp, 0.5, 64, -52.5);
                kazoe.setTarget(victim);
                sp.setGameMode(GameType.CREATIVE);
                sp.getAbilities().flying = true;
                sp.onUpdateAbilities();
                sp.teleportTo(sp.serverLevel(), 11.5, 66.5, -44.5, 128, 4);
            });
            case 1500 -> {
                say("Kazoe uses everything it has", SEEN.containsAll(EnumSet.of(Kazoe.Move.SLASH, Kazoe.Move.NEEDLES, Kazoe.Move.RAIN, Kazoe.Move.COUNT, Kazoe.Move.ZERO, Kazoe.Move.SPENT)), SEEN);
                run(mc, sp -> {
                    kazoe.setHealth(kazoe.getMaxHealth() * 0.25f);
                    kazoe.setTarget(victim);
                });
            }
            case 1640 -> {
                say("it turns the glass over near the end", SEEN.contains(Kazoe.Move.TURN), SEEN);
                run(mc, sp -> {
                    sp.setGameMode(GameType.SURVIVAL);
                    sp.teleportTo(sp.serverLevel(), 5.5, 64, -40.5, 160, 0);
                    kazoe.hurt(sp.damageSources().playerAttack(sp), 1);
                    kazoe.invulnerableTime = 0;
                    kazoe.hurt(sp.damageSources().playerAttack(sp), 100000);
                });
            }
            case 1665 -> shot(mc, "kazoe_dying");
            case 1720 -> run(mc, sp -> {
                say("everyone who fought is paid", sp.getInventory().contains(new ItemStack(ModItems.GRAIN_OF_ZERO.get())) && Realms.done(sp, "zero"), "");
                say("nothing is left in the air", sp.serverLevel().getEntitiesOfClass(Conjured.class, new AABB(-60, 40, -100, 60, 140, 20)).isEmpty(), "");
                victim.discard();
                // and the grain does what it says
                PlayerSoulApi.setAspect(sp, com.ssbleach.captain.Aizen.ASPECT);
                sp.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.GRAIN_OF_ZERO.get()));
                boolean ok = com.ssbleach.item.Asauchi.choose(sp, 3);
                say("a grain changes one of the five into another", ok && com.ssbleach.captain.Yamamoto.ASPECT.equals(PlayerSoulApi.aspect(sp)) && !(sp.getMainHandItem().getItem() instanceof com.ssbleach.item.GrainOfZero), PlayerSoulApi.aspect(sp));
                PlayerSoulApi.setAspect(sp, null);
                sp.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.GRAIN_OF_ZERO.get()));
                say("and does nothing for anybody else", !com.ssbleach.item.Asauchi.choose(sp, 3), "");
                sp.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.KAZOE_BLADE.get()));
                sp.teleportTo(sp.serverLevel(), 0.5, 64, -30.5, 180, 0);
                sp.setGameMode(GameType.CREATIVE);
            });
            case 1722 -> {
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                mc.options.hideGui = false;
            }
            case 1740 -> shot(mc, "blade");
            case 1741 -> mc.options.setCameraType(CameraType.FIRST_PERSON);
            case 1755 -> shot(mc, "blade_hand");
            case 1756 -> run(mc, sp -> {
                sp.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.GARGANTA_KEY.get()));
                say("the key leads out again", com.ssbleach.hueco.HuecoMundo.cross(sp) && sp.level().dimension() == com.ssbleach.hueco.HuecoMundo.LEVEL, sp.level().dimension().location());
                Realms.goHome(sp);
                sp.server.overworld().setDayTime(1000);
            });
            case 1800 -> mc.stop();
            default -> { }
        }
        if (t > 176 && t < 480 && mob instanceof Countsworn c) {
            run(mc, sp -> {
                var m = c.state();
                if (DRILL.add(m) || m == Countsworn.Move.SWEEP && c.moveTicks() == 13 || m == Countsworn.Move.THRUST && c.moveTicks() == 14 || m == Countsworn.Move.FIRE && c.moveTicks() == 4 || m == Countsworn.Move.GATHER && c.moveTicks() == 14) {
                    if (c.moveTicks() > 3) {
                        mc.execute(() -> shot(mc, "guard_" + m.name().toLowerCase()));
                    }
                }
                if (c.moveTicks() > 90) {
                    c.moveTo(4.5, 64, 104.5, 90, 0);
                }
            });
        }
        if (t > 530 && t < 1640 && kazoe != null) {
            run(mc, sp -> {
                var m = kazoe.state();
                SEEN.add(m);
                int at = switch (m) {
                    case SLASH -> 11;
                    case NEEDLES -> 15;
                    case RAIN -> 28;
                    case COUNT -> 70;
                    case ZERO -> 7;
                    case SPENT -> 40;
                    case TURN -> 40;
                    case DRIFT -> 8;
                    default -> -1;
                };
                if (!SHOT.contains(m) && kazoe.moveTicks() >= Math.max(1, at - 8) && kazoe.moveTicks() < at - 3 && aim(m)) { // round to the front of it
                    double away = m == Kazoe.Move.ZERO ? 11 : m == Kazoe.Move.RAIN ? 9.5 : 5.6;
                    Vec3 d = victim.position().subtract(kazoe.position()).multiply(1, 0, 1).normalize().yRot(0.75f).scale(away), eye = kazoe.position().add(d).add(0, m == Kazoe.Move.ZERO || m == Kazoe.Move.RAIN ? 1.6 : 0.6, 0), to = kazoe.position().add(0, m == Kazoe.Move.RAIN ? 1 : 2, 0).subtract(eye.add(0, 1.6, 0));
                    sp.connection.teleport(eye.x, Math.max(64.1, eye.y), eye.z, (float) Math.toDegrees(Math.atan2(-to.x, to.z)), (float) -Math.toDegrees(Math.atan2(to.y, Math.hypot(to.x, to.z))));
                }
                if (at >= 0 && kazoe.moveTicks() >= at && kazoe.moveTicks() < at + 4 && SHOT.add(m)) {
                    mc.execute(() -> shot(mc, "kazoe_" + m.name().toLowerCase()));
                }
            });
        }
    }
}
