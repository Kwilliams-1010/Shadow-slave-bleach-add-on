package com.ssbleach.zanpakuto;

import com.ssbleach.SsBleach;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/** Whose blade is whose, saved with the world. The serial goes up each time a blade is called back, so only the newest copy is real. */
public final class ZanpakutoStore extends SavedData {
    private record Owned(Zanpakuto blade, int serial) {
    }

    private final Map<UUID, Owned> blades = new HashMap<>();
    private final Set<String> names = new HashSet<>();

    public static ZanpakutoStore get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(ZanpakutoStore::load, ZanpakutoStore::new, "ssbleach_zanpakuto");
    }

    public Optional<Zanpakuto> of(UUID owner) {
        return Optional.ofNullable(blades.get(owner)).map(Owned::blade);
    }

    public int serial(UUID owner) {
        Owned o = blades.get(owner);
        return o == null ? -1 : o.serial;
    }

    public boolean nameTaken(String name) {
        return names.contains(name);
    }

    void put(UUID owner, Zanpakuto blade) {
        remove(owner);
        blades.put(owner, new Owned(blade, new java.util.Random().nextInt(1 << 20)));
        names.add(blade.name());
        setDirty();
    }

    /** The same blade, changed by a smith. */
    void change(UUID owner, Zanpakuto blade) {
        blades.computeIfPresent(owner, (k, o) -> new Owned(blade, o.serial));
        setDirty();
    }

    void nextSerial(UUID owner) {
        blades.computeIfPresent(owner, (k, o) -> new Owned(o.blade, o.serial + 1));
        setDirty();
    }

    boolean remove(UUID owner) {
        Owned o = blades.remove(owner);
        if (o == null) {
            return false;
        }
        names.remove(o.blade.name());
        setDirty();
        return true;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        CompoundTag all = new CompoundTag();
        blades.forEach((id, o) -> {
            CompoundTag t = ZanpakutoItem.write(o.blade);
            t.putInt("serial", o.serial);
            all.put(id.toString(), t);
        });
        tag.put("blades", all);
        return tag;
    }

    static ZanpakutoStore load(CompoundTag tag) {
        ZanpakutoStore s = new ZanpakutoStore();
        CompoundTag all = tag.getCompound("blades");
        for (String key : all.getAllKeys()) {
            CompoundTag t = all.getCompound(key);
            Zanpakuto z = ZanpakutoItem.read(t);
            if (z == null) {
                SsBleach.LOG.error("The zanpakuto saved for {} can't be read", key);
                continue;
            }
            s.blades.put(UUID.fromString(key), new Owned(z, t.getInt("serial")));
            s.names.add(z.name());
        }
        return s;
    }
}
