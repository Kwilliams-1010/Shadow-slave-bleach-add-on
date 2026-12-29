"""The Plummet: the chained dead, the one who holds the weight, and what the shaft is built from. All original designs."""
import json, math, os, sys
import numpy as np, cv2
from sculpt import A, Figure, ball, cone, sheet, noise3, smooth, mix, unit, bone_paint, build as sculpt, preview
from folk import both, minus, above, below, flat, pleats
from court import Dressed, torus, spin, N, line
from world import hills, lit, paint, save, entry

IRON, RAG, BONE, RUST = 0, 1, 2, 3
EMBER = (255, 150, 62)
def block(c, h, r):
    """A box with rounded edges."""
    c, h = A(*c), A(*h) - r
    def f(p): q = np.abs(p - c) - h; return np.linalg.norm(np.maximum(q, 0), axis=1) + np.minimum(q.max(1), 0) - r
    return f
def links(a, b, n, R, r):
    """A chain from a to b, every second link turned."""
    a, b = A(*a), A(*b); d = unit(b - a); s = unit(np.cross(d, A(0, 0, 1) if abs(d[2]) < 0.8 else A(1, 0, 0))); t = np.cross(d, s); L = np.linalg.norm(b - a) / n; h = max(0.05, L * 0.5 - R + 1.6 * r)
    def f(p):
        q = p - a; u, v, w = q @ d, q @ s, q @ t; out = np.full(len(p), 1e9)
        for k in range(n): x = np.maximum(np.abs(u - (k + 0.5) * L) - h, 0); g, o = (v, w) if k % 2 else (w, v); out = np.minimum(out, np.hypot(np.hypot(x, g) - R, o) - r)
        return out
    return f
def iron(p, n, seed, warm=0.0):
    up = np.clip(0.46 + 0.42 * n[:, 1] + 0.16 * noise3(p, 1.5, seed), 0, 1); c = mix(np.broadcast_to(A(38, 36, 40), p.shape), (152, 148, 150), up); ru = np.clip(noise3(p, 5, seed + 1) * 0.55 + 0.14 + warm, 0, 0.75); return mix(c, (134, 70, 38), ru)
def colours(f, p, n, kind, seed, skin, cracks=0.05, size=5.0):
    s = f.stuff(p); a = noise3(p, 5, seed + 2); c = np.broadcast_to(A(*skin), p.shape) * (1 + 0.20 * a + 0.14 * noise3(p, 1.1, seed + 3, 2) + 0.16 * n[:, 1])[:, None]
    v = np.abs(noise3(p, size, seed + 4, 2)); hot = np.clip(1 - v / cracks, 0, 1) * np.clip(0.55 + 0.9 * noise3(p, size * 2.2, seed + 5, 2), 0, 1); c = mix(c, (22, 16, 16), np.clip(1.3 * (1 - v / (cracks * 2.4)), 0, 0.8))
    weave = noise3(p * A(1, 0.2, 1), 2, seed + 6, 3); rg = mix(np.broadcast_to(A(44, 32, 30), p.shape), (112, 82, 66), np.clip(0.36 + 0.24 * weave + 0.2 * n[:, 1], 0, 1))
    for k, q in ((IRON, iron(p, n, seed + 7)), (RAG, rg), (BONE, bone_paint(p, seed + 8) * A(0.90, 0.84, 0.76)), (RUST, iron(p, n, seed + 9, 0.35))): m = (kind == 1) & (s == k); c[m] = q[m]
    g = np.zeros_like(c); m = kind == 0; g[m] = (A(*EMBER) * hot[:, None])[m]; c[m] = np.maximum(c, A(210, 104, 40) * hot[:, None])[m]; g[kind == 2] = EMBER; c[kind == 2] = (255, 214, 150); return c, s, g

def tethered():
    """Somebody who was made to carry something, and still is."""
    f = Dressed(0.55); B = f.bone; root = B("root", None, (0, 15.5, 0.6)); chest = B("chest", root, (0, 19, 0.4)); head = B("head", chest, (0, 27.0, -3.0)); rag = B("rag", root, (0, 16, 0)); tail = B("tail", chest, (0, 25, 3))
    f.flesh(root, ball((0, 15.6, 0.6), (2.9, 2.2, 2.2))); f.flesh(chest, cone((0, 16, 0.6), 1.7, (0, 21, 0.2), 2.1)); f.flesh(chest, ball((0, 24.2, 0.2), (4.5, 3.6, 2.9), (-18, 0, 0))); f.flesh(chest, cone((0, 26, -0.6), 1.7, (0, 28.2, -3.2), 1.25))
    for m in (1, -1):
        for k in range(4): f.flesh(chest, cone((0.5 * m, 23.8 - 1.45 * k, 2.7 - 0.3 * k), 0.42, (3.9 * m, 22.9 - 1.4 * k, -0.5), 0.34)); f.flesh(chest, cone((3.9 * m, 22.9 - 1.4 * k, -0.5), 0.34, (0.9 * m, 21.7 - 1.3 * k, -2.4 + 0.35 * k), 0.26))
    # the head is bound in iron bands, with one gap left to see through
    f.flesh(head, ball((0, 29.8, -4.2), (2.2, 2.8, 2.5))); shell = lambda r: ball((0, 29.9, -4.2), (r, r + 0.6, r + 0.25)); hull = minus(shell(2.75), shell(2.3))
    for lo, hi in ((26.7, 28.3), (28.7, 29.7), (30.7, 32.0), (32.4, 33.6)): f.wear(head, both(both(hull, above(lo)), below(hi)), IRON)
    f.wear(head, both(hull, lambda p: np.abs(p[:, 0]) - 0.55), RUST); f.light(head, both(ball((0, 30.2, -4.2), (2.35, 0.40, 2.62)), lambda p: p[:, 2] + 5.3)); f.wear(head, block((0, 26.2, -6.6), (1.15, 1.0, 0.55), 0.3), RUST); f.wear(head, torus((0, 27.2, -6.6), 0.62, 0.22), IRON)
    for k in range(5): a = math.radians(-70 + 35 * k); f.wear(head, cone((2.5 * math.sin(a), 32.6, -4.2 + 1.2 * math.cos(a) - 0.6), 0.24, (3.5 * math.sin(a), 34.6 + 0.6 * math.cos(a), -4.0), 0.07), IRON)
    # chains across the chest, and one trailing down the back
    f.wear(chest, links((-3.9, 27.6, -2.3), (3.3, 18.4, -3.5), 9, 0.62, 0.24), IRON); f.wear(chest, links((3.9, 27.6, -2.3), (-3.3, 18.4, -3.5), 9, 0.62, 0.24), RUST); f.wear(chest, block((0, 22.6, -4.1), (1.2, 1.35, 0.5), 0.35), RUST); f.light(chest, ball((0, 22.7, -4.58), (0.32, 0.55, 0.14)))
    f.wear(chest, torus((0, 25.4, 3.5), 1.1, 0.35), IRON); f.wear(tail, links((0, 24.4, 3.6), (0.4, 9.5, 6.2), 11, 0.66, 0.25), IRON)
    sh = lambda r0, r1: pleats(flat(cone((0, 17.2, 0.5), r0, (0, 8.0, 0.8), r1), 0.8), (0, 0.6), 0.34, 8, 16, 3); sk = minus(both(both(sh(3.3, 4.6), below(17.2)), lambda p: 9.4 + 1.6 * np.sin(1.9 * p[:, 0] + 1.3 * p[:, 2]) - p[:, 1]), sh(2.6, 3.95)); sk = minus(sk, lambda p: 0.9 - np.abs(p[:, 0]) + 0.0 * p[:, 1] if False else np.maximum(1.6 - np.abs(p[:, 0]) * 0.9, 8.0 - np.abs(p[:, 2]) * 9)); f.horn(rag, sk); f.of.append((sk, RAG)); f.wear(root, both(both(flat(cone((0, 17.6, 0.5), 3.4, (0, 16.2, 0.5), 3.5), 0.82), above(16.3)), below(17.5)), IRON)
    for s, m in (("right", 1), ("left", -1)):
        M = lambda x, y, z: (x * m, y, z); ua, fa, hd = B(s + "_arm", chest, M(5.0, 25.6, -0.4)), B(s + "_fore", s + "_arm", M(6.6, 18.2, 0.4)), B(s + "_hand", s + "_fore", M(7.0, 10.6, -1.0)); f.flesh(ua, ball(M(5.0, 25.4, -0.3), (2.0, 2.0, 1.9))); f.flesh(ua, cone(M(5.1, 25.2, -0.3), 1.5, M(6.6, 18.2, 0.4), 1.05)); f.flesh(fa, ball(M(6.7, 16.6, 0.1), (1.35, 2.3, 1.35))); f.flesh(fa, cone(M(6.6, 18.2, 0.4), 1.1, M(7.0, 10.9, -0.9), 0.8)); f.flesh(hd, ball(M(7.0, 9.4, -1.3), (0.9, 1.35, 1.2)))
        for i in range(4): f.flesh(hd, cone(M(7.3, 8.9, -2.3 + 0.62 * i), 0.38, M(6.3, 7.4, -2.6 + 0.62 * i), 0.26))
        for y in (12.0, 13.5): f.wear(fa, both(both(cone(M(6.6, 18.2, 0.4), 1.85, M(7.0, 10.6, -1.0), 1.5), above(y)), below(y + 0.95)), IRON if y < 13 else RUST)
        if m < 0: f.wear(fa, links(M(7.0, 11.6, -0.6), M(7.5, 4.8, 0.2), 5, 0.62, 0.24), IRON)
        th, sn, ft = B(s + "_thigh", root, M(1.9, 15.2, 0.6)), B(s + "_shin", s + "_thigh", M(2.8, 8.4, -1.0)), B(s + "_foot", s + "_shin", M(2.7, 1.9, 1.3)); f.flesh(th, cone(M(1.8, 15.2, 0.6), 1.9, M(2.8, 8.4, -1.0), 1.2)); f.flesh(sn, cone(M(2.8, 8.4, -1.0), 1.15, M(2.7, 2.0, 1.2), 0.8)); f.flesh(sn, ball(M(2.8, 6.4, 0.0), (1.05, 2.0, 1.2))); f.flesh(ft, ball(M(2.8, 0.95, -0.5), (1.15, 0.95, 2.3)))
        f.wear(sn, both(both(cone(M(2.8, 8.4, -1.0), 1.7, M(2.7, 2.0, 1.2), 1.5), above(2.6)), below(3.9)), IRON)
    f.apart = {"chain", "ball"}                                                      # what it carries, on a short chain from its right hand
    ch = B("chain", "right_hand", (7.0, 8.4, -1.4)); bl = B("ball", ch, (7.0, 3.0, -1.4)); f.wear("right_hand", torus((7.0, 8.2, -1.4), 0.75, 0.3), IRON); f.wear(ch, links((7.0, 7.9, -1.4), (7.0, 2.7, -1.4), 4, 0.72, 0.28), IRON)
    f.wear(bl, both(cone((7.0, 1.4, -1.4), 1.9, (7.0, -4.8, -1.4), 3.3), lambda p: -5.0 - p[:, 1]), IRON); f.wear(bl, cone((7.0, 2.2, -1.4), 0.9, (7.0, 0.4, -1.4), 1.3), RUST)
    for y, r in ((-0.6, 2.75), (-3.6, 3.45)): f.wear(bl, both(both(cone((7.0, y + 0.45, -1.4), r, (7.0, y - 0.45, -1.4), r + 0.12), above(y - 0.45)), below(y + 0.45)), RUST)
    def paints(p, n, kind, edge): c, s, g = colours(f, p, n, kind, 901, (96, 84, 80), 0.055); return c, g
    return f, paints, (-9.6, -8.6, -9), (11.4, 36.6, 8.4), 0.27, 11000, 2048

def omoshi():
    """A padlock for a head, a furnace for a chest, and a weight hanging in it."""
    f = Dressed(0.85); B = f.bone; root = B("root", None, (0, 0, 0)); waist = B("waist", root, (0, 8, 0)); chest = B("chest", waist, (0, 24, 0)); head = B("head", chest, (0, 45, -4)); heart = B("heart", chest, (0, 38, -3)); jaw = B("shackle", head, (0, 58, -5))
    f.flesh(root, ball((0, 0, 0), (17, 9, 13))); f.flesh(waist, cone((0, 2, 0), 11.5, (0, 20, 0.5), 9.5)); f.flesh(chest, ball((0, 33, 1.5), (17, 13, 11), (-10, 0, 0))); f.flesh(chest, cone((-9, 40, 1), 7.5, (9, 40, 1), 7.5)); f.flesh(chest, cone((0, 42, -1), 6, (0, 47, -4), 4.6))
    for m in (1, -1):
        for k in range(3): f.flesh(waist, ball((4.4 * m, 18.5 - 5 * k, -8.2 + 0.2 * k), (3.6, 2.5, 2.6)))
    f.cut(both(ball((0, 32.5, -10), (7.4, 9.4, 10)), lambda p: p[:, 2] - 3), "flesh"); f.light(chest, ball((0, 32.3, 1.4), (7.2, 9.2, 3.4)))                 # the furnace
    for k in range(5): x = -5.6 + 2.8 * k; f.wear(chest, cone((x, 41.5 - 0.10 * x * x, -9.2 + 0.05 * x * x), 0.62, (x, 23.2 + 0.10 * x * x, -9.6 + 0.07 * x * x), 0.62), IRON)
    f.wear(heart, links((0, 40, -3.4), (0, 34.5, -3.4), 3, 1.0, 0.4), IRON); f.wear(heart, both(cone((0, 34, -3.4), 2.0, (0, 26.5, -3.4), 3.7), above(26.4)), RUST)
    # the head: a padlock
    f.wear(head, block((0, 52, -5.4), (8.4, 7.6, 5.0), 2.2), IRON); f.wear(head, block((0, 52, -5.4), (9.0, 1.2, 5.6), 0.7), RUST); rim = minus(block((0, 52, -10.2), (7.2, 6.4, 1.0), 0.8), block((0, 52, -10.6), (6.0, 5.2, 2.2), 0.8)); f.wear(head, rim, RUST)
    key = lambda p: np.minimum(np.hypot(p[:, 0], p[:, 1] - 53.6) - 2.5, np.maximum(np.maximum(np.abs(p[:, 0]) - (0.9 + 0.20 * (53.6 - p[:, 1])), p[:, 1] - 53.6), 47.8 - p[:, 1])); f.cut(both(key, lambda p: p[:, 2] + 7.0), "horn"); f.light(head, both(lambda p: key(p) + 0.05, lambda p: np.abs(p[:, 2] + 7.6) - 0.7))
    for m in (1, -1):
        for y in (46.6, 57.4): f.wear(head, ball((6.6 * m, y, -10.2), (0.95, 0.95, 0.7)), IRON)
    arch = lambda p: np.where(p[:, 1] > 62, np.hypot(np.hypot(p[:, 0], p[:, 1] - 62) - 5.6, p[:, 2] + 5.2), np.hypot(np.abs(p[:, 0]) - 5.6, p[:, 2] + 5.2)) - 1.5; f.wear(jaw, both(arch, above(57)), IRON)
    # what's left of the chains that held it
    for m in (1, -1): f.wear(chest, spin(torus((11.5 * m, 47.5, 3), 3.0, 1.1), (11.5 * m, 47.5, 3), (0, 90, 0)), RUST); f.wear(chest, links((11.5 * m, 49.5, 3), (15.0 * m, 62, 6), 4, 1.9, 0.75), IRON); f.wear(waist, links((-11.8 * m, 6, -9.0), (11.8 * m, 15, -10.8), 9, 1.7, 0.62), IRON)
    for m in (1, -1):
        for k in range(3): f.wear(chest, both(ball(((14.5 + 2.4 * k) * m, 43.0 - 3.2 * k, 1), (6.6 - 0.7 * k, 5.6, 8.2 - 0.8 * k), (0, 0, -26 * m)), lambda p, k=k: (42.0 - 4.2 * k) - p[:, 1] - 0.05 * p[:, 2]) if False else minus(both(ball(((14.0 + 2.6 * k) * m, 42.6 - 3.4 * k, 1), (7.0 - 0.8 * k, 5.4, 8.6 - 0.9 * k), (0, 0, -26 * m)), above(40.4 - 4.0 * k)), ball(((13.2 + 2.6 * k) * m, 41.4 - 3.4 * k, 1), (5.9 - 0.8 * k, 4.4, 7.2 - 0.9 * k), (0, 0, -26 * m))), IRON if k % 2 == 0 else RUST)
    for s, m in (("right", 1), ("left", -1)):
        M = lambda x, y, z: (x * m, y, z); X = 18.5; ua, fa, hd = B(s + "_arm", chest, M(X, 39, 0)), B(s + "_fore", s + "_arm", M(X, 11, 0)), B(s + "_hand", s + "_fore", M(X, -17, 0)); f.flesh(ua, ball(M(X - 0.5, 38, 0), (6.4, 6.6, 6.4))); f.flesh(ua, cone(M(X, 37, 0), 5.4, M(X, 11, 0), 4.0)); f.flesh(ua, ball(M(X, 27, -1.4), (5.6, 8, 5.4))); f.flesh(fa, cone(M(X, 11, 0), 4.2, M(X, -16, 0), 4.0)); f.flesh(fa, ball(M(X, 1, 0.6), (6.0, 9.5, 6.0))); f.wear(fa, ball(M(X, 11.4, 3.2), (4.0, 4.4, 3.2)), IRON)
        f.flesh(hd, ball(M(X, -23, 0), (6.4, 6.6, 6.2)))
        for i in range(4): z = -5.0 + 3.35 * i; f.flesh(hd, cone(M(X + 3.4, -25.0, z), 1.75, M(X + 1.8, -31.0, z), 1.6)); f.flesh(hd, cone(M(X + 1.8, -31.0, z), 1.6, M(X - 4.4, -29.4, z), 1.35))
        f.flesh(hd, cone(M(X - 3.0, -20, -4.6), 2.1, M(X - 4.6, -27.0, -5.4), 1.7))
        band = lambda lo, hi, r: both(both(lambda p: np.hypot(p[:, 0] - X * m, p[:, 2]) - r, above(lo)), below(hi)); f.wear(fa, minus(band(-15.0, -6.5, 6.5), band(-17, -5, 5.2)), IRON); f.wear(fa, minus(band(-14.6, -13.0, 7.0), band(-17, -5, 5.2)), RUST); f.wear(fa, minus(band(-8.4, -6.9, 7.0), band(-17, -5, 5.2)), RUST); f.wear(fa, block(M(X, -10.8, -7.2), (3.0, 3.2, 1.5), 0.8), RUST); f.light(fa, ball(M(X, -10.5, -8.7), (0.9, 1.7, 0.4))); f.wear(fa, links(M(X + 5.5, -10, 2.4), M(X + 8.5, 6, 5.0), 5, 1.8, 0.7), IRON)
    def paints(p, n, kind, edge): c, s, g = colours(f, p, n, kind, 951, (98, 86, 84), 0.055, 11.0); return c, g
    return f, paints, (-33, -35, -17), (33, 72, 17), 0.52, 24000, 2048

def sinker():
    """The weight itself, on its own."""
    f = Dressed(0.4); B = f.bone; root = B("root", None, (0, 8, 0)); f.flesh(root, ball((0, 5, 0), (1, 1, 1))); f.wear(root, both(cone((0, 12.0, 0), 3.4, (0, 1.4, 0), 5.8), above(0.6)), IRON); f.wear(root, cone((0, 13.4, 0), 1.5, (0, 11, 0), 2.2), RUST); f.wear(root, torus((0, 16.0, 0), 1.9, 0.62), IRON)
    for y, r in ((10.0, 4.75), (3.4, 6.05)): f.wear(root, both(both(cone((0, y + 0.9, 0), r, (0, y - 0.9, 0), r + 0.2), above(y - 0.9)), below(y + 0.9)), RUST)
    for k in range(8): a = math.radians(45 * k); f.wear(root, ball((6.2 * math.cos(a), 3.4, 6.2 * math.sin(a)), 0.55), IRON)
    f.light(root, ball((0, 6.7, -5.35), (0.55, 1.2, 0.35)))
    def paints(p, n, kind, edge): c, s, g = colours(f, p, n, kind, 971, (60, 56, 58)); return c, g
    return f, paints, (-8, -0.4, -8), (8, 19.4, 8), 0.24, 3600, 1024


# ---- what it's built from
def rusty(H, t, seed, warm=0.0):
    c = paint((40, 37, 41), (156, 150, 152), t); ru = np.clip(0.32 * H(seed, 1.4) + 0.14 * H(seed + 1, 5, 1, 3) - 0.10 + warm, 0, 0.8); return c + (paint((92, 44, 26), (178, 100, 54), t) - c) * ru[..., None]
def textures(out):
    y, x = (np.mgrid[0:N, 0:N] + 0.5) / N; H = lambda s, c, a=1.0, o=4: hills(s, c, a, o, N); ex, ey = np.minimum(x, 1 - x), np.minimum(y, 1 - y); e = np.minimum(ex, ey); edge = line(e, 0.010); t2 = 2 * math.pi; fine = np.random.default_rng(5).normal(0, 1, (N, N))
    gr = 0.5 * H(601, 2.0, 1.8) + 0.25 * H(602, 7, 1, 3); lay = 0.10 * np.sin(t2 * 3 * (y + 0.03 * np.sin(t2 * x) + 0.02 * H(603, 1.5))); ck = line(H(604, 1.7, 1, 3), 0.05); rock = paint((58, 48, 50), (150, 128, 120), 0.46 + 0.24 * gr + lay) * (1 - 0.40 * ck)[..., None]; rock *= lit(gr, 0.10)[..., None]; save(out + "cinder_rock.png", rock)
    b = rock.copy(); r = np.random.default_rng(12)                                      # old bones, pressed into it
    for k in range(9):
        cx, cy, a, L, w = r.random(), r.random(), r.random() * math.pi, 0.10 + 0.11 * r.random(), 0.018 + 0.016 * r.random()
        for ox in (-1, 0, 1):
            for oy in (-1, 0, 1):
                u = (x - cx - ox) * math.cos(a) + (y - cy - oy) * math.sin(a); v = -(x - cx - ox) * math.sin(a) + (y - cy - oy) * math.cos(a) + 0.10 * u * u / L; d = np.minimum(np.hypot(np.maximum(np.abs(u) - L, 0), v) - w, np.minimum(np.hypot(np.abs(u) - L, v - w * 0.9), np.hypot(np.abs(u) - L, v + w * 0.9)) - w * 1.05); m = np.clip(-d / 0.004, 0, 1); sh = np.clip(1 - np.abs(d) / 0.012, 0, 1) * (d > 0); b *= (1 - 0.6 * sh)[..., None]; b = b + (paint((134, 114, 92), (226, 210, 184), 0.62 - 9 * v + 0.10 * H(610, 6)) - b) * m[..., None]
    save(out + "bone_rock.png", b)
    f1, f2 = np.abs(H(621, 1.3, 1, 3)), np.abs(H(622, 2.4, 1, 2)); hot = np.clip(np.maximum(line(f1, 0.15), 0.8 * line(f2, 0.10) * np.clip(0.6 + 0.6 * H(623, 1.2, 1, 2), 0, 1)), 0, 1); save(out + "ember_vein.png", rock * (1 - 0.55 * np.clip(line(f1, 0.22) + 0.6 * line(f2, 0.12), 0, 1))[..., None] + np.array((90, 34, 10)) * hot[..., None]); save(out + "ember_vein_glow.png", paint((230, 84, 18), (255, 226, 150), hot ** 1.6), np.clip(hot * 1.5 - 0.18, 0, 1))
    ash = 0.4 * H(631, 1.6) + 0.2 * H(632, 6, 1, 3); rip = 0.12 * np.sin(t2 * 5 * (y + 0.05 * np.sin(t2 * 2 * x))); save(out + "packed_ash.png", paint((92, 82, 80), (168, 154, 146), 0.48 + 0.26 * ash + rip) * (lit(ash + 2 * rip, 0.16) + 0.012 * fine)[..., None])
    row = np.floor(y * 4); u = (x * 2 + 0.5 * (row % 2)) % 1; eb = np.minimum(np.minimum(u, 1 - u) / 2, np.minimum((y * 4) % 1, 1 - (y * 4) % 1) / 4); tone = 0.12 * np.sin(row * 5.3 + np.floor(x * 2 + 0.5 * (row % 2)) * 4.1); br = paint((58, 48, 48), (148, 124, 114), 0.46 + tone + 0.22 * gr) * (lit(-1.1 * line(eb, 0.018), 0.30) * (1 - 0.5 * line(eb, 0.009)))[..., None]; save(out + "cinder_bricks.png", br)
    g2 = 0.30 * hills(641, 2.2, 0.15, 3, N) + 0.10 * hills(642, 9, 0.12, 2, N) + 0.10 * H(643, 1.3); save(out + "old_bone.png", paint((158, 134, 106), (240, 226, 202), 0.56 + 0.26 * g2) * (lit(g2, 0.12) * (1 - 0.16 * edge))[..., None])
    n1 = 0.10 * H(651, 1.3, 1) + 0.05 * H(652, 7, 1, 3); fr = line(e - 0.06, 0.012); fe = rusty(H, 0.52 + 0.9 * n1 + 0.12 * (1 - y), 653); riv = np.zeros((N, N)); hi = np.zeros((N, N))
    for cx in (0.13, 0.87):
        for cy in (0.13, 0.87): d = np.hypot(x - cx, y - cy); riv = np.maximum(riv, np.clip((0.042 - d) / 0.006, 0, 1)); hi = np.maximum(hi, np.exp(-(np.hypot(x - cx + 0.012, y - cy + 0.012) / 0.018) ** 2))
    fe = fe * (1 - 0.38 * fr - 0.40 * edge)[..., None]; fe = fe + (rusty(H, 0.74 + n1, 657) - fe) * riv[..., None]; fe = fe + 70 * hi[..., None]; save(out + "fetter_iron_block.png", fe)
    dg = np.minimum(np.abs((x + y) * 4 % 1 - 0.5), 1); dh = np.abs((x - y) * 4 % 1 - 0.5); pl = rusty(H, 0.40 + 0.8 * n1 + 0.20 * np.clip(line(dg, 0.10) * (np.floor((x - y) * 4) % 2 == 0) + line(dh, 0.10) * (np.floor((x + y) * 4) % 2 == 0), 0, 1), 661, -0.04); save(out + "fetter_plate.png", pl * (1 - 0.45 * edge - 0.14 * line(e - 0.03, 0.010))[..., None])
    R = np.hypot(x - .5, y - .5); la = rusty(H, 0.5 + 0.9 * n1, 671); glow = np.exp(-(R / 0.30) ** 2); pane = (np.abs(x - .5) < 0.33) & (np.abs(y - .5) < 0.33); bar = (np.abs(x - .5) < 0.030) | (np.abs(np.abs(x - .5) - 0.17) < 0.022) | (np.abs(y - .5) < 0.022); em = paint((216, 78, 20), (255, 232, 170), 0.15 + 0.95 * glow + 0.08 * H(672, 3)); la[pane & ~bar] = em[pane & ~bar]; save(out + "ember_lamp.png", la * (1 - 0.35 * edge)[..., None])
    from world import cells
    try: d1, d2, *_ = cells(681, 13, N); gap = (d2 - d1) / N
    except Exception: gap = np.abs(H(681, 1.6)) * 0.1
    crust = paint((34, 26, 28), (92, 74, 70), 0.42 + 0.24 * gr) * lit(np.clip(gap * 9, 0, 1), 0.5)[..., None]; h2 = np.clip(1 - gap / 0.050, 0, 1); save(out + "hot_cinder.png", crust * (1 - 0.4 * h2)[..., None]); save(out + "hot_cinder_glow.png", paint((226, 66, 12), (255, 236, 160), h2 ** 1.3), np.clip(h2 * 1.7 - 0.12, 0, 1))
    bars = np.zeros((N, N)); col_ = np.zeros((N, N, 3)); base = rusty(H, 0.55 + 0.9 * n1, 691)
    for cx in (0.125, 0.375, 0.625, 0.875): d = np.abs(x - cx); m = d < 0.062; col_[m] = (base * (0.45 + 0.85 * np.sqrt(np.clip(1 - (d / 0.062) ** 2, 0, 1)))[..., None])[m]; bars[m] = 1
    for cy in (0.20, 0.70): d = np.abs(y - cy); m = d < 0.055; col_[m] = (base * (1.15 - 6 * np.abs(y - cy + 0.012))[..., None])[m]; bars[m] = 1
    lk = (np.hypot(x - .5, y - .45) < 0.13); col_[lk] = (base * 1.1)[lk]; bars[lk] = 1; kh = (np.hypot(x - .5, y - .43) < 0.035) | ((np.abs(x - .5) < 0.016) & (y > .43) & (y < .52)); col_[kh] = (255, 190, 100); save(out + "fetter_bars.png", col_, bars)
    rail = np.zeros((N, N)); rc = np.zeros((N, N, 3)); rb = rusty(H, 0.60 + 0.8 * n1, 693)                                  # two chains, and an upright where two panes meet
    for cy in (0.27, 0.77):
        for k in range(-1, 5):
            c = (k + 0.5) / 4; flat = k % 2 == 0; d = np.abs(np.hypot((x - c) / (0.155 if flat else 0.15), (y - cy) / (0.085 if flat else 0.030)) - 0.80); m = d < (0.24 if flat else 0.9); rc[m] = (rb * (1.25 - 1.6 * d)[..., None])[m]; rail[m] = 1
    d = np.abs(x - 0.5); m = d < 0.063; rc[m] = (rb * (0.55 + 0.75 * np.sqrt(np.clip(1 - (d / 0.063) ** 2, 0, 1)))[..., None])[m]; rail[m] = 1; save(out + "fetter_rail.png", rc, rail)
    tr = rusty(H, 0.56 + 0.7 * n1 + 0.18 * np.sin(t2 * 2 * x), 701)
    for v, w in ((0.30, 0.02), (0.36, 0.01), (0.80, 0.02), (0.88, 0.01)): tr *= (1 - 0.45 * line(y - v, w))[..., None]
    ey_ = np.exp(-((((x * 4) % 1 - 0.5) / 0.13) ** 2 + ((y - 0.58) / 0.05) ** 2)); tr = tr + (np.array((255, 184, 92)) - tr) * np.clip(ey_ * 1.3, 0, 1)[..., None]; save(out + "iron_weight.png", tr); save(out + "scales.png", rusty(H, 0.60 + 0.7 * n1 + 0.14 * np.sin(t2 * 2 * x), 711, 0.05) * (1 - 0.3 * line((y * 5) % 1 - 0.5, 0.05))[..., None])
def chain_tex(path):
    """Two views of the same chain, half a link apart: the upper half face on, the lower half edge on."""
    W, h_ = 512, 128; y, x = np.mgrid[0:h_, 0:W] + 0.5; out, al = np.zeros((h_ * 1, W, 3)), np.zeros((h_, W)); nz = cv2.GaussianBlur(np.random.default_rng(4).normal(0, 1, (h_, W)), (0, 0), 7) * 9
    def ring_(cx, cy, flat_, L=112, w=19, r=8):
        nonlocal out, al
        for sx in (-W, 0, W):
            dx, dy = x - cx - sx, y - cy; d = np.hypot(np.hypot(np.maximum(np.abs(dx) - (L - w), 0), dy) - w, 0) if not flat_ else np.hypot(np.maximum(np.abs(dx) - L, 0), dy); k = np.sqrt(np.clip(1 - (d / r) ** 2, 0, 1)); m = d < r; t = np.clip(0.20 + 0.62 * k - 0.010 * dy + 0.10 * nz, 0, 1); c = paint((22, 19, 21), (150, 142, 142), t); ru = np.clip(0.34 + 0.4 * nz, 0, 0.7)[..., None]; c = c + (paint((44, 20, 13), (148, 80, 42), t) - c) * ru; out[m] = c[m]; al[m] = 1
    H2 = h_ / 4
    ring_(0, H2, False); ring_(W / 2, H2, False); ring_(W / 4, H2, True, 100); ring_(3 * W / 4, H2, True, 100)
    ring_(W / 4, 3 * H2, False); ring_(3 * W / 4, 3 * H2, False); ring_(0, 3 * H2, True, 100); ring_(W / 2, 3 * H2, True, 100); save(path, out, al)

TEXT = {
 "block.ssbleach.fetter_rail": "Fetter Rail", "dimension.ssbleach.the_plummet.caught": "The chains catch you. There are still gates to open.",
 "block.ssbleach.cinder_rock": "Cinder Rock", "block.ssbleach.bone_rock": "Bone Rock", "block.ssbleach.ember_vein": "Ember Vein", "block.ssbleach.packed_ash": "Packed Ash", "block.ssbleach.cinder_bricks": "Cinder Bricks", "block.ssbleach.old_bone": "Old Bone", "block.ssbleach.fetter_iron_block": "Block of Fetter Iron", "block.ssbleach.fetter_plate": "Fetter Plate", "block.ssbleach.ember_lamp": "Ember Lamp", "block.ssbleach.hot_cinder": "Hot Cinder", "block.ssbleach.fetter_bars": "Fetter Bars", "block.ssbleach.iron_weight": "Iron Weight", "block.ssbleach.scales": "Scales",
 "block.ssbleach.iron_weight.kept": "They won't let you take it while they're still up.", "block.ssbleach.iron_weight.taken": "It's as heavy as it looks. Drag it down to the scales.", "block.ssbleach.iron_weight.one": "You can't manage two.", "block.ssbleach.iron_weight.back": "The weight slides off its chain. It's gone back to where you found it.",
 "block.ssbleach.scales.empty": "The scales are up. They want something heavy.", "block.ssbleach.scales.open": "The scales go down, and the gate comes up. Gates left: %s", "block.ssbleach.scales.last": "The last gate opens. A long way down, something shifts its grip.",
 "biome.ssbleach.the_plummet": "The Plummet", "dimension.ssbleach.the_plummet": "The Plummet", "quest.shadowslave.dimension.ssbleach.the_plummet": "the Plummet",
 "entity.ssbleach.tethered": "Tethered", "entity.ssbleach.omoshi": "Omoshi, Who Holds It Up", "item.ssbleach.tethered_spawn_egg": "Tethered Spawn Egg", "item.ssbleach.omoshi_spawn_egg": "Omoshi Spawn Egg",
 "entity.ssbleach.omoshi.comes": "The floor of the pit gets up.", "entity.ssbleach.omoshi.heavy": "Everything starts to lean towards it. Get behind one of the great chains!", "entity.ssbleach.omoshi.tolls": "Both fists go up. Jump the rings!", "entity.ssbleach.omoshi.lock": "One of its locks breaks. The other hand is still chained.", "entity.ssbleach.omoshi.falls": "Both locks are broken, and it can't hold itself up. Hit the keyhole!", "entity.ssbleach.omoshi.up": "The chains pull it upright again. The locks have closed.",
 "entity.ssbleach.omoshi.beaten": "The lock on its head falls open. For a moment every chain in the shaft goes slack, and then, somewhere far above you, something catches them.",
 "item.ssbleach.fetter_iron": "Fetter Iron", "item.ssbleach.plumb_line": "Plumb Line", "item.ssbleach.plumb_line.desc": "Hold right-click to let it hang, and follow it down to the Plummet, or back home. A hit tangles it.", "item.ssbleach.plumb_line.broken": "The line tangles.", "item.ssbleach.plumb_line.not_here": "It just hangs there. There's no way down from here.", "item.ssbleach.plumb_line.awake": "It swings about and won't settle. Somebody in the Long Watch is still awake.", "item.ssbleach.plumb_line.rank": "It pulls so hard that you have to let go. Come back when you're Supreme.",
 "item.ssbleach.deadweight": "Deadweight", "item.ssbleach.deadweight.desc": "Right-click to throw it, for %s essence. Whoever it hits is dragged to you. If it hits a wall, or something too heavy to drag, you go there instead.", "item.ssbleach.deadweight.empty": "You need %s essence to throw it.", "memory.ssbleach.deadweight": "Deadweight", "memory.ssbleach.deadweight.desc": "The smallest thing Omoshi was carrying. It hits hard, and very little can push you around while you hold it.",
 "item.ssbleach.shihakusho.rivets": "Riveted %s of %s times: +1 armor and +1 toughness each",
}
CHAPTER = {"id": "ssbleach_plummet", "title": "The Plummet", "icon": "ssbleach:fetter_iron", "entries": [
  entry("Further Down", "This is the hell under Hueco Mundo: a shaft where people who couldn't put something down were sent to carry it. It's **optional**, and it's the hardest place so far.", "", "You need to have **beaten Meridian** and be **Supreme**. Make a **Plumb Line** on the Soul Forge from 3 Hourglass Steel, 2 Watch Silver, an Intact Mask and a string. Hold right-click with it to go down, and again to go home."),
  entry("The Way Down", "One ledge winds down the wall **three times**. A rail of chains runs along the edge, and if you go over it while a gate is still shut, the chains catch you. Each turn ends in a gate.", "", "**Two chambers** open off each turn. The big one has an **iron weight** and a chest, and the small one has a chest. An emptied chest fills again after about two and a half days. Nobody can build or break anything here."),
  entry("Weights and Scales", "Each gate opens when there's a weight on the **scales** beside it.", "", "1. Beat whoever is guarding the weight and right-click it.", "2. Drag it down to the scales. You're **slow and can't run**, and the noise **wakes more of the dead**.", "3. Right-click the scales.", "", "If you die or leave, the weight goes back. You can fight while you drag one, and a friend can clear the way for you."),
  entry("The Tethered", "The chained dead (Great). **The lock on the chest is the weak spot.**", "", "- **Overhead smash:** slow. Step to the side.", "- **Swing:** once all the way round. Step back.", "- **Throw:** if the weight catches you, you're dragged in for a smash. Keep moving sideways, or put a rib between you.", "- **Put one down and it gets up again** after three and a half seconds with half its health. Hit it while it's on its knees and it stays down.", "", "They drop **Fetter Iron**."),
  entry("Omoshi", "It wakes when all three gates are open and you step onto the bottom. It can't leave its pit, and its stone skin halves what you do to it.", "", "- **The fist:** a ring shows where it will land. Afterwards it's **stuck for three seconds**. Hit the **lock on that wrist**, for half again as much damage, until it breaks. The floor there burns for a while.", "- Break **both** locks and it falls on its face for nine seconds. **Hit the keyhole.**", "- **The sweep:** low along the floor. Jump it.", "- **Weights from above:** leave the rings.", "- **The pull:** everything leans towards it, and then it bursts. Stand **behind one of the four great chains**.", "- **Below half health** it pounds the floor three times. **Jump each ring** as it reaches you.", "", "Everyone who fought it gets **Deadweight**."),
  entry("What It Leaves", "- **Deadweight:** throw it with right-click for 12 essence. It drags people to you, and drags you to walls and to anything too big to move.", "- **Fetter Iron:** Old Tetsu can **rivet** the robes you're wearing, up to three rounds for each piece. Each round adds 1 armor and 1 toughness. First 4 iron, then 8 iron and 3 Watch Silver, then 6 Dawn Thread (from the Falling Palace) and 6 iron."),
 ]}
LORE = {
 "the_plummet/on_arrival": ("On Arrival", "a warder", 5, ["You'll be asked what you're carrying. Most people say nothing. It's in their hands at the time.", "We don't give anyone a weight. I want that understood. We only put a chain on the one they came with, so that it doesn't get lost.", "There's a scale by every gate. You could put it down. In all my years I've never seen it done. They get as far as the scale, and look at it, and pick it up again."]),
 "the_plummet/mine": ("Mine", "a Tethered", 5, ["It was a letter. I didn't send it. That's all it was, it weighed nothing.", "I carried it for a year and it was a stone. I carried it for ten and it was this.", "Sometimes one of the others falls over, and I think, good, stay there. But they always get up. I do too. I've stopped being surprised."]),
 "the_plummet/ribs": ("What the Ribs Are", "a mason", 4, ["Nobody built the arches. We cut the ledge and there they were, one after another, all the way down.", "I counted them, out of habit. I shouldn't have. There are too many for one animal and too few for two.", "I think the shaft came first and something tried to climb it."]),
 "the_plummet/the_first_question": ("The First Question", "Third Watch, name scratched out", 4, ["It wasn't always a voice in the desert. It started down here. I've found the place. There's nothing there now, just a clean patch on the floor.", "It asked the big one first. It said: what would you give, to put that down? And the big one thought about it, and said: nothing, thank you. I'm used to it.", "I don't think it had ever been told no before. It went up through the floor of the world to find somebody who'd say yes."]),
 "the_plummet/last_gate": ("At the Last Gate", "the eleventh name", 3, ["Amane. I've carried that lamp the whole way. I put it on the scale at the last gate, and the gate opened. It was heavier than I thought.", "I've had a good look at the chains. We all assumed they were holding the big one down. They aren't. They're pulled tight from the other end.", "There's something up there, and it's falling, and this poor creature has been holding it up the whole time by itself. I'm going to climb. If you've ever wondered whose castle it is, so have I."]),
 "omoshi/what_i_said": ("What I Said", "pressed into a sheet of iron, in very large letters", 10, ["IT ASKED ME WHAT I WOULD GIVE TO PUT IT DOWN.", "I SAID IF I PUT IT DOWN IT WILL LAND ON SOMEBODY.", "IT SAID THAT THIS WAS NOT AN ANSWER.\\n\\nI SAID IT WAS THE ONLY ONE I HAD.", "NOW YOU HAVE COME AND YOU ARE SMALL AND YOU HIT VERY HARD. THAT IS GOOD.\\n\\nPLEASE GO UP AND SEE TO IT. MY ARMS ARE TIRED."]),
}
QUESTS = [("a_long_way_down", "A Long Way Down", "The eleventh name said it was a long way down. Ask Fumi what's below Hueco Mundo, make a Plumb Line on the Soul Forge, and let it hang.", "It's warm, and it smells of iron. Something is dragging something, a long way below.", "supreme", "ssbleach:plumb_line", [{"type": "flag", "tag": "ssbleach", "flag": "plummet", "text": "Enter the Plummet"}], {"coins": 250}),
 ("stay_down", "Stay Down", "The chained dead get up again. Hit them while they're on their knees.", "The last one looked at the scale before it fell. You're almost sure of it.", "supreme", "ssbleach:fetter_iron", [{"type": "kill", "entity": "ssbleach:tethered", "count": 10, "dimension": "ssbleach:the_plummet"}], {"coins": 300, "items": [{"item": "ssbleach:fetter_iron", "count": 4}]}),
 ("who_holds_it_up", "Who Holds It Up", "Drag a weight to each of the three scales and open the way to the bottom. Break the locks on its wrists, and then the one that matters.", "It wasn't holding anybody down. Look at the chains. Look which way they're pulling.", "supreme", "ssbleach:deadweight", [{"type": "flag", "tag": "ssbleach", "flag": "omoshi", "text": "Defeat Omoshi"}], {"coins": 700, "items": [{"item": "ssbleach:fetter_iron", "count": 10}]})]
for n, t, d, done, *_ in QUESTS: TEXT.update({f"quest.ssbleach.{n}.title": t, f"quest.ssbleach.{n}.desc": d, f"quest.ssbleach.{n}.done": done})

def lathes(folder):
    from town import Obj
    def turned(name, prof, sides=32): o = Obj(); top = max(h for _, h in prof); o.lathe(prof, sides); o.t = [(u, 1 - v[1] / top) for (u, _), v in zip(o.t, o.v)]; o.save(folder, name)
    bob = lambda y, k: [(r * k, y + h * k) for r, h in ((0.0, 1.62), (0.10, 1.60), (0.14, 1.50), (0.10, 1.40), (0.13, 1.33), (0.27, 1.24), (0.33, 1.10), (0.42, 1.08), (0.44, 1.00), (0.42, 0.92), (0.36, 0.90), (0.42, 0.45), (0.52, 0.43), (0.54, 0.32), (0.52, 0.21), (0.46, 0.19), (0.47, 0.05), (0.44, 0.0))]
    ped = [(0.46, 0.10), (0.44, 0.06), (0.46, 0.0), (0.0, 0.0)]; turned("iron_weight", bob(0.10, 0.94) + ped); turned("iron_weight_gone", [(0.0, 0.12), (0.30, 0.12), (0.34, 0.16), (0.44, 0.16), (0.46, 0.10)] + ped[1:])
    pan = lambda y: [(0.10, y + 0.03), (0.40, y + 0.08), (0.56, y + 0.22), (0.60, y + 0.22), (0.58, y + 0.12), (0.44, y - 0.02), (0.14, y - 0.10)]; post = [(0.10, 0.62), (0.15, 0.58), (0.15, 0.50), (0.09, 0.46), (0.10, 0.24), (0.20, 0.20), (0.22, 0.12), (0.42, 0.08), (0.44, 0.0), (0.0, 0.0)]
    turned("scales", [(0.0, 1.0)] + pan(0.97) + post); turned("scales_full", bob(0.80, 0.74) + pan(0.77)[1:] + post)

def build(res):
    A_, D = os.path.join(res, "assets/ssbleach"), os.path.join(res, "data/ssbleach"); B = lambda n: "ssbleach:block/" + n
    def put(base, path, obj): p = os.path.join(base, path); os.makedirs(os.path.dirname(p), exist_ok=True); json.dump(obj, open(p, "w", encoding="utf-8"), ensure_ascii=False, indent=2)
    textures(os.path.join(A_, "textures/block/")); chain_tex(os.path.join(A_, "textures/entity/chain.png"))
    def cube(n, model, state=None): put(A_, f"models/block/{n}.json", model); put(A_, f"models/item/{n}.json", {"parent": B(n)}); put(A_, f"blockstates/{n}.json", state or {"variants": {"": {"model": B(n)}}})
    every = lambda n: {"parent": "minecraft:block/cube_all", "textures": {"all": B(n)}}; turns = lambda n: {"variants": {"": [{"model": B(n), **({"y": k} if k else {})} for k in (0, 90, 180, 270)]}}
    for n in ("cinder_rock", "bone_rock", "packed_ash", "old_bone"): cube(n, every(n), turns(n))
    for n in ("cinder_bricks", "fetter_iron_block", "fetter_plate", "ember_lamp"): cube(n, every(n))
    face = lambda t: {f: {"texture": t, "cullface": f} for f in ("north", "south", "east", "west", "up", "down")}
    for n in ("ember_vein", "hot_cinder"): cube(n, {"parent": "minecraft:block/block", "render_type": "minecraft:cutout_mipped", "textures": {"all": B(n), "glow": B(n + "_glow"), "particle": B(n)}, "elements": [{"from": [0, 0, 0], "to": [16, 16, 16], "faces": face("#all")}, {"from": [0, 0, 0], "to": [16, 16, 16], "shade": False, "faces": face("#glow"), "forge_data": {"block_light": 15, "sky_light": 15, "ambient_occlusion": False}}]}, turns(n))
    for part in ("post", "post_ends", "cap", "cap_alt", "side", "side_alt"): put(A_, f"models/block/plummet/rail_{part}.json", {"parent": f"minecraft:block/iron_bars_{part}", "render_type": "minecraft:cutout_mipped", "textures": {"bars": B("fetter_rail"), "edge": B("fetter_rail"), "particle": B("fetter_rail")}})
    W = lambda p, **k: {"model": "ssbleach:block/plummet/rail_" + p, **k}; no = dict(north="false", south="false", east="false", west="false"); put(A_, "blockstates/fetter_rail.json", {"multipart": [{"apply": W("post_ends")}, {"when": no, "apply": W("post")}] + [{"when": {**no, d: "true"}, "apply": W(p, **k)} for d, p, k in (("north", "cap", {}), ("east", "cap", {"y": 90}), ("south", "cap_alt", {}), ("west", "cap_alt", {"y": 90}))] + [{"when": {d: "true"}, "apply": W(p, **k)} for d, p, k in (("north", "side", {}), ("east", "side", {"y": 90}), ("south", "side_alt", {}), ("west", "side_alt", {"y": 90}))]})
    cube("fetter_bars", {**every("fetter_bars"), "render_type": "minecraft:cutout_mipped"})
    mesh = os.path.join(A_, "models/block/plummet"); os.makedirs(mesh, exist_ok=True); lathes(mesh)
    for n, skin in (("iron_weight", "iron_weight"), ("iron_weight_gone", "iron_weight"), ("scales", "scales"), ("scales_full", "iron_weight")): put(A_, f"models/block/plummet/{n}.json", {"parent": "minecraft:block/block", "loader": "forge:obj", "model": f"ssbleach:models/block/plummet/{n}.obj", "flip_v": False, "automatic_culling": False, "shade_quads": False, "ambientocclusion": False, "textures": {"skin": B(skin), "particle": B("fetter_plate")}})
    P = "ssbleach:block/plummet/"; put(A_, "blockstates/iron_weight.json", {"variants": {"full=true": {"model": P + "iron_weight"}, "full=false": {"model": P + "iron_weight_gone"}}}); put(A_, "blockstates/scales.json", {"variants": {"full=true": {"model": P + "scales_full"}, "full=false": {"model": P + "scales"}}})
    for n in ("iron_weight", "scales"): put(A_, f"models/item/{n}.json", {"parent": P + n})
    for m in ("tethered", "omoshi"): put(A_, f"models/item/{m}_spawn_egg.json", {"parent": "minecraft:item/template_spawn_egg"})
    # ---- the place: solid rock, with a hole in it
    router = {k: 0.0 for k in ("barrier", "fluid_level_floodedness", "fluid_level_spread", "lava", "temperature", "vegetation", "continents", "erosion", "depth", "ridges", "vein_toggle", "vein_ridged", "vein_gap")}; n = "the_plummet"; kinds = {k: [] for k in ("monster", "creature", "ambient", "axolotls", "underground_water_creature", "water_creature", "water_ambient", "misc")}
    put(D, f"dimension_type/{n}.json", {"ultrawarm": False, "natural": False, "coordinate_scale": 1.0, "has_skylight": False, "has_ceiling": False, "ambient_light": 0.10, "fixed_time": 18000, "piglin_safe": False, "bed_works": False, "respawn_anchor_works": False, "has_raids": False, "logical_height": 240, "min_y": 0, "height": 240, "infiniburn": "#minecraft:infiniburn_overworld", "effects": "ssbleach:" + n, "monster_spawn_light_level": 0, "monster_spawn_block_light_limit": 0})
    put(D, f"dimension/{n}.json", {"type": "ssbleach:" + n, "generator": {"type": "minecraft:noise", "settings": "ssbleach:" + n, "biome_source": {"type": "minecraft:fixed", "biome": "ssbleach:" + n}}})
    put(D, f"worldgen/noise_settings/{n}.json", {"sea_level": 0, "disable_mob_generation": True, "aquifers_enabled": False, "ore_veins_enabled": False, "legacy_random_source": False, "default_block": {"Name": "ssbleach:cinder_rock"}, "default_fluid": {"Name": "minecraft:air"}, "noise": {"min_y": 0, "height": 240, "size_horizontal": 1, "size_vertical": 2}, "noise_router": {**router, "initial_density_without_jaggedness": 1.0, "final_density": 1.0}, "spawn_target": [], "surface_rule": {"type": "minecraft:condition", "if_true": {"type": "minecraft:vertical_gradient", "random_name": "minecraft:bedrock_floor", "true_at_and_below": {"above_bottom": 0}, "false_at_and_above": {"above_bottom": 5}}, "then_run": {"type": "minecraft:block", "result_state": {"Name": "minecraft:bedrock"}}}})
    put(D, f"worldgen/configured_feature/{n}.json", {"type": "ssbleach:" + n, "config": {}}); put(D, f"worldgen/placed_feature/{n}.json", {"feature": "ssbleach:" + n, "placement": []})
    put(D, f"worldgen/biome/{n}.json", {"has_precipitation": False, "temperature": 1.0, "downfall": 0.0, "effects": {"sky_color": 0x0A0808, "fog_color": 0x2A160C, "water_color": 0x5A4038, "water_fog_color": 0x20140E, "ambient_sound": "minecraft:ambient.basalt_deltas.loop", "particle": {"options": {"type": "minecraft:white_ash"}, "probability": 0.012}}, "spawners": kinds, "spawn_costs": {}, "carvers": {}, "features": [["ssbleach:" + n]]})
    # ---- creatures, loot, lore, quests
    C = lambda n, rank, cl, **k: put(D, f"creatures/{n}.json", {"entity": "ssbleach:" + n, "family": "undead", "rank": rank, "class": cl, **k}); C("tethered", "great", "demon"); C("omoshi", "cursed", "titan", boss=True); put(D, "kill_essence/plummet.json", {"entities": {"ssbleach:tethered": 38, "ssbleach:omoshi": 340}})
    for k, (title, by, w, pages) in LORE.items(): put(D, f"lore_books/{k}.json", {"title": title, "author": by, "areas": ["ssbleach:" + k.split("/")[0]], "weight": w, "pages": pages})
    au = json.load(open(os.path.join(D, "lore_people/unnamed.json"))); au["authors"] = sorted(set(au["authors"]) | {b for _, b, _, _ in LORE.values()}); put(D, "lore_people/unnamed.json", au); before = "let_her_sleep"
    for i, (q, _, _, _, rank, icon, obj, rew) in enumerate(QUESTS): put(D, f"quests/{q}.json", {"type": "story", "order": 9400 + i * 10, "requires": ["ssbleach:" + before], "min_rank": rank, "icon": icon, "objectives": obj, "rewards": rew}); before = q
    count = lambda a, b: {"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": a, "max": b}}; loot = {"function": "minecraft:looting_enchant", "count": {"type": "minecraft:uniform", "min": 0, "max": 1}}; hit = {"condition": "minecraft:killed_by_player"}; odds = lambda c, m: {"condition": "minecraft:random_chance_with_looting", "chance": c, "looting_multiplier": m}
    pool = lambda item, *fn, when=(): {"rolls": 1, "entries": [{"type": "minecraft:item", "name": item, "functions": list(fn)}], "conditions": list(when)}; ent = lambda n, *p: put(D, f"loot_tables/entities/{n}.json", {"type": "minecraft:entity", "pools": list(p)})
    ent("tethered", pool("ssbleach:fetter_iron", count(1, 1), loot, when=(hit, odds(0.65, 0.1))), pool("ssbleach:reishi_dust", count(2, 4), loot), pool("ssbleach:intact_mask", when=(hit, odds(0.08, 0.03))))
    ent("omoshi", pool("ssbleach:fetter_iron", count(12, 16)), pool("ssbleach:watch_silver", count(4, 6)), pool("ssbleach:hourglass_steel", count(4, 6)), pool("ssbleach:reishi_dust", count(24, 36)), pool("shadowslave:fallen_soul_shard", count(7, 10)))
    item = lambda n, w, a, b: {"type": "minecraft:item", "name": n, "weight": w, "functions": [count(a, b)]}
    put(D, "loot_tables/chests/plummet.json", {"type": "minecraft:chest", "pools": [{"rolls": {"type": "minecraft:uniform", "min": 5, "max": 8}, "entries": [item("ssbleach:fetter_iron", 12, 1, 3), item("ssbleach:watch_silver", 7, 1, 2), item("ssbleach:hourglass_steel", 6, 1, 2), item("ssbleach:reishi_dust", 12, 6, 14), item("ssbleach:soul_candy", 12, 2, 6), item("shadowslave:fallen_soul_shard", 9, 2, 4), item("ssbleach:intact_mask", 6, 1, 1), item("minecraft:golden_apple", 5, 1, 2), item("minecraft:netherite_scrap", 3, 1, 1)]}]})
    alive = [{"condition": "minecraft:survives_explosion"}]; stones = ("cinder_rock", "bone_rock", "ember_vein", "cinder_bricks", "old_bone", "fetter_iron_block", "fetter_plate", "ember_lamp", "hot_cinder")
    for q in stones + ("packed_ash",): put(D, f"loot_tables/blocks/{q}.json", {"type": "minecraft:block", "pools": [pool("ssbleach:" + q, when=alive)]})
    T = os.path.join(res, "data/minecraft/tags/blocks")
    def tag(p, *n): q = os.path.join(T, p + ".json"); o = json.load(open(q))["values"] if os.path.exists(q) else []; put(T, p + ".json", {"replace": False, "values": sorted(set(o) | {"ssbleach:" + k for k in n})})
    tag("mineable/pickaxe", *stones); tag("mineable/shovel", "packed_ash")
    R = lambda n, pat, key, k=1: put(D, f"recipes/{n}.json", {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": pat, "key": {a: {"item": b} for a, b in key.items()}, "result": {"item": "ssbleach:" + n, "count": k}}); K = {"C": "ssbleach:cinder_rock"}; F = {"F": "ssbleach:fetter_iron"}
    R("cinder_rock", ["PPP", "PDP", "PPP"], {"P": "ssbleach:pale_stone", "D": "minecraft:magma_block"}, 8); R("cinder_bricks", ["CC", "CC"], K, 4); R("bone_rock", ["CBC", "BCB"], {**K, "B": "minecraft:bone"}, 3); R("old_bone", ["BB", "BB"], {"B": "minecraft:bone_block"}, 4); R("ember_vein", ["CMC", "MCM"], {**K, "M": "minecraft:magma_cream"}, 3); R("hot_cinder", ["MCM"], {**K, "M": "minecraft:magma_block"}, 2); R("packed_ash", ["GDG"], {"G": "minecraft:gravel", "D": "minecraft:gray_dye"}, 2)
    R("fetter_iron_block", ["FF", "FF"], F); R("fetter_plate", ["III", "CCC"], {**K, "I": "minecraft:iron_ingot"}, 6); R("ember_lamp", ["ICI", "CGC", "ICI"], {**K, "I": "minecraft:iron_nugget", "G": "minecraft:glowstone"}, 4); put(D, "recipes/fetter_iron.json", {"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": [{"item": "ssbleach:fetter_iron_block"}], "result": {"item": "ssbleach:fetter_iron", "count": 4}})

ALL = {"tethered": tethered, "omoshi": omoshi, "sinker": sinker}
if __name__ == "__main__":
    if "blocks" in sys.argv: textures(sys.argv[1] + "/assets/ssbleach/textures/block/")
    for n in ([a for a in sys.argv[2:] if a != "blocks"] or ([] if "blocks" in sys.argv else ALL)):
        g, paints, *rest = ALL[n](); d = sculpt(g, paints, *rest, sys.argv[1] + "/assets/ssbleach/", n); [preview(d, f"/tmp/{n}_{y}.png", y, 900) for y in (30, 150)]
