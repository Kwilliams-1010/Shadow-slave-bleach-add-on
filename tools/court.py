"""The Court of Zero: the soldiers who guard it, the one who keeps the count, and what it's built from. All original designs."""
import json, math, os, sys
import numpy as np, cv2
from sculpt import A, Figure, ball, cone, sheet, noise3, smooth, mix, unit, bone_paint, build as sculpt, preview
from folk import both, minus, above, below, flat, pleats
from world import hills, lit, paint, save, entry

BONE, CLOTH, BRASS, DARK, STEEL = 0, 1, 2, 3, 4
TEAL, TEAL_LIGHT, GOLD = (18, 58, 66), (54, 118, 122), (255, 206, 112)
def torus(c, R, r, squash=(1, 1)):
    """An upright ring, facing front."""
    c = A(*c)
    def f(p): q = p - c; return np.hypot(np.hypot(q[:, 0] / squash[0], q[:, 1] / squash[1]) - R, q[:, 2]) - r
    return f
def spin(f, c, turn):
    """A shape turned about a point, by degrees about x, y, z."""
    from sculpt import rotation
    c, R = A(*c), rotation(turn); return lambda p: f((p - c) @ R + c)
class Dressed(Figure):
    """A figure whose hard parts each know what they're made of."""
    def __init__(self, blend): super().__init__(blend); self.of = []; self.rig = []; self.tidy = True
    def wear(self, bone, f, what): self.horn(bone, f); self.of.append((f, what))
    def stuff(self, p):
        out, best = np.zeros(len(p), int), np.full(len(p), 1e9)
        for f, w in self.of: d = f(p); m = d < best; best[m] = d[m]; out[m] = w
        return out
def colours(f, p, n, kind, seed, skin, veins):
    """Bone, cloth, brass and steel, each with its own grain."""
    s = f.stuff(p); c = np.broadcast_to(A(*skin), p.shape) * (1 + 0.10 * noise3(p, 2.2, seed + 1) - 0.10 * n[:, 1])[:, None]; v = np.abs(noise3(p, 4, seed + 2, 2)); c = mix(c, veins, 0.35 * (1 - smooth(0, 0.10, v)))
    b = bone_paint(p, seed + 3) * A(1.0, 0.995, 0.97); weave = noise3(p * A(1, 0.2, 1), 2.2, seed + 4, 3); cl = mix(np.broadcast_to(A(*TEAL), p.shape), TEAL_LIGHT, np.clip(0.26 + 0.20 * n[:, 1] + 0.17 * weave - 0.12 * n[:, 2], 0, 1))
    shine_ = np.clip(0.5 + 0.5 * n[:, 1] + 0.14 * noise3(p, 1.4, seed + 5), 0, 1); br = mix(np.broadcast_to(A(104, 66, 28), p.shape), (244, 204, 122), shine_); st = mix(np.broadcast_to(A(92, 104, 112), p.shape), (232, 240, 242), np.clip(0.45 + 0.35 * n[:, 1] + 0.1 * noise3(p * A(1, .15, 1), 1, seed + 6), 0, 1)); dk = np.broadcast_to(A(30, 32, 40), p.shape) * (1 + 0.25 * n[:, 1])[:, None]
    for k, q in ((BONE, b), (CLOTH, cl), (BRASS, br), (DARK, dk), (STEEL, st)): m = (kind == 1) & (s == k); c[m] = q[m]
    return c, s

def soldier():
    f = Dressed(0.45); B = f.bone; root = B("root", None, (0, 17, 0)); chest = B("chest", root, (0, 20.5, 0)); head = B("head", chest, (0, 29.4, 0)); back = B("coat", root, (0, 18, 1.6))
    f.flesh(root, ball((0, 17.4, 0), (3.1, 2.4, 2.3))); f.flesh(chest, cone((0, 18, 0), 2.1, (0, 22, 0), 2.6)); f.flesh(chest, ball((0, 25.6, 0.1), (4.6, 3.6, 2.7))); f.flesh(chest, cone((0, 28, 0.2), 1.5, (0, 30.4, 0), 1.2)); f.flesh(head, ball((0, 32, -0.1), (2.3, 2.9, 2.6))); f.flesh(head, ball((0, 30.4, -1.1), (1.5, 1.2, 1.5)))
    # the breastplate is an hourglass: wide, narrow, wide
    plate = lambda p: np.maximum(np.maximum(flat(ball((0, 25.9, 0), (5.1, 3.7, 4.0)), 0.8)(p), -flat(ball((0, 25.9, 0), (4.5, 3.4, 3.4)), 0.8)(p)), np.abs(p[:, 0]) - 0.36 * np.abs(p[:, 1] - 22.8) - 1.1); f.wear(chest, plate, BONE)
    f.wear(chest, cone((0, 23.2, -2.6), 0.75, (0, 21.4, -2.5), 0.5), BRASS); f.wear(chest, ball((0, 23.4, -2.95), (0.95, 0.95, 0.6)), BRASS); f.light(chest, ball((0, 23.4, -3.42), (0.52, 0.52, 0.3)))
    belt = flat(cone((0, 18.9, 0), 3.35, (0, 17.1, 0), 3.55), 0.82); f.wear(root, both(both(belt, above(17.2)), below(18.8)), BRASS)
    # helmet: a smooth bowl drawn up into one tall fin, broken off below the eyes
    helm = minus(both(ball((0, 32.4, 0.1), (2.95, 3.5, 3.3)), lambda p: 30.9 + 0.28 * np.abs(p[:, 0]) + 0.35 * np.sin(2.1 * p[:, 0] + 1) * (p[:, 2] < 0) - p[:, 1] - 0.25 * (p[:, 2] > 0) * p[:, 2]), ball((0, 32.2, 0.1), (2.35, 2.9, 2.7))); f.wear(head, helm, BONE)
    fin = [(0, 35.2, -2.4), (0, 41.2, 0.6), (0, 38.4, 3.6), (0, 32.6, 3.6)]; f.wear(head, sheet(fin, 0.30), BONE); f.wear(head, cone((0, 35.4, -2.6), 0.42, (0, 41.6, 0.6), 0.16), BRASS); f.wear(head, cone((0, 41.4, 0.6), 0.2, (0, 38.2, 3.9), 0.2), BRASS)
    for m in (1, -1): f.cut(ball((1.15 * m, 32.0, -3.2), (0.98, 0.30, 1.3), (0, 0, 10 * m)), "horn"); f.light(head, ball((1.1 * m, 32.0, -2.5), (0.72, 0.24, 0.35), (0, 0, 10 * m)))
    for s, m in (("right", 1), ("left", -1)):
        M = lambda x, y, z: (x * m, y, z); ua, fa, hd = B(s + "_arm", chest, M(5.0, 27.2, 0)), B(s + "_fore", s + "_arm", M(6.2, 21.4, 0.5)), B(s + "_hand", s + "_fore", M(6.6, 15.8, -0.6))
        f.flesh(ua, ball(M(5.0, 27.0, 0), (1.7, 1.7, 1.6))); f.flesh(ua, cone(M(5.1, 26.8, 0), 1.35, M(6.2, 21.4, 0.5), 1.05)); f.flesh(fa, cone(M(6.2, 21.4, 0.5), 1.1, M(6.6, 16, -0.5), 0.78)); f.flesh(hd, ball(M(6.65, 14.9, -0.8), (0.72, 1.05, 0.9)))
        for i in range(4): f.flesh(hd, cone(M(6.9, 14.6, -1.5 + i * 0.45), 0.3, M(6.1, 13.9, -1.75 + i * 0.45), 0.24))
        f.wear(fa, minus(cone(M(6.25, 20.6, 0.35), 1.62, M(6.6, 16.6, -0.4), 1.12), above(21.2)), BONE); f.wear(fa, both(both(cone(M(6.25, 20.8, 0.4), 1.8, M(6.3, 19.8, 0.3), 1.75), above(20)), below(20.7)), BRASS)
        if m == 1:                                                                          # one heavy shoulder, three plates deep
            for k in range(3): f.wear(ua, minus(both(ball(M(5.7 + 0.45 * k, 27.4 - 1.35 * k, 0), (2.75 - 0.12 * k, 2.2, 2.7 - 0.1 * k), (0, 0, -24)), above(26.7 - 1.5 * k)), ball(M(5.55 + 0.45 * k, 27.1 - 1.35 * k, 0), (2.05 - 0.12 * k, 1.55, 2.05 - 0.1 * k), (0, 0, -24))), BONE)
            f.wear(ua, cone(M(6.6, 29.3, 0), 0.55, M(9.4, 32.2, 0.7), 0.08), BRASS)
        else: f.wear(ua, cone(M(5.1, 27.3, 0), 1.95, M(5.9, 23.4, 0.3), 1.55), CLOTH)
        th, sh, ft = B(s + "_thigh", root, M(1.9, 17, 0)), B(s + "_shin", s + "_thigh", M(2.4, 9.2, -0.5)), B(s + "_foot", s + "_shin", M(2.5, 1.9, 0.6))
        f.flesh(th, cone(M(1.8, 17, 0), 2.0, M(2.4, 9.2, -0.5), 1.35)); f.flesh(sh, cone(M(2.4, 9.2, -0.5), 1.25, M(2.5, 2, 0.6), 0.85)); f.flesh(ft, ball(M(2.6, 1.1, -0.9), (1.05, 0.95, 2.2)))
        f.wear(sh, both(cone(M(2.4, 9.6, -0.6), 1.72, M(2.5, 2.4, 0.4), 1.22), below(9.6)), BONE); f.wear(sh, ball(M(2.42, 9.7, -1.5), (1.15, 1.35, 0.8)), BRASS); f.wear(ft, both(ball(M(2.6, 1.1, -1.0), (1.35, 1.25, 2.6)), above(0.05)), DARK)
        tail = both(flat(cone(M(2.4, 18.2, 1.0), 2.4, M(3.6, 3.6, 3.6), 3.5), 0.55), above(4.2 + 0.0)); tail = pleats(tail, (2.8 * m, 2.6), 0.22, 7, 16, m); hollow = flat(cone(M(2.2, 18.2, 0.7), 1.9, M(3.3, 2.6, 3.0), 3.1), 0.55); tail = minus(minus(tail, hollow), lambda p: p[:, 2] - 0.4 - 0.10 * (18 - p[:, 1])); f.wear(back, tail, CLOTH)
    # the glaive, held upright: a long curved blade, and two cones tip to tip under it
    x, z = 6.55, -1.45; f.wear("right_hand", cone((x, -0.4, z), 0.36, (x, 35, z), 0.33), DARK); f.wear("right_hand", cone((x, 35.0, z), 1.25, (x, 37.0, z), 0.22), BRASS); f.wear("right_hand", cone((x, 37.0, z), 0.22, (x, 39.0, z), 1.25), BRASS); f.wear("right_hand", cone((x, -0.4, z), 0.55, (x, -1.6, z), 0.1), BRASS)
    f.wear("right_hand", sheet([(x, 39, z - 0.7), (x, 39, z + 0.8), (x, 45, z + 0.6), (x, 50, z - 0.6), (x, 53.4, z - 3.2), (x, 49.5, z - 2.9), (x, 44, z - 2.0)], 0.16), STEEL)
    for k in (0, 1): f.wear("right_hand", cone((x, 13 + 14 * k, z), 0.52, (x, 14.4 + 14 * k, z), 0.52), BRASS)
    def paints(p, n, kind, edge):
        c, s = colours(f, p, n, kind, 401, (92, 100, 108), (52, 72, 84)); suit = (kind == 0) & (p[:, 1] < 28.6) & ~((p[:, 1] < 16.4) & (np.abs(p[:, 0]) > 5.6)); c[suit] = A(34, 38, 48) * (1 + 0.16 * noise3(p[suit] * A(1, 0.3, 1), 1.6, 410) + 0.22 * n[suit, 1])[:, None]
        hem = (kind == 1) & (s == CLOTH) & (p[:, 1] < 6.0) & (p[:, 1] > 5.1); c[hem] = A(214, 170, 92); hb = (kind == 1) & (s == BONE) & (p[:, 1] > 30) & (np.abs(p[:, 0]) < 0.0 + 3) & (p[:, 2] < 0)
        for k in range(5): m = hb & (np.abs(p[:, 0] - (k - 2) * 0.42 - (0 if k < 4 else 0)) < 0.09) & (p[:, 1] > 33.6) & (p[:, 1] < 34.9); c[m] = (34, 92, 98)                             # tally marks on the brow
        g = np.zeros_like(c); g[kind == 2] = GOLD; c[kind == 2] = (255, 236, 184); return c, g
    return f, paints, (-10, -2.4, -7), (13, 54.4, 9), 0.30, 9000, 2048

def kazoe():
    f = Dressed(0.7); B = f.bone; root = B("root", None, (0, 30, 0)); sk = B("skirt", root, (0, 30, 0.5)); sk2 = B("skirt2", sk, (0, 18, 1.5)); sk3 = B("skirt3", sk2, (0, 9, 3)); chest = B("chest", root, (0, 33, 0)); head = B("head", chest, (0, 50, -0.6)); halo = B("halo", chest, (0, 50, 6))
    f.flesh(chest, cone((0, 30, 0), 2.6, (0, 38, 0.2), 3.0)); f.flesh(chest, ball((0, 43, 0.2), (5.6, 5.2, 3.4))); f.flesh(chest, cone((0, 47, 0.2), 1.9, (0, 51, -0.6), 1.35)); f.flesh(head, ball((0, 53.4, -0.9), (2.5, 3.4, 2.7)))
    for i in range(5):                                                                       # ribs worn on the outside
        for m in (1, -1): y = 45.4 - i * 2.15; f.wear(chest, cone((0.5 * m, y - 0.5, -3.5 + 0.12 * i), 0.55, ((5.4 - 0.55 * i) * m, y + 0.9, -1.5), 0.42), BONE); f.wear(chest, cone(((5.4 - 0.55 * i) * m, y + 0.9, -1.5), 0.42, ((5.2 - 0.55 * i) * m, y + 1.3, 0.6), 0.36), BONE)
    f.wear(chest, cone((0, 46.6, -3.3), 0.7, (0, 36.4, -3.0), 0.45), BRASS)
    # the face: a tall smooth oval with no mouth, split down the middle
    f.wear(head, minus(ball((0, 53.6, -1.5), (3.3, 5.2, 3.2)), both(ball((0, 53.0, 1.2), (2.7, 4.4, 3.0)), lambda p: -p[:, 2] - 0.2)), BONE); f.cut(cone((0, 60, -5.4), 0.16, (0, 47.4, -5.2), 0.16), "horn")
    for m in (1, -1): f.cut(ball((1.5 * m, 54.0, -4.6), (0.95, 0.24, 1.5), (0, 0, -14 * m)), "horn"); f.light(head, ball((1.45 * m, 54.0, -3.7), (0.7, 0.2, 0.5), (0, 0, -14 * m)))
    f.light(head, ball((0, 56.8, -4.42), (0.34, 0.62, 0.34)))
    for k in range(5): a = (k - 2) * 0.42; f.wear(head, cone((2.4 * math.sin(a), 57.4 + 0.6 * math.cos(a), -0.6), 0.55, (6.0 * math.sin(a), 58.4 + 6.2 * math.cos(a), 1.6), 0.08), BRASS)
    # the count: ten beads on a great ring behind the head
    f.wear(halo, torus((0, 50, 6), 13.4, 0.46), BRASS); f.wear(halo, torus((0, 50, 6), 10.6, 0.26), BRASS); f.wear(halo, cone((0, 44, 2.6), 0.8, (0, 46, 6), 0.6), BRASS)
    for k in range(10):
        a = math.radians(90 - k * 36); c, s = math.cos(a), math.sin(a); f.wear(halo, cone((10.6 * c, 50 + 10.6 * s, 6), 0.3, (17.2 * c, 50 + 17.2 * s, 6), 0.1), BRASS); b = B(f"bead{k}", halo, (13.4 * c, 50 + 13.4 * s, 6)); f.light(b, ball((13.4 * c, 50 + 13.4 * s, 6), 1.28))
    # robes, falling to a point that never touches the floor
    skirt = pleats(flat(cone((0, 31, 0), 3.3, (0, 11, 2), 8.6), 0.8), (0, 1), 0.34, 11, 30, 3); inner = pleats(flat(cone((0, 31, 0), 2.7, (0, 10, 2), 7.9), 0.8), (0, 1), 0.34, 11, 30, 3); hem = lambda p: 10.6 + 3.4 * np.sin(5.5 * np.arctan2(p[:, 2] - 1.5, p[:, 0])) ** 2 - p[:, 1]
    shell = minus(both(both(skirt, below(31.4)), hem), inner); f.horn(None, shell); f.of.append((shell, CLOTH)); f.rig += [(sk, both(shell, above(20))), (sk2, both(shell, below(20)))]
    under = pleats(cone((0, 27, 0.6), 2.6, (0, 13, 2), 5.6), (0, 1.4), 0.3, 8, 26, 1); f.horn(None, under); f.of.append((under, DARK)); f.rig += [(sk, both(under, above(19))), (sk2, both(under, below(19)))]
    for k in range(9): a = k / 9 * 2 * math.pi; f.wear(sk2, cone((4.0 * math.cos(a), 12, 2 + 3.4 * math.sin(a)), 1.5, (2.6 * math.cos(a), 7.4, 3 + 2.2 * math.sin(a)), 0.9), DARK); f.wear(sk3, cone((2.6 * math.cos(a), 7.6, 3 + 2.2 * math.sin(a)), 0.95, (0.9 * math.cos(a + .4), 0.6 + 1.6 * (k % 3), 4.4 + 0.8 * math.sin(a)), 0.08), DARK)
    sash = flat(cone((0, 32.8, 0), 3.55, (0, 30, 0), 3.8), 0.86); f.wear(root, both(both(sash, above(30.2)), below(32.6)), BRASS)
    for m in (1, -1): f.wear(sk, both(flat(cone((1.5 * m, 31, -2.6), 1.1, (2.4 * m, 15, -7.4), 1.7), 1.0), lambda p, m=m: np.abs(p[:, 2] + 2.9 + 0.29 * (31 - p[:, 1])) - 0.28), BONE)
    for s, m in (("right", 1), ("left", -1)):
        M = lambda x, y, z: (x * m, y, z)
        # upper arms: long, with a needle for a sword in each hand
        ua, fa, hd = B(s + "_arm", chest, M(6.0, 45.6, 0.2)), B(s + "_fore", s + "_arm", M(12.2, 40.6, 1.2)), B(s + "_hand", s + "_fore", M(16.4, 33.6, -2.6))
        f.flesh(ua, ball(M(6.0, 45.4, 0.2), (2.1, 2.1, 2.0))); f.flesh(ua, cone(M(6.2, 45.2, 0.2), 1.45, M(12.2, 40.6, 1.2), 1.0)); f.flesh(fa, cone(M(12.2, 40.6, 1.2), 1.05, M(16.4, 33.6, -2.6), 0.7)); f.flesh(hd, ball(M(16.6, 32.8, -3.0), (0.8, 1.1, 1.0)))
        for i in range(4): f.flesh(hd, cone(M(16.9, 32.6, -3.8 + i * 0.5), 0.34, M(15.9, 31.6, -4.0 + i * 0.5), 0.26))
        f.wear(ua, minus(both(ball(M(7.2, 46.2, 0.2), (3.4, 2.5, 3.1), (0, 0, -26 * m)), above(44.6)), ball(M(7.0, 45.6, 0.2), (2.55, 1.75, 2.3), (0, 0, -26 * m))), BONE); f.wear(ua, cone(M(8.8, 47.6, 0.2), 0.7, M(13.4, 52.6, 1.4), 0.08), BRASS); f.wear(fa, cone(M(12.6, 40.2, 0.9), 1.5, M(15.8, 34.8, -2.0), 0.98), BONE)
        sleeve = both(minus(cone(M(8.0, 44.2, 0.4), 1.75, M(12.2, 38.6, 1.8), 3.3), cone(M(9.4, 42.6, 0.7), 1.1, M(13.2, 36.2, 2.0), 2.9)), above(37.4)); f.wear(ua, sleeve, CLOTH)
        w = unit(A(0.10 * m, -0.34, -0.93)); g = A(16.5 * m, 32.4, -3.3); at = lambda k, g=g, w=w: tuple(g + w * k); f.wear(hd, cone(at(-3.6), 0.36, at(2.2), 0.42), DARK); f.wear(hd, cone(at(2.2), 1.15, at(3.2), 0.4), BRASS); f.wear(hd, cone(at(3.0), 0.62, at(27), 0.06), STEEL); f.wear(hd, cone(at(-3.6), 0.62, at(-4.9), 0.12), BRASS)
        # lower arms: folded in front, holding the glass
        la, lf = B(s + "_low", chest, M(4.6, 38.6, -0.6)), B(s + "_lowfore", s + "_low", M(8.2, 33.0, -3.4)); f.flesh(la, cone(M(4.4, 38.8, -0.6), 1.25, M(8.2, 33, -3.4), 0.85)); f.flesh(lf, cone(M(8.2, 33, -3.4), 0.85, M(3.4, 33.6, -9.6), 0.6)); f.flesh(lf, ball(M(3.0, 33.7, -10.0), (0.8, 0.9, 0.9))); f.wear(lf, cone(M(7.6, 33.1, -4.2), 1.15, M(4.6, 33.5, -8.0), 0.85), BONE)
        for i in range(3): f.flesh(lf, cone(M(2.8, 33.0 + i * 0.6, -10.2), 0.3, M(1.7, 33.1 + i * 0.6, -10.9), 0.22))
    gl = B("glass", chest, (0, 33.8, -10.4)); f.light(gl, cone((0, 36.9, -10.4), 1.75, (0, 33.9, -10.4), 0.24)); f.light(gl, cone((0, 33.7, -10.4), 0.24, (0, 30.7, -10.4), 1.75))
    for y in (38.8, 28.8): f.wear(gl, both(cone((0, y - 0.5, -10.4), 2.5, (0, y + 0.5, -10.4), 2.5), lambda p, y=y: np.abs(p[:, 1] - y) - 0.4), BRASS)
    for k in range(3): a = k / 3 * 2 * math.pi + 0.5; f.wear(gl, cone((2.15 * math.cos(a), 28.8, -10.4 + 2.15 * math.sin(a)), 0.2, (2.15 * math.cos(a), 38.8, -10.4 + 2.15 * math.sin(a)), 0.2), BRASS)
    def paints(p, n, kind, edge):
        c, s = colours(f, p, n, kind, 501, (70, 82, 94), (40, 58, 72)); ax = np.abs(p[:, 0]); cl = (kind == 1) & (s == CLOTH); a = np.arctan2(p[:, 2] - 1.5, p[:, 0]); low = p[:, 1] - (10.6 + 3.4 * np.sin(5.5 * a) ** 2); band = cl & (p[:, 1] < 31) & (ax < 11) & ((np.abs(low - 1.3) < 0.36) | (np.abs(low - 2.5) < 0.14)); c[band] = A(222, 178, 98)
        fold = cl & (p[:, 1] < 26) & (low > 3.6) & (low < 8.6); u = (a / (2 * math.pi) * 50) % 5; tal = fold & (np.abs((u + 0.5) % 1 - 0.5) < 0.09) & (u < 4.4) ; c[tal] = mix(c[tal], (206, 164, 90), 0.85)         # tallies, round and round the hem
        face = (kind == 1) & (s == BONE) & (p[:, 2] < -2.5) & (p[:, 1] > 48) & (ax < 3.4); line = np.exp(-((ax - 1.5) / 0.13) ** 2) * (p[:, 1] < 53.4) * (p[:, 1] > 49.6); c = mix(c, (190, 146, 70), np.clip(line, 0, 1) * face * 0.9); c = mix(c, (40, 100, 108), np.exp(-((np.hypot(p[:, 0] / 0.8, (p[:, 1] - 56.8) / 1.25) - 1) / 0.16) ** 2) * face * 0.9)
        strip = (kind == 1) & (s == BONE) & (p[:, 1] < 30) & (p[:, 2] < -2) & (ax < 5); r = (p[:, 1] * 0.5) % 1; c[strip & (r < 0.16)] = (58, 120, 124)
        g = np.zeros_like(c); g[kind == 2] = GOLD; c[kind == 2] = (255, 236, 184); return c, g
    return f, paints, (-20, -1, -32), (20, 70, 11), 0.40, 16000, 2048

def needle():
    """What Kazoe throws."""
    f = Figure(0.3); f.bone("root", None, (0, 0, 0)); f.flesh("root", ball((0, 0, 6), 0.2)); f.horn("root", cone((0, 0, -14), 0.05, (0, 0, 6), 0.85)); f.horn("root", cone((0, 0, 6), 1.5, (0, 0, 7.4), 0.4)); f.horn("root", cone((0, 0, 7), 0.42, (0, 0, 13), 0.3)); f.horn("root", ball((0, 0, 13.4), 0.7))
    def paints(p, n, kind, edge): t = np.clip(0.55 + 0.4 * n[:, 1], 0, 1); c = mix(np.broadcast_to(A(132, 88, 38), p.shape), (255, 224, 150), t); s = p[:, 2] < 5.6; c[s] = mix(np.broadcast_to(A(120, 132, 138), p.shape), (244, 250, 250), t)[s]; return c, np.zeros_like(c)
    return f, paints, (-2.4, -2.4, -15), (2.4, 2.4, 15), 0.22, 900, 512

# ---- what it's built from
N = 256
def up(img): return cv2.resize(img.astype(np.float32), (N, N), interpolation=cv2.INTER_CUBIC)
def line(d, w): return np.exp(-(d / w) ** 2)
def brass(t): return paint((112, 72, 32), (250, 212, 134), t)
def textures(out):
    y, x = (np.mgrid[0:N, 0:N] + 0.5) / N; H = lambda s, c, a=1.0, o=4: hills(s, c, a, o, N); r = np.random.default_rng(3); fine = r.normal(0, 1, (N, N))
    soft = 0.5 * H(301, 1.3) + 0.2 * H(302, 4, 1, 3); vein = line(H(303, 1.1, 1.4, 3) + 0.35 * H(304, 3, 1, 2), 0.05) * np.clip(0.6 + 0.6 * H(305, 1.2, 1, 2), 0, 1); vein2 = line(H(306, 2.0, 0.8, 3), 0.035) * np.clip(H(307, 1.4, 1, 2), 0, 1)
    marble = paint((214, 208, 194), (250, 247, 240), 0.62 + 0.24 * soft); marble = marble * (1 - 0.0 * vein)[..., None] + (np.array((84, 132, 134)) - marble) * (0.38 * vein + 0.24 * vein2)[..., None]; marble = marble * (1 + 0.004 * fine)[..., None]
    ex, ey = np.minimum(x, 1 - x), np.minimum(y, 1 - y); e = np.minimum(ex, ey); edge = line(e, 0.010); bev = np.where(y < x, 1, -1) * np.where(y < 1 - x, 1, -1); save(out + "court_marble.png", marble * (1 - 0.30 * edge + 0.05 * line(e - 0.022, 0.010))[..., None])
    save(out + "court_column.png", 0) if False else None
    slate = paint((22, 58, 66), (52, 104, 110), 0.45 + 0.30 * soft); slate += (np.array((150, 190, 186)) - slate) * (0.20 * vein)[..., None]; save(out + "court_slate.png", slate * (1 - 0.35 * edge + 0.08 * line(e - 0.022, 0.010))[..., None])
    # floor: dark tiles, and a brass hourglass set into every one
    u, v = np.abs(x - 0.5), np.abs(y - 0.5); glass = np.abs(u - (0.05 + 0.62 * np.maximum(0, v - 0.02))) * 0.85; glass = np.where(v < 0.27, glass, 9); cap = np.where(u < 0.235, np.abs(v - 0.27), 9); rim = np.abs(np.maximum(u, v) - 0.43); dia = np.abs(np.hypot(np.minimum(x, 1 - x), np.minimum(y, 1 - y)) - 0.16); lay = np.clip(np.maximum.reduce([line(glass, 0.010), line(cap, 0.012), line(rim, 0.008), line(dia, 0.008)]) * 1.4, 0, 1)
    tile = slate * 0.92 + (brass(0.62 + 0.12 * H(311, 3) + 0.2 * (x - y)) - slate * 0.92) * lay[..., None]; save(out + "court_tile.png", tile * (1 - 0.4 * edge - 0.10 * line(np.minimum.reduce([glass, cap, rim]) - 0.018, 0.010))[..., None])
    pale = marble * 0.97 + (brass(0.6 + 0.12 * H(312, 3)) - marble * 0.97) * np.clip(np.maximum(line(rim, 0.008), line(dia, 0.008)) * 1.4, 0, 1)[..., None]; save(out + "court_floor.png", pale * (1 - 0.3 * edge)[..., None])
    # the frieze: tallies, four strokes and one across them
    m = marble * 0.98; tal = np.zeros((N, N)); q = np.random.default_rng(8)
    for k in range(4): cx = 0.24 + 0.155 * k; tal = np.maximum(tal, line(np.abs(x - cx - 0.012 * np.sin(6 * y + k)), 0.014) * (y > 0.27 + 0.02 * q.random()) * (y < 0.73 - 0.02 * q.random()))
    t = (x - 0.14) / 0.70; tal = np.maximum(tal, line(np.abs(y - (0.66 - 0.32 * t)), 0.015) * (t > 0) * (t < 1)); cut = np.clip(tal * 1.3, 0, 1); band = np.maximum(line(np.abs(y - 0.10), 0.022), line(np.abs(y - 0.90), 0.022)); m = m + (brass(0.55 + 0.3 * np.roll(cut, 2, 0) + 0.1 * H(313, 3)) - m) * np.clip(np.maximum(cut, band * 1.4), 0, 1)[..., None]; save(out + "court_frieze.png", m * (1 - 0.30 * np.clip(np.roll(cut, 3, 0) - cut, 0, 1) - 0.25 * line(np.abs(y - 0.135), 0.012))[..., None])
    brush = 0.10 * H(321, 1.5, 9, 4); b = brass(0.55 + 1.2 * brush + 0.16 * (1 - y)); save(out + "court_brass.png", b * (1 - 0.42 * edge + 0.22 * line(e - 0.028, 0.012))[..., None])
    # sand behind glass, lit from inside
    glow = 0.70 + 0.10 * H(331, 3) + 0.05 * fine; lamp = paint((224, 160, 74), (255, 238, 186), glow - 0.35 * np.clip((0.12 - e) / 0.12, 0, 1)); fr = e < 0.075; lamp[fr] = (b * (1 - 0.4 * edge)[..., None])[fr]; save(out + "court_light.png", lamp)
    # the seal: a great hourglass, one block of it at a time would be lost, so each block carries its own
    s = slate * 0.8; ring_ = np.abs(np.hypot(x - 0.5, y - 0.5) - 0.38); lay = np.clip(1.5 * np.maximum.reduce([line(glass, 0.016), line(cap, 0.016), line(ring_, 0.014), line(e - 0.045, 0.012)]), 0, 1); s = s + (brass(0.75 + 0.15 * H(341, 3)) - s) * lay[..., None]; sand = (v < 0.25) & (u < 0.04 + 0.6 * np.maximum(0, v - 0.02)) & ((y < 0.40) | (y > 0.64)); s[sand] = paint((236, 170, 82), (255, 236, 180), 0.6 + 0.3 * H(342, 5) )[sand]; save(out + "court_seal.png", s * (1 - 0.4 * edge)[..., None])
    # falling sand: 16 frames, scrolling once round without a seam
    st = 0.5 * hills(351, 6, 0.12, 3, 128) + 0.4 * hills(352, 14, 0.10, 2, 128); gr = cv2.GaussianBlur(np.tile(np.random.default_rng(5).normal(0, 1, (128, 128)), (3, 3)), (0, 0), sigmaX=0.6, sigmaY=2.2)[128:256, 128:256]; gr /= gr.std(); fr = []
    for k in range(16):
        h = np.roll(st + 0.45 * gr, k * 8, 0); rgb = paint((206, 142, 48), (255, 232, 160), 0.58 + 0.24 * h); al = np.clip(0.74 + 0.16 * h, 0.35, 0.97); fr.append(np.dstack([rgb[..., ::-1], al * 255]))
    cv2.imwrite(out + "falling_sand.png", np.clip(np.vstack(fr), 0, 255).astype(np.uint8)); json.dump({"animation": {"frametime": 1}}, open(out + "falling_sand.png.mcmeta", "w"))
    # round columns: marble cut into flutes, four blocks tall and a quarter turn wide
    n = 512; Y, X = (np.mgrid[0:n, 0:n] + 0.5) / n; h = lambda s, c, a=1.0, o=4: hills(s, c, a, o, n); sf = 0.5 * h(361, 1.2) + 0.2 * h(362, 4, 1, 3); vn = line(h(363, 1.2, 1.2, 3), 0.045) * np.clip(0.5 + 0.6 * h(364, 1.2, 1, 2), 0, 1); mb = paint((214, 208, 194), (250, 247, 240), 0.62 + 0.24 * sf); mb += (np.array((84, 132, 134)) - mb) * (0.36 * vn)[..., None]; fl = np.cos(2 * math.pi * 8 * X); shade = 1 + 0.10 * np.sin(2 * math.pi * 8 * X) - 0.24 * line(fl + 1, 0.10); joint = np.abs((Y * 2) % 1 - 0.5) * 2; bnd = line(joint - 1, 0.045); mb = mb * shade[..., None]; mb = mb + (brass(0.55 + 0.35 * np.cos(2 * math.pi * Y * 2) * 0 + 0.12 * h(365, 3) + 0.2) - mb) * np.clip(bnd * 1.6, 0, 1)[..., None]; save(out + "court_column.png", mb * (1 - 0.3 * line(joint - 0.93, 0.016))[..., None])
    # hourglass lamps, wrapped once round the lathe: brass, glowing glass, brass
    lm = b.copy(); gz = (y > 0.17) & (y < 0.83); mid = np.abs(y - 0.5); lm[gz] = paint((232, 158, 70), (255, 244, 204), 0.45 + 0.9 * np.clip(mid * 2.2, 0, 1) + 0.05 * fine)[gz]; save(out + "sand_lamp.png", lm * (1 - 0.35 * line(np.abs(mid - 0.33), 0.012))[..., None]); cold = lm.copy(); cold[gz] = paint((40, 62, 70), (108, 134, 138), 0.35 + 0.9 * np.clip(mid * 1.6, 0, 1) * (y > 0.5) + 0.04 * fine)[gz]; save(out + "sand_lamp_out.png", cold * (1 - 0.35 * line(np.abs(mid - 0.33), 0.012))[..., None])


TEXT = {
 "block.ssbleach.court_marble": "Court Marble", "block.ssbleach.court_marble_stairs": "Court Marble Stairs", "block.ssbleach.court_marble_slab": "Court Marble Slab", "block.ssbleach.court_slate": "Court Slate", "block.ssbleach.court_tile": "Hourglass Tile", "block.ssbleach.court_floor": "Court Floor", "block.ssbleach.court_frieze": "Tally Frieze", "block.ssbleach.court_brass": "Court Brass", "block.ssbleach.court_light": "Lit Sand",
 "block.ssbleach.sand_lamp": "Sand Lamp", "block.ssbleach.endless_sand": "Endless Sand", "block.ssbleach.court_column": "Court Column", "block.ssbleach.court_seal": "Sealed Door", "block.ssbleach.tally_lamp": "Tally Lamp",
 "block.ssbleach.tally_lamp.kept": "Its keepers won't let you near it. (%s left)", "block.ssbleach.tally_lamp.out": "The light goes out, and the sand stops. Lamps left: %s", "block.ssbleach.tally_lamp.open": "All three lamps are out. Somewhere to the north, a door isn't there any more.",
 "biome.ssbleach.court_of_zero": "Court of Zero", "dimension.ssbleach.court_of_zero": "Court of Zero", "quest.shadowslave.dimension.ssbleach.court_of_zero": "the Court of Zero",
 "entity.ssbleach.countsworn": "Countsworn", "entity.ssbleach.kazoe": "Kazoe, Keeper of the Count", "item.ssbleach.countsworn_spawn_egg": "Countsworn Spawn Egg", "item.ssbleach.kazoe_spawn_egg": "Kazoe Spawn Egg",
 "entity.ssbleach.kazoe.comes": "Something at the far end of the hall stops counting, and turns around.", "entity.ssbleach.kazoe.second": "Kazoe loses its place, and starts again faster.", "entity.ssbleach.kazoe.counts": "It's counting down. Get behind a column!", "entity.ssbleach.kazoe.number": "%s", "entity.ssbleach.kazoe.zero": "Zero.",
 "entity.ssbleach.kazoe.spent": "The lights are out. Now!", "entity.ssbleach.kazoe.turns": "It's turning the glass over. Break it!", "entity.ssbleach.kazoe.broken": "The glass cracks.", "entity.ssbleach.kazoe.beaten": "The last light goes out, and nothing happens. Kazoe looks at its hands. Then there's only sand.",
 "item.ssbleach.hourglass_steel": "Hourglass Steel", "item.ssbleach.grain_of_zero": "Grain of Zero", "item.ssbleach.grain_of_zero.desc": "Right-click to change from one of the five Aspects to another.", "item.ssbleach.grain_of_zero.none": "It only works for someone who carries one of the five Aspects.",
 "item.ssbleach.kazoe_blade": "Kazoe", "memory.ssbleach.kazoe_blade": "Kazoe", "memory.ssbleach.kazoe_blade.desc": "It has a tally cut into it, and one space left. It hits hard, and reaches a block further than it should.",
 "item.ssbleach.garganta_key.court": "Sneak and hold it in the Forest of Menos to go where the count is kept.", "item.ssbleach.garganta_key.king": "The trunks don't lead anywhere yet. Their king is still standing in the way.", "item.ssbleach.garganta_key.transcendent": "Whatever is up there would count you too. Come back when you're Transcendent.",
}
CHAPTER = {"id": "ssbleach_court", "title": "The Court of Zero", "icon": "ssbleach:court_light", "entries": [
  entry("Going Up", "The trunks in the Forest of Menos come down from somewhere. You can go and see once you've **beaten Shirotsuno** and you're **Transcendent**.", "", "Stand in the forest, **sneak** and hold right-click with your Garganta Key. Use the key in the court to leave. You'll come out in the White Desert."),
  entry("The Hourglass", "The palace is an hourglass lying on its side: a round hall, a narrow neck and another round hall. A sealed door stands in the neck.", "", "**Three Tally Lamps** hold it shut. They're all in the first hall: one in the east room, one in the west room, and one in the middle, north of the falling sand.", "", "Beat the soldiers around a lamp, then right-click it. When all three are out, the door goes. Once everyone has left, the lamps are lit again and the door comes back."),
  entry("Rooms", "Four rooms hold **chests**. The two on the north side have two each. An emptied chest fills again after about two and a half days.", "", "Nobody can build or break anything in the court, and guards who fall are replaced after ten minutes."),
  entry("Countsworn", "Hollows whose masks broke halfway through the count (Corrupted). Each one guards a place, and goes back to it if you get away.", "", "- **Sweep**: a wide cut all round its front. Step back.", "- **Thrust**: a long, straight lunge. Step to the side, then hit it while it recovers.", "- **Open palm**: a short beam of gold light. Get behind something, or get close.", "- It catches about a third of blows from the front on its glaive. Hit it from behind, or while it's attacking.", "", "They drop **Hourglass Steel**."),
  entry("Kazoe", "It keeps the count. Come through the open door and it will notice.", "", "- **Ten lights** burn in the ring behind it. When they start going out, **get behind a column**. At zero, everything it can see is struck.", "- Afterwards it sinks to the floor for four seconds. **It takes 40% more damage then.**", "- **Rings on the floor**: a needle is about to land in each. Step out.", "- **Needles in the air**: they fly one after another. Keep moving sideways.", "- At low health it **turns its hourglass over** and heals. Hit it hard while it does, and the glass breaks.", "", "Everyone who fought it gets its blade and a **Grain of Zero**."),
  entry("What It Leaves", "- **Kazoe**, a Memory: 3 more attack damage, and you can hit things a block further away.", "- **Grain of Zero**: changes you from one of the five Aspects to another, with its Memory. It does nothing for other Aspects.", "- **Hourglass Steel**: Old Tetsu can temper your zanpakutō **twice more** with it. First 6 steel and 32 Reishi Dust, then 12 steel and 2 Intact Masks."),
 ]}
LORE = {
 "court_of_zero/the_first_number": ("The First Number", "a clerk of the court", 5, ["Everyone who comes here is given a number. It isn't a high one or a low one. It's how many times you have left to be yourself.", "You spend one when you're frightened. You spend one when you forget a face. You can spend a hundred in a bad night.", "Mine is on the wall in the east room, third stone. I go and look at it. I know I shouldn't. It costs one every time."]),
 "court_of_zero/why_an_hourglass": ("Why an Hourglass", "a mason", 5, ["They asked for two halls. I said that two halls would need a corridor. They said yes, but narrow.", "I said people would get stuck in it. They said yes.", "I've built nine places for the living and four for the dead. This is the only one that's a drawing of what it does."]),
 "court_of_zero/half_a_mask": ("Half a Mask", "a Countsworn", 5, ["When I got to half, mine cracked. I thought that was the end. I could see the floor with my own eyes. I'd forgotten that floors were anything.", "They gave me a coat and something long to hold. They said I could stop counting if I made sure nobody else did.", "I stand very still. If I stand still, it doesn't go down."]),
 "court_of_zero/the_voice_and_the_keeper": ("The Voice and the Keeper", "Third Watch, name scratched out", 4, ["I thought the voice lived here. It doesn't. It came once, very politely, and asked if somebody would keep count.", "One of us said yes. I think it only wanted to be useful. It had always been good with numbers.", "It has ten lights and four hands now, and it has never once made a mistake. I watched it for a long time. It doesn't know what it's counting for."]),
 "court_of_zero/north_gate": ("I Took a Lamp", "the eleventh name", 3, ["If Amane reads this: I left by the north gate, and I took a lamp. I'm sorry about the lamp.", "I followed the numbers back to where they come from. It's a palace. It's rather beautiful. You'd hate it.", "I've worked out how the door is held. Three lights. I put one out, and the soldiers cried. I didn't expect that. I'm going to do the other two tomorrow."]),
 "kazoe/after_zero": ("After Zero", "in very small writing", 10, ["I was asked to count, so I counted. I was told that it would be needed.", "I asked what comes after zero. The voice said that it was a good question, and that nobody had asked it before. Then it went away.", "Since then I've counted eleven thousand of them down, and I've looked every time. There isn't anything after. It just stops.", "I would have liked to be told. I'd have counted more slowly."]),
}
QUESTS = [("the_other_end", "The Other End", "The trunks in the forest come down from a roof, and somebody up there is holding the other end. Sneak and hold up your Garganta Key in the Forest of Menos. You need to be Transcendent.", "White walls, and sand falling out of the sky. It's very tidy.", "transcendent", "ssbleach:garganta_key", [{"type": "flag", "tag": "ssbleach", "flag": "court", "text": "Enter the Court of Zero"}], {"coins": 120}),
 ("three_lamps", "Three Lamps", "Three tall lamps hold the door in the north shut, and the ones who guard them don't blink. Put down some guards and see how it's made.", "The steel in their glaives rings for a long time after you drop it.", "transcendent", "ssbleach:hourglass_steel", [{"type": "kill", "entity": "ssbleach:countsworn", "count": 8, "dimension": "ssbleach:court_of_zero"}], {"coins": 200, "items": [{"item": "ssbleach:hourglass_steel", "count": 2}]}),
 ("after_zero", "What Comes After Zero", "Put out all three lamps and go through the door. When the lights behind it start going out, have a column ready.", "It asked what comes after zero, and nobody told it. Now you're the only one who can go and ask.", "transcendent", "ssbleach:kazoe_blade", [{"type": "flag", "tag": "ssbleach", "flag": "zero", "text": "Defeat Kazoe"}], {"coins": 400, "items": [{"item": "ssbleach:hourglass_steel", "count": 6}]})]
for n, t, d, done, *_ in QUESTS: TEXT.update({f"quest.ssbleach.{n}.title": t, f"quest.ssbleach.{n}.desc": d, f"quest.ssbleach.{n}.done": done})

def glass(folder, name, wide, tall):
    """An hourglass turned on a lathe."""
    from town import Obj
    half = [(0.0, 1.0), (0.92, 1.0), (1.0, 0.975), (1.0, 0.875), (0.92, 0.85), (0.80, 0.845), (0.84, 0.80), (0.83, 0.74), (0.74, 0.67), (0.55, 0.60), (0.32, 0.545), (0.15, 0.515), (0.11, 0.5)]; prof = [(r * wide, h * tall) for r, h in half + [(r, 1 - h) for r, h in half[-2::-1]]]
    o = Obj(); o.lathe(prof, 28); o.t = [(u, 1 - v[1] / tall) for (u, _), v in zip(o.t, o.v)]; o.save(folder, name)

def build(res):
    A_, D = os.path.join(res, "assets/ssbleach"), os.path.join(res, "data/ssbleach"); B = lambda n: "ssbleach:block/" + n
    def put(base, path, obj): p = os.path.join(base, path); os.makedirs(os.path.dirname(p), exist_ok=True); json.dump(obj, open(p, "w", encoding="utf-8"), ensure_ascii=False, indent=2)
    textures(os.path.join(A_, "textures/block/"))
    def cube(n, model, state=None): put(A_, f"models/block/{n}.json", model); put(A_, f"models/item/{n}.json", {"parent": B(n)}); put(A_, f"blockstates/{n}.json", state or {"variants": {"": {"model": B(n)}}})
    every = lambda n: {"parent": "minecraft:block/cube_all", "textures": {"all": B(n)}}; turns = lambda n: {"variants": {"": [{"model": B(n), **({"y": k} if k else {})} for k in (0, 90, 180, 270)]}}
    for n in ("court_marble", "court_slate"): cube(n, every(n), turns(n))
    for n in ("court_tile", "court_floor", "court_brass", "court_light", "court_seal"): cube(n, every(n))
    cube("court_frieze", {"parent": "minecraft:block/cube_column", "textures": {"end": B("court_marble"), "side": B("court_frieze")}})
    st = json.load(open(os.path.join(A_, "blockstates/pale_stone_stairs.json"))); put(A_, "blockstates/court_marble_stairs.json", json.loads(json.dumps(st).replace("pale_stone", "court_marble"))); mv = {k: B("court_marble") for k in ("bottom", "top", "side")}
    for n, par in (("court_marble_stairs", "stairs"), ("court_marble_stairs_inner", "inner_stairs"), ("court_marble_stairs_outer", "outer_stairs"), ("court_marble_slab", "slab"), ("court_marble_slab_top", "slab_top")): put(A_, f"models/block/{n}.json", {"parent": "minecraft:block/" + par, "textures": mv})
    for n in ("court_marble_stairs", "court_marble_slab"): put(A_, f"models/item/{n}.json", {"parent": B(n)})
    put(A_, "blockstates/court_marble_slab.json", {"variants": {"type=bottom": {"model": B("court_marble_slab")}, "type=top": {"model": B("court_marble_slab_top")}, "type=double": {"model": B("court_marble")}}})
    side = {f: {"texture": "#all", "cullface": f} for f in ("north", "south", "east", "west", "up", "down")}; cube("endless_sand", {"parent": "minecraft:block/block", "render_type": "minecraft:translucent", "ambientocclusion": False, "textures": {"all": B("falling_sand"), "particle": B("pale_sand")}, "elements": [{"from": [0, 0, 0], "to": [16, 16, 16], "shade": False, "faces": side}]})
    mesh = os.path.join(A_, "models/block/court"); os.makedirs(mesh, exist_ok=True); glass(mesh, "sand_lamp", 0.27, 1.0); glass(mesh, "tally_lamp", 0.47, 1.9)
    ob = lambda n, skin: {"parent": "minecraft:block/block", "loader": "forge:obj", "model": f"ssbleach:models/block/court/{n}.obj", "flip_v": False, "automatic_culling": False, "shade_quads": False, "ambientocclusion": False, "textures": {"skin": B(skin), "particle": B(skin)}}
    put(A_, "models/block/court/sand_lamp.json", ob("sand_lamp", "sand_lamp")); put(A_, "models/item/sand_lamp.json", {"parent": "ssbleach:block/court/sand_lamp"}); put(A_, "blockstates/sand_lamp.json", {"variants": {"": {"model": "ssbleach:block/court/sand_lamp"}}})
    put(A_, "models/block/court/tally_lamp.json", ob("tally_lamp", "sand_lamp")); put(A_, "models/block/court/tally_lamp_out.json", ob("tally_lamp", "sand_lamp_out")); put(A_, "blockstates/tally_lamp.json", {"variants": {"lit=true": {"model": "ssbleach:block/court/tally_lamp"}, "lit=false": {"model": "ssbleach:block/court/tally_lamp_out"}}}); put(A_, "models/item/tally_lamp.json", {"parent": "ssbleach:block/court/tally_lamp"})
    # the columns are the forest's trunks in another skin
    old = json.load(open(os.path.join(A_, "blockstates/menos_trunk.json")))["variants"]; new = {}
    for k, v in old.items(): n = v["model"].split("/")[-1]; new[k] = {**v, "model": "ssbleach:block/column/" + n}
    for n in sorted({v["model"].split("/")[-1] for v in new.values()}): put(A_, f"models/block/column/{n}.json", {"parent": "ssbleach:block/trunk/" + n, "textures": {"skin": B("court_column"), "particle": B("court_marble")}})
    put(A_, "blockstates/court_column.json", {"variants": new}); put(A_, "models/item/court_column.json", {"parent": "minecraft:block/cube_all", "textures": {"all": B("court_column")}})
    for m in ("countsworn", "kazoe"): put(A_, f"models/item/{m}_spawn_egg.json", {"parent": "minecraft:item/template_spawn_egg"})
    # ---- the land: low dunes under the same moon
    put(D, "dimension_type/court_of_zero.json", {"ultrawarm": False, "natural": False, "coordinate_scale": 1.0, "has_skylight": True, "has_ceiling": False, "ambient_light": 0.26, "fixed_time": 18000, "piglin_safe": False, "bed_works": True, "respawn_anchor_works": False, "has_raids": False, "logical_height": 192, "min_y": 0, "height": 192, "infiniburn": "#minecraft:infiniburn_overworld", "effects": "ssbleach:court_of_zero", "monster_spawn_light_level": 0, "monster_spawn_block_light_limit": 0})
    put(D, "dimension/court_of_zero.json", {"type": "ssbleach:court_of_zero", "generator": {"type": "minecraft:noise", "settings": "ssbleach:court_of_zero", "biome_source": {"type": "minecraft:fixed", "biome": "ssbleach:court_of_zero"}}})
    f = lambda t, a, b: {"type": "minecraft:" + t, "argument1": a, "argument2": b}; noise = lambda n: {"type": "minecraft:noise", "noise": "ssbleach:" + n, "xz_scale": 1.0, "y_scale": 0.0}
    dens = f("add", {"type": "minecraft:y_clamped_gradient", "from_y": 0, "to_y": 192, "from_value": 64.0, "to_value": -128.0}, {"type": "minecraft:cache_2d", "argument": f("add", f("mul", 3.0, noise("dunes")), f("mul", 1.2, noise("drift")))})
    router = {k: 0.0 for k in ("barrier", "fluid_level_floodedness", "fluid_level_spread", "lava", "temperature", "vegetation", "continents", "erosion", "depth", "ridges", "vein_toggle", "vein_ridged", "vein_gap")}; block = lambda n: {"type": "minecraft:block", "result_state": {"Name": n}}; cond = lambda c, t: {"type": "minecraft:condition", "if_true": c, "then_run": t}
    put(D, "worldgen/noise_settings/court_of_zero.json", {"sea_level": 0, "disable_mob_generation": True, "aquifers_enabled": False, "ore_veins_enabled": False, "legacy_random_source": False, "default_block": {"Name": "ssbleach:pale_stone"}, "default_fluid": {"Name": "minecraft:air"}, "noise": {"min_y": 0, "height": 192, "size_horizontal": 1, "size_vertical": 2}, "noise_router": {**router, "initial_density_without_jaggedness": dens, "final_density": dens}, "spawn_target": [],
        "surface_rule": {"type": "minecraft:sequence", "sequence": [cond({"type": "minecraft:vertical_gradient", "random_name": "minecraft:bedrock_floor", "true_at_and_below": {"above_bottom": 0}, "false_at_and_above": {"above_bottom": 5}}, block("minecraft:bedrock")), cond({"type": "minecraft:stone_depth", "offset": 4, "surface_type": "floor", "add_surface_depth": False, "secondary_depth_range": 0}, block("ssbleach:pale_sand"))]}})
    put(D, "worldgen/configured_feature/court_of_zero.json", {"type": "ssbleach:court_of_zero", "config": {}}); put(D, "worldgen/placed_feature/court_of_zero.json", {"feature": "ssbleach:court_of_zero", "placement": []})
    put(D, "worldgen/biome/court_of_zero.json", {"has_precipitation": False, "temperature": 0.5, "downfall": 0.0, "effects": {"sky_color": 0x05060C, "fog_color": 0x1B1E2C, "water_color": 0x3F8080, "water_fog_color": 0x0A1A20, "ambient_sound": "minecraft:ambient.soul_sand_valley.loop"}, "spawners": {k: [] for k in ("monster", "creature", "ambient", "axolotls", "underground_water_creature", "water_creature", "water_ambient", "misc")}, "spawn_costs": {}, "carvers": {}, "features": [["ssbleach:court_of_zero"]]})
    # ---- creatures, loot, lore, quests
    C = lambda n, rank, cl, **k: put(D, f"creatures/{n}.json", {"entity": "ssbleach:" + n, "family": "undead", "rank": rank, "class": cl, **k}); C("countsworn", "corrupted", "devil"); C("kazoe", "cursed", "terror", boss=True); put(D, "kill_essence/court.json", {"entities": {"ssbleach:countsworn": 24, "ssbleach:kazoe": 220}})
    for k, (title, by, w, pages) in LORE.items(): put(D, f"lore_books/{k}.json", {"title": title, "author": by, "areas": ["ssbleach:" + k.split("/")[0]], "weight": w, "pages": pages})
    au = json.load(open(os.path.join(D, "lore_people/unnamed.json"))); au["authors"] = sorted(set(au["authors"]) | {b for _, b, _, _ in LORE.values()}); put(D, "lore_people/unnamed.json", au); before = "the_king"
    for i, (n, _, _, _, rank, icon, obj, rew) in enumerate(QUESTS): put(D, f"quests/{n}.json", {"type": "story", "order": 9200 + i * 10, "requires": ["ssbleach:" + before], "min_rank": rank, "icon": icon, "objectives": obj, "rewards": rew}); before = n
    count = lambda a, b: {"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": a, "max": b}}; loot = {"function": "minecraft:looting_enchant", "count": {"type": "minecraft:uniform", "min": 0, "max": 1}}; hit = {"condition": "minecraft:killed_by_player"}; odds = lambda c, m: {"condition": "minecraft:random_chance_with_looting", "chance": c, "looting_multiplier": m}
    pool = lambda item, *fn, when=(): {"rolls": 1, "entries": [{"type": "minecraft:item", "name": item, "functions": list(fn)}], "conditions": list(when)}; ent = lambda n, *p: put(D, f"loot_tables/entities/{n}.json", {"type": "minecraft:entity", "pools": list(p)})
    ent("countsworn", pool("ssbleach:hourglass_steel", count(1, 1), loot, when=(hit, odds(0.6, 0.1))), pool("ssbleach:mask_shard", count(1, 3), loot), pool("ssbleach:reishi_dust", count(1, 3), loot), pool("ssbleach:intact_mask", when=(hit, odds(0.08, 0.03))))
    ent("kazoe", pool("ssbleach:hourglass_steel", count(8, 12)), pool("ssbleach:intact_mask", count(2, 4)), pool("ssbleach:reishi_dust", count(16, 28)), pool("shadowslave:fallen_soul_shard", count(5, 8)))
    item = lambda n, w, a, b: {"type": "minecraft:item", "name": n, "weight": w, "functions": [count(a, b)]}
    put(D, "loot_tables/chests/court.json", {"type": "minecraft:chest", "pools": [{"rolls": {"type": "minecraft:uniform", "min": 5, "max": 8}, "entries": [item("ssbleach:hourglass_steel", 12, 1, 3), item("ssbleach:reishi_dust", 12, 4, 10), item("ssbleach:soul_candy", 12, 2, 5), item("ssbleach:menos_cloth", 8, 3, 7), item("shadowslave:fallen_soul_shard", 9, 1, 3), item("ssbleach:intact_mask", 6, 1, 1), item("minecraft:golden_apple", 5, 1, 2), item("minecraft:gold_ingot", 8, 3, 8)]}]})
    alive = [{"condition": "minecraft:survives_explosion"}]; stones = ("court_marble", "court_marble_stairs", "court_slate", "court_tile", "court_floor", "court_frieze", "court_brass", "court_light", "sand_lamp")
    for n in stones + ("endless_sand",): put(D, f"loot_tables/blocks/{n}.json", {"type": "minecraft:block", "pools": [pool("ssbleach:" + n, when=alive)]})
    put(D, "loot_tables/blocks/court_column.json", {"type": "minecraft:block", "pools": [pool("ssbleach:court_marble", when=alive)]}); put(D, "loot_tables/blocks/court_marble_slab.json", json.loads(json.dumps(json.load(open(os.path.join(D, "loot_tables/blocks/pale_stone_slab.json")))).replace("pale_stone_slab", "court_marble_slab")))
    T = os.path.join(res, "data/minecraft/tags/blocks")
    def tag(p, *n): q = os.path.join(T, p + ".json"); o = json.load(open(q))["values"] if os.path.exists(q) else []; put(T, p + ".json", {"replace": False, "values": sorted(set(o) | {"ssbleach:" + k for k in n})})
    tag("mineable/pickaxe", *stones, "court_column", "court_marble_slab"); tag("mineable/shovel", "endless_sand"); tag("stairs", "court_marble_stairs"); tag("slabs", "court_marble_slab")
    # You can't carry the palace off, but you can make its stone at home.
    R = lambda n, pat, key, k=1: put(D, f"recipes/{n}.json", {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": pat, "key": {a: {"item": b} for a, b in key.items()}, "result": {"item": "ssbleach:" + n, "count": k}}); M = {"M": "ssbleach:court_marble"}; S_ = {"S": "ssbleach:court_slate"}; G = {"G": "minecraft:gold_nugget"}
    R("court_marble", ["PQP", "Q Q", "PQP"], {"P": "ssbleach:pale_stone", "Q": "minecraft:quartz"}, 8); R("court_slate", ["PDP", "P P", "PPP"], {"P": "ssbleach:pale_stone", "D": "minecraft:cyan_dye"}, 7); R("court_marble_stairs", ["M  ", "MM ", "MMM"], M, 4); R("court_marble_slab", ["MMM"], M, 6)
    R("court_tile", [" G ", "GSG", " G "], {**S_, **G}); R("court_floor", ["GMG"], {**M, **G}); R("court_frieze", ["G", "M", "G"], {**M, **G}); R("court_brass", ["CG", "GC"], {"C": "minecraft:copper_ingot", **G}, 4); R("court_light", ["GSG", "SLS", "GSG"], {**G, "S": "ssbleach:pale_sand", "L": "minecraft:glowstone_dust"}, 4); R("sand_lamp", ["B", "L", "B"], {"B": "ssbleach:court_brass", "L": "ssbleach:court_light"}, 4)

ALL = {"countsworn": soldier, "kazoe": kazoe, "needle": needle}
if __name__ == "__main__":
    if "blocks" in sys.argv: textures(sys.argv[1] + "/assets/ssbleach/textures/block/")
    for n in ([a for a in sys.argv[2:] if a != "blocks"] or ([] if "blocks" in sys.argv else ALL)):
        g, paints, *rest = ALL[n](); d = sculpt(g, paints, *rest, sys.argv[1] + "/assets/ssbleach/", n); [preview(d, f"/tmp/{n}_{y}.png", y, 900) for y in (30, 150)]
