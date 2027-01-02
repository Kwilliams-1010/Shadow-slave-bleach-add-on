package com.ssbleach.zanpakuto;

import com.ssbleach.fx.Sounds;
import com.shadowslavemod.api.soul.PlayerSoulApi;
import com.shadowslavemod.soul.Rank;
import com.ssbleach.SsBleach;
import com.ssbleach.realm.Ladder;
import com.ssbleach.combat.Foes;
import com.ssbleach.combat.Ongoing;
import com.ssbleach.combat.SlashWave;
import com.ssbleach.combat.SlashWaves;
import com.ssbleach.fx.Conjured;
import com.ssbleach.fx.Spark;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * What a blade learns after Shikai: an art from its element, an art from the weapon it turns into, something extra on every fourth cut, and a last act that ends its Bankai.
 */
@Mod.EventBusSubscriber(modid = SsBleach.ID)
public final class Arts {
    public static final int ART_COST = 30, WEAPON_COST = 25, LAST_COST = 40, ART_REST = 200, WEAPON_REST = 240, CUTS = 4;
    /** How long a Bankai has to have lasted before it can be spent, and how long the last act takes at most. */
    static final int LAST_AFTER = 40, LAST_TAKES = 90;
    static final ResourceLocation ART = SsBleach.id("own_art"), WEAPON = SsBleach.id("own_weapon_art"), LAST = SsBleach.id("own_last");
    static final Rank ART_RANK = Rank.AWAKENED, WEAPON_RANK = Rank.ASCENDED;
    private static final int RING = 8;
    private static final Map<UUID, Integer> COUNT = new HashMap<>();
    /** Who swung at whom, and when. */
    private static final Map<UUID, int[]> SWUNG = new HashMap<>();
    private static final Set<UUID> GATES = new HashSet<>();
    /** Until when everything somebody's blade does is done again. */
    private static final Map<UUID, Integer> TWICE = new HashMap<>();

    private Arts() {
    }

    /** How many chapters of the story each of them waits for. */
    static int after(ResourceLocation what) {
        return what.equals(ART) ? Ladder.ART : what.equals(WEAPON) ? Ladder.WEAPON_ART : what.equals(LAST) ? Ladder.LAST_ACT : what.equals(Ace.ACE) ? Ladder.ACE : 0;
    }

    // ---- the key

    /** @param weapon the one from its shape, and not the one from its element */
    public static boolean use(ServerPlayer sp, boolean weapon) {
        ItemStack s = sp.getMainHandItem();
        Zanpakuto z = ZanpakutoItem.of(s);
        if (z == null || !ZanpakutoItem.ownedBy(s, sp) || sp.isSpectator()) {
            say(sp, "art.ssbleach.hold");
            return false;
        }
        boolean bankai = Release.inBankai(sp);
        if (!bankai && !Release.inShikai(sp)) {
            say(sp, "art.ssbleach.asleep");
            return false;
        }
        ResourceLocation what = weapon ? WEAPON : ART;
        float cost = (weapon ? WEAPON_COST : ART_COST) * (z.trait() == Trait.CALM ? 0.75f : 1);
        if (!Release.ready(sp, what, weapon ? WEAPON_RANK : ART_RANK, cost)) {
            return false;
        }
        double size = bankai ? 1.5 : 1;
        float power = Release.power(sp);
        if (!(weapon ? weapon(sp, z, s, size, power) : element(sp, z, size, power))) {
            return false; // it has already said why
        }
        PlayerSoulApi.spend(sp, cost, what);
        PlayerSoulApi.setCooldown(sp, what, (weapon ? WEAPON_REST : ART_REST) / (bankai ? 2 : 1));
        if (sp.level().dimension() == com.ssbleach.palace.Palace.LEVEL) {
            com.ssbleach.palace.Voice.used(sp, what);
        }
        sp.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
        sp.displayClientMessage(Component.translatable(weapon ? weaponKey(s, z) : elementKey(z)).withStyle(c -> c.withColor(z.color())), true);
        return true;
    }

    public static String elementKey(Zanpakuto z) {
        return "art.ssbleach." + z.element().name().toLowerCase(java.util.Locale.ROOT);
    }

    public static String lastKey(Zanpakuto z) {
        return elementKey(z) + ".last";
    }

    /** Bows and claws have one of their own. */
    public static String weaponKey(ItemStack s, Zanpakuto z) {
        return "art.ssbleach." + switch (ZanpakutoItem.form(s)) {
            case ZanpakutoItem.BOW_FORM -> "bow";
            case ZanpakutoItem.CLAW_FORM -> "claw";
            default -> z.style().name().toLowerCase(java.util.Locale.ROOT) + "_" + Design.of(z).arm();
        };
    }

    // ---- small things they all need

    static void say(ServerPlayer sp, String key) {
        sp.displayClientMessage(Component.translatable(key), true);
    }

    static void sound(ServerLevel w, Vec3 at, SoundEvent s, float loud, float pitch) {
        w.playSound(null, at.x, at.y, at.z, s, SoundSource.PLAYERS, loud, pitch);
    }

    static Conjured show(ServerPlayer sp, Zanpakuto z, int which, int how, Vec3 at, int life, double size) {
        return Conjured.make(sp.serverLevel(), Conjured.Kind.ART, at, sp.getRandom().nextFloat() * 360, null, life, (float) size, null).art(which, how, pale(z), which == Element.FLAME.ordinal() ? 0xFFD98A : 0xFFFFFF);
    }

    static Conjured show(ServerPlayer sp, Zanpakuto z, Vec3 at, int life, double size) {
        return show(sp, z, z.element().ordinal(), Conjured.RISE, at, life, size);
    }

    /** Its colour, a little lighter: these are big. */
    static int pale(Zanpakuto z) {
        return net.minecraft.util.FastColor.ARGB32.lerp(0.15f, 0xFF000000 | z.color(), 0xFFFFFFFF) & 0xFFFFFF;
    }

    static void mark(ServerPlayer sp, Zanpakuto z, Vec3 at, int life, double r) {
        Conjured.make(sp.serverLevel(), Conjured.Kind.MARK, at.add(0, 0.05, 0), 0, null, life, (float) r, null).painted(z.color(), 0xFFFFFF, 0);
    }

    static void ripple(ServerPlayer sp, Zanpakuto z, Vec3 at, double r) {
        Conjured.make(sp.serverLevel(), Conjured.Kind.RIPPLE, at.add(0, 0.1, 0), 0, null, 14, (float) r, null).painted(z.color(), 0xFFFFFF, 1);
    }

    static void dust(ServerPlayer sp, Zanpakuto z, Vec3 at, int n, double wide, float size) {
        sp.serverLevel().sendParticles(Spark.glow(z.color(), size), at.x, at.y, at.z, n, wide, wide * 0.6, wide, 0.05);
    }

    /** The floor at or under a point, or a little above it. The point itself if there isn't one near. */
    public static Vec3 floor(ServerLevel w, Vec3 at, int down) {
        BlockPos.MutableBlockPos p = BlockPos.containing(at.x, at.y + 2.01, at.z).mutable();
        for (int i = 0; i < down + 3; i++, p.move(0, -1, 0)) {
            var shape = w.getBlockState(p).getCollisionShape(w, p);
            if (!shape.isEmpty() && w.getBlockState(p.above()).getCollisionShape(w, p.above()).isEmpty()) {
                return new Vec3(at.x, p.getY() + shape.max(net.minecraft.core.Direction.Axis.Y), at.z);
            }
        }
        return at;
    }

    /** Where they're looking, brought down to the ground. */
    public static Vec3 aim(ServerPlayer sp, double range) {
        LivingEntity at = target(sp, range);
        if (at != null) {
            return floor(sp.serverLevel(), at.position(), 8);
        }
        Vec3 from = sp.getEyePosition(), to = from.add(sp.getLookAngle().scale(range));
        Vec3 hit = sp.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, sp)).getLocation().subtract(sp.getLookAngle().scale(0.3));
        return floor(sp.serverLevel(), hit, 12);
    }

    /** The enemy nearest to the middle of their sight, if they can see it. */
    public static LivingEntity target(ServerPlayer sp, double range) {
        Vec3 eye = sp.getEyePosition(), look = sp.getLookAngle();
        LivingEntity best = null;
        double most = 0.94;
        for (LivingEntity e : Foes.around(sp, sp.position(), range)) {
            Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
            double k = to.normalize().dot(look) + Math.min(0.05, e.getBbWidth() / Math.max(1, to.length()) * 0.3);
            if (k > most && sp.hasLineOfSight(e)) {
                most = k;
                best = e;
            }
        }
        return best;
    }

    /** Enemies in front, within so many degrees of where they look. */
    public static List<LivingEntity> front(ServerPlayer sp, double r, double degrees) {
        Vec3 look = Vec3.directionFromRotation(0, sp.getYRot());
        double least = Math.cos(Math.toRadians(degrees));
        return Foes.around(sp, sp.position(), r).stream().filter(e -> {
            Vec3 to = e.position().subtract(sp.position()).multiply(1, 0, 1);
            return to.length() < 1.2 || to.normalize().dot(look) >= least;
        }).toList();
    }

    public static List<LivingEntity> nearest(ServerPlayer sp, double r, int most) {
        return Foes.around(sp, sp.position(), r).stream().filter(sp::hasLineOfSight).sorted(Comparator.comparingDouble(e -> e.distanceToSqr(sp))).limit(most).toList();
    }

    static double give(LivingEntity e) {
        return 1 - Mth.clamp(e.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE), 0, 1);
    }

    public static void shove(LivingEntity e, Vec3 by) {
        double k = give(e);
        if (k > 0) {
            e.push(by.x * k, by.y * k, by.z * k);
            e.hurtMarked = true;
        }
    }

    public static Vec3 flat(Vec3 v) {
        Vec3 f = v.multiply(1, 0, 1);
        return f.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : f.normalize();
    }

    /** Hits everyone given and says how much it took off them altogether. */
    static float strike(ServerPlayer sp, Zanpakuto z, List<LivingEntity> who, float damage) {
        float had = 0, has = 0;
        for (LivingEntity e : who) {
            had += e.getHealth();
        }
        Release.hit(sp, z, who, damage);
        for (LivingEntity e : who) {
            has += Math.max(0, e.getHealth());
        }
        return Math.max(0, had - has);
    }

    /** Puts them somewhere beside an enemy where there's room to stand. */
    public static boolean beside(ServerPlayer sp, LivingEntity e, Vec3 way) {
        double d = e.getBbWidth() / 2 + 1.1;
        for (int turn : new int[] {0, 40, -40, 80, -80, 130, -130, 180}) {
            Vec3 p = floor(sp.serverLevel(), e.position().add(way.yRot((float) Math.toRadians(turn)).scale(d)), 4);
            if (Math.abs(p.y - e.getY()) < 5 && sp.level().getWorldBorder().isWithinBounds(BlockPos.containing(p)) && sp.level().noCollision(sp, sp.getBoundingBox().move(p.subtract(sp.position())))) {
                Vec3 look = e.getBoundingBox().getCenter().subtract(p.add(0, sp.getEyeHeight(), 0));
                sp.stopRiding();
                sp.connection.teleport(p.x, p.y, p.z, (float) (Mth.atan2(-look.x, look.z) * Mth.RAD_TO_DEG), (float) (-Mth.atan2(look.y, look.horizontalDistance()) * Mth.RAD_TO_DEG));
                sp.resetFallDistance();
                return true;
            }
        }
        return false;
    }

    // ---- one for each element

    static boolean element(ServerPlayer sp, Zanpakuto z, double size, float power) {
        ServerLevel w = sp.serverLevel();
        String name = "art " + z.element();
        switch (z.element()) {
            case FLAME -> { // Pyre: it stands there and burns
                Vec3 p = aim(sp, 18);
                double r = 2.6 * size;
                mark(sp, z, p, 10, r);
                Ongoing.start(sp, name, t -> {
                    if (t == 10) {
                        show(sp, z, p, 74, 1.25 * size);
                        for (int i = 0; i < 3; i++) {
                            Conjured.make(w, Conjured.Kind.FLAMES, p, i * 60, null, 72, (float) r, null).painted(z.color(), 0xFFFFFF, 2.4f * (float) size);
                        }
                        sound(w, p, Sounds.FIRE.get(), 1.4f, Sounds.near(0.6f));
                        strike(sp, z, Foes.around(sp, p, r), 8 * power);
                    } else if (t > 10 && t % 10 == 0) {
                        strike(sp, z, Foes.around(sp, p, r), 1.5f * power);
                        dust(sp, z, p.add(0, 1.5, 0), 10, r * 0.4, 2);
                    }
                    return t < 80;
                }, () -> { });
            }
            case ICE -> { // Frozen Road: it runs away from you along the ground
                Vec3 way = flat(sp.getLookAngle()), from = sp.position();
                Set<UUID> met = new HashSet<>();
                Vec3[] last = {from};
                Ongoing.start(sp, name, t -> {
                    Vec3 p = floor(w, from.add(way.scale(1.6 + 1.25 * t)).with(net.minecraft.core.Direction.Axis.Y, last[0].y), 3);
                    if (Math.abs(p.y - last[0].y) > 2.2) {
                        return false; // a wall, or a drop
                    }
                    last[0] = p;
                    show(sp, z, p, 46 - t, (0.5 + 0.055 * t) * size);
                    sound(w, p, Sounds.ICE.get(), 0.7f, Sounds.near(0.8f + 0.05f * t));
                    List<LivingEntity> hit = Foes.around(sp, p, 1.5 * size).stream().filter(e -> met.add(e.getUUID())).toList();
                    strike(sp, z, hit, 9 * power);
                    hit.forEach(e -> e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 5), sp));
                    return t < 10 * size;
                }, () -> { });
            }
            case STORM -> { // Called Down
                List<LivingEntity> who = nearest(sp, 16, size > 1 ? 6 : 4);
                if (who.isEmpty()) {
                    say(sp, "art.ssbleach.nobody");
                    return false;
                }
                Ongoing.start(sp, name, t -> {
                    if (t % 4 == 0 && t / 4 < who.size()) {
                        bolt(sp, z, who.get(t / 4), 8 * power, size);
                    }
                    return t < who.size() * 4;
                }, () -> { });
            }
            case WIND -> { // Stray Whirlwind: it goes for a walk, and takes people with it
                Vec3 way = flat(sp.getLookAngle());
                Vec3[] at = {sp.position().add(way.scale(1.5))};
                Conjured c = show(sp, z, Element.WIND.ordinal(), Conjured.SPIN, at[0], 52, 1.15 * size);
                sound(w, at[0], Sounds.GALE.get(), 0.7f, Sounds.near(1.4f));
                Ongoing.start(sp, name, t -> {
                    Vec3 p = floor(w, at[0].add(way.scale(0.36)), 3);
                    if (p.y - at[0].y < 1.6) {
                        at[0] = p;
                    }
                    c.setPos(at[0]);
                    double r = 3.2 * size;
                    List<LivingEntity> near = Foes.around(sp, at[0], r);
                    for (LivingEntity e : near) {
                        Vec3 in = at[0].add(0, 1.6, 0).subtract(e.position());
                        double k = give(e);
                        if (k > 0) {
                            e.setDeltaMovement(e.getDeltaMovement().scale(1 - 0.6 * k).add(in.scale(0.16 * k)));
                            e.hurtMarked = true;
                        }
                    }
                    if (t % 8 == 4) {
                        strike(sp, z, near, 2.2f * power);
                    }
                    if (t == 46) {
                        near.forEach(e -> shove(e, new Vec3(0, 0.9, 0)));
                    }
                    return t < 46;
                }, c::finish);
            }
            case SHADOW -> { // Behind You
                LivingEntity e = target(sp, 20);
                if (e == null) {
                    say(sp, "art.ssbleach.nobody");
                    return false;
                }
                Vec3 was = sp.position();
                if (!beside(sp, e, flat(e.position().subtract(was)))) {
                    say(sp, "ability.ssbleach.flash_step.blocked");
                    return false;
                }
                dust(sp, z, was.add(0, 1, 0), 30, 0.4, 3);
                show(sp, z, floor(w, e.position(), 6), 24, Math.max(0.7, e.getBbWidth() * 0.8) * size);
                sound(w, sp.position(), Sounds.DUSK.get(), 0.8f, Sounds.near(0.6f));
                strike(sp, z, List.of(e), 13 * power);
            }
            case MOON -> { // Ebb and Flow: it goes out, and it comes back
                Vec3 way = sp.getLookAngle(), from = sp.getEyePosition().add(0, -0.4, 0);
                Conjured c = show(sp, z, Element.MOON.ordinal(), Conjured.FLAT, from, 40, 0.95 * size);
                Set<UUID> out = new HashSet<>(), back = new HashSet<>();
                Vec3[] at = {from};
                boolean[] turned = {false};
                Ongoing.start(sp, name, t -> {
                    if (!turned[0]) {
                        Vec3 to = at[0].add(way.scale(1.15));
                        turned[0] = t >= 13 || w.clip(new ClipContext(at[0], to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, sp)).getType() != net.minecraft.world.phys.HitResult.Type.MISS;
                        at[0] = turned[0] ? at[0] : to;
                    } else {
                        Vec3 home = sp.getEyePosition().add(0, -0.4, 0).subtract(at[0]);
                        if (home.length() < 1.4) {
                            return false;
                        }
                        at[0] = at[0].add(home.normalize().scale(1.3));
                    }
                    c.setPos(at[0]);
                    strike(sp, z, Foes.around(sp, at[0].add(0, -0.8, 0), 1.9 * size).stream().filter(e -> (turned[0] ? back : out).add(e.getUUID())).toList(), 6.5f * power);
                    if (t % 5 == 0) {
                        sound(w, at[0], Sounds.SLASH.get(), 0.7f, Sounds.near(1.5f));
                    }
                    return t < 38;
                }, c::finish);
            }
            case BLOOD -> { // Thorn Toll: it isn't free
                double r = 6 * size;
                pay(sp, 0.1f);
                List<LivingEntity> who = Foes.around(sp, sp.position(), r);
                RandomSource rnd = sp.getRandom();
                for (int i = 0; i < 9; i++) {
                    double a = i * Math.PI * 2 / 9 + rnd.nextDouble() * 0.5, d = r * (i % 2 == 0 ? 0.85 : 0.5);
                    show(sp, z, floor(w, sp.position().add(Math.cos(a) * d, 0, Math.sin(a) * d), 4), 34 + rnd.nextInt(8), (0.75 + rnd.nextDouble() * 0.35) * size);
                }
                who.stream().limit(6).forEach(e -> show(sp, z, floor(w, e.position(), 4), 40, 0.8 * size));
                sound(w, sp.position(), Sounds.BLOOD.get(), 1.5f, Sounds.near(0.5f));
                sp.heal(Math.min(10, strike(sp, z, who, 10 * power) * 0.25f));
            }
            case STONE -> { // Standing Stones: a wall first, and then not
                Vec3 mid = sp.position();
                double r = 2.8 * size;
                for (int i = 0; i < 6; i++) {
                    double a = i * Math.PI / 3 + 0.3;
                    show(sp, z, floor(w, mid.add(Math.cos(a) * r, 0, Math.sin(a) * r), 4), 70, 0.62 * size);
                }
                sound(w, mid, Sounds.STONE.get(), 1.6f, Sounds.near(0.5f));
                sp.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 70, 1, false, false, true));
                sp.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 200, size > 1 ? 2 : 1, false, false, true));
                Ongoing.start(sp, name, t -> {
                    if (t % 5 == 0 && t < 60) {
                        Foes.around(sp, mid, r + 0.6).forEach(e -> shove(e, flat(e.position().subtract(mid)).scale(0.7).add(0, 0.12, 0)));
                    }
                    if (t == 60) {
                        ripple(sp, z, mid, 6 * size);
                        sound(w, mid, Sounds.BLAST.get(), 0.9f, Sounds.near(0.7f));
                        List<LivingEntity> who = Foes.around(sp, mid, 6 * size);
                        strike(sp, z, who, 10 * power);
                        who.forEach(e -> shove(e, flat(e.position().subtract(mid)).scale(0.9).add(0, 0.4, 0)));
                    }
                    return t < 60;
                }, () -> { });
            }
        }
        return true;
    }

    /** Never the last of it. */
    static void pay(ServerPlayer sp, float share) {
        if (!sp.isCreative()) {
            sp.setHealth(Math.max(1, sp.getHealth() - sp.getMaxHealth() * share));
        }
    }

    static void bolt(ServerPlayer sp, Zanpakuto z, LivingEntity e, float damage, double size) {
        Vec3 p = floor(sp.serverLevel(), e.position(), 8);
        show(sp, z, Element.STORM.ordinal(), Conjured.STRIKE, p, 11, 1.25 * size);
        dust(sp, z, p.add(0, 0.6, 0), 18, 0.6, 2.2f);
        sound(sp.serverLevel(), p, Sounds.STORM.get(), 0.8f, Sounds.near(1.3f));
        if (e.isAlive()) {
            strike(sp, z, List.of(e), damage);
        }
    }

    // ---- one for each shape

    static boolean weapon(ServerPlayer sp, Zanpakuto z, ItemStack s, double size, float power) {
        ServerLevel w = sp.serverLevel();
        int form = ZanpakutoItem.form(s);
        String key = form == ZanpakutoItem.BOW_FORM ? "bow" : form == ZanpakutoItem.CLAW_FORM ? "claw" : z.style() + "_" + Design.of(z).arm(), name = "weapon art";
        switch (key) {
            case "FANG_0" -> { // Twin Bite
                for (int m = -1; m <= 1; m += 2) {
                    SlashWaves.launch(new SlashWave(sp, sp.getLookAngle().yRot((float) Math.toRadians(7 * m)), new SlashWave.Shape(1.7, 18 * size, 1.4 * size, 1), 8 * power, z.color(), 0xFFFFFF, e -> Release.touch(sp, e, z)));
                }
                sound(w, sp.position(), Sounds.SLASH_HEAVY.get(), 1.2f, Sounds.near(0.7f));
            }
            case "FANG_1" -> { // Full Circle
                double r = 5.5 * size;
                Set<UUID> met = new HashSet<>();
                float yaw = sp.getYRot();
                sound(w, sp.position(), Sounds.WAVE.get(), 1, Sounds.near(1.2f));
                Ongoing.start(sp, name, t -> {
                    for (int i = 0; i < 6; i++) { // round once, from the right
                        Vec3 d = Vec3.directionFromRotation(0, yaw + 90 - (t * 6 + i) * 360f / 54);
                        for (double k = 1.5; k <= r; k += 0.7) {
                            Vec3 p = sp.position().add(d.scale(k));
                            w.sendParticles(Spark.glow(k > r - 1 ? 0xFFFFFF : z.color(), 1.7f), p.x, p.y + 1, p.z, 1, 0.05, 0.05, 0.05, 0);
                        }
                    }
                    List<LivingEntity> who = Foes.around(sp, sp.position(), r).stream().filter(e -> !met.contains(e.getUUID()) && passed(sp, e, yaw, (t + 1) * 40)).toList();
                    who.forEach(e -> met.add(e.getUUID()));
                    strike(sp, z, who, 11 * power);
                    who.forEach(e -> shove(e, flat(e.position().subtract(sp.position())).scale(0.8).add(0, 0.3, 0)));
                    return t < 8;
                }, () -> { });
            }
            case "BLOOM_0" -> { // Gust
                double r = 9 * size;
                Vec3 way = flat(sp.getLookAngle());
                List<LivingEntity> who = front(sp, r, 42);
                strike(sp, z, who, 6 * power);
                who.forEach(e -> shove(e, way.scale(1.9 * size).add(0, 0.45, 0)));
                for (Projectile p : w.getEntitiesOfClass(Projectile.class, sp.getBoundingBox().inflate(r), p -> p.getOwner() != sp && p.position().subtract(sp.position()).normalize().dot(way) > 0.6)) {
                    p.setOwner(sp);
                    p.setDeltaMovement(way.scale(Math.max(1.2, p.getDeltaMovement().length()))); // back where it came from
                    p.hurtMarked = true;
                }
                for (int m = -1; m <= 1; m++) {
                    Vec3 d = way.yRot((float) Math.toRadians(24 * m));
                    show(sp, z, Element.WIND.ordinal(), Conjured.SPIN, sp.position().add(d.scale(1.5)), 16, 0.7 * size).setDeltaMovement(d.scale(0.6 * size));
                }
                sound(w, sp.position(), Sounds.GALE.get(), 1.2f, Sounds.near(1.1f));
            }
            case "BLOOM_1" -> { // Thrown Ring
                LivingEntity first = target(sp, 20);
                if (first == null) {
                    first = nearest(sp, 12, 1).stream().findFirst().orElse(null);
                }
                if (first == null) {
                    say(sp, "art.ssbleach.nobody");
                    return false;
                }
                Vec3[] at = {sp.getEyePosition().add(0, -0.4, 0)};
                LivingEntity[] to = {first};
                Set<UUID> met = new HashSet<>();
                Conjured c = show(sp, z, RING, Conjured.FLAT, at[0], 90, 0.8 * size);
                Ongoing.start(sp, name, t -> {
                    Vec3 goal = to[0] != null ? to[0].getBoundingBox().getCenter() : sp.getEyePosition().add(0, -0.4, 0), d = goal.subtract(at[0]);
                    double step = 1.35;
                    at[0] = d.length() <= step ? goal : at[0].add(d.normalize().scale(step));
                    c.setPos(at[0]);
                    if (d.length() <= step + 0.4) {
                        if (to[0] == null) {
                            return false; // home again
                        }
                        met.add(to[0].getUUID());
                        strike(sp, z, List.of(to[0]), 8 * power);
                        sound(w, at[0], Sounds.CUT.get(), 0.9f, Sounds.near(1.4f));
                        to[0] = met.size() >= (size > 1 ? 8 : 5) ? null : Foes.around(sp, at[0], 9).stream().filter(e -> !met.contains(e.getUUID())).min(Comparator.comparingDouble(e -> e.distanceToSqr(at[0]))).orElse(null);
                    } else if (to[0] != null && !to[0].isAlive()) {
                        to[0] = null;
                    }
                    return t < 88;
                }, c::finish);
            }
            case "STEP_0" -> { // Three Steps
                List<LivingEntity> who = nearest(sp, 11 * size, size > 1 ? 5 : 3);
                if (who.isEmpty()) {
                    say(sp, "art.ssbleach.nobody");
                    return false;
                }
                sp.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, who.size() * 5 + 10, 2, false, false));
                Ongoing.start(sp, name, t -> {
                    if (t % 5 == 0) {
                        LivingEntity e = who.get(t / 5);
                        Vec3 was = sp.position().add(0, 1, 0);
                        if (e.isAlive() && beside(sp, e, flat(e.position().subtract(was)))) {
                            for (int i = 0; i <= 10; i++) {
                                dust(sp, z, was.lerp(sp.position().add(0, 1, 0), i / 10.0), 1, 0.08, 2);
                            }
                            sp.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
                            sound(w, sp.position(), Sounds.SLASH.get(), 1, Sounds.near(1.6f));
                            strike(sp, z, List.of(e), 9 * power);
                        }
                    }
                    return t < who.size() * 5 - 1;
                }, () -> { });
            }
            case "STEP_1" -> { // Reap
                List<LivingEntity> who = front(sp, 9 * size, 55);
                if (who.isEmpty()) {
                    say(sp, "art.ssbleach.nobody");
                    return false;
                }
                for (LivingEntity e : who) {
                    boolean low = e.getHealth() < e.getMaxHealth() * 0.3f;
                    strike(sp, z, List.of(e), (low ? 16 : 8) * power);
                    Vec3 in = sp.position().subtract(e.position());
                    e.setDeltaMovement(e.getDeltaMovement().scale(1 - give(e)));
                    shove(e, in.normalize().scale(Math.min(1.7, in.length() * 0.24)).add(0, 0.25, 0));
                    Vec3 c = e.getBoundingBox().getCenter();
                    for (int i = 0; i <= 8; i++) {
                        dust(sp, z, c.lerp(sp.position().add(0, 1, 0), i / 8.0), 1, 0.05, low ? 2.6f : 1.6f);
                    }
                }
                sound(w, sp.position(), SoundEvents.TRIDENT_RETURN, 1.2f, 0.6f);
            }
            case "WARD_0" -> { // Closed Gate
                GATES.add(sp.getUUID());
                Conjured c = show(sp, z, RING, Conjured.STRIKE, sp.position(), 80, 0.95);
                sound(w, sp.position(), Sounds.CLASH.get(), 1.2f, Sounds.near(0.6f));
                Ongoing.start(sp, name, t -> {
                    Vec3 d = Vec3.directionFromRotation(0, sp.getYRot());
                    c.setPos(sp.position().add(d.scale(1.1)).add(0, 0.05, 0));
                    c.setYRot(sp.getYRot());
                    return t < 76;
                }, () -> {
                    GATES.remove(sp.getUUID());
                    c.finish();
                });
            }
            case "WARD_1" -> { // Ground Breaker
                Vec3 way = flat(sp.getLookAngle());
                sp.setDeltaMovement(way.x * 0.55, 0.85, way.z * 0.55);
                sp.hurtMarked = true;
                sound(w, sp.position(), SoundEvents.GOAT_LONG_JUMP, 1.4f, 0.7f);
                Ongoing.start(sp, name, t -> {
                    sp.resetFallDistance();
                    if (t == 12) {
                        sp.setDeltaMovement(way.x * 0.4, -1.5, way.z * 0.4);
                        sp.hurtMarked = true;
                    }
                    if (t < 8 || !sp.onGround() && t < 50) {
                        return true;
                    }
                    double r = 6 * size;
                    Vec3 p = sp.position();
                    ripple(sp, z, p, r);
                    for (int i = 0; i < 7; i++) {
                        double a = i * Math.PI * 2 / 7;
                        show(sp, z, Element.STONE.ordinal(), Conjured.RISE, floor(w, p.add(Math.cos(a) * r * 0.62, 0, Math.sin(a) * r * 0.62), 4), 30, 0.55 * size);
                    }
                    sound(w, p, Sounds.BLAST.get(), 1.1f, Sounds.near(0.6f));
                    List<LivingEntity> who = Foes.around(sp, p, r);
                    strike(sp, z, who, 12 * power);
                    who.forEach(e -> {
                        shove(e, new Vec3(0, 0.6, 0));
                        e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 2), sp);
                    });
                    return false;
                }, () -> { });
            }
            case "LASH_0" -> { // Haul: to them, or to wherever the hook catches
                LivingEntity e = target(sp, 24 * size);
                Vec3 eye = sp.getEyePosition(), hook;
                if (e != null) {
                    hook = e.getBoundingBox().getCenter();
                } else {
                    var wall = sp.level().clip(new ClipContext(eye, eye.add(sp.getLookAngle().scale(24 * size)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, sp));
                    if (wall.getType() == net.minecraft.world.phys.HitResult.Type.MISS) {
                        say(sp, "art.ssbleach.nothing");
                        return false;
                    }
                    hook = wall.getLocation();
                }
                Conjured.streak(w, sp.position(), hook.add(0, -1, 0), z.color(), 0xFFFFFF);
                sound(w, sp.position(), SoundEvents.CHAIN_PLACE, 1.4f, 0.8f);
                Vec3 go = hook.subtract(sp.position().add(0, 0.6, 0));
                sp.setDeltaMovement(go.normalize().scale(Math.min(2.9, 0.55 + go.length() * 0.13)).add(0, 0.24, 0));
                sp.hurtMarked = true;
                Ongoing.start(sp, name, t -> {
                    sp.resetFallDistance();
                    if (e != null && e.isAlive() && sp.distanceTo(e) < 3.2 + e.getBbWidth() / 2) {
                        sp.setDeltaMovement(0, 0.15, 0);
                        sp.hurtMarked = true;
                        strike(sp, z, List.of(e), 13 * power);
                        ripple(sp, z, e.position(), 2.6);
                        sound(w, e.position(), Sounds.CUT.get(), 1.1f, Sounds.near(0.7f));
                        return false;
                    }
                    return t < 26;
                }, () -> { });
            }
            case "LASH_1" -> { // Long Arm: three times across, further each time
                sound(w, sp.position(), Sounds.WAVE.get(), 0.8f, Sounds.near(1.5f));
                Ongoing.start(sp, name, t -> {
                    if (t % 6 == 0) {
                        double r = (6 + t / 6 * 2) * size;
                        sp.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
                        for (int i = 0; i <= 26; i++) {
                            double a = Math.toRadians(sp.getYRot() + (t / 6 % 2 == 0 ? 1 : -1) * (-62 + i * 124 / 26.0));
                            for (double k = r - 1.4; k <= r; k += 0.45) {
                                Vec3 p = sp.position().add(-Math.sin(a) * k, 1 + 0.35 * Math.sin(i * 0.5), Math.cos(a) * k);
                                w.sendParticles(Spark.glow(k > r - 0.4 ? 0xFFFFFF : z.color(), 1.6f), p.x, p.y, p.z, 1, 0.03, 0.03, 0.03, 0);
                            }
                        }
                        strike(sp, z, front(sp, r, 62), 5 * power);
                        sound(w, sp.position(), Sounds.SLASH.get(), 1.1f, Sounds.near(0.8f + t * 0.03f));
                    }
                    return t < 12;
                }, () -> { });
            }
            case "SWARM_0" -> { // Pinned: a needle through each shadow
                List<LivingEntity> who = nearest(sp, 14 * size, size > 1 ? 8 : 5);
                if (who.isEmpty()) {
                    say(sp, "art.ssbleach.nobody");
                    return false;
                }
                for (LivingEntity e : who) {
                    Manifest.fly(sp, z, e.position().add(0, e.getBbHeight() + 4, 0), e, 7 * power, 0.6f);
                    com.ssbleach.captain.Captains.bind(sp, e, 40);
                }
            }
            case "SWARM_1" -> { // Loose Orbit: they go round you for a while
                Conjured c = Conjured.make(w, Conjured.Kind.HOST, sp.position(), 0, sp, 124, 0.62f, null).painted(z.color(), 0xFFFFFF, 9);
                sound(w, sp.position(), SoundEvents.AMETHYST_CLUSTER_BREAK, 1.3f, 0.8f);
                Ongoing.stop(sp, "orbit");
                Ongoing.start(sp, "orbit", t -> {
                    if (t % 10 == 5) {
                        strike(sp, z, Foes.around(sp, sp.position(), 3.4 * size), 1.8f * power);
                    }
                    return t < 120;
                }, c::finish);
            }
            case "ECHO_0" -> { // Said Twice
                TWICE.put(sp.getUUID(), sp.tickCount + (size > 1 ? 200 : 140));
                ripple(sp, z, sp.position(), 2);
                sound(w, sp.position(), Sounds.MOONLIGHT.get(), 1.4f, Sounds.near(1.2f));
            }
            case "ECHO_1" -> { // Trading Places
                LivingEntity e = target(sp, 20);
                if (e == null || com.ssbleach.captain.Captains.strong(e) || give(e) <= 0) {
                    say(sp, e == null ? "art.ssbleach.nobody" : "art.ssbleach.too_heavy");
                    return false;
                }
                Vec3 mine = sp.position(), theirs = e.position();
                if (!w.noCollision(sp, sp.getBoundingBox().move(theirs.subtract(mine)))) {
                    say(sp, "ability.ssbleach.flash_step.blocked");
                    return false;
                }
                e.teleportTo(mine.x, mine.y, mine.z);
                sp.connection.teleport(theirs.x, theirs.y, theirs.z, sp.getYRot() + 180, sp.getXRot());
                sp.resetFallDistance();
                Conjured.streak(w, mine, theirs, z.color(), 0xFFFFFF);
                sound(w, theirs, Sounds.DUSK.get(), 0.9f, Sounds.near(1.2f));
                Ongoing.start(sp, name, t -> {
                    if (t == 5) { // what you left where you were
                        double r = 3.4 * size;
                        show(sp, z, floor(w, mine, 4), 26, 0.9 * size);
                        ripple(sp, z, mine, r);
                        strike(sp, z, Foes.around(sp, mine, r), 11 * power);
                    }
                    return t < 5;
                }, () -> { });
            }
            case "FALL_0" -> { // Aftershocks
                Vec3 p = sp.position();
                Ongoing.start(sp, name, t -> {
                    if (t % 7 == 0) {
                        double in = t / 7 * 2.6 * size, r = in + 2.8 * size;
                        ripple(sp, z, p, r);
                        int n = 5 + t / 7 * 4;
                        for (int i = 0; i < n; i++) {
                            double a = i * Math.PI * 2 / n + t;
                            show(sp, z, floor(w, p.add(Math.cos(a) * (r - 1), 0, Math.sin(a) * (r - 1)), 4), 20, 0.5 * size);
                        }
                        List<LivingEntity> who = Foes.around(sp, p, r).stream().filter(e -> e.position().distanceTo(p) + e.getBbWidth() >= in - 0.6).toList();
                        strike(sp, z, who, 7.5f * power);
                        who.forEach(e -> shove(e, new Vec3(0, 0.4, 0)));
                        sound(w, p, Sounds.BLAST.get(), 0.8f, Sounds.near(0.9f - t * 0.02f));
                    }
                    return t < 14;
                }, () -> { });
            }
            case "FALL_1" -> { // Split the Ground
                Vec3 way = flat(sp.getLookAngle()), from = sp.position();
                Set<UUID> met = new HashSet<>();
                Vec3[] last = {from};
                sound(w, from, SoundEvents.ANVIL_LAND, 0.7f, 0.6f);
                Ongoing.start(sp, name, t -> {
                    for (int k = 0; k < 2; k++) {
                        Vec3 p = floor(w, from.add(way.scale(1.8 + 1.3 * (t * 2 + k))).with(net.minecraft.core.Direction.Axis.Y, last[0].y), 3);
                        if (Math.abs(p.y - last[0].y) > 2.2) {
                            return false;
                        }
                        last[0] = p;
                        Vec3 side = way.yRot(Mth.HALF_PI).scale((k == 0 ? 1 : -1) * 0.6);
                        show(sp, z, Element.STONE.ordinal(), Conjured.RISE, p.add(side), 30, 0.62 * size);
                        List<LivingEntity> hit = Foes.around(sp, p, 1.7 * size).stream().filter(e -> met.add(e.getUUID())).toList();
                        strike(sp, z, hit, 13 * power);
                        hit.forEach(e -> shove(e, new Vec3(0, 0.75, 0)));
                        sound(w, p, Sounds.STONE.get(), 1.1f, Sounds.near(0.6f));
                    }
                    return t < 5 * size;
                }, () -> { });
            }
            case "bow" -> { // Arrow Rain
                Vec3 p = aim(sp, 30);
                double r = 4 * size;
                mark(sp, z, p, 14, r);
                sound(w, sp.position(), SoundEvents.CROSSBOW_SHOOT, 1.2f, 0.7f);
                RandomSource rnd = sp.getRandom();
                Ongoing.start(sp, name, t -> {
                    if (t >= 12) {
                        double a = rnd.nextDouble() * Math.PI * 2, d = Math.sqrt(rnd.nextDouble()) * r;
                        Vec3 to = p.add(Math.cos(a) * d, 0, Math.sin(a) * d), from = to.add(-1.5, 13, 1);
                        com.ssbleach.watch.Shaft.loose(w, sp, from, to.subtract(from).normalize(), 2.4, 3.2f * power, z.color(), true, e -> {
                            e.invulnerableTime = 0;
                            return Foes.is(sp, e);
                        }, e -> Release.touch(sp, e, z));
                        if (t % 3 == 0) {
                            strike(sp, z, Foes.around(sp, p, r), 1.3f * power);
                            sound(w, p, SoundEvents.ARROW_HIT, 0.8f, 1.3f);
                        }
                    }
                    return t < 46;
                }, () -> { });
            }
            default -> { // Five Cuts
                Vec3 way = flat(sp.getLookAngle());
                sp.push(way.x * 0.9, 0.1, way.z * 0.9);
                sp.hurtMarked = true;
                Ongoing.start(sp, name, t -> {
                    if (t % 3 == 0) {
                        boolean end = t == 12;
                        sp.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
                        strike(sp, z, front(sp, 3.4 * size, 70), (end ? 6 : 3) * power);
                        Vec3 f = Vec3.directionFromRotation(0, sp.getYRot()), side = f.yRot(Mth.HALF_PI), c = sp.position().add(f.scale(1.6)).add(0, 1.1, 0);
                        for (int l = -1; l <= 1; l++) { // three lines each time
                            for (int i = -5; i <= 5; i++) {
                                Vec3 p = c.add(side.scale(i * 0.24 * (t / 3 % 2 == 0 ? 1 : -1))).add(0, i * 0.16 + l * 0.32, 0);
                                w.sendParticles(Spark.glow(z.color(), 1.3f), p.x, p.y, p.z, 1, 0, 0, 0, 0);
                            }
                        }
                        sound(w, c, Sounds.SLASH.get(), 1, Sounds.near(end ? 0.7f : 1.4f));
                    }
                    return t < 12;
                }, () -> { });
            }
        }
        return true;
    }

    /** True once a sweep that starts on their right and goes round has reached somebody. */
    private static boolean passed(ServerPlayer sp, LivingEntity e, float yaw, float swept) {
        Vec3 to = e.position().subtract(sp.position());
        float at = (float) (Mth.atan2(-to.x, to.z) * Mth.RAD_TO_DEG);
        return Mth.positiveModulo(yaw + 90 - at, 360) <= swept || swept >= 355;
    }

    /** Whatever's in front of a closed gate stays there, and some of it goes back. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onHurt(LivingHurtEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp && GATES.contains(sp.getUUID()) && e.getSource().getSourcePosition() != null) {
            Vec3 to = e.getSource().getSourcePosition().subtract(sp.position());
            if (flat(to).dot(Vec3.directionFromRotation(0, sp.getYRot())) > 0.1) {
                float all = e.getAmount();
                e.setAmount(all * 0.2f);
                sound(sp.serverLevel(), sp.position(), Sounds.CLASH.get(), 1, Sounds.near(0.8f));
                if (e.getSource().getEntity() instanceof LivingEntity by && by != sp && Foes.is(sp, by) && !e.getSource().is(net.minecraft.world.damagesource.DamageTypes.THORNS)) {
                    by.hurt(sp.damageSources().thorns(sp), all * 0.4f);
                }
            }
        }
    }

    // ---- every fourth cut

    @SubscribeEvent
    public static void onSwing(AttackEntityEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp && sp.getAttackStrengthScale(0.5f) > 0.8f && ZanpakutoItem.ownedBy(sp.getMainHandItem(), sp)) {
            SWUNG.put(sp.getUUID(), new int[] {e.getTarget().getId(), sp.tickCount});
        }
    }

    @SubscribeEvent
    public static void onDamage(LivingDamageEvent e) {
        if (!(e.getSource().getDirectEntity() instanceof ServerPlayer sp)) {
            return;
        }
        int[] s = SWUNG.get(sp.getUUID());
        if (s != null && s[0] == e.getEntity().getId() && s[1] == sp.tickCount) {
            SWUNG.remove(sp.getUUID()); // only the swing itself
            Zanpakuto z = ZanpakutoItem.of(sp.getMainHandItem());
            if (z != null) {
                cut(sp, e.getEntity(), z);
                int until = TWICE.getOrDefault(sp.getUUID(), 0);
                if (until > sp.tickCount && until < sp.tickCount + 1000 && Foes.is(sp, e.getEntity())) {
                    float again = e.getAmount() * 0.5f;
                    LivingEntity who = e.getEntity();
                    Ongoing.start(sp, "twice", t -> {
                        if (t == 6 && who.isAlive()) {
                            who.invulnerableTime = 0;
                            com.ssbleach.hollow.Study.as(com.ssbleach.hollow.Study.Way.MOVES, () -> who.hurt(sp.damageSources().indirectMagic(sp, sp), again));
                            dust(sp, z, who.getBoundingBox().getCenter(), 12, 0.4, 2);
                            sound(sp.serverLevel(), who.position(), Sounds.SLASH.get(), 0.8f, Sounds.near(1.7f));
                        }
                        return t < 6;
                    }, () -> { });
                }
            }
        }
    }

    /** One more cut, with a blade or an arrow. Asleep, they don't count. */
    static void cut(ServerPlayer sp, LivingEntity e, Zanpakuto z) {
        if (!Release.inShikai(sp) && !Release.inBankai(sp) || !Foes.is(sp, e)) {
            return;
        }
        if (COUNT.merge(sp.getUUID(), 1, Integer::sum) < CUTS) {
            return;
        }
        COUNT.put(sp.getUUID(), 0);
        // after the blow itself has landed, so that it isn't lost in the same moment
        Ongoing.start(sp, "fourth", t -> {
            if (t == 1) {
                fourth(sp, e, z, Release.power(sp));
            }
            return t < 1;
        }, () -> { });
    }

    static void fourth(ServerPlayer sp, LivingEntity e, Zanpakuto z, float power) {
        ServerLevel w = sp.serverLevel();
        Vec3 p = floor(w, e.position(), 4);
        double small = Mth.clamp(e.getBbWidth() * 0.45, 0.35, 1.4);
        if (z.element() == Element.STORM) {
            nearest(sp, 10, 3).forEach(o -> bolt(sp, z, o, 3 * power, 0.6));
            return;
        }
        if (z.element() != Element.WIND && z.element() != Element.MOON) {
            show(sp, z, p, 20, small);
        }
        dust(sp, z, e.getBoundingBox().getCenter(), 14, 0.4, 2);
        switch (z.element()) {
            case FLAME -> {
                strike(sp, z, Foes.around(sp, e.position(), 2.6), 4 * power);
                sound(w, p, Sounds.FIRE.get(), 0.8f, Sounds.near(1.2f));
            }
            case ICE -> {
                strike(sp, z, List.of(e), 3 * power);
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 6), sp);
                sound(w, p, Sounds.ICE.get(), 0.9f, Sounds.near(1.3f));
            }
            case WIND -> {
                show(sp, z, Element.WIND.ordinal(), Conjured.SPIN, p, 18, small * 1.2);
                strike(sp, z, List.of(e), 3 * power);
                shove(e, new Vec3(0, 0.75, 0));
                sp.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 60, 1, false, false, true));
            }
            case SHADOW -> {
                strike(sp, z, List.of(e), 6 * power); // the same cut again, from its own shadow
                sound(w, p, Sounds.BLOOD.get(), 1, Sounds.near(0.5f));
            }
            case MOON -> {
                show(sp, z, Element.MOON.ordinal(), Conjured.FALL, p, 16, small);
                strike(sp, z, List.of(e), 3 * power);
                sp.heal(3);
            }
            case BLOOD -> sp.heal(Math.min(5, 1 + strike(sp, z, List.of(e), 5 * power) * 0.2f));
            case STONE -> {
                strike(sp, z, List.of(e), 3 * power);
                e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 1), sp);
                sp.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 120, 0, false, false, true));
                sound(w, p, Sounds.STONE.get(), 1.2f, Sounds.near(0.7f));
            }
            default -> { }
        }
    }

    // ---- the last act

    /** Everything the Bankai has left, at once. */
    static boolean last(ServerPlayer sp, Zanpakuto z) {
        long now = sp.server.overworld().getGameTime();
        var t = PlayerSoulApi.addonData(sp, SsBleach.ID);
        if (Ongoing.running(sp, "last") || now - t.getLong(Release.BANKAI_FROM) < LAST_AFTER || !Release.ready(sp, LAST, Rank.TRANSCENDENT, LAST_COST)) {
            return false;
        }
        float power = Release.power(sp);
        PlayerSoulApi.spend(sp, LAST_COST, LAST);
        t.putLong(Release.BANKAI_UNTIL, now + LAST_TAKES + 5); // it holds just long enough
        if (sp.level().dimension() == com.ssbleach.palace.Palace.LEVEL) {
            com.ssbleach.palace.Voice.used(sp, LAST);
        }
        sp.displayClientMessage(Component.translatable(lastKey(z)).withStyle(c -> c.withColor(z.color()).withBold(true)), true);
        ServerLevel w = sp.serverLevel();
        sound(w, sp.position(), SoundEvents.BEACON_ACTIVATE, 2, 0.5f);
        dust(sp, z, sp.position().add(0, 1, 0), 80, 1, 3);
        sp.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, LAST_TAKES, 1, false, false));
        Scenes.finish(sp, z.color(), lastKey(z), z.name());
        java.util.function.IntPredicate go = act(sp, z, power);
        Ongoing.start(sp, "last", go, () -> {
            PlayerSoulApi.addonData(sp, SsBleach.ID).putLong(Release.BANKAI_UNTIL, 0);
            if (ZanpakutoItem.ownedBy(sp.getMainHandItem(), sp)) {
                ZanpakutoItem.show(sp, sp.getMainHandItem());
            }
        });
        return true;
    }

    private static java.util.function.IntPredicate act(ServerPlayer sp, Zanpakuto z, float power) {
        ServerLevel w = sp.serverLevel();
        Vec3 mid = sp.position();
        RandomSource rnd = sp.getRandom();
        return switch (z.element()) {
            case FLAME -> t -> { // the Last Bonfire: three rings of it
                if (t == 6 || t == 18 || t == 30) {
                    int k = (t - 6) / 12;
                    double r = 4.6 + 3.2 * k;
                    for (int i = 0; i < 5 + 4 * k; i++) {
                        double a = i * Math.PI * 2 / (5 + 4 * k) + k;
                        Vec3 p = floor(w, mid.add(Math.cos(a) * r, 0, Math.sin(a) * r), 6);
                        show(sp, z, p, 62 - 12 * k, 0.75 + 0.35 * k);
                        Conjured.make(w, Conjured.Kind.FLAMES, p, (float) Math.toDegrees(a) + 90, null, 60 - 12 * k, 1.5f + 0.4f * k, null).painted(z.color(), 0xFFFFFF, 1.5f + 0.7f * k);
                    }
                    Conjured.make(w, Conjured.Kind.TREMOR, mid.add(0, 0.05, 0), 0, null, 14, (float) r + 2, null).painted(z.color(), 0xFFFFFF, (float) r + 2);
                    sound(w, mid, Sounds.FIRE.get(), 2, Sounds.near(0.5f));
                    strike(sp, z, Foes.around(sp, mid, r + 2), 11 * power);
                } else if (t > 30 && t % 8 == 0) {
                    strike(sp, z, Foes.around(sp, mid, 12), 2 * power);
                }
                return t < 66;
            };
            case ICE -> { // Winter Stays
                List<LivingEntity> held = new ArrayList<>();
                yield t -> {
                    if (t == 4) {
                        Conjured.make(w, Conjured.Kind.FROST, mid, 0, null, 70, 13, null);
                        held.addAll(Foes.around(sp, mid, 14));
                        held.forEach(e -> {
                            show(sp, z, floor(w, e.position(), 6), 48, Mth.clamp(e.getBbHeight() * 0.7, 0.9, 3));
                            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 9), sp);
                            e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 50, 4), sp);
                        });
                        for (int i = 0; i < 16; i++) {
                            double a = rnd.nextDouble() * Math.PI * 2, d = 5 + rnd.nextDouble() * 8;
                            show(sp, z, floor(w, mid.add(Math.cos(a) * d, 0, Math.sin(a) * d), 6), 48, 0.9 + rnd.nextDouble() * 0.9);
                        }
                        sound(w, mid, Sounds.ICE.get(), 2, Sounds.near(0.5f));
                    }
                    if (t == 46) {
                        held.removeIf(e -> !e.isAlive());
                        held.forEach(e -> w.sendParticles(Spark.flake(pale(z), 2), e.getX(), e.getY(0.5), e.getZ(), 40, 0.6, 0.9, 0.6, 0.15));
                        sound(w, mid, Sounds.ICE.get(), 2, Sounds.near(0.5f));
                        strike(sp, z, held, 32 * power);
                    }
                    return t < 50;
                };
            }
            case STORM -> t -> { // the Whole Sky
                if (t % 4 == 0) {
                    List<LivingEntity> who = Foes.around(sp, sp.position(), 18);
                    if (!who.isEmpty()) {
                        bolt(sp, z, who.get(rnd.nextInt(who.size())), 10 * power, 1.7);
                    }
                    double a = rnd.nextDouble() * Math.PI * 2, d = 4 + rnd.nextDouble() * 12;
                    show(sp, z, Element.STORM.ordinal(), Conjured.STRIKE, floor(w, sp.position().add(Math.cos(a) * d, 0, Math.sin(a) * d), 8), 10, 1.5);
                    if (t % 12 == 0) {
                        sound(w, sp.position(), Sounds.STORM.get(), 1.4f, Sounds.near(1));
                    }
                }
                return t < 72;
            };
            case WIND -> { // the Still Middle
                Conjured c = show(sp, z, Element.WIND.ordinal(), Conjured.SPIN, mid, 84, 3.6);
                Conjured c2 = show(sp, z, Element.WIND.ordinal(), Conjured.SPIN, mid, 84, 5);
                yield t -> {
                    c.setPos(sp.position());
                    c2.setPos(sp.position());
                    List<LivingEntity> who = Foes.around(sp, sp.position(), 14);
                    for (LivingEntity e : who) { // round and round, and never all the way in
                        Vec3 to = sp.position().subtract(e.position()).multiply(1, 0, 1);
                        double k = give(e), far = to.length();
                        if (k > 0 && far > 0.1) {
                            Vec3 in = to.normalize();
                            e.setDeltaMovement(in.yRot(Mth.HALF_PI).scale(0.55 * k).add(in.scale(far > 4 ? 0.35 * k : -0.1)).add(0, e.getY() < sp.getY() + 2.5 ? 0.14 : 0, 0));
                            e.hurtMarked = true;
                        }
                    }
                    if (t % 8 == 4) {
                        strike(sp, z, who, 3 * power);
                        sound(w, sp.position(), Sounds.GALE.get(), 1.2f, Sounds.near(0.8f));
                    }
                    if (t == 74) {
                        strike(sp, z, who, 12 * power);
                        who.forEach(e -> shove(e, flat(e.position().subtract(sp.position())).scale(2).add(0, 0.9, 0)));
                        c.finish();
                        c2.finish();
                    }
                    return t < 76;
                };
            }
            case SHADOW -> { // No Lamp
                sp.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 60, 0, false, false));
                yield t -> {
                    if (t == 2) {
                        Foes.around(sp, mid, 15).forEach(e -> e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 80, 0), sp));
                        w.sendParticles(Spark.glow(0x08060E, 4), mid.x, mid.y + 1.5, mid.z, 260, 6, 1.6, 6, 0.01);
                        sound(w, mid, Sounds.HEARTBEAT.get(), 2, Sounds.near(0.6f));
                    }
                    if (t == 14 || t == 26 || t == 38) { // three times each, and never from where they're looking
                        List<LivingEntity> who = Foes.around(sp, mid, 15);
                        who.forEach(e -> show(sp, z, floor(w, e.position(), 6), 15, Mth.clamp(e.getBbWidth() * 0.9, 0.7, 2.6)));
                        sound(w, mid, Sounds.BLOOD.get(), 1.6f, Sounds.near(0.4f));
                        strike(sp, z, who, 12 * power);
                    }
                    return t < 44;
                };
            }
            case MOON -> { // Long Night
                Vec3 p = aim(sp, 22);
                mark(sp, z, p, 34, 8);
                show(sp, z, Element.MOON.ordinal(), Conjured.FALL, p, 44, 5.5);
                yield t -> {
                    if (t == 34) {
                        ripple(sp, z, p, 11);
                        dust(sp, z, p.add(0, 1, 0), 120, 4, 3);
                        sound(w, p, Sounds.BLAST.get(), 2, Sounds.near(0.5f));
                        sound(w, p, Sounds.MOONLIGHT.get(), 2, Sounds.near(0.5f));
                        strike(sp, z, Foes.around(sp, p, 9), 34 * power);
                        sp.heal(sp.getMaxHealth() * 0.3f);
                    }
                    return t < 40;
                };
            }
            case BLOOD -> { // Everything Owed
                pay(sp, 0.15f);
                Set<UUID> met = new HashSet<>();
                float[] healed = {0};
                yield t -> {
                    if (t % 7 == 3 && t < 38) {
                        double r = 3.4 + 2.2 * (t / 7);
                        int n = 6 + 3 * (t / 7);
                        for (int i = 0; i < n; i++) {
                            double a = i * Math.PI * 2 / n + t;
                            show(sp, z, floor(w, mid.add(Math.cos(a) * r, 0, Math.sin(a) * r), 6), 50 - t / 2, 0.6 + 0.08 * (t / 7) + rnd.nextDouble() * 0.35);
                        }
                        sound(w, mid, Sounds.BLOOD.get(), 2, Sounds.near(0.4f));
                        List<LivingEntity> who = Foes.around(sp, mid, r + 1.4);
                        float took = strike(sp, z, who.stream().filter(e -> met.add(e.getUUID())).toList(), 22 * power) + strike(sp, z, who, 2.5f * power);
                        float back = Math.min(20 - healed[0], took * 0.2f);
                        healed[0] += Math.max(0, back);
                        sp.heal(Math.max(0, back));
                    }
                    return t < 46;
                };
            }
            case STONE -> { // the Mountain Sits Down
                Vec3 p = aim(sp, 18);
                mark(sp, z, p, 24, 7);
                show(sp, z, Element.STONE.ordinal(), Conjured.FALL, p, 34, 4.2);
                yield t -> {
                    if (t == 24) {
                        ripple(sp, z, p, 10);
                        for (int i = 0; i < 9; i++) {
                            double a = i * Math.PI * 2 / 9;
                            show(sp, z, floor(w, p.add(Math.cos(a) * 6, 0, Math.sin(a) * 6), 6), 46, 1.2);
                        }
                        show(sp, z, p, 46, 2.6);
                        sound(w, p, Sounds.BLAST.get(), 2, Sounds.near(0.4f));
                        List<LivingEntity> who = Foes.around(sp, p, 8.5);
                        strike(sp, z, who, 34 * power);
                        who.forEach(e -> {
                            shove(e, new Vec3(0, 0.7, 0));
                            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 3), sp);
                        });
                    }
                    return t < 30;
                };
            }
        };
    }

    // ---- telling people

    /** Once for each thing a blade learns. */
    static void teach(ServerPlayer sp, Zanpakuto z, ItemStack s) {
        var t = PlayerSoulApi.addonData(sp, SsBleach.ID);
        if (!t.getBoolean("own_keys_told")) {
            t.putBoolean("own_keys_told", true);
            sp.sendSystemMessage(Component.translatable("zanpakuto.ssbleach.keys", Component.keybind("key.ssbleach.shikai"), Component.keybind("key.ssbleach.bankai"), Component.keybind("key.ssbleach.art"), Component.keybind("key.ssbleach.switch")).withStyle(net.minecraft.ChatFormatting.AQUA));
        }
        int ch = Ladder.chapter(sp);
        int now = PlayerSoulApi.rank(sp).atLeast(Rank.TRANSCENDENT) && ch >= Ladder.LAST_ACT ? 3 : PlayerSoulApi.rank(sp).atLeast(WEAPON_RANK) && ch >= Ladder.WEAPON_ART ? 2 : PlayerSoulApi.rank(sp).atLeast(ART_RANK) && ch >= Ladder.ART ? 1 : 0, was = t.getInt("own_taught");
        if (now > was) {
            t.putInt("own_taught", now);
            Component key = Component.keybind("key.ssbleach.art");
            for (int i = was + 1; i <= now; i++) {
                String what = i == 1 ? elementKey(z) : i == 2 ? weaponKey(s, z) : lastKey(z);
                sp.sendSystemMessage(Component.translatable("art.ssbleach.learned." + i, Component.literal(z.name()).withStyle(c -> c.withColor(z.color())), Component.translatable(what).withStyle(c -> c.withColor(z.color())), key));
            }
            sp.playNotifySound(Sounds.MOONLIGHT.get(), SoundSource.PLAYERS, 1.5f, Sounds.near(1));
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        UUID id = e.getEntity().getUUID();
        COUNT.remove(id);
        SWUNG.remove(id);
        GATES.remove(id);
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent e) {
        COUNT.clear();
        SWUNG.clear();
        GATES.clear();
    }

    static boolean gated(Entity e) {
        return GATES.contains(e.getUUID());
    }
}
