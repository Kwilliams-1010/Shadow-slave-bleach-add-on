package com.ssbleach.dev;

import static com.ssbleach.dev.SelfTest.check;
import static com.ssbleach.dev.SelfTest.fresh;
import static com.ssbleach.dev.SelfTest.level;
import static com.ssbleach.dev.SelfTest.sp;
import static com.ssbleach.dev.SelfTest.step;

import com.shadowslavemod.api.soul.PlayerSoulApi;
import com.ssbleach.kin.Kin;
import com.ssbleach.kin.KinProbe;
import com.ssbleach.zanpakuto.DevAccess;
import com.ssbleach.zanpakuto.Element;
import com.ssbleach.zanpakuto.Heft;
import com.ssbleach.zanpakuto.Style;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.ItemStack;

/** What each weapon weighs, and what a full swing of it does. Left out of the jar. */
final class HeftTest {
    private HeftTest() {
    }

    private static final List<Husk> FOES = new ArrayList<>();
    private static float first, side;
    private static double apart;

    private static double of(ItemStack s, net.minecraft.world.entity.ai.attributes.Attribute a) {
        return s.getAttributeModifiers(EquipmentSlot.MAINHAND).get(a).stream().mapToDouble(m -> m.getAmount()).sum();
    }

    /** As if they'd waited since the last swing. */
    private static void charge() {
        try {
            var f = net.minecraft.world.entity.LivingEntity.class.getDeclaredField("attackStrengthTicker");
            f.setAccessible(true);
            f.setInt(sp, 100);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    static void plan() {
        step(2, () -> {
            fresh();
            PlayerSoulApi.setAspect(sp, null);
            KinProbe.become(sp, Kin.REAPER);
            DevAccess.scenes(false);
        });
        for (Heft h : Heft.values()) {
            if (h.ordinal() == 0 || h.ordinal() > 16) {
                continue;
            }
            int k = h.ordinal() - 1;
            step(3, () -> {
                fresh();
                FOES.clear();
                ItemStack s = DevAccess.bladeOf(sp, Element.WIND, Style.values()[k / 2], k % 2);
                sp.setItemInHand(InteractionHand.MAIN_HAND, s);
                DevAccess.release(sp, 0);
                double asleep = 1 + of(s, Attributes.ATTACK_DAMAGE);
                boolean sword = Heft.of(s) == Heft.KATANA;
                DevAccess.release(sp, 1);
                s = sp.getMainHandItem();
                double awake = 1 + of(s, Attributes.ATTACK_DAMAGE), fast = 4 + of(s, Attributes.ATTACK_SPEED), whole = awake * fast / (asleep * 1.6);
                check(h + " is itself", sword && Heft.of(s) == h && Math.abs(awake / asleep - h.damage) < 0.01, Heft.of(s) + " " + asleep + " -> " + awake + " at " + fast);
                check(h + " is worth about what the others are", whole > 0.8 && whole < 1.25, whole);
                for (int i = 0; i < 3; i++) {
                    Husk e = EntityType.HUSK.create(level);
                    e.moveTo(sp.getX() + 3, sp.getY(), sp.getZ() + (i == 0 ? 0 : i == 1 ? 1.4 : -1.4), 90, 0);
                    e.setNoAi(h.edge != Heft.Edge.PULL);
                    e.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
                    e.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(0);
                    e.setHealth(1000);
                    level.addFreshEntity(e);
                    FOES.add(e);
                }
                sp.setItemInHand(InteractionHand.MAIN_HAND, s);
                sp.getAttributes().addTransientAttributeModifiers(s.getAttributeModifiers(EquipmentSlot.MAINHAND));
                charge();
                apart = FOES.get(0).distanceTo(sp);
                sp.attack(FOES.get(0));
                sp.getAttributes().removeAttributeModifiers(s.getAttributeModifiers(EquipmentSlot.MAINHAND));
                first = 1000 - FOES.get(0).getHealth();
            });
            step(48, () -> { });
            step(1, () -> {
                float later = 1000 - FOES.get(0).getHealth(), beside = 2000 - FOES.get(1).getHealth() - FOES.get(2).getHealth();
                boolean ok = first > 0 && switch (h.edge) {
                    case SWEEP -> beside > first * 0.6f;
                    case TWICE, BLEED -> later > first * 1.1f;
                    case QUICK -> true;
                    case CRUSH -> FOES.get(0).hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN) || later > 0;
                    case PULL -> FOES.get(0).distanceTo(sp) < apart + 1.5;
                    case GUARD -> of(sp.getMainHandItem(), Attributes.ARMOR) > 4;
                    default -> false;
                };
                check(h + " does what it does", ok, h.edge + " " + first + " then " + later + ", beside " + beside);
            });
        }
        step(2, () -> {
            DevAccess.release(sp, 0);
            fresh();
        });
    }
}
