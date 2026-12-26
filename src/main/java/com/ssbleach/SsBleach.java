package com.ssbleach;

import com.mojang.logging.LogUtils;
import com.shadowslavemod.api.event.ShadowSlaveRegisterEvent;
import com.ssbleach.client.ClientSetup;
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
        ModItems.ITEMS.register(bus);
        bus.addListener(ModItems::addToTabs);
        bus.addListener((ShadowSlaveRegisterEvent e) -> Ichigo.register());
        Net.register();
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
