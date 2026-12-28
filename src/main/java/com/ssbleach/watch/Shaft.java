package com.ssbleach.watch;

import com.ssbleach.fx.Conjured;
import com.ssbleach.fx.Spark;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** An arrow made of light. It flies straight. */
public final class Shaft {
    private Shaft() {
    }

    /**
     * @param speed  blocks a tick
     * @param through true if it carries on through whoever it hits
     * @param foe    who it can hit
     */
    public static Conjured loose(ServerLevel sl, LivingEntity owner, Vec3 from, Vec3 dir, double speed, float damage, int color, boolean through, Predicate<LivingEntity> foe) {
        return loose(sl, owner, from, dir, speed, damage, color, through, foe, e -> { });
    }

    /** @param then what happens to whoever it hits, after it hits them */
    public static Conjured loose(ServerLevel sl, LivingEntity owner, Vec3 from, Vec3 dir, double speed, float damage, int color, boolean through, Predicate<LivingEntity> foe, java.util.function.Consumer<LivingEntity> then) {
        Set<UUID> hit = new HashSet<>();
        Conjured c = Conjured.make(sl, Conjured.Kind.SHAFT, from, 0, null, (int) (56 / speed) + 6, through ? 0.16f : 0.1f, k -> {
            Vec3 at = k.position(), to = at.add(dir.scale(speed));
            HitResult wall = sl.clip(new ClipContext(at, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, k));
            Vec3 end = wall.getLocation();
            for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, new AABB(at, end).inflate(0.8), x -> x != owner && x.isAlive() && foe.test(x) && !hit.contains(x.getUUID()))) {
                AABB box = e.getBoundingBox().inflate(0.3);
                if (box.contains(at) || box.clip(at, end).isPresent()) {
                    hit.add(e.getUUID());
                    com.ssbleach.hollow.Study.as(com.ssbleach.hollow.Study.Way.SHOTS, () -> e.hurt(owner instanceof net.minecraft.world.entity.player.Player p ? sl.damageSources().playerAttack(p) : sl.damageSources().mobProjectile(k, owner), damage));
                    then.accept(e);
                    Vec3 p = e.getBoundingBox().getCenter();
                    sl.sendParticles(Spark.glow(color, 1.8f), p.x, p.y, p.z, 8, 0.2, 0.3, 0.2, 0.06);
                    if (!through) {
                        return false;
                    }
                }
            }
            if (wall.getType() != HitResult.Type.MISS) {
                sl.sendParticles(Spark.glow(color, 1.5f), end.x, end.y, end.z, 7, 0.1, 0.1, 0.1, 0.06);
                return false;
            }
            k.setDeltaMovement(dir.scale(speed));
            return true;
        }).painted(color, 0xFFFFFF, 0);
        c.point(dir, through ? 3.2f : 2);
        return c;
    }
}
