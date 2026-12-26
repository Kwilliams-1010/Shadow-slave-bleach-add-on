package com.ssbleach.combat;

import com.ssbleach.SsBleach;
import java.util.ArrayList;
import java.util.List;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Moves every flying slash, once a server tick. */
@Mod.EventBusSubscriber(modid = SsBleach.ID)
public final class SlashWaves {
    private static final List<SlashWave> FLYING = new ArrayList<>();

    private SlashWaves() {
    }

    public static void launch(SlashWave wave) {
        FLYING.add(wave);
    }

    public static int flying() {
        return FLYING.size();
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent e) {
        if (e.phase == TickEvent.Phase.END && !FLYING.isEmpty()) {
            // A copy: a kill can set off something that launches another wave.
            for (SlashWave w : List.copyOf(FLYING)) {
                if (!w.tick()) {
                    FLYING.remove(w);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent e) {
        FLYING.clear();
    }
}
