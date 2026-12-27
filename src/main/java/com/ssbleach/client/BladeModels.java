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
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.model.BakedModelWrapper;

/** Puts each player's zanpakutō together from its parts. A combination is built the first time it's seen, then kept. */
final class BladeModels {
    static final int STEEL = 1, TEMPER = 2, FITTINGS = 3, WRAP = 4, INLAY = 5, PLAIN = -1;

    /** Everything that changes the shape or the pictures. Colours are not in it: they're tints. */
    private record Look(Style style, Element element, int grain, int carving, int cut, int weave, int form) {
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

    private static ResourceLocation at(String part) {
        return SsBleach.id("item/part/" + part);
    }

    static void ask(ModelEvent.RegisterAdditional e) {
        for (String f : new String[] {"bow", "claw"}) {
            forms(f, false).forEach(p -> e.register(at(p.model)));
            forms(f, true).forEach(p -> e.register(at(p.model)));
        }
        for (Style s : Style.values()) {
            for (Element el : Element.values()) {
                for (int i = 0; i < Math.max(Math.max(Design.GRAINS, Design.CUTS), Math.max(Design.WEAVES, Design.CARVINGS)); i++) {
                    Look l = new Look(s, el, i % Design.GRAINS, i % Design.CARVINGS, i % Design.CUTS, i % Design.WEAVES, 0);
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
                    int form = ZanpakutoItem.form(s);
                    if (form != ZanpakutoItem.BLADE_FORM) {
                        boolean bow = form == ZanpakutoItem.BOW_FORM;
                        String f = bow ? "bow" : "claw";
                        return made.computeIfAbsent(new Look(Style.FANG, Element.FLAME, 0, 0, 0, 0, form), l -> new Finished(models.getOrDefault(new ModelResourceLocation(SsBleach.id(bow ? "sleepless" : "deadweight"), "inventory"), blank), gather(models, forms(f, false), false), gather(models, forms(f, true), true)));
                    }
                    return made.computeIfAbsent(new Look(z.style(), z.element(), d.grain(), d.carving(), d.cut(), d.weave(), 0), l -> new Finished(blank, gather(models, solid(l), false), gather(models, flat(l), true)));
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
