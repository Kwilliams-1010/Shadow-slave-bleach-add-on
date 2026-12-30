package com.ssbleach;

import com.mojang.logging.LogUtils;
import com.shadowslavemod.api.event.ShadowSlaveRegisterEvent;
import com.ssbleach.captain.Byakuya;
import com.ssbleach.captain.Captains;
import com.ssbleach.captain.Hitsugaya;
import com.ssbleach.client.ClientSetup;
import com.ssbleach.fx.Spark;
import com.ssbleach.hollow.ModEntities;
import com.ssbleach.hueco.HuecoMundo;
import com.ssbleach.hueco.ModBlocks;
import com.ssbleach.hueco.ModFeatures;
import com.ssbleach.ichigo.Ichigo;
import com.ssbleach.item.ModItems;
import com.ssbleach.net.Net;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

/** Shadow Slave: Bleach, an add-on for Shadow Slave (Unofficial). */
@Mod(SsBleach.ID)
public final class SsBleach {
    public static final String ID = "ssbleach";
    public static final Logger LOG = LogUtils.getLogger();

    public SsBleach() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ModBlocks.BLOCKS.register(bus);
        ModFeatures.FEATURES.register(bus);
        ModEntities.init(bus);
        Spark.TYPES.register(bus);
        com.ssbleach.fx.Sounds.register(bus);
        Captains.EFFECTS.register(bus);
        ModItems.ITEMS.register(bus);
        ModItems.TABS.register(bus);
        bus.addListener((ShadowSlaveRegisterEvent e) -> {
            Ichigo.register();
            Byakuya.register();
            Hitsugaya.register();
            com.ssbleach.captain.Yamamoto.register();
            com.ssbleach.captain.Aizen.register();
            com.ssbleach.office.Offices.register();
            com.ssbleach.zanpakuto.Bond.register();
            com.ssbleach.forest.MenosForest.register();
            com.ssbleach.court.CourtOfZero.register();
            com.ssbleach.watch.LongWatch.register();
            com.ssbleach.plummet.Plummet.register();
            com.ssbleach.nine.Nine.register();
            com.ssbleach.palace.Palace.register();
        });
        Net.register();
        com.ssbleach.invasion.Invasions.register();
        HuecoMundo.nameForLore();
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientSetup.init(bus));
        if (Boolean.getBoolean("ssbleach.selftest")) {
            try {
                Class.forName("com.ssbleach.dev.SelfTest").getMethod("attach").invoke(null);
            } catch (ReflectiveOperationException e) {
                LOG.error("Self test isn't in this build", e);
            }
        }
    }

    public static ResourceLocation id(String path) {
        return new ResourceLocation(ID, path);
    }
}
