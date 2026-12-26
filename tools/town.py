"""The Seireitei: textures and models of what it's built from, its land, its text, quests, lore and guide pages. All original."""
import json, math, os
import numpy as np, cv2
from world import S, hills, lit, paint, save, cells, shade, entry

T = lambda who, **k: {f"talk.ssbleach.{who}.{a.replace('__', '.')}": b for a, b in k.items()}
TEXT = {
 "block.ssbleach.white_plaster": "White Plaster", "block.ssbleach.dark_timber": "Dark Timber", "block.ssbleach.dark_timber_planks": "Dark Timber Planks", "block.ssbleach.dark_timber_fence": "Dark Timber Fence", "block.ssbleach.roof_tiles": "Roof Tiles", "block.ssbleach.roof_ridge": "Roof Ridge",
 "block.ssbleach.court_paving": "Court Paving", "block.ssbleach.court_paving_stairs": "Court Paving Stairs", "block.ssbleach.court_paving_slab": "Court Paving Slab", "block.ssbleach.raked_gravel": "Raked Gravel", "block.ssbleach.shoji": "Lit Paper Screen", "block.ssbleach.tatami": "Tatami",
 "block.ssbleach.scroll_shelf": "Scroll Shelf", "block.ssbleach.paper_lantern": "Paper Lantern", "block.ssbleach.stone_lantern": "Stone Lantern", "block.ssbleach.court_turf": "Court Turf", "block.ssbleach.blossom_leaves": "Blossom Leaves", "block.ssbleach.blossom_log": "Blossom Log",
 "biome.ssbleach.seireitei": "Seireitei", "dimension.ssbleach.seireitei": "Seireitei", "dimension.ssbleach.seireitei.guarded": "You can't build or break anything here.",
 "entity.ssbleach.townsfolk": "Townsfolk", "entity.ssbleach.straw_dummy": "Straw Dummy", "entity.ssbleach.straw_dummy.hit": "%s damage, %s a second",
 "item.ssbleach.hell_butterfly": "Hell Butterfly", "item.ssbleach.hell_butterfly.desc": "Hold right-click to follow it to the Seireitei, or back home. A hit scares it off.", "item.ssbleach.hell_butterfly.broken": "The butterfly scatters.", "item.ssbleach.hell_butterfly.not_here": "It can't find the way from here.",
 "item.ssbleach.soul_phone": "Soul Phone", "item.ssbleach.soul_phone.desc": "Right-click to find the nearest Hollow.", "item.ssbleach.soul_phone.none": "No Hollows within %s blocks.", "item.ssbleach.soul_phone.found": "%s, %s blocks to the %s",
 **{"way.ssbleach." + w: w for w in ("south", "southwest", "west", "northwest", "north", "northeast", "east", "southeast")},
 "zanpakuto.ssbleach.temper": "Tempered %s times: +1 damage each",
 "lore.ssbleach.no_book": "Hold a book you've written and signed.", "lore.ssbleach.no_place": "There's no place called %s. Press Tab to see them all.", "lore.ssbleach.empty": "That book has nothing written in it.", "lore.ssbleach.added": "\"%s\" can now be found in %s. Its file is called %s.",
 "lore.ssbleach.failed": "The book couldn't be saved. The server log says why.", "lore.ssbleach.removed": "Removed %s.", "lore.ssbleach.unknown": "No book called %s was added in this world.", "lore.ssbleach.none": "No books have been added in this world yet.", "lore.ssbleach.list": "%s books added in this world: %s",
 "talk.ssbleach.bye": "Goodbye.", "talk.ssbleach.patrol.count": "Patrol: %s of %s Hollows", "talk.ssbleach.patrol.ready": "Patrol done. Tell the captain.",
 "talk.ssbleach.captain": "Captain Amane", "talk.ssbleach.trader": "Hachiro", "talk.ssbleach.smith": "Old Tetsu", "talk.ssbleach.archivist": "Fumi", "talk.ssbleach.guard": "Guard", "talk.ssbleach.gatekeeper": "Gate Guard", "talk.ssbleach.townsman": "Townsman", "talk.ssbleach.townswoman": "Townswoman",
 **T("captain", first="So the butterfly found someone. Good. You're %s, and this is the Seireitei. I'm Amane. I had three watches once. I have one now, so I'll take anybody who can hold a sword and still come back.", hello__0="You're still in one piece. That puts you ahead of most.", hello__1="Talk while I read. I can do both.", hello__2="If it's bad news, say it first.",
   reported="Its light is out? You're sure? ...Then the swords it swallowed can come home. Some of those had names I knew. Thank you. Fumi will want to write it down, and I'd like you to let her.",
   ask__next="What should I do now?", next__key="Go to Hueco Mundo and see it for yourself. You'll need a Garganta Key. Hachiro sells them, or you can make one from Mask Shards and an ender pearl. Be Awakened before you try.", next__hunt="Thin them out. When you've put down ten Hollows in the desert, something with a lamp will come to see who's doing it. Don't walk up to that lamp unless you mean to fight.", next__report="You look like you've something to tell me.", next__forest="There's a forest under that desert. I won't order anyone down there, but I won't stop you either. Be Ascended first. Stand on the sand, crouch, and hold up your key.", next__king="Six of the big ones, tall or quick, and their king will come looking. Keep a trunk between you and anything that glows.", next__rest="You put down the one who got to zero. So the count does end. And if there's a count, somebody's keeping it. Those trunks come down from somewhere. When you're Transcendent, crouch in the forest and hold up your key.", next__kazoe="A palace. With lamps. Of course there are lamps. Put out the three that hold the door, and when that thing starts counting, get something solid between you.", next__after="It asked what comes after zero, and it didn't know. I don't either. But the voice that set it counting is still out there, so rest while you can. The gate to the Dangai has started humming.",
   ask__place="What is this place?", place="The last town with its lamps lit. Tetsu has the forge, west side of the square. Hachiro's shop is across from it. Fumi keeps the archive past the smithy, and the yard is opposite if you want to hit something that won't hit back. The walls hold. Sleep here if you need to.",
   ask__spell="What happened to the Hollows?", spell="A voice came to Hueco Mundo. It called them Aspirants, and it gave them trials. They were already dead, so I don't know what it thought it was testing. The ones that failed got up again. They used to be hungry. Now they're obedient, and I liked hungry better.",
   ask__watch="Who was in the Third Watch?", watch="Eleven people. They heard the voice before anyone else did, and they stayed at their posts to write down what it said. We have the notes. We don't have the watch. You put down at least one of them, I think. Don't carry that. I gave the order.",
   ask__patrol="Is there any work?", ask__patrol__on="About that patrol. (%s of %s)", ask__patrol__done="The patrol is done.", patrol__go="Always. Put down %s Hollows. The desert, the Overworld, I don't mind where. It pays %s Mask Shards and %s Reishi Dust.", patrol__more="%s to go. I'm counting even if you aren't.", patrol__paid="Good work. %s Mask Shards and %s Reishi Dust, as agreed. Come back tomorrow and there'll be more of them.", patrol__later="You've done today's. Ask me again in about %s minutes."),
 **T("trader", first="A new face! I'd nearly forgotten what those look like. Hachiro. I sell what comes in and I buy what falls off Hollows. Coins are no good to me here, so bring shards.", hello__0="Shards first, then we're friends.", hello__1="Mind the barrels. One of them hums and I haven't found out which.", hello__2="Back already? I must be cheap.",
   ask__trade="Show me what you've got.", ask__shards="What do you do with Mask Shards?", shards="Grind them for the plaster. Why do you think the walls hold? A Hollow won't go near its own face.", ask__way="How do you get your stock?", way="My brother runs the road through the Dangai. Ran it. The gate's been sealed since spring. So when I say I'm nearly out of cloth, I'm not haggling."),
 **T("smith", first="Hm. Let me see your hands. You grip too tight. Everyone does at first. I'm Tetsu. If it has an edge I can better it, and if it hasn't I can mend it.", hello__0="Don't touch the red bits.", hello__1="Talk louder. Sixty years of this.", hello__2="What did you break?",
   no_blade="I only temper a sword that knows its owner. Come back with your own zanpakutō.", short="You're short. I need %s.", ask__temper="Can you temper my zanpakutō?", ask__temper__cost="Temper my zanpakutō. (%s)", temper__done="There. Listen to that ring. %s will bite deeper now. That's %s of the %s times I can do it.", temper__enough="%s has had all I can give it. Harder than this and it would crack, and I'd have to answer for it.",
   ask__look="Cut my zanpakutō a new design. (%s Reishi Dust)", look__done="New guard, new wrap, new engraving. It's still %s. A sword doesn't mind a change of clothes.", ask__mend="Can you mend my gear?", ask__mend__cost="Mend everything I'm carrying. (%s Reishi Dust)", mend__nothing="Nothing here needs me. Go and use it properly.", mend__done="Done. That's %s things you can go and ruin again.",
   ask__forge="What's that forge?", forge="A Soul Forge. Use it whenever you like. The Shihakushō is made on one, and so is the haori. Bring cloth and dust.", ask__blade="How does a sword get its name?", blade="It asks you some questions. You answer. Then it decides whether you were lying. I've seen men come out with a sword that was only ever going to tell them the truth, and they hated it."),
 **T("archivist", first="Oh, sit down, sit down. Not on that one. I'm Fumi. I keep what people wrote, because mostly it's what's left of them. Read what you find in the desert, then come and ask me about it.", hello__0="You've sand on you. Did you bring me anything?", hello__1="Quiet, please. I've just got them in order.", hello__2="Ask. It's what I'm for.",
   count="You've read %s of the %s books about our side of things.", have="You have that one with you already, dear.", given="Here. %s. I made the copy myself, so forgive the hand.", copies="Which one would you like?", ask__copies="Can I have a copy of something I've read?",
   ask__nights="Who counted the nights?", nights="A traveler, and that's all we know. The moon there doesn't move. People find it harder than the Hollows, sometimes. He'd been walking for a month and he'd written one date.",
   ask__numbers="What were the Hollows counting?", numbers="I've wondered. If it was going down, it was waiting for something. I asked one patrol to write the numbers for me. The last I have is forty-one. That was a year ago.",
   ask__voice="Whose voice was it?", voice="You call it the Nightmare Spell where you come from. Here it had no name. It was very polite. That's what the notes say, over and over: how polite it was.",
   ask__pillars="Did any of the masons get out?", pillars="Eight pillars, eight masons. We've found courts with every one of them down, and courts with a few still standing. I choose to believe in the ones still standing.",
   ask__walls="Is there mask in the walls?", walls="There is. I went and put my hand on one, after I read that. It was warm, but it had been a sunny day.",
   ask__letter="Hachiro's brother never came back?", letter="No. Don't tell him you've read it. He knows I have it. He leaves a tin of tea on my step every month and neither of us mentions it.",
   ask__light="What did the Fisher want?", light="To be followed. It had learned what a person with a lamp looks like, and it had learned that we go toward one. I don't think it was cruel. I think it was good at its work.",
   ask__roll="Eleven names, but ten are crossed out?", roll="You noticed. Yes. The eleventh put down the pen and walked out through the gate. Nobody has met them since, in either shape. Amane won't cross the name out. I haven't asked her to.",
   ask__reading="What are you reading?", reading="This one. Go on, take it, I have another. Tell me what you make of it.", ask__add="Could you shelve something I wrote?", add="I'd love to. Write it in a book and sign it. Then whoever runs this world holds it and types /ssbleach lore add, and the name of a place. After that, people will start finding it there."),
 **T("guard", hello__0="All quiet. I don't trust it.", hello__1="Straight up the steps for the captain.", hello__2="If you're going out there, hit the mask. It's the only part that breaks clean.", hello__3="The gate stays shut. You came by butterfly and you'll leave by butterfly.", hello__4="Hat's for the glare. There's no glare. I like the hat."),
 **T("gatekeeper", hello__0="That's the way into the Dangai, and it's sealed. Something runs through there on a schedule and it doesn't stop for people. Come back when the captain says so."),
 **T("townsman", hello__0="Did you come through the desert? What's the sky like?", hello__1="Tetsu mended my kettle. It rings like a bell now.", hello__2="They say the pond's older than the walls.", hello__3="My cousin was in the Second Watch. She's the lucky one of us.", hello__4="Hachiro says he's out of tea. He's not out of tea."),
 **T("townswoman", hello__0="The blossoms never drop here. I sweep anyway.", hello__1="You've a sword that talks? Tell it good evening.", hello__2="If you see a light out there, love, let it go by.", hello__3="Fumi reads to the children on rest days. Not the desert ones.", hello__4="You look tired. The house by the wall has a spare mat."),
}
Q = lambda n, t, d, done: {f"quest.ssbleach.{n}.title": t, f"quest.ssbleach.{n}.desc": d, f"quest.ssbleach.{n}.done": done}
KILL = lambda e, n, **k: {"type": "kill", "count": n, "entity": "ssbleach:" + e, **k}
FLAG = lambda f, t: {"type": "flag", "tag": "ssbleach", "flag": f, "text": t}
QUESTS = [
 ("five_masks", "Five Masks", "White masks have been showing up in the Overworld at night. Put down five of the things that wear them.", "Five masks, all in pieces. A black butterfly has been following you since the last one.", "sleeper", "ssbleach:mask_shard", [KILL("lesser_hollow", 5)], {"coins": 40, "items": [{"item": "ssbleach:hell_butterfly"}]}),
 ("the_butterfly", "Follow the Butterfly", "Hold right-click with the Hell Butterfly and go where it takes you.", "A town, with its lamps lit. You didn't expect lamps.", "sleeper", "ssbleach:hell_butterfly", [FLAG("seireitei", "Reach the Seireitei")], {"coins": 20}),
 ("a_name", "A Name of Your Own", "A blank sword has some questions for you. Answer them. If it has gone quiet, type /ssbleach quiz.", "It has a name now. So do you, in a way.", "sleeper", "ssbleach:zanpakuto", [FLAG("named", "Learn your zanpakutō's name")], {"coins": 20}),
 ("the_captain", "Report to the Captain", "The guards keep pointing up the steps at the north end of the street.", "Captain Amane had three watches once. She has one now.", "sleeper", "ssbleach:captains_haori", [FLAG("met_captain", "Speak to Captain Amane")], {"coins": 30, "items": [{"item": "ssbleach:mask_shard", "count": 6}]}),
 ("around_town", "Around Town", "Meet the three people who'll keep you alive: the smith, the trader and the archivist.", "Tetsu, Hachiro and Fumi know your face now. That's worth more than coins here.", "sleeper", "ssbleach:paper_lantern", [FLAG("met_smith", "Meet Old Tetsu at the smithy"), FLAG("met_trader", "Meet Hachiro at the shop"), FLAG("met_archivist", "Meet Fumi at the archive")], {"items": [{"item": "ssbleach:soul_candy", "count": 3}]}),
 ("into_the_white", "Into the White", "Get a Garganta Key from Hachiro, or make one, and go to Hueco Mundo.", "The moon doesn't move. You check twice.", "awakened", "ssbleach:garganta_key", [FLAG("hueco", "Enter Hueco Mundo")], {"coins": 40}),
 ("thin_them_out", "Thin Them Out", "The captain wants fewer Hollows in the desert. Aim for the masks.", "It's quieter out here now. Something has noticed.", "awakened", "ssbleach:intact_mask", [KILL("lesser_hollow", 8, dimension="ssbleach:hueco_mundo"), KILL("winged_hollow", 4, dimension="ssbleach:hueco_mundo")], {"coins": 80, "items": [{"item": "ssbleach:reishi_dust", "count": 8}]}),
 ("the_light", "The Light in the Dunes", "Ten kills in the desert bring a lamp out over the sand. Nobody is holding it.", "The light is out. The sword it swallowed is in your hands.", "awakened", "ssbleach:asauchi", [KILL("grand_fisher", 1)], {"coins": 200, "items": [{"item": "ssbleach:menos_cloth", "count": 6}]}),
 ("what_came_home", "What Came Home", "Captain Amane should hear about this from you.", "She wrote the names down herself.", "awakened", "minecraft:writable_book", [FLAG("reported", "Tell Captain Amane")], {"coins": 100, "items": [{"item": "ssbleach:intact_mask"}]}),
]
for q in QUESTS: TEXT.update(Q(*q[:4]))
CHAPTER = {"id": "ssbleach_seireitei", "title": "The Seireitei", "icon": "ssbleach:hell_butterfly", "entries": [
  entry("The Safe Town", "Craft a **Hell Butterfly** from four Mask Shards and a string, or get one from your first quest. Hold right-click for two seconds to follow it.", "", "It works from the Overworld and from Hueco Mundo. Use it again in town to go home. **Any rank can go**, nothing hunts you there, and nobody can build or break anything inside the walls."),
  entry("Who's Who", "Right-click someone to talk.", "", "- **Captain Amane**, in the hall up the steps: advice, and a patrol you can do once a day.", "- **Old Tetsu**, at the smithy: tempers your zanpakutō, cuts it a new design, mends your gear. His Soul Forge is free to use.", "- **Hachiro**, across from the smithy: trades for Mask Shards and Reishi Dust.", "- **Fumi**, at the archive: talks about the lore you've read, and copies books for you."),
  entry("Tempering", "Tetsu can harden your own zanpakutō **four times**, for one more damage each time.", "", "- First: 8 Mask Shards and 12 Reishi Dust.", "- Second: an Intact Mask and 24 Reishi Dust.", "- Third: 6 Hourglass Steel and 32 Reishi Dust.", "- Fourth: 12 Hourglass Steel and 2 Intact Masks.", "", "The steel comes from the Court of Zero.", "", "For 8 Reishi Dust he'll cut it a new guard, wrap and engraving. The name and color stay."),
  entry("The Yard", "East of the main street. Hit a **straw dummy** and it shows the damage of that blow, and your damage per second. It never breaks. Good for comparing swords and trying out a Shikai."),
  entry("Soul Phone", "Hachiro sells it for 10 Mask Shards and 4 Reishi Dust. Right-click to learn how far away the nearest Hollow is and in which direction. It also lights the Hollow up for a few seconds."),
 ]}
ARCHIVE = {"id": "ssbleach_archive", "title": "The Archive", "icon": "ssbleach:scroll_shelf", "entries": [
  entry("Finding Lore", "Books turn up in the chests of the White Desert's broken courts, in the Seireitei's archive, and on Grand Fisher. Read one, then ask **Fumi** about it."),
  entry("Adding Your Own", "Operators can put new books into the world:", "", "- Write a book and sign it.", "- Hold it and type **/ssbleach lore add <place>**, such as **/ssbleach lore add white_desert**. Press Tab to see every place.", "- It starts turning up in that place's chests.", "", "**/ssbleach lore list** shows what has been added, and **/ssbleach lore remove <book>** takes one out again."),
  entry("Adding a File", "The books are saved in your world's folder, under **datapacks/ssbleach_lore**. You can edit those files, or copy the folder into another world."),
 ]}
LORE = {
 "seireitei/roll_of_the_third_watch": ("Roll of the Third Watch", "Captain Amane", 6, ["Eleven names, in the order they joined. Ten have a line drawn through them, very straight, with a ruler.", "Beside each line is a date. Beside three of the dates is a note: seen again, east spires. Seen again, near the courts. Seen again, spoke my name.", "The eleventh name has no line and no date. Only this, in smaller writing:\n\nLeft by the north gate. Took a lamp."]),
 "seireitei/the_walls": ("What the Walls Are Made Of", "a plasterer", 5, ["Six parts lime, two parts sand, one part mask. Grind the mask until you can't tell which side was the face.", "My apprentice asked if it was disrespectful. I told him to stand outside for one night and then ask me again.", "He mixes it himself now. He says a few words over each batch. I've started doing it too."]),
 "seireitei/letter_never_sent": ("A Letter, Never Sent", "to a brother", 5, ["Brother, the gate's been shut nineteen days. They say you went in with the tea and the bolt of green cloth, and you had plenty of time.", "I've kept your side of the shop swept. I tell people we're out of tea, because the last tin is the one you like.", "If you come out the wrong shape, come at night, and come to the back. I'll leave a lamp. I know what they say about lamps."]),
}

def ln(d, w): return np.clip(1.3 - np.abs(d) / w, 0, 1)
def textures(out):
    y, x = np.mgrid[0:S, 0:S] / S; t2 = 2 * math.pi; rng = np.random.default_rng(9); fine = rng.normal(0, 1, (S, S))
    h = 0.2 * hills(41, 2) + 0.08 * hills(42, 7, 1, 2); save(out + "white_plaster.png", paint((222, 220, 212), (246, 245, 240), 0.55 + 0.5 * h) * (lit(h, 0.22) + 0.006 * fine)[..., None])
    g = 0.5 * hills(51, 5, 0.12, 3); line = np.sin(t2 * (6 * x + 0.35 * np.sin(t2 * y) + 0.18 * np.sin(t2 * (2 * y + x)))); wood = lambda gg, ll: paint((44, 30, 26), (96, 68, 54), 0.42 + 0.28 * gg + 0.16 * ll) * lit(0.3 * gg + 0.3 * ll, 0.14)[..., None]
    save(out + "dark_timber.png", wood(g, line)); r = np.hypot(x - 0.5, y - 0.5) * 2; rings = np.sin(34 * r + 0.8 * hills(53, 1.5)); save(out + "dark_timber_top.png", paint((60, 42, 34), (128, 94, 70), 0.5 + 0.3 * rings) * (lit(0.3 * rings, 0.12) * np.where(np.maximum(np.abs(x - .5), np.abs(y - .5)) > 0.45, 0.7, 1))[..., None])
    row = np.floor(y * 4); gx = np.roll(g.T, 0, 0); lx = line.T; gap = ln((y * 4) % 1 - 0.0, 0.05) + ln((y * 4) % 1 - 1.0, 0.05); joint = ln((x + 0.5 * (row % 2)) % 1 - 0.02, 0.012); planks = wood(gx + 0.35 * np.sin(row * 2.4), lx) * 1.12; save(out + "dark_timber_planks.png", planks * (1 - 0.6 * np.clip(np.maximum(gap, joint), 0, 1))[..., None])
    # Roof: three courses of tiles; the round shape is in the model
    c = (y * 3) % 1; glaze = 0.25 * hills(61, 2); save(out + "roof_tiles.png", paint((46, 56, 74), (98, 114, 140), 0.42 + 0.3 * glaze + 0.35 * c) * (1 - 0.5 * np.exp(-(c / 0.07) ** 2) + 0.12 * np.exp(-((c - 0.93) / 0.05) ** 2))[..., None])
    # Paving: big smooth flags, laid like bricks
    row = np.floor(y * 2); u = (x + 0.5 * (row % 2)) % 1; e = np.minimum(np.minimum(u, 1 - u), np.minimum((y * 2) % 1, 1 - (y * 2) % 1) / 2); j = np.exp(-(e / 0.013) ** 2); tone = np.where(row == 0, 0.12, -0.1); h = 0.18 * hills(71, 3)
    save(out + "court_paving.png", paint((150, 152, 158), (206, 206, 208), 0.55 + tone + 0.6 * h) * (lit(h - 1.2 * np.exp(-(e / 0.022) ** 2), 0.16) * (1 - 0.42 * j) + 0.008 * fine)[..., None])
    rake = np.sin(t2 * (6 * y + 0.10 * np.sin(t2 * x))); d1, d2, k, v = cells(15, 520); save(out + "raked_gravel.png", paint((192, 186, 172), (234, 230, 220), 0.45 + 0.25 * rake + 0.4 * (v[k] - 0.5)) * (lit(0.6 * rake, 0.12) * (0.86 + 0.14 * np.clip((d2 - d1) / 2, 0, 1)))[..., None])
    # Paper screen with a wooden lattice, lit from behind
    warm = np.exp(-(((x - 0.5) / 0.75) ** 2 + ((y - 0.45) / 0.85) ** 2)); paper = paint((232, 204, 150), (255, 246, 216), 0.2 + 0.8 * warm + 0.05 * hills(81, 4)); bars = np.maximum(ln(((x * 3 + 0.5) % 1 - 0.5) / 3 * 3, 0.05) * 0, 0)
    fr = np.minimum(np.minimum(x, 1 - x), np.minimum(y, 1 - y)) < 0.055; lat = (np.abs((x * 3) % 1 - 0.5) > 0.462) | (np.abs((y * 4) % 1 - 0.5) > 0.45); m = fr | lat; soft = cv2.GaussianBlur(m.astype(float), (0, 0), 1.6); img = paper * (1 - 0.28 * soft)[..., None]; img[m] = (wood(g, line) * 1.25)[m]; save(out + "shoji.png", img)
    wv = np.sin(t2 * 32 * x) * 0.5 + 0.5; st = np.sin(t2 * (16 * y)) * np.sign(np.sin(t2 * 16 * x)); tat = paint((170, 172, 112), (212, 208, 150), 0.4 + 0.3 * wv + 0.16 * st + 0.1 * hills(91, 3, 0.3)); b = (y < 0.05) | (y > 0.95); tat[b] = paint((42, 58, 52), (72, 96, 84), 0.5 + 0.4 * np.sin(t2 * 16 * x) * np.sin(t2 * 20 * y))[b]; save(out + "tatami.png", tat)
    # Scroll shelf: rolled scrolls seen end on, and a few stacked books
    img = wood(g, line) * 0.55; yy, xx = np.mgrid[0:S, 0:S] + 0.5; r2 = np.random.default_rng(17); inks = [(236, 224, 192), (226, 206, 168), (240, 232, 210), (216, 198, 160)]
    for sy in range(3):
        y0, y1 = 6 + sy * 40, 6 + sy * 40 + 35; back = (yy > y0) & (yy < y1) & (xx > 5) & (xx < S - 5); img[back] = np.array((22, 15, 13)); cx = 5
        while cx < S - 14:
            if r2.random() < 0.7:
                R = r2.uniform(5.2, 7.4)
                for lv in range(2 if R < 6.6 else 1 + (r2.random() < 0.5)):
                    ox, oy = cx + R + r2.uniform(-.4, .4), y1 - R - lv * R * 1.85; d = np.hypot(xx - ox, yy - oy); m = (d < R) & (oy - R > y0 - 2); base = np.array(inks[r2.integers(4)], float); sh = 0.74 + 0.3 * np.cos((np.arctan2(yy - oy, xx - ox)) + 2.2) * (d / R) * 0.5 + 0.12 * np.sin(d * 2.6); img[m] = (base * sh[..., None])[m]; k2 = d < 1.5; img[k2 & m] = np.array([(170, 52, 46), (52, 84, 112), (186, 148, 70)][r2.integers(3)])
                cx += 2 * R + 0.6
            else:
                w = r2.uniform(5, 8); hh = r2.uniform(24, 32); m = (xx > cx) & (xx < cx + w) & (yy > y1 - hh) & (yy < y1); col = np.array([(128, 48, 48), (48, 76, 94), (76, 92, 62), (110, 82, 122)][r2.integers(4)], float); img[m] = (col * (0.72 + 0.4 * np.sin(math.pi * np.clip((xx - cx) / w, 0, 1)))[..., None])[m]; b2 = m & (np.abs(yy - (y1 - hh + 6)) < 1); img[b2] = (222, 190, 110); cx += w + 0.6
    save(out + "scroll_shelf.png", img)
    gh = 0.4 * hills(101, 6, 0.5, 3) + 0.2 * rng.normal(0, 1, (S, S)); gh = cv2.GaussianBlur(np.tile(gh, (3, 3)), (0, 0), 0.8)[S:2*S, S:2*S]; pat = 0.2 * hills(103, 1.5, 1, 2); save(out + "court_turf.png", paint((84, 122, 66), (136, 168, 92), 0.48 + 0.4 * gh + 0.5 * pat) * lit(gh, 0.25)[..., None])
    bk = 0.4 * hills(111, 3, 0.4, 3); band = np.exp(-((np.sin(t2 * (3 * y + 0.12 * np.sin(t2 * x)))) / 0.16) ** 2) * (hills(113, 2, 0.4, 2) > 0.1); save(out + "blossom_log.png", paint((86, 60, 58), (142, 108, 100), 0.5 + 0.5 * bk) * (lit(bk - 0.4 * band, 0.25) - 0.22 * band)[..., None]); save(out + "blossom_log_top.png", paint((150, 106, 92), (206, 166, 140), 0.5 + 0.3 * np.sin(30 * r + 0.6 * hills(115, 1.5))) * np.where(r > 0.95, 0.6, 1)[..., None])
    # Blossom: hundreds of small five-petalled flowers, with sky showing between them
    H = 256; img = np.zeros((H, H, 3)); al = np.zeros((H, H)); r3 = np.random.default_rng(23); yy, xx = np.mgrid[0:H, 0:H] + 0.5
    for i in range(230):
        cx, cy, R = r3.random() * H, r3.random() * H, r3.uniform(12, 19); dx, dy = (xx - cx + H / 2) % H - H / 2, (yy - cy + H / 2) % H - H / 2; far = np.hypot(dx, dy); a = np.arctan2(dy, dx) + r3.random() * 6.3; pet = R * (0.62 + 0.38 * np.abs(np.cos(2.5 * a)) ** 0.7); m = far < pet; depth = i / 230; base = np.array((236, 150, 178)) * (1 - depth) + np.array((255, 226, 234)) * depth
        col = base * (0.80 + 0.22 * far / R + 0.05 * np.cos(5 * a))[..., None]; hm = far < R * 0.2; col[hm] = np.array((206, 84, 116)) * (0.8 + 0.2 * depth); img[m] = col[m]; al[m] = 1; rim_ = m & (far > pet - 1.3); img[rim_] *= 0.88
    save(out + "blossom_leaves.png", img, al)
    # lanterns: wrapped once round the lathe
    rib = np.sin(t2 * 9 * y); pl = paint((214, 92, 50), (255, 214, 142), np.exp(-((y - 0.52) / 0.34) ** 2) + 0.06 * rib) * (1 - 0.16 * np.exp(-((rib + 1) / 0.12) ** 2))[..., None]; cap = (y < 0.09) | (y > 0.91); pl[cap] = (38, 28, 26); mk = (np.abs((x * 2) % 1 - 0.5) < 0.12) & (np.abs(y - 0.5) < 0.16); ring_ = np.abs(np.hypot(((x * 2) % 1 - 0.5) / 0.11, (y - 0.5) / 0.14) - 0.8) < 0.16; pl[ring_ & (np.abs((x * 2) % 1 - 0.5) < 0.16)] = (120, 34, 30); save(out + "paper_lantern.png", pl)
    sl = paint((132, 136, 134), (190, 192, 186), 0.5 + 0.25 * hills(121, 3)) * lit(0.2 * hills(121, 3), 0.3)[..., None]; win = (y > 0.36) & (y < 0.56) & (np.abs((x * 4) % 1 - 0.5) < 0.27); sl[win] = (255, 222, 142); moss = (hills(123, 2) > 0.7) & (y < 0.3); sl[moss] = sl[moss] * 0.5 + np.array((94, 120, 66)) * 0.5; save(out + "stone_lantern.png", sl)

class Obj:
    def __init__(self): self.v, self.t, self.n, self.f = [], [], [], []
    def quad(self, pts, uvs, ns=None):
        P = np.array(pts, float); n = np.cross(P[2] - P[0], P[3] - P[1]); n = n / max(np.linalg.norm(n), 1e-9); b = len(self.v); self.v += [tuple(p) for p in P]; self.t += list(uvs); self.n += [tuple(n)] * 4 if ns is None else [tuple(q) for q in ns]; self.f.append((b, b + 1, b + 2, b + 3))
    def save(self, folder, name):
        C = shade(np.array(self.n, float))
        with open(os.path.join(folder, name + ".mtl"), "w") as o: o.write("newmtl skin\nKd 1 1 1\nmap_Kd #skin\n")
        with open(os.path.join(folder, name + ".obj"), "w") as o:
            o.write(f"mtllib {name}.mtl\n" + "".join("v %.4f %.4f %.4f\n" % p for p in self.v) + "".join("vt %.4f %.4f\n" % (min(max(a, 0), 1), 1 - min(max(b, 0), 1)) for a, b in self.t) + "".join("vn %.3f %.3f %.3f\n" % p for p in self.n) + "".join("vc %.3f %.3f %.3f 1\n" % (c, c, c) for c in C) + "o skin\nusemtl skin\n" + "".join("f " + " ".join(f"{i+1}/{i+1}/{i+1}/{i+1}" for i in q) + "\n" for q in self.f))
    def lathe(self, prof, sides=20):
        """prof: (radius, height) from the top down."""
        P = np.array(prof, float); L = np.r_[0, np.cumsum(np.hypot(*np.diff(P, axis=0).T))]; L /= L[-1]; tn = np.gradient(P, axis=0); nr = np.stack([-tn[:, 1], tn[:, 0]], 1); nr /= np.maximum(np.linalg.norm(nr, axis=1, keepdims=True), 1e-9)
        for i in range(len(P) - 1):
            for k in range(sides):
                a, b = 2 * math.pi * k / sides, 2 * math.pi * (k + 1) / sides; pt = lambda j, q: (0.5 + P[j, 0] * math.cos(q), P[j, 1], 0.5 + P[j, 0] * math.sin(q)); nm = lambda j, q: (nr[j, 0] * math.cos(q), nr[j, 1], nr[j, 0] * math.sin(q))
                self.quad([pt(i, a), pt(i, b), pt(i + 1, b), pt(i + 1, a)], [(k / sides, L[i]), ((k + 1) / sides, L[i]), ((k + 1) / sides, L[i + 1]), (k / sides, L[i + 1])], [nm(i, a), nm(i, b), nm(i + 1, b), nm(i + 1, a)])

SEG = 16
def roll(u): return 0.075 * abs(math.sin(math.pi * 4 * u)) ** 0.75
def rolln(u): return (roll(u + 1e-3) - roll(u - 1e-3)) / 2e-3
def roof(folder):
    """Slopes that climb towards north (-z). Round tiles run down them."""
    K = math.sqrt(0.5)
    def face(o, u0, u1, a, b, turn=False):
        """One strip of a slope between columns u0 and u1, from height a (pair) up to height b (pair)."""
        def pt(u, h): r = roll(u); p = (u, h + r * K, 1 - h + r * K); return (p[2], p[1], p[0]) if turn else p
        def nm(u): s = -rolln(u); v = np.array((s, K, K)); v /= np.linalg.norm(v); return (v[2], v[1], v[0]) if turn else tuple(v)
        q = [pt(u0, a[0]), pt(u1, a[1]), pt(u1, b[1]), pt(u0, b[0])]; uv = [(u0, 1 - a[0]), (u1, 1 - a[1]), (u1, 1 - b[1]), (u0, 1 - b[0])]; n = [nm(u0 + 1e-4), nm(u1 - 1e-4), nm(u1 - 1e-4), nm(u0 + 1e-4)]
        if turn: q, uv, n = q[::-1], uv[::-1], n[::-1]
        o.quad(q, uv, n)
    us = [i / SEG for i in range(SEG + 1)]
    s = Obj()
    for u0, u1 in zip(us, us[1:]): face(s, u0, u1, (0, 0), (1, 1)); s.quad([(u0, 0, 1), (u1, 0, 1), (u1, roll(u1) * K, 1 + roll(u1) * K), (u0, roll(u0) * K, 1 + roll(u0) * K)], [(u0, 1), (u1, 1), (u1, .95), (u0, .95)])
    s.quad([(0, 0, 0), (1, 0, 0), (1, 0, 1), (0, 0, 1)], [(0, 0), (1, 0), (1, 1), (0, 1)]); s.quad([(1, 0, 0), (0, 0, 0), (0, 1, 0), (1, 1, 0)], [(0, 1), (1, 1), (1, 0), (0, 0)]); s.quad([(0, 0, 0), (0, 0, 1), (0, 0, 1), (0, 1, 0)], [(0, 1), (1, 1), (1, 1), (0, 0)]); s.quad([(1, 0, 1), (1, 0, 0), (1, 1, 0), (1, 1, 0)], [(0, 1), (1, 1), (1, 0), (1, 0)]); s.save(folder, "roof_straight")
    o = Obj()                                                                         # outside corner: high to the north-west
    for u0, u1 in zip(us, us[1:]):
        for turn in (False, True): face(o, u0, u1, (0, 0), (1 - u0, 1 - u1), turn)
    hip = [(1.02, 0.03, 1.02), (0.0, 1.05, 0.0)]; ax = np.array(hip[1]) - hip[0]; ax /= np.linalg.norm(ax); sd = np.array((1, 0, -1)) * K; up = np.cross(sd, ax); up = up if up[1] > 0 else -up
    for k in range(6):
        a, b = math.pi * k / 6 - 0.2, math.pi * (k + 1) / 6 - 0.0; p = lambda q, e: tuple(np.array(hip[e]) + 0.095 * (math.cos(q) * sd + math.sin(q) * up)); m = lambda q: tuple(math.cos(q) * sd + math.sin(q) * up); o.quad([p(a, 0), p(b, 0), p(b, 1), p(a, 1)], [(k / 6, 1), ((k + 1) / 6, 1), ((k + 1) / 6, 0), (k / 6, 0)], [m(a), m(b), m(b), m(a)])
    o.quad([(0, 0, 0), (1, 0, 0), (1, 0, 1), (0, 0, 1)], [(0, 0), (1, 0), (1, 1), (0, 1)]); o.save(folder, "roof_outer")
    i = Obj()                                                                         # inside corner: low only at the south-east
    for u0, u1 in zip(us, us[1:]):
        for turn in (False, True): face(i, u0, u1, (1 - u0, 1 - u1), (1, 1), turn)
    i.quad([(0, 0, 0), (1, 0, 0), (1, 0, 1), (0, 0, 1)], [(0, 0), (1, 0), (1, 1), (0, 1)]); i.quad([(1, 0, 0), (0, 0, 0), (0, 1, 0), (1, 1, 0)], [(0, 1), (1, 1), (1, 0), (0, 0)]); i.quad([(0, 0, 0), (0, 0, 1), (0, 1, 1), (0, 1, 0)], [(0, 1), (1, 1), (1, 0), (0, 0)]); i.save(folder, "roof_inner")
    r = Obj()                                                                         # the ridge, along x
    for u0, u1 in zip(us, us[1:]):
        for side in (1, -1):
            def pt(u, h): q = roll(u); return (u, h + q * K, 0.5 + side * (0.5 - h + q * K))
            def nm(u): v = np.array((-rolln(u), K, side * K)); return tuple(v / np.linalg.norm(v))
            q = [pt(u0, 0), pt(u1, 0), pt(u1, 0.5), pt(u0, 0.5)]; uv = [(u0, 1), (u1, 1), (u1, .5), (u0, .5)]; n = [nm(u0 + 1e-4), nm(u1 - 1e-4), nm(u1 - 1e-4), nm(u0 + 1e-4)]; r.quad(q if side > 0 else q[::-1], uv if side > 0 else uv[::-1], n if side > 0 else n[::-1])
    R, cy = 0.17, 0.52
    for k in range(10):
        a, b = 2 * math.pi * k / 10, 2 * math.pi * (k + 1) / 10; p = lambda q, x_: (x_, cy + R * math.sin(q), 0.5 + R * math.cos(q)); m = lambda q: (0, math.sin(q), math.cos(q)); r.quad([p(a, 0), p(a, 1), p(b, 1), p(b, 0)], [(0, k / 10), (1, k / 10), (1, (k + 1) / 10), (0, (k + 1) / 10)], [m(a), m(a), m(b), m(b)])
        for x_, w in ((0, 1), (1, -1)): q = [(x_, cy, 0.5), p(a, x_), p(b, x_), p(b, x_)]; r.quad(q if w < 0 else q[::-1], [(.5, .5)] * 4)
    for x_, w in ((0, 1), (1, -1)): q = [(x_, 0, 0), (x_, 0, 1), (x_, 0.5, 0.5), (x_, 0.5, 0.5)]; r.quad(q if w > 0 else q[::-1], [(0, 1), (1, 1), (.5, .5), (.5, .5)])
    r.quad([(0, 0, 0), (1, 0, 0), (1, 0, 1), (0, 0, 1)], [(0, 0), (1, 0), (1, 1), (0, 1)]); r.save(folder, "roof_ridge")
    # every face of the solids has to look outward: checked by the picture tests
    l = Obj(); l.lathe([(0.001, 0.80), (0.12, 0.80), (0.13, 0.76), (0.19, 0.72), (0.235, 0.62), (0.25, 0.47), (0.235, 0.32), (0.19, 0.22), (0.13, 0.18), (0.12, 0.14), (0.05, 0.13), (0.05, 0.03), (0.09, 0.0), (0.001, 0.0)]); [l.quad([(0.5 + .012 * math.cos(a), .8, .5 + .012 * math.sin(a)), (0.5 + .012 * math.cos(a), 1, .5 + .012 * math.sin(a)), (0.5 + .012 * math.cos(a + 1.57), 1, .5 + .012 * math.sin(a + 1.57)), (0.5 + .012 * math.cos(a + 1.57), .8, .5 + .012 * math.sin(a + 1.57))], [(0, .02), (0, .04), (.1, .04), (.1, .02)]) for a in np.arange(4) * 1.5708]; l.save(folder, "paper_lantern")
    n = Obj(); n.lathe([(0.001, 1.0), (0.05, 0.98), (0.06, 0.92), (0.045, 0.88), (0.2, 0.83), (0.40, 0.75), (0.41, 0.71), (0.2, 0.71), (0.19, 0.70), (0.19, 0.50), (0.21, 0.49), (0.29, 0.45), (0.28, 0.40), (0.12, 0.36), (0.10, 0.22), (0.12, 0.13), (0.28, 0.10), (0.31, 0.0)], 24); n.save(folder, "stone_lantern")

def build(res):
    A, D = os.path.join(res, "assets/ssbleach"), os.path.join(res, "data/ssbleach")
    def put(base, path, obj):
        p = os.path.join(base, path); os.makedirs(os.path.dirname(p), exist_ok=True); json.dump(obj, open(p, "w", encoding="utf-8"), ensure_ascii=False, indent=2)
    B = lambda n: "ssbleach:block/" + n; textures(os.path.join(A, "textures/block/")); mesh = os.path.join(A, "models/block/town"); os.makedirs(mesh, exist_ok=True); roof(mesh)
    def cube(n, model, state=None): put(A, f"models/block/{n}.json", model); put(A, f"models/item/{n}.json", {"parent": B(n)}); put(A, f"blockstates/{n}.json", state or {"variants": {"": {"model": B(n)}}})
    for n in ("white_plaster", "dark_timber_planks", "court_paving", "shoji", "tatami", "court_turf"): cube(n, {"parent": "minecraft:block/cube_all", "textures": {"all": B(n)}})
    cube("tatami", {"parent": "minecraft:block/cube_bottom_top", "textures": {"top": B("tatami"), "bottom": B("tatami"), "side": B("tatami")}}, {"variants": {"": [{"model": B("tatami")}, {"model": B("tatami"), "y": 90}]}})
    cube("raked_gravel", {"parent": "minecraft:block/cube_all", "textures": {"all": B("raked_gravel")}}); cube("court_turf", {"parent": "minecraft:block/cube_all", "textures": {"all": B("court_turf")}}, {"variants": {"": [{"model": B("court_turf"), "y": k} for k in (0, 90, 180, 270)]}})
    for n in ("dark_timber", "blossom_log"): cube(n, {"parent": "minecraft:block/cube_column", "textures": {"end": B(n + "_top"), "side": B(n)}}, {"variants": {"axis=y": {"model": B(n)}, "axis=z": {"model": B(n), "x": 90}, "axis=x": {"model": B(n), "x": 90, "y": 90}}})
    cube("scroll_shelf", {"parent": "minecraft:block/orientable", "textures": {"front": B("scroll_shelf"), "side": B("dark_timber_planks"), "top": B("dark_timber_planks")}}, {"variants": {f"facing={f}": {"model": B("scroll_shelf"), **({"y": k * 90} if k else {})} for k, f in enumerate(("north", "east", "south", "west"))}})
    tx = {"texture": B("dark_timber")}; put(A, "models/block/dark_timber_fence_post.json", {"parent": "minecraft:block/fence_post", "textures": tx}); put(A, "models/block/dark_timber_fence_side.json", {"parent": "minecraft:block/fence_side", "textures": tx}); put(A, "models/item/dark_timber_fence.json", {"parent": "minecraft:block/fence_inventory", "textures": tx})
    put(A, "blockstates/dark_timber_fence.json", {"multipart": [{"apply": {"model": B("dark_timber_fence_post")}}] + [{"when": {f: "true"}, "apply": {"model": B("dark_timber_fence_side"), "uvlock": True, **({"y": k * 90} if k else {})}} for k, f in enumerate(("north", "east", "south", "west"))]})
    pv = {k: B("court_paving") for k in ("bottom", "top", "side")}
    st = json.load(open(os.path.join(A, "blockstates/pale_stone_stairs.json"))); put(A, "blockstates/court_paving_stairs.json", json.loads(json.dumps(st).replace("pale_stone", "court_paving")))
    for n, par in (("court_paving_stairs", "stairs"), ("court_paving_stairs_inner", "inner_stairs"), ("court_paving_stairs_outer", "outer_stairs"), ("court_paving_slab", "slab"), ("court_paving_slab_top", "slab_top")): put(A, f"models/block/{n}.json", {"parent": "minecraft:block/" + par, "textures": pv})
    for n in ("court_paving_stairs", "court_paving_slab"): put(A, f"models/item/{n}.json", {"parent": B(n)})
    put(A, "blockstates/court_paving_slab.json", {"variants": {"type=bottom": {"model": B("court_paving_slab")}, "type=top": {"model": B("court_paving_slab_top")}, "type=double": {"model": B("court_paving")}}})
    ob = lambda n, skin: {"parent": "minecraft:block/block", "loader": "forge:obj", "model": f"ssbleach:models/block/town/{n}.obj", "flip_v": False, "automatic_culling": False, "shade_quads": False, "ambientocclusion": False, "textures": {"skin": B(skin), "particle": B(skin)}}
    for n in ("straight", "outer", "inner"): put(A, f"models/block/town/roof_{n}.json", ob("roof_" + n, "roof_tiles"))
    v = {}
    for k, f in enumerate(("north", "east", "south", "west")):
        for half in ("bottom", "top"):
            for sh in ("straight", "inner_left", "inner_right", "outer_left", "outer_right"): y = (k + sh.endswith("right")) * 90 % 360; v[f"facing={f},half={half},shape={sh}"] = {"model": "ssbleach:block/town/roof_" + sh.split("_")[0], **({"y": y} if y else {})}
    put(A, "blockstates/roof_tiles.json", {"variants": v}); put(A, "models/item/roof_tiles.json", {"parent": "ssbleach:block/town/roof_straight"})
    put(A, "models/block/town/roof_ridge.json", ob("roof_ridge", "roof_tiles")); put(A, "blockstates/roof_ridge.json", {"variants": {"axis=x": {"model": "ssbleach:block/town/roof_ridge"}, "axis=z": {"model": "ssbleach:block/town/roof_ridge", "y": 90}}}); put(A, "models/item/roof_ridge.json", {"parent": "ssbleach:block/town/roof_ridge"})
    for n in ("paper_lantern", "stone_lantern"): put(A, f"models/block/town/{n}.json", ob(n, n)); put(A, f"blockstates/{n}.json", {"variants": {"": {"model": "ssbleach:block/town/" + n}}}); put(A, f"models/item/{n}.json", {"parent": "ssbleach:block/town/" + n})
    # Leaves: a cube with two crossed sheets through it, so the crown has no flat edges
    al = {f: {"texture": "#all", **({"cullface": f} if False else {})} for f in ("north", "south", "east", "west", "up", "down")}; cross = lambda ang: {"from": [-7, -4, 8], "to": [23, 20, 8], "shade": False, "rotation": {"origin": [8, 8, 8], "axis": "y", "angle": ang}, "faces": {"north": {"uv": [0, 0, 16, 16], "texture": "#all"}, "south": {"uv": [0, 0, 16, 16], "texture": "#all"}}}
    cube("blossom_leaves", {"parent": "minecraft:block/block", "render_type": "minecraft:cutout_mipped", "textures": {"all": B("blossom_leaves"), "particle": B("blossom_leaves")}, "elements": [{"from": [0, 0, 0], "to": [16, 16, 16], "shade": False, "faces": al}, cross(45), cross(-45)]}, {"variants": {"": [{"model": B("blossom_leaves"), "y": k} for k in (0, 90, 180, 270)]}})

    # ---- the land
    put(D, "dimension_type/seireitei.json", {"ultrawarm": False, "natural": True, "coordinate_scale": 1.0, "has_skylight": True, "has_ceiling": False, "ambient_light": 0.06, "piglin_safe": False, "bed_works": True, "respawn_anchor_works": False, "has_raids": False, "logical_height": 192, "min_y": 0, "height": 192, "infiniburn": "#minecraft:infiniburn_overworld", "effects": "minecraft:overworld", "monster_spawn_light_level": 0, "monster_spawn_block_light_limit": 0})
    put(D, "dimension/seireitei.json", {"type": "ssbleach:seireitei", "generator": {"type": "minecraft:noise", "settings": "ssbleach:seireitei", "biome_source": {"type": "minecraft:fixed", "biome": "ssbleach:seireitei"}}})
    f = lambda t, a, b: {"type": "minecraft:" + t, "argument1": a, "argument2": b}; noise = lambda n: {"type": "minecraft:noise", "noise": "ssbleach:" + n, "xz_scale": 1.0, "y_scale": 0.0}
    dens = f("add", {"type": "minecraft:y_clamped_gradient", "from_y": 0, "to_y": 192, "from_value": 64.0, "to_value": -128.0}, {"type": "minecraft:cache_2d", "argument": f("add", f("mul", 14.0, noise("rise")), f("mul", 7.0, noise("dunes")))})
    router = {k: 0.0 for k in ("barrier", "fluid_level_floodedness", "fluid_level_spread", "lava", "temperature", "vegetation", "continents", "erosion", "depth", "ridges", "vein_toggle", "vein_ridged", "vein_gap")}; block = lambda n: {"type": "minecraft:block", "result_state": {"Name": n}}; dep = lambda o: {"type": "minecraft:stone_depth", "offset": o, "surface_type": "floor", "add_surface_depth": False, "secondary_depth_range": 0}
    put(D, "worldgen/noise_settings/seireitei.json", {"sea_level": 0, "disable_mob_generation": True, "aquifers_enabled": False, "ore_veins_enabled": False, "legacy_random_source": False, "default_block": {"Name": "minecraft:stone"}, "default_fluid": {"Name": "minecraft:air"}, "noise": {"min_y": 0, "height": 192, "size_horizontal": 1, "size_vertical": 2}, "noise_router": {**router, "initial_density_without_jaggedness": dens, "final_density": dens}, "spawn_target": [],
        "surface_rule": {"type": "minecraft:sequence", "sequence": [{"type": "minecraft:condition", "if_true": {"type": "minecraft:vertical_gradient", "random_name": "minecraft:bedrock_floor", "true_at_and_below": {"above_bottom": 0}, "false_at_and_above": {"above_bottom": 5}}, "then_run": block("minecraft:bedrock")}, {"type": "minecraft:condition", "if_true": dep(0), "then_run": block("ssbleach:court_turf")}, {"type": "minecraft:condition", "if_true": dep(3), "then_run": block("minecraft:dirt")}]}})
    put(D, "worldgen/configured_feature/seireitei.json", {"type": "ssbleach:seireitei", "config": {}}); put(D, "worldgen/placed_feature/seireitei.json", {"feature": "ssbleach:seireitei", "placement": []})
    put(D, "worldgen/configured_feature/blossom_tree.json", {"type": "ssbleach:blossom_tree", "config": {}}); put(D, "worldgen/placed_feature/blossom_tree.json", {"feature": "ssbleach:blossom_tree", "placement": [{"type": "minecraft:count", "count": 2}, {"type": "minecraft:in_square"}, {"type": "minecraft:heightmap", "heightmap": "OCEAN_FLOOR"}, {"type": "minecraft:biome"}]})
    put(D, "worldgen/biome/seireitei.json", {"has_precipitation": True, "temperature": 0.7, "downfall": 0.4, "effects": {"sky_color": 0x8FB6E8, "fog_color": 0xD9DCE8, "water_color": 0x4C8FA8, "water_fog_color": 0x14323C, "particle": {"options": {"type": "minecraft:cherry_leaves"}, "probability": 0.0012}, "music": {"sound": "minecraft:music.overworld.cherry_grove", "min_delay": 6000, "max_delay": 18000, "replace_current_music": False}},
        "spawners": {k: [] for k in ("monster", "creature", "ambient", "axolotls", "underground_water_creature", "water_creature", "water_ambient", "misc")}, "spawn_costs": {}, "carvers": {}, "features": [["ssbleach:seireitei"], [], [], [], [], [], [], [], [], ["ssbleach:blossom_tree"]]})
    # ---- quests, lore, loot, recipes
    before = None
    for i, (n, _, _, _, rank, icon, obj, rew) in enumerate(QUESTS): put(D, f"quests/{n}.json", {"type": "story", "order": 9000 + i * 10, **({"requires": ["ssbleach:" + before]} if before else {}), "min_rank": rank, "icon": icon, "objectives": obj, "rewards": rew}); before = n
    for k, (title, by, w, pages) in LORE.items(): put(D, f"lore_books/{k}.json", {"title": title, "author": by, "areas": ["ssbleach:" + k.split("/")[0]], "weight": w, "pages": pages})
    au = json.load(open(os.path.join(D, "lore_people/unnamed.json"))); au["authors"] = sorted(set(au["authors"]) | {b for _, b, _, _ in LORE.values()}); put(D, "lore_people/unnamed.json", au)
    alive = [{"condition": "minecraft:survives_explosion"}]; one = lambda n: {"rolls": 1, "entries": [{"type": "minecraft:item", "name": "ssbleach:" + n}], "conditions": alive}
    plain = ["white_plaster", "dark_timber", "dark_timber_planks", "dark_timber_fence", "roof_tiles", "roof_ridge", "court_paving", "court_paving_stairs", "raked_gravel", "shoji", "tatami", "scroll_shelf", "paper_lantern", "stone_lantern", "court_turf", "blossom_leaves", "blossom_log"]
    for n in plain: put(D, f"loot_tables/blocks/{n}.json", {"type": "minecraft:block", "pools": [one(n)]})
    it = lambda n, w, a, b: {"type": "minecraft:item", "name": n, "weight": w, "functions": [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": a, "max": b}}]}
    put(D, "loot_tables/chests/archive.json", {"type": "minecraft:chest", "pools": [{"rolls": 5, "entries": [it("minecraft:paper", 10, 2, 6), it("minecraft:ink_sac", 6, 1, 3), it("ssbleach:reishi_dust", 8, 1, 4), it("ssbleach:mask_shard", 8, 1, 4), it("ssbleach:soul_candy", 5, 1, 2), it("minecraft:writable_book", 3, 1, 1)]}]})
    put(D, "loot_tables/blocks/court_paving_slab.json", json.loads(json.dumps(json.load(open(os.path.join(D, "loot_tables/blocks/pale_stone_slab.json")))).replace("pale_stone_slab", "court_paving_slab")))
    M = os.path.join(res, "data/minecraft/tags/blocks")
    def tag(p, *n): q = os.path.join(M, p + ".json"); old = json.load(open(q))["values"] if os.path.exists(q) else []; put(M, p + ".json", {"replace": False, "values": sorted(set(old) | {"ssbleach:" + k for k in n})})
    tag("mineable/pickaxe", "white_plaster", "roof_tiles", "roof_ridge", "court_paving", "court_paving_stairs", "court_paving_slab", "stone_lantern"); tag("mineable/axe", "dark_timber", "dark_timber_planks", "dark_timber_fence", "shoji", "scroll_shelf", "blossom_log"); tag("mineable/shovel", "raked_gravel", "court_turf"); tag("mineable/hoe", "blossom_leaves", "tatami"); tag("wooden_fences", "dark_timber_fence"); tag("stairs", "court_paving_stairs"); tag("slabs", "court_paving_slab"); tag("logs_that_burn", "blossom_log"); tag("dirt", "court_turf")
    R = lambda n, pat, key, k=1: put(D, f"recipes/{n}.json", {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": pat, "key": {a: {"item": b} for a, b in key.items()}, "result": {"item": "ssbleach:" + n, "count": k}})
    R("hell_butterfly", ["M M", "MSM"], {"M": "ssbleach:mask_shard", "S": "minecraft:string"}); P = {"P": "ssbleach:court_paving"}; R("court_paving_stairs", ["P  ", "PP ", "PPP"], P, 4); R("court_paving_slab", ["PPP"], P, 6); R("dark_timber_planks", ["T"], {"T": "ssbleach:dark_timber"}, 4); R("dark_timber_fence", ["TST", "TST"], {"T": "ssbleach:dark_timber_planks", "S": "minecraft:stick"}, 3)
