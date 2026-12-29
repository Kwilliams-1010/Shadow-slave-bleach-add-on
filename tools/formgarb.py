"""What the forms past Bankai look like: all our own, whatever their names remind you of.
python3 tools/formgarb.py src/main/resources [names]"""
import math, sys
import numpy as np
import callings as C
from callings import *
from callings import links, hook
NAMES = ("vasto_lorde", "hell", "segunda")
LOOKS.update({
 "vasto_lorde": (((142, 132, 104), (253, 249, 230)), ((14, 20, 20), (66, 84, 78)), ((62, 52, 38), (204, 182, 132)), ((16, 62, 46), (120, 224, 164))),
 "hell": (((16, 12, 13), (80, 64, 60)), ((74, 16, 8), (204, 72, 36)), ((52, 48, 52), (176, 170, 174)), ((124, 30, 4), (255, 146, 54))),
 "segunda": (((8, 12, 30), (62, 80, 138)), ((160, 164, 184), (250, 252, 255)), ((54, 84, 116), (190, 232, 252)), ((16, 26, 86), (92, 126, 236)))})
SEAMS.update({"vasto_lorde": (lines(1.7, 0.03, 3), (MAIN,), (150, 255, 190)), "hell": (lines(1.5, 0.045, 3), (MAIN, SECOND), (255, 128, 40)), "segunda": (specks(0.26, 1.4), (MAIN,), (170, 205, 255))})

def ribs(f, what, k=5, y0=23.2, step=2.05, wide=1.0):
    for i in range(k):
        y = y0 - step * i; s = wide * (0.94, 1.0, 0.98, 0.92, 0.82)[i]
        for m in (1, -1): tube(f, "body", [(0.6 * m, y + 1.0, 4.9), (4.9 * m * s, y + 1.1, 3.9), (6.0 * m * s, y + 0.1, -0.4), (4.6 * m * s, y - 1.0, -4.1), (1.0 * m, y - 1.5, -5.0)], (0.55, 0.66, 0.66, 0.54, 0.14), what, 6)

def vasto_lorde():
    """The Crown That Grew In: nobody put it on them. It came up through the bone one night, and it hasn't stopped."""
    f = fig(); coat(f); chest(f, SECOND); ribs(f, MAIN); belt(f, 13.2, MAIN, 1.0); r = np.random.default_rng(71)
    ash = lambda q: 3.4 * np.abs(np.sin(np.radians(q) * 6)) ** 1.6 + 1.6 * np.sin(np.radians(q) * 17) ** 2
    skirts(f, 13.2, 0.6, 5.0, 8.4, 52, SECOND, wave=0.55, folds=8, hem=ash)
    for k in range(7):                                                                                           # the crown: seven tines, up and back from behind the ears
        a = -72 + 24 * k; t = math.radians(a); L = 9.6 - 0.030 * abs(a); b = A(math.sin(t) * 4.5, 29.2 + 2.9 * math.cos(t), 2.8); d = A(math.sin(t) * 0.95, math.cos(t) + 0.12, 0.55); P = [b, b + d * L * 0.35, b + d * L * 0.72 + A(0, 0.2, -0.4), b + d * L + A(0, 0.6, -2.4)]
        tube(f, "head", P, (0.95, 0.80, 0.52, 0.05), MAIN if k % 2 == 0 else METAL, 7); f.wear("head", ball(tuple(b), (1.2, 1.2, 1.2)), MAIN)
    f.wear("head", both(both(minus(ball((0, 28.4, 0.1), (5.35, 5.2, 5.35)), ball((0, 28.2, 0), (4.75, 4.6, 4.75))), lambda p: -p[:, 2] - 0.9), above(26.0)), MAIN)     # a cap of it, open at the front
    for m in (1, -1): f.wear("head", slab((4.9 * m, 29.6, -1.6), 0.9, (4.2 * m, 23.6, -4.9), 0.16, (1, 0, 0.3), 0.6), MAIN); f.light("head", cone((4.75 * m, 28.6, -2.8), 0.22, (4.5 * m, 25.4, -4.5), 0.10))
    for k in range(9): y = 25.6 - 1.55 * k; f.wear("body", block((0, y, 5.0 + 0.10 * k), (1.05, 0.62, 0.95), (10, 0, 0), 0.25), MAIN); f.wear("body", cone((0, y, 5.6), 0.55, (0, y + 1.5, 9.4 - 0.18 * k), 0.05), MAIN)
    for j in range(11): z = 6.0 + 1.55 * j; y = 12.4 - 6.8 * math.sin(j / 10 * 1.9) + 1.2 * (j / 10) ** 2; s = 1.05 - 0.066 * j; f.wear("coat_b", block((0, y, z), (0.95 * s, 0.85 * s, 0.78), (-34 + 5 * j, 0, 0), 0.24), MAIN); f.wear("coat_b", cone((0, y, z), 0.42 * s, (0, y + 2.3 * s, z + 0.8), 0.04), METAL)
    f.wear("coat_b", slab((0, 7.9, 22.6), 1.5, (0, 11.4, 27.6), 0.06, (1, 0, 0), 0.22), MAIN)
    for k in range(15):                                                                                          # a mane, gone to ash
        a = 112 + 136 * k / 14; d = around(a, 1, 0.9); o = d * 4.2 + A(0, 26.6 + 0.8 * (k % 2), 0); w = r.uniform(0.9, 1.35); L = r.uniform(9, 15); P = [o, o + d * 2.8 + A(0, -1.4, 1), o + d * 3.7 + A(r.normal(0, 0.8), -L * 0.55, 2.6), o + d * 4.6 + A(r.normal(0, 1.5), -L, 3.6)]
        for i in range(3): f.wear("body", slab(tuple(P[i]), w * (1.0, 1.05, 0.8)[i], tuple(P[i + 1]), w * (1.05, 0.8, 0.05)[i], tuple(d), 0.22), SECOND)
    for m in (1, -1):
        n = side(m); shoulder(f, m, 3, (MAIN, MAIN), (3.9, 2.4, 3.8), 1.9, -16)
        for k in range(3): o = A((7.4 + 0.4 * k) * m, 25.4 - 0.6 * k, -1.8 + 1.9 * k); f.wear(n, cone(tuple(o), 0.95, tuple(o + A((3.4 + 0.5 * k) * m, 5.2 - 1.2 * k, 0.8)), 0.05), METAL)
        for y in (18.2, 15.6, 13.0): f.wear(n, minus(cone((6 * m, y + 0.95, 0), 3.35, (6 * m, y - 0.95, 0), 3.05), arm(m, 0.1, y - 1.8, y + 1.8)), MAIN); f.wear(n, cone((8.8 * m, y + 0.2, 0.6), 0.6, (11.2 * m, y + 2.8, 1.6), 0.04), MAIN)
        for k in range(4): x = 6 + (-1.3 + 0.87 * k); f.wear(n, cone((x * m, 12.6, -1.4), 0.46, (x * m, 9.0, -3.0), 0.04), METAL)
        c = "coat_l" if m > 0 else "coat_r"
        for k in range(3): f.wear(c, slab(((3.6 + 0.8 * k) * m, 13.2 - 0.6 * k, -3.6 + 1.4 * k), 1.5, ((5.6 + 0.8 * k) * m, 5.4 - 0.9 * k, -4.6 + 2.0 * k), 0.12, (0.4 * m, 0, -1), 0.4), MAIN)
    f.light("body", ball((0, 19.0, -3.7), (1.2, 1.6, 0.6))); return f

def hell():
    """Everything You're Owed: iron that was poured on hot and never cooled. The chains were cut. Nobody said which end."""
    f = fig(); coat(f); chest(f); belt(f, 13.0, METAL, 1.2); burnt = lambda q: 2.6 * np.abs(np.sin(np.radians(q) * 7)) ** 1.3 + 1.2 * np.sin(np.radians(q) * 19) ** 2; r = np.random.default_rng(73)
    skirts(f, 13.2, 0.8, 5.1, 8.9, 24, MAIN, wave=0.4, folds=7, hem=burnt); skirts(f, 13.0, 2.2, 4.7, 8.2, 25, LINING, wave=0.4, folds=7, hem=burnt)
    f.wear("body", both(flat(cone((0, 24.2, 0), 5.6, (0, 15.0, 0), 6.0), 0.74), lambda p: np.maximum(np.abs(p[:, 0]) - 4.4, p[:, 2] + 2.4)), MAIN)     # a breastplate that's a furnace door
    for k in range(4): y = 21.8 - 1.65 * k; f.light("body", slab((-2.6, y, -4.72), 0.34, (2.6, y, -4.72), 0.34, (0, 0, 1), 1.2)); f.wear("body", slab((-3.2, y + 0.8, -4.9), 0.30, (3.2, y + 0.8, -4.9), 0.30, (0, 0, 1), 1.0), METAL)
    for m in (1, -1): f.wear("body", slab((3.4 * m, 23.4, -4.6), 0.55, (3.4 * m, 15.0, -4.9), 0.55, (0, 0, 1), 0.8), METAL); [f.wear("body", ball((3.4 * m, y, -5.3), (0.42, 0.42, 0.3)), METAL) for y in (22.6, 19.2, 15.8)]
    for k in range(5):                                                                                           # and the flues, up out of the back
        x = -5.2 + 2.6 * k; h = 34.2 - 0.62 * abs(k - 2) ** 1.6 * 2.2; f.wear("body", cone((x, 17.2, 5.8), 0.95, (x * 1.45, h, 7.6), 1.15), METAL); f.wear("body", lambda p, x=x, h=h: torus((0, 0, 0), 1.15, 0.36)(p - A(x * 1.45, h, 7.6)), METAL); f.light("body", ball((x * 1.45, h + 1.0, 7.6), (1.05, 0.9, 1.05)))
        [f.wear("body", lambda p, x=x, y=y, h=h: torus((0, 0, 0), 1.0 + 0.012 * (y - 17), 0.28)(p - A(x * (1 + 0.45 * (y - 17.2) / (h - 17.2)), y, 5.8 + 1.8 * (y - 17.2) / (h - 17.2))), SECOND) for y in (20.6, 25.0)]
    collar(f, 28.4, 5.3, 7.4, MAIN, 58, hem=lambda a: 1.6 * np.abs(np.sin(np.radians(a) * 6)))
    for m in (1, -1):
        n = side(m); shoulder(f, m, 3, (MAIN, SECOND), (4.4, 2.6, 4.2), 1.9, -14)
        for k in range(5): a = -1.1 + 0.55 * k; o = A(7.2 * m, 25.6, 0) + A(1.9 * math.cos(a) * m, 0, 2.9 * math.sin(a)); f.wear(n, cone(tuple(o), 0.72, tuple(o + A(2.0 * math.cos(a) * m, 4.0 - 0.5 * abs(k - 2), 2.0 * math.sin(a))), 0.05), METAL)
        for y in (18.6, 13.2): f.wear(n, minus(cone((6 * m, y + 1.1, 0), 3.55, (6 * m, y - 1.1, 0), 3.55), arm(m, 0.1, y - 2, y + 2)), METAL); f.light(n, lambda p, y=y: np.hypot(np.hypot(p[:, 0] - 6 * m, p[:, 2]) - 3.6, p[:, 1] - y) - 0.17)
        for (P, s) in ((((9.4 * m, 13.0, 0), (11.4 * m, 9.6, 0.6), (12.4 * m, 5.0, 2.4), (15.0 * m, 1.8, 5.6)), 1.05), (((6.0 * m, 13.0, 3.4), (7.0 * m, 9.0, 6.4), (8.4 * m, 5.6, 8.4)), 0.85)): links(f, n, P, s, METAL, 3)
        c = "coat_l" if m > 0 else "coat_r"; links(f, c, [(2.0 * m, 13.0, -4.6), (4.6 * m, 9.6, -5.4), (7.4 * m, 12.6, -2.6)], 0.8, METAL, 4)
        for k in range(3): f.wear(c, slab(((3.0 + 1.5 * k) * m, 13.0, -4.4 + 1.5 * k), 1.3, ((3.8 + 1.9 * k) * m, 4.0 + 0.8 * k, -5.4 + 1.9 * k), 1.0, (0.35 * m, 0, -1), 0.4), MAIN if k % 2 == 0 else SECOND)
    for (a, L) in ((-62, 15), (-26, 17), (26, 17), (62, 15)):                                                    # it's still being pulled
        t = math.radians(a); d = A(math.sin(t), 0.25 * math.cos(t), 0.85); links(f, "body", [A(0, 18.0, 6.6) + d * 1.5, A(0, 18.6, 6.6) + d * L * 0.45 + A(0, 1.2, 0), A(0, 17.4, 6.6) + d * L * 0.8, A(0, 13.2, 6.6) + d * L], 1.0, METAL, 4)
    for m in (1, -1): f.wear("head", slab((4.6 * m, 25.0, -3.6), 1.0, (2.2 * m, 23.4, -5.2), 0.7, (0.5 * m, 0, -1), 0.4), METAL); tube(f, "head", [(4.2 * m, 31.0, -1.0), (7.2 * m, 32.4, 0.6), (8.8 * m, 35.4, 0.0), (7.6 * m, 38.4, -2.6)], (1.15, 1.0, 0.66, 0.05), MAIN, 7); f.light("head", lambda p, m=m: torus((0, 0, 0), 1.05, 0.2)(((p - A(5.6 * m, 31.7, -0.3)) @ rotation((0, 0, 62 * m)))))
    f.wear("head", both(minus(ball((0, 28.4, 0), (5.4, 5.3, 5.4)), ball((0, 28.2, 0), (4.8, 4.7, 4.8))), both(above(30.4), lambda p: np.abs(p[:, 0]) - 9)), MAIN); f.light("head", slab((-1.6, 31.2, -4.4), 0.26, (1.6, 31.2, -4.4), 0.26, (0, 0, 1), 0.8)); return f

def segunda():
    """What Was Under the First One: every feather's a blade, and none of them have ever been cleaned."""
    f = fig(); coat(f); chest(f); belt(f, 13.0, SECOND, 0.7); r = np.random.default_rng(79); torn = lambda q: 2.2 * np.abs(np.sin(np.radians(q) * 9)) ** 1.2
    skirts(f, 13.4, 1.4, 4.9, 7.6, 40, MAIN, wave=0.3, folds=7, hem=torn)
    def feather(n, a, b, w, fl, what=MAIN, hot=False):
        a, b = A(*a), A(*b); m_ = a + (b - a) * 0.62; f.wear(n, slab(tuple(a), w * 0.55, tuple(m_), w, tuple(fl), 0.20), what); f.wear(n, slab(tuple(m_), w, tuple(b), 0.05, tuple(fl), 0.20), what); f.wear(n, cone(tuple(a), 0.20, tuple(b), 0.05), METAL)
        if hot: f.light(n, cone(tuple(a + (b - a) * 0.15 + unit(A(*fl)) * -0.22), 0.13, tuple(a + (b - a) * 0.9 + unit(A(*fl)) * -0.22), 0.04))
    for m in (1, -1):                                                                                            # two wings, half open
        J = [A(1.8 * m, 21.8, 5.0), A(8.4 * m, 29.4, 9.2), A(15.6 * m, 34.4, 7.8), A(21.6 * m, 33.0, 4.6)]; tube(f, "body", [tuple(q) for q in J], (1.25, 1.1, 0.85, 0.3), SECOND, 8); q = np.array(curve([tuple(v) for v in J], 24)); fl = unit(A(-0.35 * m, 0.1, 1.0))
        for k in range(17):
            t = k / 16; o = q[min(len(q) - 1, int(t * (len(q) - 1)))]; d = unit(A((0.18 + 0.72 * t ** 1.5) * m, -1.0 + 0.55 * t ** 2, 0.18 - 0.10 * t)); L = 10.5 + 10.5 * math.sin(math.pi * (0.18 + 0.72 * t)); feather("body", o, o + d * L, 1.35, fl, MAIN, k % 4 == 1)
        for k in range(13): t = k / 12; o = q[min(len(q) - 1, int(t * (len(q) - 1)))] + A(0, 0.2, -0.55); d = unit(A((0.24 + 0.6 * t) * m, -1.0 + 0.4 * t, 0.1)); feather("body", o, o + d * (5.8 + 2.6 * math.sin(math.pi * t)), 1.25, fl, LINING if k % 2 else MAIN)
        f.wear("body", cone(tuple(J[3]), 0.7, tuple(J[3] + A(4.2 * m, 2.6, -3.0)), 0.04), SECOND); f.wear("body", cone(tuple(J[1]), 0.8, tuple(J[1] + A(0.6 * m, 4.6, 0.8)), 0.04), SECOND)
        n = side(m)
        for k in range(9): a = -1.6 + 0.4 * k; o = A(6.2 * m, 24.6, 0) + A(2.4 * math.cos(a) * m, 0.2, 3.0 * math.sin(a)); feather(n, o, o + A(2.6 * math.cos(a) * m, 1.2 - 4.4 * (0.5 + 0.5 * (k % 2)), 2.6 * math.sin(a)), 1.1, (math.cos(a) * m, 0.4, math.sin(a)), MAIN if k % 2 else LINING)
        sleeve(f, m, 12.4, 19.4, 0.8, MAIN)
        for row, y in enumerate((18.8, 16.4, 14.0)):
            for k in range(6): a = -1.5 + 0.6 * k + 0.3 * (row % 2); o = A(6 * m, y, 0) + A(3.0 * math.cos(a) * m, 0, 3.0 * math.sin(a)); feather(n, o, o + A(1.7 * math.cos(a) * m, 3.0, 1.7 * math.sin(a)), 0.8, (math.cos(a) * m, 0.3, math.sin(a)))
        for k in range(4): x = 6 + (-1.3 + 0.87 * k); f.wear(n, cone((x * m, 12.4, -1.5), 0.42, (x * m, 8.4, -2.8), 0.03), SECOND)
        for (b0, b1, b2, b3, w) in (((3.6, 31.4, 0.2), (6.2, 34.6, 3.4), (7.4, 38.8, 8.2), (6.4, 42.6, 13.0), 0.95), ((4.6, 29.0, 1.0), (7.6, 30.2, 4.8), (9.6, 32.6, 9.6), (9.8, 35.6, 14.0), 0.72)): tube(f, "head", [tuple(A(*v) * A(m, 1, 1)) for v in (b0, b1, b2, b3)], (w, w * 0.85, w * 0.5, 0.04), SECOND, 8)
        c = "coat_l" if m > 0 else "coat_r"
        for k in range(5): o = A((2.6 + 1.0 * k) * m, 13.2, -4.2 + 1.5 * k); feather(c, o, o + A((1.2 + 0.4 * k) * m, -8.6 + 0.8 * k, -0.8 + 0.5 * k), 1.3, (0.3 * m, 0.1, -1), LINING if k % 2 else MAIN, k == 1)
    for k in range(5): a = -40 + 20 * k; t = math.radians(a); feather("coat_b", (math.sin(t) * 2.4, 13.2, 4.6), (math.sin(t) * 11, 1.0 + 1.4 * abs(k - 2), 12.0 - 1.2 * abs(k - 2)), 1.7, (0, 0.4, 1), LINING if k % 2 else MAIN, k == 2)
    f.wear("body", lambda p: torus((0, 0, 0), 1.7, 0.45)((p - A(0, 21.4, -4.3)) @ rotation((90, 0, 0))), SECOND); f.light("body", ball((0, 21.4, -4.0), (1.3, 1.3, 0.4))); collar(f, 28.0, 5.0, 6.6, MAIN, 62, hem=lambda a: 1.8 * np.abs(np.sin(np.radians(a) * 7))); return f
BOX = {"vasto_lorde": ((-14, -0.5, -10), (14, 43.5, 29)), "hell": ((-17, -0.5, -10), (17, 40, 23)), "segunda": ((-28, -0.5, -10), (28, 44, 16.5))}
if __name__ == "__main__":
    for e in sys.argv[2:] or NAMES:
        f = globals()[e](); f.tidy = True; d = sculpt(f, paint(e, 2300 + sum(map(ord, e)))(f), *BOX[e], 0.21 if e == "segunda" else 0.18, 21000, 1280, sys.argv[1] + "/assets/ssbleach/", "garb_" + e); [preview(d, f"/tmp/garb_{e}_{y}.png", y, 420) for y in (24, 200)]
