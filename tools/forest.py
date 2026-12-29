"""The Forest of Menos: round trunks, glowing crystals, the cavern, spawns, loot, lore, quests and guide pages. All original."""
import json, math, os
import numpy as np, cv2
from world import hills, lit, paint, save, shade, entry

# Trunks are truly round: each block on the rim carries the piece of the curve that passes through it. The other three quarters are turned copies.
SIZES = ((2.546, 3.5), (5.093, 6.5))                 # radius of the trunk, and of its foot; round it's 16 and 32 blocks, so the bark repeats without a seam
RISE = 4                                             # blocks the foot takes to narrow
def cells(size):
    """The rim blocks of one quarter (x > 0, z >= 0), for the trunk and for each step of its foot."""
    r, foot = SIZES[size]; out = {}
    for form in range(RISE + 1):                      # 0 is the trunk; 1 the lowest step of the foot ... RISE the highest
        a, b = radii(size, form); s = set(); rows = 1 if form == 0 else 3
        for i in range(20000):
            t = (i + 0.5) / 20000 * math.pi / 2
            for q in [a + (b - a) * (k + 0.5) / rows for k in range(rows)]: s.add((math.floor(q * math.cos(t) + 0.5), math.floor(q * math.sin(t) + 0.5)))
        out[form] = sorted(c for c in s if c[0] > 0 and c[1] >= 0)
    return out
def radii(size, form):
    r, foot = SIZES[size]
    if form == 0: return r, r
    w = lambda k: r + (foot - r) * (1 - k / RISE) ** 1.8
    return w(form - 1), w(form)
def curve(path, name, size, form, cell, step):
    """Writes the piece of the trunk inside one block. step picks which quarter of the four-block bark picture it shows."""
    a, b = radii(size, form); cx, cz = cell; r = SIZES[size][0]; n = 6 if size == 0 else 9; v, t, nn, f = [], [], [], []; rows = 1 if form == 0 else 3 # sides to a quarter: at this many the corners are under 1/40 of a block
    for row in range(rows):
        y0, y1 = row / rows, (row + 1) / rows; r0, r1 = a + (b - a) * y0, a + (b - a) * y1; mid = (r0 + r1) / 2
        edges = {i / n * math.pi / 2 for i in range(-3, n + 4)}
        for k in range(-1, 8):                        # also cut where the curve leaves the block, and where the bark repeats
            for d in (cx - 0.5, cx + 0.5):
                if abs(d) <= mid: edges |= {math.acos(d / mid), -math.acos(d / mid)}
            for d in (cz - 0.5, cz + 0.5):
                if abs(d) <= mid: edges |= {math.asin(d / mid), math.pi - math.asin(d / mid)}
        edges = sorted(edges)
        for p, q in zip(edges, edges[1:]):
            m = (p + q) / 2; lean = lambda y: 0 if form == 0 else (SIZES[size][1] - r) * 1.8 / RISE * (1 - (form - 1 + y) / RISE) ** 0.8
            if q - p < 1e-6 or math.floor(mid * math.cos(m) + 0.5) != cx or math.floor(mid * math.sin(m) + 0.5) != cz: continue
            u0, u1 = p * r / 4, q * r / 4; base = math.floor((u0 + u1) / 2 + 1e-9); slope = (a - b)
            for ang, y, rr, u in ((p, y0, r0, u0), (p, y1, r1, u0), (q, y1, r1, u1), (q, y0, r0, u1)):
                v.append((rr * math.cos(ang) - cx + 0.5, y, rr * math.sin(ang) - cz + 0.5)); no = np.array((math.cos(ang), lean(y), math.sin(ang))); nn.append(no / np.linalg.norm(no)); t.append((min(1, max(0, u - base)), 1 - (step + y) / 4))
            k = len(v); f.append((k - 4, k - 3, k - 2, k - 1))
    P, N = np.array(v), np.array(nn); q2 = N ** 2; C = 0.80 + 0.20 * N[:, 1] - 0.10 * (q2[:, 0] - q2[:, 2]) / np.maximum(q2[:, 0] + q2[:, 2], 1e-6) * 0
    with open(os.path.join(path, name + ".mtl"), "w") as o: o.write("newmtl skin\nKd 1 1 1\nmap_Kd #skin\n")
    with open(os.path.join(path, name + ".obj"), "w") as o:
        o.write(f"mtllib {name}.mtl\n" + "".join("v %.5f %.5f %.5f\n" % tuple(p) for p in P) + "".join("vt %.5f %.5f\n" % p for p in t) + "".join("vn %.3f %.3f %.3f\n" % tuple(p) for p in N) + "".join("vc %.3f %.3f %.3f 1\n" % (c, c, c) for c in C) + "o skin\nusemtl skin\n" + "".join("f " + " ".join(f"{i+1}/{i+1}/{i+1}/{i+1}" for i in q) + "\n" for q in f))
    return len(f)

def crystals(path, name, seed, n):
    """A cluster of six-sided crystals growing from the floor of the block."""
    r = np.random.default_rng(seed); v, t, nn, f = [], [], [], []
    for i in range(n):
        a = i * 2.4 + r.random() * 0.6; out = 0 if i == 0 else 0.12 + 0.16 * r.random(); lean = 0.05 if i == 0 else 0.35 + 0.35 * r.random(); h = 0.78 + 0.18 * r.random() if i == 0 else 0.28 + 0.34 * r.random(); w = h * 0.17 + 0.03; base = np.array((0.5 + out * math.cos(a), -0.04, 0.5 + out * math.sin(a))); up = np.array((lean * math.cos(a), 1, lean * math.sin(a))); up /= np.linalg.norm(up); s = np.cross(up, (0.3, 0.1, 1)); s /= np.linalg.norm(s); c = np.cross(up, s); ring = lambda k, d, rr: base + up * d + (s * math.cos(k * math.pi / 3) + c * math.sin(k * math.pi / 3)) * rr
        for k in range(6):
            body = [ring(k, 0, w * 0.86), ring(k, h * 0.72, w), ring(k + 1, h * 0.72, w), ring(k + 1, 0, w * 0.86)]; tip = base + up * h; cap = [ring(k, h * 0.72, w), tip, tip, ring(k + 1, h * 0.72, w)]
            for quad, y0, y1 in ((body, 0, 0.72), (cap, 0.72, 1)):
                no = np.cross(quad[1] - quad[0], quad[3] - quad[0]); mid = sum(quad) / 4 - (base + up * h * (y0 + y1) / 2)
                if no @ mid < 0: quad = quad[::-1]; no = -no
                no /= np.linalg.norm(no); b = len(v)
                for p in quad: v.append(p); nn.append(no); d = (p - base) @ up / h; t.append(((k % 2) * 0.5 + 0.02 + 0.46 * (0.5 + 0.5 * np.clip((p - base) @ s / w, -1, 1)), 1 - np.clip(d, 0.01, 0.99)))
                f.append((b, b + 1, b + 2, b + 3))
    with open(os.path.join(path, name + ".mtl"), "w") as o: o.write("newmtl skin\nKd 1 1 1\nmap_Kd #skin\n")
    with open(os.path.join(path, name + ".obj"), "w") as o: o.write(f"mtllib {name}.mtl\n" + "".join("v %.4f %.4f %.4f\n" % tuple(p) for p in v) + "".join("vt %.4f %.4f\n" % tuple(p) for p in t) + "".join("vn %.3f %.3f %.3f\n" % tuple(p) for p in nn) + "o skin\nusemtl skin\n" + "".join("f " + " ".join(f"{i+1}/{i+1}/{i+1}" for i in q) + "\n" for q in f))

def textures(out):
    n = 512; y, x = np.mgrid[0:n, 0:n] / n; h = lambda seed, c, a, o=4: hills(seed, c, a, o, n)                  # bark: long pale strips, split and flaking
    warp = 0.05 * h(3, 1.2, 1.0, 2); fur = np.zeros((n, n)); r = np.random.default_rng(6)
    for k in range(9): c = r.random(); d = np.abs((x + warp * (0.6 + 0.8 * r.random()) + 0.02 * np.sin(2 * math.pi * (y * (1 + k % 3) + r.random())) - c + 0.5) % 1 - 0.5); fur = np.maximum(fur, np.exp(-(d / (0.005 + 0.007 * r.random())) ** 2) * np.clip(0.75 + 0.45 * np.sin(2 * math.pi * (y * (1 + k % 2) + r.random())), 0, 1))
    grain = 0.55 * h(9, 5, 0.16) + 0.25 * h(10, 16, 0.12, 2); flake = np.exp(-(h(12, 1.6, 2.4, 3) / 0.10) ** 2) * (h(13, 1.2, 1.0, 2) > 0.1); flake = cv2.GaussianBlur(np.tile(flake, (3, 3)).astype(np.float32), (0, 0), 1.3)[n:2 * n, n:2 * n]
    height = 0.45 * grain - 1.5 * cv2.GaussianBlur(np.tile(fur, (3, 3)).astype(np.float32), (0, 0), 1.6)[n:2 * n, n:2 * n] - 0.7 * flake
    tone = paint((158, 160, 174), (232, 231, 234), 0.56 + 0.20 * grain + 0.12 * h(15, 1.1, 0.8, 2)); save(out + "menos_bark.png", tone * (lit(height, 0.55) - 0.40 * np.clip(fur, 0, 1) - 0.15 * flake)[..., None])
    s = 128; y, x = np.mgrid[0:s, 0:s] / s - 0.5; g = 0.3 * hills(41, 3) ; save(out + "menos_wood.png", paint((150, 146, 152), (205, 200, 200), 0.5 + 0.5 * g) * lit(g, 0.3)[..., None])
    y, x = np.mgrid[0:s, 0:s] / s; e = np.abs((x * 2) % 1 - 0.5) * 2; k = 0.3 + 0.75 * y ** 0.8 + 0.18 * hills(44, 2, 0.4, 3) * 0.5 - 0.0; img = paint((226, 250, 255), (52, 142, 214), k); img = img * (1 + 0.24 * np.exp(-((e - 0.95) / 0.10) ** 2) + 0.10 * (x > 0.5))[..., None]; save(out + "reishi_cluster.png", img)
    g = 0.22 * hills(51, 2.4) + 0.1 * hills(52, 8, 1, 2); r = np.random.default_rng(53); speck = cv2.GaussianBlur((r.random((s, s)) > 0.988).astype(np.float32), (0, 0), 0.9) * 3; save(out + "ashen_soil.png", paint((104, 106, 120), (158, 160, 172), 0.5 + 0.8 * g + 0.5 * speck) * (lit(g, 0.5) + 0.014 * r.normal(0, 1, (s, s)))[..., None])

TEXT = {
 "block.ssbleach.menos_trunk": "Menos Trunk", "block.ssbleach.menos_wood": "Menos Wood", "block.ssbleach.reishi_cluster": "Reishi Cluster", "block.ssbleach.ashen_soil": "Ashen Soil",
 "biome.ssbleach.menos_forest": "Forest of Menos", "dimension.ssbleach.menos_forest": "Forest of Menos", "quest.shadowslave.dimension.ssbleach.menos_forest": "the Forest of Menos",
 "entity.ssbleach.menos_grande": "Menos Grande", "entity.ssbleach.adjuchas": "Adjuchas", "entity.ssbleach.shirotsuno": "Shirotsuno, King of the Forest",
 "item.ssbleach.menos_grande_spawn_egg": "Menos Grande Spawn Egg", "item.ssbleach.adjuchas_spawn_egg": "Adjuchas Spawn Egg", "item.ssbleach.shirotsuno_spawn_egg": "Shirotsuno Spawn Egg",
 "item.ssbleach.garganta_key.down": "Sneak and hold it in the White Desert to go down to the Forest of Menos.",
 "item.ssbleach.garganta_key.sealed": "The sand won't give way. Grand Fisher still owns this desert.", "item.ssbleach.garganta_key.ascended": "The dark below would swallow you. Come back when you're Ascended.",
 "entity.ssbleach.shirotsuno.near": "Far off between the trees, something stops walking when you stop.", "entity.ssbleach.shirotsuno.comes": "The forest goes quiet. The king has come to see who is killing his subjects.",
 "entity.ssbleach.shirotsuno.second": "Shirotsuno's hide splits, and there's fire underneath.", "entity.ssbleach.shirotsuno.beaten": "The king of the forest goes down on his knees. An antler comes away in your hands, and it has an edge.",
 "item.ssbleach.shirotsuno_blade": "Shirotsuno", "memory.ssbleach.shirotsuno_blade": "Shirotsuno", "memory.ssbleach.shirotsuno_blade.desc": "Cut from the forest king's antler. It's the fastest blade there is, and you walk faster with it in your hand.",
 "death.attack.ssbleach.cero": "%1$s was burned away by a Cero", "death.attack.ssbleach.cero.player": "%1$s was burned away by %2$s's Cero",
}
CHAPTER = {"id": "ssbleach_forest", "title": "The Forest of Menos", "icon": "ssbleach:reishi_cluster", "entries": [
  entry("Going Down", "Under the White Desert is a cave so wide that a forest grew in it. You can go once you've **beaten Grand Fisher** and you're **Ascended**.", "", "Stand in the White Desert, **sneak** and hold right-click with your Garganta Key. Use the key in the forest to climb back up to the desert."),
  entry("The Forest", "It's dark, and the only light comes from the crystals.", "", "- **Reishi Clusters** glow blue. Break one for Reishi Dust.", "- **Lost camps** belonged to people who came down before you. Each has a chest.", "- Hollows down here hunt together. Up in the desert they hunt each other, and the strong eat the weak. One that's eaten leaves you nothing.", "- The trunks go all the way up to the roof. Keep one between you and anything that's charging up."),
  entry("Menos Grande", "A Hollow taller than a house (Fallen). It's slow, but it can reach you from very far away.", "", "- When light gathers at its mouth, **get behind a trunk**. Two seconds later it fires a **Cero**, and the Cero follows you slowly.", "- Afterwards it's worn out and **bends down for three seconds**. That's when you can reach its mask.", "- Stay out from under its feet: it stamps.", "", "It drops a lot of Menos Cloth."),
  entry("Adjuchas", "Smaller, quicker and much smarter (Corrupted). It leads Lesser Hollows and lets them go first.", "", "- It **steps aside** when you swing. Wait for it to attack, then hit it.", "- From a distance it throws a green bolt.", "- With its Hollows dead, it stops dodging as often.", "", "It can drop an Intact Mask, which the Captain's Haori needs."),
  entry("Shirotsuno", "The king of the forest. Kill **six Menos Grande or Adjuchas** and he comes looking for you.", "", "- **Head down, pawing the ground**: he's about to charge. Step aside and let him hit a trunk. He'll be dazed.", "- **Rearing up**: he's about to stamp, and antlers will burst out of the ground in lines. Stand between the lines.", "- **Claws**: two quick swipes. Back off after the first.", "- At half health his hide splits open. He's faster, and he fires a red Cero from between his antlers.", "", "Everyone who fought him gets his blade, a Memory called **Shirotsuno**."),
 ]}
LORE = {
 "menos_forest/roots": ("They Have No Roots", "a mason", 5, ["We dug at the foot of one, to see. We went down as deep as a man is tall, and then as deep as two.", "There are no roots. They don't grow up out of the ground. They come down from the roof, and the ground is only where they stopped.", "So then we wondered what was up there, holding on to the other end."]),
 "menos_forest/hundreds": ("Hundreds", "Third Watch, name scratched out", 5, ["You think of a Menos as one thing. It isn't. It's hundreds of us, standing very close together under the same cloth.", "I say us because I can feel it starting. It isn't bad. It's a crowd, and somebody makes room for you.", "Nobody in there has a name. I asked. They all tried to answer at once."]),
 "menos_forest/the_one_who_leads": ("The One Who Leads", "unsigned", 5, ["The small quick ones are worse. They remember what they used to be, and it makes them angry.", "One of them spoke to me. It asked what number I was on. I said I didn't understand. It looked sorry for me.", "\"You will,\" it said. \"It starts high. You won't even notice, at first.\""]),
 "menos_forest/how_to_sleep": ("How to Sleep Down Here", "a traveler", 4, ["Put your back to a trunk. Put your light out. They see light a long way off.", "Don't sleep near the crystals. They're warm, and other things know that too.", "If you dream of a voice that offers you a trial, say no. I have heard that you can say no. I've never met anybody who did."]),
 "menos_forest/the_count": ("The Count", "scratched inside a mask", 3, ["Nine hundred and four. Nine hundred and three.", "I asked it what happens at zero. It said: Aspirant, you will be complete.", "Six hundred and eighty.", "Something with horns walks around the camp at night. The others lie flat when it goes by. It isn't counting. I think it got to the end."]),
 "shirotsuno/zero": ("Zero", "scorched into bark", 10, ["I was the first one that it finished with.", "It promised that I would be complete, and I am. There's nobody else in here now. It's very quiet.", "I made the others lie down so that I could hear if anyone was left. Come and make some noise."]),
}
QUESTS = [("going_under", "Under the Sand", "Captain Amane says the desert is only a lid. With Grand Fisher gone, the sand will open for the Garganta Key: sneak and hold it in the White Desert. You need to be Ascended.", "You look up. There's no moon, only roof.", "ascended", "ssbleach:garganta_key", [{"type": "flag", "tag": "ssbleach", "flag": "forest", "text": "Enter the Forest of Menos"}], {"coins": 80}),
 ("tall_ones", "The Tall Ones", "They're slow, and they're made of hundreds. When one bends down to catch its breath, go for the mask.", "Hundreds of voices stop at once. The quiet is worse.", "ascended", "ssbleach:menos_cloth", [{"type": "kill", "entity": "ssbleach:menos_grande", "count": 3, "dimension": "ssbleach:menos_forest"}, {"type": "kill", "entity": "ssbleach:adjuchas", "count": 2, "dimension": "ssbleach:menos_forest"}], {"coins": 120, "items": [{"item": "ssbleach:menos_cloth", "count": 8}]}),
 ("the_king", "The One Who Reached Zero", "Everything in the forest lies down when he walks past. Keep hunting there, and he'll come to you.", "He got to zero first. Whatever is counting them down, it isn't finished.", "ascended", "ssbleach:shirotsuno_blade", [{"type": "flag", "tag": "ssbleach", "flag": "king", "text": "Defeat Shirotsuno"}], {"coins": 250, "items": [{"item": "ssbleach:intact_mask"}]})]

for n, t, d, done, *_ in QUESTS: TEXT.update({f"quest.ssbleach.{n}.title": t, f"quest.ssbleach.{n}.desc": d, f"quest.ssbleach.{n}.done": done})

def build(res):
    A, D = os.path.join(res, "assets/ssbleach"), os.path.join(res, "data/ssbleach"); B = lambda n: "ssbleach:block/" + n
    def put(base, path, obj):
        p = os.path.join(base, path); os.makedirs(os.path.dirname(p), exist_ok=True); json.dump(obj, open(p, "w", encoding="utf-8"), ensure_ascii=False, indent=2)
    textures(os.path.join(A, "textures/block/")); path = os.path.join(A, "models/block/trunk"); os.makedirs(path, exist_ok=True); M = lambda n, tex, **k: {"parent": "minecraft:block/block", "loader": "forge:obj", "model": f"ssbleach:models/block/{n}.obj", "flip_v": False, "automatic_culling": False, "shade_quads": False, "ambientocclusion": False, "textures": {"skin": B(tex), "particle": B(tex)}, **k}
    # ---- every rim block gets a number: TrunkShape.java holds the same list
    parts, states, table = [], {}, []
    for size in (0, 1):
        for form, cs in cells(size).items(): parts += [(size, form, c) for c in cs]
    for i, (size, form, c) in enumerate(parts):
        table.append((size, form, *c))
        for step in range(4):
            n = f"{i}_{step}"; curve(path, n, size, form, c, step); put(A, f"models/block/trunk/{n}.json", M(f"block/trunk/{n}" if False else f"trunk/{n}", "menos_bark"))
            for t in range(4): states[f"part={i},step={step},turn={t}"] = {"model": f"ssbleach:block/trunk/{n}", **({"y": t * 90} if t else {})}
    put(A, "blockstates/menos_trunk.json", {"variants": states}); put(A, "models/item/menos_trunk.json", {"parent": "minecraft:block/cube_all", "textures": {"all": B("menos_bark")}})
    java = os.path.join(res, "../java/com/ssbleach/forest"); os.makedirs(java, exist_ok=True)
    with open(os.path.join(java, "TrunkShape.java"), "w") as o:
        o.write("package com.ssbleach.forest;\n\n/** Written by tools/forest.py, which makes the matching models. Each row is a rim block of a trunk: its size, its form (0 for the trunk itself, then the foot from the ground up) and where it is from the middle. */\nfinal class TrunkShape {\n    static final double[][] RADIUS = {{%s}, {%s}};\n    static final int RISE = %d;\n    static final int[][] PARTS = {\n%s\n    };\n\n    private TrunkShape() {\n    }\n}\n" % (*[", ".join(str(k) for k in SIZES[s]) for s in (0, 1)], RISE, ",\n".join("            {%d, %d, %d, %d}" % t for t in table)))
    print("trunk parts", len(parts))
    for n in ("menos_wood", "ashen_soil"):
        put(A, f"models/block/{n}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": B(n)}}); put(A, f"models/item/{n}.json", {"parent": B(n)}); put(A, f"blockstates/{n}.json", {"variants": {"": [{"model": B(n), **({"y": k} if k else {})} for k in (0, 90, 180, 270)]}})
    os.makedirs(os.path.join(A, "models/block/cluster"), exist_ok=True); v = {}
    for k in range(3): crystals(os.path.join(A, "models/block/cluster"), str(k), 60 + k, 5 + k); put(A, f"models/block/cluster/{k}.json", M(f"cluster/{k}", "reishi_cluster"))
    for d, turn in (("up", {}), ("down", {"x": 180}), ("north", {"x": 90}), ("south", {"x": 90, "y": 180}), ("east", {"x": 90, "y": 90}), ("west", {"x": 90, "y": 270})): v[f"facing={d}"] = [{"model": f"ssbleach:block/cluster/{k}", **turn} for k in range(3)]
    put(A, "blockstates/reishi_cluster.json", {"variants": v}); put(A, "models/item/reishi_cluster.json", {"parent": "ssbleach:block/cluster/1"})
    for m in ("menos_grande", "adjuchas", "shirotsuno"): put(A, f"models/item/{m}_spawn_egg.json", {"parent": "minecraft:item/template_spawn_egg"})
    # ---- the cavern: a floor and a roof with noise, and open air between
    put(D, "dimension_type/menos_forest.json", {"ultrawarm": False, "natural": False, "coordinate_scale": 1.0, "has_skylight": False, "has_ceiling": True, "ambient_light": 0.0, "fixed_time": 18000, "piglin_safe": False, "bed_works": True, "respawn_anchor_works": False, "has_raids": False, "logical_height": 128, "min_y": 0, "height": 128, "infiniburn": "#minecraft:infiniburn_overworld", "effects": "ssbleach:menos_forest", "monster_spawn_light_level": 15, "monster_spawn_block_light_limit": 15})
    put(D, "dimension/menos_forest.json", {"type": "ssbleach:menos_forest", "generator": {"type": "minecraft:noise", "settings": "ssbleach:menos_forest", "biome_source": {"type": "minecraft:fixed", "biome": "ssbleach:menos_forest"}}})
    put(D, "worldgen/noise/cave_floor.json", {"firstOctave": -6, "amplitudes": [1.0, 0.5, 0.2]}); put(D, "worldgen/noise/cave_roof.json", {"firstOctave": -5, "amplitudes": [1.0, 0.8, 0.5]})
    f = lambda t, a, b: {"type": "minecraft:" + t, "argument1": a, "argument2": b}; noise = lambda n: {"type": "minecraft:flat_cache", "argument": {"type": "minecraft:noise", "noise": "ssbleach:" + n, "xz_scale": 1.0, "y_scale": 0.0}}; grad = lambda a, b: {"type": "minecraft:y_clamped_gradient", "from_y": 0, "to_y": 128, "from_value": a, "to_value": b}
    floor = f("add", grad(18.0, -110.0), f("mul", 6.0, noise("cave_floor"))); roof = f("add", grad(-106.0, 22.0), f("mul", 9.0, noise("cave_roof"))); density = {"type": "minecraft:interpolated", "argument": f("max", floor, roof)}    # worked out at the corners of a coarse grid: block by block is several times slower
    router = {k: 0.0 for k in ("barrier", "fluid_level_floodedness", "fluid_level_spread", "lava", "temperature", "vegetation", "continents", "erosion", "depth", "ridges", "vein_toggle", "vein_ridged", "vein_gap")}; block = lambda n: {"type": "minecraft:block", "result_state": {"Name": n}}; cond = lambda c, t: {"type": "minecraft:condition", "if_true": c, "then_run": t}
    put(D, "worldgen/noise_settings/menos_forest.json", {"sea_level": 0, "disable_mob_generation": False, "aquifers_enabled": False, "ore_veins_enabled": False, "legacy_random_source": False, "default_block": {"Name": "ssbleach:pale_stone"}, "default_fluid": {"Name": "minecraft:air"}, "noise": {"min_y": 0, "height": 128, "size_horizontal": 1, "size_vertical": 2}, "noise_router": {**router, "initial_density_without_jaggedness": density, "final_density": density}, "spawn_target": [],
        "surface_rule": {"type": "minecraft:sequence", "sequence": [cond({"type": "minecraft:vertical_gradient", "random_name": "minecraft:bedrock_floor", "true_at_and_below": {"above_bottom": 0}, "false_at_and_above": {"above_bottom": 4}}, block("minecraft:bedrock")), cond({"type": "minecraft:not", "invert": {"type": "minecraft:vertical_gradient", "random_name": "minecraft:bedrock_roof", "true_at_and_below": {"below_top": 4}, "false_at_and_above": {"below_top": 0}}}, block("minecraft:bedrock")),
            cond({"type": "minecraft:not", "invert": {"type": "minecraft:y_above", "anchor": {"absolute": 60}, "surface_depth_multiplier": 0, "add_stone_depth": False}}, cond({"type": "minecraft:stone_depth", "offset": 2, "surface_type": "floor", "add_surface_depth": False, "secondary_depth_range": 0}, block("ssbleach:ashen_soil")))]}})
    def feature(n, *place, conf=None): put(D, f"worldgen/configured_feature/{n}.json", conf or {"type": "ssbleach:" + n, "config": {}}); put(D, f"worldgen/placed_feature/{n}.json", {"feature": "ssbleach:" + n, "placement": [{"type": "minecraft:" + k, **v} for k, v in place]})
    feature("menos_trunks", ("biome", {})); feature("lost_camp", ("rarity_filter", {"chance": 10}), ("in_square", {}), ("biome", {})); feature("reishi_clusters", ("count", {"count": 7}), ("in_square", {}), ("biome", {}))
    spawn = lambda n, w, a, b: {"type": "ssbleach:" + n, "weight": w, "minCount": a, "maxCount": b}
    put(D, "worldgen/biome/menos_forest.json", {"has_precipitation": False, "temperature": 0.4, "downfall": 0.0, "effects": {"sky_color": 0x0A0D16, "fog_color": 0x151B2A, "water_color": 0x3F5C80, "water_fog_color": 0x0A1020, "particle": {"options": {"type": "minecraft:white_ash"}, "probability": 0.008}, "ambient_sound": "minecraft:ambient.warped_forest.loop", "mood_sound": {"sound": "minecraft:ambient.cave", "tick_delay": 5000, "block_search_extent": 8, "offset": 2.0}},
        "spawners": {"monster": [spawn("menos_grande", 40, 1, 2), spawn("adjuchas", 30, 1, 3), spawn("lesser_hollow", 18, 2, 4)], **{k: [] for k in ("creature", "ambient", "axolotls", "underground_water_creature", "water_creature", "water_ambient", "misc")}}, "spawn_costs": {"ssbleach:menos_grande": {"charge": 1.0, "energy_budget": 0.28}, "ssbleach:adjuchas": {"charge": 1.0, "energy_budget": 0.27}, "ssbleach:lesser_hollow": {"charge": 1.0, "energy_budget": 0.2}}, "carvers": {},
        "features": [[], [], [], ["ssbleach:menos_trunks"], ["ssbleach:lost_camp"], [], ["ssbleach:reishi_ore"], [], [], ["ssbleach:reishi_clusters"]]})
    # ---- creatures, loot, lore, quests
    C = lambda n, rank, cl, **k: put(D, f"creatures/{n}.json", {"entity": "ssbleach:" + n, "family": "undead", "rank": rank, "class": cl, **k}); C("menos_grande", "fallen", "titan"); C("adjuchas", "corrupted", "demon"); C("shirotsuno", "great", "terror", boss=True)
    put(D, "kill_essence/forest.json", {"entities": {"ssbleach:menos_grande": 22, "ssbleach:adjuchas": 18, "ssbleach:shirotsuno": 140}})
    for k, (title, by, w, pages) in LORE.items(): put(D, f"lore_books/{k}.json", {"title": title, "author": by, "areas": ["ssbleach:" + k.split("/")[0]], "weight": w, "pages": pages})
    au = json.load(open(os.path.join(D, "lore_people/unnamed.json"))); au["authors"] = sorted(set(au["authors"]) | {b for _, b, _, _ in LORE.values()}); put(D, "lore_people/unnamed.json", au)
    before = "what_came_home"
    for i, (n, _, _, _, rank, icon, obj, rew) in enumerate(QUESTS): put(D, f"quests/{n}.json", {"type": "story", "order": 9100 + i * 10, "requires": ["ssbleach:" + before], "min_rank": rank, "icon": icon, "objectives": obj, "rewards": rew}); before = n
    count = lambda a, b: {"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": a, "max": b}}; loot = {"function": "minecraft:looting_enchant", "count": {"type": "minecraft:uniform", "min": 0, "max": 1}}; hit = {"condition": "minecraft:killed_by_player"}; odds = lambda c, m: {"condition": "minecraft:random_chance_with_looting", "chance": c, "looting_multiplier": m}
    pool = lambda item, *fn, when=(): {"rolls": 1, "entries": [{"type": "minecraft:item", "name": item, "functions": list(fn)}], "conditions": list(when)}; ent = lambda n, *p: put(D, f"loot_tables/entities/{n}.json", {"type": "minecraft:entity", "pools": list(p)})
    ent("menos_grande", pool("ssbleach:menos_cloth", count(3, 6), loot), pool("ssbleach:mask_shard", count(2, 5), loot), pool("ssbleach:intact_mask", when=(hit, odds(0.06, 0.03))))
    ent("adjuchas", pool("ssbleach:mask_shard", count(2, 4), loot), pool("ssbleach:reishi_dust", count(1, 3), loot), pool("ssbleach:intact_mask", when=(hit, odds(0.3, 0.08))))
    ent("shirotsuno", pool("ssbleach:intact_mask", count(2, 3)), pool("ssbleach:menos_cloth", count(10, 16)), pool("ssbleach:reishi_dust", count(12, 20)), pool("shadowslave:fallen_soul_shard", count(3, 5)))
    item = lambda n, w, a, b: {"type": "minecraft:item", "name": n, "weight": w, "functions": [count(a, b)]}
    put(D, "loot_tables/chests/lost_camp.json", {"type": "minecraft:chest", "pools": [{"rolls": {"type": "minecraft:uniform", "min": 5, "max": 8}, "entries": [item("ssbleach:menos_cloth", 12, 2, 6), item("ssbleach:reishi_dust", 12, 3, 8), item("ssbleach:soul_candy", 12, 1, 4), item("ssbleach:mask_shard", 8, 3, 7), item("shadowslave:fallen_soul_shard", 8, 1, 2), item("ssbleach:intact_mask", 4, 1, 1), item("minecraft:golden_apple", 5, 1, 2), item("minecraft:ender_pearl", 5, 1, 3), item("minecraft:arrow", 6, 8, 24)]}]})
    alive = [{"condition": "minecraft:survives_explosion"}]; blk = lambda n, *p: put(D, f"loot_tables/blocks/{n}.json", {"type": "minecraft:block", "pools": list(p)})
    blk("menos_wood", pool("ssbleach:menos_wood", when=alive)); blk("menos_trunk", pool("ssbleach:menos_wood", when=alive)); blk("ashen_soil", pool("ssbleach:ashen_soil", when=alive)); silk = {"condition": "minecraft:match_tool", "predicate": {"enchantments": [{"enchantment": "minecraft:silk_touch", "levels": {"min": 1}}]}}
    blk("reishi_cluster", {"rolls": 1, "entries": [{"type": "minecraft:alternatives", "children": [{"type": "minecraft:item", "name": "ssbleach:reishi_cluster", "conditions": [silk]}, {"type": "minecraft:item", "name": "ssbleach:reishi_dust", "functions": [count(1, 2), {"function": "minecraft:explosion_decay"}]}]}]})
    T = os.path.join(res, "data/minecraft/tags/blocks")
    for t, ns in (("mineable/axe", ("menos_wood", "menos_trunk")), ("mineable/pickaxe", ("reishi_cluster",)), ("mineable/shovel", ("ashen_soil",))):
        q = os.path.join(T, t + ".json"); o = json.load(open(q)) if os.path.exists(q) else {"replace": False, "values": []}; o["values"] += ["ssbleach:" + n for n in ns if "ssbleach:" + n not in o["values"]]; put(T, t + ".json", o)
    dt = os.path.join(res, "data/ssbleach/damage_type"); put(D, "damage_type/cero.json", {"message_id": "ssbleach.cero", "exhaustion": 0.1, "scaling": "when_caused_by_living_non_player"})
