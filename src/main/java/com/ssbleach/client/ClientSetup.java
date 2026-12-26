package com.ssbleach.client;

import com.shadowslavemod.api.GuideBookApi;
import com.ssbleach.SsBleach;
import com.ssbleach.item.ModItems;
import com.ssbleach.zanpakuto.Design;
import com.ssbleach.zanpakuto.Zanpakuto;
import com.ssbleach.zanpakuto.ZanpakutoItem;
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
        bus.addListener(BladeModels::ask);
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
            return switch (part) {
                // The steel takes about half of the colour; the temper line takes all of it.
                case BladeModels.STEEL -> FastColor.ARGB32.lerp(0.48f, 0xFF000000 | z.color(), 0xFFFFFFFF) & 0xFFFFFF;
                case BladeModels.TEMPER -> z.color();
                case BladeModels.FITTINGS -> d.fittings();
                case BladeModels.WRAP -> d.wrap();
                case BladeModels.INLAY -> d.inlay();
                default -> 0xFFFFFF;
            };
        }, ModItems.ZANPAKUTO.get());
        // Only its 3D model has this layer: the flat picture is already coloured.
        e.register((s, layer) -> layer == 2 ? 0x5CC4FF : 0xFFFFFF, ModItems.ZANGETSU.get());
    }
}
