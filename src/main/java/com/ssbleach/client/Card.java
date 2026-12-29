package com.ssbleach.client;

import com.google.common.collect.ImmutableMap;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import com.ssbleach.SsBleach;
import java.io.IOException;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.OutlineBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.event.RegisterShadersEvent;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.system.MemoryUtil;

/**
 * Large shapes are given to the graphics card once and stay there. The game's own way is to work every corner out again for every picture it draws, and a
 * Bankai has a million of them. With a shader pack on, or round somebody who's outlined, it's still done the game's way: they need to see every corner.
 */
final class Card {
    private static final VertexFormatElement THREE = new VertexFormatElement(0, VertexFormatElement.Type.FLOAT, VertexFormatElement.Usage.GENERIC, 3);
    /** Only for the names, in the order they're laid out in. */
    private static final VertexFormat FORMAT = new VertexFormat(ImmutableMap.<String, VertexFormatElement>builder().put("Position", DefaultVertexFormat.ELEMENT_POSITION)
            .put("UV0", DefaultVertexFormat.ELEMENT_UV0).put("Normal", THREE).put("Bone", THREE).put("Weight", THREE).build());
    private static final int[] SIZES = {3, 2, 3, 3, 3};
    private static final int FLOATS = 14, BONES = 32;
    private static ShaderInstance body;
    /** For looking at what it saves. */
    static boolean off;

    private Card() {
    }

    static void shaders(RegisterShadersEvent e) {
        body = null;
        try {
            e.registerShader(new ShaderInstance(e.getResourceProvider(), SsBleach.id("body"), FORMAT), s -> body = s);
        } catch (IOException | RuntimeException x) {
            SsBleach.LOG.error("Creatures will be drawn the slow way", x);
        }
    }

    static boolean can(MultiBufferSource buffers) {
        return !off && !(buffers instanceof OutlineBufferSource) && RenderSystem.isOnRenderThread() && !Fine.packed();
    }

    /** One shape, on the card. */
    static final class Shape {
        private int vao, vbo, ebo, count;

        private Shape(float[] data, int[] corners) {
            count = corners.length;
            BufferUploader.reset();
            vao = GlStateManager._glGenVertexArrays();
            vbo = GlStateManager._glGenBuffers();
            ebo = GlStateManager._glGenBuffers();
            GlStateManager._glBindVertexArray(vao);
            GlStateManager._glBindBuffer(GL15.GL_ARRAY_BUFFER, vbo);
            FloatBuffer d = MemoryUtil.memAllocFloat(data.length).put(data).flip();
            GL15.glBufferData(GL15.GL_ARRAY_BUFFER, d, GL15.GL_STATIC_DRAW);
            MemoryUtil.memFree(d);
            GlStateManager._glBindBuffer(GL15.GL_ELEMENT_ARRAY_BUFFER, ebo);
            IntBuffer c = MemoryUtil.memAllocInt(count).put(corners).flip();
            GL15.glBufferData(GL15.GL_ELEMENT_ARRAY_BUFFER, c, GL15.GL_STATIC_DRAW);
            MemoryUtil.memFree(c);
            for (int i = 0, at = 0; i < SIZES.length; at += SIZES[i++]) {
                GL20.glEnableVertexAttribArray(i);
                GL20.glVertexAttribPointer(i, SIZES[i], GL20.GL_FLOAT, false, FLOATS * 4, at * 4L);
            }
            GlStateManager._glBindVertexArray(0);
            GlStateManager._glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
        }

        void free() {
            RenderSystem.recordRenderCall(() -> {
                if (vao != 0) {
                    GlStateManager._glDeleteVertexArrays(vao);
                    GlStateManager._glDeleteBuffers(vbo);
                    GlStateManager._glDeleteBuffers(ebo);
                    vao = 0;
                }
            });
        }
    }

    static Shape shape(float[] points, float[] uv, float[] normals, byte[] bone, float[] weight, int[] corners) {
        int n = points.length / 3;
        float[] d = new float[n * FLOATS];
        for (int i = 0; i < n; i++) {
            int o = i * FLOATS;
            for (int k = 0; k < 3; k++) {
                d[o + k] = points[i * 3 + k];
                d[o + 5 + k] = normals[i * 3 + k];
                d[o + 8 + k] = bone[i * 3 + k];
                d[o + 11 + k] = weight[i * 3 + k];
            }
            d[o + 3] = uv[i * 2];
            d[o + 4] = uv[i * 2 + 1];
        }
        return new Shape(d, corners);
    }

    static boolean ready(int bones) {
        return body != null && bones <= BONES;
    }

    private static void common(ShaderInstance s, Matrix4f view) {
        for (int i = 0; i < 12; i++) {
            s.setSampler("Sampler" + i, RenderSystem.getShaderTexture(i));
        }
        s.MODEL_VIEW_MATRIX.set(view);
        s.PROJECTION_MATRIX.set(RenderSystem.getProjectionMatrix());
        if (s.INVERSE_VIEW_ROTATION_MATRIX != null) {
            s.INVERSE_VIEW_ROTATION_MATRIX.set(RenderSystem.getInverseViewRotationMatrix());
        }
        if (s.COLOR_MODULATOR != null) {
            s.COLOR_MODULATOR.set(RenderSystem.getShaderColor());
        }
        if (s.FOG_START != null) {
            s.FOG_START.set(RenderSystem.getShaderFogStart());
        }
        if (s.FOG_END != null) {
            s.FOG_END.set(RenderSystem.getShaderFogEnd());
        }
        if (s.FOG_COLOR != null) {
            s.FOG_COLOR.set(RenderSystem.getShaderFogColor());
        }
        if (s.FOG_SHAPE != null) {
            s.FOG_SHAPE.set(RenderSystem.getShaderFogShape().getIndex());
        }
        RenderSystem.setupShaderLights(s);
    }

    /** @param lit whether it gives light of its own, whatever falls on it */
    static void draw(Shape shape, float[] bones, RenderType type, boolean lit, PoseStack pose, int light, int overlay, float r, float g, float b, float a) {
        type.setupRenderState();
        BufferUploader.reset();
        ShaderInstance s = body;
        common(s, new Matrix4f(RenderSystem.getModelViewMatrix()).mul(pose.last().pose()));
        s.safeGetUniform("Bones").set(bones);
        s.safeGetUniform("Tint").set(r, g, b, a);
        s.safeGetUniform("Lamp").set((float) (light & 0xFFFF), (float) (light >> 16 & 0xFFFF), (float) (overlay & 0xFFFF), (float) (overlay >> 16 & 0xFFFF));
        s.safeGetUniform("Own").set(lit ? 1f : 0f);
        s.apply();
        GlStateManager._glBindVertexArray(shape.vao);
        GlStateManager._drawElements(GL15.GL_TRIANGLES, shape.count, GL15.GL_UNSIGNED_INT, 0L);
        GlStateManager._glBindVertexArray(0);
        s.clear();
        type.clearRenderState();
    }

    // ---- copies of somebody's sword

    private record Look(List<BakedModel> passes, int color, int other, int third) {
    }

    private record Part(RenderType type, VertexBuffer at) {
    }

    private static final Map<Look, List<Part>> COPIES = new HashMap<>();

    static void forget() {
        List<List<Part>> all = new ArrayList<>(COPIES.values());
        COPIES.clear();
        RenderSystem.recordRenderCall(() -> all.forEach(l -> l.forEach(p -> p.at.close())));
    }

    /** In full light, as copies always are. @param m as it is once it has been turned the way it's held */
    static void copy(BakedModel m, ItemStack s, PoseStack pose) {
        var colors = net.minecraft.client.Minecraft.getInstance().getItemColors();
        Look look = new Look(m.getRenderPasses(s, true), colors.getColor(s, 0), colors.getColor(s, 1), colors.getColor(s, 2));
        List<Part> parts = COPIES.get(look);
        if (parts == null) {
            if (COPIES.size() > 40) {
                forget();
            }
            parts = new ArrayList<>();
            for (BakedModel l : look.passes) {
                List<BakedQuad> quads = new ArrayList<>(l.getQuads(null, null, RandomSource.create(42)));
                for (Direction d : Direction.values()) {
                    quads.addAll(l.getQuads(null, d, RandomSource.create(42)));
                }
                if (quads.isEmpty()) {
                    continue;
                }
                BufferBuilder b = new BufferBuilder(quads.size() * 4 * DefaultVertexFormat.NEW_ENTITY.getVertexSize());
                b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.NEW_ENTITY);
                PoseStack.Pose home = new PoseStack().last();
                for (BakedQuad q : quads) {
                    int c = q.isTinted() ? colors.getColor(s, q.getTintIndex()) : -1;
                    b.putBulkData(home, q, (c >> 16 & 255) / 255f, (c >> 8 & 255) / 255f, (c & 255) / 255f, 1, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, true);
                }
                VertexBuffer v = new VertexBuffer(VertexBuffer.Usage.STATIC);
                v.bind();
                v.upload(b.end());
                VertexBuffer.unbind();
                for (RenderType t : l.getRenderTypes(s, true)) {
                    parts.add(new Part(t, v));
                }
            }
            COPIES.put(look, parts);
        }
        Matrix4f view = new Matrix4f(RenderSystem.getModelViewMatrix()).mul(pose.last().pose());
        for (Part p : parts) {
            p.type.setupRenderState();
            BufferUploader.reset();
            p.at.bind();
            p.at.drawWithShader(view, RenderSystem.getProjectionMatrix(), RenderSystem.getShader());
            VertexBuffer.unbind();
            p.type.clearRenderState();
        }
    }
}
