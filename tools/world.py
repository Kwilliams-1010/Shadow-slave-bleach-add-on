"""Hueco Mundo: block textures and models, the moon, terrain, spawns, loot, lore and the text that goes with them. All original."""
import json, math, os
import numpy as np, cv2
S = 128

TEXT = {
 "block.ssbleach.pale_sand": "Pale Sand", "block.ssbleach.pale_stone": "Pale Stone", "block.ssbleach.carved_pale_stone": "Carved Pale Stone", "block.ssbleach.pale_stone_pillar": "Pale Stone Pillar",
 "block.ssbleach.pale_stone_stairs": "Pale Stone Stairs", "block.ssbleach.pale_stone_slab": "Pale Stone Slab", "block.ssbleach.reishi_ore": "Reishi Ore", "block.ssbleach.dead_quartz": "Dead Quartz",
 "biome.ssbleach.white_desert": "White Desert", "dimension.ssbleach.hueco_mundo": "Hueco Mundo",
 "entity.ssbleach.lesser_hollow": "Lesser Hollow", "entity.ssbleach.winged_hollow": "Winged Hollow", "entity.ssbleach.grand_fisher": "Grand Fisher",
 "item.ssbleach.lesser_hollow_spawn_egg": "Lesser Hollow Spawn Egg", "item.ssbleach.winged_hollow_spawn_egg": "Winged Hollow Spawn Egg", "item.ssbleach.grand_fisher_spawn_egg": "Grand Fisher Spawn Egg",
 "entity.ssbleach.grand_fisher.near": "Something out there has noticed you.",
 "entity.ssbleach.grand_fisher.light": "A light is swaying somewhere in the dunes.",
 "entity.ssbleach.grand_fisher.beaten": "The light goes out. A sword with no name is left in your hands.",
 "item.ssbleach.garganta_key": "Garganta Key", "item.ssbleach.garganta_key.desc": "Hold right-click to open the way to Hueco Mundo, or back home. A hit closes it.",
 "item.ssbleach.garganta_key.broken": "The way snaps shut.", "item.ssbleach.garganta_key.rank": "The way won't open for you before you're Awakened.",
 "item.ssbleach.garganta_key.not_here": "It only opens from the Overworld or Hueco Mundo.",
 "item.ssbleach.asauchi": "Asauchi", "item.ssbleach.asauchi.desc": "A blade with no name yet. Right-click to let it change your Aspect.",
 "item.ssbleach.asauchi.choose": "Who will this blade make you?", "item.ssbleach.asauchi.pick": "Pick one to see what it costs.", "item.ssbleach.asauchi.take": "Take it up", "item.ssbleach.asauchi.leave": "Not yet", "item.ssbleach.asauchi.ask.lose": "You'll lose your current Aspect, %s, and its abilities. The new Aspect's Memory comes with it, and this is used up.",
 "item.ssbleach.asauchi.ask.none": "The new Aspect's Memory comes with it, and this is used up.",
 "item.ssbleach.asauchi.rank": "You have no soul core yet. Survive the First Nightmare, then try again.", "item.ssbleach.asauchi.same": "You already carry that Aspect.", "item.ssbleach.asauchi.refused": "The blade stays silent. Your soul won't take a new Aspect right now.",
 "item.ssbleach.asauchi.done": "The blade has a name now, and so do you: %s.",
}
def entry(t, *lines): return {"title": t, "lines": list(lines)}
CHAPTER = {"id": "ssbleach_hueco", "title": "Hueco Mundo", "icon": "ssbleach:garganta_key", "entries": [
  entry("Getting There", "Kill Lesser Hollows in the Overworld at night for Mask Shards. Craft four around an ender pearl to make a **Garganta Key**.", "", "Hold right-click for two and a half seconds. If something hits you, the way closes. You need to be **Awakened** or higher.", "", "Use the key again in the desert to go back to the spot you left."),
  entry("The White Desert", "It's always night here. Look for:", "", "- **White rock spires**, which hold Reishi Ore. You'll need an iron pickaxe.", "- **Dead quartz trees**, bare and brittle.", "- **Broken courts** of pale stone. Each has a chest, and the books in them tell what happened here."),
  entry("Hollows", "Every Hollow wears a mask, and the mask is its weak spot. **Hit it and you deal half again as much damage.**", "", "Ordinary Hollows leave **one small pile at the most**, and only when a player had a hand in it. It's gone after a minute, so pick it up.", "", "- **Lesser Hollow** (Dormant): runs on all fours and leaps. It comes to the Overworld at night too.", "- **Winged Hollow** (Awakened): circles overhead, then dives. Strike as it comes down.", "", "Both drop Mask Shards. Winged Hollows also drop Reishi Dust, and sometimes Menos Cloth."),
  entry("Grand Fisher", "Put down ten Hollows in the desert and a light starts swaying in the dunes. It isn't a lantern.", "", "- When it **rears up**, back away: it's about to swipe.", "- When it **crouches**, it's about to leap. Move sideways.", "- When it **digs**, watch the sand. The trail stops a moment before it comes up. Run then.", "- At half health it roars, calls two Hollows and gets faster.", "", "Everyone who fought it gets an Asauchi."),
  entry("The Asauchi", "A blade with no name. Right-click it, then choose an Aspect. Five of them come with a sword of their own, as a Memory:", "", "- **Ichigo** and Zangetsu: fast, heavy slashes", "- **Byakuya** and Senbonzakura: a cloud of petals you steer with your eyes", "- **Hitsugaya** and Hyōrinmaru: ice that stops things where they stand", "- **Yamamoto** and Ryūjin Jakka: fire that spreads and stays", "- **Aizen** and Kyōka Suigetsu: copies, lies and a black box", "", "Nine more fight with your own zanpakutō instead: see **Aspects by Rank**. You can choose an Aspect up to two ranks above your own soul.", "", "It replaces the Aspect you have now, so think first."),
 ]}

LORE = {
 "white_desert/count_of_nights": ("A Count of Nights", "a traveler", 5, ["Night 1. I have decided to count the nights, so that I know when to turn back.", "Night 1. I slept. The moon had not moved.", "Night 1. I slept again. I have eaten eleven meals. The moon has not moved.", "Night 1.\n\nI don't think I was counting nights."]),
 "white_desert/what_the_hollows_say": ("What the Hollows Say", "unsigned", 5, ["They used to talk. That's what the old ones say. A Hollow would tell you its name before it ate you. Some of them were proud.", "The ones I meet now only repeat one thing, very quietly, behind the mask. I got close enough to hear it once.", "It was a number, and it was going down."]),
 "white_desert/the_voice": ("The Voice in the Sand", "Third Watch, name scratched out", 4, ["It spoke to all of us at once. It wasn't loud. It used our own tongue and got the grammar perfect.", "It said: Aspirant, welcome. It said: prepare for your First Trial.", "Our captain laughed. He said we were already dead, so what could it try us with?", "He fell asleep standing up. When he woke he had a mask, and he did not know any of us."]),
 "white_desert/for_whoever_digs": ("For Whoever Digs Here", "a mason", 4, ["This court had eight pillars because there were eight of us. We cut one each.", "When one of us changed, we pulled their pillar down. That was the rule. It seemed kinder than a grave.", "If you find any still standing, then somebody got out. Or there was nobody left to pull."]),
 "grand_fisher/the_light": ("Do Not Follow the Light", "written on the back of a mask", 10, ["My brother saw it first. A lamp, he said, out past the spires. Somebody's camp.", "I told him that nobody camps here. He said it was swinging, the way a lamp does when a person is walking with it.", "It was the right height for a person. It was the right speed. It had learned that.", "It has a sword inside it. I saw the hilt when it opened its mouth. It swallowed the one who carried it, and the sword is still waiting for somebody to ask its name."]),
}

# ---- textures that repeat without a seam
def hills(seed, cells, aspect=1.0, octaves=4, n=S):
    r = np.random.default_rng(seed); y, x = np.mgrid[0:n, 0:n] / n; out = np.zeros((n, n))
    for o in range(octaves):
        for _ in range(7):
            fx, fy = round(r.normal() * cells * 2 ** o), round(r.normal() * cells * aspect * 2 ** o)
            out += np.sin(2 * math.pi * (fx * x + fy * y + r.random())) / 1.7 ** o
    return out / out.std()
def lit(height, strength=1.0):
    """Light from the upper left over a repeating height map."""
    gx, gy = np.roll(height, -1, 1) - np.roll(height, 1, 1), np.roll(height, -1, 0) - np.roll(height, 1, 0); return 1 + np.clip((gx + gy) * strength, -0.3, 0.3)
def paint(low, high, t): return np.array(low, float) + (np.array(high, float) - np.array(low, float)) * np.clip(t, 0, 1)[..., None]
def save(path, rgb, a=None):
    img = np.clip(rgb, 0, 255).astype(np.uint8)[..., ::-1]
    cv2.imwrite(path, img if a is None else np.dstack([img, (np.clip(a, 0, 1) * 255).astype(np.uint8)]))
def cells(seed, count, n=S):
    """Distance to the nearest and second nearest of some points, wrapping round, and which is nearest."""
    r = np.random.default_rng(seed); p = r.random((count, 2)) * n; y, x = np.mgrid[0:n, 0:n] + 0.5
    d = np.stack([np.hypot((x - a + n / 2) % n - n / 2, (y - b + n / 2) % n - n / 2) for a, b in p]); s = np.sort(d, 0); return s[0], s[1], d.argmin(0), r.random(count)
def stone_height():
    d1, d2, k, v = cells(4, 11); crack = np.exp(-((d2 - d1) / 1.3) ** 2) * (hills(12, 1.2, octaves=2) > -0.2)
    return 0.22 * hills(7, 1.4, 3.0) + 0.1 * hills(8, 6, 2.0, 2), cv2.GaussianBlur(np.tile(crack, (3, 3)), (0, 0), 0.7)[S:2 * S, S:2 * S], v[k]
def textures(out):
    y, x = np.mgrid[0:S, 0:S] / S; t2 = 2 * math.pi
    sand = np.sin(t2 * (5 * y + 0.16 * np.sin(t2 * x) + 0.07 * np.sin(t2 * (2 * x + y)))) * 0.35 + 0.14 * hills(1, 2)     # wind ripples
    fine = np.random.default_rng(2).normal(0, 1, (S, S))
    save(out + "pale_sand.png", paint((205, 206, 214), (238, 238, 240), 0.5 + 0.35 * sand) * (lit(sand, 0.27) + 0.012 * fine)[..., None])
    h, crack, tone = stone_height()
    rock = paint((168, 170, 184), (212, 213, 222), 0.5 + 0.9 * h + 0.18 * (tone - 0.5)) * (lit(h - 0.6 * crack, 0.33))[..., None]; rock *= (1 - 0.22 * crack)[..., None]
    save(out + "pale_stone.png", rock)
    # An eight-petalled ring inside a border, cut into the smooth stone.
    kx, ky = x * 2 - 1, y * 2 - 1; r = np.hypot(kx, ky); a = np.arctan2(ky, kx); ln = lambda d, w: np.clip(1.3 - np.abs(d) / w, 0, 1)
    cut = np.maximum.reduce([ln(np.maximum(np.abs(kx), np.abs(ky)) - 0.86, 0.035), ln(r - 0.68, 0.03), ln(r - 0.2, 0.03), ln(r - 0.24 - 0.36 * np.abs(np.cos(4 * a)) ** 0.8, 0.03)])
    cut = np.maximum(cut, ln(np.hypot(np.abs(kx) - 0.72, np.abs(ky) - 0.72) - 0.06, 0.025)); cut = cv2.GaussianBlur(cut, (0, 0), 0.8)
    smooth = paint((184, 186, 199), (216, 217, 225), 0.55 + 0.5 * h); save(out + "carved_pale_stone.png", smooth * (lit(0.12 * h - 0.55 * cut, 0.9) - 0.2 * cut)[..., None])
    flute = np.abs(np.sin(math.pi * 4 * x)) ** 0.6; save(out + "pale_stone_pillar.png", smooth * (0.76 + 0.26 * flute + 0.05 * np.sin(t2 * (4 * x + 0.2)))[..., None])
    top = np.maximum(ln(r - 0.84, 0.04), ln(r - 0.5, 0.03)); save(out + "pale_stone_pillar_top.png", smooth * (lit(0.1 * h - 0.5 * top, 0.9) - 0.18 * top)[..., None])
    # Reishi ore: faceted crystals sunk in the rock, brightest at the heart
    img = rock.copy(); rng = np.random.default_rng(21); yy, xx = np.mgrid[0:S, 0:S] + 0.5
    for cx, cy, size in ((36, 34, 17), (90, 28, 13), (68, 74, 20), (24, 96, 13), (104, 98, 16)):
        turn = rng.random() * 3; dx, dy = xx - cx, yy - cy; u, v = dx * math.cos(turn) + dy * math.sin(turn), -dx * math.sin(turn) + dy * math.cos(turn)
        ang = np.arctan2(v * 1.7, u); rad = np.hypot(u, v * 1.7); side = np.floor((ang + math.pi) / (math.pi / 3)); mid = (side + 0.5) * math.pi / 3 - math.pi
        d = rad * np.cos(ang - mid) / (size * 0.86); m = np.clip((1 - d) * size * 0.6, 0, 1); shade = 0.72 + 0.28 * np.cos(mid - 2.3)
        halo = np.exp(-np.maximum(d - 1, 0) * 2.2) * 0.45; img = img * (1 - halo[..., None]) + np.array((120, 190, 235)) * halo[..., None]
        gem = paint((52, 138, 214), (226, 250, 255), (1 - d) * 0.75 + 0.35 * (shade - 0.6)) * (shade + 0.12)[..., None]; img = img * (1 - m[..., None]) + gem * m[..., None]
    save(out + "reishi_ore.png", img)
    bark = 0.3 * hills(31, 3.4, 0.22, 3); vein = np.exp(-(hills(33, 2.2, 0.25, 2) / 0.09) ** 2); vein = cv2.GaussianBlur(vein, (0, 0), 0.8)
    save(out + "dead_quartz.png", paint((198, 196, 206), (244, 243, 246), 0.55 + 0.8 * bark) * (lit(bark - 0.3 * vein, 0.35) - 0.12 * vein)[..., None])

def moon(path, n=1024):
    y, x = np.mgrid[0:n, 0:n] / n * 2 - 1; x, y = x * 1.7, y * 1.7; r = np.hypot(x, y); ang = -0.6; u, v = x * math.cos(ang) + y * math.sin(ang), -x * math.sin(ang) + y * math.cos(ang)
    disc = np.clip((1 - r) * n / 3.4 / 1.5, 0, 1); bite = np.clip((np.hypot(u + 0.33, v) - 0.93) / 0.035, 0, 1); lit_ = disc * bite
    g = lambda s: cv2.GaussianBlur(lit_, (0, 0), s * n / 1024); r2 = np.random.default_rng(5); marks = np.zeros((n, n))
    for _ in range(70): cx, cy, cr = r2.uniform(-1, 1), r2.uniform(-1, 1), r2.uniform(0.015, 0.11); d = np.hypot(x - cx, y - cy) / cr; marks += -0.09 * np.exp(-(d / 0.8) ** 4) + 0.08 * np.exp(-((d - 1) / 0.16) ** 2)
    body = np.array((246, 249, 255)) * (0.94 + marks)[..., None]; glow = 0.55 * g(22) + 0.5 * g(70); fade = np.clip((1.68 - np.maximum(np.abs(x), np.abs(y))) / 0.4, 0, 1)
    dark = disc * (1 - bite) * 0.85                                          # the unlit part hides the stars behind it
    a = np.maximum(np.maximum(lit_, dark), np.clip(glow, 0, 0.7) * fade)
    save(path, body * lit_[..., None] + (1 - lit_[..., None]) * (np.array((14, 17, 28)) * (dark / np.maximum(a, 1e-3))[..., None] + np.array((176, 200, 255)) * np.clip(1 - dark / np.maximum(a, 1e-3), 0, 1)[..., None]), a)

RADII = (0.42, 0.28, 0.17, 0.09)
def shade(n):
    """The game's own light on a block's faces, spread smoothly round a curve."""
    n = n / np.maximum(np.linalg.norm(n, axis=-1, keepdims=True), 1e-9); q = n ** 2; return q[..., 1] * np.where(n[..., 1] > 0, 1.0, 0.52) + q[..., 2] * 0.82 + q[..., 0] * 0.66
def limb(folder, name, r, way, sides=12):
    """A ball in the middle of the block and a round limb back to the middle of the one it grew from."""
    v, t, n, f = [], [], [], []
    def sheet(P, N, UV):
        base = len(v); a, b = P.shape[:2]; v.extend(P.reshape(-1, 3)); n.extend(N.reshape(-1, 3)); t.extend(UV.reshape(-1, 2))
        for i in range(a - 1):
            for k in range(b - 1): f.append([base + i * b + k, base + (i + 1) * b + k, base + (i + 1) * b + k + 1, base + i * b + k + 1])
    k = np.linspace(0, 2 * math.pi, sides + 1); e = np.linspace(-math.pi / 2, math.pi / 2, 7); E, K = np.meshgrid(e, k, indexing="ij")
    ball = np.stack([np.cos(E) * np.cos(K), np.sin(E), np.cos(E) * np.sin(K)], -1); sheet(0.5 + ball * r * 1.01, ball, np.stack([K / (2 * math.pi), (E / math.pi + 0.5) * min(1, r * 2)], -1))
    if any(way):
        w = np.array(way, float); long = np.linalg.norm(w); w /= long; side = np.cross(w, (0, 1, 0) if abs(w[1]) < 0.9 else (1, 0, 0)); side /= np.linalg.norm(side); up = np.cross(side, w)
        s = np.linspace(0, 1, 4); SS, K = np.meshgrid(s, k, indexing="ij"); N = np.cos(K)[..., None] * side + np.sin(K)[..., None] * up
        sheet(0.5 + SS[..., None] * long * w + N * (r * (1 + 0.16 * SS))[..., None], N, np.stack([K / (2 * math.pi), SS * long / math.sqrt(3)], -1))
    P, N = np.array(v), np.array(n); C = shade(N)
    for i, q in enumerate(f):                                                 # every face has to look outward
        x = np.cross(P[q[2]] - P[q[0]], P[q[3]] - P[q[1]])
        if np.dot(x, N[q].mean(0)) < 0: f[i] = q[::-1]
    with open(os.path.join(folder, name + ".mtl"), "w") as o: o.write("newmtl skin\nKd 1 1 1\nmap_Kd #skin\n")
    with open(os.path.join(folder, name + ".obj"), "w") as o:
        o.write(f"mtllib {name}.mtl\n" + "".join("v %.4f %.4f %.4f\n" % tuple(p) for p in P) + "".join("vt %.4f %.4f\n" % tuple(p) for p in t) + "".join("vn %.3f %.3f %.3f\n" % tuple(p) for p in N) + "".join("vc %.3f %.3f %.3f 1\n" % (c, c, c) for c in C)
                + "o skin\nusemtl skin\n" + "".join("f " + " ".join(f"{i+1}/{i+1}/{i+1}/{i+1}" for i in q) + "\n" for q in f))

def build(res):
    A, D = os.path.join(res, "assets/ssbleach"), os.path.join(res, "data/ssbleach")
    def put(base, path, obj):
        p = os.path.join(base, path); os.makedirs(os.path.dirname(p), exist_ok=True); json.dump(obj, open(p, "w", encoding="utf-8"), ensure_ascii=False, indent=2)
    for d in ("textures/block", "textures/environment", "models/block"): os.makedirs(os.path.join(A, d), exist_ok=True)
    textures(os.path.join(A, "textures/block/")); moon(os.path.join(A, "textures/environment/hueco_moon.png"))
    B = lambda n: "ssbleach:block/" + n
    def cube(n, model): put(A, f"models/block/{n}.json", model); put(A, f"models/item/{n}.json", {"parent": B(n)})
    for n in ("pale_sand", "pale_stone", "carved_pale_stone", "reishi_ore"):
        cube(n, {"parent": "minecraft:block/cube_all", "textures": {"all": B(n)}})
        turns = [{"model": B(n), **({"y": k} if k else {})} for k in (0, 90, 180, 270)]
        put(A, f"blockstates/{n}.json", {"variants": {"": {"model": B(n)} if n in ("carved_pale_stone", "pale_sand") else turns}})
    cube("pale_stone_pillar", {"parent": "minecraft:block/cube_column", "textures": {"end": B("pale_stone_pillar_top"), "side": B("pale_stone_pillar")}})
    put(A, "blockstates/pale_stone_pillar.json", {"variants": {"axis=y": {"model": B("pale_stone_pillar")}, "axis=z": {"model": B("pale_stone_pillar"), "x": 90}, "axis=x": {"model": B("pale_stone_pillar"), "x": 90, "y": 90}}})
    tex = {k: B("pale_stone") for k in ("bottom", "top", "side")}
    cube("pale_stone_stairs", {"parent": "minecraft:block/stairs", "textures": tex}); put(A, "models/block/pale_stone_stairs_inner.json", {"parent": "minecraft:block/inner_stairs", "textures": tex}); put(A, "models/block/pale_stone_stairs_outer.json", {"parent": "minecraft:block/outer_stairs", "textures": tex})
    v = {}
    for fi, facing in enumerate(("east", "south", "west", "north")):
        for half in ("bottom", "top"):
            for shape in ("straight", "inner_left", "inner_right", "outer_left", "outer_right"):
                y = fi * 90 + (0 if shape == "straight" else (-90 if shape.endswith("left") else 0) if half == "bottom" else (0 if shape.endswith("left") else 90)); y %= 360
                m = {"model": B("pale_stone_stairs" + ("" if shape == "straight" else "_" + shape.split("_")[0]))}
                if half == "top": m["x"] = 180
                if y: m["y"] = y
                if len(m) > 1: m["uvlock"] = True
                v[f"facing={facing},half={half},shape={shape}"] = m
    put(A, "blockstates/pale_stone_stairs.json", {"variants": v})
    cube("pale_stone_slab", {"parent": "minecraft:block/slab", "textures": tex}); put(A, "models/block/pale_stone_slab_top.json", {"parent": "minecraft:block/slab_top", "textures": tex})
    put(A, "blockstates/pale_stone_slab.json", {"variants": {"type=bottom": {"model": B("pale_stone_slab")}, "type=top": {"model": B("pale_stone_slab_top")}, "type=double": {"model": B("pale_stone")}}})
    states = {}; os.makedirs(os.path.join(A, "models/block/quartz"), exist_ok=True)
    for size, r in enumerate(RADII):
        for d in range(27):
            n = f"{size}_{d}"; limb(os.path.join(A, "models/block/quartz"), n, r, (d // 9 - 1, d // 3 % 3 - 1, d % 3 - 1)); states[f"from={d},size={size}"] = {"model": f"ssbleach:block/quartz/{n}"}
            put(A, f"models/block/quartz/{n}.json", {"parent": "minecraft:block/block", "loader": "forge:obj", "model": f"ssbleach:models/block/quartz/{n}.obj", "flip_v": False, "automatic_culling": False, "shade_quads": False, "ambientocclusion": False, "textures": {"skin": B("dead_quartz"), "particle": B("dead_quartz")}})
    put(A, "blockstates/dead_quartz.json", {"variants": states}); put(A, "models/item/dead_quartz.json", {"parent": "ssbleach:block/quartz/1_10"})
    for m in ("lesser_hollow", "winged_hollow", "grand_fisher"): put(A, f"models/item/{m}_spawn_egg.json", {"parent": "minecraft:item/template_spawn_egg"})

    # ---- the land
    put(D, "dimension_type/hueco_mundo.json", {"ultrawarm": False, "natural": False, "coordinate_scale": 1.0, "has_skylight": True, "has_ceiling": False, "ambient_light": 0.2, "fixed_time": 18000, "piglin_safe": False, "bed_works": True, "respawn_anchor_works": False,
        "has_raids": False, "logical_height": 192, "min_y": 0, "height": 192, "infiniburn": "#minecraft:infiniburn_overworld", "effects": "ssbleach:hueco_mundo", "monster_spawn_light_level": 7, "monster_spawn_block_light_limit": 0})
    put(D, "dimension/hueco_mundo.json", {"type": "ssbleach:hueco_mundo", "generator": {"type": "minecraft:noise", "settings": "ssbleach:hueco_mundo", "biome_source": {"type": "minecraft:fixed", "biome": "ssbleach:white_desert"}}})
    put(D, "worldgen/noise/dunes.json", {"firstOctave": -7, "amplitudes": [1.0, 0.35]}); put(D, "worldgen/noise/rise.json", {"firstOctave": -9, "amplitudes": [1.0, 0.5]}); put(D, "worldgen/noise/drift.json", {"firstOctave": -5, "amplitudes": [1.0, 0.5]})
    f = lambda t, a, b: {"type": "minecraft:" + t, "argument1": a, "argument2": b}; noise = lambda n: {"type": "minecraft:noise", "noise": "ssbleach:" + n, "xz_scale": 1.0, "y_scale": 0.0}
    dunes = f("mul", -30.0, {"type": "minecraft:abs", "argument": noise("dunes")})                       # sharp crests where the noise crosses zero
    height = {"type": "minecraft:cache_2d", "argument": f("add", f("add", dunes, 9.0), f("add", f("mul", 26.0, noise("rise")), f("mul", 2.2, noise("drift"))))}
    density = f("add", {"type": "minecraft:y_clamped_gradient", "from_y": 0, "to_y": 192, "from_value": 70.0, "to_value": -122.0}, height)
    router = {k: 0.0 for k in ("barrier", "fluid_level_floodedness", "fluid_level_spread", "lava", "temperature", "vegetation", "continents", "erosion", "depth", "ridges", "vein_toggle", "vein_ridged", "vein_gap")}
    block = lambda n: {"type": "minecraft:block", "result_state": {"Name": n}}
    put(D, "worldgen/noise_settings/hueco_mundo.json", {"sea_level": 0, "disable_mob_generation": False, "aquifers_enabled": False, "ore_veins_enabled": False, "legacy_random_source": False, "default_block": {"Name": "ssbleach:pale_stone"}, "default_fluid": {"Name": "minecraft:air"},
        "noise": {"min_y": 0, "height": 192, "size_horizontal": 1, "size_vertical": 2}, "noise_router": {**router, "initial_density_without_jaggedness": density, "final_density": density}, "spawn_target": [],
        "surface_rule": {"type": "minecraft:sequence", "sequence": [
            {"type": "minecraft:condition", "if_true": {"type": "minecraft:vertical_gradient", "random_name": "minecraft:bedrock_floor", "true_at_and_below": {"above_bottom": 0}, "false_at_and_above": {"above_bottom": 5}}, "then_run": block("minecraft:bedrock")},
            {"type": "minecraft:condition", "if_true": {"type": "minecraft:stone_depth", "offset": 4, "surface_type": "floor", "add_surface_depth": False, "secondary_depth_range": 0}, "then_run": block("ssbleach:pale_sand")}]}})
    def feature(n, conf, *place): put(D, f"worldgen/configured_feature/{n}.json", conf); put(D, f"worldgen/placed_feature/{n}.json", {"feature": "ssbleach:" + n, "placement": [{"type": "minecraft:" + k, **v} for k, v in place]})
    top = [("in_square", {}), ("heightmap", {"heightmap": "WORLD_SURFACE_WG"}), ("biome", {})]
    feature("white_ruin", {"type": "ssbleach:white_ruin", "config": {}}, ("rarity_filter", {"chance": 60}), *top); feature("pale_spire", {"type": "ssbleach:pale_spire", "config": {}}, ("rarity_filter", {"chance": 9}), *top); feature("dead_quartz_tree", {"type": "ssbleach:dead_quartz_tree", "config": {}}, ("rarity_filter", {"chance": 3}), *top)
    feature("reishi_ore", {"type": "minecraft:ore", "config": {"size": 6, "discard_chance_on_air_exposure": 0.0, "targets": [{"target": {"predicate_type": "minecraft:block_match", "block": "ssbleach:pale_stone"}, "state": {"Name": "ssbleach:reishi_ore"}}]}},
        ("count", {"count": 12}), ("in_square", {}), ("height_range", {"height": {"type": "minecraft:uniform", "min_inclusive": {"absolute": 5}, "max_inclusive": {"absolute": 90}}}), ("biome", {}))
    spawn = lambda n, w, a, b: {"type": "ssbleach:" + n, "weight": w, "minCount": a, "maxCount": b}
    put(D, "worldgen/biome/white_desert.json", {"has_precipitation": False, "temperature": 0.5, "downfall": 0.0, "effects": {"sky_color": 0x05060C, "fog_color": 0x1B1E2C, "water_color": 0x3F5C80, "water_fog_color": 0x0A1020,
        "particle": {"options": {"type": "minecraft:white_ash"}, "probability": 0.004}, "ambient_sound": "minecraft:ambient.soul_sand_valley.loop", "mood_sound": {"sound": "minecraft:ambient.soul_sand_valley.mood", "tick_delay": 6000, "block_search_extent": 8, "offset": 2.0}},
        "spawners": {"monster": [spawn("lesser_hollow", 70, 2, 5), spawn("winged_hollow", 60, 2, 3)], **{k: [] for k in ("creature", "ambient", "axolotls", "underground_water_creature", "water_creature", "water_ambient", "misc")}}, "spawn_costs": {"ssbleach:lesser_hollow": {"charge": 0.7, "energy_budget": 0.27}, "ssbleach:winged_hollow": {"charge": 0.7, "energy_budget": 0.3}}, "carvers": {},
        "features": [[], [], [], [], ["ssbleach:white_ruin", "ssbleach:pale_spire"], [], ["ssbleach:reishi_ore"], [], [], ["ssbleach:dead_quartz_tree"]]})

    # ---- creatures, in Shadow Slave's own terms
    put(D, "creatures/lesser_hollow.json", {"entity": "ssbleach:lesser_hollow", "family": "undead", "rank": "dormant", "class": "beast", "overworld_spawn": {"weight": 34, "min_group": 2, "max_group": 4, "min_player_rank": "sleeper"}})
    put(D, "creatures/winged_hollow.json", {"entity": "ssbleach:winged_hollow", "family": "undead", "rank": "awakened", "class": "monster"})
    put(D, "creatures/grand_fisher.json", {"entity": "ssbleach:grand_fisher", "family": "undead", "rank": "fallen", "class": "tyrant", "boss": True})
    put(D, "kill_essence/hollows.json", {"entities": {"ssbleach:lesser_hollow": 2, "ssbleach:winged_hollow": 5, "ssbleach:grand_fisher": 60}})
    for k, (title, by, w, pages) in LORE.items(): put(D, f"lore_books/{k}.json", {"title": title, "author": by, "areas": ["ssbleach:" + k.split("/")[0]], "weight": w, "pages": pages})
    put(D, "lore_people/unnamed.json", {"authors": sorted({by for _, by, _, _ in LORE.values()})})
    # ---- loot
    count = lambda a, b: {"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": a, "max": b}}
    loot = {"function": "minecraft:looting_enchant", "count": {"type": "minecraft:uniform", "min": 0, "max": 1}}; hit = {"condition": "minecraft:killed_by_player"}
    odds = lambda c, m: {"condition": "minecraft:random_chance_with_looting", "chance": c, "looting_multiplier": m}
    pool = lambda item, *fn, when=(): {"rolls": 1, "entries": [{"type": "minecraft:item", "name": item, "functions": list(fn)}], "conditions": list(when)}
    ent = lambda n, *p: put(D, f"loot_tables/entities/{n}.json", {"type": "minecraft:entity", "pools": list(p)})
    ent("lesser_hollow", pool("ssbleach:mask_shard", count(0, 2), loot), pool("ssbleach:intact_mask", when=(hit, odds(0.015, 0.01))))
    ent("winged_hollow", pool("ssbleach:mask_shard", count(1, 2), loot), pool("ssbleach:reishi_dust", count(0, 2), loot), pool("ssbleach:menos_cloth", when=(hit, odds(0.2, 0.05))), pool("ssbleach:intact_mask", when=(hit, odds(0.04, 0.02))))
    ent("grand_fisher", pool("ssbleach:mask_shard", count(8, 14)), pool("ssbleach:reishi_dust", count(6, 12)), pool("ssbleach:menos_cloth", count(8, 12)), pool("ssbleach:intact_mask"))
    item = lambda n, w, a, b: {"type": "minecraft:item", "name": n, "weight": w, "functions": [count(a, b)]}
    put(D, "loot_tables/chests/white_ruin.json", {"type": "minecraft:chest", "pools": [{"rolls": {"type": "minecraft:uniform", "min": 4, "max": 7}, "entries": [item("ssbleach:mask_shard", 12, 1, 4), item("ssbleach:reishi_dust", 12, 2, 5), item("ssbleach:menos_cloth", 10, 1, 4), item("ssbleach:soul_candy", 8, 1, 3), item("shadowslave:fallen_soul_shard", 5, 1, 1), item("ssbleach:intact_mask", 2, 1, 1), item("minecraft:ender_pearl", 5, 1, 2), item("minecraft:bone", 8, 2, 6), item("minecraft:golden_apple", 2, 1, 1)]}]})
    alive = [{"condition": "minecraft:survives_explosion"}]; blk = lambda n, *p: put(D, f"loot_tables/blocks/{n}.json", {"type": "minecraft:block", "pools": list(p)})
    for n in ("pale_sand", "pale_stone", "carved_pale_stone", "pale_stone_pillar", "pale_stone_stairs", "dead_quartz"): blk(n, pool("ssbleach:" + n, when=alive))
    blk("pale_stone_slab", {"rolls": 1, "entries": [{"type": "minecraft:item", "name": "ssbleach:pale_stone_slab", "functions": [{"function": "minecraft:set_count", "count": 2, "conditions": [{"condition": "minecraft:block_state_property", "block": "ssbleach:pale_stone_slab", "properties": {"type": "double"}}]}, {"function": "minecraft:explosion_decay"}]}]})
    silk = {"condition": "minecraft:match_tool", "predicate": {"enchantments": [{"enchantment": "minecraft:silk_touch", "levels": {"min": 1}}]}}
    blk("reishi_ore", {"rolls": 1, "entries": [{"type": "minecraft:alternatives", "children": [{"type": "minecraft:item", "name": "ssbleach:reishi_ore", "conditions": [silk]}, {"type": "minecraft:item", "name": "ssbleach:reishi_dust", "functions": [count(1, 3), {"function": "minecraft:apply_bonus", "enchantment": "minecraft:fortune", "formula": "minecraft:ore_drops"}, {"function": "minecraft:explosion_decay"}]}]}]})
    T = os.path.join(res, "data/minecraft/tags/blocks"); tag = lambda p, *n: put(T, p + ".json", {"replace": False, "values": ["ssbleach:" + k for k in n]}); stones = ("pale_stone", "carved_pale_stone", "pale_stone_pillar", "pale_stone_stairs", "pale_stone_slab")
    tag("mineable/pickaxe", *stones, "reishi_ore", "dead_quartz"); tag("mineable/shovel", "pale_sand"); tag("needs_iron_tool", "reishi_ore"); tag("stairs", "pale_stone_stairs"); tag("slabs", "pale_stone_slab")
    # ---- recipes
    R = lambda n, o: put(D, f"recipes/{n}.json", o)
    def shaped(n, pattern, key, k=1): R(n, {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": pattern, "key": {a: {"item": b} for a, b in key.items()}, "result": {"item": "ssbleach:" + n, "count": k}})
    P = {"P": "ssbleach:pale_stone"}; shaped("garganta_key", [" M ", "MEM", " M "], {"M": "ssbleach:mask_shard", "E": "minecraft:ender_pearl"})
    shaped("pale_stone", ["SS", "SS"], {"S": "ssbleach:pale_sand"}, 4); shaped("carved_pale_stone", ["PP", "PP"], P, 4); shaped("pale_stone_pillar", ["P", "P"], P, 2); shaped("pale_stone_stairs", ["P  ", "PP ", "PPP"], P, 4); shaped("pale_stone_slab", ["PPP"], P, 6)
    for n, k in (("carved_pale_stone", 1), ("pale_stone_pillar", 1), ("pale_stone_stairs", 1), ("pale_stone_slab", 2)): R(n + "_cutting", {"type": "minecraft:stonecutting", "ingredient": {"item": "ssbleach:pale_stone"}, "result": "ssbleach:" + n, "count": k})
