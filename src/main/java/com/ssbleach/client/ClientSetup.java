package com.ssbleach.client;

import com.shadowslavemod.api.GuideBookApi;
import com.ssbleach.SsBleach;
import com.ssbleach.item.ModItems;
import com.ssbleach.zanpakuto.Zanpakuto;
import com.ssbleach.zanpakuto.ZanpakutoItem;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.util.FastColor;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

public final class ClientSetup {
    private ClientSetup() {
    }

    public static void init(IEventBus bus) {
        bus.addListener(ClientSetup::setup);
        bus.addListener(ClientSetup::colors);
        bus.addListener(RobeClient::bake);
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
            // The guard follows the blade's style and the temper line its element. 0 is the blank sword.
            ItemProperties.register(ModItems.ZANPAKUTO.get(), SsBleach.id("look"), (s, level, holder, seed) -> {
                Zanpakuto z = ZanpakutoItem.of(s);
                return z == null ? 0f : (1 + z.style().ordinal() * 8 + z.element().ordinal()) / 64f;
            });
        });
    }

    private static void colors(RegisterColorHandlersEvent.Item e) {
        e.register((s, layer) -> {
            // The numbers match the layers of the flat picture and the tint indexes of the 3D model.
            Zanpakuto z = layer <= 0 ? null : ZanpakutoItem.of(s);
            if (z == null) {
                return 0xFFFFFF;
            }
            // The steel only takes a hint of the colour; the temper line and the grip take all of it.
            return layer == 1 ? FastColor.ARGB32.lerp(0.65f, 0xFF000000 | z.color(), 0xFFFFFFFF) & 0xFFFFFF : z.color();
        }, ModItems.ZANPAKUTO.get());
        // Only its 3D model has this layer: the flat picture is already coloured.
        e.register((s, layer) -> layer == 2 ? 0x5CC4FF : 0xFFFFFF, ModItems.ZANGETSU.get());
    }
}
