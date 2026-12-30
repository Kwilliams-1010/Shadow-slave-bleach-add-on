"""The Hogyoku: what's said about it, its pages, quests and book, and what it leaves on people (the last part is run by hand). Rules: kin/Evolution.java. All original art and words.
python3 tools/hogyoku.py src/main/resources [1 2 3]"""
import json, math, os, sys
K = "evolve.ssbleach."; I = "item.ssbleach."
STEPS = (("Mezame", "Waking Up", "Awakened", 1), ("Shinka", "Growing Past It", "Ascended", 1), ("Kyokuchi", "The Far End", "Transcendent", 2))
RACES = {"reaper": ("Soul Reaper", ("the blow after Stillness hits 90% harder instead of 50%", "you do 20% more damage with your own zanpakut\u014d instead of 10%", "the blow after Stillness also hits everybody standing near")),
 "hollow": ("Hollow", ("defeating enemies heals you 75% more", "Howl reaches 3 blocks further and hits 60% harder", "your wounds close by themselves: 1% of your health every second")),
 "unmasked": ("Unmasked", ("Unfold lasts 10 seconds longer", "you take 12% less damage, always", "while unfolded you do 45% more damage instead of 25%")),
 "wakeful": ("Wakeful", ("your essence comes back two and a half times as fast", "Hollows don't hurt you more than anybody else any longer", "you do 30% more damage to anyone 12 blocks away or further")),
 "keepsaker": ("Keepsaker", ("Bright Step is ready 40% sooner", "Whole Heart makes you hit 45% harder instead of 25%", "once every 10 minutes, a blow that would kill you doesn't, and you're back at 40% health")),
 "bearer": ("Maskbearer", ("your mask stays on half again as long", "with your mask on you do 45% more damage instead of 30%", "with your mask on you take 30% less damage instead of 15%, and heal twice as much from your hits"))}
cap = lambda s: s[0].upper() + s[1:] + "."
TEXT = {I+"hogyoku": "H\u014dgyoku", I+"hogyoku.desc": "Right-click to evolve your race. There are three steps.", I+"hogyoku.desc.over": "Reapers and Hollows: sneak and right-click to cross over to the other side instead.",
 I+"hogyoku_fragment": "H\u014dgyoku Fragment", I+"hogyoku_fragment.desc": "It's warm, and it wants the other eight. Nine make a H\u014dgyoku.",
 K+"found": "+%s H\u014dgyoku Fragment", K+"nobody": "You need a race first. Type /ssbleach race.", K+"no_other_side": "Only Reapers and Hollows have another side to cross to.", K+"done": "There's nothing left for it to wake. You're as far as you go.", K+"done.over": "You're as far as you go. Sneak and right-click to cross over instead.",
 K+"rank": "You need to be %s before it answers you.", K+"rank.1": "Awakened", K+"rank.2": "Ascended", K+"rank.3": "Transcendent", K+"more": "This step takes %s of them.", K+"sure": "Right-click again if you want it.",
 K+"ask": "It could make more of you. %1$s: %2$s", K+"ask.over": "It could take down the wall between what you are and what you hide. You'd be: %1$s. You keep how far you've evolved.",
 K+"gains": "+%1$s hearts, +%2$s attack damage, +%3$s armor", K+"now": "%1$s: %2$s", K+"seen": "%1$s has come to the far end of what a %2$s can be.", K+"held": "It ought to have ended there. Whatever you kept all this time wouldn't let go of you.",
 K+"sheet": "Evolved: %1$s (%2$s of %3$s)", "admin.ssbleach.evolve": "evolved to %s", "admin.ssbleach.evolve.none": "isn't evolved any more", "admin.ssbleach.info.evolve": "Evolved: %1$s of %2$s"}
for i, (n, m, *_ ) in enumerate(STEPS): TEXT[K + f"step.{i+1}"] = f"{n} ({m})"
for k, (_, w) in RACES.items(): TEXT.update({K + f"{k}.{i+1}": cap(t).replace("%", "%%") for i, t in enumerate(w)})
def entry(t, *l): return {"title": t, "lines": list(l)}
CHAPTER = {"id": "ssbleach_hogyoku", "title": "The H\u014dgyoku", "icon": "ssbleach:hogyoku", "entries": [
  entry("The H\u014dgyoku", "Somebody made one of these once, broke it, and was sorry about both. The pieces are in anything that ever ate well.", "", "A **H\u014dgyoku** makes more of whatever you already are. It **evolves your race**, three times over.", "", "**Fragments**", "", "- **Every boss:** 3 the first time you beat it, and 1 every time after that. Rematches at level 2 and up give more.", "- **A wild Vasto Lorde:** 2, for everybody near", "- **An invasion you drive back:** 1, or 2 from the big ones", "- **Any other Hollow**, now and then. The bigger it is, the likelier.", "", "They go straight into your bag. Put **nine** together on a crafting table for one H\u014dgyoku."),
  entry("Evolving", "Hold it and **right-click**. It tells you what you'd get, and asks if you're sure.", "", *[f"{i+1}. **{n} ({m}):** {c} H\u014dgyoku, from **{r}** on" for i, (n, m, r, c) in enumerate(STEPS)], "", "**Everybody gets, by the last step:** 7 more hearts, 7 more attack damage, 6 armor, and a race power that's ready a third sooner. The rest depends on your race.", "", "Crystal grows on you with each step, in your race's color. You keep it if you ever change race, and get the new race's gains instead."),
  *[entry(f"Evolving: {n}", *[f"{i+1}. **{STEPS[i][0]}:** {t}." for i, t in enumerate(w)]) for n, w in RACES.values()],
  entry("Crossing Over", "There's another thing it can do. It takes down walls.", "", "- A **Soul Reaper** who sneaks and right-clicks becomes a **Maskbearer**", "- A **Hollow** who sneaks and right-clicks becomes an **Unmasked**", "", "It takes one H\u014dgyoku, and you have to be **Ascended**. It's the short way: you can still go inside your own sword and do it by hand.")]}
F = lambda f, t: [{"type": "flag", "tag": "ssbleach", "flag": f, "text": t}]
QUESTS = [("warm_to_the_touch", "Warm to the Touch", "There's something in the strongest Hollows that isn't theirs. Beat one that's worth it, and look at what's left. Read The H\u014dgyoku in the handbook.", "It hummed when you picked it up. It stopped when you put it down. You picked it up again.", "awakened", "ssbleach:hogyoku_fragment", F("fragment", "Find a H\u014dgyoku Fragment"), {"coins": 150, "items": [{"item": "ssbleach:hogyoku_fragment", "count": 2}]}, "thin_them_out", 9065),
 ("more_of_you", "More of You", "Nine fragments make a whole one. Hold it, and right-click. Then again, if you're sure.", "You're the same as you were. There's only more of it.", "awakened", "ssbleach:hogyoku", F("evolved_1", "Evolve your race"), {"coins": 400, "items": [{"item": "ssbleach:hogyoku_fragment", "count": 3}]}, "warm_to_the_touch", 9066),
 ("the_far_end", "The Far End", "There are three steps, and you've taken one. See where it goes.", "There isn't any further. You looked.", "transcendent", "ssbleach:hogyoku", F("evolved_3", "Evolve your race three times"), {"coins": 1500, "items": [{"item": "ssbleach:soul_candy", "count": 32}]}, "more_of_you", 9067)]
for n, t, d, done, *_ in QUESTS: TEXT.update({f"quest.ssbleach.{n}.title": t, f"quest.ssbleach.{n}.desc": d, f"quest.ssbleach.{n}.done": done})
LORE = {"kin/nine_pieces": ("Nine Pieces", "scratched out, and scratched out again", 6, ["I wanted to know what was on the other side of the wall. There's a wall in everybody. I thought: it can't be holding anything up.", "It worked. That's the part they'll leave out. It worked perfectly, and I sat there looking at it, and it looked at me, and it asked what I wanted.", "I broke it into nine. I'd have done more, but it only breaks into nine. If you ever put it back together, don't ask it for something. Ask it for more of what you've got. It's better at that."])}
def build(res):
    D = os.path.join(res, "data/ssbleach")
    for n, _, _, _, rank, icon, obj, rew, need, order in QUESTS: json.dump({"type": "story", "order": order, "requires": ["ssbleach:" + need], "min_rank": rank, "icon": icon, "objectives": obj, "rewards": rew}, open(os.path.join(D, "quests", n + ".json"), "w", encoding="utf-8"), ensure_ascii=False, indent=1)
    for k, (title, by, w, pages) in LORE.items(): json.dump({"title": title, "author": by, "areas": ["ssbleach:kin"], "weight": w, "pages": pages}, open(os.path.join(D, f"lore_books/{k}.json"), "w", encoding="utf-8"), ensure_ascii=False, indent=2)
    p = os.path.join(D, "lore_people/unnamed.json"); au = json.load(open(p, encoding="utf-8")); au["authors"] = sorted(set(au["authors"]) | {b for _, b, _, _ in LORE.values()}); json.dump(au, open(p, "w", encoding="utf-8"), ensure_ascii=False, indent=2)
    json.dump({"type": "minecraft:crafting_shaped", "category": "misc", "pattern": ["###"] * 3, "key": {"#": {"item": "ssbleach:hogyoku_fragment"}}, "result": {"item": "ssbleach:hogyoku"}}, open(os.path.join(D, "recipes/hogyoku.json"), "w"), indent=2)

def draw(d_, keep, out):
    """The two of them, as art.py draws things: 32 across. d_ makes something to draw on."""
    d = d_(); P = lambda s: d.path(s)
    P("M 17.4 2 L 25 9.6 L 22.6 14.2 L 26 21.4 L 17 30.4 L 12.4 24.6 L 6.4 21 L 9.6 13 L 8.4 8.6 Z").fill((196,176,255), (92,64,196), (26,14,76), a=(9,4), b=(25,29), line=(14,8,40), lw=0.6)
    P("M 17.4 2 L 18.6 11.4 L 25 9.6 Z").fill((240,234,255), (150,124,240), a=(16,3), b=(24,12)); P("M 18.6 11.4 L 25 9.6 L 22.6 14.2 L 26 21.4 L 19.4 19 Z").fill((118,88,224), (52,32,140), a=(19,10), b=(26,22)); P("M 18.6 11.4 L 19.4 19 L 12.4 24.6 L 6.4 21 L 9.6 13 Z").fill((160,136,250), (70,46,170), a=(10,12), b=(18,24)); P("M 19.4 19 L 26 21.4 L 17 30.4 L 12.4 24.6 Z").fill((66,42,158), (24,12,70), a=(14,20), b=(24,30)); P("M 17.4 2 L 18.6 11.4 L 9.6 13 L 8.4 8.6 Z").fill((214,200,255), (124,98,232), a=(10,4), b=(17,13))
    P("M 17.4 2 L 18.6 11.4 L 19.4 19 L 17 30.4").pen((255,250,255,0.75), 0.4); P("M 18.6 11.4 L 25 9.6").pen((255,250,255,0.7), 0.35); P("M 9.6 13 L 18.6 11.4").pen((255,250,255,0.6), 0.35); P("M 12.4 24.6 L 19.4 19 L 26 21.4").pen((230,220,255,0.5), 0.35)
    d.circle(17.4, 16.6, 3.4).fill((255,255,255,0.95), (190,160,255,0), a=(17.4,16.6), r=3.4); P("M 11 10.4 L 14.8 6.2 L 15.4 10 Z").fill((255,255,255,0.8), (255,255,255,0.15), a=(11,7), b=(15,10)); keep(out + "hogyoku_fragment.png", d.rgba())
    d = d_(); d.circle(16, 16, 13.2).fill((158,136,255), (34,18,96), (8,4,30), a=(11.4,10.4), r=20, line=(8,4,26), lw=0.7)
    d.circle(16, 16, 11.8).fill((120,96,236,0.0), (18,8,60,0.55), a=(14,13), r=14)
    for k in range(9): a = k * 2 * math.pi / 9 - 1.3; b = a + 2 * math.pi / 9; x, y, u, v = 16 + 12.4 * math.cos(a), 16 + 12.4 * math.sin(a), 16 + 4.4 * math.cos(a + .35), 16 + 4.4 * math.sin(a + .35); d.path(f"M {x} {y} L {(x+u)/2 + math.sin(k*7)*1.1} {(y+v)/2 + math.cos(k*5)*1.1} L {u} {v}").pen((206,190,255,0.75), 0.42)       # where the pieces meet
    q = [(16 + r_ * math.cos(i * math.pi / 9 - 1.3 + .35), 16 + r_ * math.sin(i * math.pi / 9 - 1.3 + .35)) for i in range(18) for r_ in ((4.6,) if i % 2 == 0 else (2.1,))]
    d.circle(16, 16, 7.2).fill((200,176,255,0.75), (150,120,255,0), a=(16,16), r=7.2); d.path("M " + " L ".join(f"{x} {y}" for x, y in q) + " Z").fill((255,255,255), (206,188,255), a=(16,16), r=4.6); d.circle(16, 16, 1.5).fill((40,18,96), (12,6,36), a=(15.6,15.6), r=1.6)
    d.path("M 7.4 11.6 C 9 8 11.6 6.2 14.6 5.4 C 12.8 7.4 10.4 9.4 7.4 11.6 Z").fill((255,255,255,0.9), (255,255,255,0.25), a=(8,6), b=(14,11)); d.path("M 24.8 22.4 C 23 25 20.6 26.6 17.8 27.2").pen((190,170,255,0.7), 0.8); keep(out + "hogyoku.png", d.rgba())

def grown(step):
    """What it leaves: dark crystal, coming up out of the shoulders and the spine, and at the end out of the air as well."""
    import numpy as np
    from sculpt import A, ball, cone, unit
    from court import Dressed
    from shapes import slab
    f = Dressed(.4); f.bone("body", None, (0, 24, 0)); f.bone("head", None, (0, 24, 0)); f.bone("right_arm", None, (-5, 22, 0)); f.bone("left_arm", None, (5, 22, 0)); f.apart = {"right_arm", "left_arm", "head"}; r = np.random.default_rng(300 + step)
    def crystal(n, o, d, L, w):
        o, d = A(*o), unit(A(*d)); e = unit(np.cross(d, A(.3, .2, .9))); g = np.cross(d, e); N = [unit(e * math.cos(a) + g * math.sin(a)) for a in np.arange(6) * math.pi / 3 + .3]; T = [unit(q * .82 + d * .57) for q in N]
        def s(p): q = p - o; body = np.max([q @ m - w for m in N], 0); tip = np.max([(q - d * L) @ m for m in T], 0); return np.maximum(np.maximum(body, tip), -(q @ d) - .8) * .85
        f.wear(n, s, 0); f.light(n, cone(tuple(o + d * .1 + e * w * .93), .12, tuple(o + d * L * .62 + e * w * .93), .05))
    f.flesh("body", ball((0, 19, 0), (1, 1, 1)))
    for m, n in ((1, "left_arm"), (-1, "right_arm")):
        for k in range(1 + step): a = -1.0 + 2.0 * (k + .5) / (1 + step); crystal(n, ((6.0 + .5 * abs(a)) * m, 23.6, 1.7 * a), ((.55 + .25 * r.random()) * m, 1, .55 * a), 1.9 + .75 * step + 1.0 * r.random(), .44 + .09 * step)
        if step > 1: [crystal(n, (8.1 * m, 19.6 - 1.5 * k, .3), (1.0 * m, .8, .5), 1.3 + .5 * r.random() + .4 * (step - 2), .34) for k in range(step)]
    for k in range(1 + 2 * step): y = 23.2 - (1.75 if step > 1 else 2.2) * k; crystal("body", ((.35 if k % 2 else -.35), y, 2.9), ((.3 if k % 2 else -.3), .75, 1), 1.7 + .6 * step - .22 * k + .5 * r.random(), .5 + .05 * step)
    if step == 3:
        for k in range(9): a = math.pi * (.06 + .88 * k / 8); R = 7.0 + .9 * (k % 2); o = (R * math.cos(a), 28.2 + R * math.sin(a), 4.6); crystal("head", o, (math.cos(a), math.sin(a), .12), 1.7 + 1.3 * math.sin(a), .42)                              # nine of them, behind the head, and nothing's holding them up
        for m in (1, -1): crystal("body", (2.7 * m, 22.6, 3.0), (.9 * m, .9, 1), 3.4, .6)
    return f
if __name__ == "__main__":
    sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
    import numpy as np
    from sculpt import A, noise3, smooth, mix, build as sculpt, preview
    for i in [int(v) for v in sys.argv[2:]] or (1, 2, 3):
        f = grown(i); f.tidy = False; f.matte = False
        def paint(p, n, kind, edge, f=f):
            up = np.clip(.5 + .5 * n[:, 1] - .2 * n[:, 2] + .12 * noise3(p, 1.1, 311), 0, 1); c = mix(np.broadcast_to(A(112, 106, 136), p.shape), (255, 253, 255), up ** .9); vein = 1 - smooth(0, .05, np.abs(noise3(p, 1.6, 312, 2))); c = mix(c, (255, 255, 255), .5 * vein); g = np.zeros_like(p); g += (vein * 70)[:, None]; m = kind == 2; c[m] = 255; g[m] = 255; return c, g
        d = sculpt(f, paint, (-13, 9, -4), (13, 41 if i == 3 else 31, 9), .115, 5000 + 1500 * i, 768, sys.argv[1] + "/assets/ssbleach/", f"evolved_{i}"); [preview(d, f"/tmp/evolved_{i}_{y}.png", y, 420) for y in (24, 205)]
