"""Writes the add-on's text, item models, guide pages and (original) item textures."""
import json, os, sys
from PIL import Image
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
 "hollow_mask": ("Hollow Mask", "For 15 seconds you deal 50% more damage and heal from what you deal, but the mask eats 1 health a second. It never takes your last heart."),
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
for k, n, d in [("fang","Fang","a flying slash"),("bloom","Bloom","a burst all around you"),("step","Step","a dash that cuts what it passes"),("ward","Ward","a guard that throws enemies back")]:
    L[Z+"style."+k] = n; L[Z+"style."+k+".desc"] = d
for k, n, d in [("thirst","Thirst","Thirst: a tenth of your damage returns as health."),("swift","Swift","Swift: you move 10% faster with it in hand."),("heavy","Heavy","Heavy: 2 more attack damage."),("calm","Calm","Calm: its Shikai costs a quarter less essence.")]:
    L[Z+"trait."+k] = n; L[Z+"trait."+k+".desc"] = d
L[Z+"blank"] = "A sword that belongs to nobody."
L[Z+"kind"] = "%1$s, %2$s"
L[Z+"shikai"] = "Right-click for Shikai: %s"
L[Z+"bankai"] = "Sneak and right-click for Bankai (Transcendent)"
L[Z+"bankai.on"] = "Bankai: %s!"
L[Z+"owner"] = "Bound to %s"
L[Z+"not_yours"] = "This blade doesn't know you."
L[Z+"rank"] = "It won't answer you before you're %s."
L[Z+"resting"] = "It's resting for %ss more."
L[Z+"essence"] = "You need %s essence to release it."
L[Z+"here"] = "Your zanpakutō is already with you."
L[Z+"none"] = "You don't have a zanpakutō yet. Type /ssbleach quiz to find its name."
dump("lang/en_us.json", L)

def entry(t, *lines): return {"title": t, "lines": list(lines)}
dump("guide/en_us.json", {"chapters": [
 {"id": "ssbleach_start", "title": "Start Here", "icon": "ssbleach:zanpakuto", "entries": [
  entry("The Shinigami Handbook", "This book covers **Shadow Slave: Bleach**, an unofficial fan add-on. It grows with the add-on.", "", "**In this version:** the Ichigo Aspect, his Bankai, the Zangetsu Memory, and a zanpakutō of your own. The Bleach realms come later."),
  entry("Your Own Zanpakutō", "The first time you enter one of the Bleach realms, a blank sword asks you six questions. Your answers decide what it becomes. Until the realms arrive, type **/ssbleach quiz** to begin.", "", "- **Element:** what its cuts leave behind", "- **Style:** what happens when you release it", "- **Trait:** a small gift that's always on", "", "It also gets a name nobody else in the world has. You only get one, so answer honestly."),
  entry("Using It", "- **Right-click:** Shikai, 20 essence. You need to be Dormant or higher.", "- **Sneak and right-click:** Bankai, 60 essence. For 20 seconds your Shikai is far bigger, stronger and quicker to return. You need to be Transcendent.", "", "It gets sharper each time you rank up. It comes back to you when you die, and **/ssbleach zanpakuto** calls it back if you lose it."),
 ]},
 {"id": "ssbleach_blades", "title": "The Five Blades", "icon": "ssbleach:zangetsu", "entries": [
  entry("Ichigo", "A rare Aspect: fast, with heavy slashes from far away.", "", "1. **Getsuga Tenshō** (Dormant): press to charge, press again to release a flying slash.", "2. **Flash Step** (Awakened): dash where you look.", "3. **Reiatsu** (Ascended): slow, weaken and hurt everything near you.", "4. **Hollow Mask** (Transcendent): more damage and healing, but it eats your health.", "5. **Final Getsuga** (Supreme): one huge slash, then 60 seconds without abilities."),
  entry("Ichigo: The Hollow Within", "His flaw. Below a quarter of your health, the Hollow can take over for 4 seconds. You hit harder, but no ability answers.", "", "Heal early, or save Flash Step for before you get that low."),
  entry("Zangetsu", "A Memory that sometimes drops from Shadow Stalkers. While you hold it, a full Getsuga charge takes 1 second instead of 1.5."),
 ]},
 {"id": "ssbleach_bankai", "title": "Bankai", "icon": "minecraft:nether_star", "entries": [
  entry("Tensa Zangetsu", "Ichigo's transformation, from Transcendent. Press your **Transformation** key.", "", "- 40% faster and 6 more attack damage", "- Getsuga turns black and red and hits 30% harder", "- Flash Step is ready again in under a second", "", "It costs 40 essence to start and 4 a second to hold, lasts up to a minute, and then rests for two."),
 ]}]})

# Item textures: 16x16, drawn here pixel by pixel.
O=(22,24,34,255)
def blank(): return Image.new("RGBA",(16,16),(0,0,0,0))
def zangetsu():
    im=blank(); p=im.load()
    for i in range(10):                       # broad blade along the diagonal
        x,y=5+i,10-i
        for dx,dy,c in ((-1,-1,(196,206,220)),(0,-1,(150,160,178)),(-1,0,(150,160,178)),(0,0,(66,74,92)),(1,0,(40,45,60)),(0,1,(40,45,60))):
            a,b=x+dx,y+dy
            if 0<=a<16 and 0<=b<16: p[a,b]=c+(255,)
    p[14,0]=(92,196,255,255); p[15,0]=(214,242,255,255); p[15,1]=(92,196,255,255)
    for x,y in ((3,10),(4,11),(5,12)): p[x,y]=(92,196,255,255)
    for i in range(4): p[1+i,14-i]=(226,226,216,255) if i%2 else (70,60,58,255)
    p[0,15]=O; return im
def hilt(style):
    im=blank(); p=im.load()
    for i in range(4): p[1+i,14-i]=(52,44,66,255) if i%2 else (206,196,170,255)
    p[0,15]=(180,150,80,255)
    g=(212,176,92,255); d=(140,108,48,255)
    shapes=[[(4,10),(5,11),(6,12),(3,9)],[(4,10),(5,11),(6,12),(3,10),(6,13),(4,9),(7,12)],[(4,11),(5,12),(5,10),(6,11)],[(3,9),(4,10),(5,11),(6,12),(7,13),(4,9),(7,12)]][style]
    for k,(x,y) in enumerate(shapes): p[x,y]=g if k%2==0 else d
    return im
def blade():
    im=blank(); p=im.load()
    for i in range(10):
        x,y=5+i,10-i
        p[x,y]=(255,255,255,255)
        if x+1<16: p[x+1,y]=(170,170,170,255)
    p[15,0]=(255,255,255,255); return im
T=os.path.join(root,"textures/item/")
zangetsu().save(T+"zangetsu.png"); blade().save(T+"zanpakuto_blade.png")
names=["fang","bloom","step","ward"]
for i,n in enumerate(names):
    hilt(i).save(T+f"zanpakuto_hilt_{n}.png")
    dump(f"models/item/zanpakuto_{n}.json", {"parent":"minecraft:item/handheld","textures":{"layer0":f"ssbleach:item/zanpakuto_hilt_{n}","layer1":"ssbleach:item/zanpakuto_blade"}})
dump("models/item/zangetsu.json", {"parent":"minecraft:item/handheld","textures":{"layer0":"ssbleach:item/zangetsu"}})
dump("models/item/zanpakuto.json", {"parent":"ssbleach:item/zanpakuto_fang","overrides":[{"predicate":{"ssbleach:style":i/4},"model":f"ssbleach:item/zanpakuto_{n}"} for i,n in enumerate(names)]})
