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

def plume(f, n, a, b, w, fl, what=MAIN, hot=False):
    a, b = A(*a), A(*b); q = a + (b - a) * .62; f.wear(n, slab(tuple(a), w * .5, tuple(q), w, fl, .2), what); f.wear(n, slab(tuple(q), w, tuple(b), .05, fl, .2), what)
    if hot: f.light(n, cone(tuple(a + (b - a) * .15 + unit(A(*fl)) * -.24), .12, tuple(a + (b - a) * .9 + unit(A(*fl)) * -.24), .04))
def lines(P):
    """How far (u, v) is from the edge of a flat outline: less than 0 inside it."""
    P = np.array(P, float); Q = np.roll(P, -1, 0)
    def g(u, v):
        d = np.full(len(u), 1e9); odd = np.zeros(len(u), bool)
        for a, b in zip(P, Q):
            e = b - a; t = np.clip(((u - a[0]) * e[0] + (v - a[1]) * e[1]) / (e @ e), 0, 1); d = np.minimum(d, np.hypot(u - a[0] - t * e[0], v - a[1] - t * e[1])); odd ^= ((a[1] > v) != (b[1] > v)) & (u < (b[0] - a[0]) * (v - a[1]) / (b[1] - a[1] + 1e-12) + a[0])
        return np.where(odd, -d, d)
    return g

def band(c, r, h):
    """A flat ring round something that stands up."""
    c = A(*c); return lambda p: np.maximum(np.abs(np.hypot(p[:, 0] - c[0], p[:, 2] - c[2]) - r + .22) - .22, np.abs(p[:, 1] - c[1]) - h) * .9

def saigo(t):
    """The last shape of somebody with a sword: there's no telling any more which of the two is holding the other. Folded steel, with the grain still in it, and ink where the rest was."""
    f = frame(t); r = np.random.default_rng(83)
    if t:
        trunk(f, .98, 2.6)
        for m in (1, -1):
            for k in range(5): y = 22.6 - 1.75 * k; f.wear("body", slab((.15 * m, y - .9, -3.5 + .16 * k), .85, ((3.85 - .22 * k) * m, y + .55, -2.25 + .1 * k), .42, (.35 * m, .35, -1), .42), MAIN)      # laid over each other from the breastbone out, like the folds in a blade
            f.wear("body", slab((.9 * m, 23.2, -1.5), .6, (3.9 * m, 24.9, .4), .12, (0, .6, -1), .45), MAIN); f.wear("body", slab((1.2 * m, 22.4, 2.3), 1.1, (2.0 * m, 14.6, 2.3), .5, (0, 0, 1), .4), MAIN)
        for k in range(7): y = 23.4 - 1.5 * k; f.wear("body", slab((0, y, 2.4), .5, (0, y + 2.0, 4.4 - .15 * k), .04, (1, 0, 0), .3), MAIN)
        tube(f, "body", [(-2.9, 14.6, -1.9), (0, 13.7, -2.95), (2.9, 14.6, -1.9)], (.5, .55, .5), LINING, 6); tube(f, "body", [(2.9, 14.6, -1.8), (3.5, 14.4, .4), (2.4, 14.2, 2.6), (0, 14.0, 3.0), (-2.4, 14.2, 2.6), (-3.5, 14.4, .4), (-2.9, 14.6, -1.8)], (.5,) * 7, LINING, 4)
        for m, n in ((1, "coat_l"), (-1, "coat_r")):
            tube(f, n, [(.4 * m, 13.6, -3.1), (1.0 * m, 11.0, -3.6), (.9 * m, 7.6, -3.7), (1.3 * m, 4.8, -3.9)], (.32, .3, .3, .5), LINING, 5)                                                    # the cord that was on the hilt
            for k in range(4): x = 1.7 + .72 * k; z = -2.5 + .42 * k * k; L = 9.4 - .5 * k; f.wear(n, slab((x * m, 13.8, z), .85, ((x + .9 + .22 * k) * m, 13.8 - L * .72, z - .7 + .3 * k), .72, (.32 * k * m, 0, -1), .34), MAIN if k % 2 == 0 else METAL); f.wear(n, slab(((x + .9 + .22 * k) * m, 13.8 - L * .72, z - .7 + .3 * k), .72, ((x + 1.2 + .3 * k) * m, 13.8 - L * 1.05, z - .9 + .4 * k), .04, (.32 * k * m, 0, -1), .34), MAIN if k % 2 == 0 else METAL)
        for k in range(7): x = -3.0 + 1.0 * k; strip(f, "coat_b", (x, 13.8, 2.6 - .1 * abs(x)), (x * 1.7, .9 + 2.6 * r.random(), 6.0), 1.15, (0, .2, 1), SECOND, .7)
        f.cut(slab((0, 24, -3.8), .14, (0, 15.2, -3.5), .14, (0, 0, -1), 1.3)); f.light("body", slab((0, 23.0, -2.75), .35, (0, 15.4, -2.5), .35, (0, 0, -1), .35)); return f
    H = "head"; f.flesh(H, cone((0, 23.6, .1), 1.3, (0, 26.4, .1), 1.4)); f.flesh(H, ball((0, 28.6, .1), (2.9, 3.6, 3.2)))
    f.wear(H, minus(ball((0, 28.7, 0), (3.45, 4.3, 3.95)), lambda p: np.maximum(np.maximum(np.abs(p[:, 0]) - .30 + .05 * np.abs(p[:, 1] - 28.6), np.abs(p[:, 1] - 28.6) - 3.0), p[:, 2] + 2.3)), MAIN); f.light(H, lambda p: np.maximum(np.maximum(np.abs(p[:, 0]) - .6, np.abs(p[:, 1] - 28.6) - 2.7), np.abs(p[:, 2] + 2.4) - .5))                                                     # no face. One line, and it's looking at you
    for m in (1, -1):
        f.wear(H, slab((.55 * m, 32.2, -3.0), .5, (3.3 * m, 27.6, -1.8), .8, (.7 * m, .2, -1), .5), MAIN); f.wear(H, slab((3.2 * m, 28.0, -1.4), .9, (1.0 * m, 24.4, -3.4), .3, (.8 * m, 0, -1), .5), METAL)
        f.wear(H, slab((3.0 * m, 30.4, .2), 1.0, (5.0 * m, 35.4, 4.2), .7, (1 * m, 0, 0), .36), MAIN); f.wear(H, slab((5.0 * m, 35.4, 4.2), .7, (5.2 * m, 39.8, 5.4), .04, (1 * m, 0, 0), .36), MAIN)
    f.wear(H, slab((0, 32.0, -2.6), .5, (0, 38.4, -.4), .9, (1, 0, 0), .4), MAIN); f.wear(H, slab((0, 38.4, -.4), .9, (0, 44.6, 2.6), .04, (1, 0, 0), .4), MAIN); f.wear(H, slab((0, 32.6, .6), .9, (0, 36.6, 4.0), .3, (1, 0, 0), .4), METAL)
    for k in range(15):
        a = math.radians(82 + 196 * k / 14); d = A(math.sin(a), 0, -math.cos(a)); h = 31.0 + .8 * (k % 2); L = 17 + 5 * r.random() - .5 * abs(k - 7); P = [A(0, h, .4) + d * 2.6, A(0, h - 1.6, 1.2) + d * 4.0, A(r.normal(0, .5), h - L * .5, 3.4) + d * 4.0, A(r.normal(0, 1.4), h - L * .8, 5.4) + d * 3.8, A(r.normal(0, 2.2), h - L, 8.4) + d * 3.2]; tube(f, "mane", [tuple(q) for q in P], (.8, 1.05, .85, .5, .03), SECOND, 5, tuple(d), .42)
    for s, m in SIDES:
        n = s + "_arm"; g = s + "_leg"; M = lambda x, y, z, m=m: (x * m, y, z); arm(f, m, s, long=3.4); leg(f, m, s)
        for k in range(4): o = A(5.6 + .45 * k, 24.2 - 1.05 * k, 0); f.wear(n, slab(M(*o), 2.1 - .15 * k, M(*(o + A(2.4, 1.1 - .5 * k, .3))), .9, (.5 * m, 1, 0), .36), MAIN if k % 2 == 0 else METAL); f.wear(n, slab(M(*(o + A(2.4, 1.1 - .5 * k, .3))), .9, M(*(o + A(4.4, 2.6 - 1.2 * k, .9))), .04, (.5 * m, 1, 0), .36), MAIN if k % 2 == 0 else METAL)
        f.wear(n, minus(cone(M(6, 17.0, .1), 1.6, M(6, 13.4, -.1), 1.25), cone(M(6, 17.4, .1), 1.25, M(6, 13, -.1), .85)), METAL); f.wear(n, slab(M(7.2, 13.4, .6), .85, M(7.9, 18.6, 1.8), .75, (.2, 0, .1), .22), MAIN); f.wear(n, slab(M(7.9, 18.6, 1.8), .75, M(8.6, 23.4, 4.0), .04, (.2, 0, .1), .22), MAIN)                # a blade off each forearm
        for y in (17.0, 14.6): f.wear(n, band(M(6, y, .05), 1.8, .3), LINING)
        f.wear(g, slab(M(2.4, 11.6, -1.70), 1.3, M(2.2, 7.6, -2.00), .8, (.5 * m, 0, -1), .45), MAIN); f.wear(g, slab(M(2.05, 7.4, -2.05), .9, M(2.05, 2.0, -1.25), .6, (0, 0, -1), .6), MAIN); f.wear(g, slab(M(2.05, 7.2, -2.0), .3, M(2.05, 10.2, -3.4), .03, (1, 0, 0), .3), MAIN)
    return f

def hakuyoku(t):
    """White, and not the kind that's clean: the kind that's left when everything else has been burnt off. Four wings, and a ring that came apart over it and stayed there."""
    f = frame(t); r = np.random.default_rng(89)
    if t:
        trunk(f, 1.0, 2.65)
        for m, n in ((1, "wing_l"), (-1, "wing_r")):
            for J, k1, L0, L1, w in (([(1.5, 22.2, 3.0), (6.6, 29.8, 7.0), (12.6, 37.4, 7.4), (18.4, 40.6, 5.4)], 17, 9, 12, 1.3), ([(1.6, 19.6, 3.0), (7.2, 21.0, 7.2), (13.0, 20.0, 8.0), (17.6, 16.6, 7.0)], 13, 6, 8, 1.15)):
                J = [A(x * m, y, z) for x, y, z in J]; up = L0 == 9; tube(f, n, [tuple(q) for q in J], (.95, .95, .7, .2), METAL, 8); q = np.array(curve([tuple(v) for v in J], 24)); fl = tuple(unit(A(-.3 * m, .1, 1.0)))
                for k in range(k1): u = k / (k1 - 1); o = q[min(len(q) - 1, int((.05 + .95 * u) * (len(q) - 1)))]; d = unit(A((.20 + .80 * u ** 1.4) * m, (-1.0 + .75 * u ** 1.8) if up else (-1.0 + .30 * u), .20)); plume(f, n, o, o + d * (L0 + L1 * math.sin(math.pi * (.16 + .70 * u))), w, fl, MAIN, k % 5 == 2)
                for k in range(k1 - 4): u = k / (k1 - 5); o = q[min(len(q) - 1, int((.08 + .92 * u) * (len(q) - 1)))] + A(0, .2, -.5); d = unit(A((.25 + .7 * u) * m, -1.0 + .5 * u, .12)); plume(f, n, o, o + d * (4.6 + 2.6 * math.sin(math.pi * u)), w * .9, fl, LINING if k % 2 else MAIN)
        for m, n in ((1, "coat_l"), (-1, "coat_r")):
            f.wear("body", slab((.35 * m, 22.6, -3.0), .8, (3.8 * m, 22.6, -2.0), 1.0, (.2 * m, .15, -1), .42), MAIN); f.wear("body", slab((.3 * m, 20.4, -3.5), .8, (3.4 * m, 20.0, -2.4), .8, (.2 * m, 0, -1), .42), MAIN); f.wear("body", slab((.12 * m, 23.2, -3.4), .2, (.12 * m, 14.0, -3.2), .2, (0, 0, -1), .3), METAL)
            for k in range(4): x = .8 + .95 * k; z = -2.8 + .36 * k * k; a, b = A(x * m, 13.8, z), A((x + .5 + .25 * k) * m, 4.0 + .8 * k, z - .8 + .3 * k); f.wear(n, slab(tuple(a), .95, tuple(b), 1.15, (.28 * k * m, .05, -1), .22), SECOND); f.wear(n, slab(tuple(b + A(0, .5, 0)), 1.2, tuple(b - A(0, .1, 0)), 1.2, (.28 * k * m, .05, -1), .3), METAL)
        for k in range(6): x = -2.6 + 1.04 * k; a, b = A(x, 13.8, 2.6 - .08 * abs(x)), A(x * 1.7, 1.8, 6.2); f.wear("coat_b", slab(tuple(a), 1.0, tuple(b), 1.5, (0, .3, 1), .22), SECOND); f.wear("coat_b", slab(tuple(b + (a - b) * .05), 1.5, tuple(b), 1.5, (0, .3, 1), .3), METAL)
        for k in range(16): a = math.radians(52 + 256 * k / 15); d = A(math.sin(a), 0, -math.cos(a) * .85); f.wear("body", slab(tuple(d * 1.8 + A(0, 23.7, .2)), .55, tuple(d * 3.0 + A(0, 26.4 + .7 * (k % 2), .5)), .1, tuple(d), .28), MAIN)
        f.wear("body", flat(cone((0, 14.3, 0), 3.35, (0, 13.2, 0), 3.45), .78), METAL); f.wear("body", ball((0, 13.8, -2.8), (.9, .9, .5)), METAL); f.light("body", ball((0, 13.8, -3.15), (.5, .5, .4))); return f
    H = "head"; f.flesh(H, cone((0, 23.4, .1), 1.2, (0, 24.6, .1), 1.3))
    for k in range(7):                                                                             # the ring, in seven, and no two of them quite where they belong
        a0 = 2 * math.pi * k / 7 + .1; R = 6.6 + .5 * r.normal(); tilt = lambda a, R: (R * math.sin(a), 38.6 + .9 * math.cos(a) + .5 * math.sin(k * 2.1), 1.4 - R * math.cos(a)); P = [tilt(a0 + .68 * j / 5, R) for j in range(6)]
        for j in range(5): f.wear(H, cone(P[j], .42 - .05 * abs(j - 2), P[j + 1], .42 - .05 * abs(j - 1.5)), METAL)
        c = A(*P[2]); o = unit(c - A(0, 38.6, 1.4)); f.wear(H, cone(tuple(c), .3, tuple(c + o * (2.6 if k % 2 else 1.4)), .03), METAL)
    for m in (1, -1):
        for k in range(3): plume(f, H, (4.6 * m, 30.6 - 1.3 * k, .4 + .7 * k), ((8.0 - .8 * k) * m, 34.4 - 2.6 * k, 5.4 + .6 * k), .95, (m, .3, 0), MAIN if k % 2 == 0 else LINING)
        f.wear(H, slab((4.7 * m, 31.2, -1.0), .5, (.5 * m, 32.9, -4.7), .35, (0, .5, -1), .4), METAL)
    f.wear(H, slab((0, 32.2, -4.8), .45, (0, 35.6, -4.9), .03, (0, 0, -1), .35), METAL)
    for s, m in SIDES:
        n = s + "_arm"; g = s + "_leg"; M = lambda x, y, z, m=m: (x * m, y, z); arm(f, m, s, claw=METAL, long=1.5); leg(f, m, s, toes=0)
        for k in range(3): f.wear(n, both(minus(ball(M(6.0 + .25 * k, 22.9 - 1.5 * k, 0), (2.5 - .2 * k, 1.9, 2.4 - .15 * k), (0, 0, 15 * m)), ball(M(5.5 + .25 * k, 22.1 - 1.5 * k, 0), (1.9, 1.7, 1.9), (0, 0, 15 * m))), above(22.0 - 1.5 * k)), MAIN if k % 2 == 0 else METAL)
        for k in range(4): plume(f, n, M(6.6, 23.6 - .3 * k, -1.4 + .9 * k), M(9.6 - .3 * k, 25.0 - 1.3 * k, -1.6 + 1.5 * k), .8, (.3 * m, 1, 0), LINING if k % 2 else MAIN)
        f.wear(n, minus(cone(M(6, 17.2, .1), 1.65, M(6, 13.3, -.1), 1.45), cone(M(6, 17.6, .1), 1.25, M(6, 13, -.1), .95)), MAIN); [f.wear(n, band(M(6, y, 0), 1.8, .25), METAL) for y in (17.1, 13.4)]; [plume(f, n, M(7.3, 14.2 + .9 * k, .5), M(9.2, 17.2 + 1.1 * k, 2.8), .55, (0, .3, 1), MAIN) for k in range(3)]
        f.wear(g, slab(M(2.05, 7.8, -2.15), .7, M(2.05, 2.0, -1.20), .75, (0, 0, -1), .6), MAIN); f.wear(g, slab(M(2.05, 7.4, -2.35), .45, M(2.05, 10.0, -2.9), .03, (0, 0, -1), .4), METAL); f.wear(g, ball(M(2.05, 1.0, -.7), (1.3, 1.05, 2.5)), MAIN); [plume(f, g, M(3.2, 2.4 + .9 * k, .6), M(4.8, 5.0 + 1.1 * k, 2.6), .5, (.3, .3, 1), LINING if k % 2 else MAIN) for k in range(2)]
    return f

def gattai(t):
    """Two that shared a body for years, and have stopped taking turns. The left half's the one with the mask. There's only one horn, because there's only one of them now."""
    f = frame(t); r = np.random.default_rng(97)
    if t:
        trunk(f, 1.02, 2.75)
        for k in range(4): y = 20.4 - 1.3 * k; tube(f, "body", [(.9, y - .5, -3.0 + .1 * k), (2.9, y, -2.1), (3.4, y + .5, -.1), (2.3, y + 1.0, 2.1)], (.2, .36, .34, .14), MAIN, 5)
        f.wear("body", slab((.6, 22.4, -3.1), .9, (3.9, 22.8, -1.8), 1.0, (.2, .2, -1), .45), MAIN); f.wear("body", slab((.5, 20.9, -3.5), .5, (3.3, 21.2, -2.4), .6, (.2, 0, -1), .4), MAIN)
        for k in range(4): f.wear("body", slab((-.4, 22.5 - 1.9 * k, -3.45 + .16 * k), .85, (-3.8 + .2 * k, 22.9 - 1.9 * k, -2.2 + .1 * k), .95, (-.35, .3, -1), .42), SECOND)
        for k in range(8): y = 23.4 - 1.35 * k; f.wear("body", cone((0, y, 2.2), .5, (0, y + 1.3, 4.2 - .14 * k), .04), MAIN if k % 2 else SECOND)
        for k in range(4): x = .8 + .95 * k; z = -2.75 + .36 * k * k; strip(f, "coat_l", (x, 13.7, z), (x + .6 + .3 * k, 5.6 + 1.6 * r.random(), z - .8 + .3 * k), 1.0, (.28 * k, 0, -1), MAIN, -.3); q = A(-x - .6 - .3 * k, 5.0 + .4 * k, z - .8 + .3 * k); f.wear("coat_r", slab((-x, 13.7, z), .95, tuple(q), 1.1, (-.28 * k, 0, -1), .26), SECOND); f.wear("coat_r", slab(tuple(q + A(0, .5, 0)), 1.15, tuple(q), 1.15, (-.28 * k, 0, -1), .32), METAL)
        for k in range(7): x = -3.0 + 1.0 * k; strip(f, "coat_b", (x, 13.7, 2.6 - .1 * abs(x)), (x * 1.8, 1.2 + (2.6 * r.random() if x > 0 else .4), 5.6), 1.15, (0, .2, 1), MAIN if x > 0 else SECOND, .6, x > 0)
        f.wear("body", flat(cone((0, 14.2, 0), 3.4, (0, 13.1, 0), 3.5), .78), METAL)
        f.wear("wing_l", slab((1.6, 22.2, 2.6), .8, (7.6, 28.6, 8.6), .9, (.4, -.3, 1), .3), MAIN); [f.wear("wing_l", slab((3.0 + 1.6 * k, 23.6 + 1.7 * k, 4.0 + 1.5 * k), .7, (6.4 + 2.6 * k, 18.8 + 2.2 * k, 7.6 + 1.6 * k), .04, (.4, -.1, 1), .24), MAIN) for k in range(4)]; f.wear("wing_l", cone((7.4, 28.4, 8.4), .8, (10.8, 34.4, 9.6), .04), MAIN)          # half a wing, on the half that would have one
        f.cut(both(slab((0, 25, -2.2), .09, (0, 12.6, -2.4), .09, (0, 0, -1), 1.6), lambda p: p[:, 2])); f.light("body", slab((0, 23.6, -1.75), .3, (0, 14.4, -1.75), .3, (0, 0, -1), .3)); return f
    H = "head"; f.flesh(H, cone((0, 23.6, .1), 1.3, (0, 26.4, .1), 1.45)); right, left = (lambda p: p[:, 0] + .07), (lambda p: .07 - p[:, 0])
    f.wear(H, both(ball((0, 28.8, .2), (3.3, 3.7, 3.7)), left), MAIN); f.wear(H, both(ball((0, 28.8, .2), (3.3, 3.7, 3.7)), right), SECOND); f.light(H, slab((0, 32.0, -2.6), .5, (0, 25.0, -2.9), .5, (0, 0, -1), .35))
    f.wear(H, slab((.6, 30.4, -3.5), .5, (3.1, 31.0, -1.6), .6, (0, .3, -1), .7), MAIN); f.wear(H, slab((1.6, 27.8, -3.2), .7, (3.2, 26.0, -.6), .5, (1, 0, -.7), .6), MAIN); f.wear(H, both(ball((0, 25.8, -1.5), (2.3, 1.7, 2.6)), left), MAIN); f.wear(H, both(ball((0, 25.8, -1.4), (2.2, 1.6, 2.4)), right), SECOND)
    f.wear(H, slab((-.5, 31.6, -3.3), .4, (-3.4, 29.0, -1.6), .6, (-.6, .2, -1), .5), METAL); f.wear(H, slab((-3.3, 29.0, -1.4), .8, (-1.0, 25.0, -3.5), .35, (-.8, 0, -1), .45), METAL)
    for m in (1, -1): f.cut(ball((1.45 * m, 29.0, -3.8), (1.05, .5 if m > 0 else .22, 1.5), (0, 0, 18 * m))); f.light(H, ball((1.45 * m, 28.95, -2.75), (.6, .42, .4)))
    for k in range(6): x = .3 + .38 * k; z = -4.05 + .1 * k * k; f.wear(H, cone((x, 26.3, z), .22, (x, 25.3, z + .05), .03), MAIN); f.wear(H, cone((x + .17, 25.0, z + .3), .2, (x + .17, 25.95, z + .3), .03), MAIN)
    P = [(.2, 32.0, -2.6), (.6, 35.4, -4.4), (.4, 39.4, -3.8), (-.2, 43.2, -.6), (-.5, 45.4, 3.4)]; tube(f, H, P, (1.25, 1.1, .85, .5, .04), MAIN, 8); q = np.array(curve(P, 12))
    for k in range(6): c, e = q[4 + 5 * k], q[5 + 5 * k]; d = unit(e - c); f.wear(H, cone(tuple(c - d * .18), 1.24 - .13 * k, tuple(c + d * .18), 1.24 - .13 * k), SECOND)
    for k in range(17): a = math.radians(74 + 212 * k / 16); d = A(math.sin(a), 0, -math.cos(a)); h = 31.0 + .9 * (k % 2); L = 13.5 + 4 * r.random() - .5 * abs(k - 8); P = [A(0, h, .4) + d * 2.7, A(0, h - 1.4, .9) + d * 4.1, A(r.normal(0, .3), h - L * .5, 2.0) + d * 4.3, A(r.normal(0, .8), h - L, 3.2) + d * 4.2]; tube(f, "mane", [tuple(v) for v in P], (.85, 1.0, .8, .04), SECOND if d[0] > 0 else MAIN, 5, tuple(d), .42)     # each has the other's hair
    for s, m in SIDES:
        n = s + "_arm"; g = s + "_leg"; M = lambda x, y, z, m=m: (x * m, y, z); w = m > 0; arm(f, m, s, (1.95, 1.5, 1.4, 1.5, 1.1) if w else (1.75, 1.35, 1.2, 1.3, .95), claw=SECOND if w else METAL, long=4.0 if w else 1.6); leg(f, m, s, claw=SECOND if w else METAL)
        if w:
            for k in range(2): f.wear(n, both(minus(ball(M(6.0 + .3 * k, 22.9 - 1.6 * k, 0), (2.6 - .2 * k, 2.1, 2.5 - .15 * k), (0, 0, 16 * m)), ball(M(5.5 + .3 * k, 22.1 - 1.6 * k, 0), (2.0, 1.8, 2.0), (0, 0, 16 * m))), above(22.0 - 1.6 * k)), MAIN)
            for k in range(3): f.wear(n, cone(M(6.6 + .7 * k, 24.2 - .8 * k, -.9 + 1.0 * k), .6, M(9.0 + .8 * k, 28.2 - 2.0 * k, -.8 + 2.0 * k), .03), MAIN); f.wear(n, slab(M(7.3, 13.8 + 1.2 * k, .5), .45, M(9.2, 15.8 + 1.4 * k, 2.2), .03, (0, .3, 1), .5), MAIN)
            f.wear(g, slab(M(2.05, 7.8, -2.15), .9, M(2.05, 2.1, -1.15), .6, (0, 0, -1), .55), MAIN); f.wear(g, cone(M(2.05, 7.2, -1.7), .55, M(2.05, 9.8, -3.0), .03), MAIN)
        else:
            for k in range(4): f.wear(n, slab(M(5.4 + .4 * k, 24.0 - 1.5 * k, 0), 2.2 - .1 * k, M(7.9 + .1 * k, 22.8 - 1.5 * k, 0), 1.8, (.6 * m, 1, 0), .34), SECOND if k % 2 == 0 else METAL)
            f.wear(n, minus(cone(M(6, 17.2, .1), 1.7, M(6, 13.3, -.1), 1.4), cone(M(6, 17.6, .1), 1.25, M(6, 13, -.1), .9)), SECOND); [f.wear(n, band(M(6, y, 0), 1.85, .25), METAL) for y in (17.1, 15.2, 13.4)]
            f.wear(g, slab(M(2.05, 7.8, -2.15), .9, M(2.05, 2.1, -1.15), .8, (0, 0, -1), .55), SECOND); f.wear(g, slab(M(2.05, 7.9, -1.95), .7, M(2.05, 7.2, -2.0), .7, (0, 0, -1), .55), METAL); f.wear(g, slab(M(2.7, 11.6, -1.40), 1.5, M(2.7, 8.4, -1.60), 1.2, (.6 * m, 0, -1), .4), SECOND)
    return f

UPPER = [(0, -1), (1.2, 4), (6, 12), (12, 18.5), (17.5, 21.4), (21.6, 20.6), (22.8, 17), (21.6, 12.6), (22.2, 8.6), (19.4, 5.4), (18.6, 2), (14.6, .4), (10.4, -1.4), (4, -2.4)]
LOWER = [(.2, -.6), (6, -.6), (12.4, -.4), (17.2, -2.4), (19.4, -6), (18.2, -9.4), (18.8, -12.6), (15.4, -14.4), (13.4, -17.6), (12.8, -23.4), (11.4, -25.2), (10.4, -22.6), (10.0, -17.2), (7.0, -15.0), (5.0, -11), (2.2, -7.4)]
EYES = ((14.6, 13.6, 3.7), (11.6, -8.2, 3.1), (7.2, 5.2, 1.7), (17.8, 6.2, 1.5), (12.0, -14.8, 1.2))
def wing_at(p, m):
    """Where a point is on that wing: out, up, and off it. It leans back, and it's bent a little, as if it had only just dried."""
    o = A(1.3 * m, 20.2, 3.2); q = p - o; a = math.radians(27); u = q[:, 0] * m * math.cos(a) + q[:, 2] * math.sin(a); w = -q[:, 0] * m * math.sin(a) + q[:, 2] * math.cos(a); return u, q[:, 1], w - .012 * (u - 11) ** 2 + 1.4 - .35 * np.sin(u * .9 + q[:, 1] * .3)
def cho(t):
    """What was inside. It has eyes on its wings, and they're the ones that see you."""
    f = frame(t)
    if t:
        trunk(f, .96, 2.45); U, V = lines(UPPER), lines(LOWER)
        for m, n in ((1, "wing_l"), (-1, "wing_r")):
            def both_(p, m=m): u, v, w = wing_at(p, m); d = np.minimum(U(u, v), V(u, v)); return np.maximum(d, np.abs(w) - .16 - .10 * np.clip(-d, 0, 1)) * .8
            f.wear(n, both_, SECOND)
            for (x, y) in ((6, 12), (12, 18.5), (17.5, 21.4), (22, 16.6), (21.6, 8.6), (17, 1.6), (16.8, -2.6), (18.0, -9.4), (13.4, -17.0), (11.6, -24), (6.8, -14.4)):                  # the veins in it
                def vein(p, m=m, x=x, y=y): u, v, w = wing_at(p, m); L = math.hypot(x, y); s = np.clip((u * x + v * y) / L / L, 0, 1); return np.hypot(np.hypot(u - s * x, v - s * y - .8 * np.sin(math.pi * s)), w) - .34 + .24 * s
                f.wear(n, vein, MAIN)
        for m, n in ((1, "coat_l"), (-1, "coat_r")):
            f.wear("body", slab((.35 * m, 22.6, -3.0), .8, (3.7 * m, 22.6, -2.0), 1.0, (.2 * m, .15, -1), .42), MAIN); f.wear("body", slab((.35 * m, 20.6, -3.4), .7, (3.3 * m, 20.2, -2.4), .8, (.2 * m, 0, -1), .42), MAIN); [f.wear("body", slab((.2 * m, 18.8 - 1.5 * k, -3.0), .55, (2.7 * m, 19.2 - 1.5 * k, -2.2), .6, (0, .3, -1), .4), MAIN) for k in range(3)]
            for k in range(4): x = .8 + .95 * k; z = -2.7 + .34 * k * k; plume(f, n, (x * m, 13.8, z), ((x + .7 + .35 * k) * m, 5.0 + 1.1 * k, z - .8 + .3 * k), 1.3, (.28 * k * m, .05, -1), LINING if k % 2 else MAIN)
        for k in range(5): x = -2.4 + 1.2 * k; plume(f, "coat_b", (x, 13.8, 2.5), (x * 2.0, 2.2 + 1.2 * abs(k - 2), 6.0), 1.7, (0, .3, 1), LINING if k % 2 else MAIN)
        r = np.random.default_rng(101)
        for ring in range(2):                                                                      # fur, round the neck
            for k in range(22): a = math.radians(28 + 304 * (k + .5 * ring) / 21.5); d = A(math.sin(a), 0, -math.cos(a) * .85); L = 2.4 + .8 * r.random(); f.wear("body", slab(tuple(d * 1.6 + A(0, 24.2 - .3 * ring, .2)), .55, tuple(d * (3.3 + .3 * ring) + A(0, 24.6 - L * (.4 + .45 * ring), .3)), .05, tuple(d), .5), LINING)
        f.wear("body", flat(cone((0, 14.2, 0), 3.2, (0, 13.2, 0), 3.35), .78), METAL); f.wear("body", ball((0, 21.2, -3.6), (1.0, 1.3, .7)), METAL); f.light("body", ball((0, 21.2, -4.1), (.62, .85, .5))); return f
    H = "head"; f.flesh(H, cone((0, 23.4, .1), 1.2, (0, 24.6, .1), 1.3))
    for m in (1, -1):
        P = [(1.4 * m, 32.0, -3.6), (3.0 * m, 36.6, -5.6), (6.0 * m, 40.8, -4.8), (9.6 * m, 42.2, -1.6), (11.6 * m, 40.6, 1.6)]; tube(f, H, P, (.42, .36, .3, .24, .16), MAIN, 8); q = np.array(curve(P, 12))
        for k in range(13): c = q[6 + 3 * k]; L = 2.3 * math.sin(math.pi * (.15 + .8 * k / 12)); f.wear(H, slab(tuple(c), .3, tuple(c + A(-.2 * m, -L, .5)), .04, (m, 0, .4), .16), LINING); f.wear(H, slab(tuple(c), .3, tuple(c + A(.5 * m, L * .7, .4)), .04, (m, 0, .4), .16), LINING)
        f.wear(H, slab((.4 * m, 32.6, -4.6), .5, (4.7 * m, 30.4, -3.4), .3, (0, .4, -1), .35), METAL); f.wear(H, slab((4.7 * m, 31.0, -2.8), .9, (5.2 * m, 25.2, -1.6), .1, (m, 0, 0), .3), MAIN); f.wear(H, slab((4.8 * m, 30.8, .2), .9, (6.8 * m, 27.0, 5.0), .06, (m, 0, .2), .3), LINING)
    f.wear(H, ball((0, 32.6, -4.7), (.75, .95, .5)), METAL); f.light(H, ball((0, 32.6, -5.05), (.45, .6, .35)))
    for s, m in SIDES:
        n = s + "_arm"; g = s + "_leg"; M = lambda x, y, z, m=m: (x * m, y, z); arm(f, m, s, (1.65, 1.25, 1.1, 1.2, .85), claw=MAIN, long=2.8); leg(f, m, s, (1.95, 1.4, 1.25, 1.15, .75), claw=MAIN)
        for k in range(3): f.wear(n, both(minus(ball(M(5.95 + .22 * k, 22.9 - 1.4 * k, 0), (2.35 - .2 * k, 1.8, 2.3 - .15 * k), (0, 0, 15 * m)), ball(M(5.5 + .22 * k, 22.1 - 1.4 * k, 0), (1.8, 1.6, 1.8), (0, 0, 15 * m))), above(22.0 - 1.4 * k)), MAIN if k != 1 else METAL)
        for k in range(5): a = -1.3 + .65 * k; o = A(6.0 * m, 24.0, 0) + A(1.3 * math.cos(a) * m, 0, 1.5 * math.sin(a)); f.wear(n, slab(tuple(o), .6, tuple(o + A((1.6 * math.cos(a) + .4) * m, .9, 1.5 * math.sin(a))), .05, (math.cos(a) * m, .8, math.sin(a)), .4), LINING)
        f.wear(n, minus(cone(M(6, 17.0, .1), 1.55, M(6, 13.3, -.1), 1.2), cone(M(6, 17.4, .1), 1.15, M(6, 13, -.1), .8)), MAIN); f.wear(n, slab(M(7.0, 13.6, .5), .7, M(8.4, 20.4, 3.0), .05, (.3, .1, .6), .2), LINING); [f.wear(n, band(M(6, y, 0), 1.7, .2), METAL) for y in (17.0, 13.4)]
        f.wear(g, slab(M(2.05, 7.7, -2.05), .85, M(2.05, 2.0, -1.15), .5, (0, 0, -1), .55), MAIN); f.wear(g, slab(M(2.05, 7.4, -2.25), .4, M(2.05, 9.8, -2.9), .03, (0, 0, -1), .4), METAL); f.wear(g, slab(M(2.7, 11.4, -1.40), 1.3, M(2.6, 8.4, -1.60), .9, (.6 * m, 0, -1), .4), MAIN); f.wear(g, slab(M(2.8, 3.0, .7), .5, M(4.2, 7.0, 3.0), .04, (.4, .2, .8), .2), LINING)
    return f
def cho_cocoon(t):
    """It isn't hiding. It's busy."""
    f = Dressed(.5); f.bone("body", None, (0, 24, 0)); f.flesh("body", ball((0, 15, 0), (3, 3, 3))); c = A(0, 15.6, .2)
    def egg(p, k=1.0): q = (p - c) / (A(9.4, 19.6, 8.4) * k); q[:, [0, 2]] /= np.clip(1 - .16 * q[:, 1:2], .6, 1.4); return (np.linalg.norm(q, axis=1) - 1) * 8.0 * k
    def silk(p): q = p - c; th = np.arctan2(q[:, 2] / 8.4, q[:, 0] / 9.4); y = q[:, 1]; return .22 * np.abs(np.sin(th * 3 + y * .52)) + .20 * np.abs(np.sin(th * 4 - y * .71 + 1)) + .12 * np.sin(th * 11 + y * 1.9) + .22 * noise3(p, 5, 41, 2)
    gap = lambda p: .20 - 3.0 * np.abs(noise3(p * A(1, .55, 1), 6.5, 47, 2)); f.wear("body", lambda p: np.maximum(np.maximum(egg(p) - silk(p), np.minimum(gap(p), egg(p) + .9)), .05 - p[:, 1]) * .75, MAIN); f.light("body", lambda p: np.maximum(egg(p, .955), .1 - p[:, 1]) * .8)
    r = np.random.default_rng(103)
    for k in range(9): a = 2 * math.pi * k / 9 + r.normal(0, .15); h = 5 + 16 * r.random(); b = A(math.cos(a), 0, math.sin(a)); tube(f, "body", [tuple(b * A(8.6, 0, 7.8) + A(0, h, 0)), tuple(b * 11.6 + A(0, h * .55, 0)), tuple(b * (14.5 + 2 * r.random()) + A(0, .15, 0))], (.5, .26, .5), SECOND, 5)     # threads, to whatever it could reach
    return f

# flesh (dark, light), then main, second, metal, lining, and the light in the cracks
LOOK = {"vasto_lorde": (((168, 170, 172), (250, 250, 246)), ((176, 172, 162), (255, 253, 244)), ((18, 26, 24), (74, 96, 88)), ((40, 44, 46), (132, 140, 140)), ((16, 62, 46), (120, 224, 164)), (120, 255, 180)),
 "hell": (((20, 16, 18), (74, 62, 62)), ((14, 12, 14), (88, 76, 76)), ((66, 14, 8), (178, 56, 30)), ((60, 56, 60), (188, 182, 186)), ((124, 30, 4), (255, 146, 54)), (255, 126, 40)),
 "segunda": (((14, 18, 38), (70, 84, 136)), ((8, 12, 30), (62, 80, 142)), ((168, 172, 190), (252, 253, 255)), ((54, 84, 116), (190, 232, 252)), ((18, 30, 92), (92, 126, 236)), (140, 180, 255)),
 "saigo": (((7, 9, 15), (44, 52, 72)), ((70, 80, 98), (236, 244, 252)), ((8, 9, 16), (54, 60, 84)), ((34, 38, 48), (138, 150, 170)), ((104, 14, 26), (232, 66, 74)), (196, 230, 255)),
 "hakuyoku": (((184, 180, 176), (255, 253, 248)), ((176, 182, 200), (255, 255, 255)), ((160, 150, 134), (250, 242, 222)), ((116, 76, 24), (255, 222, 132)), ((104, 146, 190), (212, 238, 255)), (255, 236, 170)),
 "gattai": (((96, 94, 100), (232, 230, 230)), ((172, 166, 160), (255, 252, 244)), ((14, 12, 20), (78, 72, 92)), ((104, 62, 20), (250, 192, 98)), ((90, 30, 20), (230, 110, 60)), (255, 168, 74)),
 "cho": (((140, 126, 162), (248, 238, 252)), ((30, 14, 44), (126, 78, 150)), ((60, 20, 84), (214, 120, 210)), ((120, 88, 36), (246, 214, 140)), ((120, 110, 150), (246, 236, 255)), (255, 170, 240))}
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
        elif e == "saigo":                                                                         # the grain of a folded blade, and its edge
            grain = np.sin((y * 1.1 + .7 * p[:, 0] + 2.4 * noise3(p * A(1, .5, 1), 3.2, seed + 7, 3)) * 5.2); m = (kind == 1) & ((s == 0) | (s == 2)); c[m] = (c * (1 + .13 * grain)[:, None])[m]; edge_ = m * np.clip(-(f.dist(p - n * .3) + .28) / .2, 0, 1); c = mix(c, (250, 252, 255), .55 * edge_); lit = .7 * (kind == 0) * (1 - smooth(0, .025, crack)) * (big > .2)
        elif e == "hakuyoku": m = (kind == 1) & (s == 0); lit = .55 * (kind == 0) * (1 - smooth(0, .025, crack)); c = np.where(m[:, None], c * (1 + .05 * np.sin(y * 9 + p[:, 0] * 5))[:, None], c)
        elif e == "gattai":
            x = p[:, 0]; dark = smooth(.12, -.12, x) * (kind == 0); c = mix(c, A(12, 10, 18) + A(62, 56, 78) * np.clip(up, 0, 1)[:, None], dark); far = np.maximum(smooth(15.0, 11.4, y) * (ax > 4.6) * (y > 8), smooth(4.2, .6, y) * (ax < 4.4)); swap = np.where((x > 0)[:, None], A(26, 22, 34), A(226, 222, 216)); c = np.where((kind == 0)[:, None], mix(c, swap, .85 * far), c)          # and at the hands and feet, it's the other way round
            lit = np.exp(-(x / .16) ** 2) * (kind == 0) + .8 * (kind == 0) * (1 - smooth(0, .03, crack)) * smooth(1.8, .2, ax); face = (kind == 1) & (s == 0) & (y > 24.4) & (y < 32) & (p[:, 2] < -.8) & (x > 0) & (ax < 3.6); eye = np.hypot((ax - 1.5) / 1.35, (y - 28.95) / .85); c = np.where(face[:, None], mix(c, (24, 18, 26), np.clip(np.maximum(smooth(1.5, .85, eye), .85 * np.exp(-((y - 25.8) / .15) ** 2) * (p[:, 2] < -2)), 0, 1)), c)
        elif e == "cho":
            w = (kind == 1) & (s == 1); mm = np.where(p[:, 0] > 0, 1.0, -1.0); u = np.zeros(len(p)); v = np.zeros(len(p))
            for q in (1, -1): z_ = mm == q; a_ = wing_at(p[z_], q); u[z_], v[z_] = a_[0], a_[1]
            d = -np.minimum(lines(UPPER)(u, v), lines(LOWER)(u, v)); R = np.hypot(u, v) / 26; C = mix(mix(np.broadcast_to(A(255, 206, 150), p.shape), (232, 96, 186), smooth(.12, .55, R)), (74, 34, 150), smooth(.45, .95, R)); C = C * (1 + .10 * np.sin(np.arctan2(v, u) * 60) + .10 * noise3(p, 1.6, seed + 9, 3))[:, None]; band = smooth(2.6, 1.5, d); C = mix(C, (22, 8, 40), band); dots = band * smooth(.42, .22, np.hypot((np.arctan2(v, u) * 9.0) % 1 - .5, (d - 1.15) * .55)); C = mix(C, (255, 226, 250), dots); glow_ = .8 * dots
            for ex, ey, er in EYES:
                h = np.hypot(u - ex, v - ey) / er; C = mix(C, (24, 8, 40), smooth(1.12, 1.0, h)); C = mix(C, (255, 214, 130), smooth(.95, .86, h)); C = mix(C, (60, 190, 220), smooth(.72, .62, h)); C = mix(C, (14, 6, 30), smooth(.45, .38, h)); hi = np.hypot(u - ex + .16 * er, v - ey - .18 * er) / er; C = mix(C, (255, 255, 255), smooth(.15, .09, hi)); glow_ = np.maximum(glow_, .75 * smooth(.95, .86, h) * smooth(.40, .5, h) + smooth(.15, .09, hi))
            c = np.where(w[:, None], C, c); g = np.where(w[:, None], C * (.12 + .8 * glow_)[:, None], g); lit = .4 * (kind == 0) * (1 - smooth(0, .025, crack))
            if getattr(f, "silk", False): th = np.arctan2(p[:, 2], p[:, 0]); c = mix(np.broadcast_to(A(188, 170, 200), p.shape), (255, 248, 253), np.clip(up + .16 + .22 * np.sin(th * 3 + y * .52) * np.sin(th * 4 - y * .71) + .10 * np.sin(th * 26 + y * 4) + .1 * fine, 0, 1)); lit = np.zeros(len(p))
        elif e == "hell": lit = pale * (1 - smooth(0, .05, crack)) * smooth(-.6, .5, big + .3)
        else:
            lit = .8 * (kind == 0) * (1 - smooth(0, .03, crack)) * (big > .1); h = np.hypot(p[:, 0], y - 17.4); c = np.where(((kind == 0) & (h < 1.9) & (ax < 2.4) & (y > 14) & (y < 21))[:, None], mix(c, (6, 8, 18), smooth(1.7, 1.0, h)), c)
        c = mix(c, L[5], .85 * lit); g += (lit * 235)[:, None]; m = kind == 2; c[m] = 255; g[m] = L[5] if e == "wild" or getattr(f, "silk", False) else 255; return c, g
    return go
BOX = {"vasto_lorde": ((-5.6, .5, -5.2), (5.6, 29, 23)), "hell": ((-16, .5, -5.4), (16, 28.6, 12.5)), "segunda": ((-27, .5, -5.2), (27, 37.5, 13)),
 "vasto_lorde_limbs": ((-11, -.4, -6.8), (11, 42.4, 9.4)), "hell_limbs": ((-12, -.4, -6.8), (12, 38.6, 6)), "segunda_limbs": ((-11.6, -.4, -6.6), (11.6, 43.6, 14.6)),
 "saigo": ((-8.5, .3, -5.6), (8.5, 28.4, 8.6)), "saigo_limbs": ((-12, -.4, -6.8), (12, 45.4, 13)), "hakuyoku": ((-32, .5, -5.4), (32, 45, 14)), "hakuyoku_limbs": ((-12, -.4, -9.8), (12, 41.8, 10.6)),
 "gattai": ((-7, .5, -5.4), (12.6, 35.2, 12.6)), "gattai_limbs": ((-11, -.4, -7), (12.6, 46.2, 9.6)), "cho": ((-24.6, -5.6, -5.4), (24.6, 42.4, 18)), "cho_limbs": ((-12.6, -.4, -7), (12.6, 43.6, 8)), "cho_cocoon": ((-17.6, -.2, -17.6), (17.6, 37, 17.6))}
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
        e = a.replace("_limbs", "").replace("_cocoon", ""); t = e == a; f = cho_cocoon(t) if a == "cho_cocoon" else globals()[e](t); f.silk = a == "cho_cocoon"; f.tidy = True; f.matte = False; span = max(np.subtract(*BOX[a][::-1])); d = sculpt(f, paint(e, f, 2300 + sum(map(ord, e))), *BOX[a], max(.12, span / 330), 13000, 1280, sys.argv[1] + "/assets/ssbleach/", "garb_" + a); [preview(d, f"/tmp/body_{a}_{y}.png", y, 460) for y in (24, 205)]
