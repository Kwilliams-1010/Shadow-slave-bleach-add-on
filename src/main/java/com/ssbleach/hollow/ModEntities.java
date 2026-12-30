package com.ssbleach.hollow;

import com.ssbleach.SsBleach;
import com.ssbleach.seireitei.StrawDummy;
import com.ssbleach.seireitei.Townsfolk;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.SpawnPlacementRegisterEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> TYPES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, SsBleach.ID);

    public static final RegistryObject<EntityType<Hollow>> LESSER_HOLLOW = TYPES.register("lesser_hollow", () -> EntityType.Builder.<Hollow>of(Hollow::new, MobCategory.MONSTER).sized(1.3f, 1.75f).clientTrackingRange(8).build("lesser_hollow"));
    public static final RegistryObject<EntityType<WingedHollow>> WINGED_HOLLOW = TYPES.register("winged_hollow", () -> EntityType.Builder.<WingedHollow>of(WingedHollow::new, MobCategory.MONSTER).sized(1.5f, 1.3f).clientTrackingRange(10).updateInterval(2).build("winged_hollow"));
    public static final RegistryObject<EntityType<GrandFisher>> GRAND_FISHER = TYPES.register("grand_fisher", () -> EntityType.Builder.<GrandFisher>of(GrandFisher::new, MobCategory.MONSTER).sized(3.6f, 3.1f).clientTrackingRange(12).fireImmune().build("grand_fisher"));

    // Out in the wide desert
    public static final RegistryObject<EntityType<WildHollow>> PROWLER = wild("prowler", 1.2f, 1.5f), CRUSHER = wild("crusher", 1.9f, 2.7f), COILER = wild("coiler", 1.2f, 1.9f), SKITTER = wild("skitter", 1.4f, 1.2f);
    public static final RegistryObject<EntityType<VastoLorde>> VASTO_LORDE = TYPES.register("vasto_lorde", () -> EntityType.Builder.<VastoLorde>of(VastoLorde::new, MobCategory.MONSTER).sized(0.75f, 2.2f).clientTrackingRange(12).updateInterval(2).fireImmune().build("vasto_lorde"));

    private static RegistryObject<EntityType<WildHollow>> wild(String name, float wide, float tall) {
        return TYPES.register(name, () -> EntityType.Builder.<WildHollow>of(WildHollow::new, MobCategory.MONSTER).sized(wide, tall).clientTrackingRange(8).updateInterval(2).build(name));
    }

    /** Aizen's copy of himself. */
    public static final RegistryObject<EntityType<com.ssbleach.captain.Decoy>> DECOY = TYPES.register("decoy", () -> EntityType.Builder.<com.ssbleach.captain.Decoy>of(com.ssbleach.captain.Decoy::new, MobCategory.MISC).sized(0.6f, 1.8f).clientTrackingRange(8).noSave().noSummon().build("decoy"));

    // The Forest of Menos
    public static final RegistryObject<EntityType<MenosGrande>> MENOS_GRANDE = TYPES.register("menos_grande", () -> EntityType.Builder.<MenosGrande>of(MenosGrande::new, MobCategory.MONSTER).sized(2.6f, 11.2f).clientTrackingRange(12).fireImmune().build("menos_grande"));
    public static final RegistryObject<EntityType<Adjuchas>> ADJUCHAS = TYPES.register("adjuchas", () -> EntityType.Builder.<Adjuchas>of(Adjuchas::new, MobCategory.MONSTER).sized(1.1f, 2.7f).clientTrackingRange(10).updateInterval(2).build("adjuchas"));
    public static final RegistryObject<EntityType<Shirotsuno>> SHIROTSUNO = TYPES.register("shirotsuno", () -> EntityType.Builder.<Shirotsuno>of(Shirotsuno::new, MobCategory.MONSTER).sized(3.1f, 3.7f).clientTrackingRange(12).updateInterval(2).fireImmune().build("shirotsuno"));

    // The Court of Zero
    public static final RegistryObject<EntityType<Countsworn>> COUNTSWORN = TYPES.register("countsworn", () -> EntityType.Builder.<Countsworn>of(Countsworn::new, MobCategory.MONSTER).sized(0.8f, 2.3f).clientTrackingRange(8).updateInterval(2).build("countsworn"));
    public static final RegistryObject<EntityType<Kazoe>> KAZOE = TYPES.register("kazoe", () -> EntityType.Builder.<Kazoe>of(Kazoe::new, MobCategory.MONSTER).sized(1.3f, 3.9f).clientTrackingRange(12).updateInterval(1).fireImmune().build("kazoe"));

    // The Seam and the Long Watch
    public static final RegistryObject<EntityType<com.ssbleach.seam.Mender>> MENDER = TYPES.register("mender", () -> EntityType.Builder.<com.ssbleach.seam.Mender>of(com.ssbleach.seam.Mender::new, MobCategory.MISC).sized(2, 2).clientTrackingRange(12).updateInterval(1).fireImmune().noSave().noSummon().build("mender"));
    public static final RegistryObject<EntityType<Wakeful>> WAKEFUL = TYPES.register("wakeful", () -> EntityType.Builder.<Wakeful>of(Wakeful::new, MobCategory.MONSTER).sized(0.7f, 2.2f).clientTrackingRange(10).updateInterval(2).build("wakeful"));
    public static final RegistryObject<EntityType<Meridian>> MERIDIAN = TYPES.register("meridian", () -> EntityType.Builder.<Meridian>of(Meridian::new, MobCategory.MONSTER).sized(1, 3.5f).clientTrackingRange(12).updateInterval(1).fireImmune().build("meridian"));

    // The Falling Palace
    public static final RegistryObject<EntityType<Murmur>> MURMUR = TYPES.register("murmur", () -> EntityType.Builder.<Murmur>of(Murmur::new, MobCategory.MONSTER).sized(0.85f, 2.1f).clientTrackingRange(10).updateInterval(2).fireImmune().build("murmur"));
    /** Whoever's inside your own sword. */
    public static final RegistryObject<EntityType<com.ssbleach.kin.Within>> WITHIN = TYPES.register("within", () -> EntityType.Builder.<com.ssbleach.kin.Within>of(com.ssbleach.kin.Within::new, MobCategory.MONSTER).sized(0.7f, 1.9f).clientTrackingRange(10).updateInterval(1).fireImmune().build("within"));
    public static final RegistryObject<EntityType<Reflection>> REFLECTION = TYPES.register("reflection", () -> EntityType.Builder.<Reflection>of(Reflection::new, MobCategory.MONSTER).sized(0.7f, 1.95f).clientTrackingRange(10).updateInterval(1).fireImmune().build("reflection"));
    public static final RegistryObject<EntityType<Toi>> TOI = TYPES.register("toi", () -> EntityType.Builder.<Toi>of(Toi::new, MobCategory.MONSTER).sized(2.7f, 7.2f).clientTrackingRange(14).updateInterval(1).fireImmune().build("toi"));

    // The Plummet
    public static final RegistryObject<EntityType<Tethered>> TETHERED = TYPES.register("tethered", () -> EntityType.Builder.<Tethered>of(Tethered::new, MobCategory.MONSTER).sized(0.9f, 2.45f).clientTrackingRange(10).updateInterval(2).fireImmune().build("tethered"));
    public static final RegistryObject<EntityType<Omoshi>> OMOSHI = TYPES.register("omoshi", () -> EntityType.Builder.<Omoshi>of(Omoshi::new, MobCategory.MONSTER).sized(6.5f, 11).clientTrackingRange(14).updateInterval(1).fireImmune().build("omoshi"));

    // The nine pieces
    public static final RegistryObject<EntityType<Hitotsu>> HITOTSU = TYPES.register("hitotsu", () -> EntityType.Builder.<Hitotsu>of(Hitotsu::new, MobCategory.MONSTER).sized(1.8f, 4.7f).clientTrackingRange(12).updateInterval(1).fireImmune().build("hitotsu"));
    public static final RegistryObject<EntityType<Kudaki>> KUDAKI = TYPES.register("kudaki", () -> EntityType.Builder.<Kudaki>of(Kudaki::new, MobCategory.MONSTER).sized(1.5f, 4.5f).clientTrackingRange(12).updateInterval(1).fireImmune().build("kudaki"));

    public static final RegistryObject<EntityType<Townsfolk>> TOWNSFOLK = TYPES.register("townsfolk", () -> EntityType.Builder.<Townsfolk>of(Townsfolk::new, MobCategory.MISC).sized(0.6f, 1.9f).clientTrackingRange(8).fireImmune().build("townsfolk"));
    public static final RegistryObject<EntityType<com.ssbleach.squad.Comrade>> COMRADE = TYPES.register("comrade", () -> EntityType.Builder.<com.ssbleach.squad.Comrade>of(com.ssbleach.squad.Comrade::new, MobCategory.MISC).sized(0.6f, 1.9f).clientTrackingRange(8).noSave().noSummon().build("comrade"));
    public static final RegistryObject<EntityType<StrawDummy>> STRAW_DUMMY = TYPES.register("straw_dummy", () -> EntityType.Builder.<StrawDummy>of(StrawDummy::new, MobCategory.MISC).sized(0.9f, 2.1f).clientTrackingRange(8).fireImmune().build("straw_dummy"));

    public static final RegistryObject<EntityType<com.ssbleach.fx.Conjured>> CONJURED = TYPES.register("conjured", () -> EntityType.Builder.<com.ssbleach.fx.Conjured>of(com.ssbleach.fx.Conjured::new, MobCategory.MISC).sized(0.4f, 0.4f).clientTrackingRange(8).updateInterval(1).fireImmune().noSave().noSummon().build("conjured"));

    private ModEntities() {
    }

    public static void init(IEventBus bus) {
        TYPES.register(bus);
        bus.addListener((EntityAttributeCreationEvent e) -> {
            e.put(LESSER_HOLLOW.get(), Hollow.attributes().build());
            e.put(WINGED_HOLLOW.get(), WingedHollow.attributes().build());
            e.put(PROWLER.get(), WildHollow.Kind.PROWLER.attributes().build());
            e.put(CRUSHER.get(), WildHollow.Kind.CRUSHER.attributes().build());
            e.put(COILER.get(), WildHollow.Kind.COILER.attributes().build());
            e.put(SKITTER.get(), WildHollow.Kind.SKITTER.attributes().build());
            e.put(VASTO_LORDE.get(), VastoLorde.attributes().build());
            e.put(GRAND_FISHER.get(), GrandFisher.attributes().build());
            e.put(MENOS_GRANDE.get(), MenosGrande.attributes().build());
            e.put(ADJUCHAS.get(), Adjuchas.attributes().build());
            e.put(SHIROTSUNO.get(), Shirotsuno.attributes().build());
            e.put(COUNTSWORN.get(), Countsworn.attributes().build());
            e.put(KAZOE.get(), Kazoe.attributes().build());
            e.put(WAKEFUL.get(), Wakeful.attributes().build());
            e.put(MERIDIAN.get(), Meridian.attributes().build());
            e.put(TETHERED.get(), Tethered.attributes().build());
            e.put(OMOSHI.get(), Omoshi.attributes().build());
            e.put(HITOTSU.get(), Hitotsu.attributes().build());
            e.put(KUDAKI.get(), Kudaki.attributes().build());
            e.put(MURMUR.get(), Murmur.attributes().build());
            e.put(REFLECTION.get(), Reflection.attributes().build());
            e.put(WITHIN.get(), com.ssbleach.kin.Within.attributes().build());
            e.put(TOI.get(), Toi.attributes().build());
            e.put(DECOY.get(), com.ssbleach.captain.Decoy.attributes().build());
            e.put(TOWNSFOLK.get(), Townsfolk.attributes().build());
            e.put(COMRADE.get(), com.ssbleach.squad.Comrade.attributes().build());
            e.put(STRAW_DUMMY.get(), StrawDummy.attributes().build());
        });
        bus.addListener((SpawnPlacementRegisterEvent e) -> {
            e.register(LESSER_HOLLOW.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Monster::checkMonsterSpawnRules, SpawnPlacementRegisterEvent.Operation.REPLACE);
            for (var wild : java.util.List.of(PROWLER, CRUSHER, COILER, SKITTER)) {
                e.register(wild.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Monster::checkMonsterSpawnRules, SpawnPlacementRegisterEvent.Operation.REPLACE);
            }
            e.register(VASTO_LORDE.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, VastoLorde::maySpawn, SpawnPlacementRegisterEvent.Operation.REPLACE);
            e.register(MENOS_GRANDE.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Monster::checkMonsterSpawnRules, SpawnPlacementRegisterEvent.Operation.REPLACE);
            e.register(ADJUCHAS.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Monster::checkMonsterSpawnRules, SpawnPlacementRegisterEvent.Operation.REPLACE);
            e.register(WINGED_HOLLOW.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Monster::checkMonsterSpawnRules, SpawnPlacementRegisterEvent.Operation.REPLACE);
        });
    }
}
