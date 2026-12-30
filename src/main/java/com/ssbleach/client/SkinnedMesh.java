package com.ssbleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.ssbleach.SsBleach;
import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** A smooth body with a skeleton inside it, as tools/sculpt.py writes them. Bending a bone bends the skin around it. */
final class SkinnedMesh {
    /** A bone and how it is turned and moved right now. */
    static final class Bone {
        private final int parent;
        private final float px, py, pz;
        private final Matrix4f at = new Matrix4f();
        float xRot, yRot, zRot, x, y, z, scale = 1;

        private Bone(int parent, float px, float py, float pz) {
            this.parent = parent;
            this.px = px;
            this.py = py;
            this.pz = pz;
        }

        private void reset() {
            xRot = yRot = zRot = x = y = z = 0;
            scale = 1;
        }
    }

    private static final Map<ResourceLocation, SkinnedMesh> LOADED = new HashMap<>();
    private static final Bone NONE = new Bone(-1, 0, 0, 0);

    private final Map<String, Bone> byName = new HashMap<>();
    private final Bone[] bones;
    private final float[] points, moved, normals, turned, uv, weight;
    private final byte[] bone;
    private final int[] corners;

    /** What a packed one starts with, where another has its number of bones. */
    private static final int PACKED = -2;

    private SkinnedMesh(DataInputStream in) throws IOException {
        int first = in.readInt();
        bones = new Bone[first == PACKED ? in.readInt() : first];
        for (int i = 0; i < bones.length; i++) {
            String name = in.readUTF();
            bones[i] = new Bone(in.readInt(), in.readFloat(), in.readFloat(), in.readFloat());
            byName.put(name, bones[i]);
        }
        all = new float[512];
        int n = in.readInt();
        points = new float[n * 3];
        normals = new float[n * 3];
        uv = new float[n * 2];
        bone = new byte[n * 3];
        weight = new float[n * 3];
        if (first == PACKED) {
            for (int k = 0; k < 3; k++) {
                spread(in, points, k, 3, n);
            }
            for (int k = 0; k < 2; k++) {
                spread(in, uv, k, 2, n);
            }
            for (int k = 0; k < 3; k++) {
                byte[] b = in.readNBytes(n);
                for (int i = 0; i < n; i++) {
                    normals[i * 3 + k] = b[i] / 127f;
                }
            }
            for (int k = 0; k < 3; k++) {
                byte[] b = in.readNBytes(n);
                for (int i = 0; i < n; i++) {
                    bone[i * 3 + k] = b[i];
                }
            }
            for (int k = 0; k < 3; k++) {
                byte[] b = in.readNBytes(n);
                for (int i = 0; i < n; i++) {
                    weight[i * 3 + k] = (b[i] & 255) / 255f;
                }
            }
            for (int i = 0; i < n * 3; i += 3) {
                float w = weight[i] + weight[i + 1] + weight[i + 2], l = (float) Math.sqrt(normals[i] * normals[i] + normals[i + 1] * normals[i + 1] + normals[i + 2] * normals[i + 2]);
                for (int k = i; k < i + 3; k++) {
                    weight[k] /= w;
                    normals[k] /= Math.max(1e-6f, l);
                }
            }
            moved = new float[n * 3];
            turned = new float[n * 3];
            corners = new int[in.readInt() * 3];
            byte[][] b = {in.readNBytes(corners.length), in.readNBytes(corners.length), in.readNBytes(corners.length)};
            for (int i = 0, was = 0; i < corners.length; i++) {
                int z = (b[0][i] & 255) << 16 | (b[1][i] & 255) << 8 | b[2][i] & 255;
                corners[i] = was += z >>> 1 ^ -(z & 1);
            }
            return;
        }
        for (int i = 0; i < n; i++) {
            read(in, points, i * 3, 3);
            read(in, normals, i * 3, 3);
            read(in, uv, i * 2, 2);
            in.readFully(bone, i * 3, 3);
            read(in, weight, i * 3, 3);
        }
        moved = new float[n * 3];
        turned = new float[n * 3];
        corners = new int[in.readInt() * 3];
        for (int i = 0; i < corners.length; i++) {
            corners[i] = in.readInt();
        }
    }

    /** One column of numbers as tools/slim.py packs them: where they start, how far apart they can be, and how much each differs from the last. */
    private static void spread(DataInputStream in, float[] to, int at, int every, int n) throws IOException {
        float low = in.readFloat(), step = in.readFloat();
        byte[] high = in.readNBytes(n), rest = in.readNBytes(n);
        for (int i = 0, v = 0; i < n; i++) {
            v = v + ((high[i] & 255) << 8 | rest[i] & 255) & 0xFFFF;
            to[at + i * every] = low + step * v;
        }
    }

    private static void read(DataInputStream in, float[] to, int at, int count) throws IOException {
        for (int i = 0; i < count; i++) {
            to[at + i] = in.readFloat();
        }
    }

    /** Reads every mesh again: at the start and whenever resource packs change. */
    static void reload(ResourceManager rm) {
        LOADED.values().forEach(m -> {
            if (m.shape != null) {
                m.shape.free();
            }
        });
        LOADED.clear();
        rm.listResources("meshes", r -> r.getNamespace().equals(SsBleach.ID) && r.getPath().endsWith(".bin")).forEach((id, res) -> {
            try (DataInputStream in = new DataInputStream(new BufferedInputStream(res.open()))) {
                LOADED.put(id, new SkinnedMesh(in));
            } catch (IOException | RuntimeException e) {
                SsBleach.LOG.error("Can't read the mesh {}", id, e);
            }
        });
    }

    /** The card is given them anew, finer or coarser. */
    static void again() {
        for (SkinnedMesh m : LOADED.values()) {
            if (m.shape != null) {
                m.shape.free();
                m.shape = null;
            }
        }
    }

    static SkinnedMesh get(String name) {
        return LOADED.get(SsBleach.id("meshes/" + name + ".bin"));
    }

    Bone bone(String name) {
        return byName.getOrDefault(name, NONE);
    }

    void rest() {
        for (Bone b : bones) {
            b.reset();
        }
    }

    /** On the graphics card, once it has been needed. */
    private Card.Shape shape;
    private boolean bent;
    private final float[] all;

    /** Turns the bones to where they are now. The skin follows when it's drawn. */
    void bend() {
        bent = false;
        for (Bone b : bones) {
            if (b.parent < 0) {
                b.at.identity();
            } else {
                b.at.set(bones[b.parent].at);
            }
            b.at.translate(b.px + b.x, b.py + b.y, b.pz + b.z).rotateZYX(b.zRot, b.yRot, b.xRot).scale(b.scale).translate(-b.px, -b.py, -b.pz);
        }
    }

    /** Bends like another one with the same bones: a hand, and what's in it. */
    void bendLike(SkinnedMesh o) {
        bent = false;
        for (int i = 0; i < bones.length && i < o.bones.length; i++) {
            bones[i].at.set(o.bones[i].at);
        }
    }

    /**
     * Draws it, with the card doing the work if it can.
     *
     * @param type one of {@link Fine}'s, or the game's own for a creature
     */
    void draw(PoseStack pose, net.minecraft.client.renderer.MultiBufferSource buffers, net.minecraft.client.renderer.RenderType type, int light, int overlay, float r, float g, float b, float a) {
        if (!Card.ready(bones.length) || !Card.can(buffers)) {
            draw(pose, buffers.getBuffer(type), light, overlay, r, g, b, a);
            return;
        }
        if (shape == null) {
            shape = Card.shape(points, uv, normals, bone, weight, corners);
        }
        for (int i = 0; i < bones.length; i++) {
            bones[i].at.get(all, i * 16);
        }
        Card.draw(shape, all, type, Fine.gives(type), pose, light, overlay, r, g, b, a);
    }

    /** The same for every corner, one at a time. */
    private void skin() {
        if (bent) {
            return;
        }
        bent = true;
        for (int i = 0; i < points.length; i += 3) {
            float x = points[i], y = points[i + 1], z = points[i + 2], nx = normals[i], ny = normals[i + 1], nz = normals[i + 2];
            float ox = 0, oy = 0, oz = 0, mx = 0, my = 0, mz = 0;
            for (int k = i; k < i + 3; k++) {
                float w = weight[k];
                if (w <= 0) {
                    continue;
                }
                Matrix4f m = bones[bone[k]].at;
                ox += w * (m.m00() * x + m.m10() * y + m.m20() * z + m.m30());
                oy += w * (m.m01() * x + m.m11() * y + m.m21() * z + m.m31());
                oz += w * (m.m02() * x + m.m12() * y + m.m22() * z + m.m32());
                mx += w * (m.m00() * nx + m.m10() * ny + m.m20() * nz);
                my += w * (m.m01() * nx + m.m11() * ny + m.m21() * nz);
                mz += w * (m.m02() * nx + m.m12() * ny + m.m22() * nz);
            }
            moved[i] = ox / 16;
            moved[i + 1] = oy / 16;
            moved[i + 2] = oz / 16;
            float len = (float) Math.max(1e-6, Math.sqrt(mx * mx + my * my + mz * mz));
            turned[i] = mx / len;
            turned[i + 1] = my / len;
            turned[i + 2] = mz / len;
        }
    }

    /** Moves the pose to a place on a bone, given from its joint, in the model's own small units. Call after bend(). */
    void follow(String name, PoseStack pose, float x, float y, float z) {
        Bone b = bone(name);
        pose.mulPoseMatrix(new Matrix4f().scale(1 / 16f).mul(b.at).translate(b.px + x, b.py + y, b.pz + z).scale(16));
    }

    /** For every triangle, when it goes: 0 last, 1 first. Worked out once, the first time something rots. */
    private float[] order;

    private static float grid(int x, int y, int z) {
        int h = x * 374761393 + y * 668265263 + z * 1440662683;
        h = (h ^ h >>> 13) * 1274126177;
        return ((h ^ h >>> 16) & 0xFFFF) / 65535f;
    }

    private static float noise(float x, float y, float z) {
        int i = net.minecraft.util.Mth.floor(x), j = net.minecraft.util.Mth.floor(y), k = net.minecraft.util.Mth.floor(z);
        float u = x - i, v = y - j, w = z - k, out = 0;
        for (int c = 0; c < 8; c++) {
            out += grid(i + (c & 1), j + (c >> 1 & 1), k + (c >> 2)) * ((c & 1) == 0 ? 1 - u : u) * ((c >> 1 & 1) == 0 ? 1 - v : v) * (c >> 2 == 0 ? 1 - w : w);
        }
        return out;
    }

    /** It rots in from the edges, in patches, and what's round the eye goes last. */
    private float[] order() {
        if (order == null) {
            int n = corners.length / 3;
            float[] raw = new float[n];
            Integer[] by = new Integer[n];
            for (int t = 0; t < n; t++) {
                float x = 0, y = 0, z = 0;
                for (int c = 0; c < 3; c++) {
                    int v = corners[t * 3 + c] * 3;
                    x += points[v] / 3;
                    y += points[v + 1] / 3;
                    z += points[v + 2] / 3;
                }
                double far = Math.sqrt((x - 2) * (x - 2) + (y + 4.4) * (y + 4.4) + 0.3 * (z + 4.8) * (z + 4.8));
                raw[t] = 0.75f * noise(x * 0.95f + 40, y * 0.95f + 40, z * 0.95f + 40) + 0.35f * noise(x * 2.6f + 90, y * 2.6f + 90, z * 2.6f + 90) + 0.08f * (float) Math.min(9, far);
                by[t] = t;
            }
            java.util.Arrays.sort(by, java.util.Comparator.comparingDouble(t -> raw[t]));
            order = new float[n];
            for (int k = 0; k < n; k++) {
                order[by[k]] = k / (float) n;
            }
        }
        return order;
    }

    /** @param left how much of it is still there: what's about to go is black, and what has just gone is falling off in flakes */
    void drawRotten(PoseStack pose, VertexConsumer out, int light, int overlay, float r, float g, float b, float left, boolean lit) {
        Matrix4f m = pose.last().pose();
        Matrix3f nm = pose.last().normal();
        skin();
        Vector3f p = new Vector3f(), n = new Vector3f();
        float[] when = order();
        left = left * 1.26f - 0.10f; // room for the flakes at one end and for the black edge at the other
        for (int t = 0; t < when.length; t++) {
            float over = when[t] - left;
            if (over > (lit ? 0 : 0.10f)) {
                continue;
            }
            float sound = over > 0 ? 0 : Math.min(1, -over / 0.16f), fall = over > 0 ? over / 0.10f : 0;
            float dark = 0.10f + 0.90f * sound * sound, warm = lit ? sound : dark;
            int i = t * 3;
            float cx = 0, cy = 0, cz = 0;
            if (fall > 0) {
                for (int c = 0; c < 3; c++) {
                    int v = corners[i + c] * 3;
                    cx += moved[v] / 3;
                    cy += moved[v + 1] / 3;
                    cz += moved[v + 2] / 3;
                }
            }
            for (int c = 0; c < 4; c++) {
                int v = corners[i + Math.min(c, 2)] * 3;
                float x = moved[v], y = moved[v + 1], z = moved[v + 2];
                if (fall > 0) { // smaller, further out and lower
                    float k = 1 - 0.7f * fall;
                    x = cx + (x - cx) * k + turned[v] * 0.05f * fall;
                    y = cy + (y - cy) * k + turned[v + 1] * 0.05f * fall + 0.16f * fall * fall;
                    z = cz + (z - cz) * k + turned[v + 2] * 0.05f * fall;
                }
                m.transformPosition(x, y, z, p);
                nm.transform(turned[v], turned[v + 1], turned[v + 2], n);
                out.vertex(p.x, p.y, p.z, r * warm, g * (lit ? sound : dark * (0.86f + 0.14f * sound)), b * (lit ? sound : dark * (0.74f + 0.26f * sound)), 1, uv[v / 3 * 2], uv[v / 3 * 2 + 1], overlay, light, n.x, n.y, n.z);
            }
        }
    }

    void draw(PoseStack pose, VertexConsumer out, int light, int overlay, float r, float g, float b, float a) {
        Matrix4f m = pose.last().pose();
        Matrix3f nm = pose.last().normal();
        skin();
        Vector3f p = new Vector3f(), n = new Vector3f();
        for (int i = 0; i < corners.length; i += 3) {
            for (int c = 0; c < 4; c++) {
                // The game draws four corners at a time: a triangle says its last one twice.
                int v = corners[i + Math.min(c, 2)];
                m.transformPosition(moved[v * 3], moved[v * 3 + 1], moved[v * 3 + 2], p);
                nm.transform(turned[v * 3], turned[v * 3 + 1], turned[v * 3 + 2], n);
                out.vertex(p.x, p.y, p.z, r, g, b, a, uv[v * 2], uv[v * 2 + 1], overlay, light, n.x, n.y, n.z);
            }
        }
    }
}
