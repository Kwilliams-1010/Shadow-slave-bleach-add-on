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
 "gravekeeper": (((40, 52, 42), (130, 146, 118)), ((92, 94, 90), (202, 204, 192)), ((70, 62, 44), (186, 172, 126)), ((26, 28, 24), (78, 80, 66))),
 "kite_runner": (((206, 70, 74), (255, 172, 156)), ((226, 204, 164), (255, 250, 226)), ((60, 90, 120), (166, 208, 226)), ((130, 34, 54), (222, 100, 104))),
 "bell_ringer": (((104, 66, 26), (240, 192, 110)), ((42, 26, 60), (128, 96, 160)), ((56, 104, 90), (156, 214, 184)), ((30, 16, 30), (96, 60, 86))),
 "thornwright": (((54, 38, 26), (150, 116, 80)), ((26, 70, 34), (124, 184, 86)), ((120, 14, 40), (244, 84, 112)), ((20, 34, 18), (70, 100, 48))),
 "wirewalker": (((34, 38, 46), (112, 122, 138)), ((150, 126, 10), (255, 238, 90)), ((108, 122, 130), (240, 250, 252)), ((20, 22, 28), (70, 76, 90))),
 "tidewright": (((16, 56, 92), (92, 166, 206)), ((188, 206, 214), (255, 255, 255)), ((150, 122, 104), (255, 232, 206)), ((10, 30, 58), (48, 98, 142))),
 "weighmaster": (((24, 22, 30), (92, 88, 106)), ((196, 190, 178), (255, 253, 246)), ((136, 98, 28), (255, 226, 134)), ((84, 16, 26), (178, 52, 60))),
 "wordless": (((208, 206, 198), (255, 255, 252)), ((14, 14, 18), (66, 66, 76)), ((150, 148, 142), (236, 234, 228)), ((172, 168, 160), (240, 236, 228)))})
lines = lambda s, w, o=2, k=(1, 1, 1): (lambda p, q: 1 - smooth(0.0, w, np.abs(noise3(p * A(*k), s, q + 5, o))))
specks = lambda s, lo: (lambda p, q: smooth(lo, lo + 0.2, noise3(p, s, q + 5, 1)))
none = lambda p, q: np.zeros(len(p))
SEAMS.update({"ichigo": (lines(1.9, 0.022, 3, (1.8, 0.4, 1.8)), (MAIN,), (255, 120, 120)), "byakuya": (none, (MAIN,), (255, 255, 255)), "hitsugaya": (specks(0.34, 1.35), (MAIN, SECOND), (255, 255, 255)), "yamamoto": (lines(1.6, 0.05), (SECOND,), (255, 170, 80)),
 "aizen": (lambda p, q: smooth(0.86, 0.99, np.sin(p[:, 0] * 0.9 + p[:, 1] * 0.55 + 2 * np.floor(noise3(p, 2.2, q + 5, 1) * 3))) * 0.8, (MAIN, SECOND), (255, 255, 255)), "lamplighter": (specks(0.30, 1.30), (MAIN,), (255, 244, 214)), "gravekeeper": (lines(2.4, 0.02), (SECOND,), (200, 255, 200)),
 "kite_runner": (lambda p, q: 0.7 * (1 - smooth(0.02, 0.07, np.abs(np.mod(p[:, 0] + p[:, 1], 3.6) - 1.8))) , (SECOND,), (255, 255, 255)), "bell_ringer": (lambda p, q: 0.75 * (1 - smooth(0.03, 0.10, np.abs(np.mod(p[:, 1], 2.2) - 1.1))), (MAIN,), (255, 236, 170)), "thornwright": (lines(1.7, 0.03, 2, (1, 0.4, 1)), (MAIN,), (190, 255, 150)),
 "wirewalker": (none, (MAIN,), (255, 250, 150)), "tidewright": (lambda p, q: 0.7 * (1 - smooth(0.02, 0.10, np.abs(np.sin(p[:, 1] * 1.3 + 1.2 * np.sin(p[:, 0] * 0.9) + p[:, 2] * 0.4)))), (MAIN,), (220, 250, 255)), "weighmaster": (none, (MAIN,), (255, 240, 180)), "wordless": (none, (MAIN,), (255, 255, 255))})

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
    """The One Who Stays: an oilskin that's stood in a lot of rain, a stone on each shoulder, and every key there is."""
    f = fig(); coat(f); chest(f); belt(f, 13.0, METAL, 0.9); skirts(f, 13.2, 0.8, 5.2, 8.0, 14, MAIN, wave=0.3, folds=5, hem=lambda q: 0.6 * np.sin(np.radians(q) * 11) ** 2); f.wear("body", cloth(24.8, 14.8, 5.6, 8.6, 38, 322, wave=0.25, folds=5, deep=0.82), MAIN); f.wear("body", cloth(24.6, 15.1, 5.2, 8.2, 39, 321, thick=0.16, wave=0.25, folds=5, deep=0.82), LINING)
    collar(f, 28.6, 5.6, 7.6, MAIN, 50, hem=lambda a: 1.4 * smooth(60, 160, np.abs(a)))
    def head(n, c, w, h, turn):
        def g(p, o=0.0): q = (p - A(*c)) @ rotation(turn); top = np.hypot(q[:, 0], np.maximum(q[:, 1] - (h - w), 0)) - w + o; return np.maximum.reduce([top, -q[:, 1] - h, np.abs(q[:, 2]) - 0.85 + 0.4 * (o > 0)])
        f.wear(n, minus(g, lambda p: np.maximum(g(p, 0.55), 0.45 - np.abs(((p - A(*c)) @ rotation(turn))[:, 2]))), SECOND)
        for k in range(3): f.light(n, lambda p, k=k: (lambda q: np.maximum.reduce([np.abs(q[:, 0]) - w * (0.5 - 0.1 * k), np.abs(q[:, 1] - (h * 0.35 - 0.95 * k)) - 0.16, np.abs(q[:, 2]) - 0.6]))((p - A(*c)) @ rotation(turn)))
    for m in (1, -1):
        head(side(m), (8.0 * m, 27.4, 0.8), 2.5 if m > 0 else 2.1, 4.2 if m > 0 else 3.3, (4, -16 * m, (-15 if m > 0 else -20) * m)); f.wear(side(m), both(ball((6.9 * m, 23.9, 0.3), (3.7, 1.7, 3.6), (0, 0, -10 * m)), above(22.6)), SECOND); sleeve(f, m, 12.4, 17.0, 0.9, MAIN)
        for k in range(5): a = -1.2 + 0.6 * k; tube(f, side(m), [((6.6 + 2.6 * math.cos(a)) * m, 24.6, 2.6 * math.sin(a)), ((7.2 + 2.9 * math.cos(a)) * m, 22.0, 3.0 * math.sin(a)), ((6.9 + 2.5 * math.cos(a + 0.3)) * m, 19.4 - 0.7 * (k % 3), 2.9 * math.sin(a + 0.3))], (0.34, 0.10), METAL, 3)
    head("body", (0, 27.6, 6.0), 3.0, 5.4, (-8, 0, 4)); ring(f, "coat_l", (4.6, 10.2, -4.6), 1.7, 0.24, METAL)
    for k in range(5): a = -1.2 + 0.6 * k; o = A(4.6 + 1.7 * math.sin(a), 10.2 - 1.7 * math.cos(a), -4.7); e = o + A(1.1 * math.sin(a), -2.7, -0.1); f.wear("coat_l", cone(tuple(o), 0.2, tuple(e), 0.2), METAL); f.wear("coat_l", block(tuple(e + A(0.42, 0.35, 0)), (0.42, 0.2, 0.17), r=0.04), METAL); f.wear("coat_l", block(tuple(e + A(0.34, 0.95, 0)), (0.34, 0.2, 0.17), r=0.04), METAL)
    return f
def kite_runner():
    """A Hundred Strings: whatever was light enough to go up. Six sails, four tails, and pockets full of string."""
    f = fig(); coat(f); chest(f); belt(f, 13.2, METAL, 0.7); skirts(f, 13.2, 6.2, 4.9, 8.0, 34, SECOND, wave=0.5, folds=8, hem=lambda q: 2.0 * np.abs(((q / 26) % 2) - 1)); skirts(f, 13.4, 9.0, 5.4, 7.6, 40, MAIN, wave=0.4, folds=8, hem=lambda q: 1.7 * np.abs(((q / 26 + 1) % 2) - 1))
    def sail(n, c, w, h, turn, what, other):
        R = rotation(turn); q = lambda p: (p - A(*c)) @ R; f0 = lambda p: (lambda v: np.maximum(np.maximum(np.abs(v[:, 0]) / w + np.where(v[:, 1] > 0, v[:, 1] / (h * 0.62), -v[:, 1] / h) - 1, -9) * min(w, h) * 0.7, np.abs(v[:, 2] - 0.05 * v[:, 0] ** 2) - 0.16))(q(p))
        f.wear(n, lambda p: np.maximum(f0(p), -q(p)[:, 0] * q(p)[:, 1] * 0.2), what); f.wear(n, lambda p: np.maximum(f0(p), q(p)[:, 0] * q(p)[:, 1] * 0.2), other); a = lambda *v: tuple(A(*c) + A(*v) @ R.T)
        f.wear(n, cone(a(0, h * 0.64, -0.1), 0.24, a(0, -h * 1.02, -0.1), 0.24), METAL); f.wear(n, cone(a(-w * 1.02, 0, 0.3), 0.22, a(0, 0, -0.1), 0.24), METAL); f.wear(n, cone(a(w * 1.02, 0, 0.3), 0.22, a(0, 0, -0.1), 0.24), METAL)
    for m in (1, -1):
        sail("body", (6.6 * m, 28.4, 5.2), 3.7, 6.4, (-10, -18 * m, -38 * m), MAIN, SECOND); sail("body", (10.0 * m, 21.8, 5.6), 3.1, 5.4, (-6, -24 * m, -74 * m), SECOND, METAL); sail(side(m), (8.8 * m, 24.6, -0.4), 2.3, 3.4, (0, 70 * m, -30 * m), MAIN, METAL); sleeve(f, m, 12.4, 15.8, 0.75, SECOND)
        q = curve([(1.6 * m, 13.4, 4.6), (3.4 * m, 9.6, 7.0), (2.4 * m, 5.8, 8.4), (4.4 * m, 2.0, 10.4)], 5); f.wear("coat_b", lambda p, q=q: np.min([cone(tuple(q[i]), 0.17, tuple(q[i + 1]), 0.17)(p) for i in range(len(q) - 1)], axis=0), METAL)
        for i in (4, 7, 10, 13): c = A(*q[i]); [f.wear("coat_b", slab(tuple(c), 0.18, tuple(c + A(1.35 * s, 0.35, 0)), 0.75, (0, 0.2, 1), 0.17), MAIN if i % 2 else SECOND) for s in (1, -1)]
        f.wear("body", slab((0.6 * m, 14.2, -4.15), 0.8, (3.7 * m, 23.6, -3.7), 0.8, (0, 0, 1), 0.4), SECOND if m > 0 else METAL)
    collar(f, 25.8, 5.1, 6.6, SECOND, 48); f.wear("body", both(cone((-3.6, 13.6, -4.7), 1.35, (-1.0, 13.6, -4.7), 1.35), lambda p: np.abs(p[:, 0] + 2.3) - 1.3), SECOND); [f.wear("body", both(cone((-3.8, 13.6, -4.7), 1.7, (-0.8, 13.6, -4.7), 1.7), lambda p, x=x: np.abs(p[:, 0] - x) - 0.2), METAL) for x in (-3.6, -1.0)]
    for k in range(5): f.light("body", cone((-2.3, 14.4, -5.4), 0.10, (-7 + 3.3 * k, 27 + 1.5 * (k % 2), -4.0 + 1.2 * k), 0.07)) if k in (1, 3) else None
    f.light("body", ball((0, 19.8, -4.3), (0.7, 0.7, 0.45))); return f
def bell_ringer():
    """One Note, Forever: the skirt's a bell, the shoulders are bells, and nobody who wears it has ever been late."""
    f = fig(); coat(f); chest(f, SECOND); belt(f, 13.4, METAL, 0.8)
    prof = lambda t: 5.0 + 1.9 * smooth(0, 0.35, t) + 0.5 * t + 2.5 * np.maximum(t - 0.62, 0) ** 1.4 / 0.38 ** 1.4 * 0.95
    def big(p): t = np.clip((13.6 - p[:, 1]) / 11.4, 0, 1); return np.maximum.reduce([np.abs(np.hypot(p[:, 0], p[:, 2] / 0.84) - prof(t)) * 0.75 - 0.42, p[:, 1] - 13.6, 2.2 - p[:, 1]])
    ang = lambda p: np.degrees(np.arctan2(p[:, 0], -p[:, 2])) % 360
    for n, a0, a1 in (("coat_l", 12, 126), ("coat_b", 126, 234), ("coat_r", 234, 348)):
        cut = lambda p, a0=a0, a1=a1: np.maximum(a0 - ang(p), ang(p) - a1) * np.maximum(np.hypot(p[:, 0], p[:, 2]), 1) * 0.0175; f.wear(n, both(big, cut), MAIN)
        for y, r, w in ((2.6, 9.95, 0.62), (4.6, 8.55, 0.24), (9.6, 7.15, 0.26), (10.4, 7.05, 0.20)): f.wear(n, both(lambda p, y=y, r=r, w=w: np.hypot(np.hypot(p[:, 0], p[:, 2] / 0.84) - r, p[:, 1] - y) * 0.86 - w, cut), METAL if w < 0.5 else MAIN)
        for a in np.arange(a0 + 14, a1, 25.0): d = around(a, 7.45, 0.84); f.wear(n, ball((d[0], 7.2, d[2]), (0.62, 0.62, 0.62)), METAL)
    def small(n, c, s, what=MAIN, turn=(0, 0, 0)):
        R = rotation(turn); q = lambda p: (p - A(*c)) @ R; pr = lambda t: s * (0.95 + 0.75 * smooth(0, 0.3, t) + 0.85 * np.maximum(t - 0.55, 0) ** 1.3 / 0.35)
        f.wear(n, lambda p: (lambda v: (lambda t, rr: np.maximum.reduce([rr - pr(t), -(rr - pr(t) + 0.34 * s) - 9 * (v[:, 1] > 1.5 * s), v[:, 1] - 1.9 * s, -1.9 * s - v[:, 1]]) * 0.75)(np.clip((1.9 * s - v[:, 1]) / (3.8 * s), 0, 1), np.hypot(v[:, 0], v[:, 2])))(q(p)), what)
        o = lambda *v: tuple(A(*c) + A(*v) @ R.T); f.light(n, ball(o(0, -2.0 * s, 0), (0.62 * s,) * 3)); f.wear(n, cone(o(0, -2.0 * s, 0), 0.16 * s, o(0, 1.5 * s, 0), 0.16 * s), METAL); f.wear(n, lambda p: np.hypot(np.hypot(q(p)[:, 0], q(p)[:, 1] - 2.4 * s) - 0.6 * s, q(p)[:, 2]) - 0.2 * s, METAL)
    for m in (1, -1):
        n = side(m); small(n, (7.6 * m, 24.4, 0), 1.75, MAIN, (0, 0, 14 * m)); small(n, (11.6 * m, 21.2, 1.4), 0.8, MAIN, (0, 0, 8 * m)); small(n, (10.8 * m, 20.4, -2.2), 0.66, METAL, (0, 0, 8 * m)); tube(f, n, [(7.6 * m, 28.6, 0), (10.6 * m, 27.6, 0.4), (11.6 * m, 23.4, 1.4)], (0.26, 0.22), METAL, 4); sleeve(f, m, 12.4, 17.2, 0.75, SECOND)
    for x in (-3.0, -1.5, 0, 1.5, 3.0): small("body", (x, 20.4 - 0.20 * (3 - abs(x)) ** 1.5, -4.6), 0.42)
    collar(f, 27.4, 5.0, 7.0, SECOND, 44); f.wear("body", minus(flat(torus((0, 24.0, 0), 5.5, 0.5), 0.84), ball((0, 24, -7), (3.2, 2, 4))), METAL); return f
def thornwright():
    """The House That Grew: it started as a trellis. There's a rose on it, and it isn't sorry."""
    f = fig(); coat(f); chest(f, MAIN); r = np.random.default_rng(21)
    for k in range(7): a0 = k * 0.9; pts = [(5.0 * math.sin(a0 + t * 2.2) * (1 + 0.05 * math.sin(3 * t + k)), 12.8 + 11.6 * t / 1.0, -3.9 * math.cos(a0 + t * 2.2)) for t in np.linspace(0, 1, 6)]; tube(f, "body", pts, (0.62, 0.40), MAIN if k % 3 else SECOND, 4)
    def leaf(n, o, d, L, w, what, droop=0.0):
        o, d = A(*o), unit(A(*d)); s = unit(np.cross(d, A(0, 1, 0.01))); u = np.cross(s, d)
        def g(p): q = p - o; t = q @ d / L; v = np.abs(q @ s); wide = w * np.sin(np.clip(t, 0, 1) ** 0.72 * math.pi); return np.maximum.reduce([(v - wide) * 0.75, np.abs(q @ u - 0.25 * v + droop * np.clip(t, 0, 1.2) ** 2 * L) * 0.8 - 0.2, -t * L, (t - 1) * L])
        f.wear(n, g, what)
    for row, (y, r0, L, cnt) in enumerate(((13.4, 5.2, 8.2, 10), (11.6, 5.9, 8.4, 11), (13.8, 4.8, 5.6, 9))):
        for i in range(cnt): a = 28 + 304 * (i + 0.5 * (row % 2)) / (cnt - 1 + row % 2); d = around(a, 1); leaf(bone(a), d * r0 + A(0, y, 0), d * 0.42 + A(0, -1, 0), L * r.uniform(0.88, 1.1), 1.75, SECOND if (i + row) % 4 else LINING)
    for m in (1, -1):
        n = side(m)
        for k in range(3): pts = [(6 * m + 3.0 * math.cos(t * 4.4 + k * 2.1), 12.6 + 10.8 * t, 3.0 * math.sin(t * 4.4 + k * 2.1)) for t in np.linspace(0, 1, 8)]; tube(f, n, pts, (0.48, 0.34), MAIN, 4); [f.wear(n, cone(tuple(A(*pts[q])), 0.30, tuple(A(*pts[q]) + unit(A(pts[q][0] - 6 * m, 0.7, pts[q][2])) * 1.5), 0.04), MAIN) for q in range(1, 8)]
        for k in range(6): a = -1.3 + 0.52 * k; leaf(n, (6.4 * m, 24.4 + 0.1 * k, 0), (math.cos(a) * m, 0.42, math.sin(a)), 5.4, 1.5, SECOND, 0.35)
    c = A(8.2, 26.2, -0.6)
    for ring_, (cnt, rad, up) in enumerate(((3, 0.9, 1.5), (5, 1.7, 1.0), (6, 2.5, 0.3))):
        for i in range(cnt): a = 2 * math.pi * i / cnt + ring_ * 0.6; d = A(math.cos(a), 0, math.sin(a)); f.wear("left_arm", ball(tuple(c + d * rad * 0.72 + A(0, up, 0)), (1.35, 1.15, 0.42), (0, 90 - math.degrees(a), 0)), METAL)
    f.light("left_arm", ball(tuple(c + A(0, 2.1, 0)), (0.5, 0.5, 0.5)))
    for k in range(6): a = 70 + 44 * k; d = around(a, 1, 0.84); pts = [tuple(d * 5.0 + A(0, 23.0, 0)), tuple(d * 6.2 + A(0, 26.0, 0)), tuple(d * 7.4 + A(0, 28.8 + 1.6 * math.sin(k * 2.0), 0.6))]; tube(f, "body", pts, (0.62, 0.12), MAIN, 4); leaf("body", pts[1], d * 0.8 + A(0, 0.8, 0), 3.6, 1.2, SECOND)
    belt(f, 13.4, MAIN, 0.6); f.wear("body", ball((-1.2, 13.6, -4.7), (1.1, 1.0, 0.8)), METAL); return f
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
    """The Bench: black, because it's serious; gold, because it's exact; and both pans always hang level."""
    f = fig(); coat(f); chest(f); skirts(f, 13.2, 0.6, 5.0, 8.8, 10, MAIN, wave=0.45, folds=9); belt(f, 13.2, METAL, 0.45)
    for m in (1, -1):
        n = side(m); bell(f, m, (6, 23.0, 0), 3.2, (7.0, 11.4, 0.4), 4.7, (MAIN, METAL), None, 0.8); f.wear("body", slab((2.3 * m, 12.6, -4.6), 1.05, (3.0 * m, 24.0, -3.9), 1.05, (0, 0, 1), 0.34), SECOND); f.wear("coat_l" if m > 0 else "coat_r", slab((2.3 * m, 13.0, -4.7), 1.05, (2.9 * m, 3.4, -7.0), 1.3, (0, 0.2, 1), 0.3), SECOND)
        for y, z in ((21.0, -4.5), (17.6, -4.75), (14.4, -4.9)): f.wear("body", block(((2.4 + 0.055 * (y - 13)) * m, y, z), (0.7, 0.18, 0.2), r=0.05), METAL); f.wear("body", block(((2.4 + 0.055 * (y - 13)) * m, y - 0.75, z), (0.18, 0.7, 0.2), r=0.05), METAL)
        f.wear(n, block((7.2 * m, 24.6, 0), (3.3, 0.9, 3.3), (0, 0, -3 * m), r=0.3), METAL); f.wear(n, block((7.1 * m, 23.4, 0), (3.0, 0.6, 3.0), (0, 0, -3 * m), r=0.2), MAIN)
        beam = A(12.8 * m, 26.6, 0); f.wear("body", cone((3.0 * m, 28.0, 4.8), 0.42, tuple(beam + A(0, 1.0, 3.6)), 0.34), METAL); hook = beam + A(0, 1.0, 3.6); pan = hook + A(0, -9.0, 0); f.wear("body", ball(tuple(hook), (0.7, 0.7, 0.7)), METAL)
        for k in range(3): a = k * 2.094 + 0.5; f.wear("body", cone(tuple(hook), 0.13, tuple(pan + A(2.5 * math.cos(a), 0.2, 2.5 * math.sin(a))), 0.13), METAL)
        f.wear("body", both(minus(ball(tuple(pan), (2.9, 1.5, 2.9)), ball(tuple(pan + A(0, 0.5, 0)), (2.7, 1.5, 2.7))), below(pan[1] + 0.2)), METAL); f.light("body", ball(tuple(pan + A(0, 0.1, 0)), (1.2, 1.0, 1.2)) if m > 0 else block(tuple(pan + A(0, -0.1, 0)), (0.9, 0.8, 0.9), r=0.2))
    f.wear("body", cone((0, 16.0, 4.6), 0.5, (0, 30.6, 5.0), 0.42), METAL); f.wear("body", ball((0, 31.2, 5.0), (1.0, 1.0, 1.0)), METAL); f.wear("body", cone((-3.2, 28.0, 4.8), 0.42, (3.2, 28.0, 4.8), 0.42), METAL)
    for i in range(3):
        k = 26; rr = 5.1 + 0.55 * i; f.wear("body", lambda p, i=i, rr=rr: (lambda a, h: np.maximum.reduce([np.hypot(np.hypot(p[:, 0], p[:, 2] / 0.86) - rr - 0.45 * np.cos(np.radians(a * 14)), (p[:, 1] - 24.3 - 0.75 * i) * 1.0) * 0.6 - 0.36]))(np.degrees(np.arctan2(p[:, 0], -p[:, 2])), 0), SECOND)
    return f
def wordless():
    """A Page With Nothing on It: sheets, one over another. Something was written here, and somebody thought better of it."""
    f = fig(); coat(f); chest(f); belt(f, 13.1, SECOND, 0.42); r = np.random.default_rng(12)
    def sheet(n, o, w, h, turn, what, curl=0.05, thick=0.16):
        R = rotation(turn); q = lambda p: (p - A(*o)) @ R; f.wear(n, lambda p: (lambda v: np.maximum.reduce([np.abs(v[:, 0]) - w, v[:, 1], -v[:, 1] - h, np.abs(v[:, 2] + curl * np.clip(-v[:, 1], 0, h) ** 1.9 * 0.35 - 0.03 * v[:, 0] ** 2) * 0.8 - thick]))(q(p)), what); return q
    for row, (y, rad, h, cnt) in enumerate(((13.4, 6.0, 11.4, 9), (13.6, 5.3, 8.2, 9), (13.8, 4.8, 5.2, 9))):
        for i in range(cnt):
            a = 26 + 308 * (i + 0.5 * (row == 1)) / (cnt - 1 + (row == 1)); d = around(a, rad); hh = h * r.uniform(0.86, 1.08); q = sheet(bone(a), (d[0], y, d[2]), 1.95, hh, (r.uniform(4, 11), 180 - a, r.uniform(-7, 7)), MAIN if (i + row) % 5 else LINING, 0.05)
            if (i + 2 * row) % 3 == 0: f.wear(bone(a), lambda p, q=q, hh=hh: (lambda v: np.maximum.reduce([np.abs(v[:, 0]) - 1.4, np.abs(v[:, 1] + hh * 0.62) - 0.34, np.abs(v[:, 2] + 0.05 * np.clip(-v[:, 1], 0, 99) ** 1.9 * 0.35 - 0.03 * v[:, 0] ** 2) - 0.34]))(q(p)), SECOND)
    for m in (1, -1):
        n = side(m)
        for k in range(5): sheet(n, (6.2 * m, 25.0 - 0.45 * k, -2.0 + 1.0 * k), 1.8, 5.6, (0, 0, (62 - 13 * k) * m), MAIN if k % 2 == 0 else LINING, 0.03)
        for k in range(4): a = k * 90 + 45; sheet(n, (6 * m + 2.7 * math.sin(math.radians(a)), 19.0, -2.7 * math.cos(math.radians(a))), 2.3, 7.4, (9, 180 - a, 6 * (-1) ** k), MAIN, 0.02)
        f.wear(n, minus(cone((6 * m, 18.7, 0), 3.05, (6 * m, 18.1, 0), 3.05), arm(m, 0.1, 17, 20)), SECOND)
    for i in range(15): a = 50 + 260 * i / 14; d = around(a, 5.3, 0.84); sheet("body", (d[0] * 1.35, 27.8 + 1.6 * math.sin(i * 2.1), d[2] * 1.35), 1.3, 5.4, (-14, 180 - a, r.uniform(-12, 12)), MAIN if i % 3 else LINING, 0.0)
    for y, w in ((21.8, 2.8), (19.8, 1.9), (17.8, 2.4)): f.wear("body", block((0.3 * (y - 19.8), y, -4.25), (w, 0.5, 0.35), r=0.08), SECOND)
    f.light("body", block((0, 15.6, -4.3), (0.9, 0.9, 0.3), r=0.1)); return f
BOX = {"byakuya": ((-17, -0.5, -10), (17, 35, 12)), "yamamoto": ((-13.5, -0.5, -10), (13.5, 33, 10.5)), "aizen": ((-14.5, 0.5, -10), (14.5, 33, 10)), "lamplighter": ((-13.5, -0.5, -10), (14.5, 38.5, 12)), "gravekeeper": ((-13.5, -0.5, -10), (13.5, 34, 10)), "kite_runner": ((-17, 0.5, -10), (17, 36, 12)), "bell_ringer": ((-14.5, 0.5, -10), (14.5, 31, 10)),
 "thornwright": ((-13.5, 0.5, -10.5), (13.5, 32, 10.5)), "wirewalker": ((-15, 2, -9), (15, 34, 9)), "tidewright": ((-14, -0.5, -11), (15.5, 31.5, 11)), "weighmaster": ((-17, -0.5, -10), (17, 33, 10)), "wordless": ((-14.5, 0.5, -11), (14.5, 31, 11)), "hitsugaya": ((-13, 0.5, -11), (13, 29, 11)), "ichigo": ((-13, -0.5, -10), (13, 30, 10))}
if __name__ == "__main__":
    for e in sys.argv[2:] or NAMES:
        f = globals()[e](); f.tidy = True; d = sculpt(f, paint(e, 2300 + sum(map(ord, e)))(f), *BOX[e], 0.17, 21000, 1280, sys.argv[1] + "/assets/ssbleach/", "garb_" + e); [preview(d, f"/tmp/garb_{e}_{y}.png", y, 420) for y in (24, 200)]; print("done", e, flush=True)
