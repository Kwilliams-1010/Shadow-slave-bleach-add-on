package com.ssbleach.seam;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/** Everybody's best time through the Seam. */
public final class Times extends SavedData {
    public record Best(UUID who, String name, int ticks) {
    }

    private final List<Best> all = new ArrayList<>();

    public static Times of(MinecraftServer s) {
        return s.overworld().getDataStorage().computeIfAbsent(Times::read, Times::new, "ssbleach_seam_times");
    }

    private static Times read(CompoundTag t) {
        Times out = new Times();
        for (Tag k : t.getList("best", Tag.TAG_COMPOUND)) {
            CompoundTag b = (CompoundTag) k;
            out.all.add(new Best(b.getUUID("who"), b.getString("name"), b.getInt("ticks")));
        }
        return out;
    }

    @Override
    public CompoundTag save(CompoundTag t) {
        ListTag l = new ListTag();
        for (Best b : all) {
            CompoundTag k = new CompoundTag();
            k.putUUID("who", b.who);
            k.putString("name", b.name);
            k.putInt("ticks", b.ticks);
            l.add(k);
        }
        t.put("best", l);
        return t;
    }

    /** @return true if it's their best so far */
    public boolean add(UUID who, String name, int ticks) {
        int was = best(who);
        if (was > 0 && was <= ticks) {
            return false;
        }
        all.removeIf(b -> b.who.equals(who));
        all.add(new Best(who, name, ticks));
        all.sort(Comparator.comparingInt(Best::ticks));
        setDirty();
        return true;
    }

    /** Their best in ticks, or 0. */
    public int best(UUID who) {
        return all.stream().filter(b -> b.who.equals(who)).mapToInt(Best::ticks).findFirst().orElse(0);
    }

    public List<Best> top(int n) {
        return all.subList(0, Math.min(n, all.size()));
    }

    public static String show(int ticks) {
        return String.format(java.util.Locale.ROOT, "%.2f", ticks / 20.0);
    }
}
