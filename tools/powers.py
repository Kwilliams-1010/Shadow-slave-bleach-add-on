"""What the captains' powers look like: ice crystals, the ice dragon, and the particles. All original shapes."""
import math, os, struct, sys
import numpy as np, cv2
from art import Draw, down, col
A = lambda *v: np.array(v, float)
unit = lambda v: v / max(np.linalg.norm(v), 1e-9)

def write_bin(path, bones, P, N, UV, idx, w, F):
    """The same file SkinnedMesh.java reads for everything sculpt.py makes. y is up from the ground here."""
    names = [b[0] for b in bones]; P = np.array(P, float); N = np.array(N, float); F = np.array(F)
    with open(path, "wb") as o:
        o.write(struct.pack(">i", len(names)))
        for b, parent, pv in bones: e = b.encode(); o.write(struct.pack(">H", len(e)) + e + struct.pack(">ifff", names.index(parent) if parent else -1, pv[0], 24 - pv[1], pv[2]))
        o.write(struct.pack(">i", len(P))); rows = np.empty(len(P), dtype=[("p", ">f4", 3), ("n", ">f4", 3), ("t", ">f4", 2), ("b", "i1", 3), ("w", ">f4", 3)])
        rows["p"] = P * A(1, -1, 1) + A(0, 24, 0); rows["n"] = N * A(1, -1, 1); rows["t"] = UV; rows["b"] = idx; rows["w"] = w; o.write(rows.tobytes()); o.write(struct.pack(">i", len(F)) + F.astype(">i4").tobytes())

class Crystals:
    """Faceted ice. Every facet has its own corners, so light breaks at the edges the way it does on a cut stone."""
    def __init__(self): self.bones, self.P, self.N, self.T, self.B, self.F = [], [], [], [], [], []
    def bone(self, name, parent, pivot): self.bones.append((name, parent, pivot)); return name
    def add(self, bone, a, b, wide, thick=None, across=(1, 0, 0), sides=6, shoulder=0.72, root=0.6):
        a, b = A(*a), A(*b); thick = thick or wide; d = unit(b - a); s = A(*across) - d * (A(*across) @ d); s = unit(s if np.linalg.norm(s) > 1e-3 else np.cross(d, A(0, 0, 1))); t = np.cross(d, s); L = np.linalg.norm(b - a); k = [x[0] for x in self.bones].index(bone); turn = (len(self.F) * 0.37) % 1
        def at(h, r, i): q = 2 * math.pi * (i + 0.5) / sides; return a + d * L * h + s * wide * r * math.cos(q) + t * thick * r * math.sin(q)
        rows = [(0, root), (0.16, 1.0), (shoulder, 0.86), (1, 0.02)]
        for i in range(sides):
            for (h0, r0), (h1, r1) in zip(rows, rows[1:]):
                q = [at(h0, r0, i), at(h0, r0, i + 1), at(h1, r1, i + 1), at(h1, r1, i)]; n = unit(np.cross(q[2] - q[0], q[3] - q[1])); mid = sum(q) / 4 - (a + d * L * (h0 + h1) / 2)
                if n @ mid < 0: n = -n
                base = len(self.P); u0, u1 = (turn + i / sides) % 1 * 0.8, (turn + i / sides) % 1 * 0.8 + 0.18; self.P += q; self.N += [n] * 4; self.T += [(u0, 1 - h0), (u1, 1 - h0), (u1, 1 - h1), (u0, 1 - h1)]; self.B += [k] * 4; self.F += [(base, base + 1, base + 2), (base, base + 2, base + 3)]
    def save(self, out, name):
        n = len(self.P); write_bin(out + f"meshes/{name}.bin", self.bones, self.P, self.N, self.T, np.array(self.B)[:, None] * A(1, 1, 1), np.tile(A(1, 0, 0), (n, 1)), self.F); print(name, len(self.F), "triangles")

def pillar():
    c = Crystals(); c.bone("root", None, (0, 0, 0)); r = np.random.default_rng(2)
    c.add("root", (0, -3, 0), (0.6, 56, -0.5), 6.6, 5.6)
    for x, z, h, w in ((-5, 1.5, 38, 4.2), (5.2, -1, 43, 4.4), (-1.5, -4.5, 30, 3.6), (2, 4.6, 33, 3.7), (-6.6, -3, 21, 3), (6.8, 3.4, 23, 3)): c.add("root", (x * 0.8, -3, z * 0.8), (x * 1.5 + r.uniform(-1, 1), h, z * 1.5), w, across=(r.normal(), 0, r.normal()))
    for i in range(9): a = i * 0.7 + r.uniform(0, .4); c.add("root", (6 * math.cos(a), -1.5, 5 * math.sin(a)), (12 * math.cos(a), r.uniform(5, 13), 9.5 * math.sin(a)), 1.8)
    return c
def case():
    """Fits a body 16 wide and 16 tall; the game stretches it to whoever is inside."""
    c = Crystals(); c.bone("root", None, (0, 0, 0)); r = np.random.default_rng(6)
    for ring, (n, rad, y0, y1, w) in enumerate(((7, 7.4, -1, 15.5, 4.4), (8, 8.6, -1, 9, 3.4), (5, 4.6, 6, 20.5, 3.6))):
        for i in range(n): a = 2 * math.pi * (i + 0.5 * ring) / n + r.uniform(-.15, .15); h = y1 + r.uniform(-2, 2); c.add("root", (rad * math.cos(a), y0, rad * math.sin(a)), (rad * 0.86 * math.cos(a), h, rad * 0.86 * math.sin(a)), w, w * 0.62, across=(-math.sin(a), 0, math.cos(a)))
    for i in range(10): a = r.uniform(0, 6.3); y = r.uniform(3, 14); c.add("root", (6 * math.cos(a), y, 6 * math.sin(a)), (12.5 * math.cos(a), y + r.uniform(1, 5), 12.5 * math.sin(a)), 1.3)
    return c
def flower():
    c = Crystals(); c.bone("root", None, (0, 0, 0))
    for n, tilt, L, w, y, off in ((8, 0.28, 13, 3.3, 1, 0), (8, 0.8, 11.5, 3.0, 1.6, 0.5), (6, 1.2, 9.5, 2.4, 2, 0.2)):
        for i in range(n): a = 2 * math.pi * (i + off) / n; d = A(math.cos(a) * math.cos(tilt), math.sin(tilt), math.sin(a) * math.cos(tilt)); o = A(math.cos(a), 0, math.sin(a)) * 1.8 + A(0, y, 0); c.add("root", o, o + d * L, w, 0.7, across=(-math.sin(a), 0, math.cos(a)), shoulder=0.58, root=0.35)
    for i in range(5): a = i * 1.257; c.add("root", (0, 2, 0), (1.7 * math.cos(a), 9.5, 1.7 * math.sin(a)), 0.7)
    c.add("root", (0, -4, 0), (0, 3, 0), 1.3); return c
def wings():
    """Seen from behind a player: two fans of long blades of ice, and a tail of shards."""
    c = Crystals(); c.bone("root", None, (0, 22, 2.4)); r = np.random.default_rng(8)
    for s, m in (("right", 1), ("left", -1)):
        M = lambda x, y, z: (x * m, y, z); w1, w2, w3 = c.bone(s + "_wing", "root", M(2, 21, 3)), c.bone(s + "_wing2", s + "_wing", M(12, 30, 6)), c.bone(s + "_wing3", s + "_wing2", M(23, 32.5, 7))
        c.add(w1, M(1.4, 20.4, 2.6), M(13.4, 31.4, 6.2), 1.9, 1.5, across=(0, 1, 0), shoulder=0.85); c.add(w2, M(12, 30, 6), M(24.6, 33.2, 7.2), 1.6, 1.25, across=(0, 1, 0), shoulder=0.85); c.add(w3, M(23, 32.5, 7), M(33, 30, 7.6), 1.25, 0.95, across=(0, 1, 0), shoulder=0.8)
        for b, n, p0, p1, l0, l1, a0, a1 in ((w1, 5, (3.5, 22.4), (11.5, 29.6), 11, 20, -1.72, -1.36), (w2, 6, (12.6, 30), (22.4, 32.6), 22, 24, -1.30, -0.98), (w3, 6, (23.4, 32.4), (32, 30.4), 23, 15, -0.90, -0.30)):
            for i in range(n):
                t = i / (n - 1); x, y = p0[0] + (p1[0] - p0[0]) * t, p0[1] + (p1[1] - p0[1]) * t; L = l0 + (l1 - l0) * t + r.uniform(-1, 1); a = a0 + (a1 - a0) * t; z = 6 + 0.6 * (i % 2) + x * 0.04
                c.add(b, M(x, y, z), M(x + L * math.cos(a), y + L * math.sin(a), z + 1.6), 1.75, 0.5, across=(-math.sin(a) * m, math.cos(a), 0), shoulder=0.66, root=0.5)
        for i in range(4): c.add(w1, M(3 + i * 2.6, 22 + i * 2.3, 4.4), M(3.6 + i * 3, 27.4 + i * 2.6, 8), 0.75)
        c.add(w3, M(32.6, 30, 7.6), M(39, 33.8, 6), 1.0, 0.8); c.add(w2, M(23, 32.6, 7), M(25.4, 39, 4.6), 1.1, 0.8)
    t1 = c.bone("tail", "root", (0, 13, 3)); t2 = c.bone("tail2", "tail", (0, 6, 9))
    for i in range(4): t = i / 3; c.add(t1, (0, 14.5 - 6 * t, 2.6 + 5 * t), (0, 9.5 - 5.4 * t, 8 + 5 * t), 1.7 - 0.25 * t, 1.2)
    for i in range(3): c.add(t2, (0, 7 - 2.4 * i, 9 + 3 * i), (0, 3 - 1.4 * i, 15.6 + 3.4 * i), 1.2 - 0.25 * i, 0.8)
    for m in (1, -1): c.add(t2, (0, 2.6, 16), (3.4 * m, 1.6, 21.6), 0.8, 0.5)
    return c

def dragon():
    from sculpt import cone, ball, Figure, noise3, smooth, mix, bone_paint
    f = Figure(0.55); B = f.bone; par = None; N = 9; zs = [-26 + i * 13 for i in range(N)]; names = []
    for i, z in enumerate(zs): names.append(B(f"seg{i}", par, (0, 16, z))); par = names[-1]
    head = B("head", names[0], (0, 17, -30)); jaw = B("jaw", head, (0, 14.4, -34)); f.bones = [f.bones[-2], f.bones[-1]] and f.bones
    rad = lambda z: 5.4 * (1 - 0.72 * max(0, (z - 10) / 82) ** 1.3) * (0.82 + 0.18 * min(1, (z + 34) / 22)) + 0.35
    for i, z in enumerate(zs): z1 = z + 13; f.flesh(names[i], cone((0, 16, z), rad(z), (0, 16, z1), rad(z1)))
    f.flesh(head, ball((0, 17.6, -34), (5.2, 4.7, 6.4))); f.flesh(head, cone((0, 17, -38), 3.9, (0, 15.9, -49), 2.5)); f.flesh(head, ball((0, 16.4, -49.6), (3.1, 2.2, 2.4))); f.flesh(jaw, cone((0, 13, -35), 3.1, (0, 11.6, -47), 1.7))
    for m in (1, -1):
        f.flesh(head, ball((3.3 * m, 20.2, -38), (2, 1.3, 2.9), (0, 0, -20 * m))); f.light(head, ball((3.5 * m, 18.7, -39.6), 1.02)); f.flesh(head, ball((1.5 * m, 17.6, -50.4), (1.1, 1, 1.2)))
        f.horn(head, cone((2.4 * m, 21, -33), 1.35, (5.2 * m, 27, -22), 0.85)); f.horn(head, cone((5.2 * m, 27, -22), 0.86, (7.2 * m, 35, -13), 0.1)); f.horn(head, cone((4.6 * m, 25.6, -24.6), 0.75, (9.6 * m, 30.6, -23), 0.1)); f.horn(head, cone((3.9 * m, 24.4, -27), 0.6, (3.6 * m, 30.6, -28.6), 0.1))
        for k in range(5): z = -39 - k * 2.4; f.horn(head, cone((2.2 * m * (1 - 0.05 * k) + 0.4 * m, 14.8, z), 0.5, (2.3 * m, 12.4 if k not in (3, 4) else 11.4, z - 0.5), 0.06)); f.horn(jaw, cone((1.9 * m, 12.6, z + 1.2), 0.42, (2.1 * m, 14.8, z + 0.9), 0.06))
        f.flesh(head, cone((2.6 * m, 16.4, -48.6), 0.55, (9 * m, 14.6, -41), 0.46)); f.flesh(head, cone((9 * m, 14.6, -41), 0.46, (13.6 * m, 18.6, -28), 0.24))
        for k in range(7): a = -0.5 + k * 0.36; f.horn(head, cone((4.2 * m * math.cos(a), 17 + 4.2 * math.sin(a), -30), 1.05, (9.8 * m * math.cos(a), 17.6 + 9.4 * math.sin(a), -17 + 2 * (k % 2)), 0.08))
        for i, z in ((1, -12), (5, 40)):
            b = names[i]; f.flesh(b, cone((3.6 * m, 14, z), 2.3, (8.2 * m, 9.6, z + 3.6), 1.5)); f.flesh(b, cone((8.2 * m, 9.6, z + 3.6), 1.4, (9.4 * m, 5.4, z - 1.6), 1.0))
            for k in (-1, 0, 1): f.horn(b, cone((9.4 * m + k * 0.8, 5.2, z - 2), 0.62, (9.6 * m + k * 2.0, 2.8, z - 5.6), 0.07))
    for i in range(20): z = -25 + i * 5.6; k = min(N - 1, max(0, int((z + 26) // 13))); h = 4.6 * (1 - 0.5 * i / 19); f.horn(names[k], cone((0, 16 + rad(z) - 0.8, z), 1.05, (0, 16 + rad(z) + h, z + 4.4), 0.08))
    for k in range(5): a = (k - 2) * 0.5; f.horn(names[-1], cone((0, 16, 88), 0.8, (7.5 * math.sin(a), 16 + 1.5 * math.cos(3 * a), 88 + 13 * math.cos(a)), 0.07))
    def paint(p, n, kind, edge):
        x, y, z = p.T; ang = np.arctan2(x, y - 16); R = np.maximum(np.hypot(x, y - 16), 1); u, v = ang * 3.2, z / 1.9; row = np.floor(v); du, dv = (u + 0.5 * (row % 2)) % 1 - 0.5, v % 1; sc = np.hypot(du * 1.1, dv - 0.1); edge_ = smooth(0.42, 0.62, sc)
        c = mix(np.broadcast_to(A(118, 190, 232), p.shape), (228, 248, 255), np.clip(0.42 + 0.3 * n[:, 1] + 0.12 * noise3(p, 5, 3), 0, 1)); c = mix(c, (52, 116, 180), 0.62 * edge_ * (z > -31)); belly = smooth(0.35, 0.8, -np.cos(ang)) * (z > -31); plate = 0.5 + 0.5 * np.cos(z * 2.4); c = mix(c, A(206, 232, 246), belly * 0.9); c = mix(c, (120, 172, 208), belly * 0.55 * smooth(0.75, 1, plate))
        maw = (y > 11.8) & (y < 15.4) & (z < -34) & (np.abs(x) < 3) & (n[:, 1] * np.where(y > 13.6, -1, 1) > 0.2) & (kind == 0); c[maw] = (60, 96, 160)
        h = mix(np.broadcast_to(A(226, 246, 255), p.shape), (132, 196, 238), np.clip(0.3 + 0.4 * noise3(p, 3, 9), 0, 1)); c = np.where((kind == 1)[:, None], h, c); g = np.zeros_like(c); g[kind == 2] = (150, 240, 255); c[kind == 2] = (230, 252, 255); fres = 0.12 * np.clip(1 - np.abs(n[:, 2]), 0, 1); g[kind != 2] = (c * fres[:, None])[kind != 2]; return c, g
    return f, paint, (-16, 0, -56), (16, 37, 104), 0.42, 8200, 2048

def textures(t):
    os.makedirs(t + "entity", exist_ok=True); os.makedirs(t + "particle", exist_ok=True); H, W = 512, 256; y, x = np.mgrid[0:H, 0:W] / A(H, W)[:, None, None]; r = np.random.default_rng(4)
    v = 0.5 + 0.0 * x
    for k in range(5): facet = (np.floor(x / 0.18 * 1.0 + 0.0) * 0.37 + k * 0.21) % 1; v = v + 0.05 * np.sin(6.3 * facet + 5 * y)
    crack = np.zeros((H, W), np.uint8)
    for _ in range(26):
        p = A(r.uniform(0, W), r.uniform(0, H)); a = r.uniform(0, 6.3)
        for _ in range(int(r.integers(3, 8))): q = p + 22 * A(math.cos(a), math.sin(a) * 1.6); cv2.line(crack, tuple(int(k) for k in p * 16), tuple(int(k) for k in q * 16), int(r.integers(120, 255)), 1, cv2.LINE_AA, 4); p = q; a += r.normal() * 0.6
    cr = cv2.GaussianBlur(crack, (0, 0), 0.8) / 255.0; fog = cv2.GaussianBlur(r.normal(0, 1, (H, W)), (0, 0), 14); fog /= fog.std(); g = 1 - y
    c = A(96, 178, 232) + (A(238, 252, 255) - A(96, 178, 232)) * np.clip(0.30 + 0.62 * g ** 1.4 + 0.10 * fog + 0.7 * (v - 0.5) + 0.8 * cr, 0, 1)[..., None]; al = np.clip(0.93 - 0.30 * g + 0.10 * fog + 0.4 * cr, 0.45, 1)
    cv2.imwrite(t + "entity/ice.png", np.dstack([c[..., ::-1], al * 255]).clip(0, 255).astype(np.uint8))
    S = 1024; yy, xx = (np.mgrid[0:S, 0:S] + 0.5) / S * 2 - 1; R = np.hypot(xx, yy); th = np.arctan2(yy, xx)                       # frost over the ground
    d = Draw(S, S, S / 200)
    r = np.random.default_rng(11); c_ = d.c; c_.translate(100, 100)
    def fern(L, w, depth):
        d.path(f"M 0 0 L {L} 0").pen((255, 255, 255, 0.95), w)
        if depth:
            n = max(3, int(L / 6))
            for i in range(1, n):
                for m in (1, -1): c_.save(); c_.translate(L * i / n, 0); c_.rotate(m * 1.047); fern(L * 0.42 * (1 - 0.72 * i / n), w * 0.62, depth - 1); c_.restore()
    for i in range(150):                                                             # many small ferns, the way frost grows on glass
        q, a, L = 92 * r.random() ** 0.55, r.random() * 7, r.uniform(9, 24); c_.save(); c_.translate(q * math.cos(a), q * math.sin(a)); c_.rotate(r.random() * 7)
        for k in range(3): c_.save(); c_.rotate(k * 2.094); fern(L, 0.42, 1); c_.restore()
        c_.restore()
    frost = cv2.resize(d.rgba()[..., 3], (S, S), interpolation=cv2.INTER_AREA); fog = [cv2.GaussianBlur(r.normal(0, 1, (S, S)), (0, 0), k) for k in (60, 18, 5)]; n2 = sum(f / f.std() * w for f, w in zip(fog, (0.6, 0.45, 0.25)))
    soft = cv2.GaussianBlur(frost.astype(np.float32), (0, 0), 9); edge = np.clip((1 - R + 0.055 * n2 - 0.05) / 0.16, 0, 1); al = np.clip(0.60 + 0.10 * n2 + 0.22 * soft + 0.22 * frost, 0, 0.94) * edge ** 1.3; c = A(150, 200, 232) + (A(248, 253, 255) - A(150, 200, 232)) * np.clip(0.36 + 0.17 * n2 + 0.42 * soft + 0.30 * frost, 0, 1)[..., None]
    cv2.imwrite(t + "entity/frost.png", np.dstack([c[..., ::-1], al * 255]).clip(0, 255).astype(np.uint8))
    yy, xx = np.mgrid[0:128, 0:512]; u, v = (xx + 0.5) / 256 - 1, (yy + 0.5) / 128; lines = cv2.GaussianBlur(np.random.default_rng(4).normal(0, 1, (1, 512)).repeat(128, 0), (0, 0), 5)   # a slash: bright front edge, trailing off behind
    a = np.clip(np.clip(v / 0.035, 0, 1) * ((1 - v) ** 1.5 * (0.80 + 1.1 * lines / np.abs(lines).max() * v) + 0.45 * np.exp(-(v / 0.09) ** 2)), 0, 1) * np.clip((1 - np.abs(u)) / 0.12, 0, 1) ** 0.7; q = np.abs((np.mgrid[0:64, 0:8][0] + 0.5) / 32 - 1); cv2.imwrite(t + "entity/beam.png", np.dstack([np.full((64, 8, 3), 255.0), 255 * np.clip(np.exp(-(q / 0.42) ** 2) * 1.1, 0, 1) * np.clip((1 - q) / 0.2, 0, 1)]).astype(np.uint8)); cv2.imwrite(t + "entity/slash.png", np.dstack([np.full((128, 512, 3), 255.0), a * 255]).astype(np.uint8))
    S = 64; yy, xx = (np.mgrid[0:S, 0:S] + 0.5) / S * 2 - 1; R = np.hypot(xx, yy); save = lambda n, c, a: cv2.imwrite(t + f"particle/{n}.png", np.dstack([np.repeat((np.clip(c, 0, 1) * 255)[..., None], 3, 2), np.clip(a, 0, 1) * 255]).astype(np.uint8))
    save("glow", 0.8 + 0.35 * np.exp(-(R / 0.35) ** 2), np.clip(np.exp(-(R / 0.46) ** 2) * 1.05 - 0.02, 0, 1) * np.clip((1 - R) / 0.15, 0, 1))
    u = (yy + 0.9) / 1.75; half = 0.62 * np.sin(np.clip(u, 0, 1) * math.pi) ** 0.75 * (0.55 + 0.5 * u); notch = 0.24 * np.exp(-(xx / 0.13) ** 2); a = np.clip((half - np.abs(xx)) / 0.05, 0, 1) * np.clip((1 - notch - u) / 0.04, 0, 1) * (u > 0); vein = 0.06 * np.exp(-(xx / 0.03) ** 2) + 0.04 * np.exp(-((np.abs(xx) - 0.3 * u) / 0.03) ** 2); save("petal", 0.78 + 0.22 * u - vein + 0.05 * xx, a)
    d = Draw(S * 4, S * 4, S * 4 / 2.1); d.c.translate(1.05, 1.05)
    for i in range(6):
        d.c.save(); d.c.rotate(i * math.pi / 3); d.path("M 0 0 L 0.94 0").pen((255, 255, 255), 0.1)
        for x0, l in ((0.38, 0.3), (0.62, 0.24)): d.path(f"M {x0+l*0.6} {l} L {x0} 0 L {x0+l*0.6} {-l}").pen((255, 255, 255), 0.075)
        d.c.restore()
    al = cv2.resize(d.rgba()[..., 3], (S, S), interpolation=cv2.INTER_AREA); save("flake", 0 * al + 1, al)

if __name__ == "__main__":
    import sculpt; out = sys.argv[1] + "/assets/ssbleach/"; os.makedirs(out + "meshes", exist_ok=True); textures(out + "textures/")
    for n, make in (("ice_pillar", pillar), ("ice_case", case), ("ice_flower", flower), ("ice_wings", wings)):
        c = make(); c.save(out, n); q = 4 * np.arange(len(c.P) // 4)
        img = cv2.cvtColor(cv2.imread(out + "textures/entity/ice.png"), cv2.COLOR_BGR2RGB); img = cv2.resize(img, (512, 512)); sculpt.preview((np.array(c.P), np.array(c.N), np.array(c.T), np.array(c.F), img, np.zeros_like(img)), f"/tmp/{n}_35.png", 200 if n == "ice_wings" else 35)
    if "quick" not in sys.argv: f, paint, *rest = dragon(); data = sculpt.build(f, paint, *rest, out, "ice_dragon"); [sculpt.preview(data, f"/tmp/ice_dragon_{y}.png", y, 700) for y in (55, 20)]
