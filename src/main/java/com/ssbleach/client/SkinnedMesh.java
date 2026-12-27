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

    private SkinnedMesh(DataInputStream in) throws IOException {
        bones = new Bone[in.readInt()];
        for (int i = 0; i < bones.length; i++) {
            String name = in.readUTF();
            bones[i] = new Bone(in.readInt(), in.readFloat(), in.readFloat(), in.readFloat());
            byName.put(name, bones[i]);
        }
        int n = in.readInt();
        points = new float[n * 3];
        normals = new float[n * 3];
        uv = new float[n * 2];
        bone = new byte[n * 3];
        weight = new float[n * 3];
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

    private static void read(DataInputStream in, float[] to, int at, int count) throws IOException {
        for (int i = 0; i < count; i++) {
            to[at + i] = in.readFloat();
        }
    }

    /** Reads every mesh again: at the start and whenever resource packs change. */
    static void reload(ResourceManager rm) {
        LOADED.clear();
        rm.listResources("meshes", r -> r.getNamespace().equals(SsBleach.ID) && r.getPath().endsWith(".bin")).forEach((id, res) -> {
            try (DataInputStream in = new DataInputStream(new BufferedInputStream(res.open()))) {
                LOADED.put(id, new SkinnedMesh(in));
            } catch (IOException | RuntimeException e) {
                SsBleach.LOG.error("Can't read the mesh {}", id, e);
            }
        });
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

    /** Bends the skin to the bones as they are now. */
    void bend() {
        for (Bone b : bones) {
            if (b.parent < 0) {
                b.at.identity();
            } else {
                b.at.set(bones[b.parent].at);
            }
            b.at.translate(b.px + b.x, b.py + b.y, b.pz + b.z).rotateZYX(b.zRot, b.yRot, b.xRot).scale(b.scale).translate(-b.px, -b.py, -b.pz);
        }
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

    void draw(PoseStack pose, VertexConsumer out, int light, int overlay, float r, float g, float b, float a) {
        Matrix4f m = pose.last().pose();
        Matrix3f nm = pose.last().normal();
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
