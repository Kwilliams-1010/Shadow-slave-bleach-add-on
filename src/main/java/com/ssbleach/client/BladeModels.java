package com.ssbleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.ssbleach.SsBleach;
import com.ssbleach.client.FineModel.Layer;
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
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.model.BakedModelWrapper;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Puts each player's zanpakutō together from its parts. A combination is built the first time it's seen, then kept. */
final class BladeModels {
    static final int STEEL = 1, TEMPER = 2, FITTINGS = 3, WRAP = 4, INLAY = 5, PLAIN = -1;
    /** The light that comes off the engravings, and off the temper line or whatever its element grew. */
    static final int SHINE = 6, SHEEN = 7;

    /** Everything that changes the shape or the pictures. Colours are not in it: they're tints. */
    private record Look(Style style, Element element, int grain, int carving, int cut, int weave, int form, int arm, int out) {
    }

    private record Part(String model, int tint, boolean glows) {
        Part(String model, int tint) {
            this(model, tint, false);
        }
    }

    private BladeModels() {
    }

    private static String name(Enum<?> e) {
        return e.name().toLowerCase(Locale.ROOT);
    }

    /** In drawing order: what is laid over something comes after it. */
    private static List<Part> solid(Look l) {
        return List.of(new Part("steel_" + l.grain, STEEL), new Part("grip", PLAIN), new Part("fittings", FITTINGS), new Part("guard_" + name(l.style) + "_" + l.cut, FITTINGS),
                new Part("wrap_" + l.weave, WRAP), new Part("temper_" + name(l.element), TEMPER), new Part("carving_" + name(l.element) + "_" + l.carving, INLAY),
                new Part("temper_" + name(l.element), SHEEN, true), new Part("carving_" + name(l.element) + "_" + l.carving, SHINE, true));
    }

    private static List<Part> flat(Look l) {
        return List.of(new Part("icon_steel_" + l.grain, STEEL), new Part("icon_temper_" + name(l.element), TEMPER), new Part("icon_carving_" + name(l.element) + "_" + l.carving, INLAY),
                new Part("icon_grip", PLAIN), new Part("icon_wrap_" + l.weave, WRAP), new Part("icon_metal_" + name(l.style), FITTINGS));
    }

    /** The other shapes a blade can take: a body that's always the same, and the parts that carry its owner's colours. */
    private static List<Part> forms(String f, boolean icon) {
        String p = (icon ? "icon_" : "") + "form_" + f + "_";
        return icon ? List.of(new Part(p + "body", STEEL), new Part(p + "trim", FITTINGS), new Part(p + "light", INLAY))
                : List.of(new Part(p + "body", STEEL), new Part(p + "trim", FITTINGS), new Part(p + "light", INLAY), new Part(p + "light", SHINE, true));
    }

    private static List<Part> ornament(Element e, boolean icon) {
        String p = (icon ? "icon_orn_" : "orn_") + name(e);
        return icon ? List.of(new Part(p, TEMPER)) : List.of(new Part(p, TEMPER), new Part(p, SHEEN, true));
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
            {new Spot(3.6f, 0, 1.1f), new Spot(-6.8f, 180, 0.7f)}, {new Spot(14.2f, 0, 0.98f), new Spot(-9, 180, 0.7f)},
            {new Spot(11.6f, 0, 0.66f), new Spot(-8.6f, 180, 0.6f)}, {new Spot(3.0f, 0, 0.86f), new Spot(-6.8f, 180, 0.6f)},
            {new Spot(4.4f, 0, 1.0f), new Spot(-6.8f, 180, 0.6f)}, {new Spot(3.0f, 0, 0.95f), new Spot(-6.8f, 180, 0.6f)},
            {new Spot(4.6f, 0, 0.98f), new Spot(-6.8f, 180, 0.6f)}, {new Spot(5.0f, 0, 0.7f), new Spot(-5.0f, 180, 0.7f)},
            {new Spot(15.6f, 0, 0.8f), new Spot(-9.6f, 180, 0.65f)}, {new Spot(3.8f, 0, 1.05f), new Spot(-6.8f, 180, 0.65f)}};

    /**
     * How a weapon is held: how big it is in Shikai and in Bankai, how far its head is lifted, and whether it's turned over so its edge faces the ground.
     * The point that stays in the fist is where it all turns.
     */
    private record Hold(float shikai, float bankai, float lift, boolean over) {
        float size(int out) {
            return out >= 3 ? bankai * 1.14f : out == 2 ? bankai : out == 1 ? shikai : 1;
        }
    }

    private static final Hold SEALED = new Hold(1, 1, 0, false), BOW = new Hold(1.08f, 1.22f, 0, false), CLAW = new Hold(1.12f, 1.3f, 0, false);
    /** In the same order as the spots. */
    private static final Hold[] HOLDS = {new Hold(1.12f, 1.18f, 0, false), new Hold(1.6f, 1.45f, 14, true), new Hold(0.86f, 0.9f, 0, false), new Hold(1.0f, 1.08f, 0, false),
            new Hold(1.2f, 1.15f, 0, false), new Hold(1.95f, 1.75f, 30, true), new Hold(1.3f, 1.3f, 0, false), new Hold(1.22f, 1.2f, 0, false),
            new Hold(0.95f, 1.0f, 8, true), new Hold(1.36f, 1.3f, 0, false), new Hold(0.9f, 0.96f, 0, false), new Hold(1.06f, 1.12f, 0, false),
            new Hold(0.92f, 1.0f, 0, false), new Hold(1.02f, 1.06f, 0, false), new Hold(1.6f, 1.42f, 14, false), new Hold(1.45f, 1.36f, 10, true)};
    /** Next to an ordinary sword, how big this one is in the hand right now. */
    static float size(ItemStack s) {
        Zanpakuto z = ZanpakutoItem.of(s);
        if (z == null) {
            return 1;
        }
        Design d = Design.of(z);
        int form = ZanpakutoItem.form(s), out = Math.min(3, ZanpakutoItem.released(s));
        Hold h = form == ZanpakutoItem.BOW_FORM ? BOW : form != ZanpakutoItem.BLADE_FORM ? CLAW : out == 0 ? SEALED : HOLDS[z.style().ordinal() * 2 + d.arm()];
        return d.size() * h.size(out);
    }

    private static final float GRIP_X = 6.2f / 32, GRIP_Y = 1 - 25.0f / 32, LEAN = 11.3f;

    private static String arm(Look l) {
        return "arm_" + name(l.style) + "_" + l.arm + "_";
    }

    /** The weapon it turns into, in its own colours, with what its element grows on it. */
    private static List<Layer> released(Map<ResourceLocation, BakedModel> models, Look l, boolean icon) {
        String p = icon ? "icon_" : "";
        List<Layer> out = new ArrayList<>();
        Spot[] spots = SPOTS[l.style.ordinal() * 2 + l.arm];
        // in the hand it stands where the sword's grip was, leaning the way the sword did
        Matrix4f all = icon ? new Matrix4f() : place(GRIP_X, GRIP_Y, LEAN, l.out >= 2 ? 1.42f : 1.08f, FIST_X / 32, 1 - FIST_Y / 32);
        for (int i = l.out >= 2 ? 1 : 0; i >= 0; i--) {
            Spot s = i == 0 && l.out >= 2 ? new Spot(spots[0].u, spots[0].turn, spots[0].size * (l.out == 3 ? 1.5f : 1.25f)) : spots[i];
            out.addAll(moved(gather(models, ornament(l.element, icon), icon), new Matrix4f(all).mul(s.on(FIST_X, FIST_Y)), icon));
        }
        String a = p + arm(l);
        List<Part> weapon = new ArrayList<>(List.of(new Part(a + "body", STEEL), new Part(a + "trim", FITTINGS), new Part(a + "light", INLAY)));
        if (!icon) {
            weapon.add(new Part(a + "light", SHINE, true));
        }
        out.addAll(moved(gather(models, weapon, icon), all, icon));
        return sorted(out);
    }

    /** A bow or claws stay what they are, but they grow the same things. */
    private static List<Layer> grown(Map<ResourceLocation, BakedModel> models, Look l, String f, boolean icon) {
        List<Layer> out = new ArrayList<>();
        if (l.out > 0) {
            boolean bow = f.equals("bow");
            boolean big = l.out >= 2;
            List<Layer> orn = gather(models, ornament(l.element, icon), icon);
            if (bow) {
                out.addAll(moved(orn, place(8.6f / 32, 1 - 8.6f / 32, 90, big ? 0.95f : 0.66f, 0.5f, 0.5f), icon));
            } else { // at both ends of the bar
                float size = big ? 0.86f : 0.58f;
                out.addAll(moved(orn, place(8.0f / 32, 1 - 13.4f / 32, 90, size, 0.5f, 0.5f), icon));
                out.addAll(moved(orn, place(18.6f / 32, 1 - 24.0f / 32, -90, size, 0.5f, 0.5f), icon));
            }
        }
        out.addAll(gather(models, forms(f, icon), icon));
        return sorted(out);
    }

    /** Light goes over everything else, and neighbours with the same picture become one. */
    private static List<Layer> sorted(List<Layer> in) {
        List<Layer> out = new ArrayList<>();
        for (boolean light : new boolean[] {false, true}) {
            in.stream().filter(l -> (l.mode() == Fine.Mode.GLOW) == light).forEach(l -> FineModel.join(out, l.picture(), l.mode(), l.quads()));
        }
        return List.copyOf(out);
    }

    private static List<Layer> moved(List<Layer> in, Matrix4f m, boolean flat) {
        return in.stream().map(l -> new Layer(l.picture(), l.mode(), turned(l.quads(), m, flat))).toList();
    }

    private static List<BakedQuad> turned(List<BakedQuad> in, Matrix4f m, boolean flat) {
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
                    int form = ZanpakutoItem.form(s), out = Math.min(3, ZanpakutoItem.released(s));
                    BakedModel m = parts(z, d, form, out);
                    if (form == ZanpakutoItem.BOW_FORM) {
                        return new Held(m, BOW, d.size() * BOW.size(out), 8.6f / 32, 1 - 8.6f / 32);
                    }
                    if (form != ZanpakutoItem.BLADE_FORM) {
                        return new Held(m, CLAW, d.size() * CLAW.size(out), 13.3f / 32, 1 - 18.7f / 32);
                    }
                    Hold h = out == 0 ? SEALED : HOLDS[z.style().ordinal() * 2 + d.arm()];
                    return new Held(m, h, d.size() * h.size(out), GRIP_X, GRIP_Y);
                }

                private BakedModel parts(Zanpakuto z, Design d, int form, int out) {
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

    private static List<Layer> gather(Map<ResourceLocation, BakedModel> models, List<Part> parts, boolean flat) {
        List<Layer> out = new ArrayList<>();
        for (Part p : parts) {
            if (!(models.get(at(p.model)) instanceof FineModel.Baked m)) {
                SsBleach.LOG.error("The sword part {} is missing", p.model);
                continue;
            }
            for (Layer l : m.layers) {
                if (l.mode() != Fine.Mode.GLOW) {
                    out.add(new Layer(l.picture(), p.glows ? Fine.Mode.GLOW : l.mode(), l.quads().stream().map(q -> new BakedQuad(q.getVertices(), p.tint, q.getDirection(), q.getSprite(), q.isShade())).toList()));
                }
            }
        }
        return sorted(out);
    }

    /** One blade in somebody's hand. The parts are shared with others like it; the size isn't. */
    private static final class Held extends BakedModelWrapper<BakedModel> {
        private final Hold hold;
        private final float size, x, y;

        Held(BakedModel parts, Hold hold, float size, float x, float y) {
            super(parts);
            this.hold = hold;
            this.size = size;
            this.x = x - 0.5f;
            this.y = y - 0.5f;
        }

        @Override
        public BakedModel applyTransform(ItemDisplayContext where, PoseStack pose, boolean left) {
            BakedModel m = super.applyTransform(where, pose, left);
            boolean own = where.firstPerson();
            if (own || where == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND || where == ItemDisplayContext.THIRD_PERSON_LEFT_HAND) {
                float s = own ? 1 + (size - 1) * 0.45f : size; // a big one mustn't fill your own view
                pose.translate(x, y, 0);
                pose.mulPose(Axis.ZP.rotationDegrees(own ? 0 : -hold.lift));
                if (hold.over) {
                    float a = (45 + LEAN) * Mth.DEG_TO_RAD;
                    pose.mulPose(new Quaternionf().rotationAxis(Mth.PI, Mth.cos(a), Mth.sin(a), 0)); // round its own haft
                }
                pose.scale(s, s, s);
                pose.translate(-x, -y, 0);
            }
            return m;
        }
    }

    /** Stands and turns exactly like the blank sword, but shows its own parts. */
    private static final class Finished extends BakedModelWrapper<BakedModel> {
        private final BakedModel solid, flat;

        Finished(BakedModel blank, List<Layer> solid, List<Layer> flat) {
            super(blank);
            this.solid = new FineModel.Baked(solid, blank.getParticleIcon(), ItemTransforms.NO_TRANSFORMS, ItemOverrides.EMPTY);
            this.flat = new FineModel.Baked(flat, blank.getParticleIcon(), ItemTransforms.NO_TRANSFORMS, ItemOverrides.EMPTY);
        }

        @Override
        public BakedModel applyTransform(ItemDisplayContext where, PoseStack pose, boolean left) {
            super.applyTransform(where, pose, left);
            return where == ItemDisplayContext.GUI ? flat : solid;
        }

        @Override
        public List<BakedModel> getRenderPasses(ItemStack s, boolean fabulous) {
            return solid.getRenderPasses(s, fabulous);
        }
    }
}
