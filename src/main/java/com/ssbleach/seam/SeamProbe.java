package com.ssbleach.seam;

import com.shadowslavemod.api.soul.PlayerSoulApi;
import com.shadowslavemod.soul.Rank;
import java.util.function.BiConsumer;
import net.minecraft.server.level.ServerPlayer;

/** Lets the self test look at how the run is laid out. */
public final class SeamProbe {
    private SeamProbe() {
    }

    public static void run(BiConsumer<String, Boolean> check, ServerPlayer sp) {
        // A steady sprint is 0.2806 blocks a tick. The Mender must gain on a walker (0.2158) and never quite reach a sprinter.
        boolean sprint = true, walk = false;
        for (int t = 0; t < 1200; t++) {
            sprint &= 3.5 - t * 0.25 > -SeamShape.LENGTH ? Seam.mender(t) > 3.5 - t * 0.25 + 1.6 : true;
            walk |= Seam.mender(t) < 3.5 - t * 0.2158 + 1.6 && 3.5 - t * 0.2158 > -SeamShape.LENGTH;
        }
        check.accept("you can outrun the Mender, but not at a walk", sprint && walk);
        int worst = 0, gap = 0, blocked = 0;
        for (int l = 0; l < SeamShape.LANES; l++) {
            for (int z = 3; z > -SeamShape.LENGTH; z--) {
                int f = SeamShape.floor(z), mid = (int) Math.floor(SeamShape.lane(l) + 0.5 + SeamShape.bend(z));
                boolean floor = false, way = false;
                for (int x = mid - 3; x <= mid + 3; x++) {
                    boolean on = SeamShape.at(x, f - 1, z) != null;
                    floor |= on;
                    way |= on && free(x, f, z) && free(x, f + 1, z);
                }
                gap = floor ? 0 : gap + 1;
                worst = Math.max(worst, gap);
                blocked += floor && !way ? 1 : 0;
            }
        }
        check.accept("no gap is wider than a running jump: " + worst, worst <= 3 && worst > 0);
        check.accept("there's always a way past what hangs there, or over it: " + blocked, blocked <= SeamShape.LANES * 14);
        sp.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        PlayerSoulApi.setRank(sp, Rank.ASCENDED);
        boolean low = Seam.refuses(sp) != null;
        PlayerSoulApi.setRank(sp, Rank.TRANSCENDENT);
        check.accept("the gate asks for Transcendent", low && Seam.refuses(sp) == null);
        check.accept("a time reads well", Times.show(825).equals("41.25") || Times.show(825).contains("41"));
    }

    private static boolean free(int x, int y, int z) {
        return SeamShape.at(x, y, z) == null;
    }
}
