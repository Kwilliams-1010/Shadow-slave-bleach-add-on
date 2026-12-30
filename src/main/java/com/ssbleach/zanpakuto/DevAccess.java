package com.ssbleach.zanpakuto;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;

/** Lets the self test reach this package. Left out of the finished jar. */
public final class DevAccess {
    public static Zanpakuto mine(ServerPlayer sp) {
        return ZanpakutoStore.get(sp.server).of(sp.getUUID()).orElse(null);
    }

    public static Zanpakuto saveAndLoad(ServerPlayer sp) {
        return ZanpakutoStore.load(ZanpakutoStore.get(sp.server).save(new CompoundTag())).of(sp.getUUID()).orElseThrow();
    }

    public static List<Zanpakuto> oneOfEach() {
        List<Zanpakuto> out = new ArrayList<>();
        for (Style s : Style.values()) {
            for (Element e : Element.values()) {
                out.add(new Zanpakuto("Test", "Test", "Test", e, s, Trait.HEAVY, e.color, 0, 0, 0));
            }
        }
        return out;
    }

    public static boolean use(ServerPlayer sp) {
        if (!Release.inShikai(sp) && !Release.inBankai(sp)) {
            com.shadowslavemod.api.soul.PlayerSoulApi.setCooldown(sp, Release.OPEN, 0);
            if (!Release.toggle(sp) || Scenes.in(sp)) {
                return Scenes.in(sp);
            }
        }
        return Release.shikai(sp, ZanpakutoItem.of(sp.getMainHandItem()));
    }

    public static boolean toggle(ServerPlayer sp) {
        com.shadowslavemod.api.soul.PlayerSoulApi.setCooldown(sp, Release.OPEN, 0);
        return Release.toggle(sp);
    }

    public static boolean guarding(ServerPlayer sp) {
        return Moves.guarding(sp);
    }

    public static void restMoves(ServerPlayer sp) {
        for (int s = 0; s < 3; s++) {
            for (var m : Moves.set(s)) {
                com.shadowslavemod.api.soul.PlayerSoulApi.setCooldown(sp, m.where(), 0);
            }
        }
    }

    public static boolean enter(ServerPlayer sp, net.minecraft.world.entity.Mob m) {
        return Scenes.enter(sp, m, true);
    }

    /** An ordinary one whose Bankai is of this kind. */
    public static net.minecraft.world.item.ItemStack bladeFor(ServerPlayer sp, Element e, Manifest want) {
        java.util.Random r = new java.util.Random(e.ordinal() * 8L + want.ordinal());
        Zanpakuto z;
        do {
            byte[] a = new byte[Quiz.QUESTIONS];
            for (int k = 0; k < a.length; k++) {
                a[k] = (byte) r.nextInt(Quiz.ANSWERS);
            }
            long s = r.nextLong();
            z = Zanpakuto.forge(a, s, n -> r.nextInt(3) > 0);
        } while (z.element() != e || Manifest.of(z) != want || Rarity.of(z) != Rarity.STEADY);
        ZanpakutoStore store = ZanpakutoStore.get(sp.server);
        store.put(sp.getUUID(), z);
        return ZanpakutoItem.create(z, sp, store.serial(sp.getUUID()));
    }

    /** Blades as the quiz would make them. */
    public static List<net.minecraft.world.item.ItemStack> made(int count) {
        java.util.Random r = new java.util.Random(11);
        List<Zanpakuto> out = new ArrayList<>();
        java.util.Set<String> names = new java.util.HashSet<>();
        for (int i = 0; i < count; i++) {
            byte[] a = new byte[Quiz.QUESTIONS];
            Zanpakuto z;
            do {
                for (int k = 0; k < a.length; k++) {
                    a[k] = (byte) r.nextInt(Quiz.ANSWERS);
                }
                z = Zanpakuto.forge(a, r.nextLong(), names::contains);
            } while (z.element().ordinal() != i % 8);
            names.add(z.name());
            out.add(z);
        }
        return stacks(out);
    }

    public static List<net.minecraft.world.item.ItemStack> stacks() {
        return stacks(oneOfEach());
    }

    private static List<net.minecraft.world.item.ItemStack> stacks(List<Zanpakuto> all) {
        return all.stream().map(z -> {
            net.minecraft.world.item.ItemStack s = new net.minecraft.world.item.ItemStack(com.ssbleach.item.ModItems.ZANPAKUTO.get());
            s.getOrCreateTag().put("zanpakuto", ZanpakutoItem.write(z));
            s.getTag().putString("owner_name", "Tester");
            return s;
        }).toList();
    }

    /** A blade the store knows, so it doesn't fade out of the hand. */
    public static net.minecraft.world.item.ItemStack realBlade(ServerPlayer sp) {
        ZanpakutoStore store = ZanpakutoStore.get(sp.server);
        store.put(sp.getUUID(), oneOfEach().get(1));
        return ZanpakutoItem.create(oneOfEach().get(1), sp, store.serial(sp.getUUID()));
    }

    /** A blade of a certain kind, that the store knows. */
    public static net.minecraft.world.item.ItemStack bladeOf(ServerPlayer sp, Element e, Style style, int arm) {
        java.util.Random r = new java.util.Random(e.ordinal() * 31L + style.ordinal());
        Zanpakuto z;
        do {
            byte[] a = new byte[Quiz.QUESTIONS];
            for (int k = 0; k < a.length; k++) {
                a[k] = (byte) r.nextInt(Quiz.ANSWERS);
            }
            z = Zanpakuto.forge(a, r.nextLong(), n -> false);
        } while (z.element() != e || z.style() != style || Design.of(z).arm() != arm);
        ZanpakutoStore store = ZanpakutoStore.get(sp.server);
        store.put(sp.getUUID(), z);
        return ZanpakutoItem.create(z, sp, store.serial(sp.getUUID()));
    }

    /** As if it had just been released, or for as long as a test wants. */
    public static void release(ServerPlayer sp, int out) {
        long now = sp.server.overworld().getGameTime();
        var t = com.shadowslavemod.api.soul.PlayerSoulApi.addonData(sp, com.ssbleach.SsBleach.ID);
        t.putLong("own_shikai_until", out == 1 ? now + 2000 : 0);
        t.putLong("own_bankai_until", out == 2 ? now + 2000 : 0);
        if (ZanpakutoItem.ownedBy(sp.getMainHandItem(), sp)) {
            ZanpakutoItem.show(sp, sp.getMainHandItem());
        }
    }

    public static int released(net.minecraft.world.item.ItemStack s) {
        return ZanpakutoItem.released(s);
    }

    public static boolean shikai(ServerPlayer sp, Zanpakuto z) {
        return Release.shikai(sp, z);
    }

    public static boolean bankai(ServerPlayer sp, Zanpakuto z) {
        return Release.bankai(sp, z);
    }

    public static void scenes(boolean on) {
        Scenes.DEV = on;
    }

    public static void sceneTick(ServerPlayer sp) {
        Scenes.tick(sp);
    }

    public static net.minecraft.network.chat.Component showScene(ServerPlayer sp) {
        return Scenes.show(sp);
    }

    /** One like this whose name happens to make it that rare. */
    public static net.minecraft.world.item.ItemStack rareBlade(ServerPlayer sp, Element e, Style style, Rarity want, long seed) {
        java.util.Random r = new java.util.Random(seed);
        Zanpakuto z;
        do {
            byte[] a = new byte[Quiz.QUESTIONS];
            for (int k = 0; k < a.length; k++) {
                a[k] = (byte) r.nextInt(Quiz.ANSWERS);
            }
            long s = r.nextLong();
            z = Zanpakuto.forge(a, s, n -> r.nextInt(3) > 0);
        } while (z.element() != e || z.style() != style || Rarity.of(z) != want);
        ZanpakutoStore store = ZanpakutoStore.get(sp.server);
        store.put(sp.getUUID(), z);
        return ZanpakutoItem.create(z, sp, store.serial(sp.getUUID()));
    }

    public static boolean scene(ServerPlayer sp, String aspect) {
        Scenes.aspect(sp, aspect);
        return Scenes.in(sp);
    }

    public static Zanpakuto of(net.minecraft.world.item.ItemStack s) {
        return ZanpakutoItem.of(s);
    }

    public static void aceRested(ServerPlayer sp) {
        com.shadowslavemod.api.soul.PlayerSoulApi.setCooldown(sp, Ace.ACE, 0);
    }

    public static boolean manifests(ServerPlayer sp) {
        return com.ssbleach.combat.Ongoing.running(sp, Manifest.WORK);
    }

    private DevAccess() {
    }

    public static boolean shoot(ServerPlayer sp, net.minecraft.world.item.ItemStack s, int drawn) {
        return ZanpakutoItem.shoot(sp, s, ZanpakutoItem.of(s), drawn);
    }

    public static boolean last(ServerPlayer sp) {
        com.shadowslavemod.api.soul.PlayerSoulApi.addonData(sp, com.ssbleach.SsBleach.ID).putLong("own_bankai_from", 0);
        return Release.inBankai(sp) && Moves.use(sp, 4);
    }

    public static void restBankai(ServerPlayer sp) {
        com.shadowslavemod.api.soul.PlayerSoulApi.setCooldown(sp, com.ssbleach.SsBleach.id("own_bankai"), 0);
    }

    public static void restArts(ServerPlayer sp) {
        for (var id : new net.minecraft.resources.ResourceLocation[] {Arts.ART, Arts.WEAPON, Arts.LAST}) {
            com.shadowslavemod.api.soul.PlayerSoulApi.setCooldown(sp, id, 0);
        }
    }

    public static void fourth(ServerPlayer sp, net.minecraft.world.entity.LivingEntity e) {
        Arts.fourth(sp, e, ZanpakutoItem.of(sp.getMainHandItem()), Release.power(sp));
    }

    public static boolean gated(ServerPlayer sp) {
        return Arts.gated(sp);
    }

    public static int form(net.minecraft.world.item.ItemStack s) {
        return ZanpakutoItem.form(s);
    }

    // ---- clashes

    public static boolean clash(ServerPlayer a, ServerPlayer b) {
        return Clash.meet(a, b);
    }

    public static boolean clash(ServerPlayer a, com.ssbleach.hollow.Meridian m) {
        return Clash.meet(a, m);
    }

    public static void clashNow(ServerPlayer sp) {
        Clash.rest(sp);
    }

    public static int clashState(ServerPlayer sp) {
        return Clash.state(sp);
    }

    public static boolean clashNote(ServerPlayer sp) {
        return Clash.note(sp);
    }

    public static void clashes(ServerPlayer sp, boolean yes) {
        Clash.say(sp, yes);
    }

    /** Whether forms take their time to grow, or are there at once. */
    public static void gather(boolean yes) {
        Forms.gather = yes ? Forms.GATHER : 0;
    }

    public static void give(ServerPlayer sp, Forms.Form f, boolean yes) {
        Forms.give(sp, f, yes);
    }

    public static void pick(ServerPlayer sp, Forms.Form f) {
        Forms.tag(sp).putString("pick", f.id());
    }

    /** As if they'd already been asked. */
    public static void sure(ServerPlayer sp) {
        Forms.sure(sp);
    }

    public static void resting(ServerPlayer sp, Forms.Form f, int ticks) {
        Forms.tag(sp).putLong("rest_" + f.id(), sp.server.overworld().getGameTime() + ticks);
    }

    public static void formsRest(ServerPlayer sp) {
        for (Forms.Form f : Forms.Form.values()) {
            Forms.tag(sp).remove("rest_" + f.id());
        }
        Forms.tag(sp).putLong("next", 0);
        Forms.tag(sp).remove("silent");
    }

    public static void giveHell(ServerPlayer sp, boolean yes) {
        Forms.tag(sp).putBoolean("given_hell", yes);
    }

    public static void endForm(ServerPlayer sp) {
        Forms.shatter(sp);
    }

    /** A blade of their own, wherever they'd got to with the last one. */
    public static void own(ServerPlayer sp) {
        ZanpakutoStore store = ZanpakutoStore.get(sp.server);
        if (store.of(sp.getUUID()).isEmpty()) {
            store.put(sp.getUUID(), oneOfEach().get(1));
        }
    }
}
