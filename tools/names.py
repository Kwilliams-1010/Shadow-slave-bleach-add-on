"""What everything is called: Japanese, in English letters, with what it means kept beside it. Run last by tools/gen_assets.py.
A name's own key gets the Japanese; its key + ".means" gets the English. In the handbook and the quests, a name in bold becomes "**Japanese** (English)"."""
import glob, json, os, re
_ = lambda s: dict(tuple(q.strip() for q in l.split("=", 1)) for l in s.strip().splitlines() if "=" in l)
BANKAI = _("""
Seven Torches=Nana Taimatsu
Seven Winters=Nana Fuyu
Seven Rods=Nana Raijō
Seven Swallows=Nana Tsubame
Seven Ravens=Nana Garasu
Seven Lanterns at Sea=Nanatsu Isaribi
Seven Debts=Nanatsu no Oime
Seven Pillars=Nana Hashira
The Furnace Bearer=Ro no Ninaite
Glacier's Edge=Hyōga no Ha
Heaven's Tall Nail=Ten no Ōkugi
Cloud Splitter=Kumowari
Eclipse at Noon=Mahiru no Shoku
The Fallen Crescent=Ochita Mikazuki
The Long Sentence=Nagaki Sabaki
Mountain Cleaver=Yamadachi
Sun on Both Shoulders=Ryōkata no Hi
Crown of Frost=Shimo no Kanmuri
Storm in the Bones=Hone no Arashi
Weightless=Mujū
Wearing the Dark=Yamigoromo
Halo of Tides=Shio no Gokō
Heart Unsheathed=Nukimi no Kokoro
Bones of Iron=Tetsu no Hone
Field of Cinders=Moekasu no Hara
White Acre=Shirotae no Hata
Thunder's Floor=Ikazuchi no Yuka
The Open Eye=Hiraita Me
Night Indoors=Ie no Naka no Yoru
Moonlit Court=Tsukiyo no Niwa
Red Garden=Akai Niwa
Kingdom of Stones=Ishi no Kuni
Fourteen Torches, One Hand=Jūyon Taimatsu, Hitotsu no Te
Fourteen Winters in a Row=Tsuzuku Jūyon no Fuyu
Fourteen Rods and No Roof=Jūyon Raijō, Yane Nashi
The Whole Flock=Mure no Subete
The Ravens Come Home=Karasu no Kaeri
Every Lantern on the Water=Mizu no Ue no Subete no Hi
Fourteen Debts Come Due=Jūyon no Oime, Kigen
The Pillars Walk=Aruku Hashira
The Furnace Kneels to Nobody=Hizamazukanu Ro
The Glacier Arrives=Hyōga Tōrai
The Nail That Holds the Sky=Sora o Tomeru Kugi
There Were Never Any Clouds=Kumo wa Nakatta
Noon, Cancelled=Mahiru, Torikeshi
The Crescent Finishes Falling=Mikazuki, Ochikiru
The Last Word of a Long Sentence=Nagaki Sabaki no Ketsumatsu
Mountain, Put Down=Yama Oroshi
I Am What Burns=Moeru wa Ware
The Quiet Under the Frost=Shimo no Shita no Shizuke
Every Bone a Rod=Subete no Hone ga Raijō
Nothing Holds Me Down=Ware o Tomeru Mono Nashi
The Dark Wears Me=Yami ni Kirareru
The Tide Has My Name=Shio ga Na o Yobu
Heart, With Nothing Over It=Hadaka no Kokoro
What the Mountain Is Made Of=Yama no Shin
Nobody's Summer=Dare no Natsu demo Nai
The Acre Without End=Hate Naki Hata
Where Thunder Sleeps=Ikazuchi no Nedoko
The Lid Off the World=Yo no Futa
House With No Morning=Asa no Nai Ie
Court of the Second Moon=Futatsume no Tsuki no Niwa
The Garden Eats First=Niwa ga Saki ni Kuu
All the Kingdoms Under Here=Chika no Kuniguni
Night of Falling Stars=Hoshifuru Yoru
No Survivors=Ikinokori Nashi
A Hundred Hanging Blades=Hyakujin Zuri
The Scream That Never Stopped=Yamanu Zekkyō
Nest of Blood=Chi no Su
City Without a Switch=Kesenai Machi
The Second Moon=Futatsume no Tsuki
Event Horizon=Jishō no Chihei
It Eats the Sky=Sora o Kuu Mono
The Hunger, Whole=Marugoto no Ue
Unfolded, All the Way=Zen Kaihō
Every Eye Open=Subete no Me
Everything I Ever Kept=Totte Oita Subete
Say Grace=Itadakimasu
The Long Lance=Nagayari
Good Morning=Ohayō
Here, This Is Yours=Hora, Kimi no Da
""")
MOVES = _("""
First Step=Ippome
Turned Blade=Kaeshiba
Bellows=Fuigo
Cold Company=Samui Tsure
Loose Spark=Hagure Hibana
Up and Over=Tobikoe
Long Shadow=Nagakage
Low Moon=Hikui Tsuki
Red Thread=Akai Ito
Thrown Hill=Nageoka
Everything Under You=Ashimoto Subete
Mine Now=Mō Ore no Da
All of You, That One=Zen'in, Aitsu da
Nothing Gets In=Nani mo Tōsanu
Right There=Soko da
Clear the Table=Hitonagi
One Long Cut=Nagagiri
Straight Through=Massugu
Walking Fire=Aruku Hi
Small Sun=Chiisana Hi
Hard Rain=Kōri no Ame
Nobody Moves=Dare mo Ugokuna
Down the Line=Tsuraiden
Be the Bolt=Raika
Five Ways at Once=Gohō Giri
Nothing Under You=Ashimoto Nashi
Many Hands=Amata no Te
The Floor Gives Way=Soko Nuke
Three Crescents=Mitsu Mikazuki
Room in the Light=Hikari no Ma
What You Owe Me=Ore e no Kari
Long Red Line=Nagai Akasen
The Ground Has Hands=Daichi no Te
Three Hills=Mitsuoka
Pyre=Okuribi
Last Bonfire=Saigo no Takibi
Frozen Road=Kōri no Michi
Winter Stays=Sarazaru Fuyu
Called Down=Yobiikazuchi
The Whole Sky=Zenten
Stray Whirlwind=Hagure Tsumuji
The Still Middle=Shizukana Mannaka
Behind You=Ushiro da
No Lamp=Akari Nashi
Ebb and Flow=Michihiki
Long Night=Nagai Yoru
Thorn Toll=Ibara no Dai
Everything Owed=Subete no Oime
Standing Stones=Tateishi
The Mountain Sits Down=Yama ga Suwaru
Twin Bite=Futakami
Full Circle=Hitomawari
Gust=Toppū
Thrown Ring=Nagewa
Three Steps=Sanpo
Reap=Karitori
Closed Gate=Tojita Mon
Ground Breaker=Jiwari
Haul=Tagurizuna
Long Arm=Nagai Ude
Pinned=Nuitome
Loose Orbit=Yurui Kidō
Said Twice=Nido Iu
Trading Places=Irekawari
Aftershocks=Yoshin
Split the Ground=Chiwari
Arrow Rain=Yasame
Five Cuts=Gosen
""")
ABILITIES = _("""
Flash Step=Shunpo
Hollow Mask=Horō no Kamen
Final Getsuga=Saigo no Getsuga
Scatter=Chirashi
Petal Guard=Hanadate
Ice Dragon=Kōri no Ryū
Ice Wall=Kōri no Kabe
Frozen Ground=Itedoke Nashi
Flame Slash=Kaen Giri
Fire Wall=Hi no Kabe
Burning Aura=Enki
Decoy=Migawari
Call One Down=Yobiboshi
Chase the Star=Hoshioi
A Star's Warmth=Hoshi no Nukumori
Burning Tail=Moeru O
Meteor Shower=Ryūseiu
Black Breath=Kuroi Iki
Come Apart=Chirijiri
Sickbed=Yamidoko
Outbreak=Haremono
Black Death=Kokushibyō
Clean Cut=Ittō Ryōdan
Up the Rope=Tsunanobori
Next in Line=Tsugi wa Omae
Swinging Blade=Furiko Yaiba
Off With Their Heads=Kubikiri
Shriek=Kanakirigoe
Left Crying=Okizari no Koe
Lose Your Voice=Koe Ubai
Scream Back=Sakebi Kaeshi
Death Wail=Danmatsuma
One Bite=Hitokuchi
Skitter=Kumobashiri
Red Web=Akai Kumonosu
All Eight Legs=Yatsuashi
Feeding Time=Esa no Jikan
Live Wire=Katsusen
Ride the Wire=Densen Watari
Static Net=Seiden Ami
Grounding=Setchi
The Whole Grid=Zenmō
Tide=Ushio
Moonstep=Tsukiaruki
Two Crescents=Futa Mikazuki
Drowned Light=Shizunda Hikari
Moonfall=Tsukiotoshi
Crush=Oshitsubushi
Hard Landing=Rakka
Shared Orbit=Dōkidō
Nothing Escapes=Nigeba Nashi
Black Sun=Kuroi Taiyō
Take a Bite=Hitokajiri
Swallow the Distance=Michi o Nomu
Nothing but Teeth=Kiba Darake
What It Ate=Kutta Mono
Swallow Whole=Marunomi
""")
SPELLS = _("""
White Needle=Shirobari
Thrown Lantern=Nage Andon
Storm on a String=Ito no Arashi
Three Who Walk Away=Sarishi Sannin
Second Moon, Falling=Tsuki Futatsu, Ochiru
The Long Night=Tokoyo
Stay=Todomare
Nine Knots=Kokonotsu Musubi
Paper Wall=Kami no Kabe
The Chain Remembers=Kusari no Kioku
Five Pillars of the Court=Hōtei no Gochū
The Shut Gate=Tozasareta Mon
Warm Hands=Atatakai Te
Borrowed Morning=Kari no Asa
""")
OUTFITS = _("""
the Kiln=Kama
the Longest Night of Winter=Tōji no Yoru
the Tall Rod=Taka Hiraishin
Everything Loose=Hodokeru Mono
the Drawn Curtain=Hikimaku
High Water=Takashio
the Garden Behind the House=Uraniwa
the Old Wall=Furukabe
the Long Way Down=Nagai Kudari
the Empty House=Akiya
First Frost=Hatsushimo
What the Fire Left=Yakeato
the Hall of Glass=Kagami no Ma
the Fallen Sky=Ochita Sora
the Long Quarantine=Nagai Kakuri
What You Wear to It=Saigo no Shitaku
Torn Silk=Yabure Kinu
the Widow's Coat=Goke no Koromo
the Night Shift=Yakin
the Drowned Coat=Shizunda Koromo
the Collapsed Crown=Kuzureta Kanmuri
the Coat With a Mouth=Kuchi Aru Koromo
""")
STYLES = _("""
Fang=Kiba
Bloom=Saki
Step=Ayumi
Ward=Mamori
Lash=Muchi
Swarm=Mure
Echo=Kodama
Fall=Ochi
""")
WHERE = ((r"zanpakuto\.ssbleach\.style\.[a-z]+$", STYLES), (r"(bankai|true|ace|transformation)\.ssbleach\.", BANKAI), (r"(move|art)\.ssbleach\.", MOVES), (r"ability\.ssbleach\.", {**MOVES, **ABILITIES}), (r"spell\.ssbleach\.[a-z]+$", SPELLS))
LOOSE = {"Stay", "Step"}  # words that also mean something else: only their own keys change
PLAIN = {k: ABILITIES[k] for k in ("Flash Step", "Petal Guard", "Ice Wall", "Frozen Ground")}                # said in the middle of sentences, too
def apply(root):
    p = f"{root}/assets/ssbleach/lang/en_us.json"; L = json.load(open(p)); used, missing = set(), []
    for k, v in list(L.items()):
        for pat, names in WHERE:
            if re.match(pat, k) and v in names and not k.endswith((".desc", ".means")):
                L[k], L[k + ".means"] = names[v], v; used.add(v)
                if k + ".desc" in L and names is not STYLES: L[k + ".desc"] = f"\u201c{v}.\u201d " + L[k + ".desc"]
                break
    ALL = {**OUTFITS, **SPELLS, **ABILITIES, **MOVES, **BANKAI}; bold = {a: b for a, b in ALL.items() if a not in LOOSE}
    any_ = lambda names: re.compile(r"(?<![\w'])(" + "|".join(re.escape(a) for a in sorted(names, key=len, reverse=True)) + r")(?![\w'])")
    whole, inside, plain, known = any_(bold), any_([a for a in bold if len(a.split()) > 1]), any_([a for a in BANKAI if " " in a]), any_(PLAIN); known = re.compile(r"(?<!\()" + known.pattern)
    def say(s, title=False):
        if title: return plain.sub(lambda m: BANKAI[m[1]], s)
        s = s.replace("Fang and Lash, Bloom and Swarm, Step and Echo, Ward and Fall", ", ".join(f"{STYLES[a]} and {STYLES[b]}" for a, b in (("Fang", "Lash"), ("Bloom", "Swarm"), ("Step", "Echo"), ("Ward", "Fall"))))
        q = s.split("**")                                                                      # every other piece is bold
        for i in range(len(q)):
            if i % 2 == 0:
                if not (i and q[i].startswith(" (")): q[i] = re.sub(plain.pattern + r" \(", lambda m: f"{BANKAI[m[1]]} ({m[1]}; ", q[i])
                q[i] = known.sub(lambda m: PLAIN[m[1]], q[i]); continue
            if q[i].endswith(":") and q[i][:-1] in STYLES: q[i], q[i + 1] = STYLES[q[i][:-1]] + ":", f" ({q[i][:-1]})" + q[i + 1]; continue
            sure = re.fullmatch(r"(No\. \d+, )?(" + "|".join(LOOSE) + ")", q[i])                       # a list of abilities or spells: here they can only mean themselves
            if sure and (sure[1] or re.fullmatch(r"\s*\d\. ", q[i - 1])):
                n, after = sure[2], q[i + 1]; q[i] = (sure[1] or "") + ALL[n]; q[i + 1] = f" ({n}; " + after[2:] if after.startswith(" (") else f" ({n})" + after; continue
            body = q[i].rstrip(".,:"); m = whole.search(body) if whole.fullmatch(body) or re.fullmatch(r"\d\. .*|.*[:,] .*", body) and whole.search(body) and whole.search(body).end() == len(body) else inside.search(body)
            if not m or i + 1 >= len(q): continue
            q[i] = q[i][:m.start()] + bold[m[1]] + q[i][m.end():]; after = q[i + 1]
            q[i + 1] = f" ({m[1]}; " + after[2:] if after.startswith(" (") else f" ({m[1]})" + after
        return "**".join(q)
    def walk(o, title=False): return {k: walk(v, k == "title") for k, v in o.items()} if isinstance(o, dict) else [walk(v) for v in o] if isinstance(o, list) else say(o, title) if isinstance(o, str) else o
    L = {k: v if k.endswith(".means") or k + ".means" in L or v.startswith("\u201c") else say(v) if "**" in v else known.sub(lambda m: PLAIN[m[1]], v) for k, v in L.items()}; json.dump(L, open(p, "w"), indent=1, ensure_ascii=False)
    for f in glob.glob(f"{root}/**/guide/*.json", recursive=True) + glob.glob(f"{root}/data/ssbleach/quests/*.json"): j = json.load(open(f)); json.dump(walk(j), open(f, "w"), indent=1, ensure_ascii=False)
    left = sorted(set(ALL) - used - set(OUTFITS)); print("names", len(used), "not found", left)
    return L
if __name__ == "__main__": import sys; apply(sys.argv[1])
