package com.ssbleach.dev;

import com.shadowslavemod.api.soul.PlayerSoulApi;
import com.shadowslavemod.soul.Rank;
import com.ssbleach.SsBleach;
import com.ssbleach.client.Tunes;
import com.ssbleach.fx.Sounds;
import com.ssbleach.realm.Ladder;
import com.ssbleach.seireitei.Seireitei;
import com.ssbleach.squad.SquadProbe;
import com.ssbleach.squad.Squad;
import com.ssbleach.zanpakuto.DevAccess;
import com.ssbleach.zanpakuto.Element;
import com.ssbleach.zanpakuto.Style;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;

/** Listens. Left out of the jar. */
final class SoundShots {
    private static final AtomicInteger PENDING = new AtomicInteger();
    private static final List<Object[]> STEPS = new ArrayList<>();
    private static final Set<String> HEARD = new TreeSet<>();
    private static int at, waited;

    private static void server(int after, Consumer<ServerPlayer> what) {
        STEPS.add(new Object[]{after, what, null});
    }

    private static void client(int after, Consumer<Minecraft> what) {
        STEPS.add(new Object[]{after, null, what});
    }

    private static void say(String what, boolean ok, Object detail) {
        SsBleach.LOG.info("[real] {} {} - {}", ok ? "PASS" : "FAIL", what, detail);
    }

    private static void heard(int after, String what, String... ids) {
        client(after, mc -> {
            SsBleach.LOG.info("[real] AT {}", what);
            say(what + " is heard", HEARD.containsAll(List.of(ids)), HEARD);
            HEARD.clear();
        });
    }

    private static void clear(ServerPlayer sp) {
        for (var w : sp.server.getAllLevels()) {
            for (var x : w.getAllEntities()) {
                if (x instanceof com.ssbleach.hollow.GrandFisher g) {
                    SsBleach.LOG.info("[real] FISHER {} {} {} removed {} seen {} far {}", w.dimension().location(), g.position(), g.state(), g.isRemoved(), sp.getBoundingBox().inflate(190).contains(g.position()), g.distanceTo(sp));
                }
            }
        }
        sp.serverLevel().getEntitiesOfClass(Mob.class, sp.getBoundingBox().inflate(190)).forEach(net.minecraft.world.entity.Entity::discard);
    }

    private static void plan() {
        client(1, mc -> {
            mc.options.getSoundSourceOptionInstance(SoundSource.MASTER).set(1.0);
            for (SoundSource s : SoundSource.values()) {
                say("volume " + s, true, mc.options.getSoundSourceVolume(s));
            }
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.client.event.sound.PlaySoundEvent e) -> {
                if (e.getOriginalSound().getLocation().getNamespace().equals(SsBleach.ID)) {
                    HEARD.add(e.getName());
                }
            });
            int bad = 0, all = 0;
            for (var id : mc.getSoundManager().getAvailableSounds()) {
                if (id.getNamespace().equals(SsBleach.ID)) {
                    all++;
                    bad += mc.getSoundManager().getSoundEvent(id).getWeight() < 1 ? 1 : 0;
                }
            }
            say("every sound is there", all >= 50 && bad == 0, all + " / " + bad);
        });
        server(1, sp -> {
            sp.setGameMode(GameType.CREATIVE);
            sp.serverLevel().setWeatherParameters(20000, 0, false, false);
            PlayerSoulApi.setRank(sp, Rank.SUPREME);
            Ladder.grant(sp, 7);
            com.ssbleach.zanpakuto.Scenes.want(sp, false);
            com.ssbleach.kin.KinProbe.become(sp, com.ssbleach.kin.Kin.REAPER);
            var w = sp.server.overworld();
            w.getChunk(56, 56);
            sp.teleportTo(w, 900.5, w.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, 900, 900), 900.5, 0, 0);
            clear(sp);
        });
        server(60, SoundShots::clear);
        server(60, SoundShots::clear);
        for (String who : new TreeSet<>(com.ssbleach.zanpakuto.Scenes.bosses())) {
            server(60, sp -> {
                Mob m = (Mob) net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getValue(SsBleach.id(who)).create(sp.serverLevel());
                var t = new net.minecraft.nbt.CompoundTag();
                m.addAdditionalSaveData(t);
                t.putBoolean("buried", false);
                m.readAdditionalSaveData(t);
                m.moveTo(900.5, sp.getY(), 916.5, 180, 0);
                m.setPersistenceRequired();
                sp.serverLevel().addFreshEntity(m);
            });
            client(140, mc -> say(who + " has its tune", Tunes.playing().equals(who), Tunes.playing()));
            server(200, SoundShots::clear);
            client(130, mc -> say(who + ": and it stops", Tunes.playing().isEmpty(), Tunes.playing()));
        }
        client(1, mc -> HEARD.clear());
        server(5, sp -> {
            sp.setItemInHand(InteractionHand.MAIN_HAND, DevAccess.bladeOf(sp, Element.STORM, Style.FANG, 0));
            DevAccess.restArts(sp);
            DevAccess.restBankai(sp);
            PlayerSoulApi.setEssence(sp, 5000);
            sp.swing(InteractionHand.MAIN_HAND, true);
        });
        heard(10, "a swing", "slash");
        server(5, sp -> {
            com.ssbleach.realm.Realms.kept(sp).getAllKeys().removeIf(k -> k.startsWith("met_"));
            DevAccess.use(sp);
        });
        heard(20, "a release", "shikai");
        server(80, sp -> {
            PlayerSoulApi.setEssence(sp, 5000);
            say("bankai", DevAccess.bankai(sp, DevAccess.of(sp.getMainHandItem())), "");
        });
        heard(20, "bankai", "bankai");
        server(100, sp -> {
            DevAccess.release(sp, 0);
            DevAccess.aceRested(sp);
            PlayerSoulApi.setEssence(sp, 5000);
            say("ultimate", com.ssbleach.zanpakuto.Ace.use(sp), "");
        });
        heard(20, "the ultimate", "ultimate");
        server(60, sp -> com.ssbleach.zanpakuto.Ace.use(sp));
        heard(190, "the last blow", "last_blow");
        server(60, sp -> {
            for (String who : new String[]{"lesser_hollow", "winged_hollow", "menos_grande", "adjuchas"}) {
                Mob m = (Mob) net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getValue(SsBleach.id(who)).create(sp.serverLevel());
                m.moveTo(sp.getX() + 4, sp.getY(), sp.getZ() + 4, 0, 0);
                m.setNoAi(true);
                sp.serverLevel().addFreshEntity(m);
                m.playAmbientSound();
                m.hurt(sp.damageSources().playerAttack(sp), 1);
                m.invulnerableTime = 0;
                m.hurt(sp.damageSources().playerAttack(sp), 100000);
            }
        });
        heard(15, "a Hollow's voice", "hollow_voice", "hollow_hurt", "hollow_death", "winged_voice", "giant_voice");
        server(5, sp -> {
            clear(sp);
            sp.teleportTo(sp.server.getLevel(Seireitei.LEVEL), 0.5, 64, 36.5, 0, 0);
            com.ssbleach.realm.Realms.kept(sp).remove("ssbleach_squad");
            SquadProbe.join(sp, Squad.GATE);
            sp.setGameMode(GameType.SURVIVAL);
            sp.setInvulnerable(true);
        });
        client(130, mc -> {
            mc.setScreen(null);
            say("the town has its tune", mc.getSituationalMusic().getEvent().value().getLocation().getPath().equals("music.seireitei"), mc.getSituationalMusic().getEvent().value().getLocation());
            HEARD.clear();
        });
        client(1300, mc -> say("and plays it, before long", HEARD.contains("music.seireitei") || HEARD.contains("seireitei"), HEARD));
        server(5, sp -> SquadProbe.exam(sp));
        client(160, mc -> say("holding the gate has its tune", Tunes.playing().equals("the_line"), Tunes.playing() + " " + HEARD));
        client(200, mc -> mc.options.getSoundSourceOptionInstance(SoundSource.MASTER).set(0.0));
        client(5, Minecraft::stop);
    }

    @SuppressWarnings("unchecked")
    static void tick(Minecraft mc, int t) {
        if (STEPS.isEmpty()) {
            plan();
        }
        var server = mc.getSingleplayerServer();
        if (PENDING.get() > 0 || at >= STEPS.size() || waited++ < (int) STEPS.get(at)[0]) {
            return;
        }
        Object[] s = STEPS.get(at++);
        waited = 0;
        if (s[1] == null) {
            ((Consumer<Minecraft>) s[2]).accept(mc);
            return;
        }
        PENDING.incrementAndGet();
        server.execute(() -> {
            try {
                ((Consumer<ServerPlayer>) s[1]).accept(server.getPlayerList().getPlayers().get(0));
            } catch (Throwable x) {
                SsBleach.LOG.error("[real] FAIL the tour itself, step " + at, x);
            } finally {
                PENDING.decrementAndGet();
            }
        });
    }

    private SoundShots() {
    }
}
