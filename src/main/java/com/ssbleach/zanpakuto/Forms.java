package com.ssbleach.zanpakuto;

import com.shadowslavemod.api.soul.PlayerSoulApi;
import com.ssbleach.SsBleach;
import com.ssbleach.captain.Captains;
import com.ssbleach.combat.Foes;
import com.ssbleach.combat.Ongoing;
import com.ssbleach.combat.Power;
import com.ssbleach.fx.Conjured;
import com.ssbleach.fx.Sounds;
import com.ssbleach.fx.Spark;
import com.ssbleach.kin.Kin;
import com.ssbleach.kin.Kindred;
import com.ssbleach.palace.Voice;
import com.ssbleach.realm.Realms;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * What's past Bankai. One comes by itself, to a Hollow or somebody with one behind their mask, when they ought to have died. One is given by the bottom of the
 * Plummet to whoever has beaten what's there. And one's the second mask an Unmasked finds under the first.
 */
@Mod.EventBusSubscriber(modid = SsBleach.ID)
public final class Forms {
    /** In the order {@link Scenes#WORLDS} has them, after the Aspects. */
    public enum Form {
        VASTO_LORDE(0x9CFFB4, 800, 9600), HELL(0xFF7A2A, 900, 8400), SEGUNDA(0x7C9CFF, 900, 8400);

        public final int color, lasts, rests;

        Form(int color, int lasts, int rests) {
            this.color = color;
            this.lasts = lasts;
            this.rests = rests;
        }

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }

        public String key() {
            return "form.ssbleach." + id();
        }

        public Component title() {
            return Component.translatable(key());
        }

        /** What it does when the key's pressed again. */
        public Component blow() {
            return Component.translatable(key() + ".blow");
        }
    }

    /** One slot of the key: see {@link Moves#press}. */
    public static final int KEY = 100;
    static final ResourceLocation ID = SsBleach.id("form");
    /** Rank they ask for, in steps past Awakened: Transcendent. */
    static final int STEPS = 3;
    static final float COST = 60;
    /** The big one: ticks between two of them, and what each is worth before power. */
    static final int AGAIN = 180;
    static final float ROAR = 58, IRONS = 46, LANCE = 60;
    /** How far a blow that would have killed them has to go: nowhere. What they come back with. */
    static final float BACK = 0.6f;
    /** How well somebody without a mask heals, down there. */
    static final float SLOW = 0.4f;
    private static final String TAG = "ssbleach_forms", IS = "is", UNTIL = "until", NEXT = "next", FLIES = "flies", WORK = "form";
    /** Ticks from the key to the moment it's there. They can move all the while. */
    public static final int GATHER = 18;
    static int gather = GATHER;
    /** While it's growing over them, it's coming: nothing else may. */
    private static final Map<UUID, Form> COMING = new HashMap<>();

    private Forms() {
    }

    // ---- what's remembered

    static CompoundTag tag(ServerPlayer sp) {
        CompoundTag k = Realms.kept(sp);
        if (!k.contains(TAG)) {
            k.put(TAG, new CompoundTag());
        }
        return k.getCompound(TAG);
    }

    private static long now(ServerPlayer sp) {
        return sp.server.overworld().getGameTime();
    }

    /** What they are at the moment, or null. */
    public static Form on(ServerPlayer sp) {
        Form f = COMING.get(sp.getUUID());
        if (f != null) {
            return f;
        }
        CompoundTag t = tag(sp);
        return t.getLong(UNTIL) > now(sp) ? named(t.getString(IS)) : null;
    }

    static Form named(String id) {
        for (Form f : Form.values()) {
            if (f.id().equals(id)) {
                return f;
            }
        }
        return null;
    }

    private static boolean masked(ServerPlayer sp) {
        return Kindred.of(sp) == Kin.BEARER || Kindred.of(sp) == Kin.HOLLOW;
    }

    /** Whether it's theirs at all. */
    public static boolean has(ServerPlayer sp, Form f) {
        return tag(sp).getBoolean("given_" + f.id()) || switch (f) {
            case VASTO_LORDE -> masked(sp) && Power.steps(sp) >= STEPS;
            case HELL -> Realms.done(sp, "omoshi");
            case SEGUNDA -> Kindred.of(sp) == Kin.UNMASKED && Power.steps(sp) >= STEPS;
        };
    }

    public static long rest(ServerPlayer sp, Form f) {
        return Math.max(0, tag(sp).getLong("rest_" + f.id()) - now(sp));
    }

    /** A little more of everything, for somebody Hell knows by their mask. */
    static boolean deep(ServerPlayer sp) {
        return masked(sp);
    }

    /** An operator's word that it's theirs, whatever they are. Taking it back leaves whatever they've earned. */
    public static void give(ServerPlayer sp, Form f, boolean yes) {
        tag(sp).putBoolean("given_" + f.id(), yes);
    }

    public static void rested(ServerPlayer sp) {
        for (Form f : Form.values()) {
            tag(sp).remove("rest_" + f.id());
        }
        tag(sp).remove(NEXT);
    }

    // ---- the key

    public static boolean press(ServerPlayer sp) {
        if (sp.isSpectator() || !sp.isAlive() || Scenes.in(sp) || coming(sp)) {
            return false;
        }
        Form f = on(sp);
        if (f != null) {
            if (sp.isShiftKeyDown()) {
                Ongoing.stop(sp, WORK);
                return true;
            }
            return blow(sp, f);
        }
        List<Form> own = new ArrayList<>();
        for (Form o : Form.values()) {
            if (o != Form.VASTO_LORDE && has(sp, o)) {
                own.add(o);
            }
        }
        boolean waits = has(sp, Form.VASTO_LORDE);
        if (own.isEmpty()) {
            Arts.say(sp, waits ? "form.ssbleach.vasto_lorde.waits" : Kindred.of(sp) == Kin.UNMASKED ? "form.ssbleach.segunda.rank" : "form.ssbleach.none");
            return false;
        }
        Form pick = named(tag(sp).getString("pick"));
        if (pick == null || !own.contains(pick)) {
            pick = own.contains(Form.SEGUNDA) && Kindred.released(sp) ? Form.SEGUNDA : own.get(0);
        }
        if (sp.isShiftKeyDown()) { // the other one, next time
            pick = own.get((own.indexOf(pick) + 1) % own.size());
            tag(sp).putString("pick", pick.id());
            sp.displayClientMessage(Component.translatable("form.ssbleach.pick", pick.title()), true);
            return true;
        }
        if (pick == Form.SEGUNDA && Kindred.of(sp) == Kin.UNMASKED && !Kindred.released(sp)) {
            Arts.say(sp, "form.ssbleach.segunda.first");
            return false;
        }
        long left = rest(sp, pick);
        if (left > 0 && !sp.isCreative()) {
            sp.displayClientMessage(Component.translatable("form.ssbleach.resting", pick.title(), (left + 19) / 20), true);
            return false;
        }
        if (Clash.open(sp) || Clash.in(sp) || Ace.on(sp)) {
            Arts.say(sp, "form.ssbleach.one");
            return false;
        }
        if (Voice.blocks(sp, ID)) {
            return false;
        }
        if (!sp.isCreative()) {
            if (PlayerSoulApi.essence(sp) < COST) {
                sp.displayClientMessage(Component.translatable("zanpakuto.ssbleach.essence", (int) COST), true);
                return false;
            }
            PlayerSoulApi.setEssence(sp, PlayerSoulApi.essence(sp) - COST);
        }
        if (sp.level().dimension() == com.ssbleach.palace.Palace.LEVEL) {
            Voice.used(sp, ID);
        }
        begin(sp, pick);
        return true;
    }

    /** Whether it's still growing over them. */
    public static boolean coming(ServerPlayer sp) {
        return COMING.containsKey(sp.getUUID());
    }

    /** It grows over them where they stand, in less than a second. What it does, it does from the moment it's there. */
    static void begin(ServerPlayer sp, Form f) {
        COMING.put(sp.getUUID(), f);
        tag(sp).putLong("rest_" + f.id(), now(sp) + f.rests);
        Ongoing.stop(sp, WORK);
        if (gather <= 0) {
            open(sp, f);
            return;
        }
        ServerLevel w = sp.serverLevel();
        sp.displayClientMessage(Component.translatable("scene.ssbleach.says." + f.id()).withStyle(s -> s.withColor(f.color).withItalic(true)), true);
        sound(sp, sp.position(), Sounds.BANKAI_RISE.get(), 1.3f, f == Form.SEGUNDA ? 1.4f : 0.9f);
        boolean[] there = {false};
        Ongoing.start(sp, WORK, n -> {
            if (COMING.get(sp.getUUID()) != f) {
                return false;
            }
            double r = 2.6 * (1 - n / (double) gather) + 0.4;
            for (int i = 0; i < 5; i++) { // from all round, inward and up
                double a = n * 0.55 + i * Math.PI * 0.4;
                w.sendParticles(f == Form.HELL && i % 2 == 0 ? Spark.flame(1.5f) : Spark.glow(i == 0 ? 0xFFFFFF : f.color, 1.7f), sp.getX() + Math.cos(a) * r, sp.getY() + 0.1 + 1.9 * n / gather, sp.getZ() + Math.sin(a) * r, 1, 0.05, 0.1, 0.05, 0.01);
            }
            if (n % 6 == 0) {
                ripple(sp, sp.position(), 1.5 + n * 0.16, f.color);
            }
            there[0] = n >= gather;
            return !there[0];
        }, () -> {
            if (there[0] && sp.isAlive()) {
                open(sp, f);
            } else {
                COMING.remove(sp.getUUID(), f);
            }
        });
    }

    private static void open(ServerPlayer sp, Form f) {
        COMING.remove(sp.getUUID());
        CompoundTag t = tag(sp);
        ServerLevel w = sp.serverLevel();
        Ongoing.stop(sp, WORK);
        t.putString(IS, f.id());
        t.putLong(UNTIL, now(sp) + f.lasts);
        t.putLong(NEXT, now(sp) + 20);
        body(sp, f);
        for (var bad : List.of(MobEffects.WEAKNESS, MobEffects.MOVEMENT_SLOWDOWN, MobEffects.BLINDNESS, MobEffects.WITHER, MobEffects.POISON, MobEffects.DARKNESS)) {
            sp.removeEffect(bad);
        }
        if (f == Form.HELL) {
            sp.clearFire();
        }
        if (f == Form.SEGUNDA && !sp.getAbilities().mayfly) {
            t.putBoolean(FLIES, true);
            sp.getAbilities().mayfly = true;
            sp.onUpdateAbilities();
        }
        List<LivingEntity> near = Foes.around(sp, sp.position(), 7);
        near.forEach(e -> Arts.shove(e, Arts.flat(e.position().subtract(sp.position())).scale(1.3).add(0, 0.45, 0)));
        hit(sp, near, 14);
        sound(sp, sp.position(), Sounds.ULTIMATE.get(), 1.3f, f == Form.SEGUNDA ? 1.2f : 0.7f);
        if (f == Form.VASTO_LORDE) {
            sound(sp, sp.position(), Sounds.HOLLOW_ROAR.get(), 2, 0.6f);
        }
        Scenes.opened(sp, Scenes.worn(sp));
        sp.displayClientMessage(f.title().copy().withStyle(s -> s.withColor(f.color).withBold(true)), true);
        Realms.mark(sp, "form");
        Realms.mark(sp, "form_" + f.id());
        Conjured aura = Conjured.make(w, Conjured.Kind.AURA, sp.position(), 0, sp, f.lasts, 1, null).painted(f.color, 0xFFFFFF, -1); // only what's under their feet: the rest they're wearing
        Ongoing.start(sp, WORK, n -> {
            if (n > 2 && on(sp) != f) {
                return false;
            }
            if (!Clash.in(sp)) {
                each(sp, f, n);
            }
            return true;
        }, () -> {
            aura.finish();
            over(sp, f);
        });
        sp.sendSystemMessage(Component.translatable("form.ssbleach.again", Component.keybind("key.ssbleach.form"), f.blow()).withStyle(ChatFormatting.GRAY));
    }

    private static void over(ServerPlayer sp, Form f) {
        CompoundTag t = tag(sp);
        t.putLong(UNTIL, 0);
        body(sp, null);
        ground(sp);
        if (sp.isAlive() && !sp.isRemoved()) {
            if (!sp.isCreative()) {
                sp.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, f == Form.VASTO_LORDE ? 300 : 160, f == Form.VASTO_LORDE ? 1 : 0, false, false, true));
                sp.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, f == Form.VASTO_LORDE ? 300 : 100, f == Form.VASTO_LORDE ? 1 : 0, false, false, true));
            }
            sp.displayClientMessage(Component.translatable(f.key() + ".over"), true);
            sound(sp, sp.position(), Sounds.MASK_ROT.get(), 1.4f, 0.7f);
            sp.serverLevel().sendParticles(Spark.glow(f.color, 2.2f), sp.getX(), sp.getY() + 1, sp.getZ(), 60, 0.6, 1, 0.6, 0.1);
        }
    }

    /** Something broke it. */
    static void shatter(ServerPlayer sp) {
        Ongoing.stop(sp, WORK);
    }

    private static void ground(ServerPlayer sp) {
        if (tag(sp).getBoolean(FLIES)) {
            tag(sp).remove(FLIES);
            if (!sp.isCreative() && !sp.isSpectator()) {
                sp.getAbilities().mayfly = false;
                sp.getAbilities().flying = false;
                sp.onUpdateAbilities();
                sp.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 200, 0, false, false, true));
            }
        }
    }

    // ---- the body

    private static void set(ServerPlayer sp, Attribute what, double amount, Operation how) {
        AttributeInstance a = sp.getAttribute(what);
        if (a == null) {
            return;
        }
        UUID id = UUID.nameUUIDFromBytes(("ssbleach form " + what.getDescriptionId()).getBytes());
        a.removeModifier(id);
        if (amount != 0) {
            a.addTransientModifier(new AttributeModifier(id, "Form", amount, how));
        }
    }

    private static void body(ServerPlayer sp, Form f) {
        boolean v = f == Form.VASTO_LORDE, h = f == Form.HELL, s = f == Form.SEGUNDA;
        set(sp, Attributes.MOVEMENT_SPEED, v ? 0.35 : h ? 0.15 : s ? 0.3 : 0, Operation.MULTIPLY_TOTAL);
        set(sp, Attributes.ATTACK_DAMAGE, v ? 12 : h ? 9 : s ? 8 : 0, Operation.ADDITION);
        set(sp, Attributes.ATTACK_SPEED, v ? 0.3 : s ? 0.35 : 0, Operation.MULTIPLY_TOTAL);
        set(sp, Attributes.ARMOR, v ? 10 : h ? 12 : s ? 8 : 0, Operation.ADDITION);
        set(sp, Attributes.ARMOR_TOUGHNESS, v ? 6 : h ? 8 : s ? 4 : 0, Operation.ADDITION);
        set(sp, Attributes.KNOCKBACK_RESISTANCE, v ? 0.8 : h ? 1 : s ? 0.3 : 0, Operation.ADDITION);
    }

    // ---- while it lasts

    private static float hit(ServerPlayer sp, List<LivingEntity> who, float damage) {
        float took = 0, by = damage * Power.scale(sp);
        for (LivingEntity e : who) {
            if (e.isAlive()) {
                float had = e.getHealth();
                e.invulnerableTime = 0;
                e.hurt(sp.damageSources().playerAttack(sp), by);
                took += Math.max(0, had - Math.max(0, e.getHealth()));
            }
        }
        return took;
    }

    private static Conjured piece(ServerPlayer sp, Form f, int art, int how, Vec3 at, float yaw, int life, double size) {
        return Conjured.make(sp.serverLevel(), Conjured.Kind.ART, at, yaw, null, life, (float) size, null).art(art, how, f.color, 0xFFFFFF);
    }

    private static final int RIBS = 27, CLAW = 29, CHAINS = 31, PLUME = 32;

    private static void line(ServerPlayer sp, Vec3 from, Vec3 to, int life, float wide, int color) {
        Vec3 way = to.subtract(from);
        if (way.length() > 0.1) {
            Conjured.make(sp.serverLevel(), Conjured.Kind.BEAM, from, 0, null, life, wide, null).painted(color, 0xFFFFFF, 1).point(way.normalize(), (float) way.length());
        }
    }

    private static void ripple(ServerPlayer sp, Vec3 at, double r, int color) {
        Conjured.make(sp.serverLevel(), Conjured.Kind.RIPPLE, at.add(0, 0.1, 0), 0, null, 14, (float) r, null).painted(color, 0xFFFFFF, 1);
    }

    private static void sound(ServerPlayer sp, Vec3 at, SoundEvent s, float loud, float pitch) {
        sp.serverLevel().playSound(null, at.x, at.y, at.z, s, SoundSource.PLAYERS, loud, pitch);
    }

    /** Never the last of it. */
    private static void pay(ServerPlayer sp, float share) {
        if (!sp.getAbilities().invulnerable && sp.getHealth() > 2) {
            sp.setHealth(Math.max(2, sp.getHealth() - sp.getMaxHealth() * share));
        }
    }

    private static void each(ServerPlayer sp, Form f, int n) {
        ServerLevel w = sp.serverLevel();
        if (n % 5 == 0) {
            w.sendParticles(f == Form.HELL && n % 10 == 0 ? Spark.flame(1.6f) : Spark.glow(n % 15 == 0 ? 0xFFFFFF : f.color, 1.8f), sp.getX(), sp.getY() + 0.9, sp.getZ(), 3, 0.7, 0.9, 0.7, 0.04);
        }
        switch (f) {
            case VASTO_LORDE -> { // whoever's in there isn't the one doing this
                if (n % 20 == 0) {
                    sp.heal(sp.getMaxHealth() * 0.015f);
                }
                if (n % 26 == 13) {
                    List<LivingEntity> who = Arts.nearest(sp, 12, 2);
                    who.forEach(e -> {
                        Vec3 back = Arts.flat(e.position().subtract(sp.position())).scale(-1.2 - 0.4 * e.getBbWidth());
                        piece(sp, f, CLAW, Conjured.RISE, Arts.floor(w, e.position().add(back), 6), (float) Math.toDegrees(Math.atan2(back.x, -back.z)), 18, Math.max(1, e.getBbWidth()));
                        sound(sp, e.position(), Sounds.SLASH_HEAVY.get(), 1, Sounds.near(0.6f));
                    });
                    hit(sp, who, 7);
                }
            }
            case HELL -> { // whoever's near is on the end of a chain
                boolean deep = deep(sp);
                if (n % 20 == 0 && !deep) {
                    pay(sp, 0.02f);
                }
                if (n % 50 == 25) {
                    List<LivingEntity> who = Arts.nearest(sp, deep ? 16 : 12, deep ? 5 : 3);
                    who.forEach(e -> {
                        line(sp, sp.position().add(0, 1.1, 0), e.getBoundingBox().getCenter(), 9, 0.16f, f.color);
                        Arts.shove(e, sp.position().subtract(e.position()).scale(0.2).add(0, 0.25, 0));
                        e.setSecondsOnFire(5);
                    });
                    if (!who.isEmpty()) {
                        sound(sp, sp.position(), SoundEvents.CHAIN_PLACE, 2, 0.5f);
                        hit(sp, who, deep ? 7 : 5.5f);
                    }
                }
            }
            case SEGUNDA -> { // feathers, falling on whoever's nearest
                sp.resetFallDistance();
                if (n % 24 == 12) {
                    List<LivingEntity> who = Arts.nearest(sp, 18, 3);
                    who.forEach(e -> {
                        piece(sp, f, PLUME, Conjured.DROP, Arts.floor(w, e.position(), 8), w.random.nextFloat() * 360, 20, 0.75);
                        sound(sp, e.position(), SoundEvents.TRIDENT_HIT_GROUND, 0.9f, Sounds.near(1.3f));
                    });
                    hit(sp, who, 5.5f);
                }
            }
        }
    }

    /** The key again. It's what each of them is for. */
    private static boolean blow(ServerPlayer sp, Form f) {
        long left = tag(sp).getLong(NEXT) - now(sp);
        if (left > 0) {
            sp.displayClientMessage(Component.translatable("form.ssbleach.wait", f.blow(), (left + 19) / 20), true);
            return false;
        }
        if (Clash.in(sp)) {
            return false;
        }
        tag(sp).putLong(NEXT, now(sp) + AGAIN);
        sp.displayClientMessage(f.blow().copy().withStyle(s -> s.withColor(f.color).withBold(true)), true);
        String work = "form blow";
        Ongoing.stop(sp, work);
        ServerLevel w = sp.serverLevel();
        switch (f) {
            case VASTO_LORDE -> {
                Conjured[] ball = {null};
                Ongoing.start(sp, work, t -> {
                    Vec3 eye = sp.getEyePosition(), look = sp.getLookAngle(), mouth = eye.add(look.scale(1.5)).add(0, 0.1, 0);
                    if (t == 0) {
                        ball[0] = Conjured.make(w, Conjured.Kind.ORB, mouth, 0, null, 26, 0.55f, null).painted(f.color, 0x06140C, 1);
                        sound(sp, eye, Sounds.BANKAI_RISE.get(), 1.4f, 0.6f);
                    }
                    if (t < 20) {
                        ball[0].setPos(mouth);
                        Vec3 p = mouth.add((w.random.nextDouble() - 0.5) * 4, (w.random.nextDouble() - 0.5) * 3, (w.random.nextDouble() - 0.5) * 4), d = mouth.subtract(p).scale(0.12);
                        w.sendParticles(Spark.glow(f.color, 1.8f), p.x, p.y, p.z, 0, d.x, d.y, d.z, 1);
                        return true;
                    }
                    if (t == 20) {
                        ball[0].finish();
                        Vec3 end = Arts.aim(sp, 34);
                        double long_ = end.distanceTo(mouth);
                        line(sp, mouth, end, 16, 1.5f, f.color);
                        line(sp, mouth, end, 16, 0.6f, 0x0A2014);
                        List<LivingEntity> who = new ArrayList<>();
                        for (LivingEntity e : Foes.around(sp, sp.position(), 38)) {
                            Vec3 c = e.getBoundingBox().getCenter().subtract(mouth);
                            double along = c.dot(look);
                            if (along > -1 && along < long_ + 3 && c.subtract(look.scale(along)).length() < 2 + e.getBbWidth() / 2 + e.getBbHeight() * 0.3) {
                                who.add(e);
                            }
                        }
                        hit(sp, who, ROAR);
                        who.forEach(e -> Arts.shove(e, look.scale(1.2).add(0, 0.3, 0)));
                        List<LivingEntity> round = new ArrayList<>(Foes.around(sp, end, 5));
                        round.removeAll(who);
                        hit(sp, round, ROAR * 0.6f);
                        ripple(sp, Arts.floor(w, end, 6), 7, f.color);
                        sound(sp, eye, Sounds.HOLLOW_ROAR.get(), 2, 0.5f);
                        sound(sp, end, Sounds.BLAST.get(), 2, Sounds.near(0.6f));
                        Arts.shove(sp, look.scale(-0.7));
                    }
                    return false;
                }, () -> { });
            }
            case HELL -> {
                Vec3 mid = sp.position();
                boolean deep = deep(sp);
                double r = deep ? 14 : 11;
                Conjured.make(w, Conjured.Kind.MARK, Arts.floor(w, mid, 5).add(0, 0.05, 0), 0, null, 20, (float) r, null).painted(f.color, 0xFFFFFF, 0);
                sound(sp, mid, SoundEvents.CHAIN_BREAK, 2, 0.4f);
                Ongoing.start(sp, work, t -> {
                    if (t == 14) {
                        List<LivingEntity> who = Foes.around(sp, mid, r);
                        for (int i = 0; i < 9; i++) {
                            double a = i * 2.4, d = 2.2 + r * 0.8 * Math.sqrt(i / 9.0);
                            piece(sp, f, CHAINS, Conjured.RISE, Arts.floor(w, mid.add(Math.cos(a) * d, 0, Math.sin(a) * d), 7), (float) Math.toDegrees(a), 46, 0.95 + 0.12 * (i % 3));
                        }
                        who.stream().limit(6).forEach(e -> piece(sp, f, CHAINS, Conjured.RISE, Arts.floor(w, e.position(), 6), w.random.nextFloat() * 360, 46, Math.max(0.8, e.getBbWidth() * 0.9)));
                        ripple(sp, mid, r, f.color);
                        sound(sp, mid, Sounds.BLAST.get(), 1.8f, 0.5f);
                        sound(sp, mid, Sounds.FIRE.get(), 1.6f, 0.6f);
                        hit(sp, who, deep ? IRONS * 1.2f : IRONS);
                        who.forEach(e -> {
                            e.setSecondsOnFire(8);
                            Captains.bind(sp, e, deep ? 50 : 36);
                        });
                    }
                    if (t == 46) { // and down again, with whoever's on the end of them
                        List<LivingEntity> who = Foes.around(sp, mid, r);
                        who.forEach(e -> Arts.shove(e, mid.subtract(e.position()).scale(0.12).add(0, -0.6, 0)));
                        hit(sp, who, 12);
                        sound(sp, mid, Sounds.STONE.get(), 1.6f, 0.5f);
                    }
                    return t < 47;
                }, () -> { });
            }
            case SEGUNDA -> {
                Vec3 end = Arts.aim(sp, 40), from = sp.getEyePosition().add(0, 0.6, 0), way = end.subtract(from).normalize();
                double long_ = end.distanceTo(from);
                sound(sp, from, SoundEvents.TRIDENT_THUNDER, 1.2f, 1.7f);
                sound(sp, from, SoundEvents.TRIDENT_THROW, 2, 0.6f);
                line(sp, from, end, 10, 0.3f, f.color);
                Ongoing.start(sp, work, t -> {
                    if (t == 0) {
                        List<LivingEntity> who = new ArrayList<>();
                        for (LivingEntity e : Foes.around(sp, sp.position(), 44)) {
                            Vec3 c = e.getBoundingBox().getCenter().subtract(from);
                            double along = c.dot(way);
                            if (along > 0 && along < long_ && c.subtract(way.scale(along)).length() < 0.9 + e.getBbWidth() / 2) {
                                who.add(e);
                            }
                        }
                        hit(sp, who, LANCE * 0.5f);
                    }
                    if (t == 5) {
                        Vec3 at = Arts.floor(w, end, 6);
                        line(sp, at.add(0, 26, 0), at, 16, 1.8f, f.color);
                        for (int i = 0; i < 6; i++) {
                            double a = i * Math.PI / 3;
                            piece(sp, f, PLUME, Conjured.RISE, Arts.floor(w, at.add(Math.cos(a) * 3.4, 0, Math.sin(a) * 3.4), 6), 90 - (float) Math.toDegrees(a), 34, 0.9);
                        }
                        List<LivingEntity> who = Foes.around(sp, end, 6);
                        ripple(sp, at, 8, f.color);
                        sound(sp, end, Sounds.BLAST.get(), 2, Sounds.near(0.9f));
                        sound(sp, end, Sounds.STORM.get(), 1.6f, 0.7f);
                        hit(sp, who, LANCE);
                        who.forEach(e -> Arts.shove(e, Arts.flat(e.position().subtract(end)).scale(0.9).add(0, 0.55, 0)));
                    }
                    return t < 6;
                }, () -> { });
            }
        }
        return true;
    }

    // ---- what it does to a fight

    /** How much harder they hit, and what still gets through to them. */
    static float hits(ServerPlayer sp, Form f) {
        return f == Form.VASTO_LORDE ? 1.35f : f == Form.HELL && deep(sp) ? 1.35f : 1.2f;
    }

    static float takes(ServerPlayer sp, Form f) {
        return f == Form.VASTO_LORDE ? 0.6f : f == Form.HELL ? deep(sp) ? 0.62f : 0.72f : 0.75f;
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent e) {
        if (e.getSource().getEntity() instanceof ServerPlayer sp && e.getEntity() != sp) {
            Form f = on(sp);
            if (f != null) {
                e.setAmount(e.getAmount() * hits(sp, f));
                if (f == Form.HELL && e.getSource().getDirectEntity() == sp) {
                    e.getEntity().setSecondsOnFire(4);
                }
            }
        }
        if (e.getEntity() instanceof ServerPlayer sp && !e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            Form f = on(sp);
            if (f != null) {
                e.setAmount(e.getAmount() * takes(sp, f));
            }
        }
    }

    /** It lets go of nobody easily, and that includes their wounds. */
    @SubscribeEvent
    public static void onHeal(net.minecraftforge.event.entity.living.LivingHealEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp && on(sp) == Form.HELL && !deep(sp)) {
            e.setAmount(e.getAmount() * SLOW);
        }
    }

    /** Where they've been, that isn't hot. */
    @SubscribeEvent
    public static void onAttack(LivingAttackEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp && e.getSource().is(DamageTypeTags.IS_FIRE) && on(sp) == Form.HELL) {
            sp.clearFire();
            e.setCanceled(true);
        }
    }

    /** The blow that would have been the last one is where it starts. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onLast(LivingDamageEvent e) {
        if (e.isCanceled() || !(e.getEntity() instanceof ServerPlayer sp) || sp.isSpectator() || sp.isCreative() || e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY) || sp.getHealth() - e.getAmount() > sp.getMaxHealth() * 0.08f) {
            return;
        }
        if (COMING.get(sp.getUUID()) == Form.VASTO_LORDE) {
            e.setAmount(0);
            return;
        }
        if (on(sp) == Form.VASTO_LORDE || !has(sp, Form.VASTO_LORDE) || rest(sp, Form.VASTO_LORDE) > 0 || Clash.in(sp) || Voice.blocks(sp, ID)) {
            return;
        }
        e.setAmount(0);
        wake(sp);
    }

    /** Whatever else they had open, it's this now. */
    static void wake(ServerPlayer sp) {
        Scenes.end(sp);
        Clash.shatter(sp);
        sp.setHealth(Math.max(sp.getHealth(), sp.getMaxHealth() * BACK));
        sp.clearFire();
        begin(sp, Form.VASTO_LORDE);
        for (ServerPlayer o : sp.serverLevel().players()) {
            if (o != sp && o.distanceTo(sp) < 48) {
                o.sendSystemMessage(Component.translatable("form.ssbleach.vasto_lorde.seen", sp.getDisplayName()).withStyle(ChatFormatting.DARK_GREEN));
            }
        }
        sp.sendSystemMessage(Component.translatable("form.ssbleach.vasto_lorde.comes").withStyle(ChatFormatting.DARK_GREEN));
    }

    // ---- comings and goings

    /** The first time they could, somebody ought to say so. */
    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || e.player.tickCount % 40 != 11 || !(e.player instanceof ServerPlayer sp) || !sp.isAlive()) {
            return;
        }
        for (Form f : Form.values()) {
            if (!tag(sp).getBoolean("told_" + f.id()) && has(sp, f)) {
                tag(sp).putBoolean("told_" + f.id(), true);
                sp.sendSystemMessage(Component.translatable(f.key() + ".yours", f.title(), Component.keybind("key.ssbleach.form")).withStyle(s -> s.withColor(f.color)));
                sp.playNotifySound(Sounds.GONG.get(), SoundSource.PLAYERS, 1, 0.7f);
            }
        }
    }

    private static void drop(ServerPlayer sp) {
        COMING.remove(sp.getUUID());
        Ongoing.stop(sp, "form blow");
        Ongoing.stop(sp, WORK);
        tag(sp).putLong(UNTIL, 0);
        body(sp, null);
        ground(sp);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp) {
            drop(sp);
        }
    }

    @SubscribeEvent
    public static void onDeath(net.minecraftforge.event.entity.living.LivingDeathEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp && !e.isCanceled()) {
            drop(sp);
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp) {
            drop(sp);
        }
    }

    @SubscribeEvent
    public static void onStop(net.minecraftforge.event.server.ServerStoppedEvent e) {
        COMING.clear();
    }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent e) {
        var give = Commands.literal("form").requires(s -> s.hasPermission(2));
        for (Form f : Form.values()) {
            give.then(Commands.literal(f.id()).then(Commands.argument("player", EntityArgument.player()).executes(c -> {
                ServerPlayer sp = EntityArgument.getPlayer(c, "player");
                if (on(sp) != null || Scenes.in(sp) || !sp.isAlive()) {
                    return 0;
                }
                if (f == Form.VASTO_LORDE) {
                    wake(sp);
                } else {
                    Clash.shatter(sp);
                    begin(sp, f);
                }
                return 1;
            })));
        }
        e.getDispatcher().register(Commands.literal("ssbleach").then(give));
    }
}
