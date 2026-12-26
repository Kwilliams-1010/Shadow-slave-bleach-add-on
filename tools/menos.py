"""Sculpts what lives in the Forest of Menos: the Menos Grande, the Adjuchas and Shirotsuno. All original designs."""
import math, sys
import numpy as np
from sculpt import A, Figure, ball, cone, sheet, noise3, smooth, mix, bone_paint, skin_paint, build, preview

def grande():
    f = Figure(1.5); B = f.bone; root = B("root", None, (0, 62, 0)); skirt = B("skirt", root, (0, 60, 0)); chest = B("chest", root, (0, 66, 0)); head = B("head", chest, (0, 146, -6)); jaw = B("jaw", head, (0, 143, -17))
    f.flesh(skirt, cone((0, 60, 1), 23, (0, 16, 3), 29)); f.flesh(chest, cone((0, 62, 1), 22, (0, 112, 0), 24)); f.flesh(chest, ball((0, 122, 1), (32, 20, 21))); f.flesh(chest, cone((0, 128, 0), 20, (0, 146, -3), 13)); f.flesh(head, ball((0, 157, 1), (16, 19, 16)))
    r = np.random.default_rng(3)
    for i in range(22):                                                                      # heavy folds, ragged at the hem
        a = i / 22 * 2 * math.pi + r.normal() * 0.05; c, s = math.cos(a), math.sin(a); lo = r.uniform(3, 15); w = r.uniform(2.6, 4.4)
        f.flesh(skirt, cone((24.6 * c, 62, 1 + 23.6 * s), w, (31.5 * c, lo + 6, 3 + 31 * s), w * 0.95)); f.flesh(skirt, cone((31.5 * c, lo + 7, 3 + 31 * s), w * 0.95, (32.5 * c, lo - 2, 3 + 32 * s), 1.0)); f.flesh(chest, cone((24.2 * c, 62, 1 + 23.2 * s), w, (28.5 * c, 118, 1 + 20.6 * s), w * 0.75))
    f.cut(cone((0, 146, -13), 11.5, (0, 170, -14), 11), "flesh")                               # the open front of the cowl
    f.horn(head, ball((0, 160, -11), (10.2, 14.5, 7.4), (-6, 0, 0))); f.horn(head, cone((0, 156, -12), 8.6, (0, 144, -14.6), 5.2)); f.horn(jaw, cone((0, 139.5, -14), 4.6, (0, 134, -15.6), 3.0)); f.cut(cone((-1.2, 154, -23), 0.9, (-0.9, 150.6, -22), 0.5), "horn"); f.cut(cone((1.2, 154, -23), 0.9, (0.9, 150.6, -22), 0.5), "horn")
    for i in range(7): x = (i - 3) * 1.35; f.horn(head, cone((x, 143, -18.4 + abs(i - 3) * 0.7), 0.95, (x * 0.94, 136.6 + abs(i - 3) * 0.5, -19.2 + abs(i - 3) * 0.7), 0.16))
    for m in (1, -1):
        for k, (x, y, h) in enumerate(((4.2, 158.4, 5.4), (7.3, 160.4, 3.6))): f.cut(ball((x * m, y, -19 + 2.4 * k), (0.95, h, 4.6), (0, 0, 13 * m)), "horn"); f.light(head, ball((x * m, y, -15.6 + 2.2 * k), (0.62, h * 0.62, 1.1), (0, 0, 13 * m)))
        for k in range(3): f.horn(head, cone(((2.6 + 4 * k) * m, 170 - 1.6 * k * k * 0.6, -10), 2.0 - 0.2 * k, ((4 + 6.4 * k) * m, 183 - 3.4 * k, -4), 0.3))
    for s, m in (("right", 1), ("left", -1)):
        M = lambda x, y, z: (x * m, y, z); ua, fa, hd = B(s + "_arm", chest, M(30, 124, 0)), B(s + "_fore", s + "_arm", M(37, 92, -2)), B(s + "_hand", s + "_fore", M(36, 58, -9))
        f.flesh(ua, cone(M(29, 124, 0), 11.5, M(37, 92, -1), 11)); f.flesh(fa, cone(M(37, 94, -1), 11, M(37, 74, -5), 12.6)); f.horn(fa, cone(M(37, 90, -2), 3.6, M(36, 58, -9), 2.7)); f.horn(hd, ball(M(36, 53.5, -10.5), (4.6, 5.6, 3)))
        for k in range(4): x = 32 + k * 2.7; f.horn(hd, cone(M(x, 50, -11), 1.35, M(x + (k - 1.5) * 1.5, 40, -13.6), 1.1)); f.horn(hd, cone(M(x + (k - 1.5) * 1.5, 40, -13.6), 1.15, M(x + (k - 1.5) * 1.7, 29.5, -10.6), 0.25))
        f.horn(hd, cone(M(32, 54, -12), 1.4, M(28, 45.5, -17), 0.3))
        th, ft = B(s + "_leg", root, M(12, 56, 1)), B(s + "_foot", s + "_leg", M(13, 8, 1)); f.horn(th, cone(M(12, 56, 1), 5, M(13, 8, 1), 4)); f.horn(ft, ball(M(13, 4.4, -4), (6.4, 4.4, 10)))
        for k in (-1, 0, 1): f.horn(ft, cone(M(13 + k * 3.6, 3, -11), 2.2, M(13 + k * 4.6, 1, -19), 0.4))
    f.cut(cone((0, 16, 3), 24, (0, -4, 3), 26.5), "flesh")
    def paint(p, n, kind, edge):
        weave = noise3(p * A(1, 0.18, 1), 5, 7, 3); c = mix(np.broadcast_to(A(24, 24, 32), p.shape), (66, 66, 82), np.clip(0.34 + 0.26 * n[:, 1] + 0.30 * weave - 0.12 * n[:, 2], 0, 1)); hem = smooth(34, 6, p[:, 1]); c = mix(c, (118, 112, 116), 0.45 * hem * np.clip(0.5 + noise3(p, 3, 12), 0, 1))
        band = np.exp(-((p[:, 1] - 104 - 2.4 * np.sin(np.arctan2(p[:, 0], p[:, 2]) * 6)) / 1.0) ** 2) + np.exp(-((p[:, 1] - 98) / 0.7) ** 2) + np.exp(-((p[:, 1] - 110) / 0.7) ** 2); c = mix(c, (150, 146, 158), 0.55 * np.clip(band, 0, 1) * (kind == 0)); inside = (kind == 0) & (p[:, 2] < -4) & (np.abs(p[:, 0]) < 12.5) & (p[:, 1] > 143) & (p[:, 1] < 173); c[inside] *= 0.3
        b = bone_paint(p, 91); ax = np.abs(p[:, 0]); face = (p[:, 2] < -11) & (p[:, 1] > 140); mark = np.exp(-((ax - 5.6 + 0.16 * (p[:, 1] - 150)) / 0.45) ** 2) * (p[:, 1] < 153) + np.exp(-((ax - 2.3) / 0.4) ** 2) * (p[:, 1] > 165); b = mix(b, (112, 34, 40), np.clip(mark, 0, 1) * face * 0.85); b = mix(b, (52, 46, 46), 0.75 * smooth(36, 28, p[:, 1]) * (ax > 24)); b = mix(b, (30, 22, 26), 0.85 * smooth(144, 140, p[:, 1]) * smooth(135, 138, p[:, 1]) * (ax < 6) * (p[:, 2] > -17.6))
        for x, y, h in ((4.2, 158.4, 5.4), (7.3, 160.4, 3.6)): b[(np.hypot((ax - x + 0.23 * (p[:, 1] - y)) / 1.2, (p[:, 1] - y) / (h * 1.02)) < 1) & face] *= 0.1
        c = np.where((kind == 1)[:, None], b, c); g = np.zeros_like(c); g[kind == 2] = (255, 48, 36); c[kind == 2] = (210, 40, 30); return c, g
    return f, paint, (-58, -2, -40), (58, 188, 42), 1.25, 9000, 2048

def adjuchas():
    f = Figure(0.75); B = f.bone; root = B("root", None, (0, 22, 2)); chest = B("chest", root, (0, 25, 1)); head = B("head", chest, (0, 38, -5)); jaw = B("jaw", head, (0, 36.4, -7.5)); tail = B("tail", root, (0, 21, 5)); tail2 = B("tail2", tail, (0, 15, 15)); tail3 = B("tail3", tail2, (0, 12, 26))
    f.flesh(root, ball((0, 21.5, 2.4), (4.4, 4, 4))); f.flesh(chest, cone((0, 22, 2), 3.2, (0, 27.5, 0.6), 3.9)); f.flesh(chest, ball((0, 32, -1), (6.6, 5.4, 4.8), (-14, 0, 0))); f.flesh(chest, cone((0, 34.5, -1.6), 3.2, (0, 38.4, -5), 2.4)); f.flesh(head, ball((0, 39.4, -6.6), (3, 3, 3.6)))
    f.flesh(tail, cone((0, 20.5, 4.6), 2.8, (0, 15, 15), 1.7)); f.flesh(tail2, cone((0, 15, 15), 1.7, (0, 12, 26), 1.1)); f.flesh(tail3, cone((0, 12, 26), 1.1, (0, 14, 36), 0.6)); f.horn(tail3, cone((0, 13.6, 34.5), 1.5, (0, 19, 45), 0.1)); f.horn(tail3, cone((0, 13.8, 35), 1.0, (0, 10.6, 42), 0.1))
    for i in range(8): t = i / 7; f.horn(chest if i < 4 else root if i < 6 else tail, cone((0, 36 - 15.5 * t, 2.2 + 3.4 * t), 1.0, (0, 40.5 - 17 * t, 7.2 + 5 * t), 0.1))
    for i in range(4):
        for m in (1, -1): f.horn(chest, cone((0.9 * m, 31.6 - i * 2.2, -5.2 + i * 0.75), 0.75, ((5.6 - 0.5 * i) * m, 31.4 - i * 2.5, -2.2 + i * 0.5), 0.55))
    for s, m in (("right", 1), ("left", -1)):
        M = lambda x, y, z: (x * m, y, z); ua, fa = B(s + "_arm", chest, M(6.8, 34.4, -0.6)), B(s + "_fore", s + "_arm", M(10.6, 26.4, 1.4))
        f.flesh(ua, ball(M(7.4, 34.4, -0.6), (3, 3, 3))); f.flesh(ua, cone(M(7.2, 34, -0.6), 2.3, M(10.6, 26.4, 1.4), 1.5)); f.flesh(fa, cone(M(10.6, 26.4, 1.4), 1.6, M(11, 21, -6), 1.3)); f.horn(ua, ball(M(8.4, 36.2, -0.4), (3.3, 2, 3.4), (0, 0, -28 * m))); f.horn(ua, cone(M(9.6, 37, -0.2), 1.1, M(14, 41.6, 1.6), 0.1))
        pts = [(11, 21.4, -4.6), (11.2, 18.4, -11), (11.2, 13.4, -16.4), (10.8, 6.6, -19.6)]; rr = [1.7, 1.5, 1.05, 0.08]                          # the blade it has for a hand
        for k in range(3): f.horn(fa, cone(M(*pts[k]), rr[k], M(*pts[k + 1]), rr[k + 1]))
        f.horn(fa, sheet([M(11, 21, -4.8), M(11.2, 18.4, -11), M(11.2, 13.4, -16.4), M(10.8, 7.4, -19.2), M(10.9, 11.6, -11.6), M(11, 16.4, -6.4)], 0.32)); f.horn(fa, cone(M(10.8, 26, 2), 1.15, M(11.6, 29, 7.6), 0.1))
        th, sh, ft = B(s + "_thigh", root, M(3.6, 21, 2)), B(s + "_shin", s + "_thigh", M(5.4, 13.4, -3)), B(s + "_foot", s + "_shin", M(5.2, 5.4, 4.4))
        f.flesh(th, cone(M(3.4, 21, 2), 3.4, M(5.4, 13.4, -3), 1.9)); f.flesh(sh, cone(M(5.4, 13.4, -3), 1.8, M(5.2, 5.4, 4.4), 1.0)); f.flesh(ft, cone(M(5.2, 5.2, 4.2), 1.1, M(5.4, 1.4, -0.4), 1.0)); f.horn(sh, cone(M(5.4, 14.6, -4.2), 1.5, M(5.7, 9.4, -1.8), 0.5)); f.horn(ft, cone(M(5.2, 5.6, 4.8), 0.7, M(5.2, 8.6, 8), 0.08))
        for k in (-1, 0, 1): f.horn(ft, cone(M(5.4 + k * 0.9, 1.3, -0.8), 0.72, M(5.5 + k * 1.8, 0.35, -4.2), 0.09))
        hp = [(2.4, 42, -7), (6.4, 46.4, -6), (8.8, 52, -8.2), (7.4, 57, -12)]; hr = [1.35, 1.2, 0.8, 0.08]                                        # horns that close like a crescent
        for k in range(3): f.horn(head, cone(M(*hp[k]), hr[k], M(*hp[k + 1]), hr[k + 1]))
        f.cut(ball(M(1.9, 40, -11), (1.5, 0.62, 2.4), (0, 0, 26 * m))); f.light(head, ball(M(1.75, 40.0, -9.6), (0.9, 0.4, 0.6), (0, 0, 26 * m))); f.horn(jaw, cone(M(1.6, 36, -8), 0.75, M(0.4, 34.8, -12.6), 0.5))
        for k in range(3): f.horn(head, cone(M(0.5 + k * 0.62, 37.2, -12 + k * 0.9), 0.38, M(0.5 + k * 0.64, 35.7, -12.1 + k * 0.9), 0.06))
    f.horn(head, ball((0, 40.4, -8), (3.2, 3.5, 3.1))); f.horn(head, cone((0, 39, -9.6), 2.0, (0, 37.4, -12.8), 1.1)); f.horn(head, cone((0, 43, -9), 0.9, (0, 48, -8.6), 0.1)); f.cut(cone((0, 27, -9), 1.6, (0, 27, 9), 1.6), "flesh")
    def paint(p, n, kind, edge):
        c = skin_paint(p, n, (26, 24, 34), (104, 96, 118), (16, 12, 22), 131); hole = np.hypot(p[:, 0], p[:, 1] - 27); c[(hole < 2.1) & (kind == 0) & (np.abs(p[:, 2]) < 6)] *= 0.25; c = mix(c, (196, 180, 156), 0.8 * np.exp(-((hole - 2.3) / 0.32) ** 2) * (kind == 0)); st = np.exp(-(np.sin(p[:, 1] * 0.9 + 0.5 * np.abs(p[:, 0])) / 0.18) ** 2) * (np.abs(p[:, 0]) > 5); c = mix(c, (66, 30, 74), 0.5 * st)
        b = bone_paint(p, 141); ax = np.abs(p[:, 0]); face = (p[:, 2] < -7) & (p[:, 1] > 34); mark = np.exp(-((p[:, 1] - 42.2 + 0.5 * ax) / 0.28) ** 2) + np.exp(-((ax - 2.6 - 0.12 * (p[:, 1] - 38)) / 0.24) ** 2) * (p[:, 1] < 39.4); b = mix(b, (54, 116, 84), np.clip(mark, 0, 1) * face * 0.85); b = mix(b, (46, 40, 50), 0.75 * smooth(14, 6, p[:, 1]) * (ax > 9)); b = mix(b, (120, 150, 120), 0.35 * smooth(50, 57, p[:, 1])); u = (ax - 1.9) * math.cos(0.45) + (p[:, 1] - 40) * math.sin(0.45); v = -(ax - 1.9) * math.sin(0.45) + (p[:, 1] - 40) * math.cos(0.45); b[(np.hypot(u / 1.6, v / 0.75) < 1) & (p[:, 2] < -8)] *= 0.12
        c = np.where((kind == 1)[:, None], b, c); g = np.zeros_like(c); g[kind == 2] = (110, 255, 160); c[kind == 2] = (210, 255, 224); return c, g
    return f, paint, (-18, -1, -24), (18, 60, 48), 0.36, 6800, 2048

def shirotsuno():
    f = Figure(1.15); B = f.bone; root = B("root", None, (0, 38, 12)); chest = B("chest", root, (0, 40, -4)); neck = B("neck", chest, (0, 46, -20)); head = B("head", neck, (0, 57, -34)); jaw = B("jaw", head, (0, 52.6, -37)); tail = B("tail", root, (0, 40, 27)); tail2 = B("tail2", tail, (0, 34, 42)); tail3 = B("tail3", tail2, (0, 26, 57))
    f.flesh(root, ball((0, 38, 17), (10, 10.6, 13))); f.flesh(root, cone((0, 38, 12), 9.4, (0, 39, -2), 10.6)); f.flesh(chest, ball((0, 40, -12), (12.6, 14, 14))); f.flesh(neck, cone((0, 45, -20), 9.4, (0, 57, -33), 5.6)); f.flesh(head, ball((0, 58, -37), (5.6, 5.4, 7)))
    f.flesh(tail, cone((0, 40, 26), 5, (0, 34, 42), 3.4)); f.flesh(tail2, cone((0, 34, 42), 3.4, (0, 26, 57), 2.4)); f.flesh(tail3, cone((0, 26, 57), 2.4, (0, 22, 72), 0.8)); r = np.random.default_rng(8)
    for i in range(46):                                                                     # a mane of long pale quills
        a = r.uniform(-1.15, 1.15); t = r.random(); y, z = 45 + 11 * t, -17 - 13 * t; rad = 9.0 - 3.6 * t; x0, y0 = rad * math.sin(a), y + rad * math.cos(a) * 0.9; L = r.uniform(9, 16) * (1 - 0.25 * t); f.horn(neck, cone((x0 * 0.9, y0 - 1, z), 1.15, (x0 * 1.5, y0 + L * 0.42 * math.cos(a) - 0.5 * L * abs(math.sin(a)) * 0.6, z + L), 0.12))
    for i in range(9): t = i / 8; f.horn(chest if i < 3 else root if i < 7 else tail, cone((0, 52.4 - 5 * t, -6 + 36 * t), 1.5, (0, 59.5 - 7 * t, 0 + 38 * t), 0.14))
    for i in range(9): z = 30 + i * 4.8; y = 38.6 - (z - 27) * 0.42; f.horn(tail if z < 42 else tail2 if z < 57 else tail3, cone((0, y + 1, z), 1.1, (r.normal() * 1.5, y + 7.4 - 0.3 * i, z + 7), 0.1))
    for s, m in (("right", 1), ("left", -1)):
        M = lambda x, y, z: (x * m, y, z); ua, fa, hd = B(s + "_arm", chest, M(11, 42, -14)), B(s + "_fore", s + "_arm", M(13.6, 25, -10)), B(s + "_hand", s + "_fore", M(13, 6, -13))
        f.flesh(ua, ball(M(11, 41, -14), (6.6, 9, 7.6), (12, 0, 0))); f.flesh(ua, cone(M(11.4, 40, -14), 6, M(13.6, 25, -10), 4)); f.flesh(fa, cone(M(13.6, 25, -10), 4.1, M(13, 7, -13), 2.7)); f.flesh(hd, ball(M(13, 3.8, -16), (4.4, 3.2, 5.4))); f.horn(ua, ball(M(15, 45, -14), (3.6, 7.4, 6.8), (10, 0, 14 * m))); f.horn(fa, cone(M(14, 24, -7), 2, M(15, 29.6, 0), 0.14)); f.horn(fa, ball(M(14.2, 16.6, -14), (2.8, 7.6, 2.4), (-8, 0, 0)))
        for k in range(4): x = 9.6 + k * 2.3; f.horn(hd, cone(M(x, 3.4, -20), 1.35, M(x + (k - 1.5) * 0.9, 0.5, -26.6), 0.12))
        th, sh, ft = B(s + "_thigh", root, M(8.6, 38, 18)), B(s + "_shin", s + "_thigh", M(12, 22.4, 11)), B(s + "_foot", s + "_shin", M(11.4, 9, 25))
        f.flesh(th, ball(M(9.4, 34, 17), (6, 10, 8.4), (-22, 0, 0))); f.flesh(th, cone(M(9, 36, 18), 6.4, M(12, 22.4, 11), 4)); f.flesh(sh, cone(M(12, 22.4, 11), 3.8, M(11.4, 9, 25), 2.2)); f.flesh(ft, cone(M(11.4, 9, 25), 2.3, M(11.8, 2.8, 17.4), 2.6)); f.horn(sh, ball(M(12.4, 22.8, 7.6), (2.8, 4.6, 2.2), (-28, 0, 0)))
        for k in (-1, 0, 1): f.horn(ft, cone(M(11.8 + k * 1.9, 2.6, 16), 1.3, M(12 + k * 3, 0.5, 10.4), 0.12))
        beam = [(3.2, 62, -35), (9, 70, -31), (15.5, 79, -29), (18, 90, -33), (14.6, 101, -38)]; rr = [2.2, 1.9, 1.6, 1.15, 0.12]                    # branching antlers, white as the trees
        for k in range(4): f.horn(head, cone(M(*beam[k]), rr[k], M(*beam[k + 1]), rr[k + 1]))
        for (x, y, z), (u, v, w), q in (((6, 66, -33), (8.6, 71, -44), 1.25), ((11.5, 73.5, -30), (21, 78, -36), 1.3), ((15.5, 79, -29), (24.5, 88, -23), 1.25), ((17.4, 86, -31.4), (26, 96, -34), 1.0), ((17.2, 91, -33.4), (12, 97.5, -27), 0.85), ((8.4, 69.5, -31.4), (5.2, 78, -26), 1.0)): f.horn(head, cone(M(x, y, z), q, M(u, v, w), 0.12))
        f.cut(ball(M(3.1, 59.4, -43.4), (1.7, 0.95, 3), (0, 20 * m, -16 * m))); f.light(head, ball(M(3.05, 59.4, -41.6), 0.95)); f.horn(jaw, cone(M(2.8, 52.2, -38.5), 1.35, M(1.0, 50.4, -52), 0.95))
        for k in range(6): z = -52.4 + k * 1.9; x = 1.0 + k * 0.36; f.horn(head, cone(M(x, 54.6, z), 0.72 if k != 1 else 0.95, M(x * 1.02, 51.7 if k != 1 else 49.8, z - 0.3), 0.08)); f.horn(jaw, cone(M(x * 0.9, 51.2, z + 1), 0.6, M(x * 0.92, 53.9, z + 0.8), 0.08))
    f.horn(head, ball((0, 59.4, -39.6), (5.6, 5, 6.4))); f.horn(head, cone((0, 58.4, -42), 3.9, (0, 55.8, -53), 2.1)); f.horn(head, cone((0, 60.6, -43), 1.2, (0, 57.6, -53.6), 0.8)); f.cut(cone((-30, 41, 6), 3.6, (30, 41, 6), 3.6), "flesh")
    def cracks(p): return np.clip((1 - smooth(0.02, 0.15, np.abs(noise3(p, 8, 205, 2)))) * smooth(-0.7, 0.2, noise3(p, 16, 210, 1)), 0, 1)
    def paint(p, n, kind, edge):
        c = skin_paint(p, n, (34, 34, 42), (124, 122, 134), (18, 18, 26), 171); fur = noise3(p * A(1, 1, 0.25), 1.6, 180, 2); c = c * (1 + 0.13 * fur)[:, None]; c = mix(c, (196, 194, 204), 0.5 * smooth(0.35, 0.95, n[:, 1]) * (p[:, 1] > 34)); hole = np.hypot(p[:, 1] - 41, p[:, 2] - 6); c[(hole < 4.2) & (kind == 0) & (np.abs(p[:, 0]) < 10.6)] *= 0.2; c = mix(c, (206, 192, 166), 0.75 * np.exp(-((hole - 4.4) / 0.5) ** 2) * (kind == 0) * (np.abs(p[:, 0]) > 6) * (np.abs(p[:, 0]) < 13))
        b = bone_paint(p, 191); ax = np.abs(p[:, 0]); face = (p[:, 2] < -37) & (p[:, 1] > 50) & (p[:, 1] < 66); mark = np.exp(-((ax - 1.5 - 0.10 * (p[:, 2] + 52)) / 0.32) ** 2) * (n[:, 1] > 0.1) + np.exp(-((p[:, 1] - 57 - 0.35 * (ax - 4)) / 0.4) ** 2) * (p[:, 2] > -46); b = mix(b, (150, 32, 44), np.clip(mark, 0, 1) * face * 0.9); b = mix(b, (52, 46, 48), 0.7 * smooth(3.6, 0.5, p[:, 1])); b = mix(b, (190, 60, 60), 0.45 * smooth(88, 101, p[:, 1])); b[(np.hypot((ax - 3.4) / 1.6, (p[:, 1] - 59.4 + 0.25 * (ax - 3.2)) / 1.15) < 1) & (p[:, 2] < -40.4) & (p[:, 2] > -45.6)] *= 0.12
        c = np.where((kind == 1)[:, None], b, c); g = np.zeros_like(c); g[kind == 2] = (255, 70, 60); c[kind == 2] = (255, 214, 204); k = cracks(p) * (kind < 2); w = g + k[:, None] ** 1.3 * A(255, 74, 44) + k[:, None] ** 5 * A(60, 120, 60) + (smooth(80, 104, p[:, 1]) * 0.6)[:, None] * A(255, 70, 50); c = mix(c, (52, 26, 30), 0.35 * k); return c, g, w
    return f, paint, (-30, -1, -58), (30, 104, 76), 0.62, 10000, 2048

def burst():
    """What bursts out of the ground when Shirotsuno stamps."""
    f = Figure(0.5); B = f.bone; B("root", None, (0, 0, 0)); up = lambda *a: f.horn("root", cone(*a)); f.flesh("root", ball((0, -5, 0), (2, 2, 2)))
    up((0, -4, 0), 3.4, (0.8, 14, 0.4), 2.4); up((0.8, 14, 0.4), 2.4, (-1.2, 28, -0.6), 1.5); up((-1.2, 28, -0.6), 1.5, (1.4, 42, 0), 0.12); up((0.6, 11, 0.3), 1.8, (8.4, 22, 3.4), 1.0); up((8.4, 22, 3.4), 1.0, (7.6, 32, 4.6), 0.1); up((0.2, 17, 0), 1.5, (-8, 25, -2.6), 0.9); up((-8, 25, -2.6), 0.9, (-8.6, 34, -5), 0.1); up((-0.6, 23, -0.4), 1.1, (2.6, 31, -7.4), 0.1); up((0.4, 5, 0), 1.6, (-4.4, 13, 6.6), 0.1); up((2, 1, -1), 1.6, (6.4, 9, -6.4), 0.1)
    def paint(p, n, kind, edge): b = bone_paint(p, 231); b = mix(b, (190, 60, 60), 0.5 * smooth(22, 40, p[:, 1])); b = mix(b, (92, 90, 100), 0.6 * smooth(6, 0, p[:, 1])); return b, np.zeros_like(b)
    return f, paint, (-13, -9, -11), (13, 45, 11), 0.5, 1500, 512
ALL = {"antler_burst": burst, "menos_grande": grande, "adjuchas": adjuchas, "shirotsuno": shirotsuno}
if __name__ == "__main__":
    for n in (sys.argv[2:] or ALL):
        f, paint, *rest = ALL[n](); d = build(f, paint, *rest, sys.argv[1] + "/assets/ssbleach/", n); [preview(d, f"/tmp/{n}_{y}.png", y, 640) for y in (35, 150)]
