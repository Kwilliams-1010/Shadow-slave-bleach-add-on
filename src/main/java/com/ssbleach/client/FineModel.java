package com.ssbleach.client;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.mojang.blaze3d.vertex.PoseStack;
import com.ssbleach.SsBleach;
import java.io.BufferedReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelState;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.model.geometry.IGeometryBakingContext;
import net.minecraftforge.client.model.geometry.IGeometryLoader;
import net.minecraftforge.client.model.geometry.IUnbakedGeometry;
import org.joml.Vector3f;

/** An item made of layers, each with a picture of its own ({@link Fine}) instead of a corner of the sheet that everything shares. */
final class FineModel implements IUnbakedGeometry<FineModel> {
    /** Some of the item's faces, and what's drawn on them. */
    record Layer(ResourceLocation picture, Fine.Mode mode, List<BakedQuad> quads) {
    }

    private record Coat(String part, ResourceLocation picture, Fine.Mode mode, int tint, float strength) {
    }

    private final String mesh;
    private final List<Coat> coats;

    private FineModel(String mesh, List<Coat> coats) {
        this.mesh = mesh;
        this.coats = coats;
    }

    static final class Loader implements IGeometryLoader<FineModel> {
        @Override
        public FineModel read(JsonObject o, JsonDeserializationContext c) throws JsonParseException {
            List<Coat> coats = new ArrayList<>();
            for (JsonElement e : GsonHelper.getAsJsonArray(o, "layers")) {
                JsonObject l = e.getAsJsonObject();
                coats.add(new Coat(GsonHelper.getAsString(l, "part", "all"), Fine.at(GsonHelper.getAsString(l, "texture")), Fine.Mode.valueOf(GsonHelper.getAsString(l, "mode", "solid").toUpperCase(Locale.ROOT)),
                        GsonHelper.getAsInt(l, "tint", -1), GsonHelper.getAsFloat(l, "strength", 1)));
            }
            return new FineModel(GsonHelper.getAsString(o, "mesh"), List.copyOf(coats));
        }
    }

    @Override
    public BakedModel bake(IGeometryBakingContext c, ModelBaker baker, Function<Material, TextureAtlasSprite> sprites, ModelState state, ItemOverrides overrides, ResourceLocation at) {
        TextureAtlasSprite bit = sprites.apply(c.getMaterial("particle"));
        Map<String, List<float[]>> faces = mesh.equals("flat") ? Map.of("all", List.of(FLAT)) : MESHES.get(mesh);
        List<Layer> out = new ArrayList<>();
        for (Coat l : coats) {
            List<BakedQuad> quads = new ArrayList<>();
            for (float[] f : faces.getOrDefault(l.part, List.of())) {
                quads.add(quad(f, l.tint, l.strength, bit));
            }
            join(out, l.picture, l.mode, quads);
        }
        return new Baked(List.copyOf(out), bit, c.getTransforms(), overrides);
    }

    /** Neighbours with the same picture are drawn in one go. */
    static void join(List<Layer> out, ResourceLocation picture, Fine.Mode mode, List<BakedQuad> quads) {
        Layer last = out.isEmpty() ? null : out.get(out.size() - 1);
        if (last != null && last.picture.equals(picture) && last.mode == mode) {
            List<BakedQuad> both = new ArrayList<>(last.quads);
            both.addAll(quads);
            out.set(out.size() - 1, new Layer(picture, mode, List.copyOf(both)));
        } else {
            out.add(new Layer(picture, mode, List.copyOf(quads)));
        }
    }

    // ---- meshes, as tools/mesh.py writes them: 8 numbers for each corner (place, picture, facing), 4 corners for each face
    private static final float Z = 0.53125f;
    private static final float[] FLAT = {0, 1, Z, 0, 0, 0, 0, 1, 0, 0, Z, 0, 1, 0, 0, 1, 1, 0, Z, 1, 1, 0, 0, 1, 1, 1, Z, 1, 0, 0, 0, 1};
    private static final Map<String, Map<String, List<float[]>>> MESHES = new java.util.concurrent.ConcurrentHashMap<>() {
        @Override
        public Map<String, List<float[]>> get(Object name) {
            return computeIfAbsent((String) name, FineModel::read);
        }
    };

    /** Called when the game reads its files again. */
    static void forget() {
        MESHES.clear();
        Card.forget();
    }

    private static Map<String, List<float[]>> read(String name) {
        Map<String, List<float[]>> out = new HashMap<>();
        List<float[]> v = new ArrayList<>(), t = new ArrayList<>(), n = new ArrayList<>();
        List<float[]> now = new ArrayList<>();
        try (BufferedReader in = Minecraft.getInstance().getResourceManager().openAsReader(SsBleach.id("models/item/mesh/" + name + ".obj"))) {
            for (String line; (line = in.readLine()) != null; ) {
                String[] w = line.split(" ");
                switch (w[0]) {
                    case "v" -> v.add(numbers(w));
                    case "vt" -> t.add(numbers(w));
                    case "vn" -> n.add(numbers(w));
                    case "o" -> now = out.computeIfAbsent(w[1], k -> new ArrayList<>());
                    case "f" -> {
                        float[] f = new float[32];
                        for (int i = 0; i < 4; i++) {
                            String[] k = w[i + 1].split("/");
                            System.arraycopy(v.get(Integer.parseInt(k[0]) - 1), 0, f, i * 8, 3);
                            System.arraycopy(t.get(Integer.parseInt(k[1]) - 1), 0, f, i * 8 + 3, 2);
                            System.arraycopy(n.get(Integer.parseInt(k[2]) - 1), 0, f, i * 8 + 5, 3);
                        }
                        now.add(f);
                    }
                    default -> {
                    }
                }
            }
        } catch (IOException e) {
            SsBleach.LOG.error("Couldn't read the mesh {}", name, e);
        }
        return out;
    }

    private static float[] numbers(String[] w) {
        float[] out = new float[w.length - 1];
        for (int i = 0; i < out.length; i++) {
            out[i] = Float.parseFloat(w[i + 1]);
        }
        return out;
    }

    private static BakedQuad quad(float[] f, int tint, float strength, TextureAtlasSprite bit) {
        int[] v = new int[32];
        int shade = Math.round(255 * strength);
        Vector3f way = new Vector3f();
        for (int i = 0; i < 4; i++) {
            int a = i * 8;
            for (int k = 0; k < 3; k++) {
                v[a + k] = Float.floatToRawIntBits(f[a + k]);
            }
            v[a + 3] = 0xFF000000 | shade << 16 | shade << 8 | shade;
            v[a + 4] = Float.floatToRawIntBits(f[a + 3]);
            v[a + 5] = Float.floatToRawIntBits(f[a + 4]);
            v[a + 7] = Math.round(f[a + 5] * 127) & 255 | (Math.round(f[a + 6] * 127) & 255) << 8 | (Math.round(f[a + 7] * 127) & 255) << 16;
            way.add(f[a + 5], f[a + 6], f[a + 7]);
        }
        return new BakedQuad(v, tint, Direction.getNearest(way.x, way.y, way.z), bit, true);
    }

    /** What the game asks for when it draws the item: one pass for each layer. */
    static class Baked implements BakedModel {
        final List<Layer> layers;
        private final List<BakedModel> passes;
        private final TextureAtlasSprite bit;
        private final ItemTransforms stance;
        private final ItemOverrides overrides;

        Baked(List<Layer> layers, TextureAtlasSprite bit, ItemTransforms stance, ItemOverrides overrides) {
            this.layers = layers;
            this.bit = bit;
            this.stance = stance;
            this.overrides = overrides;
            this.passes = layers.stream().map(l -> (BakedModel) new Pass(l, bit)).toList();
        }

        @Override
        public List<BakedModel> getRenderPasses(ItemStack s, boolean fabulous) {
            return passes;
        }

        @Override
        public BakedModel applyTransform(net.minecraft.world.item.ItemDisplayContext where, PoseStack pose, boolean left) {
            stance.getTransform(where).apply(left, pose);
            return this;
        }

        @Override
        public List<BakedQuad> getQuads(@Nullable BlockState s, @Nullable Direction side, RandomSource r) {
            return List.of();
        }

        @Override
        public boolean useAmbientOcclusion() {
            return false;
        }

        @Override
        public boolean isGui3d() {
            return true;
        }

        @Override
        public boolean usesBlockLight() {
            return false;
        }

        @Override
        public boolean isCustomRenderer() {
            return false;
        }

        @Override
        public TextureAtlasSprite getParticleIcon() {
            return bit;
        }

        @Override
        public ItemTransforms getTransforms() {
            return stance;
        }

        @Override
        public ItemOverrides getOverrides() {
            return overrides;
        }
    }

    private static final class Pass extends Baked {
        private final Layer layer;

        Pass(Layer layer, TextureAtlasSprite bit) {
            super(List.of(), bit, ItemTransforms.NO_TRANSFORMS, ItemOverrides.EMPTY);
            this.layer = layer;
        }

        @Override
        public List<RenderType> getRenderTypes(ItemStack s, boolean fabulous) {
            return List.of(Fine.of(layer.picture, layer.mode));
        }

        @Override
        public List<BakedQuad> getQuads(@Nullable BlockState s, @Nullable Direction side, RandomSource r) {
            return side == null ? layer.quads : List.of();
        }
    }
}
