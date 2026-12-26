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

# Item textures, 32x32. Every sword starts from one blank katana; only the guard, the temper line and the colours change.
import math
ELEMENTS=["flame","ice","storm","wind","shadow","moon","blood","stone"]
STYLES=["fang","bloom","step","ward"]
S=32
T=os.path.join(root,"textures/item/")
for d in (T, os.path.join(root,"models/item/")):
    for f in os.listdir(d): os.remove(os.path.join(d,f))
def blank(): return Image.new("RGBA",(S,S),(0,0,0,0))
def spine(t, bow=2.6):
    """The sword's centre line: t=0 at the pommel, 1 at the tip, bending gently like a katana."""
    x,y=2+t*28, 29-t*28
    b=bow*math.sin(math.pi*min(1,max(0,(t-0.1)/0.9)))
    return x+b*0.7071, y+b*0.7071
GUARD=0.335
def across(x, y, width=1.0, bow=2.6):
    """Where a pixel lies: (t along the sword, signed distance from its centre; positive is the edge side)."""
    best=min((( (spine(k/400,bow)[0]-x)**2+(spine(k/400,bow)[1]-y)**2, k/400) for k in range(401)))
    cx,cy=spine(best[1],bow)
    return best[1], ((x-cx)+(y-cy))*0.7071/width, math.sqrt(best[0])/width
def put(p,x,y,c):
    if 0<=x<S and 0<=y<S: p[x,y]=tuple(c)+(255,)
def blade_and_temper(element, width=1.0, bow=2.6):
    """Steel (greys, tinted lightly in game) and the temper line plus grip wrap (greys, tinted fully)."""
    steel,temper=blank(),blank(); ps,pt=steel.load(),temper.load()
    for x in range(S):
        for y in range(S):
            t,side,dist=across(x,y,width,bow)
            if dist>1.75: continue
            if t>GUARD+0.02:
                if t>0.87 and side>1.5-(t-0.87)/0.13*2.6: continue          # the edge sweeps up to the point
                if side<-1.0: ps[x,y]=(104,108,120,255)                       # dark back
                elif side<0.1: ps[x,y]=(188,193,204,255)
                else: ps[x,y]=(246,248,252,255)                               # bright edge
                n=(t-GUARD)*30
                wave={None:None,"line":1.05,"flame":0.35+0.75*abs(math.sin(n*1.1)),"ice":0.7 if int(n)%3 else -0.4,"storm":(n%2.6)/2.6*1.6-0.4,
                      "wind":0.45+0.5*math.sin(n*0.55),"shadow":-0.35,"moon":0.1+1.0*abs(math.cos(n*0.33)),"blood":0.9 if int(n*0.8)%4 else -0.8,
                      "stone":0.75 if int(n)%4<2 else 0.0}[element]
                if wave is not None and side>=wave-0.35 and side<1.35: pt[x,y]=(255,255,255,255)
            elif t<GUARD-0.03 and dist<=1.35 and element is not None:
                if (int(x-y+64)//2)%2==0 and t>0.05: pt[x,y]=(200,200,200,255)
    return steel,temper
CLOTH=((222,220,212),(176,173,166)); METAL=((226,228,232),(150,154,164)); DARK=(74,72,78)
def hilt(guard, cloth=CLOTH, metal=METAL, width=1.0, bow=2.6):
    im=blank(); p=im.load()
    for x in range(S):
        for y in range(S):
            t,side,dist=across(x,y,1.0,bow)
            if t<GUARD-0.02 and dist<=1.35:
                p[x,y]=(cloth[0] if (int(x-y+64)//2)%2==0 else cloth[1])+(255,)
                if side<-0.9: p[x,y]=DARK+(255,)
                if t<0.05: p[x,y]=metal[1]+(255,)
    gx,gy=spine(GUARD,bow)
    for x in range(S):
        for y in range(S):
            u=((x-gx)-(y-gy))*0.7071; v=((x-gx)+(y-gy))*0.7071; a=abs(v)   # u: towards the tip, v: along the guard
            on={"disc": (u/1.0)**2+(v/3.7)**2<=1.05,
                "fang": a<=3.9 and abs(u-max(0,a-1.8)*0.75)<=0.85,         # both ends curve towards the tip
                "bloom": a<=4.3 and abs(u)<=(1.55 if 2.3<=a<=4.0 or a<0.7 else 0.7),
                "step": a<=3.8 and abs(u-v*0.42)<=0.85,                     # swept to one side
                "ward": a<=4.9 and -0.8<=u<=1.6}[guard]
            if on: p[x,y]=(metal[0] if v<0.4 else metal[1])+(255,)
    return im
def flat(*layers):
    im=blank()
    for l in layers: im.alpha_composite(l)
    return im
def model(name, *layers):
    # A little longer in the hand than a normal sword.
    dump(f"models/item/{name}.json", {"parent":"minecraft:item/handheld","textures":{f"layer{i}":f"ssbleach:item/{l}" for i,l in enumerate(layers)},
      "display":{"thirdperson_righthand":{"rotation":[0,-90,55],"translation":[0,5.5,1.2],"scale":[1.15,1.15,1.15]},"thirdperson_lefthand":{"rotation":[0,90,-55],"translation":[0,5.5,1.2],"scale":[1.15,1.15,1.15]},
                 "firstperson_righthand":{"rotation":[0,-90,25],"translation":[1.13,4.2,1.13],"scale":[0.88,0.88,0.88]},"firstperson_lefthand":{"rotation":[0,90,-25],"translation":[1.13,4.2,1.13],"scale":[0.88,0.88,0.88]}}})

steel,_=blade_and_temper(None)
def dull(im, f=0.8):
    out=im.copy(); p=out.load()
    for x in range(S):
        for y in range(S):
            if p[x,y][3]: p[x,y]=tuple(int(c*f) for c in p[x,y][:3])+(255,)
    return out
# Blank: unpolished grey steel, undyed ash-brown cloth, a plain iron disc.
flat(dull(steel),hilt("disc",((168,158,142),(118,109,97)),((112,116,124),(80,84,92)))).save(T+"zanpakuto_blank.png")
steel.save(T+"zanpakuto_steel.png")
for g in STYLES: hilt(g).save(T+f"zanpakuto_hilt_{g}.png")
for e in ELEMENTS: blade_and_temper(e)[1].save(T+f"zanpakuto_temper_{e}.png")
over=[]
for i,g in enumerate(STYLES):
    for j,e in enumerate(ELEMENTS):
        model(f"zanpakuto_{g}_{e}", f"zanpakuto_hilt_{g}", "zanpakuto_steel", f"zanpakuto_temper_{e}")
        over.append({"predicate":{"ssbleach:look":(1+i*8+j)/64},"model":f"ssbleach:item/zanpakuto_{g}_{e}"})
model("zanpakuto_blank","zanpakuto_blank")
dump("models/item/zanpakuto.json", {"parent":"ssbleach:item/zanpakuto_blank","overrides":over})

# Zangetsu: the same katana, forged broad and dark, with blue in its temper.
ws,wt=blade_and_temper("line",1.75,1.6)
def tint(im,f):
    out=im.copy(); p=out.load()
    for x in range(S):
        for y in range(S):
            if p[x,y][3]: p[x,y]=f(p[x,y][0])+(255,)
    return out
ws=tint(ws,lambda v:(40,44,58) if v<150 else (74,81,100) if v<220 else (206,216,230))
wt=tint(wt,lambda v:(92,196,255) if v>220 else (58,62,78))
flat(ws,wt,hilt("disc",((196,196,200),(58,60,72)),((120,126,142),(62,66,80)),bow=1.6)).save(T+"zangetsu.png")
model("zangetsu","zangetsu")
