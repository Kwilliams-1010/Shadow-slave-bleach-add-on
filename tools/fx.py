"""The light that moves are made of: seals on the ground, shock rings, bursts, slashes, trails and scorch marks. White or grey, so each takes its owner's colour. All original."""
import math, os, sys
import numpy as np, cv2
from art import Draw, ELEMENTS
import mesh
def blur(a, s): return cv2.GaussianBlur(a.astype(np.float32), (0, 0), s)
def polar(S): k = (np.arange(S) + 0.5) / S * 2 - 1; x, y = np.meshgrid(k, k); return x, y, np.hypot(x, y), np.arctan2(y, x)
def put(path, a, v=None):
    a = np.clip(a, 0, 1); v = np.ones_like(a) if v is None else np.clip(v, 0, 1); cv2.imwrite(path, (np.dstack([v, v, v, a]) * 255 + 0.5).astype(np.uint8))
def round_noise(a, r, seed, f=6, k=5):
    """Noise that joins up all the way round."""
    g = np.random.default_rng(seed); out = 0
    for i in range(1, k * f): out = out + np.sin(i * a + g.random() * 7 + (g.random() - 0.5) * 9 * r) / i ** 0.55 * (g.random() > 0.35)
    return out / 3
def seal(e, S=1024):
    """Two rings of its element's sign round one large one."""
    U = 32.0; d = Draw(S, S, S / U); c = d.c; c.translate(16, 16); W = (255, 255, 255)
    for r, w in ((14.6, 0.34), (13.9, 0.12), (10.2, 0.22), (9.7, 0.1), (5.0, 0.2)): d.circle(0, 0, r).pen(W, w)
    if e == "plain":
        for i in range(72): c.save(); c.rotate(i * math.pi / 36); d.path(f"M {10.6 if i % 6 else 10.2} 0 L 13.5 0" if i % 6 == 0 else "M 12.6 0 L 13.5 0").pen(W, 0.16 if i % 6 else 0.3); c.restore()
        for i in range(3): c.save(); c.rotate(i * 2 * math.pi / 3 + 0.5); d.path("M 5 0 C 6.6 -2.4 8.4 -2.4 9.7 0 C 8.4 2.4 6.6 2.4 5 0 Z").pen(W, 0.2); c.restore()
        d.circle(0, 0, 1.4).pen(W, 0.3)
    else:
        n = 8
        for i in range(n): c.save(); c.rotate(i * 2 * math.pi / n); c.translate(12.05, 0); c.rotate(math.pi / 2); mesh.glyph(d, e, 1.28); c.restore(); c.save(); c.rotate((i + 0.5) * 2 * math.pi / n); d.path("M 10.5 0 L 13.6 0").pen(W, 0.12); d.circle(12.05, 0, 0.26).fill(W, W); c.restore()
        for i in range(4): c.save(); c.rotate(i * math.pi / 2 + math.pi / 4); d.path("M 5.2 0 C 6 -1.5 8.4 -1.7 9.6 0 C 8.4 1.7 6 1.5 5.2 0 Z").pen(W, 0.17); d.path("M 6.2 0 L 8.8 0").pen(W, 0.12); c.restore()
        mesh.glyph(d, e, 3.7)
    a = d.rgba()[..., 3]; x, y, r, th = polar(S); worn = 0.80 + 0.2 * np.clip(round_noise(th, r * 3, 5), -1, 1); return np.clip(a * worn + blur(a, S / 200) * 0.75 + blur(a, S / 50) * 0.55, 0, 1) * np.clip((1 - r) / 0.04, 0, 1)
def build(root):
    o = os.path.join(root, "textures/fine/fx/"); os.makedirs(o, exist_ok=True); x, y, r, a = polar(1024)
    for e in ELEMENTS + ["plain"]: put(o + f"seal_{e}.png", seal(e))
    # a shock ring: a hard front, and streaks thrown back behind it
    n = np.clip(0.5 + 0.5 * round_noise(a, 0, 11, 14), 0, 1.4); front = np.exp(-((r - 0.93) / 0.012) ** 2); body = np.where(r < 0.93, np.exp(-(0.93 - r) / (0.05 + 0.17 * n)), 0) * np.clip((r - 0.25) / 0.3, 0, 1); put(o + "shock.png", front + body * (0.25 + 0.75 * n) + 0.3 * np.exp(-((r - 0.93) / 0.035) ** 2))
    # a burst: needles of light of many lengths
    g = np.random.default_rng(3); m = np.zeros_like(r)
    for i in range(54): t, l, w = g.random() * 2 * math.pi, 0.3 + 0.7 * g.random() ** 2.2, 0.004 + 0.012 * g.random(); u, v = x * math.cos(t) + y * math.sin(t), -x * math.sin(t) + y * math.cos(t); k = np.clip(u / l, 0, 1); m += np.where(u > 0, np.exp(-(v / (w * (1 - k) + 1e-4)) ** 2) * (1 - k) ** 0.7, 0)
    put(o + "burst.png", np.clip(m, 0, 1) * np.clip((1 - r) / 0.1, 0, 1) + np.exp(-(r / 0.16) ** 2) + 0.3 * np.exp(-(r / 0.36) ** 2))
    # a slash, round a middle: the blade ran along the outside, and the inside is what it dragged with it
    t = (a + math.pi) / (2 * math.pi)                                     # once round, tail to head
    lines = np.clip(0.5 + 0.6 * sum(np.sin(r * f + 2.2 * np.sin(a * 2 + f) + f) for f in (61, 97, 143, 211)) / 2.2, 0, 1); head = np.clip((t - 0.18) / 0.5, 0, 1) ** 1.5 * np.clip((0.97 - t) / 0.05, 0, 1); w = 0.10 + 0.34 * head
    edge = np.exp(-((r - 0.945) / 0.010) ** 2); fill = np.where(r < 0.95, np.clip(1 - (0.95 - r) / w, 0, 1) ** 1.7, 0); put(o + "arc.png", (edge + fill * (0.35 + 0.65 * lines)) * head)
    # the same thing flat along a line, for waves in flight
    S = 1024; u, v = np.meshgrid((np.arange(S) + 0.5) / S * 2 - 1, (np.arange(512) + 0.5) / 512); lines = np.clip(0.5 + 0.6 * sum(np.sin(u * f + 2.4 * np.sin(v * 3 + f) + f) for f in (37, 71, 118, 190)) / 2.0, 0, 1); ends = np.clip((1 - np.abs(u)) / 0.22, 0, 1) ** 0.8
    put(o + "wave.png", (np.exp(-((v - 0.03) / 0.018) ** 2) + np.exp(-np.maximum(v - 0.03, 0) / 0.09) * 0.55 + np.clip(1 - v / (0.35 + 0.6 * lines), 0, 1) ** 1.5 * (0.2 + 0.7 * lines)) * ends * np.clip(v / 0.01, 0, 1))
    # a trail that thins towards its end
    u, v = np.meshgrid((np.arange(512) + 0.5) / 512, (np.arange(128) + 0.5) / 128 * 2 - 1); lines = np.clip(0.55 + 0.5 * sum(np.sin(v * f + 1.5 * np.sin(u * 5 + f)) for f in (9, 17, 31)) / 1.8, 0, 1); put(o + "trail.png", (np.exp(-(v / (0.10 + 0.05 * (1 - u))) ** 2) + np.clip(1 - np.abs(v) / (1 - 0.7 * u), 0, 1) ** 1.4 * 0.6 * lines) * (1 - u) ** 1.3 * np.clip(u / 0.03, 0, 1))
    # a pillar of light: brightest low down, with rising grain
    u, v = np.meshgrid((np.arange(256) + 0.5) / 256 * 2 - 1, (np.arange(1024) + 0.5) / 1024); grain = blur(np.random.default_rng(6).normal(0, 1, u.shape), 1); grain = cv2.GaussianBlur(np.random.default_rng(6).normal(0, 1, u.shape).astype(np.float32), (0, 0), sigmaX=2.4, sigmaY=60); grain /= grain.std()
    put(o + "shaft.png", np.exp(-(u / 0.42) ** 2) * v ** 1.6 * np.clip(0.62 + 0.22 * grain, 0, 1.2) * np.clip((1 - np.abs(u)) / 0.15, 0, 1) * np.clip((1 - v) / 0.02, 0, 1))
    # broken ground: cracks running out from the middle, dark in the crack and singed round it; and the light down inside
    g = np.random.default_rng(12); S = 1024; img = np.zeros((S, S), np.float32)
    def crack(px, py, t, l, w):
        while l > 0 and w > 0.8:
            s = 10 + 16 * g.random(); t += (g.random() - 0.5) * 0.75; qx, qy = px + math.cos(t) * s, py + math.sin(t) * s; cv2.line(img, (int(px * 8), int(py * 8)), (int(qx * 8), int(qy * 8)), 1.0, max(1, int(w)), cv2.LINE_AA, 3); px, py, l, w = qx, qy, l - s, w * 0.955
            if g.random() < 0.2: crack(px, py, t + (0.5 + 0.5 * g.random()) * (1 if g.random() < 0.5 else -1), l * 0.55, w * 0.6)
    for i in range(13): crack(S / 2, S / 2, i * 2 * math.pi / 13 + (g.random() - 0.5) * 0.4, S * (0.25 + 0.2 * g.random()), 9)
    f = np.clip((1 - r) / 0.3, 0, 1); put(o + "scorch.png", np.clip(img * 0.95 + blur(img, 14) * 0.8 + 0.55 * np.exp(-(r / 0.4) ** 2) * np.clip(0.75 + 0.3 * round_noise(a, r, 8), 0, 1), 0, 0.93) * f); put(o + "cracks.png", (blur(img, 1.2) + blur(img, 9) * 0.6) * f * np.clip(1.15 - r, 0, 1))
    # soft light with no edge at all, and a small star
    x, y, r, a = polar(256); put(o + "soft.png", np.clip(np.exp(-(r / 0.38) ** 2) - np.exp(-(1 / 0.38) ** 2), 0, 1)); put(o + "star.png", np.clip(np.exp(-(r / 0.12) ** 2) + np.exp(-(np.abs(x) / 0.02 + np.abs(y) / 0.45)) * 0.9 + np.exp(-(np.abs(y) / 0.02 + np.abs(x) / 0.45)) * 0.9 + 0.25 * np.exp(-(r / 0.3) ** 2), 0, 1) * np.clip((1 - r) / 0.2, 0, 1))
if __name__ == "__main__":
    build(sys.argv[1]); o = os.path.join(sys.argv[1], "textures/fine/fx/"); L = sorted(os.listdir(o)); ims = [cv2.resize(cv2.imread(o + n, -1), (320, 320), interpolation=cv2.INTER_AREA) for n in L]; ims = [(np.array([255, 200, 120]) * i[..., 3:] / 255.0 * i[..., :1] / 255) for i in ims]; ims += [np.zeros((320, 320, 3))] * (-len(ims) % 7); cv2.imwrite("/tmp/fx.png", np.vstack([np.hstack(ims[k:k + 7]) for k in range(0, len(ims), 7)])); print(L)
