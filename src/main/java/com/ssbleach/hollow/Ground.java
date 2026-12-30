package com.ssbleach.hollow;

import com.ssbleach.fx.Conjured;
import com.ssbleach.fx.Sounds;
import com.ssbleach.zanpakuto.Arts;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** What a fighter has coming up out of the floor: places that are shown before they land, and rings to jump. */
final class Ground {
    private record Spot(Vec3 at, double r, int shows, int lands, float share, int art, boolean[] shown) {
    }

    private record Ring(Vec3 at, int from, double speed, double far, float share, Conjured seen, Set<UUID> hit) {
    }

    private final Fighter who;
    private final int color, light;
    private final List<Spot> spots = new ArrayList<>();
    private final List<Ring> rings = new ArrayList<>();

    Ground(Fighter who, int color, int light) {
        this.who = who;
        this.color = color;
        this.light = light;
    }

    static int art(String name) {
        return List.of(Conjured.ARTS).indexOf(name);
    }

    /** @param in ticks until it shows, and then how long until it lands */
    void spot(Vec3 at, double r, int in, int tell, float share, int art) {
        spots.add(new Spot(Arts.floor((ServerLevel) who.level(), at.add(0, 1.5, 0), 9), r, who.tickCount + in, who.tickCount + in + tell, share, art, new boolean[1]));
    }

    void ring(Vec3 at, double speed, double far, float share) {
        Conjured c = Conjured.make((ServerLevel) who.level(), Conjured.Kind.TREMOR, at.add(0, 0.06, 0), 0, null, (int) (far / speed) + 2, 1, null).painted(color, light, 2);
        rings.add(new Ring(at, who.tickCount, speed, far, share, c, new HashSet<>()));
    }

    boolean quiet() {
        return spots.isEmpty() && rings.isEmpty();
    }

    void tick() {
        ServerLevel w = (ServerLevel) who.level();
        for (Spot s : List.copyOf(spots)) {
            if (!s.shown[0] && who.tickCount >= s.shows) {
                s.shown[0] = true;
                Conjured.make(w, Conjured.Kind.MARK, s.at.add(0, 0.05, 0), 0, null, s.lands - s.shows, (float) s.r, null).painted(color, light, 0);
            }
            if (who.tickCount >= s.lands) {
                spots.remove(s);
                Conjured.make(w, Conjured.Kind.ART, s.at, w.random.nextFloat() * 360, null, 18, (float) s.r * 0.5f, null).art(s.art, Conjured.RISE, color, light);
                if (w.random.nextInt(3) == 0 || s.r > 3) {
                    w.playSound(null, s.at.x, s.at.y, s.at.z, Sounds.BLAST.get(), SoundSource.HOSTILE, 0.8f, Sounds.near(1.2f));
                }
                who.near(s.at, s.r).stream().filter(e -> Math.abs(e.getY() - s.at.y) < 3.2).forEach(e -> who.strike(e, s.share, 0.3, 0.45));
            }
        }
        for (Ring k : List.copyOf(rings)) {
            double r = 1.5 + (who.tickCount - k.from) * k.speed;
            if (r > k.far || k.seen.isRemoved()) {
                rings.remove(k);
                continue;
            }
            k.seen.setTall((float) r);
            for (LivingEntity e : who.near(k.at, r + 1)) {
                double far = e.position().subtract(k.at).horizontalDistance();
                if (Math.abs(far - r) < 0.75 && e.getY() < k.at.y + 0.45 && k.hit.add(e.getUUID())) {
                    who.strike(e, k.share, 0.6, 0.45);
                }
            }
        }
    }

    void clear() {
        spots.clear();
        rings.forEach(r -> r.seen.discard());
        rings.clear();
    }
}
