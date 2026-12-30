package com.ssbleach.client;

import com.ssbleach.SsBleach;
import com.ssbleach.fx.Sounds;
import com.ssbleach.kin.Within;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.BossHealthOverlay;
import net.minecraft.client.gui.components.LerpingBossEvent;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;

/** What's playing. A fight has its own tune for as long as its bar is up; the town and the desert have theirs from their biomes, now and then. */
@Mod.EventBusSubscriber(modid = SsBleach.ID, value = Dist.CLIENT)
public final class Tunes {
    /** Bars that mean a fight, and what's played for each. */
    private static final Map<String, String> BARS = Map.ofEntries(Map.entry("entity.ssbleach.grand_fisher", "grand_fisher"), Map.entry("entity.ssbleach.shirotsuno", "shirotsuno"), Map.entry("entity.ssbleach.kazoe", "kazoe"), Map.entry("entity.ssbleach.meridian", "meridian"), Map.entry("entity.ssbleach.omoshi", "omoshi"), Map.entry("entity.ssbleach.toi", "toi"), Map.entry("entity.ssbleach.hitotsu", "hitotsu"), Map.entry("entity.ssbleach.kudaki", "kudaki"), Map.entry("squad.ssbleach.bar", "the_line"), Map.entry("squad.ssbleach.mark", "the_line"), Map.entry("invasion.ssbleach.bar", "the_opening"), Map.entry("invasion.ssbleach.bar.leader", "the_opening"));
    private static Playing now;
    private static String name = "";
    private static int quiet;

    private Tunes() {
    }

    /** Louder, then level, then softer, round and round until it's told to stop. */
    private static final class Playing extends AbstractTickableSoundInstance {
        private boolean leaving;
        private float at = 0.02f;

        Playing(SoundEvent s) {
            super(s, SoundSource.MUSIC, SoundInstance.createUnseededRandom());
            looping = true;
            delay = 0;
            relative = true;
            attenuation = Attenuation.NONE;
            volume = at;
        }

        @Override
        public void tick() {
            at = leaving ? at - 0.02f : Math.min(1, at + 0.05f);
            volume = Math.max(0.001f, at);
            if (at <= 0) {
                stop();
            }
        }
    }

    /** For the tests. */
    public static String playing() {
        return name;
    }

    private static String wanted(Minecraft mc) {
        Map<UUID, LerpingBossEvent> bars = ObfuscationReflectionHelper.getPrivateValue(BossHealthOverlay.class, mc.gui.getBossOverlay(), "f_93699_");
        if (bars != null) {
            for (LerpingBossEvent b : bars.values()) {
                if (b.getName().getContents() instanceof TranslatableContents t && BARS.containsKey(t.getKey())) {
                    return BARS.get(t.getKey());
                }
            }
        }
        if (mc.level.dimension() == com.ssbleach.kin.Inside.LEVEL) {
            for (var e : mc.level.entitiesForRendering()) {
                if (e instanceof Within w && w.isAlive()) {
                    return "within";
                }
            }
        }
        return "";
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (e.phase != TickEvent.Phase.END) {
            return;
        }
        if (mc.level == null || mc.player == null) {
            if (now != null) {
                mc.getSoundManager().stop(now);
                now = null;
                name = "";
            }
            return;
        }
        if (mc.isPaused() || mc.player.tickCount % 5 != 0) {
            return;
        }
        String want = wanted(mc);
        if (want.isEmpty() && !name.isEmpty() && ++quiet < 8) { // it may only be between two waves
            return;
        }
        quiet = 0;
        boolean lost = now != null && !name.isEmpty() && !mc.getSoundManager().isActive(now); // sounds were reloaded, or the slider was at nothing
        if (want.equals(name) && !lost) {
            if (!name.isEmpty()) {
                mc.getMusicManager().stopPlaying();
            }
            return;
        }
        if (now != null) {
            now.leaving = true;
            now = null;
        }
        name = want;
        if (!want.isEmpty()) {
            mc.getMusicManager().stopPlaying();
            now = new Playing(Sounds.MUSIC.get(want).get());
            mc.getSoundManager().play(now);
        }
    }
}
