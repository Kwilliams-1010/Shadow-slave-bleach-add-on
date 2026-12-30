"""Builds the 3D models (OBJ) that show in the hand, on the ground and in frames, with the textures made for them."""
import math, os
import numpy as np, cv2
import art
from art import L, G, GRIP, col, mix, smooth, width_at, wave, Draw

class Mesh:
    def __init__(self): self.v, self.t, self.n, self.f = [], [], [], {}
    def grid(self, mat, pos, uv, flip=False, keep=None, normal=None, normals=None):
        """A sheet of quads through pos[i][j] (32-unit space, y down), smooth-shaded."""
        pos = np.asarray(pos, float); uv = np.asarray(uv, float); P = np.stack([pos[..., 0] / 32, 1 - pos[..., 1] / 32, 0.5 + pos[..., 2] / 32], -1)
        du, dv = np.gradient(P, axis=0), np.gradient(P, axis=1); N = np.cross(du, dv) * (-1 if flip else 1)
        N /= np.maximum(np.linalg.norm(N, axis=-1, keepdims=True), 1e-9)
        if normal is not None: N = np.broadcast_to(np.asarray(normal, float), P.shape) / np.linalg.norm(normal, axis=-1, keepdims=True)
        if normals is not None: N = np.asarray(normals, float)
        a, b = P.shape[:2]; base = len(self.v); self.v += P.reshape(-1, 3).tolist(); self.t += uv.reshape(-1, 2).tolist(); self.n += N.reshape(-1, 3).tolist()
        out = self.f.setdefault(mat, [])
        for i in range(a - 1):
            for j in range(b - 1):
                if keep is not None and not keep[i, j]: continue
                q = [base + i * b + j, base + (i + 1) * b + j, base + (i + 1) * b + j + 1, base + i * b + j + 1]
                out.append(q[::-1] if flip else q)
    def trim(self):
        """Drops the points nothing uses."""
        used = sorted({i for fs in self.f.values() for q in fs for i in q}); new = {o: n for n, o in enumerate(used)}
        self.v, self.t, self.n = [[x[i] for i in used] for x in (self.v, self.t, self.n)]; self.f = {k: [[new[i] for i in q] for q in fs] for k, fs in self.f.items()}; return self
    def save(self, folder, name, mats):
        with open(os.path.join(folder, name + ".mtl"), "w") as m:
            for k, tint in mats.items(): m.write(f"newmtl {k}\nKd 1 1 1\nmap_Kd #{k}\n" + (f"forge_TintIndex {tint}\n" if tint is not None else "") + "\n")
        with open(os.path.join(folder, name + ".obj"), "w") as o:
            o.write(f"mtllib {name}.mtl\n")
            for p in self.v: o.write("v %.5f %.5f %.5f\n" % tuple(p))
            for p in self.t: o.write("vt %.5f %.5f\n" % tuple(p))
            for p in self.n: o.write("vn %.4f %.4f %.4f\n" % tuple(p))
            for k in mats:                                    # in this order: see-through layers go last
                if k in self.f:
                    o.write(f"o {k}\nusemtl {k}\n")
                    for q in self.f[k]: o.write("f " + " ".join(f"{i+1}/{i+1}/{i+1}" for i in q) + "\n")

def place(u, s, z, bow):
    """From sword space (along, across, thickness) to the icon's own square, so both line up."""
    f = np.clip(2 * u / L - 1, -1, 1); slope = np.arctan(-4 * bow * f / L)
    v = -(bow * (1 - f * f) - bow * 0.35 + s / np.cos(slope)); z = -z          # half a turn about its length: in the hand the edge leads
    return np.stack([(u + v) / math.sqrt(2) + 2, (v - u) / math.sqrt(2) + 30, z + 0 * u], -1)
def ring(m, mat, us, rs, rz, bow, sides=20, uv=lambda i, n, k, s: (i / n, k / s)):
    """A tube along the sword: rs and rz are its half-widths at each of us."""
    a = np.linspace(0, 2 * math.pi, sides + 1); n = len(us) - 1
    pos = [[place(np.float64(us[i]), rs[i] * math.sin(t), rz[i] * math.cos(t), bow) for t in a] for i in range(n + 1)]
    m.grid(mat, pos, [[uv(i, n, k, sides) for k in range(sides + 1)] for i in range(n + 1)], flip=True)

def guard(m, style, bow, metal="guard"):
    a = np.linspace(0, 2 * math.pi, 49)
    c, s = np.cos(a), np.sin(a)
    r, thick, bend = {"disc": (3.2 + 0 * a, 0.42, lambda q, w: 0 * q),
                      "fang": (1 / np.sqrt((s / 4.3) ** 2 + (c / 2.2) ** 2), 0.42, lambda q, w: 0.16 * np.maximum(0, abs(q) - 1.4) ** 1.6),
                      "bloom": (2.95 + 0.6 * np.cos(6 * a), 0.45, lambda q, w: 0 * q),
                      "step": (1 / np.sqrt((s / 3.8) ** 2 + (c / 2.7) ** 2), 0.42, lambda q, w: 0.36 * q),
                      "ward": (1 / ((np.abs(s) / 4.3) ** 5 + (np.abs(c) / 3.1) ** 5) ** 0.2, 0.8, lambda q, w: 0 * q),
                      "lash": (2.95 + 0.75 * np.cos(3 * a), 0.42, lambda q, w: -0.05 * q * np.abs(q)),
                      "swarm": (2.75 + 0.95 * np.abs(np.cos(4 * a)) ** 1.6, 0.42, lambda q, w: 0 * q),
                      "echo": (np.sqrt(3.2 + 10.5 * s ** 2), 0.42, lambda q, w: 0.10 * np.maximum(0, abs(q) - 0.8) ** 1.5),
                      "fall": (1 / ((np.abs(s) / 3.7) ** 7 + (np.abs(c) / 3.5) ** 7) ** (1 / 7), 1.05, lambda q, w: 0 * q)}[style]
    prof = [(0.0, -1), (0.55, -1), (0.8, -1.25), (0.94, -1.1), (1.0, -0.5), (1.0, 0.5), (0.94, 1.1), (0.8, 1.25), (0.55, 1), (0.0, 1)]   # a raised rim
    pos, uv = [], []
    for k, h in prof:
        q, w = r * k * s, r * k * c
        pos.append(place(G + bend(q, w) + h * thick, q, w, bow)); uv.append(np.stack([0.5 + 0.48 * k * s, 0.5 + 0.48 * k * c], -1))
    m.grid(metal, pos, uv, flip=True)

def sword(folder, name, style, parts=None, w=1.15, bow=3.0, thick=0.36, tempered=True, carved=False):
    m = Mesh(); tip = L - 0.6; start = tip - 3.4 * w
    u = np.concatenate([np.linspace(G + 0.2, start, 34), start + (tip - start) * np.sin(np.linspace(0, math.pi / 2, 14))[1:]])
    wd = width_at(u, w); top = wd * np.where(u > start, 2 * np.sqrt(np.clip(1 - ((u - start) / (tip - start)) ** 2, 0, 1)) - 1, 1)
    fade = np.where(u > start, np.clip((top + wd) / (2 * wd), 0, 1), 1)
    ridge = np.minimum(-0.48 * wd, top); T = lambda q: np.stack([(u - G) / (L - G), np.clip((q / wd + 1) / 2, 0.01, 0.99)], -1)
    body = np.minimum(fade ** 0.6, 1) * (1 - 0.22 * smooth(G, L, u)); mid = np.minimum(0.4 * wd, top)
    # Each face keeps one direction along its whole length, so light runs down the blade without breaking at the point.
    lean = (place(u, 0 * u + 1, 0 * u, bow) - place(u, 0 * u, 0 * u, bow)) * np.array([1, -1, 1]); lean /= np.linalg.norm(lean, axis=-1, keepdims=True)
    for side in (1, -1):
        def strip(mat, qa, za, qb, zb, tilt, lift=0.0):
            n = [lean * t + np.array([0, 0, -side]) for t in tilt]
            m.grid(mat, np.stack([place(u, qa, side * (za + lift), bow), place(u, qb, side * (zb + lift), bow)], 1), np.stack([T(qa), T(qb)], 1), flip=side > 0, normal=np.stack(n, 1))
        zr, zm = thick * body, thick * 0.62 * body
        strip("steel", -wd, thick * 0.62 * body, ridge, zr, (-0.42, -0.3)); strip("steel", ridge, zr, mid, zm, (0.12, 0.2)); strip("steel", mid, zm, top, 0 * u, (0.2, 0.5))
        if tempered: strip("temper", ridge, zr, mid, zm, (0.12, 0.2), 0.02); strip("temper", mid, zm, top, 0 * u, (0.2, 0.5), 0.02)
        if carved: strip("carving", -wd, thick * 0.62 * body, ridge, zr, (-0.42, -0.3), 0.035); strip("carving", ridge, zr, mid, zm, (0.12, 0.2), 0.035); strip("carving", mid, zm, top, 0 * u, (0.2, 0.5), 0.035)
    m.grid("steel", np.stack([place(u, -wd, thick * 0.62 * body, bow), place(u, -wd, -thick * 0.62 * body, bow)], 1), np.stack([T(-wd), T(-wd)], 1))
    g = np.linspace(0.9, G - 0.5, 20); bulge = 1 - 0.07 * np.sin((g - 0.9) / (G - 1.25) * math.pi)
    ring(m, "grip", g, GRIP * 0.95 * bulge, 0.8 * bulge, bow)
    k = np.linspace(-1, 0.75, 9); cap = np.sqrt(np.clip(1 - np.minimum(k, 0) ** 2, 0, 1)); flat = lambda i, n, a, s: (0.3 + 0.4 * i / n, 0.1 + 0.8 * a / s)
    ring(m, "metal", 1.0 + k * 0.95, cap * 1.42, cap * 1.0, bow, uv=flat)
    c = np.array([-0.8, -0.78, 0.78, 0.8]) + G + 1.15; cr = np.array([0, 1, 1, 0])
    ring(m, "collar", c, cr * w * 1.09 + cr * 0.05, cr * (thick + 0.16), bow, uv=flat)
    guard(m, style, bow)
    flat2 = lambda i, n, a, s: (0.5 + 0.3 * math.sin(2 * math.pi * a / s) * (0.4 + i / n), 0.5 + 0.3 * math.cos(2 * math.pi * a / s) * (0.4 + i / n))
    for at in (G - 0.62, G + 0.62):                                               # a gold washer on each side of the guard
        d = np.array([-0.13, -0.12, 0.12, 0.13]) + at; ring(m, "collar", d, np.array([0, 1, 1, 0]) * 1.72 * max(1, w / 1.5), np.array([0, 1, 1, 0]) * 1.25, bow, 28, flat2)
    f = np.array([-0.55, -0.54, -0.2, 0.2, 0.54, 0.55]) + G - 1.0; ring(m, "metal", f, np.array([0, 1.34, 1.42, 1.42, 1.34, 0]), np.array([0, 0.93, 1.0, 1.0, 0.93, 0]), bow, uv=flat)   # the ferrule
    for sd in (1, -1):                                                             # a small charm set under the wrap, off-centre on each side
        c0 = G * (0.52 + 0.1 * sd); k2 = np.linspace(-1, 1, 11); r2 = np.sqrt(np.clip(1 - k2 ** 2, 0, 1)); th = np.linspace(-math.pi / 2, math.pi / 2, 9)
        m.grid("collar", [[place(np.float64(c0 + kk * 1.05), 0.34 * rr * math.sin(t), sd * (0.74 + 0.3 * rr * math.cos(t)), bow) for t in th] for kk, rr in zip(k2, r2)], [[(0.35 + 0.03 * i, 0.4 + 0.02 * j) for j in range(9)] for i in range(11)], flip=sd > 0)
    ring(m, "wrap", g, GRIP * 1.03 * bulge, 0.88 * bulge, bow)
    mats = {"steel": 1, "grip": None, "metal": None, "guard": None, "collar": None, "wrap": 2, "temper": 2, "carving": None}
    if parts:                                                                      # one file per part, for the game to combine
        for part, inside in parts.items():
            one = Mesh(); one.v, one.t, one.n = m.v, m.t, m.n; one.f = {k: m.f[k] for k in inside}; one.trim().save(folder, part, {k: None for k in inside})
        return
    m.save(folder, name, {k: t for k, t in mats.items() if k in m.f})

def write(path, rgb, a=None):
    a = np.ones(rgb.shape[:2]) if a is None else a
    cv2.imwrite(path, cv2.cvtColor((np.clip(np.dstack([rgb, a]), 0, 1) * 255 + 0.5).astype(np.uint8), cv2.COLOR_RGBA2BGRA))
SHEET = (2048, 256)                                                               # one blade's side, along and across
def blade_space(W=SHEET[0], H=SHEET[1], ss=2):
    x, y = np.meshgrid((np.arange(W * ss) + 0.5) / (W * ss), (np.arange(H * ss) + 0.5) / (H * ss)); return x * (L - G), y * 2 - 1, lambda i: cv2.resize(i.astype(np.float32), (W, H), interpolation=cv2.INTER_AREA)
def polish(n, q, seed=4):
    """What a stone leaves on steel: hairlines along the blade, and a slow drift of brightness."""
    r = np.random.default_rng(seed); h = cv2.GaussianBlur(r.normal(0, 1, n.shape).astype(np.float32), (0, 0), sigmaX=60, sigmaY=0.9); return 1 + 0.022 * h / h.std() + 0.03 * np.sin(n * 0.9 + 1.4 * q)
def steel_tex(path, back, ridge, flat, edge):
    n, q, down = blade_space(); r = np.random.default_rng(3)
    c = mix(np.broadcast_to(col(*back), n.shape + (3,)), col(*[(b + 2 * f) / 3 for b, f in zip(back, flat)]), smooth(-1, -0.55, q))
    c = mix(c, col(*flat), smooth(-0.52, -0.46, q)); c = mix(c, col(*ridge), np.exp(-((q + 0.48) / 0.05) ** 2)); c = mix(c, col(*edge), smooth(0.4, 0.95, q))
    grain = cv2.GaussianBlur(r.normal(0, 1, n.shape).astype(np.float32), (0, 0), 28, sigmaY=2.4); grain /= grain.std()                   # folded steel
    write(path, down(c * ((1 + 0.03 * grain * (q < 0.5)) * polish(n, q))[..., None]))
def temper_tex(path, element):
    n, q, down = blade_space(); h = wave(element, n)
    band = smooth(h - 0.12, h + 0.04, q) * (1 - 0.6 * smooth(0.82, 1, q)); mist = 0.35 * smooth(h - 0.5, h, q) * (1 - band)
    r = np.random.default_rng(9); dust = cv2.GaussianBlur((r.random(n.shape) > 0.988).astype(np.float32), (0, 0), 1.5) * 9; near = np.exp(-((q - h + 0.06) / 0.17) ** 2)      # bright crystals along the line
    legs = np.clip(cv2.GaussianBlur(r.normal(0, 1, n.shape).astype(np.float32), (0, 0), sigmaX=5, sigmaY=14) * 9, 0, 1) * np.exp(-((q - h - 0.12) / 0.16) ** 2) * 0.35
    write(path, down(np.repeat((0.84 + 0.16 * np.exp(-((q - h - 0.05) / 0.07) ** 2) + 0.3 * np.clip(dust * near, 0, 1))[..., None], 3, 2)), down(np.clip(np.maximum(band - legs, mist) + np.clip(dust, 0, 1) * near * 0.7, 0, 1)))
def wrap_tex(path, color=None, W=512, H=512, ss=2):
    x, y = np.meshgrid((np.arange(W * ss) + 0.5) / (W * ss) * (G - 1.25) * 0.62, (np.arange(H * ss) + 0.5) / (H * ss) * 3.2)
    a, b = (x + y) % 1.6, (x - y) % 1.6; ma, mb = np.abs(a - 0.8), np.abs(b - 0.8); on = lambda t: np.clip((0.56 - t) / 0.03, 0, 1)
    first = ((x / 1.6) % 1) < 0.5; t = np.where(first & (ma < 0.56) | (mb >= 0.56), ma, mb)
    weave = 0.94 + 0.06 * np.sin((np.where(t == ma, x - y, x + y)) * 60)
    c = np.repeat(((1 - 0.4 * np.clip(t / 0.56, 0, 1) ** 2.2) * weave)[..., None], 3, 2)
    if color: c = c * col(*color)
    d = lambda i: cv2.resize(i.astype(np.float32), (W, H), interpolation=cv2.INTER_AREA); write(path, d(c), d(np.maximum(on(ma), on(mb))))
def metal_tex(path, light, dark, S=512):
    k = (np.arange(S) + 0.5) / S * 2 - 1; x, y = np.meshgrid(k, k); r = np.hypot(x, y); a = np.arctan2(y, x)
    c = mix(np.broadcast_to(col(*light), (S, S, 3)), col(*dark), 0.5 + 0.32 * np.sin(a * 2 + 0.6) + 0.1 * np.sin(r * 90))        # turned metal
    c = c * (1 - 0.35 * np.exp(-((r - 0.66) / 0.05) ** 2))[..., None]; c = mix(c, col(*light), 0.7 * np.exp(-((r - 0.8) / 0.07) ** 2)); f = cv2.GaussianBlur(np.random.default_rng(8).normal(0, 1, (S, S)).astype(np.float32), (0, 0), sigmaX=7, sigmaY=0.8); write(path, c * (1 + 0.03 * f / f.std())[..., None])
def guard_tex(path, style, light, dark, S=1024):
    """Turned metal with a pattern cut into it. The cut has a dark side and a bright side, so it reads as depth."""
    metal_tex(path, light, dark, S); img = cv2.cvtColor(cv2.imread(path, -1), cv2.COLOR_BGRA2RGBA).astype(np.float32) / 255
    k = (np.arange(S) + 0.5) / S * 2 - 1; x, y = np.meshgrid(k, k); r = np.hypot(x, y); a = np.arctan2(x, y); field = lambda d, w: np.clip(1 - np.abs(d) / w, 0, 1)
    cut = {"disc": field(r - 0.52, 0.02), "blank": 0 * r, "snow": np.maximum(np.maximum(field(np.sin(3 * a), 0.07), field(r - 0.36 - 0.34 * np.abs(np.sin(3 * a)), 0.03)), field(r - 0.6 - 0.2 * np.abs(np.sin(3 * a)), 0.026)), "sakura": np.maximum(field(r - 0.34 - 0.34 * np.abs(np.cos(2.5 * a)) ** 0.6, 0.03), field(np.sin(2.5 * a), 0.035) * (r < 0.62)), "sun": np.maximum(np.maximum(field(r - 0.34, 0.03), field(np.sin(8 * a), 0.16) * (r > 0.40) * (r < 0.40 + 0.26 * np.abs(np.cos(4 * a)) ** 0.7)), field(r - 0.70, 0.018)), "mirror": np.maximum(np.maximum(field(np.hypot(x - 0.12, y) - 0.46, 0.022), field(np.hypot(x + 0.12, y) - 0.46, 0.022)), np.maximum(field(np.abs(y) - 0.62, 0.02), field(r - 0.20, 0.018))), "hours": np.maximum(np.maximum(field(np.sin(5 * a), 0.07) * (r > 0.52), field(r - 0.52, 0.02)), field(np.abs(x) - (0.04 + 0.62 * np.abs(y)), 0.05) * (np.abs(y) < 0.42)), "zangetsu": np.maximum(field(r - 0.5, 0.018), field(np.sin(4 * a), 0.12) * (r > 0.5)),
           "fang": field(np.sin(3 * a + 9 * r), 0.16), "bloom": np.maximum(field(r - 0.36 - 0.2 * np.abs(np.cos(3 * a)), 0.03), field(np.sin(3 * a), 0.05)),
           "step": field(np.sin(16 * y + 2.2 * np.sin(3 * x)), 0.2), "ward": np.maximum(field(((x + y) * 3.2) % 1 - 0.5, 0.09), field(((x - y) * 3.2) % 1 - 0.5, 0.09))}[style] * (r > 0.3) * (r < 0.76)
    cut = cv2.GaussianBlur(cut.astype(np.float32), (0, 0), 1.6 * S / 512); gy, gx = np.gradient(cut); rel = np.clip((gx + gy) * 5 * S / 512, -0.5, 0.5)
    write(path, img[..., :3] * (1 - 0.45 * cut + rel)[..., None])
def skin_tex(path, light, S=256):
    r = np.random.default_rng(5); n = cv2.GaussianBlur(r.normal(0, 1, (S, S)).astype(np.float32), (0, 0), 1.6); n /= n.std(); write(path, col(*light) * (0.92 + 0.07 * n)[..., None])

def outline(icon, R=1024):
    """How deep inside the drawing each point is (in 32-unit space, negative outside), and which way is in."""
    al = icon if isinstance(icon, np.ndarray) else cv2.imread(icon, -1)[..., 3]; al = cv2.GaussianBlur(cv2.resize(al, (R, R), interpolation=cv2.INTER_CUBIC).astype(np.float32), (0, 0), R / 512)
    s = (al > 100).astype(np.uint8); d = (cv2.distanceTransform(s, cv2.DIST_L2, cv2.DIST_MASK_PRECISE) - cv2.distanceTransform(1 - s, cv2.DIST_L2, cv2.DIST_MASK_PRECISE)) * 32 / R; return cv2.GaussianBlur(d, (0, 0), R / 700)
def at(field, x, y): R = field.shape[0]; return cv2.remap(field.astype(np.float32), (x * R / 32 - 0.5).astype(np.float32), (y * R / 32 - 0.5).astype(np.float32), cv2.INTER_LINEAR, borderMode=cv2.BORDER_REPLICATE)
def dome(d, half, reach, lens):
    """The height of the solid, by how deep inside its outline a point is."""
    d = np.clip(d / reach, 0, 1); return half * d * (2 - d) * (0.55 + 0.45 * d) if lens else half * np.sqrt(np.maximum(1 - (1 - d) ** 2, 0))
def puffed(folder, name, icon, half=1.5, reach=3.2, N=88, over=(), lens=False, relief=None):
    """Turns a drawing into a rounded solid whose edge follows the drawing's outline exactly: grid points near the outline are moved onto it, so nothing is stepped.
    {over}: other drawings, with their own half, that this one has to lie on top of. {relief}: small raised and cut detail."""
    sd = outline(icon); R = sd.shape[0]; cell = 32 / N; soft = cv2.GaussianBlur(sd, (0, 0), R / 110); deep = np.where(sd > 0, np.minimum(sd, np.maximum(soft, 0) + sd * 0.0 + np.minimum(sd, 0.5)), 0)      # ridges along the middle are rounded off
    z = dome(deep, half, reach, lens); on = [dome(np.maximum(cv2.GaussianBlur(outline(o), (0, 0), R / 160), 0), h, reach, lens) for o, h in over]
    for h in on: z = np.maximum(z, h + 0.07)
    if relief is not None: z = np.maximum(z + cv2.resize(relief.astype(np.float32), (R, R)) * np.clip(sd / 0.8, 0, 1), 0)
    inn = (sd > 0).astype(np.float32); calm = lambda f, s: cv2.GaussianBlur((f * inn).astype(np.float32), (0, 0), s * R / 32) / np.maximum(cv2.GaussianBlur(inn, (0, 0), s * R / 32), 1e-3)
    gy, gx = np.gradient(cv2.GaussianBlur(sd, (0, 0), R / 400)); fz = z; b = np.clip(sd / (1.6 * cell), 0, 1); z = z * (1 - b) + calm(z, 0.55 * cell) * b; hy, hx = np.gradient(z); hy, hx = calm(hy, 1.3 * cell), calm(hx, 1.3 * cell); hx, hy = hx * R / 32, hy * R / 32
    k = np.linspace(0, 32, N + 1); x, y = np.meshgrid(k, k); s = at(sd, x, y); inside = s > 0.22 * cell; move = ~inside; edge = np.zeros_like(inside)
    keep = inside[:-1, :-1] | inside[1:, :-1] | inside[:-1, 1:] | inside[1:, 1:]; near = np.zeros_like(inside)
    for i, j in ((0, 0), (1, 0), (0, 1), (1, 1)): near[i:i + N, j:j + N] |= keep
    move &= near; X, Y = x.copy(), y.copy()
    for _ in range(6):
        s = at(sd, X, Y); a, b = at(gx, X, Y), at(gy, X, Y); n = np.maximum(np.hypot(a, b), 1e-6); st = np.clip(-s, -cell, cell) * 0.9; X = np.where(move, X + a / n * st, X); Y = np.where(move, Y + b / n * st, Y)
    far = np.hypot(X - x, Y - y); lim = np.minimum(1, 1.5 * cell / np.maximum(far, 1e-6)); X, Y = x + (X - x) * lim, y + (Y - y) * lim
    Z = np.where(move, 0 if not on else at(z, X, Y), at(z, X, Y)); a, b = at(hx, X, Y), at(hy, X, Y); q, r = at(gx, X, Y), at(gy, X, Y); n = np.maximum(np.hypot(q, r), 1e-6)
    N3 = np.stack([-a, b, np.ones_like(a)], -1); rim = np.stack([-q / n, r / n, np.full_like(a, 0.25 if not lens else 0.9)], -1); N3 = np.where((move & (not on))[..., None] if not on else np.zeros_like(move)[..., None], rim, N3)
    N3 /= np.linalg.norm(N3, axis=-1, keepdims=True); uv = np.stack([X / 32, Y / 32], -1); m = Mesh()
    m.grid("skin", np.stack([X, Y, Z], -1), uv, flip=False, keep=keep, normals=N3); m.grid("skin", np.stack([X, Y, -Z], -1), uv, flip=True, keep=keep, normals=N3 * (1, 1, -1)); m.trim().save(folder, name, {"skin": None})

MATERIAL = {"gathered_faces": "bone", "tenth_piece": "glass", "intact_mask": "bone", "mask_shard": "bone", "garganta_key": "bone", "menos_cloth": "cloth", "cloak_of_threads": "cloth", "hell_butterfly": "wing", "soul_candy": "glass", "grain_of_zero": "glass", "reishi_dust": "glass", "remembering_glass": "glass", "hogyoku": "glass", "hogyoku_fragment": "glass", "dawn_thread": "thread"}
def fine(kind, S=512, seed=3):
    """The surface of a thing seen close: about -1 to 1."""
    r = np.random.default_rng(seed); n = lambda sx, sy, k=1.0: (lambda g: g / max(1e-6, np.abs(g).max()) * k)(cv2.GaussianBlur(r.standard_normal((S, S)).astype(np.float32), (0, 0), sigmaX=sx, sigmaY=sy)); y, x = np.mgrid[0:S, 0:S].astype(np.float32)
    if kind == "bone": c = np.abs(n(S / 26, S / 14) + n(S / 60, S / 40, 0.35)); return n(1.2, 5) * 0.45 - np.clip(1 - c / 0.02, 0, 1) * 0.9 + n(S / 9, S / 9) * 0.4      # hairline cracks and pores
    if kind == "cloth": return np.sin(x * 1.57) * np.sin(y * 1.57) * 0.55 + n(3, 26) * 0.5
    if kind == "wing": return n(2.2, 2.2) * 0.6 + np.sin(np.hypot(x - S / 2, y - S / 2) * 0.55) * 0.3
    if kind == "glass": return n(S / 12, S / 12) * 0.35
    if kind == "thread": return np.sin(y * 1.3 + 0.03 * x) * 0.6
    return n(9, 0.8) * 0.55 + n(S / 10, S / 10) * 0.35                                                     # brushed metal
def solid_tex(icon, path, kind="metal", S=512, light=0.3):
    """The drawing without its ink outline, twice as fine: colour from just inside runs out over the sides, with the surface of what it's made of and soft light worked in."""
    img = cv2.imread(icon, -1); img = cv2.resize(img, (S, S), interpolation=cv2.INTER_CUBIC) if len(img) != S else img; solid = (img[..., 3] > 90).astype(np.uint8); D = cv2.distanceTransform(solid, cv2.DIST_L2, 5)
    core = (D > S / 26).astype(np.uint8); keep = core if core.sum() > 0.25 * solid.sum() else (D > S / 80).astype(np.uint8)
    keep = keep if keep.any() else solid                                                  # a line too thin to have an inside
    thin = cv2.dilate(keep, np.ones((3, 3), np.uint8), iterations=S // 22); keep = np.maximum(keep, ((thin == 0) & (D > S / 100)).astype(np.uint8))
    d, lab = cv2.distanceTransformWithLabels(1 - keep, cv2.DIST_L2, 5, labelType=cv2.DIST_LABEL_PIXEL); ys, xs = np.nonzero(keep); at_ = np.zeros((lab.max() + 1, 2), int); at_[lab[ys, xs]] = np.stack([ys, xs], 1)
    c = cv2.GaussianBlur(img[at_[lab][..., 0], at_[lab][..., 1], :3], (0, 0), 2.5).astype(np.float32); c = np.where((d == 0)[..., None], img[..., :3], c) / 255
    h = cv2.GaussianBlur(np.minimum(D, S / 12).astype(np.float32), (0, 0), S / 90) / (S / 12); gy, gx = np.gradient(h); lum = cv2.GaussianBlur(c.mean(-1), (0, 0), 1.6); ly, lx = np.gradient(lum); s = -(gx + gy) * S / 60
    v = 1 + light * np.clip(s, -0.7, 0.8) + 0.075 * fine(kind, S) + np.clip((lx + ly) * 0.9, -0.12, 0.12); c = c * v[..., None] + (np.clip(s - 0.35, 0, 1) ** 2 * (0.35 if kind in ("metal", "glass") else 0.12))[..., None]
    cv2.imwrite(path, np.dstack([np.clip(c, 0, 1) * 255 + 0.5, np.full((S, S), 255.0)]).astype(np.uint8))
# ---- what makes each blade its own: 6 steels, 4 layouts of 8 engravings, 8 guards, 6 grips
GRAINS, CARVINGS, CUTS, WEAVES = 6, 4, 8, 6
def noise(x, y, seed):
    """Smooth random hills, the same every time."""
    r = np.random.default_rng(seed); out = 0
    for k in range(9): a = r.random() * 2 * math.pi; f = 0.5 + 1.1 * r.random(); out = out + np.sin((x * math.cos(a) + y * math.sin(a)) * f + r.random() * 7)
    return out / 3
def grain(kind, n, q):
    """The pattern in the steel, about -1 to 1."""
    w = noise(n * 0.9, q * 1.6, 40 + kind)
    if kind == 0: return np.sin(q * 26 + w * 2.4 + np.sin(n * 0.5) * 1.5)                                 # long straight layers
    if kind == 1: return np.sin((noise(n * 1.3, q * 2.4, 51) + 0.6 * w) * 8)                               # swirls, like oil on water
    if kind == 2: return np.sin(n * 4.6 + np.sin(q * 3.4) * 1.9 + w * 0.6)                                 # ripples across the blade
    if kind == 3: c = (n % 5.4) - 2.7; return np.sin(np.hypot(c * 1.5, q * 2.3 + 0.4) * 9 + w)             # rings, one after another
    if kind == 4: k = np.floor(q * 3.2); x = (n * 1.7 + 0.5 * (k % 2)) % 1 - 0.5; return 1 - 2.6 * np.abs(np.hypot(x * 1.25, (q * 3.2) % 1 - 0.1) - 0.56)      # scales
    return np.sin(n * 3.1 + q * 5.2 + w) * np.sin(n * 3.1 - q * 5.2 - w)                                   # woven diamonds
def grain_tex(path, kind):
    n, q, down = blade_space(); flat = (170,176,190)
    c = mix(np.broadcast_to(col(108,114,128), n.shape + (3,)), col(*[(108+2*f)/3 for f in flat]), smooth(-1, -0.55, q)); c = mix(c, col(*flat), smooth(-0.52, -0.46, q))
    c = mix(c, col(224,229,240), np.exp(-((q + 0.48) / 0.05) ** 2)); g = np.clip(grain(kind, n, q), -1, 1)
    c = c * (1 + 0.17 * g * (1 - smooth(0.45, 0.75, q)))[..., None]; write(path, down(mix(c, col(252,253,255), smooth(0.5, 0.96, q)) * polish(n, q, kind)[..., None]))

def glyph(d, element, r):
    """One engraved sign, drawn around 0,0 at size r. The blade's point is towards +x and its edge towards +y."""
    c = d.c; c.save(); c.scale(r, r); lw = 0.17
    P = lambda s, w=lw: d.path(s).pen((255,255,255), w)
    if element == "flame": P("M -0.9 0.5 C -0.5 0.9 0.3 0.8 0.5 0.3 C 0.6 -0.1 0.2 -0.3 0.5 -0.8 C -0.1 -0.6 -0.2 -0.2 -0.1 0.1 C -0.3 0 -0.4 -0.2 -0.3 -0.5 C -0.8 -0.2 -1 0.1 -0.9 0.5"); P("M -0.4 0.5 C -0.2 0.6 0.1 0.5 0.1 0.25", 0.12)
    elif element == "ice":
        for i in range(6): c.save(); c.rotate(i * math.pi / 3); P("M 0 0 L 0.95 0", 0.13); P("M 0.45 -0.27 L 0.65 0 L 0.45 0.27", 0.1); P("M 0.72 -0.17 L 0.86 0 L 0.72 0.17", 0.08); c.restore()
    elif element == "storm": d.path("M -1 0.25 L -0.2 -0.75 L -0.1 -0.12 L 1 -0.3 L 0.15 0.78 L 0.05 0.12 Z").fill((255,255,255), (255,255,255))
    elif element == "wind": P("M -1 0.35 C -0.3 0.55 0.6 0.5 0.75 0 C 0.8 -0.45 0.15 -0.6 0.05 -0.15 C 0.05 0.1 0.35 0.15 0.4 -0.05"); P("M -0.9 -0.15 C -0.6 0 -0.3 0.02 -0.05 -0.05", 0.12); P("M -0.7 0.75 C -0.2 0.9 0.4 0.88 0.8 0.6", 0.12)
    elif element == "shadow":
        P("M -1 0.1 C -0.3 0.05 0.4 -0.05 1 -0.25", 0.1)                                                 # a feather
        d.path("M -0.6 0.06 C -0.3 -0.65 0.5 -0.7 1 -0.25 C 0.5 0.45 -0.1 0.6 -0.6 0.06 Z").pen((255,255,255), 0.12)
        for x in (-0.3, 0, 0.3, 0.58): P(f"M {x} {0.02-0.12*x} L {x+0.2} {-0.36-0.03*x}", 0.07); P(f"M {x} {0.02-0.12*x} L {x+0.22} {0.3-0.35*x}", 0.07)
    elif element == "moon": d.path("M 0.35 -0.8 C -0.5 -0.9 -1 -0.3 -0.85 0.25 C -0.7 0.85 0 1 0.5 0.65 C -0.05 0.65 -0.4 0.3 -0.4 -0.1 C -0.4 -0.45 -0.1 -0.75 0.35 -0.8 Z").fill((255,255,255), (255,255,255)); d.path("M 0.5 -0.42 L 0.6 -0.13 L 0.9 -0.05 L 0.6 0.05 L 0.5 0.34 L 0.4 0.05 L 0.1 -0.05 L 0.4 -0.13 Z").fill((255,255,255), (255,255,255))
    elif element == "blood":
        for a in (-1.15, -0.55, 0, 0.55, 1.15): c.save(); c.rotate(a); P("M -0.55 0 C 0 -0.12 0.5 -0.2 0.85 0.12 C 0.95 0.28 0.8 0.36 0.7 0.26", 0.11); c.restore()      # a far-shore lily
        P("M -0.95 0 L -0.5 0", 0.14)
    elif element == "stone": P("M -1 0.55 L -0.45 -0.45 L -0.1 0.1 L 0.3 -0.75 L 1 0.55 Z", 0.14); P("M -0.62 -0.12 L -0.45 0.08 L -0.3 -0.1", 0.09); P("M 0.12 -0.36 L 0.32 -0.12 L 0.5 -0.36", 0.09)
    elif element == "blossom":
        for i in range(5): c.save(); c.rotate(i * math.pi * 0.4); d.path("M 0.12 0 C 0.35 -0.5 0.8 -0.42 0.98 -0.16 L 0.84 0 L 0.98 0.16 C 0.8 0.42 0.35 0.5 0.12 0 Z").pen((255,255,255), 0.12); P("M 0.2 0 L 0.5 0", 0.07); c.restore()
        d.circle(0, 0, 0.13).fill((255,255,255), (255,255,255))
    elif element == "sunfire":
        d.path("M -0.9 0.5 C -0.7 -0.1 -0.5 0.2 -0.35 -0.45 C -0.1 0.05 0.05 -0.2 0.15 -0.8 C 0.4 -0.1 0.6 0 0.9 -0.35 C 0.85 0.3 0.6 0.55 0 0.6 C -0.4 0.62 -0.7 0.6 -0.9 0.5 Z").pen((255,255,255), 0.11); P("M -0.3 0.42 C -0.1 0.1 0.1 0.2 0.2 -0.2 C 0.35 0.1 0.4 0.3 0.3 0.42", 0.08)
    elif element == "mirror":
        P("M 0 -0.85 L 0.5 0 L 0 0.85 L -0.5 0 Z", 0.1); P("M 0.28 -0.85 L 0.78 0 L 0.28 0.85", 0.07); P("M -0.28 -0.85 L -0.78 0 L -0.28 0.85", 0.07); P("M -0.2 0.05 L 0.18 -0.36", 0.07)
    elif element == "antler":
        P("M -0.95 0.1 C -0.4 0.3 0.3 0.2 1 -0.35", 0.13); P("M -0.45 0.2 L -0.15 -0.5", 0.1); P("M 0.05 0.2 L 0.4 0.75", 0.1); P("M 0.35 0.05 L 0.55 -0.65", 0.08)
    elif element == "answer":                                                                           # an open ring with something resting in it
        P("M 0.62 -0.62 C 0.2 -1.02 -0.55 -0.9 -0.82 -0.3 C -1.05 0.35 -0.6 0.95 0.05 0.95 C 0.55 0.93 0.92 0.55 0.93 0.05", 0.12); P("M -0.35 0.12 C -0.2 0.42 0.25 0.42 0.42 0.1", 0.11); d.circle(0.05, -0.14, 0.17).fill((255,255,255), (255,255,255)); P("M 0.78 -0.34 L 1.02 -0.56", 0.09)
    elif element == "tally":
        for x in (-0.66, -0.26, 0.14, 0.54): P(f"M {x} -0.72 L {x+0.05} 0.72", 0.12)
        P("M -0.98 0.5 L 0.92 -0.5", 0.13)
    elif element == "zangetsu":
        for k in (-0.5, 0, 0.5): d.path(f"M -1 {k*0.8+0.3} C -0.2 {k*0.8-0.35} 0.5 {k*0.8-0.4} 1.05 {k*0.6-0.1} C 0.5 {k*0.8-0.16} -0.2 {k*0.8-0.05} -1 {k*0.8+0.3} Z").fill((255,255,255), (255,255,255))
    c.restore()
def carving_mask(element, how, W=SHEET[0], H=SHEET[1], wide=1.15):
    d = Draw(W * 2, H * 2, 1); c = d.c; c.scale(W * 2 / (L - G), H / wide); c.translate(0, wide)                # units along and across the blade
    def put(x, y, r, turn=0): c.save(); c.translate(x, y * wide); c.rotate(turn); glyph(d, element, r * wide); c.restore()
    line = lambda s, w: d.path(s).pen((255,255,255), w)
    if element == "zangetsu":
        put(4.6, 0.02, 0.46); put(7.9, 0, 0.36); put(10.5, -0.02, 0.27); line(f"M 12.2 {-0.06*wide} L 21.5 {-0.12*wide}", 0.12)
    elif how == 0:                                                                                        # a marching row
        for i in range(8): put(3.4 + i * 2.15, 0.02, 0.4)
        for i in range(7): d.circle(4.48 + i * 2.15, 0.02 * wide, 0.1).fill((255,255,255), (255,255,255))
    elif how == 1:                                                                                        # large at the guard, fading to nothing
        x = 3.6
        for i in range(8): r = 0.44 * 0.9 ** i; put(x, 0.03, r); x += r * 3.1 + 0.25
        line(f"M {x-0.3} {0.02*wide} L 21 {-0.04*wide}", 0.07)
    elif how == 2:                                                                                        # a pair of grooves with a panel at the guard
        for y in (-0.4, 0.46): line(f"M 2.6 {y*wide} L 9.2 {y*wide}", 0.08)
        for i in range(3): put(3.7 + i * 2.25, 0.03, 0.35)
        line(f"M 9.2 {-0.4*wide} C 9.9 {-0.4*wide} 9.9 {-0.18*wide} 10.6 {-0.18*wide} L 20.6 {-0.2*wide}", 0.12); line(f"M 9.2 {0.46*wide} C 9.9 {0.46*wide} 9.9 {0.12*wide} 10.6 {0.12*wide} L 18 {0.08*wide}", 0.08)
        put(19.5, 0.1, 0.24)
    else:                                                                                                 # a winding stem with signs on either side
        s = f"M 2.4 {0.04*wide}" + "".join(f" C {2.4+i*2.9+1} {(0.04+(-0.58 if i%2 else 0.56))*wide} {2.4+i*2.9+1.9} {(0.04+(-0.58 if i%2 else 0.56))*wide} {2.4+(i+1)*2.9} {0.04*wide}" for i in range(6)); line(s, 0.09)
        for i in range(6): put(2.4 + i * 2.9 + 1.45, (0.2 if i % 2 else -0.14), 0.27, 0)
    a = d.rgba()[..., 3]; return cv2.resize(a, (W, H), interpolation=cv2.INTER_AREA)
def carve(mask):
    """Cut into the steel: dark on the near wall, bright on the far lip, colour laid in between."""
    k = mask.shape[1] / 1024; m = np.clip(mask * 1.15, 0, 1); soft = cv2.GaussianBlur(m, (0, 0), 1.7 * k); gy, _ = np.gradient(soft); gy = gy * k; lip = np.clip(cv2.GaussianBlur(cv2.dilate(m, np.ones((int(2 * k) + 1, int(4 * k) + 1))), (0, 0), 1.0 * k) - m, 0, 1)
    v = np.clip(0.86 - gy * 3.2, 0.12, 1.0); v = v * m + (1 - m) * np.where(gy > 0, 0.1, 1.0)
    return np.repeat(v[..., None], 3, 2), np.clip(m * 0.96 + lip * 0.8, 0, 1)
def cut_field(kind, x, y, r, a):
    f = lambda d, w: np.clip(1 - np.abs(d) / w, 0, 1)
    return [lambda: field_old("fang", x, y, r, a), lambda: field_old("bloom", x, y, r, a), lambda: field_old("step", x, y, r, a), lambda: field_old("ward", x, y, r, a),
            lambda: np.maximum(f(np.sin(8 * a), 0.14), f(r - 0.53, 0.025)),                               # rays through a ring
            lambda: f(np.hypot((r * 6 + 0.0) % 1 - 0.1, ((a / (2 * math.pi) * 18 + 0.5 * np.floor(r * 6)) % 1 - 0.5) * 1.6) - 0.52, 0.12),      # scales
            lambda: f(r - 0.53 - 0.13 * np.sin(6 * a), 0.03) + f(r - 0.53 + 0.13 * np.sin(6 * a), 0.03),      # two rings twisted together
            lambda: f(np.abs(np.sin(2.5 * a)) * 0.62 - (r - 0.3) * 1.35, 0.07)][kind]()                    # five-pointed star
def field_old(style, x, y, r, a):
    f = lambda d, w: np.clip(1 - np.abs(d) / w, 0, 1)
    return {"fang": f(np.sin(3 * a + 9 * r), 0.16), "bloom": np.maximum(f(r - 0.36 - 0.2 * np.abs(np.cos(3 * a)), 0.03), f(np.sin(3 * a), 0.05)), "step": f(np.sin(16 * y + 2.2 * np.sin(3 * x)), 0.2),
            "ward": np.maximum(f(((x + y) * 3.2) % 1 - 0.5, 0.09), f(((x - y) * 3.2) % 1 - 0.5, 0.09))}[style]
def cut_tex(path, kind, S=512):
    k = (np.arange(S * 2) + 0.5) / S - 1; x, y = np.meshgrid(k, k); r = np.hypot(x, y); a = np.arctan2(x, y)
    c = 0.9 - 0.2 * np.sin(np.arctan2(y, x) * 2 + 0.6); c = c * (1 - 0.35 * np.exp(-((r - 0.66 - 0.12) / 0.04) ** 2)) + 0.12 * np.exp(-((r - 0.88) / 0.06) ** 2)
    m = np.clip(cut_field(kind, x, y, r, a), 0, 1) * (r > 0.3) * (r < 0.76); m = cv2.GaussianBlur(m.astype(np.float32), (0, 0), 1.6 * S / 256); gy, gx = np.gradient(m); v = np.clip(c * (1 - 0.62 * m) + np.clip((gx + gy) * 4 * S / 256, -0.4, 0.4), 0, 1)
    write(path, cv2.resize(np.repeat(v[..., None], 3, 2).astype(np.float32), (S, S), interpolation=cv2.INTER_AREA))
def weave(kind, x, y):
    """Grip cloth at x along and y around (0 to 3.2): where it covers, and its shading."""
    a, b = (x + y) % 1.6, (x - y) % 1.6; ma, mb = np.abs(a - 0.8), np.abs(b - 0.8); on = lambda t, w=0.56, e=0.03: np.clip((w - t) / e, 0, 1); hump = lambda t, w=0.56: 1 - 0.45 * np.clip(t / w, 0, 1) ** 2.2
    first = ((x / 1.6) % 1) < 0.5
    def cross(w): t = np.where(first & (ma < w) | (mb >= w), ma, mb); return np.maximum(on(ma, w), on(mb, w)), hump(t, w)
    if kind == 0: return cross(0.56)                                                                      # wide diamonds
    if kind == 1:                                                                                         # small tight diamonds
        a2, b2 = np.abs((x * 2 + y) % 1.6 - 0.8), np.abs((x * 2 - y) % 1.6 - 0.8); t = np.where(((x / 0.8) % 1 < 0.5) & (a2 < 0.6) | (b2 >= 0.6), a2, b2); return np.maximum(on(a2, 0.6), on(b2, 0.6)), hump(t, 0.6)
    if kind == 2: t = np.abs((x * 1.5 + y * 0.5) % 0.8 - 0.4); return on(t, 0.36), hump(t, 0.36)          # one cord wound round and round
    if kind == 3: m, sh = cross(0.6); t = np.where(first & (ma < 0.6) | (mb >= 0.6), ma, mb); return m, sh * (1 - 0.5 * np.exp(-(t / 0.05) ** 2))      # paired bands
    if kind == 4:                                                                                         # rings of cord, crossed at every third
        t = np.abs((x * 2.4) % 0.8 - 0.4); m, sh = on(t, 0.37), hump(t, 0.37); k = ((x / 2.4) % 1) < 0.42; mc, sc = cross(0.5); return np.where(k, mc, m), np.where(k, sc, sh)
    p, q = (x * 1.9) % 0.8 - 0.4, y % 0.8 - 0.4; odd = (np.floor(x * 1.9 / 0.8) + np.floor(y / 0.8)) % 2 < 1; t = np.where(odd, np.abs(p), np.abs(q)); return np.clip((0.4 - t) / 0.012, 0, 1), hump(t, 0.4) * (0.94 + 0.06 * odd)      # basket weave
def weave_tex(path, kind, W=512, H=512, ss=2):
    x, y = np.meshgrid((np.arange(W * ss) + 0.5) / (W * ss) * (G - 1.25) * 0.62, (np.arange(H * ss) + 0.5) / (H * ss) * 3.2); m, v = weave(kind, x, y); v = v * (0.95 + 0.05 * np.sin((x + y) * 60))
    d = lambda i: cv2.resize(i.astype(np.float32), (W, H), interpolation=cv2.INTER_AREA); write(path, d(np.repeat(v[..., None], 3, 2)), d(m))

def icons(out):
    """The same parts drawn flat, for the inventory."""
    u, s = art.grid(3.0); wd = width_at(u, 1.15); q = s / wd; n = u - G
    small = lambda i: i
    keep = lambda name, i: art.save(os.path.join(out, f"icon_{name}.png"), small(i))
    base, geo = art.blade()
    for k in range(GRAINS): g = art.down(np.repeat((1 + 0.2 * np.clip(grain(k, n, q), -1, 1) * (1 - smooth(0.45, 0.75, q)))[..., None], 3, 2), np.ones(u.shape)); keep(f"steel_{k}", art.rim(np.dstack([np.clip(base[..., :3] * g[..., :3], 0, 1), base[..., 3:]])))
    for e in art.ELEMENTS: keep("temper_" + e, art.temper(e, geo, False))
    fit = art.inside(np.maximum(s - geo[3], np.maximum(-wd - s, G + 1.9 - u)))
    for e in art.ELEMENTS:
        for k in range(CARVINGS):
            rgb, al = carve(carving_mask(e, k)); mx, my = (n / (L - G) * SHEET[0]).astype(np.float32), ((q + 1) / 2 * SHEET[1]).astype(np.float32)
            keep(f"carving_{e}_{k}", art.down(cv2.remap(rgb.astype(np.float32), mx, my, cv2.INTER_LINEAR), cv2.remap(al.astype(np.float32), mx, my, cv2.INTER_LINEAR) * fit))
    grip = art.inside(np.maximum(np.abs(s) - GRIP, np.maximum(1.2 - u, u - G + 0.5))); cyl = 1 - 0.5 * (s / GRIP) ** 2; keep("grip", art.rim(art.down(np.broadcast_to(col(236,230,214), u.shape + (3,)) * np.clip(cyl, 0, 1)[..., None], grip)))
    turn = np.arcsin(np.clip(s / GRIP, -1, 1)) / (2 * math.pi) * 3.2
    for k in range(WEAVES): m, v = weave(k, (u - 0.9) * 0.62, turn + 1.6); keep(f"wrap_{k}", art.down(np.repeat(np.clip(v * cyl, 0, 1)[..., None], 3, 2), m * grip))
    for g in art.STYLES: keep("metal_" + g, art.rim(art.hilt(g, metal=((250,250,250),(130,130,134)), collar=((240,240,240),(120,120,124)), bare=True)))
ITEMS = {"gathered_faces": 2.2, "tenth_piece": 4.6, "hogyoku": 13.0, "hogyoku_fragment": 2.6, "unwritten_name": 1.2, "dawn_thread": 2.2, "remembering_glass": 1.3, "cloak_of_threads": 1.4, "garganta_key": 1.3, "hell_butterfly": 0.7, "soul_phone": 1.5, "squad_badge": 1.5, "rift_splinter": 1.8, "hollow_bait": 2.6, "sky_pin": 1.4, "mask_shard": 1.1, "reishi_dust": 1.6, "menos_cloth": 1.9, "intact_mask": 1.8, "hourglass_steel": 2.0, "grain_of_zero": 2.4, "watch_silver": 2.2, "fetter_iron": 1.7, "plumb_line": 1.3, "deadweight": 1.7, "sleepless": 0.9, "sleepless_drawn_0": 0.9, "sleepless_drawn_1": 0.9, "soul_candy": 2.6, "shihakusho_robe": 1.4, "shihakusho_hakama": 1.2, "shihakusho_sandals": 1.0, "captains_haori": 1.4}
def build(root):
    t = os.path.join(root, "textures/item/mesh/"); f = os.path.join(root, "models/item/mesh/"); os.makedirs(t, exist_ok=True); os.makedirs(f, exist_ok=True)
    for i, g in enumerate(art.STYLES):
        blade = {} if i else {"part_steel": ["steel"], "part_temper": ["temper"], "part_carving": ["carving"], "part_grip": ["grip"], "part_wrap": ["wrap"], "part_fittings": ["metal", "collar"]}
        sword(f, None, g, {**blade, "part_guard_" + g: ["guard"]}, carved=True)
    sword(f, "katana_blank", "disc", tempered=False); sword(f, "zangetsu", "disc", None, 2.15, 1.9, 0.6, carved=True)
    steel_tex(t + "steel_blank.png", (74,78,88), (170,174,184), (130,135,146), (208,212,220)); steel_tex(t + "steel_asauchi.png", (170,178,198), (255,255,255), (222,228,240), (255,255,255)); steel_tex(t + "steel_zangetsu.png", (22,24,34), (126,136,160), (54,59,77), (228,240,253))
    for k in range(GRAINS): grain_tex(t + f"grain_{k}.png", k)
    for e in art.ELEMENTS:
        for k in range(CARVINGS): write(t + f"carving_{e}_{k}.png", *carve(carving_mask(e, k)))
    rgb, al = carve(carving_mask("zangetsu", 0, wide=2.15)); write(t + "carving_zangetsu.png", rgb * col(120,206,255), al)
    for k in range(CUTS): cut_tex(t + f"cut_{k}.png", k)
    for k in range(WEAVES): weave_tex(t + f"weave_{k}.png", k)
    metal_tex(t + "fitting.png", (255,255,255), (150,150,154)); icons(t)
    for e in art.ELEMENTS + ["line"]: temper_tex(t + f"temper_{e}.png", e)
    wrap_tex(t + "wrap_blank.png", (164,150,130)); wrap_tex(t + "wrap_zangetsu.png", (62,64,80))
    metal_tex(t + "metal_dark.png", (136,142,156), (58,62,74))
    guard_tex(t + "guard_blank.png", "blank", (136,142,156), (58,62,74)); guard_tex(t + "guard_zangetsu.png", "zangetsu", (128,136,154), (46,50,64))
    guard_tex(t + "guard_asauchi.png", "disc", (252,253,255), (170,176,190))
    sword(f, "senbonzakura", "bloom", None, 1.02, 3.3, 0.34, carved=True); sword(f, "hyorinmaru", "ward", None, 1.28, 2.6, 0.4, carved=True)
    steel_tex(t + "steel_senbonzakura.png", (214,150,176), (255,250,252), (246,216,228), (255,255,255)); steel_tex(t + "steel_hyorinmaru.png", (92,140,188), (240,252,255), (188,222,242), (255,255,255))
    for n, e, how, tint, wide in (("senbonzakura", "blossom", 3, (226,92,142), 1.02), ("hyorinmaru", "ice", 1, (56,132,206), 1.28)): rgb, al = carve(carving_mask(e, how, wide=wide)); write(t + f"carving_{n}.png", rgb * col(*tint), al)
    guard_tex(t + "guard_senbonzakura.png", "sakura", (250,226,190), (186,132,98)); guard_tex(t + "guard_hyorinmaru.png", "snow", (226,240,250), (104,140,176)); metal_tex(t + "metal_rose.png", (252,226,196), (176,120,92)); metal_tex(t + "metal_frost.png", (232,244,252), (96,132,170))
    wrap_tex(t + "wrap_senbonzakura.png", (150,110,168)); wrap_tex(t + "wrap_hyorinmaru.png", (150,196,226))
    sword(f, "ryujin_jakka", "fang", None, 1.36, 2.2, 0.42, carved=True); sword(f, "kyoka_suigetsu", "step", None, 1.08, 3.7, 0.34, carved=True)
    steel_tex(t + "steel_ryujin_jakka.png", (38,24,22), (150,112,96), (84,60,54), (255,196,128)); steel_tex(t + "steel_kyoka_suigetsu.png", (122,112,158), (250,248,255), (208,200,232), (255,255,255))
    for n, e, how, tint, wide in (("ryujin_jakka", "sunfire", 0, (255,138,40), 1.36), ("kyoka_suigetsu", "mirror", 3, (128,84,196), 1.08)): rgb, al = carve(carving_mask(e, how, wide=wide)); write(t + f"carving_{n}.png", rgb * col(*tint), al)
    guard_tex(t + "guard_ryujin_jakka.png", "sun", (226,150,84), (112,52,26)); guard_tex(t + "guard_kyoka_suigetsu.png", "mirror", (236,232,248), (120,108,152)); metal_tex(t + "metal_ember.png", (232,156,88), (116,54,28)); metal_tex(t + "metal_mirror.png", (240,236,250), (124,112,158)); wrap_tex(t + "wrap_ryujin_jakka.png", (120,30,24)); wrap_tex(t + "wrap_kyoka_suigetsu.png", (92,70,132))
    sword(f, "shirotsuno_blade", "bloom", None, 1.1, 4.0, 0.36, carved=True); steel_tex(t + "steel_shirotsuno_blade.png", (150,140,132), (255,250,240), (224,216,202), (255,255,255)); rgb, al = carve(carving_mask("antler", 2, wide=1.1)); write(t + "carving_shirotsuno_blade.png", rgb * col(200,44,40), al)
    guard_tex(t + "guard_shirotsuno_blade.png", "snow", (236,228,208), (150,134,108)); metal_tex(t + "metal_bone.png", (240,232,214), (142,126,104)); wrap_tex(t + "wrap_shirotsuno_blade.png", (150,40,46))
    sword(f, "kazoe_blade", "step", None, 1.16, 2.9, 0.36, carved=True); steel_tex(t + "steel_kazoe_blade.png", (30,74,82), (206,232,230), (86,138,142), (255,240,204)); rgb, al = carve(carving_mask("tally", 0, wide=1.16)); write(t + "carving_kazoe_blade.png", rgb * col(255,206,112), al)
    sword(f, "kotae", "bloom", None, 1.2, 3.1, 0.36, carved=True); steel_tex(t + "steel_kotae.png", (206,168,96), (255,254,248), (246,238,222), (255,255,255)); rgb, al = carve(carving_mask("answer", 1, wide=1.2)); write(t + "carving_kotae.png", rgb * col(70,104,206), al)
    guard_tex(t + "guard_kotae.png", "bloom", (255,232,164), (178,122,46)); metal_tex(t + "metal_dawn.png", (255,232,164), (178,122,46)); wrap_tex(t + "wrap_kotae.png", (58,84,170))
    guard_tex(t + "guard_kazoe_blade.png", "hours", (246,210,134), (120,78,34)); metal_tex(t + "metal_brass.png", (246,210,134), (120,78,34)); wrap_tex(t + "wrap_kazoe_blade.png", (28,72,80))
    skin_tex(t + "grip.png", (236,230,214))
    for n, h in ITEMS.items():
        flat = t + "flat_" + n + ".png"; thin = os.path.exists(flat); src = flat if thin else os.path.join(root, f"textures/item/{n}.png")      # a drawing without its ink, for things too thin to lose their edges
        big = t + "big_" + n + ".png"; src = big if os.path.exists(big) else src
        solid_tex(src, t + n + ".png", MATERIAL.get(n, "metal")); puffed(f, n, src, h, **(dict(reach=1.6, N=120) if thin else dict(reach=13.2, N=120) if n == "hogyoku" else {}))
        for q in (flat, big):
            if os.path.exists(q): os.remove(q)

# ---- worn cloth: 1024-pixel sheets, unrolled so the front is in the middle. RobeModel.java holds the same places.
def fabric(w, h, top, mid, bottom, seed, depth=0.16, wraps=True):
    """Soft vertical folds that deepen towards the hem, over a fine weave."""
    r = np.random.default_rng(seed); x, y = np.meshgrid(np.arange(w) / w, np.arange(h) / h); f = np.zeros((h, w))
    for k in range(1, 15):                                                       # whole waves only, so the back seam doesn't show
        f += np.sin(2 * math.pi * (k * x + r.random()) + 1.3 * np.sin(2.2 * y + r.random() * 6) * (0.5 + 0.06 * k)) * r.random() / k ** 0.45
    f /= np.abs(f).max(); f = np.sign(f) * np.abs(f) ** 1.25
    c = mix(np.broadcast_to(col(*top), (h, w, 3)), col(*mid), smooth(0, 0.35, y)); c = mix(c, col(*bottom), smooth(0.5, 1, y))
    weave = 1 + 0.018 * np.sin(np.arange(w) * 1.6)[None] * np.sin(np.arange(h) * 1.6)[:, None]
    return np.clip(c * (weave * (1 + depth * f * (0.35 + 0.65 * y)))[..., None], 0, 1)
def robes(root):
    from art import TEAL, WHITE, WHITE_D, INK, CLOTH, over
    out = os.path.join(root, "textures/models/armor/"); B = ((50,52,66), (35,36,48), (23,24,33)); W = ((250,251,254), (242,244,249), (216,221,234)); S = ((252,252,254), (238,240,246), (206,211,224))
    def region(img, x, y, w, h, base, draw=None):
        layer = np.dstack([base, np.ones(base.shape[:2])]).astype(np.float32)
        if draw:
            d = Draw(w * 2, h * 2, 2); draw(d); o = d.rgba(); o = cv2.resize(np.dstack([o[..., :3] * o[..., 3:], o[..., 3:]]), (w, h), interpolation=cv2.INTER_AREA)
            al = o[..., 3:]; layer[..., :3] = layer[..., :3] * (1 - al) + o[..., :3]
        img[y:y + h, x:x + w] = layer
    def finish(img, name): write(out + name, img[..., :3], img[..., 3])
    flat = lambda w, h, *c: np.broadcast_to(mix(np.broadcast_to(col(*c[0]), (h, w, 3)), col(*c[-1]), np.linspace(0, 1, h)[:, None] * np.ones((1, w))), (h, w, 3))
    def robe_front(d):                                    # the two halves of the robe crossing, over a white under-collar
        d.path("M 214 0 L 298 0 L 258 150 Z").fill((255,255,255), WHITE_D, a=(256,0), b=(256,150))
        d.path("M 204 0 C 216 60 236 110 262 158").pen((255,255,255), 17); d.path("M 192 0 C 206 64 228 118 256 168").pen(INK, 2)
        d.path("M 308 0 C 290 90 250 200 196 372").pen((255,255,255), 17); d.path("M 320 0 C 302 92 262 202 208 374").pen(INK, 2.5); d.path("M 303 0 C 285 90 245 200 191 372").pen((176,184,204), 2)
        for x, l in ((150, -1), (190, -1), (322, 1), (362, 1), (90, -1), (420, 1)):              # cloth gathering into the sash
            d.path(f"M {x} 505 C {x+l*2} 440 {x+l*10} 390 {x+l*24} 330").pen((8,8,13,0.5), 6); d.path(f"M {x+7} 505 C {x+7+l*2} 440 {x+7+l*10} 390 {x+7+l*24} 335").pen((92,96,122,0.4), 4)
        for x in (150, 362): d.path(f"M {x} 20 C {x+8} 60 {x-6} 100 {x} 150").pen((10,10,16,0.35), 5)
    def robe_parts(img):
        region(img, 0, 0, 512, 512, fabric(512, 512, *B, 11), robe_front)
        region(img, 0, 512, 512, 96, fabric(512, 96, *S, 12, 0.05), lambda d: [d.path(f"M 0 {y} C 130 {y+5} 380 {y-5} 512 {y}").pen((160,168,190,0.8), 2) for y in (30, 48, 66)])
        region(img, 512, 768, 512, 256, fabric(512, 256, B[1], B[1], B[2], 16, 0.24), lambda d: [d.path(f"M {x} 0 L {x} 256").pen((92,96,122,0.8), 5) for x in (3, 509)])
        region(img, 512, 512, 128, 128, fabric(128, 128, *S, 13, 0.14)); region(img, 640, 512, 64, 64, flat(64, 64, (12,12,18), (12,12,18)))
    img = np.zeros((1024, 1024, 4), np.float32); robe_parts(img)
    def seams(edge):
        return lambda d: (d.path(f"M 0 {edge} L 512 {edge} L 512 512 L 0 512 Z").fill((255,255,255), WHITE_D, a=(0,edge), b=(0,512)), d.path(f"M 0 {edge} L 512 {edge}").pen(INK, 3),
            [(d.path(f"M {x} {y} C {x+30} {y+16} {x+70} {y+20} {x+l} {y+t}").pen((8,8,13,0.26), 7), d.path(f"M {x+6} {y+8} C {x+34} {y+23} {x+72} {y+27} {x+l-6} {y+t+7}").pen((96,100,126,0.16), 4)) for x, y, l, t in ((30,262,130,6),(170,286,110,-8),(300,258,140,10),(60,318,120,-10),(330,324,110,4),(200,226,90,6))])      # creases at the elbow
    region(img, 512, 0, 512, 512, fabric(512, 512, *B, 14, 0.1), seams(496))
    def tabi(d):
        d.path("M 256 40 L 256 256").pen((170,178,198), 3); d.path("M 60 236 C 130 190 210 130 256 96 C 302 130 382 190 452 236").pen(CLOTH, 20)
        d.path("M 0 60 L 512 60").pen((196,202,218), 2)
    region(img, 0, 640, 512, 256, fabric(512, 256, *S, 15, 0.05), tabi)
    region(img, 512, 640, 512, 128, flat(512, 128, (230,196,134), (150,108,60)), lambda d: [d.path(f"M {x} 0 L {x+6} 128").pen((120,84,44,0.5), 2.5) for x in range(0, 512, 11)]); finish(img, "robe.png")
    img = np.zeros((1024, 1024, 4), np.float32)
    region(img, 0, 0, 512, 256, fabric(512, 256, *B, 21), lambda d: (d.path("M 0 0 L 512 0 L 512 62 L 0 62 Z").fill((255,255,255), WHITE_D, a=(0,0), b=(0,62)), d.path("M 0 63 L 512 63").pen(INK, 3)))
    def pleats(d):
        for x in (150, 195, 240, 285, 330): d.path(f"M {x} 0 C {x-4} 250 {(x-240)*1.12+240} 500 {(x-240)*1.25+240} 768").pen((8,8,13,0.75), 5); d.path(f"M {x+7} 0 C {x+3} 250 {(x-240)*1.12+247} 500 {(x-240)*1.25+247} 768").pen((92,96,122,0.7), 3)
    region(img, 0, 256, 512, 768, fabric(512, 768, B[1], B[1], B[2], 22, 0.2), pleats)
    region(img, 512, 0, 128, 256, fabric(128, 256, *S, 23, 0.1)); region(img, 640, 0, 64, 64, flat(64, 64, (10,10,15), (10,10,15))); finish(img, "hakama.png")
    img = np.zeros((1024, 1024, 4), np.float32); robe_parts(img)
    def hem(y0, y1, w):                                   # rolling waves along the edge, this add-on's own pattern
        def draw(d):
            n = 8; s = w / n; p = f"M 0 {y0+14}" + "".join(f" C {(i+0.3)*s} {y0-12} {(i+0.55)*s} {y0-6} {(i+0.62)*s} {y0+12} C {(i+0.75)*s} {y0+24} {(i+0.9)*s} {y0+22} {(i+1)*s} {y0+14}" for i in range(n)) + f" L {w} {y1} L 0 {y1} Z"
            d.path(p).fill(*TEAL, a=(0, y0), b=(0, y1), line=(24,64,78), lw=2.5)
        return draw
    region(img, 512, 0, 512, 512, fabric(512, 512, *W, 31, 0.09), hem(452, 512, 512))
    def coat(d):
        hem(346, 384, 512)(d)
        for i in range(6):
            a = i * math.pi / 3; d.c.save(); d.c.translate(256 + math.cos(a) * 15, 92 + math.sin(a) * 15); d.c.scale(1, 1); d.circle(0, 0, 9).fill((90,170,188), (34,92,110), a=(-3,-3), r=12, line=(22,60,74), lw=1.5); d.c.restore()
        d.c.save(); d.c.translate(256, 92); d.c.scale(1, 1); d.circle(0, 0, 6).fill((255,255,255), (214,220,234), a=(0,0), r=7); d.c.restore()
        for x, m in ((0, 1), (512, -1)): d.path(f"M {x+m*8} 0 L {x+m*8} 384").pen((255,255,255), 16); d.path(f"M {x+m*17} 0 L {x+m*17} 384").pen((140,150,176), 2)
    region(img, 0, 640, 512, 384, fabric(512, 384, *W, 32, 0.1), coat); region(img, 640, 512, 64, 64, flat(64, 64, (150,158,180), (150,158,180))); finish(img, "haori.png")
    # one for each squad's captain: its color along every edge and inside, and its own sign on the back
    SQUADS = {"gate": (143,180,232), "lantern": (240,190,92), "road": (112,206,142), "whetstone": (150,158,178), "ledger": (176,136,246), "fire": (244,120,66)}
    def sign(d, n, c, dk):                                   # drawn about (0, 0), some 60 across
        P = lambda p, w=9: (d.path(p).pen(dk, w + 5), d.path(p).pen(c, w))
        if n == "gate": P("M -46 -34 C -20 -44 20 -44 46 -34", 11); P("M -36 -14 L 36 -14"); P("M -24 -34 L -28 50", 10); P("M 24 -34 L 28 50", 10); P("M 0 -34 L 0 -14", 7)
        elif n == "lantern": P("M -16 -46 L 16 -46"); P("M -26 -36 C -46 -12 -46 14 -26 38 L 26 38 C 46 14 46 -12 26 -36 Z"); P("M 0 -12 C -16 6 -10 24 0 24 C 10 24 16 6 0 -12 Z", 6); P("M -12 50 L 12 50")
        elif n == "road": P("M -40 50 C 10 34 -46 6 0 -8 C 34 -18 6 -38 34 -50", 13); P("M -44 -30 L -30 -52 L -14 -30", 7); P("M 20 40 L 44 40", 7); P("M 24 22 L 40 22", 7)
        elif n == "whetstone": P("M -46 34 L 46 34 L 36 52 L -36 52 Z", 7); P("M -34 20 L 30 -44 C 40 -52 48 -44 42 -34 L -16 24", 8); P("M -40 4 L -20 28", 8)
        elif n == "ledger": P("M 0 -34 C -16 -46 -36 -44 -48 -38 L -48 38 C -36 32 -16 32 0 44 C 16 32 36 32 48 38 L 48 -38 C 36 -44 16 -46 0 -34 Z", 8); P("M 0 -32 L 0 40", 6); P("M -36 -18 L -14 -14", 5); P("M -36 0 L -14 4", 5); P("M 36 -18 L 14 -14", 5); P("M 36 0 L 14 4", 5)
        else: P("M 0 -54 C 8 -26 40 -14 34 20 C 30 44 12 52 0 52 C -14 52 -34 42 -34 16 C -34 0 -22 -6 -20 -22 C -10 -14 -6 -30 0 -54 Z", 9); P("M 0 6 C 12 18 12 34 0 38 C -12 34 -12 20 0 6 Z", 6)
    for qn, qc in SQUADS.items():
        dk = tuple(int(v * 0.42) for v in qc); two = (tuple(min(255, int(v * 1.12)) for v in qc), tuple(int(v * 0.62) for v in qc)); black = qn in ("whetstone", "fire")                # two of them wear it without sleeves: the robe's own show
        img = np.zeros((1024, 1024, 4), np.float32); robe_parts(img)
        def edge(y0, y1, w, two=two, dk=dk, qn=qn):
            def draw(d):
                d.path(f"M 0 {y0+8} L {w} {y0+8} L {w} {y1} L 0 {y1} Z").fill(*two, a=(0, y0), b=(0, y1), line=dk, lw=2.5); d.path(f"M 0 {y0-3} L {w} {y0-3}").pen(two[1], 3.5); m = (y0 + 8 + y1) / 2
                for k in range(16):
                    x = (k + .5) * w / 16
                    if qn in ("gate", "ledger"): d.path(f"M {x-9} {m} L {x} {m-9} L {x+9} {m} L {x} {m+9} Z").pen((255,255,255), 2.5)
                    elif qn == "fire": d.path(f"M {x-10} {y1-3} C {x-8} {m} {x-2} {m-2} {x} {y0+13} C {x+3} {m} {x+9} {m+2} {x+10} {y1-3}").pen((255,240,214), 2.5)
                    elif qn == "road": d.path(f"M {x-14} {m+5} C {x-5} {m-10} {x+5} {m+10} {x+14} {m-5}").pen((255,255,255), 2.5)
                    elif qn == "lantern": d.circle(x, m, 5.5).fill((255,250,226), (255,232,170), a=(x,m), r=6)
                    else: d.path(f"M {x-7} {m+8} L {x+7} {m-8}").pen((255,255,255), 2.5)
            return draw
        region(img, 512, 0, 512, 512, fabric(512, 512, *B, 14, 0.1) if black else fabric(512, 512, *W, 31, 0.09), seams(496) if black else edge(446, 512, 512))
        def back(d, two=two, dk=dk, qn=qn, qc=qc):
            edge(336, 384, 512)(d); d.c.save(); d.c.translate(256, 150); d.c.scale(1.62, 0.98); sign(d, qn, qc, dk); d.c.restore()
            for x, m in ((0, 1), (512, -1)): d.path(f"M {x+m*9} 0 L {x+m*9} 384").pen(two[0], 18); d.path(f"M {x+m*19} 0 L {x+m*19} 384").pen(dk, 2.5)
        region(img, 0, 640, 512, 384, fabric(512, 384, *W, 32, 0.1), back); region(img, 640, 512, 64, 64, flat(64, 64, two[1], two[1])); finish(img, f"haori_{qn}.png")
    # the Cloak of Five Threads: ivory, a lapis edge, and five colours woven round the hem
    img = np.zeros((1024, 1024, 4), np.float32); robe_parts(img); FIVE = ((222,84,82), (92,130,226), (246,206,116), (150,206,150), (58,54,78)); LAP = ((92,124,214), (34,52,128)); IV = ((252,246,234), (255,253,246), (222,208,192))
    def bands(y0, y1, w):
        def draw(d):
            h = (y1 - y0) / 5.6
            for i, c in enumerate(FIVE):
                y = y0 + i * h; n = 6; s = w / n; wav = lambda yy: "".join(f" C {(k+0.25)*s} {yy-h*0.5} {(k+0.75)*s} {yy+h*0.5} {(k+1)*s} {yy}" for k in range(n)); back = "".join(f" C {(n-k-0.25)*s} {y+h*0.62+h*0.5} {(n-k-0.75)*s} {y+h*0.62-h*0.5} {(n-k-1)*s} {y+h*0.62}" for k in range(n)); d.path(f"M 0 {y}{wav(y)} L {w} {y+h*0.62}{back} Z").fill(c, tuple(int(q * 0.72) for q in c), a=(0, y), b=(0, y + h), line=(196,150,72), lw=2)
        return draw
    region(img, 512, 0, 512, 512, fabric(512, 512, *IV, 41, 0.09), bands(440, 512, 512))
    def cloak(d):
        bands(312, 384, 512)(d)
        for i, c in enumerate(FIVE): a = -math.pi / 2 + i * 2 * math.pi / 5; d.circle(256 + math.cos(a) * 26, 92 + math.sin(a) * 26, 9).fill(tuple(min(255, q + 30) for q in c), c, a=(250,88), r=40, line=(196,150,72), lw=2); d.path(f"M 256 92 L {256+math.cos(a)*16} {92+math.sin(a)*16}").pen((206,160,80), 3)
        for x, m in ((0, 1), (512, -1)): d.path(f"M {x+m*9} 0 L {x+m*9} 384").pen(LAP[0], 18); d.path(f"M {x+m*19} 0 L {x+m*19} 384").pen((226,180,96), 3)
    region(img, 0, 640, 512, 384, fabric(512, 384, *IV, 42, 0.1), cloak); region(img, 640, 512, 64, 64, flat(64, 64, *LAP)); finish(img, "cloak.png")
