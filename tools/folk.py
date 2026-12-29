"""Sculpts the people of the Seireitei, and the straw dummy in its yard. All of them are our own characters.
Soft shapes are skin, hard ones are cloth and things they carry, and the "light" group is used for hair."""
import math, sys
import numpy as np
from sculpt import A, cone, ball, sheet, Figure, build, preview, noise3, smooth, mix, unit

def both(f, g): return lambda p: np.maximum(f(p), g(p))
def minus(f, g): return lambda p: np.maximum(f(p), -g(p))
def above(y): return lambda p: y - p[:, 1]
def below(y): return lambda p: p[:, 1] - y
def flat(f, k):
    """Squeezes a shape front to back."""
    def g(p): q = p.copy(); q[:, 2] = q[:, 2] / k; return f(q) * min(1, k)
    return g
def pleats(f, axis, amount, count, top, seed=0):
    """Folds that deepen towards the hem."""
    def g(p):
        x, z = p[:, 0] - axis[0], p[:, 2] - axis[1]; a = np.arctan2(z, x); return f(p) - amount * smooth(top, top - 9, p[:, 1]) * np.sin(count * a + seed + 0.09 * p[:, 1])
    return g
def ring(c, R, r, squash=1.0):
    c = A(*c)
    def f(p): q = p - c; q[:, 2] /= squash; return np.hypot(np.hypot(q[:, 0], q[:, 2]) - R, q[:, 1]) - r
    return f

def person(robe, under, belt, skin, hair, style, iris=(70, 60, 60), wide=1.0, legs="hakama", trousers=None, coat=None, coat_trim=(60, 74, 104), apron=None, sleeves=True, beard=None, old=False, soft=False, band=None, prop=None, seed=1):
    trousers = trousers or robe; f = Figure(0.35); f.matte = True; f.rig = []; B = f.bone; w = wide
    root = B("root", None, (0, 14, 0)); chest = B("chest", root, (0, 16.5, 0)); head = B("head", chest, (0, 25.2, 0.2))
    # head
    f.flesh(head, ball((0, 28.6, 0.1), (2.65, 2.95, 2.85))); f.flesh(head, ball((0, 27.0, -0.75), (1.95, 1.75, 1.9))); f.flesh(head, ball((0, 25.95, -1.55), (0.85 if soft else 1.15, 0.62, 0.75)))
    f.flesh(head, cone((0, 28.3, -2.6), 0.16, (0, 27.35, -3.1), 0.27)); f.flesh(chest, cone((0, 23.6, 0.3), 1.25, (0, 26.4, 0.3), 1.12)); f.flesh(chest, ball((0, 23.2, -0.6), (2.2, 1.2, 1.4)))
    for m in (1, -1): f.flesh(head, ball((2.72 * m, 27.9, 0.35), (0.32, 0.78, 0.5), (0, 16 * m, 0))); f.flesh(head, ball((1.05 * m, 26.5, -1.7), (0.7, 0.6, 0.7)))
    # robe
    body = [ball((0, 20.8, 0.1), (4.25 * w, 4.1, 2.75 * w)), cone((0, 20, 0), 3.0 * w, (0, 14.4, 0.1), 2.75 * w)]
    k = lambda p: -0.28 * np.log(sum(np.exp(-g(p) / 0.28) for g in body)) if False else np.min([g(p) for g in body], 0)
    def torso(p):
        d = np.stack([body[0](p), flat(body[1], 0.86)(p)]); m = d.min(0); d = m - 0.6 * np.log(np.exp(-(d - m) / 0.6).sum(0)); folds = 0.1 * np.sin(1.5 * p[:, 1] + 0.9 * np.abs(p[:, 0]) + seed) * smooth(15, 18, p[:, 1]) * smooth(24, 21, p[:, 1]); v = np.maximum(np.abs(p[:, 0]) - 0.42 * (p[:, 1] - 20.2), p[:, 2] + 0.9)
        return np.maximum(d - folds, -np.maximum(v, 20.2 - p[:, 1]))
    f.horn(chest, torso)
    for m in (1, -1): f.horn(chest, flat(cone((1.75 * m, 25.0, -0.2), 0.42, (-0.5 * m, 19.2, -2.75 * w / 0.8 * 0.86), 0.36), 0.8)); f.horn(chest, cone((1.75 * m, 25.0, -0.2), 0.42, (0.4 * m, 25.3, 1.55), 0.42))
    sash = flat(cone((0, 16.7, 0), 3.42 * w, (0, 14.7, 0), 3.42 * w), 0.86); f.horn(root, both(both(sash, above(14.5)), below(16.9)))
    if belt is not None: f.horn(root, ball((0.4, 15.7, -3.05 * w), (0.8, 0.6, 0.5))); f.horn(root, cone((0.2, 15.4, -3.2 * w), 0.32, (-0.5, 12.2, -3.7 * w), 0.4)); f.horn(root, cone((0.7, 15.4, -3.2 * w), 0.3, (1.3, 12.8, -3.6 * w), 0.36))
    for s, m in (("right", 1), ("left", -1)):
        M = lambda x, y, z: (x * m, y, z); x0 = 4.1 * w + 0.3
        ua, fa, hd = B(s + "_arm", chest, M(x0, 23, 0)), B(s + "_fore", s + "_arm", M(x0 + 0.9, 17.7, 0.3)), B(s + "_hand", s + "_fore", M(x0 + 1.3, 12.7, -0.6))
        f.horn(ua, ball(M(x0 - 0.35, 22.55, 0), (1.62 * w, 1.55, 1.62 * w))); f.horn(ua, cone(M(x0 - 0.1, 22.4, 0), 1.46 * w, M(x0 + 0.9, 17.7, 0.3), 1.3 * w))
        fore = cone(M(x0 + 0.9, 17.7, 0.3), 1.28 * w, M(x0 + 1.3, 13.2, -0.5), 0.98 * w)
        if sleeves: f.horn(fa, fore); f.horn(fa, cone(M(x0 + 1.27, 13.6, -0.45), 1.12 * w, M(x0 + 1.31, 12.9, -0.55), 1.16 * w))
        else: f.flesh(fa, fore); f.horn(ua, cone(M(x0 + 0.75, 18.6, 0.25), 1.55 * w, M(x0 + 0.88, 17.9, 0.3), 1.5 * w))
        f.flesh(hd, ball(M(x0 + 1.35, 11.9, -0.75), (0.62, 0.95, 0.85)))
        for i in range(4): z = -1.35 + i * 0.42; f.flesh(hd, cone(M(x0 + 1.4, 11.4, z), 0.27, M(x0 + 1.25, 10.15 - 0.12 * (i in (1, 2)), z - 0.2), 0.22))
        f.flesh(hd, cone(M(x0 + 1.1, 12.1, -1.4), 0.3, M(x0 + 0.85, 11.1, -1.95), 0.23))
        th, sh = B(s + "_thigh", root, M(1.8 * w, 14, 0)), B(s + "_shin", s + "_thigh", M(2.0 * w, 7.6, -0.2))
        if legs == "hakama":
            leg = pleats(flat(cone(M(1.75 * w, 14.6, 0), 2.35 * w, M(2.75 * w, 0.4, 0.1), 3.35 * w), 0.95), (2.3 * w * m, 0), 0.24, 7, 14, seed + m)
            hollow = cone(M(2.2 * w, 6, 0), 1.4, M(2.75 * w, 0.4, 0.1), 2.9 * w); leg = minus(both(leg, above(1.5)), both(hollow, below(3.2)))
            f.horn(None, leg); f.rig += [(th, both(leg, above(7.7))), (sh, both(leg, below(7.7)))]
        else:
            skirt = pleats(flat(cone((0, 14.6, 0), 3.6 * w, (0, 0.4, -0.1), 3.9 * w), 0.84), (0, 0), 0.13, 9, 14, seed); half = lambda p, m=m: -p[:, 0] * m - 0.02
            f.rig += [(th, both(both(skirt, half), above(7.7))), (sh, both(both(skirt, half), below(7.7)))]
            if m == 1: f.horn(None, both(skirt, above(1.4)))
        f.flesh(sh, cone(M(2.1 * w, 4.5, 0), 1.0, M(2.1 * w, 1.4, 0.2), 0.8)); f.flesh(sh, both(ball(M(2.15 * w, 0.95, -0.9), (1.0, 0.75, 2.1)), above(0.5))); f.horn(sh, both(both(flat(cone(M(2.15 * w, -1, -0.6), 1.3, M(2.15 * w, 2, -0.6), 1.3), 1.9), above(0.05)), below(0.5)))
    if coat is not None:
        o = flat(cone((0, 24, 0.2), 3.7 * w, (0, 4.4, 0.4), 7.3 * w), 0.86); i = flat(cone((0, 24, 0.2), 3.3 * w, (0, 4.4, 0.4), 6.9 * w), 0.86); gap = lambda p: np.maximum(np.abs(p[:, 0]) - 1.5 - 0.09 * (24 - p[:, 1]), p[:, 2])
        shell = pleats(o, (0, 0), 0.22, 9, 15, 2); i = pleats(i, (0, 0), 0.22, 9, 15, 2); shell = minus(minus(both(both(shell, above(5)), below(21.5)), i), gap); f.horn(None, shell); f.rig += [(root, both(shell, below(15))), (chest, both(shell, above(15)))]
        yoke = lambda p: np.maximum(torso(p) - 0.42, np.maximum(19.8 - p[:, 1], np.maximum(np.abs(p[:, 0]) * -1 + 1.45 + 0.05 * (24 - p[:, 1]), 0 * p[:, 1] - 9) * (p[:, 2] < 0) - 9 * (p[:, 2] >= 0))); f.horn(chest, yoke)
        for s, m in (("right", 1), ("left", -1)): x0 = 4.1 * w + 0.3; f.horn(s + "_arm", ball((x0 * m - 0.25 * m, 22.45, 0), (2.02 * w, 2.05, 2.0 * w))); f.horn(s + "_arm", cone((x0 * m, 22.3, 0), 1.85 * w, ((x0 + 0.5) * m, 19.6, 0.1), 1.8 * w))
    if apron is not None:
        o = lambda p: np.maximum(np.maximum(np.minimum(torso(p), flat(cone((0, 16, -0.3), 3.6 * w, (0, 4, -0.8), 4.6 * w), 0.9)(p)) - 0.32, p[:, 2] + 1.1), np.maximum(np.abs(p[:, 0]) - np.where(p[:, 1] > 17, 2.3 * w, 3.6 * w), np.maximum(5.6 - p[:, 1], p[:, 1] - 22.3)))
        f.horn(root, both(o, below(16))); f.horn(chest, both(o, above(16)))
    # hair
    hc = lambda grow, front, low: minus(both(ball((0, 28.9, 0.35), (2.75 + grow, 2.95 + grow, 2.95 + grow)), above(low)), lambda p: np.maximum(p[:, 2] - (-0.75), p[:, 1] - front - 0.0 - 0.22 * np.abs(np.sin(1.9 * p[:, 0] + 0.6))))
    tuft = lambda a, ra, b, rb=0.06, bone=head: f.light(bone, cone(a, ra, b, rb))
    if style != "bald": f.light(head, hc(0.32, 29.9, 26.4 if style in ("short", "topknot", "messy") else 25.4))
    if style == "long":                                                                  # drawn back, falls to the waist
        f.light(head, ball((0, 28.6, 2.6), (2.1, 2.3, 1.5))); f.light(chest, flat(cone((0, 27, 2.9), 1.7, (0, 17.4, 4.3), 1.25), 0.95)); f.light(chest, cone((0, 18, 4.2), 1.25, (0.4, 13.4, 4.4), 0.12)); f.horn(chest, ring((0, 20.2, 4.05), 1.35, 0.3))
        for m in (1, -1): tuft((2.35 * m, 30, -1.6), 0.6, (2.75 * m, 24.4, -2.0), 0.08); tuft((1.1 * m, 31.2, -2.0), 0.75, (2.3 * m, 28.6, -2.9))
        tuft((0.2, 31.3, -1.9), 0.7, (-0.7, 28.9, -3.15))
    if style == "bun":
        f.light(head, ball((0, 31.2, 2.4), (1.6, 1.5, 1.5))); f.horn(head, cone((-2.6, 32.2, 2.2), 0.13, (2.6, 30.7, 2.7), 0.13)); f.horn(head, ball((-2.7, 32.25, 2.2), 0.34))
        for m in (1, -1): tuft((0.4 * m, 31.6, -1.4), 0.7, (2.7 * m, 28.2, -1.9), 0.12)
    if style == "topknot": f.light(head, cone((0, 31.4, 0.9), 0.75, (0, 33.0, 1.9), 0.6)); f.light(head, ball((0, 33.2, 2.2), (0.7, 0.8, 0.9))); f.horn(head, ring((0, 32.1, 1.35), 0.62, 0.22))
    if style in ("short", "messy"):
        r = np.random.default_rng(seed)
        for i in range(16 if style == "messy" else 11):
            a = r.uniform(-math.pi, math.pi); e = r.uniform(0.15, 1.2); d = A(math.cos(e) * math.sin(a), math.sin(e), -math.cos(e) * math.cos(a)); c = A(0, 28.9, 0.3); L = r.uniform(0.7, 1.5) * (1.3 if style == "messy" else 0.8)
            if d[2] < -0.5 and d[1] < 0.6: continue
            tuft(tuple(c + d * 2.7), 0.75, tuple(c + d * (3.0 + L) + A(0, -0.5, 0.35)))
        for x in (-1.7, -0.7, 0.3, 1.3): tuft((x, 31.0, -1.9), 0.62, (x * 1.1 + 0.45, 29.35, -3.15))
    if band is not None: f.horn(head, both(both(ball((0, 28.9, 0.3), (3.16, 3.4, 3.4)), above(29.55)), below(30.5))); f.horn(head, cone((0.3, 30, 3.5), 0.3, (1.5, 28.4, 4.5), 0.22)); f.horn(head, cone((-0.2, 30, 3.5), 0.3, (-0.9, 28.0, 4.4), 0.2))
    if beard is not None:
        f.light(head, minus(minus(ball((0, 26.1, -1.5), (2.15, 1.7, 1.75)), ball((0, 26.75, -3.4), (0.75, 0.2, 1.0))), above(27.1))); f.light(head, cone((0, 25.6, -2.4), 1.15, (0, 22.6, -2.9), 0.12))
        for m in (1, -1): f.light(head, cone((0.2 * m, 27.0, -3.0), 0.28, (1.6 * m, 26.5, -2.5), 0.12))
    hx = 4.1 * w + 1.65
    before = len(f.hard)
    if prop == "sword":
        f.horn(root, cone((-3.7 * w, 15.8, -3.4), 0.42, (-4.4 * w, 11.2, 9.6), 0.36)); f.horn(root, cone((-3.4 * w, 17.3, -7.4), 0.38, (-3.65 * w, 15.95, -3.7), 0.4)); f.horn(root, both(ball((-3.66 * w, 16.0, -3.75), (1.05, 1.05, 0.95)), lambda p: np.abs((p - A(-3.66 * w, 16.0, -3.75)) @ unit(A(-0.05, -0.33, 0.94))) - 0.16))
    if prop == "hammer": f.horn("right_hand", cone((hx, 11.1, 3.2), 0.36, (hx, 11.1, -6.6), 0.36)); f.horn("right_hand", lambda p: np.max(np.abs((p - A(hx, 11.1, -6.4)) / A(1, 1, 1)) - A(1.15, 2.1, 1.15), axis=1) - 0.25)
    if prop == "book": f.horn("left_hand", lambda p: np.max(np.abs(p - A(-hx + 0.5, 11.2, -2.0)) - A(0.62, 2.6, 2.0), axis=1) - 0.12)
    if prop == "spear": f.horn("right_hand", cone((hx, 0.3, -1.1), 0.34, (hx, 37, -1.1), 0.3)); f.horn("right_hand", flat(cone((hx, 37, -1.1), 0.75, (hx, 43, -1.1), 0.05), 1.0)); f.horn("right_hand", ball((hx, 36.8, -1.1), (0.75, 0.45, 0.75)))
    f.carried = f.hard[before:]                                                             # sculpted by itself: see held.py
    if style == "hat": f.horn(head, lambda p: np.maximum(np.abs((p[:, 1] - 33.4) * 0.86 + np.hypot(p[:, 0], p[:, 2] - 0.2) * 0.5) - 0.24, np.hypot(p[:, 0], p[:, 2] - 0.2) - 6.7))
    glasses = style == "bun" and old
    if glasses:
        for m in (1, -1):
            c = A(1.1 * m, 28.2, -3.0); f.horn(head, lambda p, c=c: np.hypot(np.hypot(p[:, 0] - c[0], p[:, 1] - c[1]) - 0.82, p[:, 2] - c[2]) - 0.1); f.horn(head, cone((1.9 * m, 28.3, -2.9), 0.09, (2.8 * m, 28.4, 0.2), 0.09))
        f.horn(head, cone((-0.3, 28.35, -3.15), 0.09, (0.3, 28.35, -3.15), 0.09))
    C = {k2: A(*v) for k2, v in dict(robe=robe, under=under, belt=belt or robe, skin=skin, hair=hair, trousers=trousers, trim=coat_trim).items()}
    def paint(p, n, kind, edge):
        x, y, z = p.T; ax = np.abs(x); c = np.broadcast_to(C["skin"], p.shape).copy()
        blush = np.exp(-((ax - 1.5) ** 2 + (y - 27.2) ** 2) / 0.5) * (z < -1); c = mix(c, C["skin"] * A(1.0, 0.74, 0.7), 0.45 * blush); c = mix(c, C["skin"] * 0.8, 0.12 * np.clip(noise3(p, 1.6, seed + 3), 0, 1))
        front = (z < -1.2) & (y > 25) & (kind == 0)
        ey = 28.15; ex = 1.08; ew = 0.68 if soft else 0.6; eh = 0.44 if soft else 0.32
        if old: eh *= 0.72
        u, v = (ax - ex) / ew, (y - ey) / eh; lid = 0.92 * (1 - u ** 2); eye = front & (np.abs(u) < 1) & (v < lid) & (v > -0.85 * (1 - u ** 2)); c[eye] = (246, 244, 240); ir = np.hypot((ax - ex + 0.03) / 0.3, (y - ey - 0.01) / 0.36); c[eye & (ir < 1)] = iris; c[eye & (ir < 0.5)] = (18, 16, 20); hl = np.hypot(x - np.sign(x) * ex + 0.1, y - ey - 0.12) < 0.09; c[eye & hl] = 255
        up = np.exp(-((v - lid) / 0.26) ** 2) * (np.abs(u) < 1.12); c = mix(c, (30, 22, 24), np.clip(up * 1.5, 0, 1) * front); low = np.exp(-((v + 0.85 * (1 - u ** 2)) / 0.22) ** 2) * (np.abs(u) < 0.9); c = mix(c, C["skin"] * 0.62, 0.5 * low * front)
        brow = np.exp(-((y - 29.15 - 0.10 * (1 - ((ax - 1.1) / 0.8) ** 2)) / (0.1 if soft else 0.15)) ** 2) * (np.abs(ax - 1.15) < 0.82); c = mix(c, C["hair"] * 0.75, np.clip(1.3 * brow, 0, 1) * front)
        mouth = np.exp(-((y - 26.42 - 0.10 * ax ** 2) / 0.075) ** 2) * (ax < 0.78); c = mix(c, (128, 58, 54), np.clip(mouth, 0, 1) * front * 0.85); c = mix(c, C["skin"] * A(0.95, 0.66, 0.62), np.exp(-((y - 26.2) / 0.14) ** 2 - (ax / 0.6) ** 2) * front * 0.55)
        if old: wr = np.exp(-((np.abs(ax - 1.0 - 0.45 * (27.4 - y)) - 0.0) / 0.07) ** 2) * (y < 27.4) * (y > 26.2) + np.exp(-((y - 27.45 + 0.1 * u ** 2) / 0.06) ** 2) * (np.abs(u) < 0.9); c = mix(c, C["skin"] * 0.7, np.clip(wr, 0, 1) * front * 0.7)
        weave = 0.5 + 0.5 * np.sin(p @ A(9, 14, 9)); t = noise3(p, 3, seed + 8); cl = np.where(((y < 14.5) & (ax < 4.75 * w) | (y < 11))[:, None], C["trousers"], C["robe"]); cl = cl * (1 + 0.09 * t + 0.03 * (weave - 0.5))[:, None]
        slot = lambda q: kind == 1
        collar = kind == 1
        d = np.stack([g(p) for g in ()] or [np.full(len(p), 9.0)])[0]
        line = 1.75 - (25.0 - y) * 0.388; co = (y > 20.5) & (y < 26.3) & (z < -0.4) & (np.abs(ax - np.abs(line)) < 0.62) | (y > 24.5) & (y < 26.3) & (np.hypot(x, z - 0.2) < 2.35); cl[co] = C["under"] * (1 - 0.05 * np.abs(t[co]))[:, None]
        sash_ = (y > 14.45) & (y < 16.95) & (np.hypot(x, z / 0.86) < 4.35 * w); knot = (z < -2.9 * w) & (y > 11.6) & (y < 16.6) & (x > -1.1) & (x < 1.9); s2 = (sash_ | knot) & (kind == 1); cl[s2] = C["belt"] * (0.93 + 0.1 * np.sin(5 * y[s2]))[:, None]
        cl[(y < 1.35) & (kind == 1)] = (168, 132, 82)
        cuff = (y < 13.7) & (y > 12.6) & (ax > 4.6 * w) & (kind == 1); cl[cuff] = C["under"]
        if coat is not None:
            r2 = np.hypot(x, z / 0.86); lim = (3.5 + (24 - y) * 0.1837) * w; on = (kind == 1) & (y > 4.8) & (y < 21.6) & (r2 > lim - 0.28) & (ax < 7.6 * w) & ~((z < 0) & (ax < 1.45)) | (kind == 1) & (y > 19.7) & (y < 25.2) & (ax > 1.4) & (torso(p) > 0.2); on |= (kind == 1) & (np.linalg.norm((p * A(0, 1, 1) + A(1, 0, 0) * ax[:, None] - A(4.1 * w + 0.05, 22.45, 0)) / A(2.02 * w, 2.05, 2.0 * w), axis=1) > 0.93) & (y > 20.2) & (ax > 3.4)
            on &= ~((ax > 4.0 * w) & (y < 20.2) & (np.hypot(ax - (4.1 * w + 1.15), z) < 1.95 * w)); on |= (kind == 1) & (y > 17.9) & (y < 22) & (ax > 3.4 * w) & (cone((4.1 * w + 0.3, 22.3, 0), 1.85 * w, (4.1 * w + 0.8, 19.6, 0.1), 1.8 * w)(np.stack([ax, y, z], 1)) > -0.12); cl[on] = A(*coat) * (1 + 0.05 * t[on])[:, None]; hem = on & ((y < 6.6) | (z < 0) & (y < 21) & (ax < 2.15 + 0.09 * (24 - y))); cl[hem] = C["trim"]; tri = on & (y > 6.9) & (y < 8.6) & (np.abs(((np.arctan2(z, x) * 5.2) % 1) - 0.5) * 2 < (8.6 - y) / 1.7); cl[tri] = C["trim"]
        if apron is not None: on = (kind == 1) & (z < -1.0) & (y > 5.5) & (y < 22.4) & (ax < np.where(y > 17, 2.35 * w, 3.65 * w)) & (o(p) < 0.12); cl[on] = A(*apron) * (1 + 0.16 * t[on])[:, None]; st = on & (np.abs(ax - np.where(y > 17, 2.05 * w, 3.3 * w)) < 0.1) & (np.sin(9 * y) > 0); cl[st] = A(*apron) * 1.5
        if band is not None: b_ = (kind == 1) & (y > 27.6) & (style != "hat"); cl[b_] = band
        if prop == "sword": sw = (kind == 1) & (x < -2.6 * w) & ((z < -3.3) | (z > 3.2) | (x < -3.3 * w)) & (np.minimum(cone((-3.7 * w, 15.8, -3.4), 0.42, (-4.4 * w, 11.2, 9.6), 0.36)(p), cone((-3.4 * w, 17.3, -7.4), 0.38, (-3.65 * w, 15.95, -3.7), 0.4)(p)) < 0.09); cl[sw] = np.where((z[sw] < -3.9)[:, None], np.where((np.sin(6 * z[sw] + 6 * np.abs(y[sw] - 16.6)) > 0)[:, None], A(226, 226, 232), A(50, 70, 116)), A(28, 34, 58)); g_ = (kind == 1) & (np.linalg.norm(p - A(-3.66 * w, 16.0, -3.75), axis=1) < 1.15) & ~sw; cl[g_] = (206, 178, 110)
        if prop == "hammer": h_ = (kind == 1) & (np.hypot(x - hx, y - 11.1) < 0.45); cl[h_] = (134, 92, 56); hh = (kind == 1) & (z < -4.8) & (x > 3); cl[hh] = A(116, 122, 134) * (1 + 0.12 * t[hh])[:, None]
        if prop == "book": bk = (kind == 1) & (np.max(np.abs(p - A(-hx + 0.5, 11.2, -2.0)) - A(0.62, 2.6, 2.0), axis=1) < 0.2); cl[bk] = (58, 84, 92); pg = bk & (np.abs(x + hx - 0.5) < 0.45); cl[pg] = (240, 232, 208)
        if prop == "spear": sp = (kind == 1) & (np.hypot(x - hx, z + 1.1) < 0.9) & ((y < 10) | (y > 13.2) & (np.hypot(x - hx, z + 1.1) < 0.42)| (y > 30)); cl[sp] = (92, 44, 40); cl[sp & (y > 36.2)] = (206, 178, 110); cl[sp & (y > 37.3)] = (214, 222, 234)
        if style == "hat": ht = (kind == 1) & (y > 29.3) & (np.hypot(x, z) < 7) & ~((np.hypot(x - hx, z + 1.1) < 0.45)); r_ = np.hypot(x, z - 0.2); cl[ht] = mix(np.broadcast_to(A(206, 172, 108), cl[ht].shape), (142, 104, 54), 0.45 * (0.5 + 0.5 * np.sin(9 * r_[ht])) + 0.25 * (np.sin(40 * np.arctan2(z[ht], x[ht])) > 0.3))
        if glasses: gl = (kind == 1) & (y > 27) & (y < 29.4) & ((z < -2.2) | (ax > 1.8)) & (z < 0.6); cl[gl] = (178, 142, 70)
        if style == "bun": pn = (kind == 1) & (y > 30.2); cl[pn] = (190, 60, 58)
        if style == "topknot": cl[(kind == 1) & (y > 31.3)] = C["belt"]
        if style == "long": cl[(kind == 1) & (z > 2.4) & (y > 19.6) & (y < 20.9) & (ax < 1.9)] = C["trim"]
        h = np.broadcast_to(C["hair"], p.shape); strand = noise3(p * A(2.4, 0.35, 2.4), 2, seed + 30, 2); h = h * (1 + 0.2 * strand + 0.22 * np.exp(-((y - 30.6) / 0.5) ** 2))[:, None]
        c = np.where((kind == 1)[:, None], cl, np.where((kind == 2)[:, None], h, c)); return c, np.zeros_like(c)
    return f, paint, (-9, -0.4, -9), (9, 44 if prop == "spear" else 35, 11), 0.2 if prop != "spear" else 0.21, 7600, 2048

def dummy():
    f = Figure(0.5); B = f.bone; post = B("post", None, (0, 0, 0)); body = B("body", post, (0, 7, 0)); r = np.random.default_rng(3)
    f.horn(post, cone((0, 0, 0), 1.35, (0, 9, 0), 1.2)); f.horn(post, both(ball((0, 0, 0), (5.4, 1.7, 5.4)), above(0))); f.horn(body, cone((-11.6, 21.4, 0), 0.95, (11.6, 21.4, 0), 0.95)); f.horn(body, cone((0, 8, 0), 1.2, (0, 33.4, 0), 1.0))
    f.flesh(body, flat(cone((0, 10, 0), 3.7, (0, 21.5, 0), 4.7), 0.85)); f.flesh(body, ball((0, 28.6, 0), (3.5, 3.7, 3.5)))
    for m in (1, -1): f.flesh(body, cone((4 * m, 21.4, 0), 2.1, (9.6 * m, 21.4, 0), 1.9))
    for k in range(70):
        a = r.uniform(0, 2 * math.pi)
        if k < 34: p, q = (3.5 * math.cos(a), 9.8, 3 * math.sin(a)), (4.7 * math.cos(a + 0.1), 6.6 - r.uniform(0, 1.2), 4.1 * math.sin(a + 0.1))
        elif k < 58: m = 1 if k % 2 else -1; p, q = (9.2 * m, 21.4 + 1.5 * math.sin(a), 1.5 * math.cos(a)), ((11.8 + r.uniform(0, 0.9)) * m, 21.4 + 2.2 * math.sin(a), 2.2 * math.cos(a))
        else: p, q = (1.4 * math.cos(a), 31.4, 1.4 * math.sin(a)), (2.5 * math.cos(a), 33.6 + r.uniform(0, 1), 2.5 * math.sin(a))
        f.flesh(body, cone(p, 0.5, q, 0.1))
    ropes = [(0, 11.4, 0), (0, 16.2, 0), (0, 19.0, 0)]
    for c, R in zip(ropes, (3.75, 4.2, 4.5)): f.light(body, ring(c, R, 0.42, 0.86))
    f.light(body, ring((0, 25.2, 0), 2.15, 0.45)); f.matte = True
    def paint(p, n, kind, edge):
        x, y, z = p.T; s = noise3(p * np.where((np.abs(x) > 5)[:, None], A(0.16, 2.6, 2.6), A(2.6, 0.16, 2.6)), 2.2, 5, 2); c = mix(np.broadcast_to(A(214, 180, 104), p.shape), (142, 104, 48), np.clip(0.35 + 0.42 * s, 0, 1)); wood = mix(np.broadcast_to(A(128, 92, 60), p.shape), (74, 50, 34), np.clip(0.4 + 0.4 * noise3(p * A(2, 0.25, 2), 2, 9), 0, 1))
        for m in (1, -1): d = np.abs((x - 1.25 * m) * 1 - (y - 29.1)) * (np.abs(x - 1.25 * m) < 0.62); c[(z < -2) & (kind == 0) & (np.abs(x - 1.25 * m) < 0.62) & ((np.abs((x - 1.25 * m) - (y - 29.1)) < 0.2) | (np.abs((x - 1.25 * m) + (y - 29.1)) < 0.2))] = (50, 34, 28)
        R = np.hypot(x, y - 16.6 + 0.6); t = (z < -2) & (kind == 0) & (y < 21) & (y > 11); c[t & ((np.abs(R - 2.5) < 0.24) | (np.abs(R - 1.35) < 0.22) | (R < 0.42))] = (176, 44, 40)
        rope = mix(np.broadcast_to(A(188, 150, 92), p.shape), (104, 72, 38), 0.5 + 0.5 * np.sin(14 * np.arctan2(z, x) + 6 * y)); c = np.where((kind == 1)[:, None], wood, np.where((kind == 2)[:, None], rope, c)); return c, np.zeros_like(c)
    return f, paint, (-13.5, -0.4, -7), (13.5, 35.5, 7), 0.24, 5200, 1024
FAIR, WARM, TAN = (244, 208, 182), (232, 188, 156), (206, 154, 116)
ALL = {
 "captain": lambda: person((30, 32, 42), (240, 240, 246), (232, 232, 240), FAIR, (44, 58, 96), "long", iris=(84, 120, 176), coat=(240, 240, 244), coat_trim=(70, 88, 136), soft=True, wide=0.92, prop="sword", seed=2),
 "trader": lambda: person((196, 132, 58), (246, 232, 204), (120, 48, 44), WARM, (88, 58, 40), "short", iris=(110, 78, 44), wide=1.16, trousers=(86, 66, 58), band=(178, 52, 48), seed=5),
 "smith": lambda: person((82, 86, 96), (190, 182, 170), (58, 44, 38), TAN, (168, 166, 168), "topknot", iris=(80, 74, 66), wide=1.2, trousers=(54, 54, 64), apron=(112, 72, 46), sleeves=False, beard=True, old=True, prop="hammer", seed=8),
 "archivist": lambda: person((104, 80, 134), (242, 236, 246), (214, 178, 96), FAIR, (196, 194, 204), "bun", iris=(96, 88, 110), wide=0.94, legs="kimono", old=True, soft=True, prop="book", seed=11),
 "guard": lambda: person((28, 30, 38), (238, 238, 244), (232, 232, 240), WARM, (52, 40, 38), "hat", iris=(80, 62, 48), prop="spear", seed=14),
 "townsman": lambda: person((74, 112, 122), (232, 230, 216), (52, 62, 78), WARM, (46, 38, 40), "messy", iris=(72, 92, 84), trousers=(62, 70, 84), seed=17),
 "townswoman": lambda: person((206, 104, 112), (250, 240, 236), (96, 128, 108), FAIR, (92, 54, 44), "bun", iris=(122, 80, 60), wide=0.9, legs="kimono", soft=True, seed=20),
 "straw_dummy": dummy,
}
if __name__ == "__main__":
    out = sys.argv[1] + "/assets/ssbleach/"
    for n in (sys.argv[2:] or ALL):
        f, paint, *rest = ALL[n](); d = build(f, paint, *rest, out, n); [preview(d, f"/tmp/{n}_{y}.png", y, 620) for y in (20, 150)]
