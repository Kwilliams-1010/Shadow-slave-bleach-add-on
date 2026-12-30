package com.ssbleach.client;

import com.shadowslavemod.api.GuideBookApi;
import com.ssbleach.SsBleach;
import com.ssbleach.fx.Spark;
import com.ssbleach.hollow.ModEntities;
import com.ssbleach.item.ModItems;
import com.ssbleach.zanpakuto.Design;
import com.ssbleach.zanpakuto.Zanpakuto;
import com.ssbleach.zanpakuto.ZanpakutoItem;
import net.minecraft.util.FastColor;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.client.event.RegisterDimensionSpecialEffectsEvent;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

public final class ClientSetup {
    private ClientSetup() {
    }

    public static void init(IEventBus bus) {
        bus.addListener(ClientSetup::setup);
        bus.addListener(ClientSetup::colors);
        bus.addListener(RobeClient::bake);
        bus.addListener(KinLayer::add);
        bus.addListener(ClientKin::keys);
        bus.addListener(BladeModels::ask);
        bus.addListener(Fine::shaders);
        SceneView.listen();
        Domain.listen();
        ClashView.listen();
        Quality.listen();
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.TickEvent.RenderTickEvent e) -> {
            if (e.phase == net.minecraftforge.event.TickEvent.Phase.START) {
                Fine.next();
            }
        });
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(Flourish::look);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(Flourish::swings);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(Flourish::motes);
        bus.addListener((net.minecraftforge.client.event.ModelEvent.RegisterGeometryLoaders e) -> e.register("fine", new FineModel.Loader()));
        bus.addListener((RegisterDimensionSpecialEffectsEvent e) -> e.register(SsBleach.id("hueco_mundo"), new HuecoSky()));
        bus.addListener((RegisterDimensionSpecialEffectsEvent e) -> e.register(SsBleach.id("menos_forest"), new ForestSky()));
        bus.addListener((RegisterDimensionSpecialEffectsEvent e) -> e.register(SsBleach.id("court_of_zero"), new HuecoSky()));
        bus.addListener((RegisterDimensionSpecialEffectsEvent e) -> {
            e.register(SsBleach.id("the_seam"), new SeamSky());
            e.register(SsBleach.id("long_watch"), new WatchSky());
            e.register(SsBleach.id("the_plummet"), new ShaftSky());
            e.register(SsBleach.id("crowded_hall"), new NineRenderers.HallSky());
            e.register(SsBleach.id("broken_room"), new NineRenderers.RoomSky());
            e.register(SsBleach.id("falling_palace"), new DawnSky());
            e.register(SsBleach.id("still_water"), new StillSky());
        });
        bus.addListener((RegisterClientReloadListenersEvent e) -> e.registerReloadListener((ResourceManagerReloadListener) SkinnedMesh::reload));
        bus.addListener((net.minecraftforge.client.event.ModelEvent.BakingCompleted e) -> FineModel.forget());
        bus.addListener((EntityRenderersEvent.RegisterRenderers e) -> {
            e.registerEntityRenderer(ModEntities.LESSER_HOLLOW.get(), HollowRenderers.Lesser::new);
            e.registerEntityRenderer(ModEntities.WINGED_HOLLOW.get(), HollowRenderers.Winged::new);
            e.registerEntityRenderer(ModEntities.PROWLER.get(), WildRenderers.Prowler::new);
            e.registerEntityRenderer(ModEntities.CRUSHER.get(), WildRenderers.Crusher::new);
            e.registerEntityRenderer(ModEntities.COILER.get(), WildRenderers.Coiler::new);
            e.registerEntityRenderer(ModEntities.SKITTER.get(), WildRenderers.Skitter::new);
            e.registerEntityRenderer(ModEntities.VASTO_LORDE.get(), WildRenderers.Lord::new);
            e.registerEntityRenderer(ModEntities.GRAND_FISHER.get(), HollowRenderers.Fisher::new);
            e.registerEntityRenderer(ModEntities.TOWNSFOLK.get(), FolkRenderers.Folk::new);
            e.registerEntityRenderer(ModEntities.COMRADE.get(), FolkRenderers.Folk::new);
            e.registerEntityRenderer(ModEntities.MENOS_GRANDE.get(), ForestRenderers.Grande::new);
            e.registerEntityRenderer(ModEntities.ADJUCHAS.get(), ForestRenderers.Quick::new);
            e.registerEntityRenderer(ModEntities.SHIROTSUNO.get(), ForestRenderers.King::new);
            e.registerEntityRenderer(ModEntities.COUNTSWORN.get(), CourtRenderers.Soldier::new);
            e.registerEntityRenderer(ModEntities.KAZOE.get(), CourtRenderers.Keeper::new);
            e.registerEntityRenderer(ModEntities.MENDER.get(), WatchRenderers.Sewing::new);
            e.registerEntityRenderer(ModEntities.WAKEFUL.get(), WatchRenderers.Archer::new);
            e.registerEntityRenderer(ModEntities.MERIDIAN.get(), WatchRenderers.Captain::new);
            e.registerEntityRenderer(ModEntities.TETHERED.get(), PlummetRenderers.Chained::new);
            e.registerEntityRenderer(ModEntities.OMOSHI.get(), PlummetRenderers.Giant::new);
            e.registerEntityRenderer(ModEntities.HITOTSU.get(), NineRenderers.Many::new);
            e.registerEntityRenderer(ModEntities.KUDAKI.get(), NineRenderers.Maker::new);
            e.registerEntityRenderer(ModEntities.MURMUR.get(), PalaceRenderers.Whisper::new);
            e.registerEntityRenderer(ModEntities.REFLECTION.get(), PalaceRenderers.Mirror::new);
            e.registerEntityRenderer(ModEntities.WITHIN.get(), WithinRenderer::new);
            e.registerEntityRenderer(ModEntities.TOI.get(), PalaceRenderers.Asker::new);
            e.registerEntityRenderer(ModEntities.DECOY.get(), DecoyRenderer::new);
            e.registerEntityRenderer(ModEntities.CONJURED.get(), ConjuredRenderer::new);
            e.registerEntityRenderer(ModEntities.STRAW_DUMMY.get(), FolkRenderers.Dummy::new);
        });
        bus.addListener((RegisterParticleProvidersEvent e) -> {
            e.registerSpriteSet(Spark.GLOW.get(), SparkParticle.Provider::new);
            e.registerSpriteSet(Spark.PETAL.get(), SparkParticle.Provider::new);
            e.registerSpriteSet(Spark.FLAKE.get(), SparkParticle.Provider::new);
            e.registerSpriteSet(Spark.FLAME.get(), SparkParticle.Provider::new);
            e.registerSpriteSet(Spark.SHARD.get(), SparkParticle.Provider::new);
        });
        bus.addListener(BladeModels::replace);
        if (Boolean.getBoolean("ssbleach.screens")) {
            try {
                Class.forName("com.ssbleach.dev.ScreenShots").getMethod("attach").invoke(null);
            } catch (ReflectiveOperationException e) {
                SsBleach.LOG.error("Screen shots aren't in this build", e);
            }
        }
    }

    private static void setup(FMLClientSetupEvent e) {
        e.enqueueWork(() -> {
            net.minecraft.client.renderer.item.ItemProperties.register(com.ssbleach.item.ModItems.SLEEPLESS.get(), SsBleach.id("pull"), (s, level, who, seed) -> who != null && who.getUseItem() == s ? Math.min(1, who.getTicksUsingItem() / (float) com.ssbleach.item.Sleepless.DRAW) : 0);
            GuideBookApi.addSource(SsBleach.ID, "shinigami_handbook", "The Shinigami Handbook", 0x16324F, "ssbleach:zangetsu");
        });
    }

    private static void colors(RegisterColorHandlersEvent.Item e) {
        e.register((s, part) -> {
            Zanpakuto z = part <= 0 ? null : ZanpakutoItem.of(s);
            if (z == null) {
                return 0xFFFFFF;
            }
            Design d = Design.of(z);
            if (ZanpakutoItem.released(s) >= 3) { // black steel, and everything that was ever engraved in it burning
                return switch (part) {
                    case BladeModels.STEEL -> FastColor.ARGB32.lerp(0.10f, 0xFF8E8E9C, 0xFF000000 | z.color()) & 0xFFFFFF;
                    case BladeModels.TEMPER, BladeModels.INLAY -> FastColor.ARGB32.lerp(0.35f, 0xFF000000 | z.color(), 0xFFFFFFFF) & 0xFFFFFF;
                    case BladeModels.FITTINGS -> d.fittings();
                    case BladeModels.WRAP -> 0x18161E;
                    case BladeModels.SHINE -> dim(gleam(s, z.color(), 0xFFFFFF), 0.95f);
                    case BladeModels.SHEEN -> dim(gleam(s, z.color(), d.inlay()), shine(s, 0.3f, 0.5f));
                    default -> 0xFFFFFF;
                };
            }
            return switch (part) {
                // Steel is steel, with only a breath of their colour in it. It's the engraving, the grip, the fittings and the light that are theirs.
                case BladeModels.STEEL -> FastColor.ARGB32.lerp(ZanpakutoItem.released(s) > 0 ? 0.94f : 0.88f, 0xFF000000 | z.color(), 0xFFF4F6FA) & 0xFFFFFF;
                case BladeModels.TEMPER -> ZanpakutoItem.released(s) > 0 ? z.color() : FastColor.ARGB32.lerp(0.55f, 0xFF000000 | z.color(), 0xFFFFFFFF) & 0xFFFFFF;
                case BladeModels.FITTINGS -> d.fittings();
                case BladeModels.WRAP -> d.wrap();
                case BladeModels.INLAY -> d.inlay();
                case BladeModels.SHINE -> dim(gleam(s, d.inlay(), z.color()), shine(s, 0.38f, 0.62f));
                case BladeModels.SHEEN -> dim(gleam(s, z.color(), d.inlay()), shine(s, 0.10f, 0.26f));
                default -> 0xFFFFFF;
            };
        }, ModItems.ZANPAKUTO.get());
        e.register((s, layer) -> layer == 2 ? 0x4668CE : 0xFFFFFF, ModItems.KOTAE.get());
        // Only its 3D model has this layer: the flat picture is already coloured.
        e.register((s, layer) -> layer == 2 ? 0x5CC4FF : 0xFFFFFF, ModItems.ZANGETSU.get());
        e.register((s, layer) -> layer == 2 ? 0xFF9EC4 : 0xFFFFFF, ModItems.SENBONZAKURA.get());
        e.register((s, layer) -> layer == 2 ? 0x86D8FF : 0xFFFFFF, ModItems.HYORINMARU.get());
        e.register((s, layer) -> layer == 2 ? 0xFF6A5A : 0xFFFFFF, ModItems.SHIROTSUNO_BLADE.get());
        e.register((s, layer) -> layer == 2 ? 0xFF7A2E : 0xFFFFFF, ModItems.RYUJIN_JAKKA.get());
        e.register((s, layer) -> layer == 2 ? 0xFFCE70 : 0xFFFFFF, ModItems.KAZOE_BLADE.get());
        e.register((s, layer) -> layer == 2 ? 0xC9A6FF : 0xFFFFFF, ModItems.KYOKA_SUIGETSU.get());
    }

    /** How brightly a blade's own light burns just now: a slow breath, stronger once it's released. */
    private static float shine(net.minecraft.world.item.ItemStack s, float asleep, float awake) {
        boolean out = ZanpakutoItem.released(s) > 0;
        double t = net.minecraft.Util.getMillis() / 1000.0 * (out ? 2.6 : 1.1);
        return (1 + 0.55f * com.ssbleach.zanpakuto.Rarity.of(s).ordinal()) * (out ? awake : asleep) * (0.82f + 0.18f * (float) Math.sin(t));
    }

    /** The light in the rarest blades drifts from one of their colours to another. */
    private static int gleam(net.minecraft.world.item.ItemStack s, int a, int b) {
        if (com.ssbleach.zanpakuto.Rarity.of(s) != com.ssbleach.zanpakuto.Rarity.AGELESS) {
            return a;
        }
        return FastColor.ARGB32.lerp(0.5f + 0.5f * (float) Math.sin(net.minecraft.Util.getMillis() / 1400.0), 0xFF000000 | a, 0xFFFFFFFF & (0xFF000000 | b)) & 0xFFFFFF;
    }

    private static int dim(int rgb, float k) {
        k = Math.min(1, k);
        return (int) ((rgb >> 16 & 255) * k) << 16 | (int) ((rgb >> 8 & 255) * k) << 8 | (int) ((rgb & 255) * k);
    }
}
