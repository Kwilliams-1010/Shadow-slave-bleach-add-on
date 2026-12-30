"""What ordinary monsters leave behind: one small pile at the most, and only for a player. A crowd of them used to leave hundreds of things lying about. Bosses are made elsewhere and aren't touched."""
import json, os
B = "ssbleach:"
# chance of anything at all; then one of these: (how likely against the others, what, fewest, most)
ORDINARY = {
 "prowler": (.40, [(12, "mask_shard", 1, 2), (6, "reishi_dust", 1, 2), (1, "intact_mask", 1, 1)]),
 "skitter": (.40, [(8, "mask_shard", 1, 2), (10, "reishi_dust", 1, 2), (1, "intact_mask", 1, 1)]),
 "coiler": (.50, [(8, "mask_shard", 1, 3), (8, "menos_cloth", 1, 2), (2, "intact_mask", 1, 1)]),
 "crusher": (.55, [(10, "mask_shard", 2, 4), (6, "reishi_dust", 2, 3), (2, "intact_mask", 1, 1)]),
 "lesser_hollow": (.35, [(20, "mask_shard", 1, 1), (1, "intact_mask", 1, 1)]),
 "winged_hollow": (.40, [(10, "mask_shard", 1, 2), (8, "reishi_dust", 1, 1), (4, "menos_cloth", 1, 1), (1, "intact_mask", 1, 1)]),
 "adjuchas": (.50, [(5, "mask_shard", 2, 3), (4, "reishi_dust", 1, 3), (2, "intact_mask", 1, 1)]),
 "menos_grande": (.60, [(12, "menos_cloth", 2, 4), (7, "mask_shard", 2, 4), (1, "intact_mask", 1, 1)]),
 "countsworn": (.65, [(16, "hourglass_steel", 1, 1), (5, "mask_shard", 1, 2), (5, "reishi_dust", 1, 3), (1, "intact_mask", 1, 1)]),
 "murmur": (.65, [(9, "dawn_thread", 1, 1), (4, "reishi_dust", 1, 3)]),
 "tethered": (.65, [(18, "fetter_iron", 1, 1), (6, "reishi_dust", 2, 4), (1, "intact_mask", 1, 1)]),
 "wakeful": (.65, [(18, "watch_silver", 1, 1), (6, "reishi_dust", 2, 3), (3, "soul_candy", 1, 1)]),
}
def build(res):
    for n, (chance, what) in ORDINARY.items():
        p = os.path.join(res, f"data/ssbleach/loot_tables/entities/{n}.json"); assert os.path.exists(p), n
        json.dump({"type": "minecraft:entity", "pools": [{"rolls": 1,
            "conditions": [{"condition": "minecraft:killed_by_player"}, {"condition": "minecraft:random_chance_with_looting", "chance": chance, "looting_multiplier": .05}],
            "entries": [{"type": "minecraft:item", "weight": w, "name": B + i, "functions": [] if a == b == 1 else [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": a, "max": b}}]} for w, i, a, b in what]}]}, open(p, "w"), indent=1)
