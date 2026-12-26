package com.ssbleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * A smooth tube of cloth, stretched over rounded-square rings from top to bottom. Units are the model's own (16 to a
 * block), y runs down and the front is at -z.
 */
final class Loft {
    /** Moves a point after the ring is laid out. {@code front} runs from 1 at the front to -1 at the back. */
    interface Sway {
        void move(Vector3f p, float front);
    }

    /** One ring: its height, its centre and its half-widths. */
    record Ring(float y, float x, float z, float rx, float rz) {
    }

    private static final int BETWEEN = 3;

    private final Vector3f[][] shape;
    private final float[] front;
    /** How far down the cloth each row is, 0 to 1, measured along it so the pattern never stretches. */
    private final float[] along;
    private final float u0, v0, u1, v1;

    /**
     * @param square 2 is a circle; higher is closer to a box
     * @param open how much of the circle is left open at the front, 0 to 1
     * @param uv   left, top, width and height of its part of the 1024-pixel sheet
     */
    Loft(int sides, float square, float open, int[] uv, Ring... rings) {
        // Half a pixel in, so the seam never picks up its neighbour on the sheet.
        u0 = (uv[0] + 0.5f) / 1024f;
        v0 = (uv[1] + 0.5f) / 1024f;
        u1 = (uv[0] + uv[2] - 0.5f) / 1024f;
        v1 = (uv[1] + uv[3] - 0.5f) / 1024f;
        float power = 2f / square;
        int rows = (rings.length - 1) * BETWEEN + 1;
        shape = new Vector3f[rows][sides + 1];
        front = new float[sides + 1];
        for (int j = 0; j <= sides; j++) {
            // A closed tube has its seam at the back, an open one starts and ends at the opening.
            double a = open > 0 ? Math.PI * (open + (2 - 2 * open) * j / sides) : Math.PI * 2 * j / sides - Math.PI;
            // sin(pi) isn't quite 0, and the power below would blow that up into a gap at the seam.
            double sin = Math.abs(Math.sin(a)) < 1e-6 ? 0 : Math.sin(a), cos = Math.abs(Math.cos(a)) < 1e-6 ? 0 : Math.cos(a);
            front[j] = (float) cos;
            for (int i = 0; i < rows; i++) {
                int k = Math.min(rings.length - 2, i / BETWEEN);
                float t = (i - k * BETWEEN) / (float) BETWEEN;
                float rx = curve(rings, k, t, 3), rz = curve(rings, k, t, 4);
                shape[i][j] = new Vector3f(curve(rings, k, t, 1) + rx * (float) (Math.signum(sin) * Math.pow(Math.abs(sin), power)), curve(rings, k, t, 0),
                        curve(rings, k, t, 2) - rz * (float) (Math.signum(cos) * Math.pow(Math.abs(cos), power)));
            }
        }
        along = measure(shape);
    }

    private static float[] measure(Vector3f[][] p) {
        float[] d = new float[p.length];
        for (int i = 1; i < d.length; i++) {
            d[i] = d[i - 1] + p[i][0].distance(p[i - 1][0]);
        }
        for (int i = 1; i < d.length; i++) {
            d[i] /= d[d.length - 1];
        }
        return d;
    }

    private static float at(Ring r, int what) {
        return switch (what) {
            case 0 -> r.y;
            case 1 -> r.x;
            case 2 -> r.z;
            case 3 -> r.rx;
            default -> r.rz;
        };
    }

    /** A Catmull-Rom curve through the rings. Heights stay straight so rings never cross. */
    private static float curve(Ring[] r, int k, float t, int what) {
        float b = at(r[k], what), c = at(r[k + 1], what);
        if (what == 0) {
            return b + (c - b) * t;
        }
        float a = at(r[Math.max(0, k - 1)], what), d = at(r[Math.min(r.length - 1, k + 2)], what);
        return 0.5f * (2 * b + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t * t + (3 * b - a - 3 * c + d) * t * t * t);
    }

    void draw(PoseStack pose, VertexConsumer out, int light, int overlay, float r, float g, float b, float al, Sway sway) {
        int rows = shape.length, cols = front.length;
        Vector3f[][] p = shape;
        if (sway != null) {
            p = new Vector3f[rows][cols];
            for (int i = 0; i < rows; i++) {
                for (int j = 0; j < cols; j++) {
                    p[i][j] = new Vector3f(shape[i][j]);
                    sway.move(p[i][j], front[j]);
                }
            }
        }
        Vector3f[][] n = new Vector3f[rows][cols];
        boolean closed = p[0][0].distanceSquared(p[0][cols - 1]) < 1e-4f && front[0] < 0;
        for (int i = 0; i < rows; i++) {
            for (int j = 0; j < cols; j++) {
                int before = j > 0 ? j - 1 : closed ? cols - 2 : 0, after = j < cols - 1 ? j + 1 : closed ? 1 : cols - 1;
                Vector3f down = new Vector3f(p[Math.min(rows - 1, i + 1)][j]).sub(p[Math.max(0, i - 1)][j]);
                Vector3f around = new Vector3f(p[i][after]).sub(p[i][before]);
                n[i][j] = around.cross(down);
                if (n[i][j].lengthSquared() < 1e-8f) {
                    n[i][j].set(0, 1, 0);
                }
                n[i][j].normalize();
            }
        }
        Matrix4f m = pose.last().pose();
        Matrix3f nm = pose.last().normal();
        for (int i = 0; i < rows - 1; i++) {
            for (int j = 0; j < cols - 1; j++) {
                for (int c = 0; c < 4; c++) {
                    int ii = i + (c == 1 || c == 2 ? 1 : 0), jj = j + (c >= 2 ? 1 : 0);
                    Vector3f q = p[ii][jj], w = n[ii][jj];
                    out.vertex(m, q.x / 16, q.y / 16, q.z / 16).color(r, g, b, al)
                            .uv(u0 + (u1 - u0) * jj / (cols - 1), v0 + (v1 - v0) * along[ii]).overlayCoords(overlay).uv2(light)
                            .normal(nm, -w.x, -w.y, -w.z).endVertex();
                }
            }
        }
    }
}
