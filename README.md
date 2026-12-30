# Shadow Slave: Bleach (unofficial add-on)

Version 2.21.0, for Minecraft 1.20.1 and Forge 47+. A fan project, not affiliated with the authors or publishers of Shadow Slave or Bleach.

What each version added is in [CHANGELOG.md](CHANGELOG.md).

## What's in it

- **Your own zanpakutō**, made from a quiz the first time you go in: Shikai, 32 kinds of Bankai, True Bankai, and it levels up with you. Each blade has 11 moves: 2 sealed, 4 in Shikai and 5 in Bankai.
- **Sixteen weapons a blade can turn into, each with a second shape in Bankai**, and its own damage, speed, reach, stance, swing and special hit.
- **Bankai that changes the world**: each of the eight elements and each of the 26 Aspects has its own outfit, sky, ground and cutscene.
- **Three forms past Bankai**: Vasto Lorde, which gets up when you ought to have died; the Shape of Hell, from the bottom of the Plummet; and Segunda Etapa, the second mask under the first. Each is a whole new body that grows over you in under a second.
- **The Hōgyoku**: collect fragments from bosses and strong Hollows, make one, and evolve your race three times. Each race gets something different, and it shows.
- **Four forms that come once**, one for each kind of player, after the last question at the top of the palace: the Last Shape, White Wings, the Two as One and the Butterfly of the Dream. One minute, and then not again for three hours.
- **26 Aspects**: five captains and fighters you'll recognise, and twenty-one of our own, with falling stars, plague, guillotines, a banshee, a blood spider, lightning, the tide, black holes, something that eats the sky, iron spikes, a storm of swords, a hydra, a puppeteer, a giant made of bones, a nightmare, burning chains, a scythe that collects souls, deep ice, something from the bottom of the sea, earthquakes and stolen faces.
- **Six races**: Reaper, Hollow, Unmasked, Wakeful, Keepsaker, and Maskbearer, which has to be earned.
- **Masks** that grow as you get used to them, until they stay on for good.
- **Spells**: 14 to learn and say out loud.
- **The Nine Pieces**: a two-part side story about who made the Hōgyoku and who's been eating what's left of it, with two new places, two new bosses and two new Memories.
- **Squads and missions**: six squads, new missions every day, and seats up to captain.
- **Invasions**: some nights the sky over the Overworld opens, and Hollows come through in waves.
- **Boss rematches**: use the Remembering Glass to fight any boss you've beaten again, at five levels, with new attacks and lasting bonuses.
- **A Hueco Mundo to walk around in**: the White Desert, the Crystalline Valley and the Wood of Menos, with six kinds of wild Hollow that hunt each other, three faces each, and a rare Vasto Lorde.
- **Realms**: Hueco Mundo, the Seireitei, the Forest of Menos, the Court of Zero, the Seam, the Long Watch, the Plummet, the Falling Palace, the Crowded Hall and the Broken Room, with eight bosses that learn how you fight.
- **Bankai clashes**: two Bankai near each other push until one goes through, with the sky split between them.
- **Original music and sounds**, cutscenes, quests, lore and a handbook inside Shadow Slave's own.

## Keys

| Key | What it does |
|---|---|
| **`** (left of 1) | Shikai, on or off |
| **Y** | Bankai |
| **Hold Left Alt + 1 to 5** | Sword moves |
| **J** | Switch Left Alt between sword moves and spells |
| **Hold Left Alt** (after J) | Say a spell; scroll to choose |
| **Z** | Your race's power |
| **\** | True Bankai, or your race's own ultimate |

All of them can be changed in Controls, and each move can have a key of its own there. Shadow Slave on its own also uses Y and J, so if you play without the Open Beta pack's settings, change one or the other.

## Install

Put these in your `mods` folder:

- `shadowslave-bleach.jar`
- Shadow Slave (Unofficial) 6.5.76 or newer
- GeckoLib 4.4.9 or newer
- Curios 5.8.0 or newer (Shadow Slave 6.5.76 doesn't start without it)

On a server, both the server and every player need the add-on.

## Try it (operator commands)

    /ss rank set @s supreme
    /ss aspect set @s ssbleach:ichigo
    /ss aspect set @s ssbleach:byakuya
    /ss aspect set @s ssbleach:hitsugaya
    /ss aspect set @s ssbleach:yamamoto
    /ss aspect set @s ssbleach:aizen
    /ss aspect set @s ssbleach:lamplighter     (Starcaller; also gravekeeper: Plaguekeeper, kite_runner: Headtaker, bell_ringer: Banshee, thornwright: Bloodspinner, wirewalker, tidewright, weighmaster: Singularity, wordless: Void Eater, impaler, swordstorm, hydra, puppeteer, bone_colossus, night_terror, chainwarden, harvester, winterkill, leviathan, faultwalker, faceless. The first ids are their old names, so that old saves keep working.)
    /ss memory give @s ssbleach:zangetsu
    /ssbleach seireitei  (go to the Seireitei, or back)
    /ssbleach hueco      (go to Hueco Mundo, or back)
    /ssbleach court      (go to the Court of Zero, or home)
    /ssbleach kazoe      (call Kazoe)
    /ssbleach seam       (run the Seam)
    /ssbleach watch      (go to the Long Watch, or home)
    /ssbleach meridian   (call Meridian)
    /ssbleach plummet    (go to the Plummet, or home)
    /ssbleach race       (see or choose your race; `race set <race>` for operators)
    /ssbleach within     (at Ascended: a Reaper or Hollow goes into their own sword)
    /ssbleach palace     (go to the Falling Palace, or home)
    /ssbleach toi        (call the last boss)
    /ssbleach hall       (in and out of the Crowded Hall)
    /ssbleach hitotsu    (call its boss)
    /ssbleach room       (in and out of the Broken Room)
    /ssbleach kudaki     (call its boss)
    /ssbleach trial <springs|feast|forge|loom|quiet>    (pass a trial)
    /ssbleach omoshi     (call Omoshi)
    /ssbleach fisher     (call Grand Fisher, in Hueco Mundo)
    /ssbleach quiz
    /ssbleach story set <player> <0-7>    (count that many chapters as finished; 0 takes it back)

    /ssbleach spells learn <spell|all>    (know a spell)
    /ssbleach mask level <player> <1-7>    (how used to their mask they are)
    /ssbleach squad honor <player> <amount>

    /bleach              (lists everything below; <players> can be @a)
    /bleach honor add|set|take <players> <amount>
    /bleach seat <players> <member|tenth|fifth|third|lieutenant|captain>
    /bleach squad <players> <squad|none>
    /bleach race <players> <race>
    /bleach deeds <players>
    /bleach story <players> <0-7>
    /bleach blade <players> <tier 1-8> [level 1-5]
    /bleach mask <players> <1-7>
    /bleach spell learn|master <players> <spell|all>
    /bleach rematch <players> <0-5>
    /bleach form give|take <players> <form>
    /bleach rest <players>    (no cooldowns, full essence)
    /bleach max <players>     (everything)
    /bleach info <player>

    /ssbleach invasion start [flood|wings|hunt|march] [1-4]
    /ssbleach invasion stop
    /ssbleach rematch open    (every boss and level in the glass)
    /ssbleach rematch start <boss> <1-5>
    /gamerule ssbleachInvasions false    (no invasions, except with bait)

Anyone can use `/bleachgraphics low|medium|high|auto` (how much is drawn on your own screen; it starts on auto, which gives way on a slow computer), `/bankaiworld off` (your own sky and ground stay as they are in Bankai; `on` to undo), `/ssbleach rematch` (your best level and time against each boss), `/ssbleach invasion` (how many you've driven back), `/ssbleach spells`, `/ssbleach mask` and `/ssbleach squad` (how you're doing), `/ssbleach story` (how far you are), `/ssbleach forms` (what each of your forms still wants done), `/ssbleach quiz` (once) and `/ssbleach zanpakuto` (calls a lost blade back).
Operators can use `/ssbleach quiz reset <player>`, and `/ssbleach lore add <place>`, `list` and `remove` to put their own signed books into the world.

## Build

1. Put your own copy of Shadow Slave at `libs/shadowslave-6.5.76.jar`. It isn't included here.
2. With Java 17 and Gradle 8 installed, run `gradle build`. The jar appears in `build/libs`.

- `gradle test`: checks the quiz and the blade maker.
- `gradle runServer -Pselftest`: plays through the add-on on a real server, then stops. Create `run-selftest/eula.txt` with `eula=true` first.
- `gradle runServer -Pselftest -Pbalance`: measures how much damage each Aspect does in a minute, next to some of Shadow Slave's own.
- `gradle runServer -Pselftest -Pfixes`: putting the sword away, the Plummet's rails, and Hollows hunting each other.
- `gradle runClient -Pscreens -Pspawns`: counts how many monsters turn up around a player in Hueco Mundo and the Forest of Menos.
- `gradle runClient -Pscreens`: takes pictures of the add-on's screens.
- `python3 tools/gen_assets.py src/main/resources`: rewrites the text, guide pages, recipes and textures (needs numpy, opencv-python and cairocffi). The words are in `gen_assets.py`, Yamamoto's and Aizen's words, fire and glass in `elders.py` (run it the same way for the pictures), the inventory drawings in `art.py`, and the 3D models and worn cloth in `mesh.py`.

## Where things are

- `client/Domain.java`: the sky, ground and air round somebody in Bankai, with pictures by `tools/domain.py`. The outfits are sculpted by `tools/garb.py`, and `tools/rerig.py` has to run after it: it makes their cloth follow the legs. The bodies of the forms past Bankai are in `tools/bodies.py`, and `client/Shed.java` hides the player underneath. Both are run by hand. The Aspects' are in `tools/callworlds.py` and `tools/callings.py`.
- `tools/slim.py`: packs the pictures in the finished jar tighter without changing them. Run it on the jar before a release.
- `tools/names.py`: the Japanese name for everything that has one. It runs last in `gen_assets.py`; change a name there and it changes everywhere.
- `seireitei/`: the town. `Town.java` is its drawing, `Talk.java` what people say, `Shop.java` the prices. Its land, text and quests are written by `tools/town.py`, and its people come from `tools/folk.py`.
- `lore/`: adding books from inside the game.
- `realm/`: what the realms share. `Ladder.java` is the road through the story: what each door asks for, and what each chapter opens.
- `hueco/`: Hueco Mundo's blocks, trees, ruins, and going there and back. The land itself is written by `tools/world.py`.
- `forest/`: the Forest of Menos: its trunks, crystals and camps, the way down and up, and when Shirotsuno comes. The land, text and quests are written by `tools/forest.py`, which also writes `TrunkShape.java`.
- `court/`: the Court of Zero. `Court.java` is its drawing, and `CourtOfZero.java` has the way in, the lamps, the door, the guards' posts and how long everything takes to come back. Its pictures, bodies, land, text and quests are written by `tools/court.py`.
- `seam/`: the timed run. `SeamShape.java` is the tunnel, and `Seam.java` has the rules, the Mender's pace and the rewards.
- `watch/`: the Long Watch. `Watch.java` is its drawing, and `LongWatch.java` has the way in, the searchlight, the bell, the door and the archers' posts. Its pictures, bodies, text and quests, and the Seam's, are written by `tools/watch.py`.
- `wide/`, `hollow/WildHollow.java`, `hollow/VastoLorde.java`: the two lands past the desert and who lives there. Text and world data come from `tools/wide.py`, bodies from `tools/wilds.py`, and the Vasto Lorde from `tools/bodies.py` with `wild` (both run by hand).
- `tools/held.py`: what people and creatures carry, sculpted apart from them.
- `plummet/`: the Plummet. `ShaftShape.java` is its drawing, worked out a column at a time, and `Plummet.java` has the way in, the weights, the scales, the gates and the posts. Its pictures, bodies, text and quests are written by `tools/plummet.py`.
- `zanpakuto/Arts.java`: what a blade can do besides Shikai: element arts, weapon arts, every fourth cut and the last act of a Bankai. Their shapes (`art_*`) are sculpted by `tools/shapes.py`.
- `zanpakuto/Bond.java`: the zanpakutō as a Memory: how it gets into the Soul Sea, and what its levels are worth.
- `office/`: the add-on's own Aspects. `Calling.java` is what they share, `Offices.java` lists them, and each has its own file with its damage, costs and cooldowns. Their words are in `tools/offices.py`.
- `zanpakuto/Ace.java`: everybody's ultimate, true Bankai included; its words are in `tools/ace.py`.
- `kin/`: the five races. `Kin.java` lists them and their deeds, `Kindred.java` has what each is worth, the powers and the choosing, and `Keepsake.java` has the Keepsaker's item. What they wear is drawn by `client/KinLayer.java`. `Inside.java` is the Still Water, where a Hollow breaks its mask and a Reaper becomes a Maskbearer, and `Within.java` is who they meet there. Their art, text, quests and books are written by `tools/kin.py`. What makes each player's form their own (four masks, eight crests, eight pairs of wings) is sculpted by `tools/shapes.py`, and the weapons a blade turns into are drawn by `tools/arms.py`; `client/KinLayer.java` and `client/BladeModels.java` put them together from the blade's element, style and colours.
- `kin/Evolution.java`: the Hōgyoku, its fragments, and what each race gets from it. Its words, pages, item art and the crystals on people come from `tools/hogyoku.py` (the crystals are run by hand).
- `palace/`: the Falling Palace. `Skyhold.java` is its drawing, `Palace.java` has the way up, the door, the posts and the keepers, `Trials.java` runs the five trials, and `Voice.java` has what Toi takes and what the keepers give. Its pictures, bodies, text and quests are written by `tools/palace.py`.
- `nine/`: the Crowded Hall and the Broken Room, and what their bosses leave. The words, art and data come from `tools/nine.py`.
- `hollow/Might.java`: how tough each boss is, and how much each extra player adds.
- `hollow/`: the Hollows, the Countsworn, the archers and the bosses. Their bodies come from `tools/sculpt.py`, `tools/menos.py`, `tools/court.py`, `tools/watch.py`, `tools/plummet.py` and `tools/palace.py`. Health, damage and timing are at the top of each one.
- `item/`: Zangetsu, Meridian's bow, Omoshi's weight, the robes, the Captain's Haori, Soul Candy and the materials.
- `client/Card.java`: large shapes, kept on the graphics card (`shaders/core/body.*`).
- `zanpakuto/Clash.java` and `client/ClashView.java`: two Bankai against each other. `hollow/Drops.java` and `tools/drops.py`: what ordinary monsters leave.
- `zanpakuto/Rarity.java`, `Scenes.java` and `client/SceneView.java`: rare blades, what happens round them when they open, and the camera that films it.
- `client/Fine.java` and `FineModel.java`: items draw from their own large, smoothly filtered pictures (`textures/fine/`), not from the sheet every mod shares. `client/Flourish.java`: the light round moves, with pictures by `tools/fx.py`.
- `captain/`: Byakuya, Hitsugaya, Yamamoto and Aizen, with their Bankai and Memories, and freezing and binding. Damage, costs and cooldowns are in each captain's own file.
- `fx/`: the add-on's particles, and everything a power brings into the world (ice, swords, the dragon, slash waves).
- `ichigo/`: the Aspect, its Bankai, the Hollow and the seal. Damage, costs and cooldowns are in `Ichigo.java`.
- `zanpakuto/`: the quiz, the blade maker, the sword and its powers.
- `client/`: the quiz screen, and the robes as worn (`RobeModel.java` has every length and width).
- `combat/`: flying slashes, Flash Step and rank scaling, shared by every later Aspect.
