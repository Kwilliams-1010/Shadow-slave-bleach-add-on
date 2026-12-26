"""Yamamoto and Aizen: flames, light, the black box, their text and guide pages. All original."""
import json, math, os, sys
import numpy as np, cv2
from world import entry

def tiled(seed, fx, fy, n, octaves=4):
    """Smooth noise that repeats both ways: a sum of waves with whole numbers of turns."""
    r = np.random.default_rng(seed); W, H = n; y, x = np.mgrid[0:H, 0:W]; x = x / W; y = y / H; out = np.zeros((H, W))
    for o in range(octaves):
        for _ in range(9): a, b = round(r.normal() * fx * 2 ** o), round(r.normal() * fy * 2 ** o); out += np.sin(2 * math.pi * (a * x + b * y + r.random())) / 1.75 ** o
    return out / out.std()
def ramp(h):
    """How hot it is, to a colour: deep red, orange, gold, nearly white."""
    k = np.array([0, 0.22, 0.45, 0.7, 1.0]); c = np.array([(120, 14, 4), (214, 48, 8), (255, 122, 22), (255, 204, 84), (255, 248, 214)], float)
    return np.stack([np.interp(h, k, c[:, i]) for i in range(3)], -1)
def png(p, rgb, a): cv2.imwrite(p, np.dstack([np.clip(rgb, 0, 255)[..., ::-1], np.clip(a, 0, 1) * 255]).astype(np.uint8))

def textures(t):
    S = 256; y, x = (np.mgrid[0:S, 0:S] + 0.5) / S; up = 1 - y                                  # sixteen frames of a sheet of fire that repeats sideways and in time
    slow, fast, lick = tiled(1, 1.3, 1.0, (S, S), 3), tiled(2, 2.6, 1.6, (S, S), 4), tiled(3, 1.6, 0.01, (S, S), 2); sheet = np.zeros((4 * S, 4 * S, 4))
    def at(n, dx, dy): return cv2.remap(np.tile(n, (2, 2)).astype(np.float32), ((x + dx) % 1 * S).astype(np.float32), ((y + dy) % 1 * S).astype(np.float32), cv2.INTER_LINEAR)
    for f in range(16):
        p = f / 16; sway = 0.045 * at(slow, 0, p) * up; n1 = at(slow, sway, p); n2 = at(fast, sway * 1.4, 2 * p); tall = 0.60 + 0.13 * at(lick, 0.1 * np.sin(2 * math.pi * p), 0) + 0.10 * np.sin(2 * math.pi * (x * 2 + p))
        d = (tall - up) * 2.3 + (0.17 + 0.34 * up) * n1 + (0.05 + 0.20 * up) * n2; heat = np.clip(d * (0.92 - 0.30 * up), 0, 1); a = np.clip(d / 0.20, 0, 1) ** 1.2 * np.clip(up / 0.05, 0, 1) * np.clip((1 - up) / 0.12, 0, 1)
        i, j = divmod(f, 4); sheet[i * S:(i + 1) * S, j * S:(j + 1) * S] = np.dstack([ramp(heat), a * (0.62 + 0.38 * heat) * 255])
    cv2.imwrite(t + "entity/fire.png", sheet[..., [2, 1, 0, 3]].clip(0, 255).astype(np.uint8))
    N = 96; yy, xx = (np.mgrid[0:N, 0:N] + 0.5) / N * 2 - 1
    for k in range(4):                                                                       # ragged scraps of flame, for sparks: no two edges alike
        n = tiled(20 + k, 1.4, 1.1, (N, N), 4); m = tiled(30 + k, 2.4, 1.8, (N, N), 3); u = (1 - yy) / 2; bend = (0.30 * np.sin(u * 3.4 + k * 1.7) + 0.10 * n) * u; w = 0.40 * np.sin(np.clip(u * 1.04, 0, 1) ** 0.55 * math.pi) ** 0.8; d = (w - np.abs(xx - bend)) / 0.36 + 0.30 * n * (0.3 + u) + 0.18 * m * (0.3 + u) - 0.10
        fade = np.clip((1 - np.hypot(xx, yy * 0.98)) / 0.35, 0, 1); a = np.clip(d / 0.75, 0, 1) ** 1.5 * fade; png(t + f"particle/flame_{k}.png", ramp(np.clip(d * 0.75 - 0.35 * u + 0.16, 0, 1)), a * 0.95)
    for k in range(3):                                                                       # splinters of a broken mirror
        r = np.random.default_rng(40 + k); ang = np.sort(r.uniform(0, 2 * math.pi, 5 if k else 4)); rad = r.uniform(0.45, 0.92, len(ang)); M = 4; big = np.zeros((N * M, N * M), np.uint8); cv2.fillPoly(big, [np.stack([(np.cos(ang) * rad * 0.62 + 1) / 2 * N * M, (np.sin(ang) * rad + 1) / 2 * N * M], 1).astype(np.int32)], 255)
        a = cv2.resize(big, (N, N), interpolation=cv2.INTER_AREA) / 255.0; edge = a - cv2.erode(a, np.ones((5, 5))); tone = 0.70 + 0.24 * np.clip(xx * 0.8 - yy * 0.7, -1, 1) + 0.5 * edge; png(t + f"particle/shard_{k}.png", np.repeat((tone * 255)[..., None], 3, 2), a * (0.62 + 0.38 * edge))
    S = 1024; yy, xx = (np.mgrid[0:S, 0:S] + 0.5) / S * 2 - 1; R = np.hypot(xx, yy); crack = np.abs(tiled(51, 3.2, 3.2, (S, S), 3)); fine = np.abs(tiled(52, 6.5, 6.5, (S, S), 3)); mask = tiled(53, 1.6, 1.6, (S, S), 2)   # ground split by heat
    k = np.clip(np.maximum(np.exp(-(crack / 0.085) ** 2), 0.75 * np.exp(-(fine / 0.075) ** 2)) * np.clip(0.92 + 0.22 * mask, 0, 1), 0, 1); glow = cv2.GaussianBlur(k.astype(np.float32), (0, 0), 11); fade = np.clip((1 - R + 0.05 * mask) / 0.30, 0, 1) ** 1.2
    heat = np.clip(0.9 * k * (0.55 + 0.6 * (1 - R)) + 0.35 * glow, 0, 1); a = np.clip(0.42 + 0.75 * k + 0.5 * glow, 0, 1) * fade; rgb = ramp(heat) * np.clip(1.5 * k + 1.3 * glow, 0, 1)[..., None] + np.array((22, 12, 10.0)) * (1 - np.clip(1.5 * k + 1.3 * glow, 0, 1))[..., None]; png(t + "entity/embers.png", rgb, a)
    S = 512; yy, xx = (np.mgrid[0:S, 0:S] + 0.5) / S * 2 - 1; R = np.hypot(xx, yy); A = np.arctan2(yy, xx); ln = lambda d, w: np.exp(-(d / w) ** 2)      # a ring of light with fine marks round it
    marks = ln(np.abs((A / (2 * math.pi) * 24) % 1 - 0.5), 0.10) * (R > 0.80) * (R < 0.885); beads = np.max([ln(np.hypot(xx - 0.72 * math.cos(q), yy - 0.72 * math.sin(q)), 0.022) for q in np.arange(8) * math.pi / 4], axis=0)
    a = np.clip(ln(R - 0.90, 0.016) + 0.75 * ln(R - 0.79, 0.008) + 0.30 * ln(R - 0.85, 0.06) + 0.7 * marks + beads + 0.35 * ln(R - 0.72, 0.006), 0, 1); png(t + "entity/ring.png", np.full((S, S, 3), 255.0), a)
    y, x = (np.mgrid[0:S, 0:S] + 0.5) / S; g = tiled(61, 2.0, 2.0, (S, S), 4); edge = np.minimum(np.minimum(x, 1 - x), np.minimum(y, 1 - y)); n1 = tiled(62, 3.0, 1.2, (S, S), 3)                       # the black box: night with a grain, violet along its edges
    png(t + "entity/coffin.png", np.array((13, 9, 20.0)) + np.array((26, 14, 44.0)) * np.clip(0.4 + 0.35 * g, 0, 1)[..., None], np.full((S, S), 0.94))
    lines = np.clip(ln(edge - 0.018, 0.010) + 0.55 * ln(edge - 0.05, 0.004) + 0.6 * ln(n1, 0.05) * np.clip(0.25 + 0.3 * g, 0, 1) + 0.35 * ln(edge, 0.05), 0, 1); png(t + "entity/coffin_glow.png", np.array((186, 118, 255.0)) * (0.7 + 0.6 * lines)[..., None], lines)

TEXT = {
 "item.ssbleach.ryujin_jakka": "Ryūjin Jakka", "memory.ssbleach.ryujin_jakka": "Ryūjin Jakka", "memory.ssbleach.ryujin_jakka.desc": "Dark steel with a heart that never cools. In Yamamoto's hands, whatever catches fire burns twice as long.",
 "item.ssbleach.kyoka_suigetsu": "Kyōka Suigetsu", "memory.ssbleach.kyoka_suigetsu": "Kyōka Suigetsu", "memory.ssbleach.kyoka_suigetsu.desc": "You're never quite sure where its edge is. In Aizen's hands, illusions last 40% longer.",
 "effect.ssbleach.bound": "Bound", "entity.ssbleach.decoy": "Decoy",
 "aspect.ssbleach.yamamoto": "Yamamoto", "aspect.ssbleach.yamamoto.desc": "The oldest fire there is. You burn what's in front of you, then what's around you, then everything else. Fire can't hurt you.",
 "aspect.ssbleach.yamamoto.flaw": "Burning Low", "aspect.ssbleach.yamamoto.flaw.desc": "Every fire you keep going drains 2% of your full essence a second, and hurts you once you've none left. In water or rain your fire does half damage.",
 "flaw.ssbleach.yamamoto": "Burning Low: your fires drain you, and water halves them.", "aspect.ssbleach.yamamoto.wet": "You're wet. Your fire is only half as strong.", "aspect.ssbleach.yamamoto.drained": "You've nothing left to burn but yourself.",
 "ability.ssbleach.flame_slash": "Flame Slash", "ability.ssbleach.flame_slash.desc": "Press to gather, press again to let go: a wide arc of fire that sets alight everything it passes through.",
 "ability.ssbleach.fire_wall": "Fire Wall", "ability.ssbleach.fire_wall.desc": "A wall of fire in front of you for 9 seconds. It burns whatever crosses it, and arrows don't make it through.", "ability.ssbleach.fire_wall.no_ground": "There's nowhere here for fire to stand.",
 "ability.ssbleach.burning_aura": "Burning Aura", "ability.ssbleach.burning_aura.desc": "For 10 seconds the ground splits around you, and everything within 5 blocks burns.",
 "ability.ssbleach.jokaku_enjo": "Jōkaku Enjō", "ability.ssbleach.jokaku_enjo.desc": "Shut everyone where you're looking inside a cage of fire for 8 seconds. It burns them the whole time, then it falls in.",
 "transformation.ssbleach.zanka_no_tachi": "Zanka no Tachi", "transformation.ssbleach.zanka_no_tachi.desc": "All the fire goes into the blade. Your sword burns straight through armor, and arrows turn to ash before they reach you.",
 "aspect.ssbleach.aizen": "Aizen", "aspect.ssbleach.aizen.desc": "They see what you want them to see. By the time they understand, it's already over.",
 "aspect.ssbleach.aizen.flaw": "Nothing Up Your Sleeve", "aspect.ssbleach.aizen.flaw.desc": "You do 40% less damage until an illusion works on someone. Then you do 25% more for 12 seconds.",
 "flaw.ssbleach.aizen": "Nothing Up Your Sleeve: weak until an illusion works.", "aspect.ssbleach.aizen.landed": "They believe it.",
 "ability.ssbleach.decoy": "Decoy", "ability.ssbleach.decoy.desc": "A copy of you walks out in front, and your enemies go for it instead of you. It shatters after 8 seconds, or when they break it.",
 "ability.ssbleach.kyoka_suigetsu": "Kyōka Suigetsu", "ability.ssbleach.kyoka_suigetsu.desc": "For 10 seconds, every enemy within 12 blocks takes its friends for you. One that's alone just loses you. Bosses see through it sooner.", "ability.ssbleach.kyoka_suigetsu.nobody": "There's nobody here to deceive.",
 "ability.ssbleach.bakudo": "Bakudō", "ability.ssbleach.bakudo.desc": "Bars of light pin the enemy you're looking at for 5 seconds, and it takes 25% more damage from you. Bosses are only slowed.", "ability.ssbleach.bakudo.nobody": "Look at the one you want to hold.",
 "ability.ssbleach.kurohitsugi": "Kurohitsugi", "ability.ssbleach.kurohitsugi.desc": "A black box closes over the place you're looking at. Then it folds in on whatever is inside.",
 "transformation.ssbleach.hogyoku_form": "Hōgyoku", "transformation.ssbleach.hogyoku_form.desc": "It heals you, and every 12 seconds it makes you stronger, four times over.", "transformation.ssbleach.hogyoku_form.grows": "The Hōgyoku stirs. (%s of 4)",
 "item.ssbleach.asauchi.path.yamamoto": "Fire that spreads: arcs, walls, a cage. Every fire you keep going drains you, and water halves it.", "item.ssbleach.asauchi.path.aizen": "Copies, lies and a black box. Weak until someone falls for an illusion, then stronger than anyone.",
}
BLADES = [
  entry("Yamamoto", "A rare Aspect: he burns ground and makes you fight on it. Fire can't hurt him.", "", "1. **Flame Slash** (Dormant): charge, then release a wide arc of fire.", "2. **Flash Step** (Awakened): dash where you look.", "3. **Fire Wall** (Ascended): burns whatever crosses it for 9 seconds, arrows too.", "4. **Burning Aura** (Transcendent): burns everything within 5 blocks for 10 seconds.", "5. **Jōkaku Enjō** (Supreme): a cage of fire where you're looking. After 8 seconds it falls in."),
  entry("Yamamoto: Burning Low", "His flaw. Every fire he keeps going (the wall, the aura and the cage) drains 2% of his full essence a second. His Bankai counts as half a fire. That's a little more than comes back, so one fire he can nearly afford and two he can't. At zero it hurts him instead.", "", "In water or rain his fire does half damage. Pick one fire at a time and stay dry."),
  entry("Aizen", "A rare Aspect: he makes his enemies do the work.", "", "1. **Decoy** (Dormant): a copy of you that enemies chase instead.", "2. **Flash Step** (Awakened): dash where you look.", "3. **Kyōka Suigetsu** (Ascended): enemies within 12 blocks attack each other for 10 seconds.", "4. **Bakudō** (Transcendent): pins the enemy you're looking at for 5 seconds.", "5. **Kurohitsugi** (Supreme): charge, and a black box crushes the place you're looking at.", "", "**Bosses see through Kyōka Suigetsu in about 3 seconds, and Bakudō only slows them.**"),
  entry("Aizen: Nothing Up Your Sleeve", "His flaw. He does 40% less damage until an illusion works: an enemy goes for the Decoy, or Kyōka Suigetsu catches one.", "", "Then he does **25% more for 12 seconds**. So start with a lie, and strike right after it."),
  entry("Ryūjin Jakka and Kyōka Suigetsu", "Memories that come with the Asauchi, and sometimes drop from Adjuchas and Shirotsuno.", "", "- **Ryūjin Jakka**, held by Yamamoto: whatever catches fire burns twice as long.", "- **Kyōka Suigetsu**, held by Aizen: illusions last 40% longer.", "", "Anyone else can use them as good swords."),
]
BANKAI = [
  entry("Zanka no Tachi", "Yamamoto's transformation, from Transcendent.", "", "- Your sword's blows ignore armor and set enemies alight", "- Your fire hits 30% harder", "- Arrows and other shots burn up before they reach you", "- 9 more attack damage and 4 more armor", "", "It costs 50 essence to start and 4.5 a second, on top of what your flaw takes. It lasts up to 50 seconds."),
  entry("Hōgyoku", "Aizen's transformation, from Transcendent.", "", "- Heals you every second", "- Every 12 seconds it grows, up to four times: 10% more damage and faster healing each time", "- 10% faster and 4 more armor", "", "It starts slowly, so use it early in a long fight. It costs 50 essence to start and 4 a second, and lasts up to a minute. Each ring of light behind you is one step."),
]
def build(res):
    p = os.path.join(res, "assets/ssbleach/particles"); os.makedirs(p, exist_ok=True)
    for n, k in (("flame", 4), ("shard", 3)): json.dump({"textures": [f"ssbleach:{n}_{i}" for i in range(k)]}, open(os.path.join(p, n + ".json"), "w"))
if __name__ == "__main__":
    t = sys.argv[1] + "/assets/ssbleach/textures/"; textures(t)
    im = lambda n, s, bg=(70, 60, 60): (lambda i: cv2.resize(i[..., :3] * (i[..., 3:] / 255.0) + np.array(bg) * (1 - i[..., 3:] / 255.0), s, interpolation=cv2.INTER_AREA))(cv2.imread(t + n, -1).astype(float))
    top = np.hstack([im("entity/fire.png", (700, 700)), im("entity/embers.png", (700, 700))]); row = np.hstack([im(f"particle/{n}.png", (140, 140)) for n in ("flame_0", "flame_1", "flame_2", "flame_3", "shard_0", "shard_1", "shard_2")] + [im("entity/ring.png", (140, 140)), im("entity/coffin.png", (140, 140)), im("entity/coffin_glow.png", (140, 140))]); cv2.imwrite("/tmp/el.png", np.vstack([top, row]))
