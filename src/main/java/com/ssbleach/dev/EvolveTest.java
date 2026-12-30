package com.ssbleach.dev;

import static com.ssbleach.dev.SelfTest.check;
import static com.ssbleach.dev.SelfTest.fresh;
import static com.ssbleach.dev.SelfTest.level;
import static com.ssbleach.dev.SelfTest.sp;
import static com.ssbleach.dev.SelfTest.step;

import com.shadowslavemod.api.soul.PlayerSoulApi;
import com.shadowslavemod.soul.Rank;
import com.ssbleach.item.ModItems;
import com.ssbleach.kin.Evolution;
import com.ssbleach.kin.Kin;
import com.ssbleach.kin.KinProbe;
import com.ssbleach.kin.Kindred;
import com.ssbleach.realm.Realms;
import com.ssbleach.zanpakuto.DevAccess;
import com.ssbleach.zanpakuto.Element;
import com.ssbleach.zanpakuto.Style;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.ItemStack;

/** The Hogyoku and what it does. Left out of the jar. */
final class EvolveTest {
    private EvolveTest() {
    }

    private static Husk near, beside;

    private static void as(Kin k, Rank r, int step) {
        fresh();
        DevAccess.scenes(false);
        DevAccess.endForm(sp);
        DevAccess.release(sp, 0);
        PlayerSoulApi.setAspect(sp, null);
        PlayerSoulApi.setRank(sp, r);
        PlayerSoulApi.setEssence(sp, 5000);
        KinProbe.become(sp, k);
        KinProbe.rested(sp);
        Evolution.set(sp, step);
        sp.removeAllEffects();
        sp.setShiftKeyDown(false);
        sp.getInventory().clearContent();
        sp.getAbilities().instabuild = false;
        sp.setHealth(sp.getMaxHealth());
    }

    private static ItemStack stones(int n) {
        sp.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.HOGYOKU.get(), n));
        return sp.getMainHandItem();
    }

    private static Husk husk(double x, double z) {
        Husk h = EntityType.HUSK.create(level);
        h.moveTo(sp.getX() + x, sp.getY(), sp.getZ() + z, 90, 0);
        h.setNoAi(true);
        h.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
        h.setHealth(1000);
        level.addFreshEntity(h);
        return h;
    }

    private static float hit(float by) {
        return net.minecraftforge.common.ForgeHooks.onLivingHurt(sp, sp.damageSources().generic(), by);
    }

    /** What a blow of ten from them does to it. */
    private static float deals(net.minecraft.world.entity.LivingEntity to) {
        return net.minecraftforge.common.ForgeHooks.onLivingHurt(to, sp.damageSources().playerAttack(sp), 10);
    }

    static void plan() {
        step(1, () -> { // opening the creative inventory
            String what = "";
            int n = 0;
            try {
                var tab = ModItems.TAB.get();
                tab.buildContents(new net.minecraft.world.item.CreativeModeTab.ItemDisplayParameters(level.enabledFeatures(), true, level.registryAccess()));
                n = tab.getDisplayItems().size();
            } catch (RuntimeException x) {
                what = x.toString();
            }
            check("our creative tab opens", what.isEmpty() && n > 60, n + " " + what);
        });
        step(3, () -> {
            boolean was = sp.getAbilities().instabuild;
            as(Kin.REAPER, Rank.SLEEPER, 0);
            ItemStack s = stones(4);
            check("too young for it", !Evolution.use(sp, s) && !Evolution.use(sp, s) && Evolution.of(sp) == 0 && s.getCount() == 4, "");
            as(Kin.REAPER, Rank.TRANSCENDENT, 0);
            s = stones(4);
            double health = sp.getAttributeValue(Attributes.MAX_HEALTH), hits = sp.getAttributeBaseValue(Attributes.ATTACK_DAMAGE);
            check("it asks first", !Evolution.use(sp, s) && Evolution.of(sp) == 0 && s.getCount() == 4, "");
            check("and then it does it", Evolution.use(sp, s) && Evolution.of(sp) == 1 && s.getCount() == 3, s.getCount());
            check("two hearts more", sp.getAttributeValue(Attributes.MAX_HEALTH) == health + 4 && sp.getHealth() == sp.getMaxHealth(), sp.getMaxHealth());
            check("asked again for the next", !Evolution.use(sp, s) && Evolution.use(sp, s) && Evolution.of(sp) == 2 && s.getCount() == 2, "");
            check("the last takes two", !Evolution.use(sp, s) && Evolution.use(sp, s) && Evolution.of(sp) == 3 && s.isEmpty(), Evolution.of(sp));
            check("seven hearts by the end", sp.getAttributeValue(Attributes.MAX_HEALTH) == health + 14, sp.getAttributeValue(Attributes.MAX_HEALTH));
            check("it's remembered", Realms.done(sp, "evolved_1") && Realms.done(sp, "evolved_3"), "");
            s = stones(1);
            check("and there's no fourth", !Evolution.use(sp, s) && !Evolution.use(sp, s) && s.getCount() == 1, "");
            check("everybody can see it", KinProbe.look(sp) / Kindred.EVOLVED == 3 && Kindred.world(KinProbe.look(sp)) == 0, KinProbe.look(sp));
            sp.getAbilities().instabuild = was;
        });
        step(50, () -> { // crossing over
            boolean was = sp.getAbilities().instabuild;
            as(Kin.REAPER, Rank.TRANSCENDENT, 2);
            ItemStack s = stones(2);
            sp.setShiftKeyDown(true);
            check("sneaking asks about the other side", !Evolution.use(sp, s) && Kindred.of(sp) == Kin.REAPER, "");
            check("and a Reaper's a Maskbearer", Evolution.use(sp, s) && Kindred.of(sp) == Kin.BEARER && Evolution.of(sp) == 2 && s.getCount() == 1, Kindred.of(sp));
            check("who can't cross again", !Evolution.use(sp, s) && !Evolution.use(sp, s) && s.getCount() == 1, "");
            as(Kin.HOLLOW, Rank.TRANSCENDENT, 1);
            s = stones(1);
            sp.setShiftKeyDown(true);
            check("and a Hollow's an Unmasked", !Evolution.use(sp, s) && Evolution.use(sp, s) && Kindred.of(sp) == Kin.UNMASKED && s.isEmpty(), Kindred.of(sp));
            sp.setShiftKeyDown(false);
            sp.getAbilities().instabuild = was;
        });
        step(3, () -> { // what each of them gets
            as(Kin.REAPER, Rank.TRANSCENDENT, 0);
            sp.setItemInHand(InteractionHand.MAIN_HAND, DevAccess.bladeOf(sp, Element.STORM, Style.FANG, 0));
            near = husk(2, 0);
            beside = husk(2, 2);
            float plain = deals(near);
            Evolution.set(sp, 2);
            check("a Reaper's blade bites deeper", deals(near) > plain * 1.08f, plain + " -> " + deals(near));
            Evolution.set(sp, 3);
            Kindred.power(sp);
            float was = beside.getHealth();
            check("Stillness hits harder", deals(near) > plain * 1.9f, "");
            check("and whoever's beside them", beside.getHealth() < was, was + " -> " + beside.getHealth());
            as(Kin.UNMASKED, Rank.TRANSCENDENT, 1);
            float took = hit(10);
            Evolution.set(sp, 2);
            check("an Unmasked's skin", hit(10) < took * 0.9f, took + " -> " + hit(10));
            as(Kin.HOLLOW, Rank.TRANSCENDENT, 3);
            sp.setHealth(10);
        });
        step(3, () -> { });
        step(45, () -> { });
        step(3, () -> {
            check("a Hollow closes up by itself", sp.getHealth() > 10, sp.getHealth());
            as(Kin.WAKEFUL, Rank.TRANSCENDENT, 3);
            sp.setItemInHand(InteractionHand.MAIN_HAND, DevAccess.bladeOf(sp, Element.STORM, Style.FANG, 0));
            Husk far = husk(16, 0), close = husk(3, 0);
            check("a Wakeful's better from far away", deals(far) > deals(close) * 1.25f, deals(close) + " " + deals(far));
            as(Kin.KEEPSAKER, Rank.TRANSCENDENT, 3);
            var inv = sp.getAbilities();
            boolean no = inv.invulnerable;
            inv.invulnerable = false;
            float once = net.minecraftforge.common.ForgeHooks.onLivingDamage(sp, sp.damageSources().generic(), 100000), again = net.minecraftforge.common.ForgeHooks.onLivingDamage(sp, sp.damageSources().generic(), 100000);
            inv.invulnerable = no;
            check("a Keepsaker's held on to, once", once == 0 && again > 0, once + " " + again);
            as(Kin.BEARER, Rank.TRANSCENDENT, 0);
            int lasts = com.ssbleach.kin.Mastery.lasts(sp);
            Evolution.set(sp, 1);
            check("a mask stays on longer", com.ssbleach.kin.Mastery.lasts(sp) == lasts * 3 / 2, lasts);
        });
        step(3, () -> { // where the pieces come from
            as(Kin.REAPER, Rank.TRANSCENDENT, 0);
            Realms.kept(sp).getCompound("ssbleach_kin").remove("fragments_2");
            Evolution.beaten(sp, 2, 0);
            check("three from a boss", sp.getInventory().countItem(ModItems.HOGYOKU_FRAGMENT.get()) == 3 && Realms.done(sp, "fragment"), sp.getInventory().countItem(ModItems.HOGYOKU_FRAGMENT.get()));
            Evolution.beaten(sp, 2, 4);
            check("and more from a hard one", sp.getInventory().countItem(ModItems.HOGYOKU_FRAGMENT.get()) == 6, "");
            var made = level.getRecipeManager().byKey(com.ssbleach.SsBleach.id("hogyoku"));
            check("nine make one", made.isPresent() && made.get().getResultItem(level.registryAccess()).is(ModItems.HOGYOKU.get()) && made.get().getIngredients().size() == 9, "");
            as(Kin.REAPER, Rank.SUPREME, 0);
            for (var h : new net.minecraft.world.entity.Entity[] {near, beside}) {
                h.discard();
            }
        });
    }
}
