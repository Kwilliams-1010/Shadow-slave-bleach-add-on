package com.ssbleach.dev;

import com.shadowslavemod.api.soul.PlayerSoulApi;
import com.shadowslavemod.soul.Rank;
import com.ssbleach.SsBleach;
import com.ssbleach.plummet.Laden;
import com.ssbleach.plummet.Plummet;
import com.ssbleach.plummet.ShaftShape;
import com.ssbleach.fx.Conjured;
import com.ssbleach.hollow.Tethered;
import com.ssbleach.hollow.Hollow;
import com.ssbleach.hollow.Omoshi;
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

/** Down the Plummet with a real player, and pictures of what's there. Left out of the jar. */
final class PlummetShots {
    private static final AtomicInteger PENDING = new AtomicInteger();
    private static final Set<Omoshi.Move> SEEN = EnumSet.noneOf(Omoshi.Move.class), SHOT = EnumSet.noneOf(Omoshi.Move.class);
    private static final Set<Tethered.Move> DRILL = EnumSet.noneOf(Tethered.Move.class);
    private static Vec3 from;
    private static int held, still;
    private static Object AIMED = "";
    private static Mob victim, mob;
    private static Omoshi her;

    private PlummetShots() {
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
        ScreenShots.shot(mc, "h_" + n);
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

    private static final AABB ALL = new AABB(-64, 40, -64, 64, 225, 64);
    private static final Object[][] VIEWS = {
        {"arrival", 31.0, 187.0, 3.0, -8f, 6f}, {"shaft", 27.0, 196.0, -2.0, 92f, 46f}, {"ledge", 3.0, 178.5, 31.0, 80f, 10f}, {"across", 22.0, 160.0, -14.0, 60f, 24f}, {"chamber", -40.0, 167.5, 22.0, 60f, 6f}, {"gate", 31.5, 143.0, -11.5, 6f, 4f}, {"deep", -24.0, 92.0, 8.0, -110f, 40f}, {"bottom", 27.0, 61.0, 20.0, 125f, 8f}, {"up", 14.0, 53.5, 30.0, 155f, -52f}};

    static void tick(Minecraft mc, int t) {
        t -= held;
        if (PENDING.get() > 0 || t == 80 && mc.level.dimension() != Plummet.LEVEL && still++ < 1800) {
            held++;
            return;
        }
        if (mc.screen != null) {
            mc.setScreen(null);
        }
        int views = 160 + VIEWS.length * 80;
        if (t >= 160 && t < views) {
            Object[] v = VIEWS[(t - 160) / 80];
            int at = (t - 160) % 80;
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
                sp.removeAllEffects();
                for (String f : new String[] {"meridian", "plummet", "omoshi"}) {
                    Realms.kept(sp).getCompound("ssbleach").remove(f);
                }
                PlayerSoulApi.setRank(sp, Rank.SUPREME);
                sp.setGameMode(GameType.SURVIVAL);
                sp.teleportTo(sp.server.overworld(), 900.5, sp.server.overworld().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, 900, 900), 900.5, 0, 0);
                String no = Plummet.refuses(sp);
                Realms.mark(sp, "meridian");
                PlayerSoulApi.setRank(sp, Rank.TRANSCENDENT);
                String low = Plummet.refuses(sp);
                PlayerSoulApi.setRank(sp, Rank.SUPREME);
                say("the line asks for Meridian and then for Supreme", no != null && no.endsWith("awake") && low != null && low.endsWith("rank") && Plummet.refuses(sp) == null, no + " " + low);
                say("and leads down", Plummet.cross(sp) && sp.level().dimension() == Plummet.LEVEL && Realms.done(sp, "plummet"), sp.position());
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

    private static BlockPos find(ServerPlayer sp, net.minecraft.world.level.block.Block b, int turn) {
        int top = 184 - turn * 44;
        for (BlockPos p : BlockPos.betweenClosed(-62, top - 46, -62, 62, top + 2, 62)) {
            if (sp.level().getBlockState(p).is(b)) {
                return p.immutable();
            }
        }
        return null;
    }

    private static void use(ServerPlayer sp, BlockPos p) {
        sp.serverLevel().getBlockState(p).use(sp.serverLevel(), sp, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(p), net.minecraft.core.Direction.UP, p, false));
    }

    private static void kill(ServerPlayer sp, Mob m) {
        for (int i = 0; i < 2 && m.isAlive(); i++) {
            m.invulnerableTime = 0;
            m.hurt(sp.damageSources().playerAttack(sp), 100000);
        }
    }

    private static void tough(ServerPlayer sp) {
        sp.setGameMode(GameType.SURVIVAL);
        sp.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, 9000, 4, false, false));
        sp.setHealth(sp.getMaxHealth());
    }

    private static BlockPos weight, scales;
    private static boolean broke;

    private static void later(Minecraft mc, int t) {
        switch (t) {
            case 0 -> run(mc, sp -> {
                var w = sp.serverLevel();
                for (int x = -4; x < 4; x++) {
                    for (int z = -4; z < 4; z++) {
                        w.getChunk(x, z);
                    }
                }
                var l = w.getEntitiesOfClass(Tethered.class, ALL);
                say("every post has someone", l.size() >= ShaftShape.posts().size() - 2 && l.size() <= ShaftShape.posts().size(), l.size() + " of " + ShaftShape.posts().size());
                long stuck = l.stream().filter(c -> !w.noCollision(c)).peek(c -> SsBleach.LOG.info("[real] stuck {}", c.position())).count();
                say("and none of them is stuck in a wall", stuck == 0, stuck);
                long chests = ShaftShape.chests().stream().filter(p -> w.getBlockEntity(p) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity).count();
                say("the chests are there", chests == 6, chests);
                weight = find(sp, ModBlocks.IRON_WEIGHT.get(), 0);
                scales = find(sp, ModBlocks.SCALES.get(), 0);
                say("there's a weight and a pair of scales", weight != null && scales != null, weight + " " + scales);
                sp.setGameMode(GameType.SURVIVAL);
                use(sp, weight);
                say("a guarded weight can't be taken", Plummet.burden(sp) < 0, "");
                l.forEach(c -> kill(sp, c));
                boolean broke = sp.gameMode.destroyBlock(weight.below());
                say("nobody can dig here", !broke && !w.getBlockState(weight.below()).isAir(), "");
                tough(sp);
                Vec3 out = new Vec3(-weight.getX(), 0, -weight.getZ()).normalize();
                sp.teleportTo(w, weight.getX() + 0.5 + out.x * 5, weight.getY() - 1, weight.getZ() + 0.5 + out.z * 5, (float) Math.toDegrees(Math.atan2(out.x, -out.z)), 8);
            });
            case 50 -> shot(mc, "weight");
            case 51 -> run(mc, sp -> {
                use(sp, weight);
                say("an unguarded one can", Plummet.burden(sp) == 0 && !sp.level().getBlockState(weight).getValue(Laden.FULL), Plummet.burden(sp));
                Vec3 at = ShaftShape.posts().get(4).at();
                sp.connection.teleport(at.x, at.y, at.z, 0, 0);
            });
            case 60, 75, 90 -> run(mc, sp -> { // a few steps on, so that it drags behind
                Vec3 d = new Vec3(-sp.getZ(), 0, sp.getX()).normalize().scale(1.4);
                sp.connection.teleport(sp.getX() + d.x, sp.getY(), sp.getZ() + d.z, (float) Math.toDegrees(Math.atan2(-d.x, d.z)), 0);
            });
            case 91 -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            case 110 -> shot(mc, "dragging");
            case 111 -> mc.options.setCameraType(CameraType.FIRST_PERSON);
            case 300 -> run(mc, sp -> {
                say("dragging it wakes them", !sp.serverLevel().getEntitiesOfClass(Tethered.class, sp.getBoundingBox().inflate(40)).isEmpty(), sp.hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN));
                sp.serverLevel().getEntitiesOfClass(Tethered.class, ALL).forEach(Mob::discard);
                Vec3 out = new Vec3(-scales.getX(), 0, -scales.getZ()).normalize().yRot(0.9f);
                sp.connection.teleport(scales.getX() + 0.5 - out.z * 0 + out.x * 3, scales.getY(), scales.getZ() + 0.5 + out.z * 3, (float) Math.toDegrees(Math.atan2(out.x, -out.z)), 12);
                use(sp, scales);
                say("the scales take it and the gate opens", Plummet.burden(sp) < 0 && sp.level().getBlockState(scales).getValue(Laden.FULL), "");
            });
            case 340 -> shot(mc, "scales");
            case 341 -> run(mc, sp -> {
                for (int n = 1; n < 3; n++) {
                    use(sp, find(sp, ModBlocks.IRON_WEIGHT.get(), n));
                    use(sp, find(sp, ModBlocks.SCALES.get(), n));
                }
                say("nothing is left in the gates", find(sp, ModBlocks.FETTER_BARS.get(), 0) == null && find(sp, ModBlocks.FETTER_BARS.get(), 1) == null && find(sp, ModBlocks.FETTER_BARS.get(), 2) == null, "");
                sp.setGameMode(GameType.CREATIVE);
                sp.getAbilities().flying = true;
                sp.onUpdateAbilities();
                Vec3 at = ShaftShape.posts().get(0).at();
                var w = sp.serverLevel();
                victim = scarecrow(sp, at.x, at.y, at.z);
                Vec3 d = new Vec3(at.z, 0, -at.x).normalize();
                Tethered c = ModEntities.TETHERED.get().create(w);
                c.moveTo(at.x + d.x * 8, at.y + 2.2, at.z + d.z * 8, 0, 0);
                c.setTarget(victim);
                w.addFreshEntity(c);
                mob = c;
                from = at;
                sp.connection.teleport(at.x, at.y + 3, at.z, 0, 0);
            });
            case 800 -> run(mc, sp -> {
                say("the Tethered uses everything it has", DRILL.containsAll(EnumSet.of(Tethered.Move.FLING, Tethered.Move.HAUL, Tethered.Move.SMASH, Tethered.Move.SWING)), DRILL);
                say("and it hurts", victim.getHealth() < 1000, victim.getHealth());
                mob.invulnerableTime = 0;
                mob.hurt(sp.damageSources().playerAttack(sp), 100000);
            });
            case 940 -> run(mc, sp -> {
                say("it gets up again", mob.isAlive() && mob.getHealth() > 80, mob.getHealth());
                mob.discard();
                victim.discard();
                tough(sp);
                sp.connection.teleport(24.5, ShaftShape.FLOOR, 0.5, 90, -6);
            });
            case 975 -> shot(mc, "it_rises");
            case 1010 -> run(mc, sp -> {
                var l = sp.serverLevel().getEntitiesOfClass(Omoshi.class, ALL);
                say("Omoshi wakes at the bottom", l.size() == 1, l);
                if (l.isEmpty()) {
                    return;
                }
                her = l.get(0);
                sp.setGameMode(GameType.CREATIVE);
                sp.getAbilities().flying = true;
                sp.onUpdateAbilities();
                victim = scarecrow(sp, 0.5, ShaftShape.FLOOR, 10.5);
                her.setTarget(victim);
            });
            case 1790 -> run(mc, sp -> {
                victim.moveTo(0.5, ShaftShape.FLOOR, 10.5);
                her.now(Omoshi.Move.SWEEP);
            });
            case 1900 -> {
                say("Omoshi uses everything it has", SEEN.containsAll(EnumSet.of(Omoshi.Move.SLAM, Omoshi.Move.SWEEP, Omoshi.Move.HEAVY)), SEEN);
                run(mc, sp -> {
                    say("the floor breaks", broke, "");
                    her.now(Omoshi.Move.RAIN);
                });
            }
            case 1990 -> run(mc, sp -> {
                her.setHealth(her.getMaxHealth() * 0.45f);
                victim.setHealth(1000);
                her.now(Omoshi.Move.TOLL);
            });
            case 2130 -> run(mc, sp -> her.now(Omoshi.Move.DOWN));
            case 2300 -> run(mc, sp -> {
                sp.removeAllEffects();
                tough(sp);
                Vec3 d = her.getLookAngle().multiply(1, 0, 1).normalize();
                sp.connection.teleport(her.getX() + d.x * 17, ShaftShape.FLOOR, her.getZ() + d.z * 17, her.getYRot() + 180, -10);
                victim.discard();
                her.hurt(sp.damageSources().playerAttack(sp), 1);
                her.invulnerableTime = 0;
                her.hurt(sp.damageSources().playerAttack(sp), 100000);
            });
            case 2345 -> shot(mc, "it_dies");
            case 2430 -> run(mc, sp -> {
                say("everyone who fought is paid", Realms.done(sp, "omoshi"), "");
                say("the floor is whole again", net.minecraft.core.BlockPos.betweenClosedStream(-30, ShaftShape.FLOOR - 1, -30, 30, ShaftShape.FLOOR - 1, 30).noneMatch(p -> Math.hypot(p.getX(), p.getZ()) > 9 && sp.level().getBlockState(p).is(ModBlocks.HOT_CINDER.get())), "");
                var left = sp.serverLevel().getEntitiesOfClass(Conjured.class, ALL);
                say("nothing is left in the air", left.isEmpty(), left.stream().map(k -> k.kind().name()).toList());
                var drops = sp.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, ALL, k -> k.getItem().is(ModItems.FETTER_IRON.get()));
                say("what it dropped is where you can get it", !drops.isEmpty() && drops.stream().allMatch(k -> Math.hypot(k.getX(), k.getZ()) > 8 && k.getY() > ShaftShape.FLOOR - 1), drops.size());
                sp.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, ALL).forEach(net.minecraft.world.entity.Entity::discard);
                sp.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.DEADWEIGHT.get()));
                sp.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
                sp.setGameMode(GameType.CREATIVE);
                sp.connection.teleport(27.5, ShaftShape.FLOOR, 6.5, -80, -8);
            });
            case 2432 -> mc.options.hideGui = false;
            case 2470 -> shot(mc, "hand");
            case 2471 -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            case 2490 -> shot(mc, "hand_front");
            case 2491 -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            case 2500 -> run(mc, sp -> com.ssbleach.item.Deadweight.fling(sp));
            case 2503 -> shot(mc, "thrown");
            case 2560 -> run(mc, sp -> {
                say("and it takes you to the wall", sp.position().distanceTo(new Vec3(27.5, ShaftShape.FLOOR, 6.5)) > 3, sp.position());
                sp.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.PLUMB_LINE.get()));
            });
            case 2580 -> {
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                shot(mc, "line");
            }
            case 2590 -> run(mc, sp -> {
                say("the line leads home", Plummet.cross(sp) && sp.level().dimension() == net.minecraft.world.level.Level.OVERWORLD, sp.level().dimension().location());
                sp.server.overworld().setDayTime(1000);
            });
            case 2630 -> mc.stop();
            default -> { }
        }
        if (t > 345 && t < 935 && mob instanceof Tethered c) {
            run(mc, sp -> {
                var m = c.state();
                int at = switch (m) {
                    case SMASH -> 17;
                    case SWING -> 18;
                    case FLING -> 18;
                    case HAUL -> 6;
                    case FALLEN -> 30;
                    case RISING -> 12;
                    default -> 14;
                };
                if (c.moveTicks() == Math.max(1, at - 7) && !DRILL.contains(m) || m == Tethered.Move.FLING && c.moveTicks() == 6) {
                    Vec3 d = c.getLookAngle().multiply(1, 0, 1).normalize(), in = new Vec3(-c.getX(), 0, -c.getZ()).normalize(), eye = c.position().add(d.scale(2.4)).add(in.scale(4.2)).add(0, 0.6, 0), to = c.position().add(d.scale(1.2)).subtract(eye);
                    sp.connection.teleport(eye.x, eye.y, eye.z, (float) Math.toDegrees(Math.atan2(-to.x, to.z)), 8);
                }
                if (c.moveTicks() >= at && c.moveTicks() < at + 3 && DRILL.add(m)) {
                    mc.execute(() -> shot(mc, "dead_" + m.name().toLowerCase()));
                }
                if (t % 110 == 0) { // out of its reach, so that it has to throw
                    Vec3 on = ShaftShape.posts().get(1).at();
                    Vec3 d = on.subtract(from).multiply(1, 0, 1).normalize();
                    victim.moveTo(from.x, from.y, from.z);
                    c.moveTo(from.x - d.z * 0 + d.x * 7.5, from.y + 0.5, from.z + d.z * 7.5);
                }
            });
        }
        if (t > 1012 && t < 2300 && her != null) {
            run(mc, sp -> {
                var m = her.state();
                SEEN.add(m);
                broke |= m == Omoshi.Move.SLAM && her.moveTicks() > 32 && sp.level().getBlockState(BlockPos.containing(her.fist()).below()).is(ModBlocks.HOT_CINDER.get());
                int at = switch (m) {
                    case SLAM -> 40;
                    case SWEEP -> 37;
                    case RAIN -> 44;
                    case HEAVY -> 70;
                    case TOLL -> 74;
                    case DOWN -> 60;
                    case IDLE -> 12;
                    default -> -1;
                };
                if (!SHOT.contains(m) && her.moveTicks() >= Math.max(1, at - 9) && her.moveTicks() < at - 4 && aim(m)) {
                    Vec3 d = Vec3.directionFromRotation(0, her.getYRot()).yRot(-0.32f).scale(m == Omoshi.Move.IDLE ? 19 : 20), eye = her.position().add(d).add(0, 3, 0), to = her.position().add(0, 4.5, 0).subtract(eye.add(0, 1.6, 0));
                    sp.connection.teleport(eye.x, eye.y, eye.z, (float) Math.toDegrees(Math.atan2(-to.x, to.z)), (float) -Math.toDegrees(Math.atan2(to.y, Math.hypot(to.x, to.z))));
                }
                if (at >= 0 && her.moveTicks() >= at && her.moveTicks() < at + 4 && SHOT.add(m)) {
                    mc.execute(() -> shot(mc, "it_" + m.name().toLowerCase()));
                }
                if (victim != null && victim.isAlive() && t < 1900) {
                    victim.setHealth(1000);
                    if (victim.position().distanceTo(her.position()) > 13 || victim.position().distanceTo(her.position()) < 6) {
                        victim.moveTo(0.5, ShaftShape.FLOOR, 10.5);
                    }
                }
            });
        }
    }
}
