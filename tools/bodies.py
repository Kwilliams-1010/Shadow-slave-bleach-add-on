"""What somebody is while they're in a form past Bankai: not clothes over them, but the body itself, in two pieces on a player's own joints. All our own designs.
"garb_<form>" is the trunk, with whatever hangs from it; "garb_<form>_limbs" is head, arms and legs, whose round ends sit inside the trunk, so nothing tears and nothing pokes through.
python3 tools/bodies.py src/main/resources [names]      ("wild" makes the Vasto Lorde of Hueco Mundo)"""
import math, os, sys
import numpy as np
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from sculpt import A, ball, cone, noise3, smooth, mix, unit, build as sculpt, preview
from court import Dressed
from folk import both, minus, above, below, flat
from shapes import slab, tube, curve
from callings import links
MAIN, SECOND, METAL, LINING = range(4)
SIDES = (("right", -1), ("left", 1))

def frame(trunk, blend=0.55):
    f = Dressed(blend)
    if trunk:
        f.bone("body", None, (0, 24, 0))
        for n, p in (("coat_l", (2.4, 13.5, 0)), ("coat_r", (-2.4, 13.5, 0)), ("coat_b", (0, 13.5, 2)), ("wing_l", (1.8, 21.8, 3.4)), ("wing_r", (-1.8, 21.8, 3.4)), ("tail1", (0, 13.4, 2.4))): f.bone(n, "body", p)
        f.bone("tail2", "tail1", (0, 10.0, 7.2)); f.bone("tail3", "tail2", (0, 6.6, 12.0))
    else:
        f.bone("head", None, (0, 24, 0)); f.bone("mane", "head", (0, 30, 3.0))
        for s, m in SIDES: f.bone(s + "_arm", None, (5 * m, 22, 0)); f.bone(s + "_leg", None, (1.9 * m, 12, 0))
        f.apart = {"right_arm", "left_arm", "right_leg", "left_leg"}
    return f
def arm(f, m, s, r=(1.75, 1.35, 1.2, 1.3, 0.95), hand=True, claw=METAL, long=2.6):
    """Shoulder to fingertips, where a player's arm is, and slimmer than it."""
    n = s + "_arm"; M = lambda x, y, z: (x * m, y, z); f.flesh(n, ball(M(5.5, 22.4, 0), (r[0], r[0] * 1.05, r[0]))); f.flesh(n, cone(M(5.7, 22, 0), r[0] * .92, M(5.95, 17.6, .25), r[1])); f.flesh(n, ball(M(5.95, 20.2, -.25), (r[1] * 1.12, 1.9, r[1] * 1.15))); f.flesh(n, cone(M(5.95, 17.6, .25), r[2], M(6.0, 15.9, 0), r[3])); f.flesh(n, cone(M(6.0, 15.9, 0), r[3], M(6, 13.2, -.2), r[4]))
    if hand:
        f.flesh(n, ball(M(6.0, 12.3, -.25), (.82, 1.15, 1.15)))
        for k in range(4): z = -1.2 + .62 * k; f.flesh(n, cone(M(6.15, 11.8, z), .34, M(6.3, 10.6, z * 1.15), .28)); f.wear(n, cone(M(6.3, 10.8, z * 1.15), .33, M(6.0, 10.8 - long + .3 * abs(k - 1.4), z * 1.25 - .5), .03), claw)
        f.flesh(n, cone(M(5.6, 12.5, -1.1), .36, M(5.2, 11.4, -1.9), .28)); f.wear(n, cone(M(5.2, 11.5, -1.9), .32, M(5.2, 9.9, -2.5), .03), claw)
def leg(f, m, s, r=(2.05, 1.5, 1.35, 1.25, .85), claw=METAL, toes=3):
    n = s + "_leg"; M = lambda x, y, z: (x * m, y, z); f.flesh(n, ball(M(1.95, 11.6, 0), (r[0] * .92, r[0], r[0]))); f.flesh(n, cone(M(1.95, 11.2, 0), r[0] * .9, M(2.05, 6.6, -.35), r[1] * .9)); f.flesh(n, ball(M(2.0, 9.4, -.4), (r[1], 2.2, r[1] * 1.08))); f.flesh(n, cone(M(2.05, 6.6, -.3), r[2] * .9, M(2.05, 4.6, .35), r[3])); f.flesh(n, cone(M(2.05, 4.6, .35), r[3], M(2.05, 1.7, .5), r[4])); f.flesh(n, ball(M(2.05, .95, -.5), (1.15, .95, 2.0)))
    for k in range(toes): x = 2.05 + (k - (toes - 1) / 2) * .72; f.wear(n, cone(M(x, .75, -2.0), .42, M(x + (k - 1) * .18, .12, -3.9), .03), claw)
    f.wear(n, cone(M(2.05, .8, 1.3), .4, M(2.05, .2, 2.7), .03), claw)
def trunk(f, wide=1.0, waist=2.75):
    """Narrow at the waist, and never as wide as where the arms hang."""
    f.flesh("body", flat(cone((0, 22.4, .1), 3.55 * wide, (0, 19.2, .1), 3.3 * wide), .74)); f.flesh("body", flat(cone((0, 19.2, .1), 3.2 * wide, (0, 14.8, 0), waist), .76)); f.flesh("body", flat(cone((0, 14.6, 0), waist, (0, 12.3, 0), 3.35), .74)); f.flesh("body", cone((0, 22.8, .2), 1.6, (0, 24.6, .1), 1.35))
    for m in (1, -1): f.flesh("body", ball((1.75 * m, 21.3, -1.55), (1.95, 1.55, 1.05), (0, 0, 8 * m))); f.flesh("body", ball((3.55 * m, 22.7, .1), (1.45, 1.25, 1.5))); [f.flesh("body", ball((.85 * m, 18.2 - 1.45 * k, -1.95 + .06 * k), (.85, .72, .6))) for k in range(3)]; f.flesh("body", ball((2.0 * m, 21.4, 1.5), (1.7, 2.2, .9)))
def strip(f, n, a, b, w, fl, what, bend=0.0, ragged=True, k=4, th=.13):
    a, b = A(*a), A(*b); P = [a + (b - a) * i / k + A(0, 0, bend * math.sin(math.pi * i / k)) for i in range(k + 1)]; seg = [slab(tuple(P[i]), w * (1 - .1 * i / k), tuple(P[i + 1]), w * (1 - .1 * (i + 1) / k) if i < k - 1 or not ragged else w * .12, fl, th) for i in range(k)]; f.wear(n, lambda p: np.min([g(p) for g in seg], 0), what)

def vasto_lorde(t):
    """White all over, and hollow in the middle. A long skull for a face, a mane the color of ash, horns like a harp with no strings."""
    f = frame(t)
    if t:
        trunk(f); r = np.random.default_rng(71)
        for m in (1, -1):
            for k in range(4): y = 20.0 - 1.25 * k; tube(f, "body", [(1.5 * m, y - .5, -2.85 + .08 * k), (2.9 * m, y, -2.1), (3.3 * m, y + .5, -.2), (2.4 * m, y + 1.0, 2.0)], (.16, .30, .30, .12), MAIN, 5)
            f.wear("body", slab((.5 * m, 23.7, -1.9), .5, (3.9 * m, 23.9, -.7), .22, (0, .5, -1), .6), MAIN)
        for k in range(8): y = 23.4 - 1.35 * k; f.wear("body", cone((0, y, 2.2), .55, (0, y + 1.3, 4.3 - .16 * k), .04), MAIN)
        for ring in range(2):                                                                    # the ruff
            for k in range(20): a = math.radians(38 + 284 * (k + .5 * ring) / 19.5); d = A(math.sin(a), 0, -math.cos(a) * .85); L = 2.9 + 1.0 * r.random() - .5 * ring; f.wear("body", slab(tuple(d * 1.7 + A(0, 24.1 - .3 * ring, .2)), .62, tuple(d * (3.1 + .35 * ring) + A(0, 24.4 - L * (.55 + .4 * ring), .3)), .05, tuple(d), .5), SECOND)
        for k in range(12): i = k / 11; q = lambda u: A(0, 13.6 - 9.0 * u + 3.6 * u * u, 2.4 + 14.6 * u); a, b = q(i * .92), q((i + 1 / 11) * .92); n = "tail1" if i < .33 else "tail2" if i < .66 else "tail3"; f.wear(n, cone(tuple(a), .92 - .055 * k, tuple(b), .62 - .04 * k), MAIN); f.wear(n, cone(tuple(a + A(0, .4, 0)), .34, tuple(a + A(0, 1.7 - .06 * k, .9)), .03), METAL)
        f.wear("tail3", slab((0, 7.9, 15.6), 1.0, (0, 9.8, 21.4), .04, (1, 0, 0), .2), MAIN); f.wear("tail3", slab((0, 7.7, 15.8), .7, (0, 5.6, 19.4), .04, (1, 0, 0), .2), MAIN)
        for m, n in ((1, "coat_l"), (-1, "coat_r")):                                              # what's left of the clothes
            for k in range(4): x = .8 + .95 * k; z = -2.75 + .85 * k * k * .42; strip(f, n, (x * m, 13.6, z), ((x + .5 + .25 * k) * m, 6.4 + 1.5 * r.random() + .5 * k, z - .7 + .25 * k), .95, (.25 * k * m, 0, -1), SECOND, -.3)
        for k in range(6): x = -2.7 + 1.08 * k; strip(f, "coat_b", (x, 13.6, 2.5 - .1 * abs(x)), (x * 1.45, 3.2 + 2.2 * r.random(), 4.6), 1.0, (0, .2, 1), SECOND, .5)
        f.wear("body", flat(cone((0, 13.9, 0), 3.35, (0, 12.9, 0), 3.4), .78), SECOND); f.cut(cone((0, 19.9, -8), 1.15, (0, 19.9, 8), 1.15)); return f
    H = "head"; f.flesh(H, cone((0, 23.6, .1), 1.3, (0, 26.4, .1), 1.45)); f.wear(H, ball((0, 28.9, .3), (3.2, 3.5, 3.6)), MAIN); f.wear(H, ball((0, 27.1, -1.6), (2.3, 2.5, 2.5)), MAIN); f.wear(H, slab((0, 30.6, -3.0), 1.7, (0, 26.2, -4.6), .95, (0, .2, -1), .55), MAIN)
    f.wear(H, both(ball((0, 25.6, -1.5), (2.2, 1.7, 2.6)), below(25.5)), MAIN); r = np.random.default_rng(5)
    for m in (1, -1):
        f.wear(H, slab((.5 * m, 30.3, -3.55), .42, (2.9 * m, 31.0, -1.7), .55, (0, .3, -1), .7), MAIN); f.wear(H, slab((1.5 * m, 28.0, -3.3), .6, (3.2 * m, 26.2, -.6), .5, (m, 0, -.7), .6), MAIN)
        f.cut(ball((1.45 * m, 29.3, -3.7), (1.05, .52, 1.4), (0, 0, 20 * m))); f.light(H, ball((1.45 * m, 29.25, -2.75), (.55, .36, .4))); f.cut(cone((.42 * m, 27.7, -5.4), .2, (.3 * m, 28.5, -4), .26))
        tube(f, H, [(2.2 * m, 31.0, .2), (4.3 * m, 32.6, 1.5), (5.2 * m, 35.6, 3.2), (4.2 * m, 38.8, 3.4), (2.9 * m, 41.2, 1.9)], (1.0, .92, .74, .48, .04), MAIN, 8)
        for k in range(4): u = .2 + .15 * k; q = np.array(curve([(2.2 * m, 31.0, .2), (4.3 * m, 32.6, 1.5), (5.2 * m, 35.6, 3.2), (4.2 * m, 38.8, 3.4)], 12)); c = q[int(u * len(q))]; e = q[int(u * len(q)) + 1]; d = unit(e - c); f.wear(H, cone(tuple(c - d * .16), 1.06 - .09 * k, tuple(c + d * .16), 1.06 - .09 * k), METAL)
        for k in range(6): x = .28 + .36 * k; z = -4.35 + .13 * k * k * .75; f.wear(H, cone((x * m, 26.0, z), .21, (x * m, 25.2 - .5 * (k == 3), z + .05), .03), MAIN); f.wear(H, cone(((x + .16) * m, 24.9, z + .35), .19, ((x + .16) * m, 25.75, z + .3), .03), MAIN)
    for k in range(17):                                                                           # the mane
        a = math.radians(74 + 212 * k / 16); d = A(math.sin(a), 0, -math.cos(a)); h = 30.6 + 1.1 * (k % 2) - .3 * abs(k - 8) * .3; L = 14.5 + 4 * r.random() - .5 * abs(k - 8); P = [A(0, h, .4) + d * 2.7, A(0, h - 1.4, .9) + d * 4.2, A(r.normal(0, .3), h - L * .5, 2.0) + d * 4.4, A(r.normal(0, .8), h - L, 3.0) + d * 4.3]; tube(f, "mane", [tuple(q) for q in P], (.85, 1.0, .8, .04), SECOND, 5, tuple(d), .42)
    for s, m in SIDES:
        n = s + "_arm"; M = lambda x, y, z, m=m: (x * m, y, z); arm(f, m, s, long=3.2)
        for k in range(2): f.wear(n, both(minus(ball(M(5.9 + .3 * k, 22.9 - 1.5 * k, 0), (2.35 - .2 * k, 1.9, 2.3 - .15 * k), (0, 0, 16 * m)), ball(M(5.5 + .3 * k, 22.2 - 1.5 * k, 0), (1.85, 1.7, 1.85), (0, 0, 16 * m))), above(22.0 - 1.5 * k)), MAIN)
        f.wear(n, cone(M(7.0, 23.6, 0), .62, M(9.6, 26.6, .9), .04), MAIN); f.wear(n, cone(M(6.5, 17.3, 1.1), .5, M(7.2, 19.6, 3.4), .03), MAIN)
        f.wear(n, minus(cone(M(6.0, 16.9, .1), 1.62, M(6.0, 13.4, -.15), 1.25), cone(M(6.0, 17.3, .1), 1.3, M(6, 13, -.15), .9)), MAIN); [f.wear(n, slab(M(7.2 - .1 * k, 16.4 - 1.05 * k, .6), .4, M(8.7 - .1 * k, 17.4 - 1.05 * k, 1.8), .03, (0, .3, 1), .5), MAIN) for k in range(3)]
        g = s + "_leg"; leg(f, m, s); f.wear(g, slab(M(2.05, 7.7, -1.7), .5, M(2.05, 5.6, -1.75), .95, (0, 0, -1), .5), MAIN); f.wear(g, cone(M(2.05, 7.2, -1.7), .5, M(2.05, 9.4, -2.9), .03), MAIN); f.wear(g, slab(M(2.05, 5.6, -1.2), .95, M(2.05, 2.2, -.7), .5, (0, 0, -1), .55), MAIN); f.wear(g, cone(M(2.6, 4.7, 1.4), .42, M(3.0, 6.6, 2.9), .03), MAIN)
        f.wear(g, slab(M(3.4, 11.8, 0), 1.3, M(3.3, 7.4, -.2), .5, (m, 0, 0), .3), SECOND)
    return f

def hell(t):
    """Burnt black, and still burning in the cracks. The chains came with it."""
    f = frame(t); r = np.random.default_rng(73)
    if t:
        trunk(f, 1.05, 2.9)
        for m in (1, -1):
            f.wear("body", slab((.45 * m, 22.6, -2.35), .55, (3.7 * m, 22.4, -1.6), .75, (0, .15, -1), .5), MAIN); f.wear("body", slab((.4 * m, 20.9, -2.75), .5, (3.2 * m, 20.3, -1.9), .65, (0, 0, -1), .5), MAIN)
            for k in range(3): f.wear("body", slab((.3 * m, 18.8 - 1.5 * k, -2.55), .45, (2.6 * m, 19.2 - 1.5 * k, -1.8), .5, (0, 0, -1), .5), MAIN)
            f.wear("body", slab((1.2 * m, 23.6, 1.9), 1.2, (2.7 * m, 27.2, 3.4), .1, (0, -.3, 1), .3), MAIN)
        links(f, "body", [(-3.7, 22.6, -1.6), (-1.2, 20.0, -3.7), (1.6, 17.0, -3.4), (3.2, 14.4, -1.9)], .85, METAL, 6); links(f, "body", [(3.2, 14.4, 1.6), (1.4, 17.4, 3.2), (-1.4, 20.4, 3.4), (-3.6, 22.6, 1.8)], .85, METAL, 6)
        f.wear("body", flat(cone((0, 14.1, 0), 3.4, (0, 12.9, 0), 3.5), .78), METAL)
        for m, n in ((1, "coat_l"), (-1, "coat_r")):
            for k in range(4): x = .7 + 1.0 * k; z = -2.85 + .36 * k * k; strip(f, n, (x * m, 13.6, z), ((x + .7 + .3 * k) * m, 5.0 + 1.8 * r.random(), z - .9 + .3 * k), 1.05, (.28 * k * m, 0, -1), SECOND if k % 2 else MAIN, -.3)
            links(f, n, [(3.5 * m, 13.0, -.8), (4.5 * m, 9.4, -1.0), (4.9 * m, 6.2, -.6)], .8, METAL, 4)
        for k in range(7): x = -3.0 + 1.0 * k; strip(f, "coat_b", (x, 13.6, 2.6 - .1 * abs(x)), (x * 1.7, 1.6 + 2.4 * r.random(), 5.4), 1.1, (0, .2, 1), SECOND if k % 2 else MAIN, .6)
        for m, n in ((1, "wing_l"), (-1, "wing_r")):                                               # two chains out of the back, that never hang straight
            links(f, n, [(1.9 * m, 21.8, 2.6), (5.6 * m, 24.6, 6.0), (9.8 * m, 22.4, 8.4), (13.0 * m, 17.0, 9.6)], 1.05, METAL, 5); f.wear(n, slab((13.0 * m, 17.4, 9.6), 1.0, (14.4 * m, 11.6, 10.2), .04, (.2 * m, 0, 1), .3), METAL)
        return f
    H = "head"; f.flesh(H, cone((0, 23.4, .1), 1.2, (0, 24.6, .1), 1.3))
    for m in (1, -1):                                                                              # their own face still shows. These go round it
        tube(f, H, [(4.7 * m, 29.6, -.6), (7.0 * m, 30.4, -1.0), (8.6 * m, 33.4, -1.2), (7.6 * m, 37.2, -3.4)], (1.25, 1.1, .74, .04), MAIN, 8); f.wear(H, ball((4.9 * m, 29.4, -.4), (.8, 1.7, 1.8)), MAIN)
        f.wear(H, slab((4.85 * m, 28.6, -1.6), .9, (4.7 * m, 24.6, -4.3), .5, (1, 0, 0), .45), MAIN); f.wear(H, slab((4.6 * m, 24.5, -4.7), .75, (.5 * m, 23.9, -5.0), .62, (0, 0, 1), .45), MAIN)
        for k in range(4): x = .6 + 1.05 * k; f.wear(H, cone((x * m, 24.4, -5.0), .34, (x * m, 25.7 + .5 * (k == 3), -5.1), .03), METAL)
    for s, m in SIDES:
        n = s + "_arm"; g = s + "_leg"; M = lambda x, y, z, m=m: (x * m, y, z); arm(f, m, s, (1.9, 1.45, 1.35, 1.5, 1.1), long=2.8); leg(f, m, s, (2.1, 1.6, 1.45, 1.35, 1.0))
        for k in range(3): f.wear(n, both(minus(ball(M(6.1 + .22 * k, 23.0 - 1.45 * k, 0), (2.75 - .2 * k, 2.0, 2.6 - .15 * k), (0, 0, 14 * m)), ball(M(5.5 + .22 * k, 22.1 - 1.45 * k, 0), (2.0, 1.8, 2.0), (0, 0, 14 * m))), above(22.1 - 1.45 * k)), MAIN)
        for k in range(3): f.wear(n, cone(M(6.6 + .5 * k, 24.3 - .4 * k, -1.2 + 1.2 * k), .62, M(8.2 + .9 * k, 27.2 - .9 * k, -1.5 + 1.7 * k), .03), MAIN)
        f.wear(n, minus(cone(M(6.0, 17.2, 0), 2.0, M(6.0, 13.3, -.1), 1.55), cone(M(6, 17.6, 0), 1.5, M(6, 13, -.1), 1.05)), MAIN); [f.wear(n, minus(cone(M(6, y + .35, 0), 2.15, M(6, y - .35, 0), 2.15), cone(M(6, y + 1, 0), 1.6, M(6, y - 1, 0), 1.6)), METAL) for y in (16.8, 13.8)]
        links(f, n, [M(7.8, 13.6, .4), M(8.6, 11.0, .6), M(8.8, 8.2, 1.2)], .75, METAL, 4)
        f.wear(g, slab(M(2.05, 8.4, -1.7), .7, M(2.05, 6.0, -1.9), 1.1, (0, 0, -1), .5), MAIN); f.wear(g, slab(M(2.05, 6.0, -1.3), 1.15, M(2.05, 2.0, -.8), .75, (0, 0, -1), .6), MAIN); f.wear(g, slab(M(2.7, 11.4, -.8), 1.4, M(2.6, 8.4, -1.3), .9, (.6 * m, 0, -1), .45), MAIN); f.wear(g, cone(M(2.05, 7.4, -2.0), .5, M(2.05, 9.6, -3.2), .03), METAL)
    return f

def segunda(t):
    """Night with wings on. The first mask was to hide behind. This one isn't."""
    f = frame(t); r = np.random.default_rng(79)
    def feather(n, a, b, w, fl, what=MAIN, hot=False):
        a, b = A(*a), A(*b); q = a + (b - a) * .62; f.wear(n, slab(tuple(a), w * .5, tuple(q), w, fl, .2), what); f.wear(n, slab(tuple(q), w, tuple(b), .05, fl, .2), what)
        if hot: f.light(n, cone(tuple(a + (b - a) * .15 + unit(A(*fl)) * -.24), .12, tuple(a + (b - a) * .9 + unit(A(*fl)) * -.24), .04))
    if t:
        trunk(f, 1.0, 2.7)
        for m, n in ((1, "wing_l"), (-1, "wing_r")):
            J = [A(1.6 * m, 21.8, 3.0), A(8.0 * m, 28.6, 7.6), A(15.4 * m, 34.0, 7.0), A(21.6 * m, 33.0, 4.6)]; tube(f, n, [tuple(q) for q in J], (1.05, 1.05, .82, .3), SECOND, 8); q = np.array(curve([tuple(v) for v in J], 24)); fl = tuple(unit(A(-.35 * m, .1, 1.0)))
            for k in range(17): u = k / 16; o = q[min(len(q) - 1, int((.06 + .94 * u) * (len(q) - 1)))]; d = unit(A((.24 + .68 * u ** 1.5) * m, -1.0 + .55 * u ** 2, .22 - .12 * u)); feather(n, o, o + d * (10 + 11 * math.sin(math.pi * (.18 + .72 * u))), 1.35, fl, MAIN, k % 4 == 1)
            for k in range(12): u = k / 11; o = q[min(len(q) - 1, int((.1 + .9 * u) * (len(q) - 1)))] + A(0, .2, -.5); d = unit(A((.3 + .6 * u) * m, -1.0 + .4 * u, .14)); feather(n, o, o + d * (5.8 + 2.6 * math.sin(math.pi * u)), 1.2, fl, LINING if k % 2 else MAIN)
            f.wear(n, cone(tuple(J[3]), .7, tuple(J[3] + A(4.2 * m, 2.6, -3)), .04), SECOND); f.wear(n, cone(tuple(J[1]), .8, tuple(J[1] + A(.6 * m, 4.6, .8)), .04), SECOND)
        for m, n in ((1, "coat_l"), (-1, "coat_r")):
            f.wear("body", slab((.6 * m, 23.6, -1.8), .5, (3.6 * m, 23.4, -.8), .3, (0, .4, -1), .6), SECOND); f.wear("body", slab((.5 * m, 20.6, -2.75), .4, (2.9 * m, 21.8, -1.9), .5, (0, 0, -1), .5), SECOND)
            for k in range(4): x = .9 + .95 * k; z = -2.7 + .34 * k * k; feather(n, (x * m, 13.7, z), ((x + .6 + .3 * k) * m, 5.6 + .9 * k, z - .7 + .3 * k), 1.15, (.28 * k * m, .05, -1), LINING if k % 2 else MAIN, k == 1)
        for k in range(20): a = math.radians(50 + 260 * k / 19); d = A(math.sin(a), 0, -math.cos(a) * .85); feather("body", d * 1.7 + A(0, 23.9, .2), d * 3.3 + A(0, 25.4 + .9 * (k % 2), .5), .72, tuple(d), LINING if k % 2 else MAIN)
        for k in range(6): x = -2.6 + 1.04 * k; feather("coat_b", (x, 13.6, 2.5), (x * 2.2, 1.4 + 1.1 * abs(k - 2.5), 6.6), 1.4, (0, .3, 1), LINING if k % 2 else MAIN, k in (2, 3))
        f.wear("body", flat(cone((0, 13.9, 0), 3.35, (0, 13.0, 0), 3.4), .78), SECOND); f.cut(cone((0, 17.4, -8), .95, (0, 17.4, 8), .95)); return f
    H = "head"; f.flesh(H, cone((0, 23.4, .1), 1.2, (0, 24.6, .1), 1.3))
    for m in (1, -1):
        for b, w in ((((4.4, 30.8, .2), (6.2, 34.4, 3.0), (7.4, 38.6, 7.6), (6.4, 42.2, 12.0)), .95), (((4.7, 28.6, .8), (7.4, 30.0, 4.4), (9.4, 32.4, 9.0), (9.6, 35.4, 13.0)), .7)): tube(f, H, [(q[0] * m, *q[1:]) for q in b], (w, w * .85, w * .5, .04), SECOND, 8)
        for k in range(3): feather(H, (4.8 * m, 29.6 - 1.2 * k, .2 + .7 * k), (7.6 * m, 30.6 - 2.0 * k, 5.0 + .8 * k), .8, (m, .3, 0), MAIN)
    for s, m in SIDES:
        n = s + "_arm"; g = s + "_leg"; M = lambda x, y, z, m=m: (x * m, y, z); arm(f, m, s, claw=SECOND, long=3.4); leg(f, m, s, claw=SECOND)
        for row in range(2):
            for k in range(7): a = -1.5 + .5 * k; o = A(5.9 * m, 23.4 - 1.3 * row, 0) + A(1.5 * math.cos(a) * m, 0, 1.7 * math.sin(a)); feather(n, o, o + A((1.5 * math.cos(a) + .5) * m, -2.2 - .4 * (k % 2), 1.3 * math.sin(a)), .85, (math.cos(a) * m, .4, math.sin(a)), MAIN if k % 2 else LINING)
        f.wear(n, minus(cone(M(6, 16.8, .1), 1.6, M(6, 13.4, -.1), 1.25), cone(M(6, 17.2, .1), 1.25, M(6, 13, -.1), .85)), SECOND)
        for k in range(4): feather(n, M(7.2, 13.8 + .95 * k, .5), M(9.0, 16.2 + 1.0 * k, 2.6), .6, (0, .3, 1), MAIN)
        for row, y in enumerate((11.0, 9.0)):
            for k in range(6): a = -1.9 + .62 * k; o = A(2.0 * m, y, 0) + A(1.35 * math.cos(a) * m, 0, 1.5 * math.sin(a)); feather(g, o, o + A(.8 * math.cos(a) * m, -2.6, .8 * math.sin(a)), .8, (math.cos(a) * m, .3, math.sin(a)), MAIN if (k + row) % 2 else LINING)
        f.wear(g, slab(M(2.05, 6.4, -1.5), .95, M(2.05, 2.2, -.7), .55, (0, 0, -1), .55), SECOND); f.wear(g, cone(M(2.05, 6.4, -1.8), .45, M(2.05, 8.4, -3.0), .03), SECOND)
    return f

# flesh (dark, light), then main, second, metal, lining, and the light in the cracks
LOOK = {"vasto_lorde": (((168, 170, 172), (250, 250, 246)), ((176, 172, 162), (255, 253, 244)), ((18, 26, 24), (74, 96, 88)), ((40, 44, 46), (132, 140, 140)), ((16, 62, 46), (120, 224, 164)), (120, 255, 180)),
 "hell": (((20, 16, 18), (74, 62, 62)), ((14, 12, 14), (88, 76, 76)), ((66, 14, 8), (178, 56, 30)), ((60, 56, 60), (188, 182, 186)), ((124, 30, 4), (255, 146, 54)), (255, 126, 40)),
 "segunda": (((14, 18, 38), (70, 84, 136)), ((8, 12, 30), (62, 80, 142)), ((168, 172, 190), (252, 253, 255)), ((54, 84, 116), (190, 232, 252)), ((18, 30, 92), (92, 126, 236)), (140, 180, 255))}
def paint(e, f, seed):
    L = [A(*x) if not isinstance(x[0], tuple) else (A(*x[0]), A(*x[1])) for x in LOOK[e]]; ramp = lambda k, t: L[k][0] + (L[k][1] - L[k][0]) * np.clip(t, 0, 1)[:, None]
    def go(p, n, kind, edge):
        up = .56 + .36 * n[:, 1] - .10 * n[:, 2]; big = noise3(p, 2.6, seed, 2); fine = noise3(p * A(1, .3, 1), .7, seed + 1, 3); s = f.stuff(p); g = np.zeros_like(p); rim = np.clip(-(f.dist(p - n * .16) + .16) / .16 + .35, 0, 1); c = ramp(0, up + .10 * big + .06 * fine)
        for k in range(4): m = (kind == 1) & (s == k); q = ramp(k + 1, up + .10 * big + (.12 if k in (1, 3) else .06) * fine); q = mix(q, L[k + 1][1], .5 * rim); c[m] = q[m]
        pale = (kind == 0) | (kind == 1) & (s == 0); y = p[:, 1]; ax = np.abs(p[:, 0]); crack = np.abs(noise3(p, 2.5, seed + 5, 2)); lit = np.zeros(len(p))
        if e in ("vasto_lorde", "wild"):
            far = np.maximum(smooth(15.4, 11.6, y) * (ax > 4.6) * (y > 8), smooth(4.4, .6, y) * (ax < 4.4)); c = np.where(pale[:, None], mix(c, (46, 52, 52), .86 * far), c); c = np.where(pale[:, None], mix(c, (104, 108, 108), .5 * (1 - smooth(0, .03, crack))), c)
            h = np.hypot(p[:, 0], y - 19.9); c = np.where((pale & (h < 2.1) & (y > 14) & (y < 24) & (ax < 3))[:, None], mix(c, (16, 24, 22), smooth(1.9, 1.2, h)), c); scar = np.exp(-((p[:, 0] - 1.45 - .22 * (y - 29) - .12 * np.sin(y * 3)) / .13) ** 2) * (y > 26.6) * (y < 32.2) * (p[:, 2] < -.5) * (kind == 1) * (s == 0); lit = scar
            face = (kind == 1) & (s == 0) & (y > 24.4) & (y < 32) & (p[:, 2] < -.8) & (ax < 3.6); eye = np.hypot((ax - 1.5) / 1.35, (y - 29.25) / .85); dark = np.maximum(smooth(1.55, .85, eye), .9 * np.exp(-((ax - 1.75 - .28 * (28.4 - y)) / .2) ** 2) * (y < 28.6) * (y > 25.6))      # sockets, and what runs down from them
            dark = np.maximum(dark, .85 * np.exp(-(ax / .11) ** 2) * (y > 29.6) + .8 * np.exp(-((y - 25.72 - .05 * np.sin(ax * 9)) / .16) ** 2) * (p[:, 2] < -2.2) + .45 * (np.abs((ax * 2.78) % 1 - .5) > .4) * (np.abs(y - 25.7) < .75) * (p[:, 2] < -2.6)); c = np.where(face[:, None], mix(c, (20, 30, 28), np.clip(dark, 0, 1) * (1 - lit)), c)
        elif e == "hell": lit = pale * (1 - smooth(0, .05, crack)) * smooth(-.6, .5, big + .3)
        else:
            lit = .8 * (kind == 0) * (1 - smooth(0, .03, crack)) * (big > .1); h = np.hypot(p[:, 0], y - 17.4); c = np.where(((kind == 0) & (h < 1.9) & (ax < 2.4) & (y > 14) & (y < 21))[:, None], mix(c, (6, 8, 18), smooth(1.7, 1.0, h)), c)
        c = mix(c, L[5], .85 * lit); g += (lit * 235)[:, None]; m = kind == 2; c[m] = 255; g[m] = L[5] if e == "wild" else 255; return c, g
    return go
BOX = {"vasto_lorde": ((-5.6, .5, -5.2), (5.6, 29, 23)), "hell": ((-16, .5, -5.4), (16, 28.6, 12.5)), "segunda": ((-27, .5, -5.2), (27, 37.5, 13)),
 "vasto_lorde_limbs": ((-11, -.4, -6.8), (11, 42.4, 9.4)), "hell_limbs": ((-12, -.4, -6.8), (12, 38.6, 6)), "segunda_limbs": ((-11.6, -.4, -6.6), (11.6, 43.6, 14.6))}
def wild(out):
    """The one that lives in Hueco Mundo: the same body in one piece, on the joints WildRenderers.Lord moves (elbows and knees too), with violet light in it instead of green. Its "right" is where x is above 0."""
    import struct, rerig
    f = Dressed(.5); f.bone("body", None, (0, 24, 0)); f.bone("head", "body", (0, 24, 0)); f.bone("mane", "head", (0, 30, 3.0)); B = {"tail1": ("body", (0, 13.4, 2.4)), "tail2": ("tail1", (0, 10.0, 7.2)), "tail3": ("tail2", (0, 6.6, 12.0)), "coat_l": ("body", (2.4, 13.5, 0)), "coat_r": ("body", (-2.4, 13.5, 0)), "coat_b": ("body", (0, 13.5, 2))}
    for n, (q, v) in B.items(): f.bone(n, q, v)
    for s, m in SIDES: f.bone(s + "_arm", "body", (5 * m, 22, 0)); f.bone(s + "_leg", "body", (1.9 * m, 12, 0))
    f.apart = {"right_arm", "left_arm", "right_leg", "left_leg"}; global frame; out_ = lambda y: 1.7 * smooth(20.5, 16.0, y)                 # sculpted with its arms held away from it, or the claws would grow into the rags
    def away(q):
        bone, g = q; m = {"right_arm": -1, "left_arm": 1}.get(bone)
        return q if m is None else (bone, lambda p: g(p - np.stack([m * out_(p[:, 1]), 0 * p[:, 1], 0 * p[:, 1]], 1)))
    was, frame = frame, lambda t: f; vasto_lorde(True); f.cuts[-1] = (cone((0, 19.9, -8), 1.15, (0, 19.9, 3.1), 1.15), None); vasto_lorde(False); frame = was; f.of = [(away((b, g))[1], w) for (b, _), (g, w) in zip(f.hard, f.of)]; f.soft, f.hard = [away(q) for q in f.soft], [away(q) for q in f.hard]
    LOOK["wild"] = LOOK["vasto_lorde"][:4] + (((34, 24, 78), (166, 136, 255)), (156, 123, 255)); f.tidy = True; f.matte = False; go = paint("wild", f, 2951)
    d = sculpt(f, go, (-12.4, -.4, -6.8), (12.4, 42.4, 23), .118, 20000, 1280, out, "vasto_lorde"); path = out + "meshes/vasto_lorde.bin"; print(rerig.do(path))
    b = open(path, "rb").read(); n = struct.unpack_from(">i", b)[0]; o = 4; old = []
    for _ in range(n): l = struct.unpack_from(">H", b, o)[0]; old.append(b[o + 2:o + 2 + l].decode()); o += l + 18
    c = struct.unpack_from(">i", b, o)[0]; a = np.frombuffer(b, rerig.ROW, c, o + 4).copy(); rest = b[o + 4 + c * rerig.ROW.itemsize:]; W = np.zeros((c, n)); [np.add.at(W, (np.arange(c), a["b"][:, k]), a["w"][:, k]) for k in range(3)]
    y = 24 - a["p"][:, 1].astype(float); hung = W[:, [i for i, k in enumerate(old) if k.endswith("_arm")]].sum(1); a["p"][:, 0] -= np.sign(a["p"][:, 0]) * out_(y) * hung; new = [("root", None, (0, 12.6, 0)), ("chest", "root", (0, 15, 0)), ("head", "chest", (0, 24, 0)), ("mane", "head", (0, 30, 3))] + [(k, "root" if q == "body" else q, v) for k, (q, v) in B.items() if k[:4] == "tail" or k == "coat_b"]
    for s, m in (("right", 1), ("left", -1)): new += [(s + "_arm", "chest", (5 * m, 22, 0)), (s + "_fore", s + "_arm", (5.97 * m, 16.6, .1)), (s + "_hand", s + "_fore", (6 * m, 13.1, -.2)), (s + "_thigh", "root", (1.9 * m, 12, 0)), (s + "_shin", s + "_thigh", (2.05 * m, 6.6, -.3)), (s + "_foot", s + "_shin", (2.05 * m, 1.8, .4)), (s + "_front", "root", (1.9 * m, 12.6, 0)), (s + "_back", "root", (1.9 * m, 12.6, 0))]
    at = {q[0]: i for i, q in enumerate(new)}; V = np.zeros((c, len(new)))
    for i, k in enumerate(old):
        w = W[:, i]; side = "right" if k.startswith("left") or k in ("coat_l", "cloth_lf", "cloth_lb") else "left"
        def split(names, cuts):                                                                  # from the top down, a little soft at each joint
            left = w
            for q, (h, r) in zip(names, cuts): t = smooth(h + r, h - r, y); V[:, at[q]] += left * (1 - t); left = left * t
            V[:, at[names[-1]]] += left
        if k == "body": split(["chest", "root"], [(14.4, 1.6)])
        elif k.endswith("_arm"): split([side + "_arm", side + "_fore", side + "_hand"], [(16.6, .8), (13.1, .45)])
        elif k.endswith("_leg"): split([side + "_thigh", side + "_shin", side + "_foot"], [(6.6, .8), (1.8, .5)])
        elif k.startswith("cloth"): V[:, at[side + ("_front" if k.endswith("f") else "_back")]] += w
        elif k in at: V[:, at[k]] += w
        else: V[:, at["root"]] += w
    I = np.argsort(-V, 1)[:, :3]; v = np.take_along_axis(V, I, 1); v[v < .03] = 0; a["b"] = I; a["w"] = v / np.maximum(v.sum(1, keepdims=True), 1e-9)
    with open(path, "wb") as w:
        w.write(struct.pack(">i", len(new)))
        for k, q, v in new: e = k.encode(); w.write(struct.pack(">H", len(e)) + e + struct.pack(">ifff", at[q] if q else -1, v[0], 24 - v[1], v[2]))
        w.write(struct.pack(">i", c) + a.tobytes() + rest)
    [preview(d, f"/tmp/body_wild_{q}.png", q, 640) for q in (24, 205)]

if __name__ == "__main__":
    if sys.argv[2:] == ["wild"]: wild(sys.argv[1] + "/assets/ssbleach/"); sys.exit()
    for a in sys.argv[2:] or BOX:
        e = a.replace("_limbs", ""); t = e == a; f = globals()[e](t); f.tidy = True; f.matte = False; span = max(np.subtract(*BOX[a][::-1])); d = sculpt(f, paint(e, f, 2300 + sum(map(ord, e))), *BOX[a], max(.12, span / 330), 13000, 1280, sys.argv[1] + "/assets/ssbleach/", "garb_" + a); [preview(d, f"/tmp/body_{a}_{y}.png", y, 460) for y in (24, 205)]
