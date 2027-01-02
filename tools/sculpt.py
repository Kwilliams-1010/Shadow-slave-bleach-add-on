"""Sculpts the Hollows: soft shapes blended together, turned into a skinned mesh with a painted texture.
Space: 16 units to a block, y up from the ground, facing -z. SkinnedMesh.java reads the result."""
import math, os, struct
import numpy as np, cv2
from scipy import ndimage
A = lambda *v: np.array(v, float)

# ---- shapes: each takes points (n,3) and gives the distance to its surface (negative inside)
def cone(a, ra, b, rb):
    a, b = A(*a), A(*b); ab = b - a; L2 = ab @ ab
    def f(p): t = np.clip(((p - a) @ ab) / L2, 0, 1); return np.linalg.norm(p - a - t[:, None] * ab, axis=1) - (ra + (rb - ra) * t)
    return f
def ball(c, r, turn=(0, 0, 0)):
    """An ellipsoid with half-widths r, turned by degrees about x, y, z."""
    c, r = A(*c), A(*np.broadcast_to(r, 3)); R = rotation(turn)
    def f(p): q = (p - c) @ R; k = np.linalg.norm(q / r, axis=1); g = np.linalg.norm(q / r ** 2, axis=1); return k * (k - 1) / np.maximum(g, 1e-6)
    return f
def rotation(t):
    x, y, z = np.radians(t); c, s = np.cos, np.sin
    return np.array([[c(z), -s(z), 0], [s(z), c(z), 0], [0, 0, 1]]) @ np.array([[c(y), 0, s(y)], [0, 1, 0], [-s(y), 0, c(y)]]) @ np.array([[1, 0, 0], [0, c(x), -s(x)], [0, s(x), c(x)]])
def sheet(points, thick, edge=1.0):
    """A thin skin stretched over triangles (a fan around the first point)."""
    P = [A(*q) for q in points]
    def tri(p, a, b, c):
        ba, cb, ac = b - a, c - b, a - c; n = np.cross(ba, ac)
        ins = (np.sign((p - a) @ np.cross(ba, n)) + np.sign((p - b) @ np.cross(cb, n)) + np.sign((p - c) @ np.cross(ac, n))) >= 2
        e = lambda o, d: np.linalg.norm(p - o - np.clip(((p - o) @ d) / (d @ d), 0, 1)[:, None] * d, axis=1)
        return np.where(ins, np.abs((p - a) @ n) / np.linalg.norm(n), np.minimum(np.minimum(e(a, ba), e(b, cb)), e(c, ac)))
    return lambda p: np.min([tri(p, P[0], P[i], P[i + 1]) for i in range(1, len(P) - 1)], axis=0) - thick
def mirror(v): return (-v[0], *v[1:])

def shine(rgb):
    """A glow with its brightness as its opacity, ready to lie over the skin."""
    a = np.clip(rgb.max(-1, keepdims=True), 0, 255); return np.dstack([(rgb / np.maximum(a, 1) * 255)[..., ::-1], a]).clip(0, 255).astype(np.uint8)
class Figure:
    def __init__(self, blend=1.8): self.bones, self.soft, self.hard, self.glow, self.cuts, self.blend = [], [], [], [], [], blend
    def bone(self, name, parent, pivot): self.bones.append((name, parent, A(*pivot))); return name
    def flesh(self, bone, f): self.soft.append((bone, f))
    def horn(self, bone, f): self.hard.append((bone, f))
    def light(self, bone, f): self.glow.append((bone, f))
    def cut(self, f, only=None): self.cuts.append((f, only))              # only: "horn" or "flesh"
    def groups(self, p):
        if len(p) > 40000: return tuple(np.concatenate(k) for k in zip(*(self.groups(p[i:i + 40000]) for i in range(0, len(p), 40000))))   # in slices, or it needs gigabytes
        def soft(items, k): d = np.stack([f(p) for _, f in items]); m = d.min(0); return m - k * np.log(np.exp(-(d - m) / k).sum(0))
        s = soft(self.soft, self.blend); h = soft(self.hard, 0.22) if self.hard else np.full(len(p), 99.0); g = np.min([f(p) for _, f in self.glow], axis=0) if self.glow else np.full(len(p), 99.0)
        for f, only in self.cuts:
            c = f(p)
            if only != "horn": s = np.maximum(s, -c)
            if only != "flesh": h = np.maximum(h, -c)
        return s, h, g
    def dist(self, p):
        out = np.empty(len(p))
        for i in range(0, len(p), 40000): out[i:i + 40000] = np.min(self.groups(p[i:i + 40000]), axis=0)
        return out
    def normal(self, p, e=0.08): return unit(np.stack([self.dist(p + np.eye(3)[i] * e) - self.dist(p - np.eye(3)[i] * e) for i in range(3)], 1))
    def weights(self, p):
        """Up to three bones for each point, by how close each bone's own shapes are."""
        if len(p) > 40000: return tuple(np.concatenate(k) for k in zip(*(self.weights(p[i:i + 40000]) for i in range(0, len(p), 40000))))
        names = [b[0] for b in self.bones]; d = np.full((len(names), len(p)), 1e3)
        for b, f in [i for i in self.soft + self.hard + self.glow if i[0]] + getattr(self, 'rig', []): k = names.index(b); d[k] = np.minimum(d[k], f(p))
        if getattr(self, 'apart', None):                                              # carried things never pull on the body they hang beside
            q = np.array([n in self.apart for n in names]); own = d[q].min(0) < d[~q].min(0); d[np.ix_(~q, own)] = 1e3; d[np.ix_(q, ~own)] = 1e3
        d = d - d.min(0); w = np.exp(-np.minimum(d, 60) / max(0.5, self.blend * 1.1)); w = np.vstack([w, np.zeros((max(0, 3 - len(w)), w.shape[1]))]); top = np.argsort(-w, 0)[:3]; v = np.take_along_axis(w, top, 0); v[v < 0.04 * v[0]] = 0; return top.T, (v / v.sum(0)).T
def unit(v): return v / np.maximum(np.linalg.norm(v, axis=-1, keepdims=True), 1e-9)

def noise3(p, scale, seed, octaves=3):
    """Smooth random values around 0."""
    out, amp = np.zeros(len(p)), 1.0
    for o in range(octaves):
        g = np.random.default_rng(seed + o).normal(0, 1, (32, 32, 32)); q = (p / scale * 2 ** o + 100.5) % 32
        out += amp * ndimage.map_coordinates(g, q.T, order=1, mode="grid-wrap"); amp *= 0.5
    return out / 1.4
def smooth(a, b, x): t = np.clip((x - a) / (b - a), 0, 1); return t * t * (3 - 2 * t)
def mix(a, b, t): return a + (np.asarray(b, float) - a) * np.asarray(t)[..., None]

def build(fig, paint, lo, hi, step, tris, size, out, name):
    import xatlas, fast_simplification
    from skimage.measure import marching_cubes
    ax = [np.arange(l, h, step) for l, h in zip(lo, hi)]; g = np.stack(np.meshgrid(*ax, indexing="ij"), -1)
    if step < 0.12:                                                                          # fine work: look everywhere roughly, and closely only near the surface
        k = 3; c = [np.append(a[::k], a[::k][-1] + step * k) for a in ax]; cg = np.stack(np.meshgrid(*c, indexing="ij"), -1); rough = np.concatenate([fig.dist(q) for q in np.array_split(cg.reshape(-1, 3), 8)]).reshape(cg.shape[:3])
        v = ndimage.map_coordinates(rough, np.stack(np.meshgrid(*[np.arange(len(a)) / k for a in ax], indexing="ij")), order=1); near = np.abs(v) < 0.42; v[near] = np.concatenate([fig.dist(q) for q in np.array_split(g[near], 8)])
    else: v = fig.dist(g.reshape(-1, 3)).reshape(g.shape[:3])
    vs, fs, _, _ = marching_cubes(v, 0, spacing=(step,) * 3); vs += A(*lo)
    lab, n = ndimage.label(v < 0); hi_v = vs.copy()
    if getattr(fig, "tidy", False):                                                          # thin edges leave crumbs behind: keep only real pieces
        from scipy.sparse import coo_matrix; from scipy.sparse.csgraph import connected_components
        e = np.vstack([fs[:, :2], fs[:, 1:]]); _, lb = connected_components(coo_matrix((np.ones(len(e)), (e[:, 0], e[:, 1])), shape=(len(vs),) * 2), directed=False); big = np.bincount(lb) > getattr(fig, 'crumb', 0.004) * len(vs); fs = fs[big[lb[fs[:, 0]]]]; used = np.unique(fs); new = np.zeros(len(vs), int); new[used] = np.arange(len(used)); vs, fs = vs[used], new[fs]; n = int(big.sum())
    vs, fs = fast_simplification.simplify(vs.astype(np.float32), fs.astype(np.int32), target_count=tris)
    for _ in range(2): vs = vs - fig.normal(vs) * fig.dist(vs)[:, None] * 0.9                                   # back onto the true surface
    vm, fi, uv = xatlas.parametrize(vs.astype(np.float32), fs.astype(np.uint32)); P = vs[vm]; N = fig.normal(P)
    # paint: find the point on the body under every texel
    pos = np.zeros((size, size, 3)); nor = np.zeros((size, size, 3)); hit = np.zeros((size, size), bool); T = uv * size
    for t in fi:
        q = T[t]; x0, y0 = np.floor(q.min(0) - 1.5).astype(int); x1, y1 = np.ceil(q.max(0) + 1.5).astype(int); x0, y0 = max(x0, 0), max(y0, 0); x1, y1 = min(x1, size - 1), min(y1, size - 1)
        X, Y = np.meshgrid(np.arange(x0, x1 + 1) + 0.5, np.arange(y0, y1 + 1) + 0.5); M = np.array([[*q[0], 1], [*q[1], 1], [*q[2], 1]]).T
        if abs(np.linalg.det(M)) < 1e-9: continue
        b = np.linalg.inv(M) @ np.stack([X.ravel(), Y.ravel(), np.ones(X.size)]); ok = (b.min(0) > -0.12); yy, xx = (Y.ravel()[ok]).astype(int), (X.ravel()[ok]).astype(int)
        fresh = ~hit[yy, xx] | (b.min(0)[ok] >= 0); yy, xx = yy[fresh], xx[fresh]; w = b[:, ok][:, fresh]; pos[yy, xx] = w.T @ P[t]; nor[yy, xx] = w.T @ N[t]; hit[yy, xx] = True
    p = pos[hit]; nlow = unit(nor[hit])
    for _ in range(2): p = p - nlow * np.clip(fig.dist(p), -0.6, 0.6)[:, None]
    nh = fig.normal(p); ao = np.ones(len(p))
    for h in (0.7, 1.6, 3.4): ao -= np.clip(h - fig.dist(p + nh * h), 0, h) / h * 0.3                          # corners are darker
    s, h, gl = fig.groups(p); kind = np.argmin([s, h, gl], axis=0); edge = np.abs(s - h)
    c, glow, *more = paint(p, nh, kind, edge); light = 0.62 + 0.38 * np.clip(ao, 0, 1) + 0.16 * np.einsum("ij,ij->i", nh - nlow, np.broadcast_to(A(-0.3, 0.85, -0.45), nh.shape)); c = np.where((kind == 2)[:, None] & (not getattr(fig, 'matte', False)), c, c * np.clip(ao, 0.15, 1)[:, None] ** 0.8 * np.clip(light, 0.3, 1.25)[:, None])
    img = np.zeros((size, size, 3)); img[hit] = 255 * (np.clip(c, 0, 255) / 255) ** getattr(fig, "lift", 1); em = np.zeros((size, size, 3)); em[hit] = np.clip(glow, 0, 255)
    i = ndimage.distance_transform_edt(~hit, return_distances=False, return_indices=True); img, em = img[i[0], i[1]], em[i[0], i[1]]           # no seams at the edges of the pieces
    os.makedirs(out + "textures/entity", exist_ok=True); os.makedirs(out + "meshes", exist_ok=True)
    cv2.imwrite(out + f"textures/entity/{name}.png", img[..., ::-1].astype(np.uint8))
    if (fig.glow or getattr(fig, "tint", None)) and not getattr(fig, "matte", False): cv2.imwrite(out + f"textures/entity/{name}_glow.png", shine(em))
    if more: em2 = np.zeros((size, size, 3)); em2[hit] = np.clip(more[0], 0, 255); cv2.imwrite(out + f"textures/entity/{name}_wrath.png", shine(em2[i[0], i[1]]))   # shown when it's angry
    idx, w = fig.weights(P); names = [b[0] for b in fig.bones]
    with open(out + f"meshes/{name}.bin", "wb") as o:
        o.write(struct.pack(">i", len(names)))
        for b, parent, pv in fig.bones: e = b.encode(); o.write(struct.pack(">H", len(e)) + e + struct.pack(">ifff", names.index(parent) if parent else -1, pv[0], 24 - pv[1], pv[2]))
        o.write(struct.pack(">i", len(P)))
        rows = np.empty(len(P), dtype=[("p", ">f4", 3), ("n", ">f4", 3), ("t", ">f4", 2), ("b", "i1", 3), ("w", ">f4", 3)])
        rows["p"] = P * A(1, -1, 1) + A(0, 24, 0); rows["n"] = N * A(1, -1, 1); rows["t"] = uv; rows["b"] = idx; rows["w"] = w; o.write(rows.tobytes())
        o.write(struct.pack(">i", len(fi)) + fi.astype(">i4").tobytes())
    print(name, len(P), "points", len(fi), "triangles", n, "pieces"); return P, N, uv, fi, img, em

def preview(data, path, yaw=35, S=520, pad=1.12):
    """A quick look without starting the game."""
    P, N, uv, F, img, em = data; R = rotation((0, 180 - yaw, 0)); R2 = rotation((12, 0, 0)); Q = P @ R.T @ R2.T; n = N @ R.T @ R2.T; lo, hi = Q.min(0), Q.max(0); k = S / (max(hi[0] - lo[0], hi[1] - lo[1]) * pad); c = (lo + hi) / 2
    out = np.full((S, S, 3), 96.0); zb = np.full((S, S), -1e9); X = (Q[:, 0] - c[0]) * k + S / 2; Y = S / 2 - (Q[:, 1] - c[1]) * k; H = img.shape[0]
    for t in F:
        x, y = X[t], Y[t]; x0, x1, y0, y1 = int(max(x.min(), 0)), int(min(x.max() + 1, S - 1)), int(max(y.min(), 0)), int(min(y.max() + 1, S - 1)); d = (x[1]-x[0])*(y[2]-y[0])-(x[2]-x[0])*(y[1]-y[0])
        if abs(d) < 1e-6 or x1 < x0 or y1 < y0: continue
        gx, gy = np.meshgrid(np.arange(x0, x1 + 1), np.arange(y0, y1 + 1)); b1 = ((gx-x[0])*(y[2]-y[0])-(x[2]-x[0])*(gy-y[0]))/d; b2 = ((x[1]-x[0])*(gy-y[0])-(gx-x[0])*(y[1]-y[0]))/d; b0 = 1-b1-b2; m = (b0 >= -1e-3) & (b1 >= -1e-3) & (b2 >= -1e-3); z = b0*Q[t[0],2]+b1*Q[t[1],2]+b2*Q[t[2],2]; m &= z > zb[gy, gx]
        if not m.any(): continue
        b = np.stack([b0[m], b1[m], b2[m]], 1); u = b @ uv[t]; nn = unit(b @ n[t]); tx, ty = np.clip((u[:, 0]*H).astype(int), 0, H-1), np.clip((u[:, 1]*H).astype(int), 0, H-1); l = 0.42 + 0.75 * np.clip(nn @ unit(A(-0.4, 0.8, 0.6)), 0, 1)
        out[gy[m], gx[m]] = img[ty, tx] * l[:, None] + em[ty, tx] * 0.9; zb[gy[m], gx[m]] = z[m]
    cv2.imwrite(path, np.clip(out, 0, 255)[..., ::-1].astype(np.uint8))

# ---- the Hollows
BONE, BONE_DARK = A(236, 229, 208), A(150, 134, 108)
def bone_paint(p, seed):
    n = noise3(p, 3, seed); c = mix(np.broadcast_to(BONE, p.shape), BONE_DARK, np.clip(0.16 + 0.22 * n, 0, 0.6)); crack = np.abs(noise3(p, 5, seed + 9, 2)); return mix(c, (58, 46, 40), 0.6 * (1 - smooth(0.0, 0.022, crack)))
def skin_paint(p, n, dark, light, vein, seed):
    a, b = noise3(p, 6, seed), noise3(p, 1.3, seed + 5, 2); c = mix(np.broadcast_to(A(*dark), p.shape), light, np.clip(0.34 - 0.4 * n[:, 1] + 0.16 * a + 0.12 * b, 0, 1)); v = np.abs(noise3(p, 4.5, seed + 11, 2)); return mix(c, vein, 0.24 * (1 - smooth(0.0, 0.12, v)))

def lesser():
    f = Figure(0.62); B = f.bone; root = B("root", None, (0, 15, 2)); chest = B("chest", root, (0, 18, 0)); head = B("head", chest, (0, 25, -8)); jaw = B("jaw", head, (0, 21.5, -9.5)); tail = B("tail", root, (0, 14, 6)); tail2 = B("tail2", tail, (0, 11, 13))
    f.flesh(root, ball((0, 14.5, 4), (4.3, 4, 4.6))); f.flesh(chest, ball((0, 20.5, -2.4), (6.4, 5.8, 5.6), (-22, 0, 0))); f.flesh(chest, cone((0, 17, 2), 4.1, (0, 22.5, -4), 5)); f.flesh(chest, cone((0, 23.5, -4), 3.6, (0, 25, -8), 2.8)); f.flesh(head, ball((0, 25.4, -9.8), (3.3, 3.2, 3.6)))
    f.flesh(tail, cone((0, 14, 7), 2.6, (0, 10.5, 13.5), 1.6)); f.flesh(tail2, cone((0, 10.5, 13.5), 1.6, (0, 9.5, 21), 0.45))
    for i in range(4):
        for m in (1, -1): f.flesh(chest, cone((0.8 * m, 24.2 - i * 2.2, 2.6 + i * 0.7), 0.8, (5.9 * m, 21.4 - i * 2.1, -2.6 + i * 0.8), 0.6))
    for i in (0, 1, 2, 5): t = i / 5; f.horn(chest if i < 4 else root, cone((0, 26.2 - 8.6 * t ** 1.3, -4 + 10.5 * t), 1.1 - 0.35 * t, (0, 30.2 - 9.8 * t ** 1.2, -1.2 + 12.4 * t), 0.12))
    for s, m in (("right", 1), ("left", -1)):
        M = lambda x, y, z: (x * m, y, z)
        ua, fa, hd = B(s + "_arm", chest, M(6.4, 23, -4)), B(s + "_fore", s + "_arm", M(9.6, 14, -4.5)), B(s + "_hand", s + "_fore", M(8.6, 4, -9))
        f.flesh(ua, ball(M(7, 22.6, -3.6), (3.5, 3.6, 3.5))); f.flesh(ua, ball(M(8.6, 18.4, -5.2), (1.9, 3.2, 1.9), (0, 0, 16 * m))); f.flesh(chest, ball(M(3, 20.6, -7.2), (3.1, 2.5, 1.9), (-20, -14 * m, 0))); f.flesh(ua, cone(M(7, 22, -4), 2.7, M(9.7, 14, -4.5), 1.9)); f.flesh(fa, cone(M(9.7, 14, -4.5), 2.1, M(8.8, 5, -8.6), 1.65)); f.flesh(fa, ball(M(9.6, 10.5, -5.6), (2.4, 3.4, 2.5), (18, 0, 0))); f.flesh(hd, ball(M(8.6, 3, -9.6), (2.3, 1.7, 2.5)))
        for k in (-1, 0, 1): f.flesh(hd, cone(M(8.6 + k * 1.35, 2.4, -11), 0.95, M(8.6 + k * 1.75, 1.2, -13.4), 0.7)); f.horn(hd, cone(M(8.6 + k * 1.75, 1.3, -13.2), 0.62, M(8.6 + k * 1.95, 0.25, -16), 0.08))
        f.horn(fa, cone(M(10.2, 13.6, -3.4), 0.95, M(11.4, 16.6, -0.4), 0.1))
        th, sh, ft = B(s + "_thigh", root, M(3.2, 14, 4)), B(s + "_shin", s + "_thigh", M(4.8, 8, 0.6)), B(s + "_foot", s + "_shin", M(4.6, 2.6, 5))
        f.flesh(th, cone(M(3.2, 13.6, 4), 3.3, M(4.9, 8, 0.8), 2)); f.flesh(sh, cone(M(4.9, 8, 0.8), 1.9, M(4.6, 2.8, 4.8), 1.2)); f.flesh(ft, cone(M(4.6, 2.2, 4.6), 1.4, M(4.8, 1.1, 0.8), 1.15))
        for k in (-1, 0, 1): f.horn(ft, cone(M(4.8 + k * 0.85, 1, 0.4), 0.55, M(4.9 + k * 1.25, 0.2, -1.8), 0.08))
        f.horn(head, cone(M(2.6, 27.6, -10), 1.0, M(4.6, 30.2, -5.6), 0.12)); f.light(head, ball(M(1.62, 25.7, -13.1), 0.62)); f.cut(ball(M(1.75, 25.6, -14.2), (1.15, 0.85, 1.7), (0, 0, -18 * m)), None)
        for k in range(4): z = -15.6 + k * 0.95; x = 0.55 + k * 0.52; f.horn(head, cone(M(x, 23, z), 0.4, M(x * 1.02, 21.5, z - 0.15), 0.06)); f.horn(jaw, cone(M(x * 0.94, 20.6, z + 0.35), 0.38, M(x * 0.96, 22, z + 0.2), 0.06))
    f.horn(head, ball((0, 26, -11.4), (3.5, 3.5, 3.4))); f.horn(head, ball((0, 24, -13.4), (2.35, 1.7, 3.2))); f.horn(head, cone((0, 28.4, -12.6), 0.9, (0, 31.4, -11), 0.12))
    f.horn(jaw, cone((1.7, 20.7, -10.8), 0.95, (0.5, 20.1, -15.4), 0.75)); f.horn(jaw, cone((-1.7, 20.7, -10.8), 0.95, (-0.5, 20.1, -15.4), 0.75))
    f.cut(cone((0, 18.6, -14), 2.1, (0, 19.8, 9), 2.1), "flesh"); f.cut(ball((0, 21.7, -12.6), (1.6, 0.8, 3.2)), "horn")
    def paint(p, n, kind, edge):
        c = skin_paint(p, n, (34, 40, 48), (96, 104, 104), (20, 22, 30), 3); hole = np.hypot(p[:, 0], p[:, 1] - 19.1) ; inner = (hole < 2.9) & (np.abs(p[:, 2] + 2) < 9) & (kind == 0); c[inner] = c[inner] * 0.25; c = mix(c, (196, 180, 150), 0.8 * np.exp(-((hole - 3.0) / 0.35) ** 2) * (np.abs(p[:, 2] + 2) < 9) * (kind == 0))
        b = bone_paint(p, 21); face = p[:, 2] < -11; ax = np.abs(p[:, 0]); mark = np.exp(-((ax - 2.35 + 0.18 * (p[:, 1] - 25)) / 0.3) ** 2) * (p[:, 1] < 25) * (p[:, 1] > 21.6) + np.exp(-((ax - 0.55) / 0.22) ** 2) * (p[:, 1] > 27.2) * (p[:, 1] < 30); b = mix(b, (150, 74, 34), np.clip(mark, 0, 1) * face * 0.9)
        tipd = smooth(2.2, 0.2, p[:, 1]) * (np.abs(p[:, 0]) > 3); b = mix(b, (46, 40, 40), 0.7 * tipd); sock = np.hypot((ax - 1.75) / 1.25, (p[:, 1] - 25.6) / 1.0) < 1.02; b[sock & (p[:, 2] < -11.2)] *= 0.12
        c = np.where((kind == 1)[:, None], b, c); g = np.zeros_like(c); g[kind == 2] = (255, 176, 40); c[kind == 2] = (255, 214, 120); return c, g
    return f, paint, (-15, -1, -19), (15, 34, 24), 0.36, 4200, 1024

def winged():
    f = Figure(0.36); B = f.bone; body = B("body", None, (0, 14, 0)); neck = B("neck", body, (0, 15, -6)); head = B("head", neck, (0, 17, -11)); jaw = B("jaw", head, (0, 15.6, -12)); t1, t2, t3 = B("tail", body, (0, 14, 7)), B("tail2", "tail", (0, 13.5, 15)), B("tail3", "tail2", (0, 14, 23))
    f.flesh(body, ball((0, 14, -1), (3.5, 3.6, 7.2))); f.flesh(body, ball((0, 14.6, -4), (4.1, 3.7, 4))); f.flesh(neck, cone((0, 15, -6), 2.5, (0, 17, -11), 1.9)); f.flesh(head, ball((0, 17.4, -12.4), (2.1, 2.1, 2.6)))
    f.flesh(t1, cone((0, 14, 5), 2.4, (0, 13.5, 15), 1.3)); f.flesh(t2, cone((0, 13.5, 15), 1.3, (0, 14, 23), 0.8)); f.flesh(t3, cone((0, 14, 23), 0.8, (0, 15, 30), 0.45)); f.horn(t3, cone((0, 15, 29.5), 0.9, (0, 16.6, 36), 0.08)); f.horn(t3, cone((0, 15, 30), 0.7, (2.8, 14.6, 33.6), 0.07)); f.horn(t3, cone((0, 15, 30), 0.7, (-2.8, 14.6, 33.6), 0.07))
    for i in range(7): t = i / 6; f.horn(body if i < 5 else t1, cone((0, 17.4 - 1.6 * t, -5 + 15 * t), 0.7, (0, 20.2 - 2.6 * t, -2.6 + 15.6 * t), 0.08))
    for s, m in (("right", 1), ("left", -1)):
        M = lambda x, y, z: (x * m, y, z); w1, w2, w3 = B(s + "_wing", body, M(3.2, 16, -4)), B(s + "_wing2", s + "_wing", M(13, 18, -7)), B(s + "_wing3", s + "_wing2", M(24, 17, -4))
        f.flesh(w1, cone(M(2.6, 15.8, -4), 1.9, M(13, 18, -7), 1.1)); f.flesh(w2, cone(M(13, 18, -7), 1.1, M(24, 17, -4), 0.7)); f.flesh(w3, cone(M(24, 17, -4), 0.7, M(38, 15.4, 5), 0.22)); f.horn(w2, cone(M(13, 18.4, -7.4), 0.75, M(14.6, 20.6, -11), 0.07))
        f.flesh(w1, sheet([M(3, 15.6, -3), M(13, 18, -6.6), M(14, 16.4, 4), M(12, 15.4, 9.5), M(7.5, 15, 6.6), M(3, 14.6, 6)], 0.4)); f.flesh(w2, sheet([M(13, 18, -6.6), M(24, 17, -3.8), M(26, 15.2, 9), M(24, 14.8, 13.5), M(18.6, 15.6, 8.4), M(12, 15.4, 9.5)], 0.38)); f.flesh(w3, sheet([M(24, 17, -3.8), M(38, 15.4, 5), M(33, 15.2, 9.6), M(28.6, 15, 10.4), M(24, 14.8, 13.5)], 0.36))
        f.flesh(w1, cone(M(13, 18, -6.6), 0.55, M(12, 15.4, 9.5), 0.2)); f.flesh(w2, cone(M(24, 17, -3.8), 0.5, M(24, 14.8, 13.5), 0.18)); f.flesh(w2, cone(M(13, 18, -6.6), 0.5, M(18.6, 15.6, 8.4), 0.18)); f.flesh(w3, cone(M(24, 17, -3.8), 0.42, M(31, 15.2, 10), 0.16))
        lg = B(s + "_leg", body, M(2, 11.6, 3)); f.flesh(lg, cone(M(1.9, 12.4, 3), 1.6, M(2.7, 8.6, 5.4), 0.95)); f.flesh(lg, cone(M(2.7, 8.6, 5.4), 0.9, M(2.9, 5.8, 3), 0.65))
        for k in (-1, 0, 1): f.horn(lg, cone(M(2.9 + k * 0.4, 5.8, 2.8), 0.5, M(2.9 + k * 1.2, 3.4, 0.6), 0.07))
        f.horn(head, cone(M(1.6, 19.2, -12), 0.8, M(3.6, 21.4, -5.4), 0.08)); f.light(head, ball(M(1.42, 18, -14.4), 0.45)); f.cut(ball(M(1.75, 18, -15), (0.95, 0.6, 1.2), (0, 0, -22 * m)))
    f.horn(head, ball((0, 18, -13), (2.35, 2.15, 2.7))); f.horn(head, cone((0, 17.6, -14.4), 1.55, (0, 15.7, -21), 0.16)); f.horn(jaw, cone((0, 15.5, -12.6), 1.0, (0, 14.4, -18.4), 0.14)); f.cut(cone((0, 14.6, -12), 1.45, (0, 14.6, 12), 1.45), "none"); f.cut(cone((0, 9, -3.2), 1.35, (0, 21, -3.2), 1.35), "flesh")
    def paint(p, n, kind, edge):
        c = skin_paint(p, n, (40, 32, 50), (110, 88, 108), (24, 16, 30), 31); ax = np.abs(p[:, 0]); wing = smooth(4.5, 9, ax) * smooth(-6.5, -2, p[:, 2] + 0.12 * ax); web = np.abs(noise3(p * A(1, 0.2, 1), 5, 44, 2)); c = mix(c, (126, 44, 58), 0.62 * wing); c = mix(c, (52, 14, 30), wing * 0.7 * (1 - smooth(0.02, 0.1, web))); c = mix(c, (30, 18, 32), wing * smooth(8, 13, p[:, 2]) * 0.7)
        hole = np.hypot(p[:, 0], p[:, 2] + 3.2); c[(hole < 1.75) & (kind == 0) & (np.abs(p[:, 1] - 14.5) < 4.5)] *= 0.22
        b = bone_paint(p, 51); mark = np.exp(-((ax - 0.9 - 0.12 * (p[:, 2] + 15)) / 0.2) ** 2) * (p[:, 2] < -14.5) + np.exp(-((p[:, 1] - 19.3) / 0.22) ** 2) * (p[:, 2] < -12.5); b = mix(b, (120, 40, 110), np.clip(mark, 0, 1) * (p[:, 1] > 15.4) * 0.85); sock = np.hypot((ax - 1.7) / 1.05, (p[:, 1] - 18) / 0.75) < 1.05; b[sock & (p[:, 2] < -12.8)] *= 0.12
        c = np.where((kind == 1)[:, None], b, c); g = np.zeros_like(c); g[kind == 2] = (220, 90, 255); c[kind == 2] = (240, 190, 255); return c, g
    return f, paint, (-40, 1, -24), (40, 24, 39), 0.4, 4000, 1024

def fisher():
    f = Figure(1.25); B = f.bone; root = B("root", None, (0, 26, 6)); chest = B("chest", root, (0, 30, -4)); head = B("head", chest, (0, 34, -22)); jaw = B("jaw", head, (0, 24, -18)); tail = B("tail", root, (0, 24, 24)); tail2 = B("tail2", tail, (0, 16, 42))
    f.flesh(root, ball((0, 27, 12), (17, 15, 18))); f.flesh(chest, ball((0, 32, -7), (19.5, 17.5, 17))); f.flesh(head, ball((0, 34, -22), (15.5, 11.5, 13))); f.flesh(jaw, ball((0, 20.5, -23), (13.5, 6, 14.5))); f.flesh(tail, cone((0, 24, 24), 10, (0, 15, 42), 5.5)); f.flesh(tail2, cone((0, 15, 42), 5.5, (0, 9, 62), 1.2))
    lure = ["lure", "lure2", "lure3", "lure4"]; pts = [(0, 45, -20), (0, 60, -23), (0, 72, -33), (0, 73, -46), (0, 65, -54)]; par = head
    for i, nm in enumerate(lure): B(nm, par, pts[i]); f.flesh(nm, cone(pts[i], 2.5 - 0.4 * i, pts[i + 1], 2.1 - 0.4 * i)); par = nm
    f.light("lure4", ball((0, 60.6, -54.4), (3.5, 4.1, 3.5)))
    for a in range(5): t = a / 5 * 2 * math.pi; f.flesh("lure4", cone((1.5 * math.cos(t), 65.6, -54.2 + 1.5 * math.sin(t)), 0.8, (4.3 * math.cos(t), 56, -54.4 + 4.3 * math.sin(t)), 0.25))
    for i in range(5):
        for m in (1, -1): f.flesh(root if i > 1 else chest, cone((3 * m, 44.5 - i * 1.4, 2 + i * 5), 2.4, (17.5 * m, 33 - i * 1.6, -2 + i * 5.4), 1.5))
    r = np.random.default_rng(4)
    for i in range(26): z = r.uniform(-14, 26); x = r.uniform(-0.8, 0.8) * 14; y = 30 + math.sqrt(max(0.05, 1 - (x / 19) ** 2)) * (16.5 - 0.18 * max(0, z)) ; h = r.uniform(4, 10) * (1 - 0.3 * abs(x) / 14); f.horn(chest if z < 4 else root, cone((x, y - 3, z), 1.7, (x * 1.35, y + h, z + 3 + r.uniform(0, 4)), 0.16))
    for s, m in (("right", 1), ("left", -1)):
        M = lambda x, y, z: (x * m, y, z)
        ua, fa, hd = B(s + "_arm", chest, M(17, 33, -8)), B(s + "_fore", s + "_arm", M(29, 24, -9)), B(s + "_hand", s + "_fore", M(29, 7, -18))
        f.flesh(ua, cone(M(16, 33, -8), 8.6, M(29, 24, -9), 5.4)); f.flesh(ua, ball(M(22, 32.4, -9), (7, 6.4, 7.4))); f.flesh(ua, ball(M(24.6, 26.6, -13), (4.4, 6, 4), (0, 0, 40 * m))); f.flesh(fa, cone(M(29, 24, -9), 6.4, M(29, 7, -18), 4.6)); f.flesh(fa, ball(M(29.6, 17, -11.5), (6.6, 9, 6.8), (22, 0, 0))); f.flesh(hd, ball(M(29, 4.4, -20), (7.2, 4.2, 6.8)))
        for k in range(4): x = 24.4 + k * 3.1; f.flesh(hd, cone(M(x, 3.6, -24), 2.3, M(x + (k - 1.5) * 1.2, 2.2, -30), 1.7)); f.horn(hd, cone(M(x + (k - 1.5) * 1.1, 2.6, -29), 1.6, M(x + (k - 1.5) * 1.9, 0.3, -38), 0.14))
        th, sh, ft = B(s + "_thigh", root, M(13, 24, 16)), B(s + "_shin", s + "_thigh", M(20, 14, 8)), B(s + "_foot", s + "_shin", M(19, 4, 18))
        f.flesh(th, cone(M(12, 24, 17), 9.5, M(20, 14, 8), 5.6)); f.flesh(sh, cone(M(20, 14, 8), 5.4, M(19, 5, 18), 3.6)); f.flesh(ft, cone(M(19, 3.8, 18), 3.7, M(20, 2.6, 8), 3.2))
        for k in (-1, 0, 1): f.horn(ft, cone(M(20 + k * 2.6, 2.6, 7), 1.5, M(20.6 + k * 3.8, 0.4, 0.5), 0.14))
        for k in range(5): a = (k + 0.5) / 6 * 1.4; x, z = 13.2 * math.sin(a), -19 - 15.5 * math.cos(a); h = (6.4 if k in (1, 3) else 4.4); f.horn(head, cone(M(x, 28.6, z), 1.35, M(x * 0.97, 28.6 - h, z - 0.6), 0.12)); f.horn(jaw, cone(M(x * 0.95, 22.4, z + 1.8), 1.25, M(x * 0.93, 22.4 + h * 0.85, z + 1.4), 0.12))
        f.horn(head, ball(M(7.2, 40.5, -29.5), (6.6, 3.4, 5.4), (8, 0, -16 * m))); f.light(head, ball(M(7.4, 36.6, -32.4), 1.5)); f.cut(ball(M(7.6, 36.4, -35), (3.7, 1.9, 4.6), (0, 0, -20 * m)))
        f.horn(head, cone(M(12, 40, -24), 2.7, M(23, 49, -14), 0.2))
    f.horn(head, ball((0, 36.5, -26.5), (14.4, 9.2, 10.6))); f.horn(head, ball((0, 32, -30.5), (10.5, 4.6, 6.4))); f.cut(ball((0, 25.4, -27), (11.4, 3.3, 15))); f.cut(cone((0, 27, -30), 0.1, (0, 30, 40), 0.1), "none"); f.cut(cone((0, 30, 4), 6.4, (0, 58, 4), 6.4), "none")
    f.cut(cone((-40, 31, 6), 4.8, (40, 31, 6), 4.8), "flesh")
    def paint(p, n, kind, edge):
        c = skin_paint(p, n, (22, 38, 44), (92, 118, 112), (12, 20, 26), 61); spots = noise3(p, 4.5, 77, 2); c = mix(c, (44, 92, 98), 0.55 * smooth(0.55, 0.9, spots) * (n[:, 1] > -0.2)); c = mix(c, (150, 156, 136), 0.5 * smooth(-0.3, -0.9, n[:, 1]) * (p[:, 1] > 10))
        maw = (np.abs(p[:, 1] - 25.4) < 4.2) & (p[:, 2] < -12) & (np.abs(p[:, 0]) < 12.4) & (kind == 0); c[maw] = mix(c[maw], (96, 24, 34), 0.8); hole = np.hypot(p[:, 1] - 31, p[:, 2] - 6); c[(hole < 5.4) & (kind == 0) & (np.abs(p[:, 0]) < 19)] *= 0.18; c = mix(c, (190, 176, 146), 0.7 * np.exp(-((hole - 5.5) / 0.6) ** 2) * (kind == 0) * (np.abs(p[:, 0]) > 10) * (np.abs(p[:, 0]) < 21)); st = (p[:, 1] > 48) & (p[:, 2] < -18); c[st] = mix(c[st], (64, 126, 128), 0.45 * smooth(48, 72, p[st, 1]))
        b = bone_paint(p, 81); ax = np.abs(p[:, 0]); front = (p[:, 2] < -20) & (p[:, 1] > 27); wv = np.exp(-((p[:, 1] - 33 - 1.3 * np.sin(ax * 0.75)) / 0.5) ** 2) + np.exp(-((p[:, 1] - 43 + 0.05 * ax ** 1.6) / 0.55) ** 2) + np.exp(-((ax - 1.6) / 0.4) ** 2) * (p[:, 1] > 36); b = mix(b, (24, 96, 118), np.clip(wv, 0, 1) * front * 0.88)
        sock = np.hypot((ax - 7.6) / 4.0, (p[:, 1] - 36.4 + 0.3 * (ax - 7.6)) / 2.2) < 1.04; b[sock & (p[:, 2] < -28)] *= 0.12; b = mix(b, (44, 38, 40), 0.7 * smooth(3.5, 0.4, p[:, 1]))
        c = np.where((kind == 1)[:, None], b, c); g = np.zeros_like(c); lu = (kind == 2) & (p[:, 1] > 48); ey = (kind == 2) & ~lu; g[lu] = (170, 240, 255); c[lu] = (220, 250, 255); g[ey] = (90, 220, 255); c[ey] = (190, 240, 255); return c, g
    return f, paint, (-42, -1, -60), (42, 80, 66), 0.8, 9000, 2048
ALL = {"lesser_hollow": lesser, "winged_hollow": winged, "grand_fisher": fisher}
if __name__ == "__main__":
    import sys
    out = sys.argv[1] + "/assets/ssbleach/"
    for n in (sys.argv[2:] or ALL):
        f, paint, *rest = ALL[n](); f.cuts = [c for c in f.cuts if c[1] != "none"]; d = build(f, paint, *rest, out, n); [preview(d, f"/tmp/{n}_{y}.png", y) for y in (35, 150)]
