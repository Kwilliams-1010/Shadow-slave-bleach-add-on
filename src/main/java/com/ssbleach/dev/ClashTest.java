package com.ssbleach.dev;

import static com.ssbleach.dev.SelfTest.check;
import static com.ssbleach.dev.SelfTest.fresh;
import static com.ssbleach.dev.SelfTest.level;
import static com.ssbleach.dev.SelfTest.sp;
import static com.ssbleach.dev.SelfTest.step;

import com.mojang.authlib.GameProfile;
import com.shadowslavemod.api.soul.PlayerSoulApi;
import com.shadowslavemod.api.transform.TransformationApi;
import com.shadowslavemod.soul.Rank;
import com.ssbleach.SsBleach;
import com.ssbleach.hollow.Meridian;
import com.ssbleach.hollow.ModEntities;
import com.ssbleach.realm.Ladder;
import com.ssbleach.zanpakuto.Clash;
import com.ssbleach.zanpakuto.DevAccess;
import com.ssbleach.zanpakuto.Element;
import com.ssbleach.zanpakuto.Release;
import com.ssbleach.zanpakuto.Style;
import java.util.UUID;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraftforge.common.util.FakePlayer;

/** Two people with a Bankai each, and not enough sky. Left out of the jar. */
final class ClashTest {
    private ClashTest() {
    }

    private static FakePlayer rival;
    private static Meridian her;
    private static float had, hadHer;

    private static void own(ServerPlayer p, Element e, Rank r, float health, double x) {
        p.moveTo(sp.getX() + x, sp.getY(), sp.getZ(), 0, 0);
        PlayerSoulApi.setAspect(p, null);
        PlayerSoulApi.setRank(p, r);
        Ladder.grant(p, 7);
        PlayerSoulApi.setEssence(p, 5000);
        DevAccess.release(p, 0);
        DevAccess.restBankai(p);
        p.setItemInHand(InteractionHand.MAIN_HAND, DevAccess.bladeOf(p, e, Style.FANG, 0));
        DevAccess.bankai(p, DevAccess.of(p.getMainHandItem()));
        p.setHealth(p.getMaxHealth() * health);
        DevAccess.clashNow(p);
    }

    /** Forty of each of them, and what's on the ground afterwards. */
    private static void drops() {
        step(5, () -> {
            fresh();
            level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, sp.getBoundingBox().inflate(40)).forEach(net.minecraft.world.entity.Entity::discard); // what earlier tests left
            for (String n : new String[] {"lesser_hollow", "winged_hollow", "adjuchas", "menos_grande", "countsworn", "murmur", "tethered", "wakeful"}) {
                java.util.Map<String, Integer> what = new java.util.TreeMap<>();
                int[] piles = new int[2];
                for (int i = 0; i < 80; i++) {
                    boolean mine = i < 40;
                    var m = (net.minecraft.world.entity.Mob) net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getValue(SsBleach.id(n)).create(level);
                    m.moveTo(sp.getX() + 3, sp.getY(), sp.getZ(), 0, 0);
                    level.addFreshEntity(m);
                    m.setHealth(0.1f);
                    m.invulnerableTime = 0;
                    for (int k = 0; k < 4 && m.isAlive(); k++) {
                        m.invulnerableTime = 0;
                        m.hurt(mine ? sp.damageSources().playerAttack(sp) : sp.damageSources().fellOutOfWorld(), 9999);
                    }
                    for (var d : level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, sp.getBoundingBox().inflate(12))) {
                        piles[mine ? 0 : 1]++;
                        what.merge(d.getItem().getItem().toString() + (d.lifespan <= 1200 ? "" : "*"), d.getItem().getCount(), Integer::sum);
                        d.discard();
                    }
                    m.discard();
                }
                check(n + " doesn't litter", piles[0] <= 52 && piles[0] > 4 && piles[1] == 0, piles[0] + " piles from 40, " + piles[1] + " when nobody did it: " + what);
            }
        });
    }

    static void plan() {
        drops();
        step(30, () -> {
            fresh();
            DevAccess.scenes(false);
            for (var q : net.minecraft.core.BlockPos.betweenClosed(sp.blockPosition().offset(-14, 0, -14), sp.blockPosition().offset(14, 8, 14))) {
                level.setBlock(q, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
            }
            rival = new FakePlayer(level, new GameProfile(UUID.fromString("22222222-2222-3333-4444-555555555555"), "Rival")) {
                @Override
                public boolean canHarmPlayer(net.minecraft.world.entity.player.Player p) {
                    return true;
                }
            };
            own(sp, Element.FLAME, Rank.SACRED, 1, 0);
            own(rival, Element.ICE, Rank.SUPREME, 1, 6);
            check("both of them are open", Clash.open(sp) && Clash.open(rival), "");
            check("the higher rank is worth more", Clash.power(sp) > Clash.power(rival), Clash.power(sp) + " / " + Clash.power(rival));
            float full = Clash.power(rival);
            rival.setHealth(rival.getMaxHealth() * 0.5f);
            check("and half dead is worth less", Clash.power(rival) < full * 0.85f, Clash.power(rival) + " / " + full);
            rival.setHealth(rival.getMaxHealth());
            DevAccess.clashes(sp, false);
            check("nobody who has said no", !DevAccess.clash(sp, rival), "");
            DevAccess.clashes(sp, true);
            rival.moveTo(sp.getX() + 20, sp.getY(), sp.getZ(), 0, 0);
            check("nor from too far off", !DevAccess.clash(sp, rival), "");
            rival.moveTo(sp.getX() + 6, sp.getY(), sp.getZ(), 0, 0);
            check("two Bankai near each other clash", DevAccess.clash(sp, rival) && DevAccess.clashState(sp) == 1 && DevAccess.clashState(rival) == -1, DevAccess.clashState(sp));
            check("and only once at a time", !DevAccess.clash(sp, rival), "");
            had = rival.getHealth();
        });
        step(75, () -> {
            rival.invulnerableTime = 0;
            rival.hurt(rival.damageSources().generic(), 5);
            sp.hurt(sp.damageSources().generic(), 5);
            check("nothing else gets in", rival.getHealth() >= had && Clash.in(sp), rival.getHealth() + " / " + had);
            check("they face each other, a little apart", sp.distanceTo(rival) > 8 && sp.distanceTo(rival) < 12, sp.distanceTo(rival));
        });
        step(35, () -> {
            check("the weaker one's Bankai is gone", !Clash.open(rival) && Clash.open(sp), Clash.open(rival) + " " + Clash.open(sp));
            check("and nearly half of their life", rival.getHealth() < had * 0.6f && rival.getHealth() > had * 0.4f, had + " -> " + rival.getHealth());
            check("it has to rest", PlayerSoulApi.cooldown(rival, SsBleach.id("own_bankai")) > 1000, PlayerSoulApi.cooldown(rival, SsBleach.id("own_bankai")));
        });
        step(100, () -> {
            check("and it's over", DevAccess.clashState(sp) == 2, "");
            fresh();
            own(sp, Element.WIND, Rank.SUPREME, 0.3f, 0);
            sp.setItemInHand(InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY);
            DevAccess.release(rival, 0);
            rival.moveTo(sp.getX() + 6, sp.getY(), sp.getZ(), 0, 0);
            rival.setHealth(rival.getMaxHealth());
            PlayerSoulApi.setEssence(rival, 5000);
            PlayerSoulApi.setAspect(rival, SsBleach.id("impaler"));
            PlayerSoulApi.setCooldown(rival, new ResourceLocation("shadowslave", "addon_form"), 0);
            TransformationApi.start(rival, com.shadowslavemod.api.aspect.AspectRegistryApi.get(SsBleach.id("impaler")).orElseThrow().transformation());
            DevAccess.clashNow(rival);
            had = sp.getHealth();
            check("an Aspect's against a blade's", DevAccess.clash(sp, rival) && DevAccess.clashState(sp) == -1, Clash.power(sp) + " / " + Clash.power(rival));
        });
        step(30, () -> {
            check("losing it with little left doesn't leave nothing at once", !Clash.open(sp) && Clash.open(rival) && sp.getHealth() < had, had + " -> " + sp.getHealth());
        });
        step(20, () -> {
            fresh();
            own(sp, Element.STONE, Rank.SACRED, 1, 0);
            DevAccess.clashNow(rival);
            rival.moveTo(sp.getX() + 5, sp.getY(), sp.getZ(), 0, 0);
            check("again", DevAccess.clash(sp, rival), "");
        });
        step(5, () -> {
            rival.discard();
        });
        step(5, () -> {
            check("whoever leaves has lost", DevAccess.clashState(sp) == 2 && Clash.open(sp) && !Clash.open(rival), DevAccess.clashState(sp) + " " + Clash.open(rival));
            TransformationApi.end(rival, "test");
            PlayerSoulApi.setAspect(rival, null);
        });
        step(3, () -> {
            fresh();
            own(sp, Element.STORM, Rank.SACRED, 1, 0);
            her = ModEntities.MERIDIAN.get().create(level);
            her.moveTo(sp.getX() + 7, sp.getY(), sp.getZ(), 0, 0);
            level.addFreshEntity(her);
            check("not while she's still holding back", !DevAccess.clash(sp, her), "");
            her.setHealth(her.getMaxHealth() * 0.5f);
        });
        step(100, () -> {
            her.now(Meridian.Move.STALK);
            check("the Long Watch's captain meets them", DevAccess.clash(sp, her) && DevAccess.clashState(sp) == 1, DevAccess.clashState(sp) + " " + her.state() + " " + Clash.power(sp));
            hadHer = her.getHealth();
        });
        step(30, () -> {
            check("she's dazzled, and it hurt", her.state() == Meridian.Move.DAZZLED && her.getHealth() < hadHer - her.getMaxHealth() * 0.05f, her.state() + " " + hadHer + " -> " + her.getHealth());
            check("a clash takes nothing from whoever wins", Release.inBankai(sp), "");
        });
        step(5, () -> {
            DevAccess.clashNow(sp);
            her.now(Meridian.Move.STALK);
            check("and she doesn't do it again right away", !DevAccess.clash(sp, her), "");
            her.discard();
            DevAccess.release(sp, 0);
            sp.setItemInHand(InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY);
            fresh();
        });
    }
}
