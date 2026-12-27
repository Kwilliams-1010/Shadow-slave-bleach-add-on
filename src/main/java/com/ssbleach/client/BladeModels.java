package com.ssbleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.ssbleach.SsBleach;
import com.ssbleach.zanpakuto.Design;
import com.ssbleach.zanpakuto.Element;
import com.ssbleach.zanpakuto.Style;
import com.ssbleach.zanpakuto.Zanpakuto;
import com.ssbleach.zanpakuto.ZanpakutoItem;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import javax.annotation.Nullable;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.model.BakedModelWrapper;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Puts each player's zanpakutō together from its parts. A combination is built the first time it's seen, then kept. */
final class BladeModels {
    static final int STEEL = 1, TEMPER = 2, FITTINGS = 3, WRAP = 4, INLAY = 5, PLAIN = -1;

    /** Everything that changes the shape or the pictures. Colours are not in it: they're tints. */
    private record Look(Style style, Element element, int grain, int carving, int cut, int weave, int form, int arm, int out) {
    }

    private record Part(String model, int tint) {
    }

    private BladeModels() {
    }

    private static String name(Enum<?> e) {
        return e.name().toLowerCase(Locale.ROOT);
    }

    /** In drawing order: what is laid over something comes after it. */
    private static List<Part> solid(Look l) {
        return List.of(new Part("steel_" + l.grain, STEEL), new Part("grip", PLAIN), new Part("fittings", FITTINGS), new Part("guard_" + name(l.style) + "_" + l.cut, FITTINGS),
                new Part("wrap_" + l.weave, WRAP), new Part("temper_" + name(l.element), TEMPER), new Part("carving_" + name(l.element) + "_" + l.carving, INLAY));
    }

    private static List<Part> flat(Look l) {
        return List.of(new Part("icon_steel_" + l.grain, STEEL), new Part("icon_temper_" + name(l.element), TEMPER), new Part("icon_carving_" + name(l.element) + "_" + l.carving, INLAY),
                new Part("icon_grip", PLAIN), new Part("icon_wrap_" + l.weave, WRAP), new Part("icon_metal_" + name(l.style), FITTINGS));
    }

    /** The other shapes a blade can take: a body that's always the same, and the parts that carry its owner's colours. */
    private static List<Part> forms(String f, boolean icon) {
        String p = (icon ? "icon_" : "") + "form_" + f + "_";
        return List.of(new Part(p + "body", STEEL), new Part(p + "trim", FITTINGS), new Part(p + "light", INLAY));
    }

    /** A place on a weapon's picture where an ornament sits: how far along from the fist, how much it's turned, and how big. */
    private record Spot(float u, float turn, float size) {
        /** Turns and scales about the middle of the ornament's own picture, then moves it there. */
        Matrix4f on(float x, float y) {
            float h = Mth.SQRT_OF_TWO / 2;
            return place((x + u * h) / 32, 1 - (y - u * h) / 32, turn, size, 0.5f, 0.5f);
        }
    }

    private static Matrix4f place(float x, float y, float turn, float size, float fromX, float fromY) {
        return new Matrix4f().translate(x, y, 0.5f).rotateZ(turn * Mth.DEG_TO_RAD).scale(size).translate(-fromX, -fromY, -0.5f);
    }

    private static final float FIST_X = 8.2f, FIST_Y = 23.8f;
    /** Two weapons for each style, in Style's order: where its ornament goes, and where a second one does in Bankai. */
    private static final Spot[][] SPOTS = {{new Spot(3.4f, 0, 0.92f), new Spot(-6.8f, 180, 0.55f)}, {new Spot(15.2f, 0, 0.72f), new Spot(-9, 180, 0.6f)},
            {new Spot(-6.4f, 180, 0.8f), new Spot(2.6f, 0, 1.75f)}, {new Spot(24.6f, 0, 0.62f), new Spot(4, 180, 0.8f)},
            {new Spot(3.2f, 0, 0.8f), new Spot(-7.6f, 180, 0.6f)}, {new Spot(18.6f, 0, 0.62f), new Spot(-9.6f, 180, 0.7f)},
            {new Spot(3.6f, 0, 1.1f), new Spot(-6.8f, 180, 0.7f)}, {new Spot(14.2f, 0, 0.98f), new Spot(-9, 180, 0.7f)}};

    private static String arm(Look l) {
        return "arm_" + name(l.style) + "_" + l.arm + "_";
    }

    /** The weapon it turns into, in its own colours, with what its element grows on it. */
    private static List<BakedQuad> released(Map<ResourceLocation, BakedModel> models, Look l, boolean icon) {
        String p = icon ? "icon_" : "";
        List<BakedQuad> out = new ArrayList<>();
        Spot[] spots = SPOTS[l.style.ordinal() * 2 + l.arm];
        // in the hand it stands where the sword's grip was, leaning the way the sword did
        Matrix4f all = icon ? new Matrix4f() : place(6.2f / 32, 1 - 25.0f / 32, 11.3f, l.out == 2 ? 1.42f : 1.08f, FIST_X / 32, 1 - FIST_Y / 32);
        for (int i = l.out == 2 ? 1 : 0; i >= 0; i--) {
            Spot s = i == 0 && l.out == 2 ? new Spot(spots[0].u, spots[0].turn, spots[0].size * 1.25f) : spots[i];
            out.addAll(moved(gather(models, List.of(new Part(p + "orn_" + name(l.element), TEMPER)), icon), new Matrix4f(all).mul(s.on(FIST_X, FIST_Y)), icon));
        }
        String a = p + arm(l);
        out.addAll(moved(gather(models, List.of(new Part(a + "body", STEEL), new Part(a + "trim", FITTINGS), new Part(a + "light", INLAY)), icon), all, icon));
        return List.copyOf(out);
    }

    /** A bow or claws stay what they are, but they grow the same things. */
    private static List<BakedQuad> grown(Map<ResourceLocation, BakedModel> models, Look l, String f, boolean icon) {
        List<BakedQuad> out = new ArrayList<>();
        if (l.out > 0) {
            boolean bow = f.equals("bow");
            boolean big = l.out == 2;
            List<BakedQuad> orn = gather(models, List.of(new Part((icon ? "icon_" : "") + "orn_" + name(l.element), TEMPER)), icon);
            if (bow) {
                out.addAll(moved(orn, place(8.6f / 32, 1 - 8.6f / 32, 90, big ? 0.95f : 0.66f, 0.5f, 0.5f), icon));
            } else { // at both ends of the bar
                float size = big ? 0.86f : 0.58f;
                out.addAll(moved(orn, place(8.0f / 32, 1 - 13.4f / 32, 90, size, 0.5f, 0.5f), icon));
                out.addAll(moved(orn, place(18.6f / 32, 1 - 24.0f / 32, -90, size, 0.5f, 0.5f), icon));
            }
        }
        out.addAll(gather(models, forms(f, icon), icon));
        return List.copyOf(out);
    }

    private static List<BakedQuad> moved(List<BakedQuad> in, Matrix4f m, boolean flat) {
        List<BakedQuad> out = new ArrayList<>(in.size());
        Vector3f p = new Vector3f();
        Matrix3f turn = new Matrix3f(m).normal();
        for (BakedQuad q : in) {
            int[] v = q.getVertices().clone();
            for (int i = 0; i + 8 <= v.length; i += 8) {
                p.set(Float.intBitsToFloat(v[i]), Float.intBitsToFloat(v[i + 1]), Float.intBitsToFloat(v[i + 2]));
                float z = p.z;
                m.transformPosition(p);
                v[i] = Float.floatToRawIntBits(p.x);
                v[i + 1] = Float.floatToRawIntBits(p.y);
                v[i + 2] = Float.floatToRawIntBits(flat ? z : p.z);
                int n = v[i + 7];
                p.set((byte) n, (byte) (n >> 8), (byte) (n >> 16));
                if (p.lengthSquared() > 0) {
                    turn.transform(p).normalize(127);
                    v[i + 7] = (int) p.x & 255 | ((int) p.y & 255) << 8 | ((int) p.z & 255) << 16 | n & 0xFF000000;
                }
            }
            out.add(new BakedQuad(v, q.getTintIndex(), q.getDirection(), q.getSprite(), q.isShade()));
        }
        return out;
    }

    private static ResourceLocation at(String part) {
        return SsBleach.id("item/part/" + part);
    }

    static void ask(ModelEvent.RegisterAdditional e) {
        for (String f : new String[] {"bow", "claw"}) {
            forms(f, false).forEach(p -> e.register(at(p.model)));
            forms(f, true).forEach(p -> e.register(at(p.model)));
        }
        for (String p : new String[] {"", "icon_"}) {
            for (Element el : Element.values()) {
                e.register(at(p + "orn_" + name(el)));
            }
            for (Style s : Style.values()) {
                for (int i = 0; i < Design.ARMS; i++) {
                    for (String l : new String[] {"body", "trim", "light"}) {
                        e.register(at(p + "arm_" + name(s) + "_" + i + "_" + l));
                    }
                }
            }
        }
        for (Style s : Style.values()) {
            for (Element el : Element.values()) {
                for (int i = 0; i < Math.max(Math.max(Design.GRAINS, Design.CUTS), Math.max(Design.WEAVES, Design.CARVINGS)); i++) {
                    Look l = new Look(s, el, i % Design.GRAINS, i % Design.CARVINGS, i % Design.CUTS, i % Design.WEAVES, 0, 0, 0);
                    solid(l).forEach(p -> e.register(at(p.model)));
                    flat(l).forEach(p -> e.register(at(p.model)));
                }
            }
        }
    }

    static void replace(ModelEvent.ModifyBakingResult e) {
        Map<ResourceLocation, BakedModel> models = e.getModels();
        models.computeIfPresent(new ModelResourceLocation(SsBleach.id("zanpakuto"), "inventory"), (k, blank) -> new Blade(blank, models));
    }

    /** The blank sword, until the stack says whose it is. */
    private static final class Blade extends BakedModelWrapper<BakedModel> {
        private final ItemOverrides overrides;

        Blade(BakedModel blank, Map<ResourceLocation, BakedModel> models) {
            super(blank);
            Map<Look, BakedModel> made = new ConcurrentHashMap<>();
            overrides = new ItemOverrides() {
                @Override
                public BakedModel resolve(BakedModel model, ItemStack s, @Nullable ClientLevel level, @Nullable LivingEntity holder, int seed) {
                    Zanpakuto z = ZanpakutoItem.of(s);
                    if (z == null) {
                        return blank;
                    }
                    Design d = Design.of(z);
                    int form = ZanpakutoItem.form(s), out = Math.min(2, ZanpakutoItem.released(s));
                    if (form != ZanpakutoItem.BLADE_FORM) {
                        boolean bow = form == ZanpakutoItem.BOW_FORM;
                        String f = bow ? "bow" : "claw";
                        return made.computeIfAbsent(new Look(Style.FANG, out > 0 ? z.element() : Element.FLAME, 0, 0, 0, 0, form, 0, out), l -> new Finished(models.getOrDefault(new ModelResourceLocation(SsBleach.id(bow ? "sleepless" : "deadweight"), "inventory"), blank), grown(models, l, f, false), grown(models, l, f, true)));
                    }
                    if (out > 0) {
                        return made.computeIfAbsent(new Look(z.style(), z.element(), 0, 0, 0, 0, 0, d.arm(), out), l -> new Finished(blank, released(models, l, false), released(models, l, true)));
                    }
                    return made.computeIfAbsent(new Look(z.style(), z.element(), d.grain(), d.carving(), d.cut(), d.weave(), 0, 0, 0), l -> new Finished(blank, gather(models, solid(l), false), gather(models, flat(l), true)));
                }
            };
        }

        @Override
        public ItemOverrides getOverrides() {
            return overrides;
        }
    }

    private static List<BakedQuad> gather(Map<ResourceLocation, BakedModel> models, List<Part> parts, boolean frontOnly) {
        List<BakedQuad> out = new ArrayList<>();
        RandomSource random = RandomSource.create(0);
        for (Part p : parts) {
            BakedModel m = models.get(at(p.model));
            if (m == null) {
                SsBleach.LOG.error("The sword part {} is missing", p.model);
                continue;
            }
            for (BakedQuad q : m.getQuads(null, null, random)) {
                if (!frontOnly || q.getDirection() == Direction.SOUTH) {
                    out.add(new BakedQuad(q.getVertices(), p.tint, q.getDirection(), q.getSprite(), q.isShade()));
                }
            }
        }
        return List.copyOf(out);
    }

    /** Stands and turns exactly like the blank sword, but shows its own parts. */
    private static final class Finished extends BakedModelWrapper<BakedModel> {
        private final List<BakedQuad> solid, flat;

        Finished(BakedModel blank, List<BakedQuad> solid, List<BakedQuad> flat) {
            super(blank);
            this.solid = solid;
            this.flat = flat;
        }

        @Override
        public BakedModel applyTransform(ItemDisplayContext where, PoseStack pose, boolean left) {
            return new Shown(super.applyTransform(where, pose, left), where == ItemDisplayContext.GUI ? flat : solid);
        }

        @Override
        public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource random) {
            return side == null ? solid : List.of();
        }
    }

    private static final class Shown extends BakedModelWrapper<BakedModel> {
        private final List<BakedQuad> quads;

        Shown(BakedModel like, List<BakedQuad> quads) {
            super(like);
            this.quads = quads;
        }

        @Override
        public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource random) {
            return side == null ? quads : List.of();
        }

        @Override
        public List<BakedModel> getRenderPasses(ItemStack s, boolean fabulous) {
            return List.of(this);
        }
    }
}
