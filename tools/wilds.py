"""The Hollows of the wide desert: four kinds with bodies, masks and colours of their own, more faces for the ones there already were, and the Vasto Lorde. All original designs."""
import math, os, sys
import numpy as np
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from sculpt import A, Figure, ball, cone, sheet, noise3, smooth, mix, unit, bone_paint, skin_paint, build as sculpt, preview, lesser, winged
from folk import both, minus, above, below, flat

# a coat: dark and light of the skin, its veins, the eyes' light and their middle, what's painted on the mask, and how the bone is tinted
COATS = {"ash": ((34, 40, 48), (104, 110, 112), (20, 22, 30), (255, 176, 40), (255, 222, 130), (150, 66, 34), (1, 1, 1)),
 "moss": ((26, 44, 34), (96, 128, 92), (14, 26, 20), (150, 255, 90), (220, 255, 180), (36, 96, 62), (.96, 1, .92)),
 "rust": ((64, 26, 24), (168, 92, 70), (36, 12, 14), (255, 90, 60), (255, 196, 160), (120, 20, 26), (1, .95, .88)),
 "night": ((26, 28, 62), (98, 104, 168), (14, 14, 38), (120, 200, 255), (214, 242, 255), (40, 60, 150), (.94, .97, 1)),
 "plum": ((48, 26, 58), (142, 96, 150), (26, 12, 34), (230, 110, 255), (246, 206, 255), (112, 32, 120), (1, .96, 1)),
 "sand": ((112, 92, 66), (214, 194, 156), (78, 58, 42), (255, 210, 90), (255, 240, 190), (92, 58, 30), (1, .97, .9)),
 "coal": ((14, 14, 18), (58, 58, 66), (110, 30, 26), (255, 60, 50), (255, 190, 170), (170, 28, 28), (.90, .88, .86))}
def coat(kind_of, seed, marks, hole, dark_tips=2.2):
    k = COATS[kind_of]
    def paint(p, n, kind, edge):
        c = skin_paint(p, n, *k[:3], seed); belly = smooth(-0.2, -0.9, n[:, 1]); c = mix(c, A(*k[1]) * 1.12, 0.3 * belly); spots = noise3(p, 3.2, seed + 40, 2); c = mix(c, A(*k[0]) * 0.7, 0.55 * smooth(0.45, 0.8, spots) * (n[:, 1] > -0.1))
        h = hole(p); c = mix(c, A(*k[2]) * 0.5, (kind == 0) * smooth(0.3, -0.3, h)); c = mix(c, (200, 186, 158), 0.75 * (kind == 0) * np.exp(-((h - 0.35) / 0.3) ** 2))
        b = bone_paint(p, seed + 9) * A(*k[6]); b = mix(b, k[5], np.clip(marks(p), 0, 1) * 0.9); b = mix(b, (46, 40, 42), 0.7 * smooth(dark_tips, 0.2, p[:, 1])); c = np.where((kind == 1)[:, None], b, c); g = np.zeros_like(c); g[kind == 2] = k[3]; c[kind == 2] = k[4]; return c, g
    return paint
def stripe(d, w): return np.exp(-(d / w) ** 2)
def limbs(m): return lambda x, y, z: (x * m, y, z)
SIDES = (("right", 1), ("left", -1))

def prowler(c):
    """Long, low and fast: a hound with a hound's skull, worn on the outside."""
    f = Figure(0.55); B = f.bone; root = B("root", None, (0, 15, 7)); chest = B("chest", root, (0, 16, -2)); neck = B("neck", chest, (0, 18, -8)); head = B("head", neck, (0, 21, -13)); jaw = B("jaw", head, (0, 19.6, -14)); t1, t2, t3 = B("tail", root, (0, 16.5, 12)), B("tail2", "tail", (0, 14, 19)), B("tail3", "tail2", (0, 13, 26))
    f.flesh(root, ball((0, 15.5, 7), (3.3, 3.9, 5))); f.flesh(root, cone((0, 16, 7), 3.0, (0, 16, 0), 3.3)); f.flesh(chest, ball((0, 16, -3.4), (4.2, 5.4, 6))); f.flesh(neck, cone((0, 17.6, -7), 3.4, (0, 21, -13), 2.3)); f.flesh(head, ball((0, 21.4, -14.4), (2.3, 2.2, 3))); f.flesh(t1, cone((0, 16.4, 11), 1.8, (0, 14, 19), 1.2)); f.flesh(t2, cone((0, 14, 19), 1.2, (0, 13, 26), 0.8)); f.flesh(t3, cone((0, 13, 26), 0.8, (0, 15, 33), 0.2))
    for i in range(9): t = i / 8; y = 21.6 - 2.4 * abs(t - 0.2); f.horn(chest if t < .5 else root, cone((0, y - 1.4, -7 + 17 * t), 0.75, (0, y + 3.0 - 1.6 * t, -4.2 + 18 * t), 0.08))
    for i in range(5):
        for m in (1, -1): f.flesh(chest, cone((0.6 * m, 20.4, -5.4 + 2.2 * i), 0.5, (4.0 * m, 14.6, -6.2 + 2.2 * i), 0.42))
    for s, m in SIDES:
        M = limbs(m); ua, fa, hd = B(s + "_arm", chest, M(3.6, 17, -5)), B(s + "_fore", s + "_arm", M(4.8, 10.4, -3)), B(s + "_hand", s + "_fore", M(4.6, 3, -5.4)); f.flesh(ua, ball(M(3.7, 16.4, -4.8), (2.1, 3.6, 2.7))); f.flesh(ua, cone(M(3.9, 16, -4.8), 2.0, M(4.8, 10.4, -3), 1.25)); f.flesh(fa, cone(M(4.8, 10.4, -3), 1.25, M(4.6, 3, -5.2), 0.85)); f.flesh(hd, ball(M(4.6, 1.7, -6.4), (1.4, 1.1, 1.9))); f.horn(fa, cone(M(4.9, 10.6, -2.2), 0.7, M(5.4, 13.4, 1.4), 0.07))
        th, sh, ft = B(s + "_thigh", root, M(3, 15.6, 8.6)), B(s + "_shin", s + "_thigh", M(4.4, 9.4, 5.6)), B(s + "_foot", s + "_shin", M(4.2, 3.6, 11)); f.flesh(th, ball(M(3.2, 14.4, 8.6), (2.2, 4.0, 3.2))); f.flesh(th, cone(M(3.4, 13.6, 8.4), 2.3, M(4.4, 9.4, 5.8), 1.4)); f.flesh(sh, cone(M(4.4, 9.4, 5.8), 1.3, M(4.2, 3.8, 10.8), 0.8)); f.flesh(ft, cone(M(4.2, 3.6, 10.8), 0.85, M(4.4, 1.3, 7.4), 1.0))
        for bone, x, z in ((hd, 4.6, -7.4), (ft, 4.4, 6.6)):
            for k in (-1, 0, 1): f.horn(bone, cone(M(x + k * 0.75, 1.4, z), 0.5, M(x + k * 1.05, 0.25, z - 2.6), 0.07))
        f.horn(head, cone(M(1.5, 23.4, -13.2), 0.95, M(3.2, 28.8, -9.4), 0.08)); f.light(head, ball(M(1.42, 22.4, -16.2), 0.5)); f.cut(ball(M(1.75, 22.4, -16.9), (0.95, 0.62, 1.3), (0, 0, -24 * m)))
        for k in range(5): z = -22.2 + k * 1.25; x = 0.55 + 0.24 * k; f.horn(head, cone(M(x, 20.1, z), 0.28, M(x, 18.8 - 0.5 * (k == 0), z), 0.05)); f.horn(jaw, cone(M(x * .9, 18.0, z + .6), 0.26, M(x * .9, 19.2, z + .6), 0.05))
    f.horn(head, ball((0, 22.2, -14.8), (2.6, 2.4, 3))); f.horn(head, cone((0, 21.6, -16), 1.85, (0, 20.6, -22.6), 0.95)); f.horn(head, ball((0, 20.7, -22.8), (1.05, 0.85, 0.8))); f.horn(jaw, cone((0, 18.6, -14.6), 1.05, (0, 17.6, -21.8), 0.6)); f.cut(ball((0, 19.0, -19), (1.0, 0.42, 5))); f.cut(cone((-9, 16, -3.4), 1.5, (9, 16, -3.4), 1.5), "flesh")
    ax = lambda p: np.abs(p[:, 0]); marks = lambda p: ((stripe(ax(p) - 0.35, 0.2) + stripe(p[:, 1] - 23.4 - 0.4 * ax(p), 0.22)) * (p[:, 2] < -13.5) * (p[:, 1] > 21) + 9 * (np.hypot((ax(p) - 1.7) / 1.0, (p[:, 1] - 22.4) / 0.75) < 1.05) * (p[:, 2] < -14.8) * 0.12 * 0)
    return f, coat(c, 101, marks, lambda p: np.hypot(p[:, 1] - 16, p[:, 2] + 3.4) - 1.5), (-9, -0.6, -26), (9, 31, 35), 0.27, 5200, 1024

def crusher(c):
    """All shoulders. It walks on its knuckles, and its mask is a wall with tusks."""
    f = Figure(1.0); B = f.bone; root = B("root", None, (0, 17, 5)); chest = B("chest", root, (0, 24, 0)); head = B("head", chest, (0, 33, -8)); jaw = B("jaw", head, (0, 28.6, -9))
    f.flesh(root, ball((0, 16.6, 5), (6.6, 6, 5.6))); f.flesh(chest, cone((0, 18, 4), 6.4, (0, 28, -1), 8.6)); f.flesh(chest, ball((0, 29.5, -1.6), (11.8, 8, 8.4))); f.flesh(head, ball((0, 32.4, -9), (4.4, 4.4, 4.4)))
    for i in range(5):
        for m in (1, -1): f.flesh(chest, cone((1.0 * m, 34.6 - i * 3.0, 6.0 + 0.5 * i), 1.3, (9.4 * m, 30.4 - i * 2.7, 3.4 + i * .5), 0.8))
    r = np.random.default_rng(3)
    for i in range(13): x = -8.4 + 1.4 * i; f.horn(chest, cone((x, 35.4 - 0.075 * x * x, 2.2), 1.15, (x * 1.18, 40.2 - 0.07 * x * x + 2 * r.random(), 6.6), 0.12))
    for s, m in SIDES:
        M = limbs(m); ua, fa, hd = B(s + "_arm", chest, M(11, 30.4, -2)), B(s + "_fore", s + "_arm", M(15.6, 18, -3.4)), B(s + "_hand", s + "_fore", M(14.6, 5.4, -7)); f.flesh(ua, ball(M(12, 30, -2), (5.9, 6, 5.9))); f.flesh(ua, cone(M(12.4, 28.6, -2), 5, M(15.6, 18, -3.4), 3.8)); f.flesh(fa, cone(M(15.6, 18, -3.4), 4.1, M(14.8, 6, -6.8), 4.4)); f.flesh(fa, ball(M(15.6, 12, -4.8), (4.9, 6, 4.9))); f.flesh(hd, ball(M(14.6, 3.6, -7.8), (4.4, 3.4, 4)))
        for k in range(4): f.flesh(hd, cone(M(11.8 + 1.85 * k, 3.6, -10.4), 1.35, M(11.9 + 1.85 * k, 1.2, -10.4), 1.15)); f.horn(hd, ball(M(11.8 + 1.85 * k, 4.2, -11.4), (0.95, 0.95, 0.8)))
        f.horn(fa, minus(both(cone(M(15.7, 16.6, -4), 4.9, M(14.9, 7.6, -6.6), 5.1), lambda p: p[:, 2] + 4.4), cone(M(15.7, 17, -4), 4.3, M(14.9, 7, -6.6), 4.5)))
        th, sh, ft = B(s + "_thigh", root, M(4.6, 15, 5.4)), B(s + "_shin", s + "_thigh", M(6.8, 9, 2.6)), B(s + "_foot", s + "_shin", M(6.8, 3, 6)); f.flesh(th, cone(M(4.6, 15, 5.4), 4.2, M(6.8, 9, 2.8), 2.9)); f.flesh(sh, cone(M(6.8, 9, 2.8), 2.7, M(6.8, 3.2, 5.8), 2.1)); f.flesh(ft, ball(M(7, 1.9, 3.8), (2.5, 1.8, 3.6)))
        for k in (-1, 0, 1): f.horn(ft, cone(M(7 + 1.4 * k, 1.5, 0.8), 0.8, M(7.2 + 1.7 * k, 0.3, -1.4), 0.1))
        f.horn(head, cone(M(3.4, 27.6, -12), 1.2, M(6.4, 34.4, -16.6), 0.1)); f.horn(head, cone(M(3.9, 35.2, -9.6), 1.7, M(9.6, 37.4, -11.8), 0.9)); f.horn(head, cone(M(9.6, 37.4, -11.8), 0.95, M(11.4, 42.6, -15), 0.08)); f.light(head, ball(M(1.9, 32.6, -13.0), 0.62)); f.cut(ball(M(2.0, 32.5, -14.6), (1.35, 0.6, 1.8), (0, 0, 14 * m)))
        for k in range(3): f.horn(head, cone(M(0.55 + 1.15 * k, 28.9, -13.5 + .25 * k), 0.55, M(0.55 + 1.15 * k, 27.1, -13.6 + .25 * k), 0.3))
    slab = lambda p: np.maximum(np.maximum(np.abs(p[:, 0]) + 0.10 * np.abs(p[:, 1] - 33) - 4.9, np.abs(p[:, 1] - 32.9) + 0.05 * p[:, 0] ** 2 - 4.7), np.abs(p[:, 2] + 11.6 - 0.05 * p[:, 0] ** 2) - 2.1) ; f.horn(head, slab); f.horn(head, cone((-3.6, 34.3, -13.6), 0.85, (3.6, 34.3, -13.6), 0.85)); f.horn(jaw, cone((-2.7, 27, -11.2), 1.35, (2.7, 27, -11.2), 1.35)); f.horn(jaw, ball((0, 26.8, -12.2), (2.6, 1.4, 1.7)))
    f.cut(cone((0, 24, -20), 2.9, (0, 24, 20), 2.9), "flesh"); ax = lambda p: np.abs(p[:, 0]); marks = lambda p: (stripe(ax(p) - 1.0, 0.32) * (p[:, 1] > 34.8) + stripe(ax(p) - 3.5 + 0.1 * (p[:, 1] - 30), 0.34) * (p[:, 1] < 31.6)) * (p[:, 2] < -11) * (p[:, 1] > 27) * (p[:, 1] < 39)
    return f, coat(c, 121, marks, lambda p: np.hypot(p[:, 0], p[:, 1] - 24) - 2.9, 1.0), (-22, -0.6, -20), (22, 46, 14), 0.42, 6000, 1024

def coiler(c):
    """A serpent as thick as a man, with a hood of ribs. Most of the time all you see is the sand moving."""
    f = Figure(0.6); B = f.bone; path = [(0, 25, -3), (0, 20, -0.5), (0, 13, 1.4), (0, 6, 1), (0, 2.8, 7), (3.4, 2.4, 14), (0.5, 2.1, 21), (-3.6, 1.8, 28), (-0.6, 1.4, 36), (2.4, 1.0, 44)]; R = [2.3, 2.9, 3.1, 3.0, 2.9, 2.6, 2.2, 1.7, 1.2, 0.3]
    names = [f"s{i}" for i in range(len(path) - 1)]                                           # from the ground up: s3 stands on it, and both ways run from there
    base = B("root", None, path[3]); B("s2", "root", path[3]); B("s1", "s2", path[2]); B("s0", "s1", path[1]); head = B("head", "s0", path[0]); jaw = B("jaw", head, (0, 24.6, -5)); par = "root"
    for i in range(3, 9): B(f"s{i}", par, path[i]); par = f"s{i}"
    for i in range(9): f.flesh(f"s{i}", cone(path[i], R[i], path[i + 1], R[i + 1]))
    f.flesh(head, ball((0, 26.6, -5), (2.6, 2.4, 3.6)))
    for i in range(3, 9):
        a, b = A(*path[i]), A(*path[i + 1])
        for k in range(3): q = a + (b - a) * (k + .3) / 3; w = R[i] + (R[i + 1] - R[i]) * (k + .3) / 3; f.horn(f"s{i}", cone(tuple(q + A(0, w * .7, 0)), .55 * w / 3 + .15, tuple(q + A(0, w * 1.5, 1.6)), .06))
    for m in (1, -1):
        for k in range(5): a = 0.5 + 0.36 * k; y = 23.2 - 2.6 * k; f.flesh("s0" if k < 2 else "s1", cone((1.6 * m, y, -1.2 + .5 * k), 0.75, ((8.2 - 1.05 * abs(k - 1.4)) * m, y + 1.7, 0.4 + .35 * k), 0.28))
        f.flesh("s0", sheet([(1.4 * m, 24.4, -1.6), (7.0 * m, 25.2, 0.2), (8.4 * m, 22.6, 0.6), (7.6 * m, 17.4, 1.4), (2.6 * m, 13.6, 1.4), (1.8 * m, 18, 0)], 0.32))
        f.light(head, ball((1.55 * m, 27.4, -7.6), 0.52)); f.cut(ball((1.95 * m, 27.4, -8.2), (1.0, 0.5, 1.5), (0, 0, -30 * m))); f.horn(head, cone((0.75 * m, 25.4, -11.0), 0.42, (0.85 * m, 21.8, -10.5), 0.05)); f.horn(head, cone((1.9 * m, 28.4, -4.6), 0.8, (4.4 * m, 30.6, 0.6), 0.07)); f.horn(head, cone((1.2 * m, 29.0, -4.4), 0.7, (2.0 * m, 32.4, 0.4), 0.07))
        for k in range(3): f.horn(jaw, cone(((.5 + .3 * k) * m, 23.8, -10.6 + 1.4 * k), .24, ((.5 + .3 * k) * m, 25, -10.7 + 1.4 * k), .05))
    f.horn(head, ball((0, 27.2, -5.6), (2.95, 2.3, 3.5))); f.horn(head, cone((0, 26.8, -8), 1.9, (0, 26.0, -11.6), 1.05)); f.horn(jaw, cone((0, 23.8, -5.2), 1.5, (0, 23.4, -10.8), 0.75)); f.cut(ball((0, 24.8, -9), (1.5, .5, 3.6))); f.cut(cone((0, 14, -12), 1.35, (0, 14, 12), 1.35), "flesh")
    ax = lambda p: np.abs(p[:, 0]); marks = lambda p: (stripe(p[:, 2] + 9.6 - 0.8 * ax(p), 0.26) + stripe(p[:, 2] + 7.4 - 0.8 * ax(p), 0.26) + stripe(ax(p), 0.2)) * (p[:, 1] > 27.2) * (p[:, 2] < -3)
    return f, coat(c, 141, marks, lambda p: np.hypot(p[:, 0], p[:, 1] - 14) - 1.35, 0.3), (-10, -0.6, -13), (10, 34, 45.5), 0.29, 5200, 1024

def skitter(c):
    """Six legs, a round mask with too many eyes in it, and something to spit."""
    f = Figure(0.5); B = f.bone; root = B("root", None, (0, 10, 0)); sac = B("sac", root, (0, 11, 5)); head = B("head", root, (0, 11, -6)); jaw = B("jaw", head, (0, 8.4, -9))
    f.flesh(root, ball((0, 10, -1), (4.4, 3.4, 5.2))); f.flesh(sac, ball((0, 13, 9.6), (5.8, 5.2, 6.8), (-14, 0, 0))); f.flesh(head, ball((0, 10.8, -6.6), (3.2, 3, 2.8)))
    for i in range(6): a = i / 6 * 2 * math.pi; f.horn(sac, cone((2.9 * math.cos(a), 16.8 - .5 * math.sin(a), 9 + 3.4 * math.sin(a)), .8, (3.9 * math.cos(a), 20.6 - math.sin(a), 11 + 4.8 * math.sin(a)), .07))
    for s, m in SIDES:
        M = limbs(m)
        for k in range(3):
            z, out, far = (-3.4, -.55, 0.7)[0] + 3.3 * k, (-.7, 0.05, .75)[k], 13.4 + (k == 1); a, b = B(f"{s}_leg{k}", root, M(3.6, 10, z)), B(f"{s}_low{k}", f"{s}_leg{k}", M(3.6 + 6.2, 16.6, z + 5.4 * out)); f.flesh(a, cone(M(3.4, 10, z), 1.3, M(9.8, 16.6, z + 5.4 * out), 0.75)); f.flesh(b, cone(M(9.8, 16.6, z + 5.4 * out), 0.85, M(far, 5, z + 9 * out), .5)); f.horn(b, cone(M(far, 5.6, z + 9 * out), .62, M(far + .8, 0.1, z + 10.4 * out), .07)); f.horn(a, cone(M(9.8, 16.9, z + 5.4 * out), .6, M(11, 19.6, z + 5.8 * out), .06))
        for (x, y, r) in ((1.0, 11.4, .5), (2.15, 12.4, .4), (2.5, 10.6, .34), (0.9, 13.3, .3)): f.light(head, ball(M(x, y, -9.55 + .16 * x * x), r)); f.cut(ball(M(x * 1.04, y, -10.4 + .16 * x * x), (r * 1.35, r * 1.15, 1.2)))
        f.horn(jaw, cone(M(1.2, 8.2, -9.4), .75, M(2.6, 6.4, -12), .6)); f.horn(jaw, cone(M(2.6, 6.4, -12), .6, M(0.8, 4.4, -13.2), .06))
    f.horn(head, both(ball((0, 11.4, -7.4), (4.3, 4.3, 2.9)), lambda p: p[:, 2] + 6.4)); f.horn(head, minus(ball((0, 11.4, -7.2), (4.8, 4.8, 1.4)), ball((0, 11.4, -8.4), (4.1, 4.1, 2.2)))); f.cut(cone((0, 0, 10), 1.6, (0, 30, 10), 1.6), "flesh"); r_ = lambda p: np.hypot(p[:, 0], p[:, 1] - 11.4); marks = lambda p: (stripe(r_(p) - 3.7, .2) + stripe(np.sin(6 * np.arctan2(p[:, 1] - 11.4, p[:, 0])), .16) * (r_(p) > 2.9) * (r_(p) < 3.7)) * (p[:, 2] < -7.2) * (p[:, 1] > 7)
    return f, coat(c, 161, marks, lambda p: np.hypot(p[:, 0], p[:, 2] - 10) - 1.6, 1.4), (-17, -0.6, -15), (17, 23, 19), 0.27, 5600, 1024

WHITE, SEAM = (236, 238, 242), (74, 58, 150)
def flat_plate(a, b, ra, rb, thin=.24):
    """A feather of bone: wide one way, thin the other, from here to there."""
    a, b = A(*a), A(*b); up = unit((b - a)[None])[0]; L = np.linalg.norm(b - a); out = unit(np.cross(up, A(1, 0, 0))[None])[0]; side = np.cross(out, up)
    def f(p): q = p - a; t = np.clip(q @ up / L, 0, 1); w = ra + (rb - ra) * t; return np.maximum(np.maximum(np.abs(q @ side) - w, np.abs(q @ out + .10 * (q @ side) ** 2) - thin), np.maximum(-(q @ up), q @ up - L)) * .8
    return f
def lord():
    """A Vasto Lorde: no bigger than you are. White armour grown out of the skin, a crown of thin horns, half a ring of bone behind it, and a cape that was wings once."""
    f = Figure(0.42); B = f.bone; root = B("root", None, (0, 16.4, 0)); chest = B("chest", root, (0, 20, 0)); head = B("head", chest, (0, 28.2, 0)); jaw = B("jaw", head, (0, 28.2, -1.2))
    f.flesh(root, ball((0, 16.4, 0), (2.7, 2.2, 2))); f.flesh(chest, cone((0, 17, 0), 1.9, (0, 21, 0), 2.3)); f.flesh(chest, ball((0, 24.2, .1), (4.2, 3.6, 2.6))); f.flesh(chest, cone((0, 26.4, .2), 1.4, (0, 29, 0), 1.15)); f.flesh(head, ball((0, 30.6, 0), (2.1, 2.7, 2.4)))
    plate = minus(flat(ball((0, 24.5, 0), (4.8, 4.0, 3.9)), .82), lambda p: 21.4 + .30 * np.abs(p[:, 0]) - p[:, 1]) if False else flat(ball((0, 24.8, -.1), (4.7, 3.4, 3.8)), .82); f.horn(chest, both(plate, lambda p: 22.6 + .34 * np.abs(p[:, 0]) - p[:, 1])); f.horn(chest, both(flat(cone((0, 28.6, .3), 2.6, (0, 26.2, .3), 3.9), .85), minus(lambda p: -np.ones(len(p)), cone((0, 26, .2), 1.5, (0, 33, -.1), 2.0))))
    for k in range(4): f.horn(chest, minus(flat(cone((0, 21.6 - 1.15 * k, 0), 2.62, (0, 21.0 - 1.15 * k, 0), 2.45), .86), lambda p: 1.0 * np.abs(p[:, 0]) - 1.6 + 0 * p[:, 1]))
    f.horn(root, flat(cone((0, 17.0, 0), 3.0, (0, 15.6, 0), 3.1), .82)); f.horn(root, sheet([(-1.5, 16.6, -2.7), (1.5, 16.6, -2.7), (.9, 9.6, -3.5), (0, 7.6, -3.7), (-.9, 9.6, -3.5)], .26))
    for s, m in SIDES:
        M = limbs(m); ua, fa, hd = B(s + "_arm", chest, M(4.4, 26, 0)), B(s + "_fore", s + "_arm", M(5.6, 20.6, .4)), B(s + "_hand", s + "_fore", M(6, 15.4, -.5)); f.flesh(ua, ball(M(4.6, 25.8, 0), (1.5, 1.6, 1.5))); f.flesh(ua, cone(M(4.7, 25.6, 0), 1.2, M(5.6, 20.6, .4), .9)); f.flesh(fa, cone(M(5.6, 20.6, .4), .95, M(6, 15.6, -.4), .7)); f.flesh(hd, ball(M(6.05, 14.5, -.7), (.7, 1.0, .9)))
        for k in range(3): f.horn(ua, minus(both(ball(M(5.0 + .35 * k, 26.4 - 1.25 * k, 0), (2.5 - .2 * k, 1.8, 2.3 - .15 * k), (0, 0, -24 * m)), above(25.4 - 1.35 * k)), ball(M(4.8 + .35 * k, 25.9 - 1.25 * k, 0), (1.9 - .2 * k, 1.3, 1.75 - .15 * k), (0, 0, -24 * m))))
        f.horn(ua, cone(M(6.2, 27.4, 0), .6, M(9.0, 31.4, .8), .05)); f.horn(fa, minus(cone(M(5.65, 20.2, .3), 1.5, M(5.98, 16.0, -.4), 1.05), lambda p: 3 - np.abs(p[:, 1] - 18) if False else -np.ones(len(p)) * 9 + 0 * p[:, 0] - 1 * 0)); f.horn(fa, cone(M(5.9, 19.6, 1.3), .6, M(7.0, 23.4, 4.4), .05))
        for k in range(4): z = -1.35 + .46 * k; f.flesh(hd, cone(M(6.3, 14.1, z), .3, M(6.2, 12.9, z - .1), .24)); f.horn(hd, cone(M(6.2, 13.1, z - .1), .3, M(5.9, 11.2, z - .5), .04))
        th, sh, ft = B(s + "_thigh", root, M(1.7, 16, 0)), B(s + "_shin", s + "_thigh", M(2.2, 9.2, -.5)), B(s + "_foot", s + "_shin", M(2.3, 2.4, .7)); f.flesh(th, cone(M(1.7, 16, 0), 1.7, M(2.2, 9.2, -.5), 1.1)); f.flesh(sh, cone(M(2.2, 9.2, -.5), 1.05, M(2.3, 2.4, .6), .75)); f.flesh(ft, cone(M(2.3, 1.9, .6), .85, M(2.4, 1.0, -2), .75)); f.horn(th, minus(both(cone(M(1.9, 15.8, 0), 2.1, M(2.25, 9.6, -.45), 1.45), lambda p, m=m: 1.7 - p[:, 0] * m), lambda p: 11 + 0 * p[:, 0] - p[:, 1])); f.horn(sh, both(cone(M(2.2, 9.6, -.6), 1.45, M(2.3, 2.6, .5), 1.05), below(9.8))); f.horn(sh, cone(M(2.2, 9.6, -1.4), .75, M(2.4, 12.4, -2.6), .06)); f.horn(ft, both(ball(M(2.35, 1.2, -.8), (1.15, 1.1, 2.3)), above(.05)))
        for k in (-1, 0, 1): f.horn(ft, cone(M(2.35 + .5 * k, .8, -2.7), .32, M(2.4 + .7 * k, .15, -4.0), .05))
        for x, h, z in ((.7, 39.4, -1.0), (1.5, 37.6, .2), (2.1, 35.6, 1.4)): f.horn(head, cone(M(x, 33.0 - .3 * x, z - .6), .42, M(x * 1.55, h, z + .5), .05))
        f.light(head, ball(M(.95, 30.9, -2.62), (.62, .13, .3), (0, 0, 12 * m))); f.cut(ball(M(1.0, 30.9, -3.2), (.80, .22, .8), (0, 0, 12 * m)))
        for k in range(4): f.horn(head, cone(M(.28 + .42 * k, 29.0 + .06 * k, -2.75 + .16 * k), .16, M(.28 + .42 * k, 28.35, -2.7 + .16 * k), .04)); f.horn(jaw, cone(M(.28 + .4 * k, 27.8, -2.6 + .16 * k), .15, M(.28 + .4 * k, 28.4, -2.6 + .16 * k), .04))
    f.horn(head, both(ball((0, 31, -.1), (2.55, 3.1, 2.95)), above(28.9))); f.horn(jaw, both(ball((0, 28.3, -.9), (1.75, 1.3, 2.0)), below(27.95))); f.horn(head, cone((0, 33.4, -2), .5, (0, 36.2, .6), .06))
    halo = lambda p: np.maximum(np.hypot(np.hypot(p[:, 0], p[:, 1] - 32.0) - 5.2, (p[:, 2] - 3.0) * 1.3) - .34, np.sin(np.arctan2(p[:, 1] - 32.0, p[:, 0]) + .5) * -5 - 1.6); f.horn(head, halo); f.horn(head, cone((0, 31.4, 1.6), .5, (0, 31.0, 3.0), .3)); f.horn(head, cone((0, 31, 3), .3, (4.3, 29.2, 3), .22))
    for k in range(6): a = math.radians(-20 + 34 * k); f.horn(head, cone((5.3 * math.cos(a), 32 + 5.3 * math.sin(a), 3), .32, (7.4 * math.cos(a), 32 + 7.4 * math.sin(a), 3.3), .04))
    for s, m in SIDES:                                                                       # the cape: long plates, one over another
        M = limbs(m); w1 = B(s + "_cape", chest, M(1.6, 26.6, 2.4)); w2 = B(s + "_cape2", s + "_cape", M(3.4, 16.5, 4.4))
        for k in range(5):
            x = .5 + 1.35 * k; y = 26.8 - .35 * k; low = 6.4 + 1.5 * k - 2.4 * (k % 2); mid = (x * 1.35, 16.5, 4.5 + .12 * k); f.horn(w1, flat_plate(M(x * .9, y, 2.4 - .2 * k), M(*mid), .95, 1.05)); f.horn(w2, flat_plate(M(*mid), M(x * 1.55, low, 5.8 + .1 * k), 1.05, .10))
    f.cut(cone((0, 23.0, -8), 1.05, (0, 23.0, 8), 1.05), None)
    def paint(p, n, kind, edge):
        c = skin_paint(p, n, (18, 16, 22), (62, 56, 68), (120, 18, 28), 181); up = np.clip(.55 + .4 * n[:, 1] + .1 * noise3(p, 1.4, 182), 0, 1); b = mix(np.broadcast_to(A(166, 160, 164), p.shape), WHITE, up); ax = np.abs(p[:, 0]); y = p[:, 1]
        crack = np.abs(noise3(p, 3.4, 183, 2)); b = mix(b, (92, 84, 92), .4 * (1 - smooth(0, .035, crack))); face = (y > 27) & (y < 34.4) & (p[:, 2] < -1); m = face * (stripe(p[:, 0], .13) * (y > 31.8) + stripe(np.hypot(ax - .95, (y - 30.9) * 1.6) - 1.0, .10)); breast = (p[:, 2] < -1.6) & (y > 21.5) & (y < 27.6); m += breast * (stripe(np.hypot(p[:, 0], y - 23.0) - 1.9, .16) + stripe(ax - .45 * (y - 23.4), .14) * (y > 24.8)); b = mix(b, SEAM, np.clip(m, 0, 1) * .92)
        h = np.hypot(p[:, 0], y - 23.0); hole = (np.abs(p[:, 2]) < 4.4) & (h < 1.12); b[hole] *= .16; c[hole] *= .3; b = mix(b, (60, 46, 52), .75 * smooth(13.2, 11.4, y) * (ax > 5))
        c = np.where((kind == 1)[:, None], b, c); eye = (kind == 2) & (p[:, 2] < -1.4) & (y > 29) & (y < 32); cape = (kind == 1) & (p[:, 2] > 2.1) & (y < 27.4) & (y > 5); b = mix(b, (58, 54, 92), .82 * cape * smooth(24, 9, y)); c = np.where((kind == 1)[:, None], b, c); hair = (kind == 2) & ~eye; st = noise3(p * A(2.4, .3, 2.4), 1.6, 184, 2); c[hair] = (A(196, 40, 44) * (.78 + .34 * st + .25 * n[:, 1])[:, None])[hair]; g = np.zeros_like(c); g[eye] = (150, 120, 255); c[eye] = (226, 214, 255); return c, g
    f.matte = False; f.tidy = True; return f, paint, (-11, -.5, -6), (11, 40.4, 8.5), 0.17, 15000, 2048

def faces(which, c):
    """The two Hollows everybody knows, with another face and another colour."""
    f, _, *rest = {"lesser": lesser, "winged": winged}[which[0]](); n = which[1]; head = "head"; keep = []
    if which[0] == "lesser":
        old = [i for i in f.hard if i[0] in ("head",)]; f.hard = [i for i in f.hard if i[0] != "head"]; M_ = [limbs(1), limbs(-1)]
        if n == 1:                                                                          # a beak, and a crest that runs back
            f.horn(head, ball((0, 26, -11.4), (3.4, 3.6, 3.4))); f.horn(head, cone((0, 25.2, -13), 2.0, (0, 22.8, -20.6), 0.25))
            for k in range(5): f.horn(head, cone((0, 28.6 - .3 * k, -12.6 + 1.5 * k), .75, (0, 33.4 - .8 * k, -9 + 2.3 * k), .08))
            for M in M_: f.horn(head, cone(M(2.6, 27, -10), .9, M(6.4, 26.6, -5.6), .08))
        else:                                                                                # wide and flat, with horns like a stag beetle's
            f.horn(head, ball((0, 25.8, -11.8), (4.5, 3.0, 2.9))); f.horn(head, ball((0, 23.9, -13.0), (2.9, 1.6, 2.5)))
            for M in M_:
                f.horn(head, cone(M(3.4, 27.2, -12), 1.1, M(7.4, 30.8, -12.4), .8)); f.horn(head, cone(M(7.4, 30.8, -12.4), .8, M(4.4, 35.4, -15.4), .08)); f.horn(head, cone(M(6.8, 31.6, -12.8), .5, M(5.2, 31.6, -15.4), .06))
                for k in range(4): z = -15.0 + k * .9; x = .6 + k * .66; f.horn(head, cone(M(x, 23.2, z), .4, M(x, 21.2, z - .1), .06))
        hole = lambda p: np.hypot(p[:, 0], p[:, 1] - 19.1) - 2.4 + 9 * (np.abs(p[:, 2] + 2) > 9); ax = lambda p: np.abs(p[:, 0])
        marks = (lambda p: (stripe(p[:, 1] - 27.4 - .3 * ax(p), .25) + stripe(ax(p) - .7, .2) * (p[:, 1] < 25)) * (p[:, 2] < -11)) if n == 1 else (lambda p: (stripe(ax(p) - 1.0 - .4 * (p[:, 1] - 26), .26) + stripe(ax(p) - 2.4 - .4 * (p[:, 1] - 26), .26)) * (p[:, 1] > 26.4) * (p[:, 2] < -11))
        return (f, coat(c, 201 + n, marks, hole), *rest)
    old = f.hard; f.hard = [i for i in old if i[0] not in ("head", "jaw")]
    if n == 1:                                                                               # an owl's round face
        f.horn(head, ball((0, 18, -13.2), (3.5, 3.3, 2.2))); f.horn(head, cone((0, 17.4, -14.8), .85, (0, 15.2, -17), .08)); f.horn("jaw", cone((0, 15.4, -12.8), .8, (0, 14.8, -15.4), .1))
        for m in (1, -1): f.horn(head, cone((2.0 * m, 20.4, -12.8), .85, (4.2 * m, 24.4, -10.4), .06))
    else:                                                                                    # a pelican's: long, heavy, with teeth
        f.horn(head, ball((0, 18, -12.8), (2.3, 2.2, 2.7))); f.horn(head, cone((0, 17.8, -14), 1.5, (0, 17.2, -23), .7)); f.horn("jaw", cone((0, 15.2, -12.6), 1.5, (0, 16.0, -22.4), .5)); f.horn(head, cone((0, 19.8, -13), .8, (0, 24.6, -8.6), .06))
        for m in (1, -1):
            for k in range(5): f.horn(head, cone(((.45 + .12 * k) * m, 16.9, -21.8 + 1.4 * k), .22, ((.45 + .12 * k) * m, 15.9, -21.8 + 1.4 * k), .04))
    hole = lambda p: np.hypot(p[:, 0], p[:, 2] + 3.2) - 1.4 + 9 * (np.abs(p[:, 1] - 14.5) > 4.5); ax = lambda p: np.abs(p[:, 0]); marks = lambda p: (stripe(ax(p) - 1.1, .2) * (p[:, 1] > 18.8) + stripe(p[:, 1] - 17 - .2 * ax(p), .18)) * (p[:, 2] < -13)
    return (f, coat(c, 221 + n, marks, hole), *rest)

ALL = {"lesser_hollow_1": lambda: faces(("lesser", 1), "moss"), "lesser_hollow_2": lambda: faces(("lesser", 2), "rust"), "winged_hollow_1": lambda: faces(("winged", 1), "night"), "winged_hollow_2": lambda: faces(("winged", 2), "sand"),
 "vasto_lorde": lord}
for n, make, coats in (("prowler", prowler, ("ash", "rust", "sand")), ("crusher", crusher, ("moss", "coal", "plum")), ("coiler", coiler, ("sand", "night", "rust")), ("skitter", skitter, ("plum", "moss", "coal"))):
    for i, c in enumerate(coats): ALL[n + (f"_{i}" if i else "")] = lambda make=make, c=c: make(c)
if __name__ == "__main__":
    for n in (sys.argv[2:] or ALL):
        g, paints, *rest = ALL[n](); g.cuts = [c for c in g.cuts if c[1] != "none"]; g.tidy = True; d = sculpt(g, paints, *rest, sys.argv[1] + "/assets/ssbleach/", n); [preview(d, f"/tmp/wild_{n}_{y}.png", y, 460) for y in (32, 150)]
