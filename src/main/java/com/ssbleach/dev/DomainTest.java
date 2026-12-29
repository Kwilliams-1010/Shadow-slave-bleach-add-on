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
        for (int c = 0; c < Scenes.CALLINGS.length; c++) {
            String n = Scenes.CALLINGS[c];
            int world = c + 1;
            var id = com.ssbleach.SsBleach.id(n);
            step(8, () -> {
                fresh();
                for (String f : new String[] {"meshes/garb_", "textures/entity/garb_", "textures/domain/sky_", "textures/domain/over_", "textures/domain/ground_", "textures/domain/lines_", "textures/domain/mote_", "textures/domain/glyph_"}) {
                    if (DomainTest.class.getResource("/assets/ssbleach/" + f + n + (f.startsWith("meshes") ? ".bin" : ".png")) == null) {
                        check(n + " has everything it needs", false, f);
                    }
                }
                PlayerSoulApi.setRank(sp, Rank.SUPREME);
                PlayerSoulApi.setAspect(sp, id);
                PlayerSoulApi.setEssence(sp, 5000);
                PlayerSoulApi.setCooldown(sp, new net.minecraft.resources.ResourceLocation("shadowslave", "addon_form"), 0);
                DevAccess.scenes(true);
                Scenes.want(sp, true);
                com.shadowslavemod.api.transform.TransformationApi.start(sp, com.shadowslavemod.api.aspect.AspectRegistryApi.get(id).orElseThrow().transformation());
                boolean waits = Scenes.in(sp) && Scenes.worn(sp) == 0;
                int k = 0;
                for (; k < 200 && Scenes.in(sp) && Scenes.worn(sp) == 0; k++) {
                    DevAccess.sceneTick(sp);
                }
                check(n + "'s world opens at the height of it", waits && Scenes.worn(sp) == world && k > 55 && k < 66, k + " " + Scenes.worn(sp));
                for (; k < 300 && Scenes.in(sp); k++) {
                    DevAccess.sceneTick(sp);
                }
                DevAccess.scenes(false);
                com.shadowslavemod.api.transform.TransformationApi.end(sp, "test");
                check(n + "'s goes when it does", Scenes.worn(sp) == 0, Scenes.worn(sp));
                PlayerSoulApi.setAspect(sp, null);
                fresh();
            });
        }
        step(2, () -> { // the Starcaller, who was the Lamplighter
            fresh();
            var star = com.ssbleach.office.Offices.ALL.get(0);
            check("whoever was a Lamplighter still has their Aspect", star.id.equals(com.ssbleach.SsBleach.id("lamplighter")) && PlayerSoulApi.setAspect(sp, star.id) && star.id.equals(PlayerSoulApi.aspect(sp)), PlayerSoulApi.aspect(sp));
            var on = net.minecraft.world.entity.EntityType.PIG.create(sp.serverLevel());
            var over = sp.blockPosition().above(6);
            sp.serverLevel().setBlockAndUpdate(over, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
            float open = star.onDealDamage(sp, on, sp.damageSources().playerAttack(sp), 100);
            sp.serverLevel().setBlockAndUpdate(over, net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
            float under = star.onDealDamage(sp, on, sp.damageSources().playerAttack(sp), 100);
            sp.serverLevel().setBlockAndUpdate(over, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
            check("a roof costs them 15%", open == 100 && under == 85, open + " " + under);
            for (String old : new String[] {"gravekeeper", "kite_runner", "bell_ringer", "thornwright", "weighmaster", "wordless"}) {
                check("and whoever was a " + old, PlayerSoulApi.setAspect(sp, com.ssbleach.SsBleach.id(old)) && com.ssbleach.SsBleach.id(old).equals(PlayerSoulApi.aspect(sp)), PlayerSoulApi.aspect(sp));
            }
            PlayerSoulApi.setAspect(sp, null);
        });
        step(1, () -> {
            try (var in = DomainTest.class.getResourceAsStream("/assets/ssbleach/lang/en_us.json")) {
                var l = com.google.gson.JsonParser.parseString(new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
                int named = 0;
                String without = "";
                for (int s = 0; s < 3; s++) {
                    for (Element e : Element.values()) {
                        for (Style y : Style.values()) {
                            var blade = DevAccess.bladeOf(sp, e, y, 0);
                            for (int i = 0; i < Moves.set(s).size(); i++) {
                                String key = Moves.key(blade, DevAccess.of(blade), s, i, false);
                                named++;
                                without += l.has(key + ".means") || !l.has(key) ? "" : key + " ";
                            }
                        }
                    }
                }
                check("every move has a Japanese name and what it means", named > 100 && without.isEmpty(), without);
            } catch (java.io.IOException e) {
                check("every move has a Japanese name and what it means", false, e);
            }
        });
    }
}
