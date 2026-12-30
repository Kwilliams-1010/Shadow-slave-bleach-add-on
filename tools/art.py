"""Draws every texture: 256x256 item art and high-resolution worn armour. All of it original."""
import math, os
import numpy as np, cv2, cairocffi as cairo
SIZE, SS = 256, 3
ELEMENTS = ["flame","ice","storm","wind","shadow","moon","blood","stone"]
STYLES = ["fang","bloom","step","ward","lash","swarm","echo","fall"]

def save(path, rgba):
    """rgba: float image 0..1 with straight alpha. Faint fringe pixels go, or the game would give them thick sides."""
    a = rgba[..., 3]; rgba = rgba.copy(); rgba[..., 3] = np.where(a < 0.16, 0, a)
    img = (np.clip(rgba, 0, 1) * 255 + 0.5).astype(np.uint8)
    cv2.imwrite(path, cv2.cvtColor(img, cv2.COLOR_RGBA2BGRA))
def down(rgb, a):
    """Averages the oversized drawing down, weighting colour by coverage so edges don't go dark."""
    pm = cv2.resize(np.dstack([rgb * a[..., None], a]).astype(np.float32), (SIZE, SIZE), interpolation=cv2.INTER_AREA)
    al = pm[..., 3:]; return np.dstack([pm[..., :3] / np.maximum(al, 1e-4), al])
def over(*layers):
    out = np.zeros((SIZE, SIZE, 4), np.float32)
    for l in layers:
        a, b = l[..., 3:], out[..., 3:]; oa = a + b * (1 - a)
        out = np.dstack([(l[..., :3] * a + out[..., :3] * b * (1 - a)) / np.maximum(oa, 1e-4), oa])
    return out
def tinted(l, rgb, white=0.0):
    c = np.array(rgb, np.float32) / 255; c = c + (1 - c) * white
    return np.dstack([l[..., :3] * c, l[..., 3:]])

# ---- swords: u runs from pommel to tip, s across the blade (positive is the edge)
L = 28 * math.sqrt(2); G = 0.315 * L
def grid(bow):
    k = np.arange(SIZE * SS, dtype=np.float32) / (SIZE * SS) * 32 + 32 / (SIZE * SS) / 2
    x, y = np.meshgrid(k, k); x, y = x - 2, y - 30
    u, v = (x - y) / math.sqrt(2), (x + y) / math.sqrt(2)
    f = np.clip(2 * u / L - 1, -1, 1)
    slope = np.arctan(-4 * bow * f / L)
    return u, (v - bow * (1 - f * f) + bow * 0.35) * np.cos(slope)
def smooth(a, b, x): t = np.clip((x - a) / (b - a), 0, 1); return t * t * (3 - 2 * t)
def mix(a, b, t): return a + (b - a) * t[..., None]
def col(*c): return np.array(c, np.float32) / 255
AA = 32 / (SIZE * SS)
def inside(d): return np.clip(0.5 - d / AA, 0, 1)            # d < 0 is inside

def wave(element, n):
    """Height of the temper line (0 = middle of the blade, 1 = the edge) at n along it."""
    return {"flame": 0.12 + 0.62 * np.abs(np.sin(n * 1.0)) ** 1.6, "ice": 0.42 + 0.42 * (2 * np.abs((n * 0.55) % 1 - 0.5)),
            "storm": 0.1 + 0.7 * ((n * 0.33) % 1), "wind": 0.4 + 0.22 * np.sin(n * 0.62) + 0.08 * np.sin(n * 1.7),
            "shadow": np.full_like(n, -0.12), "moon": 0.1 + 0.68 * np.abs(np.cos(n * 0.42)) ** 0.7,
            "blood": 0.5 + 0.3 * np.sin(n * 1.15) * np.sin(n * 0.31 + 1), "stone": 0.28 + 0.34 * smooth(-0.25, 0.25, np.sin(n * 0.8)),
            "line": np.full_like(n, 0.66)}[element]
def width_at(u, w):
    return w * (1.12 - 0.3 * smooth(G, L, u))
def blade(w=1.15, bow=3.0, back=(92,98,112), ridge=(212,217,228), flat=(168,174,188), edge=(250,252,255)):
    u, s = grid(bow); wd = width_at(u, w); tip = L - 0.6; start = tip - 3.4 * w
    top = wd * np.where(u > start, 2 * np.sqrt(np.clip(1 - ((u - start) / (tip - start)) ** 2, 0, 1)) - 1, 1)
    q = s / wd
    c = mix(np.broadcast_to(col(*back), u.shape + (3,)), col(*[(b + f) / 2 for b, f in zip(back, flat)]), smooth(-1, -0.55, q))
    c = mix(c, col(*flat), smooth(-0.54, -0.44, q))
    c = mix(c, col(*ridge), np.exp(-((q + 0.48) / 0.07) ** 2))                      # the ridge catches the light
    c = mix(c, col(*edge), smooth(0.45, 0.98, q))
    sheen = 0.93 + 0.12 * np.exp(-((u - 0.62 * L) / 4.5) ** 2) + 0.07 * np.exp(-((u - 0.88 * L) / 2) ** 2)
    c = c * sheen[..., None]
    c = mix(c, col(*ridge), 0.8 * np.exp(-((u - start - 0.2 * s) / 0.16) ** 2) * (q > -0.49))   # where the point begins
    c = c * (1 - 0.45 * np.exp(-((q + 1) / 0.13) ** 2))[..., None]
    return down(c, inside(np.maximum(np.maximum(s - top, -wd - s), np.maximum(G + 0.2 - u, u - tip)))), (u, s, wd, top)
def temper(element, geo, wrap=True):
    u, s, wd, top = geo; q = s / wd
    h = wave(element, (u - G) * 1.0)
    band = smooth(h - 0.1, h + 0.06, q) * (1 - 0.65 * smooth(0.8, 1.0, q)) * inside(np.maximum(s - top, G + 1.6 - u))
    glow = 0.86 + 0.14 * np.exp(-((q - h - 0.05) / 0.09) ** 2)
    c = np.repeat(glow[..., None], 3, 2); a = band
    if wrap:
        m, shade = grip_wrap(u, s); c = np.where(m[..., None] > a[..., None], np.repeat(shade[..., None], 3, 2), c); a = np.maximum(a, m)
    return down(c, a)
GRIP = 1.22
def grip_wrap(u, s):
    """Two cloth bands crossing over each other, leaving diamonds of the grip showing."""
    a, b = (u * 0.62 + s * 0.52) % 1.6, (u * 0.62 - s * 0.52) % 1.6
    band = lambda t: np.clip((0.56 - np.abs(t - 0.8)) / (AA * 0.8) + 0.5, 0, 1)
    m = np.maximum(band(a), band(b)) * inside(np.maximum(np.abs(s) - GRIP, np.maximum(1.4 - u, u - G + 0.55)))
    top = np.where(((u * 0.62 / 1.6) % 1) < 0.5, np.abs(a - 0.8), np.abs(b - 0.8))
    shade = (0.98 - 0.34 * np.clip(top / 0.56, 0, 1) ** 2) * (1 - 0.42 * (s / GRIP) ** 2)
    return m, np.clip(shade, 0.3, 1)
def hilt(guard, bow=3.0, wrap=None, metal=((236,238,242),(128,134,148)), skin=(236,230,214), collar=((238,206,128),(158,118,52)), bare=False):
    u, s = grid(bow); shape = u.shape + (3,)
    # grip
    cyl = 1 - 0.5 * (s / GRIP) ** 2
    dots = 0.94 + 0.06 * np.sin(u * 14) * np.sin(s * 14)
    grip = down(np.broadcast_to(col(*skin), shape) * (cyl * dots)[..., None], inside(np.maximum(np.abs(s) - GRIP * 0.94, np.maximum(0.9 - u, u - G + 0.4))))
    layers = [] if bare else [grip]
    if wrap is not None:
        m, sh = grip_wrap(u, s); layers.append(down(np.broadcast_to(col(*wrap), shape) * sh[..., None], m))
    def met(d, light, dark, t):
        c = mix(np.broadcast_to(col(*light), shape), col(*dark), np.clip(t, 0, 1))
        rim = np.exp(-((d + 0.13) / 0.12) ** 2)
        return down(c * (1 - 0.4 * rim)[..., None], inside(d))
    # pommel cap and collar
    d = np.sqrt(((u - 1.0) / 1.0) ** 2 + (s / 1.42) ** 2) - 1
    layers.append(met(np.maximum(d, u - 1.75), *metal, 0.5 + s / 2.6))
    layers.append(met(np.maximum(np.abs(s) - 1.18, np.abs(u - G - 1.05) - 0.75), *collar, 0.5 + s / 2.2))
    # guard, seen almost edge-on
    g, a = u - G, np.abs(s)
    ell = lambda uu, ru, rv: (np.sqrt((uu / ru) ** 2 + (s / rv) ** 2) - 1) * ru
    d = {"disc": ell(g, 0.62, 3.6),
         "fang": np.minimum(ell(g - 0.16 * np.maximum(0, a - 1.4) ** 1.6, 0.66, 4.1), 9),
         "bloom": np.minimum(ell(g, 0.5, 4.0), np.minimum(np.sqrt(g ** 2 + (a - 2.9) ** 2) - 1.0, ell(g, 0.95, 1.7))),
         "step": ell(g - 0.38 * s, 0.62, 3.7),
         "ward": np.maximum(np.abs(g - 0.15) - 1.0 + 0.09 * a, a - 4.5),
         "lash": np.minimum(ell(g, 0.58, 3.4), np.sqrt((g + 0.7) ** 2 + (s - 3.3) ** 2) - 0.75), "swarm": np.minimum(ell(g, 0.5, 3.9), np.minimum(np.sqrt(g ** 2 + (a - 1.9) ** 2) - 0.8, np.sqrt(g ** 2 + (a - 3.6) ** 2) - 0.7)),
         "echo": np.minimum(ell(g - 0.55, 0.42, 3.8), ell(g + 0.55, 0.42, 3.8)), "fall": np.maximum(np.abs(g) - 1.15, a - 3.7) }[guard]
    layers.append(met(d, *metal, 0.5 + s / 7))
    return over(*layers)
def rim(img, strength=0.55):
    """A thin dark outline, so pale steel still reads against a pale sky."""
    a = img[..., 3]; big = cv2.GaussianBlur(cv2.dilate(a, np.ones((5, 5))), (5, 5), 0) * strength
    return over(np.dstack([np.full_like(a, 0.07), np.full_like(a, 0.08), np.full_like(a, 0.12), big]), img)

def swords(out):
    grey, _ = blade(back=(70,74,84), ridge=(166,170,180), flat=(128,133,144), edge=(206,210,218))
    save(out + "zanpakuto_blank.png", rim(over(grey, hilt("disc", wrap=(150,136,116), metal=((132,136,146),(66,70,80)), skin=(206,196,176), collar=((150,154,164),(84,88,98))))))
    pale, _ = blade(back=(176,184,204), ridge=(255,255,255), flat=(224,229,240), edge=(255,255,255))
    save(out + "asauchi.png", rim(over(pale, hilt("disc", wrap=(232,235,244), metal=((252,253,255),(168,176,194)), skin=(206,212,226), collar=((236,240,250),(150,160,184))))))
    import mesh
    z, zg = blade(2.15, 1.9, back=(20,22,32), ridge=(120,130,152), flat=(52,57,74), edge=(226,238,252)); u, s, wd, top = zg
    rgb, al = mesh.carve(mesh.carving_mask("zangetsu", 0, wide=2.15)); mx, my = ((u - G) / (L - G) * mesh.SHEET[0]).astype(np.float32), ((s / wd + 1) / 2 * mesh.SHEET[1]).astype(np.float32)
    cut = down(cv2.remap(rgb.astype(np.float32), mx, my, cv2.INTER_LINEAR), cv2.remap(al.astype(np.float32), mx, my, cv2.INTER_LINEAR) * inside(np.maximum(s - top, np.maximum(-wd - s, G + 1.9 - u))))
    for n, el, how, w, bow, g, st, tint, cutc, wr, met, wv in (("senbonzakura", "blossom", 3, 1.02, 3.3, "bloom", dict(back=(214,150,176), ridge=(255,250,252), flat=(246,216,228), edge=(255,255,255)), (255,158,196), (226,92,142), (150,96,142), ((252,226,196),(176,120,92)), "wind"), ("hyorinmaru", "ice", 1, 1.28, 2.6, "ward", dict(back=(92,140,188), ridge=(240,252,255), flat=(188,222,242), edge=(255,255,255)), (134,216,255), (56,132,206), (76,146,196), ((232,244,252),(96,132,170)), "ice"), ("shirotsuno_blade", "antler", 2, 1.1, 4.0, "bloom", dict(back=(150,140,132), ridge=(255,250,240), flat=(224,216,202), edge=(255,255,255)), (255,106,90), (200,44,40), (150,40,46), ((240,232,214),(142,126,104)), "flame"), ("ryujin_jakka", "sunfire", 0, 1.36, 2.2, "fang", dict(back=(38,24,22), ridge=(150,112,96), flat=(84,60,54), edge=(255,196,128)), (255,122,46), (255,138,40), (120,30,24), ((232,156,88),(116,54,28)), "flame"), ("kyoka_suigetsu", "mirror", 3, 1.08, 3.7, "step", dict(back=(122,112,158), ridge=(250,248,255), flat=(208,200,232), edge=(255,255,255)), (201,166,255), (128,84,196), (92,70,132), ((240,236,250),(124,112,158)), "moon"), ("kazoe_blade", "tally", 0, 1.16, 2.9, "step", dict(back=(30,74,82), ridge=(206,232,230), flat=(86,138,142), edge=(255,240,204)), (255,214,130), (255,206,112), (28,72,80), ((246,210,134),(120,78,34)), "stone"), ("kotae", "answer", 1, 1.2, 3.1, "bloom", dict(back=(206,168,96), ridge=(255,254,248), flat=(246,238,222), edge=(255,255,255)), (255,214,130), (70,104,206), (58,84,170), ((255,232,164),(178,122,46)), "line")):
        b2, bg = blade(w, bow, **st); u2, s2, wd2, top2 = bg; rgb2, al2 = mesh.carve(mesh.carving_mask(el, how, wide=w)); mx2, my2 = ((u2 - G) / (L - G) * mesh.SHEET[0]).astype(np.float32), ((s2 / wd2 + 1) / 2 * mesh.SHEET[1]).astype(np.float32)
        cut2 = down(cv2.remap(rgb2.astype(np.float32), mx2, my2, cv2.INTER_LINEAR), cv2.remap(al2.astype(np.float32), mx2, my2, cv2.INTER_LINEAR) * inside(np.maximum(s2 - top2, np.maximum(-wd2 - s2, G + 1.9 - u2))))
        save(out + n + ".png", rim(over(b2, tinted(temper(wv, bg, False), tint), tinted(cut2, cutc), hilt(g, bow, wrap=wr, metal=met, skin=(246,240,240), collar=met))))
    save(out + "zangetsu.png", rim(over(z, tinted(temper("line", zg, False), (92,196,255)), tinted(cut, (120,206,255)), hilt("disc", 1.9, wrap=(52,54,68), metal=((140,146,162),(52,56,70)), skin=(222,220,214), collar=((120,126,142),(56,60,74))))))

# ---- everything else is drawn with cairo on a 32-unit square
class Draw:
    def __init__(self, w=SIZE, h=SIZE, unit=SIZE / 32):
        self.s = cairo.ImageSurface(cairo.FORMAT_ARGB32, w, h); self.c = cairo.Context(self.s); self.c.scale(unit, unit); self.w, self.h = w, h
        self.c.set_line_join(cairo.LINE_JOIN_ROUND); self.c.set_line_cap(cairo.LINE_CAP_ROUND)
    def path(self, d):
        """A small SVG-like path: M, L, C, Z with absolute numbers."""
        c, t = self.c, d.replace(",", " ").split(); i = 0; c.new_path()
        n = lambda k: [float(v) for v in t[i + 1:i + 1 + k]]
        while i < len(t):
            if t[i] == "M": c.move_to(*n(2)); i += 3
            elif t[i] == "L": c.line_to(*n(2)); i += 3
            elif t[i] == "C": c.curve_to(*n(6)); i += 7
            else: c.close_path(); i += 1
        return self
    def fill(self, *stops, a=(0, 0), b=(0, 32), r=None, line=None, lw=0.5, keep=False):
        """stops: colours spread evenly from a to b (or out from a, if r is given)."""
        g = cairo.RadialGradient(*a, 0, *a, r) if r else cairo.LinearGradient(*a, *b)
        for i, s in enumerate(stops):
            s = tuple(v / 255 for v in s[:3]) + ((s[3],) if len(s) > 3 else (1,)); g.add_color_stop_rgba(i / max(1, len(stops) - 1), *s)
        self.c.set_source(g); self.c.fill_preserve()
        if line: self.pen(line, lw, True)
        if not keep: self.c.new_path()
        return self
    def pen(self, rgb, lw=0.5, keep=False):
        self.c.set_source_rgba(*[v / 255 for v in rgb[:3]], rgb[3] if len(rgb) > 3 else 1); self.c.set_line_width(lw)
        self.c.stroke_preserve() if keep else self.c.stroke(); return self
    def circle(self, x, y, r): self.c.new_path(); self.c.arc(x, y, r, 0, 2 * math.pi); return self
    def rgba(self):
        b = np.ndarray((self.h, self.w, 4), np.uint8, self.s.get_data()).astype(np.float32) / 255
        a = b[..., 3:]; return np.dstack([b[..., 2::-1] / np.maximum(a, 1e-4), a])

BONE, BONE_D, INK = (250,247,238), (186,176,160), (34,30,40)
CLOTH, CLOTH_L, CLOTH_D = (34,35,46), (66,68,86), (14,14,20)
WHITE, WHITE_D = (248,249,252), (190,197,214)
FINE = 2
def keep(path, img, ink=True):
    """The inventory's picture at the usual size, and a finer one beside it for the model to use."""
    big = os.path.join(os.path.dirname(path), "mesh", "big_" + os.path.basename(path)); os.makedirs(os.path.dirname(big), exist_ok=True); save(big, img); a = img[..., 3:]
    pm = cv2.resize(np.dstack([img[..., :3] * a, a]).astype(np.float32), (SIZE, SIZE), interpolation=cv2.INTER_AREA); al = pm[..., 3:]; s = np.dstack([pm[..., :3] / np.maximum(al, 1e-4), al]); save(path, rim(s) if ink else s)
def items(out):
    d = Draw(SIZE * FINE, SIZE * FINE, SIZE * FINE / 32)                                                                       # Hell Butterfly
    for m in (1, -1):
        X = lambda *p: " ".join(f"{16 + m * v:.2f}" if i % 2 == 0 else f"{v:.2f}" for i, v in enumerate(p))
        d.path(f"M {X(0.6,14)} C {X(3,6)} {X(9,1.6)} {X(14.4,3)} C {X(15.6,7)} {X(12.6,13)} {X(9,15.6)} C {X(6,17)} {X(2.6,17)} {X(0.6,16.6)} Z").fill((74,48,128), (26,20,46), (12,10,22), a=(16+m*9,7), r=11, line=(8,6,14), lw=0.6)
        d.path(f"M {X(0.6,16.4)} C {X(5,16)} {X(10,17)} {X(11,21)} C {X(11,25)} {X(8,28.6)} {X(5.4,29.6)} C {X(4.6,25)} {X(2,21)} {X(0.6,18.4)} Z").fill((108,62,170), (34,24,60), (14,10,26), a=(16+m*6,21), r=9, line=(8,6,14), lw=0.6)
        d.path(f"M {X(1.4,14.6)} C {X(5,9)} {X(9,5.6)} {X(13,4.4)}").pen((196,150,255,0.85), 0.5); d.path(f"M {X(1.6,15.4)} C {X(6,12.6)} {X(9,11)} {X(12,9.4)}").pen((196,150,255,0.7), 0.4); d.path(f"M {X(1.4,17.6)} C {X(5,19)} {X(7,23)} {X(6.4,27.4)}").pen((214,160,255,0.75), 0.45)
        for cx, cy, r_ in ((10.6,7.4,1.5), (7.8,21.4,1.7), (12.4,5.2,0.7), (6.2,25.6,0.8)): d.path(f"M {X(cx-r_,cy)} C {X(cx-r_,cy-r_)} {X(cx+r_,cy-r_)} {X(cx+r_,cy)} C {X(cx+r_,cy+r_)} {X(cx-r_,cy+r_)} {X(cx-r_,cy)} Z").fill((255,236,255), (206,130,255), a=(16+m*cx,cy), r=r_)
        d.path(f"M {X(0.3,9.6)} C {X(1.2,6)} {X(2.6,4.6)} {X(4.2,4)}").pen((20,16,30), 0.55)
    d.path("M 15 10 C 15 8.6 17 8.6 17 10 L 17.2 20 C 17 23.4 15 23.4 14.8 20 Z").fill((66,56,92), (16,12,26), a=(14.6,9), b=(17.6,22), line=(6,4,10), lw=0.4)
    keep(out + "hell_butterfly.png", d.rgba())
    d = Draw(SIZE * FINE, SIZE * FINE, SIZE * FINE / 32)                                                                       # Soul Phone: a folding phone, open
    d.path("M 9.4 2.6 C 9.4 1.4 10.2 0.8 11.4 0.8 L 20.6 0.8 C 21.8 0.8 22.6 1.4 22.6 2.6 L 22.6 15 L 9.4 15 Z").fill((250,250,254), (190,196,212), a=(9,1), b=(23,15), line=INK, lw=0.6)
    d.path("M 11 3 L 21 3 L 21 13.2 L 11 13.2 Z").fill((40,86,120), (12,24,44), a=(11,3), b=(21,13), line=(20,26,40), lw=0.5)
    d.path("M 12 9.6 L 14 9.6 L 15 6 L 16.4 11.6 L 17.4 8.4 L 18 9.6 L 20 9.6").pen((126,240,220), 0.7); d.path("M 12 4.4 L 14.6 4.4").pen((126,240,220,0.8), 0.6)
    d.path("M 10 15 L 22 15 L 22 17 L 10 17 Z").fill((150,156,176), (96,102,122), a=(10,15), b=(10,17), line=INK, lw=0.5)
    d.path("M 9.4 17 L 22.6 17 L 22.6 29.4 C 22.6 30.6 21.8 31.2 20.6 31.2 L 11.4 31.2 C 10.2 31.2 9.4 30.6 9.4 29.4 Z").fill((240,240,248), (176,182,200), a=(9,17), b=(23,31), line=INK, lw=0.6)
    for r_ in range(4):
        for c_ in range(3): x, y = 11.4 + c_ * 3.4, 19 + r_ * 2.9; d.path(f"M {x} {y} L {x+2.4} {y} L {x+2.4} {y+1.8} L {x} {y+1.8} Z").fill((255,150,110) if (r_, c_) == (0, 1) else (120,132,160), (220,84,60) if (r_, c_) == (0, 1) else (82,92,118), a=(x,y), b=(x,y+2))
    d.path("M 22.6 19 C 25 20 25.4 22 24.6 24").pen((60,50,90), 0.5); d.path("M 24 24 L 25.4 24 L 25.8 28 L 23.6 28 Z").fill((180,120,240), (90,50,150), a=(24,24), b=(25,28), line=(30,20,50), lw=0.4)
    keep(out + "soul_phone.png", d.rgba())
    d = Draw(SIZE * FINE, SIZE * FINE, SIZE * FINE / 32)                                                                       # Squad Badge: a wooden tally with a brass rim, a lantern flower cut in it, and a red cord
    d.path("M 14.6 5.6 C 12 3.4 12.4 0.8 16 0.8 C 19.6 0.8 20 3.4 17.4 5.6").pen((186,40,52), 1.1); d.path("M 15 28.6 L 13.6 31.6").pen((186,40,52), 0.9); d.path("M 17 28.6 L 18.4 31.6").pen((150,28,42), 0.9)
    d.path("M 16 4.4 L 24.4 8.8 L 25.4 19.6 C 24.4 24.6 20.6 27.8 16 29.4 C 11.4 27.8 7.6 24.6 6.6 19.6 L 7.6 8.8 Z").fill((255,226,150), (206,150,62), (128,82,30), a=(8,5), b=(25,28), line=INK, lw=0.6)
    d.path("M 16 6.6 L 22.6 10.1 L 23.4 19.2 C 22.6 23.2 19.6 25.8 16 27.2 C 12.4 25.8 9.4 23.2 8.6 19.2 L 9.4 10.1 Z").fill((96,60,44), (58,34,28), (36,20,20), a=(10,7), b=(22,26), line=(70,40,18), lw=0.4)
    for k_ in range(6): a_ = k_ * math.pi / 3 - math.pi / 2; x_, y_ = 16 + 3.7 * math.cos(a_), 16.4 + 3.7 * math.sin(a_); d.circle(x_, y_, 1.75).fill((255,246,226), (232,196,132), a=(x_ - 0.6, y_ - 0.8), r=2.6)
    d.circle(16, 16.4, 2.0).fill((255,170,90), (196,74,40), a=(15.4,15.8), r=2.8); d.circle(16, 5.6, 0.8).fill((60,36,24), (30,16,12))
    keep(out + "squad_badge.png", d.rgba())
    d = Draw(SIZE * FINE, SIZE * FINE, SIZE * FINE / 32)                                                                       # Rift Splinter: a sliver of the wrong sky
    d.path("M 19.6 1.6 L 23.4 9.4 L 21.2 13.2 L 24 18.6 L 18.6 24.2 L 14.6 30.6 L 11.4 24 L 8.4 21.4 L 11 14.8 L 10 10.8 L 14.8 7.4 Z").fill((214,170,255), (128,72,226), (58,26,120), a=(10,3), b=(23,29), line=(24,12,48), lw=0.6)
    d.path("M 19 4.6 L 21.2 9.8 L 18.8 13.6 L 21 18.4 L 16.8 22.8 L 14.6 27.4 L 13 22.8 L 10.8 20.6 L 13.2 15 L 12.4 11.6 L 16.2 8.8 Z").fill((30,16,54), (10,6,20), (4,2,8), a=(12,6), b=(20,27), line=(236,214,255), lw=0.45)
    d.path("M 17.8 7.6 L 17 12.8 L 18.6 16.6 L 15.4 21.4 L 14.8 25").pen((206,160,255,0.9), 0.45); d.path("M 17 12.8 L 14.2 14.4 L 12.6 19.6").pen((206,160,255,0.6), 0.35)
    for x_, y_, r_ in ((18.8,10.4,0.55), (14.6,17.4,0.5), (17.6,19.6,0.38), (15.2,11.6,0.34)): d.circle(x_, y_, r_).fill((255,250,255), (214,180,255))
    d.path("M 26.6 5.2 L 28 8.4 L 26.4 10.4 L 25.2 7.6 Z").fill((190,140,255), (70,36,140), a=(25,5), b=(28,10), line=(24,12,48), lw=0.35); d.path("M 5.6 25.4 L 8.2 27 L 7 29.8 L 4.6 28.2 Z").fill((190,140,255), (70,36,140), a=(5,25), b=(8,30), line=(24,12,48), lw=0.35)
    keep(out + "rift_splinter.png", d.rgba())
    import hogyoku, nine; [m_.draw(lambda: Draw(SIZE * FINE, SIZE * FINE, SIZE * FINE / 32), keep, out) for m_ in (hogyoku, nine)]
    d = Draw(SIZE * FINE, SIZE * FINE, SIZE * FINE / 32)                                                                       # Hollow Bait: a cloth bundle tied with red cord, with teeth in it and something glowing
    d.path("M 16 12.6 C 11 12 5.6 15.4 4.4 21.4 C 3.6 26.6 8.4 30.4 16 30.4 C 23.6 30.4 28.4 26.6 27.6 21.4 C 26.4 15.4 21 12 16 12.6 Z").fill((232,220,196), (178,158,128), (104,84,70), a=(12,18), r=17, line=INK, lw=0.6)
    d.path("M 16 13 C 12.4 9.6 9.4 7.6 6.8 3.4 C 10.4 4 12.2 3 14 5.4 C 14.8 2.6 17.4 2.4 18.4 5.2 C 20.6 3 22.6 4.2 25.4 3.2 C 23 7.8 19.6 9.8 16 13 Z").fill((240,230,208), (168,148,118), a=(12,3), b=(19,13), line=INK, lw=0.55)
    d.path("M 11.6 12.6 C 14 14.4 18 14.4 20.4 12.6").pen((190,36,48), 1.7); d.path("M 19.6 13.4 C 22.4 14.6 23.4 17 22.8 19.6").pen((170,30,44), 0.9); d.path("M 19 13.8 C 20.6 15.6 20.4 18 19.4 20").pen((190,36,48), 0.9)
    d.path("M 8.6 16.6 C 7.6 20 7.6 24 9 27.6").pen((120,98,82,0.7), 0.5); d.path("M 12.6 15.2 C 11.6 19 11.6 25 13 29").pen((120,98,82,0.55), 0.45); d.path("M 24.4 17.6 C 25.2 21 24.8 25 23.2 28").pen((120,98,82,0.7), 0.5)
    d.path("M 10.4 21.8 C 13 19.6 19 19.6 21.6 21.8 C 20.8 26.4 11.2 26.4 10.4 21.8 Z").fill((60,24,86), (16,8,28), a=(16,22), r=6, line=(50,26,60), lw=0.5)
    for i_ in range(5): x_ = 11.8 + i_ * 2.1; d.path(f"M {x_-0.95} {20.9 - 0.5*(2-abs(i_-2))} L {x_+0.95} {20.9 - 0.5*(2-abs(i_-2))} L {x_} {23.2} Z").fill((255,250,236), (206,192,164), line=(60,40,50), lw=0.25)
    d.circle(16, 24.2, 0.9).fill((250,226,255), (170,96,255))
    keep(out + "hollow_bait.png", d.rgba())
    d = Draw(SIZE * FINE, SIZE * FINE, SIZE * FINE / 32)                                                                       # Sky Pin: a long brass pin with a shut eye for a head
    d.path("M 17 13 L 19 14 L 8.2 30.6 L 7 31.2 L 7.2 29.8 Z").fill((255,240,196), (206,154,72), (112,72,30), a=(17,13), b=(9,31), line=INK, lw=0.5); d.path("M 17.6 14.4 L 8.6 29").pen((255,252,232,0.9), 0.4)
    d.path("M 14.6 13.4 L 20.6 16.6 L 19.8 18 L 13.8 14.8 Z").fill((255,226,150), (170,112,48), a=(14,13), b=(20,18), line=INK, lw=0.45)
    d.circle(20.4, 8, 7).fill((255,234,170), (212,158,72), (120,76,32), a=(18,5), r=11, line=INK, lw=0.6); d.circle(20.4, 8, 5.3).fill((64,44,110), (28,18,58), (14,8,30), a=(19,6), r=8, line=(90,56,24), lw=0.4)
    d.path("M 15.8 7.6 C 17.6 10.6 23.2 10.6 25 7.6").pen((255,238,196), 0.9)
    for x0, y0, x1, y1 in ((16.6,8.8,15.9,10.2), (18.4,9.7,18,11.3), (20.4,10,20.4,11.7), (22.4,9.7,22.8,11.3), (24.2,8.8,24.9,10.2)): d.path(f"M {x0} {y0} L {x1} {y1}").pen((255,238,196), 0.55)
    for x_, y_, r_ in ((18.2,5,0.5), (22.4,4.6,0.4), (20.6,6.2,0.3)): d.circle(x_, y_, r_).fill((236,220,255), (190,150,255))
    keep(out + "sky_pin.png", d.rgba())
    d = Draw(SIZE * FINE, SIZE * FINE, SIZE * FINE / 32)                                                                       # Garganta Key: a torn mouth for a bow, a jawbone for a blade
    d.path("M 14 14 L 18 13.4 L 18.4 29 L 16.2 31 L 14 29 Z").fill(BONE, BONE_D, a=(13,14), b=(19,30), line=INK, lw=0.6)
    d.path("M 18 20 L 23.6 19.4 L 22.4 22.4 L 18.2 23 Z").fill(BONE, BONE_D, a=(18,19), b=(24,23), line=INK, lw=0.5); d.path("M 18.2 25 L 25 24.6 L 23.4 28 L 18.3 28 Z").fill(BONE, BONE_D, a=(18,24), b=(25,28), line=INK, lw=0.5)
    d.path("M 16 1 C 24 1.6 28 5 27.4 8.6 C 26.6 13.4 21 15.8 16 15.8 C 11 15.8 5.4 13.4 4.6 8.6 C 4 5 8 1.6 16 1 Z").fill((255,255,252), BONE, BONE_D, a=(9,1), b=(22,16), line=INK, lw=0.6)
    d.path("M 7.4 8.2 L 10 5.6 L 11.6 7.2 L 13.8 4.4 L 16 6.8 L 18.4 4.2 L 20.4 7 L 22.4 5.4 L 24.8 8.2 L 22 11.4 L 20 9.8 L 17.8 12.8 L 15.8 10.4 L 13.6 12.8 L 11.8 10 L 9.8 11.4 Z").fill((60,120,220), (18,20,52), (6,4,14), a=(16,8.4), r=10, line=(24,60,140), lw=0.5)
    d.path("M 16 16 L 16.2 28").pen((140,190,240,0.8), 0.6)
    keep(out + "garganta_key.png", d.rgba())
    d = Draw(SIZE * FINE, SIZE * FINE, SIZE * FINE / 32)                                                                       # Mask Shard
    d.path("M 9 5 C 15 3 22 5 26 10 L 21 14 L 24 19 L 17 21 L 15 28 C 9 24 5 17 6 10 Z").fill(BONE, BONE_D, a=(9,5), b=(22,26), line=INK, lw=0.6)
    d.path("M 11 12 C 13 10 16 10 18 13 C 16 16 13 16 11 12 Z").fill((40,28,36), (12,8,14), line=INK, lw=0.4)
    d.path("M 11.4 15.6 C 12 18 13 20 14.6 22").pen((58,104,150), 1.0); d.path("M 8 10 C 8 15 10 20 13 23").pen((255,255,255,0.8), 0.7)
    keep(out + "mask_shard.png", d.rgba())
    d = Draw(SIZE * FINE, SIZE * FINE, SIZE * FINE / 32)                                                                       # Reishi Dust
    d.path("M 5 25 C 7 20 12 20 14 16 C 16 13 18 14 19 17 C 21 20 26 21 27 25 C 24 28 8 28 5 25 Z").fill((226,247,255), (112,196,246), (48,120,200), a=(14,14), b=(17,28), line=(28,70,130), lw=0.5)
    for x, y, r in ((9,14,1.0),(22,11,1.4),(16,7,1.1),(25,16,0.9),(12,9,0.7),(20,5,0.7)):
        d.circle(x, y, r * 2.2).fill((160,225,255,0.7), (160,225,255,0), a=(x,y), r=r*2.2); d.circle(x, y, r).fill((255,255,255), (176,230,255), a=(x,y), r=r)
    for x, y in ((11,23),(16,20),(20,24),(14,25),(23,25)): d.circle(x, y, 0.6).fill((255,255,255), (220,244,255), a=(x,y), r=0.6)
    keep(out + "reishi_dust.png", d.rgba(), False)
    d = Draw(SIZE * FINE, SIZE * FINE, SIZE * FINE / 32)                                                                       # Menos Cloth
    d.path("M 4 11 C 9 7 21 6 28 9 L 28 23 C 21 27 10 27 4 24 Z").fill(CLOTH_L, CLOTH, CLOTH_D, a=(8,7), b=(20,27), line=(6,6,10), lw=0.6)
    d.path("M 4 11 C 10 14 21 14 28 9 C 22 6 10 7 4 11 Z").fill((92,95,118), (52,54,70), a=(10,7), b=(20,14), line=(6,6,10), lw=0.4)
    for y in (15.5, 19.5): d.path(f"M 4.4 {y} C 11 {y+3} 21 {y+2.6} 27.6 {y-1.4}").pen((112,116,142,0.75), 0.5)
    d.path("M 22 24 C 23 20 23 15 22.4 12.4").pen((6,6,10,0.6), 0.5); d.path("M 6 24.6 L 7 27 L 9 25.6 L 10.4 28 L 12.4 26.2").pen((6,6,10), 0.8)
    keep(out + "menos_cloth.png", d.rgba())
    d = Draw(SIZE * FINE, SIZE * FINE, SIZE * FINE / 32)                                                                       # Intact Mask: a horned beast mask of our own
    for m in (1, -1):
        X = lambda x: 16 + m * (x - 16)
        d.path(f"M {X(9)} 10 C {X(5)} 9 {X(3)} 5 {X(4)} 1.5 C {X(7)} 4 {X(11)} 5 {X(13)} 8 Z").fill(BONE, BONE_D, a=(X(4),2), b=(X(12),10), line=INK, lw=0.5)
    d.path("M 16 6 C 23 6 27 11 26 17 C 25 22 22 25 20 30 L 12 30 C 10 25 7 22 6 17 C 5 11 9 6 16 6 Z").fill((255,255,252), BONE, BONE_D, a=(12,6), b=(20,30), line=INK, lw=0.6)
    for m in (1, -1):
        X = lambda x: 16 + m * (x - 16)
        d.path(f"M {X(8.4)} 15 C {X(10)} 12.6 {X(13)} 14 {X(14.4)} 17.6 C {X(12)} 18.6 {X(9.4)} 18 {X(8.4)} 15 Z").fill((60,20,30), (10,6,12), a=(X(10),13), b=(X(12),18), line=INK, lw=0.4)
        d.circle(X(11.7), 16.2, 0.8).fill((255,214,90), (240,150,30), a=(X(11.7),16.2), r=0.8)
        d.path(f"M {X(8)} 20 C {X(10)} 21 {X(11)} 23 {X(11.6)} 26").pen((58,104,150), 1.0)
    d.path("M 16 8 L 17.4 12 L 16 14.6 L 14.6 12 Z").fill((74,126,176), (44,84,130), a=(16,8), b=(16,15))
    for x in (12.6, 14.3, 16, 17.7, 19.4): d.path(f"M {x} 25 L {x} 29.6").pen(INK, 0.45)
    d.path("M 11.6 25 C 14 24 18 24 20.4 25").pen(INK, 0.5)
    keep(out + "intact_mask.png", d.rgba())
    d = Draw(SIZE * FINE, SIZE * FINE, SIZE * FINE / 32)                                                                       # Hourglass Steel: a waisted bar, stamped with a tally
    d.path("M 6 21 L 12 10 L 28 6 L 23 17 Z").fill((226,240,238), (120,164,166), a=(8,8), b=(22,20), line=(14,40,46), lw=0.5); d.path("M 6 21 L 23 17 L 23.4 22.6 L 6.6 27 Z").fill((92,136,140), (34,76,84), a=(6,20), b=(20,28), line=(14,40,46), lw=0.5); d.path("M 23 17 L 28 6 L 28.2 11.4 L 23.4 22.6 Z").fill((54,98,104), (22,56,64), a=(24,10), b=(28,20), line=(14,40,46), lw=0.5)
    for k in range(4): d.path(f"M {13.4+k*2.6} {11.9-k*0.65} L {11+k*2.6} {17.4-k*0.65}").pen((214,158,72), 0.75)
    d.path("M 10.6 16.6 L 23 9.6").pen((214,158,72), 0.75); d.path("M 12.4 10.6 L 27 7").pen((255,255,255,0.8), 0.5); keep(out + "hourglass_steel.png", d.rgba())
    d = Draw(SIZE * FINE, SIZE * FINE, SIZE * FINE / 32)                                                                       # Grain of Zero: one bright grain, still falling
    d.circle(16, 16, 13).fill((255,206,112,0.55), (255,206,112,0), a=(16,16), r=13); d.path("M 16 4 L 23 13 L 20.6 24 L 16 28 L 11.4 24 L 9 13 Z").fill((255,250,228), (244,186,92), (166,96,34), a=(12,6), b=(21,27), line=(94,52,18), lw=0.5)
    d.path("M 16 4 L 18 14 L 23 13 M 18 14 L 16 28 M 18 14 L 9 13").pen((120,72,26,0.7), 0.4); d.path("M 11 12.4 L 15.4 6.4 L 16.6 12.8 Z").fill((255,255,255,0.85), (255,255,255,0.2), a=(12,8), b=(16,13)); keep(out + "grain_of_zero.png", d.rgba())
    d = Draw(SIZE * FINE, SIZE * FINE, SIZE * FINE / 32)                                                                       # Watch Silver: an almond of polished metal with an eye cut into it
    d.path("M 4 19 C 9 9.5 20 6 28 11 C 24.5 21.5 13 25.5 4 19 Z").fill((255,255,255), (204,212,236), (128,138,176), a=(12,8), b=(20,24), line=(38,42,86), lw=0.5); d.path("M 4 19 C 13 25.5 24.5 21.5 28 11 L 28.2 14.6 C 25 25.4 13 29.4 4.4 22.4 Z").fill((120,130,172), (52,58,110), a=(12,20), b=(16,29), line=(38,42,86), lw=0.5)
    d.path("M 8.6 18 C 12.6 11.6 19 9.6 24 12.6 C 20.6 18.8 14.6 21 8.6 18 Z").pen((66,74,132), 0.6); d.circle(16.3, 15.4, 2.7).fill((255,226,234), (226,120,152), a=(15.4,14.4), r=3.4, line=(66,74,132), lw=0.5); d.circle(16.3, 15.4, 1).fill((44,36,84)); d.path("M 8.4 15.4 C 12 10.8 18 8.6 24 10.2").pen((255,255,255,0.9), 0.6); keep(out + "watch_silver.png", d.rgba())
    for name, pull, ink in [(a, b, c) for a, b in (("sleepless", 0), ("sleepless_drawn_0", 0.55), ("sleepless_drawn_1", 1)) for c in (True, False)]:   # Meridian's bow: silver wings, a rose string, and an eye that never shuts
        d = Draw(SIZE * FINE, SIZE * FINE, SIZE * FINE / 32); at = lambda u, v: (17.6 + 0.7071 * (u - v), 17.6 - 0.7071 * (u + v)); xy = lambda *ps: " ".join("%.3f %.3f" % at(*q) for q in ps)
        spine = lambda k: (18.6 * k * (1 - 0.13 * pull * k), 6.4 - (4.6 + 7.4 * pull) * k ** 1.7 + 2.6 * max(0, k - 0.72) / 0.28 * (1 - 0.35 * pull))
        tip = spine(0.955); nock = (0, tip[1] - 8.4 * pull); d.path("M " + xy((-tip[0], tip[1])) + " L " + xy(nock) + " L " + xy(tip)).pen((236,136,166), 0.95); d.path("M " + xy((-tip[0], tip[1])) + " L " + xy(nock) + " L " + xy(tip)).pen((255,220,230), 0.4)
        if pull: d.path("M " + xy(nock) + " L " + xy((0, 13.5 - 2 * pull))).pen((240,130,164), 1.3); d.path("M " + xy(nock) + " L " + xy((0, 13.5 - 2 * pull))).pen((255,240,244), 0.55); h = 13.5 - 2 * pull; d.path("M " + xy((0, h + 3)) + " L " + xy((1.5, h - 1)) + " L " + xy((0, h)) + " L " + xy((-1.5, h - 1)) + " Z").fill((255,244,248), (240,140,170), a=at(0, h + 3), b=at(0, h - 1), line=(150,54,90) if ink else None, lw=0.35)
        for m in (1, -1):
            K = [i / 24 for i in range(25)]; wide = lambda k: 1.75 * (1 - k) ** 0.6 * (0.62 + 0.38 * k) + 0.28; up = [(m * spine(k)[0], spine(k)[1] + wide(k)) for k in K]; dn = [(m * spine(k)[0], spine(k)[1] - wide(k)) for k in K]
            d.path("M " + " L ".join(xy(q) for q in up + dn[::-1]) + " Z").fill((255,255,255), (206,214,238), (112,122,168) if ink else (176,186,222), a=at(m * 8, 8), b=at(m * 8, 0), line=(38,42,86) if ink else None, lw=0.45); d.path("M " + " L ".join(xy((m * spine(k)[0], spine(k)[1])) for k in K[4:20])).pen((74,82,144), 0.45)
            for j, k in enumerate((0.30, 0.46, 0.62)): q, w = spine(k), wide(k); g = 3.4 - 0.7 * j; d.path("M " + xy((m * (q[0] - 1.1), q[1] + w)) + " C " + xy((m * q[0], q[1] + w + g * 0.5), (m * (q[0] + 1.6), q[1] + w + g), (m * (q[0] + 3.4), q[1] + w + g)) + " C " + xy((m * (q[0] + 2.2), q[1] + w + g * 0.5), (m * (q[0] + 1.6), q[1] + w * 0.6), (m * (q[0] + 1.2), q[1] + w * 0.7)) + " Z").fill((250,252,255), (150,160,202), a=at(m * q[0], q[1] + w + g), b=at(m * q[0], q[1]), line=(38,42,86) if ink else None, lw=0.35)
        c = at(0, 6.2); d.path("M " + xy((-3.4, 6.2)) + " C " + xy((-1.6, 9), (1.6, 9), (3.4, 6.2)) + " C " + xy((1.6, 3.6), (-1.6, 3.6), (-3.4, 6.2)) + " Z").fill((66,74,140), (34,38,82), a=at(0, 9), b=at(0, 3.6), line=(24,26,58), lw=0.45); d.circle(*c, 1.55).fill((255,236,242), (232,118,152), a=c, r=1.6, line=(255,255,255), lw=0.35); d.circle(*c, 0.6).fill((40,30,70))
        keep(out + name + ".png", d.rgba()) if ink else save(out + "mesh/flat_" + name + ".png", d.rgba())
    d = Draw(SIZE * FINE, SIZE * FINE, SIZE * FINE / 32)                                                                       # Fetter Iron: two links of a broken chain
    for (x, y, t), c0, c1 in (((11, 20, -0.75), (150,144,146), (52,46,50)), ((20.5, 11.5, -0.75), (186,120,74), (84,44,28))):
        co, si = math.cos(t), math.sin(t); L = lambda u, v: "%.2f %.2f" % (x + u * co - v * si, y + u * si + v * co); ov = lambda a, b: "M " + L(-a, -b) + " L " + L(a, -b) + " C " + L(a + b * 1.33, -b) + " " + L(a + b * 1.33, b) + " " + L(a, b) + " L " + L(-a, b) + " C " + L(-a - b * 1.33, b) + " " + L(-a - b * 1.33, -b) + " " + L(-a, -b) + " Z"
        d.path(ov(3.4, 3.3)).pen((24,18,20), 4.6); d.path(ov(3.4, 3.3)).pen(c1, 3.6); d.path(ov(3.4, 3.5)).pen(c0, 1.9); d.path("M " + L(-3.2, -3.9) + " L " + L(3.2, -3.9)).pen((255,236,214,0.75), 0.6)
    d.path("M 14.4 15.4 L 17.4 16.4 M 15.2 18 L 16.8 14.2").pen((255,164,74), 0.7); keep(out + "fetter_iron.png", d.rgba())
    d = Draw(SIZE * FINE, SIZE * FINE, SIZE * FINE / 32)                                                                       # Plumb Line: a weight on a string, wound round a peg
    d.path("M 9 4.4 L 23 9.4 L 22.2 12 L 8.2 7 Z").fill((190,132,84), (98,56,34), a=(12,4), b=(16,12), line=(40,22,16), lw=0.5)
    for k in range(4): d.path(f"M {11.6+k*2.1} {4.8+k*0.75} L {10.8+k*2.1} {8.4+k*0.75}").pen((250,232,200), 0.9)
    d.path("M 17.6 10.6 C 17.8 13 16.2 13.4 16.2 16").pen((250,232,200), 0.8); d.circle(16.2, 17.4, 1.3).pen((60,50,54), 1.0); d.path("M 14 18.6 L 18.4 18.6 L 21 23.4 L 16.2 30.4 L 11.4 23.4 Z").fill((206,198,198), (112,104,110), (50,44,50), a=(12,19), b=(20,28), line=(26,20,24), lw=0.5); d.path("M 11.6 23.4 L 20.8 23.4").pen((214,124,62), 1.1); d.circle(16.2, 21.2, 0.8).fill((255,214,140), (255,140,50), a=(16.2,21.2), r=0.8); keep(out + "plumb_line.png", d.rgba())
    for ink in (True, False):                                                        # Deadweight: a grip, a chain and what's on the end of it
        d = Draw(SIZE * FINE, SIZE * FINE, SIZE * FINE / 32); K = (26,20,24) if ink else None
        d.path("M 3 27 L 10.4 19.6 L 12.6 21.8 L 5.2 29.2 Z").fill((150,92,60), (74,40,28), a=(5,24), b=(9,28), line=K, lw=0.45)
        for k in range(4): d.path(f"M {4.6+k*1.75} {25.6-k*1.75} L {6.6+k*1.75} {27.6-k*1.75}").pen((40,24,20), 0.55)
        d.circle(12.6, 19.4, 1.7).pen((40,34,38) if ink else (120,114,118), 1.5); d.circle(12.6, 19.4, 1.7).pen((186,180,182), 0.8)
        P = [(13.9, 17.6), (15.0, 14.9), (16.6, 12.4), (18.6, 10.3)]
        for k, (x, y) in enumerate(P):
            w = (1.7, 1.15) if k % 2 == 0 else (1.75, 0.6); d.c.save(); d.c.translate(x, y); d.c.rotate(-0.95 + 0.12 * k); d.c.new_path(); d.c.save(); d.c.scale(*w); d.c.arc(0, 0, 1, 0, 6.2832); d.c.restore(); d.pen((36,30,34) if ink else (128,122,126), 1.25); d.c.new_path(); d.c.save(); d.c.scale(*w); d.c.arc(0, 0, 1, 0, 6.2832); d.c.restore(); d.pen((190,184,186), 0.6); d.c.restore()
        d.path("M 18.2 7.6 L 21.6 11 L 30.4 12.6 C 31.4 8 28 2.4 19.8 1 Z").fill((210,202,202), (122,112,118), (56,48,54), a=(20,3), b=(29,13), line=K, lw=0.5); d.path("M 19.4 4.6 L 26.2 11.6").pen((196,108,56), 1.5); d.path("M 21.2 1.6 C 26.8 3.4 29.8 7 30.2 12").pen((196,108,56), 1.3); d.circle(24.8, 6.6, 1.15).fill((255,226,160), (255,140,48), a=(24.8,6.6), r=1.2)
        keep(out + "deadweight.png", d.rgba()) if ink else save(out + "mesh/flat_deadweight.png", d.rgba())
    d = Draw(SIZE * FINE, SIZE * FINE, SIZE * FINE / 32)                                                                       # Dawn Thread: a spool with light wound round it
    d.path("M 8 5 L 24 5 L 22.6 9 L 9.4 9 Z").fill((255,232,164), (178,122,46), a=(9,5), b=(23,9), line=(84,50,18), lw=0.5); d.path("M 9.4 23 L 22.6 23 L 24 27 L 8 27 Z").fill((255,232,164), (178,122,46), a=(9,22), b=(23,28), line=(84,50,18), lw=0.5)
    d.path("M 10 9 L 22 9 C 24.6 13 24.6 19 22 23 L 10 23 C 7.4 19 7.4 13 10 9 Z").fill((255,252,232), (255,208,112), (226,142,54), a=(9,10), b=(24,22), line=(120,70,24), lw=0.5)
    for k in range(8): d.path(f"M {8.9-0.7*math.sin((k+0.5)/8*math.pi)} {10.4+k*1.65} C 13 {12.4+k*1.65} 19 {11.6+k*1.65} {23.1+0.7*math.sin((k+0.5)/8*math.pi)} {9.6+k*1.65}").pen((255,255,246) if k % 2 else (214,136,52), 0.45)
    d.path("M 22.8 20 C 27 20.5 29.6 17.6 28.6 14.4 C 28 12.4 25.8 12.6 26 14.2").pen((255,226,150), 0.9); keep(out + "dawn_thread.png", d.rgba())
    d = Draw(SIZE * FINE, SIZE * FINE, SIZE * FINE / 32)                                                                       # Remembering Glass: a hand mirror with somebody else in it
    d.path("M 14.4 21 L 17.6 21 L 17.2 30 L 14.8 30 Z").fill((255,232,164), (150,98,36), a=(14,21), b=(18,30), line=(84,50,18), lw=0.5); d.circle(16, 30, 1.5).fill((255,240,190), (178,122,46), a=(15.6,29.6), r=2)
    for k in range(12): a = k * math.pi / 6; d.circle(16 + 10.6 * math.cos(a), 12 + 10.6 * math.sin(a), 1.25).fill((255,232,164), (166,110,40), a=(16+10.3*math.cos(a),11.7+10.3*math.sin(a)), r=1.6, line=(84,50,18), lw=0.3)
    d.circle(16, 12, 10.2).fill((255,232,164), (178,122,46), a=(12,7), r=17, line=(84,50,18), lw=0.5); d.circle(16, 12, 8.2).fill((236,244,255), (132,164,230), (42,56,128), a=(13,8), r=13, line=(60,44,40), lw=0.5)
    d.path("M 11 18 C 11.4 14.6 13.6 14 16 14 C 18.4 14 20.6 14.6 21 18 C 18 20.4 14 20.4 11 18 Z").fill((40,48,104), (26,30,72), a=(12,14), b=(20,20)); d.circle(16, 10.8, 2.7).fill((40,48,104), (26,30,72), a=(15,10), r=4); d.circle(15.1, 10.6, 0.5).fill((255,224,140), (255,224,140)); d.circle(17, 10.6, 0.5).fill((255,224,140), (255,224,140))
    d.path("M 9.8 10.4 C 10.4 7.8 12.2 6 14.6 5.4").pen((255,255,255,0.95), 1.1); keep(out + "remembering_glass.png", d.rgba())
    d = Draw(SIZE * FINE, SIZE * FINE, SIZE * FINE / 32)                                                                       # Cloak of Five Threads
    for m in (1, -1):
        X = lambda x: 16 + m * (x - 16); d.path(f"M {X(10)} 5 C {X(6)} 6 {X(4)} 9 {X(1.6)} 18 L {X(7.6)} 21 L {X(11)} 13 Z").fill((255,253,246), (246,238,222), (206,188,168), a=(X(3),8), b=(X(9),21), line=(110,84,60), lw=0.55)
    d.path("M 11 4.6 L 21 4.6 L 23 10 L 24.6 28.4 C 19 29.8 13 29.8 7.4 28.4 L 9 10 Z").fill((255,253,246), (246,238,222), (206,188,168), a=(10,5), b=(23,29), line=(110,84,60), lw=0.55); d.path("M 13.6 4.6 L 18.4 4.6 L 18.4 29.2 L 13.6 29.2 Z").fill((74,104,196), (34,52,128), a=(13,5), b=(19,28))
    for k, c in enumerate(((222,84,82), (92,130,226), (246,206,116), (150,206,150), (58,54,78))):
        for m in (1, -1): X = lambda x: 16 + m * (x - 16); y = 21.4 + k * 1.55; d.path(f"M {X(8.2-0.12*k)} {y} C {X(9.8)} {y+1} {X(11.4)} {y-0.7} {X(13)} {y+0.4}").pen(c, 1.15)
    for m in (1, -1): X = lambda x: 16 + m * (x - 16); d.path(f"M {X(13.6)} 4.6 C {X(12.8)} 12 {X(13)} 20 {X(13.3)} 29").pen((226,180,96), 0.9)
    keep(out + "cloak_of_threads.png", d.rgba())
    d = Draw(SIZE * FINE, SIZE * FINE, SIZE * FINE / 32)                                                                       # Soul Candy
    for m in (1, -1):
        X = lambda x: 16 + m * (x - 16)
        d.path(f"M {X(10)} 16 C {X(7)} 13 {X(5)} 10 {X(3)} 10 C {X(4)} 13 {X(2)} 15 {X(3.4)} 16.6 C {X(2)} 18 {X(4)} 20 {X(3)} 23 C {X(6)} 22 {X(8)} 19 {X(10)} 16 Z").fill((255,255,255), (150,214,250), a=(X(3),12), b=(X(10),18), line=(36,76,128), lw=0.5)
    d.circle(16, 16, 7.2).fill((235,252,255), (112,206,255), (30,110,200), a=(13.4,13), r=10.5, line=(24,60,116), lw=0.6)
    d.path("M 11 19 C 14 14 18 18 21 13").pen((255,255,255,0.85), 1.3); d.path("M 11.4 12.6 C 12.4 11 14 10.2 15.4 10.2").pen((255,255,255,0.95), 1.0)
    keep(out + "soul_candy.png", d.rgba())
    robe(out + "shihakusho_robe.png", False); robe(out + "captains_haori.png", True)
    d = Draw(SIZE * FINE, SIZE * FINE, SIZE * FINE / 32)                                                                       # Shihakusho hakama
    d.path("M 9 4 L 23 4 L 28 28 L 17.4 28 L 16 15 L 14.6 28 L 4 28 Z").fill(CLOTH_L, CLOTH, CLOTH_D, a=(8,4), b=(24,28), line=(6,6,10), lw=0.6)
    for a, b in (((11,8),(8,27)),((13.4,8),(12,27)),((18.6,8),(20,27)),((21,8),(24,27))): d.path(f"M {a[0]} {a[1]} L {b[0]} {b[1]}").pen((104,108,134,0.7), 0.5)
    d.path("M 8.8 4 L 23.2 4 L 23.6 7.4 L 8.4 7.4 Z").fill(WHITE, WHITE_D, a=(9,4), b=(9,8), line=INK, lw=0.4); d.path("M 15 7 L 13.6 13 L 15.4 12.4 L 16 8 L 16.8 12 L 18.4 12.6 L 17 7 Z").fill(WHITE, WHITE_D, a=(14,7), b=(18,13), line=INK, lw=0.35)
    keep(out + "shihakusho_hakama.png", d.rgba())
    d = Draw(SIZE * FINE, SIZE * FINE, SIZE * FINE / 32)                                                                       # Shihakusho sandals
    for ox, oy in ((0, 0), (11, 3)):
        P = lambda *v: " ".join(str(q + (ox if i % 2 == 0 else oy)) for i, q in enumerate(v))
        d.path(f"M {P(4,23)} C {P(3,14)} {' '.join(P(5,6).split())} {P(9,5)} C {P(14,5)} {P(16,13)} {P(15,23)} C {P(13,27)} {P(6,27)} {P(4,23)} Z").fill((224,190,128), (164,120,66), a=(5+ox,6+oy), b=(14+ox,26+oy), line=(70,46,24), lw=0.6)
        d.path(f"M {P(5.6,22)} C {P(5,14)} {P(6.6,8)} {P(9.2,7.4)} C {P(12.6,8)} {P(14,14)} {P(13.4,22)} C {P(11.6,24.6)} {P(7.4,24.6)} {P(5.6,22)} Z").fill(WHITE, WHITE_D, a=(6+ox,8+oy), b=(13+ox,24+oy), line=(120,126,146), lw=0.35)
        d.path(f"M {P(5.2,16)} C {P(7,14)} {P(8.6,12)} {P(9.4,9.6)} C {P(10.4,12)} {P(12,14)} {P(13.9,16)}").pen(CLOTH, 1.3)
    keep(out + "shihakusho_sandals.png", d.rgba())
def robe(path, haori):
    d = Draw(SIZE * FINE, SIZE * FINE, SIZE * FINE / 32); main, light, dark, line = (WHITE, (255,255,255), WHITE_D, (70,76,98)) if haori else (CLOTH, CLOTH_L, CLOTH_D, (6,6,10))
    for m in (1, -1):
        X = lambda x: 16 + m * (x - 16)
        d.path(f"M {X(10)} 5 C {X(6)} 6 {X(4)} 9 {X(1.6)} 18 L {X(7.6)} 21 L {X(11)} 13 Z").fill(light, main, dark, a=(X(3),8), b=(X(9),21), line=line, lw=0.55)
        if haori: d.path(f"M {X(2)} 16.6 L {X(8.2)} 19.6 L {X(7.6)} 21 L {X(1.6)} 18 Z").fill((62,132,150), (34,86,104), a=(X(2),17), b=(X(8),21))
    d.path("M 11 4.6 L 21 4.6 L 23 10 L 24 28.4 C 19 29.6 13 29.6 8 28.4 L 9 10 Z").fill(light, main, dark, a=(10,5), b=(23,29), line=line, lw=0.55)
    if haori:
        d.path("M 13.4 4.6 L 18.6 4.6 L 18.4 29 L 13.6 29 Z").fill(CLOTH_L, CLOTH, CLOTH_D, a=(13,5), b=(19,28))
        d.path("M 13.6 5 L 16 11 L 18.4 5 Z").fill((255,255,255), WHITE_D, a=(14,5), b=(18,11))
        for m in (1, -1):
            X = lambda x: 16 + m * (x - 16)
            d.path(f"M {X(13.8)} 4.4 C {X(12.8)} 12 {X(13)} 20 {X(13.4)} 28.9").pen((255,255,255), 1.7); d.path(f"M {X(14.6)} 5 C {X(13.6)} 12 {X(13.8)} 20 {X(14.2)} 28.9").pen(line, 0.4)
            d.path(f"M {X(8.2)} 25 C {X(9.6)} 23.6 {X(11)} 26.4 {X(12.7)} 25 L {X(12.7)} 28.9 L {X(8)} 28.4 Z").fill((62,132,150), (34,86,104), a=(X(8),24), b=(X(12),29))
        for x in (10.6, 21.4): d.path(f"M {x} 12 L {x-0.3 if x<16 else x+0.3} 23").pen((166,176,198,0.8), 0.45)
    else:
        d.path("M 12.6 4.6 L 16 11.6 L 19.4 4.6 Z").fill((255,255,255), WHITE_D, a=(14,5), b=(18,11)); d.path("M 19.8 4.8 L 12 18.6").pen(WHITE, 1.1); d.path("M 12.2 4.8 L 16 12").pen(WHITE, 1.1)
        d.path("M 20.8 5.2 L 12.6 19.4").pen(CLOTH_L, 0.5)
        d.path("M 8.7 18.4 C 13 19.6 19 19.6 23.3 18.4 L 23.5 22 C 19 23.2 13 23.2 8.5 22 Z").fill(WHITE, WHITE_D, a=(12,18), b=(12,23), line=INK, lw=0.4)
        for a, b in ((11,10.4),(14.4,14.2),(17.8,18),(21,21.6)): d.path(f"M {a} 23 L {b} 28.6").pen((104,108,134,0.7), 0.5)
    keep(path, d.rgba())

TEAL = ((74,150,168), (34,86,104))

def draw_all(root):
    item, armor = os.path.join(root, "textures/item/"), os.path.join(root, "textures/models/armor/")
    os.makedirs(item, exist_ok=True); os.makedirs(armor, exist_ok=True)
    swords(item); items(item)
