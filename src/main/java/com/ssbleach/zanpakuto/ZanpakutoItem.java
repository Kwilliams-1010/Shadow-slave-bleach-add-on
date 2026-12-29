package com.ssbleach.zanpakuto;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.ssbleach.combat.Power;
import com.ssbleach.realm.Ladder;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** The sword itself. Everything that makes it one player's own is in its tag. */
public final class ZanpakutoItem extends SwordItem {
    private static final String BLADE = "zanpakuto", OWNER = "owner", OWNER_NAME = "owner_name", SERIAL = "serial", STEPS = "steps", FINAL = "final", FORM = "form", OUT = "released";
    /** What it has gained as a Memory. */
    static final String GROWN = "grown";
    /** How far its owner is through the story. */
    private static final String CHAPTER = "chapter";
    /** What it looks like for some kin: a blade, a bow for the Wakeful, or claws for Hollows. */
    public static final int BLADE_FORM = 0, BOW_FORM = 1, CLAW_FORM = 2, DRAW = 20;
    public static final float ARROW = 4;
    private static final UUID SPEED_ID = UUID.fromString("0c6c4c54-52a5-4dbb-9d4b-6f5f1d5a7c11");
    private static final java.util.UUID REACH_ID = java.util.UUID.fromString("5d0f8a53-2f3e-4c1a-9a55-7f3f6f8f4c21");

    public ZanpakutoItem(Properties p) {
        super(Tiers.DIAMOND, 3, -2.4f, p);
    }

    static ItemStack create(Zanpakuto z, ServerPlayer owner, int serial) {
        ItemStack s = new ItemStack(com.ssbleach.item.ModItems.ZANPAKUTO.get());
        CompoundTag t = s.getOrCreateTag();
        t.put(BLADE, write(z));
        t.putUUID(OWNER, owner.getUUID());
        t.putString(OWNER_NAME, owner.getGameProfile().getName());
        t.putInt(SERIAL, serial);
        t.putInt(STEPS, Power.steps(owner));
        t.putInt(CHAPTER, Ladder.chapter(owner));
        t.putBoolean(FINAL, com.ssbleach.realm.Realms.done(owner, com.ssbleach.palace.Trials.FORGE));
        return s;
    }

    /** The same sword after a smith has worked on it. */
    static void rewrite(ItemStack s, Zanpakuto z) {
        s.getOrCreateTag().put(BLADE, write(z));
    }

    /** Kanagu's trial brings a blade to its last shape. */
    public static boolean finished(ItemStack s) {
        return s.getItem() instanceof ZanpakutoItem && s.hasTag() && s.getTag().getBoolean(FINAL);
    }

    public static void finishAll(ServerPlayer p) {
        for (ItemStack s : p.getInventory().items) {
            if (ownedBy(s, p)) {
                s.getTag().putBoolean(FINAL, true);
            }
        }
    }

    @Override
    public boolean isFoil(ItemStack s) {
        return false; // it has a light of its own, and the glint would hide its colours
    }

    public static int form(ItemStack s) {
        return s.hasTag() ? s.getTag().getInt(FORM) : BLADE_FORM;
    }

    /** 0 while it's asleep, 1 in Shikai, 2 in Bankai, 3 in its true one. */
    public static int released(ItemStack s) {
        return s.hasTag() ? s.getTag().getInt(OUT) : 0;
    }

    /** Lets the blade show what it is right now. */
    static void show(ServerPlayer sp, ItemStack s) {
        int out = Ace.real(sp) ? 3 : Release.inBankai(sp) ? 2 : Release.inShikai(sp) ? 1 : 0;
        if (released(s) != out) {
            s.getTag().putInt(OUT, out);
        }
    }

    static int formFor(Player p) {
        return switch (com.ssbleach.kin.Kindred.of(p)) {
            case WAKEFUL -> BOW_FORM;
            case HOLLOW -> CLAW_FORM;
            default -> BLADE_FORM;
        };
    }

    @Override
    public int getUseDuration(ItemStack s) {
        return form(s) == BOW_FORM ? 72000 : super.getUseDuration(s);
    }

    @Override
    public net.minecraft.world.item.UseAnim getUseAnimation(ItemStack s) {
        return form(s) == BOW_FORM ? net.minecraft.world.item.UseAnim.BOW : super.getUseAnimation(s);
    }

    private static final java.util.Map<net.minecraft.world.entity.LivingEntity, Integer> SWUNG = new java.util.WeakHashMap<>();

    /** A zanpakutō can be heard going past; the big ones more so. */
    @Override
    public boolean onEntitySwing(ItemStack s, net.minecraft.world.entity.LivingEntity who) {
        if (who.level() instanceof net.minecraft.server.level.ServerLevel w && who.tickCount - SWUNG.getOrDefault(who, -99) >= 7 | who.tickCount < SWUNG.getOrDefault(who, 0)) {
            SWUNG.put(who, who.tickCount);
            Zanpakuto z = of(s);
            boolean big = z != null && released(s) > 0 && com.ssbleach.zanpakuto.Design.of(z).size() > 1.04f;
            w.playSound(null, who.getX(), who.getY() + 1, who.getZ(), big ? com.ssbleach.fx.Sounds.SLASH_HEAVY.get() : com.ssbleach.fx.Sounds.SLASH.get(), net.minecraft.sounds.SoundSource.PLAYERS, 0.45f, 0.92f + who.getRandom().nextFloat() * 0.16f);
        }
        return super.onEntitySwing(s, who);
    }

    @Override
    public void onUseTick(Level level, net.minecraft.world.entity.LivingEntity who, ItemStack s, int left) {
        if (level instanceof net.minecraft.server.level.ServerLevel sl && 72000 - left == DRAW) {
            sl.playSound(null, who.blockPosition(), net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_CHIME, net.minecraft.sounds.SoundSource.PLAYERS, 1, 1.6f);
        }
    }

    /** A tap is nothing. Held, it's a bow. */
    @Override
    public void releaseUsing(ItemStack s, Level level, net.minecraft.world.entity.LivingEntity who, int left) {
        Zanpakuto z = of(s);
        if (who instanceof ServerPlayer sp && z != null && form(s) == BOW_FORM && ownedBy(s, sp)) {
            int drawn = 72000 - left;
            if (drawn >= 5) {
                shoot(sp, s, z, drawn);
            }
        }
    }

    /** @return true if an arrow went */
    static boolean shoot(ServerPlayer sp, ItemStack s, Zanpakuto z, int drawn) {
        float pull = Math.min(1, drawn / (float) DRAW);
        boolean vigil = com.ssbleach.kin.Kindred.formed(sp);
        if (!sp.isCreative() && !vigil) {
            if (com.shadowslavemod.api.soul.PlayerSoulApi.essence(sp) < ARROW) {
                sp.displayClientMessage(Component.translatable("zanpakuto.ssbleach.essence", (int) ARROW), true);
                return false;
            }
            com.shadowslavemod.api.soul.PlayerSoulApi.setEssence(sp, com.shadowslavemod.api.soul.PlayerSoulApi.essence(sp) - ARROW);
        }
        net.minecraft.world.phys.Vec3 look = sp.getLookAngle(), from = sp.getEyePosition().add(look.scale(0.7)).add(0, -0.15, 0);
        float hit = (3 + 6 * pull * pull + 0.6f * (z.bonusDamage() + z.temper())) * Power.scale(sp) * (finished(s) ? com.ssbleach.palace.Voice.FINISHED : 1) * Bond.power(s) * (Release.inBankai(sp) ? 1.3f : 1);
        java.util.Set<UUID> met = new java.util.HashSet<>();
        for (int k = vigil ? -1 : 0; k <= (vigil ? 1 : 0); k++) { // three at once, for somebody who isn't going to blink
        com.ssbleach.watch.Shaft.loose(sp.serverLevel(), sp, from, k == 0 ? look : look.yRot((float) Math.toRadians(5 * k)), 2 + 1.4 * pull, k == 0 ? hit : hit * 0.5f, z.color(), pull >= 1 && Release.inBankai(sp), e -> {
            if (!com.ssbleach.combat.Foes.is(sp, e)) {
                return false;
            }
            e.invulnerableTime = 0;
            return true;
        }, e -> {
            if (met.add(e.getUUID())) {
                Release.touch(sp, e, z);
                Arts.cut(sp, e, z);
                com.ssbleach.kin.Kindred.struck(sp);
            }
        });
        }
        sp.serverLevel().playSound(null, sp.getX(), sp.getY(), sp.getZ(), net.minecraft.sounds.SoundEvents.ARROW_SHOOT, net.minecraft.sounds.SoundSource.PLAYERS, 1, 1.1f + 0.5f * pull);
        return true;
    }

    static CompoundTag write(Zanpakuto z) {
        CompoundTag t = new CompoundTag();
        t.putString("name", z.name());
        t.putString("meaning", z.meaning());
        t.putString("phrase", z.phrase());
        t.putString("element", z.element().name());
        t.putString("style", z.style().name());
        t.putString("trait", z.trait().name());
        t.putInt("color", z.color());
        t.putInt("bonus", z.bonusDamage());
        t.putInt("temper", z.temper());
        t.putInt("look", z.look());
        return t;
    }

    @Nullable
    static Zanpakuto read(CompoundTag t) {
        try {
            return new Zanpakuto(t.getString("name"), t.getString("meaning"), t.getString("phrase"), Element.valueOf(t.getString("element")),
                    com.ssbleach.zanpakuto.Style.valueOf(t.getString("style")), Trait.valueOf(t.getString("trait")), t.getInt("color"), t.getInt("bonus"), t.getInt("temper"), t.getInt("look"));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    @Nullable
    public static Zanpakuto of(ItemStack s) {
        if (!(s.getItem() instanceof ZanpakutoItem) || !s.hasTag()) {
            return null;
        }
        if (!s.getTag().contains(BLADE)) {
            CompoundTag own = Bond.mine; // only the picture in the Soul Sea has no number of its own
            return own != null && Bond.of(s) && s.getTagElement("shadowslave_memory").getLong("nonce") == 0 ? read(own) : null;
        }
        return read(s.getTag().getCompound(BLADE));
    }

    public static boolean ownedBy(ItemStack s, Entity e) {
        return s.getItem() instanceof ZanpakutoItem && s.hasTag() && s.getTag().hasUUID(OWNER) && s.getTag().getUUID(OWNER).equals(e.getUUID());
    }

    /** False for a copy left behind after the blade was called back, or after the owner's blade was reset. */
    static boolean real(ItemStack s, Level level) {
        return s.hasTag() && s.getTag().hasUUID(OWNER) && level.getServer() != null
                && ZanpakutoStore.get(level.getServer()).serial(s.getTag().getUUID(OWNER)) == s.getTag().getInt(SERIAL);
    }

    @Override
    public void inventoryTick(ItemStack s, Level level, Entity holder, int slot, boolean selected) {
        if (holder instanceof ServerPlayer sp && Bond.of(s) && !s.getTag().contains(BLADE)) {
            Bond.bless(sp, s); // it has just been made, or made again because it grew
        }
        if (level.isClientSide || holder.tickCount % 20 != 0) {
            return;
        }
        if (s.hasTag() && s.getTag().contains(BLADE) && !real(s, level)) {
            s.setCount(0);
            return;
        }
        if (holder instanceof Player p && ownedBy(s, p)) {
            int steps = Power.steps(p);
            if (s.getTag().getInt(STEPS) != steps) {
                s.getTag().putInt(STEPS, steps);
            }
            if (p instanceof ServerPlayer sp) {
                int chapter = Ladder.chapter(sp);
                if (s.getTag().getInt(CHAPTER) != chapter) {
                    s.getTag().putInt(CHAPTER, chapter);
                }
                show(sp, s);
                Arts.teach(sp, of(s), s);
            }
            int form = formFor(p);
            if (form(s) != form) {
                s.getTag().putInt(FORM, form);
            }
            if (!finished(s) && holder instanceof ServerPlayer sp && com.ssbleach.realm.Realms.done(sp, com.ssbleach.palace.Trials.FORGE)) {
                s.getTag().putBoolean(FINAL, true);
            }
        }
    }

    @Override
    public boolean onEntityItemUpdate(ItemStack s, ItemEntity e) {
        if (!e.level().isClientSide && e.tickCount % 20 == 0 && s.hasTag() && s.getTag().contains(BLADE) && !real(s, e.level())) {
            e.discard();
            return true;
        }
        return false;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack s = player.getItemInHand(hand);
        Zanpakuto z = of(s);
        if (z == null || hand != InteractionHand.MAIN_HAND) {
            return InteractionResultHolder.pass(s);
        }
        if (form(s) == BOW_FORM && ownedBy(s, player)) {
            player.startUsingItem(hand);
            return InteractionResultHolder.consume(s);
        }
        if (player instanceof ServerPlayer sp && !ownedBy(s, sp)) {
            sp.displayClientMessage(Component.translatable("zanpakuto.ssbleach.not_yours"), true);
        }
        return InteractionResultHolder.pass(s); // everything it does has a key of its own: see Moves
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack s) {
        Zanpakuto z = slot == EquipmentSlot.MAINHAND ? of(s) : null;
        if (z == null) {
            return super.getAttributeModifiers(slot, s);
        }
        // 10 damage at Dormant, plus the forging's luck, the Heavy trait and one for each rank after.
        double damage = 9 + z.bonusDamage() + z.temper() + (z.trait() == Trait.HEAVY ? 2 : 0) + s.getTag().getInt(STEPS) + Bond.EDGE * Bond.grown(s) + (finished(s) ? com.ssbleach.palace.Voice.EDGE : 0);
        Heft h = Heft.of(s);
        damage = (1 + damage) * h.damage - 1; // your own hand's worth 1
        ImmutableMultimap.Builder<Attribute, AttributeModifier> b = ImmutableMultimap.builder();
        b.put(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_UUID, "Zanpakuto damage", damage, Operation.ADDITION));
        b.put(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_UUID, "Zanpakuto speed", -2.4 + h.speed, Operation.ADDITION));
        if (h.reach > 0) {
            b.put(net.minecraftforge.common.ForgeMod.ENTITY_REACH.get(), new AttributeModifier(REACH_ID, "Zanpakuto reach", h.reach, Operation.ADDITION));
        }
        if (h.edge == Heft.Edge.GUARD) {
            b.put(Attributes.ARMOR, new AttributeModifier(REACH_ID, "Zanpakuto guard", Heft.GUARDS, Operation.ADDITION));
        }
        if (z.trait() == Trait.SWIFT) {
            b.put(Attributes.MOVEMENT_SPEED, new AttributeModifier(SPEED_ID, "Zanpakuto swiftness", 0.1, Operation.MULTIPLY_TOTAL));
        }
        for (net.minecraft.nbt.Tag g : s.getTag().getList(GROWN, net.minecraft.nbt.Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) g;
            Attribute what = net.minecraftforge.registries.ForgeRegistries.ATTRIBUTES.getValue(net.minecraft.resources.ResourceLocation.tryParse(c.getString("AttributeName")));
            AttributeModifier how = AttributeModifier.load(c);
            if (what != null && how != null) {
                b.put(what, how);
            }
        }
        return b.build();
    }

    @Override
    public boolean isDamageable(ItemStack s) {
        return false;
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack from, ItemStack to, boolean slotChanged) {
        return slotChanged || from.getItem() != to.getItem();
    }

    @Override
    public Component getName(ItemStack s) {
        Zanpakuto z = of(s);
        return z == null ? super.getName(s) : Component.literal(z.name()).withStyle(Style.EMPTY.withColor(z.color()));
    }

    /** What it's still waiting for, if anything. */
    private static Component until(int chapter, int needs) {
        return chapter >= needs ? Component.empty() : Component.translatable("zanpakuto.ssbleach.after", Ladder.deed(needs));
    }

    @Override
    public void initializeClient(java.util.function.Consumer<net.minecraftforge.client.extensions.common.IClientItemExtensions> out) {
        out.accept(com.ssbleach.client.SceneView.HOLD);
    }

    @Override
    public void appendHoverText(ItemStack s, @Nullable Level level, List<Component> out, TooltipFlag flag) {
        Zanpakuto z = of(s);
        if (z == null) {
            out.add(Component.translatable("zanpakuto.ssbleach.blank").withStyle(ChatFormatting.GRAY));
            return;
        }
        out.add(Component.literal(z.meaning()).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        Rarity rare = Rarity.of(s);
        if (rare != Rarity.STEADY) {
            out.add(Component.translatable(rare.key()).withStyle(Style.EMPTY.withColor(rare.color)));
        }
        out.add(Component.translatable("zanpakuto.ssbleach.kind", Component.translatable(z.element().key()), Component.translatable(z.style().key())).withStyle(ChatFormatting.GRAY));
        out.add(Component.literal("\"" + z.phrase() + "!\"").withStyle(Style.EMPTY.withColor(z.color())));
        out.add(Component.translatable("zanpakuto.ssbleach.shikai", Component.translatable(z.style().key() + ".desc")).withStyle(ChatFormatting.BLUE));
        Heft h = Heft.awake(s);
        out.add(Component.translatable("heft.ssbleach.line", Component.translatable(h.title())).withStyle(Style.EMPTY.withColor(z.color())));
        if (h.edge != Heft.Edge.NONE) {
            out.add(Component.translatable(h.edge.key()).withStyle(ChatFormatting.BLUE));
        }
        out.add(Component.translatable(z.element().key() + ".desc").withStyle(ChatFormatting.BLUE));
        out.add(Component.translatable(z.trait().key() + ".desc").withStyle(ChatFormatting.BLUE));
        int steps = s.getTag().getInt(STEPS), ch = s.getTag().getInt(CHAPTER);
        out.add(Component.translatable("art.ssbleach.fourth", Component.translatable(Arts.elementKey(z) + ".fourth")).withStyle(ChatFormatting.BLUE));
        for (int set = 0; set < 3; set++) {
            Component how = set == 0 ? Component.translatable("move.ssbleach.state.0") : Component.translatable("move.ssbleach.tip", Component.translatable("move.ssbleach.state." + set), Component.keybind(set == 1 ? "key.ssbleach.shikai" : "key.ssbleach.bankai"));
            out.add(how.copy().withStyle(Style.EMPTY.withColor(z.color())));
            if (set == 2) {
                out.add(Component.literal("  ").append(Component.translatable(Manifest.key(z))).append(": ").append(Component.translatable(Manifest.key(z) + ".desc")).withStyle(steps >= 3 && ch >= Ladder.BANKAI ? ChatFormatting.AQUA : ChatFormatting.DARK_GRAY));
            }
            int i = 0;
            for (Moves.Move m : Moves.set(set)) {
                boolean open = steps >= m.rank().ordinal() - com.shadowslavemod.soul.Rank.SLEEPER.ordinal() && ch >= m.after();
                out.add(Component.literal("  " + (i + 1) + "  ").append(Component.translatable(Moves.key(s, z, set, i, false))).append(until(ch, m.after())).withStyle(open ? ChatFormatting.AQUA : ChatFormatting.DARK_GRAY));
                i++;
            }
        }
        if (ch >= Ladder.ACE && level != null) {
            out.add(Component.translatable("zanpakuto.ssbleach.true", Component.keybind("key.ssbleach.ace"), Component.translatable(Ace.trueKey(z))).withStyle(ChatFormatting.LIGHT_PURPLE));
        }
        if (form(s) != BLADE_FORM) {
            out.add(Component.translatable(form(s) == BOW_FORM ? "zanpakuto.ssbleach.form.bow" : "zanpakuto.ssbleach.form.claw", (int) ARROW).withStyle(ChatFormatting.BLUE));
        }
        if (finished(s)) {
            out.add(Component.translatable("zanpakuto.ssbleach.final").withStyle(ChatFormatting.GOLD));
        }
        if (Bond.grown(s) > 0) {
            out.add(Component.translatable("zanpakuto.ssbleach.grown", String.format(java.util.Locale.ROOT, "%.1f", Bond.EDGE * Bond.grown(s)), Math.round(100 * Bond.POWER * Bond.grown(s))).withStyle(ChatFormatting.LIGHT_PURPLE));
        }
        if (Bond.of(s) && Bond.tier(s) >= Ladder.tier(ch) && Bond.tier(s) < 8) {
            out.add(Component.translatable("zanpakuto.ssbleach.tier", Ladder.deed(ch + 1)).withStyle(ChatFormatting.LIGHT_PURPLE));
        }
        if (z.temper() > 0) {
            out.add(Component.translatable("zanpakuto.ssbleach.temper", z.temper()).withStyle(ChatFormatting.GOLD));
        }
        out.add(Component.translatable("zanpakuto.ssbleach.owner", s.getTag().getString(OWNER_NAME)).withStyle(ChatFormatting.DARK_GRAY));
    }
}
