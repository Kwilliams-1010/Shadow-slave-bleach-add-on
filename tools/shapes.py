"""What makes each player's form their own. The blade's style shapes the mask, its element grows the crest and whatever's on their back, and both are painted
pale so that the game can lay the blade's own colour over them. client/KinLayer.java puts them together. All original designs."""
import math, os, sys
import numpy as np
from sculpt import A, ball, cone, noise3, smooth, mix, unit, build as sculpt, preview, rotation
from folk import both, minus, above, below, flat
from court import torus
from kin import fig, shell, arm, R, BONE, DARK, GOLD, SILVER
PALE, LINE = 6, 7
STYLES = ("fang", "bloom", "step", "ward"); ELEMENTS = ("flame", "ice", "storm", "wind", "shadow", "moon", "blood", "stone")

def paint(seed, glow=(255, 255, 255)):
    def paints(f):
        def go(p, n, kind, edge):
            s = f.stuff(p)
            if getattr(f, 'hem', None): s = np.where(p[:, 1] < f.hem[0], f.hem[1], s)                              # the edge of a coat
            up = 0.5 + 0.42 * n[:, 1] + 0.14 * noise3(p, 1.5, seed); gr = noise3(p * A(1, 0.35, 1), 1.1, seed + 1, 3); crack = 1 - smooth(0.0, 0.035, np.abs(noise3(p, 2.6, seed + 2, 2)))
            T = {BONE: R((176, 160, 138), (255, 249, 234), 0.46 + 0.45 * up + 0.10 * gr), DARK: R((22, 26, 34), (84, 98, 112), 0.22 + 0.5 * up + 0.14 * gr), GOLD: R((120, 74, 26), (255, 226, 150), up), SILVER: R((96, 104, 130), (246, 250, 255), up), PALE: R((186, 188, 200), (255, 255, 255), 0.30 + 0.62 * up + 0.16 * gr), LINE: R((196, 196, 206), (255, 255, 255), up)}
            c = np.zeros_like(p); g = np.zeros_like(p)
            for k, q in T.items(): m = (kind == 1) & (s == k); c[m] = q[m]
            for k in (BONE, TOOTH):
                b = (kind == 1) & (s == k)
                if b.any(): c[b] = bone(f, p[b], n[b], seed, k == TOOTH)
            c[(kind == 1) & (s == VOID)] = (5, 4, 7); m = kind == 2; c[m] = 255; g[m] = glow; return f.tint(p, kind, c, g, seed) if getattr(f, 'tint', None) else (c, g)
        return go
    return paints
def bone(f, p, n, seed, tooth=False):
    """Old bone: ivory where it's been handled, brown where nobody could reach, with pores, a grain, and cracks as fine as hairs."""
    big, mid, fine = noise3(p, 3.2, seed + 11, 2), noise3(p * A(1, 0.45, 1), 0.8, seed + 12, 3), noise3(p, 0.22, seed + 13, 2); low = np.clip(1 - f.dist(p + n * 0.42) / 0.42, 0, 1); out = np.clip(-(f.dist(p - n * 0.10) + 0.10) / 0.10 + 0.5, 0, 1)
    c = R((232, 214, 178), (255, 247, 226), 0.58 + 0.26 * n[:, 1] + 0.22 * big + 0.12 * mid) if not tooth else R((214, 194, 150), (255, 250, 236), 0.70 + 0.2 * mid + 0.2 * n[:, 1])
    c = mix(c, (150, 112, 66), np.clip(0.26 * smooth(0.25, 1.0, big + 0.5 * mid), 0, 0.3) * (0.5 if tooth else 1)); c = mix(c, (74, 48, 32), 0.80 * smooth(0.10, 0.75, low))                                                                  # stains, and what's settled in the hollows
    c = c * (1 + 0.045 * noise3(p * A(2.4, 0.35, 2.4), 0.5, seed + 14, 2) + 0.035 * fine)[:, None]
    if not tooth:
        pore = smooth(1.15, 1.7, noise3(p, 0.17, seed + 15, 1) + 0.35 * big); c = mix(c, (112, 82, 52), 0.62 * pore)
        for k, (sc, wd, dark) in enumerate(((2.5, 0.040, 0.85), (1.2, 0.026, 0.34))): v = np.abs(noise3(p, sc, 77 if k == 0 else seed + 16, 2)); where = smooth(-0.2, 0.5, noise3(p, 3.4, 81, 1)) if k == 0 else smooth(0.35, 0.9, noise3(p, 1.7, seed + 17, 1)); c = mix(c, (58, 40, 26), dark * (1 - smooth(0.0, wd, v)) * where)
    if getattr(f, "eye", None):
        x, y = p[:, 0], p[:, 1]; ex, ey = f.eye; run = noise3(p * A(3.2, 0.16, 3.2), 0.9, seed + 21, 2); far = lambda top, L: smooth(top - L, top - 0.15 * L, y) * (y < top + 0.3); front = p[:, 2] < -4.2; drip = far(ey - 0.5, 3.0) * np.exp(-((np.abs(x) - ex) / 0.85) ** 2) * smooth(-0.05, 0.55, run)
        if f.bite or f.eye[1] == 28.4: drip = np.maximum(drip, 0.9 * far(24.7, 1.7) * np.exp(-(x / 2.3) ** 2) * smooth(0.0, 0.6, run))
        c = mix(c, (74, 12, 10), 0.90 * drip * front); g_ = gouge(p) * (0.4 if tooth else 1); c = mix(c, (48, 10, 9), 0.88 * g_); c = mix(c, (34, 26, 24), 0.55 * smooth(0.35, 1.1, smooth(31.0, 32.6, y) + smooth(3.7, 4.8, np.abs(x)) * 0.8 + 0.45 * big))
    if getattr(f, "bite", None) and not tooth:
        c = mix(c, (26, 9, 8), 0.94 * f.bite(p)[1])
        if f.long: c = mix(c, (34, 23, 16), 0.85 * (1 - smooth(0.02, 0.16, np.min([q(p) for q in f.long], axis=0))))     # the shadow under a fang
    return np.clip(c * 1.10, 0, 255)
def slab(a, ra, b, rb, n, k):
    """A cone squeezed flat along n: a blade, a feather, a splinter."""
    a, b, n = A(*a), A(*b), unit(A(*n)); ab = b - a; L2 = ab @ ab; n = unit(n - (n @ ab) / L2 * ab)      # always straight across
    def f(p):
        t = np.clip(((p - a) @ ab) / L2, 0, 1); d = p - a - t[:, None] * ab; h = d @ n; w = np.linalg.norm(d - h[:, None] * n, axis=1); r = ra + (rb - ra) * t
        q = np.sqrt(w * w + (h / k) ** 2); return (q - r) * np.clip(np.sqrt(w * w + h * h) / np.maximum(q, 1e-6), k, 1)
    return f
def curve(pts, n=5):
    """Smooth points through the ones given."""
    P = [A(*q) for q in pts]; P = [2 * P[0] - P[1]] + P + [2 * P[-1] - P[-2]]; out = []
    for i in range(1, len(P) - 2):
        for t in np.linspace(0, 1, n, endpoint=False): a, b, c, d = P[i - 1:i + 3]; out.append(0.5 * (2 * b + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t * t + (3 * b - a - 3 * c + d) * t ** 3))
    return out + [P[-2]]
def tube(f, bone, pts, r, what=PALE, n=4, flatten=None, k=0.5):
    q = curve(pts, n); w = np.interp(np.linspace(0, 1, len(q)), np.linspace(0, 1, len(r)), r); seg = [(slab(tuple(q[i]), w[i], tuple(q[i + 1]), w[i + 1], flatten, k) if flatten is not None else cone(tuple(q[i]), w[i], tuple(q[i + 1]), w[i + 1])) for i in range(len(q) - 1)]
    f.wear(bone, lambda p: np.min([s(p) for s in seg], axis=0), what)
def block(c, half, turn=(0, 0, 0), r=0.18):
    c, h, M = A(*c), A(*half) - r, rotation(turn)
    def f(p): q = np.abs((p - c) @ M) - h; return np.linalg.norm(np.maximum(q, 0), axis=1) + np.minimum(q.max(1), 0) - r
    return f
zig = lambda f, bone, pts, r, what=PALE: [f.wear(bone, slab(pts[i], r[i], pts[i + 1], r[i + 1], (0.1, 0.1, 1), 0.6), what) for i in range(len(pts) - 1)]

# ---- masks: which face, by style
MOUTH = {"fang": "fang", "ward": "ward"}                                                                          # the other two haven't got one
def bite(kind):
    """Teeth that are shut, and turned down at the corners: how far each part stands out, and how dark it is between them."""
    W, up, dn, sp = {"fang": (2.65, 0.84, 0.80, 0.80), "ward": (2.75, 0.95, 0.90, 0.80)}[kind]; amp = {"fang": 0.48, "ward": 0.50}[kind]; line = lambda x: 24.98 - 0.075 * x * x
    def go(p):
        x, y = p[:, 0], p[:, 1]; v = y - line(x); zz = amp * (1 - 0.4 * np.abs(x) / W) * 0.6366 * np.arcsin(np.cos(2 * math.pi * x / sp)); c = np.ones(len(p)); fade = 1 - 0.35 * np.abs(x) / W; ins = smooth(W + 0.10, W - 0.12, np.abs(x)) * smooth(up * fade + 0.14, up * fade - 0.10, v) * smooth(-dn * fade - 0.14, -dn * fade + 0.10, v)
        shut = np.exp(-((v + zz) / 0.125) ** 2); root = np.where(v + zz > 0, np.abs(np.sin(math.pi * (x / sp))), np.abs(np.cos(math.pi * (x / sp)))); gap = 0.75 * (1 - smooth(0.0, 0.20, root)) * smooth(0.0, 0.3, np.abs(v + zz)); return ins * (0.06 - 0.26 * shut - 0.10 * gap) + 0.07 * np.exp(-((v - up * fade - 0.2) / 0.2) ** 2) * c * (np.abs(x) < W), ins * np.clip(np.maximum(gap, 1.1 * shut), 0, 1)
    return go, line
def gouge(p):
    """Something had three claws, and missed the eye. Mostly."""
    out = np.zeros(len(p))
    for k, (x0, L) in enumerate(((0.75, 0.86), (1.65, 1.0), (2.55, 0.80))):
        a, b = A(x0 + 0.1, 28.9 + 3.0 * L), A(x0 + 1.05, 28.6 - 3.3 * L); d = b - a; u = ((p[:, :2] - a) @ d) / (d @ d); c = p[:, :2] - a - u[:, None] * d + A(0.10, 0) * np.sin(3.0 * u + k)[:, None]
        out = np.maximum(out, np.exp(-(np.hypot(c[:, 0], c[:, 1]) / (0.03 + 0.10 * np.sqrt(np.clip(4 * u * (1 - u), 0, 1)))) ** 2) * (u > 0) * (u < 1))
    return out * (p[:, 2] < -3)
def features(style, mouth=None):
    """The bone under a face: how far it stands off the head, everywhere. Brow, cheeks, nose and jaw go out; sockets and temples go in."""
    ey, ew = {"fang": (28.55, 1.35), "bloom": (28.4, 1.2), "step": (28.5, 1.7), "ward": (28.4, 1.5)}[style]; ex = 2.25 if style == "step" else 2.0; tilt = {"fang": 0.36, "step": 0.24, "bloom": 0.26, "ward": 0.30}[style]; g = lambda u, w: np.exp(-(u / w) ** 2)
    def h(p):
        x, y = p[:, 0], p[:, 1]; ax = np.abs(x); f = smooth(-1.2, -3.4, p[:, 2]); yy = y - tilt * (ax - ex)
        o = 0.52 * (1 - np.clip(x / 4.4, -1, 1) ** 2) * smooth(33.5, 29.5, y)                                                     # a face is round, and a head here isn't
        o += 0.78 * g(yy - ey - 1.25, 0.40) * g(ax - ex, 1.6) - 0.20 * g(yy - ey - 2.3, 0.6) * g(ax - ex, 1.6)                 # brow
        o -= 0.50 * g(np.hypot((ax - ex) / ew, (yy - ey) / 0.95), 0.95)                                                       # sockets
        o += 0.46 * g(x, 0.50) * smooth(26.7, 27.6, y) * smooth(30.2, 29.0, y) - 0.10 * g(ax - 0.95, 0.3) * g(y - 28.0, 0.9)        # the bridge of the nose
        o += 0.50 * g(ax - 3.15, 0.80) * g(y - 26.75 - 0.25 * (ax - 3), 0.50) - 0.50 * g(ax - 3.0, 0.75) * g(y - 25.4, 0.75)       # cheekbones, and the hollows below them
        o += 0.34 * g(y - 25.4, 0.75) * g(x, 2.0) - 0.22 * g(ax - 4.2, 0.6) * g(y - 30.2, 1.2) + 0.12 * g(x, 0.35) * smooth(30.4, 32.0, y)
        o += 0.30 * g(x, 1.15) * g(y - 23.75, 0.55) - 0.16 * g(x, 1.5) * g(y - 24.35, 0.22) * (1 if not mouth else 0) + 0.26 * g(ax - 3.45, 0.55) * g(y - 24.35, 0.70)          # chin, and the corners of the jaw
        if mouth: o += bite(mouth)[0](p)[0]
        elif style == "bloom": o += 0.16 * g(np.abs(x) - 0.45, 0.28) * smooth(26.6, 26.0, y)
        o -= 0.17 * gouge(p); n = np.abs(noise3(p, 2.5, 77, 2)); w = smooth(-0.2, 0.5, noise3(p, 3.4, 81, 1)); return o * f + 0.045 * noise3(p, 0.9, 78, 2) - 0.10 * (1 - smooth(0, 0.05, n)) * w
    return h, ex, ey, tilt
THIN = 0.24
down = lambda s: (lambda p: s(np.column_stack([p[:, 0], np.maximum(p[:, 1], 26.0), p[:, 2]])))                       # straight down past the chin, not under it
def plate(style, off=0.0, thin=THIN, mouth=None):
    """A sheet of bone that follows all of that."""
    h, *_ = features(style, mouth); s0 = down(shell(0))
    def f(p): q = np.full(len(p), 9.0); d = s0(p); near = d < 2.6; q[near] = 0; o = 0.95 + off + h(p[near]); q[near] = np.maximum(d[near] - o, o - thin - d[near]) * 0.72; q[~near] = d[~near] - 1.6; return q
    return f
def behind(low, back):
    """What's behind the holes: nothing. Nobody's own face shows through a mask."""
    s0 = down(shell(0)); return lambda p: np.maximum.reduce([s0(p) - 0.70, 0.53 - s0(p), p[:, 2] + back + 0.12, low - p[:, 1], p[:, 1] - 31.7, np.abs(p[:, 0]) - 4.25])
TOOTH, VOID = 8, 9
def visage(f, style, low, back=1.0, bone="head", mouth=None):
    """One of four faces, from the brow down to {low}: thin bone, chipped along its edges."""
    cut = lambda g, only: f.cut(both(g, lambda p: p[:, 2] + 4.74), only)                                        # holes in the bone, not in what's behind it
    f.lift = 0.80; _, ex, ey, tilt = features(style); full = low < 26; rag = lambda p, s: 0.22 * noise3(p, 1.3, s, 2) + 0.10 * noise3(p, 0.45, s + 3, 1)
    mouth = (mouth or MOUTH.get(style)) if full else None; f.bite = bite(mouth)[0] if mouth else None; f.eye = (ex, ey); f.long = []
    f.wear(bone, both(plate(style, mouth=mouth), lambda p: np.maximum.reduce([p[:, 2] + back + 0.5 * rag(p, 90), np.abs(p[:, 0]) - 4.62 + 0.10 * np.clip(27.6 - p[:, 1], 0, 3.4) + 0.9 * np.clip(24.1 - p[:, 1], 0, 2) + 0.6 * rag(p, 94), low - p[:, 1] + (0.5 if full else 1) * rag(p, 91) + (0.042 * p[:, 0] ** 2 if full else 0), p[:, 1] - 32.15 + 0.035 * p[:, 0] ** 2 + 1.0 * rag(p, 92)])), BONE); f.wear(bone, behind(23.7 if full else low + 0.3, back), VOID)
    for m in (1, -1):
        dg = math.degrees(math.atan(tilt)) * m
        if style == "fang":
            cut(ball((ex * m, ey, -5.0), (1.42, 0.66, 2.4), (0, 0, dg + 5 * m)), "horn"); f.light(bone, ball((ex * m, ey, -4.68), (1.02, 0.25, 0.30), (0, 0, dg + 5 * m)))
        elif style == "bloom":
            cut(ball((ex * m, ey, -5.0), (1.30, 0.82, 2.4), (0, 0, dg + 6 * m)), "horn"); f.light(bone, ball((ex * m * 0.96, ey - 0.04, -4.68), (0.36, 0.36, 0.30)))
        elif style == "step":
            cut(cone((1.0 * m, ey - 0.36, -5.0), 0.50, (4.0 * m, ey + 0.50, -5.0), 0.24), "horn"); cut(cone((1.0 * m, ey - 0.36, -6.2), 0.50, (4.0 * m, ey + 0.50, -6.2), 0.24), "horn"); f.light(bone, cone((1.2 * m, ey - 0.25, -4.72), 0.22, (3.7 * m, ey + 0.32, -4.72), 0.08))
        else:
            cut(block((ex * m, ey, -5.2), (1.36, 0.70, 2.0), (0, 0, dg + 3 * m), 0.30), "horn"); f.light(bone, block((ex * m, ey, -4.68), (1.02, 0.24, 0.24), (0, 0, dg + 3 * m)))
        if full or low < 26.9: cut(slab((0.30 * m, 27.15, -5.6), 0.13, (0.42 * m, 26.45, -5.6), 0.30, (0, 0, 1), 4.0), "horn")                                      # the nose: two openings, close together
        cut(ball((3.1 * m, 30.05 + 0.2, -5.0), (0.10, 0.10, 2.0)), "horn"); cut(ball((3.0 * m, 26.15, -5.0), (0.12, 0.12, 2.0)), "horn")                                        # where the nerves went through
    if full and style == "bloom" and not mouth: cut(lambda p: 0.7 * np.maximum.reduce([np.abs(p[:, 0] - 0.24 * 0.6366 * np.arcsin(np.sin(2 * math.pi * p[:, 1] / 0.56))) - 0.19 * np.sqrt(np.clip((26.2 - p[:, 1]) * (p[:, 1] - 23.4) / 1.96, 0, 1)), p[:, 1] - 26.2, 23.4 - p[:, 1]]), "horn")      # it opens the other way
    if full and style == "step" and not mouth:                                                                     # nothing to bite with: only somewhere for the breath to go
        for m in (1, -1):
            for k in range(3): cut(slab(((0.50 + 0.58 * k) * m, 25.80 - 0.26 * k, -5.6), 0.13, ((0.86 + 0.74 * k) * m, 24.60 - 0.12 * k, -5.6), 0.05, (0, 0, 1), 6.0), "horn")
    if mouth == "fang":
        line = bite("fang")[1]; z = lambda x, y: -4.0 - 0.95 - float(features(style, mouth)[0](A((x, y, -4.9)))[0])
        for m in (1, -1):                                                                                         # two long ones, over the rest
            x = 1.50; y0, y1 = line(x) + 0.74, line(x) - 1.50; zz = min(z(x * m, y0), z(x * m, y1), z(x * m, line(x) + 0.35)) - 0.10; mid = (x * m * 0.99, line(x) - 0.05, zz - 0.16)
            for q in (slab((x * m, y0, zz + 0.16), 0.22, mid, 0.28, (0, 0, 1), 0.8), slab(mid, 0.28, (x * m * 0.95, y1, zz + 0.02), 0.03, (0, 0, 1), 0.8)): f.wear(bone, q, TOOTH); f.long.append(q)
BACK, LOW = 3.45, 23.2                                                                                                      # only the face: nothing goes round the head
def hollow_mask(style, stage):
    f = fig(); low = {1: 27.0 if style != "ward" else 26.6, 2: LOW}[stage]; visage(f, style, low, BACK)
    return f
def bearer_mask(style):
    """The same four faces, whole again, and gold where it broke."""
    f = fig(); visage(f, style, LOW, BACK); way = {"fang": 1, "bloom": -1, "step": 0.6, "ward": -0.6}[style]; over = plate(style, 0.05, 0.16, MOUTH.get(style))
    seam = lambda y: way * (1.5 * np.sin(0.55 * (y - 22)) + (y - 28) * 0.18) + 0.16 * np.sin(3.1 * y) + 0.07 * np.sin(8.3 * y + 1); front = lambda p: np.maximum(p[:, 2] + BACK + 0.15, 27.3 - p[:, 1])
    f.wear("head", both(both(lambda p: np.maximum(np.abs(p[:, 0] - seam(p[:, 1])) - 0.11, over(p)), front), below(32.2)), GOLD)
    for y, x1, dy in ((30.9, 3.1 * way, 0.7), (29.6, -1.9 * way, 0.5)):
        x0 = float(seam(np.array(y))); lo, hi = min(x0, x1), max(x0, x1); f.wear("head", both(lambda p, y=y, x0=x0, x1=x1, dy=dy, lo=lo, hi=hi: np.maximum.reduce([np.abs(p[:, 1] - y - dy * (p[:, 0] - x0) / (x1 - x0) - 0.09 * np.sin(5 * p[:, 0])) - 0.085, lo - p[:, 0], p[:, 0] - hi, over(p)]), front), GOLD)
    return f
def broken(f, keep):
    """Only as much of it as that. What's behind the holes stops a little sooner, so that it's never seen past the edge."""
    inner = lambda p: keep(p) * -1 + 0.24; cut = [inner if w == VOID else (lambda p: -keep(p)) for _, w in f.of]; f.hard = [(b, minus_(g, c)) for (b, g), c in zip(f.hard, cut)]; f.of = [(minus_(g, c), w) for (g, w), c in zip(f.of, cut)]
    f.glow = [(b, minus_(g, inner)) for b, g in f.glow if min(minus_(g, inner)(np.random.default_rng(1).uniform((-6, 22, -7), (6, 34, 3), (60000, 3)))) < 0]; return f
minus_ = lambda g, c: (lambda p: np.maximum(g(p), c(p)))
def part(make, how, flip=1):
    """A mask that hasn't grown yet: half of it, or a piece over one eye."""
    def go():
        w = lambda v, a, s: a * np.sin(1.7 * v + s) + 0.5 * a * np.sin(4.3 * v + 1 + s)
        half = lambda p: flip * p[:, 0] + 0.25 + w(p[:, 1], 0.28, 0.4)
        bit = lambda p: np.minimum.reduce([flip * p[:, 0] - 0.35 + w(p[:, 1], 0.22, 2.0), p[:, 1] - 26.9 + 0.20 * flip * p[:, 0] + w(p[:, 0], 0.22, 1.0)])
        return broken(make(), half if how == "half" else bit)
    return go
def piece(style):
    """What an Unmasked kept: a different part of the face for each."""
    f = fig(); f2 = fig(); visage(f, style, LOW if style in ("bloom",) else 26.6, BACK, mouth="fang" if style == "bloom" else None)
    wave = lambda v, a: a * np.sin(1.8 * v) + 0.5 * a * np.sin(4.7 * v + 1)
    keep = {"fang": lambda p: 0.7 + wave(p[:, 1], 0.5) - p[:, 0],                                                # the left half
            "bloom": lambda p: np.maximum(p[:, 1] - 27.0 - wave(p[:, 0], 0.4) - 0.55 * p[:, 0], -2.4 + wave(p[:, 1], 0.3) - p[:, 0]),      # the jaw and one cheek
            "step": lambda p: 29.2 + wave(p[:, 0], 0.3) - 0.42 * p[:, 0] - p[:, 1] - 0.9,                          # a strip across the brow and one eye
            "ward": lambda p: p[:, 0] + 0.6 + wave(p[:, 1], 0.45)}[style]                                         # the right half
    return broken(f, lambda p: -keep(p))

# ---- crests: what the element grows from the head
def crest(e):
    f = fig(); H = "head"
    for m in (1, -1):
        if e == "flame":
            for k, (z, h) in enumerate(((-1.4, 8.6), (0.8, 7.0), (2.8, 5.2))): tube(f, H, [(3.7 * m, 30.6, z), (6.4 * m, 31.8, z + 0.5), (5.9 * m, 31.2 + h * 0.55, z + 1.6), (7.9 * m, 30.6 + h, z + 2.6)], (1.05, 1.0, 0.75, 0.06), flatten=(0.2 * m, 0, 1), k=0.6)
        elif e == "ice":
            for z, a, L in ((-1.8, 68, 7.5), (-0.4, 46, 10.5), (1.0, 24, 8.5), (2.4, 58, 6.5), (0.4, 4, 5.5)):
                d = A(m * math.cos(math.radians(a)), math.sin(math.radians(a)), 0.22); o = A(3.4 * m, 30.2, z); q = o + d * L * 0.62; f.wear(H, slab(tuple(o), 0.55, tuple(q), 0.95, (0, 0.2, 1), 0.7), PALE); f.wear(H, slab(tuple(q), 0.95, tuple(o + d * L), 0.04, (0, 0.2, 1), 0.7), PALE)
        elif e == "storm":
            zig(f, H, [(3.8 * m, 30.4, -1.6), (7.0 * m, 31.6, -0.9), (5.8 * m, 33.6, -0.4), (9.4 * m, 35.8, 0.4), (8.0 * m, 37.4, 0.8), (11.4 * m, 42.0, 1.8)], (0.85, 0.9, 0.8, 0.8, 0.62, 0.05)); zig(f, H, [(4.2 * m, 28.6, 0.6), (7.0 * m, 28.4, 1.6), (6.4 * m, 29.9, 2.0), (10.4 * m, 31.2, 3.4)], (0.7, 0.72, 0.6, 0.05))
        elif e == "wind":
            for k in range(4): tube(f, H, [(4.1 * m, 31.4 - 1.35 * k, -1.2 + 0.7 * k), (6.6 * m, 33.2 - 1.3 * k, 3.2), ((8.0 - 0.6 * k) * m, 35.0 - 1.9 * k, 8.2 - 0.5 * k), ((7.6 - 0.9 * k) * m, 37.4 - 2.4 * k, 13.4 - 1.6 * k)], (0.7, 1.05, 0.95, 0.05), flatten=(1 * m, -0.5, 0.2), k=0.34)
        elif e == "shadow":
            for z, L, r in ((-0.8, 1.0, 1.05), (2.0, 0.74, 0.85)): tube(f, H, [(3.8 * m, 31.2, z), (7.2 * m, 33.6, z + 0.8), (10.0 * m, 31.6, z + 1.6), (10.2 * m, 31.6 - 5.4 * L, z + 1.4), (8.0 * m, 31.6 - 9.6 * L, z + 0.2)], (r, r * 0.92, r * 0.75, r * 0.5, 0.05))
        elif e == "moon":
            tube(f, H, [(3.9 * m, 29.0, 0.4), (4.9 * m, 30.0, 2.2)], (0.6, 0.45))
        elif e == "blood":
            q = [(3.7 * m, 30.8, -1.6), (7.4 * m, 32.8, -2.4), (8.4 * m, 36.6, -3.6), (5.8 * m, 40.0, -4.8), (2.0 * m, 40.6, -5.6)]; tube(f, H, q, (1.15, 1.05, 0.85, 0.55, 0.05)); c = curve(q, 4)
            for k in (4, 7, 10): d = unit(c[k] - A(3.5 * m, 35.5, c[k][2])); f.wear(H, cone(tuple(c[k]), 0.45, tuple(c[k] + d * 2.3 + A(0, 0.5, 0)), 0.04), PALE)
        else:
            for k, (a, h) in enumerate(((16, 5.4), (48, 4.2), (80, 3.2), (112, 2.6))): t = math.radians(a); f.wear(H, block((4.6 * m * math.sin(t), 31.0 + h / 2, 0.6 - 4.6 * math.cos(t)), (0.95, h / 2 + 0.6, 0.8), (-9 * math.cos(t), 0, -11 * m * math.sin(t)), 0.22), PALE)
    if e == "flame": tube(f, H, [(0, 31.6, -1.6), (0.5, 35.4, -1.2), (-0.6, 38.6, 0.4), (0.4, 43.0, 1.8)], (1.15, 1.05, 0.7, 0.05), flatten=(1, 0, 0), k=0.7); tube(f, H, [(0, 31.8, 1.8), (-0.4, 34.6, 2.6), (0.4, 38.4, 4.6)], (1.0, 0.85, 0.05), flatten=(1, 0, 0), k=0.7)
    if e == "moon": f.wear(H, lambda p: np.maximum.reduce([np.hypot(p[:, 0], p[:, 1] - 33.6) - 9.4, 8.3 - np.hypot(p[:, 0], p[:, 1] - 36.6), np.abs(p[:, 2] - 3.0) - 0.5]), PALE); f.light(H, ball((0, 38.4, 3.0), (1.25, 1.25, 1.25)))
    if e == "stone": f.wear(H, block((0, 34.4, -4.0), (1.15, 3.4, 0.9), (-9, 0, 0), 0.22), PALE)
    return f

# ---- what it grows from the back, once they let it out
def back(e):
    f = fig(); B = "body"; far = lambda a, r: A(math.cos(math.radians(a)) * r, math.sin(math.radians(a)) * r, 0)
    for m in (1, -1):
        M = A(m, 1, 1)
        if e == "flame":
            for k, (a, L) in enumerate(((78, 15), (56, 18.5), (34, 17), (12, 13.5), (-12, 9.5))):
                o = A(1.6, 21.0 - 0.7 * k, 3.0); d = far(a, 1); s = far(a + 90, 1); P = [o, o + d * L * 0.36 - s * 1.0 + A(0, 0, 2.2), o + d * L * 0.7 + s * 1.3 + A(0, 0, 3.6), o + d * L + s * 3.4 + A(0, 0, 4.6)]; tube(f, B, [tuple(q * M) for q in P], (0.9, 1.9, 1.35, 0.05), n=5, flatten=(0.1 * m, 0, 1), k=0.4)
        elif e == "ice":
            for k, (a, L) in enumerate(((82, 13), (62, 17), (42, 18.5), (22, 15), (2, 11), (-18, 7.5))):
                d = far(a, 1); o = A(3.0, 21.0 - 0.5 * k, 3.6 + 0.35 * k) + d * 2.2; q = o + d * L * 0.6
                f.wear(B, slab(tuple(o * M), 0.35, tuple(q * M), 1.45, (0.15 * m, 0, 1), 0.36), PALE); f.wear(B, slab(tuple(q * M), 1.45, tuple((o + d * L) * M), 0.05, (0.15 * m, 0, 1), 0.36), PALE)
        elif e == "storm":
            for k in range(4):
                a = 68 - 40 * k; d = far(a, 1); s = far(a + 90, 1); o = A(0, 21.5, 6.4) + d * 11.2; zig(f, B, [tuple((o + d * u + s * v) * M) for u, v in ((0, 0), (2.6, 1.3), (2.3, -0.9), (5.2, 0.6), (4.8, -0.8), (8.6, 0.7))], (0.75, 0.8, 0.7, 0.7, 0.5, 0.05))
        elif e == "wind":
            for row, (L, a0) in enumerate(((17, 66), (10.5, 20))):
                for k in range(6 - row): a = a0 - 15 * k; o = A(1.8 + 1.0 * k * (1 - row), 21.4 - 0.2 * k - 3.0 * row, 3.0 + 0.3 * k); d = far(a, 1); l = L * (1 - 0.09 * k); P = [o, o + d * l * 0.5 + A(0, 0.4, 1.4), o + d * l + A(0.6, -1.4, 3.0)]; tube(f, B, [tuple(q * M) for q in P], (0.5, 1.35, 0.1), n=4, flatten=(0.12 * m, 0.15, 1), k=0.26)
        elif e == "shadow":
            for k in range(4): x = 1.0 + 1.7 * k; tube(f, B, [(x * m, 22.0 - 0.3 * k, 2.8), ((x + 2.6 + k) * m, 25.0 - k, 6.4), ((x + 4.2 + 1.2 * k) * m, 16.5 - 0.6 * k, 8.8), ((x + 2.6 + 1.2 * k) * m, 7.0 + 1.3 * k, 7.6), ((x + 0.4 + 1.0 * k) * m, 3.0 + 2.2 * k, 5.6)], (0.95, 1.1, 0.95, 0.65, 0.05), n=4)
        elif e == "moon":
            for k in range(3): a = 74 - 34 * k; f.wear(B, both(ball(tuple((A(0, 21.5, 6.2) + far(a, 15.6)) * M), (1.55 - 0.25 * k,) * 3), lambda p, c=(A(0, 21.5, 6.2) + far(a, 15.6)) * M, r=1.35 - 0.25 * k: r - np.linalg.norm(p - c - A(0.9 * m, 0.7, -0.9), axis=1)), PALE)
        elif e == "blood":
            for k, (a, L) in enumerate(((72, 17), (30, 16), (-14, 11.5))):
                o = A(1.6, 21.2 - 1.2 * k, 3.0); d = far(a, 1); s = far(a + 90, 1); P = [tuple(q * M) for q in (o, o + d * L * 0.4 + s * 1.8 + A(0, 0, 2.4), o + d * L * 0.8 + s * 0.4 + A(0, 0, 3.6), o + d * L - s * 3.6 + A(0, 0, 3.0))]; tube(f, B, P, (1.0, 0.8, 0.6, 0.05), n=5); c = curve(P, 5)
                for j in range(3, 14, 3): t = unit(c[j + 1] - c[j]); g = unit(np.cross(t, A(0, 0, 1))) * (1 if j % 2 else -1); f.wear(B, cone(tuple(c[j]), 0.5, tuple(c[j] + g * 2.5 + t * 0.9), 0.04), PALE)
        else:
            for k, (a, r, h) in enumerate(((70, 10.5, 2.6), (40, 11.5, 3.0), (10, 11.0, 2.7), (-20, 9.5, 2.2))): c = A(0.5, 20.5, 5.0 + 0.5 * k) + far(a, r); f.wear(B, block(tuple(c * M), (h * 0.8, h * 1.15, 1.0), (4, 0, m * (a - 90) * 0.8), 0.4), PALE); f.light(B, block(tuple(c * M + A(0, 0, -0.95)), (h * 0.12, h * 0.6, 0.16), (4, 0, m * (a - 90) * 0.8), 0.1))
    if e == "storm": f.wear(B, lambda p: torus((0, 21.5, 6.4), 10.6, 0.42)(p), PALE); f.wear(B, cone((0, 21.5, 2.4), 0.5, (0, 21.5, 6.4), 0.7), PALE); [f.wear(B, cone((0, 21.5, 6.4), 0.34, tuple(A(0, 21.5, 6.4) + far(a, 10.6)), 0.26), PALE) for a in (45, 135, 225, 315)]
    if e == "moon": f.wear(B, lambda p: np.maximum.reduce([np.hypot(p[:, 0], p[:, 1] - 21.5) - 13.2, 11.6 - np.hypot(p[:, 0], p[:, 1] - 25.4), np.abs(p[:, 2] - 6.2) - 0.5]), PALE); f.light(B, ball((0, 36.6, 6.2), (1.7, 1.7, 1.7)))
    if e == "stone": [f.wear(B, block((0, 22.0 - 2.6 * k, 3.5 + 0.2 * k), (1.1, 1.1, 1.1), (12, 0, 45), 0.25), PALE) for k in range(4)]
    return f

# ---- what each race wears when it lets go
def tails(f, count, top, bottom, spread, what, trim, gapf=30):
    """The skirts of a long coat, split at the front."""
    f.hem = (bottom - 4.5 * (2 * math.pi - 2 * math.radians(gapf)) / count + 1.9, trim)
    for k in range(count):
        a = math.radians(gapf + (360 - 2 * gapf) * (k + 0.5) / count) ; d = A(math.sin(a), 0, -math.cos(a)); s = A(math.cos(a), 0, math.sin(a)); w = (2 * math.pi - 2 * math.radians(gapf)) / count
        o = A(d[0] * 4.7, top, d[2] * 2.9); q = A(d[0] * (4.7 + spread), bottom + (1.2 if k % 2 else 0), d[2] * (2.9 + spread)); g = slab(tuple(o), 3.9 * w, tuple(q), 4.5 * w, tuple(d), 0.16)
        n = "coat_l" if d[0] > 0.3 else "coat_r" if d[0] < -0.3 else "coat_b"; f.wear(n, g, what)
def pauldron(f, m, what, trim, layers=3, r=3.6):
    n = "right_arm" if m < 0 else "left_arm"
    for k in range(layers): f.wear(n, both(minus(ball(((6.3 + 0.45 * k) * m, 23.9 - 1.6 * k, 0), (r - 0.2 * k, 2.3, r - 0.15 * k), (0, 0, 20 * -m)), ball((5.8 * m, 22.5 - 1.6 * k, 0), (r - 0.75, 2.3, r - 0.75))), above(22.5 - 1.7 * k)), what if k % 2 == 0 else trim)
def bracer(f, m, what, trim):
    n = "right_arm" if m < 0 else "left_arm"; f.wear(n, minus(arm(m, 0.72, 12.8, 18.0), arm(m, 0.28, 12, 19)), what); f.wear(n, minus(arm(m, 0.9, 17.2, 18.1), arm(m, 0.4, 12, 19)), trim); f.wear(n, minus(arm(m, 0.9, 12.7, 13.6), arm(m, 0.4, 12, 19)), trim)
def cuirass(f, what, y0=16.4): f.wear("body", both(both(minus(flat(cone((0, 23.8, 0), 5.0, (0, 15.6, 0), 5.7), 0.68), flat(cone((0, 24.8, 0), 4.5, (0, 14.6, 0), 5.2), 0.64)), below(23.7)), above(y0)), what)
def coat(f):
    for n, x, z in (("coat_l", 2.4, 0), ("coat_r", -2.4, 0), ("coat_b", 0, 2)): f.bone(n, "body", (x, 14, z))
def form(race):
    f = fig(); coat(f)
    if race == "reaper":                                                                                          # a coat for the end of the world: high collar, long tails, plates down one arm
        cuirass(f, DARK, 12.6); tails(f, 9, 13.0, 3.2, 2.2, DARK, SILVER); f.wear("body", both(both(minus(flat(cone((0, 21, 0), 5.2, (0, 28.2, 1.0), 6.6), 0.8), flat(cone((0, 20.6, 0), 4.7, (0, 28.6, 1.0), 6.2), 0.78)), above(22.6)), lambda p: np.maximum(p[:, 1] - 27.4 + 0.45 * np.maximum(0, -p[:, 2]), -p[:, 2] - 3.6 + 0.4 * np.abs(p[:, 0]))), DARK)
        for m in (1, -1): f.wear("body", cone((0.9 * m, 13.0, -4.25), 0.32, (3.6 * m, 23.0, -3.7), 0.36), SILVER); bracer(f, m, DARK, SILVER)
        pauldron(f, -1, SILVER, DARK, 4, 3.8); pauldron(f, 1, DARK, SILVER, 2, 3.4); f.wear("body", block((0, 13.2, 0), (5.1, 0.6, 3.5), r=0.4), SILVER); f.light("body", ball((0, 19.6, -4.0), (0.6, 1.3, 0.4)))
    elif race == "wakeful":                                                                                       # thin silver, everywhere, and nothing that could make a noise
        cuirass(f, SILVER, 17.0); f.light("body", ball((0, 20.8, -3.95), (1.2, 0.7, 0.4))); f.wear("body", lambda p: torus((0, 20.8, -3.9), 1.65, 0.26, (1.25, 0.8))(p), LINE); tails(f, 6, 15.4, 7.4, 1.3, SILVER, LINE, 70)
        for m in (1, -1):
            pauldron(f, m, SILVER, LINE, 2, 3.3); bracer(f, m, SILVER, LINE); n = "right_arm" if m < 0 else "left_arm"; f.light(n, ball((8.9 * m, 24.6, -0.2), (0.5, 0.85, 0.85)))
            for k in range(3): f.wear(n, slab((8.6 * m, 17.4 - 1.5 * k, 0.6), 0.6, ((11.4 - 0.4 * k) * m, 20.6 - 1.7 * k, 3.4), 0.05, (0.3 * m, -0.6, 0.4), 0.4), LINE)
        f.wear("head", lambda p: torus((0, 33.0, 6.0), 6.0, 0.24)(p), LINE)
        for k in range(8): a = math.radians(45 * k + 22.5); f.wear("head", cone((6.0 * math.cos(a), 33.0 + 6.0 * math.sin(a), 6.0), 0.36, ((7.4 + (k % 2)) * math.cos(a), 33.0 + (7.4 + (k % 2)) * math.sin(a), 6.0), 0.05), LINE)
    else:                                                                                                         # a keepsake that decided to look after them
        cuirass(f, GOLD, 15.4); f.light("body", ball((0, 20.0, -4.0), (0.9, 0.9, 0.45))); f.wear("body", lambda p: torus((0, 20.0, -3.95), 1.35, 0.3)(p), LINE); tails(f, 8, 14.6, 8.6, 1.3, GOLD, LINE, 46)
        for m in (1, -1):
            pauldron(f, m, GOLD, LINE, 3, 3.6); bracer(f, m, GOLD, LINE)
            for k in range(3): f.wear("right_arm" if m < 0 else "left_arm", ball(((9.4 + 0.12 * k) * m, 14.4 + 2.6 * k, -0.3), (0.45, 1.2, 1.7), (0, 0, 10 * m)), GOLD)
            for k in range(3): t = math.radians(20 + 34 * k); f.wear("head", slab((4.6 * m * math.sin(t), 31.6, -4.6 * math.cos(t) + 0.2), 0.7, (5.6 * m * math.sin(t), 35.4 - 0.8 * k, -5.6 * math.cos(t) + 0.4), 0.06, (math.sin(t) * m, 0, -math.cos(t)), 0.45), GOLD)
        f.wear("head", minus(both(both(shell(0.85), above(30.4)), below(31.6)), shell(0.3)), GOLD)
    return f
def splinters():
    f = fig()
    for k in range(5): a = math.radians(20 + 35 * k); c = A(8.6 * math.cos(a), 28.6 + 8.2 * math.sin(a), 6.2); d = unit(A(math.cos(a), math.sin(a), 0.15)); L = (1.5, 2.1, 2.6, 2.1, 1.5)[k]; f.wear("head", slab(tuple(c - d * L * 0.7), 0.8, tuple(c + d * L), 0.07, (0, 0, 1), 0.5), BONE); f.light("head", ball(tuple(c - d * L * 0.3 + A(0, 0, -0.45)), (0.28, 0.28, 0.2)))
    return f
def armour():
    """Unfolded: what an Unmasked used to be. The blade's colour goes over the plates."""
    f = fig(); coat(f); cuirass(f, PALE); f.light("body", ball((0, 20.6, -3.8), (0.75, 1.05, 0.45)))
    for m in (1, -1): f.wear("body", cone((0.4 * m, 17.2, -3.9), 0.46, (3.8 * m, 22.8, -3.5), 0.55), LINE); pauldron(f, m, PALE, LINE); bracer(f, m, PALE, LINE)
    tails(f, 8, 15.4, 7.6, 1.5, PALE, LINE, 44); return f
def growth(stage):
    """What a Hollow grows below the neck."""
    f = fig(); big = stage == 3
    for m in (1, -1):
        n = "right_arm" if m < 0 else "left_arm"; f.wear(n, both(minus(ball((6.6 * m, 23.4, 0), (3.6, 2.6, 3.4), (0, 0, 18 * -m)), ball((6.0 * m, 22.2, 0), (2.6, 2.4, 2.6))), above(21.9)), BONE)
        for z, h in ((-1.6, 1.4), (0.2, 2.4), (2.0, 1.4)): f.wear(n, cone((8.2 * m, 24.6, z), 0.62, (10.2 * m, 24.4 + h, z * 1.5), 0.07), BONE)
        f.wear(n, minus(arm(m, 0.72, 12.8, 17.6), arm(m, 0.28, 12, 18)), DARK)
        for z in (-1.4, 0, 1.4): f.wear(n, cone((8.5 * m, 14.2, z), 0.5, ((8.6 + 0.2 * stage) * m, 10.4 - 0.7 * big, z * 1.2 - 0.6), 0.06), BONE)
    if not big: return f
    for k in range(4):
        y = 21.6 - 1.75 * k
        for m in (1, -1): f.wear("body", cone((0.5 * m, y - 0.2, -3.75), 0.38, (3.7 * m, y + 0.3, -3.6), 0.46), BONE); f.wear("body", cone((3.7 * m, y + 0.3, -3.6), 0.46, (5.5 * m, y + 0.8, -0.6), 0.38), BONE)
    f.wear("body", cone((0, 22.6, -3.8), 0.6, (0, 15.2, -3.9), 0.24), BONE); f.light("body", ball((0, 19.6, -4.35), (0.34, 1.1, 0.3)))
    prev = "body"; P = [(0, 14.0, 3.4), (0, 10.6, 5.2), (0, 8.4, 9.2), (0, 8.6, 13.4), (0, 10.4, 17.4)]
    for i in range(3): f.bone(f"tail{i+1}", prev, P[i]); prev = f"tail{i+1}"
    for i in range(4):
        b = f"tail{min(3, i + 1)}"; f.wear(b, cone(P[i], 1.25 - 0.24 * i, P[i + 1], 1.0 - 0.24 * i), DARK)
        for t in (0.25, 0.75): c = A(*P[i]) * (1 - t) + A(*P[i + 1]) * t; f.wear(b, ball(tuple(c), (1.45 - 0.24 * i, 1.35 - 0.24 * i, 0.62)), BONE)
    f.wear("tail3", cone(P[4], 0.6, (0, 13.6, 20.6), 0.06), BONE); return f

# ---- what an element does to the ground: client/ConjuredRenderer.java raises, drops and spins these
def hoop(c, big, thin):
    """A ring lying flat."""
    return lambda p: np.hypot(np.hypot(p[:, 0] - c[0], p[:, 2] - c[2]) - big, p[:, 1] - c[1]) - thin
def art(e):
    from court import Dressed
    f = Dressed(0.3); f.tidy = False; f.bone("body", None, (0, 0, 0)); f.flesh("body", ball({"moon": (0, 3, 0), "ring": (0, 5.3, 0), "wind": (0, -2.4, 0), "shadow": (0, -2.4, 0), "storm": (0, 0.6, 0), "kite": (0, 20, 0), "bell": (0, 26, 0), "scales": (0, 20, 0), "lantern": (0, 0, 0), "page": (0, 6, 0), "star": (0, 5, 0), "guillotine": (0, 26, 0), "wail": (0, 26, 0), "hole": (0, 16, 0), "sword": (0, 20, 0), "puppet": (0, 18, 0), "bonehand": (0, 10, 0), "claw": (0, 17, 0), "eye": (0, 16, 0), "scythe": (6.2, 14, 0), "tomb": (0, 10, 0), "mask": (0, 8, -3.6)}.get(e, (0, 0, 0)), (0.5, 0.5, 0.5))); B = "body"; turn = lambda a, r, y: (math.cos(a) * r, y, math.sin(a) * r)
    if e == "flame":
        for k in range(11):
            a = k * 2.4; r = 2.0 + 1.15 * (k % 5); h = 46 - 6.2 * (k % 5) - k * 0.8; tube(f, B, [turn(a, r, -2), turn(a + 0.35, r + 2.6, h * 0.3), turn(a + 0.9, r + 0.6, h * 0.65), turn(a + 1.5, r + 2.4, h)], (2.4, 2.9, 1.7, 0.08), n=6)
        f.light(B, ball((0, 9, 0), (3.4, 11, 3.4)))
    elif e == "ice":
        for k in range(12):
            a = k * 2.4; t = 0.10 + 0.085 * k; L = 36 - 2.1 * k; d = A(math.cos(a) * math.sin(t), math.cos(t), math.sin(a) * math.sin(t)); o = A(math.cos(a) * 0.3 * k, -2, math.sin(a) * 0.3 * k); q = o + d * L * 0.66; w = 3.1 - 0.13 * k; n = unit(np.cross(d, A(0.3, 0.1, 1)))
            f.wear(B, slab(tuple(o), w * 0.7, tuple(q), w, n, 0.72), PALE); f.wear(B, slab(tuple(q), w, tuple(o + d * L), 0.05, n, 0.72), PALE)
    elif e == "storm":
        r = np.random.default_rng(5); p = A(0, 0, 0); P = [p]
        for k in range(9): p = A(*(r.uniform(-5.5, 5.5, 2) * (1 if k % 2 else -1)), 0)[[0, 2, 1]] * 1.0; p[1] = 11.0 * (k + 1); P.append(p)
        for i in range(9): f.wear(B, cone(tuple(P[i]), 1.0 + 0.14 * i, tuple(P[i + 1]), 1.14 + 0.14 * i), PALE)
        for i in (2, 4, 6): a = r.uniform(0, 6.28); m = P[i] + A(math.cos(a) * 6, -4, math.sin(a) * 6); e2 = m + A(math.cos(a + 0.7) * 7, -7, math.sin(a + 0.7) * 7); f.wear(B, cone(tuple(P[i]), 0.95, tuple(m), 0.7), PALE); f.wear(B, cone(tuple(m), 0.7, tuple(e2), 0.05), PALE)
        for k in range(6): a = k * 1.047; f.wear(B, cone((0, 0.6, 0), 0.9, (math.cos(a) * 9, 0.3 + (k % 2) * 2, math.sin(a) * 9), 0.05), PALE)
    elif e == "wind":
        for k in range(3):
            P = [turn(k * 2.094 + 0.95 * i, 2.2 + 1.75 * i, -1 + 6.6 * i) for i in range(8)]; tube(f, B, P, (0.5, 1.5, 2.1, 2.3, 2.4, 2.2, 1.5, 0.08), n=5, flatten=(0.05, 1, 0.05), k=0.42)
            P = [turn(k * 2.094 + 1.2 + 0.95 * i, 1.4 + 1.5 * i, 3 + 6.0 * i) for i in range(6)]; tube(f, B, P, (0.1, 0.8, 1.0, 0.9, 0.6, 0.05), n=5)
    elif e == "shadow":
        for k in range(8):
            a = k * math.pi / 4; big = 1 if k % 2 else 0.72; tube(f, B, [turn(a, 9.5, -2), turn(a + 0.12, 13 * big + 1, 13 * big), turn(a + 0.25, 9.5, 27 * big), turn(a + 0.3, 3.4, 33 * big), turn(a + 0.2, 1.2, 28 * big)], (2.3, 2.2, 1.6, 1.0, 0.06), n=5)
    elif e == "moon":
        f.wear(B, lambda p: np.maximum.reduce([np.hypot(p[:, 0], p[:, 1] - 16) - 15.0, 12.6 - np.hypot(p[:, 0], p[:, 1] - 22.6), np.abs(p[:, 2]) - 1.5 * np.clip((15.6 - np.hypot(p[:, 0], p[:, 1] - 16)) / 5, 0.2, 1)]), PALE); f.light(B, both(lambda p: np.abs(np.hypot(p[:, 0], p[:, 1] - 16) - 13.0) - 0.4, lambda p: np.maximum(np.abs(p[:, 2]) - 1.25, p[:, 1] - 20)))
    elif e == "blood":
        for k in range(9):
            a = k * 2.4; L = 1 - 0.05 * k; q = [turn(a, 1.0, -2), turn(a + 0.2, 4.5, 11 * L), turn(a + 0.5, 10.5, 20 * L), turn(a + 0.9, 17 * L, 19 * L), turn(a + 1.15, 20 * L, 11 * L)]; tube(f, B, q, (1.9, 1.7, 1.25, 0.8, 0.05), n=5); c = curve(q, 5)
            for j in range(4, 18, 3): t = unit(c[j + 1] - c[j]); g = unit(np.cross(t, A(math.sin(a), 0.2, -math.cos(a)))) * (1 if j % 2 else -1); f.wear(B, cone(tuple(c[j]), 0.85, tuple(c[j] + g * 4.2 + t * 1.4), 0.05), PALE)
    elif e == "stone":
        for k, (x, z, w, h, t) in enumerate(((0, 0, 5.0, 21, 4), (8.5, 2.5, 3.6, 14, -16), (-8, 3.5, 3.8, 16, 14), (2.5, -8, 3.4, 12, -8), (-4, -7.5, 2.8, 9, 12), (5.5, 8.5, 2.7, 9.5, -14))): f.wear(B, block((x, h * 0.86 - 3, z), (w, h, w * 0.72), (t * 0.5, 31 * k, t), 0.9), PALE); f.light(B, block((x, h * 1.05 - 3, z), (w * 1.02, 0.5, w * 0.75), (t * 0.5, 31 * k, t), 0.2))
    elif e == "lantern":                                                                                         # a street lamp from the town, on a crooked post
        f.wear(B, cone((0, -2, 0), 1.9, (0.6, 9, 0), 1.3), PALE); f.wear(B, cone((0.6, 9, 0), 1.3, (-0.4, 17, 0), 1.15), PALE); f.wear(B, block((0, -0.4, 0), (4.2, 0.9, 4.2), (0, 20, 0), 0.5), PALE)
        f.wear(B, block((-0.4, 17.6, 0), (5.0, 0.7, 5.0), (0, 0, 0), 0.4), PALE); f.wear(B, block((-0.4, 29.0, 0), (5.2, 0.7, 5.2), (0, 0, 0), 0.4), PALE)
        f.wear(B, lambda p: np.maximum(np.maximum(np.abs(p[:, 0] + 0.4), np.abs(p[:, 2])) + (p[:, 1] - 29.4) * 1.15 - 7.6 - 0.10 * np.maximum(0, 35 - p[:, 1]) ** 1.5 * 0.3, 29.2 - p[:, 1]) * 0.6, PALE); f.wear(B, ball((-0.4, 36.4, 0), (1.5, 1.7, 1.5)), PALE)
        for x, z in ((1, 1), (1, -1), (-1, 1), (-1, -1)): f.wear(B, cone((-0.4 + 4.3 * x, 17.6, 4.3 * z), 0.62, (-0.4 + 4.3 * x, 29.2, 4.3 * z), 0.62), PALE)
        f.light(B, block((-0.4, 23.3, 0), (3.7, 5.2, 3.7), (0, 0, 0), 1.2))
    elif e == "grave":                                                                                           # a leaning stone, its foot in turned earth
        f.wear(B, both(block((0, 10.4, 0), (7.2, 14, 2.6), (-7, 0, 4), 1.1), lambda p: np.where(p[:, 1] > 16, np.hypot(p[:, 0] + 0.6, (p[:, 1] - 16) * 0.95), np.abs(p[:, 0] + 0.6)) - 9.0), PALE)
        f.wear(B, block((0, 0.6, 0), (9.2, 2.2, 5.2), (0, 6, 0), 0.9), PALE)
        for k in range(9): a = k * 2.4; f.wear(B, ball((math.cos(a) * 10.5, 0.1, math.sin(a) * 7.5), (2.8 + (k % 3), 1.7 + 0.5 * (k % 2), 2.4)), PALE)
        for y, w in ((19, 3.6), (16, 4.6), (13, 2.6)): f.light(B, block((0.4, y, -3.4 + 0.12 * (y - 11)), (w, 0.42, 0.7), (-7, 0, 4), 0.2))
    elif e == "kite":                                                                                            # flat, so that it can be thrown: a frame, four sails and a long tail
        f.wear(B, slab((0, 2, 0), 0.6, (0, 31, 0), 0.6, (0, 0, 1), 1), PALE); f.wear(B, slab((-13, 20, 0), 0.6, (13, 20, 0), 0.6, (0, 0, 1), 1), PALE)
        f.wear(B, lambda p: np.maximum(np.maximum(np.abs(p[:, 0]) * 0.80 + np.where(p[:, 1] > 20, (p[:, 1] - 20) * 0.95, (20 - p[:, 1]) * 0.56) - 10.4, np.abs(p[:, 2] - 1.6 * np.cos(p[:, 0] * 0.12) + 1.0) - 0.42), -1e3) * 0.75, PALE)
        P = [A(0, 2, 0), A(3.5, -2, 1), A(-2.5, -6.5, -1), A(3, -11, 1), A(0, -15, 0)]; tube(f, B, P, (0.55, 0.5, 0.5, 0.45, 0.3), n=6)
        for q in P[1:]: f.wear(B, slab(tuple(q + A(-2.6, 0.9, 0)), 1.1, tuple(q), 0.3, (0, 0, 1), 0.5), PALE); f.wear(B, slab(tuple(q + A(2.6, 0.9, 0)), 1.1, tuple(q), 0.3, (0, 0, 1), 0.5), PALE)
        f.light(B, lambda p: np.maximum(np.abs(np.hypot(p[:, 0], p[:, 1] - 20) - 4.2) - 0.55, np.abs(p[:, 2] - 0.6) - 0.62))
    elif e == "bell":                                                                                            # a temple bell, with its beam and its rope
        r = lambda y: 9.6 - 0.02 * np.maximum(y - 4, 0) ** 1.2 - np.clip(y - 20, 0, 9) ** 2 * 0.075 + 1.7 * np.exp(-np.maximum(0, y - 2) * 0.55)
        f.wear(B, lambda p: np.maximum(np.maximum(np.maximum(np.hypot(p[:, 0], p[:, 2]) - r(np.maximum(p[:, 1], 2)), 2 - p[:, 1]), p[:, 1] - 28.5), -np.maximum(np.hypot(p[:, 0], p[:, 2]) - r(np.maximum(p[:, 1], 2)) + 1.7, p[:, 1] - 24)) * 0.8, PALE)
        for y, t in ((6, 0.75), (13, 0.6), (21.5, 0.7)): f.wear(B, hoop((0, y, 0), float(r(np.array(y))) + 0.1, t), PALE)
        for k in range(16): a = k * math.pi / 8; [f.wear(B, ball((math.cos(a) * (float(r(np.array(y))) + 0.2), y, math.sin(a) * (float(r(np.array(y))) + 0.2)), (0.85, 0.85, 0.85)), PALE) for y in (15.6, 18.4)]
        tube(f, B, [A(-3.6, 27.5, 0), A(-3.2, 32, 0), A(0, 34, 0), A(3.2, 32, 0), A(3.6, 27.5, 0)], (1.1, 1.2, 1.3, 1.2, 1.1), n=6)
        for k in range(4): a = k * math.pi / 2 + 0.4; f.light(B, both(lambda p, a=a: np.hypot((p[:, 0] * math.sin(a) - p[:, 2] * math.cos(a)), p[:, 1] - 9.6) - 1.5, lambda p, a=a: np.abs(p[:, 0] * math.cos(a) + p[:, 2] * math.sin(a) - 9.3) - 1.0))
        f.wear(B, cone((0, 22, 0), 0.6, (0, 5, 0), 0.7), PALE); f.wear(B, ball((0, 3.6, 0), (2.1, 2.4, 2.1)), PALE)
    elif e == "scales":                                                                                          # one pan down, one pan up
        f.wear(B, cone((0, 0, 0), 2.3, (0, 33, 0), 1.2), PALE); f.wear(B, block((0, 0.4, 0), (7, 1.4, 7), (0, 0, 0), 0.7), PALE); f.wear(B, block((0, 2.6, 0), (4.6, 1.1, 4.6), (0, 45, 0), 0.6), PALE); f.wear(B, ball((0, 34.5, 0), (2.3, 2.3, 2.3)), PALE)
        l, r2 = A(-14.5, 28.6, 0), A(14.5, 36.4, 0); f.wear(B, cone(tuple(l), 0.9, (0, 33.4, 0), 1.5), PALE); f.wear(B, cone((0, 33.4, 0), 1.5, tuple(r2), 0.9), PALE)
        for q in (l, r2):
            pan = q - A(0, 15.5, 0); f.wear(B, minus(both(lambda p, c=pan: np.linalg.norm(p - c - A(0, 3.4, 0), axis=1) - 7.6, lambda p, c=pan: p[:, 1] - c[1] - 0.6), lambda p, c=pan: np.linalg.norm(p - c - A(0, 4.6, 0), axis=1) - 7.4), PALE); f.wear(B, ball(tuple(q), (1.4, 1.4, 1.4)), PALE); f.wear(B, hoop(tuple(pan + A(0, 0.5, 0)), 6.9, 0.55), PALE)
            for k in range(3): a = k * 2.094 + 0.5; f.wear(B, cone(tuple(q), 0.42, tuple(pan + A(math.cos(a) * 6.8, 0.6, math.sin(a) * 6.8)), 0.42), PALE)
        f.light(B, ball((-14.5, 14.6, 0), (3.6, 2.6, 3.6)))
    elif e == "page":                                                                                            # sheets going round, with nothing on them
        for k in range(11):
            a = k * 2.4; h = 3 + 3.5 * k; rr = 7.5 + 1.1 * (k % 4) + 0.35 * k; c0 = A(math.cos(a) * rr, h, math.sin(a) * rr); M = rotation((22 * math.sin(k * 1.7), -math.degrees(a) + 90 + 14 * math.cos(k * 2.3), 26 * math.cos(k * 1.1)))
            def sheet(p, c0=c0, M=M, k=k):
                q = (p - c0) @ M; bend = 0.055 * (q[:, 0] ** 2) * (1 if k % 2 else -1) + 0.6 * np.sin(q[:, 1] * 0.4 + k)
                return np.maximum(np.maximum(np.abs(q[:, 0]) - 4.0, np.abs(q[:, 1]) - 5.4), np.abs(q[:, 2] - bend) - 0.42) * 0.7
            f.wear(B, sheet, PALE)
        f.light(B, both(lambda p: np.abs(np.hypot(p[:, 0], p[:, 2]) - 3.4 - 0.05 * p[:, 1]) - 0.5, lambda p: np.abs(np.mod(np.arctan2(p[:, 2], p[:, 0]) * 3.1831 + p[:, 1] * 0.55, 10) - 5) - 0.9))
    elif e == "star":                                                                                            # what's left of one, half in the ground, and still hot inside
        r = np.random.default_rng(12); D = np.array([unit(v) for v in r.normal(0, 1, (26, 3))]); L = r.uniform(7.0, 9.6, 26); rock = lambda p: np.max((p - A(0, 5.5, 0)) @ D.T - L, axis=1) - 0.55 * noise3(p, 2.6, 41, 3) + 0.0 * p[:, 0]; crack = lambda p: 0.75 - 4.4 * np.abs(noise3(p, 5.6, 53, 2))
        f.wear(B, lambda p: np.maximum(rock(p), np.minimum(crack(p), rock(p) + 1.9)) * 0.7, PALE); f.light(B, lambda p: (rock(p) + 1.05) * 0.7)
    elif e == "guillotine":                                                                                      # it hangs from a chain until somebody lets go
        low = lambda x: 2.0 + (x + 9.5) * 0.52; f.wear(B, lambda p: np.maximum.reduce([np.abs(p[:, 0]) - 9.5, low(p[:, 0]) - p[:, 1], p[:, 1] - 25, np.abs(p[:, 2]) - 0.12 - 0.13 * np.clip(p[:, 1] - low(p[:, 0]), 0, 8), 1.5 - np.hypot(np.abs(p[:, 0]) - 5.4, p[:, 1] - 20.5)]) * 0.8, PALE)
        f.wear(B, block((0, 26.4, 0), (10.6, 2.5, 2.5), (0, 0, 0), 0.4), PALE); [f.wear(B, ball((x, 26.4, -2.4), (0.9, 0.9, 0.6)), PALE) for x in (-8, -4, 4, 8)]; f.wear(B, block((0, 29.4, 0), (2.2, 1.6, 1.6), (0, 0, 0), 0.4), PALE)
        for k in range(5): f.wear(B, (lambda p, k=k: torus((0, 0, 0), 1.5, 0.42)((p - A(0, 32.0 + 2.7 * k, 0)) @ rotation((90, 0 if k % 2 else 90, 0)) * A(1, 1, 0.75))), PALE)
        f.light(B, slab((-9.5, 2.35, 0), 0.42, (9.5, 12.2, 0), 0.42, (0, 0, 1), 0.24))
    elif e == "boil":                                                                                            # whatever's under the ground, it's catching
        lump = lambda p: (np.linalg.norm((p - A(0, -1, 0)) * A(1, 1.45, 1), axis=1) - 11.5 - 1.7 * noise3(p, 4.6, 61, 3)) * 0.7; f.wear(B, lump, PALE); r = np.random.default_rng(6)
        for k in range(15): a = k * 2.4; u = r.uniform(0.15, 1.35); R = r.uniform(1.5, 3.5); d = A(math.cos(a) * math.cos(u), math.sin(u), math.sin(a) * math.cos(u)); c = A(0, -1, 0) + d * A(11.6, 8.2, 11.6); f.wear(B, ball(tuple(c), (R, R, R)), PALE); f.light(B, ball(tuple(c + d * R * 0.42), (R * 0.74,) * 3))
        for k in range(6): a = k * 1.047 + 0.3; tube(f, B, [turn(a, 9, -2), turn(a, 14.0, 6), turn(a + 0.12, 13.0, 13), turn(a + 0.3, 7.5, 18 - k % 3)], (1.0, 1.0, 0.85, 0.12), n=5)
    elif e == "wail":                                                                                            # a face with the scream still in it
        head = lambda p: np.minimum(ball((0, 21, 0), (6.6, 8.6, 6.6))(p), ball((0, 12.5, -1.2), (4.7, 9.5, 4.9))(p)) - 0.25 * noise3(p, 2.2, 67, 2); hollow = lambda p: np.minimum.reduce([ball((2.9, 21.6, -6.0), (2.0, 3.1, 3.4), (0, 0, 14))(p), ball((-2.9, 21.6, -6.0), (2.0, 3.1, 3.4), (0, 0, -14))(p), ball((0, 10.4, -5.6), (3.0, 6.9, 4.4))(p), ball((0, 17.6, -6.4), (0.9, 1.3, 1.6))(p)])
        f.wear(B, minus(head, hollow), PALE); f.light(B, ball((0, 16, 0.6), (3.9, 10.5, 3.2)))
        for x, y, z, t in ((3.6, 25.0, -5.4, 24), (-3.6, 25.0, -5.4, -24)): f.wear(B, ball((x, y, z), (3.0, 0.8, 1.2), (0, 0, t)), PALE)
        for k in range(17): a = -0.6 + (k / 16) * (math.pi + 1.2); s = 1 if k % 2 else -1; tube(f, B, [turn(a, 4.5, 27), turn(a, 7.6, 21), turn(a + 0.14 * s, 9.2 + k % 3, 11), turn(a - 0.12 * s, 11.6 + 1.4 * (k % 3), 1 - 2 * (k % 2))], (1.3, 1.25, 0.9, 0.07), n=5)
    elif e == "hole":                                                                                            # nothing, and what goes round it on the way in
        c = A(0, 16, 0); f.wear(B, ball(tuple(c), (7.2, 7.2, 7.2)), PALE); q = lambda p: (p - c) @ rotation((20, 0, 12))
        for r0, r1, t in ((8.8, 10.9, 0.42), (11.7, 13.3, 0.34), (14.0, 15.6, 0.26)): f.light(B, lambda p, r0=r0, r1=r1, t=t: (lambda v: (lambda R, a: np.maximum.reduce([np.abs(v[:, 1]) - t, r0 - R - 0.5 * np.sin(a * 3 + R), R - r1 - 0.5 * np.sin(a * 2 + 1)]))(np.hypot(v[:, 0], v[:, 2]), np.arctan2(v[:, 2], v[:, 0])))(q(p)) * 0.8)
        f.light(B, lambda p: torus((0, 0, 0), 7.7, 0.34)((p - c) @ rotation((90, 34, 0)))); r = np.random.default_rng(3)
        for k in range(9): a = k * 2.4; R = 12 + 0.6 * (k % 5); f.wear(B, block((math.cos(a) * R, 16 + 3.2 * math.sin(a * 1.7), math.sin(a) * R), tuple(r.uniform(0.5, 1.3, 3)), tuple(r.uniform(0, 90, 3)), 0.15), PALE)
    elif e == "maw":                                                                                             # the ground opens, and it has teeth
        f.wear(B, lambda p: hoop((0, 0.6, 0), 11.0, 2.7)(p) - 0.7 * noise3(p, 2.6, 71, 3), PALE); f.wear(B, block((0, -1.4, 0), (10, 0.7, 10), (0, 0, 0), 0.4), PALE); f.light(B, ball((0, -0.9, 0), (4.6, 1.3, 4.6)))
        for k in range(15): a = k * 2 * math.pi / 15; h = 1 + 0.24 * math.sin(k * 2.3); tube(f, B, [turn(a, 11.4, 1), turn(a, 11.0, 7 * h), turn(a + 0.05, 7.6, 13.5 * h), turn(a + 0.1, 3.8, 17 * h)], (1.75, 1.5, 0.95, 0.05), n=5)
        for k in range(11): a = k * 2 * math.pi / 11 + 0.2; tube(f, B, [turn(a, 8.4, 0), turn(a, 7.4, 4.4), turn(a, 4.6, 8.4)], (1.2, 0.95, 0.05), n=4)
        tube(f, B, [A(0, -1, 0), A(1.8, 5, 1), A(-1.6, 10, -0.6), A(1.4, 14.5, 0.4), A(-1.2, 18.6, 0)], (2.1, 1.7, 1.3, 0.9, 0.1), n=6)
    elif e == "legs":                                                                                            # there's more of it further down
        for k in range(8):
            a = k * math.pi / 4 + 0.2; s = 1 - 0.13 * (k % 2); P = [turn(a, 2.6, -1), turn(a, 5.6 * s, 11 * s), turn(a, 10.5 * s, 23 * s), turn(a + 0.05, 16.0 * s, 13 * s), turn(a + 0.1, 20.0 * s, -2)]; P = [A(*v) for v in P]; tube(f, B, P[:3], (1.5, 1.35, 0.95), n=5); tube(f, B, P[2:], (1.05, 1.15, 0.05), n=5); f.wear(B, ball(tuple(P[2]), (1.3, 1.3, 1.3)), PALE); f.light(B, ball(tuple(P[2] + A(0, 0.75, 0)), (0.8, 0.8, 0.8)))
            for j in range(5): o = P[1] + (P[2] - P[1]) * (j / 5) if j < 3 else P[2] + (P[3] - P[2]) * ((j - 2) / 3.2); f.wear(B, cone(tuple(o), 0.6, tuple(o + A(math.cos(a) * 3.4, 2.0, math.sin(a) * 3.4)), 0.04), PALE)
        f.wear(B, ball((0, -1, 0), (6, 2.6, 6)), PALE)
    elif e == "web":                                                                                             # lying flat, and not empty for long
        n = 14; R = [16 - 1.8 * (k % 3) for k in range(n)]; sp = [turn(k * 2 * math.pi / n, 1, 0.5) for k in range(n)]
        for k in range(n): f.light(B, cone((0, 0.6, 0), 0.34, tuple(A(*sp[k]) * A(R[k], 1, R[k])), 0.22))
        for j in range(7):
            for k in range(n): u, v = [A(*sp[i]) * A(min(1, 0.14 + 0.135 * j) * R[i], 1, min(1, 0.14 + 0.135 * j) * R[i]) for i in (k, (k + 1) % n)]; m = (u + v) / 2 * A(0.90, 1, 0.90); f.light(B, cone(tuple(u), 0.26, tuple(m), 0.24)); f.light(B, cone(tuple(m), 0.24, tuple(v), 0.26))
        f.wear(B, ball((0, 0.2, 0), (1.6, 1.0, 1.6)), PALE)
    elif e == "spikes":                                                                                          # iron stakes, and nobody measured them
        r = np.random.default_rng(31)
        for k in range(13):
            a = k * 2.4; R = 0 if k == 0 else 1.6 + 0.80 * k; h = 38 - 2.1 * k if k else 41; w = 1.75 - 0.05 * k; tl = 0.03 + 0.045 * k; o = A(math.cos(a) * R, -3, math.sin(a) * R); d = A(math.cos(a) * math.sin(tl), math.cos(tl), math.sin(a) * math.sin(tl)); q = o + d * h * 0.42; tip = o + d * h; n = unit(np.cross(d, A(math.sin(a + k), 0.1, math.cos(a + k)))); f.wear(B, slab(tuple(o), w, tuple(q), w * 1.15, tuple(n), 0.85), PALE); f.wear(B, slab(tuple(q), w * 1.15, tuple(tip), 0.05, tuple(n), 0.85), PALE)
            for u, s in ((0.40, 1), (0.52, -1)): b = o + d * h * u; g = unit(np.cross(n, d)) * s; f.wear(B, cone(tuple(b), w * 0.55, tuple(b + g * w * 2.5 - d * 1.8), 0.04), PALE)
            f.light(B, slab(tuple(o + d * h * 0.62), 0.34, tuple(tip + d * 0.2), 0.10, tuple(n), 1.9))
        for k in range(12): a = k * 1.9; R = r.uniform(7, 13); f.wear(B, block((math.cos(a) * R, -0.2, math.sin(a) * R), tuple(r.uniform(0.8, 2.0, 3)), tuple(r.uniform(0, 90, 3)), 0.2), PALE)
    elif e == "sword":                                                                                           # point down, as if it had been let go of a long way up
        f.wear(B, lambda p: np.maximum.reduce([np.abs(p[:, 0] + 0.012 * (p[:, 1] - 16) ** 2 * 0.25) + 0.9 * np.abs(p[:, 2]) - np.clip((p[:, 1] + 1.0) * 0.55, 0, 1.75), p[:, 1] - 31, np.abs(p[:, 2]) - 0.62]) * 0.75, PALE)
        f.wear(B, both(ball((0, 31.8, 0), (4.6, 1.1, 2.8)), lambda p: np.abs(p[:, 1] - 31.8) - 0.62), PALE); f.wear(B, cone((0, 32, 0), 0.95, (0.5, 42.6, 0), 0.85), PALE); [f.wear(B, (lambda p, y=y: torus((0, 0, 0), 1.0, 0.26)((p - A(0.05 * (y - 32), y, 0)) @ rotation((90, 0, 24 if y % 2 else -24)))), PALE) for y in range(33, 43, 1)]; f.wear(B, ball((0.5, 43.2, 0), (1.25, 0.9, 1.25)), PALE); f.wear(B, cone((0, 30.6, 0), 1.5, (0, 29.4, 0), 1.35), PALE)
        f.light(B, slab((-1.0, 29, 0), 0.24, (-0.55, 3, 0), 0.20, (0, 0, 1), 0.74))
    elif e == "serpents":                                                                                        # three of them, and they share
        def snake(P, s, look):
            tube(f, B, P, tuple(s * v for v in (3.0, 2.9, 2.6, 2.2, 1.9)), PALE, 6); c = A(*P[-1]); d = unit(A(*look)); u = unit(np.cross(d, A(0, 1, 0))); v = np.cross(u, d); q = lambda x, y, z: tuple(c + (u * x + v * y + d * z) * s)
            hood = lambda p: (lambda w: np.maximum(np.hypot(w[:, 0] / 5.2, (w[:, 1] + 2.6) / 5.8) - 1, (np.abs(w[:, 2] + 0.6 - 0.05 * w[:, 0] ** 2) - 0.55) / 3) * 3 * s)(((p - c) @ np.stack([u, v, d], 1)) / s); f.wear(B, hood, PALE)
            f.wear(B, minus(lambda p: np.minimum(cone(q(0, 0.9, -0.5), 2.9 * s, q(0, 1.4, 5.6), 1.5 * s)(p), cone(q(0, -0.6, -0.5), 2.4 * s, q(0, -3.6, 4.2), 1.0 * s)(p)), cone(q(0, -0.7, 1.6), 1.1 * s, q(0, -1.5, 8), 2.3 * s)), PALE)
            for x in (1.05, -1.05): f.wear(B, cone(q(x, 0.4, 4.9), 0.5 * s, q(x * 0.95, -2.6, 5.3), 0.04), PALE); f.light(B, ball(q(x * 1.95, 2.2, 1.9), (0.75 * s,) * 3))
            f.light(B, cone(q(0, -1.2, 1.4), 0.5 * s, q(0, -2.4, 5.0), 0.3 * s))
        snake([(0, -2, 0), (3, 8, 2), (-1.5, 17, 3), (-2, 26, 0), (0, 31, -4)], 1.0, (0, -0.15, -1)); snake([(4, -2, 3), (12, 5, 5), (13, 13, 3), (9.5, 20, 0), (10, 24, -4)], 0.82, (0.45, -0.2, -1)); snake([(-4, -2, 3), (-11, 4, 6), (-14, 11, 4), (-11, 17, 1), (-11, 21, -3)], 0.82, (-0.5, -0.1, -1)); f.wear(B, ball((0, -1, 2), (9, 3.2, 7)), PALE)
    elif e == "puppet":                                                                                          # hung up by the hands, and not finished with
        W_ = lambda a, b, r0, r1: f.wear(B, cone(tuple(a), r0, tuple(b), r1), PALE); J = lambda c, r=0.95: f.wear(B, ball(tuple(c), (r, r, r)), PALE)
        f.wear(B, ball((0.6, 25.4, -1.4), (3.0, 3.7, 3.0), (18, 0, 14)), PALE); f.wear(B, block((0, 18.2, 0), (2.9, 3.1, 1.9), (0, 0, 4), 0.8), PALE); f.wear(B, block((-0.3, 12.8, 0), (2.4, 1.5, 1.7), (0, 0, -6), 0.7), PALE); J((0, 15.0, 0), 1.5); J((0.3, 22.0, -0.4), 1.0)
        for m, el, ha in ((1, (7.6, 24.0, -0.6), (8.4, 31.0, -1.4)), (-1, (-7.4, 20.6, -0.8), (-9.2, 26.8, -1.6))): s = A(3.6 * m, 20.4, 0); J(s, 1.2); W_(s, el, 1.05, 0.85); J(el); W_(el, ha, 0.9, 0.7); f.wear(B, ball(ha, (1.0, 1.4, 0.8)), PALE); f.light(B, cone(ha, 0.17, (ha[0] * 0.8, 46, 0), 0.17))
        for m, kn, ft in ((1, (3.0, 6.0, -2.2), (2.6, -1.0, 0.4)), (-1, (-2.4, 5.4, -0.6), (-4.4, -1.6, 1.4))): s = A(1.6 * m, 11.6, 0); J(s, 1.15); W_(s, kn, 1.15, 0.95); J(kn, 1.05); W_(kn, ft, 0.95, 0.75); f.wear(B, ball((ft[0], ft[1] - 0.3, ft[2] - 1.0), (1.0, 0.8, 1.9)), PALE)
        f.light(B, cone((0.2, 28.6, -0.6), 0.17, (0, 46, 0), 0.17)); f.light(B, cone((3.2, 7.0, -2.4), 0.15, (3.4, 46, 1), 0.15)); [f.light(B, ball((0.6 + x * 0.97 , 25.4 + 0.24 * x, -4.0), (0.62, 0.62, 0.5))) for x in (1.2, -1.2)]; f.light(B, slab((-0.7, 23.5, -3.9), 0.3, (1.5, 24.0, -3.95), 0.3, (0, 0, 1), 0.6))
        f.wear(B, slab((-9, 46, -3), 0.7, (9, 46, 3), 0.7, (0, 1, 0), 0.8), PALE); f.wear(B, slab((-5, 46.4, 5), 0.7, (5, 46.4, -5), 0.7, (0, 1, 0), 0.8), PALE)
    elif e == "ribs":                                                                                            # somebody was lying here, and they were enormous
        P = [A(0, -3, 15), A(0, 0.4, 9), A(0, 1.2, 2), A(0, 1.0, -5), A(0, -1, -12), A(0, -4, -17)]; tube(f, B, P, (1.9, 2.2, 2.3, 2.2, 1.9, 1.3), PALE, 5)
        for k in range(7):
            z = 11.5 - 3.9 * k; s = (0.72, 0.92, 1.0, 1.0, 0.94, 0.80, 0.60)[k]; f.wear(B, block((0, 1.6 * s + 0.5, z), (1.5, 2.5 * s, 1.0), (14, 0, 0), 0.5), PALE)
            for m in (1, -1): Q = [A(1.2 * m, 1, z), A(9.5 * m * s, 5 * s, z - 0.6), A(14.5 * m * s, 15 * s, z - 1.6), A(12.0 * m * s, 25 * s, z - 2.8), A(4.2 * m * s, 31.5 * s, z - 3.8)]; tube(f, B, Q, (1.3, 1.5, 1.35, 1.1, 0.12), PALE, 6)
        for z in (9.5, 5.6, 1.7, -2.2, -6.1): f.light(B, ball((0, 2.9, z), (0.62, 0.55, 0.85)))
    elif e == "bonehand":                                                                                        # one of its hands
        for x in (-1.9, 1.7): f.wear(B, cone((x, -6, 0.6), 1.35, (x * 1.15, 6.6, 0), 1.15), PALE)
        for k in range(8): f.wear(B, ball((-3.5 + 2.3 * (k % 4), 8.0 + 2.1 * (k // 4), 0.3 * (-1) ** k), (1.5, 1.35, 1.4)), PALE)
        for k, (x, L, sp, cu) in enumerate(((-5.2, 0.86, -0.36, 0.9), (-1.9, 1.05, -0.12, 0.8), (1.6, 1.10, 0.08, 0.75), (4.8, 0.98, 0.30, 0.85))):
            c = A(x * 0.72, 11.2, 0); d = unit(A(sp, 1, -0.10)); seg = (8.4 * L, 6.2 * L, 4.6 * L, 3.6 * L); an = 0.10
            for i, l in enumerate(seg):
                e2 = c + d * l; w = 1.2 - 0.14 * i; f.wear(B, cone(tuple(c), w * 0.78, tuple(e2), w * 0.70 if i < 3 else 0.10), PALE); f.wear(B, ball(tuple(c), (w * 1.22,) * 3), PALE); i in (1, 2) and f.light(B, ball(tuple(c + A(0, 0, -w * 0.95)), (0.55,) * 3)); c = e2; an = cu * 0.62; ca, sa = math.cos(an), math.sin(an); d = unit(A(d[0], d[1] * ca + d[2] * sa, d[2] * ca - d[1] * sa))
        c = A(-4.4, 7.6, -0.4)
        for i, (d, l) in enumerate((((-0.80, 0.55, -0.35), 6.2), ((-0.55, 0.72, -0.60), 5.2), ((-0.10, 0.70, -0.80), 4.0))): e2 = c + unit(A(*d)) * l; w = 1.35 - 0.15 * i; f.wear(B, cone(tuple(c), w * 0.8, tuple(e2), w * 0.7 if i < 2 else 0.1), PALE); f.wear(B, ball(tuple(c), (w * 1.2,) * 3), PALE); c = e2
    elif e == "claw":                                                                                            # it came out of the dark, and it goes back there afterwards
        tube(f, B, [A(0, -4, 4), A(1.5, 5, 3.4), A(0, 12, 1.4), A(0, 17, 0)], (3.4, 2.4, 2.2, 3.0), PALE, 6); f.wear(B, ball((0, 18, 0), (5.0, 3.8, 2.7)), PALE)
        for k, (x, s) in enumerate(((-5.4, 0.86), (-2.0, 1.04), (1.6, 1.08), (5.0, 0.94))):
            Q = [A(x * 0.72, 19, -0.2), A(x * 1.25, 26 * (0.8 + 0.2 * s), -2.2), A(x * 1.55, 31 * (0.72 + 0.28 * s), -6.8 * s), A(x * 1.5, 27 * (0.75 + 0.25 * s), -12.2 * s), A(x * 1.32, 18, -15.4 * s)]; tube(f, B, Q[:3], (1.45, 1.05, 1.2), PALE, 5); tube(f, B, Q[2:], (1.15, 0.95, 0.04), PALE, 6); f.light(B, cone(tuple(Q[3]), 0.55, tuple(Q[4] + A(0, 0.4, 0)), 0.08))
        tube(f, B, [A(-4.4, 16.4, -0.4), A(-9.4, 18.4, -3.4), A(-9.2, 16, -8.4), A(-6.4, 11.4, -10.4)], (1.5, 1.2, 1.0, 0.05), PALE, 5)
        for k in range(9): a = k * 0.7; o = A(1.2 * math.cos(a * 3), 1 + 1.8 * k, 3.6 - 0.32 * k); d = unit(A(math.cos(a * 3), 0.7, abs(math.sin(a * 2)) + 0.3)); f.wear(B, cone(tuple(o + d * 1.4), 0.75, tuple(o + d * (4.6 + (k % 3))), 0.03), PALE)
        for x, y, R in ((0, 18.6, 1.35), (-2.7, 17.2, 0.75), (2.6, 17.4, 0.8), (1.4, 20.6, 0.55)): f.light(B, ball((x, y, -2.55), (R, R * 0.62, 0.7)))
    elif e == "eye":                                                                                             # it was always open
        c = A(0, 16, 0); f.wear(B, minus(ball(tuple(c), (8.4, 8.4, 8.4)), lambda p: np.maximum(np.linalg.norm(p - A(0, 16, -9.6), axis=1) - 4.6, 0 * p[:, 0] - 9)), PALE); f.light(B, both(ball(tuple(c), (7.9, 7.9, 7.9)), lambda p: np.maximum(np.hypot(p[:, 0], p[:, 1] - 16) - 4.4, 1.9 - np.hypot(p[:, 0] * 2.6, p[:, 1] - 16) * 0.9)))
        for s, y in ((1, 0.8), (-1, -0.8)): f.wear(B, both(minus(ball(tuple(c), (9.6, 9.6, 9.6)), ball(tuple(c), (8.7, 8.7, 8.7))), lambda p, s=s: 3.4 + 0.035 * p[:, 0] ** 2 * -1 - s * (p[:, 1] - 16) + 0.10 * (p[:, 2] + 8)), PALE)
        for k in range(11): a = k * 0.57; d = unit(A(math.cos(a) * 1.0, math.sin(a), 0.85)); tube(f, B, [c + d * 7.6, c + d * 11.5 + A(0, 0.8, 1), c + d * 14.6 + A(1.4 * (-1) ** k, -1.2, 2.6), c + d * 17.0 + A(0, -3.0 * (k % 2), 5)], (0.95, 0.75, 0.5, 0.05), PALE, 5)
        for k in range(9): x = -6.4 + 1.6 * k; f.wear(B, cone((x, 16 + 4.6 - 0.05 * x * x, -8.0 + 0.09 * x * x), 0.5, (x * 1.18, 16 + 8.0 - 0.06 * x * x, -11.0 + 0.10 * x * x), 0.03), PALE)
    elif e == "chains":                                                                                          # every one of them ends in a hook
        for k in range(6):
            a = k * 1.047 + 0.3; s = 1 - 0.14 * (k % 3); P = [turn(a, 2.4, -3), turn(a + 0.2, 6.5, 9 * s), turn(a + 0.55, 10.5, 20 * s), turn(a + 0.8, 9.0, 30 * s), turn(a + 0.9, 5.4, 35 * s)]; q = np.array(curve(P, 24)); L = np.concatenate([[0], np.cumsum(np.linalg.norm(np.diff(q, axis=0), axis=1))]); n = int(L[-1] / 2.5)
            for i in range(n):
                c = np.array([np.interp(i * 2.5 + 1.2, L, q[:, z]) for z in range(3)]); d = unit(np.array([np.interp(i * 2.5 + 1.8, L, q[:, z]) for z in range(3)]) - c); u = unit(np.cross(d, A(math.sin(a), 0.1, -math.cos(a)))); v = np.cross(d, u); u, v = (u, v) if i % 2 else (v, u); f.wear(B, (lambda p, c=c, d=d, u=u, v=v: (lambda w: np.hypot(np.hypot(np.maximum(np.abs(w @ d) - 0.95, 0), w @ u) - 0.98, w @ v) - 0.40)(p - c)), PALE)
                i % 5 == 2 and f.light(B, ball(tuple(c), (0.55, 0.55, 0.55)))
            c, d = q[-1], unit(q[-1] - q[-6]); o = unit(A(math.cos(a + 0.9), 0, math.sin(a + 0.9))); H_ = [c, c + d * 2.6, c + d * 5.4 + o * 1.6, c + d * 5.6 + o * 5.2, c + d * 2.4 + o * 7.0, c - d * 0.8 + o * 5.8]; tube(f, B, H_, (0.85, 1.0, 1.05, 0.95, 0.7, 0.04), PALE, 6); f.wear(B, cone(tuple(H_[4]), 0.62, tuple(H_[4] + o * 0.2 - d * 0.2 - o * 2.2 + d * 1.4), 0.03), PALE); f.light(B, cone(tuple(H_[4]), 0.42, tuple(H_[5]), 0.05))
    elif e == "plume":                                                                                           # feathers, if you don't touch them
        for k, (x, z, lean, h, w) in enumerate(((0, 0, 0, 38, 3.5), (-5.2, 1.0, -13, 31, 3.0), (5.4, -0.8, 14, 32.5, 3.1), (-9.4, -1.4, -27, 23, 2.5), (9.8, 1.6, 28, 24, 2.5), (-2.4, 4.0, -5, 24, 2.4), (2.8, -4.2, 7, 22, 2.3))):
            t = math.radians(lean); o = A(x * 0.45, -4, z); d = unit(A(math.sin(t), math.cos(t), 0.06 * z)); sd = unit(np.cross(d, A(0, 0, 1))); n = np.cross(sd, d)
            def quill(p, o=o, d=d, sd=sd, n=n, h=h, w=w, k=k):
                q = p - o; v = q @ d; t_ = np.clip(v / h, 0, 1); u = q @ sd - 1.6 * np.sin(t_ * 2.6); t_ = np.clip((v / h - 0.14) / 0.86, 0, 1); wide = w * np.clip(np.minimum(t_ * 5, (1 - t_) * 2.1), 0.02, 1) ** 0.75; return np.maximum.reduce([np.abs(u) - wide + 1.7 * np.clip(np.sin(v * (0.62 + 0.05 * k) - np.abs(u) * 0.85 + k * 1.3 + (u > 0) * 1.9) - 0.72, 0, 1) * 2.6 - 0.14 * np.sin(v * 4.4 - np.abs(u) * 3.4), np.abs(q @ n) - 0.16 - 0.30 * np.clip(1 - np.abs(u) / (wide + 0.05), 0, 1), v - h, -v]) * 0.7
            f.wear(B, quill, PALE); c = [o + d * (h * a_) + sd * 1.6 * math.sin(a_ * 2.6) for a_ in (0.0, 0.25, 0.5, 0.75, 0.97)]; tube(f, B, c, (0.62, 0.55, 0.44, 0.30, 0.05), PALE, 6)
            for m in (1, -1): f.light(B, lambda p, m=m, o=o, d=d, sd=sd, n=n, h=h, w=w: (lambda q: (lambda v, u: np.maximum.reduce([np.abs(np.abs(u) - 0.62 * w * np.clip(np.minimum(v / h * 5, (1 - v / h) * 2.1), 0.02, 1)) - 0.13, np.abs(q @ n) - 0.34, v - 0.86 * h, 0.2 * h - v]))(q @ d, q @ sd - 1.6 * np.sin(np.clip(q @ d / h, 0, 1) * 2.6)))(p - o))
    elif e == "scythe":                                                                                          # it's done this before
        S = [A(8.5, -10, 0), A(6.8, 2, 0), A(6.2, 14, 0), A(4.4, 26, 0), A(1.4, 37, 0), A(0.6, 40.5, 0)]; tube(f, B, S, (0.75, 0.85, 0.85, 0.9, 1.0, 0.85), PALE, 6); tube(f, B, [A(6.4, 11, 0), A(9.2, 12.4, 0), A(11.4, 11.4, 0)], (0.62, 0.55, 0.5), PALE, 5); f.wear(B, cone((8.5, -10, 0), 1.1, (9.0, -14.5, 0), 0.05), PALE)
        def cres(p): x, y, z = p[:, 0], p[:, 1], p[:, 2]; outer = np.hypot(x + 2.2, y - 13.8) - 25.0; inner = 24.4 - np.hypot(x + 0.6, y - 5.6); w = np.maximum(-inner, 0) * 0 + np.clip((24.6 - np.hypot(x + 0.6, y - 5.6)) * -1, 0, 8); return np.maximum.reduce([outer, inner, x - 2.6, 2.5 - y, np.where(x > -10, 15.5 - y, -9), np.abs(z) - 0.16 - 0.17 * np.clip(w, 0, 5)]) * 0.75
        f.wear(B, cres, PALE); f.wear(B, ball((1.2, 35.6, 0), (2.3, 2.6, 1.9)), PALE); f.wear(B, cone((2.0, 36.6, 0), 1.0, (7.4, 40.4, 0), 0.05), PALE); f.light(B, lambda p: np.maximum.reduce([np.abs(np.hypot(p[:, 0] + 0.6, p[:, 1] - 5.6) - 25.0) - 0.42, p[:, 0] - 0.4, np.where(p[:, 0] > -10, 17, 5) - p[:, 1], np.abs(p[:, 2]) - 0.36])); f.light(B, ball((1.2, 35.6, -1.6), (0.95, 0.95, 0.7)))
        for y in (3, 6, 9, 17, 20): f.wear(B, (lambda p, y=y: np.maximum(np.hypot(p[:, 0] - np.interp(y, [2, 14, 26], [6.8, 6.2, 4.4]), p[:, 2]) - 1.15, np.abs(p[:, 1] - y) - 0.5)), PALE)
    elif e == "tomb":                                                                                            # there's somebody in there
        r = np.random.default_rng(43); f.wear(B, lambda p: np.maximum.reduce([np.abs(p[:, 0]) - 6.6 + 0.10 * np.abs(p[:, 1] - 14) + 0.5 * noise3(p, 5, 61, 2), np.abs(p[:, 2]) - 5.4 + 0.12 * np.abs(p[:, 1] - 14) + 0.5 * noise3(p, 5, 62, 2), np.abs(p[:, 0]) * 0.72 + np.abs(p[:, 2]) * 0.72 - 7.2, np.abs(p[:, 1] - 13.4) - 16.6 + 0.5 * np.abs(p[:, 0]), -np.maximum(np.minimum.reduce([ball((0, 23.4, -5.4), (2.1, 2.5, 2.2))(p), np.maximum(np.abs(p[:, 0]) - 2.9 + 0.12 * np.abs(p[:, 1] - 17), np.abs(p[:, 1] - 16.2) - 4.4), np.maximum(np.abs(np.abs(p[:, 0] + 0.3) - 1.5) - 1.05, np.abs(p[:, 1] - 7.6) - 5.0), np.maximum(np.abs(np.abs(p[:, 0]) - 4.0 - 0.12 * (20 - p[:, 1])) - 0.85, np.abs(p[:, 1] - 17.4) - 3.6)]), p[:, 2] + 3.4)]) * 0.75, PALE); f.light(B, block((0, 14, -3.4), (4.6, 12.4, 0.5), (0, 0, 0), 0.2))
        for k in range(16): a = k * 2.4; R = 6.0 + 0.36 * k; L = r.uniform(7, 19) * (1 if k % 3 else 1.25); t = r.uniform(0.18, 0.62); d = A(math.cos(a) * math.sin(t), math.cos(t), math.sin(a) * math.sin(t)); o = A(math.cos(a) * R, -2.4, math.sin(a) * R); w = r.uniform(1.3, 2.5); n = unit(np.cross(d, A(r.normal(), 0.2, r.normal()))); f.wear(B, slab(tuple(o), w, tuple(o + d * L * 0.62), w * 0.92, tuple(n), 0.85), PALE); f.wear(B, slab(tuple(o + d * L * 0.62), w * 0.92, tuple(o + d * L), 0.05, tuple(n), 0.85), PALE)
        for k in range(7): x = -5 + 1.65 * k; f.wear(B, cone((x, 4.5 + 2.0 * (k % 2), -5.2), 0.75, (x * 1.05, -1.5 - 1.0 * (k % 2), -5.6), 0.04), PALE)
    elif e == "tentacles":                                                                                       # and this is only the end of it
        for k in range(6):
            a = k * 1.047 + 0.4; s = (1.0, 0.8, 0.94, 0.72, 1.06, 0.84)[k]; w = 1 if k % 2 else -1; P = [turn(a, 3.6, -3), turn(a + 0.15 * w, 7.2, 8 * s), turn(a + 0.1 * w, 7.0, 19 * s), turn(a - 0.35 * w, 10.6, 29 * s), turn(a - 0.6 * w, 15.0, 33 * s), turn(a - 0.75 * w, 17.0, 28 * s), turn(a - 0.65 * w, 14.6, 24.4 * s)]; tube(f, B, P, tuple(s * v for v in (2.9, 2.6, 2.1, 1.65, 1.2, 0.8, 0.08)), PALE, 6); q = np.array(curve(P, 6)); R = np.interp(np.linspace(0, 1, len(q)), np.linspace(0, 1, 7), [2.9, 2.6, 2.1, 1.65, 1.2, 0.8, 0.1]) * s
            for i in range(5, len(q) - 4, 2):
                d = unit(q[i + 1] - q[i - 1]); inn = unit(np.cross(np.cross(d, unit(-q[i] * A(1, 0, 1) + A(0, -0.4 if i > 18 else 0.1, 0))), d)); sd = np.cross(d, inn)
                for m in (1, -1): c = q[i] + (inn * 0.86 + sd * 0.42 * m) * R[i]; f.wear(B, ball(tuple(c), (R[i] * 0.38,) * 3), PALE); i % 4 == 1 and f.light(B, ball(tuple(c + inn * R[i] * 0.20), (R[i] * 0.24,) * 3))
        f.wear(B, ball((0, -1.6, 0), (7.4, 3.2, 7.4)), PALE)
    elif e == "fault":                                                                                           # where the ground was in one piece a moment ago
        r = np.random.default_rng(47)
        for k in range(12): m = 1 if k % 2 else -1; z = -13.5 + 2.45 * k + r.normal(0, 0.5); h = r.uniform(8, 20) * (1 - 0.0028 * z * z); w = r.uniform(2.0, 3.6); f.wear(B, block((m * r.uniform(4.8, 7.2), h * 0.36 - 2, z), (r.uniform(1.6, 2.7), h * 0.62, w), (r.uniform(-10, 10), r.uniform(-18, 18), -m * r.uniform(16, 38)), 0.5), PALE)
        for k in range(16): a = r.uniform(0, 6.28); R = r.uniform(9, 15); f.wear(B, block((math.cos(a) * R, r.uniform(-1, 0.6), math.sin(a) * R), tuple(r.uniform(0.8, 2.3, 3)), tuple(r.uniform(0, 90, 3)), 0.25), PALE)
        for k in range(7): c = A(r.uniform(-4, 4), r.uniform(12, 25), r.uniform(-10, 10)); f.wear(B, block(tuple(c), tuple(r.uniform(0.6, 1.7, 3)), tuple(r.uniform(0, 90, 3)), 0.2), PALE)
        P = [A(1.6 * math.sin(k * 1.9), 0.4 + 0.8 * math.sin(k), -14 + 2.8 * k) for k in range(11)]; [f.light(B, cone(tuple(P[k]), 1.9 - 0.02 * (k - 5) ** 2 * 1.6, tuple(P[k + 1]), 1.9 - 0.02 * (k - 4) ** 2 * 1.6)) for k in range(10)]
    elif e == "mask":                                                                                            # somebody was using this
        face = lambda p: np.linalg.norm((p - A(0, 16.6, 5.0)) * A(1 / 9.2, 1 / 12.0, 1 / 10.0), axis=1); chin = lambda p: np.hypot(p[:, 0] / 9.2, np.where(p[:, 1] > 17, (p[:, 1] - 17) / 11.0, (p[:, 1] - 17) / 13.4)); tear = lambda p: p[:, 0] * 0.55 + p[:, 1] - 26.0 + 0.9 * np.sin(p[:, 0] * 1.7) + 0.5 * np.sin(p[:, 0] * 4.1)
        eyes = lambda p: np.minimum.reduce([np.maximum(np.hypot((np.abs(p[:, 0]) - 3.7) / 2.5, (p[:, 1] - 19.4 - 0.24 * (np.abs(p[:, 0]) - 3.7)) / 1.35) - 1, -9 + 0 * p[:, 0]), np.maximum(np.abs(p[:, 1] - 10.4 - 0.10 * p[:, 0] ** 2) - 0.95 * np.clip(1 - (np.abs(p[:, 0]) / 5.6) ** 2, 0.02, 1), np.abs(p[:, 0]) - 5.6)]); f.wear(B, lambda p: np.maximum.reduce([(face(p) - 1) * 9, (0.905 - face(p)) * 9, (chin(p) - 0.98) * 8, p[:, 2] - 2.5, -eyes(p) * 1.4, np.where((p[:, 0] > 1.5), tear(p) * 0.6, -9)]) * 0.7, PALE); f.wear(B, cone((0, 18.6, -4.9), 0.55, (0, 14.4, -6.4), 1.0), PALE)
        f.light(B, lambda p: np.maximum.reduce([(face(p) - 0.90) * 9, (0.86 - face(p)) * 9, (chin(p) - 0.80) * 8, p[:, 2] - 0.5, np.where((p[:, 0] > 1.2), tear(p) * 0.6 + 0.8, -9)]) * 0.7)
        for m in (1, -1): f.wear(B, (lambda p, m=m: np.maximum(np.abs(p[:, 1] - 23.0 - 0.32 * (p[:, 0] * m - 3.6) * 1.0) - 0.42, np.abs(p[:, 0] * m - 3.7) - 2.5) * 1.0 + 0 * p[:, 0] if False else np.maximum.reduce([np.abs(p[:, 1] - 22.8 - 0.36 * (p[:, 0] * m - 3.7)) - 0.42, np.abs(p[:, 0] * m - 3.7) - 2.6, np.abs(p[:, 2] + 4.4 - 0.09 * p[:, 0] ** 2) - 0.7])), PALE); [tube(f, B, [A(8.4 * m, 17 - 1.5 * k, 1.8), A(11.4 * m, 13 - 2 * k, 4.5), A(10.0 * m, 7 - 2 * k, 7.0), A(12.6 * m, 1 - 2.4 * k, 8.4)], (0.62, 0.6, 0.5, 0.1), PALE, 6) for k in (0, 1)]
    else:  # the ring blade, thrown
        f.wear(B, lambda p: np.maximum.reduce([np.hypot(p[:, 0], p[:, 1] - 16) - 12.4 - 2.6 * np.abs(np.sin(4 * np.arctan2(p[:, 1] - 16, p[:, 0]) + 0.05 * np.hypot(p[:, 0], p[:, 1] - 16))), 9.2 - np.hypot(p[:, 0], p[:, 1] - 16), np.abs(p[:, 2]) - 1.3 * np.clip((15.4 - np.hypot(p[:, 0], p[:, 1] - 16)) / 5, 0.15, 1)]), PALE); f.light(B, lambda p: torus((0, 16, 0), 10.3, 0.55)(p) - 0.9)
    return f

def tint_mask(p, kind, c, g, seed):
    """Porcelain, with somebody's paint still on it. The inside's lacquer, and it isn't quite out."""
    x, y, z = p[:, 0], p[:, 1], p[:, 2]; k = c.max(1) / 255; c = R((168, 146, 126), (255, 250, 238), np.clip((k - 0.35) / 0.6, 0, 1)); v = np.abs(noise3(p, 1.6, seed + 31, 2)); c = mix(c, (150, 122, 100), 0.5 * (1 - smooth(0, 0.018, v)))
    front = z < 0.5; c = mix(c, (236, 122, 110), 0.55 * front * np.exp(-((np.abs(x) - 5.6) ** 2 + (y - 13.6) ** 2) / 3.6))
    smile = np.abs(y - 10.4 - 0.10 * x ** 2); c = mix(c, (176, 22, 34), front * smooth(2.3, 1.9, smile) * smooth(6.6, 6.0, np.abs(x)) * (z < -2)); c = mix(c, (24, 18, 26), (z < -3.3) * (np.abs(y - 22.8 - 0.36 * (np.abs(x) - 3.7)) < 1.0) * (np.abs(np.abs(x) - 3.7) < 3.0))
    c = mix(c, (176, 22, 34), front * smooth(0.55, 0.4, np.abs(x) / np.clip((26.5 - y) / 3.4, 0.05, 1) * 0.62) * (y > 21.6) * (y < 26.5)); edge = np.abs(x * 0.55 + y - 26.0 + 0.9 * np.sin(x * 1.7) + 0.5 * np.sin(x * 4.1)); c = mix(c, (228, 176, 84), (x > 1.2) * smooth(0.75, 0.55, edge) * (z < 3))
    c = mix(c, (150, 24, 36), ((np.abs(x) > 9.3) | (z > 3.2)) * 1.0); g = c * 0.42; lit = kind == 2; c[lit] = (34, 8, 14); g[lit] = (226, 52, 44); return c, g
def tint_scythe(p, kind, c, g, seed):
    x, y, z = p[:, 0], p[:, 1], p[:, 2]; k = np.clip((c.max(1) / 255 - 0.3) / 0.7, 0, 1); blade = (x < 1.6) & ((y > 15) | (x < -10)) & (np.abs(z) < 1.5) & (np.hypot(x - 1.2, y - 35.6) > 2.7); grain = noise3(p * A(3, 0.25, 3), 0.7, seed + 31, 3)
    c2 = R((52, 34, 26), (150, 106, 70), np.clip(0.15 + 0.6 * k + 0.22 * grain, 0, 1)); ring = (np.min([np.abs(y - q) for q in (3, 6, 9, 17, 20)], 0) < 0.62) & (np.hypot(x - np.interp(y, [2, 14, 26], [6.8, 6.2, 4.4]), z) > 0.98) | (y < -9.6) | (y > 33) & ~blade; c2 = np.where(ring[:, None], R((112, 74, 30), (255, 224, 150), k), c2)
    wave = noise3(p * A(0.5, 0.5, 1), 1.6, seed + 32, 2); rim = np.hypot(x + 0.6, y - 5.6); steel = R((74, 88, 112), (236, 246, 255), np.clip(0.25 + 0.55 * k + 0.5 * np.exp(-np.abs(rim - 25.6 - 0.35 * wave) / 0.9) - 0.3 * smooth(26.5, 31, rim), 0, 1)); c = np.where(blade[:, None], steel, c2); g = np.where(blade[:, None], c * 0.34, c * 0.16); lit = kind == 2; c[lit] = 255; g[lit] = (214, 240, 255); return c, g
def tint_tomb(p, kind, c, g, seed):
    k = np.clip((c.max(1) / 255 - 0.30) / 0.66, 0, 1) ** 1.9; v = np.abs(noise3(p * A(1, 0.55, 1), 2.1, seed + 31, 2)); c = np.where((k < 0.5)[:, None], R((22, 74, 132), (112, 190, 232), k * 2), R((112, 190, 232), (246, 254, 255), k * 2 - 1)); c = mix(c, (255, 255, 255), 0.75 * (1 - smooth(0, 0.03, v))) * A(0.78, 0.93, 1.0); g = c * 0.44; lit = kind == 2; c[lit] = (20, 60, 110); g[lit] = (120, 214, 255); return c, g

def tint_sword(p, kind, c, g, seed):
    x, y, z = p[:, 0], p[:, 1], p[:, 2]; k = np.clip((c.max(1) / 255 - 0.3) / 0.7, 0, 1); mid = np.abs(x + 0.003 * (y - 16) ** 2); wave = mid - 1.05 - 0.16 * np.sin(y * 2.1) - 0.1 * np.sin(y * 4.7); blade = y < 29.2; steel = mix(R((84, 104, 138), (206, 222, 244), k), (250, 253, 255), 0.9 * smooth(-0.06, 0.10, wave))
    brass = R((112, 74, 28), (255, 222, 146), k); wrap = np.where((np.hypot(x - 0.05 * (y - 32), z) > 1.02)[:, None], R((20, 30, 66), (92, 124, 196), k), R((196, 186, 168), (255, 250, 238), k)); c = np.where(blade[:, None], steel, np.where(((y < 32.9) | (y > 42.5))[:, None], brass, wrap)); g = np.where(blade[:, None], c * 0.36, c * 0.16); lit = kind == 2; c[lit] = 255; g[lit] = (191, 224, 255); return c, g
def tint_guillotine(p, kind, c, g, seed):
    x, y, z = p[:, 0], p[:, 1], p[:, 2]; k = np.clip((c.max(1) / 255 - 0.3) / 0.7, 0, 1); up = y - 2.0 - (x + 9.5) * 0.52; blade = (y < 23.8); n = noise3(p * A(1.6, 0.35, 1), 1.5, seed + 31, 3); steel = R((62, 70, 88), (206, 216, 232), np.clip(0.2 + 0.7 * k + 0.14 * n, 0, 1)); steel = mix(steel, (248, 252, 255), 0.85 * smooth(3.0, 2.5, up)); steel = mix(steel, (58, 52, 64), 0.6 * smooth(0.0, 0.5, n + 0.9 - 0.16 * up) * (up > 0.6))
    wood = R((44, 24, 20), (132, 82, 54), np.clip(0.2 + 0.6 * k + 0.25 * noise3(p * A(0.3, 3, 3), 0.8, seed + 32, 3), 0, 1)); iron = R((34, 36, 44), (156, 164, 180), k); brass = R((112, 74, 28), (255, 222, 146), k); rivet = (np.abs(z) > 2.45) & (np.min([np.hypot(x - q, y - 26.4) for q in (-8, -4, 4, 8)], 0) < 1.0); c = np.where(blade[:, None], steel, np.where(rivet[:, None], brass, np.where((y < 28.4)[:, None], wood, iron))); g = np.where(blade[:, None], c * 0.30, c * 0.15); lit = kind == 2; c[lit] = (150, 16, 22); g[lit] = (255, 80, 76); return c, g
def tint_spikes(p, kind, c, g, seed):
    x, y, z = p[:, 0], p[:, 1], p[:, 2]; k = np.clip((c.max(1) / 255 - 0.3) / 0.7, 0, 1); n = noise3(p, 1.7, seed + 31, 3); iron = R((26, 30, 42), (170, 182, 206), np.clip(0.12 + 0.62 * k + 0.012 * y, 0, 1)); rust = R((50, 28, 24), (132, 78, 54), np.clip(0.3 + 0.6 * k, 0, 1)); c = mix(iron, rust, 0.9 * smooth(-0.2, 0.5, n + 0.75 - 0.085 * y)); rock = (y < 2.6) & (np.hypot(x, z) > 6.4); c = np.where(rock[:, None], R((48, 38, 34), (140, 116, 98), k), c); g = c * 0.24; lit = kind == 2; c[lit] = (190, 60, 30); g[lit] = (255, 138, 96); return c, g
def tint_storm(p, kind, c, g, seed): c = np.full_like(c, 255); return c, np.full_like(c, 255)

FACE = ((-7.2, 21.2, -7.2), (7.0, 35.2, -2.6)); HEAD = ((-9, 21.5, -8.5), (9, 38, 4)); CREST = ((-13.5, 20, -8), (13.5, 45.5, 16)); WIDE = ((-25, 0, -7), (25, 42, 14)); BODY = ((-13, 0.5, -9), (13, 42, 9)); GROW = ((-12.5, 5, -7), (12.5, 29, 21.5))
ALL = {}
for s in STYLES:
    ALL[f"mask_{s}_1"] = (lambda s=s: hollow_mask(s, 1), FACE, 0.09, 13000, 1024); ALL[f"mask_{s}_2"] = (lambda s=s: hollow_mask(s, 2), FACE, 0.09, 18000, 1024); ALL[f"bearer_{s}"] = (lambda s=s: bearer_mask(s), FACE, 0.09, 20000, 1024); ALL[f"piece_{s}"] = (lambda s=s: piece(s), FACE, 0.09, 11000, 1024)
    for how, tris in (("half", 11000), ("bit", 7000)): ALL[f"bearer_{s}_{how}"] = (part(lambda s=s: bearer_mask(s), how), FACE, 0.09, tris, 768); ALL[f"mask_{s}_2_{how}"] = (part(lambda s=s: hollow_mask(s, 2), how), FACE, 0.09, tris, 768)
for e in ELEMENTS: ALL[f"crest_{e}"] = (lambda e=e: crest(e), CREST, 0.2, 6000, 512); ALL[f"back_{e}"] = (lambda e=e: back(e), WIDE, 0.2 if e in ("wind", "flame", "blood") else 0.24, 11000 if e == "wind" else 9000, 768)
for e, box, tris in (("flame", ((-14, -3, -14), (14, 50, 14)), 9000), ("ice", ((-16, -3, -16), (16, 38, 16)), 7000), ("storm", ((-16, -2, -16), (16, 101, 16)), 6000), ("wind", ((-20, -3, -20), (20, 50, 20)), 10000), ("shadow", ((-17, -3, -17), (17, 38, 17)), 8000), ("moon", ((-17, -1, -4), (17, 33, 4)), 5000), ("blood", ((-24, -3, -24), (24, 25, 24)), 11000), ("stone", ((-15, -4, -15), (15, 42, 15)), 6000), ("ring", ((-17, -1, -4), (17, 33, 4)), 6000), ("lantern", ((-10, -3, -10), (10, 40, 10)), 7000), ("grave", ((-16, -3, -12), (16, 27, 12)), 7000), ("kite", ((-16, -18, -5), (16, 33, 5)), 7000), ("bell", ((-14, 0, -14), (14, 37, 14)), 9000), ("scales", ((-24, -2, -10), (24, 40, 10)), 9000), ("page", ((-22, -5, -22), (22, 48, 22)), 9000), ("star", ((-16, -6, -16), (16, 22, 16)), 9000), ("guillotine", ((-13, -1, -5), (13, 48, 5)), 8000), ("boil", ((-18, -5, -18), (18, 22, 18)), 11000), ("wail", ((-17, -4, -13), (17, 33, 17)), 11000), ("hole", ((-18, -2, -18), (18, 34, 18)), 9000), ("maw", ((-17, -5, -17), (17, 24, 17)), 11000), ("legs", ((-22, -5, -22), (22, 28, 22)), 11000), ("web", ((-18, -2, -18), (18, 3, 18)), 12000), ("spikes", ((-19, -5, -19), (19, 40, 19)), 10000), ("sword", ((-6, -3, -4), (6, 46, 4)), 6000), ("serpents", ((-20, -4, -14), (20, 40, 12)), 12000), ("puppet", ((-12, -4, -8), (12, 49, 8)), 9000), ("ribs", ((-18, -6, -21), (18, 35, 18)), 11000), ("bonehand", ((-14, -7, -20), (14, 38, 5)), 10000), ("claw", ((-14, -6, -19), (14, 35, 9)), 10000), ("eye", ((-19, -3, -14), (19, 35, 14)), 10000), ("chains", ((-17, -5, -17), (17, 44, 17)), 12000), ("plume", ((-20, -6, -9), (20, 37, 9)), 9000), ("scythe", ((-28, -16, -4), (14, 43, 4)), 7000), ("tomb", ((-18, -5, -18), (18, 32, 18)), 10000), ("tentacles", ((-20, -5, -20), (20, 39, 20)), 13000), ("fault", ((-19, -6, -19), (19, 28, 19)), 9000), ("mask", ((-15, -6, -8), (15, 31, 11)), 8000)): ALL[f"art_{e}"] = (lambda e=e: art(e), box, 0.3 if e in ("storm", "wind", "blood", "page") else 0.25, tris, 1024)
for r in ("reaper", "wakeful", "keepsaker"): ALL[f"form_{r}"] = (lambda r=r: form(r), BODY, 0.18, 12000, 1024)
ALL["form_unmasked"] = (armour, BODY, 0.18, 10000, 1024); ALL["splinters"] = (splinters, CREST, 0.2, 2500, 512); ALL["growth_2"] = (lambda: growth(2), GROW, 0.18, 8000, 1024); ALL["growth_3"] = (lambda: growth(3), GROW, 0.18, 12000, 1024)
if __name__ == "__main__":
    for n in sys.argv[2:] or ALL:
        make, (lo, hi), step, tris, size = ALL[n]; f = make(); tint = globals().get("tint_" + n[4:]) if n.startswith("art_") else None; f.tint = tint; d = sculpt(f, paint(1700 + sum(map(ord, n)))(f), lo, hi, step, tris, size, sys.argv[1] + "/assets/ssbleach/", n); [preview(d, f"/tmp/{n}_{y}.png", y, 420) for y in (24, 150)]
