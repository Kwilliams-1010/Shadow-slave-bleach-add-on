import shutil
"""Writes the add-on's text, item models, guide pages and (original) item textures."""
import json, os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
root = os.path.join(sys.argv[1], "assets/ssbleach")
def dump(path, obj):
    with open(os.path.join(root, path), "w", encoding="utf-8") as f:
        json.dump(obj, f, ensure_ascii=False, indent=2)

L = {}
L["item.ssbleach.zangetsu"] = "Zangetsu"
L["item.ssbleach.zanpakuto"] = "Zanpakutō"
L["memory.ssbleach.zangetsu"] = "Zangetsu"
L["memory.ssbleach.zangetsu.desc"] = "A broad, heavy blade. In Ichigo's hands, Getsuga Tenshō charges a third faster."

L["aspect.ssbleach.ichigo"] = "Ichigo"
L["aspect.ssbleach.ichigo.desc"] = "A Shinigami's power with a Hollow underneath. You cut from far away, move faster than eyes can follow, and carry something inside that wants out."
L["aspect.ssbleach.ichigo.flaw"] = "The Hollow Within"
L["aspect.ssbleach.ichigo.flaw.desc"] = "Below a quarter of your health, your Hollow can take over for 4 seconds. You hit 40% harder, but none of your abilities answer. It then rests for a minute."
L["flaw.ssbleach.ichigo"] = "The Hollow Within: at low health it takes over."
L["aspect.ssbleach.ichigo.takeover"] = "Something else is holding the sword."
L["aspect.ssbleach.ichigo.takeover.locked"] = "The Hollow won't let you."
L["aspect.ssbleach.ichigo.sealed"] = "Your power is spent. It returns in %ss."
A = {
 "getsuga_tensho": ("Getsuga Tenshō", "Press to gather, press again to release (or wait for the full charge). A flying crescent cuts through every enemy in its path. The longer the charge, the wider, farther and harder it cuts."),
 "flash_step": ("Flash Step", "Cross up to 10 blocks in an instant, wherever you look. It never passes through walls. In Bankai it's ready again almost at once."),
 "reiatsu": ("Reiatsu", "Let your spiritual pressure fall on everything within 8 blocks: enemies are hurt, slowed and weakened for 5 seconds. Weak ones are crushed."),
 "hollow_mask": ("Hollow Mask", "You deal 50% more damage and heal from what you deal, but the mask eats 1 health a second. It never takes your last heart. It lasts 15 seconds at first: the more you wear it, the longer it stays on and the less it eats. Use it again to take it off."),
 "final_getsuga": ("Final Getsuga", "Stand and gather everything, then let go: one enormous slash. It ends your Bankai and seals every ability for 60 seconds."),
}
for k, (n, d) in A.items():
    L[f"ability.ssbleach.{k}"] = n; L[f"ability.ssbleach.{k}.desc"] = d
L["ability.ssbleach.flash_step.blocked"] = "There's no room to step there."
L["ability.ssbleach.reiatsu.nobody"] = "There's nobody close enough to feel it."
L["ability.ssbleach.hollow_mask.on"] = "The mask closes over your face."
L["ability.ssbleach.final_getsuga.gather"] = "Everything you have gathers in the blade..."
L["ability.ssbleach.final_getsuga.sealed"] = "Everything you had is gone."
L["transformation.ssbleach.bankai"] = "Bankai"
L["transformation.ssbleach.tensa_zangetsu"] = "Tensa Zangetsu"
L["transformation.ssbleach.tensa_zangetsu.desc"] = "Much faster, much stronger, and the Getsuga turns black."

Q = [
 ("You wake up inside your own soul. What's there?", ["A field on fire that never burns down", "A frozen lake with no wind", "A city at night, in the rain", "A mountain above the clouds"]),
 ("Someone far stronger than you is in your way.", ["Strike first, before they're ready", "Stand there until they get tired", "Watch, and wait for one mistake", "Go straight at them, hurt or not"]),
 ("A friend breaks a promise to you.", ["Tell them exactly how you feel", "Go quiet and keep your distance", "Forgive them, but remember it", "Let it go and move on"]),
 ("What are you most afraid of?", ["Being forgotten", "Being powerless when it matters", "Losing the people who are mine", "Breaking under the weight"]),
 ("There's a sword in your hand. Your first move?", ["Cut something far away", "Swing it all the way around me", "Go through them, blade first", "Hold it up and stand my ground"]),
 ("The sword speaks: \"What do you want from me?\"", ["Keep me alive", "Make me fast", "Make me strong", "Give me peace"]),
]
L["quiz.ssbleach.title"] = "The Blank Sword"
L["quiz.ssbleach.back"] = "Back"
for i, (q, a) in enumerate(Q, 1):
    L[f"quiz.ssbleach.q{i}"] = q
    for j, t in enumerate(a, 1): L[f"quiz.ssbleach.q{i}.a{j}"] = t
L["quiz.ssbleach.later"] = "The sword stays blank for now. Type /ssbleach quiz when you're ready."
L["quiz.ssbleach.done"] = "The blade tells you its name: %1$s. Release it with: \"%2$s!\""
L["quiz.ssbleach.already"] = "You already have a zanpakutō. If it's gone, type /ssbleach zanpakuto to call it back."
L["quiz.ssbleach.reset"] = "%s's zanpakutō is gone. They can take the quiz again."
L["quiz.ssbleach.reset.none"] = "%s has no zanpakutō yet."

Z = "zanpakuto.ssbleach."
for k, n, d in [("flame","Flame","Flame: cuts set enemies on fire."),("ice","Ice","Ice: cuts slow enemies down."),("storm","Storm","Storm: cuts jump to a second enemy nearby."),("wind","Wind","Wind: cuts throw enemies up and back."),("shadow","Shadow","Shadow: cuts blind and weaken enemies."),("moon","Moon","Moon: each enemy cut heals you a little."),("blood","Blood","Blood: cuts keep bleeding."),("stone","Stone","Stone: cuts toughen you for a moment.")]:
    L[Z+"element."+k] = n; L[Z+"element."+k+".desc"] = d
for k, n, d in [("fang","Fang","a flying slash"),("bloom","Bloom","a burst all around you"),("step","Step","a dash that cuts what it passes"),("ward","Ward","a guard that throws enemies back"),("lash","Lash","catches enemies in front of you and drags them in"),("swarm","Swarm","six splinters that find their own way to your enemies"),("echo","Echo","you step back, and what you left behind cuts twice"),("fall","Fall","you leap, and come down on them")]:
    L[Z+"style."+k] = n; L[Z+"style."+k+".desc"] = d
for k, n, d in [("thirst","Thirst","Thirst: a tenth of your damage returns as health."),("swift","Swift","Swift: you move 10% faster with it in hand."),("heavy","Heavy","Heavy: 2 more attack damage."),("calm","Calm","Calm: its Shikai costs a quarter less essence.")]:
    L[Z+"trait."+k] = n; L[Z+"trait."+k+".desc"] = d
L[Z+"blank"] = "A sword that belongs to nobody."
L[Z+"kind"] = "%1$s, %2$s"
L[Z+"shikai"] = "Shikai: %s"
L[Z+"bankai.on"] = "Bankai: %s!"
for k, n, born in (("steady", "Steady", ""), ("radiant", "Radiant: about one blade in five", "Something in the steel lights up. A Radiant blade: about one in five is born like this."), ("ageless", "Ageless: one blade in twenty-five", "Every sword in the room goes quiet. An Ageless blade: one in twenty-five is born like this.")): L[Z+"rarity."+k] = n; L[Z+"rarity."+k+".born"] = born; L[Z+"rarity."+k+".short"] = k.capitalize()
L.update({"scene.ssbleach.skip": "%s: skip", "scene.ssbleach.on": "Scenes are on.", "scene.ssbleach.off": "Scenes are off. /ssbleach scenes on brings them back.", "scene.ssbleach.busy": "Not right now."})
L[Z+"owner"] = "Bound to %s"
# ---- arts: zanpakuto/Arts.java
ARTS = {"flame": ("Pyre", "a pillar of fire where you look. It hits, then burns for 3 seconds", "a burst of fire around whoever you hit", "Last Bonfire", "three rings of fire, each wider than the last"),
 "ice": ("Frozen Road", "spikes of ice run along the ground in front of you and hold whoever they hit", "ice holds them for a moment", "Winter Stays", "everything within 14 blocks freezes, then shatters"),
 "storm": ("Called Down", "lightning on up to 4 enemies near you", "small bolts on 3 enemies nearby", "The Whole Sky", "lightning all around you, for nearly 4 seconds"),
 "wind": ("Stray Whirlwind", "a whirlwind walks ahead of you and takes people with it", "they go up, and you go faster", "The Still Middle", "a storm with you in the middle. Everybody else goes round, and then away"),
 "shadow": ("Behind You", "you step out of an enemy's own shadow, up to 20 blocks away, and strike", "their shadow cuts them as well", "No Lamp", "the lights go out. You can't be seen, and everybody nearby is hit three times"),
 "moon": ("Ebb and Flow", "a crescent that flies out and comes back, and cuts both ways", "you heal 3 health", "Long Night", "the moon comes down where you look, and you heal nearly a third of your health"),
 "blood": ("Thorn Toll", "thorns all around you. They cost a tenth of your health and give some back for whoever they hit", "a thorn that feeds you", "Everything Owed", "thorns spread out in waves and heal you up to 20 health. It costs 15% of yours to begin"),
 "stone": ("Standing Stones", "stones stand round you for 3 seconds and keep enemies out, then burst", "they're weakened, and you get a little extra health", "The Mountain Sits Down", "a mountain lands where you look")}
WEAPONS = {"fang_0": ("Twin Bite", "Split blade", "two flying slashes at once"), "fang_1": ("Full Circle", "Glaive", "a sweep all the way round that throws enemies back"), "bloom_0": ("Gust", "War fan", "a wind that throws enemies away and sends arrows back"), "bloom_1": ("Thrown Ring", "Ring blade", "it flies from enemy to enemy, up to 5, and comes home"),
 "step_0": ("Three Steps", "Winged blade", "you flash to 3 enemies and cut each one"), "step_1": ("Reap", "Scythe", "pulls in everyone in front of you. It hits twice as hard if they're below 30% health"), "ward_0": ("Closed Gate", "Shield blade", "for 4 seconds, hits from the front do 80% less, and some of it goes back"), "ward_1": ("Ground Breaker", "Mace", "you leap, land and break the ground"),
 "lash_0": ("Haul", "Hooked chain", "the hook catches an enemy or a wall, and pulls you there"), "lash_1": ("Long Arm", "Linked blade", "three wide cuts, each reaching further"), "swarm_0": ("Pinned", "Needle fan", "a needle falls on up to 5 enemies and holds them for 2 seconds"), "swarm_1": ("Loose Orbit", "Splintered blade", "splinters circle you for 6 seconds and cut whoever comes close"),
 "echo_0": ("Said Twice", "Twin swords", "for 7 seconds, every hit lands again a moment later at half strength"), "echo_1": ("Trading Places", "Mirrored blade", "you swap places with an enemy, and what you left there bursts. It doesn't work on bosses"), "fall_0": ("Aftershocks", "Great hammer", "three rings break the ground, each wider"), "fall_1": ("Split the Ground", "Great cleaver", "a line of stone tears open in front of you"),
 "bow": ("Arrow Rain", "Bow", "arrows fall where you look"), "claw": ("Five Cuts", "Claws", "five quick cuts, and the last is the hardest")}
for k, (n, d, four, ln, ld) in ARTS.items(): L["art.ssbleach."+k] = n; L["art.ssbleach."+k+".fourth"] = four; L["art.ssbleach."+k+".last"] = ln
MANIFEST = {
 "ground": ("the ground around you belongs to the blade, and hurts whoever stands on it", {"flame": ("Field of Cinders", "enemies on it burn"), "ice": ("White Acre", "enemies on it freeze in place, again and again"), "storm": ("Thunder's Floor", "lightning picks two of them every second"), "wind": ("The Open Eye", "it drags them to the middle"), "shadow": ("Night Indoors", "it blinds them, and you're faster in it"), "moon": ("Moonlit Court", "it heals you and your friends"), "blood": ("Red Garden", "it feeds you with what it takes"), "stone": ("Kingdom of Stones", "it slows them, and you take less damage in it")}),
 "host": ("seven copies of your blade circle you, cut whoever comes close, and fly where you send them", {"flame": ("Seven Torches", "each sets fire"), "ice": ("Seven Winters", "each slows"), "storm": ("Seven Rods", "each jumps to a second enemy"), "wind": ("Seven Swallows", "each throws its target"), "shadow": ("Seven Ravens", "each blinds"), "moon": ("Seven Lanterns at Sea", "each heals you a little"), "blood": ("Seven Debts", "each leaves a wound that bleeds"), "stone": ("Seven Pillars", "each toughens you")}),
 "giant": ("a blade as tall as a house stands behind you and falls where you tell it to", {"flame": ("The Furnace Bearer", "the ground burns where it lands"), "ice": ("Glacier's Edge", "ice stands where it lands"), "storm": ("Heaven's Tall Nail", "lightning follows it down"), "wind": ("Cloud Splitter", "it throws them into the air"), "shadow": ("Eclipse at Noon", "whoever it hits can't see"), "moon": ("The Fallen Crescent", "it heals you for each one it hits"), "blood": ("The Long Sentence", "what it cuts keeps bleeding"), "stone": ("Mountain Cleaver", "stone bursts up around it")}),
 "crown": ("all of it goes into you, and every swing sends a cut flying", {"flame": ("Sun on Both Shoulders", "you hit harder, and fire can't hurt you"), "ice": ("Crown of Frost", "you take less damage, and whoever comes close slows down"), "storm": ("Storm in the Bones", "you strike and move faster"), "wind": ("Weightless", "you run and jump like the wind"), "shadow": ("Wearing the Dark", "you're faster, and those near you are weaker"), "moon": ("Halo of Tides", "it heals you the whole time"), "blood": ("Heart Unsheathed", "you hit harder, and below half health it heals you"), "stone": ("Bones of Iron", "you take much less damage")})}
for k, (d, all_) in MANIFEST.items():
    for e, (n, more) in all_.items(): L[f"bankai.ssbleach.{k}_{e}"] = n; L[f"bankai.ssbleach.{k}_{e}.desc"] = f"{d}; {more}"
SAYS = {"ichigo": "Not one more person behind me gets hurt...", "byakuya": "Mind where you stand. They're falling...", "hitsugaya": "The weather is mine now...", "yamamoto": "I had hoped to grow old without this...", "aizen": "You've been looking the wrong way...", "lamplighter": "I know every one of you by name. Come down...", "gravekeeper": "Don't cover your mouth. It's too late for that...",
 "kite_runner": "Don't look up. It's better if you don't look up...", "bell_ringer": "Cover your ears. It won't help, but people like to...", "thornwright": "Hold still. It feels you when you move...", "wirewalker": "Don't touch anything...", "tidewright": "There's another one behind it...", "weighmaster": "Nothing gets away from me. I mean that quite literally...", "wordless": "I'm still hungry...", "impaler": "Stand anywhere you like...", "swordstorm": "I only need one of them to reach you...", "hydra": "Go on. Cut another one off...", "puppeteer": "Arms up. That's it. Everybody's watching...", "bone_colossus": "It's been asleep a long time. Don't apologise to it...", "night_terror": "You did check behind you, didn't you?..", "chainwarden": "Sit down. Nobody's going anywhere...", "harvester": "It's that time of the year...", "winterkill": "Stay just like that...", "leviathan": "It's all right. It's only curious...", "faultwalker": "You'll want to hold on to something. There isn't anything...", "faceless": "Which one of us were you talking to?..",
 "grand_fisher": "Something under the sand has been listening to your footsteps...", "shirotsuno": "The trees here lean away from one place...", "kazoe": "One. Two. Three...", "meridian": "She hasn't closed her eyes since the wall was built...", "omoshi": "That isn't the floor...", "toi": "It wants to ask you something..."}
for k, v in SAYS.items(): L["scene.ssbleach.says."+k] = v
for k, v in {"grand_fisher": "The White Desert", "shirotsuno": "The Forest of Menos", "kazoe": "The Court of Zero", "meridian": "The Long Watch", "omoshi": "The Plummet", "toi": "The Falling Palace"}.items(): L["scene.ssbleach.boss."+k] = v
L.update({"scene.ssbleach.shikai": "Shikai", "scene.ssbleach.born": "Your zanpakutō", "scene.ssbleach.rare": "Only rare blades have a Bankai scene now. /ssbleach scenes on brings the others back.", "scene.ssbleach.again": "You'll see first releases and boss entrances once more.", "art.ssbleach.nothing": "There's nothing there to catch.", "art.ssbleach.too_heavy": "It won't be moved."})
for k, (n, _, d) in WEAPONS.items(): L["art.ssbleach."+k] = n
L.update({"art.ssbleach.hold": "You need your own zanpakutō in your hand.", "art.ssbleach.asleep": "It's still asleep. Release it first.", "art.ssbleach.nobody": "There's nobody near enough.",
 "art.ssbleach.fourth": "Released, every 4th hit: %s",
 "art.ssbleach.learned.1": "%1$s has something new to show you: %2$s. In Shikai, hold [%3$s] and press 2.", "art.ssbleach.learned.2": "%1$s has learned what its shape is for: %2$s. In Shikai, hold [%3$s] and press 3.", "art.ssbleach.learned.3": "%1$s has one last thing: %2$s. In Bankai, hold [%3$s] and press 5. It uses up the Bankai.",
 "ability.ssbleach.own_art": "Element art", "ability.ssbleach.own_weapon_art": "Weapon art", "ability.ssbleach.own_last": "Last act"})
L[Z+"not_yours"] = "This blade doesn't know you."
L[Z+"rank"] = "It won't answer you before you're %s."
L[Z+"resting"] = "It's resting for %ss more."
L[Z+"essence"] = "You need %s essence to release it."
L[Z+"here"] = "Your zanpakutō is already with you."
L[Z+"none"] = "You don't have a zanpakutō yet. Type /ssbleach quiz to find its name."
L["itemGroup.ssbleach"] = "Shadow Slave: Bleach"
for k,n in {"mask_shard":"Mask Shard","reishi_dust":"Reishi Dust","menos_cloth":"Menos Cloth","intact_mask":"Intact Mask","soul_candy":"Soul Candy","shihakusho_robe":"Shihakushō Robe","shihakusho_hakama":"Shihakushō Hakama","shihakusho_sandals":"Shihakushō Sandals","captains_haori":"Captain's Haori"}.items(): L["item.ssbleach."+k]=n
L["item.ssbleach.shihakusho.set"] = "Full set: Flash Step is ready again a quarter sooner."
L["item.ssbleach.captains_haori.of"] = "Captain's Haori: %s"; L["item.ssbleach.captains_haori.made"] = "The coat is %s's now. It won't wear out."
L["item.ssbleach.captains_haori.desc"] = "A captain's Bankai drains half as much. Your own Bankai lasts half again as long. Counts as the robe."
L["item.ssbleach.soul_candy.desc"] = "Restores %s essence."
L["item.ssbleach.soul_candy.full"] = "Your soul is already full."
import world, town, captains, forest, elders, court, watch, plummet, palace, kin, offices, story, ace, squads, spells, moves, invasion, study, rematch, clash, forms, admin, heft, drops, wide, hogyoku, nine
L.update(clash.TEXT)
L.update(wide.TEXT); world.CHAPTER["entries"][3:3] = wide.PAGES
L.update(forms.TEXT); L.update(hogyoku.TEXT); L.update(nine.TEXT); forms.CHAPTER["entries"].insert(1, nine.PATHS)
L.update(admin.TEXT)
L.update(heft.TEXT)
L.update(squads.TEXT); L.update(spells.TEXT); L.update(invasion.TEXT); L.update(study.TEXT); L.update(rematch.TEXT); L.update({"domain.ssbleach.on": "The sky and the ground change around people in Bankai again.", "domain.ssbleach.off": "The sky and the ground stay as they are, whoever is in Bankai. (/bankaiworld on)"})
import sfx; L.update(sfx.TEXT)                                                   # the sounds themselves: tools/sfx.py and tools/music.py, run by hand
L.update(ace.TEXT); L.update(moves.TEXT)
L.update(world.TEXT); L.update(town.TEXT); L.update(captains.TEXT); L.update(forest.TEXT); L.update(elders.TEXT); L.update(court.TEXT); L.update(watch.TEXT); L.update(plummet.TEXT); L.update(palace.TEXT); L.update(kin.TEXT); L.update(offices.TEXT); L.update(story.TEXT)
dump("lang/en_us.json", L)

def entry(t, *lines): return {"title": t, "lines": list(lines)}
dump("guide/en_us.json", {"chapters": [
 {"id": "ssbleach_start", "title": "Start Here", "icon": "ssbleach:zanpakuto", "entries": [
  entry("The Shinigami Handbook", "This book covers **Shadow Slave: Bleach**, an unofficial fan add-on. It grows with the add-on.", "", "**In this version:** the Seireitei, Hueco Mundo's White Desert, the Forest of Menos under it, the Court of Zero where the count is kept, the timed run through the Seam, the Long Watch, the Plummet at the very bottom, the Falling Palace where the story ends, 26 Aspects with their Bankai, some for every rank, and a zanpakutō of your own that lives in your Soul Sea. More realms come later.", "", "**First steps:** put down five Lesser Hollows at night, then follow the **Hell Butterfly** to the Seireitei. Your quest journal shows what comes next."),
  entry("Your Own Zanpakutō", "The first time you enter the **Seireitei** or **Hueco Mundo**, a blank sword asks you six questions. Your answers decide what it becomes. Nothing can hurt you while you answer. If you close it, type **/ssbleach quiz** to begin again.", "", "- **Element:** what its cuts leave behind", "- **Style:** what happens when you release it", "- **Trait:** a small gift that's always on", "", "It also gets a name nobody else in the world has, and that name shapes how it looks: its colors, the grain of its steel, the engraving along the blade, its guard, its fittings and its grip. You only get one, so answer honestly."),
  moves.KEYS,
  offices.MEMORY,
  entry("Rare Blades", "Some blades are born rarer than others. Hold your cursor over yours to see. It follows from the name, so a blade you already have may turn out to be one.", "", "- **Radiant:** about one in five. Light burns in its engraving.", "- **Ageless:** one in twenty-five. Its light never settles on one color.", "", "A blade finished in the **Falling Palace** becomes Radiant if it wasn't already, so everyone can get there.", "", "Rarity is for show: it doesn't make a blade hit harder. A rare blade's Bankai has a longer scene."),
  entry("Kinds of Shikai", "Each blade is released in one of eight ways, and turns into one of two weapons.", "", *[f"- **{L[Z+'style.'+s]}:** {L[Z+'style.'+s+'.desc']}." for s in ("fang","bloom","step","ward","lash","swarm","echo","fall")], "", "Every one has a twin: Fang and Lash, Bloom and Swarm, Step and Echo, Ward and Fall. For 16 Reishi Dust, **Old Tetsu** in the Seireitei can teach your blade its twin instead, and back again. Nothing else about it changes."),
  entry("Kinds of Bankai", "Besides making you stronger, a Bankai brings something of its own, and you tell it what to do: see **Moves: Bankai**. Which one is yours follows from your blade's name. Hold your cursor over your blade to see yours.", "", *[f"- **{t_}:** {d}." for t_, d in (("Ground", MANIFEST["ground"][0]), ("Host", MANIFEST["host"][0]), ("Giant", MANIFEST["giant"][0]), ("Crown", MANIFEST["crown"][0]))], "", "With eight elements, that makes thirty-two:"),
  *[entry(f"Bankai: {t_}", d[0].upper() + d[1:] + ".", "", *[f"- **{n}** ({e}): {m}." for e, (n, m) in all_.items()]) for t_, (d, all_) in (("Ground", MANIFEST["ground"]), ("Host", MANIFEST["host"]), ("Giant", MANIFEST["giant"]), ("Crown", MANIFEST["crown"]))],
  heft.ENTRY,
  study.ENTRY,
  clash.ENTRY,
  clash.SMOOTH,
  admin.ENTRY,
  entry("Scenes", "The camera leaves you for a few seconds at big moments. Nothing can hurt you while it lasts, and you can't hurt anything either.", "", "- your blade's **naming**, and the first time you release it", "- every **Bankai**: your blade's, and that of every Aspect", "- the first time you meet each of the six **bosses**", "", "- **Sneak** or **jump:** skip it", "- **/ssbleach scenes off**, **on** or **rare:** never, always, or only for rare blades and everything that isn't a blade's Bankai", "- **/ssbleach scenes again:** see first releases and bosses once more", "- **/ssbleach scenes play:** watch yours. It gives no Bankai, and anything that hits you ends it"),
  *moves.BOOK,
  entry("Arts by Element", "Move 2 in Shikai, what every 4th hit does, and move 5 in Bankai.", "", *[f"- **{k.capitalize()}:** **{n}**, {d}. 4th hit: {four}. Last act: **{ln}**, {ld}." for k, (n, d, four, ln, ld) in ARTS.items()]),
  entry("Arts by Weapon", "Your blade turns into one of its style's two weapons, and each has its own art: move 3 in Shikai. If the smith in the Seireitei cuts its design anew, it can turn into the other one.", "", *[f"- **{w}:** **{n}**, {d}." for n, w, d in WEAPONS.values()]),
 ]},
 story.CHAPTER,
 kin.CHAPTER,
 hogyoku.CHAPTER,
 ace.CHAPTER,
 forms.CHAPTER,
 nine.CHAPTER,
 town.CHAPTER,
 squads.CHAPTER,
 spells.CHAPTER,
 invasion.CHAPTER,
 rematch.CHAPTER,
 world.CHAPTER,
 forest.CHAPTER,
 court.CHAPTER,
 *watch.CHAPTERS,
 plummet.CHAPTER,
 palace.CHAPTER,
 offices.CHAPTER,
 {"id": "ssbleach_blades", "title": "The Five Blades", "icon": "ssbleach:zangetsu", "entries": [
  entry("Ichigo", "A rare Aspect: fast, with heavy slashes from far away.", "", "1. **Getsuga Tenshō** (Dormant): press to charge, press again to release a flying slash.", "2. **Flash Step** (Awakened): dash where you look.", "3. **Reiatsu** (Ascended): slow, weaken and hurt everything near you.", "4. **Hollow Mask** (Transcendent): more damage and healing, but it eats your health. The more you wear it, the longer it lasts and the less it eats.", "5. **Final Getsuga** (Supreme): one huge slash, then 60 seconds without abilities."),
  entry("Ichigo: The Hollow Within", "His flaw. Below a quarter of your health, the Hollow can take over for 4 seconds. You hit harder, but no ability answers.", "", "Heal early, or save Flash Step for before you get that low."),
  entry("Zangetsu", "A Memory that comes with the Asauchi, and sometimes drops from Shadow Stalkers. While you hold it, a full Getsuga charge takes 1 second instead of 1.5."),
  *captains.BLADES,
  *elders.BLADES,
 ]},
 {"id": "ssbleach_gear", "title": "Gear", "icon": "ssbleach:captains_haori", "entries": [
  entry("The Shihakushō", "The black robes of a Shinigami: robe, hakama and sandals, made of Menos Cloth in the **Soul Forge**.", "", "Wear all three and Flash Step is ready again a quarter sooner."),
  entry("The Captain's Haori", "A white coat worn in place of the robe, made in the Soul Forge from a robe, an Intact Mask and Menos Cloth.", "", "- The Bankai of every Aspect drains half as much essence", "- Your own zanpakutō's Bankai lasts half again as long", "- It counts as the robe for the full set"),
  entry("Soul Candy", "Restores 60 essence at once. Craft two from a Reishi Dust, a sugar and a paper."),
  entry("Materials", "Mask Shards, Reishi Dust, Menos Cloth and Intact Masks come from Hollows and from the chests in the White Desert's broken courts, the forest's lost camps and the Court of Zero. Menos Grande are the best source of Menos Cloth, and Adjuchas of Intact Masks. **Reishi Ore** also gives Reishi Dust."),
 ]},
 town.ARCHIVE,
 {"id": "ssbleach_bankai", "title": "Bankai", "icon": "minecraft:nether_star", "entries": [
  entry("Tensa Zangetsu", "Ichigo's transformation, from Transcendent. Press your **Transformation** key.", "", "- 40% faster and 6 more attack damage", "- Getsuga turns black and red and hits 30% harder", "- Flash Step is ready again in under a second", "", "It costs 40 essence to start and 4 a second to hold, lasts up to a minute, and then rests for two."),
  *captains.BANKAI,
  *elders.BANKAI,
 ]}]})

# Models. The pictures themselves come from art.py.
from art import draw_all, ELEMENTS, STYLES
draw_all(root)
import mesh
kin.emblems(os.path.join(root,"textures/gui"), os.path.join(root,"textures/item"))
mesh.build(root); mesh.robes(root)
SHEER={"temper","carving","wrap"}; TINT={"steel":1,"wrap":2,"temper":2}
def fine(m, display, layers, bit):
    """Drawn by client/FineModel.java from its own pictures, so they can be as large as they like: the sheet every mod shares never sees them."""
    return {"loader":"ssbleach:fine","mesh":m,"gui_light":"front","layers":layers,"textures":{"particle":"ssbleach:item/bit/"+bit},"display":display}
SHINY={"steel","metal","guard","collar"}                    # what mirrors its surroundings
def obj(m, display, shine=SHINY, **tex):
    """tex: which picture goes on which part of the mesh. What is laid over something comes after it, and engravings hold a little light."""
    order=sorted(tex, key=lambda k: ["temper","carving"].index(k)+2 if k in ("temper","carving") else k in SHEER)
    ls=[{"part":k,"texture":tex[k].replace("mesh/",""),**({"mode":"gilt" if k=="temper" else "clear"} if k in SHEER else {"mode":"metal"} if k in shine else {}), **({"tint":TINT[k]} if k in TINT else {})} for k in order]
    if "carving" in tex: ls.append({"part":"carving","texture":tex["carving"].replace("mesh/",""),"mode":"glow","strength":0.55})
    return fine(m, display, ls, "steel")
def model(name, solid, *layers, **extra):
    """3D in the world, the crisp drawing in the inventory."""
    solid["textures"]["particle"]="ssbleach:item/bit/"+layers[0]
    dump(f"models/item/{name}.json", {"loader":"forge:separate_transforms","gui_light":"front","base":solid,
      "perspectives":{"gui":fine("flat", {}, [{"texture":"flat/"+l,"mode":"clear"} for l in layers], layers[0])}, "textures":{"particle":"ssbleach:item/bit/"+layers[0]}, **extra})
import math, numpy as np
def rot(x,y,z):
    x,y,z=[math.radians(v) for v in (x,y,z)]; c,q=math.cos,math.sin
    X=np.array([[1,0,0],[0,c(x),-q(x)],[0,q(x),c(x)]]); Y=np.array([[c(y),0,q(y)],[0,1,0],[-q(y),0,c(y)]]); Z=np.array([[c(z),-q(z),0],[q(z),c(z),0],[0,0,1]]); return X@Y@Z
GRIP_AT=0.5          # how far along the grip the fist closes: 0 at the pommel, 1 at the guard
def held(scale, bow=3.0, turn=(0,-90,55)):
    """The third-person translation that lays the grip in the fist. The fist is centred 9 below the shoulder, 1 out from it."""
    u=0.9+(mesh.G-0.35-0.9)*GRIP_AT; x,y,z=mesh.place(np.float64(u),0.0,0.0,bow); grip=np.array([x/2-8, 8-y/2, z/2])
    fist=np.array([-1.0,9.0,0.0]); item=np.linalg.inv(rot(-90,0,0)@rot(0,180,0))@fist      # the arm's own space to the item's
    t=item-np.array([1.0,2.0,-10.0])-rot(*turn)@(grip*scale)
    return [round(float(v),3) for v in t]
THIRD,FIRST=1.18,0.85
# Every named sword has a length of its own, next to the blank one.
SIZES={"zangetsu":1.34,"senbonzakura":0.93,"hyorinmaru":1.12,"shirotsuno_blade":1.22,"ryujin_jakka":1.05,"kyoka_suigetsu":0.98,"kazoe_blade":1.16,"kotae":1.08,"asauchi":0.9}
def hand(bow, size=1.0):
    THIRD,FIRST=globals()["THIRD"]*size,globals()["FIRST"]*(1+(size-1)*0.45); t=held(THIRD,bow)
    u=0.9+(mesh.G-0.35-0.9)*GRIP_AT; x,y,z=mesh.place(np.float64(u),0.0,0.0,bow); grip=np.array([x/2-8, 8-y/2, z/2])
    first=[round(float(v),3) for v in np.array([1.13,5.0,-0.3])+rot(0,-90,32)@(grip*(globals()["FIRST"]-FIRST))]      # the grip stays where it was
    d={"thirdperson_righthand":{"rotation":[0,-90,55],"translation":t,"scale":[THIRD]*3},"thirdperson_lefthand":{"rotation":[0,90,-55],"translation":t,"scale":[THIRD]*3},
       "firstperson_righthand":{"rotation":[0,-90,32],"translation":first,"scale":[FIRST]*3},"firstperson_lefthand":{"rotation":[0,90,-32],"translation":first,"scale":[FIRST]*3}}
    return {**d,"ground":{"translation":[0,2,0],"scale":[0.7,0.7,0.7]},"fixed":{"rotation":[0,180,0]}}
def katana(m, steel, metal, collar, wrap, temper=None, guard="disc", bow=3.0, carving=None, size=1.0):
    return obj(m, hand(bow, size), steel="mesh/"+steel, metal="mesh/"+metal, guard="mesh/guard_"+guard, collar="mesh/"+collar, wrap="mesh/"+wrap, grip="mesh/grip", **({"temper":"mesh/temper_"+temper} if temper else {}), **({"carving":"mesh/carving_"+carving} if carving else {}))
# The players' own blades: one little model for each part, which BladeModels.java puts together.
def part(name, m, tex, *mats, shine=SHINY): dump(f"models/item/part/{name}.json", obj(m, {}, shine, **{k: "mesh/"+tex for k in mats}))
os.makedirs(os.path.join(root,"models/item/part"),exist_ok=True)
import forged; forged.build(os.path.join(root,"textures/item"), os.path.join(root,"models/item/mesh"), part, STYLES, mesh.CUTS)
for k in range(mesh.GRAINS): part(f"steel_{k}","part_steel",f"grain_{k}","steel")
for e in ELEMENTS:
    part(f"temper_{e}","part_temper",f"temper_{e}","temper")
    for k in range(mesh.CARVINGS): part(f"carving_{e}_{k}","part_carving",f"carving_{e}_{k}","carving")
for k in range(mesh.WEAVES): part(f"wrap_{k}","part_wrap",f"weave_{k}","wrap")
part("grip","part_grip","grip","grip"); part("fittings","part_fittings","fitting","metal","collar")
for f in sorted(os.listdir(os.path.join(root,"textures/item/mesh"))):
    if f.startswith("icon_"): dump(f"models/item/part/{f[:-4]}.json", fine("flat", {}, [{"texture":f[:-4],"mode":"clear"}], "steel"))
model("zanpakuto", katana("katana_blank","steel_blank","metal_dark","metal_dark","wrap_blank",guard="blank"), "zanpakuto_blank")
z=katana("zangetsu","steel_zangetsu","metal_dark","metal_dark","wrap_zangetsu","line","zangetsu",1.9,"zangetsu",SIZES["zangetsu"])
model("zangetsu", z, "zangetsu")
for n, w_, m_, bow_ in (("senbonzakura","wind","metal_rose",3.3),("hyorinmaru","ice","metal_frost",2.6),("shirotsuno_blade","flame","metal_bone",4.0),("ryujin_jakka","flame","metal_ember",2.2),("kyoka_suigetsu","moon","metal_mirror",3.7),("kazoe_blade","stone","metal_brass",2.9),("kotae","line","metal_dawn",3.1)):
    model(n, katana(n,"steel_"+n,m_,m_,"wrap_"+n,w_,n,bow_,n,SIZES[n]), n)
model("asauchi", katana("katana_blank","steel_asauchi","fitting","fitting","weave_1",guard="asauchi",size=SIZES["asauchi"]), "asauchi")
PLAIN={"thirdperson_righthand":{"translation":[0,3,1],"scale":[0.55,0.55,0.55]},"thirdperson_lefthand":{"translation":[0,3,1],"scale":[0.55,0.55,0.55]},
 "firstperson_righthand":{"rotation":[0,-90,25],"translation":[1.13,3.2,1.13],"scale":[0.68,0.68,0.68]},"firstperson_lefthand":{"rotation":[0,90,-25],"translation":[1.13,3.2,1.13],"scale":[0.68,0.68,0.68]},
 "ground":{"translation":[0,2,0],"scale":[0.5,0.5,0.5]},"fixed":{"rotation":[0,180,0]},"head":{"rotation":[0,180,0],"translation":[0,13,7]}}
KEY={**PLAIN,**{f"firstperson_{s}hand":{"rotation":[0,-90*k,15*k],"translation":[1.6,2.6,0.4],"scale":[0.4,0.4,0.4]} for s,k in (("right",1),("left",-1))}}
BOW={"thirdperson_righthand":{"rotation":[-80,260,-40],"translation":[-1,-2,2.5],"scale":[1.25]*3},"thirdperson_lefthand":{"rotation":[-80,-280,40],"translation":[-1,-2,2.5],"scale":[1.25]*3},
 "firstperson_righthand":{"rotation":[0,-90,25],"translation":[1.13,3.2,1.13],"scale":[0.76]*3},"firstperson_lefthand":{"rotation":[0,90,-25],"translation":[1.13,3.2,1.13],"scale":[0.76]*3},"ground":{"translation":[0,2,0],"scale":[0.7]*3},"fixed":{"rotation":[0,180,0]}}
MAUL={"thirdperson_righthand":{"rotation":[0,-90,55],"translation":[0,5.5,1.2],"scale":[1.25]*3},"thirdperson_lefthand":{"rotation":[0,90,-55],"translation":[0,5.5,1.2],"scale":[1.25]*3},"firstperson_righthand":{"rotation":[0,-90,25],"translation":[1.13,3.2,1.13],"scale":[0.8]*3},"firstperson_lefthand":{"rotation":[0,90,-25],"translation":[1.13,3.2,1.13],"scale":[0.8]*3},"ground":{"translation":[0,2,0],"scale":[0.7]*3},"fixed":{"rotation":[0,180,0]}}
METALS={"hourglass_steel","watch_silver","fetter_iron","deadweight","sleepless","sleepless_drawn_0","sleepless_drawn_1","plumb_line"}
for n in mesh.ITEMS:
    more={"overrides":[{"predicate":{"ssbleach:pull":0.01},"model":"ssbleach:item/sleepless_drawn_0"},{"predicate":{"ssbleach:pull":0.95},"model":"ssbleach:item/sleepless_drawn_1"}]} if n=="sleepless" else {}
    model(n, obj(n, BOW if n.startswith("sleepless") else MAUL if n=="deadweight" else KEY if n in ("gathered_faces", "tenth_piece", "hogyoku", "hogyoku_fragment", "garganta_key", "hell_butterfly", "soul_phone", "squad_badge", "sky_pin", "rift_splinter", "hollow_bait", "plumb_line", "remembering_glass") else PLAIN, {"skin"} if n in METALS else (), skin="mesh/"+n), n, **more)

# Every picture the items use, moved out of the shared sheet. Colour runs on under the see-through parts, so smoothing never pulls a dark line in.
def settle(a, b):
    im=cv2.imread(a,-1)
    if im.shape[2]==4 and im[...,3].min()<255:
        w=(im[...,3:].astype(np.float32)/255); c=im[...,:3].astype(np.float32)*w; out=im[...,:3].astype(np.float32); known=(w[...,0]>0.02)
        if known.any():
            cc,ww=c,w
            for s in (2,6,18,54): g=cv2.GaussianBlur(cc,(0,0),s); h=cv2.GaussianBlur(ww,(0,0),s); h=h[...,None] if h.ndim==2 else h; put=~known&(h[...,0]>1e-3); out[put]=(g/np.maximum(h,1e-6))[put]; known|=put
        im=np.dstack([np.clip(out,0,255),im[...,3]]).astype(np.uint8)
    else: im=im[...,:3]
    cv2.imwrite(b,im)
import cv2
tx=os.path.join(root,"textures"); fd=os.path.join(tx,"fine"); shutil.rmtree(fd,ignore_errors=True); os.makedirs(fd+"/flat"); bd=os.path.join(tx,"item/bit"); os.makedirs(bd,exist_ok=True)
for f in sorted(os.listdir(tx+"/item/mesh")): settle(f"{tx}/item/mesh/{f}", f"{fd}/{f}")
for f in sorted(os.listdir(tx+"/item")):
    if f.endswith(".png"): settle(f"{tx}/item/{f}", f"{fd}/flat/{f}"); cv2.imwrite(f"{bd}/{f}", cv2.resize(cv2.imread(f"{tx}/item/{f}",-1),(32,32),interpolation=cv2.INTER_AREA)); os.remove(f"{tx}/item/{f}")
import fx; fx.build(root)
cv2.imwrite(bd+"/steel.png", np.full((16,16,4),(214,206,200,255),np.uint8)); shutil.rmtree(tx+"/item/mesh")

# Recipes
data=os.path.join(sys.argv[1],"data/ssbleach/recipes"); os.makedirs(data,exist_ok=True)
def recipe(name,obj): json.dump(obj,open(os.path.join(data,name+".json"),"w"),indent=2)
def forge(name,pattern,key,shards): recipe(name,{"type":"shadowslave:soul_forge","pattern":pattern,"key":{k:{"item":v} for k,v in key.items()},"fuel":{"item":"shadowslave:fallen_soul_shard","count":shards},"result":{"item":"ssbleach:"+name,"count":1}})
C={"C":"ssbleach:menos_cloth"}
forge("shihakusho_robe",["C C","CCC","CCC"],C,2); forge("shihakusho_hakama",["CCC","C C","C C"],C,2); forge("shihakusho_sandals",["C C","C C"],C,1)
forge("plumb_line",["HTH","WMW"," H "],{"H":"ssbleach:hourglass_steel","T":"minecraft:string","W":"ssbleach:watch_silver","M":"ssbleach:intact_mask"},4)
forge("unwritten_name",["PRP","MGM","PRP"],{"P":"minecraft:paper","R":"ssbleach:reishi_dust","M":"ssbleach:intact_mask","G":"ssbleach:grain_of_zero"},1)
forge("captains_haori",["CMC","CRC","C C"],{**C,"M":"ssbleach:intact_mask","R":"ssbleach:shihakusho_robe"},3)
recipe("hollow_bait",{"type":"minecraft:crafting_shapeless","category":"misc","ingredients":[{"item":"ssbleach:mask_shard"}]*4+[{"item":"ssbleach:reishi_dust"}]*2+[{"item":"minecraft:rotten_flesh"}],"result":{"item":"ssbleach:hollow_bait","count":1}})
forge("sky_pin",[" RM"," GR","G  "],{"R":"ssbleach:rift_splinter","M":"ssbleach:intact_mask","G":"minecraft:gold_ingot"},2)
recipe("soul_candy",{"type":"minecraft:crafting_shapeless","category":"misc","ingredients":[{"item":"ssbleach:reishi_dust"},{"item":"minecraft:sugar"},{"item":"minecraft:paper"}],"result":{"item":"ssbleach:soul_candy","count":2}})

world.build(sys.argv[1])
town.build(sys.argv[1])
captains.build(sys.argv[1])
elders.build(sys.argv[1])
forest.build(sys.argv[1])
wide.build(sys.argv[1])
court.build(sys.argv[1]); watch.build(sys.argv[1]); plummet.build(sys.argv[1]); palace.build(sys.argv[1]); kin.build(sys.argv[1]); squads.build(sys.argv[1]); spells.build(sys.argv[1]); invasion.build(sys.argv[1]); forms.build(sys.argv[1]); hogyoku.build(sys.argv[1]); nine.build(sys.argv[1]); rematch.build(sys.argv[1]); drops.build(sys.argv[1])
for b, m in (("seireitei", "seireitei"), ("white_desert", "white_desert")):                       # what's heard there when nothing is happening
    p = os.path.join(sys.argv[1], f"data/ssbleach/worldgen/biome/{b}.json"); j = json.load(open(p)); j["effects"]["music"] = {"sound": "ssbleach:music." + m, "min_delay": 300 if b == "seireitei" else 600, "max_delay": 1200 if b == "seireitei" else 2400, "replace_current_music": True}; json.dump(j, open(p, "w"), indent=2)

import names; names.apply(sys.argv[1])                                                          # last: what everything is called
