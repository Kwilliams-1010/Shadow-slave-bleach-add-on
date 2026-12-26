package com.ssbleach.client;

import com.shadowslavemod.api.GuideBookApi;
import com.ssbleach.SsBleach;
import com.ssbleach.item.ModItems;
import com.ssbleach.zanpakuto.Zanpakuto;
import com.ssbleach.zanpakuto.ZanpakutoItem;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

public final class ClientSetup {
    private ClientSetup() {
    }

    public static void init(IEventBus bus) {
        bus.addListener(ClientSetup::setup);
        bus.addListener(ClientSetup::colors);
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
            GuideBookApi.addSource(SsBleach.ID, "shinigami_handbook", "The Shinigami Handbook", 0x16324F, "ssbleach:zangetsu");
            // The guard's shape follows the blade's style.
            ItemProperties.register(ModItems.ZANPAKUTO.get(), SsBleach.id("style"), (s, level, holder, seed) -> {
                Zanpakuto z = ZanpakutoItem.of(s);
                return z == null ? 0f : z.style().ordinal() / 4f;
            });
        });
    }

    private static void colors(RegisterColorHandlersEvent.Item e) {
        e.register((s, layer) -> {
            Zanpakuto z = layer == 1 ? ZanpakutoItem.of(s) : null;
            return z == null ? 0xFFFFFF : z.color();
        }, ModItems.ZANPAKUTO.get());
    }
}
