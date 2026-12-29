"""The nine Aspects of the town's own trades, and the zanpakutō as a Memory: their text and guide pages. All original."""
import os
from world import entry
RANKS = ["Dormant", "Awakened", "Ascended", "Transcendent", "Supreme"]
# id: name, rank, desc, flaw, flaw text, short flaw, path, [(ability, name, text)] * 5, (bankai, name, text, [guide lines])
# The Starcaller was the Lamplighter until 2.11.0, and keeps its ids, so that nobody who has it loses it.
ASPECTS = {
 "lamplighter": ("Starcaller", "Dormant", "You know every star by name. Say one, and it comes down.",
  "No Sky Above", "With a roof over your head, you deal 15% less damage. Your Bankai lifts this.", "you deal less damage under a roof.", "Stars that fall where you look, burn where they land, and carry you from one to the next. Weaker under a roof.",
  [("set_a_lamp", "Call One Down", "A star falls where you look. It hits as it lands, then burns enemies beside it for 7 seconds."),
   ("follow_the_light", "Chase the Star", "Takes you to one of your own fallen stars, up to 40 blocks away. It picks the one you look at, and gives you back a heart."),
   ("warm_circle", "A Star's Warmth", "A small star lands beside you and stays warm for 7 seconds. It heals you and other players near it, and slows enemies."),
   ("spilled_oil", "Burning Tail", "A star skims the ground in front of you, as far as 9 blocks. What it passes over stays alight."),
   ("every_lamp_lit", "Meteor Shower", "Stars fall around you in four rings, and then the biggest one comes down.")],
  ("lane_of_a_thousand_lamps", "Night of Falling Stars", "They don't wait to be called any more.", ["A star falls on somebody near you every 2 seconds", "Every star on the ground throws fire at enemies near it", "20% faster, 3 more attack damage and 6 more armor"])),
 "gravekeeper": ("Gravekeeper", "Dormant", "You dig, and you wait. You're hard to move and hard to hurt, and they all come to you in the end.",
  "Never Seen One Run", "You're always 10% slower. In return you take 12% less damage.", "you're a little slower than everyone else.", "Slow and very hard to kill. Holds enemies in place and brings stones up under them.",
  [("spadeful", "Spadeful", "Throws earth in front of you. It hurts, blinds and slows."),
   ("dig_in", "Dig In", "You go under for nearly 2 seconds, where hardly anything can hurt you. Then you come back up, and that hurts everybody close by."),
   ("open_plot", "Open Plot", "A plot opens where you look and holds everyone in it for 3 seconds."),
   ("a_row_of_stones", "A Row of Stones", "A headstone comes up under each of the 6 nearest enemies you can see."),
   ("full_yard", "Full Yard", "Graves open all around you. Everybody is held, and then everybody is hit. You heal for each of them.")],
  ("the_yard_remembers", "The Yard Remembers", "Nothing moves you. Stones keep coming up, and whoever falls gets one of their own.", ["A stone comes up under an enemy every second and a half", "Whoever you defeat leaves a stone that hurts the others, and heals you 2 hearts", "12 more armor, 4 more attack damage, and nothing knocks you back"])),
 "kite_runner": ("Kite Runner", "Awakened", "The kite is only there to be looked at. The strings are the dangerous part.",
  "Light Bones", "Enemies deal 15% more damage to you. Falling never hurts you at all.", "enemies hurt you more, but falls don't.", "Quick and high up: strings that cut, a kite to ride, and 20% more damage while you're in the air.",
  [("razor_line", "Razor Line", "A tight string flies out in front of you, wide and very fast."),
   ("catch_the_wind", "Catch the Wind", "A kite throws you up and forward, and then lets you down gently. You deal 20% more damage while you're off the ground."),
   ("reel_in", "Reel In", "Hooks the enemy you look at, up to 22 blocks away, and drags it to you."),
   ("tailspin", "Tailspin", "Your kite goes out spinning and comes back, and cuts the whole way."),
   ("high_wind", "High Wind", "The wind takes everyone within 13 blocks up, and then lets go of them.")],
  ("a_hundred_strings", "A Hundred Strings", "Strings in every direction, all of them tight.", ["Strings cut enemies within 11 blocks, over and over", "You jump far higher", "35% faster, 25% faster swings and 3 more attack damage"])),
 "bell_ringer": ("Bell Ringer", "Awakened", "Everything you do is heard, and most of it is felt.",
  "Everybody Hears", "Each time you use an ability, every enemy within 28 blocks that wasn't after anyone comes after you.", "using an ability calls every enemy nearby.", "Rings that hit everything around you, and one that answers a blow. Everybody nearby will hear you.",
  [("toll", "Toll", "One note. It hits everyone within 6 blocks and pushes them back. Every 5th blow of your sword rings too."),
   ("echo", "Echo", "Leaves a bell where you look. It rings by itself, five times."),
   ("hush", "Hush", "Quiets everyone in front of you: they're weaker, slower, and lose track of who they were after."),
   ("answer", "Answer", "Listen for two and a half seconds. The next blow does 80% less to you, and the answer hits everyone around."),
   ("last_bell", "Last Bell", "The biggest bell there is comes down where you look, and goes on ringing.")],
  ("one_note_forever", "One Note, Forever", "It rings every 2 seconds, and never quite dies away.", ["It rings every 2 seconds, and each is louder and wider than the last", "8 more armor and 5 more attack damage", "10% faster"])),
 "thornwright": ("Thornwright", "Ascended", "You keep a garden, and the garden drinks.",
  "Nothing Is Free", "Your abilities cost health as well as essence. They never take the last of it.", "your abilities cost health too.", "Hits hard and pays for it in health, then drinks it back. Strongest when badly hurt.",
  [("prick", "Prick", "A thorn comes up under the enemy you look at. It costs a little under a heart."),
   ("through_the_hedge", "Through the Hedge", "Dash 11 blocks and leave thorns the whole way. It costs half a heart."),
   ("bloodroot", "Bloodroot", "Roots hold everyone where you look, and drink from them for you. It costs a heart."),
   ("red_harvest", "Red Harvest", "Thorns fan out in front of you. The less health you have left, the harder they hit. It costs a heart."),
   ("garden_of_debts", "Garden of Debts", "It takes a quarter of your health, then grows outward in five waves and pays you back.")],
  ("the_house_that_grew", "The House That Grew", "It grows wherever you walk.", ["Thorns come up around you and hurt everyone within 6 blocks", "Your sword heals you for a quarter of what it deals", "Whoever strikes you is pricked for it", "6 more attack damage, 5 more armor and 15% faster"])),
 "wirewalker": ("Wirewalker", "Ascended", "You string lightning from one person to the next, the way others string lamps.",
  "Don't Get Wet", "In water or rain, you take 25% more damage.", "you take more damage in water and rain.", "Lightning that jumps between enemies, and a wire to ride. Stay out of the rain.",
  [("live_wire", "Live Wire", "Lightning from you to an enemy, and on to 3 more, a little weaker each time."),
   ("ride_the_wire", "Ride the Wire", "You're beside the enemy you look at, up to 22 blocks away, before the light has gone."),
   ("static_net", "Static Net", "A net of wires where you look, for 5 seconds. Everyone in it is hurt and can hardly walk."),
   ("grounding", "Grounding", "For 4 seconds you take half the damage. Then what you soaked up goes back out."),
   ("the_whole_grid", "The Whole Grid", "Lightning all around you for 4 seconds, wherever you go.")],
  ("city_without_a_switch", "City Without a Switch", "Every wire is live, and you're standing in the middle of them.", ["Lightning leaves you every second and jumps between enemies", "A blow of your sword jumps to 3 others", "30% faster, 30% faster swings and 3 more attack damage"])),
 "tidewright": ("Tidewright", "Supreme", "The moon does the pulling. You tell it when.",
  "Day Work", "By day, under the open sky, you deal 20% less damage. At night you deal 15% more. In worlds where the time never changes, neither happens.", "you're weaker by day and stronger at night.", "Pulls them in, throws them out, and brings the moon down. Best at night.",
  [("tide", "Tide", "The tide comes in: everyone within 10 blocks is pulled to you. Use it again and it goes out, much harder."),
   ("moonstep", "Moonstep", "Dash 13 blocks. The moon you leave behind bursts."),
   ("two_crescents", "Two Crescents", "Two crescents go round you for 6 seconds and cut whatever they reach."),
   ("drowned_light", "Drowned Light", "Moonlight falls where you look for 4 seconds. It hurts and slows enemies, and heals you if you stand in it."),
   ("moonfall", "Moonfall", "The moon comes down where you look, and everyone near is dragged under it first.")],
  ("the_second_moon", "The Second Moon", "A moon of your own. In, and out, and in.", ["Every 2 seconds the tide comes in, or goes out", "You jump higher and fall slowly", "Day and night stop mattering", "25% faster, 6 more attack damage and 6 more armor"])),
 "weighmaster": ("Weighmaster", "Sacred", "Everybody weighs something, and you know how much.",
  "Won't Lean on Anyone", "Enemies with less than a quarter of their health take 25% less damage from you. Your Bankai lifts this.", "you deal less damage to enemies who are nearly gone.", "The bigger they are, the harder it hits. Slow to finish what's nearly dead.",
  [("weigh", "Weigh", "Hits the enemy you look at, and hits harder the more health it has left."),
   ("put_it_down", "Put It Down", "Dash 9 blocks and land with your whole weight."),
   ("even_hands", "Even Hands", "Ties you to the enemy you look at for 7 seconds. You take half of what hits you, and it takes the rest."),
   ("take_the_measure", "Take the Measure", "Weighs everyone within 11 blocks. Those with more health than you are hit much harder. The others are held."),
   ("the_last_weight", "The Last Weight", "Great scales come down on whoever has the most health left. Everyone else gets about half.")],
  ("court_of_even_hands", "Court of Even Hands", "The court sits, and whoever has the most answers first.", ["Every second, the enemy with the most health is hit and slowed", "You take 20% less damage", "10 more armor and 7 more attack damage, and you're hard to push"])),
 "wordless": ("Wordless", "Divine", "What was there before anything had a name. You can strike things out, and you can borrow.",
  "Hard to Fill", "Your essence comes back 35% slower.", "your essence comes back slower.", "Strikes out what protects them, and borrows all eight elements. Your essence comes back slowly.",
  [("strike_out", "Strike Out", "One black stroke that flies ahead of you. Whatever was helping the ones it hits stops helping."),
   ("between_the_lines", "Between the Lines", "Dash 16 blocks, straight through people. Each of them is cut once."),
   ("the_margin", "The Margin", "Blank pages go round you for 6 seconds. Arrows vanish inside, enemies are slowed and hurt, and you take less damage."),
   ("borrowed_names", "Borrowed Names", "All eight elements, one after another, on whoever is nearest."),
   ("full_stop", "Full Stop", "Everyone within 15 blocks stops. Then it's over.")],
  ("a_page_with_nothing_on_it", "A Page With Nothing on It", "It has no name of its own, so it keeps trying on others.", ["It borrows another element every second or so, and hits somebody with it", "30% faster, 20% faster swings, 7 more attack damage and 8 more armor"])),
}
OLD = {"Byakuya": "Transcendent", "Hitsugaya": "Transcendent", "Ichigo": "Supreme", "Yamamoto": "Sacred", "Aizen": "Divine"}
TEXT = {"ability.ssbleach.follow_the_light.none": "None of your stars have fallen nearby.",
 "memory.ssbleach.relic_zanpakuto": "Your Zanpakutō", "memory.ssbleach.relic_zanpakuto.desc": "Your own blade, kept in your soul. Summon it when you need it. It grows as you use it, like any other Memory, and it can't be traded or broken up.",
 "zanpakuto.ssbleach.memory": "Your zanpakutō is a Memory now. Open your Soul Sea to summon it or put it away.",
 "zanpakuto.ssbleach.memory.full": "Your zanpakutō is a Memory now, but your soul has no room, so it's waiting in your vault. Until you make room and take it out, the sword stays a sword you carry.",
 "zanpakuto.ssbleach.grown": "Grown: %1$s more damage, and its Shikai, Bankai and arts hit %2$s%% harder",
 "item.ssbleach.asauchi.weak": "This Aspect is %1$s. Your soul has to be %2$s or higher before a blade can give you that.",
 "item.ssbleach.asauchi.ask.lose.own": "You'll lose your current Aspect, %s, and its abilities. This one fights with your own zanpakutō, and the Asauchi is used up.",
 "item.ssbleach.asauchi.ask.none.own": "This Aspect fights with your own zanpakutō. The Asauchi is used up.",
 "item.ssbleach.asauchi.desc": "A blade with no name yet. Right-click to let it change your Aspect. How rare an Aspect it can give depends on your own rank.",
 "item.ssbleach.grain_of_zero.desc": "Right-click to change from one of this add-on's Aspects to another.", "item.ssbleach.grain_of_zero.none": "It only works for someone who carries one of this add-on's Aspects."}
for k, (name, rank, desc, fn, ft, fs, path, ab, (b, bn, bt, bl)) in ASPECTS.items():
    TEXT.update({f"aspect.ssbleach.{k}": name, f"aspect.ssbleach.{k}.desc": desc, f"aspect.ssbleach.{k}.flaw": fn, f"aspect.ssbleach.{k}.flaw.desc": ft, f"flaw.ssbleach.{k}": f"{fn}: {fs}", f"item.ssbleach.asauchi.path.{k}": path, f"transformation.ssbleach.{b}": bn, f"transformation.ssbleach.{b}.desc": bt})
    for i, n, t in ab: TEXT[f"ability.ssbleach.{i}"] = n; TEXT[f"ability.ssbleach.{i}.desc"] = t
def ranked(r): return ", ".join([n for n, q in OLD.items() if q == r] + [v[0] for v in ASPECTS.values() if v[1] == r])
CHAPTER = {"id": "ssbleach_offices", "title": "Aspects by Rank", "icon": "ssbleach:asauchi", "entries": [
  entry("Fourteen Aspects", "This add-on has fourteen Aspects, two for each of Shadow Slave's seven ranks. When the Spell gives you an Aspect it picks a rank first, and the higher ranks come up much less often. **/aspects** lists the chances.", "", *[f"- **{r}:** {ranked(r)}" for r in RANKS + ["Sacred", "Divine"]], "", "Of the nine below, the higher ones also hit a little harder. If you already have an Aspect, nothing changes."),
  entry("Choosing One", "An **Asauchi** lets you choose, and so does a **Grain of Zero** if you already have one of the fourteen. Either can give you an Aspect up to two ranks above your own soul: at Dormant that's anything up to Ascended, and at Supreme it's all of them.", "", "Ichigo, Byakuya, Hitsugaya, Yamamoto and Aizen each come with a sword. The other nine fight with **your own zanpakutō**: all their abilities hit 15% harder while you hold it."),
  *[entry(f"{name} ({rank})", desc, "", *[f"{j + 1}. **{n}** ({RANKS[j]}): {t}" for j, (i, n, t) in enumerate(ab)], "", f"**Bankai, {bn}** (Transcendent):", *[f"- {l}" for l in bl], "", f"**Flaw, {fn}:** {ft}") for k, (name, rank, desc, fn, ft, fs, path, ab, (b, bn, bt, bl)) in ASPECTS.items()],
]}
MEMORY = entry("A Memory of Your Own", "Once you're part of the Spell, your zanpakutō is one of your **Memories**. Open your **Soul Sea** to summon it or put it away. You don't have to carry it, you can't drop it, and nobody can take it.", "", "- **It levels up.** Defeat things with it in your hand, or feed it soul shards in the Soul Sea. At level 5 you can reforge it to the next tier, and there are eight. Each new tier has to be opened by a chapter of the story first: see **The Road**.", "- **Every level** gives it 0.6 more damage, and its Shikai, Bankai and arts hit 2% harder. Tiers count as five levels. It gains enchantments and small bonuses too, like any other Memory.", "- Everything it could do before, it still does.", "- It can't be traded or broken up.", "- It takes one Memory slot. If your soul is full, it waits in your vault, and you carry the sword as before until you make room.", "", "**/ssbleach zanpakuto** calls it too.")

def star(path):
    """A star on its way down, for the one who calls them."""
    import cv2, numpy as np
    y, x = (np.mgrid[0:512, 0:512] + 0.5) / 512; a, b = 0.35, 0.65; px, py = x - a, y - b; along, across = (px - py) / 2 ** 0.5, (px + py) / 2 ** 0.5; t = np.clip(1 - along / 0.74, 0, 1) * (along > 0)
    tail = np.exp(-(across / (0.014 + 0.105 * t ** 1.4)) ** 2) * t ** 0.8; core = np.exp(-(across / (0.008 + 0.045 * t ** 2)) ** 2) * t ** 1.6; r, th = np.hypot(px, py), np.arctan2(py, px)
    edge = 0.115 + 0.16 * np.abs(np.cos(2 * th)) ** 7 + 0.05 * np.abs(np.sin(2 * th)) ** 7; body = np.clip((edge - r) * 90, 0, 1); lit = np.clip(1.1 - r / 0.26, 0, 1); halo = np.exp(-(r / 0.22) ** 2)
    mix = lambda p, q, k: p + (np.array(q, float) - p) * np.clip(k, 0, 1)[..., None]; c = mix(np.full((512, 512, 3), (240.0, 116, 40)), (255, 214, 130), core); c = mix(c, (255, 200, 104), halo); c = mix(c, (255, 236, 176), body); c = mix(c, (255, 255, 250), body * lit); al = np.clip(np.maximum(np.maximum(0.95 * tail, core), np.maximum(body, 0.6 * halo)), 0, 1)
    p = cv2.resize(np.dstack([c * al[..., None], al * 255]).astype(np.float32), (128, 128), interpolation=cv2.INTER_AREA); k = np.maximum(p[..., 3:] / 255, 1e-3); cv2.imwrite(path, np.dstack([np.clip(p[..., 2::-1] / k, 0, 255), p[..., 3]]).astype(np.uint8))
PICTURE = {"lamplighter": ("star", (255, 198, 90)), "gravekeeper": ("grave", (185, 196, 162)), "kite_runner": ("kite", (143, 220, 255)), "bell_ringer": ("bell", (232, 176, 106)), "thornwright": ("blood", (216, 50, 94)), "wirewalker": ("storm", (247, 226, 107)), "tidewright": ("moon", (196, 210, 255)), "weighmaster": ("scales", (234, 217, 160)), "wordless": ("page", (242, 241, 234))}
def icons(seen, out):
    """Little pictures of what each one is known for, cut out of the views of the sculpts that shapes.py leaves behind."""
    import cv2, numpy as np
    for k, (n, c) in PICTURE.items():
        if n == "star": star(f"{out}/office_{k}.png"); continue
        im = cv2.imread(f"{seen}/art_{n}_24.png").astype(np.float32); there = np.any(im != 96, 2); lit = np.all(im >= 250, 2)
        rgb = np.where(lit[..., None], im, im * np.array(c[::-1], np.float32) / 255 * 1.12); a = there.astype(np.float32)
        ys, xs = np.nonzero(there); m = max(np.ptp(ys), np.ptp(xs)) / 2 * 1.06; cy, cx = (ys.min() + ys.max()) / 2, (xs.min() + xs.max()) / 2; M = np.float32([[128 / (2 * m), 0, 64 - cx * 64 / m], [0, 128 / (2 * m), 64 - cy * 64 / m]])
        big = cv2.warpAffine(np.dstack([rgb * a[..., None], a * 255]), np.float32(M * 4), (512, 512), flags=cv2.INTER_LINEAR); s = cv2.resize(big, (128, 128), interpolation=cv2.INTER_AREA); al = s[..., 3:] / 255
        cv2.imwrite(f"{out}/office_{k}.png", np.dstack([np.clip(s[..., :3] / np.maximum(al, 1e-3), 0, 255), s[..., 3]]).astype(np.uint8))
if __name__ == "__main__":
    import sys
    icons(sys.argv[2], sys.argv[1] + "/assets/ssbleach/textures/gui")
