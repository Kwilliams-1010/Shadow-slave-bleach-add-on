package com.ssbleach.client;

import java.util.Locale;
import net.minecraft.client.GraphicsStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;

/** How much of it is drawn. Nothing here changes what a fight is, only how much work it is to look at. Left alone, it watches, and gives way when the game can't keep up. */
final class Quality {
    enum Level { AUTO, LOW, MEDIUM, HIGH }

    /** Under this many pictures a second, for this long, something has to go. */
    private static final int POOR = 32, PATIENCE = 70;
    private static ForgeConfigSpec.EnumValue<Level> wanted;
    private static ForgeConfigSpec.IntValue found;
    private static int slow, rest = 200;

    private Quality() {
    }

    static void listen() {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        wanted = b.comment("How much of this mod's scenery is drawn. AUTO lowers it by itself on a computer that can't keep up").defineEnum("quality", Level.AUTO);
        found = b.comment("What AUTO has settled on: 1 low, 2 medium, 3 high. 0 is not yet").defineInRange("settled", 0, 0, 3);
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, b.build(), "ssbleach-graphics.toml");
        MinecraftForge.EVENT_BUS.addListener(Quality::tick);
        MinecraftForge.EVENT_BUS.addListener((RegisterClientCommandsEvent e) -> {
            var c = Commands.literal("bleachgraphics").executes(x -> {
                x.getSource().sendSystemMessage(Component.translatable("quality.ssbleach.is", name(wanted.get()), name(Level.values()[level()])));
                return 1;
            });
            for (Level l : Level.values()) {
                c.then(Commands.literal(l.name().toLowerCase(Locale.ROOT)).executes(x -> {
                    choose(l);
                    x.getSource().sendSystemMessage(Component.translatable("quality.ssbleach.set", name(l)));
                    return 1;
                }));
            }
            e.getDispatcher().register(c);
        });
    }

    private static Component name(Level l) {
        return Component.translatable("quality.ssbleach." + l.name().toLowerCase(Locale.ROOT));
    }

    static void choose(Level l) {
        int was = level();
        wanted.set(l);
        wanted.save();
        if (l == Level.AUTO) { // it looks again, from the top
            found.set(0);
            found.save();
        }
        if (was != level()) {
            again();
        }
        slow = 0;
        rest = 100;
    }

    private static void again() {
        Fine.again();
        Card.forget();
        SkinnedMesh.again();
    }

    /** 1 to 3. */
    static int level() {
        if (wanted == null) {
            return 3;
        }
        Level l = wanted.get();
        if (l != Level.AUTO) {
            return l.ordinal();
        }
        int f = found.get();
        return f > 0 ? f : Minecraft.getInstance().options.graphicsMode().get() == GraphicsStatus.FAST ? 2 : 3; // whoever has turned the rest of the game down would like this down as well
    }

    static boolean low() {
        return level() == 1;
    }

    /** Large, medium, small. */
    static int of(int low, int medium, int high) {
        return switch (level()) {
            case 1 -> low;
            case 2 -> medium;
            default -> high;
        };
    }

    /** Whether one more spark is worth it. */
    static boolean spark(net.minecraft.util.RandomSource r) {
        int l = level();
        return l >= 3 || r.nextInt(100) < (l == 2 ? 60 : 25);
    }

    private static void tick(TickEvent.ClientTickEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (e.phase != TickEvent.Phase.END || wanted.get() != Level.AUTO || mc.level == null || mc.player == null || mc.isPaused() || !mc.isWindowActive() || mc.screen != null) {
            return;
        }
        if (rest > 0) { // a world that's only just there is always slow
            rest--;
            return;
        }
        int is = level(), most = mc.options.framerateLimit().get();
        boolean poor = Domain.strength() > 0.3f && mc.getFps() < Math.min(POOR, most * 0.8f);
        slow = poor ? slow + 1 : Math.max(0, slow - 2);
        if (slow > PATIENCE && is > 1) {
            slow = 0;
            rest = 200;
            found.set(is - 1);
            found.save();
            again();
            mc.player.displayClientMessage(Component.translatable("quality.ssbleach.lowered", name(Level.values()[is - 1])), false);
        }
    }
}
