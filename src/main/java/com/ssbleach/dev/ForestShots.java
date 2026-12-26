package com.ssbleach.dev;

import com.shadowslavemod.api.soul.PlayerSoulApi;
import com.shadowslavemod.soul.Rank;
import com.ssbleach.SsBleach;
import com.ssbleach.forest.MenosForest;
import com.ssbleach.hollow.Hollow;
import com.ssbleach.hollow.ModEntities;
import com.ssbleach.hollow.Shirotsuno;
import com.ssbleach.hueco.HuecoMundo;
import com.ssbleach.item.ModItems;
import com.ssbleach.realm.Realms;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Down to the Forest of Menos with a real player, and pictures of what's there. Left out of the jar. */
final class ForestShots {
    private static Mob mob;

    private ForestShots() {
    }

    private static void run(Minecraft mc, Consumer<ServerPlayer> what) {
        var server = mc.getSingleplayerServer();
        PENDING.incrementAndGet();
        server.execute(() -> {
            try {
                what.accept(server.getPlayerList().getPlayers().get(0));
            } finally {
                PENDING.decrementAndGet();
            }
        });
    }

    private static void say(String what, boolean ok, Object detail) {
        SsBleach.LOG.info("[real] {} {} - {}", ok ? "PASS" : "FAIL", what, detail);
    }

    private static void shot(Minecraft mc, String n) {
        ScreenShots.shot(mc, "f_" + n);
    }

    private static void clear(ServerPlayer sp) {
        sp.serverLevel().getEntitiesOfClass(Hollow.class, sp.getBoundingBox().inflate(150)).forEach(net.minecraft.world.entity.Entity::discard);
    }

    private static Mob victim;
    private static final java.util.concurrent.atomic.AtomicInteger PENDING = new java.util.concurrent.atomic.AtomicInteger();
    private static int held, still;
    private static volatile boolean reached;

    /** Sets one against a scarecrow, in the open, with the player off to the side. */
    private static void bring(Minecraft mc, EntityType<? extends Mob> type, double far, double wide, double tall) {
        run(mc, sp -> {
            clear(sp);
            if (victim != null) {
                victim.discard();
            }
            sp.setGameMode(GameType.CREATIVE);
            sp.getAbilities().flying = true;
            sp.onUpdateAbilities();
            var w = sp.serverLevel();
            double back = tall > 8 ? 17 : tall > 4 ? 13 : 8;
            for (int n = 0; n < 900; n++) {
                double spin = n * 2.4, out = 1.5 * Math.sqrt(n), a = n * 0.7;
                int x = (int) (450 + Math.cos(spin) * out), z = (int) (450 + Math.sin(spin) * out);
                Vec3 me = MenosForest.open(w, x, z, 1.5, 3), at = MenosForest.open(w, (int) Math.floor(x + Math.cos(a) * far), (int) Math.floor(z + Math.sin(a) * far), wide, tall);
                if (me == null || at == null || !clear(sp, me.add(0, 2, 0), at.add(0, 3, 0))) {
                    continue;
                }
                Vec3 mid = me.add(at).scale(0.5), eye = mid.add(-Math.sin(a) * back, tall > 8 ? 4 : 2.2, Math.cos(a) * back);
                if (!w.noCollision(sp, sp.getBoundingBox().move(eye.subtract(sp.position()))) || !clear(sp, eye.add(0, 1.6, 0), me.add(0, 1.5, 0)) || !clear(sp, eye.add(0, 1.6, 0), at.add(0, tall * 0.8, 0)) || !clear(sp, eye.add(0, 1.6, 0), mid.add(0, 1.5, 0))) {
                    continue;
                }
                victim = EntityType.HUSK.create(w);
                victim.setNoAi(true);
                victim.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1024);
                victim.setHealth(1024);
                victim.moveTo(me.x, me.y, me.z, (float) Math.toDegrees(Math.atan2(-Math.cos(a), Math.sin(a))), 0);
                w.addFreshEntity(victim);
                sp.teleportTo(w, eye.x, eye.y, eye.z, (float) Math.toDegrees(a) + 180, tall > 8 ? -4 : 6);
                float yaw = (float) Math.toDegrees(Math.atan2(at.x - me.x, me.z - at.z));
                mob = type.create(w);
                mob.moveTo(at.x, at.y, at.z, yaw, 0);
                mob.setYHeadRot(yaw);
                mob.yBodyRot = yaw;
                mob.setTarget(victim);
                w.addFreshEntity(mob);
                return;
            }
            say("found room for one", false, type);
        });
    }

    private static boolean clear(ServerPlayer sp, Vec3 a, Vec3 b) {
        return sp.serverLevel().clip(new net.minecraft.world.level.ClipContext(a, b, net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, sp)).getType() == net.minecraft.world.phys.HitResult.Type.MISS;
    }

    static void tick(Minecraft mc, int t) {
        t -= held;
        // The server does the slow things: wait for it.
        if (PENDING.get() > 0 || t == 175 && mc.level.dimension() != MenosForest.LEVEL && still++ < 900 || t == 2375 && mc.level.dimension() != HuecoMundo.LEVEL && still++ < 1800) {
            held++;
            return;
        }
        if (t > 90 && t < 175) {
            run(mc, ForestShots::clear); // a hit would close the way
        }
        if (t > 850 && t < 999 && !reached && mob instanceof com.ssbleach.hollow.MenosGrande) {
            run(mc, sp -> {
                var m = (com.ssbleach.hollow.MenosGrande) mob;
                if (reached || m.state() != com.ssbleach.hollow.MenosGrande.Move.SPENT || m.moveTicks() < 24) {
                    return;
                }
                reached = true;
                float was = mob.getHealth();
                var weak = sp.serverLevel().getEntitiesOfClass(com.ssbleach.fx.Conjured.class, mob.getBoundingBox().inflate(9), e -> e.kind() == com.ssbleach.fx.Conjured.Kind.WEAK);
                say("its mask hangs low enough to reach", weak.size() == 1 && weak.get(0).getY() - mob.getY() < 2.4, weak.isEmpty() ? "none" : weak.get(0).getY() - mob.getY());
                weak.forEach(sp::attack);
                say("a sword to the mask hurts it", mob.getHealth() < was, was + " -> " + mob.getHealth());
                mc.execute(() -> shot(mc, "menos_spent"));
            });
        }
        if (t == 999 && !reached) {
            say("it bent down at all", false, "");
        }
        switch (t) {
            case 40 -> run(mc, sp -> {
                sp.server.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, sp.server);
                sp.removeAllEffects();
                sp.setGameMode(GameType.SURVIVAL);
                sp.setHealth(sp.getMaxHealth());
                Realms.kept(sp).remove("ssbleach");
                if (sp.level().dimension() != Level.OVERWORLD) {
                    Realms.goHome(sp);
                }
                PlayerSoulApi.setRank(sp, Rank.ASCENDED);
                HuecoMundo.cross(sp);
            });
            case 41 -> mc.options.renderDistance().set(9);
            case 89 -> mc.setScreen(null);
            case 90 -> run(mc, sp -> {
                clear(sp);
                sp.setShiftKeyDown(true);
                say("the desert is reached", sp.level().dimension() == HuecoMundo.LEVEL, sp.level().dimension().location());
                say("the sand is shut until Grand Fisher falls", "item.ssbleach.garganta_key.sealed".equals(HuecoMundo.refuses(sp)), HuecoMundo.refuses(sp));
                Realms.mark(sp, "fisher");
                PlayerSoulApi.setRank(sp, Rank.AWAKENED);
                say("and for anyone below Ascended", "item.ssbleach.garganta_key.ascended".equals(HuecoMundo.refuses(sp)), HuecoMundo.refuses(sp));
                PlayerSoulApi.setRank(sp, Rank.ASCENDED);
                sp.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.GARGANTA_KEY.get()));
                sp.getCooldowns().removeCooldown(ModItems.GARGANTA_KEY.get());
            });
            case 100 -> {
                mc.setScreen(null);
                mc.options.keyShift.setDown(true);
            }
            case 110 -> mc.options.keyUse.setDown(true);
            case 175 -> {
                mc.options.keyUse.setDown(false);
                mc.options.keyShift.setDown(false);
                run(mc, sp -> {
                    say("sneaking with the key leads down", sp.level().dimension() == MenosForest.LEVEL, sp.level().dimension().location() + " " + sp.position());
                    say("onto open ground", sp.serverLevel().noCollision(sp), sp.serverLevel().getBlockState(sp.getOnPos()));
                    say("rank kept", PlayerSoulApi.rank(sp) == Rank.ASCENDED, PlayerSoulApi.rank(sp));
                });
            }
            case 176 -> mc.setScreen(null);
            case 180 -> run(mc, sp -> {
                for (var where : java.util.List.of(HuecoMundo.LEVEL, MenosForest.LEVEL)) {
                    long from = System.nanoTime();
                    for (int i = 0; i < 49; i++) {
                        sp.server.getLevel(where).getChunk(300 + i % 7, 300 + i / 7);
                    }
                    SsBleach.LOG.info("[real] time for 49 chunks of {}: {} ms", where.location(), (System.nanoTime() - from) / 1000000);
                }
            });
            case 300 -> {
                mc.options.hideGui = true;
                mc.options.fov().set(75);
                shot(mc, "arrive");
                run(mc, sp -> {
                    sp.setGameMode(GameType.CREATIVE);
                    sp.getAbilities().flying = true;
                    sp.onUpdateAbilities();
                    sp.teleportTo(sp.serverLevel(), sp.getX(), sp.getY() + 16, sp.getZ(), 40, 8);
                });
            }
            case 420 -> shot(mc, "above");
            case 421 -> run(mc, sp -> sp.teleportTo(sp.serverLevel(), sp.getX(), sp.getY() - 14, sp.getZ(), 130, -38));
            case 470 -> shot(mc, "up");
            case 471 -> run(mc, sp -> {
                // Closest trunk, from close up.
                for (int r = 2; r < 30; r++) {
                    for (int i = 0; i < 40; i++) {
                        double a = i * Math.PI / 20;
                        var p = net.minecraft.core.BlockPos.containing(sp.getX() + Math.cos(a) * r, sp.getY(), sp.getZ() + Math.sin(a) * r);
                        if (sp.serverLevel().getBlockState(p).is(com.ssbleach.hueco.ModBlocks.MENOS_TRUNK.get())) {
                            double yaw = Math.toDegrees(Math.atan2(-Math.cos(a), Math.sin(a)));
                            sp.teleportTo(sp.serverLevel(), sp.getX() + Math.cos(a) * (r - 5), com.ssbleach.dev.ForestShots.floor(sp, sp.getX() + Math.cos(a) * (r - 5), sp.getZ() + Math.sin(a) * (r - 5)), sp.getZ() + Math.sin(a) * (r - 5), (float) yaw, 14);
                            return;
                        }
                    }
                }
            });
            case 510 -> shot(mc, "trunk");
            case 520 -> run(mc, sp -> {
                var chest = net.minecraft.core.BlockPos.findClosestMatch(sp.blockPosition(), 1, 1, p -> false);
                int camps = 0;
                Vec3 first = null;
                for (int x = -4; x <= 4; x++) {
                    for (int z = -4; z <= 4; z++) {
                        for (var e : sp.serverLevel().getChunk((sp.getBlockX() >> 4) + x, (sp.getBlockZ() >> 4) + z).getBlockEntities().keySet()) {
                            camps++;
                            first = first == null ? Vec3.atCenterOf(e) : first;
                        }
                    }
                }
                say("camps are out there", camps > 0, camps + " near here");
                if (first != null) {
                    sp.teleportTo(sp.serverLevel(), first.x + 4, first.y + 3, first.z + 4, 135, 26);
                }
            });
            case 640 -> shot(mc, "camp");
            case 641 -> {
                shot(mc, "camp2");
            }
            case 780 -> bring(mc, ModEntities.MENOS_GRANDE.get(), 17, 5, 11.5);
            case 800 -> shot(mc, "menos");
            case 880 -> shot(mc, "menos_gather");
            case 905 -> shot(mc, "menos_cero");
            case 1000 -> bring(mc, ModEntities.ADJUCHAS.get(), 11, 3, 3);
            case 1020 -> shot(mc, "adjuchas");
            case 1071 -> shot(mc, "adjuchas_bolt");
            case 1100 -> shot(mc, "adjuchas2");
            case 1120 -> bring(mc, ModEntities.SHIROTSUNO.get(), 14, 5, 5);
            case 1140 -> shot(mc, "king");
            case 1200 -> shot(mc, "king2");
            case 1230 -> shot(mc, "king3");
            case 1260 -> {
                bring(mc, ModEntities.SHIROTSUNO.get(), 14, 5, 5);
                run(mc, sp -> mob.setHealth(260));
            }
            case 1290 -> shot(mc, "king_split");
            case 1345 -> shot(mc, "king_cero");
            case 1378 -> mc.level.entitiesForRendering().forEach(e -> {
                if (e instanceof Shirotsuno s) {
                    say("the client sees his hide split", s.isAngry(), s.state());
                }
            });
            case 1380 -> shot(mc, "king_angry");
            case 1384 -> run(mc, sp -> {
                sp.getInventory().clearContent();
                mob.hurt(sp.damageSources().playerAttack(sp), 1);
                mob.hurt(sp.damageSources().genericKill(), 100000);
            });
            case 1420 -> shot(mc, "king_dying");
            case 1470 -> run(mc, sp -> {
                say("the king is dead and it's remembered", Realms.done(sp, "king"), "");
                say("his blade is a Memory now", com.shadowslavemod.soul.SoulDataHelper.get(sp).orElseThrow().ownedMemory(MenosForest.BLADE) != null, sp.getInventory().items.stream().filter(i -> !i.isEmpty()).toList());
                sp.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.SHIROTSUNO_BLADE.get()));
                clear(sp);
            });
            case 1485 -> mc.options.hideGui = false;
            case 1500 -> shot(mc, "blade");
            case 1501 -> run(mc, sp -> {
                sp.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.GARGANTA_KEY.get()));
                sp.getCooldowns().removeCooldown(ModItems.GARGANTA_KEY.get());
                sp.server.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(true, sp.server);
                sp.setGameMode(GameType.CREATIVE);
            });
            case 2300 -> run(mc, sp -> {
                var wild = sp.serverLevel().getEntitiesOfClass(Hollow.class, sp.getBoundingBox().inflate(130));
                java.util.Map<String, Integer> kinds = new java.util.TreeMap<>();
                wild.forEach(h -> kinds.merge(h.getType().toShortString(), 1, Integer::sum));
                say("Hollows come by themselves", kinds.size() >= 3 && wild.size() < 70, kinds);
                wild.forEach(net.minecraft.world.entity.Entity::discard);
                sp.server.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, sp.server);
            });
            case 2310 -> mc.options.keyUse.setDown(true);
            case 2375 -> {
                mc.options.keyUse.setDown(false);
                run(mc, sp -> say("the key leads back up to the desert", sp.level().dimension() == HuecoMundo.LEVEL, sp.level().dimension().location() + " " + sp.position()));
            }
            case 2390 -> mc.stop();
            default -> { }
        }
    }

    static double floor(ServerPlayer sp, double x, double z) {
        for (int y = 5; y < 60; y++) {
            if (sp.serverLevel().getBlockState(net.minecraft.core.BlockPos.containing(x, y, z)).isAir()) {
                return y;
            }
        }
        return sp.getY();
    }
}
