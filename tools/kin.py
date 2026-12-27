"""The five kinds of people: what each one wears on their face and shoulders, the shapes their blades take, their words and their books. All original designs."""
import json, math, os, sys
import numpy as np, cv2
from sculpt import A, Figure, ball, cone, sheet, noise3, smooth, mix, unit, build as sculpt, preview
from folk import both, minus, above, below, flat
from court import Dressed, torus, spin
from art import Draw, rim
from world import entry

BONE, DARK, COBALT, GOLD, SILVER, ROSE = range(6)
R = lambda lo, hi, t: mix(np.broadcast_to(A(*lo), t.shape + (3,)), hi, np.clip(t, 0, 1))
def fig():
    """Bones where a player's own joints are. Everything is hard; a crumb inside the head keeps the sculptor happy."""
    f = Dressed(0.3); f.tidy = False; f.bone("body", None, (0, 24, 0)); f.bone("head", None, (0, 24, 0)); f.bone("right_arm", None, (-5, 22, 0)); f.bone("left_arm", None, (5, 22, 0)); f.flesh("head", ball((0, 28, 0), (1, 1, 1))); f.apart = {"right_arm", "left_arm", "head"}; return f
def paint(seed, glow):
    def paints(f):
        def go(p, n, kind, edge):
            s = f.stuff(p); up = 0.5 + 0.42 * n[:, 1] + 0.14 * noise3(p, 1.5, seed); gr = noise3(p * A(1, 0.35, 1), 1.1, seed + 1, 3); crack = 1 - smooth(0.0, 0.035, np.abs(noise3(p, 2.6, seed + 2, 2)))
            T = {BONE: R((176, 160, 138), (255, 249, 234), 0.46 + 0.45 * up + 0.10 * gr), DARK: R((24, 30, 34), (92, 108, 112), 0.25 + 0.5 * up + 0.16 * gr), COBALT: R((22, 34, 92), (112, 146, 246), 0.22 + 0.6 * up + 0.08 * gr), GOLD: R((120, 74, 26), (255, 226, 150), up), SILVER: R((96, 104, 130), (246, 250, 255), up), ROSE: R((150, 74, 96), (255, 206, 218), up)}
            c = np.zeros_like(p); g = np.zeros_like(p)
            for k, q in T.items(): m = (kind == 1) & (s == k); c[m] = q[m]
            b = (kind == 1) & (s == BONE); c[b] = mix(c, (92, 84, 78), 0.55 * crack)[b]; m = kind == 2; c[m] = mix(np.broadcast_to(A(*glow), p.shape), (255, 255, 255), 0.35)[m]; g[m] = glow; return c, g
        return go
    return paints
shell = lambda grow: (lambda p: np.linalg.norm(np.maximum(np.abs(p - A(0, 28, 0)) - (4 + grow - 1.6), 0), axis=1) - 1.6)     # a soft box round the head
head_plate = lambda out=1.0: minus(shell(out), shell(0.18))
arm = lambda m, grow, y0, y1: both(both(lambda p: np.linalg.norm(np.maximum(np.abs(p[:, [0, 2]] - A(6 * m, 0)) - (2 + grow - 0.9), 0), axis=1) - 0.9, above(y0)), below(y1))

def horns(f, m, pts, r, what=BONE):
    for i in range(len(pts) - 1): f.wear("head", cone((pts[i][0] * m, *pts[i][1:]), r[i], (pts[i + 1][0] * m, *pts[i + 1][1:]), r[i + 1]), what)
def hollow(stage):
    f = fig(); G = (150, 255, 186); jag = lambda p: 0.35 * np.sin(2.3 * p[:, 0] + 0.6) + 0.18 * np.sin(5.1 * p[:, 0])
    low = {1: 27.2, 2: 24.2, 3: 23.7}[stage]; face = both(head_plate(1.05), lambda p: np.maximum(p[:, 2] + (2.6 if stage == 1 else 1.0), low + jag(p) - p[:, 1])); f.wear("head", face, BONE)
    f.wear("head", both(ball((0, 30.6, -5.0), (0.55, 2.4, 0.7)), below(32.6)), BONE)                           # a keel down the brow
    for m in (1, -1):
        f.cut(ball((2.05 * m, 28.5, -5.2), (1.25, 0.55 + 0.1 * stage, 1.6), (0, 0, 16 * m)), "horn"); f.light("head", ball((2.05 * m, 28.5, -4.5), (0.95, 0.42, 0.42), (0, 0, 16 * m)))
        for k in range(3): f.cut(cone(((2.5 + 0.55 * k) * m, 27.2 - 0.3 * k, -5.3), 0.13, ((1.5 + 0.7 * k) * m, 25.0 - 0.3 * k, -5.3), 0.05), "horn")      # three furrows on each cheek
    if stage == 1:
        for m in (1, -1): horns(f, m, [(2.6, 31.8, -3.4), (3.5, 34.0, -3.6)], [0.75, 0.08])
        return f, G
    f.wear("head", both(both(ball((0, 25.0, -3.9), (3.5, 1.7, 1.8)), below(25.6)), above(23.2)), BONE)        # the jaw, and teeth over it
    for i in range(7): x = -2.55 + 0.85 * i; f.wear("head", cone((x, 26.1, -5.15), 0.30, (x * 0.96, 24.75, -5.35), 0.08), BONE)
    big = stage == 3
    for m in (1, -1):
        horns(f, m, [(3.6, 31.2, -1.8), (6.2, 32.8, 0.4), (7.0, 35.6 + big * 1.2, 2.4), (5.6, 38.6 + big * 3, 2.6)], [1.05, 0.85, 0.55, 0.07])
        f.wear("right_arm" if m < 0 else "left_arm", both(minus(ball((6.6 * m, 23.4, 0), (3.6, 2.6, 3.4), (0, 0, 18 * -m)), ball((6.0 * m, 22.2, 0), (2.6, 2.4, 2.6))), above(21.9)), BONE)
        for z, h in ((-1.6, 2.2), (0.2, 3.2), (2.0, 2.2)): f.wear("right_arm" if m < 0 else "left_arm", cone((8.2 * m, 24.6, z), 0.62, (10.4 * m, 24.4 + h, z * 1.5), 0.07), BONE)
        name = "right_arm" if m < 0 else "left_arm"; f.wear(name, minus(arm(m, 0.72, 12.8, 17.6), arm(m, 0.28, 12, 18)), DARK)
        for z in (-1.4, 0, 1.4): f.wear(name, cone((8.5 * m, 14.2, z), 0.5, ((8.6 + 0.2 * stage) * m, 10.4 - 0.7 * big, z * 1.2 - 0.6), 0.06), BONE)
    if not big: return f, G
    for k in range(5): f.wear("head", cone((0, 32.2 - 0.9 * k * (k > 2), -2.2 + 1.7 * k), 0.75, (0, 35.6 - 0.5 * k - 0.9 * (k > 2), -1.2 + 2.0 * k), 0.08), BONE)      # a crest
    for k in range(4):                                                                                          # ribs, open in front
        y = 21.6 - 1.75 * k
        for m in (1, -1): f.wear("body", cone((0.5 * m, y - 0.2, -3.75), 0.38, (3.7 * m, y + 0.3, -3.6), 0.46), BONE); f.wear("body", cone((3.7 * m, y + 0.3, -3.6), 0.46, (5.5 * m, y + 0.8, -0.6), 0.38), BONE)
    f.wear("body", cone((0, 22.6, -3.8), 0.6, (0, 15.2, -3.9), 0.24), BONE); f.light("body", ball((0, 19.6, -4.35), (0.34, 1.1, 0.3)))
    prev = "body"; P = [(0, 14.0, 3.4), (0, 10.6, 5.2), (0, 8.4, 9.2), (0, 8.6, 13.4), (0, 10.4, 17.4)]
    for i in range(3): f.bone(f"tail{i+1}", prev, P[i]); prev = f"tail{i+1}"
    for i in range(4):
        b = f"tail{min(3, i + 1)}"; f.wear(b, cone(P[i], 1.25 - 0.24 * i, P[i + 1], 1.0 - 0.24 * i), DARK)
        for t in (0.25, 0.75): c = A(*P[i]) * (1 - t) + A(*P[i + 1]) * t; f.wear(b, ball(tuple(c), (1.45 - 0.24 * i, 1.35 - 0.24 * i, 0.62)), BONE)
    f.wear("tail3", cone(P[4], 0.6, (0, 13.6, 20.6), 0.06), BONE); return f, G
def unmasked(open_, own=False):
    """A broken piece they never took off: over one eye and round the side of the head. Open, it's armour. Those who broke it with their own hands have the rest of the pieces follow them about."""
    f = fig(); G = (122, 156, 255)
    for k in range(5 if own else 0):                                                                            # splinters in a slow arc behind the head
        a = math.radians(20 + 35 * k); c = A(8.6 * math.cos(a), 28.6 + 8.2 * math.sin(a), 6.2); d = unit(A(math.cos(a), math.sin(a), 0.15)); L = (1.5, 2.1, 2.6, 2.1, 1.5)[k]
        f.wear("head", flat(cone(tuple(c - d * L * 0.55), 0.95, tuple(c + d * L), 0.07), 1.0), BONE); f.light("head", ball(tuple(c - d * L * 0.2 + A(0, 0, -0.75)), (0.3, 0.3, 0.3)))
    piece = both(head_plate(0.95), lambda p: np.maximum.reduce([p[:, 2] - 2.4, 26.6 + 0.5 * np.sin(1.9 * p[:, 2]) + 0.35 * np.sin(4 * p[:, 0]) - p[:, 1], 0.7 + 0.5 * np.sin(1.7 * p[:, 1]) + 0.25 * np.sin(4.6 * p[:, 1]) - p[:, 0]])); f.wear("head", piece, BONE); f.cut(ball((2.2, 28.4, -5.2), (1.25, 0.6, 1.6), (0, 0, 12)), "horn"); f.light("head", ball((2.2, 28.4, -4.5), (0.9, 0.4, 0.42), (0, 0, 12)))
    horns(f, 1, [(4.2, 30.6, -1.2), (6.0, 32.6, 0.4), (5.8, 35.0, 1.6)], [0.85, 0.6, 0.07])
    if not open_: return f, G
    for k in range(4): a = math.radians(-46 + 30 * k); f.wear("head", cone((-4.0 * math.cos(a) * 0.9, 29.6 + 2.8 * math.sin(a), -2.6 + 1.0 * k), 0.5, (-6.4 * math.cos(a), 30.6 + 5.4 * math.sin(a), 0.6 + 1.3 * k), 0.06), COBALT)
    cu = lambda p: both(both(minus(flat(cone((0, 23.8, 0), 5.0, (0, 15.6, 0), 5.7), 0.68), flat(cone((0, 24.8, 0), 4.5, (0, 14.6, 0), 5.2), 0.64)), below(23.8)), above(16.6 ))(p); f.wear("body", cu, COBALT)
    for m in (1, -1):
        f.wear("body", cone((0.4 * m, 17.2, -3.9), 0.46, (3.8 * m, 22.8, -3.5), 0.55), BONE); n = "right_arm" if m < 0 else "left_arm"
        for k in range(3): f.wear(n, both(minus(ball(((6.4 + 0.5 * k) * m, 24.0 - 1.7 * k, 0), (3.5 - 0.2 * k, 2.2, 3.5 - 0.15 * k), (0, 0, 20 * -m)), ball((5.8 * m, 22.6 - 1.7 * k, 0), (2.75, 2.2, 2.75))), above(22.6 - 1.8 * k)), COBALT if k % 2 == 0 else BONE)
        f.wear(n, minus(arm(m, 0.85, 12.6, 18.2), arm(m, 0.28, 12, 19)), COBALT); f.wear(n, minus(arm(m, 1.0, 17.4, 18.3), arm(m, 0.4, 12, 19)), BONE); f.wear(n, both(cone((8.9 * m, 18.0, 0), 0.75, (10.2 * m, 21.8, 2.6), 0.06), above(16)), BONE)
        f.wear("body", cone((1.8 * m, 22.4, 2.6), 0.75, (6.4 * m, 27.4, 6.4), 0.5), BONE); f.wear("body", cone((6.4 * m, 27.4, 6.4), 0.5, (8.8 * m, 33.4, 7.0), 0.05), BONE); f.wear("body", cone((1.8 * m, 20.0, 2.6), 0.65, (6.8 * m, 21.4, 7.2), 0.42), BONE); f.wear("body", cone((6.8 * m, 21.4, 7.2), 0.42, (10.6 * m, 24.8, 8.8), 0.05), BONE)
    f.light("body", ball((0, 20.6, -3.7), (0.75, 1.05, 0.45))); return f, G
def bearer(on):
    """A smooth oval face with one long mended crack in it. Worn, it covers everything and grows a mane. The rest of the time it hangs at the hip and watches."""
    f = fig(); G = (255, 186, 84); bone = "head" if on else "body"; S = 1.0 if on else 0.62
    if on: P = lambda x, y, z: (x, y, z)
    else:                                                                                                       # small, tipped and turned to the side
        t, r = math.radians(-72), math.radians(-12)
        def P(x, y, z): x, y, z = x * S, (y - 28) * S, (z + 3.0) * S; y, z = y * math.cos(r) - z * math.sin(r), y * math.sin(r) + z * math.cos(r); return (6.9 + x * math.cos(t) - z * math.sin(t), 12.4 + y, -1.4 + x * math.sin(t) + z * math.cos(t))
    if on: Q = lambda p: p
    else:
        c, s_, cr, sr = math.cos(math.radians(-72)), math.sin(math.radians(-72)), math.cos(math.radians(-12)), math.sin(math.radians(-12))
        def Q(p): d = p - A(6.9, 12.4, -1.4); x = d[:, 0] * c + d[:, 2] * s_; z = -d[:, 0] * s_ + d[:, 2] * c; y, z = d[:, 1] * cr + z * sr, -d[:, 1] * sr + z * cr; return np.stack([x / S, y / S + 28, z / S - 3.0], -1)
    L = lambda g: (lambda p: g(Q(p)) * S)
    wear = lambda g, what: f.wear(bone, L(g), what); cut = lambda g: f.cut(L(g), "horn"); light = lambda g: f.light(bone, L(g))
    seam = lambda y: 1.5 * np.sin(0.55 * (y - 22)) - 0.4
    oval = ball((0, 27.6, -1.9), (5.15, 5.9, 4.6)); skin = (lambda p: 0.72 * shell(1.05)(p) + 0.28 * oval(p)) if on else ball((0, 27.7, -1.9), (4.95, 5.9, 4.5)); low = ball((0, 26.6, -2.0), (4.5, 5.0, 4.75)); jaw = (lambda p: 0.6 * shell(0.95)(p) + 0.4 * low(p)) if on else low
    whole = minus(skin, (shell(0.2) if on else ball((0, 27.7, -0.7), (4.4, 5.3, 4.6))))
    wear(both(both(whole, lambda p: p[:, 2] + (0.6 if on else 2.0)), above(25.3)), BONE)
    wear(both(both(minus(jaw, (shell(0.2) if on else ball((0, 27.2, -0.7), (4.0, 4.9, 4.7)))), lambda p: p[:, 2] + (0.8 if on else 2.2)), below(25.2)), DARK)     # the lower half is lacquer
    wear(both(ball((0, 29.8, -5.6), (0.6, 2.6, 0.95)), below(33)), BONE)
    for m in (1, -1):
        cut(ball((2.2 * m, 28.2, -6.1), (1.75, 0.36, 2.0), (0, 0, 13 * m))); light(ball((2.2 * m, 28.2, -5.15), (1.45, 0.24, 0.4), (0, 0, 13 * m)))
        wear(both(ball((2.3 * m, 29.6, -5.2), (1.8, 0.34, 0.8), (0, 0, 17 * m)), above(26)), BONE)
        for k in range(2): wear(cone((4.3 * m, 29.6 - 1.7 * k, -1.6), 0.82 - 0.16 * k, ((7.6 - 0.9 * k) * m, 31.6 - 1.9 * k, 3.0 - 0.4 * k), 0.34), BONE); wear(cone(((7.6 - 0.9 * k) * m, 31.6 - 1.9 * k, 3.0 - 0.4 * k), 0.34, ((8.6 - 1.0 * k) * m, 34.2 - 2.2 * k, 6.6 - 0.8 * k), 0.05), BONE)      # fins, laid back like a hare's ears
    def vein(p, g=0.27): return np.maximum(np.abs(p[:, 0] - seam(p[:, 1])) - g, np.abs(skin(p) - 0.12) - 0.24)
    wear(both(both(vein, lambda p: p[:, 2] + 2.4), above(22.2)), GOLD)                                          # the crack, filled with gold
    for a, b in (((seam(30.4), 30.4), (3.0, 31.6)), ((seam(26.4), 26.4), (-2.9, 25.6))):
        wear(both(both(lambda p, a=a, b=b: np.maximum(np.abs((p[:, 1] - a[1]) - (b[1] - a[1]) / (b[0] - a[0]) * (p[:, 0] - a[0])) - 0.2, np.maximum(min(a[0], b[0]) - p[:, 0], p[:, 0] - max(a[0], b[0]))), lambda p: np.abs(skin(p) - 0.12) - 0.24), lambda p: p[:, 2] + 2.4), GOLD)
    if not on:
        f.wear("body", cone((5.0, 15.6, -1.6), 0.28, (6.7, 15.2, -1.5), 0.24), GOLD); return f, G
    for k in range(7):                                                                                          # a mane of something that isn't quite hair
        x = -3.3 + 1.1 * k; a = (x * 0.9, 31.4 - 0.10 * x * x, 2.8); b = (x * 1.35, 29.6 - 0.12 * x * x, 6.6); c_ = (x * 1.6, 24.4 - 0.1 * x * x, 8.2 + 0.7 * (k % 2)); d = (x * 1.9, 18.8 + 1.6 * (k % 2), 7.6 + 1.6 * (k % 2)); r = 0.95
        for u, v, r0, r1 in ((a, b, r, r), (b, c_, r, 0.72), (c_, d, 0.72, 0.06)): f.wear("head", cone(u, r0, v, r1), DARK)
    return f, G
def wakeful():
    """A band across the brow with an open eye in it, and a sighting glass on one side."""
    f = fig(); G = (255, 190, 208); band = both(both(head_plate(0.62), above(29.6)), below(30.9)); f.wear("head", band, SILVER); f.wear("head", spin(torus((0, 0, 0), 1.0, 0.24, (1.35, 1)), (0, 0, 0), (0, 0, 0)), SILVER) if False else None
    f.wear("head", lambda p: torus((0, 30.3, -4.75), 1.15, 0.28, (1.25, 0.86))(p), SILVER); f.light("head", ball((0, 30.3, -4.75), (0.62, 0.5, 0.3)))
    f.wear("head", lambda p: torus((2.1, 28.0, -5.15), 1.35, 0.22)(p), SILVER); f.wear("head", cone((3.4, 28.3, -5.0), 0.18, (4.5, 30.0, -3.6), 0.22), SILVER); f.light("head", ball((2.1, 28.0, -5.1), (1.12, 1.12, 0.07)))
    for m in (1, -1):
        for k in range(3): f.wear("head", cone((4.5 * m, 30.3 + 0.25 * k, 0.6 + 1.0 * k), 0.36, ((6.0 + 0.4 * k) * m, 32.2 + 1.5 * k, 3.6 + 1.7 * k), 0.05), SILVER if k != 1 else ROSE)
    f.wear("left_arm", minus(arm(1, 0.55, 13.0, 17.6), arm(1, 0.24, 12, 19)), SILVER); f.wear("left_arm", minus(arm(1, 0.7, 14.6, 15.6), arm(1, 0.4, 12, 19)), ROSE); return f, G
def keepsaker():
    """Light that gathers round the hand that's holding something: rings, and little plates that float along the arm."""
    f = fig(); G = (255, 206, 110)
    for k, (y, r) in enumerate(((13.6, 3.3), (16.2, 3.5), (18.8, 3.4))): f.wear("right_arm", lambda p, y=y, r=r: np.hypot(np.hypot(p[:, 0] + 6, p[:, 2]) - r, p[:, 1] - y - 0.12 * p[:, 0] - 0.7) - 0.26, GOLD)
    for k in range(3): f.wear("right_arm", both(ball((-9.5 - 0.15 * k, 14.4 + 2.9 * k, -0.4 + 0.3 * k), (0.45, 1.35, 1.9 - 0.2 * k), (0, 0, -10)), above(10)), GOLD); f.light("right_arm", ball((-9.92 - 0.15 * k, 14.4 + 2.9 * k, -0.4 + 0.3 * k), (0.2, 0.6, 0.9)))
    f.wear("right_arm", minus(ball((-6.6, 24.0, 0), (3.3, 1.8, 3.1), (0, 0, 16)), ball((-6.0, 22.9, 0), (2.8, 1.8, 2.7))), GOLD); f.light("right_arm", ball((-7.6, 25.3, -1.3), (0.6, 0.5, 0.6))); return f, G
ALL = {"kin_hollow_1": lambda: hollow(1), "kin_hollow_2": lambda: hollow(2), "kin_hollow_3": lambda: hollow(3), "kin_unmasked": lambda: unmasked(False), "kin_unmasked_open": lambda: unmasked(True), "kin_broken": lambda: unmasked(False, True), "kin_broken_open": lambda: unmasked(True, True), "kin_bearer": lambda: bearer(True), "kin_bearer_hip": lambda: bearer(False), "kin_wakeful": wakeful, "kin_keepsaker": keepsaker}

# ---- drawings: the other shapes of a blade, the emblems and the blank tag
def forms(item, meshes):
    """Three layers each, in the same places, so that each can take its own colour."""
    out = {}
    W_, G1, G2 = (255,255,255), (236,238,244), (150,154,170)
    d = Draw(); d.path("M 5.2 27.2 C 4 21 6.4 15.6 11.6 11.8 C 16.2 8.4 22 6.6 28.6 3.0 C 25.4 8.6 21 11.2 17 13.6 C 12.2 16.6 8.4 20.6 7.6 25.4 Z").fill(W_, G1, G2, a=(6,8), b=(24,24)); d.path("M 4.8 26.8 C 11 28 16.4 25.6 20.2 20.4 C 23.6 15.8 25.4 10 29 3.4 C 23.4 6.6 20.8 11 18.4 15 C 15.4 19.8 11.4 23.6 6.6 24.4 Z").fill(W_, G1, G2, a=(8,8), b=(26,26)) if False else None; out["claw_body0"] = d
    # the claws: a bar to hold, and three long talons
    d = Draw()
    for x, y, L, k in ((9.4, 16.4, 17.5, -0.16), (12.6, 19.4, 20.5, 0.0), (15.6, 22.6, 17.5, 0.16)):
        c, s = math.cos(-math.pi / 4 + k), math.sin(-math.pi / 4 + k); P = lambda u, v: f"{x + u * c - v * s:.2f} {y + u * s + v * c:.2f}"; d.path(f"M {P(-1.5,-1.35)} C {P(L*0.35,-2.6)} {P(L*0.75,-1.9)} {P(L,1.4)} C {P(L*0.7,0.6)} {P(L*0.35,1.0)} {P(-1.5,1.35)} Z").fill(W_, G1, G2, a=(x-2,y-6), b=(x+8,y+4))
    out["claw_body"] = d; d = Draw(); d.path("M 6.6 14.6 L 9.6 11.8 L 20.2 22.4 L 17.4 25.4 Z").fill(W_, G1, (110,112,126), a=(7,12), b=(18,25)); d.path("M 11.2 20.8 L 4.2 27.8").pen(G2, 3.0); d.path("M 11 20.6 L 4.4 27.2").pen(W_, 1.6); d.circle(3.9, 28.1, 1.7).fill(W_, G2, a=(3.4,27.6), r=2.2); out["claw_trim"] = d
    d = Draw()
    for x, y, L, k in ((9.4, 16.4, 17.5, -0.16), (12.6, 19.4, 20.5, 0.0), (15.6, 22.6, 17.5, 0.16)): c, s = math.cos(-math.pi / 4 + k), math.sin(-math.pi / 4 + k); P = lambda u, v: f"{x + u * c - v * s:.2f} {y + u * s + v * c:.2f}"; d.path(f"M {P(2,-0.4)} C {P(L*0.4,-1.0)} {P(L*0.7,-0.6)} {P(L*0.86,0.3)}").pen(W_, 0.75)
    for t in (0.2, 0.5, 0.8): d.circle(8.1 + 10.7 * t, 13.2 + 10.7 * t, 0.85).fill(W_, W_)
    out["claw_light"] = d
    # the bow: two long limbs like a swallow's wings, with a string of light
    d = Draw()
    for flip in (0, 1):
        Q = (lambda x, y: f"{x} {y}") if not flip else (lambda x, y: f"{32 - y} {32 - x}"); d.path(f"M {Q(7.0,9.6)} C {Q(8.4,5.6)} {Q(13.6,2.8)} {Q(20.4,3.4)} C {Q(23.4,3.6)} {Q(26,2.6)} {Q(28.6,1.2)} C {Q(27.4,4.6)} {Q(24.2,6.4)} {Q(20.0,6.0)} C {Q(15,5.6)} {Q(11.6,7.6)} {Q(9.8,11.6)} Z").fill(W_, G1, G2, a=(6,2), b=(26,12) if not flip else (30,26))
    out["bow_body0"] = d
    d = Draw(); a0 = [(28.8, 1.6), (23.6, 5.0), (17.2, 4.6), (11.4, 5.6), (7.4, 9.6)]
    limb = lambda fl: (lambda x, y: f"{x:.2f} {y:.2f}") if not fl else (lambda x, y: f"{y:.2f} {x:.2f}")
    for fl in (0, 1): Q = limb(fl); d.path(f"M {Q(10.4,7.0)} C {Q(13.4,3.6)} {Q(18.2,3.0)} {Q(22.0,4.0)} C {Q(25.2,4.8)} {Q(27.6,3.8)} {Q(30.0,1.2)} C {Q(29.6,5.4)} {Q(26.4,7.8)} {Q(22.0,7.0)} C {Q(18.0,6.2)} {Q(14.8,7.2)} {Q(12.4,10.0)} Z").fill(W_, G1, G2, a=(8,2) if not fl else (2,8), b=(26,9) if not fl else (9,26))
    out["bow_body"] = d; d = Draw(); d.path("M 5.6 11.4 C 6.4 8.4 8.4 6.4 11.4 5.6 L 13.8 9.0 C 11.6 9.8 9.8 11.6 9.0 13.8 Z").fill(W_, G1, (110,112,126), a=(5,5), b=(13,14))
    for fl in (0, 1): Q = limb(fl); d.path(f"M {Q(16.8,2.6)} L {Q(18.6,7.4)}").pen(W_, 1.3); d.circle(*((29.4, 2.0) if not fl else (2.0, 29.4)), 1.1).fill(W_, G2, a=(29,2) if not fl else (2,29), r=1.8)
    out["bow_trim"] = d; d = Draw(); d.path("M 29.2 2.4 L 2.4 29.2").pen(W_, 0.55); d.path("M 8.6 8.6 L 14.6 14.6").pen(W_, 0.01) if False else None
    for fl in (0, 1): Q = limb(fl); d.path(f"M {Q(14.6,6.2)} C {Q(17.6,4.4)} {Q(20.4,4.8)} {Q(23.4,5.6)} C {Q(25.4,6.0)} {Q(27.0,5.0)} {Q(28.2,3.8)}").pen(W_, 0.6)
    d.circle(9.4, 9.4, 1.15).fill(W_, W_); out["bow_light"] = d
    import mesh
    for n in ("bow_body", "bow_trim", "bow_light", "claw_body", "claw_trim", "claw_light"):
        im = out[n].rgba(); p = os.path.join(item, "mesh", f"icon_form_{n}.png"); cv2.imwrite(p, (np.clip(im[..., [2, 1, 0, 3]], 0, 1) * 255).astype(np.uint8)) if im.dtype != np.uint8 else cv2.imwrite(p, im[..., [2, 1, 0, 3]]); mesh.solid_tex(p, os.path.join(item, "mesh", f"form_{n}.png")); mesh.puffed(meshes, f"form_{n}", p, 1.15 if "body" in n else 1.5 if "trim" in n else 0.5, 2.2, 176, [(os.path.join(item, "mesh", f"icon_form_{n.split('_')[0]}_{o}.png"), h) for o, h in (("body", 1.15), ("trim", 1.5))] if "light" in n else (), lens=True)
def emblems(gui, item):
    import art
    os.makedirs(gui, exist_ok=True)
    def put(n, d): im = d.rgba(); u = im if im.dtype == np.uint8 else (np.clip(im, 0, 1) * 255).astype(np.uint8); cv2.imwrite(os.path.join(gui, f"kin_{n}.png"), cv2.resize(u[..., [2, 1, 0, 3]], (256, 256), interpolation=cv2.INTER_AREA))
    d = Draw(); d.path("M 24.6 3.2 C 25.6 13 20 21.6 10.6 26 L 8.6 23.4 C 16.4 18.8 21.2 11.8 24.6 3.2 Z").fill((255,255,255), (176,206,240), a=(12,6), b=(22,24), line=(30,44,74), lw=0.6); d.path("M 11.4 20.4 L 14.2 24.2").pen((226,184,104), 1.9); d.path("M 10.2 24.4 L 5.4 28.4").pen((60,92,160), 2.6)
    d.path("M 6.8 5.6 C 9.8 9.4 10.6 11.2 10.6 13 C 10.6 15.2 8.9 16.8 6.8 16.8 C 4.7 16.8 3 15.2 3 13 C 3 11.2 3.8 9.4 6.8 5.6 Z").fill((210,234,255), (92,150,226), a=(4,6), b=(10,17), line=(30,44,74), lw=0.5); d.circle(24.4, 24.4, 3.4).pen((143,200,255), 0.9); put("reaper", d)
    def mask(d, half):
        if half: d.c.save(); d.c.new_path(); d.c.move_to(17.6, 0); [d.c.line_to(x, y) for x, y in ((15.2, 6), (18.2, 11), (15.0, 16), (17.4, 21), (15.6, 32), (32, 32), (32, 0))]; d.c.close_path(); d.c.clip()
        d.path("M 16 5.4 C 23 5 26.4 9.6 25.6 15.4 C 25 20.4 22 24.6 19.6 27.4 L 12.4 27.4 C 10 24.6 7 20.4 6.4 15.4 C 5.6 9.6 9 5 16 5.4 Z").fill((255,250,236), (196,180,156), a=(10,6), b=(23,27), line=(44,40,40), lw=0.6)
        for m in (1, -1):
            X = lambda x: 16 + m * (x - 16); d.path(f"M {X(23.6)} 9 C {X(27.6)} 7.6 {X(28.8)} 4.4 {X(27.2)} 1.6 C {X(26)} 4.4 {X(23.4)} 5.6 {X(20.6)} 6.4 Z").fill((255,250,236), (170,154,132), a=(X(22),2), b=(X(28),9), line=(44,40,40), lw=0.5); d.path(f"M {X(17.8)} 15.6 C {X(20)} 12.4 {X(22.4)} 12.2 {X(24)} 12.8 C {X(23.4)} 15.6 {X(20.8)} 17 {X(17.8)} 15.6 Z").fill((30,38,40), (16,20,24)); d.circle(X(21.2), 14.4, 0.85).fill((255,255,255), (122,156,255) if half else (120,240,160), a=(X(21.2),14.4), r=1)
            for k in range(3): d.path(f"M {X(22.4-1.3*k)} {18.4+0.9*k} L {X(21.0-1.5*k)} {22.4+0.9*k}").pen((112,102,92), 0.5)
        for x in (12.8, 14.9, 17.1, 19.2): d.path(f"M {x-0.9} 24.4 L {x+0.9} 24.4 L {x} 27.2 Z").fill((255,255,250), (214,200,176), a=(x,24), b=(x,27), line=(70,62,58), lw=0.3)
        d.path("M 16 6.4 L 16.6 12 L 16 14.6 L 15.4 12 Z").fill((214,198,170), (170,154,132)); d.c.restore() if half else None
    d = Draw(); mask(d, False); put("hollow", d); d = Draw(); mask(d, True)
    for a, l in ((-2.5, 9), (-2.95, 11), (-3.4, 9.5), (-3.85, 7.5)): x, y = 14 + l * math.cos(a), 16 + l * math.sin(a); d.path(f"M {14+2.4*math.cos(a-0.35):.2f} {16+2.4*math.sin(a-0.35):.2f} L {x:.2f} {y:.2f} L {14+2.4*math.cos(a+0.35):.2f} {16+2.4*math.sin(a+0.35):.2f} Z").fill((150,176,255), (44,66,170), a=(6,8), b=(14,24), line=(20,26,70), lw=0.45)
    put("unmasked", d)
    d = Draw(); d.path("M 4 16 C 9 8.4 23 8.4 28 16 C 23 23.6 9 23.6 4 16 Z").fill((255,255,255), (206,214,236), a=(8,8), b=(24,24), line=(52,56,96), lw=0.7); d.circle(16, 16, 5.6).fill((255,214,226), (206,104,140), (92,44,92), a=(14.4,14), r=8, line=(52,40,80), lw=0.5); d.circle(16, 16, 2.2).fill((40,30,66), (24,20,46)); d.circle(14.2, 13.8, 1.1).fill((255,255,255), (255,255,255))
    d.path("M 16 1.6 L 17.2 7.4 L 14.8 7.4 Z M 16 30.4 L 17.2 24.6 L 14.8 24.6 Z").fill((255,206,218), (190,110,140)); d.path("M 5.6 6.4 L 9.6 10 M 26.4 6.4 L 22.4 10 M 5.6 25.6 L 9.6 22 M 26.4 25.6 L 22.4 22").pen((255,194,210), 1.0); put("wakeful", d)
    d = Draw(); d.path("M 16 3 C 8 3.4 6 9 10 12.4 M 16 3 C 24 3.4 26 9 22 12.4").pen((214,196,170), 0.9); d.path("M 10 12.4 C 12 14 14.6 13.6 16 12.2 C 17.4 13.6 20 14 22 12.4").pen((214,196,170), 0.9); d.circle(16, 17.4, 4.6).fill((255,240,196), (228,164,72), a=(14,15), r=7, line=(92,54,20), lw=0.6); d.circle(16, 17.4, 2.0).fill((70,44,24), (50,30,18)); d.path("M 14.6 21.6 L 17.4 21.6 L 17.4 29.6 L 14.6 29.6 Z M 17.2 24.4 L 20.8 24.4 L 20.8 26.4 L 17.2 26.4 Z M 17.2 27.4 L 19.8 27.4 L 19.8 29.4 L 17.2 29.4 Z").fill((255,232,170), (206,138,56), a=(14,22), b=(21,30), line=(92,54,20), lw=0.45)
    for k in range(8): a = k * math.pi / 4 + 0.39; d.path(f"M {16+7.4*math.cos(a):.2f} {17.4+7.4*math.sin(a):.2f} L {16+(9.6 if k%2 else 11)*math.cos(a):.2f} {17.4+(9.6 if k%2 else 11)*math.sin(a):.2f}").pen((255,210,122), 0.8)
    put("keepsaker", d)
    d = Draw()                                                                                                  # the Maskbearer: whole again, with gold where it broke
    for m in (1, -1):
        X = lambda x: 16 + m * (x - 16); d.path(f"M {X(23.6)} 11 C {X(27)} 9.4 {X(29.2)} 6.4 {X(30.4)} 2 C {X(26.6)} 4.6 {X(23.6)} 6 {X(21.4)} 7.4 Z").fill((255,250,236), (170,154,132), a=(X(22),4), b=(X(30),10), line=(44,40,40), lw=0.5); d.path(f"M {X(24.4)} 15 C {X(27.2)} 14 {X(29)} 12 {X(30.4)} 8.8 C {X(27.4)} 10.2 {X(25)} 10.6 {X(23.4)} 11.6 Z").fill((255,250,236), (160,144,122), a=(X(23),9), b=(X(30),15), line=(44,40,40), lw=0.5)
    d.path("M 16 4 C 23.4 4 25.8 9 25.4 15 C 25 21.6 20.8 28.6 16 28.6 C 11.2 28.6 7 21.6 6.6 15 C 6.2 9 8.6 4 16 4 Z").fill((255,252,242), (198,184,162), a=(10,5), b=(23,27), line=(44,40,40), lw=0.6)
    d.path("M 7.3 19.2 C 10 20.6 22 20.6 24.7 19.2 C 23.2 24.6 19.8 28.6 16 28.6 C 12.2 28.6 8.8 24.6 7.3 19.2 Z").fill((70,86,96), (18,24,30), a=(12,19), b=(20,29), line=(20,20,24), lw=0.5)
    for m in (1, -1): X = lambda x: 16 + m * (x - 16); d.path(f"M {X(17.6)} 15.6 C {X(19.4)} 13.4 {X(22)} 12.4 {X(24.2)} 12.4 C {X(23)} 14.8 {X(20.4)} 16.2 {X(17.6)} 15.6 Z").fill((40,30,24), (20,14,12)); d.path(f"M {X(18.8)} 15.1 C {X(20.2)} 13.9 {X(21.8)} 13.3 {X(23)} 13.1 C {X(22)} 14.5 {X(20.4)} 15.3 {X(18.8)} 15.1 Z").fill((255,240,170), (255,176,60), a=(X(21),13), b=(X(21),16)); d.path(f"M {X(17.8)} 12.4 C {X(19.6)} 10.8 {X(22)} 10 {X(24)} 10.2").pen((150,136,114), 0.7)
    d.path("M 17.6 4.4 C 19.8 8 14.2 12 14.8 16 C 15.4 20 18.4 23 16.6 28.2 M 16.4 9.6 L 11 7.6 M 15 17.6 L 21 18.4").pen((120,72,20), 1.5); d.path("M 17.6 4.4 C 19.8 8 14.2 12 14.8 16 C 15.4 20 18.4 23 16.6 28.2 M 16.4 9.6 L 11 7.6 M 15 17.6 L 21 18.4").pen((255,206,104), 0.95)
    put("bearer", d)
    d = Draw(); d.path("M 15.6 7.8 C 11 2.4 6.2 3.6 5.4 7.6").pen((206,60,66), 0.9); d.path("M 11.6 6.6 L 20.4 6.6 L 24.4 11.4 L 24.4 28.6 L 7.6 28.6 L 7.6 11.4 Z").fill((255,252,240), (232,216,184), (196,172,132), a=(9,7), b=(24,28), line=(84,60,36), lw=0.6); d.circle(16, 10.8, 1.7).fill((70,50,34), (50,36,26), line=(214,164,84), lw=0.9)
    for y in (16.4, 20.2, 24): d.path(f"M 11 {y} L 21 {y}").pen((206,186,150), 0.45)
    d.path("M 25.6 17.4 C 23.4 17.8 21 20 19.6 23.8 C 22.6 23.4 25.6 21.4 27.8 17.6").pen((150,190,255,0.9), 0.8); cv2.imwrite(os.path.join(item, "unwritten_name.png"), np.zeros((1, 1, 4), np.uint8)); art.save(os.path.join(item, "unwritten_name.png"), rim(d.rgba()))

# ---- words
def K(k, name, desc, always, power, welcome, deeds, talk): return {f"kin.ssbleach.{k}": name, f"kin.ssbleach.{k}.desc": desc, f"kin.ssbleach.{k}.always": always, f"kin.ssbleach.{k}.power": power, f"kin.ssbleach.{k}.welcome": welcome, **{f"kin.ssbleach.{k}.deed.{i+1}": t for i, t in enumerate(deeds)}, **{f"kin.ssbleach.{k}.{w}": t for w, t in talk.items()}}
TEXT = {
 "key.categories.ssbleach": "Shadow Slave: Bleach", "key.ssbleach.kin_power": "Race power", "key.ssbleach.kin_sheet": "What you are (race and deeds)", "ability.ssbleach.kin_power": "your race's power",
 "kin.ssbleach.title": "What are you?", "kin.ssbleach.sheet": "What You Are", "kin.ssbleach.pick": "Be a %s", "kin.ssbleach.sure": "Sure? Click again", "kin.ssbleach.you": "You", "kin.ssbleach.hint": "Suggested", "kin.ssbleach.progress": "%s (%s of %s)", "kin.ssbleach.later": "You can choose later with /ssbleach race.", "kin.ssbleach.now": "You are: %s", "kin.ssbleach.resting": "Not yet: %s seconds", "kin.ssbleach.no_blade": "Your sword has to have a name first. Go to one of the Bleach realms, or type /ssbleach quiz.", "kin.ssbleach.reset": "%s has no race now", "kin.ssbleach.deed": "Deed done: %s", "kin.ssbleach.master": "All three deeds are done. Your race's power is ready a quarter sooner from now on. (%s)",
 "zanpakuto.ssbleach.form.bow": "A bow: hold right-click to draw and shoot (%s essence). Tap for Shikai, sneak for Bankai.", "zanpakuto.ssbleach.form.claw": "Claws: quicker than a sword.",
 "item.ssbleach.unwritten_name": "Unwritten Name", "item.ssbleach.unwritten_name.desc": "Right-click to change your race. It's only used up if you go through with it.",
 "kin.ssbleach.keepsaker.bond": "%s is your keepsake now.", "kin.ssbleach.keepsaker.hold": "Hold your keepsake: %s. To choose another, sneak and press the key with it in your hand.", "kin.ssbleach.keepsaker.ordinary": "Hold something ordinary: not a weapon, a tool, armor or food. A clock, a book, a flower.", "kin.ssbleach.keepsaker.tag": "Somebody's keepsake",
 **K("reaper", "Reaper", "Sword in hand, robes on, soul in order. The town was built for people like you.", "Always: 10% more damage with your own zanpakutō.", "%s, Stillness: take less damage for 4 seconds, and your next blow with your zanpakutō within 10 seconds hits half again as hard.", "You feel like yourself. More so than usual, if anything.", ("Defeat Hollows with your zanpakutō", "Land blows after Stillness", "Defeat a great Hollow with your zanpakutō"),
  dict(gatekeeper="Afternoon. It's good to see a robe that's been ironed.", captain="A Reaper. We've a chair for you. We've a lot of chairs.", trader="A Reaper! You people never haggle. I love you all.", smith="Reaper, eh? Then you'll be wanting it sharp and nothing else. Good.", archivist="Oh, one of ours. You'd be surprised how few of our books are about us.")),
 **K("hollow", "Hollow", "Something is missing, and you fill the gap with whatever you defeat. You start small. You don't stay small.", "Always: defeating enemies heals you, and your zanpakutō becomes claws. You grow at Awakened and again at Transcendent, with more health, damage and speed each time. At first you have 2 fewer hearts.", "%s, Howl: hurts, slows and weakens everything around you.", "There's a draught where your heart used to be. It isn't unpleasant.", ("Defeat enemies", "Catch enemies in your Howl", "Grow into your second shape (reach Awakened)"),
  dict(gatekeeper="HOLLOW! Oh. You wiped your feet. ...I'm going to need you to sign something.", captain="I've been fighting your sort for a very long time. Not one of you ever knocked before. Sit down, if you can, in that.", trader="Mask on in the shop is fine. Teeth on the counter isn't.", smith="Those aren't a sword. ...No, go on, give them here. I've never done claws.", archivist="A Hollow who reads. Please don't eat the page corners. The last one did.")),
 **K("unmasked", "Unmasked", "You were a Hollow until you broke your own mask. You kept a piece, so you'd remember, and what you were is folded up inside your sword.", "Always: 4 armor and 2 toughness, from skin that never quite went soft.", "%s, Unfold: for 20 seconds you wear what you used to be. A quarter more damage, much more armor, and you're faster and hard to move.", "Half of your face is warm. The other half remembers.", ("Unfold", "Defeat enemies while unfolded", "Defeat a great Hollow while unfolded"),
  dict(gatekeeper="Is that a mask, or half a mask? There's a different form for half.", captain="So you broke it yourself. I've met captains who couldn't do that.", trader="Lovely bit of bone. I'd offer you a price, but I can see it's attached.", smith="There's something folded up in that blade, isn't there? I won't touch it. I'll only polish round it.", archivist="I've got nine books on how it can't be done. Would you mind signing them?")),
 **K("wakeful", "Wakeful", "Your people swore to stay awake until morning. They shoot what they see, and they see a long way. You breathe in the light that's lying about.", "Always: your zanpakutō becomes a bow, and your essence comes back by itself. Hollows do 15% more damage to you.", "%s, Gather: draws in a quarter of your essence over 5 seconds, and you run faster while it lasts.", "You blink. You realise it's the first time today.", ("Hit enemies with your bow", "Defeat enemies from 20 blocks or more", "Defeat Hollows"),
  dict(gatekeeper="Long Watch? You're a long way from your tower. Get any sleep? No. Silly question.", captain="I wrote to your people once, about sharing a watch. It took them forty years to answer. They said they were busy.", trader="Tea? Coffee? I've got something Hachiro shouldn't really be selling.", smith="Bows. All right. String's not my department.", archivist="We've one of your diaries. It just says \"still awake\", four thousand times. It's very moving.")),
 **K("keepsaker", "Keepsaker", "You're only a person. But there was one thing you never threw away, and it turns out that it never let go of you, either.", "Always: choose one ordinary item to be your keepsake. In your hand it's a strong weapon that grows with your rank, and you keep it when you die.", "%s with an ordinary item: make it your keepsake. With your keepsake, Bright Step: go 8 blocks where you look, even in the air, and hit whoever is in the way.", "You check your pocket. It's still there.", ("Choose a keepsake", "Defeat enemies with your keepsake", "Travel by Bright Step (blocks)"),
  dict(gatekeeper="Anything to declare? ...A what? And it does what?", captain="No robe, no mask, and you walked in here with that in your hand. I think you may be the bravest person I've met this year.", trader="Ooh, what's that? Not for sale? No. No, I can see that. Forget I asked.", smith="I can't improve that. Whoever gave it to you already did the work.", archivist="People leave things here, you know. In the books. A ticket, a leaf. I never throw them out.")),
}
TEXT.update(K("bearer", "Maskbearer", "You turned round, and there was somebody there. You fought, and then you stopped fighting. It wears your face, and now and then you wear its.", "Always: 10% more damage with your own zanpakutō.", "%s, Stillness. Sneak and press it for your mask: at least 15 seconds of 30%% more damage, healing from your hits, and speed. Do it again to take it off early.", "Somebody else breathes out when you do. You'll get used to it.", ("Put on your mask", "Defeat enemies with your mask on", "Defeat a great Hollow with your mask on"),
  dict(gatekeeper="One of you, is it? Or... should I be putting down two?", captain="You went and looked at it. Most of us just sleep with a lamp on. Sit down. Both of you.", trader="I'll do you two for one. Seems only right.", smith="That crack's been mended with gold. Whoever did it knew that it didn't need hiding.", archivist="Do you share dreams? Sorry. It's only that there's a form, and that's the first question.")))
TEXT.update({
 "kin.ssbleach.bearer.resting": "Your mask needs %s more seconds", "kin.ssbleach.bearer.one": "You can only wear one mask at a time.",
 "kin.ssbleach.unmasked.own": "You broke it yourself, with your own hands. It never quite left: defeating enemies heals you a little, and Unfold lasts 30 seconds instead of 20.", "kin.ssbleach.unmasked.captain.own": "You did it by hand? With nobody holding the door? ...Stand up straight. I'm going to salute you, and then we're going to talk about something else.",
 "dimension.ssbleach.still_water": "The Still Water", "biome.ssbleach.still_water": "The Still Water", "quest.shadowslave.dimension.ssbleach.still_water": "the Still Water", "entity.ssbleach.within": "The Rest of You", "entity.ssbleach.within.reaper": "The Rest of You", "entity.ssbleach.within.hollow": "Your Mask",
 "within.ssbleach.reaper.button": "Turn round and face it", "within.ssbleach.hollow.button": "Break your mask", "within.ssbleach.button.later": "Something waits, at Ascended",
 "within.ssbleach.nobody": "There's nobody in there but you. Only Reapers and Hollows have somebody to face.", "within.ssbleach.later": "You can hear it, but not well enough. Come back when you're Ascended.", "within.ssbleach.not_here": "You need somewhere you know: the Overworld, the Seireitei, Hueco Mundo or the Forest of Menos.", "within.ssbleach.footing": "Both feet on the ground first.", "within.ssbleach.fighting": "Not while something's trying to kill you.", "within.ssbleach.resting": "Your hands are still shaking. Try again in %s seconds.",
 "within.ssbleach.reaper.calls": "Something behind you breathes in when you do. Type /ssbleach race when you're ready to turn round.", "within.ssbleach.hollow.calls": "Your mask has started to ache, like a tooth. Type /ssbleach race if you want to do something about it.",
 "within.ssbleach.reaper.begins": "You're inside your own sword. Beat it, but don't finish it. The door behind you is always open.", "within.ssbleach.hollow.begins": "You're inside your own sword, and so is your mask. Only blows to its face really count. Every crack in it is a crack in you. The door behind you is always open.",
 "within.ssbleach.reaper.hello": "\"You took your time. I've been standing behind you for years.\"", "within.ssbleach.reaper.mask": "\"All right. Let me show you what you left in here.\"", "within.ssbleach.reaper.kneels": "\"...Well? Go on. That's what you came for, isn't it?\"", "within.ssbleach.reaper.struck": "\"I thought so. Again, then.\"", "within.ssbleach.reaper.hand": "Don't strike. Right-click to hold out your hand.", "within.ssbleach.reaper.taken": "\"Oh,\" it says. \"I'd got a whole speech ready.\"",
 "within.ssbleach.hollow.hello": "It has your face on. It's had it on for so long that it thinks it's the other way round.", "within.ssbleach.hollow.crack.1": "The first crack. You feel cold air on your cheek, and you'd forgotten that you had one.", "within.ssbleach.hollow.crack.2": "The second. You remember somebody's name.", "within.ssbleach.hollow.crack.3": "The third. There's one piece left, and it's holding on by itself.", "within.ssbleach.hollow.aim": "Hit its mask: aim for the face.", "within.ssbleach.hollow.hand": "Right-click to take the last piece, or go out by the door and stay as you are.", "within.ssbleach.hollow.taken": "It comes away in your hand. It weighs hardly anything.",
 "within.ssbleach.lost": "You wake up where you were. It's still in there. It says you can try again in half a minute.", "within.ssbleach.left": "You close the door behind you. It'll wait.", "within.ssbleach.left_it": "You leave it there, and you stay as you are. That's an answer too."})
CHAPTER = {"id": "ssbleach_races", "title": "The Five Races", "icon": "ssbleach:unwritten_name", "entries": [
  entry("What Are You?", "After your zanpakutō tells you its name, you choose what you are. It has an opinion, but **the choice is yours**. Your race is separate from your Aspect, so any race can have any Aspect.", "", "- Press **Z** for your race's power. You can change the key in Controls.", "- Type **/ssbleach race** to see your race and your **three deeds**.", "- Each deed gives Reishi Dust and Soul Candy. The first also gives a book. All three make your power ready **a quarter sooner**, and you get an **Unwritten Name**.", "", "People in the Seireitei notice what you are. Go and say hello."),
  entry("Reaper", "The sword is yours, so use it.", "", "- **Always:** 10% more damage with your own zanpakutō.", "- **Stillness** (15 essence, 25 seconds): less damage for 4 seconds, and your next zanpakutō blow within 10 seconds hits half again as hard. That works for Shikai as well."),
  entry("Hollow", "You start with 2 fewer hearts and end up the strongest of all up close.", "", "- **Always:** defeating enemies heals you, and your zanpakutō becomes quick **claws**.", "- **You grow** at Awakened and at Transcendent. Each shape has more health, damage and speed, and you can see it.", "- **Howl** (20 essence, 16 seconds): hurts, slows and weakens everything around you."),
  entry("Unmasked", "A Hollow that broke its own mask.", "", "- **Always:** 4 armor and 2 toughness.", "- **Unfold** (40 essence, 75 seconds): for 20 seconds you do a quarter more damage and have 5 more armor and 3 more toughness on top. You're faster, and hard to push."),
  entry("Wakeful", "The archers of the Long Watch, who swore not to sleep.", "", "- **Always:** your zanpakutō is a **bow**. Hold right-click to draw it, for 4 essence a shot. Its element works on arrows. **Tap** right-click for Shikai, and **sneak** for Bankai.", "- Your essence slowly comes back by itself.", "- **Hollows do 15% more damage to you.** Keep your distance.", "- **Gather** (30 seconds): a quarter of your essence back over 5 seconds, and you run faster."),
  entry("Keepsaker", "Just a person, with one thing they never threw away.", "", "- Hold something ordinary and press the key to make it your **keepsake**. It can't be a weapon, a tool, armor or food. A clock, a book or a flower is fine.", "- In your hand it's a **weapon** that grows with your rank. You keep it when you die.", "- **Bright Step** (10 essence, 4.5 seconds): 8 blocks where you're looking, in the air as well, through anyone in the way.", "- To choose another, sneak and press the key with the new one in your hand."),
  entry("The Still Water", "At **Ascended**, a Reaper or a Hollow can go further. Your screen (**/ssbleach race**) gets a new button, and it takes you **inside your own sword**. Somebody is waiting there with your face and your weapon.", "", "- Go from the Overworld, the Seireitei, Hueco Mundo or the Forest of Menos.", "- **You can't die in there.** If you lose, you wake up where you were and can try again after 30 seconds.", "- The door behind you is always open.", "- It cuts, it lunges, and it **howls**: jump as the ring goes off, or keep 7 blocks away. When it **sinks** into the floor, it's about to come up behind you.", "- No single blow takes more than about a tenth of its health."),
  entry("Hollow to Unmasked", "Break your own mask.", "", "- Only blows to its **face** do full damage.", "- It cracks three times, and **each crack costs you a quarter of the health you have left**.", "- At the end, **take the last piece** and you're Unmasked for good. Or walk out by the door and stay a Hollow.", "- An Unmasked who did it this way is stronger: defeating enemies heals you a little, **Unfold lasts 30 seconds**, and the splinters follow you about."),
  entry("Reaper to Maskbearer", "Meet the rest of you.", "", "- At half health it puts its mask on. It gets faster, and its blows heal it.", "- When it kneels, **stop**. Hold out your hand with right-click. If you strike it, it gets up again.", "- A **Maskbearer** keeps everything a Reaper has, with any Aspect.", "- **Sneak and press Z** for your mask (35 essence, a minute's rest): 30% more damage, healing from your hits, 15% less damage taken, and speed. It lasts 15 seconds, and a second longer for every 10 enemies you defeat with it on, up to 30.", "- If it runs out by itself, you're weak for 4 seconds. Take it off early and it's ready sooner."),
  entry("Changing Your Mind", "An **Unwritten Name** lets you choose again. It's only used up if you go through with it. Make one on the Soul Forge from a Grain of Zero, 2 Intact Masks, 4 paper and 2 Reishi Dust, or finish all three deeds for a free one.", "", "Your deeds for each race are remembered if you come back to it."),
 ]}
LORE = {
 "kin/bearer": ("Conversation, One Side Only", "in very small writing", 5, ["You're taller than I thought. No, you're not, are you? You're exactly the same.", "I don't want to win. I did. Then I looked at what I'd get, and it was only you, but with nobody in it.", "Do you mind if I hold the lamp for a bit?"]),
 "kin/broken": ("Instructions", "no name, on the back of a shard", 5, ["1. Find a quiet place. 2. Find the edge with your thumb. 3. Pull.", "4. You'll want to stop. That isn't you, that's the mask. It has been doing the talking for some time.", "5. Afterwards, say something out loud. Anything. I said \"oh\". I'd got a nice voice. Nobody had told me."]),
 "kin/reaper": ("A Clean Robe", "the third seat, Third Watch", 6, ["You put the robe on in the morning. You take it off at night. In between you try to deserve it.", "People think it's the sword. It isn't. Anybody can carry a sword. It's the part where you stand quite still first, and make sure."]),
 "kin/hollow": ("What It's Like", "scratched into a wall, quite neatly", 6, ["At first there's only the gap. Everything you do is about the gap.", "Then one day you've filled it, more or less, and you look up and you're twenty feet tall and nobody's left to tell.", "If you're reading this and you're still small: remember somebody's name. Any name. It helps later."]),
 "kin/unmasked": ("Half a Face", "no name, on the back of a shard", 6, ["It hurts. I'm told people ask. It hurts exactly as much as you'd think.", "I kept a piece. They said, why would you keep a piece? Because it was mine. I was that. I'm not going to pretend it was somebody else."]),
 "kin/wakeful": ("The Oath, Annotated", "a cadet of the Long Watch", 6, ["\"I will keep my eyes open.\" (Both? They won't say.)", "\"I will shoot what comes out of the dark.\" (What if it's Gerd? Gerd came out of the dark on Tuesday.)", "\"I will be here in the morning.\" (I like this one. I don't have a joke for this one.)"]),
 "kin/keepsaker": ("Lost Property", "Fumi", 6, ["One (1) button, brass. One (1) ticket, return half. One (1) spoon.", "A man came in for the spoon. He'd walked for eleven days. I asked him what was so special about it, and he held it up, and every lamp in the archive came on.", "He said it was his mother's. I said, yes, I expect it was."]),
}
QUESTS = [("what_you_are", "What You Are", "Your sword knows its own name. Now it would like to know yours. If nobody asks you, type /ssbleach race.", "Well. That explains a few things.", "sleeper", "ssbleach:unwritten_name", [{"type": "flag", "tag": "ssbleach", "flag": "kin", "text": "Choose your race"}], {"coins": 30}, "a_name"),
 ("what_you_do", "What You Do", "Every race has three deeds. Type /ssbleach race to see yours, and do one of them.", "That felt natural. Worryingly so, in some cases.", "sleeper", "ssbleach:reishi_dust", [{"type": "flag", "tag": "ssbleach", "flag": "deed", "text": "Finish one of your deeds"}], {"coins": 60}, "what_you_are"),
 ("what_you_become", "What You Become", "Finish all three of your race's deeds.", "Nobody could mistake you for anything else now.", "sleeper", "ssbleach:unwritten_name", [{"type": "flag", "tag": "ssbleach", "flag": "kin_master", "text": "Finish all three deeds"}], {"coins": 200, "items": [{"item": "ssbleach:reishi_dust", "count": 24}]}, "what_you_do"),
 ("what_you_hide", "What You Hide", "For Reapers and Hollows. When you're Ascended, type /ssbleach race and go inside your own sword. Any other race can use an Unwritten Name to become one first, or leave this be.", "You went in alone and came out with company. Or with less of a face, and more of one.", "ascended", "ssbleach:asauchi", [{"type": "flag", "tag": "ssbleach", "flag": "within", "text": "Face what's behind your mask"}], {"coins": 400, "items": [{"item": "ssbleach:soul_candy", "count": 16}]}, "what_you_become")]
for n, t, d_, done, *_ in QUESTS: TEXT.update({f"quest.ssbleach.{n}.title": t, f"quest.ssbleach.{n}.desc": d_, f"quest.ssbleach.{n}.done": done})
def build(res):
    D = os.path.join(res, "data/ssbleach")
    def put(path, obj): p = os.path.join(D, path); os.makedirs(os.path.dirname(p), exist_ok=True); json.dump(obj, open(p, "w", encoding="utf-8"), ensure_ascii=False, indent=2)
    for k, (title, by, w, pages) in LORE.items(): put(f"lore_books/{k}.json", {"title": title, "author": by, "areas": ["ssbleach:kin"], "weight": w, "pages": pages})
    au = json.load(open(os.path.join(D, "lore_people/unnamed.json"))); au["authors"] = sorted(set(au["authors"]) | {b for _, b, _, _ in LORE.values()}); put("lore_people/unnamed.json", au)
    n = "still_water"; old = json.load(open(os.path.join(D, "worldgen/noise_settings/falling_palace.json"))); bio = json.load(open(os.path.join(D, "worldgen/biome/falling_palace.json"))); kind = json.load(open(os.path.join(D, "dimension_type/falling_palace.json")))      # nothing at all; kin/Inside.java builds what's needed
    put(f"worldgen/noise_settings/{n}.json", old); put(f"worldgen/biome/{n}.json", {**bio, "features": [], "effects": {"sky_color": 0x232C5C, "fog_color": 0x9E9EC2, "water_color": 0x5A6CB4, "water_fog_color": 0x222C5A}}); put(f"dimension_type/{n}.json", {**kind, "effects": "ssbleach:" + n, "ambient_light": 0.3, "fixed_time": 18000, "has_skylight": True})
    put(f"dimension/{n}.json", {"type": "ssbleach:" + n, "generator": {"type": "minecraft:noise", "settings": "ssbleach:" + n, "biome_source": {"type": "minecraft:fixed", "biome": "ssbleach:" + n}}}); put("loot_tables/entities/within.json", {"type": "minecraft:entity", "pools": []})
    for i, (q, _, _, _, rank, icon, obj, rew, need) in enumerate(QUESTS): put(f"quests/{q}.json", {"type": "story", "order": 9022 + i * 2 if i < 3 else 9208, "requires": ["ssbleach:" + need], "min_rank": rank, "icon": icon, "objectives": obj, "rewards": rew})
if __name__ == "__main__":
    for n in sys.argv[2:] or ALL:
        f, glow = ALL[n](); big = n in ("kin_hollow_3",); d = sculpt(f, paint(1300 + len(n), glow)(f), (-13, 9 if n != "kin_hollow_3" else 6.5, -7), (13, 43 if "hollow" in n else 40 if "broken" in n else 37, 22 if big else 11), 0.16, 9000 if "1" in n or n in ("kin_unmasked", "kin_wakeful", "kin_keepsaker", "kin_bearer_hip") else 14000, 1024, sys.argv[1] + "/assets/ssbleach/", n); [preview(d, f"/tmp/{n}_{y}.png", y, 600) for y in (24, 150)]
