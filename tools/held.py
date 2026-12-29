"""What people and creatures hold, sculpted apart from the one holding it: a body of its own, with four times the detail and a picture to itself, on the same skeleton."""
import copy, os, sys
import numpy as np, cv2
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from sculpt import A, noise3, smooth, mix, unit, build as sculpt, preview
import court, folk, palace, plummet, watch

HANDS = {"right_hand", "left_hand", "chain", "ball"}
WHO = {"countsworn": court.ALL, "kazoe": court.ALL, "wakeful": watch.ALL, "meridian": watch.ALL, "tethered": plummet.ALL, "captain": folk.ALL, "smith": folk.ALL, "archivist": folk.ALL, "guard": folk.ALL, "keeper_forge": palace.ALL, "eleventh": palace.ALL}
def parts(f):
    """What's carried, and the rest."""
    own = getattr(f, "carried", None); of = [id(i) for i in own] if own is not None else None
    held = [i for i in f.hard if (id(i) in of if of is not None else i[0] in HANDS)]; ids = {id(i) for i in held}; return held, [i for i in f.hard if id(i) not in ids]
def size(f, lo, hi):
    """The box around it."""
    ax = [np.arange(l, h, 0.4) for l, h in zip(lo, hi)]; g = np.stack(np.meshgrid(*ax, indexing="ij"), -1).reshape(-1, 3); q = g[f.dist(g) < 0.45]; return tuple(q.min(0) - 0.8), tuple(q.max(0) + 0.8)
def bodies(name):
    """Two things to sculpt out of one: the body, and what it holds."""
    f, paint, lo, hi, step, tris, tex = WHO[name][name](); held, rest = parts(f); fid = [id(g) for _, g in held]
    tool = copy.copy(f); tool.soft, tool.hard, tool.glow, tool.cuts, tool.rig, tool.apart, tool.tidy, tool.blend = [], held, [], [], [], None, True, 0.05
    tool.groups = lambda p: (np.full(len(p), 99.0), np.min([g(p) for _, g in held], 0), np.full(len(p), 99.0))             # nothing melts into anything else
    body = copy.copy(f); body.hard = rest; body.carried = None; whole = f
    mine = [o for o in getattr(f, "of", []) if id(o[0]) in fid]; others = [o for o in getattr(f, "of", []) if id(o[0]) not in fid]                         # what each is made of, without a say from the other
    def skin(p, n, kind, edge):
        if others: f.of = others
        return paint(p, n, kind, edge)
    def paints(p, n, kind, edge):
        if mine: f.of = mine
        c, g, *_ = paint(p, n, np.ones(len(p), int), edge); c = np.array(c, float); deep = -tool.dist(p - n * 0.30); thin = 1 - smooth(0.06, 0.26, deep)                       # where it's thin it has been ground
        lum = c.mean(1); metal = smooth(70, 150, lum); grain = noise3(p * A(1, 0.12, 1), 0.5, 77, 3) if hi[1] - lo[1] > 20 else noise3(p, 0.7, 77, 3)
        c = c * (1 + 0.10 * grain + 0.16 * n[:, 1])[:, None]; c = mix(c, np.maximum(c, A(214, 222, 232)) + 18, np.clip(thin * metal * 0.85, 0, 1)); scratch = np.abs(noise3(p * A(2.5, 0.6, 2.5), 1.1, 78, 2)); c *= (1 - 0.22 * (1 - smooth(0, 0.05, scratch)) * metal)[:, None]; return c, np.zeros_like(c)
    a, b = size(tool, lo, hi); span = max(np.subtract(b, a)); return (body, skin, lo, hi, step, tris, tex), (tool, paints, a, b, max(0.10, span / 460), 6000 if span > 25 else 3500, 1024)

if __name__ == "__main__":
    out = sys.argv[1] + "/assets/ssbleach/"
    for n in (sys.argv[2:] or WHO):
        a, b = bodies(n); sculpt(*a[:2], *a[2:], out, n); d = sculpt(*b[:2], *b[2:], out, "held_" + n); preview(d, f"/tmp/held_{n}.png", 40, 800)
        g = out + f"textures/entity/held_{n}_glow.png"; os.path.exists(g) and os.remove(g)
