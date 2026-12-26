package com.ssbleach.combat;

import com.shadowslavemod.api.ability.AbilityHelpers;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.npc.Npc;
import net.minecraft.world.phys.Vec3;

/** Who a power may hurt. Shadow Slave counts nearly everything alive, which would have the powers cutting down villagers and pets. */
public final class Foes {
    private Foes() {
    }

    public static boolean is(ServerPlayer sp, LivingEntity e) {
        if (!AbilityHelpers.isEnemy(sp, e) || e instanceof Npc) {
            return false;
        }
        if (e instanceof OwnableEntity pet && sp.getUUID().equals(pet.getOwnerUUID())) {
            return false;
        }
        return !(e instanceof Animal) || ((Mob) e).getTarget() != null;
    }

    public static List<LivingEntity> around(ServerPlayer sp, Vec3 at, double r) {
        return AbilityHelpers.enemiesAround(sp, at, r).stream().filter(e -> is(sp, e)).toList();
    }
}
