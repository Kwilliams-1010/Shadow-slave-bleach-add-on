package com.ssbleach.zanpakuto;

import com.ssbleach.fx.Sounds;
import com.ssbleach.SsBleach;
import com.ssbleach.fx.Conjured;
import com.ssbleach.net.Net;
import com.ssbleach.realm.Realms;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** What happens in the world while a blade, an Aspect or a boss shows itself. The camera is the owner's alone (client/SceneView.java); everything it films, others see too. */
@Mod.EventBusSubscriber(modid = SsBleach.ID)
public final class Scenes {
    /** How far through it the blade opens. */
    public static final float PEAK = 0.62f;
    private static final String OFF = "scenes_off";

    /** How it's filmed: client/SceneView.java has the camera for each. The first four are {@link Manifest}'s. */
    public static final int RELEASE = 4, RISES = 5, CIRCLED = 6, FAR = 7, ACE = 8, FINISH = 9, CLASH = 10;
    private static final String RARE_ONLY = "scenes_rare", SEEN = "saw_";

    /**
     * What is shown.
     *
     * @param way   whose choreography it has
     * @param art   which of {@link Conjured#ARTS} comes out of the ground
     * @param seal  whose sign is written there; past the last, nobody's
     * @param on    who the camera is on
     * @param name  these four are either words or keys of the language file
     */
    private record Act(int length, int shots, Element way, int art, int seal, int color, Entity on, String name, String meaning, String phrase, String tag, int tagColor) {
        boolean boss() {
            return shots >= RISES && shots <= FAR;
        }

        int pale() {
            return net.minecraft.util.FastColor.ARGB32.lerp(0.15f, 0xFF000000 | color, 0xFFFFFFFF) & 0xFFFFFF;
        }
    }

    private static final class Running {
        final Act act;
        final Vec3 at;
        final float yaw;
        final int length;
        final boolean shields;
        Runnable then;
        int t;

        Running(Act act, Vec3 at, float yaw, boolean shields, Runnable then) {
            this.act = act;
            this.at = at;
            this.yaw = yaw;
            this.length = act.length;
            this.shields = shields;
            this.then = then;
        }

        void open() {
            Runnable r = then;
            then = null;
            if (r != null) {
                r.run();
            }
        }
    }

    private static final Map<UUID, Running> NOW = new HashMap<>();

    private Scenes() {
    }

    public static boolean in(ServerPlayer sp) {
        return NOW.containsKey(sp.getUUID());
    }

    public static boolean wanted(ServerPlayer sp) {
        return !Realms.kept(sp).getBoolean(OFF);
    }

    public static void want(ServerPlayer sp, boolean yes) {
        Realms.kept(sp).putBoolean(OFF, !yes);
        Realms.kept(sp).putBoolean(RARE_ONLY, false);
    }

    /** For the self test, whose player has no screen. */
    static boolean DEV;

    /**
     * @param shields whether nothing can touch them, or they it, until it's over
     * @param then    what the blade does when it opens. It always happens, even if the scene is cut short
     * @return false if there's no scene, and whatever {@code then} was is still to be done
     */
    private static boolean begin(ServerPlayer sp, Act a, boolean shields, Runnable then) {
        if (in(sp) || !wanted(sp) || sp instanceof FakePlayer && !DEV || !sp.isAlive() || sp.isPassenger() || sp.isSpectator()) {
            return false;
        }
        float yaw = sp.getYRot();
        if (a.boss()) { // from the boss's side: which way it looks to see them
            Vec3 d = sp.position().subtract(a.on.position());
            yaw = (float) (Mth.atan2(-d.x, d.z) * Mth.RAD_TO_DEG);
        }
        NOW.put(sp.getUUID(), new Running(a, sp.position(), yaw, shields, then));
        Net.scene(sp, a.on.getId(), a.length, a.shots, a.color, yaw, a.name, a.meaning, a.phrase, a.tag, a.tagColor);
        return true;
    }

    private static Act of(ServerPlayer sp, Zanpakuto z, int length, int shots, String meaning, String tag, int tagColor) {
        return new Act(length, shots, z.element(), z.element().ordinal(), z.element().ordinal(), z.color(), sp, z.name(), meaning, z.phrase(), tag, tagColor);
    }

    /** A blade's Bankai. */
    static boolean bankai(ServerPlayer sp, Zanpakuto z, boolean shields, Runnable then) {
        Rarity r = Rarity.of(sp.getMainHandItem());
        if (r == Rarity.STEADY && shields && Realms.kept(sp).getBoolean(RARE_ONLY)) {
            return false;
        }
        return begin(sp, of(sp, z, r.scene, Manifest.of(z).ordinal(), Manifest.key(z), r == Rarity.STEADY ? "transformation.ssbleach.bankai" : r.key() + ".short", r == Rarity.STEADY ? 0xFFFFFF : r.color), shields, then);
    }

    /** The first time it's released. */
    static boolean first(ServerPlayer sp, Zanpakuto z, Runnable then) {
        return begin(sp, of(sp, z, 56, RELEASE, z.meaning(), "scene.ssbleach.shikai", 0xFFFFFF), true, () -> {
            then.run();
        });
    }

    /** The last thing they have. {@code way} is null for somebody without a blade. */
    static boolean ace(ServerPlayer sp, Element way, int color, String name, String meaning, String phrase, String tag, Runnable then) {
        Element w = way == null ? Element.MOON : way;
        return begin(sp, new Act(Rarity.AGELESS.scene, ACE, w, w.ordinal(), way == null ? 8 : w.ordinal(), color, sp, name, meaning, phrase, tag, 0xFFE9B0), true, then);
    }

    /** The moment it's named. */
    static boolean born(ServerPlayer sp, Zanpakuto z) {
        Rarity r = Rarity.of(z);
        return begin(sp, of(sp, z, Math.max(70, r.scene), Manifest.of(z).ordinal(), z.meaning(), r == Rarity.STEADY ? "scene.ssbleach.born" : r.key() + ".short", r == Rarity.STEADY ? 0xFFFFFF : r.color), true, null);
    }

    /** The last blow: only a camera, and two seconds of it. Nothing stops for it, and it's no shelter. */
    static void finish(ServerPlayer sp, int color, String name, String blade) {
        if (!Realms.kept(sp).getBoolean(RARE_ONLY)) {
            begin(sp, new Act(46, FINISH, Element.MOON, 0, 8, color, sp, name, blade, "", "", 0xFFFFFF), false, null);
        }
    }

    // ---- Aspects

    private record Role(Element way, int art, int seal, int color, int shots, String form) {
    }

    private static final Map<String, Role> ROLES = Map.ofEntries(
            Map.entry("vasto_lorde", new Role(Element.STONE, 27, 8, Forms.Form.VASTO_LORDE.color, 2, "")), Map.entry("hell", new Role(Element.FLAME, 31, 8, Forms.Form.HELL.color, 0, "")), Map.entry("segunda", new Role(Element.SHADOW, 32, 8, Forms.Form.SEGUNDA.color, 1, "")),
            Map.entry("saigo", new Role(Element.WIND, 24, 8, Forms.Form.SAIGO.color, 0, "")), Map.entry("hakuyoku", new Role(Element.MOON, 32, 8, Forms.Form.HAKUYOKU.color, 1, "")), Map.entry("gattai", new Role(Element.STONE, 29, 8, Forms.Form.GATTAI.color, 2, "")), Map.entry("cho", new Role(Element.MOON, 30, 8, Forms.Form.CHO.color, 3, "")),
            Map.entry("ichigo", new Role(Element.SHADOW, 4, 8, 0xD02038, 3, "tensa_zangetsu")), Map.entry("byakuya", new Role(Element.BLOOD, 6, 8, 0xFFA8CC, 1, "senbonzakura_kageyoshi")),
            Map.entry("hitsugaya", new Role(Element.ICE, 1, 1, 0x9BE3FF, 2, "daiguren_hyorinmaru")), Map.entry("yamamoto", new Role(Element.FLAME, 0, 0, 0xFF7A2A, 0, "zanka_no_tachi")),
            Map.entry("aizen", new Role(Element.MOON, 8, 8, 0xC9A8FF, 3, "hogyoku_form")), Map.entry("lamplighter", new Role(Element.FLAME, 15, 8, 0xFFC76A, 0, "lane_of_a_thousand_lamps")),
            Map.entry("gravekeeper", new Role(Element.BLOOD, 17, 8, 0xA8D83E, 2, "the_yard_remembers")), Map.entry("kite_runner", new Role(Element.STONE, 16, 8, 0xE2505A, 1, "a_hundred_strings")),
            Map.entry("bell_ringer", new Role(Element.SHADOW, 18, 8, 0x9FEFE6, 2, "one_note_forever")), Map.entry("thornwright", new Role(Element.BLOOD, 21, 8, 0xE0405C, 0, "the_house_that_grew")),
            Map.entry("wirewalker", new Role(Element.STORM, 2, 2, 0xF5E663, 1, "city_without_a_switch")), Map.entry("tidewright", new Role(Element.MOON, 5, 5, 0x8FC6FF, 0, "the_second_moon")),
            Map.entry("weighmaster", new Role(Element.MOON, 19, 8, 0xA488FF, 2, "court_of_even_hands")), Map.entry("wordless", new Role(Element.SHADOW, 20, 8, 0xE8479E, 3, "a_page_with_nothing_on_it")),
            Map.entry("impaler", new Role(Element.STONE, 23, 8, 0xD8705A, 0, "field_of_iron")), Map.entry("swordstorm", new Role(Element.STONE, 24, 8, 0xA9CBFF, 1, "sky_full_of_swords")),
            Map.entry("hydra", new Role(Element.BLOOD, 25, 8, 0x4FE093, 2, "swamp_that_breathes")), Map.entry("puppeteer", new Role(Element.SHADOW, 26, 8, 0xFF93A8, 3, "everybodys_strings")),
            Map.entry("bone_colossus", new Role(Element.STONE, 27, 8, 0xF0DFB8, 2, "giant_underneath")), Map.entry("night_terror", new Role(Element.SHADOW, 29, 8, 0x8088FF, 3, "one_that_doesnt_sleep")),
            Map.entry("chainwarden", new Role(Element.FLAME, 31, 8, 0xFF7440, 0, "gate_is_shut")),
            Map.entry("harvester", new Role(Element.WIND, 33, 8, 0xDCCB7C, 1, "field_is_ready")),
            Map.entry("winterkill", new Role(Element.ICE, 34, 8, 0xC4EEFF, 2, "day_it_never_thawed")),
            Map.entry("leviathan", new Role(Element.MOON, 35, 8, 0x3CC4DA, 2, "thousand_fathoms")),
            Map.entry("faultwalker", new Role(Element.STONE, 36, 8, 0xDE9650, 0, "nothing_stays_put")),
            Map.entry("faceless", new Role(Element.SHADOW, 37, 8, 0xF4E9DA, 3, "thousand_faces")));

    public static java.util.Set<String> aspects() {
        return java.util.Set.of(CALLINGS);
    }

    /** In this order everywhere: what an Aspect's world is counted by, from 1. The pictures and outfits are named after them. */
    public static final String[] CALLINGS = {"ichigo", "byakuya", "hitsugaya", "yamamoto", "aizen", "lamplighter", "gravekeeper", "kite_runner", "bell_ringer", "thornwright", "wirewalker", "tidewright", "weighmaster", "wordless", "impaler", "swordstorm", "hydra", "puppeteer", "bone_colossus", "night_terror", "chainwarden", "harvester", "winterkill", "leviathan", "faultwalker", "faceless"};
    /** Those, and then what's past a Bankai: see {@link Forms}. */
    public static final String[] WORLDS = java.util.stream.Stream.concat(java.util.Arrays.stream(CALLINGS), java.util.Arrays.stream(Forms.Form.values()).map(Forms.Form::id)).toArray(String[]::new);
    private static final Map<String, Integer> FORMS = new java.util.HashMap<>();
    private static final java.util.Set<UUID> FILMED = new java.util.HashSet<>();

    static {
        for (int i = 0; i < CALLINGS.length; i++) {
            FORMS.put(ROLES.get(CALLINGS[i]).form, i + 1);
        }
    }

    /** @param form the end of a transformation's id @return which of {@link #CALLINGS} it is, from 1, or 0 */
    public static int calling(String form) {
        return FORMS.getOrDefault(form, 0);
    }

    public static int color(int world) {
        return ROLES.get(WORLDS[world - 1]).color;
    }

    /** Whose world this player has open, from 1, or 0. While it's still gathering, nobody's. */
    public static int worn(ServerPlayer sp) {
        var id = com.shadowslavemod.api.transform.TransformationApi.current(sp);
        Forms.Form form = Forms.on(sp);
        int w = !sp.isAlive() ? 0 : form != null ? CALLINGS.length + 1 + form.ordinal() : id == null || !id.getNamespace().equals(SsBleach.ID) ? 0 : calling(id.getPath());
        Running s = w == 0 ? null : NOW.get(sp.getUUID());
        return s != null && s.act.shots != FINISH && !s.act.boss() && s.act.shots != RELEASE && s.t < s.length * PEAK ? 0 : w;
    }

    public static void opened(ServerPlayer sp, int world) {
        FILMED.remove(sp.getUUID());
        Release.burst(sp, color(world));
    }

    /** The heaviest thing an Aspect can do is worth watching, once each time. */
    @SubscribeEvent
    public static void onAbility(com.shadowslavemod.api.event.AbilityActivateEvent.Post e) {
        ServerPlayer sp = e.player();
        int w = worn(sp);
        if (w > 0 && w <= CALLINGS.length && FILMED.size() < 10000 && com.shadowslavemod.api.aspect.AspectRegistryApi.get(SsBleach.id(CALLINGS[w - 1])).map(a -> e.getAbility().equals(a.ability(4))).orElse(false) && FILMED.add(sp.getUUID())) {
            finish(sp, color(w), "ability." + e.getAbility().getNamespace() + "." + e.getAbility().getPath(), "");
        }
    }

    /** An Aspect's Bankai has begun. It goes on behind the scene. */
    public static void aspect(ServerPlayer sp, String who) {
        Forms.shatter(sp); // one at a time
        aspect(sp, who, true);
    }

    private static boolean aspect(ServerPlayer sp, String who, boolean shields) {
        Role r = ROLES.get(who);
        return r != null && begin(sp, new Act(98, r.shots, r.way, r.art, r.seal, r.color, sp, "transformation.ssbleach." + r.form, "aspect.ssbleach." + who, "scene.ssbleach.says." + who, "transformation.ssbleach.bankai", 0xFFFFFF), shields, null);
    }

    // ---- bosses

    private record Entrance(int length, int shots, int color, double from) {
    }

    private static final Map<String, Entrance> ENTRANCES = Map.of("grand_fisher", new Entrance(76, RISES, 0x7FA8E8, 26), "shirotsuno", new Entrance(80, CIRCLED, 0xE0503C, 24), "kazoe", new Entrance(80, FAR, 0xFFCE70, 24),
            "meridian", new Entrance(80, CIRCLED, 0xFF9ED2, 28), "omoshi", new Entrance(90, RISES, 0xF0B24A, 40), "toi", new Entrance(96, FAR, 0xF2ECFF, 40),
            "hitotsu", new Entrance(84, RISES, 0xB48CFF, 34), "kudaki", new Entrance(90, CIRCLED, 0xD8C8FF, 34));

    public static int bossLength(String id) {
        return ENTRANCES.get(id).length;
    }

    public static java.util.Set<String> bosses() {
        return ENTRANCES.keySet();
    }

    /** The first time they come face to face with one. */
    private static void meet(ServerPlayer sp) {
        for (Mob m : sp.serverLevel().getEntitiesOfClass(Mob.class, sp.getBoundingBox().inflate(40), Mob::isAlive)) {
            var id = net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getKey(m.getType());
            Entrance e = id == null || !id.getNamespace().equals(SsBleach.ID) ? null : ENTRANCES.get(id.getPath());
            if (e != null && m.distanceTo(sp) < e.from && !Realms.kept(sp).getBoolean(SEEN + id.getPath()) && up(m) && sp.hasLineOfSight(m) && enter(sp, m, true)) {
                Realms.kept(sp).putBoolean(SEEN + id.getPath(), true);
                return;
            }
        }
    }

    private static boolean up(Mob m) {
        return !(m instanceof com.ssbleach.hollow.GrandFisher f) || !f.isHidden();
    }

    static boolean enter(ServerPlayer sp, Mob m, boolean shields) {
        String id = net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getKey(m.getType()).getPath();
        Entrance e = ENTRANCES.get(id);
        return e != null && begin(sp, new Act(e.length, e.shots, Element.STONE, 7, 8, e.color, m, "entity.ssbleach." + id, "", "scene.ssbleach.says." + id, "scene.ssbleach.boss." + id, e.color), shields, null);
    }

    /** Over, one way or another. */
    public static void end(ServerPlayer sp) {
        Running s = NOW.remove(sp.getUUID());
        if (s != null) {
            Net.sceneOver(sp);
            if (sp.isAlive()) {
                s.open();
            }
        }
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent e) {
        if (e.phase == TickEvent.Phase.END && e.player instanceof ServerPlayer sp) {
            tick(sp);
            if (sp.tickCount % 10 == 3 && !in(sp) && !sp.isCreative() && com.ssbleach.zanpakuto.ZanpakutoEvents.isRealm(sp.level().dimension())) {
                meet(sp);
            }
        }
    }

    static void tick(ServerPlayer sp) {
        Running s = NOW.get(sp.getUUID());
        if (s == null) {
            return;
        }
        int t = s.t++, peak = Math.round(s.length * PEAK);
        if (t >= s.length || s.act.on.isRemoved() || s.act.shots != FINISH && sp.position().distanceToSqr(s.at) > 16) { // done, or something carried them off
            end(sp);
            return;
        }
        if (s.act.shots == FINISH) {
            return;
        }
        sp.setDeltaMovement(Vec3.ZERO);
        sp.resetFallDistance();
        if (sp.position().distanceToSqr(s.at) > 0.01) {
            if (sp.connection != null) {
                sp.connection.teleport(s.at.x, s.at.y, s.at.z, s.act.boss() ? s.yaw + 180 : s.yaw, 0);
            } else {
                sp.setPos(s.at);
            }
        }
        play(sp, s, t, peak);
        if (t == peak) {
            s.open();
        }
    }

    // ---- what each element does with its moment

    private static void piece(ServerLevel level, Vec3 at, Act z, int how, int life, double size) {
        int light = z.art == Element.FLAME.ordinal() ? 0xFFD98A : 0xFFFFFF;
        Conjured.make(level, Conjured.Kind.ART, at, level.random.nextFloat() * 360, null, life, (float) size, null).art(z.art, how != Conjured.RISE ? how : z.art == 15 ? Conjured.LAND : z.art == 16 || z.art == 24 ? Conjured.DROP : how, z.pale(), light); // stars and blades don't grow, they fall
    }

    /** Something out of somebody's world, standing by itself. @param world as {@link com.ssbleach.client.Domain} counts them: eight elements, then the Aspects */
    static void beside(ServerLevel level, Vec3 at, int world, int color, int life, double size) {
        int art = world < 8 ? world : ROLES.get(WORLDS[world - 8]).art, how = art == Element.STORM.ordinal() || art == 15 ? Conjured.RISE : art == 16 || art == 24 ? Conjured.DROP : Conjured.RISE;
        Conjured.make(level, Conjured.Kind.ART, at, level.random.nextFloat() * 360, null, life, (float) size, null).art(art, how, color, art == Element.FLAME.ordinal() ? 0xFFD98A : 0xFFFFFF);
    }

    private static void sound(ServerPlayer sp, SoundEvent s, float loud, float pitch) {
        sp.serverLevel().playSound(null, sp.getX(), sp.getY(), sp.getZ(), s, SoundSource.PLAYERS, loud, pitch);
    }

    /** From the middle: out along the ground, at an angle from where they face. */
    private static Vec3 spot(Running s, double degrees, double far, double up) {
        double d = Mth.wrapDegrees(degrees);
        if (Math.abs(d) < 42) { // nothing grows between them and the camera
            d = d < 0 ? d - 42 : d + 42;
        }
        double a = Math.toRadians(s.yaw + d);
        return s.at.add(-Math.sin(a) * far, up, Math.cos(a) * far);
    }

    private static void play(ServerPlayer sp, Running s, int t, int peak) {
        ServerLevel level = sp.serverLevel();
        Act z = s.act;
        if (z.boss()) {
            entrance(sp, s, t, peak);
            return;
        }
        boolean grand = s.length >= Rarity.AGELESS.scene;
        int left = s.length - t;
        if (t == 0) {
            sound(sp, Sounds.MOONLIGHT.get(), 1.6f, Sounds.near(0.6f));
        }
        if (t == 5) {
            Conjured.seal(level, s.at, grand ? 6 : 4.5, z.seal, z.color, 0xFFFFFF, 1.2f, left);
            sound(sp, SoundEvents.BEACON_POWER_SELECT, 1.2f, 0.6f);
        }
        if (t > 8 && t < peak && t % 2 == 0) { // light runs in towards the blade
            Vec3 p = spot(s, level.random.nextInt(360), 2.5 + level.random.nextDouble() * 3, 0.2 + level.random.nextDouble() * 2.6), d = s.at.add(0, 1.6, 0).subtract(p).scale(0.11);
            level.sendParticles(com.ssbleach.fx.Spark.glow(z.color, 1.6f), p.x, p.y, p.z, 0, d.x, d.y, d.z, 1);
        }
        // eight beats, from a quarter of the way in until just before it opens
        int first = Math.round(s.length * 0.24f), gap = Math.max(2, (peak - 6 - first) / 8), beat = t >= first && (t - first) % gap == 0 ? (t - first) / gap : -1;
        if (beat >= 0 && beat < 8) {
            int stay = left + 6;
            switch (z.way) {
                case FLAME -> { // fires light one after another, in a ring
                    piece(level, spot(s, beat * 45, 4.6, 0), z, Conjured.RISE, stay, 1 + 0.06 * beat);
                    sound(sp, Sounds.FIRE.get(), 0.7f, Sounds.near(0.6f + beat * 0.07f));
                }
                case ICE -> { // it grows outward in four lines
                    for (int k = 0; k < 4; k++) {
                        if (beat % 2 == 0) {
                            piece(level, spot(s, 45 + k * 90 + (beat % 4) * 9, 2.6 + beat * 0.7, 0), z, Conjured.RISE, stay, 0.6 + beat * 0.12);
                        }
                    }
                    sound(sp, Sounds.ICE.get(), 0.8f, Sounds.near(0.5f + beat * 0.08f));
                }
                case STORM -> { // it walks round them
                    piece(level, spot(s, beat * 135, 6 - beat * 0.35, 0), z, Conjured.STRIKE, 10, 0.9);
                    sound(sp, Sounds.STORM.get(), 0.9f, Sounds.near(0.8f + beat * 0.06f));
                }
                case WIND -> {
                    piece(level, spot(s, beat * 45, 5 - beat * 0.2, 0.1), z, Conjured.SPIN, stay, 0.5 + beat * 0.07);
                    sound(sp, Sounds.GALE.get(), 1, Sounds.near(0.6f + beat * 0.08f));
                }
                case SHADOW -> { // it closes in
                    piece(level, spot(s, beat * 45 + 22, 6.4 - beat * 0.36, 0), z, Conjured.RISE, stay, 0.75);
                    sound(sp, Sounds.DUSK.get(), 1, Sounds.near(0.5f + beat * 0.05f));
                }
                case MOON -> { // one great moon behind them, and small ones round about
                    piece(level, beat == 0 ? spot(s, 180, 4.2, 0.6) : spot(s, 180 + (beat % 2 == 0 ? 1 : -1) * (22 + beat * 15), 5.2, 0.5 + (beat % 3) * 0.8), z, beat == 0 ? Conjured.RISE : Conjured.SPIN, stay, beat == 0 ? 2.1 : 0.42);
                    sound(sp, Sounds.MOONLIGHT.get(), 1.4f, Sounds.near(0.6f + beat * 0.09f));
                }
                case BLOOD -> {
                    piece(level, spot(s, beat * 137.5, 2.4 + beat * 0.5, 0), z, Conjured.RISE, stay, 0.7 + 0.05 * beat);
                    sound(sp, Sounds.BLOOD.get(), 1, Sounds.near(0.5f + beat * 0.06f));
                }
                case STONE -> { // a wall goes up behind them
                    piece(level, spot(s, 180 + (beat % 2 == 0 ? 1 : -1) * (beat + 1) / 2 * 24, 4.8, 0), z, Conjured.RISE, stay, 1.35 - 0.06 * beat);
                    sound(sp, Sounds.STONE.get(), 1.3f, Sounds.near(0.5f + beat * 0.03f));
                }
            }
        }
        if (t == Math.max(1, peak - 37)) {
            sound(sp, Sounds.BANKAI_RISE.get(), 1.1f, 1);
        }
        if (t == peak) {
            Conjured.seal(level, s.at, grand ? 11 : 8, z.seal, z.color, 0xFFFFFF, grand ? 9 : 6, left + 4);
            for (int i = 0; i < 40; i++) {
                double a = i * Math.PI / 20;
                level.sendParticles(com.ssbleach.fx.Spark.glow(i % 3 == 0 ? 0xFFFFFF : z.color, 2), s.at.x, s.at.y + 0.6, s.at.z, 0, Math.cos(a) * 0.55, 0.08 + 0.06 * (i % 4), Math.sin(a) * 0.55, 1);
            }
            sound(sp, Sounds.BANKAI.get(), 1.2f, 1);
        }
        if (grand && t == peak + 14) { // it isn't finished yet
            for (int k = 0; k < 6; k++) {
                piece(level, spot(s, 55 + k * 50, 8, 0), z, z.way == Element.STORM ? Conjured.STRIKE : Conjured.RISE, z.way == Element.STORM ? 12 : left, 1.3);
            }
            sound(sp, Sounds.GONG.get(), 1.6f, Sounds.near(0.5f));
        }
    }

    /** Bosses bring their own noise. This only marks the moment they're named. */
    private static void entrance(ServerPlayer sp, Running s, int t, int peak) {
        Entity m = s.act.on;
        if (t == 2) {
            sound(sp, Sounds.GONG.get(), 1.6f, Sounds.near(0.5f));
        }
        if (t == peak) {
            Conjured.seal(sp.serverLevel(), m.position(), 3 + m.getBbWidth() * 1.6, 8, s.act.color, 0xFFFFFF, 1.5f + m.getBbHeight() * 0.6f, 30);
            sound(sp, Sounds.HOLLOW_ROAR.get(), 1, 0.8f);
        }
        // whoever has no entrance of its own waits for the camera
        if (m instanceof Mob mob && s.act.shots != RISES) {
            mob.getNavigation().stop();
            mob.setDeltaMovement(0, Math.min(0, mob.getDeltaMovement().y), 0);
        }
    }

    // ---- nothing interrupts it

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onAttack(LivingAttackEvent e) {
        Running s = NOW.get(e.getEntity().getUUID()), by = e.getSource().getEntity() == null ? null : NOW.get(e.getSource().getEntity().getUUID());
        if (s != null && s.act.shots == FINISH) {
            return;
        }
        if (s != null && e.getEntity() instanceof ServerPlayer sp && !e.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            if (s.shields) {
                e.setCanceled(true);
            } else {
                end(sp);
            }
        } else if (by != null && by.act.shots != FINISH) {
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp) {
            end(sp);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp) {
            end(sp);
        }
    }

    @SubscribeEvent
    public static void onTravel(PlayerEvent.PlayerChangedDimensionEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp) {
            end(sp);
        }
    }

    @SubscribeEvent
    public static void onStop(net.minecraftforge.event.server.ServerStoppedEvent e) {
        NOW.clear();
    }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("ssbleach").then(Commands.literal("scenes")
                .then(Commands.literal("on").executes(c -> say(c.getSource().getPlayerOrException(), true)))
                .then(Commands.literal("off").executes(c -> say(c.getSource().getPlayerOrException(), false)))
                .then(Commands.literal("rare").executes(c -> {
                    ServerPlayer sp = c.getSource().getPlayerOrException();
                    want(sp, true);
                    Realms.kept(sp).putBoolean(RARE_ONLY, true);
                    sp.sendSystemMessage(Component.translatable("scene.ssbleach.rare"));
                    return 1;
                }))
                .then(Commands.literal("again").executes(c -> {
                    ServerPlayer sp = c.getSource().getPlayerOrException();
                    bosses().forEach(b -> Realms.kept(sp).remove(SEEN + b));
                    java.util.List.copyOf(Realms.kept(sp).getAllKeys()).stream().filter(k -> k.startsWith("met_")).forEach(k -> Realms.kept(sp).remove(k));
                    sp.sendSystemMessage(Component.translatable("scene.ssbleach.again"));
                    return 1;
                }))
                .then(Commands.literal("play").executes(c -> {
                    ServerPlayer sp = c.getSource().getPlayerOrException();
                    Component no = show(sp);
                    if (no != null) {
                        c.getSource().sendFailure(no);
                        return 0;
                    }
                    return 1;
                }))));
    }

    private static int say(ServerPlayer sp, boolean yes) {
        want(sp, yes);
        sp.sendSystemMessage(Component.translatable(yes ? "scene.ssbleach.on" : "scene.ssbleach.off"));
        return 1;
    }

    /** Only to look at. Anything that hits them ends it. @return why not, or null */
    static Component show(ServerPlayer sp) {
        if (!wanted(sp)) {
            return Component.translatable("scene.ssbleach.off");
        }
        Zanpakuto z = ZanpakutoItem.of(sp.getMainHandItem());
        boolean blade = z != null && ZanpakutoItem.ownedBy(sp.getMainHandItem(), sp);
        var aspect = com.shadowslavemod.api.soul.PlayerSoulApi.aspect(sp);
        String who = aspect != null && aspect.getNamespace().equals(SsBleach.ID) ? aspect.getPath() : null;
        if (!blade && !ROLES.containsKey(String.valueOf(who))) {
            return Component.translatable("art.ssbleach.hold");
        }
        return (blade ? bankai(sp, z, false, null) : aspect(sp, who, false)) ? null : Component.translatable("scene.ssbleach.busy");
    }
}
