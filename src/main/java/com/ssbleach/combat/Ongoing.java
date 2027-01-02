package com.ssbleach.combat;

import com.ssbleach.SsBleach;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntPredicate;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Powers that keep going after they've been used. Each stops when it says so, or when its owner dies, leaves or changes world. */
@Mod.EventBusSubscriber(modid = SsBleach.ID)
public final class Ongoing {
    private static final class Work {
        final ServerPlayer owner;
        final Level level;
        final String name;
        final IntPredicate tick;
        final Runnable end;
        int age;

        Work(ServerPlayer owner, String name, IntPredicate tick, Runnable end) {
            this.owner = owner;
            this.level = owner.level();
            this.name = name;
            this.tick = tick;
            this.end = end;
        }

        boolean go() {
            if (owner.isRemoved() || !owner.isAlive() || owner.level() != level) {
                return false;
            }
            try {
                return tick.test(age++);
            } catch (RuntimeException e) { // one move going wrong shouldn't take the whole server with it
                SsBleach.LOG.error("{} stopped early", name, e);
                return false;
            }
        }
    }

    private static final List<Work> ALL = new ArrayList<>();

    private Ongoing() {
    }

    /**
     * @param tick is given the ticks since it began; false ends it
     * @param end  always runs, however it stops
     */
    public static void start(ServerPlayer owner, String name, IntPredicate tick, Runnable end) {
        ALL.add(new Work(owner, name, tick, end));
    }

    public static boolean running(ServerPlayer owner, String name) {
        return ALL.stream().anyMatch(w -> w.owner == owner && w.name.equals(name));
    }

    public static void stop(ServerPlayer owner, String name) {
        for (Work w : List.copyOf(ALL)) {
            if (w.owner == owner && (name == null || w.name.equals(name)) && ALL.remove(w)) {
                w.end.run();
            }
        }
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent e) {
        if (e.phase == TickEvent.Phase.END && !ALL.isEmpty()) {
            for (Work w : List.copyOf(ALL)) {
                if (ALL.contains(w) && !w.go() && ALL.remove(w)) {
                    w.end.run();
                }
            }
        }
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent e) {
        ALL.clear();
    }
}
