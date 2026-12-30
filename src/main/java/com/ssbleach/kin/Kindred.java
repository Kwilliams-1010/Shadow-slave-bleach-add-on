package com.ssbleach.kin;

import com.ssbleach.fx.Sounds;
import com.shadowslavemod.api.soul.PlayerSoulApi;
import com.shadowslavemod.lore.LoreBooks;
import com.ssbleach.SsBleach;
import com.ssbleach.combat.Foes;
import com.ssbleach.combat.Power;
import com.ssbleach.fx.Conjured;
import com.ssbleach.fx.Spark;
import com.ssbleach.hollow.Hollow;
import com.ssbleach.item.ModItems;
import com.ssbleach.net.Net;
import com.ssbleach.palace.Voice;
import com.ssbleach.realm.Realms;
import com.ssbleach.zanpakuto.ZanpakutoItem;
import com.ssbleach.zanpakuto.ZanpakutoStore;
import java.util.List;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Which kin each player is, what that does for them, the power that comes with it, and their three deeds. */
@Mod.EventBusSubscriber(modid = SsBleach.ID)
public final class Kindred {
    public static final ResourceLocation POWER = SsBleach.id("kin_power");
    /** Ticks each power rests, and what it costs in essence. By kin. */
    static final int[] REST = {0, 500, 320, 1500, 600, 90, 500};
    static final float[] COST = {0, 15, 20, 40, 0, 10, 15};
    public static final int RELEASE = 400, READY = 200;
    /** A Reaper's own blade, and one blow after Stillness; a released Unmasked; how much more a Hollow hurts a Wakeful; rest left once all three deeds are done. */
    public static final float OWN = 1.1f, STILL = 1.5f, LOOSED = 1.25f, FRAIL = 1.15f, MASTERY = 0.75f;
    /** A Maskbearer's mask: what it costs, and what it does. How long it stays on is {@link Mastery}'s business. */
    static final float MASK_COST = 35, MASK_HITS = 1.3f, MASK_TAKES = 0.85f, MASK_HEALS = 0.06f;
    /** Broke their own mask, and faced themselves. Both are for good. */
    static final String BROKE = "broke", FACED = "faced";
    /** A Wakeful's Vigil and a Keepsaker's Whole Heart: ticks, rest and cost. */
    public static final int FORM = 400, FORM_REST = 1500;
    static final float FORM_COST = 40, WHOLE = 1.25f;
    private static final String KIN = "ssbleach_kin";
    private static final int COMING_IN = 60;

    private Kindred() {
    }

    // ---- what's remembered

    static CompoundTag tag(Player p) {
        CompoundTag k = Realms.kept(p);
        if (!k.contains(KIN)) {
            k.put(KIN, new CompoundTag());
        }
        return k.getCompound(KIN);
    }

    public static Kin of(Player p) {
        return Kin.named(tag(p).getString("is"));
    }

    private static long now(ServerPlayer sp) {
        return sp.server.overworld().getGameTime();
    }

    /** 1 to 3, by rank. Only Hollows change shape. */
    public static int stage(Player p) {
        int s = Power.steps(p);
        return s >= 3 ? 3 : s >= 1 ? 2 : 1; // Awakened, then Transcendent
    }

    public static boolean released(ServerPlayer sp) {
        return of(sp) == Kin.UNMASKED && tag(sp).getLong("released") > now(sp);
    }

    /** An Unmasked who broke the mask with their own hands. */
    public static boolean own(Player p) {
        return of(p) == Kin.UNMASKED && tag(p).getBoolean(BROKE);
    }

    public static boolean masked(ServerPlayer sp) {
        return of(sp) == Kin.BEARER && tag(sp).getLong("mask") > now(sp);
    }

    /** Watching without blinking, or wearing their whole heart. */
    public static boolean formed(ServerPlayer sp) {
        Kin k = of(sp);
        return (k == Kin.WAKEFUL || k == Kin.KEEPSAKER) && tag(sp).getLong("form") > now(sp);
    }

    /** What their own blade makes of them: element, style, its colour, its engraving's and its metal's. */
    public static int[] paint(ServerPlayer sp) {
        return ZanpakutoStore.get(sp.server).of(sp.getUUID()).map(z -> {
            com.ssbleach.zanpakuto.Design d = com.ssbleach.zanpakuto.Design.of(z);
            return new int[] {z.element().ordinal(), z.style().ordinal(), z.color(), d.inlay(), d.fittings()};
        }).orElse(new int[] {0, 0, 0xFFFFFF, 0xFFFFFF, 0xFFFFFF});
    }

    public static void changed(ServerPlayer sp) {
        refresh(sp);
        sync(sp);
    }

    private static boolean reaper(Kin k) {
        return k == Kin.REAPER || k == Kin.BEARER;
    }

    public static boolean may(ServerPlayer sp) {
        return of(sp) == Kin.NONE || tag(sp).getBoolean("again");
    }

    public static int deed(Player p, int n) {
        int[] d = tag(p).getIntArray("deeds_" + of(p).id());
        return n < d.length ? d[n] : 0;
    }

    public static boolean master(Player p) {
        Kin k = of(p);
        return k != Kin.NONE && deed(p, 0) >= k.needs(0) && deed(p, 1) >= k.needs(1) && deed(p, 2) >= k.needs(2);
    }

    // ---- choosing

    /** Opens the choice, if they still have one to make; otherwise what they are and how far they've come. */
    public static void open(ServerPlayer sp) {
        int[] m = Mastery.numbers(sp), d = {deed(sp, 0), deed(sp, 1), deed(sp, 2), m[0], m[1], m[2]};
        Net.openKin(sp, of(sp).ordinal(), Kin.named(tag(sp).getString("hint")).ordinal(), may(sp), d, Inside.way(sp), own(sp));
    }

    public static void hint(ServerPlayer sp, byte[] answers) {
        tag(sp).putString("hint", Kin.suggest(answers).name());
        if (may(sp)) {
            tag(sp).putInt("ask", COMING_IN);
        }
    }

    /** Lets somebody choose again. */
    public static void again(ServerPlayer sp) {
        tag(sp).putBoolean("again", true);
        open(sp);
    }

    /** From the player's screen, so nothing in it is trusted. */
    public static boolean choose(ServerPlayer sp, int which) {
        Kin k = Kin.at(which);
        if (k == Kin.REAPER && tag(sp).getBoolean(FACED)) { // that's already been settled
            k = Kin.BEARER;
        } else if (k == Kin.BEARER) {
            return false;
        }
        if (k == Kin.NONE || !may(sp) || ZanpakutoStore.get(sp.server).of(sp.getUUID()).isEmpty()) {
            return false;
        }
        CompoundTag t = tag(sp);
        if (of(sp) != Kin.NONE) {
            if (k == of(sp)) { // nothing changes, and nothing is used up
                t.remove("again");
                return false;
            }
            if (!sp.isCreative() && !UnwrittenName.spend(sp)) {
                t.remove("again");
                return false;
            }
        }
        become(sp, k);
        return true;
    }

    static void become(ServerPlayer sp, Kin k) {
        CompoundTag t = tag(sp);
        t.putString("is", k.name());
        t.remove("again");
        t.remove("ask");
        t.remove("released");
        t.remove("still");
        t.remove("mask");
        t.remove("form");
        refresh(sp);
        if (k == Kin.HOLLOW && stage(sp) >= 2) {
            grew(sp);
        }
        Realms.mark(sp, "kin");
        sync(sp);
        sp.sendSystemMessage(Component.translatable("kin.ssbleach.now", k.title()));
        sp.sendSystemMessage(Component.translatable(k.key() + ".welcome").withStyle(ChatFormatting.GRAY));
        ServerLevel w = sp.serverLevel();
        w.sendParticles(Spark.glow(k.color, 2.4f), sp.getX(), sp.getY() + 1, sp.getZ(), 50, 0.6, 0.9, 0.6, 0.08);
        w.playSound(null, sp.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.7f, 1.3f);
    }

    /** An operator's word for it, whoever they were before. */
    public static void make(ServerPlayer sp, Kin k) {
        if (k == Kin.BEARER) {
            tag(sp).putBoolean(FACED, true);
        }
        become(sp, k);
    }

    /** All three deeds, as if they'd been done. */
    public static void allDeeds(ServerPlayer sp) {
        Kin k = of(sp);
        for (int n = 0; n < 3 && k != Kin.NONE; n++) {
            did(sp, k, n, k.needs(n));
        }
    }

    /** Nothing of theirs has to rest any longer. */
    public static void rested(ServerPlayer sp) {
        CompoundTag t = tag(sp);
        t.remove("rest");
        t.remove("form_rest");
        t.remove("mask_rest");
    }

    static void forget(ServerPlayer sp) {
        Realms.kept(sp).remove(KIN);
        refresh(sp);
        sync(sp);
    }

    /** A Maskbearer lets the rest of themselves have it as well. */
    public static void lend(ServerPlayer sp, int ticks) {
        if (of(sp) == Kin.BEARER) {
            CompoundTag t = tag(sp);
            t.putLong("mask", Math.max(t.getLong("mask"), now(sp) + ticks));
            t.putLong("mask_rest", Math.max(t.getLong("mask_rest"), now(sp) + ticks + Mastery.rests(sp) / 2));
        }
    }

    // ---- deeds

    static void did(ServerPlayer sp, Kin who, int n, int by) {
        if (of(sp) != who || by <= 0) {
            return;
        }
        int was = deed(sp, n), need = who.needs(n);
        if (was >= need) {
            return;
        }
        int[] d = {deed(sp, 0), deed(sp, 1), deed(sp, 2)};
        d[n] = Math.min(need, was + by);
        tag(sp).putIntArray("deeds_" + who.id(), d);
        if (d[n] < need) {
            return;
        }
        sp.sendSystemMessage(Component.translatable("kin.ssbleach.deed", Component.translatable(who.key() + ".deed." + (n + 1))).withStyle(ChatFormatting.GOLD));
        sp.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8f, 1.2f);
        Realms.mark(sp, "deed");
        give(sp, new ItemStack(ModItems.REISHI_DUST.get(), 16));
        give(sp, new ItemStack(ModItems.SOUL_CANDY.get(), 4));
        if (n == 0) {
            try {
                LoreBooks.Book b = LoreBooks.get(SsBleach.id("kin/" + who.id()));
                if (b != null && !LoreBooks.hasSeen(sp, b.id())) {
                    give(sp, LoreBooks.stack(b));
                }
            } catch (LinkageError changed) {
                SsBleach.LOG.warn("Shadow Slave's lore has changed: no book for a deed", changed);
            }
        }
        if (master(sp)) {
            sp.sendSystemMessage(Component.translatable("kin.ssbleach.master", who.title()).withStyle(ChatFormatting.GOLD));
            if (!tag(sp).getBoolean("named_" + who.id())) {
                tag(sp).putBoolean("named_" + who.id(), true);
                give(sp, new ItemStack(ModItems.UNWRITTEN_NAME.get()));
            }
            Realms.mark(sp, "kin_master");
        }
    }

    private static void grew(ServerPlayer sp) {
        did(sp, Kin.HOLLOW, 2, stage(sp) - deed(sp, 2));
    }

    static void give(ServerPlayer p, ItemStack s) {
        if (!p.getInventory().add(s)) {
            p.drop(s, false);
        }
    }

    // ---- the power

    /** @return true if it was used */
    public static boolean power(ServerPlayer sp) {
        Kin k = of(sp);
        if (k == Kin.NONE || !sp.isAlive() || sp.isSpectator() || Voice.blocks(sp, POWER)) {
            return false;
        }
        if (k == Kin.BEARER && sp.isShiftKeyDown()) {
            return mask(sp, false);
        }
        if (sp.isShiftKeyDown() && (k == Kin.WAKEFUL || k == Kin.KEEPSAKER && Keepsake.held(sp))) {
            return form(sp, k);
        }
        long left = tag(sp).getLong("rest") - now(sp);
        if (left > 0) {
            sp.displayClientMessage(Component.translatable("kin.ssbleach.resting", (left + 19) / 20), true);
            return false;
        }
        if (k == Kin.KEEPSAKER && !Keepsake.ready(sp)) {
            return false; // it took a keepsake just now, or said why it can't
        }
        float cost = COST[k.ordinal()];
        if (!sp.isCreative() && PlayerSoulApi.essence(sp) < cost) {
            sp.displayClientMessage(Component.translatable("zanpakuto.ssbleach.essence", (int) cost), true);
            return false;
        }
        boolean done = switch (k) {
            case REAPER, BEARER -> still(sp);
            case HOLLOW -> howl(sp);
            case UNMASKED -> release(sp);
            case WAKEFUL -> gather(sp);
            case KEEPSAKER -> Keepsake.step(sp);
            default -> false;
        };
        if (!done) {
            return false;
        }
        if (!sp.isCreative()) {
            PlayerSoulApi.setEssence(sp, PlayerSoulApi.essence(sp) - cost);
        }
        tag(sp).putLong("rest", now(sp) + Math.round(REST[k.ordinal()] * (master(sp) ? MASTERY : 1) * Evolution.RESTS[Evolution.of(sp)] * (Evolution.is(sp, Kin.KEEPSAKER, 1) ? 0.6f : 1) * (k == Kin.KEEPSAKER && formed(sp) ? 0.5f : 1)));
        if (sp.level().dimension() == com.ssbleach.palace.Palace.LEVEL) {
            Voice.used(sp, POWER);
        }
        return true;
    }

    /** The other two who can let go. */
    private static boolean form(ServerPlayer sp, Kin k) {
        CompoundTag t = tag(sp);
        if (Power.steps(sp) < 1) {
            sp.displayClientMessage(Component.translatable("kin.ssbleach.form.rank"), true);
            return false;
        }
        long left = t.getLong("form_rest") - now(sp);
        if (left > 0) {
            sp.displayClientMessage(Component.translatable("kin.ssbleach.form.resting", (left + 19) / 20), true);
            return false;
        }
        if (!sp.isCreative()) {
            if (PlayerSoulApi.essence(sp) < FORM_COST) {
                sp.displayClientMessage(Component.translatable("zanpakuto.ssbleach.essence", (int) FORM_COST), true);
                return false;
            }
            PlayerSoulApi.setEssence(sp, PlayerSoulApi.essence(sp) - FORM_COST);
        }
        t.putLong("form", now(sp) + FORM);
        t.putLong("form_rest", now(sp) + Math.round(FORM_REST * (master(sp) ? MASTERY : 1)));
        if (k == Kin.WAKEFUL) {
            sp.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, FORM, 0, false, false, true));
        }
        ServerLevel w = sp.serverLevel();
        w.sendParticles(Spark.glow(k.color, 3), sp.getX(), sp.getY() + 1, sp.getZ(), 60, 0.6, 1, 0.6, 0.12);
        w.playSound(null, sp.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1, k == Kin.WAKEFUL ? 1.8f : 1.2f);
        w.playSound(null, sp.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.5f, 0.8f);
        changed(sp);
        if (sp.level().dimension() == com.ssbleach.palace.Palace.LEVEL) {
            Voice.used(sp, POWER);
        }
        return true;
    }

    /** On, or off again early. Whatever's left of it comes off its rest. */
    static boolean mask(ServerPlayer sp, boolean itself) {
        CompoundTag t = tag(sp);
        if (masked(sp)) {
            int rest = Mastery.rests(sp);
            long left = Math.min(Mastery.lasts(sp), t.getLong("mask") - now(sp));
            t.remove("mask");
            t.putLong("mask_rest", now(sp) + rest - left * (rest / 2) / Mastery.lasts(sp));
            sp.serverLevel().playSound(null, sp.blockPosition(), Sounds.MASK_ROT.get(), SoundSource.PLAYERS, 1, 1);
            refresh(sp);
            sync(sp);
            return true;
        }
        long left = t.getLong("mask_rest") - now(sp);
        boolean ever = Mastery.forever(sp);
        if (left > 0 && !ever) {
            if (itself) {
                return false;
            }
            sp.displayClientMessage(Component.translatable("kin.ssbleach.bearer.resting", (left + 19) / 20), true);
            return false;
        }
        if (com.ssbleach.ichigo.HollowState.masked(sp)) {
            sp.displayClientMessage(Component.translatable("kin.ssbleach.bearer.one"), true);
            return false;
        }
        if (!sp.isCreative() && !ever && !itself) {
            if (PlayerSoulApi.essence(sp) < MASK_COST) {
                sp.displayClientMessage(Component.translatable("zanpakuto.ssbleach.essence", (int) MASK_COST), true);
                return false;
            }
            PlayerSoulApi.setEssence(sp, PlayerSoulApi.essence(sp) - MASK_COST);
        }
        t.putLong("mask", Mastery.until(sp, now(sp)));
        t.putLong("mask_rest", ever ? 0 : now(sp) + Mastery.lasts(sp) + Math.round(Mastery.rests(sp) * (master(sp) ? MASTERY : 1)));
        Mastery.tell(sp, itself);
        did(sp, Kin.BEARER, 0, 1);
        ServerLevel w = sp.serverLevel();
        w.playSound(null, sp.blockPosition(), Sounds.MASK_ON.get(), SoundSource.PLAYERS, 1, 1);
        if (itself) {
            w.playSound(null, sp.blockPosition(), Sounds.HOLLOW_ROAR.get(), SoundSource.PLAYERS, 0.8f, 1.15f);
        }
        refresh(sp);
        sync(sp);
        if (sp.level().dimension() == com.ssbleach.palace.Palace.LEVEL) {
            Voice.used(sp, POWER);
        }
        return true;
    }

    /** It's theirs now: if it's on, it stays on. */
    static void stay(ServerPlayer sp) {
        if (masked(sp)) {
            tag(sp).putLong("mask", Mastery.EVER);
            tag(sp).remove("mask_rest");
        }
    }

    static void loosen(ServerPlayer sp) {
        if (masked(sp)) {
            tag(sp).putLong("mask", Math.min(tag(sp).getLong("mask"), now(sp) + Mastery.lasts(sp)));
        }
    }

    /** Stand quite still for a moment. The next blow with your own blade lands half again as hard. */
    private static boolean still(ServerPlayer sp) {
        tag(sp).putLong("still", now(sp) + READY);
        sp.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 80, 0, false, false, true));
        Conjured.make(sp.serverLevel(), Conjured.Kind.RIPPLE, sp.position().add(0, 0.1, 0), 0, null, 12, 2.4f, null).painted(Kin.REAPER.color, 0xFFFFFF, 1);
        sp.serverLevel().playSound(null, sp.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.5f, 0.8f);
        return true;
    }

    private static boolean howl(ServerPlayer sp) {
        int st = stage(sp);
        boolean far = Evolution.is(sp, Kin.HOLLOW, 2);
        double r = 4 + st + (far ? 3 : 0);
        ServerLevel w = sp.serverLevel();
        List<LivingEntity> near = Foes.around(sp, sp.position(), r);
        for (LivingEntity e : near) {
            e.hurt(sp.damageSources().playerAttack(sp), (3 + 2 * st) * (far ? 1.6f : 1) * Power.scale(sp));
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, st - 1), sp);
            e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 0), sp);
            e.knockback(0.6 + 0.2 * st, sp.getX() - e.getX(), sp.getZ() - e.getZ());
        }
        did(sp, Kin.HOLLOW, 1, near.size());
        Conjured.make(w, Conjured.Kind.RIPPLE, sp.position().add(0, 0.1, 0), 0, null, 14, (float) r, null).painted(Kin.HOLLOW.color, 0xFFFFFF, 1);
        w.playSound(null, sp.blockPosition(), Sounds.HOLLOW_ROAR.get(), SoundSource.PLAYERS, 0.8f, Sounds.near(1.35f - 0.2f * st));
        return true;
    }

    private static boolean release(ServerPlayer sp) {
        tag(sp).putLong("released", now(sp) + RELEASE + (own(sp) ? RELEASE / 2 : 0) + (Evolution.is(sp, Kin.UNMASKED, 1) ? RELEASE / 2 : 0));
        did(sp, Kin.UNMASKED, 0, 1);
        ServerLevel w = sp.serverLevel();
        w.sendParticles(Spark.glow(Kin.UNMASKED.color, 3), sp.getX(), sp.getY() + 1, sp.getZ(), 70, 0.7, 1, 0.7, 0.14);
        w.playSound(null, sp.blockPosition(), Sounds.MASK_ON.get(), SoundSource.PLAYERS, 1, 1);
        w.playSound(null, sp.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1, 1.4f);
        Foes.around(sp, sp.position(), 4).forEach(e -> e.knockback(1, sp.getX() - e.getX(), sp.getZ() - e.getZ()));
        refresh(sp);
        sync(sp);
        return true;
    }

    private static boolean gather(ServerPlayer sp) {
        tag(sp).putInt("gather", 5);
        sp.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 100, 1, false, false, true));
        sp.serverLevel().playSound(null, sp.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.5f, 1.5f);
        return true;
    }

    // ---- what each kin is always worth

    private static void set(ServerPlayer sp, Attribute what, double amount, Operation how) {
        AttributeInstance a = sp.getAttribute(what);
        if (a == null) {
            return;
        }
        UUID id = UUID.nameUUIDFromBytes(("ssbleach kin " + what.getDescriptionId()).getBytes());
        AttributeModifier is = a.getModifier(id);
        if (is != null && is.getAmount() == amount) {
            return;
        }
        a.removeModifier(id);
        if (amount != 0) {
            a.addTransientModifier(new AttributeModifier(id, "Kin", amount, how));
        }
    }

    static void refresh(ServerPlayer sp) {
        Kin k = of(sp);
        int st = stage(sp);
        boolean hollow = k == Kin.HOLLOW, hard = k == Kin.UNMASKED, loose = released(sp), mask = masked(sp), ace = com.ssbleach.zanpakuto.Ace.on(sp), whole = k == Kin.KEEPSAKER && formed(sp), coat = k == Kin.REAPER && com.ssbleach.zanpakuto.Release.inBankai(sp);
        set(sp, Attributes.MAX_HEALTH, hollow ? st == 1 ? -4 : st == 2 ? 2 : 6 : 0, Operation.ADDITION);
        set(sp, Attributes.ATTACK_DAMAGE, hollow ? st : 0, Operation.ADDITION);
        set(sp, Attributes.MOVEMENT_SPEED, (hollow ? 0.04 * st : loose || mask ? 0.12 : coat || k == Kin.WAKEFUL && formed(sp) ? 0.1 : 0) + (ace ? 0.2 : 0), Operation.MULTIPLY_BASE);
        set(sp, Attributes.ARMOR, (hard ? loose ? 9 : 4 : whole ? 5 : coat ? 4 : 0) + (ace ? hard ? 12 : 6 : 0), Operation.ADDITION);
        set(sp, Attributes.ARMOR_TOUGHNESS, (hard ? loose ? 5 : 2 : whole || coat ? 2 : 0) + (ace ? 4 : 0), Operation.ADDITION);
        set(sp, Attributes.KNOCKBACK_RESISTANCE, ace ? hard ? 1 : 0.6 : loose ? 0.4 : 0, Operation.ADDITION);
        Evolution.refresh(sp);
        if (sp.getHealth() > sp.getMaxHealth()) {
            sp.setHealth(sp.getMaxHealth());
        }
    }

    /** Tells everyone who can see them what they look like. */
    static void sync(ServerPlayer sp) {
        Net.showKin(sp, of(sp).ordinal(), look(sp), paint(sp));
    }

    /** What to draw: a Hollow's stage, or 1 for an open mask or a keepsake that's awake. */
    static int look(ServerPlayer sp) {
        return shape(sp) + (com.ssbleach.zanpakuto.Release.inBankai(sp) ? BANKAI : 0) + (com.ssbleach.zanpakuto.Ace.on(sp) ? ACE : 0) + (com.ssbleach.ichigo.HollowState.masked(sp) ? FACE : 0) + PART * Mastery.part(sp) + WORLD * tag(sp).getInt("world") + EVOLVED * (of(sp) == Kin.NONE ? 0 : Evolution.of(sp));
    }

    /** Added to a look while their own Bankai lasts. */
    public static final int BANKAI = 16;
    /** The same, while they use the last thing they have. */
    public static final int ACE = 32;
    /** And while Ichigo's Hollow Mask is on, whatever else they are. */
    public static final int FACE = 64;
    /** How much of it has grown: this many times {@link Mastery#part}. */
    public static final int PART = 128;
    /** While an Aspect's Bankai lasts: this many times {@link com.ssbleach.zanpakuto.Scenes#worn}. */
    public static final int WORLD = 1024;
    /** How far they've evolved: this many times {@link Evolution#of}. */
    public static final int EVOLVED = WORLD * 64;

    /** Whose world somebody who looks like this has round them, from 1, or 0. */
    public static int world(int look) {
        return look / WORLD % 64;
    }

    private static int shape(ServerPlayer sp) {
        return switch (of(sp)) {
            case HOLLOW -> stage(sp);
            case UNMASKED -> (released(sp) ? 1 : 0) + (own(sp) ? 2 : 0);
            case BEARER -> masked(sp) ? 1 : 0;
            case KEEPSAKER -> formed(sp) ? 2 : Keepsake.held(sp) ? 1 : 0;
            case WAKEFUL -> formed(sp) ? 1 : 0;
            default -> 0;
        };
    }

    // ---- events

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer sp)) {
            return;
        }
        int world = com.ssbleach.zanpakuto.Scenes.worn(sp);
        if (world != tag(sp).getInt("world")) { // it shows itself at the height of the scene, not before
            tag(sp).putInt("world", world);
            sync(sp);
            if (world > 0 && com.ssbleach.zanpakuto.Forms.on(sp) == null) { // a form does that itself, once it's there
                com.ssbleach.zanpakuto.Scenes.opened(sp, world);
            }
        }
        if (sp.tickCount % 5 == 0) {
            int seen = of(sp).ordinal() * EVOLVED * 8 + look(sp);
            if (seen != tag(sp).getInt("seen")) { // grew up, sealed itself again, or put the keepsake away
                tag(sp).putInt("seen", seen);
                refresh(sp);
                sync(sp);
            }
        }
        CompoundTag t = tag(sp);
        if (t.contains("ask")) {
            int left = t.getInt("ask") - 1;
            t.putInt("ask", left);
            if (left <= 0) {
                t.remove("ask");
                if (sp.isAlive() && may(sp)) {
                    open(sp);
                }
            }
        }
        if (sp.tickCount % 20 != 3 || !sp.isAlive()) {
            return;
        }
        refresh(sp);
        Evolution.each(sp);
        Kin k = of(sp);
        if (k == Kin.HOLLOW) {
            grew(sp);
        }
        if (Inside.way(sp) == Inside.OPEN && !t.getBoolean("called_" + k.id())) { // once for each
            t.putBoolean("called_" + k.id(), true);
            sp.sendSystemMessage(Component.translatable("within.ssbleach." + k.id() + ".calls").withStyle(ChatFormatting.GOLD));
            sp.playNotifySound(SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.5f, 0.6f);
        }
        if (k == Kin.BEARER && t.contains("mask")) {
            long m = t.getLong("mask") - now(sp);
            if (m > 0 && com.ssbleach.ichigo.HollowState.masked(sp)) { // the other one goes on over it
                mask(sp, false);
            } else if (m <= 0) { // it slides off by itself, and that's tiring
                t.remove("mask");
                if (Mastery.level(sp) < 5) {
                    sp.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 0, false, false, true));
                }
                sp.serverLevel().playSound(null, sp.blockPosition(), Sounds.MASK_ROT.get(), SoundSource.PLAYERS, 1, 1);
                refresh(sp);
                sync(sp);
            } else {
                for (ServerPlayer o : sp.serverLevel().players()) { // whoever wears it has it right in front of their eyes
                    if (o != sp) {
                        sp.serverLevel().sendParticles(o, Spark.glow(0x101018, 0.7f), false, sp.getX(), sp.getY() + 1.3, sp.getZ(), 4, 0.3, 0.5, 0.3, 0.02);
                    }
                }
            }
        }
        if (k == Kin.WAKEFUL) {
            float most = PlayerSoulApi.maxEssence(sp), more = most * (Evolution.is(sp, Kin.WAKEFUL, 1) ? 0.01f : 0.004f);
            int g = t.getInt("gather");
            if (g > 0) {
                t.putInt("gather", g - 1);
                more += most * 0.05f;
                sp.serverLevel().sendParticles(Spark.glow(Kin.WAKEFUL.color, 1.6f), sp.getX(), sp.getY() + 1, sp.getZ(), 14, 1.2, 0.9, 1.2, 0.02);
            }
            if (PlayerSoulApi.essence(sp) < most) {
                PlayerSoulApi.setEssence(sp, Math.min(most, PlayerSoulApi.essence(sp) + more));
            }
        }
        if (formed(sp)) {
            sp.serverLevel().sendParticles(Spark.glow(k.color, 1.5f), sp.getX(), sp.getY() + 1, sp.getZ(), 5, 0.5, 0.8, 0.5, 0.03);
        }
        if (released(sp)) {
            sp.serverLevel().sendParticles(Spark.glow(Kin.UNMASKED.color, 1.5f), sp.getX(), sp.getY() + 1, sp.getZ(), 5, 0.4, 0.7, 0.4, 0.03);
        }
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent e) {
        if (e.getSource().getEntity() instanceof ServerPlayer sp && e.getEntity() != sp) {
            Kin k = of(sp);
            if (reaper(k) && ZanpakutoItem.ownedBy(sp.getMainHandItem(), sp)) {
                float by = Evolution.is(sp, Kin.REAPER, 2) ? 1.2f : OWN;
                boolean felt = false;
                if (tag(sp).getLong("still") > now(sp)) {
                    tag(sp).remove("still");
                    by *= Evolution.is(sp, Kin.REAPER, 1) ? 1.9f : STILL;
                    felt = true;
                    did(sp, Kin.REAPER, 1, 1);
                    Vec3 at = e.getEntity().getBoundingBox().getCenter();
                    sp.serverLevel().sendParticles(Spark.glow(k.color, 2.2f), at.x, at.y, at.z, 24, 0.3, 0.4, 0.3, 0.12);
                    sp.serverLevel().playSound(null, sp.blockPosition(), SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 1, 0.7f);
                }
                e.setAmount(e.getAmount() * by);
                if (felt) {
                    Evolution.around(sp, e.getEntity(), e.getAmount());
                }
            } else if (released(sp)) {
                e.setAmount(e.getAmount() * (Evolution.is(sp, Kin.UNMASKED, 3) ? 1.45f : LOOSED));
            } else if (k == Kin.KEEPSAKER && formed(sp)) {
                e.setAmount(e.getAmount() * (Evolution.is(sp, Kin.KEEPSAKER, 2) ? 1.45f : WHOLE));
            }
            if (masked(sp)) {
                boolean deep = Evolution.is(sp, Kin.BEARER, 3);
                e.setAmount(e.getAmount() * (Evolution.is(sp, Kin.BEARER, 2) ? 1.45f : MASK_HITS));
                sp.heal(Math.min(deep ? 6 : 3, e.getAmount() * MASK_HEALS * (deep ? 2 : 1)));
            }
        }
        if (e.getEntity() instanceof ServerPlayer sp && masked(sp)) {
            e.setAmount(e.getAmount() * (Evolution.is(sp, Kin.BEARER, 3) ? 0.7f : MASK_TAKES));
        }
        if (e.getEntity() instanceof ServerPlayer sp && of(sp) == Kin.WAKEFUL && Evolution.of(sp) < 2 && e.getSource().getEntity() instanceof Hollow) {
            e.setAmount(e.getAmount() * FRAIL);
        }
    }

    private static boolean boss(LivingEntity e) {
        return e.getMaxHealth() >= 250 && e instanceof Hollow;
    }

    @SubscribeEvent
    public static void onKill(LivingDeathEvent e) {
        LivingEntity dead = e.getEntity();
        if (!(e.getSource().getEntity() instanceof ServerPlayer sp) || dead == sp || e.isCanceled() || !(dead instanceof net.minecraft.world.entity.monster.Enemy)) {
            return;
        }
        boolean own = ZanpakutoItem.ownedBy(sp.getMainHandItem(), sp), hollow = dead instanceof Hollow;
        switch (of(sp)) {
            case REAPER -> {
                did(sp, Kin.REAPER, 0, own && hollow ? 1 : 0);
                did(sp, Kin.REAPER, 2, own && boss(dead) ? 1 : 0);
            }
            case HOLLOW -> {
                sp.heal(Math.min(2 + 2 * stage(sp), dead.getMaxHealth() * 0.1f) * (Evolution.is(sp, Kin.HOLLOW, 1) ? 1.75f : 1));
                Vec3 at = dead.getBoundingBox().getCenter(), way = sp.getBoundingBox().getCenter().subtract(at);
                for (int i = 1; i <= 8; i++) {
                    Vec3 p = at.add(way.scale(i / 8.0));
                    sp.serverLevel().sendParticles(Spark.glow(Kin.HOLLOW.color, 1.4f), p.x, p.y, p.z, 1, 0.08, 0.08, 0.08, 0);
                }
                did(sp, Kin.HOLLOW, 0, 1);
            }
            case BEARER -> {
                if (masked(sp)) {
                    did(sp, Kin.BEARER, 1, 1);
                    did(sp, Kin.BEARER, 2, boss(dead) ? 1 : 0);
                }
            }
            case UNMASKED -> {
                if (own(sp)) { // some of it never left
                    sp.heal(Math.min(3, dead.getMaxHealth() * 0.05f));
                }
                if (released(sp)) {
                    did(sp, Kin.UNMASKED, 1, 1);
                    did(sp, Kin.UNMASKED, 2, boss(dead) ? 1 : 0);
                }
            }
            case WAKEFUL -> {
                did(sp, Kin.WAKEFUL, 1, own && dead.distanceTo(sp) >= 20 ? 1 : 0);
                did(sp, Kin.WAKEFUL, 2, hollow ? 1 : 0);
            }
            case KEEPSAKER -> did(sp, Kin.KEEPSAKER, 1, Keepsake.held(sp) ? 1 : 0);
            default -> { }
        }
    }

    /** An arrow from a Wakeful's own bow found somebody. */
    public static void struck(ServerPlayer sp) {
        did(sp, Kin.WAKEFUL, 0, 1);
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp) {
            refresh(sp);
            sync(sp);
            if (of(sp) == Kin.NONE && ZanpakutoStore.get(sp.server).of(sp.getUUID()).isPresent()) {
                tag(sp).putInt("ask", 100); // somebody who had their blade before there was a choice
            }
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp) {
            if (!e.isEndConquered()) {
                tag(sp).remove("released");
                if (!Mastery.forever(sp)) {
                    tag(sp).remove("mask");
                }
                tag(sp).remove("form");
            }
            refresh(sp);
            sync(sp);
            if (!e.isEndConquered()) {
                sp.setHealth(sp.getMaxHealth());
            }
        }
    }

    @SubscribeEvent
    public static void onMoved(PlayerEvent.PlayerChangedDimensionEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp) {
            sync(sp);
            if (of(sp) == Kin.NONE && ZanpakutoStore.get(sp.server).of(sp.getUUID()).isPresent()) {
                tag(sp).putInt("ask", COMING_IN);
            }
        }
    }

    @SubscribeEvent
    public static void onSeen(PlayerEvent.StartTracking e) {
        if (e.getTarget() instanceof ServerPlayer seen && e.getEntity() instanceof ServerPlayer by) {
            Net.showKinTo(by, seen, of(seen).ordinal(), look(seen), paint(seen));
        }
    }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent e) {
        var set = Commands.literal("set");
        for (Kin k : Kin.values()) {
            if (k != Kin.NONE) {
                set.then(Commands.literal(k.id()).executes(c -> {
                    if (k == Kin.BEARER) {
                        tag(c.getSource().getPlayerOrException()).putBoolean(FACED, true);
                    }
                    become(c.getSource().getPlayerOrException(), k);
                    return 1;
                }));
            }
        }
        e.getDispatcher().register(Commands.literal("ssbleach").then(Commands.literal("race").executes(c -> {
            ServerPlayer sp = c.getSource().getPlayerOrException();
            if (ZanpakutoStore.get(sp.server).of(sp.getUUID()).isEmpty()) {
                c.getSource().sendFailure(Component.translatable("kin.ssbleach.no_blade"));
                return 0;
            }
            open(sp);
            return 1;
        }).then(Commands.literal("within").executes(c -> {
            Component no = Inside.begin(c.getSource().getPlayerOrException());
            if (no != null) {
                c.getSource().sendFailure(no);
            }
            return no == null ? 1 : 0;
        })).then(set.requires(s -> s.hasPermission(2))).then(Commands.literal("reset").requires(s -> s.hasPermission(2)).then(Commands.argument("player", EntityArgument.player()).executes(c -> {
            ServerPlayer who = EntityArgument.getPlayer(c, "player");
            forget(who);
            c.getSource().sendSuccess(() -> Component.translatable("kin.ssbleach.reset", who.getDisplayName()), true);
            return 1;
        })))));
    }
}
