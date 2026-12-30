package com.ssbleach.kin;

import com.ssbleach.SsBleach;
import com.ssbleach.combat.Foes;
import com.ssbleach.combat.Ongoing;
import com.ssbleach.combat.Power;
import com.ssbleach.fx.Conjured;
import com.ssbleach.fx.Sounds;
import com.ssbleach.fx.Spark;
import com.ssbleach.hollow.Hollow;
import com.ssbleach.hollow.VastoLorde;
import com.ssbleach.item.ModItems;
import com.ssbleach.realm.Realms;
import com.ssbleach.squad.Squads;
import com.ssbleach.zanpakuto.ZanpakutoItem;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The Hogyoku: nine fragments make one, and it lets somebody be more of whatever they already are, three times over. It stays with them, whatever race they are later.
 * What each race gets out of each step is asked for from {@link Kindred}, and listed in tools/hogyoku.py.
 */
@Mod.EventBusSubscriber(modid = SsBleach.ID)
public final class Evolution {
    public static final int LAST = 3;
    /** By step, from the first: how many it takes, and the rank it asks for. */
    static final int[] TAKES = {1, 1, 2}, STEPS = {1, 2, 3};
    /** What every race gets, by how far they've come. */
    static final int[] HEALTH = {0, 4, 8, 14}, HITS = {0, 2, 4, 7}, SKIN = {0, 2, 4, 6};
    static final float[] RESTS = {1, 0.9f, 0.8f, 0.65f};
    /** Fragments: from a boss the first time, and from every one after that. */
    static final int FIRST = 3;
    private static final String SAVED = "held_on", IS = "evolved", ASKED = "asked", K = "evolve.ssbleach.";
    private static final int SAVES = 12000, SURE = 120;

    private Evolution() {
    }

    /** 0 to 3. */
    public static int of(Player p) {
        return Math.min(LAST, Kindred.tag(p).getInt(IS));
    }

    static boolean is(Player p, Kin k, int step) {
        return Kindred.of(p) == k && of(p) >= step;
    }

    public static Component name(int step) {
        return Component.translatable(K + "step." + step);
    }

    public static void set(ServerPlayer sp, int step) {
        Kindred.tag(sp).putInt(IS, Math.max(0, Math.min(LAST, step)));
        Kindred.changed(sp);
    }

    // ---- what it's worth

    private static void set(ServerPlayer sp, Attribute what, double amount) {
        AttributeInstance a = sp.getAttribute(what);
        if (a == null) {
            return;
        }
        UUID id = UUID.nameUUIDFromBytes(("ssbleach evolved " + what.getDescriptionId()).getBytes());
        AttributeModifier is = a.getModifier(id);
        if (is != null && is.getAmount() == amount) {
            return;
        }
        a.removeModifier(id);
        if (amount != 0) {
            a.addTransientModifier(new AttributeModifier(id, "Evolved", amount, Operation.ADDITION));
        }
    }

    static void refresh(ServerPlayer sp) {
        int e = Kindred.of(sp) == Kin.NONE ? 0 : of(sp);
        set(sp, Attributes.MAX_HEALTH, HEALTH[e]);
        set(sp, Attributes.ATTACK_DAMAGE, HITS[e]);
        set(sp, Attributes.ARMOR, SKIN[e]);
    }

    /** Once a second. */
    static void each(ServerPlayer sp) {
        if (is(sp, Kin.HOLLOW, 3) && sp.getHealth() < sp.getMaxHealth()) { // it just closes
            sp.heal(sp.getMaxHealth() * 0.01f);
        }
    }

    /** After Stillness, the last step of a Reaper's: whoever stood next to them felt it too. */
    static void around(ServerPlayer sp, LivingEntity hit, float by) {
        if (!is(sp, Kin.REAPER, 3)) {
            return;
        }
        Vec3 at = hit.getBoundingBox().getCenter();
        Conjured.make(sp.serverLevel(), Conjured.Kind.RIPPLE, hit.position().add(0, 0.1, 0), 0, null, 12, 4.5f, null).painted(Kin.REAPER.color, 0xFFFFFF, 1);
        for (LivingEntity e : Foes.around(sp, at, 4.5)) {
            if (e != hit) {
                e.hurt(sp.damageSources().playerAttack(sp), by * 0.5f);
            }
        }
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent e) {
        if (e.getSource().getEntity() instanceof ServerPlayer sp && e.getEntity() != sp && is(sp, Kin.WAKEFUL, 3) && ZanpakutoItem.ownedBy(sp.getMainHandItem(), sp) && e.getEntity().distanceTo(sp) >= 12) {
            e.setAmount(e.getAmount() * 1.3f);
        }
        if (e.getEntity() instanceof ServerPlayer sp && is(sp, Kin.UNMASKED, 2) && !e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            e.setAmount(e.getAmount() * 0.88f);
        }
    }

    /** Something they never threw away won't let them go, either. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onLast(LivingDamageEvent e) {
        if (e.isCanceled() || !(e.getEntity() instanceof ServerPlayer sp) || sp.isCreative() || sp.isSpectator() || e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY) || e.getAmount() < sp.getHealth() || !is(sp, Kin.KEEPSAKER, 3)) {
            return;
        }
        long now = sp.server.overworld().getGameTime();
        if (Kindred.tag(sp).getLong(SAVED) > now) {
            return;
        }
        Kindred.tag(sp).putLong(SAVED, now + SAVES);
        e.setAmount(0);
        sp.setHealth(Math.max(sp.getHealth(), sp.getMaxHealth() * 0.4f));
        sp.invulnerableTime = 40;
        sp.sendSystemMessage(Component.translatable(K + "held").withStyle(s -> s.withColor(Kin.KEEPSAKER.color)));
        sp.serverLevel().sendParticles(Spark.glow(Kin.KEEPSAKER.color, 2.6f), sp.getX(), sp.getY() + 1, sp.getZ(), 60, 0.5, 0.9, 0.5, 0.12);
        sp.serverLevel().playSound(null, sp.blockPosition(), Sounds.HEARTBEAT.get(), SoundSource.PLAYERS, 2, 1);
    }

    // ---- fragments

    /** They were in the fight, and it's over. */
    public static void beaten(ServerPlayer sp, int boss, int level) {
        String key = "fragments_" + boss;
        boolean first = !Kindred.tag(sp).getBoolean(key);
        Kindred.tag(sp).putBoolean(key, true);
        found(sp, (first ? FIRST : 1) + level / 2);
    }

    /** Straight into their hands: nothing more to lie about on the ground. */
    public static void found(ServerPlayer sp, int n) {
        if (n <= 0) {
            return;
        }
        Squads.give(sp, ModItems.HOGYOKU_FRAGMENT.get(), n);
        Realms.mark(sp, "fragment");
        sp.sendSystemMessage(Component.translatable(K + "found", n).withStyle(s -> s.withColor(0xB79CFF)));
        sp.playNotifySound(net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.4f, 0.7f);
    }

    /** How likely one of them had a piece in it: the bigger, the likelier. */
    static float odds(LivingEntity e) {
        return !(e instanceof Hollow) ? 0 : e.getMaxHealth() >= 140 ? 0.06f : e.getMaxHealth() >= 60 ? 0.025f : 0.008f;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onKill(LivingDeathEvent e) {
        if (e.isCanceled() || !(e.getSource().getEntity() instanceof ServerPlayer sp) || !(e.getEntity() instanceof Hollow h)) {
            return;
        }
        if (h instanceof VastoLorde) {
            sp.serverLevel().players().stream().filter(p -> p == sp || p.isAlive() && !p.isSpectator() && p.distanceTo(h) < 40).forEach(p -> found(p, 2));
        } else if (!com.ssbleach.zanpakuto.Scenes.bosses().contains(net.minecraft.world.entity.EntityType.getKey(h.getType()).getPath()) && sp.getRandom().nextFloat() < odds(h)) {
            found(sp, 1);
        }
    }

    // ---- the stone

    private static boolean crosses(ServerPlayer sp) {
        Kin k = Kindred.of(sp);
        return k == Kin.REAPER || k == Kin.HOLLOW;
    }

    private static boolean no(ServerPlayer sp, String why, Object... with) {
        sp.displayClientMessage(Component.translatable(K + why, with).withStyle(ChatFormatting.GRAY), true);
        return false;
    }

    /** Asks the first time, and does it the second. @return whether anything came of it */
    public static boolean use(ServerPlayer sp, ItemStack s) {
        Kin k = Kindred.of(sp);
        boolean over = sp.isShiftKeyDown();
        int next = of(sp) + 1;
        if (k == Kin.NONE) {
            return no(sp, "nobody");
        }
        if (over && !crosses(sp)) {
            return no(sp, "no_other_side");
        }
        if (!over && next > LAST) {
            return no(sp, crosses(sp) ? "done.over" : "done");
        }
        int rank = over ? 2 : STEPS[next - 1], takes = over ? 1 : TAKES[next - 1];
        if (Power.steps(sp) < rank) {
            return no(sp, "rank", Component.translatable(K + "rank." + rank));
        }
        if (!sp.isCreative() && s.getCount() < takes) {
            return no(sp, "more", takes);
        }
        var t = Kindred.tag(sp);
        long now = sp.server.overworld().getGameTime();
        String what = (over ? "over" : "step" + next) + k.id();
        if (!t.getString(ASKED).equals(what) || t.getLong(ASKED + "_at") < now) {
            t.putString(ASKED, what);
            t.putLong(ASKED + "_at", now + SURE);
            Kin to = k == Kin.REAPER ? Kin.BEARER : Kin.UNMASKED;
            sp.sendSystemMessage(over ? Component.translatable(K + "ask.over", to.title()) : Component.translatable(K + "ask", k.title(), name(next)).withStyle(ChatFormatting.GOLD));
            if (!over) {
                gains(k, next).forEach(sp::sendSystemMessage);
            }
            sp.displayClientMessage(Component.translatable(K + "sure").withStyle(ChatFormatting.GOLD), true);
            sp.playNotifySound(Sounds.HEARTBEAT.get(), SoundSource.PLAYERS, 1.2f, 0.8f);
            return false;
        }
        t.remove(ASKED);
        if (!sp.isCreative()) {
            s.shrink(takes);
        }
        if (over) {
            Inside.won(sp, k);
            show(sp, of(sp));
        } else {
            t.putInt(IS, next); // it's theirs from here on, whatever happens to the light
            evolved(sp, k, next);
            show(sp, next);
        }
        return true;
    }

    /** What they'll have from it: the same for everybody, and then what's only for them. */
    static List<Component> gains(Kin k, int step) {
        return List.of(Component.translatable(K + "gains", (HEALTH[step] - HEALTH[step - 1]) / 2, HITS[step] - HITS[step - 1], SKIN[step] - SKIN[step - 1]).withStyle(ChatFormatting.GRAY),
                Component.translatable(K + k.id() + "." + step).withStyle(s -> s.withColor(k.color)));
    }

    private static void evolved(ServerPlayer sp, Kin k, int step) {
        Kindred.changed(sp);
        sp.setHealth(sp.getMaxHealth());
        Realms.mark(sp, "evolved");
        Realms.mark(sp, "evolved_" + step);
        MutableComponent who = Component.translatable(K + "now", k.title(), name(step)).withStyle(s -> s.withColor(k.color).withBold(true));
        sp.sendSystemMessage(who);
        gains(k, step).forEach(sp::sendSystemMessage);
        if (step == LAST) {
            sp.server.getPlayerList().getPlayers().stream().filter(p -> p != sp).forEach(p -> p.sendSystemMessage(Component.translatable(K + "seen", sp.getDisplayName(), k.title()).withStyle(s -> s.withColor(k.color))));
        }
    }

    /** It opens over them, and goes in. They can walk about while it does. */
    private static void show(ServerPlayer sp, int step) {
        ServerLevel w = sp.serverLevel();
        int color = Kindred.of(sp).color;
        Conjured orb = Conjured.make(w, Conjured.Kind.ORB, sp.position().add(0, 3, 0), 0, null, 56, 0.5f, null).painted(0x9C7BFF, 0xFFFFFF, 1);
        w.playSound(null, sp.blockPosition(), Sounds.BANKAI_RISE.get(), SoundSource.PLAYERS, 1.2f, 1.2f);
        Ongoing.start(sp, "evolve", n -> {
            double down = Math.min(1, Math.max(0, (n - 26) / 14.0)), up = sp.getY() + 3 - 1.9 * down;
            orb.setPos(sp.getX(), up, sp.getZ());
            orb.setSize((float) (0.5 * (1 - 0.8 * down)));
            for (int i = 0; i < 3; i++) {
                double a = n * 0.42 + i * Math.PI * 2 / 3, r = 2.2 * (1 - n / 44.0) + 0.3;
                w.sendParticles(Spark.glow(i == 0 ? 0xFFFFFF : i == 1 ? color : 0x9C7BFF, 1.6f), sp.getX() + Math.cos(a) * r, sp.getY() + 0.2 + n * 0.06, sp.getZ() + Math.sin(a) * r, 1, 0.04, 0.08, 0.04, 0.01);
            }
            if (n % 13 == 0) {
                w.playSound(null, sp.blockPosition(), Sounds.HEARTBEAT.get(), SoundSource.PLAYERS, 1.6f, 0.8f + n * 0.01f);
            }
            return n < 40;
        }, () -> {
            orb.finish();
            if (!sp.isAlive() || sp.isRemoved()) {
                return;
            }
            for (int i = 0; i <= step; i++) {
                Conjured.make(w, Conjured.Kind.RIPPLE, sp.position().add(0, 0.1 + i * 0.5, 0), 0, null, 14 + 3 * i, 3 + 1.6f * i, null).painted(i % 2 == 0 ? color : 0x9C7BFF, 0xFFFFFF, 1);
            }
            w.sendParticles(Spark.glow(color, 2.8f), sp.getX(), sp.getY() + 1, sp.getZ(), 70, 0.5, 1, 0.5, 0.16);
            w.playSound(null, sp.blockPosition(), Sounds.ULTIMATE.get(), SoundSource.PLAYERS, 1, 1.3f);
        });
    }

    /** One whole one. */
    public static final class Stone extends Item {
        public Stone(Properties p) {
            super(p);
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack s = player.getItemInHand(hand);
            if (player instanceof ServerPlayer sp) {
                Evolution.use(sp, s);
                sp.getCooldowns().addCooldown(this, 10);
            }
            return InteractionResultHolder.sidedSuccess(s, level.isClientSide);
        }

        @Override
        public boolean isFoil(ItemStack s) {
            return false;
        }

        @Override
        public void appendHoverText(ItemStack s, @Nullable Level level, List<Component> out, TooltipFlag flag) {
            out.add(Component.translatable("item.ssbleach.hogyoku.desc").withStyle(ChatFormatting.GRAY));
            out.add(Component.translatable("item.ssbleach.hogyoku.desc.over").withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    /** A ninth of one. */
    public static final class Fragment extends Item {
        public Fragment(Properties p) {
            super(p);
        }

        @Override
        public void appendHoverText(ItemStack s, @Nullable Level level, List<Component> out, TooltipFlag flag) {
            out.add(Component.translatable("item.ssbleach.hogyoku_fragment.desc").withStyle(ChatFormatting.GRAY));
        }
    }
}
