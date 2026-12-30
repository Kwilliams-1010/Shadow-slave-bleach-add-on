"""Hueco Mundo past the White Desert: the Crystalline Valley and the Wood of Menos, which you can walk to, and the Hollows that live out there. All original."""
import json, math, os
import numpy as np, cv2
from world import hills, lit, paint, save, entry

# great crystals, matching GreatCrystal.FILLS: from the middle of the foot, where each comes up, where its point is, how thick
BIG = [
 [((0, 0, 0), (0.1, 7.9, 0.1), 0.86), ((.5, 0, .1), (1.5, 2.7, .3), .42), ((-.5, 0, .2), (-1.5, 2.3, .6), .40), ((.1, 0, .6), (.4, 2.4, 1.6), .38), ((0, 0, -.6), (-.3, 2.1, -1.6), .36)],
 [((0, 0, 0), (2.5, 5.9, .1), .74), ((-.3, 0, 0), (-2.4, 3.3, .1), .52), ((.1, 0, .5), (.6, 1.8, 1.5), .32), ((0, 0, -.5), (-.4, 1.5, -1.4), .30)],
 [((0, 0, 0), (0, 4.7, 0), .72), ((.6, 0, .6), (1.4, 2.7, 1.4), .48), ((-.6, 0, .6), (-1.4, 2.5, 1.4), .46), ((0, 0, -.7), (0, 2.5, -1.5), .46)],
 [((0, 0, 0), (-.1, 3.6, -.1), .60), ((.7, 0, 0), (1.3, 2.2, -.1), .42), ((0, 0, .7), (.1, 2.1, 1.3), .40)]]
def crystal(path, name, parts):
    """Six-sided crystals with a slanted point, as one mesh."""
    v, t, nn, f = [], [], [], []
    for foot, tip, w in parts:
        a, b = np.array(foot, float) + (.5, .0, .5), np.array(tip, float) + (.5, 0, .5); up = b - a; h = np.linalg.norm(up); up /= h; a = a - up * .7; h += .7; s = np.cross(up, (0.31, 0.12, 1)); s /= np.linalg.norm(s); c = np.cross(up, s); ring = lambda k, d, r: a + up * d + (s * math.cos(k * math.pi / 3 + .3) + c * math.sin(k * math.pi / 3 + .3)) * r; neck = h - w * 2.2
        for k in range(6):
            lo = neck - .35 * w * math.sin(k * 2.1); lo2 = neck - .35 * w * math.sin((k + 1) % 6 * 2.1)
            for quad, y0, y1 in (([ring(k, 0, w * .9), ring(k, lo, w), ring(k + 1, lo2, w), ring(k + 1, 0, w * .9)], 0, .8), ([ring(k, lo, w), b, b, ring(k + 1, lo2, w)], .8, 1)):
                no = np.cross(quad[1] - quad[0], quad[3] - quad[0]); mid = sum(quad) / 4 - (a + up * h * (y0 + y1) / 2)
                if no @ mid < 0: quad = quad[::-1]; no = -no
                no /= np.linalg.norm(no); m = len(v)
                for p in quad: v.append(p); nn.append(no); d = (p - a) @ up / h; t.append((min(.98, (k % 2) * .5 + .02 + .46 * (.5 + .5 * np.clip((p - a - up * ((p - a) @ up)) @ s / w, -1, 1))), 1 - np.clip(d, .01, .99)))
                f.append((m, m + 1, m + 2, m + 3))
    open(os.path.join(path, name + ".mtl"), "w").write("newmtl skin\nKd 1 1 1\nmap_Kd #skin\n")
    lum = [0.80 + 0.20 * n[1] + 0.07 * n[0] for n in nn]
    open(os.path.join(path, name + ".obj"), "w").write(f"mtllib {name}.mtl\n" + "".join("v %.4f %.4f %.4f\n" % tuple(p) for p in v) + "".join("vt %.4f %.4f\n" % tuple(p) for p in t) + "".join("vn %.3f %.3f %.3f\n" % tuple(p) for p in nn) + "".join("vc %.3f %.3f %.3f 1\n" % (min(1, c),) * 1 if False else "vc %.3f %.3f %.3f 1\n" % (min(1, c), min(1, c), min(1, c)) for c in lum) + "o skin\nusemtl skin\n" + "".join("f " + " ".join(f"{i+1}/{i+1}/{i+1}/{i+1}" for i in q) + "\n" for q in f))
def textures(out):
    s = 256; y, x = np.mgrid[0:s, 0:s] / s; e = np.abs((x * 2) % 1 - .5) * 2; h = lambda seed, c, a=1.0, o=3: hills(seed, c, a, o, s)
    k = .16 + .86 * y ** 1.1 + .10 * h(801, 2, .35); img = paint((232, 252, 255), (44, 108, 206), np.clip(k, 0, 1)); veil = np.exp(-(h(802, 1.6, .5, 3) / .09) ** 2) * (h(803, 1.1) > -.1); img = img * (1 + .20 * np.exp(-((e - .97) / .07) ** 2) + .07 * (x > .5) + .20 * veil)[..., None]; img = img * (1 - .10 * np.exp(-(h(804, 3, 2.0, 2) / .05) ** 2))[..., None]; save(out + "great_crystal.png", img)
    g = .22 * h(811, 2.4) + .1 * h(812, 9, 1, 2); r = np.random.default_rng(813); sp = cv2.GaussianBlur((r.random((s, s)) > .992).astype(np.float32), (0, 0), 1.0) * 5; base = paint((150, 178, 206), (226, 238, 250), .5 + .8 * g) * (lit(g, .5) + .012 * r.normal(0, 1, (s, s)))[..., None]; save(out + "crystal_sand.png", base + sp[..., None] * np.array((110, 200, 255)))
    R = np.hypot(x - .5, y - .5); n1 = .5 + .3 * h(821, 1.4); save(out + "hollow_way.png", paint((4, 5, 10), (34, 40, 70), np.clip(n1 * .8, 0, 1)) * (1 + .5 * np.exp(-(h(822, 2, 1, 3) / .06) ** 2))[..., None])

NEW = ("prowler", "crusher", "coiler", "skitter", "vasto_lorde")
TEXT = {
 "block.ssbleach.crystal_sand": "Crystal Sand", "block.ssbleach.great_crystal": "Great Crystal", "block.ssbleach.crystal_core": "Great Crystal", "block.ssbleach.hollow_way": "Hollow Way",
 "block.ssbleach.hollow_way.not_yet": "The dark breathes out, and you're standing on the edge again.",
 "biome.ssbleach.crystal_valley": "Crystalline Valley", "biome.ssbleach.menos_wood": "Wood of Menos",
 "entity.ssbleach.prowler": "Prowler", "entity.ssbleach.crusher": "Crusher", "entity.ssbleach.coiler": "Coiler", "entity.ssbleach.skitter": "Skitter", "entity.ssbleach.vasto_lorde": "Vasto Lorde",
 **{f"item.ssbleach.{n}_spawn_egg": n.replace("_", " ").title() + " Spawn Egg" for n in NEW}}
PAGES = [
  entry("The Wide Desert", "The White Desert isn't all there is. Walk far enough and it changes. No key, and no gate.", "", "- **The Crystalline Valley:** the ground drops away into blue light. Crystals taller than you, plenty of Reishi Dust, and now and then **one of the last kind of Hollow**.", "- **The Wood of Menos:** broken trunks under the moon, with Menos Grande and Adjuchas walking between them. Bring friends.", "- **Hollow Ways:** in the Wood, the sand has fallen through in places. Step into the dark at the bottom and you come down in the **Forest of Menos**, without your Garganta Key. It won't take you before you're ready for the forest.", "", "In a world that's older than this, look past where people have already been."),
  entry("Who Lives Out There", "Every kind wears its own mask, and comes in three colors.", "", "- **Prowler** (Awakened): fast, in packs. It **crouches**, then jumps at your throat. Step aside.", "- **Skitter** (Awakened): spits something that slows and poisons you. Don't stand still.", "- **Coiler** (Fallen): goes **under the sand** and comes up beneath you. When the trail stops, move.", "- **Crusher** (Fallen): lifts both fists and brings them down. Get away from its front, then hit it while it's stuck.", "", "They hunt each other out here, and the strong eat the weak. What one Hollow kills leaves nothing for you."),
  entry("Vasto Lorde", "The last thing a Hollow can turn into (Great). There's never more than one anywhere near you.", "", "It **doesn't look twice** at anybody below Ascended, unless they hit it first.", "", "- **Three cuts**, and the third one throws you.", "- It **vanishes** and comes back behind you.", "- **Light in its hand:** a Cero follows. Get out of the line.", "- Under half its health it **lifts its other hand**, and light falls where you stand. Keep moving.", "", "It leaves Intact Masks and a lot of Reishi Dust."),
]
LORE = {
 "white_desert/past_the_dunes": ("Past the Dunes", "a traveler", 5, ["I walked until the sand turned blue.", "It's quiet in the valley. The crystals hum if you put your ear to one. I counted four notes, and then a fifth that wasn't there when I listened again.", "Somebody was standing on the far side. White, all of him, with something like half a crown behind his head. He looked at me the way you'd look at a stone.", "I've never been so glad to be nobody."]),
 "white_desert/trees_with_no_tops": ("Trees With No Tops", "a mason", 4, ["The trunks in the wood are the same ones that hold up the roof below. They came through.", "Something broke them all off at about the same time. The breaks lean the same way.", "They lean away from the valley."])}

def build(res):
    A, D = os.path.join(res, "assets/ssbleach"), os.path.join(res, "data/ssbleach"); B = lambda n: "ssbleach:block/" + n
    def put(base, path, obj): p = os.path.join(base, path); os.makedirs(os.path.dirname(p), exist_ok=True); json.dump(obj, open(p, "w", encoding="utf-8"), ensure_ascii=False, indent=2)
    get = lambda path: json.load(open(os.path.join(D, path), encoding="utf-8"))
    textures(os.path.join(A, "textures/block/")); mesh = os.path.join(A, "models/block/crystal"); os.makedirs(mesh, exist_ok=True); states = {}
    for i, parts in enumerate(BIG):
        crystal(mesh, str(i), parts); put(A, f"models/block/crystal/{i}.json", {"parent": "minecraft:block/block", "loader": "forge:obj", "model": f"ssbleach:models/block/crystal/{i}.obj", "flip_v": False, "automatic_culling": False, "shade_quads": False, "ambientocclusion": False, "textures": {"skin": B("great_crystal"), "particle": B("great_crystal")}})
        for turn in range(4): states[f"kind={i},turn={turn}"] = {"model": f"ssbleach:block/crystal/{i}", **({"y": 90 * turn} if turn else {})}
    put(A, "blockstates/great_crystal.json", {"variants": states}); small = {"rotation": [20, 40, 0], "translation": [0, -5, 0], "scale": [.13, .13, .13]}
    put(A, "models/item/great_crystal.json", {"parent": "ssbleach:block/crystal/2", "display": {k: {**small, "scale": [q, q, q], "translation": [0, t, 0]} for k, q, t in (("gui", .2, -4), ("ground", .12, 0), ("fixed", .2, -4), ("thirdperson_righthand", .12, 1), ("firstperson_righthand", .14, 1))}})
    for n in ("crystal_sand", "hollow_way", "crystal_core"):
        t = "great_crystal" if n == "crystal_core" else n; put(A, f"models/block/{n}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": B(t)}}); put(A, f"blockstates/{n}.json", {"variants": {"": {"model": B(n)}}})
    put(A, "models/item/crystal_sand.json", {"parent": B("crystal_sand")})
    for n in NEW: put(A, f"models/item/{n}_spawn_egg.json", {"parent": "minecraft:item/template_spawn_egg"})
    # ---- where it all is: one slow noise says which land you're in, and the valley sinks as you go into it
    put(D, "worldgen/noise/lands.json", {"firstOctave": -9, "amplitudes": [1.0, 0.35]}); lands = {"type": "minecraft:shifted_noise", "noise": "ssbleach:lands", "xz_scale": 1.0, "y_scale": 0.0, "shift_x": 0.0, "shift_y": 0.0, "shift_z": 0.0}
    f = lambda t, a, b: {"type": "minecraft:" + t, "argument1": a, "argument2": b}; LOW, HIGH = -0.26, 0.24
    sink = {"type": "minecraft:cache_2d", "argument": f("mul", -25.0, {"type": "minecraft:clamp", "input": f("mul", 7.0, f("add", LOW + .02, f("mul", -1.0, lands))), "min": 0.0, "max": 1.0})}
    n = get("worldgen/noise_settings/hueco_mundo.json"); r = n["noise_router"]
    if r["temperature"] == 0.0:
        r["temperature"] = {"type": "minecraft:cache_2d", "argument": lands}
        for k in ("initial_density_without_jaggedness", "final_density"): r[k] = f("add", r[k], sink)
        rules = n["surface_rule"]["sequence"]; sand = rules[-1]; cover = lambda b, block, deep: {"type": "minecraft:condition", "if_true": {"type": "minecraft:biome", "biome_is": ["ssbleach:" + b]}, "then_run": {**sand, "if_true": {**sand["if_true"], "offset": deep}, "then_run": {"type": "minecraft:block", "result_state": {"Name": "ssbleach:" + block}}}}
        n["surface_rule"]["sequence"] = rules[:-1] + [cover("crystal_valley", "crystal_sand", 3), cover("menos_wood", "ashen_soil", 3), sand]
    put(D, "worldgen/noise_settings/hueco_mundo.json", n)
    land = lambda b, a, z: {"biome": "ssbleach:" + b, "parameters": {"temperature": [a, z], "humidity": 0, "continentalness": 0, "erosion": 0, "weirdness": 0, "depth": 0, "offset": 0}}
    d = get("dimension/hueco_mundo.json"); d["generator"]["biome_source"] = {"type": "minecraft:multi_noise", "biomes": [land("crystal_valley", -2, LOW), land("white_desert", LOW, HIGH), land("menos_wood", HIGH, 2)]}; put(D, "dimension/hueco_mundo.json", d)
    def feature(n, *place): put(D, f"worldgen/configured_feature/{n}.json", {"type": "ssbleach:" + n, "config": {}}); put(D, f"worldgen/placed_feature/{n}.json", {"feature": "ssbleach:" + n, "placement": [{"type": "minecraft:" + k, **v} for k, v in place]})
    top = [("in_square", {}), ("heightmap", {"heightmap": "WORLD_SURFACE_WG"}), ("biome", {})]
    feature("broken_trunks"); feature("great_crystals", ("count", {"count": 2}), *top); feature("open_clusters", ("count", {"count": 5}), *top); feature("sinkhole", ("rarity_filter", {"chance": 30}), *top)
    spawn = lambda n, w, a, b: {"type": "ssbleach:" + n, "weight": w, "minCount": a, "maxCount": b}; cost = lambda *ns: {"ssbleach:" + n: {"charge": c, "energy_budget": .27} for n, c in ns}; base = get("worldgen/biome/white_desert.json")
    old = base["spawners"]["monster"]; base["spawners"]["monster"] = [s for s in old if s["type"].split(":")[1] not in NEW] + [spawn("prowler", 26, 2, 4), spawn("coiler", 12, 1, 1), spawn("crusher", 7, 1, 1)]; base["spawn_costs"] = {**base["spawn_costs"], **cost(("prowler", .8), ("coiler", 1.2), ("crusher", 1.4), ("skitter", .8))}; put(D, "worldgen/biome/white_desert.json", base)
    def biome(n, look, monsters, costs, features): j = json.loads(json.dumps(base)); j["effects"].update(look); j["spawners"]["monster"] = monsters; j["spawn_costs"] = {**base["spawn_costs"], **costs}; j["features"] = features; put(D, f"worldgen/biome/{n}.json", j)
    biome("crystal_valley", {"sky_color": 0x071022, "fog_color": 0x1C3554, "particle": {"options": {"type": "minecraft:end_rod"}, "probability": 0.0006}, "ambient_sound": "minecraft:ambient.soul_sand_valley.loop"},
        [spawn("skitter", 40, 2, 3), spawn("prowler", 34, 2, 4), spawn("winged_hollow", 24, 1, 3), spawn("coiler", 18, 1, 1), spawn("adjuchas", 5, 1, 1), spawn("vasto_lorde", 2, 1, 1)], cost(("adjuchas", 1.4), ("vasto_lorde", 1.0)),
        [[], [], [], [], ["ssbleach:great_crystals"], [], ["ssbleach:reishi_ore"], [], [], ["ssbleach:open_clusters"]])
    biome("menos_wood", {"sky_color": 0x030408, "fog_color": 0x12141E, "particle": {"options": {"type": "minecraft:white_ash"}, "probability": 0.012}, "ambient_sound": "minecraft:ambient.warped_forest.loop"},
        [spawn("lesser_hollow", 40, 2, 4), spawn("crusher", 26, 1, 2), spawn("skitter", 24, 2, 3), spawn("adjuchas", 16, 1, 1), spawn("menos_grande", 12, 1, 1)], {"ssbleach:menos_grande": {"charge": 1.6, "energy_budget": .26}, "ssbleach:adjuchas": {"charge": 1.2, "energy_budget": .26}},
        [[], [], [], [], ["ssbleach:sinkhole"], [], ["ssbleach:reishi_ore"], [], [], ["ssbleach:broken_trunks"]])
    # ---- who
    for n, rank, cl in (("prowler", "awakened", "beast"), ("skitter", "awakened", "monster"), ("coiler", "fallen", "monster"), ("crusher", "fallen", "demon"), ("vasto_lorde", "great", "tyrant")): put(D, f"creatures/{n}.json", {"entity": "ssbleach:" + n, "family": "undead", "rank": rank, "class": cl})
    put(D, "kill_essence/wide.json", {"entities": {"ssbleach:prowler": 5, "ssbleach:skitter": 5, "ssbleach:coiler": 9, "ssbleach:crusher": 12, "ssbleach:vasto_lorde": 160}})
    hit = {"condition": "minecraft:killed_by_player"}; count = lambda a, b: [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": a, "max": b}}]; pool = lambda i, a, b: {"rolls": 1, "conditions": [hit], "entries": [{"type": "minecraft:item", "name": "ssbleach:" + i, "functions": count(a, b)}]}
    for n in NEW: put(D, f"loot_tables/entities/{n}.json", {"type": "minecraft:entity", "pools": [pool("intact_mask", 2, 3), pool("reishi_dust", 14, 22), pool("mask_shard", 8, 14)] if n == "vasto_lorde" else []})
    alive = [{"condition": "minecraft:survives_explosion"}]; blk = lambda n, item, *fn: put(D, f"loot_tables/blocks/{n}.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": "ssbleach:" + item, "functions": list(fn)}], "conditions": alive}]}); blk("crystal_sand", "crystal_sand"); blk("great_crystal", "reishi_dust", *count(3, 6))
    T = os.path.join(res, "data/minecraft/tags/blocks")
    for p, names in (("mineable/shovel", ["crystal_sand"]), ("mineable/pickaxe", ["great_crystal", "crystal_core"])):
        q = os.path.join(T, p + ".json"); o = json.load(open(q))["values"] if os.path.exists(q) else []; put(T, p + ".json", {"replace": False, "values": o + ["ssbleach:" + k for k in names if "ssbleach:" + k not in o]})
    for k, (title, by, w, pages) in LORE.items(): put(D, f"lore_books/{k}.json", {"title": title, "author": by, "areas": ["ssbleach:white_desert"], "weight": w, "pages": pages})
