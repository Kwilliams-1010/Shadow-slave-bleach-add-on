"""Weapons, sculpted: ground edges, grooves you could catch a nail in, forged flats, wrapped grips. They stand up the y axis with the fist at 0, the edge towards +x.
python3 tools/weapons.py [names] writes tools/forged/, which gen_assets.py puts into the add-on. All original designs."""
import math, sys
import numpy as np, cv2
from scipy.ndimage import map_coordinates
from sculpt import A, ball, cone, rotation, unit, noise3, smooth, mix, preview, build as sculpt
from court import Dressed
STEEL, IRON, GOLD, CORD, WOOD, BONE, HIDE = range(1, 8)
B = "body"; K = 24                                                                              # samples to a unit, for outlines
both = lambda *fs: (lambda p: np.maximum.reduce([f(p) for f in fs])); minus = lambda a, b: (lambda p: np.maximum(a(p), -b(p)))
def curve(P, n=40):
    P = np.array(P, float); t = np.linspace(0, 1, n)[:, None]; m = len(P) - 1; return sum(math.comb(m, i) * (1 - t) ** (m - i) * t ** i * P[i] for i in range(m + 1))
def path(*parts):
    """Points, and lists of points that are curves."""
    out = []
    for q in parts: out += [q] if isinstance(q, tuple) else [tuple(x) for x in curve(q)]
    return out
class Map:
    """A drawing, and how far from its line everything is: more inside, less outside."""
    def __init__(self, polys, lo, hi, line=False, holes=()):
        self.lo = np.array(lo, float); w, h = [int((b - a) * K) + 1 for a, b in zip(lo, hi)]; im = np.zeros((h, w), np.uint8); q = [np.round((np.array(p) - self.lo) * K * 16).astype(np.int32) for p in polys]
        if line: cv2.polylines(im, q, False, 255, 1, shift=4); self.d = -cv2.distanceTransform(255 - im, cv2.DIST_L2, 5) / K
        else:
            for a in q: cv2.fillPoly(im, [a], 255, shift=4)
            for a in holes: cv2.fillPoly(im, [np.round((np.array(a) - self.lo) * K * 16).astype(np.int32)], 0, shift=4)
            self.d = (cv2.distanceTransform(im, cv2.DIST_L2, 5) - cv2.distanceTransform(255 - im, cv2.DIST_L2, 5)) / K
        self.d = cv2.GaussianBlur(self.d.astype(np.float32), (0, 0), 1.6)
    def __call__(self, p): return map_coordinates(self.d, [(p[:, 1] - self.lo[1]) * K, (p[:, 0] - self.lo[0]) * K], order=1, mode="nearest")
class Weapon(Dressed):
    def __init__(self): super().__init__(0.2); self.tidy = False; self.bone(B, None, (0, 0, 0)); self.flesh(B, ball((0, 1, 0), (0.3, 0.3, 0.3))); self.blades = []
    def blade(self, polys, lo, hi, thick, grind, cuts=(), glow=(), what=STEEL, wide=1.5, z=0, groove=0.16, holes=(), tilt=None):
        """Flat stock, ground to an edge all round. cuts: grooves (line, half width). glow: grooves with light in them."""
        d = Map(polys, lo, hi, holes=holes); many = lambda c: c if isinstance(c[0], list) else [c]; G = [(Map(many(c), lo, hi, True), w) for c, w in cuts]; L = [(Map(many(c), lo, hi, True), w) for c, w in glow]
        def half(p, D):
            h = np.clip(D * grind, 0, thick) + 0.045; r = np.clip((D - wide) / 0.25, 0, 1); h = h - 0.07 * np.exp(-((D - wide) / 0.12) ** 2)
            for m, w in G + L: h = h - groove * r * smooth(-w - 0.10, -w + 0.06, m(p))
            return np.maximum(h, 0.03)
        Q = np.concatenate([np.array(q, float) for q in polys]); c, r = (Q.min(0) + Q.max(0)) / 2, (Q.max(0) - Q.min(0)) / 2
        def near(g):                                                                            # only where it is; further off, how far off
            def go(p):
                o = np.sqrt(np.maximum(np.abs(p[:, 0] - c[0]) - r[0], 0) ** 2 + np.maximum(np.abs(p[:, 1] - c[1]) - r[1], 0) ** 2 + np.maximum(np.abs(p[:, 2] - z) - thick, 0) ** 2); m = o < 1.4; out = o * 0.72 + 0.0; out[m] = g(p[m]) if m.any() else 0; return out
            return go
        f = near(lambda p: (lambda D: np.maximum((np.abs(p[:, 2] - z) - half(p, D)) * 0.80, -D * 0.72))(d(p)))
        self.wear(B, f, what); self.blades.append((f, d, wide))
        for m, w in L: self.light(B, near(lambda p, m=m, w=w: np.maximum.reduce([-(m(p) + w) * 0.8, np.abs(p[:, 2] - z) - (half(p, d(p)) + 0.035), 0.4 - d(p)])))
        return d
    def rod(self, P, r, what, **k):
        P = np.array(P, float); R = np.interp(np.linspace(0, 1, len(P)), np.linspace(0, 1, len(r)), r)
        if len(P) < 5:
            for i in range(len(P) - 1): self.wear(B, cone(tuple(P[i]), R[i], tuple(P[i + 1]), R[i + 1]), what)
            return
        C = [cone(tuple(P[i]), R[i], tuple(P[i + 1]), R[i + 1]) for i in range(len(P) - 1)]; c, h = (P.min(0) + P.max(0)) / 2, (P.max(0) - P.min(0)) / 2 + R.max()
        def f(p):
            o = np.linalg.norm(np.maximum(np.abs(p - c) - h, 0), axis=1); m = o < 1.0; out = o + 0.0
            if m.any(): out[m] = np.minimum.reduce([q(p[m]) for q in C])
            return out
        self.wear(B, f, what)
    def ring(self, y, r, h, what, x=0, flat=1.0): self.wear(B, lambda p: np.maximum(np.hypot(p[:, 0] - x, p[:, 2] / flat) - r - 0.10 * np.cos(np.clip((p[:, 1] - y) / h, -1, 1) * 3.14), np.abs(p[:, 1] - y) - h) * 0.9, what)
    def grip(self, y0, y1, r, what=CORD, flat=0.8, x=lambda y: 0 * y, turns=1.55):
        """Cord crossed over itself, with the skin showing between."""
        def f(p):
            y = p[:, 1]; X = p[:, 0] - x(y); a = np.arctan2(p[:, 2] / flat, X); s = y * turns; u, v = np.sin(a + s), np.sin(a - s); w = np.maximum(smooth(0.30, 0.62, np.abs(u)), smooth(0.30, 0.62, np.abs(v))); return np.maximum(np.hypot(X, p[:, 2] / flat) - r + 0.17 * (1 - w) - 0.05 * np.abs(np.sin(s * 9)) * w, np.abs(y - (y0 + y1) / 2) - (y1 - y0) / 2) * 0.62
        self.wear(B, f, what); self.cord = getattr(self, "cord", []) + [(y0, y1, turns, flat, x)]
R = lambda a, b, t: mix(np.broadcast_to(A(*a), (len(t), 3)), b, np.clip(t, 0, 1))
def paint(seed, glow, wrap=((84, 84, 90), (232, 232, 240)), steel=((66, 72, 84), (206, 214, 226)), gold=((78, 78, 84), (255, 255, 255)), under=(255, 255, 255)):
    def paints(f):
        def go(p, n, kind, edge):
            s = f.stuff(p); c = np.zeros_like(p); g = np.zeros_like(p); hard = kind != 2; look = 0.5 + 0.34 * n[:, 1] + 0.24 * n[:, 0]; low = np.clip(1 - f.dist(p + n * 0.34) / 0.34, 0, 1); hair = noise3(p * A(6, 0.35, 6), 1.0, seed + 1, 2); big = noise3(p, 3.0, seed + 2, 3)
            q = hard & (s == STEEL)
            if q.any():
                P = p[q]; D, W = np.full(len(P), 1e9), np.full(len(P), 1.5); best = np.full(len(P), 1e9)
                for b, d, w in f.blades: e = b(P); m = e < best; best[m] = e[m]; D[m] = d(P[m]); W[m] = w
                flat = smooth(W - 0.05, W + 0.12, D); fold = np.sin(noise3(P * A(1.6, 0.42, 1), 1.7, seed + 3, 3) * 9 + P[:, 0] * 2.2); wave = W * 0.62 + 0.20 * noise3(P * A(1, 1, 0), 0.85, seed + 4, 2)
                k = R(*steel, 0.34 + 0.22 * n[q][:, 1] + 0.16 * n[q][:, 0] + 0.10 * fold + 0.06 * hair[q] + 0.10 * big[q])                                       # the forged flat
                hone = R((150, 158, 172), (252, 254, 255), 0.62 + 0.30 * n[q][:, 1] + 0.05 * hair[q]); mist = R((120, 128, 142), (214, 222, 234), 0.5 + 0.3 * n[q][:, 1] + 0.12 * hair[q])
                e = mix(hone, mist, smooth(wave - 0.10, wave + 0.10, D)); k = mix(e, k, flat); k = mix(k, (18, 18, 24), 0.75 * np.exp(-((D - W) / 0.07) ** 2)); k = mix(k, (255, 255, 255), 0.75 * smooth(0.17, 0.03, D)); k = mix(k, (16, 15, 20), 0.70 * low[q] * flat); c[q] = k
            q = hard & (s == IRON); pit = noise3(p[q], 0.42, seed + 6, 2) if q.any() else 0
            if q.any(): k = R((20, 20, 26), (98, 102, 116), 0.16 + 0.42 * look[q] + 0.10 * big[q]); k = k * (1 + 0.16 * pit)[:, None]; k = mix(k, (190, 196, 210), 0.55 * smooth(0.10, 0.45, np.clip(-(f.dist(p[q] - n[q] * 0.16) + 0.16) / 0.16 + 0.35, 0, 1) - 0.1)); c[q] = mix(k, (10, 9, 12), 0.7 * low[q])
            q = hard & (s == GOLD)
            if q.any(): c[q] = mix(R(*gold, 0.10 + 0.86 * look[q] + 0.06 * hair[q]), (26, 24, 28), 0.85 * low[q])
            q = hard & (s == WOOD)
            if q.any(): c[q] = mix(R((30, 17, 13), (112, 70, 44), 0.30 + 0.35 * look[q] + 0.16 * noise3(p[q] * A(5, 0.25, 5), 1.0, seed + 8, 3)), (12, 7, 6), 0.7 * low[q])
            q = hard & (s == HIDE)
            if q.any(): c[q] = mix(R((70, 68, 72), (226, 222, 226), 0.25 + 0.4 * look[q] + 0.12 * noise3(p[q], 0.5, seed + 9, 2)), (22, 20, 24), 0.8 * low[q])
            q = hard & (s == BONE)
            if q.any(): c[q] = mix(R((150, 128, 94), (250, 240, 216), 0.34 + 0.5 * look[q] + 0.10 * big[q]), (52, 34, 22), 0.85 * low[q])
            q = hard & (s == CORD)
            if q.any():
                P = p[q]; w = np.zeros(len(P)); th = np.zeros(len(P))
                for y0, y1, t, fl, x in f.cord: m = (P[:, 1] >= y0 - 0.1) & (P[:, 1] <= y1 + 0.1); a = np.arctan2(P[m, 2] / fl, P[m, 0] - x(P[m, 1])); z = P[m, 1] * t; w[m] = np.maximum(smooth(0.36, 0.60, np.abs(np.sin(a + z))), smooth(0.36, 0.60, np.abs(np.sin(a - z)))); th[m] = np.sin(z * 16 + a * 7)
                c[q] = mix(R(under, tuple(min(255, v + 24) for v in under), 0.5 + 0.8 * noise3(P, 0.16, seed + 10, 1)), R(*wrap, 0.30 + 0.45 * look[q] + 0.12 * th), w); c[q] = mix(c[q], (8, 7, 10), 0.55 * low[q])
            q = kind == 2; c[q] = 255; g[q] = glow; return c, g
        return go
    return paints


def tilted(f, turn, at=(0, 0, 0)):
    T = rotation(turn); c = A(*at); return lambda p: f((p - c) @ T + c)
def hilt(f, y0=-7.4, y1=3.2, r=1.08, cap=IRON, turns=1.55, flat=0.8):
    """A wrapped grip, its collar and its end."""
    f.grip(y0, y1, r, CORD, flat, turns=turns); f.ring(y1 + 0.35, r + 0.12, 0.45, GOLD, flat=flat); f.ring(y0 - 0.35, r + 0.14, 0.55, cap, flat=flat); f.wear(B, ball((0, y0 - 0.95, 0), (r * 1.02, 0.6, r * flat)), cap); f.ring(y0 + 0.22, r + 0.15, 0.15, GOLD, flat=flat)
def haft(f, y0, y1, r=0.85, gy=4.4, rings=(), bow=0.0, tip=IRON):
    """A pole: wood, leather where the hands go, and iron where it would split."""
    P = [(bow * math.sin((y - y0) / (y1 - y0) * 2 * math.pi), y, 0) for y in np.linspace(y0, y1, 26)]; f.rod(P, (r * 0.8, r, r, r * 1.05, r * 1.15), WOOD); Y = [p[1] for p in P]; X_ = [p[0] for p in P]; X = lambda y: np.interp(y, Y, X_)
    f.grip(-gy, gy, r + 0.2, HIDE, 1.0, X, 1.1); [f.ring(y, r + 0.34, 0.32, GOLD, float(X(y))) for y in (-gy - 0.35, gy + 0.35)]
    for y in rings: f.ring(y, r + 0.24, 0.72, IRON, float(X(y))); f.ring(y, r + 0.42, 0.18, GOLD, float(X(y)))
    f.ring(y0 + 0.5, r + 0.12, 0.8, tip, float(X(y0))); f.wear(B, cone((float(X(y0)), y0, 0), r * 0.95, (float(X(y0)), y0 - 4.6, 0), 0.04), tip); return X
def bulb(f, c, r, z=1.0):
    """A stone in a setting, on both faces."""
    for m in (1, -1): f.wear(B, ball((c[0], c[1], z * m * 0.8), (r * 1.7, r * 1.7, 0.5)), GOLD); f.light(B, ball((c[0], c[1], z * m * 0.8 + 0.36 * m), (r, r, 0.36)))
def claws(f, P, what=IRON, w=(0.7, 0.6, 0.4, 0.04), sides=(1, -1)):
    for m in sides: f.rod(curve([(x, y, z * m) for x, y, z in P], 9), w, what)
def links(f, P, n, r=0.66, t=0.24, what=IRON):
    q = curve(P, 60); L = np.concatenate([[0], np.cumsum(np.linalg.norm(np.diff(q, axis=0), axis=1))]); at = lambda s: np.array([np.interp(s, L, q[:, k]) for k in range(3)]); C, D_, U, V = [], [], [], []
    for i in range(n):
        a, b = at(L[-1] * i / n), at(L[-1] * (i + 1) / n); d = unit(b - a); u = unit(np.cross(d, A(0.05, 0.02, 1))); v = np.cross(d, u); u, v = (u, v) if i % 2 else (v, u); C.append((a + b) / 2); D_.append(d); U.append(u); V.append(v)
    h = L[-1] / n * 0.62
    def f_(p):
        out = np.full(len(p), 1e9)
        for c, d, u, v in zip(C, D_, U, V): w = p - c; out = np.minimum(out, np.hypot(np.hypot(np.maximum(np.abs(w @ d) - h + r * 0.35, 0), w @ u) - r, w @ v) - t)
        return out
    f.wear(B, f_, what); return q[-1]
def jag(line, at, h, w=1.2, side=1):
    """Teeth on a line of points, at these places along it (0 to 1)."""
    q = np.array(line, float); L = np.concatenate([[0], np.cumsum(np.linalg.norm(np.diff(q, axis=0), axis=1))]); P = lambda s: np.array([np.interp(s, L, q[:, 0]), np.interp(s, L, q[:, 1])]); out = []; marks = sorted([(L[-1] * a, k) for k, a in enumerate(at)]); used = []
    for s, k in marks: d = unit(P(s + 0.05) - P(s - 0.05)); n = np.array([-d[1], d[0]]) * side; hh = h[k] if isinstance(h, (list, tuple)) else h; used.append((s - w, s + w, [tuple(P(s - w)), tuple(P(s) + n * hh + d * 0.5 * hh), tuple(P(s + w * 0.55))]))
    for i, p in enumerate(q):
        while used and used[0][0] < L[i]: out += used.pop(0)[2]; skip = L[i]
        if not any(abs(L[i] - s) < w for s, _ in marks): out.append(tuple(p))
    return out
def rib(P, Q, n=30): return [((a + c) / 2, (b + d) / 2) for (a, b), (c, d) in zip(curve(P, n), curve(Q, n))]
BLACK = ((14, 14, 20), (92, 94, 110))                                                           # what steel is in a Bankai

def fang_0(g):                                                                                   # a blade that splits into two teeth
    f = Weapon(); hilt(f); s = 1.12 if g else 1.0; back = [(-1.5, 5), (-2.6, 14), (-4.0, 26), (-6.6 * s, 45 * s)]; mid = (0.6, 27.5)
    a = jag(curve(back, 50), (0.10, 0.20, 0.31) if not g else (0.08, 0.17, 0.27, 0.38, 0.50, 0.63), 2.6 if g else 2.0); one = curve([(-6.6 * s, 45 * s), (-3.0, 37), (-0.6, 32), mid], 24); two = curve([mid, (3.0, 31), (4.4, 34), (7.4 * s, 38 * s)], 24); front = curve([(7.4 * s, 38 * s), (6.8, 28), (4.0, 17), (1.6, 5)], 40)
    f.blade([path(*a, *map(tuple, one), *map(tuple, two), *map(tuple, front))], (-12, 3), (12, 54), 0.62, 0.34, cuts=[(curve([(0.2, 8), (0.1, 16), (-0.4, 21), (-1.8, 30)], 24), 0.22)], glow=[(curve([(-0.9, 8), (-1.2, 18), (-2.4, 28), (-4.0, 36.5)], 30), 0.07)], wide=1.25, groove=0.2)
    f.wear(B, lambda p: np.maximum.reduce([np.abs(p[:, 0]) - 1.7, np.abs(p[:, 2]) - 0.82, np.abs(p[:, 1] - 5.3) - 0.9]) - 0.12, GOLD)
    for m in (1, -1): f.rod(curve([(0.6 * m, 4.2, 0), (3.2 * m, 3.8, 0), (4.6 * m, 5.4, 0), (4.6 * m, 9.4 if g else 8.0, 0)], 12), (0.95, 0.9, 0.66, 0.05), IRON); g and f.rod(curve([(1.0 * m, 4.0, 0), (4.2 * m, 2.6, 0), (6.4 * m, 4.0, 0), (7.4 * m, 8.2, 0)], 12), (0.8, 0.8, 0.55, 0.05), IRON)
    bulb(f, (0, 5.3), 0.45, 1.0); return f, (-12, -10, -2.4), (12, 54, 2.4)
def fang_1(g):                                                                                   # a glaive
    f = Weapon(); haft(f, -18, 24, 0.82, rings=(10, 16), bow=0.0); f.ring(23.6, 1.35, 1.9, IRON); f.ring(21.4, 1.5, 0.35, GOLD); f.ring(25.4, 1.5, 0.35, GOLD); t = (-6.0, 51) if g else (-4.6, 48.5)
    back = jag(curve([(-1.5, 25), (-3.4, 32), (-1.6, 40), t], 44), (0.2, 0.42) if not g else (0.14, 0.3, 0.46, 0.62), 2.8 if g else 2.0); front = curve([t, (5.8, 45), (9.6, 37), (6.6, 29.4)], 40); heel = curve([(6.6, 29.4), (5.0, 31.8), (3.0, 29.6), (1.7, 25)], 14)
    f.blade([path(*back, *map(tuple, front), *map(tuple, heel))], (-12, 22), (14, 55), 0.7, 0.34, cuts=[(curve([(0.6, 29.5), (1.2, 35), (0.8, 40), (-1.0, 45)], 24), 0.2)], glow=[(curve([(2.2, 33), (4.2, 37), (2.6, 42), (-1.2, 46.4)], 30), 0.07)], wide=1.5, groove=0.22)
    claws(f, [(-0.4, 23.6, 0.9), (1.4, 26.4, 1.5), (2.4, 29.4, 1.0), (3.2, 32.2, 0.55)], GOLD); claws(f, [(-0.4, 23.6, 0.9), (-1.4, 26.4, 1.4), (-1.4, 29.4, 0.95), (-1.0, 32.0, 0.5)]); bulb(f, (0, 25.6), 0.5, 1.35)
    if g:
        f.blade([path([(-1.0, 23.4), (-6, 22), (-9.4, 25.2), (-10.6, 31)], [(-10.6, 31), (-7.8, 27.4), (-4.4, 27), (-1.0, 27.2)])], (-13, 19), (2, 34), 0.5, 0.34, wide=0.95)
        for x in (-0.7, 0.7): links(f, [(x * 1.6, 20.6, 0), (x * 5, 18, 0.6), (x * 4.4, 13.6, 0)], 5, 0.5, 0.18)
    return f, (-13, -23.5, -2.6), (11, 54, 2.6)
def bloom_0(g):                                                                                  # a war fan: every leaf of it is a knife
    f = Weapon(); hilt(f, -7.4, 1.8, 1.0); n, A0, R1 = (13, 66, 34) if g else (9, 54, 30.5)
    for k in range(n):
        a = -A0 + 2 * A0 * k / (n - 1); r = R1 * (1 - 0.0000 * a * a) * (1.0 if k % 2 == 0 or not g else 0.86); w = 0.34 * R1 * math.radians(2 * A0 / (n - 1)) * 1.75; T = math.radians(a); c, s = math.cos(T), math.sin(T); X = lambda y, x: (y * s + x * c, 3.4 + y * c - x * s)
        leaf_ = path(X(4, -0.7), [X(4, -0.7), X(r * 0.45, -w * 0.8), X(r * 0.80, -w * 1.25), X(r, 0)], [X(r, 0), X(r * 0.80, w * 1.25), X(r * 0.45, w * 0.8), X(4, 0.7)]); f.blade([leaf_], (-R1 - 2, 0), (R1 + 2, R1 + 6), 0.26, 0.30, glow=[(np.array([X(r * 0.42, 0), X(r * 0.83, 0)]).tolist() and [X(r * 0.42, 0), X(r * 0.83, 0)], 0.05)] if k % 2 == 0 else [], wide=0.75, z=0.30 * (-1) ** k, groove=0.1)
        q = [(*X(y, 0), 0.62 * m) for m in (1,) for y in (2.0, r * 0.40)]; [f.wear(B, cone((q[0][0], q[0][1], 0.62 * m), 0.42, (q[1][0], q[1][1], 0.50 * m), 0.16), GOLD if k in (0, n - 1) else IRON) for m in (1, -1)]
    f.wear(B, lambda p: np.maximum(np.hypot(p[:, 0], p[:, 1] - 3.4) - 2.5, np.abs(p[:, 2]) - 1.15) - 0.15, IRON); bulb(f, (0, 3.4), 0.85, 1.4)
    if g: [f.rod(curve([(1.4 * m, 2.6, 0), (6.0 * m, 0.6, 0), (9.6 * m, 2.2, 0), (12.4 * m, 7.0, 0)], 14), (0.85, 0.9, 0.6, 0.04), IRON) for m in (1, -1)]
    return f, (-R1 - 1.5, -10, -2.6), (R1 + 1.5, R1 + 5, 2.6)
def bloom_1(g):                                                                                  # a ring with petals for edges
    f = Weapon(); hilt(f, -7.4, 4.0, 1.0); c = 21.5; n = 10 if g else 8; P = lambda r, a: (r * math.sin(math.radians(a)), c + r * math.cos(math.radians(a))); s = []; R0, R1 = 13.0, (21.5 if g else 19)
    for k in range(n): a = 360 * k / n; w = 360 / n; s += [P(R0 + 0.8, a), *map(tuple, curve([P(R0 + 0.8, a), P(R0 + 3.6, a + w * 0.26), P(R1 - 1, a + w * 0.52), P(R1, a + w * 0.86)], 9)), *map(tuple, curve([P(R1, a + w * 0.86), P(R1 - 3.6, a + w * 0.86), P(R0 + 1.6, a + w * 0.90), P(R0 + 0.8, a + w)], 9))]
    ring_ = lambda r: [P(r, a) for a in range(0, 360, 5)]; f.blade([s], (-24, -3), (24, 46), 0.62, 0.34, glow=[([ring_(R0 - 0.9) + [P(R0 - 0.9, 0)]], 0.07)], wide=1.35, groove=0.2, holes=[ring_(10.4)])
    f.wear(B, lambda p: np.hypot(np.hypot(p[:, 0], p[:, 1] - c) - 10.6, p[:, 2]) - 0.72, IRON); [f.wear(B, ball((*P(10.6, 360 * k / 12 + 15), 0), (0.95, 0.95, 0.95)), GOLD) for k in range(12)]
    for m in (1, -1): f.rod(curve([(0.7 * m, 4.4, 0), (3.4 * m, 5.4, 0), (5.4 * m, 8.4, 0), (4.6 * m, 12.4, 0)], 12), (0.95, 0.85, 0.7, 0.4), IRON); f.wear(B, ball((4.6 * m, 12.4, 0), (1.0, 1.0, 1.0)), GOLD)
    f.wear(B, cone((0, 4.2, 0), 1.0, (0, 11.4, 0), 0.8), IRON); f.ring(7.4, 1.05, 0.3, GOLD)
    if g: f.wear(B, lambda p: np.hypot(np.hypot(p[:, 0], p[:, 1] - c) - 5.4, p[:, 2]) - 0.46, GOLD); [f.wear(B, cone((*P(5.6, a), 0), 0.42, (*P(10.2, a), 0), 0.42), IRON) for a in (0, 120, 240)]; [f.wear(B, cone((*P(5.2, a), 0), 0.5, (*P(0.6, a + 14), 0), 0.03), IRON) for a in range(0, 360, 45)]
    return f, (-23, -10, -2.2), (23, 45, 2.2)
def step_0(g):                                                                                   # hardly there: one long edge, and slivers that keep up with it
    f = Weapon(); hilt(f, -8.2, 3.0, 0.92, turns=1.8); t = (-3.4, 58) if g else (-2.6, 54); f.blade([path([(-0.95, 4.6), (-1.5, 20), (-1.8, 38), t], [t, (0.8, 40), (1.5, 22), (1.05, 4.6)])], (-7, 2), (5, 61), 0.34, 0.36, cuts=[(curve([(-0.2, 8), (-0.4, 22), (-0.8, 36), (-1.4, 46)], 40), 0.10)], glow=[(curve([(0.28, 9), (0.2, 22), (-0.1, 34), (-0.9, 45)], 40), 0.05)], wide=0.72, groove=0.12)
    S = [(2.7, 9, 27, 0.75, 1), (-3.0, 8, 23, 0.7, -1)] + ([(4.6, 13, 34, 0.7, 1), (-5.0, 12, 31, 0.65, -1), (3.4, 32, 47, 0.55, 1), (-4.6, 30, 44, 0.5, -1)] if g else [])
    for x, a, b, w, m in S: L_ = b - a; f.blade([path([(x, a), (x - w * m * -1.3, a + L_ * 0.3), (x + w * m * 1.1, a + L_ * 0.7), (x - 0.4 * m, b)], [(x - 0.4 * m, b), (x - w * m * 0.4, a + L_ * 0.6), (x - w * m * 0.9, a + L_ * 0.3), (x, a)])], (-9, 4), (9, 52), 0.3, 0.42, wide=9)
    for m in (1, -1): f.rod(curve([(0.5 * m, 3.9, 0), (2.2 * m, 3.2, 0), (3.4 * m, 4.8, 0), (2.7 * m if m > 0 else -3.0, 9.6, 0)], 12), (0.72, 0.6, 0.42, 0.22), GOLD); f.rod(curve([(0.6 * m, 4.1, 0), (3.8 * m, 3.8, 0), (6.4 * m, 1.8, 0), (8.2 * m if g else 6.8 * m, -2.4, 0)], 12), (0.7, 0.62, 0.42, 0.03), IRON); g and f.rod(curve([(2.4 * m, 4.0, 0), (6 * m, 5.0, 0), (6.4 * m, 9, 0), ((4.6 if m > 0 else 5.0) * m, 14, 0)], 12), (0.5, 0.5, 0.36, 0.2), GOLD)
    f.wear(B, lambda p: np.maximum.reduce([np.abs(p[:, 0]) - 1.12, np.abs(p[:, 2]) - 0.56, np.abs(p[:, 1] - 5.2) - 1.0]) - 0.1, GOLD); f.rod(curve([(0, -9, 0), (0.2, -11, 0), (1.6, -13, 0), (3.4, -13.2, 0)], 9), (0.7, 0.55, 0.4, 0.03), IRON); return f, (-9.5, -14.5, -1.8), (9.5, 60, 1.8)
def step_1(g):                                                                                   # a scythe
    f = Weapon(); X = haft(f, -19, 29, 0.84, rings=(11, 17), bow=1.5); f.ring(23.8, 1.5, 1.7, IRON, float(X(23.8))); f.ring(21.8, 1.55, 0.32, GOLD, float(X(21.8)))
    top = curve([(-3.4, 24.6), (-4.8, 32), (4, 38.5), (15, 34.6)], 34).tolist() + curve([(15, 34.6), (24, 31.6), (30.5, 23), (32, 9.5)], 34).tolist()[1:]; low = path([(32, 9.5), (26.8, 19.5), (19, 24.6), (10.5, 25.4)], [(10.5, 25.4), (6, 25.6), (2.6, 25.2), (1.4, 22.8)])
    f.blade([path(*map(tuple, jag(top, (0.30, 0.42, 0.54, 0.66) if not g else (0.24, 0.33, 0.42, 0.51, 0.60, 0.69, 0.78), [2.2, 2.0, 1.7, 1.4] if not g else [3.6, 3.4, 3.1, 2.8, 2.4, 2.0, 1.5])), *low)], (-10, 5), (36, 46), 0.62, 0.30, cuts=[(curve([(3, 30.6), (14, 33), (25, 26), (28.4, 18)], 40), 0.18)], glow=[(curve([(5, 28.6), (13.5, 29.8), (21, 26.2), (26, 20)], 40), 0.08)], wide=1.75, groove=0.22)
    f.blade([path((-1.2, 28.6), [(-1.2, 28.6), (-6.5, 30.5), (-10.6, 34.8), (-12.6, 40.5)], [(-12.6, 40.5), (-8.6, 35.8), (-5, 33.6), (0.6, 33.0)])], (-15, 25), (4, 43), 0.6, 0.36, wide=1.05)
    claws(f, [(-0.6, 24.6, 0.9), (1.2, 26.8, 1.75), (5.2, 28.4, 1.25), (6.8, 28.3, 0.5)]); claws(f, [(-0.6, 24.6, 0.9), (1.2, 30.2, 1.75), (4.4, 31.8, 1.25), (6.0, 31.8, 0.5)], GOLD); claws(f, [(-0.6, 24.6, 0.9), (0.6, 24.8, 1.75), (3.2, 26.2, 1.25), (4.4, 26.1, 0.5)]); bulb(f, (0.2, 28.4), 0.62, 1.35)
    if g: f.blade([path([(0.8, 14), (6, 17.6), (14, 16.4), (18.5, 7.5)], [(18.5, 7.5), (12.6, 12.4), (6, 12.6), (0.8, 10.4)])], (-1, 4), (21, 20), 0.5, 0.32, wide=1.0); links(f, [(-1.2, 21, 0), (-6, 18.6, 0.8), (-6.4, 13, 0)], 6, 0.6, 0.22)
    return f, (-14, -24.5, -2.8), (34, 44, 2.8)
def ward_0(g):                                                                                   # a door with a handle
    f = Weapon(); hilt(f, -8.4, 5.2, 1.2, turns=1.2, flat=0.86); W = 8.6 if g else 7.4; hole = path([(-1.9, 13), (-1.9, 29), (0, 32.6)][0], (-1.9, 28.6), (0, 32.4), (1.9, 28.6), (1.9, 13), (0, 11.4)); side = lambda m: [(m * 2.0, 6.0), (m * W * 0.86, 7.4), (m * W, 11.0), (m * (W - 1.0), 12.4), (m * W, 13.8), *[tuple(q) for q in curve([(m * W, 13.8), (m * (W + 0.7), 22), (m * W, 30), (m * (W - 1.6), 35)], 16)]]
    out = side(-1) + [(0, 47 if not g else 50)] + side(1)[::-1]; f.blade([out], (-13, 3), (13, 54), 1.0, 0.44, glow=[([[(m * 4.0, 14.5), (m * 4.2, 28), (m * 3.0, 33.4), (0, 38.6)] for m in (1, -1)], 0.08)], cuts=[([[(m * 5.6, 12), (m * 5.8, 30), (m * 4.6, 35)] for m in (1, -1)], 0.14)], wide=1.7, groove=0.3, holes=[hole])
    rim = Map([hole], (-13, 3), (13, 54)); f.wear(B, lambda p: np.maximum(np.abs(rim(p)) - 0.42, np.abs(p[:, 2]) - 1.28), GOLD); f.wear(B, lambda p: np.maximum.reduce([np.abs(p[:, 0]) - 3.6 - 0.25 * (p[:, 1] - 5), np.abs(p[:, 2]) - 1.25, np.abs(p[:, 1] - 6.4) - 1.1]) - 0.12, IRON)
    for m in (1, -1): [f.wear(B, ball((m * (W - 1.7), y, 0.82 * s), (0.62, 0.62, 0.5)), GOLD) for y in (17, 21, 25, 29) for s in (1, -1)]
    if g:                                                                                        # two more doors behind that one
        for m in (1, -1): f.blade([[(m * 6.4, 5.6), (m * 11.8, 9.6), (m * 12.6, 24), (m * 9.0, 37), (m * 7.0, 20)]], (-14, 3), (14, 40), 0.42, 0.36, wide=1.1, z=-0.0); [f.rod([(m * 6.0, y, 0), (m * 10.4, y + 1.4, 0)], (0.62, 0.5), IRON) for y in (11, 19, 27)]
    return f, (-13.6, -11, -2.4), (13.6, 52, 2.4)
def ward_1(g):                                                                                   # a mace
    f = Weapon(); haft(f, -14, 22, 0.86, rings=(9.5, 14.5)); c = 27.5; n = 8 if g else 6; H_ = 9.0 if g else 7.6
    def flange(p, k):
        a = 2 * math.pi * k / n; r = p[:, 0] * math.cos(a) + p[:, 2] * math.sin(a); t = -p[:, 0] * math.sin(a) + p[:, 2] * math.cos(a); y = p[:, 1] - c; out = 3.0 + 4.4 * np.clip(1 - (np.abs(y) / H_) ** 1.7, 0, 1) + (1.3 if g else 0.9) * np.clip(1 - np.abs(np.abs(y) - H_ * 0.42) / 1.5, 0, 1); d = np.minimum((out - r) * 0.8, H_ - np.abs(y)); return np.maximum.reduce([np.abs(t) - np.clip(d * 0.34, 0.03, 0.62), -d, 0.5 - r]) * 0.8
    f.blades.append((lambda p: np.minimum.reduce([flange(p, k) for k in range(n)]), lambda p: np.clip(np.max([np.minimum((3.0 + 4.4 * np.clip(1 - (np.abs(p[:, 1] - c) / H_) ** 1.7, 0, 1) - (p[:, 0] * math.cos(2 * math.pi * k / n) + p[:, 2] * math.sin(2 * math.pi * k / n))) * 0.8, H_ - np.abs(p[:, 1] - c)) - 20 * (np.abs(-p[:, 0] * math.sin(2 * math.pi * k / n) + p[:, 2] * math.cos(2 * math.pi * k / n)) > 0.9) for k in range(n)], 0), 0, 9), 1.2)); f.wear(B, f.blades[-1][0], STEEL)
    f.wear(B, ball((0, c, 0), (3.1, H_ * 0.86, 3.1)), IRON); f.light(B, lambda p: np.maximum(ball((0, c, 0), (3.2, H_ * 0.88, 3.2))(p), np.abs(np.sin((p[:, 1] - c) * 1.1)) * 0.6 - 0.20)); [f.ring(y, 2.0, 0.6, GOLD) for y in (c - H_ - 0.2, c + H_ + 0.2)]; f.ring(c - H_ - 1.4, 1.7, 0.9, IRON); f.wear(B, cone((0, c + H_, 0), 1.7, (0, c + H_ + (9 if g else 6.4), 0), 0.04), IRON)
    if g: [f.wear(B, cone((math.cos(a) * 1.4, c + H_ + 0.4, math.sin(a) * 1.4), 0.6, (math.cos(a) * 4.8, c + H_ + 4.6, math.sin(a) * 4.8), 0.03), IRON) for a in np.arange(6) * 1.047]
    return f, (-9, -19.5, -9), (9, 47, 9)
def lash_0(g):                                                                                   # a hooked blade on a short haft, with a chain and a weight
    f = Weapon(); haft(f, -11, 17, 0.84, rings=(9,), tip=IRON); f.ring(17.6, 1.4, 1.5, IRON); f.ring(15.8, 1.5, 0.3, GOLD); f.ring(19.2, 1.5, 0.3, GOLD); L = 1.22 if g else 1
    top = jag(curve([(-1.6, 17.4), (1, 24), (12 * L, 27 * L), (19 * L, 14.5)], 44), (0.30, 0.45) if not g else (0.22, 0.34, 0.46, 0.58), 2.0 if not g else 2.8); f.blade([path(*map(tuple, top), [(19 * L, 14.5), (12.6 * L, 20.4), (7, 20.6), (1.4, 16.8)])], (-4, 11), (26, 38), 0.55, 0.34, glow=[(curve([(2.6, 21), (8, 24 * L ** 0.5), (13 * L, 22.4), (16 * L, 18.4)], 30), 0.07)], wide=1.15, groove=0.18)
    f.blade([path([(-0.8, 20), (-4.6, 21), (-7.6, 24.4), (-8.6, 29)], [(-8.6, 29), (-5.4, 25.6), (-3, 24.6), (0.6, 24)])], (-11, 17), (3, 31), 0.5, 0.36, wide=0.9); bulb(f, (0, 20.4), 0.5, 1.1); g and f.blade([path([(0.6, 10.4), (5, 12.4), (10, 11), (12.4, 4.6)], [(12.4, 4.6), (8.4, 8), (4, 8.2), (0.6, 7)])], (-1, 2), (15, 15), 0.42, 0.34, wide=0.85)
    e = links(f, [(0, -15.6, 0), (-7, -20, 0.5), (-13, -12, -0.5), (-9.4, -1, 0)], 15 if not g else 16, 0.66, 0.23); f.wear(B, ball(tuple(e + A(0.6, 1.4, 0)), (1.7, 2.1, 1.7)), IRON); [f.wear(B, cone(tuple(e + A(0.6, 1.4, 0)), 0.85, tuple(e + A(0.6, 1.4, 0) + unit(A(*v)) * (3.7 if g else 2.9)), 0.03), GOLD if k < 2 else IRON) for k, v in enumerate(((1, 0.2, 0), (-1, 0.2, 0), (0.3, 1, 0), (0, 0.2, 1), (0, 0.2, -1), (0.6, 0.8, 0.6), (-0.6, 0.8, -0.6))[:7 if g else 5])]
    return f, (-15.5, -20, -3.8), (25.5, 34, 3.8)
def lash_1(g):                                                                                   # a blade that comes apart in links, lying in a curve
    f = Weapon(); hilt(f); n = 11 if g else 10; Q = curve([(0, 4.6, 0), (-6.5, 18, 0), (7.5, 32, 0), (-2.0, 53, 0)], 300); L = np.concatenate([[0], np.cumsum(np.linalg.norm(np.diff(Q, axis=0), axis=1))]); at = lambda s: np.array([np.interp(s, L, Q[:, k]) for k in range(2)]); f.rod(Q[::14], (0.34, 0.3, 0.2), IRON); polys, G = [], []
    for k in range(n):
        a, b = at(L[-1] * (k + 0.08) / n), at(L[-1] * (k + 1.0) / n); d = unit(b - a); s = np.array([d[1], -d[0]]); l = np.linalg.norm(b - a); w = (2.5 - 0.125 * k) * (1.12 if g else 1); c = lambda u, v: tuple(a + d * u * l + s * v * w); polys.append([c(0.10, 0), c(-0.02, -0.72), c(0.50, -0.9), *([c(0.56, -1.75)] if g else []), c(0.74, -0.70), c(1.16, 0.05), c(0.76, 0.92), *([c(0.52, 1.9)] if g else []), c(0.40, 1.02), c(-0.06, 0.82)]); G.append([c(0.34, 0), c(0.86, 0.03)])
    for h in (0, 1): f.blade([p for i, p in enumerate(polys) if i % 2 == h], (-11, 2), (11, 57), 0.46, 0.34, glow=[([q for i, q in enumerate(G) if i % 2 == h], 0.07)], wide=0.8, groove=0.16, z=0.10 * (1 if h else -1))
    [f.wear(B, ball((*at(L[-1] * k / n), 0), (0.62, 0.62, 0.72)), GOLD) for k in range(1, n)]
    for m in (1, -1): f.rod(curve([(0.6 * m, 4.1, 0), (3.0 * m, 3.4, 0), (4.4 * m, 5.4, 0), (3.2 * m, 8.6, 0)], 12), (0.9, 0.8, 0.55, 0.04), IRON); g and f.rod(curve([(0.6 * m, 4.0, 0), (4.6 * m, 2.6, 0), (7.4 * m, 4.6, 0), (7.6 * m, 9.6, 0)], 12), (0.75, 0.7, 0.5, 0.04), IRON)
    bulb(f, (0, 4.6), 0.5, 1.2); return f, (-10, -10, -2), (10, 56, 2)
def swarm_0(g):                                                                                  # a spray of needles in one fist
    f = Weapon(); hilt(f, -7.6, 2.8, 1.12, turns=1.3); S = ((-30, 28), (-15, 37), (0, 43), (15, 37), (30, 28)) if not g else ((-48, 24), (-36, 32), (-24, 39), (-12, 45), (0, 50), (12, 45), (24, 39), (36, 32), (48, 24)); polys = []; G = []
    for a, r in S: T = math.radians(a); c, s = math.cos(T), math.sin(T); X = lambda y, x: (y * s + x * c, 4.4 + y * c - x * s); polys.append([X(2.4, -0.62), X(r * 0.30, -1.0), X(r * 0.34, -1.75), X(r * 0.40, -1.05), X(r, 0), X(r * 0.40, 1.05), X(r * 0.34, 1.75), X(r * 0.30, 1.0), X(2.4, 0.62)]); G.append([X(r * 0.30, 0), X(r * 0.78, 0)])
    for h in (0, 1): f.blade([p for i, p in enumerate(polys) if i % 2 == h], (-34, 2), (34, 57), 0.5, 0.44, glow=[([q for i, q in enumerate(G) if i % 2 == h], 0.055)], wide=0.62, groove=0.14, z=0.12 * (-1) ** h)
    f.wear(B, lambda p: np.maximum(np.hypot(p[:, 0] / (4.3 if g else 3.5), (p[:, 1] - 5.0) / 2.3) - 1, (np.abs(p[:, 2]) - 1.05) / 2) * 1.8 - 0.1, IRON); [f.wear(B, cone((0.5 * math.sin(math.radians(a)), 5.0, 0), 1.05, (6.4 * math.sin(math.radians(a)), 4.4 + 6.4 * math.cos(math.radians(a)), 0), 0.86), GOLD) for a, _ in S]; bulb(f, (0, 4.8), 0.75, 1.3)
    return f, (-38 if g else -21, -10, -2.2), (38 if g else 21, 56, 2.2)
def swarm_1(g):                                                                                  # a hilt whose blade is a flock of splinters, holding a sword's shape
    f = Weapon(); hilt(f); q = np.random.default_rng(5); polys = [[], [], []]; rows = 17 if g else 15; top = 53 if g else 49
    for i in range(rows):
        y = 8.6 + (top - 10.5) * i / (rows - 1); half = 3.6 * (1.25 if g else 1) * min(1, (top + 1 - y) / 13) ** 0.8; bend = -0.0030 * max(0, y - 10) ** 2
        for j in (-1, 0, 1):
            if j and half < 1.0: continue
            u, v = y + (1.6 if j == 0 else 0) + q.uniform(-0.4, 0.4), bend + j * half * 0.72; l, w = q.uniform(2.6, 3.8) * (1.15 if g else 1), q.uniform(0.95, 1.35); t = math.radians(j * 15 + q.uniform(-9, 9)); c, s = math.cos(t), math.sin(t); X = lambda a, b: (v + a * s + b * c, u + a * c - b * s); polys[(i + j) % 3].append([X(-1.0, 0), X(0.3, -w), X(l, 0.1), X(0.2, w)])
        if g and i % 3 == 1: [polys[(i + 1) % 3].append([(bend + m * (half + 1.6), y), (bend + m * (half + 3.4), y + 2.0), (bend + m * (half + 4.4), y + 6.2), (bend + m * (half + 2.0), y + 2.6)]) for m in (1, -1)]
    [f.blade([p for p in P], (-13, 4), (13, 60), 0.36, 0.40, wide=9, z=z) for P, z in zip(polys, (-0.42, 0, 0.42))]; core = curve([(0, 6, 0), (0, 20, 0), (-1.2, 34, 0), (-4.6 if g else -3.6, top - 4, 0)], 14); f.rod(core, (0.34, 0.26, 0.05), IRON); f.light(B, lambda p, C=curve([(0, 7, 0), (0, 20, 0), (-1.2, 34, 0), (-3.2, top - 7, 0)], 12): np.minimum.reduce([cone(tuple(a), 0.40, tuple(b), 0.40)(p) for a, b in zip(C[:-1], C[1:])]))
    for m in (1, -1): f.rod(curve([(0.4 * m, 4.0, 0), (4.2 * m, 3.4, 0), (5.2 * m, 6.4, 0), (3.6 * m, 9.6, 0)], 12), (0.95, 0.85, 0.62, 0.05), IRON); f.rod(curve([(0.4 * m, 4.0, 0), (3.6 * m, 4.0, 0), (6.2 * m, 2.6, 0), (7.2 * m, -0.6, 0)], 12), (0.8, 0.66, 0.42, 0.04), GOLD)
    bulb(f, (0, 4.6), 0.62, 1.25); return f, (-12, -10, -2), (12, 58, 2)
def twin(g, L, short):                                                                          # one of a pair: broad and curved, a notch near the point, rings through its back
    f = Weapon(); hilt(f, -7.8, 3.4, 1.05); k = L / 48; w = 1.0 if short else 1.12; m = -1 if short else 1
    back = curve([(-1.5 * w * m, 6.2), (-2.3 * w * m, 20 * k), (-1.0 * w * m, 36 * k), ((3.2 if g else 2.4) * m, L)], 44); belly = curve([((4.2 if g else 3.2) * m, L - 1.5), (5.4 * w * m, 41 * k), (3.7 * w * m, 24 * k), (1.7 * w * m, 6.2)], 30); tip = [((6.4 if g else 5.0) * m, L + (3.6 if g else 2.2))]
    f.blade([path(*map(tuple, jag(back, (0.24, 0.40, 0.56, 0.72) if g else (0.62,), 2.7 if g else 1.7, side=m)), tip, list(map(tuple, belly)))], (-13, 3), (13, L + 7), 0.50, 0.38, cuts=[(curve([(0.1 * m, 9), (0.0, 20 * k), (0.9 * m, 33 * k), (2.6 * m, 42 * k)], 30), 0.15)], glow=[([[(1.55 * w * m, y0 * k), (1.75 * w * m, (y0 + 3.0) * k)] for y0 in (11, 16, 21, 26, 31)], 0.06)], wide=1.05, groove=0.17)
    for y0 in ((15, 24, 33) if not short else (15, 25)): a = np.array([np.interp(y0 * k, back[:, 1], back[:, 0]), y0 * k]); f.wear(B, lambda p, a=a: np.hypot(np.hypot(p[:, 0] - a[0] + 0.5 * m, p[:, 1] - a[1]) - 1.05, p[:, 2]) - 0.24, GOLD)
    for q in (1, -1): f.rod(curve([(0.4 * q, 4.2, 0), (3.2 * q, 3.8, 0), (4.6 * q, (6.2 if q == m else 1.6), 0), (3.8 * q, (8.6 if q == m else -1.2), 0)], 12), (1.0, 0.9, 0.62, 0.05), IRON)
    e = links(f, [(0, -8.8, 0), (-2.4 * m, -11.4, 0.3), (-1.8 * m, -14.6, 0)], 4, 0.6, 0.2); f.wear(B, cone(tuple(e), 0.35, tuple(e + A(0, -3.6, 0)), 1.0), CORD); g and f.blade([path([(1.0 * m, 3.2), (4.8 * m, 0), (5.6 * m, -6), (3.6 * m, -12)], [(3.6 * m, -12), (7.2 * m, -6), (6.8 * m, 1), (3.4 * m, 4.6)])], (-9, -14), (9, 6), 0.4, 0.36, wide=0.8)
    bulb(f, (0, 4.8), 0.66, 1.2); return f, (-12, -20, -2), (12, L + 7, 2)
def echo_0(g): return twin(g, 50 if g else 47, False)                                            # two swords that were always one: the long one
def mate(g): return twin(g, 38 if g else 35, True)                                               # and the short one, for the other hand
def echo_1(g):                                                                                   # a blade at each end, one the other's reflection
    f = Weapon(); f.grip(-7.4, 7.4, 1.05, turns=1.3); [f.ring(y, 1.25, 0.5, GOLD, flat=0.85) for y in (-7.8, 7.8)]
    for m in (1, -1):
        L = 40 if (m == 1 or g) else 27; t = (6.4 * m * (L / 40), (9 + L) * m); back = jag(curve([(-1.5 * m, 9.4 * m), (-3.4 * m, (9 + L * 0.3) * m), (-2.4 * m, (9 + L * 0.65) * m), t], 44), (0.16, 0.30) if not g else (0.12, 0.24, 0.36, 0.48), 2.8 if g else 1.9, side=1); f.blade([path(*map(tuple, back), [t, (3.4 * m, (9 + L * 0.66) * m), (3.0 * m, (9 + L * 0.3) * m), (1.6 * m, 9.4 * m)])], (-12, -56), (12, 56), 0.5, 0.36, cuts=[(curve([(0, 12 * m), (-0.6 * m, (9 + L * 0.35) * m), (0.2 * m, (9 + L * 0.6) * m), (2.8 * m, (9 + L * 0.82) * m)], 30), 0.13)], glow=[(curve([(0.9 * m, 13 * m), (0.8 * m, (9 + L * 0.35) * m), (1.2 * m, (9 + L * 0.55) * m), (3.0 * m, (9 + L * 0.74) * m)], 30), 0.06)], wide=1.0, groove=0.16)
        f.wear(B, lambda p, m=m: np.maximum.reduce([np.abs(p[:, 0]) - 1.9, np.abs(p[:, 2]) - 0.8, np.abs(p[:, 1] - 9.4 * m) - 0.9]) - 0.12, IRON); [f.rod(curve([(0.6 * s, 8.6 * m, 0), (3.6 * s, 8.2 * m, 0), (4.8 * s, 10.4 * m, 0), (4.0 * s, 14.0 * m if not g else 16.4 * m, 0)], 12), (0.85, 0.75, 0.5, 0.04), GOLD) for s in (1, -1)]; bulb(f, (0, 9.4 * m), 0.46, 1.05)
    if g: f.blade([path([(1.2, -9), (7.4, -6), (7.4, 6), (1.2, 9)], [(1.2, 9), (10.6, 8), (10.6, -8), (1.2, -9)])], (-1, -11), (13, 11), 0.42, 0.40, wide=0.8)
    return f, (-12, -51, -1.8), (12, 51, 1.8)
def fall_0(g):                                                                                   # a great hammer
    f = Weapon(); haft(f, -16, 26, 0.95, rings=(12,)); f.ring(18.6, 1.7, 1.5, IRON); f.ring(16.8, 1.8, 0.3, GOLD); c0 = 25.5; k_ = 1.14 if g else 1.0
    def octo(p, h, c): return np.maximum.reduce([np.abs(p[:, 1] - c0) - h, np.abs(p[:, 2]) - h, (np.abs(p[:, 1] - c0) + np.abs(p[:, 2])) * 0.7071 - h * c])
    def slab(x0, x1, h, c, soft=0.25): x0, x1, h = x0 * k_, x1 * k_, h * k_; return lambda p: np.linalg.norm(np.maximum(np.stack([np.abs(p[:, 0] - (x0 + x1) / 2) - (x1 - x0) / 2 + soft, octo(p, h, c) + soft], 1), 0), axis=1) + np.minimum(np.maximum(np.abs(p[:, 0] - (x0 + x1) / 2) - (x1 - x0) / 2, octo(p, h, c)), 0) * 0.6 - soft
    crack = lambda p: np.abs(noise3(p, 4.2, 12, 2)); f.wear(B, lambda p: slab(-8.2, 8.2, 4.4, 1.14)(p) + 0.30 * smooth(0.10, 0.0, crack(p)), IRON)
    for m in (1, -1):
        X = lambda a, b: (a, b) if m == 1 else (-b, -a); f.wear(B, slab(*X(8.0, 9.4), 5.3, 1.10), IRON); f.wear(B, slab(*X(9.2, 11.4), 4.8, 1.10, 0.5), IRON); f.wear(B, slab(*X(7.2, 8.1), 4.95, 1.12), GOLD); f.wear(B, slab(*X(2.7, 3.5), 4.75, 1.14), GOLD)
        for a in range(8): t = a * math.pi / 4 + math.pi / 8; f.wear(B, ball((5.3 * m * k_, c0 + 4.55 * k_ * math.cos(t), 4.55 * k_ * math.sin(t)), (0.55, 0.55, 0.55)), GOLD)
        f.light(B, lambda p, m=m: np.maximum.reduce([slab(-7.0, 7.0, 4.33, 1.137)(p), (crack(p) - 0.052) * 2.4, 3.6 - np.abs(p[:, 0])]))
        if g: [f.wear(B, cone((11.0 * k_ * m, c0 + 3.0 * math.cos(a), 3.0 * math.sin(a)), 1.05, (15.6 * k_ * m, c0 + 3.6 * math.cos(a), 3.6 * math.sin(a)), 0.05), IRON) for a in np.arange(4) * 1.571 + 0.785]; f.wear(B, cone((11.0 * k_ * m, c0, 0), 1.5, (17.4 * k_ * m, c0, 0), 0.05), GOLD)
    for s in (1, -1): f.wear(B, lambda p, s=s: np.maximum(np.hypot(p[:, 0], p[:, 1] - c0) - 2.35, np.abs(p[:, 2] - 4.4 * k_ * s) - 0.42), GOLD); f.light(B, lambda p, s=s: np.maximum(np.minimum(np.abs(np.hypot(p[:, 0], p[:, 1] - c0) - 1.55) - 0.12, np.maximum(np.abs(p[:, 0]) - 0.12, np.abs(p[:, 1] - c0) - 1.0)), np.abs(p[:, 2] - 4.5 * k_ * s) - 0.38))
    f.wear(B, cone((0, c0 + 4.2 * k_, 0), 1.6, (0, c0 + (14 if g else 9.8), 0), 0.05), IRON); f.ring(c0 + 4.7 * k_, 1.85, 0.4, GOLD); w = 20.5 if g else 12.2; return f, (-w, -21.5, -6.8), (w, 41 if g else 37, 6.8)
def fall_1(g):                                                                                   # a cleaver as wide as a door
    f = Weapon(); f.grip(-8.4, 4.0, 1.2, turns=1.1); f.ring(-8.8, 1.35, 0.5, IRON, flat=0.85); f.ring(4.4, 1.5, 0.55, GOLD, flat=0.85); f.wear(B, lambda p: np.hypot(np.hypot(p[:, 0], p[:, 1] + 11.0) - 1.7, p[:, 2]) - 0.42, IRON); f.wear(B, cone((0, -9.2, 0), 0.7, (0, -9.6, 0), 0.62), IRON); t = 5 if g else 0
    edge = curve([(7.4, 39.5 + t), (9.8, 30), (9.2, 22), (7.6, 15.6)], 40).tolist(); edge = [tuple(q) for q in (jag(edge, (0.12, 0.26, 0.40, 0.54, 0.68, 0.82), 2.4, 1.5) if g else edge)]
    out = path((-3.2, 5.6), (-3.9, 9.0), (-3.5, 9.8), (-4.4, 11.2), (-5.0, 37.5 + t), (-2.6, 43.4 + t), (0.6, 41.0 + t), (2.6, 44.6 + t), *edge, (6.4, 15.0), (7.0, 13.6), [(7.0, 13.6), (5.4, 9.6), (3.8, 7.6), (2.8, 5.6)]); chips = [] if g else [[(11, 31.2), (8.0, 29.9), (11, 28.8)], [(11, 23.0), (8.1, 22.1), (11, 21.2)], [(11, 35.0), (7.7, 34.0), (11, 33.2)]]
    hole = [(-1.6 + 1.5 * math.cos(a), 37 + t + 1.5 * math.sin(a)) for a in np.linspace(0, 6.28, 24)]; runes = []; q = np.random.default_rng(3)
    for k in range(9 + (2 if g else 0)): y = 11.6 + 2.35 * k; a, b, c = q.uniform(-0.7, 0.7, 3); runes += [[(-2.0, y), (-2.0 + 0.2 * a, y + 1.6)], [(-2.6, y + 0.8 + 0.4 * b), (-0.6, y + 1.0 + 0.4 * c)], [(-1.0 + 0.2 * b, y + 0.2), (-0.9, y + 1.6)]]
    f.blade([out], (-8, 3), (15, 54), 0.95, 0.42, cuts=[(curve([(1.4, 9.6), (1.9, 20), (1.8, 30), (1.0, 38)], 30), 0.42)], glow=[(runes, 0.08)], wide=2.1, groove=0.30, holes=[hole, *chips])
    for m in (1, -1): [f.wear(B, ball((-0.2, y, 0.95 * m), (0.72, 0.72, 0.42)), GOLD) for y in (7.6, 9.9)]
    f.wear(B, lambda p: np.maximum.reduce([np.abs(p[:, 0] + 0.2) - 3.4 - 0.12 * (p[:, 1] - 5), np.abs(p[:, 2]) - 1.12, np.abs(p[:, 1] - 5.9) - 0.95]) - 0.1, IRON); links(f, [(1.6, -11.6, 0), (4.6, -13.2, 0.4), (5.4, -17, 0), (4.0, -21.5, 0)], 6)
    if g: links(f, [(-1.6, 38.6 + t, 0), (-8, 40 + t, 1.2), (-8.6, 30, 0.8), (-6.4, 21, 0)], 13, 0.7, 0.26); [f.rod(curve([(-4.2, y, 0), (-6.6, y + 0.6, 0), (-8.4, y + 3, 0), (-8.6, y + 6.6, 0)], 9), (0.95, 0.85, 0.55, 0.04), IRON) for y in (9.0, 15.0)]
    return f, (-10.5, -22.5, -2.6), (12.6, 51, 2.6)
def claw(g=False):                                                                               # it goes over the hand, and the rest of it goes through whoever's there
    f = Weapon(); f.grip(-4.4, 4.4, 0.95, turns=1.4); T = rotation((0, 0, 90))                    # the bar lies across: the fist is at 0, the claws go towards +x
    [f.wear(B, ball((0, 5.0 * m, 0), (1.35, 1.0, 1.35)), GOLD) for m in (1, -1)]; [f.rod(curve([(0, 5.2 * m, 0), (3.0, 6.6 * m, 0), (5.8, 6.2 * m, 0), (7.0, 4.0 * m, 0)], 10), (0.85, 0.9, 0.95, 0.9), IRON) for m in (1, -1)]; f.wear(B, lambda p: np.maximum.reduce([np.abs(p[:, 1]) - 6.4, np.abs(p[:, 0] - 7.2) - 1.25, np.abs(p[:, 2]) - 1.3 + 0.03 * p[:, 1] ** 2 * 0.5]) - 0.2, IRON)
    for k, (y, L) in enumerate(((4.6, 27), (0, 32), (-4.6, 27))): b = 0.10 * y; f.blade([path([(7.4, y - 1.3), (16, y - 1.9 + b), (24, y - 1.2 + 3 * b), (7 + L, y + 3.4 + 5 * b)], [(7 + L, y + 3.4 + 5 * b), (24, y + 1.4 + 3 * b), (16, y + 1.6 + b), (7.4, y + 1.3)])], (4, -12), (42, 14), 0.5, 0.40, glow=[(curve([(11, y), (17, y - 0.2 + b), (23, y + 0.1 + 3 * b), (29, y + 1.4 + 4.4 * b)], 20), 0.06)], wide=0.85, groove=0.16); f.wear(B, ball((8.6, y, 0), (1.3, 1.5, 1.5)), GOLD)
    return f, (-2, -9, -2.4), (41, 13, 2.4)
def bow(g=False):                                                                                # bone and steel, and a string that's only there when it's wanted
    f = Weapon(); f.grip(-3.6, 3.6, 0.95, turns=1.4); [f.ring(y, 1.2, 0.45, GOLD, flat=0.9) for y in (-4.0, 4.0)]
    for m in (1, -1): f.blade([path([(-1.1, 4.2 * m), (-1.6, 14 * m), (4.4, 24 * m), (-6.4, 38 * m)], [(-6.4, 38 * m), (0.8, 25 * m), (-5.0, 15 * m), (1.2, 4.2 * m)])], (-12, -41), (8, 41), 0.6, 0.42, glow=[(curve([(0, 8 * m), (-1.6, 15 * m), (2.0, 23 * m), (-3.4, 33 * m)], 30), 0.07)], wide=0.8, groove=0.18); f.rod(curve([(0.6, 6 * m, 0), (4.6, 8 * m, 0), (6.8, 13 * m, 0), (6.4, 20 * m, 0)], 12), (0.85, 0.8, 0.55, 0.04), IRON); f.ring(9.0 * m, 1.5, 0.4, GOLD, flat=0.8); f.wear(B, ball((-6.2, 37.2 * m, 0), (0.7, 0.9, 0.7)), GOLD)
    f.light(B, cone((-6.2, 37, 0), 0.10, (-6.2, -37, 0), 0.10)); bulb(f, (0.2, 6.0), 0.5, 1.0); bulb(f, (0.2, -6.0), 0.5, 1.0); return f, (-10, -40, -2), (8.5, 40, 2)

def ornament(e):                                                                                 # what each element grows where the blade begins
    f = Weapon(); f.soft.clear(); f.flesh(B, ball((0, 0, 0), (0.9, 0.9, 0.9)))
    for m in (1, -1):
        R_ = lambda P, w, what=STEEL, n=12: f.rod(curve([(x * m, y, z) for x, y, z in P], n), w, IRON)
        if e == "flame": [R_(P, w) for P, w in (([(0.4, 0, 0), (5, -1.4, 0.5), (5, 5, -0.6), (10.6, 9, 0)], (0.9, 1.3, 0.8, 0.03)), ([(0.4, 0.6, 0), (5, 3, -0.8), (2.4, 9, 0.6), (6.4, 15, 0)], (0.8, 1.15, 0.7, 0.03)), ([(0.3, -0.4, 0), (4, -3.4, 0.4), (8, -1, 0), (13, 2.6, 0)], (0.7, 0.95, 0.6, 0.03)), ([(0.2, 0.4, 0.6), (2.6, 2, 1.6), (0.8, 6, 0.8), (2.6, 10.6, 0.2)], (0.6, 0.8, 0.5, 0.03)))]
        elif e == "ice":
            for a, L, z in ((8, 13, 0), (34, 11, 0.9), (60, 9, -0.7), (-20, 9, -0.6), (84, 6.5, 0.9)): d = A(math.cos(math.radians(a)) * m, math.sin(math.radians(a)), z * 0.10); u = unit(np.cross(d, A(0, 0, 1))); v = np.cross(d, u); f.wear(B, lambda p, d=d, u=u, v=v, L=L: (lambda t, a_, b_: np.maximum(np.maximum.reduce([np.abs(a_), np.abs(b_), (np.abs(a_) + np.abs(b_)) * 0.72]) - np.clip(np.minimum(0.5 + t * 0.16, (L - t) * 0.42), 0.02, 1.25), np.maximum(-t, t - L)))(p @ d, p @ u, p @ v) * 0.8, IRON)
        elif e == "storm": [f.rod([(x * m, y, z) for x, y, z in P], w, IRON) for P, w in (([(0.4, 0, 0), (3.6, 2.6, 0.3), (3.4, 0.6, 0), (8, 4.4, 0), (7.4, 1.8, 0), (15, 7.6, 0)], (0.9, 0.85, 0.7, 0.6, 0.45, 0.03)), ([(0.2, 0.6, 0), (2.4, 5, -0.3), (3.2, 3.6, 0), (4.6, 9, 0), (5.4, 7.4, 0), (7.6, 14, 0)], (0.8, 0.7, 0.6, 0.5, 0.4, 0.03)))]
        elif e == "wind": [R_([(0.4, 0.4 - k * 0.5, 0.2 * k), (4 + k, 1.4 + 2.2 * (2 - k), 0.3 * k), (9 + k * 0.6, 0.6 + 2.6 * (2 - k), 0), (14.5 - 2.2 * k, -2.6 + 3.6 * (2 - k) * 0.6 - k * 1.6, -0.3)], (0.7, 1.05, 0.8, 0.03)) for k in range(4)]
        elif e == "shadow": [R_(P, w) for P, w in (([(0.4, 0, 0), (7, -2, 0.5), (12, 5, 0), (6, 10.6, -0.4)], (0.9, 1.1, 0.7, 0.03)), ([(0.4, 0.2, 0), (5, 1, -0.6), (7.4, 6, 0), (2.6, 8.6, 0.3)], (0.75, 0.85, 0.5, 0.03)), ([(0.3, -0.4, 0), (4, -4.6, 0), (9.4, -4, 0), (12.4, -8.4, 0)], (0.7, 0.8, 0.5, 0.03)))]
        elif e == "blood":
            R_([(0.4, 0, 0), (6, -2.4, 0.4), (12, 3, 0), (9, 12, 0)], (0.85, 1.0, 0.75, 0.03)); q = curve([(0.4, 0, 0), (6, -2.4, 0.4), (12, 3, 0), (9, 12, 0)], 9); [f.wear(B, cone((q[k][0] * m, q[k][1], q[k][2]), 0.52, ((q[k][0] + o * 1.4 + 0.6) * m, q[k][1] - 2.4 * o + 0.8, z), 0.03), IRON) for k, o, z in ((2, 1, 0.9), (3, 1, -0.9), (4, 1, 0.8), (5, -0.4, -0.6), (6, 1, 0.5), (4, -1, 0))]
        elif e == "stone":
            for x, y, h, t in ((2.2, 1.4, 1.9, 10), (5.2, 0.4, 2.3, -14), (8.0, 2.6, 1.8, 22), (4.0, 4.6, 1.6, 35), (10.4, 0.4, 1.4, 5), (7.2, 5.8, 1.2, -20)): T = rotation((t, t * 2, t)); f.wear(B, lambda p, c=A(x * m, y, 0.2 * (t % 3 - 1)), h=h, T=T: (lambda q: np.maximum.reduce([np.abs(q[:, 0]) - h * 0.8, np.abs(q[:, 1]) - h, np.abs(q[:, 2]) - h * 0.7, np.abs(q).sum(1) * 0.62 - h * 0.95]))((p - c) @ T) * 0.85, IRON)
        elif e == "moon": R_([(0.3, -2.6, 0), (8.4, -3, 0), (12.6, 4, 0), (7.4, 11.6, 0)], (1.5, 1.45, 0.9, 0.03), n=18)
    if e == "moon": f.wear(B, ball((0, 5.4, 0), (1.5, 1.5, 1.5)), IRON)
    f.elemental = True; return f, (-16.5, -10, -3.2), (16.5, 16.5, 3.2)
GUARDS = {"disc": (lambda a: 3.5 + 0 * a, lambda r, a: np.minimum(np.abs(np.abs(np.sin(a)) * r) + 0 * r, np.hypot(r * np.sin(a), np.abs(r * np.cos(a)) - 2.35) - 0.62) if 0 else np.hypot(r * np.sin(a), np.abs(r * np.cos(a)) - 2.3) - 0.62),
 "petal4": (lambda a: 3.0 + 0.75 * np.abs(np.cos(2 * a)), lambda r, a: np.maximum(np.abs(r - 2.1) - 0.45, 0.5 - np.abs(np.sin(2 * a)))), "petal8": (lambda a: 3.3 + 0.45 * np.abs(np.cos(4 * a)), lambda r, a: np.maximum(np.abs(r - 2.35) - 0.42, 0.62 - np.abs(np.sin(4 * a)))),
 "square": (lambda a: 3.1 / (np.abs(np.cos(a)) ** 7 + np.abs(np.sin(a)) ** 7) ** (1 / 7), lambda r, a: np.abs(np.hypot(np.abs(r * np.cos(a)) - 2.25, np.abs(r * np.sin(a)) - 2.25) - 0.0) - 0.55), "spokes": (lambda a: 3.7 + 0 * a, lambda r, a: np.maximum(np.abs(r - 2.4) - 0.62, 0.35 - np.abs(np.sin(5 * a)))),
 "saw": (lambda a: 3.1 + 0.95 * ((a * 8 / (2 * np.pi)) % 1), lambda r, a: np.maximum(np.abs(r - 2.2) - 0.3, 0.45 - np.abs(np.sin(4 * a)))), "cross": (lambda a: 1.9 + 2.9 * np.abs(np.cos(2 * a)) ** 5, lambda r, a: 1 + 0 * r), "star": (lambda a: 2.5 + 2.1 * np.abs(np.cos(3 * a)) ** 3, lambda r, a: np.maximum(np.abs(r - 2.0) - 0.28, 0.62 - np.abs(np.sin(3 * a)))),
 "oval": (lambda a: 1 / np.sqrt((np.cos(a) / 4.5) ** 2 + (np.sin(a) / 2.7) ** 2), lambda r, a: np.hypot((np.abs(r * np.cos(a)) - 2.9) / 1.3, r * np.sin(a)) - 0.6), "wave": (lambda a: 3.5 + 0.4 * np.sin(6 * a), lambda r, a: np.maximum(np.abs(r - 2.35 - 0.4 * np.sin(6 * a)) - 0.24, 0.3 - np.abs(np.sin(3 * a)))),
 "halves": (lambda a: 3.6 + 0.35 * np.sign(np.sin(a)) * 0 - 0.7 * np.exp(-(np.sin(a) / 0.18) ** 2), lambda r, a: np.maximum(np.abs(r - 2.35) - 0.55, 0.45 - np.abs(np.sin(a)))), "thorn": (lambda a: 3.0 + 1.5 * np.clip(np.cos(6 * a), 0, 1) ** 4, lambda r, a: np.maximum(np.abs(r - 2.1) - 0.32, 0.5 - np.abs(np.cos(3 * a)))),
 "eye": (lambda a: 1.6 + 2.9 * np.abs(np.cos(a)) ** 0.8, lambda r, a: np.maximum(np.abs(np.abs(r * np.cos(a)) - 2.9) - 0.5, np.abs(r * np.sin(a)) - 0.22)), "gate": (lambda a: 3.5 / (np.abs(np.cos(a)) ** 4 + np.abs(np.sin(a)) ** 4) ** 0.25, lambda r, a: np.maximum(np.abs(np.abs(r * np.sin(a)) - 2.0) - 0.28, np.abs(r * np.cos(a)) - 1.9)),
 "web": (lambda a: 3.35 + 0.35 * np.cos(8 * a), lambda r, a: np.maximum(np.minimum(np.abs(r - 1.95), np.abs(r - 2.7)) - 0.20, 0.42 - np.abs(np.sin(4 * a)))), "blade": (lambda a: 1.75 + 3.3 * np.clip(np.cos(a), 0, 1) ** 6 + 2.6 * np.clip(-np.cos(a), 0, 1) ** 6, lambda r, a: 1 + 0 * r)}
def guard(n):
    f = Weapon(); f.soft.clear(); f.flesh(B, ball((0, 0, 0), (0.5, 0.2, 0.5))); R, hole = GUARDS[n]
    def g(p): r, a = np.hypot(p[:, 0], p[:, 2]), np.arctan2(p[:, 2], p[:, 0]); d = (R(a) - r) * 0.7; o = hole(r, a); lip = np.maximum(np.exp(-((d - 0.18) / 0.20) ** 2), np.exp(-((o - 0.14) / 0.14) ** 2) * (o > -0.1)); return np.maximum.reduce([-d, np.abs(p[:, 1]) - 0.30 - 0.17 * lip, -o * 0.8]) - 0.03
    f.wear(B, g, GOLD); f.wear(B, lambda p: np.hypot((np.hypot(p[:, 0], p[:, 2] / 0.8) - 1.4), np.abs(p[:, 1]) - 0.34) - 0.17, GOLD); return f, (-5.4, -0.9, -5.4), (5.4, 0.9, 5.4)

ARMS = ("fang_0", "fang_1", "bloom_0", "bloom_1", "step_0", "step_1", "ward_0", "ward_1", "lash_0", "lash_1", "swarm_0", "swarm_1", "echo_0", "echo_1", "fall_0", "fall_1"); ELEMENTS = ("flame", "ice", "storm", "wind", "shadow", "moon", "blood", "stone")
ALL = {**{a: (lambda a=a: globals()[a](False), 0.2, 6400, 1536, STEEL_ := ((66, 72, 84), (206, 214, 226))) for a in ARMS}, **{a + "_g": (lambda a=a: globals()[a](True), 0.22, 8400, 1536, BLACK) for a in ARMS}, "mate": (lambda: mate(False), 0.2, 5600, 1024, STEEL_), "mate_g": (lambda: mate(True), 0.22, 7000, 1024, BLACK), "claw": (claw, 0.18, 5200, 1024, STEEL_), "bow": (bow, 0.18, 5200, 1024, STEEL_),
 **{"orn_" + e: (lambda e=e: ornament(e), 0.17, 2600, 512, STEEL_) for e in ELEMENTS}, **{"guard_" + n: (lambda n=n: guard(n), 0.11, 2400, 512, STEEL_) for n in GUARDS}}
S_ = 0.62; H = math.sqrt(0.5); KINDS = {"body": (STEEL, IRON, WOOD, BONE), "trim": (GOLD,), "wrap": (CORD, HIDE), "light": ()}
def item(P, c=(8.2, 23.8)):
    """From a weapon standing up to where the item's own picture has it: leaning to the right, the fist low on the left."""
    u, v = P[:, 1] * S_, P[:, 0] * S_; return np.stack([(c[0] + H * (u + v)) / 32, 1 - (c[1] + H * (v - u)) / 32, 0.5 + P[:, 2] * S_ / 32], 1)
def forge(n, out="tools/forged/"):
    import os; make, step, tris, size, steel = ALL[n]; f, lo, hi = make(); own = n.startswith(("orn_", "guard_")); os.makedirs(out + "tmp/", exist_ok=True)
    kw = dict(gold=((70, 70, 76), (255, 255, 255)), steel=steel); seed = 500 + sum(map(ord, n)); P, N, uv, F, img, em = sculpt(f, paint(seed, (255, 255, 255), **kw)(f), lo, hi, step, tris, size, out + "tmp/", n)
    if n in ("claw", "bow"): turn = lambda V: np.stack([-V[:, 1], V[:, 0], V[:, 2]], 1)                       # these go forward from the hand sideways on
    else: turn = lambda V: V
    C = P[F].mean(1); s, h, gl = f.groups(C); stuff = f.stuff(C); lit = gl < np.minimum(s, h) + 0.02; which = np.where(lit, 3, 0); which[~lit & (stuff == GOLD)] = 1; which[~lit & np.isin(stuff, (CORD, HIDE))] = 2
    if n.startswith("orn_"): which[:] = 0; img = np.repeat(np.clip(img.mean(2, keepdims=True) * 2.1 + 26, 0, 255), 3, 2)
    c = (16, 16) if own else (8.2, 23.8); I = item(turn(P), c) if not n.startswith("guard_") else P; r2 = lambda V: np.stack([H * (V[:, 1] + V[:, 0]), H * (V[:, 1] - V[:, 0]), V[:, 2]], 1); NN = r2(turn(N)) if not n.startswith("guard_") else N
    cv2.imwrite(out + n + ".png", img[..., ::-1].astype(np.uint8), [cv2.IMWRITE_PNG_COMPRESSION, 9]); np.savez_compressed(out + n + ".npz", P=I.astype(np.float32), N=NN.astype(np.float32), uv=uv.astype(np.float32), F=F.astype(np.int32), which=which.astype(np.int8), S=np.array([lo, hi]))
    if not own: icon(n, I, NN, uv, F, which, img, out)
    preview((P, N, uv, F, img, em), f"/tmp/w_{n}.png", 14, 700)
def icon(n, P, N, uv, F, which, img, out, S=512):
    """The same thing from in front, a sheet for each part, made to fit the square."""
    q = P[:, :2].copy(); lo, hi = q.min(0), q.max(0); k = min(1.0, 0.97 / max(hi - lo)); q = (q - (lo + hi) / 2) * k + 0.5; X, Y, Z = q[:, 0] * S, (1 - q[:, 1]) * S, P[:, 2]; zb = np.full((S, S), -1e9); col = np.zeros((S, S, 3)); own = np.full((S, S), -1); T = img.shape[0]
    for t, w in zip(F, which):
        x, y = X[t], Y[t]; x0, x1, y0, y1 = int(max(x.min(), 0)), int(min(x.max() + 1, S - 1)), int(max(y.min(), 0)), int(min(y.max() + 1, S - 1)); d = (x[1]-x[0])*(y[2]-y[0])-(x[2]-x[0])*(y[1]-y[0])
        if abs(d) < 1e-7 or x1 < x0 or y1 < y0: continue
        gx, gy = np.meshgrid(np.arange(x0, x1 + 1) + 0.5, np.arange(y0, y1 + 1) + 0.5); b1 = ((gx-x[0])*(y[2]-y[0])-(x[2]-x[0])*(gy-y[0]))/d; b2 = ((x[1]-x[0])*(gy-y[0])-(gx-x[0])*(y[1]-y[0]))/d; b0 = 1-b1-b2; m = (b0 >= -1e-3) & (b1 >= -1e-3) & (b2 >= -1e-3); yy, xx = (gy - 0.5).astype(int), (gx - 0.5).astype(int); z = b0*Z[t[0]]+b1*Z[t[1]]+b2*Z[t[2]]; m &= z > zb[yy, xx]
        if not m.any(): continue
        b = np.stack([b0[m], b1[m], b2[m]], 1); u = b @ uv[t]; nn = unit(b @ N[t]); c = img[np.clip((u[:, 1] * T).astype(int), 0, T - 1), np.clip((u[:, 0] * T).astype(int), 0, T - 1)]; l = 0.62 + 0.62 * np.clip(nn @ unit(A(-0.35, 0.75, 0.55)), 0, 1); col[yy[m], xx[m]] = np.clip(c * (l[:, None] if w != 3 else 1), 0, 255); zb[yy[m], xx[m]] = z[m]; own[yy[m], xx[m]] = w
    for i, k_ in enumerate(KINDS):
        a = (own == i).astype(np.float32); c = col * a[..., None]; a2 = cv2.resize(a, (256, 256), interpolation=cv2.INTER_AREA); c2 = cv2.resize(c.astype(np.float32), (256, 256), interpolation=cv2.INTER_AREA) / np.maximum(a2, 1e-3)[..., None]; cv2.imwrite(out + f"icon_{n}_{k_}.png", np.dstack([c2[..., ::-1], a2 * 255]).clip(0, 255).astype(np.uint8))
if __name__ == "__main__":
    for n in sys.argv[1:] or ALL: forge(n)
