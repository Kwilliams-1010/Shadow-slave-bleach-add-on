package com.ssbleach.dev;

import static com.ssbleach.dev.SelfTest.check;
import static com.ssbleach.dev.SelfTest.fresh;
import static com.ssbleach.dev.SelfTest.level;
import static com.ssbleach.dev.SelfTest.sp;
import static com.ssbleach.dev.SelfTest.step;

import com.ssbleach.hollow.ModEntities;
import com.ssbleach.hollow.Study;
import com.ssbleach.hollow.Study.Way;
import com.ssbleach.hollow.StudyProbe;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** What a boss makes of somebody. Left out of the jar. */
final class StudyTest {
    private static Mob king;

    private StudyTest() {
    }

    private static Mob boss() {
        Mob m = ModEntities.SHIROTSUNO.get().create(level);
        m.setNoAi(true);
        m.moveTo(8.5, 200, 0.5, 90, 0);
        level.addFreshEntity(m);
        return m;
    }

    /** What one blow takes off it. */
    private static float blow(Way w, float much) {
        float had = king.getHealth();
        king.invulnerableTime = 0;
        Study.as(w, () -> king.hurt(sp.damageSources().playerAttack(sp), much));
        return had - king.getHealth();
    }

    private static void dress(LivingEntity e, boolean on) {
        for (var s : new Object[][] {{EquipmentSlot.HEAD, Items.NETHERITE_HELMET}, {EquipmentSlot.CHEST, Items.NETHERITE_CHESTPLATE}, {EquipmentSlot.LEGS, Items.NETHERITE_LEGGINGS}, {EquipmentSlot.FEET, Items.NETHERITE_BOOTS}}) {
            e.setItemSlot((EquipmentSlot) s[0], on ? new ItemStack((net.minecraft.world.item.Item) s[1]) : ItemStack.EMPTY);
        }
    }

    static void plan() {
        float[] v = new float[6];
        step(2, () -> {
            fresh();
            sp.getInventory().clearContent();
            king = boss();
            v[0] = blow(Way.MOVES, 60);
            check("a first blow lands as it should", v[0] > 5, v[0]);
            check("and it knows nothing yet", StudyProbe.read(king, sp) == null, "");
            king.setHealth(king.getMaxHealth());
            StudyProbe.forget(king);
            // one way, over and over
            for (int i = 0; i < 12; i++) {
                StudyProbe.teach(king, sp, Way.MOVES, 0.02f);
            }
            check("a quarter of its health later it has read them", StudyProbe.read(king, sp) == Way.MOVES && Study.knows(king, sp, Way.MOVES) > 0.35f, Study.knows(king, sp, Way.MOVES));
            v[1] = blow(Way.MOVES, 60);
            v[2] = blow(Way.SPELLS, 60);
            check("so that does less", v[1] < v[0] * 0.68f && v[1] >= v[0] * 0.45f, v[1] + " of " + v[0]);
            check("and anything else doesn't", v[2] > v[0] * 0.95f, v[2] + " of " + v[0]);
            for (int i = 0; i < 12; i++) {
                StudyProbe.teach(king, sp, Way.SPELLS, 0.02f);
            }
            check("change, and it forgets the first", Study.knows(king, sp, Way.MOVES) < 0.12f && StudyProbe.read(king, sp) == Way.SPELLS, Study.knows(king, sp, Way.MOVES));
            StudyProbe.forget(king);
            for (int i = 0; i < 40; i++) {
                StudyProbe.teach(king, sp, Way.values()[i % 3], 0.02f);
            }
            check("take turns, and it never catches up", StudyProbe.read(king, sp) == null, Study.knows(king, sp, Way.BLADE) + " " + Study.knows(king, sp, Way.SPELLS));
            StudyProbe.forget(king);
            for (int i = 0; i < 100; i++) {
                StudyProbe.teach(king, sp, Way.SHOTS, 0.05f);
            }
            check("never more than half", Study.knows(king, sp, Way.SHOTS) <= 0.5f, Study.knows(king, sp, Way.SHOTS));
            // what counts as what
            check("arrows are arrows", StudyProbe.way(level.damageSources().arrow(new net.minecraft.world.entity.projectile.Arrow(level, sp), sp)) == Way.SHOTS, "");
            check("a blow without a swing is a power", StudyProbe.way(sp.damageSources().indirectMagic(sp, sp)) == Way.POWERS, "");
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(new net.minecraftforge.event.entity.player.AttackEntityEvent(sp, king));
            check("with one, it's their blade", StudyProbe.way(sp.damageSources().playerAttack(sp)) == Way.BLADE, "");
            Husk h = net.minecraft.world.entity.EntityType.HUSK.create(level);
            check("somebody else's is a friend's", StudyProbe.way(level.damageSources().mobAttack(h)) == Way.FRIENDS, "");
        });
        // far too strong
        step(2, () -> {
            king.discard();
            king = boss();
            float all = 0, one = blow(Way.values()[0], 200);
            for (int i = 1; i < 12; i++) {
                all = blow(Way.values()[i % 5], 200);
            }
            check("somebody far too strong is slowed down", all < one * 0.75f && all > one * 0.05f, one + " -> " + all);
            king.discard();
            king = boss();
            float huge = blow(Way.MOVES, 20000);
            check("but nothing is stopped altogether", huge > king.getMaxHealth() * 0.3f, huge + " of " + king.getMaxHealth());
            king.discard();
            king = boss();
            king.hurt(level.damageSources().genericKill(), Float.MAX_VALUE);
            check("and /kill still kills", king.isDeadOrDying() || king.getHealth() < 1, king.getHealth());
            king.discard();
            // well armoured
            king = boss();
            float bare = Study.weight(king, sp), took = Study.toughness(sp);
            dress(sp, true);
            for (int i = 0; i < 40; i++) {
                sp.getAttributes().addTransientAttributeModifiers(sp.getItemBySlot(EquipmentSlot.CHEST).getAttributeModifiers(EquipmentSlot.CHEST));
            }
            for (EquipmentSlot s : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                sp.getAttributes().addTransientAttributeModifiers(sp.getItemBySlot(s).getAttributeModifiers(s));
            }
            float worn = Study.weight(king, sp);
            check("armor makes it hit harder", worn > bare && worn <= 1.9f && Study.toughness(sp) > took * 2, bare + " -> " + worn + ", " + took + " -> " + Study.toughness(sp));
            check("but wearing it is still better", worn / Study.toughness(sp) < bare / took * 0.75f, worn / Study.toughness(sp) + " of " + bare / took);
            for (EquipmentSlot s : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                sp.getAttributes().removeAttributeModifiers(sp.getItemBySlot(s).getAttributeModifiers(s));
            }
            dress(sp, false);
            check("a Husk isn't a boss", Study.weight(net.minecraft.world.entity.EntityType.HUSK.create(level), sp) == 1, "");
        });
        // and its answers
        for (Way w : Way.values()) {
            if (w == Way.HEALING) {
                continue;
            }
            Husk[] h = new Husk[2];
            step(30, () -> {
                fresh();
                king = boss();
                h[0] = net.minecraft.world.entity.EntityType.HUSK.create(level);
                h[1] = net.minecraft.world.entity.EntityType.HUSK.create(level);
                boolean round = w == Way.BLADE || w == Way.FRIENDS;
                for (int i = 0; i < 2; i++) {
                    h[i].setNoAi(true);
                    h[i].getAttribute(Attributes.MAX_HEALTH).setBaseValue(200);
                    h[i].setHealth(200);
                    h[i].moveTo(round ? i == 0 ? 5.5 : -3.5 : i == 0 ? 1.5 : -6.5, 200, 0.5, 0, 0);
                    level.addFreshEntity(h[i]);
                }
                StudyProbe.answer(king, sp, w);
            });
            step(1, () -> check("it has an answer to " + w + ", where it said it would", h[0].getHealth() < 200 && h[1].getHealth() == 200, h[0].getHealth() + " " + h[1].getHealth()));
        }
        step(1, () -> {
            king.discard();
            fresh();
        });
    }
}
