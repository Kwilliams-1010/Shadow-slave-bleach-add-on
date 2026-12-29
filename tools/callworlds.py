"""The sky, the ground and the air of each Aspect's Bankai: fourteen more of what tools/domain.py makes.
BRUSH=<yuji-boku files> python3 tools/callworlds.py src/main/resources [names]"""
import math, os, sys
import numpy as np, cv2
import domain as D
from domain import W, H, LOW, G, A, Sky, save, glow, add, ridge, tile, cells, soft, petals, mix, smooth, noise3
NAMES = ("ichigo", "byakuya", "hitsugaya", "yamamoto", "aizen", "lamplighter", "gravekeeper", "kite_runner", "bell_ringer", "thornwright", "wirewalker", "tidewright", "weighmaster", "wordless")
GLYPHS = dict(zip(NAMES, "裂静霜灰鏡星墓凧鐘棘線潮秤無"))
full = lambda s, c: np.broadcast_to(A(*c), (H, W, 3))
hy = lambda el: (90 - el) / (90 - LOW) * H
hx = lambda az: ((az % 360) / 360) * W
class Ink:
    """Something to draw on the whole sky with, that goes round behind you."""
    def __init__(s): s.im = np.zeros((H, W), np.float32)
    def line(s, a, b, w, v=1.0):
        x0, x1 = hx(a[0]), hx(a[0]) + (b[0] - a[0]) / 360 * W
        for o in (-W, 0, W): cv2.line(s.im, (int((x0 + o) * 8), int(hy(a[1]) * 8)), (int((x1 + o) * 8), int(hy(b[1]) * 8)), float(v), max(1, int(round(w))), cv2.LINE_AA, 3)
    def path(s, P, w, v=1.0): [s.line(P[i], P[i + 1], w if np.isscalar(w) else w[i], v) for i in range(len(P) - 1)]
    def poly(s, P, v=1.0):
        q = np.array([(hx(P[0][0]) + (a - P[0][0]) / 360 * W, hy(e)) for a, e in P])
        for o in (-W, 0, W): cv2.fillPoly(s.im, [np.int32((q + A(o, 0)) * 8)], float(v), cv2.LINE_AA, 3)
    def dot(s, az, el, r, v=1.0):
        for o in (-W, 0, W): cv2.ellipse(s.im, (int(hx(az) + o), int(hy(el))), (max(1, int(r / max(0.25, math.cos(math.radians(el))) * W / 360)), max(1, int(r * H / 110))), 0, 0, 360, float(v), -1, cv2.LINE_AA)
def blur(a, w): p = int(w * 3) + 1; q = cv2.copyMakeBorder(a.astype(np.float32), 0, 0, p, p, cv2.BORDER_WRAP); return cv2.GaussianBlur(q, (0, 0), w)[:, p:-p]

def ichigo(s):
    c = s.ramp((-20, (14, 12, 22)), (0, (92, 40, 54)), (6, (56, 26, 46)), (30, (24, 18, 40)), (90, (8, 8, 20))); n = s.n(0.4, 3, 5, (1, 2.2, 1)); c = mix(c, (72, 50, 74), 0.5 * smooth(0, 1.1, n)); c = add(c, (220, 220, 240), 0.6 * s.stars(700, 5) * smooth(0.4, -0.2, n)); z = np.linspace(0, 1, H); wob = np.cumsum(np.random.default_rng(7).normal(0, 1, H)); wob = wob - np.linspace(wob[0], wob[-1], H); wob = cv2.GaussianBlur(wob.astype(np.float32).reshape(-1, 1), (0, 0), 2).ravel(); el = s.el[:, 0]; wide = 2.3 * np.clip(smooth(74, 40, el) * smooth(-3, 6, el), 0, 1) * (0.6 + 0.4 * np.abs(np.sin(el * 0.7 + 1))) * np.maximum(0.18, 1); mid = wob * 0.16 / np.maximum(0.25, np.cos(np.radians(el))); x = (s.az - mid[:, None]) * np.cos(np.radians(s.el)); w_ = wide[:, None]
    c = add(c, (255, 40, 60), 0.75 * np.exp(-np.maximum(np.abs(x) - w_, 0) / 7) * smooth(0.0, 0.9, w_) + 0.35 * np.exp(-np.abs(x) / 32) * smooth(80, 30, s.el)); c = mix(c, (255, 236, 226), smooth(0.35, -0.2, np.abs(x) - w_) * (w_ > 0.05)); im = Ink(); r = np.random.default_rng(3)
    for k in range(26): e0 = r.uniform(4, 66); m = r.choice((-1, 1)); P = [(0, e0)]; [P.append((P[-1][0] + m * r.uniform(1.5, 5), P[-1][1] + r.uniform(-4, 4))) for _ in range(r.integers(2, 7))]; im.path(P, [max(1, 4 - i) for i in range(len(P))])
    c = add(c, (255, 90, 96), 0.8 * np.clip(im.im, 0, 1) + 0.8 * blur(im.im, 6)); b = Ink(); a = -180.0
    while a < 180: q = r.uniform(3, 9); h = r.uniform(0.8, 6.5); b.poly([(a, -3), (a, h), (a + q * 0.5, h + r.choice((0, 0, 1.4))), (a + q, h), (a + q, -3)]); a += q
    c = mix(c, (10, 8, 16), np.clip(b.im, 0, 1)); c = mix(c, (10, 8, 16), smooth(0.2, -0.2, s.el + 1)); o = smooth(0.2, 1.2, s.n(0.36, 41, 5, (1, 4, 1))) * smooth(3, 12, s.el) * smooth(78, 40, s.el); return c, mix(full(s, (18, 14, 28)), (190, 60, 76), 0.7 * np.exp(-np.abs(s.az) / 26)), 0.8 * o
def byakuya(s):
    c = s.ramp((-20, (120, 96, 120)), (0, (255, 232, 208)), (8, (246, 206, 200)), (26, (196, 154, 184)), (60, (120, 96, 150)), (90, (70, 60, 112))); r, x, y = s.off(-34, 44); c = add(c, (255, 250, 236), 0.35 * glow(r, 12)); c = mix(c, (255, 252, 240), smooth(4.2, 3.9, r))
    for layer, (cnt, b, h, w, fade, col) in enumerate(((22, -2, 15, 5.4, 0.62, 3), (13, -2, 26, 8.6, 0.35, 5), (7, -3, 40, 12.5, 0.0, 9))):
        rnd = np.random.default_rng(layer + 2); paper, frame = Ink(), Ink()
        for k in range(cnt):
            az = -180 + 360 * (k + 0.5) / cnt + rnd.uniform(-4, 4); az = az if layer < 2 or abs(az) > 24 else 26 * (1 if az >= 0 else -1); hh = h * rnd.uniform(0.72, 1.08); P = [(az - w / 2, b), (az - w / 2, hh), (az + w / 2, hh), (az + w / 2, b)]; paper.poly(P); frame.path(P[:4], 3 + 2 * layer); n = 6
            [frame.line((az - w / 2, b + (hh - b) * j / n), (az + w / 2, b + (hh - b) * j / n), 1 + layer) for j in range(1, n)]; [frame.line((az + w * (j / 4 - 0.5), b), (az + w * (j / 4 - 0.5), hh), 1 + layer) for j in (1, 2, 3)]
        lit = mix(full(s, (255, 214, 150)), (255, 246, 226), np.clip(s.el / h, 0, 1)); lit = lit * (0.93 + 0.05 * s.n(0.05, 8 + layer, 3))[..., None]; wood = mix(full(s, (66, 40, 48)), (206, 160, 170), fade); c = mix(c, mix(lit, (236, 200, 204), fade), 0.94 * np.clip(paper.im, 0, 1)); c = mix(c, wood, np.clip(frame.im, 0, 1))
    c = mix(c, (214, 180, 188), smooth(1.5, -2.5, s.el)); m = smooth(0.0, 1.0, s.n(0.5, 31, 5, (1, 6, 1))) * smooth(-2, 3, s.el) * smooth(28, 8, s.el); return c, full(s, (255, 236, 228)), 0.72 * m
def hitsugaya(s):
    c = s.ramp((-20, (120, 164, 176)), (-0.6, (176, 212, 216)), (0, (140, 190, 198)), (6, (58, 122, 138)), (28, (18, 58, 82)), (60, (8, 28, 50)), (90, (4, 16, 34))); r, x, y = s.off(0, 46); th = np.arctan2(y, x) % (2 * math.pi); rnd = np.random.default_rng(6); K = 9.0; i = np.floor(r * K).astype(int); N = int(180 * K) + 2; st, br, ln = rnd.uniform(0, 2 * math.pi, (3, N)), rnd.uniform(0, 1, (3, N)) ** 3.0, rnd.uniform(0.5, 1.3, N); f = np.abs((r * K) % 1 - 0.5); trail = np.zeros((H, W))
    for k in range(3): q = ((th - st[k][i]) % (2 * math.pi)) / ln[i]; trail = np.maximum(trail, br[k][i] * smooth(0, 0.05, q) * smooth(1, 0.8, q))
    trail = trail * smooth(0.5, 0.15, f) * smooth(2, 14, s.el); c = add(c, (214, 246, 255), 1.1 * trail); c = add(c, (255, 255, 255), glow(r, 0.8) + 0.5 * glow(r, 3)); c = add(c, (120, 220, 226), 0.12 * glow(r, 40))
    for k, (cnt, hgt, col) in enumerate(((150, 5, (52, 108, 122)), (90, 9, (14, 44, 58)))):
        im = Ink(); q = np.random.default_rng(20 + k)
        for _ in range(cnt):
            a, h, w = q.uniform(-180, 180), hgt * q.uniform(0.45, 1.15), hgt * 0.17
            for j in range(5): b = -1 + h * j / 5; im.poly([(a - w * (1.15 - j * 0.2), b), (a, b + h * 0.42), (a + w * (1.15 - j * 0.2), b)])
        c = mix(c, col, np.clip(im.im, 0, 1)); c = mix(c, (206, 232, 236), 0.55 * np.clip(im.im - np.roll(im.im, 3, 0), 0, 1))
    c = mix(c, (190, 220, 224), smooth(0.4, -0.3, s.el - ridge(s, 8, -1.4, 2.0, 0.3))); o = smooth(0.3, 1.3, s.n(0.5, 51, 5, (1, 7, 1))) * smooth(-1, 4, s.el) * smooth(26, 10, s.el); return c, full(s, (190, 226, 232)), 0.55 * o
def yamamoto(s):
    n = s.n(0.30, 3, 6, (1, 1.8, 1)); n2 = s.n(0.9, 9, 3); c = s.ramp((-20, (70, 62, 60)), (0, (196, 150, 120)), (5, (148, 126, 118)), (30, (92, 88, 92)), (90, (44, 44, 50))); c = c * (1 + 0.20 * n + 0.08 * n2)[..., None]; r, x, y = s.off(0, 17); c = add(c, (255, 96, 24), 0.55 * glow(r, 17)); a = np.abs(s.az) * 1.0; pl = np.abs(s.az - 10 * smooth(18, 70, s.el) - 3 * n) * np.cos(np.radians(s.el)); wide = 3.2 + np.maximum(s.el - 16, 0) * 0.42; plume = smooth(wide, wide * 0.55, pl) * (s.el > 13) * smooth(-1.4, 0.3, s.n(0.16, 14, 5)); c = mix(c, mix(mix(full(s, (40, 34, 36)), (150, 140, 140), np.clip(0.4 + 0.35 * n, 0, 1)), (255, 116, 34), smooth(42, 15, s.el) * 0.75), 0.92 * plume)
    cone_ = 16.5 - 0.62 * np.maximum(a - 6.5, 0) ** 0.88 * 1.25 + 0.8 * s.n(0.04, 4, 3); top = 16.5 - 1.2 * smooth(6.5, 0, a); hill = np.minimum(cone_, top); m = smooth(0.25, -0.2, s.el - hill); c = mix(c, mix(full(s, (34, 28, 30)), (96, 80, 78), np.clip(0.3 + 0.4 * s.n(0.05, 6, 4, (2.6, 0.5, 2.6)), 0, 1)), m); im = Ink(); q = np.random.default_rng(9)
    for k in range(9):
        P = [(q.uniform(-6, 6), 16)]
        while P[-1][1] > 0: P.append((P[-1][0] + q.normal(0, 0.5) + 0.16 * np.sign(P[0][0]) * (1 + abs(P[-1][0]) * 0.08), P[-1][1] - q.uniform(0.4, 1.0)))
        im.path(P, [max(1, 5 - i // 5) for i in range(len(P))])
    c = add(c, (255, 120, 30), m * np.clip(im.im, 0, 1) + 0.9 * m * blur(im.im, 7)); c = add(c, (255, 190, 90), 0.9 * m * np.exp(-((s.el - top) / 0.5) ** 2) * (a < 7.5)); c = mix(c, (52, 46, 46), smooth(0.3, -0.3, s.el - ridge(s, 15, -1.4, 3.6, 0.18)))
    o = Ink(); [o.dot(q.uniform(-180, 180), q.uniform(0, 80), q.uniform(0.08, 0.26), q.uniform(0.4, 1)) for _ in range(1500)]; return c, mix(full(s, (206, 202, 200)), (255, 140, 50), (s.n(0.03, 77, 1) > 1.1) * 1.0), np.clip(o.im, 0, 1)
def aizen(s):
    r, x, y = s.off(0, 48); th = np.arctan2(y, x); k = 12; q = np.abs(((th / (2 * math.pi / k)) % 1) - 0.5) * 2 * math.pi / k; u, v = r * np.cos(q), r * np.sin(q); rnd = np.random.default_rng(4); P = np.stack([rnd.uniform(0, 150, 210) ** 1.0, rnd.uniform(-2, 42, 210)], 1)
    from scipy.spatial import cKDTree; d, i = cKDTree(P).query(np.stack([u, v], -1).reshape(-1, 2), k=2); e = (d[:, 1] - d[:, 0]).reshape(H, W); i = i[:, 0].reshape(H, W); tone = rnd.uniform(0, 1, 210)[i]; hue = rnd.uniform(0, 1, 210)[i]; ang = rnd.uniform(0, 6.28, 210)[i]; sheen = 0.5 + 0.5 * np.sin(u * 0.32 * np.cos(ang) + v * 0.32 * np.sin(ang) + ang); base = mix(mix(full(s, (54, 40, 108)), (150, 116, 224), hue), (236, 232, 255), np.clip(0.15 + 0.55 * tone * sheen + 0.35 * sheen ** 4, 0, 1)); c = base * (0.62 + 0.38 * np.exp(-r / 60))[..., None]; c = mix(c, (255, 255, 255), smooth(0.75, 0.15, e)); c = add(c, (190, 160, 255), 0.25 * smooth(3, 0, e)); c = add(c, (255, 250, 255), 0.9 * glow(r, 5) + 0.35 * glow(r, 20)); hor = s.ramp((-20, (150, 140, 190)), (0, (250, 246, 255)), (12, (220, 210, 250))); c = mix(c, hor, smooth(12, -1, s.el)); 
    o = Ink(); [o.poly([(a, el + h), (a + w, el), (a, el - h), (a - w, el)]) for a, el, h, w in zip(rnd.uniform(-180, 180, 130), rnd.uniform(4, 70, 130), rnd.uniform(0.5, 2.6, 130), rnd.uniform(0.25, 0.9, 130))]; return c, mix(full(s, (196, 176, 255)), (255, 255, 255), np.clip(0.5 + 0.5 * s.n(0.05, 6, 2), 0, 1)), 0.8 * np.clip(o.im, 0, 1)
def town(s, seed, tall, step, slope=True):
    b, lit = Ink(), Ink(); r = np.random.default_rng(seed); a = -180.0
    while a < 180:
        q = r.uniform(*step); h = r.uniform(*tall); b.poly([(a, -4), (a, h), (a + q, h), (a + q, -4)])
        if slope: b.poly([(a - 0.6, h), (a + q / 2, h + q * r.uniform(0.35, 0.6)), (a + q + 0.6, h)])
        for i in range(int(q / 1.1)):
            for j in range(int((h + 1) / 1.3)): r.random() < 0.38 and lit.poly([(a + 0.4 + 1.1 * i, j * 1.3 - 0.4), (a + 0.4 + 1.1 * i, j * 1.3 + 0.35), (a + 0.95 + 1.1 * i, j * 1.3 + 0.35), (a + 0.95 + 1.1 * i, j * 1.3 - 0.4)], r.uniform(0.4, 1))
        a += q * r.uniform(0.92, 1.0)
    return b.im, lit.im
def lamplighter(s):                                                                                              # the Starcaller's, which used to be the Lamplighter's
    c = s.ramp((-20, (30, 16, 30)), (0, (255, 150, 84)), (3, (206, 88, 86)), (11, (104, 48, 104)), (28, (40, 28, 88)), (58, (16, 16, 54)), (90, (8, 8, 32))); n = s.n(0.42, 5, 5, (1, 2.4, 1)); r, x, y = s.off(0, 74)
    band = np.exp(-(np.abs(s.off(64, 28)[0] - 74 + 7 * s.n(0.5, 8, 4)) / 13) ** 2); c = add(c, (150, 120, 220), 0.42 * band * (0.6 + 0.5 * s.n(0.12, 9, 4)) * smooth(4, 24, s.el)); c = add(c, (240, 240, 255), 0.95 * s.stars(2400, 8)); c = add(c, (255, 250, 236), 0.8 * band * s.stars(2600, 18)); q = np.random.default_rng(5); im, hot, wide = Ink(), Ink(), Ink()
    def fall(az, el0, el1, w, v):                                                                                # they all come out of one place, high up in front
        P = [(az * t, 74 + (el1 - 74) * t) for t in np.linspace((74 - el0) / (74 - el1), 1, 26)]
        for k in range(25): u = (k + 1) / 25; im.line(P[k], P[k + 1], max(1, w * u ** 1.4), v * u ** 1.6); hot.line(P[k], P[k + 1], max(1, 0.45 * w * u ** 1.4), v * u ** 3)
        wide.dot(*P[-1], 0.09 * w, v)
    for _ in range(46): az = q.uniform(-170, 170); e1 = q.uniform(12, 52); fall(az, min(70, e1 + q.uniform(8, 26)), e1, q.uniform(1.2, 5), q.uniform(0.3, 0.9))
    for az, e1, w in ((-34, 15, 13), (24, 27, 10), (58, 9, 9), (-88, 20, 10), (112, 14, 11), (-140, 11, 9)): fall(az, min(68, e1 + 34), e1, w, 1.0)
    a = np.clip(im.im, 0, 1); g = blur(a, 10); c = add(c, (255, 140, 60), 1.1 * g + 0.5 * blur(a, 30)); c = mix(c, (255, 190, 110), a); c = mix(c, (255, 252, 236), np.clip(hot.im, 0, 1)); d = np.clip(wide.im, 0, 1); c = add(c, (255, 200, 130), 2.2 * blur(d, 9) + 1.2 * blur(d, 24)); c = mix(c, (255, 255, 246), d); c = add(c, (255, 244, 220), 0.30 * glow(r, 7) + 0.16 * glow(r, 24))
    c = mix(c, mix(full(s, (70, 34, 62)), (232, 110, 78), smooth(16, 0, s.el)), 0.45 * smooth(0.2, 1.2, n) * smooth(-1, 3, s.el) * smooth(26, 8, s.el))
    for k, az in enumerate((-34, 18, 58, 101, -76, -128, 160)):                                                   # where some have landed already
        h = (15, 7, 9, 12, 8, 13, 7)[k]; dx = np.abs((s.az - az + 180) % 360 - 180 + 1.2 * s.n(0.14, 60 + k, 3)); w = 1.0 + 0.36 * np.maximum(s.el, 0) * (0.35 + 0.65 * smooth(h * 0.4, h, s.el)); pl = smooth(w, w * 0.4, dx) * smooth(h * 1.12, h * 0.8, s.el); c = mix(c, mix(full(s, (255, 150, 70)), (74, 44, 66), smooth(0, h * 0.8, s.el)), 0.85 * pl); c = add(c, (255, 170, 80), 0.9 * np.exp(-(dx / 7) ** 2 - (np.maximum(s.el, 0) / 3.4) ** 2))
    far = ridge(s, 21, -0.5, 5.0, 0.24); c = mix(c, (72, 34, 56), smooth(0.25, -0.2, s.el - far)); near = ridge(s, 31, -1.6, 4.2, 0.13); m = smooth(0.2, -0.2, s.el - near); c = mix(c, (24, 13, 26), m); c = add(c, (255, 128, 58), 0.75 * m * np.exp(-((s.el - near) / 0.35) ** 2)); c = mix(c, (24, 13, 26), smooth(-0.4, -1.2, s.el)); v = s.n(0.05, 71, 2)
    o = smooth(0.3, 1.3, s.n(0.4, 51, 5, (1, 5, 1))) * smooth(1, 7, s.el) * smooth(34, 14, s.el); return c, mix(full(s, (96, 44, 84)), (246, 132, 92), smooth(14, 2, s.el)), 0.6 * o
def gravekeeper(s):
    c = s.ramp((-20, (92, 108, 92)), (0, (206, 216, 192)), (9, (172, 188, 168)), (34, (118, 136, 128)), (90, (66, 82, 84))); c = c * (1 + 0.10 * s.n(0.5, 3, 5, (1, 2.4, 1)))[..., None]; r, x, y = s.off(0, 21); c = add(c, (244, 246, 214), 0.32 * glow(r, 24)); c = mix(c, (244, 246, 220), 0.85 * smooth(6.2, 5.6, r)); q = np.random.default_rng(12)
    for lay, (cnt, h, col) in enumerate(((60, 4.5, (158, 174, 154)), (40, 8, (112, 128, 112)), (22, 13, (52, 64, 56)))):
        im = Ink()
        for k in range(cnt):
            a = q.uniform(-180, 180); a = a if lay < 2 or abs(a) > 12 else a + 24; hh = h * q.uniform(0.5, 1.05); w = hh * q.uniform(0.24, 0.34); t = q.normal(0, 0.10); top = [(a + t * hh + w * math.cos(p) + 0.0, hh - w + w * math.sin(p) * 1.0) for p in np.linspace(math.pi, 0, 12)]; im.poly([(a - w, -3)] + top + [(a + w, -3)])
        def tree(a, e, ang, L, wd):
            if wd < 0.8 or L < 0.5: return
            b = (a + L * math.cos(ang), e + L * math.sin(ang)); im.line((a, e), b, wd); [tree(*b, ang + q.uniform(0.2, 0.7) * m, L * q.uniform(0.6, 0.85), wd * 0.68) for m in (-1, 1)]
        for k in range((7, 6, 5)[lay]): a = q.uniform(-180, 180); a = a if abs(a) > 20 else a + 50; tree(a, -2, math.pi / 2 + q.normal(0, 0.1), h * 0.55, 6 + 4 * lay)
        c = mix(c, col, np.clip(im.im, 0, 1)); fog = smooth(4 + lay, -1, s.el); c = mix(c, (190, 202, 180), 0.55 * fog)
    c = mix(c, (86, 100, 82), smooth(0.2, -0.6, s.el - ridge(s, 44, -2.6, 2.6, 0.2))); o = smooth(-0.1, 1.0, s.n(0.45, 61, 5, (1, 5, 1))) * smooth(-3, 2, s.el) * smooth(26, 6, s.el); return c, full(s, (212, 222, 202)), 0.8 * o
def kite(im, tail, r, az, el, h, tilt, cols):
    q = lambda x, y: (az + (x * math.cos(tilt) - y * math.sin(tilt)) / max(0.35, math.cos(math.radians(el))), el + x * math.sin(tilt) + y * math.cos(tilt)); w = h * 0.62; pts = [q(0, h * 0.6), q(w, 0), q(0, -h), q(-w, 0)]
    for k in range(4): im[cols[k % 2]].poly([pts[k], pts[(k + 1) % 4], q(0, 0)])
    P = [q(0, -h)]; [P.append((P[-1][0] + h * 0.35 * math.sin(i * 1.1 + az), P[-1][1] - h * 0.34)) for i in range(7)]; tail.path(P, max(1, h * 0.5)); [tail.poly([(P[i][0] - h * 0.2, P[i][1] + h * 0.1), (P[i][0] + h * 0.2, P[i][1] - h * 0.1), (P[i][0] + h * 0.2, P[i][1] + h * 0.1), (P[i][0] - h * 0.2, P[i][1] - h * 0.1)]) for i in range(1, 7, 2)]; tail.line(q(0, 0), (az * 0.55, -2), 1, 0.8)
def kite_runner(s):
    c = s.ramp((-20, (206, 160, 140)), (0, (255, 236, 206)), (8, (255, 204, 176)), (28, (244, 150, 146)), (56, (170, 122, 164)), (90, (96, 92, 152))); n = s.n(0.36, 3, 5, (1, 2.6, 1)); n2 = noise3(s.d * A(1, 2.6, 1) + A(0.0, 0.05, 0.02), 0.36, 3, 5).reshape(H, W); c = mix(c, mix(full(s, (232, 140, 150)), (255, 246, 232), np.clip(0.5 + 3 * (n - n2), 0, 1)), 0.85 * smooth(0.0, 0.8, n) * smooth(1, 8, s.el) * smooth(80, 50, s.el)); r, x, y = s.off(0, 10); c = add(c, (255, 230, 170), 0.6 * glow(r, 16)); c = mix(c, (255, 252, 230), smooth(4.4, 4.0, r)); q = np.random.default_rng(8); ims = [Ink() for _ in range(5)]; tail = Ink()
    for k in range(120): kite(ims, tail, q, q.uniform(-180, 180), q.uniform(8, 68), q.uniform(0.7, 2.6) if k < 110 else q.uniform(3.5, 5.5), q.normal(0, 0.45), ((0, 1), (2, 3), (1, 4), (0, 3), (4, 2))[k % 5])
    c = mix(c, (110, 70, 84), 0.55 * np.clip(tail.im, 0, 1))
    for im, col in zip(ims, ((214, 58, 66), (255, 240, 208), (52, 104, 140), (250, 176, 70), (120, 170, 150))): c = mix(c, col, np.clip(im.im, 0, 1))
    c = mix(c, (170, 110, 112), smooth(0.4, -0.3, s.el - ridge(s, 50, -1, 3.8, 0.35))); im = [Ink() for _ in range(5)]; t2 = Ink(); [kite(im, Ink(), q, q.uniform(-180, 180), q.uniform(20, 60), q.uniform(1.0, 2.2), q.normal(0, 0.5), (0, 1)) for _ in range(26)]; return c, mix(full(s, (226, 72, 78)), (255, 244, 216), np.clip(im[1].im, 0, 1)), np.clip(im[0].im + im[1].im, 0, 1)
def bell_ringer(s):
    c = s.ramp((-20, (52, 34, 48)), (0, (246, 184, 104)), (8, (206, 124, 100)), (28, (108, 68, 104)), (60, (48, 34, 72)), (90, (22, 18, 44))); r, x, y = s.off(0, 26); wave = np.exp(-(((r % 9) - 4.5) / 0.55) ** 2) * np.exp(-r / 55); c = add(c, (255, 214, 140), 0.45 * wave + 0.30 * glow(r, 26)); n = s.n(0.33, 4, 5, (1, 2.8, 1)); c = mix(c, (70, 46, 82), 0.75 * smooth(0.0, 0.9, n) * smooth(30, 55, s.el)); q = np.random.default_rng(3); L = [(0, 40, 13.5, 0)] + [(a, q.uniform(24, 50), q.uniform(3, 7.5), 0.25 + 0.4 * q.random()) for a in np.linspace(24, 336, 15) + q.normal(0, 5, 15)]
    for az, el, h, far in sorted(L, key=lambda v: -v[3]):
        rr, X, Y = s.off(az if az < 180 else az - 360, el); t = np.clip((h - Y) / (2 * h), 0, 1); prof = h * (0.36 + 0.20 * smooth(0, 0.3, t) + 0.30 * np.maximum(t - 0.5, 0) ** 1.5 / 0.35 + 0.03 * np.sin(t * 40) * (np.abs(t - 0.55) < 0.08)); near = rr < h * 2.2; m = smooth(0.18, -0.18, np.maximum(np.abs(X) - prof, np.abs(Y) - h)) * near; m = np.maximum(m, smooth(0.15, -0.15, np.hypot(X, Y + h * 1.03) - h * 0.17) * near); crown = np.hypot(X, Y - h * 1.12); m = np.maximum(m, smooth(0.15, -0.15, np.abs(crown - h * 0.15) - h * 0.05) * near); lit = np.clip(0.5 - 0.62 * X / np.maximum(prof, 0.1), 0, 1) ** 1.3; col = mix(full(s, (58, 34, 30)), (255, 208, 120), np.clip(0.06 + 0.75 * lit + 0.10 * noise3(np.stack([X / h, Y / h, 0 * X + az], -1).reshape(-1, 3), 0.2, 8, 3).reshape(H, W), 0, 1)); band = (np.abs(t - 0.24) < 0.012) | (np.abs(t - 0.62) < 0.012) | (np.abs(t - 0.9) < 0.016); col = mix(col, (60, 32, 26), 0.6 * band); rope = smooth(0.12, -0.02, np.abs(X) - 0.02 * h - 0.08) * (Y > h * 1.2) * (rr < 80); c = mix(c, mix(full(s, (54, 34, 40)), (150, 100, 100), far), rope); c = mix(c, mix(col, (150, 100, 108), far), m)
    c = mix(c, (44, 26, 40), smooth(0.3, -0.2, s.el - ridge(s, 34, -1, 5.0, 0.12))); wv = np.exp(-(((r + 4.5) % 9 - 4.5) / 0.3) ** 2) * np.exp(-r / 40) * smooth(4, 12, r); return c, full(s, (255, 226, 160)), 0.35 * wv
def thornwright(s):
    n = s.n(0.3, 3, 4); c = s.ramp((-20, (18, 30, 18)), (0, (206, 214, 130)), (10, (116, 158, 96)), (40, (46, 104, 84)), (90, (24, 66, 66))); c = c * (1 + 0.12 * n)[..., None]; r, x, y = s.off(0, 36); c = add(c, (255, 250, 200), 0.6 * glow(r, 7) + 0.25 * glow(r, 30)); A_ = 24; az = (s.az + 180) / 360 * A_; f = np.abs(az % 1 - 0.5) * 2; k = np.floor(az).astype(int) % A_; pane = np.floor(s.el / 12).astype(int); rnd = np.random.default_rng(5); g = rnd.random((A_, 12))[k, np.clip(pane, 0, 11)]; arch = 0.5 + 0.5 * np.cos(az * 2 * math.pi)
    c = mix(c, (150, 26, 60), 0.62 * (g > 0.80) * smooth(6, 9, s.el)); c = mix(c, (226, 176, 80), 0.40 * ((g > 0.68) & (g <= 0.80)) * smooth(6, 9, s.el)); c = c * (0.8 + 0.3 * smooth(0, 1, 1 - f))[..., None]; w = 0.10 + 0.0009 * s.el; bar = smooth(w, w * 0.5, 1 - f) * (s.el < 80); hoop = smooth(0.62, 0.3, np.abs((s.el + 2.5 * np.sin(np.abs(f) * math.pi)) % 12 - 6)) * (s.el > 4) * (s.el < 82); c = mix(c, (34, 26, 20), np.clip(bar + 0.9 * hoop, 0, 1)); im, lf = Ink(), Ink()
    for j in range(30):
        a, e, ang, wd = rnd.uniform(-180, 180), -2.0, math.pi / 2 + rnd.normal(0, 0.3), rnd.uniform(4, 11)
        while e < 78 and wd > 1:
            ang += rnd.normal(0, 0.13) + 0.02 * (math.pi / 2 - ang); st = 1.0; b = (a + st * math.cos(ang) / max(0.3, math.cos(math.radians(e))), e + st * math.sin(ang)); im.line((a, e), b, wd); rnd.random() < 0.5 and (lambda u, z: lf.poly([b, (b[0] + z * math.cos(u) - 0.5 * z * math.sin(u) * 0.6, b[1] + z * math.sin(u) + 0.5 * z * math.cos(u) * 0.6), (b[0] + 1.9 * z * math.cos(u), b[1] + 1.9 * z * math.sin(u)), (b[0] + z * math.cos(u) + 0.5 * z * math.sin(u) * 0.6, b[1] + z * math.sin(u) - 0.5 * z * math.cos(u) * 0.6)], rnd.uniform(0.5, 1)))(ang + rnd.choice((-1, 1)) * 1.0, rnd.uniform(0.5, 1.2)); a, e = b; wd *= 0.988
    c = mix(c, (30, 24, 16), np.clip(im.im, 0, 1)); c = mix(c, mix(full(s, (20, 56, 26)), (110, 170, 70), np.clip(lf.im * 1.2 - 0.3, 0, 1)), np.clip(lf.im * 2, 0, 1)); fl = Ink(); [fl.dot(rnd.uniform(-180, 180), rnd.uniform(3, 56), rnd.uniform(0.35, 0.95), rnd.uniform(0.5, 1)) for _ in range(120)]; c = mix(c, mix(full(s, (120, 10, 40)), (255, 100, 130), np.clip(fl.im, 0, 1)), np.clip(fl.im * 2, 0, 1)); c = mix(c, (16, 26, 14), smooth(0.4, -0.3, s.el - ridge(s, 9, -1, 5, 0.05)))
    ray = smooth(0.2, 1.0, noise3(np.stack([np.cos(np.arctan2(y, x) * 1), np.sin(np.arctan2(y, x)), 0 * x], -1).reshape(-1, 3), 0.10, 5, 3).reshape(H, W)) * np.exp(-r / 40) * smooth(3, 10, r); return c, full(s, (255, 250, 200)), 0.42 * ray
def wirewalker(s):
    c = s.ramp((-20, (12, 14, 22)), (0, (112, 104, 66)), (6, (66, 66, 64)), (24, (32, 36, 50)), (90, (10, 12, 22))); n = s.n(0.4, 6, 5, (1, 2.6, 1)); c = mix(c, (76, 78, 72), 0.45 * smooth(0, 1, n) * smooth(60, 10, s.el))
    for seed, tall, step, col, k in ((5, (4, 17), (2.4, 5), (44, 46, 54), 0.5), (6, (2, 11), (3.5, 8), (16, 18, 26), 1.0)): b, l = town(s, seed, tall, step, False); c = mix(c, col, np.clip(b, 0, 1)); c = mix(c, (255, 226, 120), k * 0.85 * np.clip(l, 0, 1)); c = add(c, (255, 200, 80), 0.4 * k * blur(l, 5))
    p, w, hot = Ink(), Ink(), Ink(); rnd = np.random.default_rng(4); T = np.arange(-180, 180, 30) + 15.0; hs = [rnd.uniform(26, 44) for _ in T]
    for a, h in zip(T, hs):
        p.path([(a - 2.6, -2), (a - 0.5, h * 0.72), (a, h), (a + 0.5, h * 0.72), (a + 2.6, -2)], 4); [p.line((a - 2.4 * (1 - j / 9), h * 0.72 * j / 9), (a + 2.2 * (1 - (j + 1) / 9), h * 0.72 * (j + 1) / 9), 2) or p.line((a + 2.4 * (1 - j / 9), h * 0.72 * j / 9), (a - 2.2 * (1 - (j + 1) / 9), h * 0.72 * (j + 1) / 9), 2) for j in range(8)]; [p.line((a - q, h * z), (a + q, h * z), 4) or [p.line((a + m * q, h * z), (a + m * q, h * z - 1.4), 3) for m in (-1, 1)] for q, z in ((5.0, 0.74), (4.0, 0.86))]
    for i, a in enumerate(T):
        j = (i + 1) % len(T); b = a + 30
        for q, z in ((-5.0, 0.74), (5.0, 0.74), (-4.0, 0.86), (4.0, 0.86)): y0, y1 = hs[i] * z - 1.4, hs[j] * z - 1.4; P = [(a + q + 30 * t, y0 + (y1 - y0) * t - 7 * 4 * t * (1 - t) * (0.7 + 0.1 * abs(q))) for t in np.linspace(0, 1, 26)]; w.path(P, 2); rnd.random() < 0.55 and hot.path(P, 2)
    for k in range(10): P = [(rnd.uniform(-180, 180), 30)]; a0, a1, e0 = rnd.uniform(-180, 180), 0, rnd.uniform(40, 74); hot.path([(a0 + 80 * t, e0 - 14 * 4 * t * (1 - t)) for t in np.linspace(0, 1, 40)], 2) if k < 5 else w.path([(a0 + 90 * t, e0 - 10 * 4 * t * (1 - t)) for t in np.linspace(0, 1, 40)], 2)
    c = mix(c, (14, 16, 24), np.clip(p.im + w.im, 0, 1)); c = add(c, (255, 214, 60), 1.3 * blur(hot.im, 3) + 1.6 * blur(hot.im, 13)); c = mix(c, (255, 252, 214), np.clip(hot.im, 0, 1)); o = Ink(); [o.line((a, e), (a + 1.6, e - 0.4), 3, v) for a, e, v in zip(rnd.uniform(-180, 180, 90), rnd.uniform(16, 60, 90), rnd.uniform(0.6, 1, 90))]; return c, mix(full(s, (255, 206, 50)), (255, 255, 236), np.clip(o.im, 0, 1)), np.clip(o.im + 1.6 * blur(o.im, 6), 0, 1)
def tidewright(s):
    c = s.ramp((-20, (8, 40, 66)), (0, (120, 190, 206)), (10, (52, 116, 156)), (34, (18, 50, 96)), (90, (8, 18, 52))); c = add(c, (230, 244, 255), 0.8 * s.stars(1100, 5)); P = lambda x, y, R: np.stack([x / R, y / R, np.sqrt(np.clip(1 - (x * x + y * y) / R / R, 0, 1))], -1).reshape(-1, 3)
    for az, el, R, lo, hi, sd in ((-26, 56, 5.0, (120, 126, 140), (244, 240, 226), 3), (6, 36, 14.0, (46, 120, 150), (214, 255, 250), 7)): r, x, y = s.off(az, el); t = 0.86 - 0.34 * smooth(0.0, 0.7, noise3(P(x, y, R), 0.55, sd, 4).reshape(H, W)) + 0.05 * noise3(P(x, y, R), 0.1, sd + 1, 3).reshape(H, W); c = add(c, hi, 0.55 * np.exp(-np.maximum(r - R, 0) / 8) * (r > R)); c = mix(c, mix(full(s, lo), hi, np.clip(t, 0, 1)), smooth(R + 0.12, R - 0.12, r))
    a = np.radians(s.az)
    for k, (b, hgt, dark, lite) in enumerate(((9, 7, (26, 84, 118), (120, 196, 210)), (5, 6, (14, 58, 92), (84, 164, 190)), (1, 5, (8, 38, 66), (60, 136, 168)))):
        crest = b + hgt * (0.5 + 0.5 * np.sin(a * (3 + k) + 1.3 * k + 0.5 * np.sin(a * 5))) + 1.1 * np.abs(np.sin(a * (17 + 6 * k) + k)) + 0.4 * s.n(0.03, 6 + k, 3); d = crest - s.el; m = smooth(-0.12, 0.12, d); body = mix(full(s, dark), lite, np.clip(np.exp(-d / 3.2) + 0.25 * np.sin(d * 2.4 + 5 * np.sin(a * 9 + k)), 0, 1)); c = mix(c, body, m); foam = np.exp(-(np.maximum(d, 0) / 0.8) ** 2) * m * smooth(-0.6, 0.5, s.n(0.022, 16 + k, 3)); c = mix(c, (244, 254, 255), np.clip(foam + 0.45 * smooth(0.5, 1.4, s.n(0.02, 26 + k, 3)) * np.exp(-np.maximum(d, 0) / 2.2) * m, 0, 1)); 
    r = np.random.default_rng(4); o = Ink(); [o.dot(q * 1.0, e, z, v) for q, e, z, v in zip(r.uniform(-180, 180, 700), 2 + 26 * r.random(700) ** 1.6, r.uniform(0.06, 0.28, 700), r.uniform(0.3, 1, 700))]; return c, full(s, (236, 252, 255)), 0.85 * np.clip(o.im, 0, 1)
def weighmaster(s):
    A_ = 26; az = (s.az + 180) / 360 * A_ + 0.5; f = (az % 1) - 0.5; c = s.ramp((-20, (120, 108, 92)), (0, (255, 240, 204)), (14, (236, 216, 178)), (32, (206, 184, 150)), (90, (150, 128, 108))); r, x, y = s.off(0, 88); n = s.n(0.12, 4, 5, (1, 1, 1)); vein = 1 - smooth(0, 0.05, np.abs(s.n(0.35, 9, 5))); sky_ = s.ramp((0, (255, 250, 226)), (32, (190, 208, 226)), (90, (120, 160, 210))); c = np.where((s.el < 33)[..., None], sky_, c); R = 90 - s.el
    cof = np.abs(((90 - s.el) / 9.5) % 1 - 0.5) * 2; caz = np.abs(f * 2); deep = smooth(0.80, 0.70, np.maximum(cof, caz)); up = s.el >= 44; c = np.where(up[..., None], mix(full(s, (214, 194, 160)), (120, 98, 80), 0.75 * deep), c); c = np.where(up[..., None], mix(c, (255, 222, 130), 0.9 * np.exp(-(np.maximum(cof, caz) - 0.75) ** 2 / 0.0008)), c); c = mix(c, (255, 252, 236), smooth(10.5, 9.8, R)); c = add(c, (255, 244, 206), 0.5 * np.exp(-np.maximum(R - 10, 0) / 14)); c = mix(c, (255, 226, 140), np.exp(-((R - 10.4) / 0.5) ** 2))
    ent = (s.el >= 33) & (s.el < 44); c = np.where(ent[..., None], mix(full(s, (190, 170, 138)), (250, 236, 206), np.clip(0.55 + 0.4 * np.sin((s.el - 33) * 1.7) + 0.05 * n, 0, 1)), c); w = 0.23 * (1 - 0.12 * np.clip(s.el / 30, 0, 1)); cap = (s.el > 29.5) & (s.el < 33); w = np.where(cap, 0.25 + 0.03 * (s.el - 29.5), w); w = np.where(s.el < 2.2, 0.29, w); col = (np.abs(f) < w) & (s.el < 33) & (s.el > -3); u = f / w; fl = 0.86 + 0.14 * np.cos(u * 22); sh = np.clip(0.25 + 0.8 * np.sqrt(np.clip(1 - (u + 0.25) ** 2 * 0.7, 0, 1)), 0, 1) * np.where(cap | (s.el < 2.2), 1, fl); c = np.where(col[..., None], mix(full(s, (112, 96, 84)), (255, 246, 226), np.clip(sh + 0.05 * n, 0, 1)), c); c = mix(c, (200, 160, 84), 0.5 * vein * col); c = np.where((cap & col & (np.abs(s.el - 31) < 0.4))[..., None], A(255, 214, 110), c)
    g = Ink(); g.line((0, 60), (0, 40), 5); g.line((-15, 41.5), (15, 41.5), 8); g.dot(0, 41.5, 1.5); [g.line((m * 15, 41.5), (m * 15 + q, 22), 2) for m in (-1, 1) for q in (-5.4, 0, 5.4)]; [g.poly([(m * 15 + 6.4 * math.cos(t), 22 - 3.2 * max(0, math.sin(t))) for t in np.linspace(0, math.pi, 20)]) for m in (-1, 1)]; gi = np.clip(g.im, 0, 1); c = c * (1 - 0.35 * np.roll(np.roll(blur(gi, 5), 10, 0), 8, 1))[..., None]; c = mix(c, mix(full(s, (150, 98, 24)), (255, 232, 150), np.clip(0.5 + 0.5 * np.sin(s.el * 1.3 + s.az * 0.5), 0, 1)), gi); c = mix(c, (150, 134, 112), smooth(-1.5, -3.5, s.el))
    ray = smooth(0.1, 1, noise3(np.stack([np.sin(np.radians(s.az)), np.cos(np.radians(s.az)), 0 * s.az], -1).reshape(-1, 3), 0.12, 5, 3).reshape(H, W)) * smooth(12, 24, R) * smooth(84, 40, R); return c, full(s, (255, 248, 214)), 0.38 * ray
def wordless(s):
    n = s.n(0.05, 3, 4); fib = s.n(0.02, 4, 3, (1, 5, 1)); c = s.ramp((-20, (232, 228, 218)), (0, (252, 250, 244)), (40, (244, 241, 233)), (90, (232, 228, 220))); c = c * (1 + 0.012 * n + 0.012 * fib)[..., None]
    for k, (b, t, dark, rough) in enumerate(((7, 26, 0.16, 0.22), (3, 18, 0.32, 0.16), (-1, 12, 0.60, 0.12))): h = b + t * np.abs(noise3(np.stack([np.cos(np.radians(s.az)), np.sin(np.radians(s.az)), 0 * s.az + k], -1).reshape(-1, 3), rough, 60 + k, 5).reshape(H, W)); d = h - s.el; m = smooth(-0.15, 0.15, d); wash = dark * (0.35 + 0.65 * np.exp(-np.maximum(d, 0) / (3 + 2 * k))) * smooth(-1.4, 0.6, s.n(0.10, 71 + k, 4, (1, 0.5, 1))) * smooth(-4, 4, s.el - b + 3); c = mix(c, (34, 34, 42), m * wash)
    r, x, y = s.off(0, 38); th = (np.arctan2(y, x) + 2.2) % (2 * math.pi) / (2 * math.pi); rad = 15.5 + 1.2 * np.sin(th * 5) - 1.6 * th; w = (2.6 * smooth(0, 0.06, th) * (1 - 0.72 * th)) * smooth(0.93, 0.86, th); br = noise3(np.stack([(r - rad) * 1.7, th * 1.6, 0 * r], -1).reshape(-1, 3), 0.42, 9, 4).reshape(H, W); dry = smooth(-0.9 + 1.7 * th, 0.2 + 1.7 * th, br + 0.9); c = mix(c, (16, 16, 22), 0.94 * smooth(0.25, -0.2, np.abs(r - rad) - w) * np.clip(dry + 0.25, 0, 1)); q = np.random.default_rng(6); im = Ink(); [im.dot(6 * q.normal(), 38 + 14 * q.normal(), q.uniform(0.08, 0.5), q.uniform(0.4, 0.9)) for _ in range(46)]; c = mix(c, (20, 20, 26), np.clip(im.im, 0, 1)); o = Ink()
    for _ in range(80): a, e, L = q.uniform(-180, 180), q.uniform(10, 72), q.uniform(1.5, 6); g_ = q.uniform(-0.5, 0.5) + q.choice((0, math.pi / 2)); P = [(a + L * t * math.cos(g_), e + L * t * math.sin(g_) + 0.4 * math.sin(t * 3)) for t in np.linspace(0, 1, 8)]; o.path(P, [max(1, int(9 * math.sin(math.pi * (0.15 + 0.8 * i / 7)))) for i in range(8)], q.uniform(0.5, 1))
    return c, full(s, (22, 22, 28)), 0.75 * np.clip(o.im, 0, 1) * smooth(-1.2, 0.3, s.n(0.03, 8, 3))

B = lambda c: np.broadcast_to(A(*c), (G, G, 3)); yx = np.mgrid[0:G, 0:G]; Y, X = yx[0].astype(float), yx[1].astype(float); U, V = X / G * 2 * math.pi, Y / G * 2 * math.pi
flat_ = lambda lo, hi, seed, k=6, a=0.25: mix(B(lo), hi, np.clip(0.45 + a * tile(k, seed, 5), 0, 1))
def g_ichigo(): e, i = cells(34, 3, True); t = np.random.default_rng(4).uniform(0.75, 1.12, 34)[i]; c = flat_((26, 28, 38), (96, 102, 118), 8, 8) * t[..., None] * (0.4 + 0.6 * smooth(0, 16, e))[..., None]; k = smooth(0.030, 0.004, np.abs(tile(3, 12, 5))) * smooth(-0.9, 0.2, tile(3, 15, 2)); return c, 0.95 + 0 * e, mix(B((255, 40, 56)), (255, 226, 220), k), np.clip(k + 0.7 * soft(k, 10) + 0.25 * smooth(4, 0, e), 0, 1)
def g_byakuya():
    r = np.random.default_rng(5); P = [(r.uniform(0, G), r.uniform(0, G), r.uniform(46, 84)) for _ in range(4)]; d = np.full((G, G), 1e9)
    for x, y, q in P: dx, dy = np.abs(X - x), np.abs(Y - y); d = np.minimum(d, np.hypot(np.minimum(dx, G - dx), np.minimum(dy, G - dy)) * (1 + 0.05 * np.sin(np.arctan2(Y - y, X - x) * 3)) - q)
    rows = 0.5 + 0.5 * np.sin(V * 32); near = smooth(150, 110, d); w = near * (0.5 + 0.5 * np.sin(d * 0.196)) + (1 - near) * rows; c = mix(B((176, 160, 164)), (252, 244, 238), np.clip(0.2 + 0.65 * w + 0.10 * tile(120, 6, 2), 0, 1)); st = smooth(2, -2, d); c = mix(c, mix(B((58, 50, 62)), (158, 146, 152), np.clip(0.5 + 0.3 * tile(14, 8, 4) - d / 260, 0, 1)), st); c = c * (1 - 0.4 * smooth(26, 0, d) * (1 - st))[..., None]; return c, 0.93 + 0 * d, B((255, 214, 226)), 0.40 * smooth(0.9, 1.0, w) * (1 - st)
def g_hitsugaya():
    n = tile(5, 3, 5); c = mix(B((6, 26, 38)), (56, 116, 132), np.clip(0.35 + 0.26 * n, 0, 1)); r = np.random.default_rng(6); bub = np.zeros((G, G), np.float32)
    for _ in range(420): x, y, q = int(r.uniform(0, G)), int(r.uniform(0, G)), r.uniform(2, 15) ** 1.0 * r.random() + 2; v = float(r.uniform(0.3, 0.9)); [(cv2.ellipse(bub, (x + a * G, y + b * G), (int(q * 0.7), int(q * 0.55)), 0, 0, 360, 0.35, -1, cv2.LINE_AA), cv2.ellipse(bub, (x + a * G, y + b * G), (int(q), int(q * 0.8)), 0, 0, 360, v, 2, cv2.LINE_AA)) for a in (-1, 0, 1) for b in (-1, 0, 1)]
    e, _ = cells(9, 9); k = smooth(3.4, 0.4, e); fr = smooth(0.4, 1.3, tile(7, 12, 5)); c = mix(c, (226, 244, 248), np.clip(0.75 * bub + k + 0.8 * fr, 0, 1)); return c, 0.93 + 0 * n, B((196, 244, 250)), np.clip(0.5 * k + 0.35 * soft(k, 12) + 0.2 * bub, 0, 1)
def g_yamamoto(): n = tile(4, 5, 5); f = tile(90, 7, 2); c = mix(B((84, 80, 80)), (226, 222, 218), np.clip(0.5 + 0.22 * n + 0.09 * f + 0.10 * np.sin(V * 9 + 2.5 * n), 0, 1)); h = smooth(1.05, 1.7, tile(9, 14, 3)); c = mix(c, (30, 24, 24), 0.85 * smooth(0.7, 1.3, tile(9, 14, 3))); k = h * smooth(0.12, 0.0, np.abs(tile(18, 17, 3))); return c, 0.95 + 0 * n, mix(B((255, 84, 16)), (255, 220, 130), k), np.clip(k + 0.9 * soft(h, 9) * 0.55, 0, 1)
def hexes(nx=8, ny=10):
    w, h = G / nx, G / ny; best = np.full((G, G), 1e9); sec = best.copy(); idx = np.zeros((G, G), int)
    for j in range(-1, ny + 2):
        cy = (j + 0.5) * h; off = 0.5 * w * (j % 2); i = np.floor((X - off) / w); 
        for q in (-1, 0, 1): cx = (i + q + 0.5) * w + off; d = np.hypot((X - cx) / w, (Y - cy) / w); n = d < best; sec = np.where(n, best, np.minimum(sec, d)); idx = np.where(n, ((i + q).astype(int) % nx) + nx * (j % ny), idx); best = np.where(n, d, best)
    return (sec - best) * w, idx
def g_aizen(): e, i = hexes(); r = np.random.default_rng(3); a, t = r.uniform(0, 6.28, 200)[i], r.uniform(0.2, 1, 200)[i]; g = 0.5 + 0.5 * np.sin((X * np.cos(a) + Y * np.sin(a)) * 2 * math.pi / G * 0 + a + 1.1 * tile(5, 6, 3)); c = mix(B((66, 52, 122)), (244, 240, 255), np.clip(0.15 + 0.5 * t + 0.35 * g * t, 0, 1)); c = c * (0.55 + 0.45 * smooth(2, 9, e))[..., None]; k = smooth(5, 1, e); return c, 0.93 + 0 * e, mix(B((168, 120, 255)), (255, 255, 255), k), np.clip(0.8 * k + 0.4 * soft(k, 9), 0, 1)
def g_lamplighter():                                                                                             # burnt ground, and holes in it that are still hot
    n = tile(5, 3, 5); c = mix(B((26, 18, 26)), (112, 86, 88), np.clip(0.36 + 0.2 * n + 0.10 * tile(70, 9, 2), 0, 1)); e, i = cells(70, 14); c = c * (0.62 + 0.38 * smooth(0, 12, e))[..., None]; k = smooth(3.4, 0.6, e) * smooth(-0.3, 0.8, tile(4, 12, 3)); glow_ = k.copy(); r = np.random.default_rng(8)
    for px, py, R in ((250, 300, 150), (760, 200, 92), (640, 720, 176), (150, 800, 84), (930, 560, 70), (420, 560, 58), (880, 930, 98), (400, 960, 50)):
        dx, dy = (X - px + G / 2) % G - G / 2, (Y - py + G / 2) % G - G / 2; d = np.hypot(dx, dy) * (1 + 0.09 * tile(9, 30 + px, 2)); th = np.arctan2(dy, dx); inside = smooth(R, R * 0.86, d); rim = np.exp(-((d - R) / (R * 0.10)) ** 2); lit = 0.5 + 0.5 * np.cos(th + 2.3); rays = np.clip(np.sin(th * 13 + px) + 0.6 * np.sin(th * 29 + py), 0, 1.6) * smooth(R * 2.0, R * 1.02, d) * smooth(R * 0.96, R * 1.04, d)
        c = mix(c, (168, 138, 130), 0.40 * rays); c = mix(c, mix(B((20, 12, 18)), (70, 44, 46), np.clip(d / R, 0, 1)), 0.9 * inside); c = mix(c, mix(B((70, 50, 54)), (212, 180, 164), lit), 0.85 * np.clip(rim, 0, 1)); core = np.exp(-(d / (R * 0.36)) ** 2); web = smooth(0.13, 0.0, np.abs(tile(16, 40 + px, 2))) * smooth(R * 0.92, R * 0.3, d); glow_ = np.maximum(glow_, np.clip(core + 0.9 * web, 0, 1)); c = mix(c, (255, 170, 90), 0.7 * core)
    return c, 0.95 + 0 * n, mix(B((255, 116, 40)), (255, 240, 190), np.clip(glow_, 0, 1) ** 2), np.clip(0.85 * glow_ + 0.55 * soft(glow_, 12), 0, 1)
def g_gravekeeper():
    n = tile(7, 4, 6); moss = smooth(-0.2, 0.5, tile(5, 6, 4)); c = mix(flat_((34, 30, 26), (104, 94, 80), 8, 9), mix(B((40, 58, 34)), (142, 164, 96), np.clip(0.45 + 0.25 * tile(60, 12, 3), 0, 1)), moss); r = np.random.default_rng(3); im = np.zeros((G, G), np.float32)
    for _ in range(24): x, y, q, a = int(r.uniform(0, G)), int(r.uniform(0, G)), r.uniform(14, 44), r.uniform(0, 180); [cv2.ellipse(im, (x + u * G, y + v * G), (int(q), int(q * 0.7)), a, 0, 360, 1.0, -1, cv2.LINE_AA) for u in (-1, 0, 1) for v in (-1, 0, 1)]
    c = c * (1 - 0.5 * np.clip(soft(im, 9) * 1.4 - im, 0, 1))[..., None]; c = mix(c, mix(B((86, 90, 84)), (196, 200, 186), np.clip(0.5 + 0.3 * n, 0, 1)), im); k = smooth(0.03, 0, np.abs(tile(4, 19, 4))) * smooth(0, 0.8, tile(3, 22, 2)); return c, 0.95 + 0 * n, B((180, 240, 180)), np.clip(0.35 * k + 0.4 * soft(k, 8), 0, 1)
def g_kite_runner():
    c = mix(B((214, 172, 140)), (255, 240, 212), np.clip(0.5 + 0.20 * tile(5, 3, 4) + 0.12 * np.sin(V * 14 + 2 * np.sin(U * 2) + tile(4, 6, 2)) + 0.06 * tile(110, 8, 2), 0, 1)); k = np.zeros((G, G)); r = np.random.default_rng(4)
    for a, b in ((1, 2), (2, -1), (3, 1), (-1, 3), (1, -3), (2, 3)): p = (a * X + b * Y + r.uniform(0, G)) % G; k = np.maximum(k, smooth(2.6, 0.8, np.minimum(p, G - p) / math.hypot(a, b)))
    c = c * (1 - 0.35 * np.roll(np.roll(k, 7, 0), 7, 1))[..., None]; c = mix(c, (206, 60, 70), 0.85 * k); return c, 0.92 + 0 * k, B((255, 160, 150)), np.clip(0.55 * k + 0.3 * soft(k, 6), 0, 1)
def g_bell_ringer():
    q = np.hypot((X % 512) - 256, (Y % 512) - 256); th = np.arctan2((Y % 512) - 256, (X % 512) - 256); ed = np.minimum.reduce([X % 512, 511 - X % 512, Y % 512, 511 - Y % 512]); ring = np.maximum.reduce([smooth(5, 2, np.abs(q - v)) for v in (60, 132, 146, 226, 240)]); st = smooth(4, 1.5, np.abs(((th / (math.pi / 12)) % 1) - 0.5) * q * math.pi / 12) * (q > 150) * (q < 222); c = mix(B((78, 50, 30)), (226, 176, 104), np.clip(0.45 + 0.22 * tile(6, 3, 5) + 0.10 * np.sin(q * 0.5), 0, 1)); c = mix(c, (74, 132, 112), 0.55 * smooth(0.4, 1.4, tile(7, 9, 5))); c = c * (1 - 0.6 * np.maximum(ring, st))[..., None] * (0.4 + 0.6 * smooth(1, 8, ed))[..., None]; return c, 0.95 + 0 * q, B((255, 220, 140)), np.clip(0.75 * ring + 0.6 * st + 0.3 * soft(ring, 7), 0, 1)
def g_thornwright():
    v = np.abs(tile(4, 5, 3)); v2 = np.abs(tile(7, 9, 3)); root = np.maximum(smooth(0.16, 0.04, v), 0.8 * smooth(0.10, 0.02, v2)); c = flat_((20, 24, 14), (74, 70, 42), 6, 9); c = c * (1 - 0.55 * smooth(0.34, 0.12, np.minimum(v, v2 * 1.6)))[..., None]; c = mix(c, mix(B((62, 44, 28)), (166, 130, 86), np.clip(1 - v / 0.16, 0, 1)), root); im, al = petals(420, 8, 14, 34); leaf = im[..., [1, 0, 2]] * A(0.85, 0.78, 0.55); al = al * smooth(-0.1, 0.3, tile(5, 14, 3)); c = c * (1 - al[..., None]) + leaf * al[..., None]; k = smooth(0.03, 0.0, v) * smooth(-0.3, 0.5, tile(3, 19, 2)); return c, 0.96 + 0 * v, B((180, 255, 120)), np.clip(0.55 * k + 0.4 * soft(k, 9), 0, 1)
def g_wirewalker():
    r = np.random.default_rng(6); im = np.zeros((G, G), np.float32); N = 16; g = G // N
    for _ in range(26):
        x, y = r.integers(0, N, 2); d = int(r.integers(0, 4))
        for _ in range(r.integers(3, 9)):
            L = int(r.integers(1, 4)); dx, dy = ((1, 0), (0, 1), (-1, 0), (0, -1))[d]; a, b = (x * g + g // 2, y * g + g // 2), ((x + L * dx) * g + g // 2, (y + L * dy) * g + g // 2); [cv2.line(im, (a[0] + u * G, a[1] + v * G), (b[0] + u * G, b[1] + v * G), 1.0, 4, cv2.LINE_AA) for u in (-1, 0, 1) for v in (-1, 0, 1)]; x, y = (x + L * dx) % N, (y + L * dy) % N; d = (d + r.choice((1, 3))) % 4
        cv2.circle(im, (int(x * g + g // 2), int(y * g + g // 2)), 9, 1.0, -1, cv2.LINE_AA)
    c = flat_((24, 26, 34), (82, 86, 96), 5, 6, 0.2); c = c * (1 + 0.14 * tile(150, 4, 2))[..., None]; wide = np.clip(soft(im, 5) * 2.2, 0, 1); c = c * (1 - 0.5 * wide)[..., None]; return c, 0.96 + 0 * im, mix(B((255, 206, 40)), (255, 255, 226), im), np.clip(im + 1.1 * soft(im, 10), 0, 1)
def g_tidewright():
    a = np.sin(V * 5 + 1.6 * np.sin(U * 2) + 1.2 * tile(4, 3, 2)); b = np.sin(V * 11 + 2.2 * np.sin(U * 3 + 1) + 1.6 * tile(6, 7, 2)); c = mix(B((10, 50, 84)), (86, 174, 202), np.clip(0.45 + 0.28 * a + 0.12 * b, 0, 1)); lace = np.exp(-np.abs(tile(12, 11, 2)) * 7) * smooth(0.0, 0.9, a) + 1.0 * smooth(0.90, 0.99, a); lace = np.clip(lace, 0, 1); c = mix(c, (240, 253, 255), 0.85 * lace); return c, 0.93 + 0 * a, B((190, 246, 255)), np.clip(0.45 * lace + 0.25 * smooth(0.7, 1, b), 0, 1)
def g_weighmaster():
    s_ = 256; i = (X // s_ + Y // s_) % 2; d = np.minimum.reduce([X % s_, s_ - 1 - X % s_, Y % s_, s_ - 1 - Y % s_]); v = smooth(0.05, 0, np.abs(tile(4, 5, 6))); w = mix(mix(B((206, 196, 182)), (255, 252, 244), np.clip(0.5 + 0.25 * tile(6, 8, 4), 0, 1)), (150, 134, 122), 0.6 * v); b = mix(flat_((24, 22, 30), (74, 70, 86), 11, 6), (212, 176, 108), 0.7 * v); c = np.where((i == 0)[..., None], w, b); dia = np.abs(X % s_ - 128) + np.abs(Y % s_ - 128); k = np.maximum(smooth(6, 3.5, d), smooth(4, 2, np.abs(dia - 76))); c = mix(c, (236, 190, 92), k); return c, 0.96 + 0 * d, B((255, 218, 120)), np.clip(0.6 * k + 0.3 * soft(k, 8), 0, 1)
def g_wordless():
    c = mix(B((224, 220, 210)), (255, 254, 249), np.clip(0.6 + 0.16 * tile(6, 3, 5) + 0.08 * tile(130, 5, 2), 0, 1)); r = np.random.default_rng(8); im = np.zeros((G, G), np.float32)
    for col in range(8):
        y = r.uniform(0, 60)
        while y < G - 60:
            h = r.uniform(34, 62); cx = col * 128 + 64
            if r.random() < 0.8:
                for _ in range(r.integers(3, 6)): a = (cx + r.uniform(-26, 26), y + r.uniform(0, h)); t = r.choice((0, 0, math.pi / 2, 0.8, 2.3)) + r.normal(0, 0.1); L = r.uniform(12, 44); cv2.line(im, (int(max(4, min(G - 4, a[0] - L / 2 * math.cos(t)))), int(a[1] - L / 2 * math.sin(t))), (int(max(4, min(G - 4, a[0] + L / 2 * math.cos(t)))), int(a[1] + L / 2 * math.sin(t))), 1.0, int(r.integers(3, 8)), cv2.LINE_AA)
            y += h + 14
    fade = smooth(-0.7, 0.9, tile(4, 9, 3)) * smooth(-1.4, 0.2, tile(60, 11, 2)); c = mix(c, (24, 24, 30), 0.75 * im * fade); blot = smooth(1.35, 1.6, tile(6, 17, 3)); c = mix(c, (20, 20, 26), 0.85 * blot); return c, 0.95 + 0 * im, B((255, 255, 255)), 0.12 * smooth(0.6, 1.5, tile(5, 21, 2))

def meteor(w=512, h=64):
    """A falling star on its side, going right."""
    y, x = np.mgrid[0:h, 0:w]; x, y = (x + 0.5) / w, (y + 0.5) / h * 2 - 1; t = np.clip(x / 0.94, 0, 1); body = np.exp(-(y / (0.04 + 0.30 * t ** 1.5)) ** 2) * t ** 1.8 * smooth(1.0, 0.94, x); core = np.exp(-(y / (0.02 + 0.12 * t ** 2)) ** 2) * t ** 4 * smooth(0.985, 0.94, x); head = np.exp(-((x - 0.93) / 0.022) ** 2 - (y / 0.30) ** 2)
    return mix(np.broadcast_to(A(255, 132, 48), (h, w, 3)), (255, 252, 238), np.clip(1.3 * core + head, 0, 1)), np.clip(0.8 * body + core + head, 0, 1) * smooth(1, 0.8, np.abs(y))
def mote(e, n=256):
    y, x = (np.mgrid[0:n, 0:n] + 0.5) / n * 2 - 1; r, th = np.hypot(x, y), np.arctan2(y, x); F = lambda c: np.broadcast_to(A(*c), (n, n, 3)); s_ = lambda d, w=0.02: smooth(w, -w, d); E = lambda a, b: np.hypot(x / a, y / b)
    if e == "ichigo": d = np.abs(x + 0.12 * np.sin(y * 5)) - 0.10 * (1 - y * y); return mix(F((214, 24, 44)), (255, 236, 230), s_(d + 0.05, 0.05)), np.clip(s_(d) * (np.abs(y) < 0.98) + 0.5 * np.exp(-(x / 0.22) ** 2 - (y / 0.7) ** 2), 0, 1)
    if e == "byakuya": d = np.maximum(np.abs(x) - 0.5, np.abs(y) - 0.7); g = np.minimum(np.abs(np.abs(x) - 0.0), np.abs(np.mod(y + 0.23, 0.47) - 0.235)); return mix(F((255, 244, 226)), (92, 56, 62), np.maximum(s_(g - 0.03), smooth(-0.08, -0.05, d))), s_(d)
    if e == "hitsugaya": return F((248, 254, 255)), np.clip(np.exp(-(r / 0.38) ** 2) * 1.2, 0, 1)
    if e == "yamamoto": d = r - 0.55 - 0.16 * np.sin(th * 3 + 1) - 0.10 * np.sin(th * 7); return mix(mix(F((92, 88, 88)), (232, 228, 226), np.clip(0.5 - y, 0, 1)), (255, 130, 40), 0.8 * smooth(-0.14, 0.0, d)), s_(d, 0.03)
    if e == "aizen": d = np.maximum(np.abs(x) * 0.866 + np.abs(y) * 0.5, np.abs(y)) - 0.7; return mix(mix(F((120, 90, 214)), (250, 246, 255), np.clip(0.5 + 0.6 * np.sin((x + y) * 3), 0, 1)), (255, 255, 255), smooth(-0.08, -0.03, d)), 0.85 * s_(d)
    if e == "lamplighter": q = np.minimum(np.abs(x), np.abs(y)); return mix(F((255, 150, 60)), (255, 253, 236), np.exp(-(r / 0.22) ** 2)), np.clip(np.exp(-(r / 0.13) ** 2) + 0.9 * np.exp(-(q / 0.03) ** 2) * smooth(0.95, 0.05, r) ** 2 + 0.35 * np.exp(-(r / 0.42) ** 2), 0, 1)
    if e == "gravekeeper": w = 0.40 * np.sin(np.clip((x + 0.9) / 1.8, 0, 1) * math.pi) ** 0.8 * (1 + 0.14 * np.sin(x * 22)); m = y - 0.12 * np.sin(x * 3); return mix(F((74, 64, 40)), (176, 160, 96), np.clip(0.6 - 1.2 * np.abs(m), 0, 1)) * (1 - 0.4 * s_(np.abs(m) - 0.015))[..., None], s_(np.abs(m) - w)
    if e == "kite_runner": yy = y + 0.12; d = np.abs(x) / 0.6 + np.where(yy < 0, -yy / 0.6, yy / 0.95) - 1; q = (x * yy > 0); return np.where(q[..., None], F((226, 60, 70)), F((255, 240, 208))) * (1 - 0.5 * s_(np.minimum(np.abs(x), np.abs(yy)) - 0.025))[..., None], s_(d * 0.6)
    if e == "bell_ringer": return mix(F((255, 190, 90)), (255, 250, 220), smooth(0.05, 0, np.abs(r - 0.7))), np.clip(s_(np.abs(r - 0.7) - 0.03) + 0.6 * s_(np.abs(r - 0.42) - 0.02) + 0.3 * np.exp(-(np.abs(r - 0.7) / 0.12) ** 2), 0, 1)
    if e == "thornwright": w = 0.44 * np.sin(np.clip((x + 0.95) / 1.9, 0, 1) ** 0.8 * math.pi); rib = np.minimum(np.abs(y), np.abs(np.mod(x - np.abs(y) * 0.8, 0.28) - 0.14) + 0.02); return mix(F((36, 92, 34)), (166, 216, 96), np.clip(0.55 - y, 0, 1)) * (1 - 0.35 * s_(rib - 0.025))[..., None], s_(np.abs(y) - w)
    if e == "wirewalker": q = np.minimum(np.abs(x), np.abs(y)); return mix(F((255, 206, 40)), (255, 255, 240), np.exp(-(r / 0.25) ** 2)), np.clip(np.exp(-(r / 0.14) ** 2) + np.exp(-(q / 0.035) ** 2) * smooth(0.95, 0.1, r) + 0.4 * np.exp(-(r / 0.4) ** 2), 0, 1)
    if e == "tidewright": return mix(F((120, 206, 232)), (255, 255, 255), np.maximum(smooth(0.09, 0.0, np.abs(r - 0.72)), np.exp(-(np.hypot(x + 0.3, y + 0.32) / 0.13) ** 2))), np.clip(s_(np.abs(r - 0.72) - 0.045, 0.04) + 0.22 * (r < 0.72) + np.exp(-(np.hypot(x + 0.3, y + 0.32) / 0.13) ** 2), 0, 1)
    if e == "weighmaster": return mix(mix(F((160, 104, 24)), (255, 236, 160), np.clip(0.55 - 0.45 * (x + y), 0, 1)), (150, 96, 24), 0.7 * np.maximum(smooth(0.03, 0.01, np.abs(r - 0.6)), s_(np.maximum(np.abs(x) - 0.05, np.abs(y) - 0.34)) + 0 * r)), s_(r - 0.76)
    d = np.maximum(np.abs(x * 0.98 + y * 0.17) - 0.5, np.abs(y * 0.98 - x * 0.17) - 0.72); u, v = x * 0.98 + y * 0.17, y * 0.98 - x * 0.17; return mix(mix(F((206, 202, 192)), (255, 255, 252), np.clip(0.8 - 0.5 * u, 0, 1)), (24, 24, 30), 0.85 * s_(np.maximum(np.abs(u) - 0.34 + 0.2 * (v > 0.2), np.abs(np.mod(v + 0.1, 0.4) - 0.2) - 0.045)) * (np.abs(v) < 0.55)), s_(d)
if __name__ == "__main__":
    out = sys.argv[1] + "/assets/ssbleach/textures/domain/"; s = Sky(); want = sys.argv[2:] or NAMES
    for e in want:
        c, oc, oa = globals()[e](s); save(out + f"sky_{e}.png", c); save(out + f"over_{e}.png", oc, oa); c, a, lc, la = globals()["g_" + e](); save(out + f"ground_{e}.png", c, a); save(out + f"lines_{e}.png", lc, la); save(out + f"mote_{e}.png", *mote(e)); print(e, flush=True)
    if "lamplighter" in want: save(out + "meteor.png", *meteor())
    F = os.environ.get("BRUSH")
    if F: D.GLYPHS = GLYPHS; D.glyphs(out, F)
