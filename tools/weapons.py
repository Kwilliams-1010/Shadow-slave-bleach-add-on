"""Weapons, sculpted: ground edges, grooves you could catch a nail in, forged flats, wrapped grips. They stand up the y axis with the fist at 0, the edge towards +x.
python3 tools/weapons.py <resources> [names]. All original designs."""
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
    def __init__(self, polys, lo, hi, line=False):
        self.lo = np.array(lo, float); w, h = [int((b - a) * K) + 1 for a, b in zip(lo, hi)]; im = np.zeros((h, w), np.uint8); q = [np.round((np.array(p) - self.lo) * K * 16).astype(np.int32) for p in polys]
        if line: cv2.polylines(im, q, False, 255, 1, shift=4); self.d = -cv2.distanceTransform(255 - im, cv2.DIST_L2, 5) / K
        else: cv2.fillPoly(im, q, 255, shift=4); self.d = (cv2.distanceTransform(im, cv2.DIST_L2, 5) - cv2.distanceTransform(255 - im, cv2.DIST_L2, 5)) / K
        self.d = cv2.GaussianBlur(self.d.astype(np.float32), (0, 0), 1.6)
    def __call__(self, p): return map_coordinates(self.d, [(p[:, 1] - self.lo[1]) * K, (p[:, 0] - self.lo[0]) * K], order=1, mode="nearest")
class Weapon(Dressed):
    def __init__(self): super().__init__(0.2); self.tidy = False; self.bone(B, None, (0, 0, 0)); self.flesh(B, ball((0, 1, 0), (0.3, 0.3, 0.3))); self.blades = []
    def blade(self, polys, lo, hi, thick, grind, cuts=(), glow=(), what=STEEL, wide=1.5, z=0, groove=0.16):
        """Flat stock, ground to an edge all round. cuts: grooves (line, half width). glow: grooves with light in them."""
        d = Map(polys, lo, hi); many = lambda c: c if isinstance(c[0], list) else [c]; G = [(Map(many(c), lo, hi, True), w) for c, w in cuts]; L = [(Map(many(c), lo, hi, True), w) for c, w in glow]
        def half(p, D):
            h = np.clip(D * grind, 0, thick) + 0.045; r = np.clip((D - wide) / 0.25, 0, 1); h = h - 0.07 * np.exp(-((D - wide) / 0.12) ** 2)
            for m, w in G + L: h = h - groove * r * smooth(-w - 0.10, -w + 0.06, m(p))
            return np.maximum(h, 0.03)
        def f(p): D = d(p); return np.maximum((np.abs(p[:, 2] - z) - half(p, D)) * 0.80, -D * 0.72)
        self.wear(B, f, what); self.blades.append((f, d, wide))
        for m, w in L: self.light(B, lambda p, m=m, w=w: np.maximum.reduce([-(m(p) + w) * 0.8, np.abs(p[:, 2] - z) - (half(p, d(p)) + 0.035), 0.4 - d(p)]))
        return d
    def rod(self, P, r, what, **k):
        P = np.array(P, float); R = np.interp(np.linspace(0, 1, len(P)), np.linspace(0, 1, len(r)), r)
        for i in range(len(P) - 1): self.wear(B, cone(tuple(P[i]), R[i], tuple(P[i + 1]), R[i + 1]), what)
    def ring(self, y, r, h, what, x=0, flat=1.0): self.wear(B, lambda p: np.maximum(np.hypot(p[:, 0] - x, p[:, 2] / flat) - r - 0.10 * np.cos(np.clip((p[:, 1] - y) / h, -1, 1) * 3.14), np.abs(p[:, 1] - y) - h) * 0.9, what)
    def grip(self, y0, y1, r, what=CORD, flat=0.8, x=lambda y: 0 * y, turns=1.55):
        """Cord crossed over itself, with the skin showing between."""
        def f(p):
            y = p[:, 1]; X = p[:, 0] - x(y); a = np.arctan2(p[:, 2] / flat, X); s = y * turns; u, v = np.sin(a + s), np.sin(a - s); w = np.maximum(smooth(0.30, 0.62, np.abs(u)), smooth(0.30, 0.62, np.abs(v))); return np.maximum(np.hypot(X, p[:, 2] / flat) - r + 0.17 * (1 - w) - 0.05 * np.abs(np.sin(s * 9)) * w, np.abs(y - (y0 + y1) / 2) - (y1 - y0) / 2) * 0.62
        self.wear(B, f, what); self.cord = getattr(self, "cord", []) + [(y0, y1, turns, flat, x)]
R = lambda a, b, t: mix(np.broadcast_to(A(*a), (len(t), 3)), b, np.clip(t, 0, 1))
def paint(seed, glow, wrap=((24, 22, 30), (74, 70, 88)), steel=((66, 72, 84), (206, 214, 226)), gold=((92, 58, 22), (255, 224, 150)), under=(226, 220, 206)):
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
            if q.any(): c[q] = mix(R(*gold, 0.10 + 0.86 * look[q] + 0.06 * hair[q]), (48, 26, 12), 0.85 * low[q])
            q = hard & (s == WOOD)
            if q.any(): c[q] = mix(R((30, 17, 13), (112, 70, 44), 0.30 + 0.35 * look[q] + 0.16 * noise3(p[q] * A(5, 0.25, 5), 1.0, seed + 8, 3)), (12, 7, 6), 0.7 * low[q])
            q = hard & (s == HIDE)
            if q.any(): c[q] = mix(R((36, 22, 18), (120, 78, 52), 0.25 + 0.4 * look[q] + 0.12 * noise3(p[q], 0.5, seed + 9, 2)), (12, 8, 8), 0.8 * low[q])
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

def katana():
    f = Weapon(); bend = lambda y: -0.0036 * np.clip(y - 5, 0, 99) ** 2; Y = np.linspace(4.6, 43, 50); back = [(bend(y) - 1.05 + 0.10 * (y - 4.6) / 38, y) for y in Y]; edge = [(bend(y) + 1.15 - 0.12 * (y - 4.6) / 38, y) for y in Y[:-3]]; tip = (bend(46.4) - 0.62, 46.6)
    fuller = [(bend(y) - 0.42, y) for y in np.linspace(7.5, 36, 40)]; f.blade([back + [tip] + edge[::-1]], (-9, 2), (4, 49), 0.36, 0.36, cuts=[(fuller, 0.13)], wide=0.98, groove=0.13)
    f.wear(B, lambda p: np.maximum.reduce([np.abs(p[:, 0]) - 1.32, np.abs(p[:, 2]) - 0.55, np.abs(p[:, 1] - 5.6) - 1.05]) - 0.08, GOLD)                                  # the collar
    def guard(p):                                                                                                                                                      # four petals, with the light coming through
        r, a = np.hypot(p[:, 0], p[:, 2]), np.arctan2(p[:, 2], p[:, 0]); rim = 3.15 + 0.34 * np.abs(np.cos(2 * a)); hole = np.maximum(np.abs(r - 2.05) - 0.44, 0.52 - np.abs(np.sin(2 * a + 0.0))); return np.maximum.reduce([r - rim, np.abs(p[:, 1] - 4.15) - 0.30 - 0.14 * smooth(rim - 0.55, rim - 0.35, r), -hole])
    f.wear(B, guard, IRON); f.wear(B, lambda p: np.hypot(np.hypot(p[:, 0], p[:, 2]) - 1.45, p[:, 1] - 4.6) - 0.16, GOLD); f.ring(3.4, 1.18, 0.5, GOLD, flat=0.8); f.grip(-6.6, 3.0, 1.08); f.ring(-7.0, 1.2, 0.62, IRON, flat=0.8); f.wear(B, ball((0, -7.6, 0), (1.12, 0.62, 0.9)), IRON); f.ring(-6.35, 1.22, 0.16, GOLD, flat=0.8)
    for m in (1, -1): f.wear(B, cone((0.1, -0.6, 0.86 * m), 0.26, (-0.1, 1.5, 0.86 * m), 0.18), GOLD); f.wear(B, ball((0, 0.4, 0.98 * m), (0.42, 0.5, 0.22)), GOLD)
    return f, (-9, -9, -4), (5, 48, 4), 0.13, 15000
def scythe():
    f = Weapon(); H = curve([(0.6, -17, 0), (-2.2, -6, 0), (1.6, 8, 0), (0.6, 22, 0), (-0.4, 30, 0)], 36); f.rod(H, (0.62, 0.78, 0.80, 0.86, 0.95), WOOD); X = lambda y: np.interp(y, H[:, 1], H[:, 0])
    f.grip(-3.6, 4.2, 1.0, HIDE, 1.0, X, 1.1); [f.ring(y, r, h, w, float(X(y))) for y, r, h, w in ((-4.0, 1.12, 0.34, GOLD), (4.6, 1.14, 0.34, GOLD), (11, 1.05, 0.7, IRON), (11, 1.2, 0.18, GOLD), (17.5, 1.12, 0.7, IRON), (17.5, 1.28, 0.18, GOLD), (23.4, 1.5, 1.7, IRON), (21.6, 1.5, 0.3, GOLD), (-16.4, 0.95, 0.8, IRON))]
    f.wear(B, cone((0.6, -17, 0), 0.74, (1.5, -22.4, 0), 0.03), IRON)
    top = path([(-3.4, 24.6), (-4.6, 31), (3, 36.6), (13, 34.6)], [(13, 34.6), (23, 32.4), (30, 24), (31.5, 11.5)]); low = path([(31.5, 11.5), (26.5, 20.5), (19, 25.4), (10.5, 25.6)], [(10.5, 25.6), (6, 25.6), (2.6, 25.2), (1.4, 22.8)])
    teeth = []                                                                                                                                                        # the back of it has seen use
    for i, (x, y) in enumerate(top): teeth.append((x, y)); i in (22, 34, 47, 58) and teeth.extend([(x + 0.3, y + 2.1 - 0.012 * i), (x + 1.5, y - 0.35)])
    mid = [((a + c) / 2 + 0.1, (b + d) / 2 + 0.9) for (a, b), (c, d) in zip(curve([(3, 29.6), (14, 32.6), (25, 26), (28.2, 18.5)], 30), curve([(3, 29.6), (14, 32.2), (25, 25), (28.2, 18.5)], 30))]; run = curve([(5, 28.6), (13.5, 29.8), (21, 26.8), (25.4, 21.6)], 40)
    f.blade([teeth + low], (-9, 8), (34, 42), 0.62, 0.30, cuts=[(mid, 0.16)], glow=[(run, 0.07)], wide=1.75, groove=0.22)
    f.blade([path((-1.2, 28.6), [(-1.2, 28.6), (-6.5, 30.5), (-10.6, 34.8), (-12.6, 40.5)], [(-12.6, 40.5), (-8.6, 35.8), (-5, 33.6), (0.6, 33.0)])], (-15, 25), (4, 43), 0.6, 0.36, wide=1.05)
    for m in (1, -1):                                                                                                                                                 # it's gripped, not bolted
        for k, (e, y) in enumerate(((6.6, 28.0), (5.6, 31.4), (4.2, 25.9))): f.rod(curve([(-0.6, 24.6, 0.9 * m), (1.2, y - 1.2, 1.75 * m), (e * 0.8, y + 0.4, 1.25 * m), (e, y + 0.3, 0.50 * m)], 9), (0.72, 0.62, 0.42, 0.05), GOLD if k == 1 else IRON)
        f.wear(B, ball((0.2, 28.4, 0.8 * m), (1.35, 1.35, 0.75)), GOLD); f.light(B, ball((0.2, 28.4, 1.38 * m), (0.62, 0.62, 0.36)))
    return f, (-14, -24, -3), (33, 42, 3), 0.2, 20000
def cleaver():
    f = Weapon(); f.grip(-8.4, 4.0, 1.2, turns=1.1); f.ring(-8.8, 1.35, 0.5, IRON, flat=0.85); f.ring(4.4, 1.5, 0.55, GOLD, flat=0.85)
    ring = lambda p: np.hypot(np.hypot(p[:, 0], p[:, 1] + 11.0) - 1.7, p[:, 2]) - 0.42; f.wear(B, ring, IRON); f.wear(B, cone((0, -9.2, 0), 0.7, (0, -9.6, 0), 0.62), IRON)
    out = path((-3.2, 5.6), (-3.9, 9.0), (-3.5, 9.8), (-4.4, 11.2), (-4.9, 37.5), (-2.6, 42.8), (0.4, 41.2), (2.2, 43.6), (7.2, 38.6), [(7.2, 38.6), (9.4, 30), (8.8, 22), (7.4, 15.6)], (6.4, 15.0), (7.0, 13.6), [(7.0, 13.6), (5.4, 9.6), (3.8, 7.6), (2.8, 5.6)])
    chips = [[(9.9, 30.6), (7.5, 29.7), (9.9, 28.6)], [(9.6, 22.4), (7.7, 21.9), (9.4, 21.0)], [(10, 34.4), (7.6, 33.6), (9.8, 33.0)]]
    hole = [(-1.6 + 1.5 * math.cos(a), 36.6 + 1.5 * math.sin(a)) for a in np.linspace(0, 6.28, 24)]
    runes = [[(-2.2, y), (-0.9, y + 1.5)], ] if 0 else []; q = np.random.default_rng(3)
    for k in range(9):                                                                                                                                                # names, one under another
        y = 11.6 + 2.35 * k; a, b, c = q.uniform(-0.7, 0.7, 3); runes += [[(-2.0, y), (-2.0 + 0.2 * a, y + 1.6)], [(-2.6, y + 0.8 + 0.4 * b), (-0.6, y + 1.0 + 0.4 * c)], [(-1.0 + 0.2 * b, y + 0.2), (-0.9, y + 1.6)]]
    f.blade([out, *chips, hole], (-8, 3), (12, 46), 0.95, 0.42, cuts=[(curve([(1.4, 9.6), (1.9, 20), (1.8, 30), (1.0, 38)], 30), 0.42)], glow=[(runes, 0.07)], wide=2.1, groove=0.30)
    for m in (1, -1):
        for y in (7.6, 9.9): f.wear(B, ball((-0.2, y, 0.95 * m), (0.72, 0.72, 0.42)), GOLD)
    f.wear(B, lambda p: np.maximum.reduce([np.abs(p[:, 0] + 0.2) - 3.4 - 0.12 * (p[:, 1] - 5), np.abs(p[:, 2]) - 1.12, np.abs(p[:, 1] - 5.9) - 0.95]) - 0.1, IRON); links = curve([(1.6, -11.6, 0), (4.4, -13.2, 0.4), (5.2, -17, 0), (4.0, -21.5, 0)], 7)
    for i in range(6): c = (links[i] + links[i + 1]) / 2; d = unit(links[i + 1] - links[i]); u = unit(np.cross(d, A(0, 0, 1))); v = np.cross(d, u); u, v = (u, v) if i % 2 else (v, u); f.wear(B, lambda p, c=c, d=d, u=u, v=v: (lambda w: np.hypot(np.hypot(np.maximum(np.abs(w @ d) - 0.62, 0), w @ u) - 0.66, w @ v) - 0.24)(p - c), IRON)
    return f, (-7, -22, -3), (12, 45, 3), 0.2, 18000
def hammer():
    f = Weapon(); f.rod([(0, y, 0) for y in np.linspace(-15, 26, 14)], (0.95, 0.9, 0.95, 1.1), WOOD); f.grip(-4.4, 4.4, 1.14, HIDE, 1.0, turns=1.1); [f.ring(y, r, h, w) for y, r, h, w in ((-4.8, 1.3, 0.34, GOLD), (4.8, 1.3, 0.34, GOLD), (-14.6, 1.35, 1.1, IRON), (-13.4, 1.42, 0.24, GOLD), (12, 1.25, 0.9, IRON), (12, 1.42, 0.2, GOLD), (18.6, 1.6, 1.5, IRON), (17.0, 1.7, 0.3, GOLD))]; f.wear(B, cone((0, -15.6, 0), 0.95, (0, -19.0, 0), 0.04), IRON)
    def octo(p, h, c, y=25): return np.maximum.reduce([np.abs(p[:, 1] - y) - h, np.abs(p[:, 2]) - h, (np.abs(p[:, 1] - y) + np.abs(p[:, 2])) * 0.7071 - h * c])
    def slab(x0, x1, h, c, soft=0.25): return lambda p: np.linalg.norm(np.maximum(np.stack([np.abs(p[:, 0] - (x0 + x1) / 2) - (x1 - x0) / 2 + soft, octo(p, h, c) + soft], 1), 0), axis=1) + np.minimum(np.maximum(np.abs(p[:, 0] - (x0 + x1) / 2) - (x1 - x0) / 2, octo(p, h, c)), 0) * 0.6 - soft
    crack = lambda p: np.abs(noise3(p, 4.2, 12, 2)); f.wear(B, lambda p: slab(-8.2, 8.2, 4.4, 1.14)(p) + 0.30 * smooth(0.10, 0.0, crack(p)), IRON)                      # one block, and it's been cracked for years
    for m in (1, -1):
        X = lambda a, b: (a, b) if m == 1 else (-b, -a); f.wear(B, slab(*X(8.0, 9.4), 5.3, 1.10), STEEL); f.wear(B, slab(*X(9.2, 11.4), 4.8, 1.10, 0.5), STEEL); f.wear(B, slab(*X(7.2, 8.1), 4.95, 1.12), GOLD); f.wear(B, slab(*X(2.7, 3.5), 4.75, 1.14), GOLD)
        for a in range(8): t = a * math.pi / 4 + math.pi / 8; f.wear(B, ball((5.3 * m, 25 + 4.55 * math.cos(t), 4.55 * math.sin(t)), (0.55, 0.55, 0.55)), GOLD)
        f.light(B, lambda p, m=m: np.maximum.reduce([slab(-7.0, 7.0, 4.33, 1.137)(p), (crack(p) - 0.052) * 2.4, 3.6 - np.abs(p[:, 0])]))
    for s in (1, -1): f.wear(B, lambda p, s=s: np.maximum(np.hypot(p[:, 0], p[:, 1] - 25) - 2.35, np.abs(p[:, 2] - 4.4 * s) - 0.42), GOLD); f.light(B, lambda p, s=s: np.maximum(np.minimum(np.abs(np.hypot(p[:, 0], p[:, 1] - 25) - 1.55) - 0.12, np.maximum(np.abs(p[:, 0]) - 0.12, np.abs(p[:, 1] - 25) - 1.0)), np.abs(p[:, 2] - 4.5 * s) - 0.38))
    f.wear(B, cone((0, 29.2, 0), 1.5, (0, 34.6, 0), 0.05), IRON); f.ring(29.7, 1.75, 0.4, GOLD)
    return f, (-12, -20, -6.5), (12, 36, 6.5), 0.26, 16000
ALL = {"katana": (katana, (150, 205, 255)), "scythe": (scythe, (190, 120, 255)), "cleaver": (cleaver, (255, 70, 50)), "hammer": (hammer, (255, 150, 60))}
if __name__ == "__main__":
    for n in sys.argv[2:] or ALL:
        make, glow = ALL[n]; f, lo, hi, step, tris = make(); d = sculpt(f, paint(500 + sum(map(ord, n)), glow)(f), lo, hi, step, tris, 2048, sys.argv[1] + "/assets/ssbleach/", "arm3_" + n); preview(d, f"/tmp/w_{n}.png", 14, 1100); preview(d, f"/tmp/w_{n}_b.png", 62, 700)
