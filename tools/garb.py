"""What a Bankai puts on its owner, by element: eight outfits of our own. client/KinLayer.java dresses people in them.  python3 tools/garb.py src/main/resources [names]"""
import math, sys
import numpy as np
from sculpt import A, ball, cone, noise3, smooth, mix, unit, rotation, build as sculpt, preview
from folk import both, minus, above, below, flat
from court import torus
from kin import fig, arm, shell, R
from shapes import slab, block, tube, curve, coat, cuirass, ELEMENTS
MAIN, SECOND, METAL, LINING = range(4)
#            main (dark, light)                   second                              metal                               lining
LOOKS = {"flame": (((26, 18, 20), (96, 62, 54)), ((92, 22, 14), (226, 84, 34)), ((96, 52, 20), (255, 204, 120)), ((40, 8, 6), (150, 30, 14))),
 "ice": (((150, 176, 200), (250, 254, 255)), ((92, 148, 190), (214, 242, 255)), ((112, 128, 152), (250, 252, 255)), ((40, 74, 116), (120, 176, 220))),
 "storm": (((24, 26, 44), (86, 90, 132)), ((150, 122, 24), (255, 232, 110)), ((104, 62, 30), (246, 184, 118)), ((30, 20, 60), (110, 84, 190))),
 "wind": (((176, 196, 184), (252, 255, 248)), ((40, 104, 92), (140, 220, 190)), ((118, 104, 58), (250, 236, 170)), ((22, 70, 66), (86, 160, 140))),
 "shadow": (((10, 9, 18), (54, 48, 82)), ((34, 22, 62), (120, 90, 180)), ((70, 66, 92), (214, 208, 240)), ((4, 3, 8), (26, 20, 44))),
 "moon": (((30, 42, 88), (112, 138, 210)), ((170, 178, 206), (255, 255, 255)), ((120, 112, 92), (255, 246, 210)), ((16, 22, 56), (62, 80, 150))),
 "blood": (((74, 8, 22), (206, 40, 66)), ((132, 18, 44), (255, 118, 140)), ((70, 56, 50), (236, 208, 172)), ((34, 4, 14), (120, 14, 36))),
 "stone": (((86, 80, 74), (206, 198, 184)), ((44, 44, 48), (118, 116, 118)), ((124, 84, 26), (255, 222, 128)), ((36, 32, 30), (90, 82, 74)))}
SEAMS = {}                                                                                # name: (where the light is, on which stuffs, its colour); tools/callings.py fills this in
def paint(e, seed):
    def paints(f):
        def go(p, n, kind, edge):
            s = f.stuff(p); up = 0.5 + 0.40 * n[:, 1] - 0.10 * n[:, 2]; big = noise3(p, 3.0, seed, 2); weave = noise3(p * A(1, 0.22, 1), 0.7, seed + 1, 3); fine = noise3(p, 0.28, seed + 2, 2)
            rim = np.clip(-(f.dist(p - n * 0.16) + 0.16) / 0.16 + 0.35, 0, 1); low = np.clip(1 - f.dist(p + n * 0.5) / 0.5, 0, 1); c = np.zeros_like(p); g = np.zeros_like(p)
            for k in range(4):
                m = (kind == 1) & (s == k)
                if not m.any(): continue
                t = up + (0.10 * weave + 0.12 * big if k != METAL else 0.16 * big) + 0.05 * fine; q = R(*LOOKS[e][k], t); q = mix(q, LOOKS[e][k][1], 0.55 * rim) if k != LINING else q; q = q * (1 - 0.45 * low)[:, None]; c[m] = q[m]
            hard = (kind == 1) & (s != LINING)                                                          # light in the seams, of the kind each of them has
            own = SEAMS.get(e); v = own[0](p, seed) if own else {"flame": lambda: 1 - smooth(0.0, 0.045, np.abs(noise3(p, 1.9, seed + 5, 2))), "stone": lambda: 1 - smooth(0.0, 0.028, np.abs(noise3(p, 2.6, seed + 5, 2))), "ice": lambda: 0.35 * smooth(0.5, 1.2, noise3(p, 1.1, seed + 5, 2)), "storm": lambda: 1 - smooth(0.0, 0.03, np.abs(noise3(p * A(1.6, 0.5, 1.6), 1.7, seed + 5, 3))),
                 "wind": lambda: 0.8 * (1 - smooth(0.02, 0.10, np.abs(np.sin(p[:, 1] * 1.15 + 1.6 * np.sin(np.arctan2(p[:, 0], -p[:, 2]) * 2))))), "shadow": lambda: smooth(1.12, 1.3, noise3(p, 0.42, seed + 5, 1)), "moon": lambda: smooth(1.3, 1.5, noise3(p, 0.40, seed + 5, 1)), "blood": lambda: 0.8 * (1 - smooth(0.0, 0.03, np.abs(noise3(p * A(1, 0.4, 1), 1.5, seed + 5, 2))))}[e]()
            only = own[1] if own else {"flame": (MAIN,), "stone": (MAIN,), "ice": (SECOND, MAIN), "storm": (MAIN,), "wind": (MAIN,), "shadow": (MAIN, SECOND), "moon": (MAIN,), "blood": (SECOND,)}[e]; v = v * np.isin(s, only) * hard; warm = own[2] if own else {"flame": (255, 170, 80), "stone": (255, 214, 130), "blood": (255, 170, 180)}.get(e, (255, 255, 255))
            c = mix(c, warm, 0.8 * v); g += (v * 235)[:, None]; m = kind == 2; c[m] = 255; g[m] = 255; return c, g
        return go
    return paints

side = lambda m: "right_arm" if m < 0 else "left_arm"
def cloth(top, bottom, r0, r1, a0, a1, thick=0.24, deep=0.74, wave=0.0, folds=9, hem=None, lean=0.0):
    """A hanging cloth: part of a bell round the body, from one angle to another (0 is the front, 90 their left), with folds."""
    def f(p):
        t = np.clip((top - p[:, 1]) / (top - bottom), 0, 1); a = np.degrees(np.arctan2(p[:, 0], -(p[:, 2] - lean * t) / deep)); mid = (a0 + a1) / 2; q = (a - mid + 180) % 360 - 180; rr = np.hypot(p[:, 0], (p[:, 2] - lean * t) / deep); r = r0 + (r1 - r0) * t ** 1.25 + wave * t * np.sin(np.radians(q) * folds)
        lowest = bottom if hem is None else bottom + hem(q); return np.maximum.reduce([np.abs(rr - r) * 0.72 - thick, (np.abs(q) - (a1 - a0) / 2) * np.maximum(rr, 1) * math.pi / 180 * 0.8, p[:, 1] - top, (lowest - p[:, 1]) * 0.7])
    return f
def skirts(f, top, bottom, r0, r1, gap, what, lining=LINING, **k):
    """The skirts of a coat, in three pieces so that they can swing."""
    for n, a0, a1 in (("coat_l", gap, 128), ("coat_b", 124, 236), ("coat_r", 232, 360 - gap)): f.wear(n, cloth(top, bottom, r0, r1, a0, a1, **k), what); f.wear(n, cloth(top - 0.2, bottom + 0.9, r0 - 0.42, r1 - 0.42, a0 + 1, a1 - 1, **{**k, "thick": 0.16}), lining)
def collar(f, top, r0, r1, what, open_=40, low=23.0, deep=0.8, lining=True, hem=None):
    g = lambda dr, th: (lambda p: (lambda t, a, rr: np.maximum.reduce([np.abs(rr - (r0 + (r1 - r0) * t + dr)) * 0.75 - th, (open_ - np.abs(a)) * 0.07, low - p[:, 1], (p[:, 1] - top - (hem(a) if hem else 0)) * 0.7]))(np.clip((p[:, 1] - low) / (top - low), 0, 1.3), np.degrees(np.arctan2(p[:, 0], -p[:, 2] / deep)), np.hypot(p[:, 0], (p[:, 2] - 0.3) / deep)))
    f.wear("body", g(0, 0.26), what); f.wear("body", g(-0.40, 0.16), LINING) if lining else None
def belt(f, y=13.0, what=METAL, h=0.75): f.wear("body", both(both(flat(cone((0, y, 0), 5.55, (0, y - 0.1, 0), 5.55), 0.68), above(y - h)), below(y + h)), what)
def bell(f, m, a, ra, b, rb, what, hem, band=1.6, low=None):
    """A wide sleeve: a cone with nothing in it, open at both ends."""
    a, b = (a[0] * m, *a[1:]), (b[0] * m, *b[1:]); c = cone(a, ra, b, rb); lo, hi = b[1] - 0.2 if low is None else low, a[1] - 0.1; edge = (lambda p: 0) if hem is None else hem
    f.wear(side(m), lambda p: np.maximum.reduce([np.abs(c(p)) - 0.27, (lo + edge(p) - p[:, 1]) * 0.8, p[:, 1] - hi]), what[0]); f.wear(side(m), lambda p: np.maximum.reduce([np.abs(c(p) - 0.12) - 0.34, (lo + edge(p) - 0.15 - p[:, 1]) * 0.8, p[:, 1] - lo - edge(p) - band]), what[1])
def sleeve(f, m, y0, y1, grow, what, trim=METAL):
    """A guard for the forearm, round over a square arm."""
    r = 2.55 + 0.55 * grow; tubes = lambda r0, r1, lo, hi: (lambda p: np.maximum.reduce([np.hypot(p[:, 0] - 6 * m, p[:, 2]) - (r0 + (r1 - r0) * np.clip((p[:, 1] - y0) / (y1 - y0), 0, 1)), 2.45 - np.maximum(np.abs(p[:, 0] - 6 * m), np.abs(p[:, 2])), lo - p[:, 1], p[:, 1] - hi]))
    f.wear(side(m), tubes(r, r + 0.35, y0, y1), what); [f.wear(side(m), tubes(r + o, r + o, y - 0.34, y + 0.34), trim) for y, o in ((y0 + 0.2, 0.28), (y1 - 0.1, 0.62))]
def chest(f, what=MAIN, y0=13.0): cuirass(f, what, y0)

def flame():
    """The Kiln: fired iron with the heat still in it, a brazier on each shoulder and skirts laid like roof tiles."""
    f = fig(); coat(f); chest(f); belt(f)
    for row, (y, r0, r1, h) in enumerate(((13.2, 5.0, 6.2, 4.6), (9.6, 5.7, 7.2, 4.6), (6.0, 6.5, 8.4, 4.6))):
        k = 13 + 0 * row
        for i in range(k):
            a = 34 + (292) * (i + (0.5 if row % 2 else 0.0)) / (k - (0.0 if row % 2 else 1)) if row % 2 == 0 else 34 + 292 * (i + 0.5) / k
            t = math.radians(a); d = A(math.sin(t), 0, -math.cos(t) * 0.74); n = "coat_l" if 20 < a < 126 else "coat_r" if 234 < a < 340 else "coat_b"; o, q = d * r0 + A(0, y, 0), d * r1 + A(0, y - h, 0); f.wear(n, slab(tuple(o), 1.35 + 0.12 * row, tuple(q), 1.75 + 0.15 * row, tuple(d), 0.17), MAIN if (i + row) % 3 else SECOND)
    for m in (1, -1):
        n = side(m); c = A(7.4 * m, 24.6, 0)
        f.wear(n, minus(both(ball(tuple(c + A(0, 0.6, 0)), (3.9, 3.4, 3.7)), below(26.4)), ball(tuple(c + A(0, 2.0, 0)), (2.9, 3.1, 2.8))), MAIN); f.wear(n, lambda p, c=c: torus((0, 0, 0), 3.05, 0.42)((p - c - A(0, 1.9, 0))[:, [0, 2, 1]]), METAL)
        for k in range(7): a = k * 0.9; b = c + A(1.7 * math.cos(a) * (k > 0), 0.9, 1.6 * math.sin(a) * (k > 0)); f.light(n, cone(tuple(b), 0.95 if k == 0 else 0.62, tuple(b + A(0.5 * math.cos(a) + 0.5 * m, (5.4 if k == 0 else 2.6 + 0.8 * (k % 3)), 0.8)), 0.05))
        for k in range(3): f.wear(n, both(minus(ball(((6.6 + 0.2 * k) * m, 21.9 - 1.7 * k, 0), (3.2 - 0.12 * k, 1.9, 3.1 - 0.1 * k)), ball((6.0 * m, 20.7 - 1.7 * k, 0), (2.7, 2.0, 2.7))), above(20.9 - 1.7 * k)), SECOND if k == 1 else MAIN)
        sleeve(f, m, 12.6, 16.8, 0.95, MAIN)
        for k in range(3): f.light(n, block((8.9 * m, 13.6 + 1.05 * k, 0), (0.22, 0.24, 1.5), r=0.12))
        f.wear("body", slab((1.0 * m, 14.0, -4.1), 0.45, (3.9 * m, 23.4, -3.6), 0.6, (0, 0, 1), 0.5), METAL)
    collar(f, 27.6, 5.2, 7.0, MAIN, 46, hem=lambda a: 1.6 * np.abs(np.sin(np.radians(a) * 3.0)))
    f.light("body", both(ball((0, 19.0, -3.9), (1.5, 2.2, 0.7)), lambda p: np.abs(np.mod(p[:, 1], 1.1) - 0.55) - 0.33)); f.wear("body", lambda p: np.maximum(np.abs(np.hypot(p[:, 0] / 1.9, (p[:, 1] - 19.0) / 2.6) - 1) * 1.9 - 0.30, np.abs(p[:, 2] + 3.95) - 0.55), METAL); return f
def ice():
    """The Longest Night of Winter: a fur-deep ruff of splinters, a bell of hanging icicles, sleeves like frozen falls."""
    f = fig(); coat(f); chest(f, MAIN); belt(f, 13.2, METAL, 0.55); r = np.random.default_rng(11)
    skirts(f, 13.2, 5.6, 4.9, 7.6, 24, SECOND, wave=0.5, folds=10)
    for i in range(34):
        a = 27 + 306 * i / 33; t = math.radians(a); d = A(math.sin(t), 0, -math.cos(t) * 0.74); n = "coat_l" if a < 126 else "coat_r" if a > 234 else "coat_b"; L = 3.0 + 3.4 * abs(math.sin(i * 1.9)) ; y = 6.6 + 0.6 * (i % 2); f.wear(n, cone(tuple(d * 7.5 + A(0, y, 0)), 0.72, tuple(d * 7.95 + A(0, max(0.7, y - L), 0)), 0.05), MAIN)
    for i in range(26):
        a = 27 + 306 * i / 25; t = math.radians(a); d = A(math.sin(t), 0, -math.cos(t) * 0.74); n = "coat_l" if a < 126 else "coat_r" if a > 234 else "coat_b"; f.wear(n, cone(tuple(d * 5.9 + A(0, 12.4, 0)), 0.62, tuple(d * 6.9 + A(0, 8.2 - 1.3 * (i % 3), 0)), 0.05), MAIN)
    for ring, (rad, y, L, cnt) in enumerate(((4.6, 23.2, 4.6, 19), (5.2, 22.6, 3.8, 21))):
        for i in range(cnt):
            a = 42 + 276 * i / (cnt - 1); t = math.radians(a); d = A(math.sin(t), 0, -math.cos(t) * 0.8); h = L * (0.8 + 0.35 * abs(math.sin(i * 2.3 + ring))) * (1 + 0.5 * smooth(110, 180, 180 - abs(a - 180))); f.wear("body", slab(tuple(d * rad + A(0, y, 0)), 0.85, tuple(d * (rad + 2.0 + 0.9 * ring) + A(0, y + h, 0.3)), 0.06, tuple(d), 0.45), MAIN if ring == 0 else SECOND)
    for m in (1, -1):
        n = side(m)
        for k in range(6): z = -2.6 + 1.05 * k; f.wear(n, slab((6.2 * m, 24.0, z), 1.0, ((10.6 + 0.9 * math.sin(k * 1.1)) * m, 25.4 + 2.6 * math.sin((k + 0.5) * 0.52), z * 1.5), 0.07, (0, 0.4, 1), 0.5), SECOND if k % 2 else MAIN)
        bell(f, m, (6, 19.6, 0), 3.0, (6.5, 11.8, 0.5), 4.3, (SECOND, MAIN), None, 0.7)
        for k in range(12): a = k * math.pi / 6; q = A(6.6 * m + 3.9 * math.cos(a), 11.9, 0.6 + 3.9 * math.sin(a)); f.wear(n, cone(tuple(q), 0.5, tuple(q + A(0.1 * math.cos(a), -2.2 - 1.3 * (k % 3), 0)), 0.05), MAIN)
        f.wear("body", slab((0.6 * m, 13.6, -4.05), 0.32, (3.2 * m, 23.0, -3.6), 0.42, (0, 0, 1), 0.6), METAL)
    for k in range(6): a = k * math.pi / 3 + math.pi / 6; f.light("body", slab((0, 19.4, -4.15), 0.42, (2.3 * math.cos(a), 19.4 + 2.3 * math.sin(a), -4.0), 0.10, (0, 0, 1), 0.6))
    return f
def storm():
    """The Tall Rod: a short dark coat with a broken hem, copper wound round both arms, and rods to call it down."""
    f = fig(); coat(f); chest(f); belt(f, 13.0, SECOND, 0.6); jag = lambda q: 2.6 * np.abs(((q / 21) % 2) - 1) - 0.4
    skirts(f, 13.0, 4.4, 4.9, 7.6, 30, MAIN, wave=0.18, folds=5, hem=jag)
    for m in (1, -1):
        n = side(m); f.wear(n, both(minus(ball((6.7 * m, 23.7, 0), (3.7, 2.7, 3.5), (0, 0, -16 * m)), ball((6.0 * m, 22.3, 0), (2.9, 2.6, 2.8))), above(21.8)), MAIN)
        for k in range(6): y = 12.8 + 1.45 * k; f.wear(n, lambda p, y=y, m=m: np.hypot(np.hypot(p[:, 0] - 6 * m, p[:, 2]) - 3.25, p[:, 1] - y - 0.24 * (p[:, 0] - 6 * m)) - 0.42, METAL)
        sleeve(f, m, 12.6, 21.2, 0.45, MAIN, SECOND); [f.light(n, lambda p, y=y, m=m: np.hypot(np.hypot(p[:, 0] - 6 * m, p[:, 2]) - 3.05, p[:, 1] - y - 0.24 * (p[:, 0] - 6 * m)) - 0.24) for y in (13.5, 16.4, 19.3)]
        for k, (z, h, o) in enumerate(((-1.7, 6.0, 1.2), (0.4, 9.6, 2.2), (2.3, 5.2, 1.6))):
            b, tip = A(7.6 * m, 25.0, z), A((7.6 + o) * m, 25.0 + h, z * 1.5 + 0.7); f.wear(n, cone(tuple(b), 0.52, tuple(tip), 0.24), METAL); f.light(n, ball(tuple(tip), (0.72, 0.72, 0.72))); [f.wear(n, ball(tuple(b + (tip - b) * q), (1.0 - 0.3 * q, 0.3, 1.0 - 0.3 * q)), SECOND) for q in (0.25, 0.42, 0.59)]
        P = [(0.8, 14.2), (2.6, 16.4), (1.4, 18.0), (3.4, 20.4), (2.4, 21.6), (4.0, 23.6)]; [f.light("body", slab((P[i][0] * m, P[i][1], -4.05), 0.30, (P[i + 1][0] * m, P[i + 1][1], -3.85), 0.30, (0, 0, 1), 0.6)) for i in range(5)]
    collar(f, 27.4, 5.0, 6.8, MAIN, 34, hem=lambda a: 1.8 * np.abs(((np.abs(a) / 24) % 2) - 1)); f.wear("body", ball((0, 23.0, -4.2), (1.2, 1.2, 0.8)), SECOND); return f
def wind():
    """Everything Loose: a pale coat that's mostly sleeves and sashes, and hoops that hold nothing up."""
    f = fig(); coat(f); chest(f); belt(f, 13.4, SECOND, 1.1); skirts(f, 13.6, 2.4, 4.9, 9.2, 36, MAIN, wave=1.1, folds=8, hem=lambda q: 2.2 * np.sin(np.radians(q) * 2.5) ** 2)
    skirts(f, 13.8, 7.0, 5.4, 8.6, 58, SECOND, wave=0.9, folds=7, hem=lambda q: 1.6 * np.sin(np.radians(q) * 3 + 1) ** 2)
    for x, w, L in ((-2.6, 1.5, 11.0), (1.4, 1.2, 9.0)):                                                      # two long ends of the sash, down the back
        q = [(x + 0.5 * math.sin(k * 0.9 + x), 13.6 - L * k / 6, 4.6 + 0.62 * k + 0.35 * math.sin(k * 1.4)) for k in range(7)]; seg = [slab(q[k], w * (1 + 0.05 * k), q[k + 1], w * (1.05 + 0.05 * k), (0, 0.25, 1), 0.16) for k in range(6)]; f.wear("coat_b", lambda p, seg=seg: np.min([g(p) for g in seg], axis=0), SECOND)
    for m in (1, -1):
        n = side(m)
        bell(f, m, (6, 22.0, 0), 3.05, (7.2, 9.4, 1.8), 5.2, (MAIN, SECOND), lambda p, m=m: 1.7 * np.sin(np.arctan2(p[:, 2] - 1.8, p[:, 0] - 7.2 * m) * 2 + 1) - 0.25 * (p[:, 2] - 1), 1.3, 7.8)
        for k in range(3): f.wear(n, slab(((6.4 + 0.6 * k) * m, 24.2 - 0.5 * k, 0.4), 1.9 - 0.2 * k, ((11.8 + 0.6 * k) * m, 26.0 - 2.2 * k, 3.6 + 1.2 * k), 0.12, (0, 1, 0.2), 0.16), MAIN if k % 2 == 0 else SECOND)
        f.wear(n, lambda p, m=m: torus((0, 0, 0), 5.4, 0.22)((p - A(7.6 * m, 15.2, 0.6)) @ rotation((90, 0, 22 * m))), METAL); f.wear("body", slab((-1.6 * m, 14.4, -4.05), 0.7, (3.7 * m, 23.6, -3.5), 0.9, (0, 0, 1), 0.3), MAIN if m > 0 else SECOND)
    collar(f, 26.4, 5.3, 8.2, MAIN, 58, hem=lambda a: 1.3 * np.sin(np.radians(a) * 4)); f.wear("body", lambda p: torus((0, 15.2, 6.6), 8.4, 0.24)(p), METAL); f.light("body", ball((0, 13.6, -4.6), (0.9, 0.9, 0.6)))
    return f
def shadow():
    """The Drawn Curtain: one mantle, from the shoulders to the floor, with small holes in it that let the night through."""
    f = fig(); coat(f); chest(f); belt(f, 13.0, SECOND, 0.5)
    f.wear("body", cloth(24.6, 11.6, 5.6, 9.4, 62, 298, wave=0.5, folds=11, deep=0.78), MAIN); f.wear("body", cloth(24.4, 11.8, 5.1, 8.9, 63, 297, thick=0.16, wave=0.5, folds=11, deep=0.78), LINING)
    ragged = lambda q: 1.9 * np.abs(np.sin(np.radians(q) * 9)) + 0.9 * np.sin(np.radians(q) * 23) ** 2
    for n, a0, a1 in (("coat_l", 62, 128), ("coat_b", 124, 236), ("coat_r", 232, 298)): f.wear(n, cloth(12.4, 0.2, 9.3, 11.6, a0, a1, wave=0.8, folds=11, deep=0.78, hem=ragged), MAIN); f.wear(n, cloth(12.4, 0.9, 8.8, 11.1, a0, a1, thick=0.16, wave=0.8, folds=11, deep=0.78, hem=ragged), LINING)
    skirts(f, 13.0, 4.0, 4.8, 6.6, 16, SECOND, wave=0.3, folds=9)
    collar(f, 29.8, 5.6, 9.2, MAIN, 62, 23.4, 0.9, hem=lambda a: 3.4 * smooth(100, 60, np.abs(a)) - 1.2 * np.cos(np.radians(a) * 6))
    for m in (1, -1):
        n = side(m); f.wear("body", ball((6.4 * m, 24.5, -0.2), (2.9, 1.25, 3.7), (0, 0, -14 * m)), SECOND); sleeve(f, m, 12.6, 17.6, 0.8, SECOND)
        for k in range(4): f.wear(n, slab((7.6 * m, 13.2 + 1.15 * k, -1.8), 0.55, (9.2 * m, 13.9 + 1.3 * k, 2.6), 0.08, (1, 0, 0), 0.4), METAL)
        f.wear("body", cone((5.6 * m, 23.0, -4.0), 0.26, (0.9 * m, 20.4, -4.5), 0.26), METAL)
    f.wear("body", lambda p: torus((0, 20.2, -4.55), 1.7, 0.34)(p), METAL); f.light("body", lambda p: np.maximum(torus((0, 20.2, -4.55), 1.05, 0.26)(p), -99)); return f
def moon():
    """High Water: one shoulder is a moon that has just come up; the rest is the tide it pulls."""
    f = fig(); coat(f); chest(f); belt(f, 13.0, METAL, 0.6)
    for row, (y, h, r0, r1) in enumerate(((13.4, 5.2, 4.9, 6.9), (9.8, 5.0, 5.9, 7.9), (6.4, 4.6, 6.9, 9.0))): skirts(f, y, y - h, r0, r1, 26 + 4 * row, MAIN if row % 2 == 0 else SECOND, wave=0.22, folds=9, hem=lambda q, row=row: 1.5 * np.abs(np.sin(np.radians(q) * 5 + row * 0.9)))
    c = A(9.0, 27.0, 1.4); f.wear("left_arm", lambda p: np.maximum.reduce([np.linalg.norm((p - c)[:, :2], axis=1) - 7.2, 5.9 - np.linalg.norm((p - c - A(-1.9, 1.5, 0))[:, :2], axis=1), np.abs(p[:, 2] - c[2]) - 0.75 + 0.05 * np.linalg.norm((p - c)[:, :2], axis=1)]), SECOND)
    f.light("left_arm", lambda p: np.maximum.reduce([np.linalg.norm((p - c)[:, :2], axis=1) - 6.5, 6.35 - np.linalg.norm((p - c - A(-1.5, 1.2, 0))[:, :2], axis=1), np.abs(p[:, 2] - c[2]) - 0.92]))
    for k in range(3): f.wear("left_arm", both(minus(ball((6.5 + 0.35 * k, 23.8 - 1.7 * k, 0), (3.6 - 0.15 * k, 2.4, 3.5 - 0.1 * k), (0, 0, -18)), ball((5.9, 22.5 - 1.7 * k, 0), (2.9, 2.4, 2.9))), above(22.2 - 1.8 * k)), METAL if k == 1 else MAIN)
    for k in range(4): f.wear("right_arm", both(minus(ball((-(6.5 + 0.2 * k), 23.7 - 1.75 * k, 0), (3.5 - 0.12 * k, 2.2, 3.4 - 0.1 * k), (0, 0, 14)), ball((-5.9, 22.5 - 1.75 * k, 0), (2.9, 2.3, 2.9))), above(22.3 - 1.8 * k)), SECOND if k % 2 else MAIN)
    for m in (1, -1): sleeve(f, m, 12.4, 16.4, 0.85, SECOND if m > 0 else MAIN)
    for k in range(5): x = (k - 2) * 1.55; f.wear("body", lambda p, x=x, k=k: torus((x, 21.6 - 0.32 * (2 - abs(k - 2)) ** 1.6, -4.2), 0.62, 0.16)(p), METAL); full = [0.16, 0.34, 0.56, 0.34, 0.16][k]; f.light("body", ball((x, 21.6 - 0.32 * (2 - abs(k - 2)) ** 1.6, -4.25), (full, 0.52, 0.3)))
    collar(f, 27.0, 5.0, 6.6, MAIN, 44); f.wear("body", slab((-3.4, 23.2, -3.9), 0.65, (2.8, 14.2, -4.1), 0.9, (0, 0, 1), 0.35), SECOND); return f
def blood():
    """The Garden Behind the House: three layers of petals, a collar still opening, thorns up both arms."""
    f = fig(); coat(f); chest(f, MAIN); belt(f, 13.2, METAL, 0.45)
    def petal(a, y, r0, L, out, w, what, n=None):
        t = math.radians(a); d = A(math.sin(t), 0, -math.cos(t) * 0.76); s = A(math.cos(t), 0, math.sin(t) * 0.76); s = s / np.linalg.norm(s); o = d * r0 + A(0, y, 0)
        def g(p):
            q = p - o; v = np.clip(-q[:, 1] / L, -0.1, 1.05); u = q @ s; rr = q @ (d / np.linalg.norm(d)); wide = w * np.maximum(np.sin(np.clip(0.18 + v * 0.86, 0, 1) * math.pi), 0.0) ** 0.62; sweep = out * np.maximum(v, 0) ** 1.7 - 0.10 * u * u / max(w, 1) - 0.9 * smooth(0.75, 1.05, v)
            return np.maximum.reduce([np.abs(rr - sweep) * 0.75 - 0.24, (np.abs(u) - wide) * 0.8, (-q[:, 1] - L) * 0.7, q[:, 1] - 0.5])
        f.wear(n or ("coat_l" if 20 < a < 126 else "coat_r" if 234 < a < 340 else "coat_b"), g, what)
    for row, (y, r0, L, out, w, cnt) in enumerate(((7.6, 6.4, 7.0, 3.0, 3.1, 9), (10.6, 5.7, 7.0, 2.9, 2.9, 9), (13.4, 4.8, 6.6, 2.8, 2.6, 9))):
        for i in range(cnt): petal(30 + 300 * (i + (0.5 if row == 1 else 0) * 0.98) / (cnt - (0 if row == 1 else 1)), y, r0, L, out, w, (LINING, MAIN, SECOND)[row])
    for ring, (r0, L, cnt) in enumerate(((4.7, 6.2, 7), (5.6, 4.8, 8))):
        for i in range(cnt):
            a = 52 + 256 * i / (cnt - 1); t = math.radians(a); d = A(math.sin(t), 0, -math.cos(t) * 0.82); f.wear("body", slab(tuple(d * r0 + A(0, 23.0, 0)), 1.5, tuple(d * (r0 + 1.7 + ring) + A(0, 23.0 + 0.62 * L, 0)), 1.9, tuple(d), 0.16), SECOND if ring else MAIN)
    for m in (1, -1):
        n = side(m)
        for k in range(4): a = math.radians(-60 + 40 * k); f.wear(n, slab((6.4 * m, 24.4, 0), 1.3, ((6.4 + 4.4 * math.cos(a)) * m, 24.6 - 0.9 * (k % 2), 4.4 * math.sin(a)), 1.7, (0.2 * m, 1, 0), 0.18), SECOND if k % 2 else MAIN)
        f.wear(n, both(minus(ball((6.6 * m, 23.4, 0), (3.4, 2.4, 3.3)), ball((6.0 * m, 22.2, 0), (2.8, 2.4, 2.8))), above(21.8)), MAIN)
        pts = [(6 * m + 2.75 * math.cos(q * 1.35), 12.6 + 0.98 * q, 2.75 * math.sin(q * 1.35)) for q in range(9)]; tube(f, n, pts, (0.46, 0.36), METAL, 4)
        for q in range(9): c = A(*pts[q]); d = unit(A(c[0] - 6 * m, 0.5, c[2])); f.wear(n, cone(tuple(c), 0.34, tuple(c + d * 1.6), 0.04), METAL)
    f.light("body", ball((0, 20.6, -4.2), (0.8, 1.1, 0.5))); [f.wear("body", slab((0, 20.6, -4.0), 0.5, (2.2 * math.cos(a), 20.6 + 2.4 * math.sin(a), -4.3), 0.85, (0, 0, 1), 0.25), SECOND) for a in np.arange(5) * 2 * math.pi / 5 + math.pi / 2]; return f
def stone():
    """The Old Wall: shoulders you could build on, slabs for skirts, and gold where it's been mended."""
    f = fig(); coat(f); f.wear("body", minus(block((0, 18.8, 0), (5.2, 5.3, 3.6), r=0.6), block((0, 18.8, 0), (4.35, 6.4, 2.65), r=0.3)), MAIN); f.wear("body", block((0, 13.1, 0), (5.7, 1.0, 4.0), r=0.3), SECOND); f.wear("body", block((0, 13.1, -3.9), (1.5, 1.3, 0.5), r=0.2), METAL)
    for a, w, L in ((36, 1.9, 9.6), (66, 2.0, 8.4), (98, 2.1, 9.8), (131, 2.1, 9.0), (163, 2.0, 10.6), (197, 2.0, 10.6), (229, 2.1, 9.0), (262, 2.1, 9.8), (294, 2.0, 8.4), (324, 1.9, 9.6)):
        t = math.radians(a); d = A(math.sin(t), 0, -math.cos(t) * 0.76); n = "coat_l" if a < 126 else "coat_r" if a > 234 else "coat_b"; c = d * 6.7 + A(0, 12.4 - L / 2, 0); f.wear(n, block(tuple(c), (w, L / 2, 0.55), (0, 180 - a, 0), r=0.2), MAIN if round(L * 10) % 4 else SECOND); f.wear(n, block(tuple(c + d * 0.09 + A(0, -L / 2 + 1.1, 0)), (w * 0.72, 0.28, 0.6), (0, 180 - a, 0), r=0.08), METAL)
    for m in (1, -1):
        n = side(m); f.wear(n, minus(block((7.6 * m, 23.9, 0), (3.6, 2.5, 3.9), (0, 0, -8 * m), r=0.5), block((6 * m, 21.0, 0), (2.4, 2.9, 2.5), r=0.2)), MAIN); f.wear(n, block((8.0 * m, 26.9, 0.1), (2.7, 0.9, 3.0), (0, 0, -8 * m), r=0.3), SECOND); f.wear(n, block((8.4 * m, 28.5, 0.3), (1.7, 1.0, 2.0), (0, 0, -8 * m), r=0.3), MAIN)
        f.wear(n, block((7.7 * m, 22.6, 0), (3.75, 0.34, 4.05), (0, 0, -8 * m), r=0.1), METAL); f.wear(n, minus(block((6.1 * m, 14.9, 0), (3.1, 2.7, 3.1), r=0.4), block((6 * m, 14.9, 0), (2.3, 3.5, 2.3), r=0.2)), MAIN); f.wear(n, minus(block((6.1 * m, 17.3, 0), (3.3, 0.4, 3.3), r=0.1), block((6 * m, 17.3, 0), (2.3, 1.5, 2.3), r=0.2)), METAL)
        f.light(n, block((9.25 * m, 14.9, 0), (0.2, 1.3, 0.35), r=0.1)); f.light(n, block((11.1 * m, 24.0, 0), (0.35, 0.4, 1.7), (0, 0, -8 * m), r=0.1)); f.wear("body", block((3.4 * m, 25.2, 3.2), (1.5, 2.6, 0.7), (10, 0, 0), r=0.2), SECOND)
    f.wear("body", block((0, 26.6, 3.6), (1.9, 3.6, 0.8), (10, 0, 0), r=0.2), MAIN); [f.light("body", block((0, 21.6 - 1.5 * k, -3.65), (0.7 + 0.62 * k, 0.36, 0.3), r=0.1)) for k in range(4)]; return f
BOX = {"wind": ((-15.5, -0.5, -10), (15.5, 31, 13)), "shadow": ((-13, -0.5, -10.5), (13, 35, 10.5)), "storm": ((-13, 0.5, -9.5), (13, 37, 9.5)), "moon": ((-12, 0.5, -10), (17.5, 36, 10)), "ice": ((-14, -0.5, -10), (14, 33, 10)), "flame": ((-14, 0.5, -9.5), (14, 34, 9.5)), "blood": ((-13, -0.5, -10.5), (13, 30, 10.5)), "stone": ((-14, 0.5, -9), (14, 32, 9))}
if __name__ == "__main__":
    for e in sys.argv[2:] or ELEMENTS:
        f = globals()[e](); f.tidy = True; d = sculpt(f, paint(e, 2300 + sum(map(ord, e)))(f), *BOX[e], 0.16, 22000, 1536, sys.argv[1] + "/assets/ssbleach/", "garb_" + e); [preview(d, f"/tmp/garb_{e}_{y}.png", y, 420) for y in (24, 200)]
