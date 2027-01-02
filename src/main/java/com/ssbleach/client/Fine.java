package com.ssbleach.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.TextureUtil;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.ssbleach.SsBleach;
import java.io.IOException;
import java.io.InputStream;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraftforge.client.event.RegisterShadersEvent;

/** Large, smoothly filtered pictures that belong to one thing each, and the ways to draw with them. They're read when first needed, off the main thread. */
final class Fine extends RenderType {
    enum Mode {
        /** Has no holes worth sorting. */
        SOLID,
        /** Laid over something. */
        CLEAR,
        /** Steel, gold, silver: it mirrors what's around it. And the same, laid over something. */
        METAL, GILT,
        /** Adds its own light, whatever the time of day. */
        GLOW,
        /** The same, from both sides, and it doesn't flicker against what it lies on. */
        LIGHT,
        /** A creature's skin, and a sheer one, and light on it. */
        SKIN, SHEER, LIT
    }

    private record Key(ResourceLocation at, Mode mode) {
    }

    private static final Map<Key, RenderType> TYPES = new ConcurrentHashMap<>();
    private static final Map<ResourceLocation, Picture> KNOWN = new ConcurrentHashMap<>();

    private static final java.util.Set<RenderType> LITS = ConcurrentHashMap.newKeySet();

    private static ShaderInstance metal;
    private static final BooleanSupplier PACK = pack();

    static void shaders(RegisterShadersEvent e) {
        Card.shaders(e);
        metal = null;
        try {
            e.registerShader(new ShaderInstance(e.getResourceProvider(), SsBleach.id("metal"), DefaultVertexFormat.NEW_ENTITY), s -> metal = s);
        } catch (IOException | RuntimeException x) {
            SsBleach.LOG.error("Metal will look plain", x);
        }
    }

    /** Shader packs draw everything their own way, and ours would only be in it. */
    private static BooleanSupplier pack() {
        try {
            Class<?> c = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            Object api = c.getMethod("getInstance").invoke(null);
            var used = c.getMethod("isShaderPackInUse");
            return () -> {
                try {
                    return (boolean) used.invoke(api);
                } catch (ReflectiveOperationException x) {
                    return true;
                }
            };
        } catch (ReflectiveOperationException | LinkageError x) {
            return () -> false;
        }
    }

    private static ShaderStateShard metal(Supplier<ShaderInstance> plain) {
        return new ShaderStateShard(() -> metal == null || PACK.getAsBoolean() ? plain.get() : metal);
    }

    private Fine(String n, VertexFormat f, VertexFormat.Mode m, int size, boolean crumbles, boolean sorts, Runnable on, Runnable off) {
        super(n, f, m, size, crumbles, sorts, on, off);
    }

    static ResourceLocation at(String picture) {
        return SsBleach.id("textures/fine/" + picture + ".png");
    }

    /** For skins that are wrapped round a body: smooth up close, as they were from afar. */
    static RenderType skin(ResourceLocation at) {
        return of(at, Mode.SKIN);
    }

    static RenderType sheer(ResourceLocation at) {
        return of(at, Mode.SHEER);
    }

    static RenderType lit(ResourceLocation at) {
        return of(at, Mode.LIT);
    }

    static RenderType light(ResourceLocation at) {
        return of(at, Mode.LIGHT);
    }

    /** Does it shine by itself? */
    static boolean gives(RenderType t) {
        return LITS.contains(t);
    }

    static boolean packed() {
        return PACK.getAsBoolean();
    }

    /** Only the picture, for those who draw with it themselves. */
    static ResourceLocation picture(ResourceLocation at) {
        know(at, false);
        return at;
    }

    /** Whether it has been read yet. If it hasn't, it's on its way from now on. */
    static boolean here(ResourceLocation at) {
        know(at, false);
        return KNOWN.get(at).here;
    }

    /** Reads them all again, larger or smaller than before. Each stays as it is until the new one's ready. */
    static void again() {
        LATER.clear();
        LATER.addAll(KNOWN.values());
        reading = null;
    }

    /** One after another: they're large, and all of them open together is more than a small computer has room for. */
    private static final java.util.Deque<Picture> LATER = new java.util.ArrayDeque<>();
    private static Picture reading;

    private static void know(ResourceLocation at, boolean bare) {
        if (!KNOWN.containsKey(at)) {
            Picture p = new Picture(at, bare);
            KNOWN.put(at, p);
            Minecraft.getInstance().getTextureManager().register(at, p);
        }
    }

    static RenderType of(ResourceLocation at, Mode mode) {
        know(at, mode == Mode.METAL);
        return TYPES.computeIfAbsent(new Key(at, mode), k -> {
            RenderType t = make(at, mode);
            if (mode == Mode.LIT) {
                LITS.add(t);
            }
            return t;
        });
    }

    private static RenderType make(ResourceLocation at, Mode mode) {
        var look = new TextureStateShard(at, true, true);
        CompositeState.CompositeStateBuilder s = CompositeState.builder().setTextureState(look);
        switch (mode) {
            case SOLID -> s.setShaderState(RENDERTYPE_ENTITY_CUTOUT_SHADER).setTransparencyState(NO_TRANSPARENCY).setLightmapState(LIGHTMAP).setOverlayState(OVERLAY);
            case CLEAR -> s.setShaderState(RENDERTYPE_ENTITY_TRANSLUCENT_CULL_SHADER).setTransparencyState(TRANSLUCENT_TRANSPARENCY).setLightmapState(LIGHTMAP).setOverlayState(OVERLAY);
            case METAL -> s.setShaderState(metal(GameRenderer::getRendertypeEntityCutoutShader)).setTransparencyState(NO_TRANSPARENCY).setLightmapState(LIGHTMAP).setOverlayState(OVERLAY);
            case GILT -> s.setShaderState(metal(GameRenderer::getRendertypeEntityTranslucentCullShader)).setTransparencyState(TRANSLUCENT_TRANSPARENCY).setLightmapState(LIGHTMAP).setOverlayState(OVERLAY);
            case SKIN -> s.setShaderState(RENDERTYPE_ENTITY_CUTOUT_NO_CULL_SHADER).setTransparencyState(NO_TRANSPARENCY).setCullState(NO_CULL).setLightmapState(LIGHTMAP).setOverlayState(OVERLAY);
            case SHEER -> s.setShaderState(RENDERTYPE_ENTITY_TRANSLUCENT_SHADER).setTransparencyState(TRANSLUCENT_TRANSPARENCY).setCullState(NO_CULL).setLightmapState(LIGHTMAP).setOverlayState(OVERLAY);
            case LIT -> s.setShaderState(RENDERTYPE_ENTITY_TRANSLUCENT_EMISSIVE_SHADER).setTransparencyState(TRANSLUCENT_TRANSPARENCY).setCullState(NO_CULL).setWriteMaskState(COLOR_WRITE).setOverlayState(OVERLAY);
            case LIGHT -> s.setShaderState(RENDERTYPE_EYES_SHADER).setTransparencyState(LIGHTNING_TRANSPARENCY).setCullState(NO_CULL).setWriteMaskState(COLOR_WRITE);
            default -> s.setShaderState(RENDERTYPE_EYES_SHADER).setTransparencyState(LIGHTNING_TRANSPARENCY).setWriteMaskState(COLOR_WRITE).setLayeringState(POLYGON_OFFSET_LAYERING);
        }
        return create("ssbleach_fine_" + mode.name().toLowerCase(java.util.Locale.ROOT), DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 1536, true, mode == Mode.CLEAR || mode == Mode.GILT || mode == Mode.SHEER || mode == Mode.LIT, s.createCompositeState(mode != Mode.GLOW && mode != Mode.LIGHT && mode != Mode.LIT));
    }

    private static final java.util.Queue<Runnable> WAITING = new java.util.concurrent.ConcurrentLinkedQueue<>();

    static void next() {
        Runnable r = WAITING.poll();
        if (r != null) {
            r.run();
        } else if (reading == null && !LATER.isEmpty()) {
            reading = LATER.poll();
            reading.again();
        }
    }

    /** A picture with every smaller size made ready, so it stays smooth from any distance. */
    private static final class Picture extends AbstractTexture {
        private final ResourceLocation at;
        private final boolean bare;
        private boolean here;

        Picture(ResourceLocation at, boolean bare) {
            this.at = at;
            this.bare = bare;
        }

        @Override
        public void load(ResourceManager all) throws IOException {
            var file = all.getResourceOrThrow(at);
            RenderSystem.assertOnRenderThreadOrInit();
            TextureUtil.prepareImage(getId(), 1, 1); // nothing to see until it's here, which is a frame or two
            NativeImage dot = new NativeImage(1, 1, true);
            dot.setPixelRGBA(0, 0, bare ? 0xFF6A6664 : 0); // a weapon is plain metal until then, so it's never missing
            dot.upload(0, 0, 0, 0, 0, 1, 1, false, false, false, true);
            read(file);
        }

        private void again() {
            Minecraft.getInstance().getResourceManager().getResource(at).ifPresentOrElse(this::read, () -> reading = null);
        }

        private void read(net.minecraft.server.packs.resources.Resource file) {
            CompletableFuture.supplyAsync(() -> {
                try (InputStream in = file.open()) {
                    return smaller(NativeImage.read(in));
                } catch (IOException e) {
                    SsBleach.LOG.error("Couldn't read {}", at, e);
                    return null;
                }
            }, Util.backgroundExecutor()).thenAcceptAsync(this::put, Minecraft.getInstance());
        }

        /** One a frame: half a dozen of these arrive together when a Bankai opens, and all at once they'd stop the picture. */
        private void put(NativeImage[] sizes) {
            if (sizes != null) {
                WAITING.add(() -> now(sizes));
            }
            if (reading == this) {
                reading = null;
            }
        }

        private void now(NativeImage[] sizes) {
            here = true;
            TextureUtil.prepareImage(getId(), sizes.length - 1, sizes[0].getWidth(), sizes[0].getHeight());
            for (int i = 0; i < sizes.length; i++) {
                sizes[i].upload(i, 0, 0, 0, 0, sizes[i].getWidth(), sizes[i].getHeight(), true, true, true, true);
            }
        }

        private NativeImage[] smaller(NativeImage full) {
            int n = Math.min(at.getPath().startsWith("textures/fine/") || at.getPath().startsWith("textures/domain/") ? 7 : 2, 31 - Integer.numberOfLeadingZeros(Math.min(full.getWidth(), full.getHeight())));
            NativeImage[] out = new NativeImage[n + 1];
            out[0] = full;
            for (int i = 1; i <= n; i++) {
                NativeImage a = out[i - 1], b = new NativeImage(a.getWidth() / 2, a.getHeight() / 2, false);
                for (int y = 0; y < b.getHeight(); y++) {
                    for (int x = 0; x < b.getWidth(); x++) {
                        b.setPixelRGBA(x, y, mean(a.getPixelRGBA(x * 2, y * 2), a.getPixelRGBA(x * 2 + 1, y * 2), a.getPixelRGBA(x * 2, y * 2 + 1), a.getPixelRGBA(x * 2 + 1, y * 2 + 1)));
                    }
                }
                out[i] = b;
            }
            // on a small computer, the largest of them are never sent to the card at all
            int drop = Math.min(3 - Quality.level(), Math.max(0, n - 1));
            while (drop > 0 && out[drop].getWidth() < 128) {
                drop--;
            }
            for (int i = 0; i < drop; i++) {
                out[i].close();
            }
            return drop == 0 ? out : java.util.Arrays.copyOfRange(out, drop, out.length);
        }
    }

    /** The mean of four colours, counting each for as much as it shows. */
    static int mean(int a, int b, int c, int d) {
        int w0 = (a >>> 24) + 1, w1 = (b >>> 24) + 1, w2 = (c >>> 24) + 1, w3 = (d >>> 24) + 1, w = w0 + w1 + w2 + w3;
        int out = (w - 4 + 2) / 4 << 24;
        for (int s = 0; s < 24; s += 8) {
            out |= ((a >> s & 255) * w0 + (b >> s & 255) * w1 + (c >> s & 255) * w2 + (d >> s & 255) * w3 + w / 2) / w << s;
        }
        return out;
    }
}
