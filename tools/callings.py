"""What the Bankai of each Aspect puts on its owner: fourteen outfits of our own. The five that belong to people from Bleach are new ideas too, and look like nothing of theirs.
python3 tools/callings.py src/main/resources [names]"""
import math, sys
import numpy as np
import garb
from garb import MAIN, SECOND, METAL, LINING, LOOKS, SEAMS, side, cloth, skirts, collar, belt, bell, sleeve, chest, paint
from sculpt import A, ball, cone, noise3, smooth, unit, rotation, build as sculpt, preview
from folk import both, minus, above, below, flat
from court import torus
from kin import fig, arm
from shapes import slab, block, tube, curve, coat, cuirass
NAMES = ("ichigo", "byakuya", "hitsugaya", "yamamoto", "aizen", "lamplighter", "gravekeeper", "kite_runner", "bell_ringer", "thornwright", "wirewalker", "tidewright", "weighmaster", "wordless")
LOOKS.update({
 "ichigo": (((30, 36, 48), (116, 128, 146)), ((104, 12, 26), (236, 62, 70)), ((160, 142, 112), (252, 240, 210)), ((24, 10, 16), (96, 22, 34))),
 "byakuya": (((190, 176, 158), (255, 250, 238)), ((62, 30, 66), (172, 112, 168)), ((40, 26, 26), (176, 130, 78)), ((120, 60, 92), (232, 170, 190))),
 "hitsugaya": (((150, 132, 96), (250, 246, 230)), ((22, 74, 88), (112, 184, 190)), ((112, 128, 140), (246, 252, 255)), ((18, 40, 54), (70, 118, 132))),
 "yamamoto": (((74, 72, 74), (206, 202, 198)), ((26, 22, 22), (92, 82, 78)), ((40, 38, 42), (150, 146, 150)), ((120, 26, 6), (255, 130, 40))),
 "aizen": (((96, 90, 128), (238, 234, 255)), ((58, 34, 104), (168, 128, 236)), ((140, 140, 158), (255, 255, 255)), ((28, 20, 56), (92, 70, 160))),
 "lamplighter": (((16, 16, 46), (88, 92, 172)), ((34, 28, 32), (126, 106, 104)), ((120, 88, 44), (255, 240, 196)), ((120, 34, 10), (255, 150, 62))),
 "gravekeeper": (((22, 26, 22), (86, 98, 78)), ((40, 34, 26), (124, 112, 84)), ((128, 120, 92), (246, 238, 206)), ((64, 76, 20), (176, 196, 74))),
 "kite_runner": (((14, 14, 18), (72, 72, 84)), ((84, 8, 16), (206, 40, 48)), ((104, 112, 124), (244, 250, 255)), ((40, 6, 10), (120, 22, 28))),
 "bell_ringer": (((150, 166, 170), (250, 255, 255)), ((62, 84, 100), (160, 196, 208)), ((176, 174, 166), (255, 254, 248)), ((28, 44, 62), (92, 134, 154))),
 "thornwright": (((20, 12, 20), (92, 56, 84)), ((96, 8, 26), (222, 40, 66)), ((18, 14, 20), (108, 90, 108)), ((60, 6, 18), (160, 28, 48))),
 "wirewalker": (((34, 38, 46), (112, 122, 138)), ((150, 126, 10), (255, 238, 90)), ((108, 122, 130), (240, 250, 252)), ((20, 22, 28), (70, 76, 90))),
 "tidewright": (((16, 56, 92), (92, 166, 206)), ((188, 206, 214), (255, 255, 255)), ((150, 122, 104), (255, 232, 206)), ((10, 30, 58), (48, 98, 142))),
 "weighmaster": (((14, 12, 30), (74, 66, 124)), ((10, 10, 16), (70, 72, 92)), ((112, 84, 60), (255, 226, 178)), ((58, 26, 100), (156, 96, 232))),
 "wordless": (((22, 10, 28), (94, 52, 108)), ((84, 16, 58), (204, 70, 140)), ((170, 158, 146), (255, 250, 236)), ((96, 10, 60), (224, 52, 134)))})
lines = lambda s, w, o=2, k=(1, 1, 1): (lambda p, q: 1 - smooth(0.0, w, np.abs(noise3(p * A(*k), s, q + 5, o))))
specks = lambda s, lo: (lambda p, q: smooth(lo, lo + 0.2, noise3(p, s, q + 5, 1)))
none = lambda p, q: np.zeros(len(p))
SEAMS.update({"ichigo": (lines(1.9, 0.022, 3, (1.8, 0.4, 1.8)), (MAIN,), (255, 120, 120)), "byakuya": (none, (MAIN,), (255, 255, 255)), "hitsugaya": (specks(0.34, 1.35), (MAIN, SECOND), (255, 255, 255)), "yamamoto": (lines(1.6, 0.05), (SECOND,), (255, 170, 80)),
 "aizen": (lambda p, q: smooth(0.86, 0.99, np.sin(p[:, 0] * 0.9 + p[:, 1] * 0.55 + 2 * np.floor(noise3(p, 2.2, q + 5, 1) * 3))) * 0.8, (MAIN, SECOND), (255, 255, 255)), "lamplighter": (specks(0.30, 1.30), (MAIN,), (255, 244, 214)), "gravekeeper": (lines(1.7, 0.03), (MAIN, SECOND), (190, 255, 90)),
 "kite_runner": (none, (MAIN,), (255, 70, 70)), "bell_ringer": (lines(1.6, 0.03, 2, (1.6, 0.35, 1.6)), (SECOND,), (190, 255, 246)), "thornwright": (lambda p, q: 0.85 * (1 - smooth(0.02, 0.09, np.minimum(np.abs(np.mod(np.degrees(np.arctan2(p[:, 0], -p[:, 2])) / 15, 1) - 0.5) * 2.4, np.abs(np.mod(p[:, 1] + 0.35 * np.abs(np.sin(np.arctan2(p[:, 0], -p[:, 2]) * 12)), 1.9) - 0.95)))), (MAIN,), (255, 60, 84)),
 "wirewalker": (none, (MAIN,), (255, 250, 150)), "tidewright": (lambda p, q: 0.7 * (1 - smooth(0.02, 0.10, np.abs(np.sin(p[:, 1] * 1.3 + 1.2 * np.sin(p[:, 0] * 0.9) + p[:, 2] * 0.4)))), (MAIN,), (220, 250, 255)), "weighmaster": (specks(0.30, 1.42), (MAIN,), (214, 200, 255)), "wordless": (lines(2.0, 0.03, 3), (MAIN,), (255, 96, 190))})

around = lambda a, r, deep=0.76: A(r * math.sin(math.radians(a)), 0, -r * math.cos(math.radians(a)) * deep)
bone = lambda a: "coat_l" if a % 360 < 126 else "coat_r" if a % 360 > 234 else "coat_b"
def ring(f, n, c, r, t, what, turn=(90, 0, 0)): f.wear(n, lambda p: torus((0, 0, 0), r, t)((p - A(*c)) @ rotation(turn)), what)
def shoulder(f, m, k, what, size=(3.6, 2.4, 3.5), drop=1.7, tilt=-14):
    """Plates over a shoulder, one under the other."""
    for i in range(k): f.wear(side(m), both(minus(ball(((6.5 + 0.28 * i) * m, 23.8 - drop * i, 0), tuple(v - 0.12 * i for v in size), (0, 0, tilt * m)), ball((5.95 * m, 22.5 - drop * i, 0), (size[0] - 0.75, size[1] - 0.05, size[2] - 0.65))), above(22.1 - (drop + 0.08) * i)), what[i % len(what)])

def ichigo():
    """The Long Way Down: slate and rope. One shoulder is a stair; the other's left bare."""
    f = fig(); coat(f); chest(f); shoulder(f, 1, 5, (MAIN, SECOND), (4.4, 2.5, 4.0), 1.75, -16); sleeve(f, 1, 12.4, 15.6, 0.8, MAIN)
    for i in range(6): y = 12.9 + 1.25 * i; f.wear("right_arm", lambda p, y=y: np.hypot(np.hypot(p[:, 0] + 6, p[:, 2]) - 3.0, p[:, 1] - y - 0.35 * (p[:, 0] + 6)) - 0.46, METAL if i % 2 else SECOND)
    def rope(n, pts, r, what=METAL, ply=3, turns=2.6):
        q = np.array(curve(pts, 5)); s = np.linspace(0, 1, len(q)) * turns * 2 * math.pi * len(pts) / 3; d = np.gradient(q, axis=0); d /= np.linalg.norm(d, axis=1)[:, None]; u = np.cross(d, A(0.2, 0.3, 1)); u /= np.linalg.norm(u, axis=1)[:, None]; v = np.cross(d, u)
        for k in range(ply): a = s + k * 2 * math.pi / ply; w = q + r * 0.62 * (np.cos(a)[:, None] * u + np.sin(a)[:, None] * v); f.wear(n, lambda p, w=w: np.min([cone(tuple(w[i]), r * 0.66, tuple(w[i + 1]), r * 0.66)(p) for i in range(len(w) - 1)], axis=0), what)
    rope("body", [(4.6, 24.6, -1.5), (3.0, 22.0, -4.3), (0, 18.6, -4.7), (-3.2, 15.2, -4.3), (-5.2, 13.4, -1.0)], 0.78); rope("body", [(4.6, 24.6, 1.5), (3.0, 22.0, 4.2), (0, 18.6, 4.5), (-3.2, 15.2, 4.2), (-5.2, 13.4, 1.0)], 0.78)
    rope("body", [(5.6 * math.sin(a), 12.9, -4.3 * math.cos(a)) for a in np.linspace(0, 2 * math.pi, 9)], 0.7, METAL, 3, 1.6)
    for x, L in ((-4.4, 7.0), (-5.6, 5.4)): f.wear("coat_r", slab((x, 12.6, -3.2), 0.7, (x - 0.5, 12.6 - L, -4.0), 1.0, (0, 0, 1), 0.5), SECOND); [f.wear("coat_r", cone((x - 0.5 + 0.4 * j, 12.8 - L, -4.0), 0.3, (x - 0.6 + 0.6 * j, 10.6 - L, -4.1), 0.12), METAL) for j in (-1, 0, 1)]
    for n, a0, a1, b in (("coat_b", 124, 236, 1.2), ("coat_r", 232, 318, 3.2), ("coat_l", 70, 128, 6.6)): f.wear(n, cloth(13.0, b, 4.9, 8.2, a0, a1, wave=0.5, folds=7, hem=lambda q: 0.02 * q), MAIN); f.wear(n, cloth(12.8, b + 0.7, 4.5, 7.7, a0 + 1, a1 - 1, thick=0.16, wave=0.5, folds=7, hem=lambda q: 0.02 * q), LINING); f.wear(n, both(cloth(13.0, b, 5.05, 8.4, a0, a1, wave=0.5, folds=7, hem=lambda q: 0.02 * q), below(b + 1.3)), SECOND)
    collar(f, 27.2, 5.0, 6.6, MAIN, 52, hem=lambda a: 1.6 * np.sin(np.radians(a) / 2)); f.light("body", slab((3.9, 22.4, -4.5), 0.2, (3.3, 14.4, -4.3), 0.2, (0, 0, 1), 0.7)); return f
def byakuya():
    """The Empty House: everything a court robe has, and four paper screens behind it that nobody's sitting behind."""
    f = fig(); coat(f); chest(f); f.wear("body", both(both(flat(cone((0, 15.0, 0), 5.5, (0, 13.0, 0), 5.7), 0.7), above(12.6)), below(16.4)), SECOND); f.wear("body", both(both(flat(cone((0, 15.0, 0), 5.7, (0, 13.0, 0), 5.9), 0.7), above(14.1)), below(14.9)), METAL)
    skirts(f, 13.0, 0.9, 5.0, 8.4, 20, MAIN, wave=0.25, folds=8); skirts(f, 13.2, 4.4, 5.4, 8.6, 44, SECOND, wave=0.2, folds=8)
    for i, w in enumerate((SECOND, LINING, MAIN)): collar(f, 25.8 - 0.75 * i, 4.6 + 0.62 * i, 6.0 + 0.85 * i, w, 34 + 7 * i, lining=False)
    for m in (1, -1):
        bell(f, m, (6, 23.0, 0), 3.2, (7.6, 10.6, 0.6), 5.4, (MAIN, SECOND), None, 1.5); f.wear("body", slab((0.4 * m, 15.2, -4.1), 0.5, (3.6 * m, 23.8, -3.6), 0.7, (0, 0, 1), 0.45), SECOND); f.wear("body", slab((1.1 * m, 15.2, -4.25), 0.3, (4.3 * m, 23.8, -3.7), 0.4, (0, 0, 1), 0.45), LINING)
        for k, (x, y, z, a, h) in enumerate(((4.6, 25.6, 6.0, 14, 7.2), (10.6, 23.2, 5.0, 26, 5.8))):
            R = rotation((-6, -a * m, -a * 0.8 * m)); c = A(x * m, y, z); w = 2.9
            frame = lambda p, c=c, R=R, h=h: (lambda q: np.maximum(np.abs(q[:, 2]) - 0.30, np.minimum.reduce([np.maximum(np.abs(np.abs(q[:, 0]) - w) - 0.26, np.abs(q[:, 1]) - h), np.maximum(np.abs(np.abs(q[:, 1]) - h) - 0.26, np.abs(q[:, 0]) - w - 0.2), np.maximum(np.abs(np.mod(q[:, 1] + 1.2, 2.4) - 1.2) - 0.11, np.maximum(np.abs(q[:, 0]) - w, np.abs(q[:, 1]) - h)), np.maximum(np.abs(q[:, 0]) - 0.11, np.abs(q[:, 1]) - h)])))((p - c) @ R)
            f.wear("body", frame, METAL); f.light("body", lambda p, c=c, R=R, h=h: (lambda q: np.maximum.reduce([np.abs(q[:, 2]) - 0.13, np.abs(q[:, 0]) - w, np.abs(q[:, 1]) - h]))((p - c) @ R)); f.wear("body", cone((2.6 * m, 17.0 + 2 * k, 3.4), 0.34, tuple(c + A(0, -2.0, -0.2)), 0.3), METAL)
    for m in (1, -1): f.wear("coat_b", slab((0.6 * m, 13.0, 5.0), 1.5, (5.2 * m, 14.4, 6.0), 2.1, (0, 0.2, 1), 0.3), SECOND); f.wear("coat_b", slab((1.0 * m, 12.6, 5.2), 1.1, (2.4 * m, 3.6, 8.6), 1.5, (0, 0.3, 1), 0.2), SECOND)
    f.wear("coat_b", ball((0, 13.2, 5.4), (1.2, 1.2, 0.9)), METAL); return f
def hitsugaya():
    """First Frost: a farmer's snow cape, straw on straw, gone white in the night. Under it, a quilted coat."""
    f = fig(); coat(f); chest(f, SECOND); belt(f, 13.1, SECOND, 0.9); r = np.random.default_rng(4); skirts(f, 13.0, 3.4, 4.9, 7.2, 22, SECOND, wave=0.16, folds=12)
    for row, (y, rad, out, L, cnt) in enumerate(((16.0, 6.6, 3.0, 6.6, 40), (19.6, 6.2, 2.9, 6.2, 38), (23.2, 5.0, 3.1, 5.8, 34))):
        straws = [[], [], []]
        for i in range(cnt):
            a = 34 + 292 * (i + 0.5 * (row % 2)) / cnt + r.uniform(-2, 2); d = around(a, 1.0, 0.82); q = L * r.uniform(0.82, 1.12); straws[0 if a < 130 else 2 if a > 230 else 1].append(cone(tuple(d * rad + A(0, y, 0)), 0.52, tuple(d * (rad + out * r.uniform(0.8, 1.1)) + A(0, y - q, 0)), 0.16))
        for s in straws: f.wear("body", lambda p, s=s: np.min([g(p) for g in s], axis=0), MAIN)
        f.wear("body", cloth(y + 0.3, y - 2.2, rad - 0.1, rad + 0.7, 36, 324, thick=0.42, deep=0.82), METAL if row == 2 else MAIN)
    for m in (1, -1):
        n = side(m); sleeve(f, m, 12.4, 17.4, 0.7, SECOND)
        s = [cone(((6 + 1.0 * math.cos(a)) * m, 24.8, 1.0 * math.sin(a) * 1.0), 0.6, ((6.6 + 4.3 * math.cos(a)) * m, 19.4 - 1.4 * abs(math.sin(i * 1.7)), 4.3 * math.sin(a)), 0.18) for i, a in enumerate(np.linspace(-1.75, 1.75, 17))]; f.wear(n, lambda p, s=s: np.min([g(p) for g in s], axis=0), MAIN); f.wear(n, ball((6.2 * m, 24.3, 0), (2.4, 1.3, 2.5)), METAL)
    f.wear("body", minus(flat(torus((0, 24.2, 0), 4.9, 1.35), 0.86), ball((0, 25.6, -5.5), (1.5, 2.4, 2))), SECOND); f.wear("body", slab((2.0, 23.6, -4.8), 1.2, (3.0, 15.6, -5.2), 1.5, (0, 0, 1), 0.42), SECOND); f.wear("body", slab((2.95, 16.4, -5.4), 1.6, (3.05, 15.4, -5.4), 1.6, (0, 0, 1), 0.36), METAL)
    f.light("body", ball((-1.6, 20.2, -4.3), (0.62, 0.62, 0.5))); f.light("body", ball((-1.9, 17.4, -4.3), (0.62, 0.62, 0.5))); return f
def yamamoto():
    """What the Fire Left: a mantle of ash with the last heat on the inside, a grate for a collar and logs that never quite went out."""
    f = fig(); coat(f); chest(f, SECOND); belt(f, 13.0, METAL, 1.0); tatter = lambda q: 1.3 * np.abs(np.sin(np.radians(q) * 7)) + 0.9 * np.sin(np.radians(q) * 17) ** 2
    f.wear("body", cloth(24.6, 11.4, 5.8, 9.0, 74, 286, wave=0.35, folds=7, deep=0.8), MAIN); f.wear("body", cloth(24.4, 11.6, 5.3, 8.5, 75, 285, thick=0.16, wave=0.35, folds=7, deep=0.8), LINING)
    for n, a0, a1 in (("coat_l", 74, 128), ("coat_b", 124, 236), ("coat_r", 232, 286)): f.wear(n, cloth(12.2, 0.6, 8.9, 11.0, a0, a1, wave=0.7, folds=7, deep=0.8, hem=tatter), MAIN); f.wear(n, cloth(12.2, 1.2, 8.4, 10.5, a0, a1, thick=0.16, wave=0.7, folds=7, deep=0.8, hem=tatter), LINING)
    skirts(f, 13.0, 3.0, 4.8, 6.8, 18, SECOND, wave=0.2, folds=7)
    for a in np.arange(56, 306, 14.0): d = around(a, 1, 0.84); f.wear("body", cone(tuple(d * 5.7 + A(0, 23.4, 0)), 0.40, tuple(d * 7.0 + A(0, 30.4 + 1.2 * math.cos(math.radians(a * 3)), 0.4)), 0.30), METAL)
    for y, r in ((24.6, 5.95), (28.2, 6.62)): f.wear("body", minus(flat(torus((0, y, 0.2), r, 0.40), 0.84), ball((0, y, -7.5), (4.6, 2, 4))), METAL)
    f.light("body", minus(flat(torus((0, 24.9, 0.2), 5.2, 0.55), 0.84), ball((0, 25, -7.0), (4.6, 2, 4))))
    for m in (1, -1):
        n = side(m)
        for k, (x, y, z, l, r, t) in enumerate(((7.4, 25.6, -1.9, 3.4, 1.35, 8), (7.8, 25.4, 1.5, 3.9, 1.5, -6), (7.4, 27.7, -0.2, 3.1, 1.25, 14))):
            R = rotation((0, t * m, -9 * m)); d = A(1, 0, 0) @ R.T; c = A(x * m, y, z); f.wear(n, both(cone(tuple(c - d * l), r, tuple(c + d * l), r), lambda p, c=c, d=d, l=l: np.abs((p - c) @ d) - l), SECOND); f.light(n, both(cone(tuple(c - d * (l + 0.12)), r * 0.72, tuple(c + d * (l + 0.12)), r * 0.72), lambda p, c=c, d=d, l=l: np.abs((p - c) @ d) - l - 0.12))
        sleeve(f, m, 12.4, 18.6, 0.8, SECOND)
    return f
def aizen():
    """The Hall of Glass: a coat of tall mirrors that all show something slightly different."""
    f = fig(); coat(f); chest(f); belt(f, 13.0, METAL, 0.5); r = np.random.default_rng(9)
    for row, (top, r0, r1, L, w, cnt) in enumerate(((13.4, 6.2, 9.2, 11.6, 1.75, 13), (13.6, 5.2, 7.0, 8.0, 1.5, 12))):
        for i in range(cnt):
            a = 26 + 308 * (i + 0.5 * row) / (cnt - 1 + row); d = around(a, 1); h = L * (0.86 + 0.16 * math.sin(i * 2.2)); mid = d * (r0 * 0.4 + r1 * 0.6) + A(0, top - h * 0.62, 0); f.wear(bone(a), slab(tuple(d * r0 + A(0, top, 0)), w * 0.6, tuple(mid), w, tuple(d), 0.2), (MAIN, METAL, SECOND)[(i + row) % 3]); f.wear(bone(a), slab(tuple(mid), w, tuple(d * r1 + A(0, top - h, 0)), 0.08, tuple(d), 0.2), (MAIN, METAL, SECOND)[(i + row) % 3])
    def pane(n, c, rad, turn, what, thick=0.26):
        def g(p): q = (p - A(*c)) @ rotation(turn); u, v = np.abs(q[:, 0]), np.abs(q[:, 1]); return np.maximum(np.maximum(u * 0.866 + v * 0.5, v) - rad, np.abs(q[:, 2]) - thick)
        f.wear(n, g, what); f.wear(n, lambda p: np.maximum(np.abs(g(p) * 1.0) - 0.0, 9), what)
        h = lambda p: (lambda q: np.maximum(np.abs(np.maximum(np.abs(q[:, 0]) * 0.866 + np.abs(q[:, 1]) * 0.5, np.abs(q[:, 1])) - rad) - 0.22, np.abs(q[:, 2]) - thick - 0.14))((p - A(*c)) @ rotation(turn)); f.wear(n, h, METAL)
    for m in (1, -1):
        for x, y, z, rad, tr in ((8.6, 25.2, 0.0, 2.5, (0, 90 * m, 0)), (7.0, 27.4, 2.6, 2.3, (-24, 28 * m, 0)), (10.4, 28.6, 1.6, 1.9, (-10, 50 * m, 0)), (9.8, 21.6, -0.6, 1.8, (0, 84 * m, 0)), (12.0, 25.4, 2.4, 1.4, (0, 60 * m, 0))): pane(side(m), (x * m, y, z), rad, tr, MAIN if rad > 2 else SECOND)
        f.wear(side(m), both(minus(ball((6.5 * m, 23.6, 0), (3.3, 2.2, 3.3)), ball((5.9 * m, 22.4, 0), (2.7, 2.2, 2.7))), above(21.9)), SECOND); sleeve(f, m, 12.4, 18.2, 0.7, MAIN); f.wear("body", slab((0.9 * m, 13.8, -4.2), 0.9, (3.5 * m, 23.6, -3.8), 0.5, (0.3 * m, 0, 1), 0.3), METAL)
    for i in range(11): a = 60 + 24 * i; d = around(a, 1, 0.84); f.wear("body", slab(tuple(d * 5.0 + A(0, 23.2, 0)), 1.2, tuple(d * 6.6 + A(0, 28.4 + 2.2 * math.sin(math.radians(a - 90)) + 0.8 * (i % 2), 0)), 0.1, tuple(d), 0.2), (MAIN, SECOND)[i % 2])
    f.light("body", lambda p: (lambda q: np.maximum(np.abs(q[:, 0]) * 1.5 + np.abs(q[:, 1]) * 0.7 - 1.1, np.abs(q[:, 2]) - 0.4))(p - A(0, 19.6, -4.3))); return f
def lamplighter():
    """The Fallen Sky: a coat with the whole night in it, singed at the hem. One shoulder is a star that came down, and what it broke off hangs behind. (It belongs to the Starcaller, who used to be the Lamplighter.)"""
    f = fig(); coat(f); chest(f); belt(f, 13.0, METAL, 0.7); burnt = lambda q: 1.2 * np.abs(np.sin(np.radians(q) * 6)) + 0.8 * np.sin(np.radians(q) * 15) ** 2; r = np.random.default_rng(11)
    skirts(f, 13.2, 1.4, 5.0, 8.0, 16, MAIN, wave=0.3, folds=7, hem=burnt)
    f.wear("body", cloth(25.0, 11.6, 5.6, 8.4, 96, 292, wave=0.4, folds=6, deep=0.8), MAIN); f.wear("body", cloth(24.8, 11.8, 5.1, 7.9, 97, 291, thick=0.16, wave=0.4, folds=6, deep=0.8), LINING)
    for n, a0, a1 in (("coat_b", 124, 236), ("coat_r", 232, 292)): f.wear(n, cloth(12.4, 0.8, 8.3, 10.4, a0, a1, wave=0.6, folds=6, deep=0.8, hem=burnt), MAIN); f.wear(n, cloth(12.4, 1.4, 7.8, 9.9, a0, a1, thick=0.16, wave=0.6, folds=6, deep=0.8, hem=burnt), LINING)
    collar(f, 28.4, 5.0, 7.0, MAIN, 46, hem=lambda a: 1.6 * np.sin(np.radians(a) / 2))
    def stone(n, c, R, seed):
        rock = lambda p: np.linalg.norm(p - A(*c), axis=1) - R - 0.17 * R * noise3(p, R * 0.75, seed, 3); crack = lambda p: 0.22 - 1.9 * np.abs(noise3(p, R * 0.62, seed + 7, 2))
        f.wear(n, lambda p: np.maximum(rock(p), np.minimum(crack(p), rock(p) + 0.5)) * 0.75, SECOND); f.light(n, lambda p: (rock(p) + 0.30) * 0.75)
    stone("left_arm", (7.4, 25.0, 0), 3.5, 21); stone("left_arm", (10.6, 22.6, -0.6), 1.7, 33); stone("left_arm", (8.6, 28.6, 0.8), 1.35, 45)
    for k in range(5): a = -1.3 + 0.62 * k; d = A(0.55 + 0.35 * math.cos(a), 0.62, 0.8 * math.sin(a)); d /= np.linalg.norm(d); o = A(7.4, 25.0, 0) + d * 2.7; f.wear("left_arm", slab(tuple(o), 0.8, tuple(o + d * (4.0 + 1.1 * (k % 2))), 0.05, (0.3, 0, 1), 0.7), METAL)
    shoulder(f, -1, 3, (METAL, MAIN), (3.9, 2.3, 3.7), 1.8, -14)
    for m in (1, -1): sleeve(f, m, 12.4, 17.6, 0.8, MAIN); f.wear(side(m), minus(cone((6 * m, 13.5, 0), 3.0, (6 * m, 12.7, 0), 3.05), arm(m, 0.1, 12, 15)), METAL)
    c = A(0, 25.4, 8.2)                                                                                          # the star it was, in pieces: eight points round nothing, one of them gone
    for k in range(8):
        if k == 5: continue
        a = k * math.pi / 4 + math.pi / 2; L = 9.6 if k % 2 == 0 else 5.6; d = A(math.cos(a), math.sin(a), 0.12); o = c + d * (2.7 + 0.4 * (k % 3)); f.wear("body", slab(tuple(o), 0.5, tuple(o + d * L * 0.24), 1.35, (0, 0, 1), 0.7), METAL); f.wear("body", slab(tuple(o + d * L * 0.24), 1.35, tuple(o + d * L), 0.05, (0, 0, 1), 0.7), METAL)
    f.light("body", ball(tuple(c), (1.5, 1.5, 0.9))); ring(f, "body", tuple(c), 2.35, 0.26, METAL); f.wear("body", cone((0, 20.5, 3.8), 0.5, tuple(c - A(0, 0.6, 0.6)), 0.4), METAL)
    for k in range(4): a = k * math.pi / 2; d = A(math.cos(a), math.sin(a), 0); o = A(0.4, 21.0, -4.6); f.wear("body", slab(tuple(o), 0.62, tuple(o + d * (2.4 if k % 2 else 1.7)), 0.05, (0, 0, 1), 0.6), METAL)
    f.light("body", ball((0.4, 21.0, -4.85), (0.55, 0.55, 0.4)))
    for x, y in ((-1.9, 17.6), (1.6, 16.2), (-0.8, 14.8)): f.light("body", ball((x, y, -4.35), (0.3, 0.3, 0.25)))
    return f
def gravekeeper():
    """The Long Quarantine: a doctor's coat that has been in too many houses. Things are growing on it, and the birds have started to follow. (The Plaguekeeper's, who used to be the Gravekeeper.)"""
    f = fig(); coat(f); chest(f, SECOND); belt(f, 13.0, SECOND, 0.9); torn = lambda q: 1.6 * np.abs(np.sin(np.radians(q) * 8)) + 1.1 * np.sin(np.radians(q) * 21) ** 2; r = np.random.default_rng(13)
    skirts(f, 13.2, 0.8, 5.2, 8.4, 14, MAIN, wave=0.35, folds=8, hem=torn); f.wear("body", cloth(25.0, 13.4, 5.8, 9.0, 40, 320, wave=0.5, folds=9, deep=0.82, hem=torn), MAIN); f.wear("body", cloth(24.8, 14.6, 5.3, 8.5, 41, 319, thick=0.16, wave=0.5, folds=9, deep=0.82, hem=torn), LINING); f.wear("body", cloth(25.2, 19.4, 6.2, 9.2, 60, 300, wave=0.5, folds=7, deep=0.82, hem=lambda q: 1.2 * torn(q)), SECOND)
    collar(f, 30.2, 5.6, 7.8, MAIN, 54, hem=lambda a: 1.6 * smooth(40, 150, np.abs(a)))
    def beak(n, c, s, turn):                                                                                     # a bird's skull, as big as a shoulder
        R = rotation(turn); q = lambda *v: tuple(A(*c) + A(*v) * s @ R.T); f.wear(n, minus(ball(q(0, 0, 0), (2.7 * s, 2.5 * s, 3.1 * s), turn), lambda p: np.minimum(ball(q(1.9, 0.5, -1.3), (1.25 * s,) * 3)(p), ball(q(-1.9, 0.5, -1.3), (1.25 * s,) * 3)(p))), METAL); P = [q(0, -0.2, -2.2), q(0, -0.1, -5.0), q(0, -1.3, -7.6), q(0, -3.6, -9.2)]; tube(f, n, P, (1.65 * s, 1.15 * s, 0.75 * s, 0.05), METAL, 6); [f.light(n, ball(q(x, 0.5, -1.2), (0.75 * s,) * 3)) for x in (1.55, -1.55)]
    beak("left_arm", (7.6, 26.6, 0.8), 1.02, (6, -28, 8)); beak("right_arm", (-7.4, 26.0, 0.8), 0.84, (10, 34, -8)); beak("body", (0, 28.4, 6.6), 1.0, (-18, 180, 0))
    for m in (1, -1):
        sleeve(f, m, 12.4, 17.6, 0.9, MAIN); f.wear(side(m), both(ball((6.7 * m, 23.6, 0.3), (3.7, 1.9, 3.7), (0, 0, -12 * m)), above(22.2)), SECOND)
        for k in range(9): a = r.uniform(-1.9, 1.9); y = r.uniform(17.5, 24.5); R = r.uniform(0.45, 1.05); c = ((6.2 + 3.1 * math.cos(a)) * m, y, 3.1 * math.sin(a)); f.wear(side(m), ball(c, (R, R, R)), LINING); f.light(side(m), ball(tuple(A(*c) + A(0.45 * R * math.cos(a) * m, 0.2 * R, 0.45 * R * math.sin(a))), (R * 0.72,) * 3))
    for k in range(16): a = r.uniform(50, 310); y = r.uniform(3, 22); d = around(a, 7.0 + (13 - y) * 0.16 if y < 13 else 7.7, 0.82); R = r.uniform(0.5, 1.2); n = "body" if y > 12.6 else bone(a); f.wear(n, ball(tuple(d + A(0, y, 0)), (R, R, R)), LINING); f.light(n, ball(tuple(d * (1 + 0.5 * R / 8) + A(0, y + 0.2 * R, 0)), (R * 0.72,) * 3))
    for m in (1, -1):                                                                                            # two censers on chains, and nothing nice in them
        n = "coat_l" if m > 0 else "coat_r"; c = A(6.0 * m, 6.2, -3.4); [f.wear(n, ball(tuple(A(5.2 * m, 12.6 - 0.95 * k, -3.6 + 0.02 * k)), (0.3, 0.5, 0.3)), METAL) for k in range(6)]; f.wear(n, minus(ball(tuple(c), (1.7, 1.5, 1.7)), lambda p, c=c: np.abs(np.mod(np.arctan2(p[:, 2] - c[2], p[:, 0] - c[0]) * 3 / math.pi, 1) - 0.5) * 1.8 - 0.35 + 0.8 * np.maximum(0, np.abs(p[:, 1] - c[1]) - 0.7)), METAL); f.light(n, ball(tuple(c), (1.3, 1.15, 1.3)))
    return f
def kite_runner():
    """What You Wear to It: black, with one long red line, and the blade on your back where the rope can reach it. (The Headtaker's, who used to be the Kite Runner.)"""
    f = fig(); coat(f); chest(f); f.wear("body", both(both(flat(cone((0, 15.4, 0), 5.5, (0, 12.6, 0), 5.8), 0.7), above(12.4)), below(16.8)), SECOND); [f.wear("body", block((0, y, -4.35), (1.3, 0.55, 0.3), r=0.1), METAL) for y in (13.4, 14.8, 16.2)]
    cut = lambda q: 2.4 * smooth(40, 320, q); skirts(f, 13.0, 1.0, 5.0, 8.2, 26, MAIN, wave=0.22, folds=6, hem=cut); skirts(f, 13.2, 6.0, 5.4, 7.6, 34, SECOND, wave=0.2, folds=6, hem=cut); collar(f, 29.4, 5.0, 6.2, SECOND, 60, hem=lambda a: 1.2 * smooth(60, 0, np.abs(a)))
    f.wear("body", slab((-3.4, 24.2, -3.9), 1.1, (3.6, 13.2, -4.4), 1.1, (0, 0, 1), 0.4), SECOND)
    def knife(n, c, s, turn, hot=True):
        R = rotation(turn); q = lambda p: ((p - A(*c)) @ R) / s; low = lambda x: -8.6 + (x + 5.2) * 0.62
        f.wear(n, lambda p: (lambda v: np.maximum.reduce([np.abs(v[:, 0]) - 5.2, low(v[:, 0]) - v[:, 1], v[:, 1] - 6.6, np.abs(v[:, 2]) - 0.10 - 0.11 * np.clip(v[:, 1] - low(v[:, 0]), 0, 5), 1.0 - np.hypot(np.abs(v[:, 0]) - 2.9, v[:, 1] - 4.0)]))(q(p)) * s * 0.8, METAL)
        f.wear(n, lambda p: (lambda v: np.maximum.reduce([np.abs(v[:, 0]) - 5.8, np.abs(v[:, 1] - 7.3) - 1.05, np.abs(v[:, 2]) - 1.05]))(q(p)) * s, SECOND)
        if hot: f.light(n, lambda p: (lambda v: np.maximum.reduce([np.abs(v[:, 0]) - 5.2, np.abs(v[:, 1] - low(v[:, 0]) - 0.15) - 0.32, np.abs(v[:, 2]) - 0.26]))(q(p)) * s)
    knife("body", (0, 21.6, 6.6), 1.22, (-4, 0, 9)); knife("left_arm", (9.6, 23.4, 0.3), 0.62, (0, 84, 0)); knife("right_arm", (-9.6, 23.4, 0.3), 0.62, (0, -84, 0))
    for m in (1, -1):
        n = side(m); shoulder(f, m, 3, (MAIN, SECOND), (3.7, 2.2, 3.7), 1.7, -14); sleeve(f, m, 12.4, 18.4, 0.8, MAIN); [f.wear(n, minus(cone((6 * m, y + 0.55, 0), 3.15, (6 * m, y - 0.55, 0), 3.15), arm(m, 0.1, y - 1.5, y + 1.5)), METAL) for y in (13.4, 17.6)]
        for k in range(7): ring(f, n, (6 * m + 2.9 * m, 17.0 - 0.55 * k * 1.5 + 0.4, -1.0 - 0.1 * k), 0.62, 0.2, METAL, (90, 0, 90 * (k % 2)))
    for k in range(9): a = 58 + 30.5 * k; d = around(a, 6.1, 0.82); ring(f, "body", tuple(d + A(0, 11.9 - 0.8 * math.sin(math.radians((a - 58) * 1.5)) ** 2, 0)), 0.95, 0.27, METAL, (90 * (k % 2), a, 0))
    for m, L in ((1, 11.0), (-1, 8.0)): f.wear("coat_b", slab((1.6 * m, 13.0, 5.4), 0.9, (3.0 * m, 13.0 - L, 8.4), 1.2, (0, 0.2, 1), 0.25), SECOND)
    return f
def bell_ringer():
    """Torn Silk: what's left of something that was white. The veil doesn't hang; it's always being blown away from the mouth. (The Banshee's, who used to be the Bell Ringer.)"""
    f = fig(); coat(f); chest(f, SECOND); r = np.random.default_rng(17); rip = lambda q: 3.4 * np.abs(np.sin(np.radians(q) * 5 + 0.4)) ** 1.5 + 1.8 * np.sin(np.radians(q) * 14) ** 2
    for lay, (b, r1, what) in enumerate(((0.6, 9.4, MAIN), (4.6, 8.8, SECOND), (8.6, 7.9, MAIN))): skirts(f, 13.4, b, 5.0 + 0.35 * lay, r1, 18 + 13 * lay, what, wave=0.7, folds=9, hem=lambda q, k=lay: rip(q + 23 * k))
    f.wear("body", cloth(25.0, 14.0, 5.6, 9.6, 66, 294, wave=0.8, folds=9, deep=0.86, hem=rip), MAIN); f.wear("body", cloth(24.8, 14.6, 5.1, 9.1, 67, 293, thick=0.16, wave=0.8, folds=9, deep=0.86, hem=rip), LINING); belt(f, 13.2, METAL, 0.6)
    for k in range(11):                                                                                          # it streams up and back, as if somebody were screaming into it
        a = 74 + 21.2 * k; d = around(a, 1, 0.9); s = 1 if k % 2 else -1; P = [d * 5.0 + A(0, 23.0, 0), d * 7.4 + A(0.6 * s, 27.4, 1), d * 9.4 + A(1.2 * s, 31.2 + k % 3, 2.2), d * 12.2 + A(-0.5 * s, 34.2 + 1.5 * (k % 3), 3.6)]; q = np.array(curve([tuple(v) for v in P], 4)); n = len(q)
        for i in range(n - 1): t = i / (n - 1); w = 1.7 * (1 - t) ** 0.7 + 0.12; f.wear("body", slab(tuple(q[i]), w, tuple(q[i + 1]), 1.7 * (1 - (i + 1) / (n - 1)) ** 0.7 + 0.1, tuple(d), 0.26), MAIN if k % 2 else SECOND)
    def face(n, c, s, turn):
        R = rotation(turn); o = lambda *v: tuple(A(*c) + A(*v) * s @ R.T); e = lambda v, z, t=turn: ball(o(*v), tuple(x * s for x in z), t)
        f.wear(n, minus(lambda p: np.minimum(e((0, 1.4, 0), (2.5, 3.0, 2.0))(p), e((0, -1.6, -0.2), (1.9, 3.5, 1.6))(p)), lambda p: np.minimum.reduce([e((1.1, 1.7, -2.0), (0.8, 1.15, 1.3))(p), e((-1.1, 1.7, -2.0), (0.8, 1.15, 1.3))(p), e((0, -2.2, -1.7), (1.15, 2.4, 1.5))(p)])), METAL); f.light(n, e((0, -0.4, -0.1), (1.4, 3.5, 1.0)))
    face("left_arm", (8.4, 24.4, -0.6), 1.05, (0, -52, 10)); face("right_arm", (-8.4, 24.4, -0.6), 1.05, (0, 52, -10)); face("body", (0, 18.8, -4.6), 0.72, (0, 0, 0)); face("body", (0, 19.4, 8.0), 1.35, (0, 180, 0)); face("coat_l", (6.4, 8.0, -4.6), 0.7, (0, -34, 6)); face("coat_r", (-6.4, 8.0, -4.6), 0.7, (0, 34, -6))
    for m in (1, -1):
        bell(f, m, (6, 22.6, 0), 3.2, (7.4, 11.8, 0.4), 4.9, (SECOND, MAIN), None, 1.2)
        for k in range(6): a = -1.3 + 0.52 * k; b = A(7.4 * m, 11.6, 0.4) + A(4.2 * math.cos(a) * m, 0.4, 4.0 * math.sin(a)); f.wear(side(m), slab(tuple(b), 1.0, tuple(b + A(0.8 * m, -4.6 - 1.4 * (k % 2), 0.6 * math.sin(a))), 0.08, (math.cos(a) * m, 0, math.sin(a)), 0.22), MAIN)
    return f
def thornwright():
    """The Widow's Coat: dark silk with a web in it, and eight long legs that aren't yours. (The Bloodspinner's, who used to be the Thornwright.)"""
    f = fig(); coat(f); chest(f); belt(f, 13.0, SECOND, 0.9); fr = lambda q: 1.5 * np.abs(((q / 20) % 2) - 1); skirts(f, 13.2, 1.0, 5.0, 8.2, 18, MAIN, wave=0.24, folds=8, hem=fr); skirts(f, 13.4, 6.6, 5.3, 7.7, 34, SECOND, wave=0.2, folds=8, hem=fr); collar(f, 29.0, 5.0, 7.6, MAIN, 48, hem=lambda a: 1.8 * np.abs(((a / 22) % 2) - 1))
    f.wear("body", ball((0, 16.4, 6.6), (4.1, 4.6, 4.0), (24, 0, 0)), MAIN); f.wear("body", ball((0, 22.0, 5.2), (2.9, 2.6, 2.4)), MAIN)                         # its body lies along the back
    for y, w, z in ((18.6, 1.5, 10.05), (16.6, 0.45, 10.45), (14.6, 1.6, 9.95)): f.light("body", ball((0, y, z), (w, 0.95, 0.6)))
    for x, y, R in ((1.0, 23.4, 0.55), (-1.0, 23.4, 0.55), (2.1, 22.7, 0.42), (-2.1, 22.7, 0.42), (0.55, 24.3, 0.36), (-0.55, 24.3, 0.36), (1.7, 24.0, 0.3), (-1.7, 24.0, 0.3)): f.light("body", ball((x, y, 7.25 if y < 24 else 6.6), (R, R, R)))
    for m in (1, -1):
        for k, (kx, ky, kz, tx, ty, tz) in enumerate(((10.6, 34.0, 4.6, 14.4, 27.0, -5.4), (13.4, 30.6, 6.6, 17.2, 19.6, -1.6), (13.2, 24.4, 9.2, 17.0, 12.4, 4.0), (10.2, 17.6, 11.2, 13.4, 5.4, 9.6))):
            b = A(1.9 * m, 21.6 - 1.5 * k, 6.4); K, T = A(kx * m, ky, kz), A(tx * m, ty, tz); mid = (b + K) / 2 + A(0.4 * m, 1.6, 1.4); low = (K + T) / 2 + A(1.3 * m, 0.6, 0.4); tube(f, "body", [tuple(b), tuple(mid), tuple(K)], (0.95, 0.85, 0.58), METAL, 5); tube(f, "body", [tuple(K), tuple(low), tuple(T)], (0.62, 0.62, 0.04), METAL, 5); f.wear("body", ball(tuple(K), (0.85, 0.85, 0.85)), SECOND); f.light("body", ball(tuple(K + A(0.2 * m, 0.45, 0)), (0.55, 0.55, 0.55)))
            for j in range(4): o = b + (K - b) * (0.3 + 0.2 * j) + A(0.3 * m, 1.1, 1.0); f.wear("body", cone(tuple(o), 0.3, tuple(o + A(0.6 * m, 1.9, 0.9)), 0.03), METAL)
        n = side(m); shoulder(f, m, 3, (MAIN, SECOND), (3.8, 2.3, 3.7), 1.7, -14); sleeve(f, m, 12.4, 18.4, 0.8, MAIN)
        for a in np.linspace(-1.2, 1.2, 4): d = A(math.cos(a) * m, 0, math.sin(a)); o = A(6 * m, 13.4, 0) + d * 3.0; f.wear(n, slab(tuple(o), 0.6, tuple(o + d * 1.3 + A(0, 4.6, 0)), 0.04, tuple(d), 0.5), METAL)
        f.wear("body", cone((1.2 * m, 23.0, -4.2), 0.8, (1.9 * m, 19.4, -5.4), 0.45), METAL); f.wear("body", cone((1.9 * m, 19.4, -5.4), 0.45, (0.8 * m, 17.2, -5.4), 0.04), METAL)
    c = A(0, 20.6, -4.35)                                                                                        # and its web runs over the front
    for k in range(8): a = k * math.pi / 4 + 0.39; f.light("body", cone(tuple(c), 0.13, tuple(c + A(math.cos(a) * 4.4, math.sin(a) * 5.4, 0.7 * abs(math.cos(a)))), 0.1))
    return f
def wirewalker():
    """The Night Shift: a lineman's jacket, insulators all the way up, and enough cable to get home on."""
    f = fig(); coat(f); chest(f); belt(f, 13.0, SECOND, 0.9); skirts(f, 13.0, 6.4, 4.8, 6.6, 20, MAIN, wave=0.1, folds=4); collar(f, 27.0, 5.1, 6.4, MAIN, 34)
    for n, a0, a1 in (("coat_l", 20, 128), ("coat_b", 124, 236), ("coat_r", 232, 340)): f.light(n, both(cloth(13.0, 6.4, 4.95, 6.75, a0, a1, wave=0.1, folds=4), lambda p: np.abs(p[:, 1] - 8.2) - 0.30))
    def stack(n, a, b, k, r):
        a, b = A(*a), A(*b); f.wear(n, cone(tuple(a), 0.5, tuple(b), 0.42), MAIN); d = unit(b - a)
        for i in range(k): c = a + (b - a) * (i + 0.7) / (k + 0.2); q = r * (1 - 0.35 * i / k); f.wear(n, lambda p, c=c, q=q: (lambda h, rr: np.hypot(np.maximum(rr - q + 0.35, 0), h - 0.18 * rr / q) - 0.33)((p - c) @ d, np.linalg.norm((p - c) - ((p - c) @ d)[:, None] * d, axis=1)), METAL)
        f.light(n, ball(tuple(b + d * 0.4), (0.62, 0.62, 0.62)))
    for m in (1, -1):
        n = side(m); f.wear(n, both(minus(block((6.9 * m, 23.6, 0), (3.0, 2.2, 3.4), (0, 0, -8 * m), r=0.9), block((6 * m, 21.8, 0), (2.3, 2.6, 2.6), r=0.3)), above(21.6)), MAIN); stack(n, (7.2 * m, 25.4, -1.6), (9.6 * m, 31.6, -2.2), 4, 1.5); stack(n, (7.6 * m, 25.2, 1.6), (12.4 * m, 29.2, 2.4), 4, 1.4)
        for y in (19.6, 14.2): f.light(n, lambda p, y=y, m=m: np.maximum(np.abs(np.hypot(p[:, 0] - 6 * m, p[:, 2]) - 3.05) - 0.24, np.abs(p[:, 1] - y) - 0.34))
        sleeve(f, m, 12.4, 18.4, 0.55, MAIN, SECOND); f.light("body", slab((2.7 * m, 13.8, -4.15), 0.32, (2.9 * m, 23.6, -3.9), 0.32, (0, 0, 1), 0.5))
    for k in range(4): z = -4.6 - 0.12 * k; tube(f, "body", [(4.4, 24.0 - 0.8 * k, -3.4), (1.6 - 0.2 * k, 19.6 - 1.0 * k, z), (-2.4, 16.8 - 0.7 * k, z), (-5.2, 14.2, -2.0)], (0.30, 0.30), LINING if k % 2 else SECOND, 5)
    for k in range(3): ring(f, "coat_r", (-7.4 - 0.3 * k, 9.4, 0.2), 2.6 - 0.05 * k, 0.32, SECOND if k == 1 else LINING, (0, 90, 90)); 
    f.wear("coat_b", block((0, 18, 4.9), (0.1, 0.1, 0.1), r=0.02), MAIN); f.wear("body", block((0, 18.6, 5.0), (3.2, 4.2, 1.2), r=0.5), MAIN); f.light("body", block((-1.4, 20.4, 6.2), (0.9, 0.3, 0.2), r=0.1)); f.light("body", block((1.4, 20.4, 6.2), (0.9, 0.3, 0.2), r=0.1)); f.wear("body", block((0, 16.8, 6.1), (2.4, 0.9, 0.35), r=0.15), SECOND); return f
def tidewright():
    """The Drowned Coat: whoever it belonged to went out with the tide. It came back."""
    f = fig(); coat(f); chest(f); belt(f, 13.0, SECOND, 0.7); foam = lambda k: (lambda q: 1.1 * np.abs(np.sin(np.radians(q) * (4 + k) + k)) + 0.4 * np.abs(np.sin(np.radians(q) * 13)))
    for row, (y, h, r0, r1) in enumerate(((13.2, 5.4, 4.9, 7.6), (9.6, 5.2, 6.3, 9.0), (6.0, 4.8, 7.6, 10.4))): skirts(f, y, y - h, r0, r1, 24 + 5 * row, MAIN, wave=0.45, folds=7, hem=foam(row)); [f.wear(n, (lambda c, y=y, h=h, row=row: lambda p: np.maximum(c(p) - 0.22, p[:, 1] - (y - h) - 1.5 - foam(row)(0 * p[:, 0]) * 0))(cloth(y, y - h, r0, r1, a0, a1, wave=0.45, folds=7, hem=foam(row))), SECOND) for n, a0, a1 in (("coat_l", 24 + 5 * row, 128), ("coat_b", 124, 236), ("coat_r", 232, 336 - 5 * row))]
    c = A(8.4, 25.4, 0.2)                                                                      # a shell, on the left
    for i in range(26): t = i / 25; a = 0.6 + 7.4 * t; q = 4.0 * (1 - t) ** 1.25 + 0.1; o = c + A(0.9 + 2.9 * t, 0, 0) + q * A(0, math.sin(a), math.cos(a)) * 0.72; f.wear("left_arm", ball(tuple(o), (1.7 * (1 - t) + 0.45, 1.65 * (1 - t) + 0.4, 1.65 * (1 - t) + 0.4)), METAL if i % 3 else SECOND)
    for k in range(5): f.wear("right_arm", slab((-6.4, 24.0 - 0.5 * k, -2.2 + 1.1 * k), 1.0, (-(10.8 - 0.3 * k), 27.6 - 1.7 * k, -2.0 + 2.2 * k), 0.12, (0.2, 0.3, 1), 0.22), MAIN if k % 2 else SECOND)
    shoulder(f, -1, 3, (MAIN, METAL)); shoulder(f, 1, 1, (MAIN,))
    for m in (1, -1): sleeve(f, m, 12.4, 15.4, 0.7, SECOND); bell(f, m, (6, 19.4, 0), 3.0, (6.4, 13.4, 0.4), 4.0, (MAIN, SECOND), lambda p: 0.8 * np.sin(np.arctan2(p[:, 2], p[:, 0]) * 5), 0.9, 14.2)
    collar(f, 27.6, 5.2, 8.0, MAIN, 46, hem=lambda a: 1.5 * np.sin(np.radians(a) * 3.5)); f.wear("body", (lambda p: np.maximum(np.abs(np.hypot(p[:, 0], (p[:, 2] - 0.3) / 0.8) - 7.9) * 0.75 - 0.5, np.maximum(np.abs(p[:, 1] - 27.4 - 1.5 * np.sin(np.radians(np.degrees(np.arctan2(p[:, 0], -p[:, 2] / 0.8)) * 3.5))) - 0.6, (48 - np.abs(np.degrees(np.arctan2(p[:, 0], -p[:, 2] / 0.8)))) * 0.07))), SECOND)
    for k in range(7): x = (k - 3) * 1.15; f.light("body", ball((x, 21.4 - 0.55 * (3 - abs(k - 3)) ** 1.1, -4.35), (0.5, 0.5, 0.5))); 
    return f
def weighmaster():
    """The Collapsed Crown: armour from something enormous, falling in towards the middle of your back, for ever. (The Singularity's, who used to be the Weighmaster.)"""
    f = fig(); coat(f); chest(f); belt(f, 13.0, METAL, 0.8); r = np.random.default_rng(23)
    skirts(f, 13.0, 0.8, 5.0, 8.4, 20, MAIN, wave=0.2, folds=5); f.wear("body", cloth(24.8, 12.8, 5.6, 7.6, 92, 268, wave=0.2, folds=5, deep=0.82), MAIN); f.wear("coat_b", cloth(13.4, 0.8, 7.6, 10.4, 116, 244, wave=0.4, folds=5, deep=0.86), MAIN); f.wear("coat_b", cloth(13.2, 1.2, 7.1, 9.9, 117, 243, thick=0.16, wave=0.4, folds=5, deep=0.86), LINING)
    c = A(0, 24.6, 9.0); f.wear("body", ball(tuple(c), (2.9, 2.9, 2.9)), SECOND)                                 # the hole, and its light going round
    for R, t, w in ((3.6, 0.30, (0, 0, 0)), (5.0, 0.62, (24, 20, 0)), (6.7, 0.46, (24, 20, 0)), (8.2, 0.26, (24, 20, 0))): f.light("body", lambda p, R=R, t=t, w=w: torus((0, 0, 0), R, t)(((p - c) @ rotation(w)) * A(1, 1, 1.5)) * 0.75)
    for k in range(16):                                                                                          # broken plates on their way in
        a = k * 2.4; R = 5.6 + 0.62 * k; d = A(math.cos(a), math.sin(a) * 0.96, 0.10 * math.sin(a * 2)); o = c + d * R + A(0, 0, -0.6); s = 0.5 + 0.085 * k; f.wear("body", block(tuple(o), (s * 0.9, s * 1.25, s * 0.4), tuple(r.uniform(-50, 50, 3)), 0.08), METAL if k % 3 == 0 else SECOND)
    for m in (1, -1):
        n = side(m); shoulder(f, m, 4, (SECOND, METAL), (4.4, 2.6, 4.1), 1.75, -12); sleeve(f, m, 12.4, 18.6, 1.0, SECOND); f.wear(n, minus(cone((6 * m, 18.9, 0), 3.4, (6 * m, 18.1, 0), 3.4), arm(m, 0.1, 17, 20)), METAL)
        for k in range(4): a = -0.9 + 0.6 * k; o = A(6.9 * m, 25.6, 0) + A(1.9 * math.cos(a) * m, 0.6, 2.9 * math.sin(a)); f.wear(n, slab(tuple(o), 0.95, tuple(o + A(-1.5 * m, 4.6 + 0.8 * (k % 2), 1.9)), 0.06, (m, 0, 0.3), 0.55), SECOND)
        f.light(n, lambda p, m=m: torus((0, 0, 0), 3.15, 0.2)((p - A(6 * m, 15.6, 0)))); f.wear("coat_l" if m > 0 else "coat_r", slab((5.0 * m, 13.0, -2.6), 1.9, (6.8 * m, 4.0, -3.6), 2.5, (m, 0, -0.5), 0.5), SECOND); f.light("coat_l" if m > 0 else "coat_r", slab((5.5 * m, 12.0, -3.1), 0.16, (7.05 * m, 5.0, -4.0), 0.16, (m, 0, -0.5), 0.55))
    for i in range(11): a = 58 + 24.4 * i; d = around(a, 1, 0.84); f.wear("body", slab(tuple(d * 5.0 + A(0, 23.4, 0)), 1.2, tuple(d * 6.6 + A(0, 28.0 + 1.8 * (i % 2), 0.9)), 0.08, tuple(d), 0.3), SECOND if i % 2 else METAL)
    f.wear("body", ball((0, 19.4, -4.2), (1.5, 1.5, 0.8)), SECOND); f.light("body", lambda p: torus((0, 0, 0), 1.9, 0.24)(p - A(0, 19.4, -4.5))); return f
def wordless():
    """The Coat With a Mouth: it opens down the front, and across the back, and it's hungry in both. (The Void Eater's, who used to be the Wordless.)"""
    f = fig(); coat(f); chest(f, SECOND); r = np.random.default_rng(29); bite = lambda q: 2.2 * np.abs(((q / 13) % 2) - 1) + 0.6 * np.sin(np.radians(q) * 9); skirts(f, 13.2, 0.8, 5.1, 8.8, 26, MAIN, wave=0.4, folds=6, hem=bite); skirts(f, 13.0, 1.6, 4.7, 8.2, 27, LINING, wave=0.4, folds=6, hem=bite)
    f.wear("body", cloth(25.2, 12.0, 6.0, 8.6, 60, 300, wave=0.4, folds=6, deep=0.84, hem=bite), MAIN); f.wear("body", cloth(25.0, 12.6, 5.5, 8.1, 61, 299, thick=0.16, wave=0.4, folds=6, deep=0.84, hem=bite), LINING)
    def mouth(n, c, w, h, turn, teeth, L):                                                                       # lips, two rows of teeth, and nothing behind them
        R = rotation(turn); to = lambda *v: A(*c) + A(*v) @ R.T; f.wear(n, lambda p: (lambda q: np.hypot((np.hypot(q[:, 0] / w, q[:, 1] / h) - 1) * min(w, h) * 0.92, q[:, 2]) - 0.62)((p - A(*c)) @ R) * 0.8, SECOND); f.light(n, lambda p: (lambda q: np.maximum((np.abs(np.hypot(q[:, 0] / w, q[:, 1] / h) - 0.80) - 0.12) * min(w, h), np.abs(q[:, 2] - 0.25) - 0.18))((p - A(*c)) @ R) * 0.8); f.wear(n, lambda p: (lambda q: np.maximum((np.hypot(q[:, 0] / w, q[:, 1] / h) - 0.9) * min(w, h), np.abs(q[:, 2] - 0.55) - 0.2))((p - A(*c)) @ R) * 0.8, MAIN)
        for k in range(teeth): a = 2 * math.pi * (k + 0.5) / teeth; o = to(math.cos(a) * w, math.sin(a) * h, -0.2); g = A(math.cos(a) * w, math.sin(a) * h, 0); g = g / np.linalg.norm(g); ln = min(L * (0.8 + 0.35 * (k % 2)), 0.72 * np.hypot(math.cos(a) * w, math.sin(a) * h)); e = o - (g * ln + A(0, 0, 0.35)) @ R.T; f.wear(n, cone(tuple(o), 0.46, tuple(e), 0.03), METAL)
    mouth("body", (0, 19.0, 9.0), 5.8, 6.4, (6, 180, 0), 22, 3.0); mouth("body", (0, 18.6, -4.75), 1.7, 5.2, (0, 0, 0), 18, 1.25)
    for m in (1, -1):
        n = side(m); f.wear(n, both(minus(ball((6.7 * m, 24.0, 0), (4.1, 3.0, 4.0), (0, 0, -14 * m)), ball((5.9 * m, 22.4, 0), (2.8, 2.9, 2.8))), above(21.0)), MAIN); mouth(n, (9.7 * m, 23.6, 0), 2.3, 1.7, (0, 90 * m, 0) if m < 0 else (0, -90, 0), 12, 1.1); sleeve(f, m, 12.4, 18.4, 0.9, MAIN)
        for k in range(5): a = -1.2 + 0.6 * k; o = A(6.4 * m, 26.0, 0) + A(2.2 * math.cos(a) * m, 0, 2.9 * math.sin(a)); f.wear(n, cone(tuple(o), 0.62, tuple(o + A(1.5 * math.cos(a) * m, 3.4 + 0.9 * (k % 2), 1.3 * math.sin(a))), 0.03), METAL)
        for k in range(3): o = A(6 * m, 13.6 + 1.7 * k, 0); [f.wear(n, cone(tuple(o + A(3.0 * math.cos(a) * m, 0, 3.0 * math.sin(a))), 0.42, tuple(o + A(4.5 * math.cos(a) * m, 1.0, 4.4 * math.sin(a))), 0.03), METAL) for a in (-0.9, 0.0, 0.9)]
        n2 = "coat_l" if m > 0 else "coat_r"; mouth(n2, (6.9 * m, 7.2, -2.2), 1.5, 2.6, (0, -62 * m, 8 * m), 12, 1.0)
        P = [A(2.6 * m, 13.4, 5.0), A(6.4 * m, 10.0, 9.4), A(8.6 * m, 14.4, 11.4), A(11.6 * m, 12.4, 9.2), A(12.6 * m, 16.8, 7.6)]; tube(f, "body", [tuple(v) for v in P], (1.0, 0.95, 0.8, 0.55, 0.05), SECOND, 5)
    for i in range(12): a = 56 + 22.6 * i; d = around(a, 1, 0.84); o = d * 5.6 + A(0, 24.6, 0); f.wear("body", cone(tuple(o), 0.75, tuple(o + d * 1.4 + A(0, 3.4 + 1.3 * (i % 2), 0)), 0.03), METAL)
    return f
BOX = {"byakuya": ((-17, -0.5, -10), (17, 35, 12)), "yamamoto": ((-13.5, -0.5, -10), (13.5, 33, 10.5)), "aizen": ((-14.5, 0.5, -10), (14.5, 33, 10)), "lamplighter": ((-13.5, -0.5, -10), (14.5, 38.5, 12)), "gravekeeper": ((-14.5, -0.5, -10), (14.5, 36, 18)), "kite_runner": ((-13.5, -0.5, -10), (13.5, 37, 12)), "bell_ringer": ((-15.5, -1, -12), (15.5, 40, 17)),
 "thornwright": ((-20, -0.5, -10), (20, 37, 15)), "wirewalker": ((-15, 2, -9), (15, 34, 9)), "tidewright": ((-14, -0.5, -11), (15.5, 31.5, 11)), "weighmaster": ((-18, -0.5, -10), (18, 41, 17)), "wordless": ((-15, -0.5, -11), (15, 33, 14)), "hitsugaya": ((-13, 0.5, -11), (13, 29, 11)), "ichigo": ((-13, -0.5, -10), (13, 30, 10))}
if __name__ == "__main__":
    for e in sys.argv[2:] or NAMES:
        f = globals()[e](); f.tidy = True; d = sculpt(f, paint(e, 2300 + sum(map(ord, e)))(f), *BOX[e], 0.17, 21000, 1280, sys.argv[1] + "/assets/ssbleach/", "garb_" + e); [preview(d, f"/tmp/garb_{e}_{y}.png", y, 420) for y in (24, 200)]; print("done", e, flush=True)
