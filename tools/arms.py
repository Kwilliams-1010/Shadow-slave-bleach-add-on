"""What a blade turns into when it's released: sixteen weapons, two for each style, and eight ornaments, one for each element. Each weapon comes in three layers and
the ornaments in one, so that the owner's own colours go on. client/BladeModels.java lays an ornament on a weapon. All original designs."""
import math, os
import numpy as np, cv2
from art import Draw
W, G1, G2, D = (255, 255, 255), (232, 236, 244), (146, 152, 170), (104, 108, 124)
ARMS = ("fang_0", "fang_1", "bloom_0", "bloom_1", "step_0", "step_1", "ward_0", "ward_1", "lash_0", "lash_1", "swarm_0", "swarm_1", "echo_0", "echo_1", "fall_0", "fall_1"); ELEMENTS = ("flame", "ice", "storm", "wind", "shadow", "moon", "blood", "stone")
H = math.sqrt(0.5); BIG = 1024
class Pen(Draw):
    """Draws along the weapon: u towards the tip, v towards the edge. The fist closes at u = 0."""
    def __init__(self, x, y): super().__init__(512, 512, 16); self.o = (x, y)
    def at(self, u, v): return self.o[0] + H * (u + v), self.o[1] + H * (v - u)
    def go(self, *steps):
        """('M', u, v), ('L', u, v), ('C', u1, v1, u2, v2, u, v), 'Z'"""
        s = ""
        for q in steps: s += "Z " if q == "Z" else q[0] + " " + " ".join(f"{a:.3f}" for i in range(1, len(q), 2) for a in self.at(q[i], q[i + 1])) + " "
        return self.path(s)
    def tint(self, u0, v0, u1, v1, *stops): return self.fill(*(stops or (W, G1, G2)), a=self.at(u0, v0), b=self.at(u1, v1))
    def dot(self, u, v, r, *stops): x, y = self.at(u, v); return self.circle(x, y, r).fill(*(stops or (W, G1, G2)), a=(x - r * 0.3, y - r * 0.4), r=r * 1.5)
    def stroke(self, lw, *steps, rgb=W): return self.go(*steps).pen(rgb, lw)
def leaf(p, pts, w, **k):
    """A tapering curve through three or four points: a tongue, a feather, a horn."""
    P = np.array(pts, float); t = np.linspace(0, 1, 26)[:, None]; n = len(P) - 1; c = sum(math.comb(n, i) * (1 - t) ** (n - i) * t ** i * P[i] for i in range(n + 1)); d = np.gradient(c, axis=0); d /= np.maximum(np.linalg.norm(d, axis=1, keepdims=True), 1e-9); q = np.stack([-d[:, 1], d[:, 0]], 1); r = np.interp(t[:, 0], np.linspace(0, 1, len(w)), w)[:, None]; a, b = c + q * r, c - q * r
    p.go(("M", *a[0]), *[("L", *x) for x in a[1:]], *[("L", *x) for x in b[::-1]], "Z"); return p.tint(*c[0], *c[-1], *k.get("stops", (G2, G1, W)))
def hilt(p, a, b, w=0.85): p.go(("M", a, -w), ("L", b, -w * 0.9), ("L", b, w * 0.9), ("L", a, w), "Z").tint(0, -w, 0, w, W, G1, D)
def bands(p, a, b, n, w=0.95): [p.stroke(0.42, ("M", a + (b - a) * (k + 0.2) / n, -w), ("L", a + (b - a) * (k + 0.8) / n, w), rgb=G2) for k in range(n)]

def weapon(name):
    B, T, L = Pen(8.2, 23.8), Pen(8.2, 23.8), Pen(8.2, 23.8); end = -6.6
    if name == "fang_0":                                                                                         # a blade that splits into two teeth
        B.go(("M", 3.6, -1.5), ("C", 9, -2.2, 14, -2.6, 18.5, -2.9), ("C", 23, -3.4, 27, -3.0, 30.4, -1.0), ("C", 27, -0.8, 23.4, -0.7, 20.4, 0.1), ("C", 22.4, 1.5, 24.6, 2.9, 27.4, 3.4), ("C", 23.4, 5.0, 18, 4.4, 14, 3.0), ("C", 10, 2.0, 7, 1.7, 3.6, 1.6), "Z").tint(8, -3, 14, 4); B.go(("M", 8.4, -2.2), ("L", 9.8, -4.2), ("L", 12.0, -2.5), "Z").tint(9, -4, 10, -2); B.go(("M", 12.6, -2.6), ("L", 14.2, -4.7), ("L", 16.6, -2.8), "Z").tint(13, -5, 14, -2)
        hilt(T, end, 3.4); bands(T, end + 1, 3, 6); T.go(("M", 2.6, -3.6), ("C", 4.4, -2.2, 4.4, 2.2, 2.6, 3.8), ("L", 4.6, 3.0), ("C", 6.4, 1.4, 6.4, -1.2, 4.6, -2.8), "Z").tint(3, -4, 5, 4, W, G1, D); T.dot(end - 0.4, 0, 1.25)
        L.stroke(0.6, ("M", 6.6, 0), ("C", 11, -0.5, 15, -0.5, 18.4, -1.4), ("C", 22, -2.2, 25, -2.2, 28, -1.4)); L.stroke(0.5, ("M", 14.6, 0.6), ("C", 18, 1.2, 21, 2.8, 24.4, 3.4))
    elif name == "fang_1":                                                                                       # a glaive
        hilt(T, -9.0, 15.4, 0.72); bands(T, -3.4, 3.4, 6, 0.8); T.go(("M", 13.2, -1.7), ("L", 16.4, -1.2), ("L", 16.4, 1.2), ("L", 13.2, 1.7), "Z").tint(13, -2, 14, 2, W, G1, D); T.go(("M", -9.0, -0.8), ("L", -11.0, 0), ("L", -9.0, 0.8), "Z").tint(-9, -1, -10, 1)
        B.go(("M", 16.0, -1.0), ("C", 19, -2.2, 24, -2.4, 31.0, -3.4), ("C", 29.6, 1.6, 25, 5.4, 19.6, 4.8), ("C", 20.8, 3.2, 19.4, 1.6, 16.0, 1.1), "Z").tint(18, -3, 23, 5); B.go(("M", 16.6, -1.0), ("C", 17.0, -3.2, 18.4, -4.6, 20.8, -5.2), ("C", 20.0, -3.6, 20.2, -2.6, 21.4, -2.0), "Z").tint(17, -5, 19, -2)
        L.stroke(0.6, ("M", 18.2, 0.2), ("C", 22, 0.8, 26, 0, 29.4, -2.4)); [L.dot(a, 0, 0.4, W, W) for a in (10.5, 8.6, 6.7)]
    elif name == "bloom_0":                                                                                      # a war fan
        R0, R1, A0 = 4.2, 20.7, 50
        P = lambda r, a: (r * math.cos(math.radians(a)) + 0.6, r * math.sin(math.radians(a))); n = 9; s = [("M", *P(R0, -A0)), ("L", *P(R1 - 2.2, -A0))]
        for k in range(n): a0, a1 = -A0 + 2 * A0 * k / n, -A0 + 2 * A0 * (k + 1) / n; m = (a0 + a1) / 2; s += [("C", *P(R1 + 0.2, a0 + 1), *P(R1 + 1.4, m - 1.5), *P(R1 + 1.4, m)), ("C", *P(R1 + 1.4, m + 1.5), *P(R1 + 0.2, a1 - 1), *P(R1 - 2.2, a1))]
        B.go(*s, ("L", *P(R0, A0)), "Z").tint(4, 0, 23, 0, G2, G1, W)
        for k in range(n + 1): a = -A0 + 2 * A0 * k / n; T.stroke(1.0 if k in (0, n) else 0.55, ("M", *P(1.4, a * 0.6)), ("L", *P(R1 - 2.4, a)), rgb=G1 if k in (0, n) else G2)
        hilt(T, end, 3.0); bands(T, end + 1, 2.4, 6); T.dot(2.6, 0, 1.9); T.dot(end - 0.4, 0, 1.1)
        for r, w in ((R1 - 4.6, 0.6), (R1 - 9.4, 0.5)): q = [P(r, a) for a in np.linspace(-A0 + 2, A0 - 2, 24)]; L.stroke(w, ("M", *q[0]), *[("L", *x) for x in q[1:]])
        for k in range(n): m = -A0 + 2 * A0 * (k + 0.5) / n; L.dot(*P(R1 - 7.0, m), 0.6, W, W)
    elif name == "bloom_1":                                                                                      # a ring with petals for edges
        c = 13.6; P = lambda r, a: (c + r * math.cos(math.radians(a)), r * math.sin(math.radians(a))); n = 8; s = [("M", *P(9.6, 0))]
        for k in range(n): a = 360 * k / n; s += [("C", *P(11.0, a + 8), *P(12.6, a + 16), *P(13.0, a + 30)), ("C", *P(11.6, a + 32), *P(10.4, a + 36), *P(9.6, a + 45))]
        B.go(*s, "Z", ("M", *P(7.6, 0)), *[("L", *P(7.6, -q)) for q in range(6, 360, 6)], "Z").tint(4, -8, 24, 8)
        hilt(T, end, 6.0); bands(T, end + 1, 3, 6); T.dot(end - 0.4, 0, 1.2); q = [P(8.3, a) for a in range(0, 361, 8)]; T.stroke(1.1, ("M", *q[0]), *[("L", *x) for x in q[1:]], rgb=G1); T.go(("M", 3.0, -2.6), ("L", 6.4, -1.4), ("L", 6.4, 1.4), ("L", 3.0, 2.6), ("L", 4.0, 0), "Z").tint(3, -3, 5, 3, W, G1, D)
        for k in range(n): a = 360 * k / n + 26; L.stroke(0.55, ("M", *P(9.6, a - 12)), ("L", *P(11.9, a + 2)))
        L.dot(c, 0, 1.0, W, W); [L.stroke(0.4, ("M", *P(1.4, a)), ("L", *P(7.0, a))) for a in (0, 90, 180, 270)]
    elif name == "step_0":                                                                                       # hardly there: one long edge and two slivers beside it
        B.go(("M", 3.4, -0.9), ("C", 12, -1.7, 22, -2.2, 31.6, -4.0), ("C", 25, -0.4, 14, 1.2, 3.4, 1.0), "Z").tint(10, -2, 12, 1); leaf(B, ((5.4, 2.0), (11, 3.4), (17, 3.6), (22.6, 1.8)), (0.35, 0.8, 0.6, 0.05)); leaf(B, ((5.4, -2.2), (10, -3.8), (15, -4.4), (19.6, -4.4)), (0.35, 0.75, 0.55, 0.05))
        hilt(T, end, 3.2, 0.7); bands(T, end + 1, 2.8, 7, 0.8); leaf(T, ((3.2, 0), (4.2, 2.4), (7.0, 3.2)), (0.7, 0.6, 0.1)); leaf(T, ((3.2, 0), (4.0, -2.6), (6.8, -3.8)), (0.7, 0.6, 0.1)); leaf(T, ((end + 0.4, 0), (end - 1.6, 0.4), (end - 3.4, 1.8)), (0.7, 0.5, 0.05)); L.stroke(0.42, ("M", 5, 0), ("C", 13, -0.2, 21, -1.0, 28.4, -2.8))
    elif name == "step_1":                                                                                       # a long hook
        hilt(T, -9.4, 19.4, 0.72); bands(T, -3.4, 3.4, 6, 0.8); T.go(("M", 16.6, -1.8), ("L", 20.6, -1.0), ("L", 20.6, 1.2), ("L", 16.6, 1.7), "Z").tint(16, -2, 18, 2, W, G1, D); T.dot(-10.0, 0, 1.0)
        B.go(("M", 20.4, -1.2), ("C", 25.4, -1.4, 26.6, 3.4, 24.2, 7.6), ("C", 21.6, 11.4, 16.0, 13.0, 9.4, 11.0), ("C", 15.0, 10.6, 18.6, 8.8, 20.2, 5.8), ("C", 21.2, 3.6, 20.6, 1.8, 17.6, 1.2), "Z").tint(26, 2, 19, 8); leaf(B, ((20.0, -0.6), (22.4, -3.0), (25.8, -3.8)), (0.95, 0.8, 0.05))
        L.stroke(0.55, ("M", 21.4, 0.4), ("C", 24.0, 1.8, 24.0, 5.0, 22.2, 7.4), ("C", 20.0, 10.0, 16.8, 11.2, 13.0, 11.1)); [L.dot(a, 0, 0.38, W, W) for a in (13.6, 11.6, 9.6)]
    elif name == "ward_0":                                                                                       # a door with a handle
        B.go(("M", 4.2, -5.0), ("C", 11, -5.8, 18, -5.4, 22.4, -4.0), ("L", 27.6, 0), ("L", 22.4, 4.4), ("C", 18, 5.8, 11, 6.0, 4.2, 5.0), ("L", 5.8, 0), "Z", ("M", 9.6, -1.1), ("L", 9.6, 1.1), ("L", 18.4, 1.1), ("L", 20.4, 0), ("L", 18.4, -1.1), "Z").tint(8, -6, 14, 6)
        hilt(T, end, 5.4, 0.95); bands(T, end + 1, 2.8, 6, 1.05); T.dot(end - 0.5, 0, 1.4); T.go(("M", 3.0, -5.8), ("L", 5.4, -5.4), ("L", 6.8, 0), ("L", 5.4, 5.4), ("L", 3.0, 5.8), ("L", 4.0, 0), "Z").tint(3, -6, 5, 6, W, G1, D)
        for m in (1, -1): L.stroke(0.6, ("M", 8.0, 3.4 * m), ("L", 20.4, 3.2 * m), ("L", 24.4, 0.2 * m)); [L.dot(u, 4.9 * m if u < 16 else 4.5 * m, 0.34, W, W) for u in (9, 12.5, 16, 19.5)]
    elif name == "lash_0":                                                                                       # a hooked blade on a short haft, with a chain and a weight
        hilt(T, -8.6, 13.0, 0.78); bands(T, -3.4, 3.4, 6, 0.9); T.go(("M", 10.6, -1.6), ("L", 13.4, -1.9), ("L", 14.6, 0), ("L", 13.4, 1.9), ("L", 10.6, 1.6), "Z").tint(11, -2, 13, 2, W, G1, D)
        B.go(("M", 11.6, 0.6), ("C", 16.0, -0.4, 22.0, 2.0, 24.6, 9.4), ("C", 19.6, 5.4, 15.4, 4.4, 11.8, 4.2), ("L", 13.0, 2.4), "Z").tint(12, 0, 18, 8); B.go(("M", 13.4, -1.0), ("C", 16.4, -1.8, 19.6, -3.8, 21.4, -7.0), ("C", 17.4, -5.4, 14.0, -4.4, 11.8, -1.4), "Z").tint(12, -1, 20, -6)
        q = [(-8.4 + 14.5 * (k / 11) ** 1.35, 1.2 + 4.6 * math.sin(math.pi * min(1, k / 11 * 0.72) ** 0.8)) for k in range(0, 12)]
        for k, (u, v) in enumerate(q[1:]): (T.go(*[("M" if i == 0 else "L", u + 0.62 * math.cos(a), v + 0.86 * math.sin(a)) for i, a in enumerate(np.linspace(0, 2 * math.pi, 16))], "Z").pen(G1 if k % 2 else G2, 0.42))
        T.dot(q[-1][0] + 1.5, q[-1][1] - 0.4, 1.4); L.stroke(0.55, ("M", 13.6, 2.0), ("C", 17.0, 2.0, 20.4, 3.8, 22.8, 7.4)); L.stroke(0.45, ("M", 14.2, -2.0), ("L", 19.4, -5.0)); L.dot(11.9, 0, 0.5, W, W)
    elif name == "lash_1":                                                                                       # a blade that comes apart in links, lying in a curve
        P = lambda k: (4.2 + 2.72 * k, -2.6 * math.sin(k * 0.62)); n = 10; hilt(T, end, 3.4); bands(T, end + 1, 2.8, 6); T.go(("M", 2.6, -3.4), ("L", 4.6, -2.0), ("L", 4.6, 2.0), ("L", 2.6, 3.4), ("L", 3.4, 0), "Z").tint(3, -3, 5, 3, W, G1, D); T.dot(end - 0.4, 0, 1.2)
        q = [P(k * 0.25) for k in range(4 * n - 2)]; T.stroke(0.6, ("M", *q[0]), *[("L", *x) for x in q[1:]], rgb=G2)
        for k in range(n):
            (u, v), (u2, v2) = P(k + 0.05), P(k + 0.95); w = 1.9 - 0.11 * k; du, dv = u2 - u, v2 - v; l = math.hypot(du, dv); du, dv = du / l, dv / l; c = lambda a, b: (u + du * a * l - dv * b, v + dv * a * l + du * b)
            B.go(("M", *c(0.0, -w * 0.62)), ("L", *c(0.62, -w * 0.72)), ("L", *c(1.12, 0)), ("L", *c(0.66, w)), ("L", *c(-0.06, w * 0.7)), ("L", *c(0.16, 0)), "Z").tint(*c(0, -w), *c(0.5, w)); L.stroke(0.4, ("M", *c(0.3, 0)), ("L", *c(0.86, 0)))
    elif name == "swarm_0":                                                                                      # a spray of needles in one fist
        hilt(T, end, 3.6, 0.9); bands(T, end + 1, 2.8, 6, 1.0); T.dot(end - 0.4, 0, 1.2); T.go(("M", 2.8, -1.4), ("L", 5.4, -4.0), ("L", 6.6, -2.4), ("L", 6.8, 0), ("L", 6.6, 2.4), ("L", 5.4, 4.0), ("L", 2.8, 1.4), "Z").tint(3, -4, 6, 4, W, G1, D)
        for a, r in ((-26, 20.0), (-13, 24.6), (0, 27.4), (13, 24.6), (26, 20.0)): c, s = math.cos(math.radians(a)), math.sin(math.radians(a)); X = lambda u, v: (4.6 + c * u - s * v, s * u + c * v); B.go(("M", *X(0.6, -0.42)), ("L", *X(r * 0.42, -1.1)), ("L", *X(r, 0)), ("L", *X(r * 0.42, 1.1)), ("L", *X(0.6, 0.42)), "Z").tint(*X(6, -1), *X(9, 1)); L.stroke(0.38, ("M", *X(3.4, 0)), ("L", *X(r * 0.8, 0)))
    elif name == "swarm_1":                                                                                      # a hilt whose blade is a flock of splinters, holding a sword's shape
        hilt(T, end, 3.8); bands(T, end + 1, 2.8, 6); T.dot(end - 0.4, 0, 1.2); T.go(("M", 2.4, -4.2), ("C", 4.4, -3.0, 5.0, -1.4, 5.0, 0), ("C", 5.0, 1.4, 4.4, 3.0, 2.4, 4.2), ("C", 3.4, 1.6, 3.4, -1.6, 2.4, -4.2), "Z").tint(3, -4, 5, 4, W, G1, D)
        g = np.random.default_rng(5); C = lambda u: -0.0025 * (u - 4) ** 2; rows = [(6.2 + 1.92 * i, j) for i in range(12) for j in (-1, 0, 1)]
        for i, (u, j) in enumerate(rows):
            wide = 2.35 * (1 - max(0, (u - 19) / 10)); u, v = u + (0.9 if j == 0 else 0) + 0.3 * (g.random() - 0.5), C(u) + j * wide * 0.86; l, w = 1.75 + 0.5 * g.random(), 0.66 + 0.2 * g.random(); t = math.radians(j * 16 + 20 * (g.random() - 0.5)); c, s = math.cos(t), math.sin(t); X = lambda a, b: (u + c * a - s * b, v + s * a + c * b)
            (L if i % 6 == 4 else B).go(("M", *X(-0.6, 0)), ("L", *X(0.1, -w)), ("L", *X(l, 0)), ("L", *X(0.1, w)), "Z").tint(*X(0, -w), *X(0, w))
    elif name == "echo_0":                                                                                       # two of the same blade, side by side
        hilt(T, end, 4.4); bands(T, end + 1, 2.8, 6); T.dot(end - 0.4, 0, 1.2); T.go(("M", 3.4, -4.6), ("C", 5.0, -4.2, 5.8, -3.4, 6.0, -2.4), ("L", 5.2, 0), ("L", 6.0, 2.4), ("C", 5.8, 3.4, 5.0, 4.2, 3.4, 4.6), ("C", 4.0, 2.0, 4.0, -2.0, 3.4, -4.6), "Z").tint(3, -5, 6, 5, W, G1, D)
        for m, r in ((-1, 26.2), (1, 27.0)): B.go(("M", 5.2, 2.5 * m - 1.15), ("C", 13, 2.5 * m - 1.9, 20, 2.5 * m - 2.7, r, 2.5 * m - 4.2), ("C", r - 4.4, 2.5 * m - 0.6, 14, 2.5 * m + 1.2, 5.2, 2.5 * m + 1.1), "Z").tint(10, 2.5 * m - 2, 12, 2.5 * m + 1.4); L.stroke(0.42, ("M", 7.0, 2.5 * m), ("C", 14, 2.5 * m - 0.3, 19, 2.5 * m - 1.0, r - 3.4, 2.5 * m - 2.8))
    elif name == "echo_1":                                                                                       # a blade at each end, one the other's reflection
        hilt(T, -4.6, 4.6, 0.9); bands(T, -3.6, 3.6, 7, 1.0)
        for m in (1, -1): T.go(("M", 3.8 * m, -2.4), ("L", 5.8 * m, -1.7), ("L", 5.8 * m, 1.7), ("L", 3.8 * m, 2.4), "Z").tint(4 * m, -2, 5 * m, 2, W, G1, D); r = 25.0 if m == 1 else 10.2; B.go(("M", 5.2 * m, -1.5 * m), ("C", (5 + r * 0.35) * m, -2.3 * m, (3 + r * 0.7) * m, -1.6 * m, r * m, (3.4 if m == 1 else 1.6) * m), ("C", (r * 0.78) * m, (2.6 if m == 1 else 1.9) * m, (4 + r * 0.3) * m, 2.2 * m, 5.2 * m, 1.7 * m), "Z").tint(8 * m, -2 * m, 9 * m, 2 * m); L.stroke(0.45, ("M", 6.8 * m, 0), ("C", (5 + r * 0.4) * m, -0.2 * m, (2 + r * 0.7) * m, 0.4 * m, (r - 2.6) * m, (2.4 if m == 1 else 0.9) * m))
        L.dot(0, 0, 0.7, W, W)
    elif name == "fall_0":                                                                                       # a great hammer
        hilt(T, -9.2, 17.0, 0.85); bands(T, -3.6, 3.6, 7, 0.95); T.dot(-9.8, 0, 1.3); T.go(("M", 13.4, -1.7), ("L", 16.4, -2.4), ("L", 16.4, 2.4), ("L", 13.4, 1.7), "Z").tint(13, -2, 15, 2, W, G1, D); T.go(("M", 24.4, -1.6), ("L", 27.8, 0), ("L", 24.4, 1.6), "Z").tint(24, -1, 26, 1)
        B.go(("M", 16.0, -5.6), ("L", 17.4, -7.6), ("L", 23.4, -7.6), ("L", 24.8, -5.6), ("L", 24.0, -3.6), ("L", 24.0, 3.6), ("L", 24.8, 5.6), ("L", 23.4, 8.6), ("L", 17.4, 8.6), ("L", 16.0, 5.6), ("L", 16.8, 3.6), ("L", 16.8, -3.6), "Z").tint(17, -8, 23, 8); [T.go(("M", 16.3, a), ("L", 24.5, a), ("L", 24.3, a + 0.9), ("L", 16.5, a + 0.9), "Z").tint(17, a, 22, a + 1, W, G1, D) for a in (-4.5, 3.6)]
        L.stroke(0.7, ("M", 18.4, -1.9), ("L", 22.4, -1.9), ("L", 22.4, 1.9), ("L", 18.4, 1.9), "Z"); L.dot(20.4, 0, 0.8, W, W); [L.stroke(0.55, ("M", 18.4, a), ("L", 22.4, a)) for a in (-6.4, 7.0)]
    elif name == "fall_1":                                                                                       # a cleaver as wide as a door
        hilt(T, end, 4.6, 0.95); bands(T, end + 1, 2.8, 6, 1.05); T.dot(end - 0.5, 0, 1.35); T.go(("M", 3.0, -3.0), ("L", 5.4, -3.6), ("L", 5.4, 3.0), ("L", 3.0, 2.4), "Z").tint(3, -3, 5, 3, W, G1, D)
        B.go(("M", 4.8, -3.4), ("L", 26.0, -4.6), ("L", 29.4, -1.0), ("L", 27.6, 6.4), ("C", 20, 7.8, 13, 7.0, 8.6, 5.2), ("C", 7.4, 3.6, 6.4, 2.8, 4.8, 2.6), "Z", ("M", 22.6, -2.2), ("L", 22.6, -0.4), ("L", 25.6, -0.4), ("L", 26.4, -1.4), ("L", 25.4, -2.4), "Z").tint(10, -5, 15, 7)
        L.stroke(0.6, ("M", 7.2, -1.8), ("L", 20.6, -2.5)); L.stroke(0.5, ("M", 9.4, 3.4), ("C", 14.0, 5.0, 20, 5.6, 26.2, 4.6)); [L.dot(u, 0.7 - 0.02 * u, 0.42, W, W) for u in (9.5, 13, 16.5, 20)]
    else:                                                                                                        # a mace with four flanges
        hilt(T, -8.6, 15.0, 0.82); bands(T, -3.4, 3.4, 6, 0.9); T.dot(-9.2, 0, 1.3); T.go(("M", 12.6, -1.8), ("L", 14.8, -2.2), ("L", 14.8, 2.2), ("L", 12.6, 1.8), "Z").tint(12, -2, 13, 2, W, G1, D); T.go(("M", 26.6, -1.5), ("L", 30.4, 0), ("L", 26.6, 1.5), "Z").tint(27, -1, 28, 1)
        B.go(("M", 14.6, -1.8), ("L", 16.4, -5.6), ("L", 20.6, -6.8), ("L", 24.8, -5.6), ("L", 26.8, -1.8), ("L", 26.8, 1.8), ("L", 24.8, 5.6), ("L", 20.6, 6.8), ("L", 16.4, 5.6), ("L", 14.6, 1.8), "Z").tint(18, -7, 22, 7); [B.go(("M", 15.6, 2.0 * m), ("L", 17.2, 3.9 * m), ("L", 24.0, 3.9 * m), ("L", 25.8, 2.0 * m), "Z").tint(18, 1 * m, 20, 5 * m, G2, D) for m in (1, -1)]
        for m in (1, -1): L.stroke(0.6, ("M", 17.6, 5.4 * m), ("L", 20.6, 6.0 * m), ("L", 23.8, 5.4 * m))
        L.stroke(0.9, ("M", 16.4, 0), ("L", 25.4, 0)); L.dot(20.8, 0, 1.3, W, W)
    return {"body": B, "trim": T, "light": L}

def ornament(e):
    p = Pen(16, 16)
    for m in (1, -1):
        if e == "flame": [leaf(p, [(a, b * m) for a, b in q], w) for q, w in ((((-1.6, 0.4), (-2.6, 4.6), (2.6, 4.0), (4.2, 9.4)), (0.7, 1.7, 1.1, 0.05)), (((0, 0.4), (0, 5.4), (6.4, 3.0), (9.0, 6.6)), (0.8, 1.5, 0.9, 0.05)), (((1.0, 0.2), (4.0, 3.2), (9.0, 0.6), (13.0, 2.8)), (0.7, 1.1, 0.7, 0.05)))]
        elif e == "ice": [p.go(("M", 0, 0), ("L", c * L * 0.55 - s * 0.95, (s * L * 0.55 + c * 0.95) * m), ("L", c * L, s * L * m), ("L", c * L * 0.55 + s * 0.95, (s * L * 0.55 - c * 0.95) * m), "Z").tint(0, 0, c * L, s * L * m, G2, G1, W) for a, L in ((112, 6.4), (82, 9.4), (54, 11.2), (28, 8.6)) for c, s in ((math.cos(math.radians(a)), math.sin(math.radians(a))),)]
        elif e == "storm": p.go(("M", -1.4, 0), ("L", 0.6, 3.6 * m), ("L", -1.0, 3.8 * m), ("L", 2.8, 7.2 * m), ("L", 1.4, 7.6 * m), ("L", 8.6, 11.6 * m), ("L", 4.6, 7.4 * m), ("L", 6.0, 7.0 * m), ("L", 2.6, 3.6 * m), ("L", 4.0, 3.2 * m), ("L", 1.8, 0), "Z").tint(0, 0, 7, 11 * m, G2, G1, W); p.go(("M", 1.4, 0.4 * m), ("L", 5.2, 2.6 * m), ("L", 5.0, 1.6 * m), ("L", 11.0, 3.8 * m), ("L", 6.6, 0.8 * m), ("L", 6.8, 1.6 * m), ("L", 2.8, 0), "Z").tint(1, 0, 10, 3 * m, G2, G1, W)
        elif e == "wind": [leaf(p, [(a, b * m) for a, b in q], w) for q, w in ((((1.6, 0.4), (2.0, 4.4), (-3.0, 8.0), (-9.6, 10.4)), (0.6, 1.5, 1.3, 0.05)), (((0.8, 0.4), (0.4, 3.6), (-4.0, 5.8), (-9.4, 7.0)), (0.6, 1.3, 1.1, 0.05)), (((0, 0.2), (-1.2, 2.6), (-4.6, 3.6), (-8.4, 3.8)), (0.6, 1.0, 0.8, 0.05)))]
        elif e == "shadow": [leaf(p, [(a, b * m) for a, b in q], w) for q, w in ((((0.8, 0), (4.6, 5.0), (0.6, 11.6), (-7.6, 8.6)), (0.9, 1.4, 1.0, 0.05)), (((0, 0), (1.8, 4.0), (-1.2, 7.4), (-5.8, 5.0)), (0.7, 1.0, 0.7, 0.05)))]
        elif e == "blood":
            leaf(p, [(-0.8, 0.2 * m), (-1.6, 9.4 * m), (8.0, 10.6 * m), (12.0, 3.2 * m)], (1.0, 1.35, 1.0, 0.05)); [p.go(("M", a, b * m), ("L", c, d * m), ("L", g, h * m), "Z").tint(a, b * m, c, d * m, G2, W) for a, b, c, d, g, h in ((-1.0, 3.2, -4.0, 4.8, -0.4, 5.2), (0.8, 6.6, -1.2, 9.8, 2.6, 7.6), (4.6, 7.8, 5.2, 11.2, 6.6, 7.4))]
        elif e == "stone": [p.go(("M", u, v0 * m), ("L", u + h, v0 * m), ("L", u + h + 0.5, (v0 + w) * m), ("L", u + 0.6, (v0 + w) * m), "Z").tint(u, v0 * m, u + h, (v0 + w) * m, W, G1, G2) for u, v0, w, h in ((-1.9, 0.4, 3.2, 4.0), (-1.2, 3.9, 2.9, 5.2), (-0.2, 7.1, 2.4, 6.4))]
    if e == "moon": p.go(("M", 8.6, -9.0), ("C", -5.8, -8.6, -5.8, 8.6, 8.6, 9.0), ("C", -0.8, 6.2, -0.8, -6.2, 8.6, -9.0), "Z").tint(-3, 0, 9, 0, G2, G1, W); p.dot(6.6, 0, 1.5)
    return p

def build(item, meshes, part):
    """Pictures for the inventory, and solids for the hand."""
    import mesh
    def write(n, p, kind="metal"):
        im = p.rgba(); u = im if im.dtype == np.uint8 else (np.clip(im, 0, 1) * 255).astype(np.uint8); u = u[..., [2, 1, 0, 3]]; q = os.path.join(item, "mesh", f"icon_{n}.png"); big = q[:-4] + "_big.png"; cv2.imwrite(big, u)
        a = u[..., 3:].astype(np.float32) / 255; s = cv2.resize(np.dstack([u[..., :3] * a, a * 255]).astype(np.float32), (256, 256), interpolation=cv2.INTER_AREA); cv2.imwrite(q, np.dstack([s[..., :3] / np.maximum(s[..., 3:] / 255, 1e-3), s[..., 3]]).clip(0, 255).astype(np.uint8))
        out = os.path.join(item, "mesh", n + ".png"); mesh.solid_tex(big, out, kind, S=BIG, light=0.22); return big, out
    BRUSH = {}
    def ground(seed=0):
        """Hairlines along the weapon, as a stone leaves them, and a few scratches from use."""
        if seed not in BRUSH:
            r = np.random.default_rng(90 + seed); n = cv2.GaussianBlur(r.standard_normal((1500, 1500)).astype(np.float32), (0, 0), sigmaX=34, sigmaY=0.75); n /= n.std(); s = np.zeros_like(n)
            for _ in range(46): x, y = r.integers(100, 1400, 2); l, a = r.uniform(12, 70), r.normal(0, 0.5); cv2.line(s, (int(x), int(y)), (int(x + l * math.cos(a)), int(y + l * math.sin(a))), float(r.uniform(0.4, 1)), 1, cv2.LINE_AA)
            M = cv2.getRotationMatrix2D((750, 750), 45, 1); BRUSH[seed] = [cv2.warpAffine(k, M, (1500, 1500))[238:238 + BIG, 238:238 + BIG] for k in (n, s)]
        return BRUSH[seed]
    def field():
        y, x = np.mgrid[0:BIG, 0:BIG].astype(np.float32) * 32 / BIG; return x, y, H * ((x - 8.2) - (y - 23.8)), H * ((x - 8.2) + (y - 23.8))
    def cells(x, y, size, seed):
        """How far from the middle of the nearest hammer blow, and from the next one."""
        r = np.random.default_rng(seed); n = int(32 / size) + 3; g = np.stack(np.meshgrid(np.arange(n), np.arange(n)), -1) - 1 + r.uniform(0.1, 0.9, (n, n, 2)); i, j = np.floor(y / size).astype(int) + 1, np.floor(x / size).astype(int) + 1; a = np.full(x.shape, 9.0); b = a.copy()
        for di in (-1, 0, 1):
            for dj in (-1, 0, 1): p = g[np.clip(i + di, 0, n - 1), np.clip(j + dj, 0, n - 1)]; q = np.hypot(p[..., 0] - x / size, p[..., 1] - y / size); b = np.where(q < a, a, np.minimum(b, q)); a = np.minimum(a, q)
        return a, b
    def finish(k, u, v, x, y):
        """The pattern in the steel, about -1 to 1. Every weapon has another."""
        w = mesh.noise(u * 0.55, v * 0.8, 200 + k); w2 = mesh.noise(u * 1.5, v * 1.9, 230 + k); kind = k % 8
        if kind == 0: return np.sin(v * 9 + w * 3.4 + 0.8 * w2)                                         # long folds
        if kind == 1: a, b = cells(x, y, 1.15, k); return 1.5 * np.clip(b - a, 0, 0.6) / 0.6 - 0.8 - 0.5 * a      # hammer blows
        if kind == 2: return np.sin(w * 11 + w2 * 1.6)                                                  # eddies
        if kind == 3: return np.sin(u * 5.2 + np.sin(v * 1.9) * 2.2 + w)                                # ripples across
        if kind == 4: c = (u % 3.6) - 1.8; return np.sin(np.hypot(c * 1.6, v) * 7.5 + 1.3 * w)          # eyes, one after another
        if kind == 5: return np.sin(v * 12 + 2.2 * np.sin(u * 1.4) + w2)                                # combed
        if kind == 6: r_ = np.floor(v * 1.05); c = (u * 0.85 + 0.5 * (r_ % 2)) % 1 - 0.5; return 1 - 2.8 * np.abs(np.hypot(c * 1.3, (v * 1.05) % 1 - 0.05) - 0.58)      # scales
        return np.sin((u + v) * 3.4 + w) * np.sin((u - v) * 3.4 - w)                                    # diamonds
    line = lambda d, w, k: np.exp(-((d - w) / k) ** 2)
    def forge(out, src, k):
        """A worked blade: a honed edge, a step where it was ground, a cut line with a row of small marks beside it, and a pattern in the steel inside that."""
        c = cv2.imread(out, -1).astype(np.float32); d = cv2.resize(mesh.outline(src), (BIG, BIG)); x, y, u, v = field(); hair, worn = ground(k % 4); s = mesh.smooth
        wide = float(np.percentile(d[d > 0], 98)); q = min(1.0, wide / 2.3); inner = s(1.16 * q, 1.34 * q, d); g = np.clip(finish(k, u, v, x, y), -1, 1)
        row = np.clip(np.sin((u * (5.2 if k % 2 else 6.4)) + (v * 2.6 if k % 3 == 0 else 0)) * 3, 0, 1) * np.exp(-((d - 0.86 * q) / (0.12 * q)) ** 4) * (wide > 1.1)                           # small marks between two lines
        m = 1 + 0.13 * g * inner + 0.022 * hair - 0.32 * row + 0.05 * (1 - inner) - 0.10 * s(1.2 * q, 2.4 * q, d)
        m = m * (1 - 0.46 * line(d, 1.16 * q, 0.055) - 0.36 * line(d, 0.56 * q, 0.045)) + 0.24 * line(d, 1.27 * q, 0.06) + 0.16 * line(d, 0.47 * q, 0.05)
        m = m + 0.30 * (1 - s(0.14, 0.42 * q, d)) - 0.12 * worn; c[..., :3] = np.clip(c[..., :3] * 0.86 * m[..., None], 0, 255); cv2.imwrite(out, c.astype(np.uint8))
    def chase(out, src, k):
        """Fittings: a beaded rim, scrollwork cut into the ground, and age in the cuts."""
        c = cv2.imread(out, -1).astype(np.float32); d = cv2.resize(mesh.outline(src), (BIG, BIG)); x, y, u, v = field(); hair, worn = ground(k % 4); s = mesh.smooth; inner = s(0.62, 0.76, d)
        w = mesh.noise(x * 1.15, y * 1.15, 300 + k % 5) + 0.2 * mesh.noise(x * 2.4, y * 2.4, 320 + k % 5); vine = np.abs(np.sin(w * 4.4)); cut = np.exp(-(vine / 0.20) ** 2) * inner; lip = np.exp(-((vine - 0.42) / 0.16) ** 2) * inner
        bead = np.clip(np.sin(u * 8.5) * np.sin(v * 8.5) * 2 + 0.3, 0, 1) * line(d, 0.44, 0.15); knurl = np.maximum(np.sin((u + v) * 8), np.sin((u - v) * 8)) * (np.abs(v) < 1.0) * (u < 3.0)
        m = 1 + 0.018 * hair - 0.34 * cut * (np.abs(v) > 1.0) + 0.14 * lip * (np.abs(v) > 1.0) + 0.16 * bead - 0.36 * line(d, 0.68, 0.05) - 0.05 * knurl - 0.08 * worn + 0.10 * (1 - s(0.1, 0.3, d)); c[..., :3] = np.clip(c[..., :3] * 0.92 * m[..., None], 0, 255); cv2.imwrite(out, c.astype(np.uint8))
    def grown(out, src, e):
        """Each element's own stuff: veins of fire, facets, feather barbs, petals, stone."""
        c = cv2.imread(out, -1).astype(np.float32); d = cv2.resize(mesh.outline(src), (BIG, BIG)); y, x = np.mgrid[0:BIG, 0:BIG] * 32 / BIG; hair, worn = ground(1); k = ELEMENTS.index(e); w = mesh.noise(x * 0.8, y * 0.8, 60 + k); r = np.hypot(x - 16, y - 16); a = np.arctan2(y - 16, x - 16); vein = lambda q, s: np.exp(-(q / s) ** 2)
        m = {"flame": 1 + 0.30 * vein(np.sin(r * 0.9 + w * 2.6), 0.22), "ice": 1 + 0.16 * np.sign(np.sin(a * 11 + r * 0.7)) + 0.2 * vein(np.sin(a * 11 + r * 0.7), 0.12), "storm": 1 + 0.26 * vein(np.sin(r * 1.4 + 2 * w), 0.2), "wind": 1 + 0.15 * np.sin(r * 4.2 + a * 5 + w), "shadow": 1 + 0.20 * np.sin(r * 5 + a * 9 + w), "moon": 1 + 0.12 * w, "blood": 1 - 0.26 * vein(np.sin(a * 6 + w * 1.5), 0.2), "stone": 1 - 0.30 * vein(np.sin(w * 4 + r * 0.6), 0.1) + 0.1 * w}[e]
        c[..., :3] = np.clip(c[..., :3] * (m + 0.012 * hair + 0.04 * mesh.noise(x * 4.2, y * 4.2, 70 + k) + 0.2 * np.exp(-(d / 0.3) ** 2) - 0.22 * line(d, 0.42, 0.05))[..., None], 0, 255); cv2.imwrite(out, c.astype(np.uint8))
    trash = []
    for a in ARMS:
        q = {k: write(f"arm_{a}_{k}", p) for k, p in weapon(a).items()}; forge(q["body"][1], q["body"][0], ARMS.index(a)); chase(q["trim"][1], q["trim"][0], ARMS.index(a)); s = {k: v[0] for k, v in q.items()}; trash += s.values()
        for k, h, N in (("body", 0.95, 104), ("trim", 1.3, 104), ("light", 0.4, 112)): mesh.puffed(meshes, f"arm_{a}_{k}", s[k], h, 2.0, N, [(s["body"], 0.95), (s["trim"], 1.3)] if k == "light" else (), lens=True); part(f"arm_{a}_{k}", f"arm_{a}_{k}", f"arm_{a}_{k}", "skin", shine=() if k == "light" else {"skin"})
    for e in ELEMENTS: big, out = write(f"orn_{e}", ornament(e)); grown(out, big, e); trash.append(big); mesh.puffed(meshes, f"orn_{e}", big, 1.15, 1.7, 108, lens=True); part(f"orn_{e}", f"orn_{e}", f"orn_{e}", "skin", shine={"skin"} if e in ("ice", "storm", "moon", "blood") else ())
    for q in trash: os.remove(q)
if __name__ == "__main__":
    def show(p): im = p.rgba(); im = im if im.dtype == np.uint8 else (np.clip(im, 0, 1) * 255).astype(np.uint8); return im
    def lay(ps, cols):
        out = np.full((384, 384, 3), 70.0)
        for p, c in zip(ps, cols): im = cv2.resize(show(p), (384, 384), interpolation=cv2.INTER_AREA).astype(float); a = im[..., 3:] / 255; out = out * (1 - a) + im[..., :3] * np.array(c) / 255 * a
        return out[..., ::-1]
    row = [lay(list(weapon(a).values()), ((190, 214, 255), (242, 206, 120), (120, 220, 255))) for a in ARMS]; r2 = [lay([ornament(e)], (c,)) for e, c in zip(ELEMENTS, ((255, 106, 43), (155, 227, 255), (245, 230, 99), (156, 240, 180), (107, 79, 168), (221, 228, 255), (194, 24, 60), (181, 155, 124)))]
    cv2.imwrite("/tmp/arms.png", np.vstack([np.hstack(row[:4]), np.hstack(row[4:8]), np.hstack(row[8:12]), np.hstack(row[12:]), np.hstack(r2[:4]), np.hstack(r2[4:])]).astype(np.uint8))
