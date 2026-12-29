"""The sky, the ground and the air round the forms past Bankai.
BRUSH=<yuji-boku files> python3 tools/formworld.py src/main/resources [names]"""
import math, os, sys
import numpy as np, cv2
import domain as D
from callworlds import *
from callworlds import Ink, blur, full, B, X, Y, G, H, W, flat_, put, chain_
from domain import Sky, save, glow, add, ridge, tile, cells, soft, mix, smooth
NAMES = ("vasto_lorde", "hell", "segunda")
GLYPHS = dict(zip(NAMES, "王獄翼"))

def vasto_lorde(s):
    """A white desert under a black sun, and every other king that ever stood there."""
    n = s.n(0.34, 5, 6, (1, 2.2, 1)); c = s.ramp((-20, (54, 74, 62)), (0, (206, 236, 206)), (4, (116, 176, 142)), (16, (40, 88, 76)), (42, (12, 32, 34)), (90, (4, 9, 13))); c = c * (1 + 0.34 * n * smooth(1, 16, s.el))[..., None]; c = add(c, (190, 255, 214), 0.9 * s.stars(1500, 5) * smooth(10, 34, s.el))
    r, x, y = s.off(0, 38); th = np.arctan2(y, x); ray = 0.55 + 0.45 * np.sin(th * 23 + 3 * np.sin(th * 7)) * np.sin(th * 11 + 1); c = add(c, (120, 255, 170), 0.62 * glow(np.maximum(r - 17, 0), 20) * (0.6 + 0.6 * ray)); c = add(c, (226, 255, 226), 0.95 * np.exp(-(np.maximum(r - 17.2, 0) / 1.6) ** 2)); c = mix(c, (3, 8, 9), smooth(17.4, 16.9, r)); c = add(c, (40, 110, 80), 0.6 * smooth(17, 9, r) * smooth(-0.4, 1.2, s.n(0.10, 21, 5)) * (r < 17) * smooth(0, 14, y + 6)); q = np.random.default_rng(31)
    for lay, (cnt, h, col, lit, fade) in enumerate(((44, 8, (104, 160, 132), (176, 226, 190), 0.5), (24, 15, (48, 92, 78), (150, 214, 170), 0.22), (11, 27, (14, 30, 30), (120, 200, 150), 0.0))):    # great bones, and the thrones made out of them
        I, L_ = Ink(), Ink()
        for k in range(cnt):
            a = -180 + 360 * (k + q.uniform(0.15, 0.85)) / cnt; a = a if lay < 1 or abs(a) > (0, 24, 40)[lay] else a + 48 * (1 if a > 0 else -1); hh = h * q.uniform(0.6, 1.1); w = hh * 0.26
            if k % 3 == 0:                                                                                       # a throne, with a crown standing over it and nobody in it
                I.poly([(a - w, -3), (a - w * 0.9, hh * 0.72), (a - w * 0.5, hh * 0.74), (a - w * 0.5, hh * 0.32), (a + w * 0.5, hh * 0.32), (a + w * 0.5, hh * 0.74), (a + w * 0.9, hh * 0.72), (a + w, -3)]); I.poly([(a - w * 0.62, 0), (a - w * 0.72, hh * 0.86), (a, hh), (a + w * 0.72, hh * 0.86), (a + w * 0.62, 0)])
                for j in range(7): b = -0.72 + 0.24 * j; I.path([(a + b * w, hh * 0.9), (a + b * w * 1.7, hh * (1.24 - 0.16 * abs(b)))], [max(2, int(hh * 0.42)), max(1, int(hh * 0.2))])
                L_.path([(a + w * 0.72, hh * 0.86), (a + w * 0.62, 0)], 2 + lay)
            else:
                m = q.choice((-1, 1)); P = [(a, -2), (a + m * w * 0.5, hh * 0.5), (a + m * w * 1.5, hh * 0.86), (a + m * w * 2.6, hh * 0.92)]; Q = np.array(P); T = np.linspace(0, 1, 14); C_ = [tuple(sum(math.comb(3, i) * (1 - t) ** (3 - i) * t ** i * Q[i] for i in range(4))) for t in T]; I.path(C_, [max(1, int(hh * 1.35 * (1 - t) ** 0.7 + 2)) for t in T]); L_.path([(u + 0.1 * w, v) for u, v in C_], [max(1, int(hh * 0.22 * (1 - t))) for t in T])
        i_ = np.clip(I.im, 0, 1); c = mix(c, mix(full(s, col), lit, 0.16 + 0.24 * np.clip(s.n(0.05, 40 + lay, 3), 0, 1)), i_); c = mix(c, lit, 0.6 * np.clip(L_.im, 0, 1)); c = mix(c, (190, 226, 196), fade * smooth(7, 0, s.el))
    d1, d2 = ridge(s, 9, -1.6, 4.4, 0.5), ridge(s, 19, -2.4, 3.0, 0.7); c = mix(c, mix(full(s, (120, 156, 134)), (232, 250, 226), smooth(-2, 0.2, s.el - d1)), smooth(0.15, -0.1, s.el - d1)); c = mix(c, mix(full(s, (150, 178, 156)), (250, 255, 240), smooth(-1.6, 0.1, s.el - d2)), smooth(0.15, -0.1, s.el - d2))
    o = smooth(0.3, 1.3, s.n(0.34, 51, 5, (1, 6, 1))) * smooth(-1, 4, s.el) * smooth(40, 12, s.el); return c, full(s, (196, 240, 206)), 0.55 * o

def hell(s):
    """There's a floor to it, and that's the sky."""
    n = s.n(0.30, 5, 6, (1, 1.7, 1)); c = s.ramp((-20, (120, 26, 6)), (-0.5, (255, 190, 90)), (2, (255, 116, 34)), (9, (166, 40, 16)), (26, (74, 16, 14)), (56, (30, 8, 12)), (90, (12, 4, 8))); c = c * (1 + 0.5 * n * smooth(0, 14, s.el))[..., None]; q = np.random.default_rng(47)
    crack = smooth(0.055, 0.0, np.abs(s.n(0.55, 11, 4))) * smooth(26, 50, s.el); c = add(c, (255, 110, 30), 0.95 * crack + 0.65 * blur(crack, 8)); r, x, y = s.off(0, 60)
    for lay, (cnt, h, col, edge, fade) in enumerate(((60, 24, (96, 26, 18), (255, 120, 50), 0.35), (34, 38, (48, 14, 14), (255, 104, 40), 0.12), (17, 52, (16, 8, 10), (240, 84, 30), 0))):               # a city, hung upside down by its foundations
        I = Ink()
        for k in range(cnt):
            a = -180 + 360 * (k + q.uniform(0.1, 0.9)) / cnt; a = a if lay < 1 or abs(a) > (0, 14, 32)[lay] else a + 34 * (1 if a > 0 else -1); L = h * q.uniform(0.45, 1.1); w = q.uniform(1.8, 4.2) * (1 + 0.5 * lay); t0 = 92; y1 = 88 - L
            I.poly([(a - w, t0), (a - w, y1 + 8), (a - w * 0.55, y1 + 8), (a - w * 0.55, y1 + 4), (a, y1), (a + w * 0.55, y1 + 4), (a + w * 0.55, y1 + 8), (a + w, y1 + 8), (a + w, t0)])
        i_ = np.clip(I.im, 0, 1); win = (np.sin(s.az * 7.0) > 0.35) * (np.sin(s.el * 5.2) > 0.45) * (s.n(0.02, 60 + lay, 2) > 0.2); c = mix(c, full(s, col) * (0.85 + 0.3 * n)[..., None], i_); c = mix(c, (255, 176, 80), 0.8 * i_ * win * (lay > 0)); c = mix(c, edge, 0.75 * np.clip(i_ - np.roll(i_, -5, 0), 0, 1)); c = mix(c, (170, 44, 20), fade * smooth(50, 10, s.el))
    far, hf = Ink(), Ink()
    for k in range(13): a = -168 + 28 * k + q.uniform(-6, 6); a = a if abs(a) > 16 else a + 30; e = q.uniform(12, 24); chain_(far, hf, [(a - 3, 84), (a, 52), (a + 1, e)], 1.4, 6); far.poly([(a - 2.4, e), (a + 4.4, e), (a + 3.6, e - 5.5), (a - 1.6, e - 5.5)]); hf.poly([(a - 1.6, e - 1.2), (a + 3.6, e - 1.2), (a + 3.0, e - 4.6), (a - 1.0, e - 4.6)], 0.8)
    F_ = np.clip(far.im, 0, 1); c = mix(c, (16, 8, 10), F_); c = mix(c, (255, 130, 50), 0.6 * np.clip(hf.im, 0, 1)); D_ = Ink(); D_.poly([(-17, -3), (-17, 26), (-12, 36), (0, 42), (12, 36), (17, 26), (17, -3)]); K_ = Ink(); K_.poly([(-13.6, -3), (-13.6, 25), (-9.6, 33), (0, 37.6), (9.6, 33), (13.6, 25), (13.6, -3)])
    d_, k_ = np.clip(D_.im, 0, 1), np.clip(K_.im, 0, 1); c = add(c, (255, 120, 40), 0.8 * blur(d_, 26) * (1 - d_)); c = mix(c, (22, 10, 10), d_); hot = s.ramp((-20, (255, 246, 210)), (2, (255, 238, 170)), (18, (255, 150, 60)), (38, (200, 54, 20))); jaw = Ink()
    for k in range(9): a = -11.6 + 2.9 * k; jaw.poly([(a - 1.4, 38), (a, 38 - 13.5 - 2 * abs(math.sin(k * 2.1)) + 0.4 * abs(k - 4) * -1), (a + 1.4, 38)]); jaw.poly([(a - 1.4, -3), (a, 7 + 3 * abs(math.sin(k * 1.7))), (a + 1.4, -3)])      # it's a door. It has teeth, which should tell you something
    c = mix(c, hot * (0.8 + 0.25 * n)[..., None], k_); c = mix(c, (26, 10, 10), k_ * np.clip(jaw.im, 0, 1)); land = smooth(0.2, -0.2, s.el - ridge(s, 9, -1.8, 3.4, 0.22)); c = mix(c, (24, 8, 8), land * (1 - k_)); em = Ink(); [em.dot(q.uniform(-180, 180), q.uniform(0, 80), q.uniform(0.10, 0.42), q.uniform(0.4, 1)) for _ in range(520)]
    E = np.clip(em.im, 0, 1); return c, mix(full(s, (255, 116, 34)), (255, 236, 170), E), np.clip(0.95 * E + 0.6 * blur(E, 5), 0, 1)

def segunda(s):
    """A black lake at night, and a moon that something flew through."""
    n = s.n(0.34, 5, 6, (1, 2.4, 1)); c = s.ramp((-20, (4, 8, 22)), (0, (96, 142, 224)), (3, (48, 82, 164)), (14, (18, 32, 92)), (44, (7, 11, 42)), (90, (2, 3, 16))); c = c * (1 + 0.42 * n * smooth(1, 14, s.el))[..., None]; c = add(c, (206, 226, 255), s.stars(2600, 9) * smooth(6, 26, s.el)); q = np.random.default_rng(61)
    r, x, y = s.off(0, 40); gap = np.abs(x * 0.86 + y * 0.5 + 1.4 * np.sin(y * 0.42)) - 1.5; sh = np.sign(x * 0.86 + y * 0.5); r2 = np.hypot(x - 1.9 * sh * 0.86, y - 1.9 * sh * 0.5 + 0.9 * sh); body = smooth(21.4, 20.9, r2) * smooth(-0.2, 0.3, gap); tx = s.n(0.10, 21, 5); c = add(c, (110, 160, 255), 0.62 * glow(np.maximum(r - 20, 0), 24)); moon = mix(full(s, (132, 168, 236)), (248, 252, 255), np.clip(0.72 + 0.24 * tx - 0.35 * smooth(-6, -21, y), 0, 1)); c = mix(c, moon, body); c = add(c, (190, 220, 255), 0.9 * np.exp(-(gap / 0.5) ** 2) * (r2 < 21.4))
    bits = Ink()
    for k in range(120): t = q.uniform(-24, 24); o = q.normal(0, 1.5); bits.dot((t * 0.5 + o * 0.86) / math.cos(math.radians(40)) * -1 * -1 * (1 if k % 2 else 1), 40 - t * 0.86 + o * 0.5, q.uniform(0.12, 0.8))
    c = mix(c, (196, 216, 250), np.clip(bits.im, 0, 1)); W_ = Ink()
    for m in (1, -1):                                                                                            # clouds, that are wings if you look twice
        for k in range(26):
            t = k / 25; bx, by = m * (24 + 66 * t), 26 + 36 * math.sin(math.pi * (0.10 + 0.62 * t)); L = 15 + 26 * math.sin(math.pi * (0.2 + 0.7 * t)); an = math.radians(-92 + 62 * t ** 1.4); ex, ey = bx + m * L * math.cos(an) * 1.2, by + L * math.sin(an); w = 1.8; W_.poly([(bx - w, by), (bx + (ex - bx) * 0.6 - w * 1.3, by + (ey - by) * 0.6), (ex, ey), (bx + (ex - bx) * 0.6 + w * 1.3, by + (ey - by) * 0.6), (bx + w, by)], 0.65 + 0.35 * (k % 2))
    w_ = np.clip(W_.im, 0, 1); c = mix(c, mix(full(s, (6, 9, 28)), (40, 62, 128), np.clip(0.30 + 0.5 * n, 0, 1)), 0.88 * smooth(0.1, 0.7, w_)); c = add(c, (120, 164, 255), 0.42 * np.clip(w_ - np.roll(w_, 4, 0), 0, 1))
    P_ = Ink()
    for k in range(46): a, h = q.uniform(-180, 180), q.uniform(3, 17); w = 0.30 * h ** 0.6; a = a if abs(a) > 22 else a + 30 * (1 if a > 0 else -1); P_.poly([(a - w, -3), (a - w * 0.8, h * 0.93), (a - w * 1.5, h * 0.95), (a - w * 1.4, h), (a + w * 1.4, h * q.uniform(0.86, 1)), (a + w * 0.8, h * 0.9), (a + w, -3)])
    c = mix(c, (9, 14, 38), np.clip(P_.im, 0, 1)); c = add(c, (120, 164, 255), 0.4 * np.clip(np.clip(P_.im, 0, 1) - np.roll(np.clip(P_.im, 0, 1), 3, 1), 0, 1)); path = np.exp(-(s.az / (5 + 2.2 * np.abs(s.el))) ** 2) * (0.5 + 0.5 * np.sin(s.el * 9 + 3 * np.sin(s.az * 0.6))); c = mix(c, full(s, (8, 14, 40)) * 1.0, smooth(0.1, -0.2, s.el)); c = add(c, (150, 190, 255), 0.75 * path * (s.el < 0)); c = add(c, (170, 204, 255), 0.6 * np.exp(-(s.el / 0.35) ** 2))
    F = Ink()
    for k in range(130): a, e, z, t = q.uniform(-180, 180), q.uniform(0, 78), q.uniform(0.8, 2.6), q.uniform(0, 6.28); ca, sa = math.cos(t), math.sin(t); g = lambda u, v: (a + (u * ca - v * sa) / max(0.3, math.cos(math.radians(e))), e + u * sa + v * ca); F.poly([g(-z, 0), g(-z * 0.3, z * 0.26), g(z * 0.7, z * 0.16), g(z, 0), g(z * 0.5, -z * 0.18), g(-z * 0.4, -z * 0.2)], q.uniform(0.6, 1))
    f_ = np.clip(F.im, 0, 1); return c, mix(full(s, (5, 8, 24)), (110, 146, 240), np.clip(f_ - np.roll(f_, 3, 0), 0, 1)), 0.92 * f_

def g_vasto_lorde():
    n, m = tile(3, 3, 6), tile(5, 7, 4); du = 0.5 + 0.5 * np.sin(Y * 2 * math.pi / G * 26 + 3.2 * n + 1.4 * m); c = mix(B((132, 150, 130)), (250, 253, 236), np.clip(0.30 + 0.42 * du + 0.14 * n + 0.06 * tile(120, 9, 1), 0, 1)); e, i = cells(16, 12); k = smooth(2.6, 0.5, e) * smooth(-0.3, 0.6, tile(3, 31, 3)); c = mix(c, (24, 46, 38), 0.85 * k); r = np.random.default_rng(5); hi, sh = np.zeros((G, G)), np.zeros((G, G))
    for j in range(15):                                                                                          # crowns, that didn't grow any further
        px, py, R, a0 = r.uniform(0, G), r.uniform(0, G), r.uniform(30, 58), r.uniform(0, 6.28); dx, dy = (X - px + G / 2) % G - G / 2, (Y - py + G / 2) % G - G / 2; d, th = np.hypot(dx, dy), np.arctan2(dy, dx) - a0; sp = np.abs(np.mod(th * 7 / (2 * math.pi), 1) - 0.5) * 2; band = smooth(0.17, 0.05, np.abs(d / R - 0.62)); tine = smooth(0.0, 0.18, 0.55 * (1 - (d / R - 0.62) / 0.55) - sp) * (d > R * 0.62) * (d < R * 1.17); h = np.clip(np.maximum(band, tine), 0, 1); hi = np.maximum(hi, h * (0.6 + 0.4 * np.cos(th + 0.6))); sh = np.maximum(sh, np.roll(h, (7, 6), (0, 1)))
    on = smooth(0.05, 0.25, hi); c = c * (1 - 0.5 * np.clip(soft(sh, 4), 0, 1) * (1 - on))[..., None]; c = mix(c, mix(B((92, 78, 54)), (255, 248, 220), np.clip(hi, 0, 1)), on); return c, 0.95 + 0 * n, mix(B((60, 255, 150)), (230, 255, 224), k), np.clip(0.95 * k + 0.65 * soft(k, 10), 0, 1)
def g_hell():
    e, i = cells(30, 9, True); r = np.random.default_rng(7); t = r.uniform(0.6, 1.15, 30)[i]; n = tile(6, 5, 6); c = mix(B((14, 9, 10)), (92, 62, 54), np.clip(0.26 + 0.24 * n + 0.2 * t + 0.07 * tile(90, 9, 2), 0, 1)) * (0.45 + 0.55 * smooth(1, 14, e))[..., None]; gap = smooth(8, 2.4, e); lava = np.clip(0.55 + 0.45 * tile(9, 21, 4), 0, 1); c = mix(c, mix(B((150, 24, 4)), (255, 200, 90), lava), gap); gl = gap * lava
    for _ in range(30):                                                                                          # gratings, and something's fingers through some of them
        px, py, R = r.uniform(0, G), r.uniform(0, G), r.uniform(22, 44); dx, dy = (X - px + G / 2) % G - G / 2, (Y - py + G / 2) % G - G / 2; d = np.hypot(dx, dy); hole = smooth(R, R - 2, d); bar = smooth(0.35, 0.15, np.abs(np.mod(dx / 9, 1) - 0.5)); c = mix(c, mix(B((255, 130, 40)), (255, 232, 150), smooth(R, 0, d)), hole); c = mix(c, (20, 14, 14), hole * bar); c = mix(c, (130, 116, 112), smooth(3.2, 1.6, np.abs(d - R))); gl = np.maximum(gl, hole * (1 - bar) * 0.9)
    return c, 0.97 + 0 * e, mix(B((255, 84, 16)), (255, 236, 160), np.clip(gl, 0, 1)), np.clip(0.9 * gl + 0.6 * soft(gl, 12), 0, 1)
def g_segunda():
    n = tile(4, 3, 6); w = np.sin(X * 2 * math.pi / G * 9 + 2.4 * tile(4, 13, 4)) * np.sin(Y * 2 * math.pi / G * 12 + 2.2 * tile(4, 17, 4)); c = mix(B((3, 6, 18)), (34, 52, 108), np.clip(0.28 + 0.2 * n + 0.18 * w, 0, 1)); r = np.random.default_rng(11); gl = np.zeros((G, G)); f_ = np.zeros((G, G)); q_ = np.zeros((G, G))
    for _ in range(13): px, py = r.uniform(0, G), r.uniform(0, G); d = np.hypot((X - px + G / 2) % G - G / 2, (Y - py + G / 2) % G - G / 2); gl = np.maximum(gl, sum(smooth(2.6, 0.4, np.abs(d - R)) * (1 - 0.24 * j) for j, R in enumerate((26, 54, 88))) * smooth(130, 60, d))
    for _ in range(26):
        px, py, L, a = r.uniform(0, G), r.uniform(0, G), r.uniform(40, 86), r.uniform(0, 6.28); dx, dy = (X - px + G / 2) % G - G / 2, (Y - py + G / 2) % G - G / 2; u, v = (dx * math.cos(a) + dy * math.sin(a)) / L, (dy * math.cos(a) - dx * math.sin(a)) / L; v = v - 0.12 * u * u; wd = 0.20 * np.clip(1 - u * u, 0, 1) ** 0.6 * (1 - 0.3 * u); m = smooth(0.02, -0.02, np.abs(v) - wd) * (np.abs(u) < 1); f_ = np.maximum(f_, m * (0.45 + 0.35 * np.sin((v + 0.5 * np.abs(u)) * 46))); q_ = np.maximum(q_, smooth(0.018, 0.004, np.abs(v)) * (np.abs(u) < 1.1))
    on = smooth(0.0, 0.1, f_); c = mix(c, mix(B((5, 8, 24)), (92, 116, 196), np.clip(f_, 0, 1)), on); c = mix(c, (190, 214, 255), 0.8 * q_); k = np.clip(0.75 * gl * (1 - on) + 0.7 * q_, 0, 1); return c, 0.92 + 0 * n, mix(B((80, 130, 255)), (232, 242, 255), k), np.clip(k + 0.5 * soft(k, 9), 0, 1)

def mote(e, n=256):
    y, x = (np.mgrid[0:n, 0:n] + 0.5) / n * 2 - 1; r, th = np.hypot(x, y), np.arctan2(y, x); F = lambda c: np.broadcast_to(A(*c), (n, n, 3)); s_ = lambda d, w=0.02: smooth(w, -w, d)
    if e == "vasto_lorde": d = np.max([x * math.cos(a) + y * math.sin(a) - R for a, R in ((0.2, 0.7), (1.3, 0.30), (2.6, 0.62), (3.6, 0.5), (4.6, 0.34), (5.6, 0.6))], axis=0); return mix(mix(F((150, 168, 142)), (255, 255, 240), np.clip(0.55 - 0.7 * y, 0, 1)), (120, 255, 170), smooth(-0.05, 0.0, d) * 0.7), s_(d)
    if e == "hell": q = 0.16 + 0.10 * np.sin(th * 3 + 1); return mix(F((255, 90, 20)), (255, 246, 200), np.exp(-(r / 0.24) ** 2)), np.clip(s_(r - q - 0.10, 0.10) + 0.5 * np.exp(-(r / 0.5) ** 2), 0, 1)
    v = y - 0.16 * x * x; w = 0.30 * np.clip(1 - x * x, 0, 1) ** 0.6 * (1 - 0.3 * x); d = np.abs(v) - w; barb = 0.5 + 0.5 * np.sin((v * np.sign(v) + 0.5 * np.abs(x)) * 40); return mix(mix(F((6, 10, 30)), (84, 110, 200), 0.6 * barb), (200, 220, 255), smooth(0.03, 0.01, np.abs(v))), np.maximum(s_(d), smooth(0.03, 0.015, np.abs(v)) * (np.abs(x) < 0.98))
if __name__ == "__main__":
    out = sys.argv[1] + "/assets/ssbleach/textures/domain/"; s = Sky(); want = sys.argv[2:] or NAMES
    for e in want:
        c, oc, oa = globals()[e](s); save(out + f"sky_{e}.png", c); save(out + f"over_{e}.png", oc, oa); c, a, lc, la = globals()["g_" + e](); save(out + f"ground_{e}.png", c, a); save(out + f"lines_{e}.png", lc, la); save(out + f"mote_{e}.png", *mote(e))
    F = os.environ.get("BRUSH")
    if F: D.GLYPHS = GLYPHS; D.glyphs(out, F)
