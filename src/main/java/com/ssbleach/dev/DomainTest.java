package com.ssbleach.dev;

import static com.ssbleach.dev.SelfTest.check;
import static com.ssbleach.dev.SelfTest.fresh;
import static com.ssbleach.dev.SelfTest.level;
import static com.ssbleach.dev.SelfTest.sp;
import static com.ssbleach.dev.SelfTest.step;

import com.shadowslavemod.api.soul.PlayerSoulApi;
import com.shadowslavemod.soul.Rank;
import com.ssbleach.hollow.ModEntities;
import com.ssbleach.realm.Ladder;
import com.ssbleach.zanpakuto.DevAccess;
import com.ssbleach.zanpakuto.Element;
import com.ssbleach.zanpakuto.Moves;
import com.ssbleach.zanpakuto.Release;
import com.ssbleach.zanpakuto.Scenes;
import com.ssbleach.zanpakuto.Style;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;

/** What a Bankai does as it opens and as it ends. Left out of the jar. */
final class DomainTest {
    private DomainTest() {
    }

    private static LivingEntity near, boss;
    private static float had, hadBoss;

    static void plan() {
        step(60, () -> {
            for (Element e : Element.values()) {
                String n = e.name().toLowerCase(java.util.Locale.ROOT), a = "/assets/ssbleach/";
                for (String f : new String[] {"meshes/garb_" + n + ".bin", "textures/entity/garb_" + n + ".png", "textures/entity/garb_" + n + "_glow.png", "textures/domain/sky_" + n + ".png", "textures/domain/over_" + n + ".png", "textures/domain/ground_" + n + ".png", "textures/domain/lines_" + n + ".png", "textures/domain/mote_" + n + ".png", "textures/domain/glyph_" + n + ".png"}) {
                    if (DomainTest.class.getResource(a + f) == null) {
                        check(n + " has everything it needs", false, f);
                    }
                }
            }
            check("eight outfits, skies and grounds", DomainTest.class.getResource("/assets/ssbleach/font/brush.json") != null, "");
            fresh();
            for (var q : net.minecraft.core.BlockPos.betweenClosed(sp.blockPosition().offset(-14, 0, -14), sp.blockPosition().offset(14, 8, 14))) {
                level.setBlock(q, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
            }
            PlayerSoulApi.setRank(sp, Rank.TRANSCENDENT);
            Ladder.grant(sp, 7);
            PlayerSoulApi.setEssence(sp, 5000);
            DevAccess.scenes(false);
            DevAccess.release(sp, 0);
            DevAccess.restBankai(sp);
            sp.setItemInHand(InteractionHand.MAIN_HAND, DevAccess.bladeOf(sp, Element.WIND, Style.FANG, 0));
            var h = EntityType.HUSK.create(level);
            h.setNoAi(false);
            h.goalSelector.removeAllGoals(g -> true);
            h.moveTo(sp.getX() + 4, sp.getY(), sp.getZ(), 0, 0);
            level.addFreshEntity(h);
            near = h;
            var b = ModEntities.KAZOE.get().create(level);
            b.setNoAi(true);
            b.moveTo(sp.getX() - 4, sp.getY(), sp.getZ(), 0, 0);
            level.addFreshEntity(b);
            boss = b;
            had = h.getHealth();
            hadBoss = b.getHealth();
            check("it opens", DevAccess.bankai(sp, DevAccess.of(sp.getMainHandItem())), "");
            double push = near.getDeltaMovement().x, lean = -boss.getDeltaMovement().x;
            check("whoever is near is thrown back", push > 0.8, push);
            check("a boss only leans", lean < push * 0.4, lean);
            check("and it hurts nobody", near.getHealth() == had && boss.getHealth() == hadBoss, near.getHealth());
        });
        step(30, () -> {
            DevAccess.scenes(true);
            Scenes.want(sp, true);
            PlayerSoulApi.setEssence(sp, 5000);
            near.setPos(sp.getX() + 2, sp.getY(), sp.getZ());
            boss.discard();
            had = near.getHealth();
            DevAccess.restMoves(sp);
            int st = Moves.state(sp);
            boolean used = Moves.use(sp, 4);
            check("its last move is filmed", used && Scenes.in(sp), st + " " + used + " " + Scenes.in(sp) + " " + Scenes.wanted(sp));
        });
        step(80, () -> check("which doesn't stop it landing", !near.isAlive() || near.getHealth() < had, had + " -> " + near.getHealth()));
        step(1, () -> {
            check("and then it's over", !Scenes.in(sp) && !Release.inBankai(sp), "");
            DevAccess.scenes(false);
            near.discard();
            fresh();
        });
    }
}
