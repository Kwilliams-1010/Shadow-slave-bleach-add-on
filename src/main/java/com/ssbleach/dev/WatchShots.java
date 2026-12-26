package com.ssbleach.dev;

import com.shadowslavemod.api.soul.PlayerSoulApi;
import com.shadowslavemod.soul.Rank;
import com.ssbleach.SsBleach;
import com.ssbleach.seam.Mender;
import com.ssbleach.seam.Seam;
import com.ssbleach.seam.SeamShape;
import com.ssbleach.seireitei.Seireitei;
import com.ssbleach.watch.LongWatch;
import com.ssbleach.watch.Watch;
import com.ssbleach.fx.Conjured;
import com.ssbleach.hollow.Wakeful;
import com.ssbleach.hollow.Hollow;
import com.ssbleach.hollow.Meridian;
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

/** Through the Seam and round the Long Watch with a real player, and pictures of what's there. Left out of the jar. */
final class WatchShots {
    private static final AtomicInteger PENDING = new AtomicInteger();
    private static final Set<Meridian.Move> SEEN = EnumSet.noneOf(Meridian.Move.class), SHOT = EnumSet.noneOf(Meridian.Move.class);
    private static final Set<Wakeful.Move> DRILL = EnumSet.noneOf(Wakeful.Move.class);
    private static int held, still;
    private static Object AIMED = "";
    private static Mob victim, mob;
    private static Meridian her;

    private WatchShots() {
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
        ScreenShots.shot(mc, "w_" + n);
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

    private static Vec3 from;
    private static boolean running, marked;
    private static int bow = -1;
    private static final Object[][] SEAM = {{"seam_start", 0, 1.8, 2.0, 180f, 0f}, {"seam_mid", 0, 2.2, -58.0, 180f, 4f}, {"seam_threads", 0, 2.0, -44.0, 180f, 0f}, {"seam_deep", 0, 2.4, -150.0, 180f, 2f}};
    private static final Object[][] VIEWS = {
        {"shore", 0.5, 66.0, 139.0, 180f, -8f}, {"causeway", 0.5, 65.6, 112.0, 180f, -10f}, {"above", 46.0, 96.0, 78.0, 148f, 2f}, {"far", -62.0, 84.0, 74.0, -140f, -8f}, {"hall", 10.0, 66.0, 10.0, 135f, -6f}, {"second", 9.0, 79.5, 9.0, 135f, 0f}, {"bell", 5.5, 94.0, 11.0, 96f, 2f}, {"belfry", -9.0, 94.0, 2.0, -110f, -4f}, {"crown", 10.5, 115.5, 12.5, 138f, 4f}, {"lens", 6.5, 114.0, 5.0, 128f, -4f}, {"out", 14.5, 114.0, 14.5, -40f, 14f}};

    static void tick(Minecraft mc, int t) {
        t -= held;
        if (PENDING.get() > 0 || t == 80 && mc.level.dimension() != Seam.LEVEL && still++ < 1800) {
            held++;
            return;
        }
        if (mc.screen != null) {
            mc.setScreen(null);
        }
        int one = 100 + SEAM.length * 70;
        if (t >= 100 && t < one) {
            Object[] v = SEAM[(t - 100) / 70];
            int at = (t - 100) % 70;
            if (at == 0) {
                double z = (double) v[3];
                stand(mc, 128.5 + SeamShape.bend(z), SeamShape.floor((int) z) + (double) v[2] - 1.6 + 0.2, z, (float) v[4], (float) v[5]);
            } else if (at == 68) {
                shot(mc, (String) v[0]);
            }
            return;
        }
        if (t >= one) {
            later(mc, t - one);
            return;
        }
        switch (t) {
            case 40 -> run(mc, sp -> {
                sp.server.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, sp.server);
                sp.setGameMode(GameType.CREATIVE);
                sp.removeAllEffects();
                for (String f : new String[] {"seam", "watch", "meridian", "zero"}) {
                    Realms.kept(sp).getCompound("ssbleach").remove(f);
                }
                PlayerSoulApi.setRank(sp, Rank.SUPREME);
                Realms.rememberHome(sp);
                sp.teleportTo(sp.server.getLevel(Seam.LEVEL), 128.5, 64, 3.5, 180, 0);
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
        if (t >= 760 && t < 760 + VIEWS.length * 80) {
            Object[] v = VIEWS[(t - 760) / 80];
            int at = (t - 760) % 80;
            if (at == 0) {
                stand(mc, (double) v[1], (double) v[2], (double) v[3], (float) v[4], (float) v[5]);
            } else if (at == 78) {
                shot(mc, (String) v[0]);
            }
            return;
        }
        if (t >= 760) {
            watch(mc, t - 760 - VIEWS.length * 80);
            return;
        }
        switch (t) {
            // a real run
            case 0 -> run(mc, sp -> {
                sp.setGameMode(GameType.SURVIVAL);
                sp.teleportTo(sp.server.getLevel(Seireitei.LEVEL), 46.5, 64, -37.5, 180, 0);
                say("the gate opens", Seam.enter(sp) && sp.level().dimension() == Seam.LEVEL, sp.position());
            });
            case 40 -> {
                mc.options.hideGui = false;
                running = true;
            }
            case 230 -> shot(mc, "running");
            case 231 -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            case 245 -> {
                shot(mc, "chased");
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                mc.options.hideGui = true;
            }
            case 380 -> run(mc, sp -> {
                say("the far end leads back to the gate, and it counts", sp.level().dimension() == Seireitei.LEVEL && Realms.done(sp, "seam"), sp.level().dimension().location());
                say("the first run of the day pays", sp.getInventory().contains(new ItemStack(ModItems.SOUL_CANDY.get())), "");
                running = false;
                sp.setHealth(20);
                Seam.enter(sp);
            });
            case 495 -> run(mc, sp -> { // a look behind, just before it arrives
                sp.setYRot(0);
                sp.connection.teleport(128.5 + SeamShape.bend(-14), SeamShape.floor(-14), -14, 0, -6);
            });
            case 530 -> shot(mc, "mender");
            case 560 -> shot(mc, "mender_near");
            case 672 -> run(mc, sp -> say("whoever is caught is put out, hurt but alive", sp.level().dimension() == Seireitei.LEVEL && sp.isAlive() && sp.getHealth() < sp.getMaxHealth(), sp.getHealth()));
            case 673 -> stand(mc, 46.5, 66.5, -36.5, 180, -2);
            case 700 -> run(mc, sp -> {
                var g = sp.serverLevel().getEntitiesOfClass(com.ssbleach.seireitei.Townsfolk.class, new AABB(36, 60, -52, 56, 80, -30));
                say("the gate's guard is there to talk to", !g.isEmpty() && sp.interactOn(g.get(0), InteractionHand.MAIN_HAND).consumesAction(), g.size());
            });
            case 740 -> shot(mc, "gate");
            // the way further out
            case 741 -> run(mc, sp -> {
                sp.setGameMode(GameType.SURVIVAL);
                String no = LongWatch.refuses(sp);
                Realms.mark(sp, "zero");
                PlayerSoulApi.setRank(sp, Rank.TRANSCENDENT);
                String low = LongWatch.refuses(sp);
                PlayerSoulApi.setRank(sp, Rank.SUPREME);
                say("the guard asks for Kazoe and then for Supreme", no != null && no.endsWith("zero") && low != null && low.endsWith("rank") && LongWatch.refuses(sp) == null, no + " " + low);
                say("and takes you there", LongWatch.enter(sp) && sp.level().dimension() == LongWatch.LEVEL && Realms.done(sp, "watch"), sp.position());
                sp.setGameMode(GameType.CREATIVE);
                sp.getAbilities().flying = true;
                sp.onUpdateAbilities();
            });
            default -> { }
        }
        if (running && t > 40 && t < 380) {
            run(mc, sp -> {
                if (sp.level().dimension() == Seam.LEVEL && !sp.level().getEntitiesOfClass(Mender.class, sp.getBoundingBox().inflate(260)).isEmpty()) {
                    double z = sp.getZ() - 1.3;
                    sp.connection.teleport(128.5 + SeamShape.bend(z), SeamShape.floor((int) Math.floor(z)) + 0.02, z, 180, 0);
                }
            });
        }
    }

    private static final AABB ALL = new AABB(-60, 40, -60, 60, 160, 160);

    private static void watch(Minecraft mc, int t) {
        switch (t) {
            case 0 -> run(mc, sp -> {
                var w = sp.serverLevel();
                var l = w.getEntitiesOfClass(Wakeful.class, ALL);
                say("every post has an archer", l.size() >= Watch.posts().size() - 2 && l.size() <= Watch.posts().size(), l.size() + " of " + Watch.posts().size());
                long stuck = l.stream().filter(c -> !w.noCollision(c)).peek(c -> SsBleach.LOG.info("[real] stuck {}", c.position())).count();
                say("and none of them is stuck in a wall", stuck == 0, stuck);
                long low = l.stream().filter(c -> Watch.posts().stream().noneMatch(p -> p.at().distanceTo(c.position()) < 3)).peek(c -> SsBleach.LOG.info("[real] moved {}", c.position())).count();
                say("nor has any fallen off", low == 0, low);
                long chests = Watch.chests().stream().filter(p -> w.getBlockEntity(p) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity).count();
                say("the chests are there", chests == Watch.chests().size() && chests > 2, chests);
                l.forEach(c -> c.hurt(sp.damageSources().playerAttack(sp), 100000));
                sp.setGameMode(GameType.SURVIVAL);
                sp.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, 9000, 4, false, false));
                sp.teleportTo(w, 0.5, 64, 82.5, 180, -20);
                boolean broke = sp.gameMode.destroyBlock(new BlockPos(0, 63, 82));
                say("nobody can dig here", !broke && !w.getBlockState(new BlockPos(0, 63, 82)).isAir(), "");
            });
            case 60 -> shot(mc, "light");
            case 61 -> run(mc, sp -> {
                var spots = sp.serverLevel().getEntitiesOfClass(Conjured.class, ALL, k -> k.kind() == Conjured.Kind.SPOT);
                say("the light is out looking", spots.size() == 1, spots.size());
                if (!spots.isEmpty()) {
                    Vec3 p = spots.get(0).position();
                    sp.teleportTo(sp.serverLevel(), p.x, 64, p.z, 180, -20);
                }
            });
                        case 96 -> shot(mc, "caught_in_it");
            case 170 -> {
                say("and marks whoever it lands on", marked, "");
                stand(mc, 5.5, 66, 96, 160, 4);
            }
            case 190 -> run(mc, sp -> {
                var w = sp.serverLevel();
                victim = scarecrow(sp, 0.5, 64, 94.5);
                Wakeful c = ModEntities.WAKEFUL.get().create(w);
                c.moveTo(0.5, 64, 84.5, 0, 0);
                c.setTarget(victim);
                w.addFreshEntity(c);
                mob = c;
            });
            case 530 -> run(mc, sp -> {
                say("an archer shoots both ways", DRILL.contains(Wakeful.Move.SHOT) && DRILL.contains(Wakeful.Move.FAN), DRILL);
                say("and it hurts", victim.getHealth() < 1015, victim.getHealth());
                victim.discard();
                mob.discard();
                // the bell
                sp.setGameMode(GameType.SURVIVAL);
                sp.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, 9000, 4, false, false));
                sp.teleportTo(sp.serverLevel(), 0.5, 92.2, 6.5, 0, 10);
                BlockPos bell = new BlockPos(0, 92, 9);
                sp.serverLevel().getBlockState(bell).use(sp.serverLevel(), sp, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(bell), net.minecraft.core.Direction.NORTH, bell, false));
            });
            case 600 -> shot(mc, "called");
            case 605, 700, 800 -> run(mc, sp -> {
                var l = sp.serverLevel().getEntitiesOfClass(Wakeful.class, ALL, m -> m.isAlive() && m.post() <= -10);
                say("the bell calls them", l.size() == (t == 605 ? 3 : t == 700 ? 4 : 5), l.size());
                l.forEach(c -> c.hurt(sp.damageSources().playerAttack(sp), 100000));
            });
            case 850 -> run(mc, sp -> {
                sp.teleportTo(sp.serverLevel(), 8.5, 112.1, 10.5, 140, 0);
                sp.serverLevel().getEntitiesOfClass(Wakeful.class, ALL).forEach(Mob::discard);
            });
            case 900 -> run(mc, sp -> {
                var l = sp.serverLevel().getEntitiesOfClass(Meridian.class, ALL);
                say("beat them all and she's waiting at the top", l.size() == 1, l);
                if (l.isEmpty()) {
                    return;
                }
                her = l.get(0);
                her.moveTo(0.5, 112.1, -9.5, 0, 0);
                victim = scarecrow(sp, 0.5, 112.1, 9.5);
                her.setTarget(victim);
                sp.setGameMode(GameType.CREATIVE);
                sp.getAbilities().flying = true;
                sp.onUpdateAbilities();
                sp.teleportTo(sp.serverLevel(), 8, 114, -4, 128, 4);
            });
            case 1800 -> {
                say("Meridian uses everything she has", SEEN.containsAll(EnumSet.of(Meridian.Move.VOLLEY, Meridian.Move.DRAW, Meridian.Move.LOOSE, Meridian.Move.MIRROR, Meridian.Move.SWEEP)), SEEN);
                run(mc, sp -> { // the lens between them, and she shoots
                    her.moveTo(0.5, 112.1, -10.5, 0, 0);
                    victim.moveTo(0.5, 112.1, 9.5, 180, 0);
                    her.setTarget(victim);
                    her.now(Meridian.Move.DRAW);
                });
            }
            case 1845 -> run(mc, sp -> say("her own shot comes back off the lens", her.state() == Meridian.Move.DAZZLED, her.state()));
            case 1950 -> run(mc, sp -> {
                her.setHealth(her.getMaxHealth() * 0.5f);
                her.setTarget(victim);
            });
            case 2060 -> shot(mc, "her_closed");
            case 2250 -> {
                say("she shuts her eye below half", SEEN.contains(Meridian.Move.CLOSED), SEEN);
                run(mc, sp -> {
                    say("she's still in the crown", !LongWatch.strayed(sp.serverLevel(), her.position()), her.position());
                    her.now(Meridian.Move.STALK);
                    sp.removeAllEffects();
                    sp.setGameMode(GameType.SURVIVAL);
                    her.moveTo(-8.5, 112.1, 0.5, -90, 0);
                    sp.connection.teleport(-3.5, 112.1, 0.5, 90, -4);
                    her.hurt(sp.damageSources().playerAttack(sp), 1);
                    her.invulnerableTime = 0;
                    her.hurt(sp.damageSources().playerAttack(sp), 100000);
                });
            }
            case 2285 -> shot(mc, "her_dying");
            case 2360 -> run(mc, sp -> {
                say("everyone who fought is paid", Realms.done(sp, "meridian"), "");
                say("nothing is left in the air", sp.serverLevel().getEntitiesOfClass(Conjured.class, new AABB(-30, 105, -30, 30, 150, 20)).stream().noneMatch(k -> k.isAlive()), "");
                victim.discard();
                sp.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.SLEEPLESS.get()));
                sp.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
                sp.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, ALL).forEach(net.minecraft.world.entity.Entity::discard);
                sp.setXRot(0);
                sp.setGameMode(GameType.CREATIVE);
                sp.connection.teleport(0.5, 112.1, 9.5, 180, 0);
            });
            case 2362 -> mc.options.hideGui = false;
            case 2400 -> shot(mc, "bow_hand");
            case 2401 -> mc.options.keyUse.setDown(true);
            case 2430 -> shot(mc, "bow_drawn");
            case 2431 -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            case 2445 -> shot(mc, "bow_drawn_front");
            case 2446 -> mc.options.keyUse.setDown(false);
            case 2447 -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            case 2450 -> mc.options.hideGui = true;
            case 2470 -> shot(mc, "bow_back");
            case 2471 -> run(mc, sp -> {
                sp.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.GARGANTA_KEY.get()));
                say("the key leads home", com.ssbleach.hueco.HuecoMundo.cross(sp) && sp.level().dimension() == net.minecraft.world.level.Level.OVERWORLD, sp.level().dimension().location());
                sp.server.overworld().setDayTime(1000);
            });
            case 2520 -> mc.stop();
            default -> { }
        }
        if (t > 61 && t < 170) { // walks along with the light
            run(mc, sp -> {
                marked |= sp.hasEffect(net.minecraft.world.effect.MobEffects.GLOWING);
                if (t % 5 == 0) {
                    sp.serverLevel().getEntitiesOfClass(Conjured.class, ALL, k -> k.kind() == Conjured.Kind.SPOT).stream().findFirst().ifPresent(k -> sp.connection.teleport((t / 25 & 1) == 0 ? -2.0 : 2.5, 64.02, k.getZ(), 180, -20));
                }
            });
        }
        if (t > 190 && t < 530 && mob instanceof Wakeful c) {
            run(mc, sp -> {
                var m = c.state();
                int at = m == Wakeful.Move.SHOT ? 19 : m == Wakeful.Move.FAN ? 16 : m == Wakeful.Move.SLIP ? 5 : m == Wakeful.Move.KICK ? 8 : 6;
                if (c.moveTicks() == at - 6) {
                    Vec3 d = c.getLookAngle().multiply(1, 0, 1).normalize().yRot(-0.9f).scale(3.6), eye = c.position().add(d).add(0, 0.2, 0), to = d.scale(-1);
                    sp.connection.teleport(eye.x, eye.y, eye.z, (float) Math.toDegrees(Math.atan2(-to.x, to.z)), 6);
                }
                if (c.moveTicks() >= at && c.moveTicks() < at + 3 && DRILL.add(m)) {
                    mc.execute(() -> shot(mc, "archer_" + m.name().toLowerCase()));
                }
                if (t == 430) {
                    victim.moveTo(c.getX(), c.getY(), c.getZ() + 1.6);
                }
            });
        }
        if (t > 900 && t < 2250 && her != null) {
            run(mc, sp -> {
                var m = her.state();
                SEEN.add(m);
                int at = switch (m) {
                    case VOLLEY -> 22;
                    case DRAW -> 28;
                    case LOOSE -> 3;
                    case MIRROR -> 30;
                    case SWEEP -> 50;
                    case BASH -> 10;
                    case DAZZLED -> 30;
                    case STALK -> 10;
                    default -> -1;
                };
                if (!SHOT.contains(m) && her.moveTicks() >= Math.max(1, at - 8) && her.moveTicks() < at - 3 && aim(m)) {
                    double away = m == Meridian.Move.SWEEP ? 9 : 5;
                    Vec3 d = Vec3.directionFromRotation(0, m == Meridian.Move.SWEEP ? her.getYRot() + 90 : her.getYRot()).yRot(-0.75f).scale(away), eye = her.position().add(d).add(0, 0.7, 0), to = her.position().add(0, 2, 0).subtract(eye.add(0, 1.6, 0));
                    sp.connection.teleport(eye.x, Math.max(112.1, eye.y), eye.z, (float) Math.toDegrees(Math.atan2(-to.x, to.z)), (float) -Math.toDegrees(Math.atan2(to.y, Math.hypot(to.x, to.z))));
                }
                if (at >= 0 && her.moveTicks() >= at && her.moveTicks() < at + 4 && SHOT.add(m)) {
                    mc.execute(() -> shot(mc, "her_" + m.name().toLowerCase()));
                }
            });
        }
    }
}
