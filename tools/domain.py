"""What a Bankai does to the world round it: a sky, a ground, and what drifts in the air, for each element. client/Domain.java draws them.
python3 tools/domain.py src/main/resources [names]"""
import glob, math, os, sys
import numpy as np, cv2
from sculpt import A, noise3, smooth, mix, unit
ELEMENTS = ("flame", "ice", "storm", "wind", "shadow", "moon", "blood", "stone"); GLYPHS = dict(zip(ELEMENTS, "炎氷嵐風影月血岩"))
W, H, LOW = 2048, 1024, -20.0                                                           # a sky goes from straight up to 20 degrees below the horizon
def save(path, rgb, a=None): os.makedirs(os.path.dirname(path), exist_ok=True); im = np.clip(rgb, 0, 255)[..., ::-1]; im = im if a is None else np.dstack([im, np.clip(a, 0, 1) * 255]); im = im + np.random.default_rng(5).uniform(-0.5, 0.5, im.shape); cv2.imwrite(path, np.clip(im + 0.5, 0, 255).astype(np.uint8), [cv2.IMWRITE_PNG_COMPRESSION, 9])
class Sky:
    def __init__(s):
        u, v = np.meshgrid((np.arange(W) + 0.5) / W, (np.arange(H) + 0.5) / H); s.az = (u * 360 + 180) % 360 - 180; s.el = 90 - v * (90 - LOW); a, e = np.radians(s.az), np.radians(s.el); s.d = np.stack([np.cos(e) * np.sin(a), np.sin(e), np.cos(e) * np.cos(a)], -1).reshape(-1, 3)
    def n(s, scale, seed, octaves=4, stretch=(1, 1, 1)): return noise3(s.d * A(*stretch), scale, seed, octaves).reshape(H, W)
    def ramp(s, *stops): e = [q[0] for q in stops]; return np.stack([np.interp(s.el, e, [q[1][k] for q in stops]) for k in range(3)], -1)
    def off(s, az, el):
        """Degrees away from a place in the sky, and sideways and up from it."""
        a, e = math.radians(az), math.radians(el); c = A(math.cos(e) * math.sin(a), math.sin(e), math.cos(e) * math.cos(a)); r = np.degrees(np.arccos(np.clip(s.d @ c, -1, 1))).reshape(H, W); right = A(math.cos(a), 0, -math.sin(a)); up = np.cross(c, right) * -1; up = up if up[1] > 0 else -up; x, y = (s.d @ right).reshape(H, W), (s.d @ up).reshape(H, W); k = r / np.maximum(np.hypot(x, y), 1e-9); return r, x * k, y * k
    def stars(s, count, seed, low=2):
        r = np.random.default_rng(seed); im = np.zeros((H, W)); 
        for _ in range(count):
            el = math.degrees(math.asin(r.uniform(math.sin(math.radians(low)), 1))); x, y = r.uniform(0, W), (90 - el) / (90 - LOW) * H; b = r.uniform(0.2, 1) ** 2.2; sz = 0.7 + 1.1 * b; ex = 1 / max(0.08, math.cos(math.radians(el))); x0, x1, y0, y1 = int(x - 5 * ex), int(x + 5 * ex) + 1, int(y - 5), int(y + 6)
            X, Y = np.meshgrid(np.arange(x0, x1), np.arange(max(0, y0), min(H, y1))); im[Y, X % W] += b * np.exp(-(((X - x) / ex) ** 2 + (Y - y) ** 2) / (2 * sz * sz * 0.5))
        return np.clip(im, 0, 1)
S = None
glow = lambda r, w: np.exp(-(r / w) ** 2)
add = lambda c, col, k: c + A(*col) * k[..., None]
def ridge(s, seed, base, tall, rough): return base + tall * (0.5 + 0.5 * noise3(np.stack([np.cos(np.radians(s.az)), np.sin(np.radians(s.az)), np.zeros_like(s.az)], -1).reshape(-1, 3), rough, seed, 5).reshape(H, W))
def flame(s):
    smoke = s.n(0.34, 1, 5, (1, 2.2, 1)); c = s.ramp((-20, (52, 14, 8)), (-1, (150, 44, 14)), (2, (255, 138, 46)), (10, (196, 58, 20)), (28, (92, 22, 16)), (60, (38, 10, 14)), (90, (18, 6, 12))); c = c * (1 - 0.55 * smooth(-0.1, 0.9, smoke) * smooth(3, 25, s.el))[..., None]; r, x, y = s.off(0, 7)
    c = add(c, (255, 120, 40), 0.75 * glow(r, 46)); disc = smooth(25.2, 24.4, r); band = smooth(-0.2, 0.2, np.sin(np.maximum(y + 26, 0) ** 1.25 * 0.62) + 0.7 - (y + 24) * 0.03); hot = mix(np.broadcast_to(A(255, 104, 30), c.shape), (255, 236, 160), np.clip((y + 25) / 50, 0, 1)); c = mix(c, hot, disc * (0.35 + 0.65 * band)); c = add(c, (255, 190, 90), 0.55 * np.exp(-((r - 25.5) / 1.6) ** 2))
    land = smooth(0.4, -0.2, s.el - ridge(s, 9, -1.5, 5.0, 0.16)); c = mix(c, (26, 8, 8), land); em = s.n(0.05, 4, 2); over = smooth(0.1, 1.1, s.n(0.28, 21, 5, (1, 3.4, 1))) * smooth(2, 14, s.el) * smooth(80, 40, s.el); oc = mix(np.broadcast_to(A(30, 8, 8), c.shape), (255, 110, 36), (smooth(0.35, 0.05, over) * 0.9 * smooth(40, 8, s.el))); return c, oc, over * 0.85
def ice(s):
    c = s.ramp((-20, (206, 226, 240)), (0, (238, 248, 255)), (8, (206, 230, 246)), (30, (128, 178, 220)), (60, (70, 120, 178)), (90, (38, 78, 138))); c = c + 12 * s.n(0.5, 2, 4)[..., None]; r, x, y = s.off(0, 30); c = add(c, (255, 255, 255), 0.9 * glow(r, 3.2) + 0.45 * glow(r, 13) + 0.42 * np.exp(-((r - 22) / 0.8) ** 2) + 0.16 * smooth(22, 23, r) * np.exp(-(r - 22) / 7) + 0.20 * np.exp(-((r - 44) / 1.4) ** 2)); c = add(c, (255, 255, 255), 0.35 * np.exp(-(x / 0.8) ** 2) * np.exp(-np.abs(y) / 16) + 0.22 * np.exp(-(y / 0.7) ** 2) * np.exp(-np.abs(x) / 20))
    for m in (1, -1): c = add(c, (255, 250, 240), 0.8 * glow(np.hypot(x - 22 * m, y), 2.0))
    for k, (b, t, col) in enumerate(((0.5, 12, (176, 204, 226)), (-1.0, 8, (126, 164, 200)))): h = b + t * np.abs(noise3(np.stack([np.cos(np.radians(s.az)), np.sin(np.radians(s.az)), 0 * s.az], -1).reshape(-1, 3), 0.17 - 0.05 * k, 31 + k, 5).reshape(H, W)); face = 0.5 + 0.5 * np.clip(8 * np.gradient(h, axis=1), -1, 1); c = mix(c, mix(np.broadcast_to(A(*col), c.shape), (252, 254, 255), 0.75 * np.clip(cv2.GaussianBlur(face, (0, 0), 1.6), 0, 1)), smooth(0.12, -0.12, s.el - h)); c = mix(c, (214, 230, 242), smooth(1.5, 7, h - s.el))
    a = np.radians(s.az); w = s.n(0.6, 7, 3, (1, 0.05, 1)); o = np.zeros((H, W)); oc = np.zeros_like(c)
    for k, (b, hgt, col) in enumerate(((36, 26, (110, 255, 206)), (50, 24, (130, 190, 255)), (26, 18, (190, 150, 255)))): base = b + 7 * np.sin(a * (3 + k) + 2.1 * k + 1.2 * w) + 3 * np.sin(a * 9 + k); t = (s.el - base) / hgt; fold = 0.55 + 0.45 * np.sin(a * (46 + 14 * k) + 5 * w + 3 * np.sin(a * 7)); q = smooth(-0.04, 0.06, t) * np.exp(-np.maximum(t, 0) * 2.6) * fold * smooth(88, 70, s.el); oc = oc + A(*col) * q[..., None]; o = o + q
    return c, oc / np.maximum(o, 1e-3)[..., None], np.clip(o, 0, 1) * 0.8
def storm(s):
    r, x, y = s.off(0, 38); th = np.arctan2(y, x) + 26 / (r + 9); warp = s.d + 0.22 * np.stack([np.cos(th * 2), np.sin(th * 2), np.cos(th * 3)], -1).reshape(-1, 3) * np.exp(-r.reshape(-1, 1) / 34); n = noise3(warp * A(1, 1.7, 1), 0.36, 3, 6).reshape(H, W); n2 = noise3(warp * A(1, 1.7, 1) + A(0.02, 0.05, 0.02), 0.36, 3, 6).reshape(H, W); lit = np.clip(0.45 + 3.0 * (n - n2), 0, 1)
    c = s.ramp((-20, (24, 24, 40)), (0, (120, 116, 146)), (5, (84, 82, 118)), (25, (46, 46, 78)), (90, (18, 18, 38))); c = mix(c, mix(np.broadcast_to(A(20, 20, 40), c.shape), (128, 128, 172), lit * smooth(-0.5, 0.9, n)), 0.86 * smooth(-0.35, 0.35, n) * smooth(0, 9, s.el)); c = add(c, (255, 226, 130), 0.55 * glow(r, 9) * (0.5 + 0.5 * lit) + 0.10 * glow(r, 34)); c = c * (1 - 0.35 * np.exp(-((r - 20) / 9) ** 2))[..., None]
    c = mix(c, (12, 12, 22), smooth(0.3, -0.2, s.el - ridge(s, 5, -1, 3.4, 0.2))); im = np.zeros((H, W), np.float32); rnd = np.random.default_rng(8)
    def bolt(px, py, ang, L, wd):
        while L > 0 and py < H * 0.83: st = rnd.uniform(9, 24); ang += rnd.normal(0, 0.34) + (math.pi / 2 - ang) * 0.12; qx, qy = px + st * math.cos(ang), py + st * math.sin(ang); cv2.line(im, (int(px * 8), int(py * 8)), (int(qx * 8), int(qy * 8)), 1.0, max(1, round(wd)), cv2.LINE_AA, 3); px, py = qx, qy; L -= st; bolt(px, py, ang + rnd.choice((-1, 1)) * rnd.uniform(0.4, 1.0), L * rnd.uniform(0.2, 0.5), wd * 0.55) if rnd.random() < 0.17 and wd > 1 else None
    for k in range(6): bolt(W * (k + 0.5) / 6 + rnd.uniform(-30, 30), H * rnd.uniform(0.30, 0.45), math.pi / 2, 900, 3.4)
    im[:, :60] *= np.linspace(0, 1, 60); im[:, -60:] *= np.linspace(1, 0, 60); g = im + 1.3 * cv2.GaussianBlur(im, (0, 0), 5) + 2.2 * cv2.GaussianBlur(im, (0, 0), 22); return c, mix(np.broadcast_to(A(255, 214, 96), c.shape), (255, 255, 244), np.clip(im, 0, 1)), np.clip(g, 0, 1)
def wind(s):
    r, x, y = s.off(0, 42); th = np.arctan2(y, x); c = s.ramp((-20, (196, 214, 190)), (0, (250, 246, 220)), (9, (214, 236, 214)), (32, (140, 208, 200)), (62, (76, 164, 172)), (90, (38, 118, 140))); sp = th * 3 + 2.6 * np.log(r + 3) * 2.2; q = np.stack([np.cos(sp) * 0.6, np.sin(sp) * 0.6, r * 0.012], -1).reshape(-1, 3); swirl = noise3(q + 0.35 * s.d, 0.5, 6, 5).reshape(H, W); arms = smooth(-0.1, 1.0, swirl + 0.55 * np.sin(sp)) * np.exp(-r / 48) * smooth(1.0, 6.0, r); lon = s.n(0.5, 14, 5, (1, 7, 1)); cir = smooth(0.15, 1.1, lon) * smooth(0, 8, s.el) * smooth(60, 26, s.el); c = mix(c, (255, 255, 250), np.clip(0.95 * arms + 0.6 * cir, 0, 1)); c = add(c, (255, 250, 220), 0.7 * glow(r, 5) + 0.25 * glow(r, 24))
    for k, (b, t, col) in enumerate(((0, 6, (168, 206, 190)), (-1.5, 5.0, (110, 164, 150)))): c = mix(c, col, smooth(0.5, -0.4, s.el - ridge(s, 60 + k, b, t, 0.5)) * 0.95)
    a = np.radians(s.az); o = np.zeros((H, W))
    for k in range(9): b = 12 + 6.4 * k; line = s.el - b - 5 * np.sin(a * (2 + k % 3) + k * 1.7) - 1.6 * np.sin(a * (7 + k) + k); o = o + (0.9 - 0.05 * k) * np.exp(-(line / (0.32 + 0.22 * (k % 3))) ** 2) * smooth(-0.1, 0.9, np.sin(a * (3 + k % 4) + 2.3 * k)) * smooth(86, 70, s.el)
    return c, np.broadcast_to(A(255, 255, 246), c.shape), np.clip(o, 0, 1) * 0.75
def shadow(s):
    n, v = s.n(0.5, 4, 5), s.n(0.22, 9, 4); c = s.ramp((-20, (3, 2, 8)), (-1, (12, 8, 28)), (3, (44, 28, 80)), (14, (20, 13, 42)), (45, (8, 6, 20)), (90, (4, 3, 10))); c = add(c, (92, 52, 170), 0.42 * smooth(0.0, 1.3, n) * smooth(0, 20, s.el) * (0.6 + 0.4 * v)); c = add(c, (240, 232, 255), 0.95 * s.stars(1500, 3)); r, x, y = s.off(0, 30); th = np.arctan2(y, x); ray = 0.6 + 0.4 * noise3(np.stack([np.cos(th), np.sin(th), 0 * th], -1).reshape(-1, 3), 0.18, 40, 4).reshape(H, W); out = np.maximum(r - 13, 0)
    c = add(c, (190, 160, 255), 1.0 * np.exp(-out / (5.5 * np.maximum(ray, 0.15))) * (r > 12) * ray); c = add(c, (255, 250, 255), 1.0 * np.exp(-(out / 0.5) ** 2) * (r > 12.6)); c = mix(c, (1, 0, 4), smooth(13.1, 12.8, r)); c = add(c, (255, 255, 255), 0.95 * glow(np.hypot(x - 9.6, y - 8.9), 1.5)); c = mix(c, (2, 1, 6), smooth(0.3, -0.2, s.el - ridge(s, 15, -1.0, 7.0, 0.09))); m = smooth(0.1, 1.2, s.n(0.4, 33, 5, (1, 2.6, 1))) * smooth(0, 12, s.el) * smooth(75, 40, s.el); return c, np.broadcast_to(A(6, 4, 16), c.shape), 0.8 * m
def moon(s):
    c = s.ramp((-20, (10, 18, 48)), (-1.2, (30, 50, 104)), (0, (96, 126, 196)), (8, (46, 70, 140)), (35, (18, 30, 82)), (90, (6, 10, 38))); c = add(c, (235, 240, 255), s.stars(1700, 12)); R0 = 25.0; r, x, y = s.off(0, 25); inside = r < R0; X, Y = x / R0, y / R0; Z = np.sqrt(np.clip(1 - X * X - Y * Y, 0, 1)); P = np.stack([X, Y, Z], -1).reshape(-1, 3); sea = smooth(0.05, 0.75, noise3(P, 0.62, 5, 4).reshape(H, W)); fine = noise3(P, 0.10, 6, 4).reshape(H, W); rnd = np.random.default_rng(3); tone = 0.96 - 0.30 * sea + 0.05 * fine
    for _ in range(90):
        q = rnd.normal(0, 1, 3); q[2] = abs(q[2]); q = q / np.linalg.norm(q); cr = 0.02 + 0.11 * rnd.random() ** 3; dd = np.linalg.norm(P - q, axis=1).reshape(H, W) / cr; tone = tone + 0.12 * np.exp(-((dd - 1) / 0.16) ** 2) - 0.09 * smooth(1, 0.6, dd) + (0.05 * np.exp(-dd / 3) if cr > 0.08 else 0)
    shade = 0.42 + 0.58 * np.clip(0.35 + 0.8 * (Z * 0.75 - X * 0.45 + Y * 0.3), 0, 1); body = mix(np.broadcast_to(A(70, 88, 140), c.shape), (255, 252, 234), np.clip(tone * shade, 0, 1)); c = add(c, (120, 150, 230), 0.75 * glow(np.maximum(r - R0, 0), 11) * ~inside + 0.25 * glow(r, 60)); c = mix(c, body, smooth(R0 + 0.12, R0 - 0.12, r)); sea_ = s.el < -0.4; path = np.exp(-(s.az / (5 + 1.4 * np.maximum(-s.el, 0))) ** 2) * (0.5 + 0.5 * np.sin(s.el * 34 + 3 * s.n(0.03, 8, 2))); c = add(np.where(sea_[..., None], s.ramp((-20, (8, 14, 40)), (0, (44, 66, 126))), c), (225, 232, 255), 0.75 * path * sea_)
    m = smooth(0.15, 1.2, s.n(0.42, 23, 5, (1, 5, 1))) * smooth(1, 9, s.el) * smooth(70, 34, s.el); return c, mix(np.broadcast_to(A(40, 58, 116), c.shape), (210, 220, 250), 0.6 * np.exp(-np.abs(s.az) / 34)), 0.7 * m
def blood(s):
    c = s.ramp((-20, (70, 8, 24)), (0, (255, 158, 132)), (7, (240, 92, 100)), (26, (158, 26, 62)), (58, (82, 8, 42)), (90, (42, 4, 28))); n = s.n(0.42, 5, 5, (1, 3, 1)); c = mix(c, (255, 170, 160), 0.45 * smooth(0.1, 1.2, n) * smooth(2, 10, s.el) * smooth(55, 20, s.el)); r, x, y = s.off(0, 15); c = add(c, (255, 120, 110), 0.5 * glow(r, 30)); c = mix(c, (255, 226, 200), smooth(9.2, 8.9, r)); c = mix(c, (236, 60, 76), 0.85 * smooth(9.2, 8.9, r) * smooth(3, -8, y)); im = np.zeros((H, W * 1), np.float32); rnd = np.random.default_rng(6); hy = lambda el: (90 - el) / (90 - LOW) * H
    def stem(px, py, ang, L, wd):
        while L > 0 and wd > 0.7:
            st = 7.0; ang += rnd.normal(0, 0.10) + 0.035 * math.sin(L * 0.03); qx, qy = px + st * math.cos(ang), py + st * math.sin(ang)
            for sh in (-W, 0, W): cv2.line(im, (int((px + sh) * 8), int(py * 8)), (int((qx + sh) * 8), int(qy * 8)), 1.0, max(1, round(wd)), cv2.LINE_AA, 3)
            if rnd.random() < 0.34: b = ang + rnd.choice((-1, 1)) * 1.1; [cv2.line(im, (int((px + sh) * 8), int(py * 8)), (int((px + sh + 2.1 * wd * math.cos(b)) * 8), int((py + 2.1 * wd * math.sin(b)) * 8)), 1.0, max(1, round(wd * 0.4)), cv2.LINE_AA, 3) for sh in (-W, 0, W)]
            if rnd.random() < 0.05 and wd > 2: stem(px, py, ang + rnd.choice((-1, 1)) * rnd.uniform(0.5, 1.1), L * 0.6, wd * 0.6)
            px, py = qx, qy; L -= st; wd *= 0.985
    for k in range(34): stem(rnd.uniform(0, W), hy(-3), -math.pi / 2 + rnd.uniform(-0.7, 0.7), rnd.uniform(70, 260), rnd.uniform(3, 7.5))
    c = mix(c, (38, 4, 18), np.clip(im, 0, 1)); c = mix(c, (38, 4, 18), smooth(0.3, -0.2, s.el - ridge(s, 44, -1.6, 3.4, 0.05))); o = np.zeros((H, W), np.float32)
    for _ in range(900): az = rnd.uniform(0, 1); u = az * 6.283; el = 24 + 16 * math.sin(u * 2 + 0.6) + rnd.normal(0, 7); X, Y = int(az * W), int(hy(el)); cv2.ellipse(o, (X, Y), (int(rnd.uniform(2, 6) / max(0.3, math.cos(math.radians(min(80, el))))), int(rnd.uniform(1, 3))), rnd.uniform(0, 180), 0, 360, float(rnd.uniform(0.5, 1)), -1, cv2.LINE_AA)
    return c, mix(np.broadcast_to(A(220, 50, 80), c.shape), (255, 200, 200), np.clip(s.n(0.02, 3, 1), 0, 1)), np.clip(o, 0, 1)
def stone(s):
    dust = s.n(0.6, 2, 5, (1, 2.4, 1)); c = s.ramp((-20, (120, 96, 66)), (0, (248, 218, 156)), (10, (222, 180, 116)), (34, (156, 116, 74)), (90, (74, 56, 44))); c = c * (1 + 0.10 * dust)[..., None]; r, x, y = s.off(0, 44); c = add(c, (255, 236, 180), 0.8 * glow(r, 5) + 0.35 * glow(r, 26)); rnd = np.random.default_rng(14); lay = []
    for k in range(26): far = rnd.uniform(0.25, 1); lay.append((far, rnd.uniform(-180, 180) if k > 2 else (-24, 0, 27)[k], (rnd.uniform(8, 48) if k > 2 else (20, 32, 17)[k]), (rnd.uniform(1.6, 5) if k > 2 else (4.5, 7, 4)[k]) , rnd.uniform(1.6, 3.4), rnd.uniform(-9, 9)))
    for far, az, el, w, asp, tilt in sorted(lay, key=lambda q: q[0]):
        r, x, y = s.off(az, el); t = math.radians(tilt); X, Y = x * math.cos(t) + y * math.sin(t), y * math.cos(t) - x * math.sin(t); h = w * asp; taper = w * (0.62 + 0.38 * np.clip((Y + h) / (2 * h), 0, 1)); broken = -h * (0.80 + 0.20 * np.abs(np.sin(X * 1.9 / w * 2 + az))); d = np.maximum.reduce([np.abs(X) - taper, Y - h, broken - Y]); m = smooth(0.10, -0.10, d); lit = 0.5 + 0.5 * np.clip(-X / taper, -1, 1); grain = noise3(np.stack([X / w, Y / w * 0.6, 0 * X + az], -1).reshape(-1, 3), 0.5, 7, 4).reshape(H, W) if w > 3 else dust; col = mix(np.broadcast_to(A(74, 58, 46), c.shape), (206, 176, 132), np.clip(0.25 + 0.55 * lit + 0.12 * grain, 0, 1)); col = mix(col, (255, 226, 140), 0.9 * (np.abs(np.abs(Y) - h * 0.55) < 0.05 * w) * (np.abs(X) < taper * 0.8) + 0.8 * (np.abs(X) < 0.05 * w) * (np.abs(Y) < h * 0.4)); c = mix(c, mix(col, (226, 186, 124), 0.62 * (1 - far)), m)
    c = mix(c, (150, 116, 74), smooth(0.3, -0.3, s.el - ridge(s, 71, -0.6, 4.2, 0.24))); m = smooth(0.0, 1.2, s.n(0.5, 51, 5, (1, 4, 1))) * smooth(-2, 4, s.el) * smooth(46, 14, s.el); return c, np.broadcast_to(A(244, 210, 146), c.shape), 0.7 * m

# ---- the ground: one picture that repeats every eight blocks, and the light in it
G = 1024
def tile(cells, seed, octaves=4):
    out, amp = np.zeros((G, G), np.float32), 1.0
    for o in range(octaves):
        k = cells * 2 ** o; g = np.random.default_rng(seed + o).normal(0, 1, (k, k)).astype(np.float32); g = np.pad(g, 3, mode="wrap"); big = cv2.resize(g, None, fx=G / k, fy=G / k, interpolation=cv2.INTER_CUBIC); e = int(round(3 * G / k)); out += amp * big[e:e + G, e:e + G]; amp *= 0.5
    return out / 1.4
def cells(count, seed, square=False):
    """Distance to the nearest edge between cells, and which cell it is."""
    r = np.random.default_rng(seed); P = r.uniform(0, G, (count, 2)); Q = np.concatenate([P + A(a, b) * G for a in (-1, 0, 1) for b in (-1, 0, 1)]); from scipy.spatial import cKDTree; y, x = np.mgrid[0:G, 0:G]; w = 26 * tile(6, seed + 5, 3); q = np.stack([x + w, y + np.roll(w, 300, 0)], -1).reshape(-1, 2); d, i = cKDTree(Q).query(q, k=2, p=1 if square else 2); return (d[:, 1] - d[:, 0]).reshape(G, G), (i[:, 0] % count).reshape(G, G)
def soft(m, w): k = int(w * 4) | 1; p = np.pad(m.astype(np.float32), k, mode="wrap"); return cv2.GaussianBlur(p, (0, 0), w)[k:-k, k:-k]
def g_flame():
    e, i = cells(46, 1); n = tile(10, 3); t = np.random.default_rng(2).uniform(0.7, 1.15, 46)[i]; c = mix(np.broadcast_to(A(20, 12, 12), (G, G, 3)), (84, 56, 50), np.clip(0.35 + 0.22 * n + 0.10 * tile(60, 9, 2), 0, 1)) * t[..., None]; c = c * (0.45 + 0.55 * smooth(0, 26, e))[..., None]; k = smooth(9, 1.5, e) * smooth(-0.9, 0.5, tile(4, 8, 2)); return c, 0.94 + 0 * e, mix(np.broadcast_to(A(255, 86, 16), c.shape), (255, 226, 130), k), np.clip(k + 0.55 * soft(k, 16), 0, 1)
def g_ice():
    e, i = cells(20, 5); e2, _ = cells(90, 6); n = tile(6, 7); c = mix(np.broadcast_to(A(108, 168, 210), (G, G, 3)), (238, 250, 255), np.clip(0.45 + 0.24 * n + 0.09 * tile(40, 4, 3), 0, 1)); k = np.clip(smooth(5, 0.6, e) + 0.45 * smooth(3.2, 0.4, e2), 0, 1); c = mix(c, (255, 255, 255), 0.9 * k); return c, 0.86 + 0.1 * k, np.broadcast_to(A(190, 236, 255), c.shape), 0.45 * k + 0.35 * smooth(1.5, 2.3, tile(120, 14, 1))
def g_storm():
    n = tile(5, 11, 6); wet = smooth(0.2, 0.7, tile(4, 15, 3)); c = mix(np.broadcast_to(A(28, 30, 46), (G, G, 3)), (92, 96, 124), np.clip(0.38 + 0.25 * n, 0, 1)); c = mix(c, (70, 78, 120), 0.6 * wet); k = smooth(0.034, 0.004, np.abs(tile(5, 20, 5))) * smooth(-0.8, 0.3, tile(3, 25, 2)); return c, 0.90 + 0 * n, mix(np.broadcast_to(A(255, 206, 70), c.shape), (255, 255, 236), k), np.clip(k + 0.7 * soft(k, 9), 0, 1)
def g_wind():
    y, x = np.mgrid[0:G, 0:G] / G * 2 * math.pi; w = 0.55 * tile(3, 31, 3); s_ = 0.5 + 0.5 * np.sin(9 * y + 2.2 * np.sin(x) + 4.0 * w); s2 = 0.5 + 0.5 * np.sin(23 * y + 3 * np.sin(2 * x) + 7 * w); c = mix(np.broadcast_to(A(138, 186, 160), (G, G, 3)), (242, 250, 232), np.clip(0.25 + 0.5 * s_ + 0.25 * s2 + 0.1 * tile(50, 2, 2), 0, 1)); k = smooth(0.93, 0.995, s_) * smooth(-0.1, 0.8, tile(3, 36, 2)); return c, 0.74 + 0.2 * s_, np.broadcast_to(A(236, 255, 240), c.shape), 0.7 * k
def g_shadow():
    n = tile(4, 41, 5); c = mix(np.broadcast_to(A(4, 3, 10), (G, G, 3)), (40, 28, 74), np.clip(0.28 + 0.30 * n, 0, 1)); st = smooth(1.75, 2.4, tile(150, 45, 1)); v = smooth(0.05, 0.0, np.abs(tile(3, 48, 4))); return c, 0.97 + 0 * n, mix(np.broadcast_to(A(130, 80, 230), c.shape), (255, 250, 255), st), np.clip(st + 0.6 * soft(st, 5) + 0.30 * v, 0, 1)
def g_moon():
    a, b = tile(9, 51, 2), tile(9, 57, 2); caus = np.exp(-np.abs(a) * 9) + np.exp(-np.abs(b) * 9); k = smooth(0.75, 1.7, caus); c = mix(np.broadcast_to(A(14, 26, 70), (G, G, 3)), (76, 112, 190), np.clip(0.35 + 0.25 * tile(4, 55, 4), 0, 1)); return c, 0.88 + 0 * a, np.broadcast_to(A(190, 212, 255), c.shape), np.clip(0.75 * k + 0.25 * smooth(0.2, 1.4, caus), 0, 1)
def petals(count, seed, lo, hi):
    im = np.zeros((G, G, 3), np.float32); al = np.zeros((G, G), np.float32); r = np.random.default_rng(seed)
    for _ in range(count):
        L = r.uniform(lo, hi); an = r.uniform(0, 6.283); X, Y = r.uniform(0, G, 2); n = int(L * 1.4); y, x = np.mgrid[-n:n + 1, -n:n + 1].astype(np.float32); u = (x * math.cos(an) + y * math.sin(an)) / L; v = (y * math.cos(an) - x * math.sin(an)) / L; w = 0.42 * np.sqrt(np.clip(1 - u * u, 0, 1)) * (1 + 0.35 * u) * (1 - 0.35 * np.exp(-((u - 1) / 0.12) ** 2)); m = smooth(0.03, -0.03, np.abs(v) - w); t = np.clip(0.55 + 0.35 * u - 0.5 * np.abs(v) + 0.1 * np.sin(v * 30), 0, 1) * r.uniform(0.7, 1.1); col = mix(np.broadcast_to(A(120, 8, 34), m.shape + (3,)), (255, 128, 146), np.clip(t, 0, 1)); yy, xx = (np.arange(-n, n + 1) + int(Y)) % G, (np.arange(-n, n + 1) + int(X)) % G; ix = np.ix_(yy, xx); sh = smooth(0.25, 0.0, np.abs(v) - w) * 0.45; im[ix] = im[ix] * (1 - sh[..., None]); im[ix] = im[ix] * (1 - m[..., None]) + col * m[..., None]; al[ix] = np.maximum(al[ix], m)
    return im, al
def g_blood(): im, al = petals(900, 61, 26, 58); base = mix(np.broadcast_to(A(44, 6, 20), (G, G, 3)), (96, 16, 38), np.clip(0.4 + 0.3 * tile(6, 65, 4), 0, 1)); c = im * al[..., None] + base * (1 - al[..., None]); return c, 0.95 + 0 * al, np.broadcast_to(A(255, 120, 140), c.shape), 0.20 * soft(al, 3) * smooth(0.4, 1.4, tile(6, 67, 3))
def g_stone():
    y, x = np.mgrid[0:G, 0:G]; row = y // 128; sx = (x + (row % 2) * 128) % G; d = np.minimum.reduce([y % 128, 127 - y % 128, sx % 256, 255 - sx % 256]).astype(float) + 2.2 * tile(24, 71, 3); i = row * 8 + sx // 256; t = np.random.default_rng(7).uniform(0.78, 1.12, 80)[i]; c = mix(np.broadcast_to(A(112, 100, 86), (G, G, 3)), (222, 206, 178), np.clip(0.45 + 0.20 * tile(8, 74, 5) + 0.10 * tile(90, 75, 2), 0, 1)) * t[..., None]; c = c * (0.40 + 0.60 * smooth(1, 9, d))[..., None]; k = smooth(5.5, 1.0, d) * (np.random.default_rng(9).random(80)[i] > 0.35) + 0.8 * smooth(0.022, 0.003, np.abs(tile(3, 78, 5))) * smooth(0.0, 0.7, tile(3, 79, 2)); return c, 0.96 + 0 * d, np.broadcast_to(A(255, 206, 104), c.shape), np.clip(0.8 * k + 0.4 * soft(k, 8), 0, 1)

# ---- what drifts
def mote(e, n=256):
    y, x = (np.mgrid[0:n, 0:n] + 0.5) / n * 2 - 1; r = np.hypot(x, y); th = np.arctan2(y, x); a = np.zeros((n, n)); c = np.full((n, n, 3), 255.0)
    if e == "flame": rr = r * (1 + 0.25 * np.sin(th * 3 + 1) + 0.1 * np.sin(th * 7)); a = smooth(0.42, 0.22, rr) + 0.5 * np.exp(-(r / 0.42) ** 2); c = mix(c * 0 + A(255, 80, 14), (255, 240, 170), smooth(0.45, 0.05, rr))
    elif e == "ice":
        q = np.abs(((th / (math.pi / 3)) % 1) - 0.5) * math.pi / 3; u, v = r * np.cos(q), r * np.sin(q); d = v - 0.035
        for k, L in ((0.30, 0.22), (0.52, 0.26), (0.72, 0.14)): w = np.clip(((u - k) * 0.5 + v * 0.866), 0, L); d = np.minimum(d, np.hypot(u - k - 0.5 * w, v - 0.866 * w) - 0.028)
        a = smooth(0.02, -0.01, np.maximum(d, r - 0.92)) + 0.25 * np.exp(-(r / 0.5) ** 2); c = mix(c, (170, 222, 255), 0.5 * r)
    elif e == "storm": z = np.abs(x - 0.16 * (np.abs(((y * 2.2) % 2) - 1) * 2 - 1)); a = smooth(0.10, 0.02, z) * smooth(0.95, 0.7, np.abs(y)) + 0.5 * np.exp(-(z / 0.22) ** 2) * smooth(1, 0.5, np.abs(y)); c = mix(c * 0 + A(255, 200, 60), (255, 255, 240), smooth(0.12, 0.02, z))
    elif e == "wind": w = 0.13 * np.sin(np.clip((x + 0.95) / 1.9, 0, 1) * math.pi) ** 0.7; m = y - 0.25 * np.sin(x * 2.6); a = smooth(0.02, -0.02, np.abs(m) - w); c = mix(c * 0 + A(120, 196, 160), (250, 255, 236), np.clip(0.6 - m * 4, 0, 1)) * (1 - 0.35 * smooth(0.02, 0.0, np.abs(m)))[..., None]
    elif e == "shadow": s_ = np.minimum(np.abs(x), np.abs(y)) + 0.0; a = np.exp(-(r / 0.16) ** 2) + np.exp(-(s_ / 0.03) ** 2) * smooth(0.9, 0.0, r) + 0.35 * np.exp(-(r / 0.45) ** 2); c = mix(c * 0 + A(150, 96, 255), (255, 252, 255), np.exp(-(r / 0.3) ** 2))
    elif e == "moon": a = smooth(0.80, 0.77, r) * smooth(0.72, 0.75, np.hypot(x - 0.30, y + 0.16)) + 0.25 * np.exp(-(r / 0.6) ** 2); c = mix(c, (170, 196, 255), 0.4 * r)
    elif e == "blood": u, v = x / 0.9, y / 0.9; w = 0.5 * np.sqrt(np.clip(1 - u * u, 0, 1)) * (1 + 0.35 * u) * (1 - 0.4 * np.exp(-((u - 1) / 0.12) ** 2)); a = smooth(0.03, -0.03, np.abs(v) - w); c = mix(c * 0 + A(150, 10, 40), (255, 150, 166), np.clip(0.55 + 0.4 * u - 0.5 * np.abs(v), 0, 1))
    else: ang = np.floor((th + 0.3) / (2 * math.pi / 7)); k = np.array([0.74, 0.62, 0.80, 0.66, 0.78, 0.60, 0.72, 0.70])[ang.astype(int) % 8]; q = (th + 0.3) % (2 * math.pi / 7) - math.pi / 7; d = r * np.cos(q) - k; a = smooth(0.015, -0.015, d); lit = np.clip(0.55 - 0.35 * np.sin((ang + 0.5) * 2 * math.pi / 7 - 0.3) - 0.35 * np.cos((ang + 0.5) * 2 * math.pi / 7), 0, 1); c = mix(c * 0 + A(70, 60, 50), (224, 206, 172), lit * (0.6 + 0.4 * smooth(0, 0.6, r)))
    return c, np.clip(a, 0, 1)
def glyphs(out, fonts):
    """One character for each, with a brush (Yuji Boku, SIL Open Font License)."""
    from PIL import Image, ImageDraw, ImageFont; from fontTools.ttLib import TTFont
    done = {}
    for p in glob.glob(fonts + "/yuji-boku-*-400-normal.woff2"):
        f = TTFont(p); have = f.getBestCmap()
        for e, ch in GLYPHS.items():
            if ord(ch) in have and e not in done:
                f.flavor = None; f.save("/tmp/one.ttf"); n = 1024; im = Image.new("L", (n, n), 0); d = ImageDraw.Draw(im); g = ImageFont.truetype("/tmp/one.ttf", 860); b = d.textbbox((0, 0), ch, font=g); d.text((n / 2 - (b[0] + b[2]) / 2, n / 2 - (b[1] + b[3]) / 2), ch, fill=255, font=g); a = np.asarray(im, float) / 255; save(out + f"glyph_{e}.png", np.full((n, n, 3), 255.0), cv2.resize(a, (n, n))); done[e] = 1
    print("characters", sorted(done))
def hook(f):
    """Minecraft gives a letter no room to hang back under the one before it, so the j stands on its own."""
    c = f.getBestCmap()
    if ord("j") not in c or "glyf" not in f: return
    from fontTools.pens.ttGlyphPen import TTGlyphPen; from fontTools.pens.recordingPen import DecomposingRecordingPen; from fontTools.pens.transformPen import TransformPen; from fontTools.pens.boundsPen import BoundsPen
    gs = f.getGlyphSet(); n = c[ord("j")]; b = BoundsPen(gs); gs[n].draw(b); b = b.bounds; pen = TTGlyphPen(None); r = DecomposingRecordingPen(gs); gs[n].draw(r); r.replay(TransformPen(pen, (1, 0, 0, 1, 20 - b[0], 0))); f["glyf"][n] = pen.glyph(); f["hmtx"][n] = (int(b[2] - b[0] + 60), 20)
def macrons(f):
    """It has no letters with a line over them, so they're put together here out of the letter and the line."""
    from fontTools.pens.ttGlyphPen import TTGlyphPen; from fontTools.pens.recordingPen import DecomposingRecordingPen; from fontTools.pens.transformPen import TransformPen; from fontTools.pens.boundsPen import BoundsPen
    c, gs = f.getBestCmap(), f.getGlyphSet()
    if 0xAF not in c or 0x14D in c or "glyf" not in f: return
    def box(n): b = BoundsPen(gs); gs[n].draw(b); return b.bounds
    line = box(c[0xAF])
    for base, ch in zip("aeiouAEIOU", "\u0101\u0113\u012b\u014d\u016b\u0100\u0112\u012a\u014c\u016a"):
        src = c[ord("\u0131")] if base == "i" and ord("\u0131") in c else c[ord(base)]; b = box(src); pen = TTGlyphPen(None); r = DecomposingRecordingPen(gs); gs[src].draw(r); r.replay(pen); wide = min(1.0, (b[2] - b[0]) * 0.86 / (line[2] - line[0])); r = DecomposingRecordingPen(gs); gs[c[0xAF]].draw(r); upm = f["head"].unitsPerEm
        r.replay(TransformPen(pen, (wide, 0, 0, 1.25, (b[0] + b[2]) / 2 - wide * (line[0] + line[2]) / 2, b[3] + 0.075 * upm - 1.25 * line[1]))); name = f"m{ord(ch):04x}"; f.setGlyphOrder(f.getGlyphOrder() + [name]) if name not in f.getGlyphOrder() else None; f["glyf"][name] = pen.glyph(); f["hmtx"][name] = f["hmtx"][src]
        if "vmtx" in f: f["vmtx"][name] = f["vmtx"][src]
        for t in f["cmap"].tables:
            if t.isUnicode(): t.cmap[ord(ch)] = name
    f["maxp"].numGlyphs = len(f.getGlyphOrder()); [f.__delitem__(k) for k in ("GSUB", "GPOS", "GDEF") if k in f]
def letters(root, fonts):
    """For names: the letters they can have, cut from Shippori Mincho B1 ExtraBold (SIL Open Font License)."""
    from fontTools.ttLib import TTFont; import json, shutil
    d = root + "/assets/ssbleach/font/"; os.makedirs(d, exist_ok=True); pro = []
    for part in ("latin", "latin-ext"): f = TTFont(f"{os.environ['LETTERS']}/shippori-mincho-b1-{part}-800-normal.woff2"); f.flavor = None; n = "brush_" + part.replace("-", "_") + ".ttf"; macrons(f); hook(f); f.save(d + n); pro.append({"type": "ttf", "file": "ssbleach:" + n, "shift": [0.0, 0.0], "size": 16.0, "oversample": 8.0})
    json.dump({"providers": pro + [{"type": "reference", "id": "minecraft:default"}]}, open(d + "brush.json", "w"), indent=1)
if __name__ == "__main__":
    out = sys.argv[1] + "/assets/ssbleach/textures/domain/"; s = Sky()
    for e in sys.argv[2:] or ELEMENTS:
        c, oc, oa = globals()[e](s); save(out + f"sky_{e}.png", c); save(out + f"over_{e}.png", oc, oa); c, a, lc, la = globals()["g_" + e](); save(out + f"ground_{e}.png", c, a); save(out + f"lines_{e}.png", lc, la); save(out + f"mote_{e}.png", *mote(e)); print(e)
    F = os.environ.get("BRUSH")                                                         # the font's files, from npm's @fontsource/yuji-boku; only needed to make these again
    if F: glyphs(out, F); letters(sys.argv[1], F)
