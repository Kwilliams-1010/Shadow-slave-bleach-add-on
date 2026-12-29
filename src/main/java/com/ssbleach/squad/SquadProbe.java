package com.ssbleach.squad;

import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;

/** Lets the tests look inside. Left out of the jar. */
public final class SquadProbe {
    public static CompoundTag tag(ServerPlayer sp) { return Squads.tag(sp); }
    public static void join(ServerPlayer sp, Squad q) { Squads.join(sp, q); }
    public static void leave(ServerPlayer sp) { Squads.leave(sp); }
    public static void honour(ServerPlayer sp, int by) { Squads.honour(sp, by); }
    public static boolean call(ServerPlayer sp) { return Squads.call(sp); }
    public static int mates(ServerPlayer sp) { return Squads.mates(sp); }
    public static boolean active(ServerPlayer sp) { return Missions.active(sp); }
    public static CompoundTag current(ServerPlayer sp) { return Missions.current(sp); }
    public static List<CompoundTag> offers(ServerPlayer sp) { return Missions.offers(sp); }
    public static int pays(CompoundTag m) { return Missions.honour(m); }
    public static CompoundTag make(String kind, int tier, ServerPlayer sp) { return Missions.make(kind, tier, sp.getRandom()); }
    public static void set(ServerPlayer sp, CompoundTag m) { Squads.tag(sp).put("mission", m); }
    public static void exam(ServerPlayer sp) { Missions.exam(sp); }
    public static void drop(ServerPlayer sp) { Missions.drop(sp); }
    public static boolean fighting(ServerPlayer sp) { return Missions.fight(sp) != null; }
    public static List<Mob> foes(ServerPlayer sp) { return Missions.fight(sp) == null ? List.of() : List.copyOf(Missions.fight(sp).foes); }
    public static int leaders(ServerPlayer sp) { return Missions.fight(sp) == null ? 0 : (int) Missions.fight(sp).leaders.stream().filter(Mob::isAlive).count(); }
    public static Comrade person(ServerPlayer sp) { return Missions.fight(sp) == null ? null : Missions.fight(sp).person; }
    public static int wave(ServerPlayer sp) { return Missions.fight(sp) == null ? -1 : Missions.fight(sp).wave; }
    public static int bar(ServerPlayer sp) { return Missions.fight(sp) == null ? -1 : Missions.fight(sp).bar.getPlayers().size(); }

    private SquadProbe() {
    }
}
