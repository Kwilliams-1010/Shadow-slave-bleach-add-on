"""Spells: their names, what's said, what they do, and how they're learned. Rules: magic/*.java. All of the words are original."""
import json, os
def entry(t, *lines): return {"title": t, "lines": list(lines)}
# id: (name, way, number, rank, essence, rest, shards, dust), what it does, the three lines
S = {
 "needle": (("White Needle", "breaking", 4, "Dormant", 14, 2.5, 0, 0), "A thread of light, straight ahead, through everything in its way.", ("A small light, and a straight one.", "It has somewhere to be.", "Do not stand between them.")),
 "lantern": (("Thrown Lantern", "breaking", 11, "Awakened", 26, 6, 8, 8), "A lantern that drifts towards whoever you're looking at, and bursts into flame when it gets there.", ("Somebody lit this for you.", "Somebody waited up.", "Go on, then. Go and be late.")),
 "string": (("Storm on a String", "breaking", 33, "Ascended", 38, 10, 14, 16), "Lightning that jumps from one enemy to the next, up to seven of them.", ("Count the beads. Count the seconds.", "One for the flash and one for the roar.", "The string was never yours to hold.")),
 "wind": (("Three Who Walk Away", "breaking", 57, "Transcendent", 46, 13, 20, 28), "Three whirlwinds set off in front of you, and take everybody they meet with them.", ("They left without closing the door.", "They took the roof, and the bells,", "and the names off all the stones.")),
 "moons": (("Second Moon, Falling", "breaking", 74, "Supreme", 64, 21, 28, 44), "A moon comes down where you're looking. Then the other one does.", ("Look up. There is one too many.", "I asked it which of them was real.", "It is coming down to tell me.")),
 "night": (("The Long Night", "breaking", 96, "Sacred", 95, 45, 40, 64), "The dark opens where you're looking, drags everybody into the middle, and shuts.", ("Put out the lamp. Put out the stars.", "Put out the hand you would hold up to see.", "Now. What is left in here with you?")),
 "stay": (("Stay", "binding", 1, "Dormant", 14, 6, 4, 4), "A ring closes round one enemy and holds it where it is. Great ones only slow down.", ("You were going to leave.", "I know. I would have, too.", "Stay.")),
 "knots": (("Nine Knots", "binding", 9, "Awakened", 26, 12, 8, 8), "Ties up to six enemies together. Whatever you do to one of them, the rest feel a third of.", ("One for the wrist, one for the word,", "seven for everybody you brought.", "Pull, and see who falls over.")),
 "wall": (("Paper Wall", "binding", 21, "Awakened", 24, 13, 8, 10), "Sheets of paper stand up in front of you. Nothing that's thrown or shot gets through, and nobody walks through either.", ("I have written NO on every page.", "It is good paper.", "They will have to read all of it.")),
 "chains": (("The Chain Remembers", "binding", 44, "Ascended", 30, 10, 14, 16), "A chain between you and an enemy, and it's short. It comes to you. If it's something great, you go to it.", ("There was a length of it left over.", "It remembers both ends.", "Come here, or I will.")),
 "pillars": (("Five Pillars of the Court", "binding", 62, "Transcendent", 48, 18, 20, 28), "Five pillars stand up in a ring where you're looking, and everybody inside is held there.", ("One stands for what was promised.", "Three stand for who was listening.", "The last one stands on you.")),
 "gate": (("The Shut Gate", "binding", 80, "Supreme", 60, 35, 28, 44), "Closes a ring around you. Enemies are pushed out, shots stop at the edge, and friends inside are hurt barely half as much.", ("The bar is down. The lamp is lit.", "Everybody I counted is in here.", "Knock as long as you like.")),
 "hands": (("Warm Hands", "mending", 2, "Dormant", 22, 12, 6, 6), "Heals a friend you're looking at, or you, if there isn't one.", ("Let me see. No, let me see it.", "It is not as bad as it looks.", "There. It never was.")),
 "morning": (("Borrowed Morning", "mending", 35, "Transcendent", 60, 30, 24, 32), "Heals you and every friend nearby, takes away whatever's wrong with them, and leaves them a little extra.", ("It is not ours. It is tomorrow's.", "I will give it back, I said.", "Get up. It is light out.")),
}
K = "spell.ssbleach."; T = "talk.ssbleach.archivist.spells."
TEXT = {"key.ssbleach.spell": "Say a spell (hold; scroll to choose)", "ability.ssbleach.spell": "Spells",
 K + "way.breaking": "Breaking, No. %s: %s", K + "way.binding": "Binding, No. %s: %s", K + "way.mending": "Mending, No. %s: %s",
 K + "none": "You don't know any spells yet. Ask Fumi, in the Seireitei's archive.", K + "rank": "You need to be %s to say that one.", K + "resting": "%s: %s more seconds", K + "nobody": "There's nobody there to say it to.", K + "silent": "...", K + "broken": "You've lost your place!",
 K + "learned": "You've learned a spell. %s", K + "better": "%s comes more easily now. Level %s of %s.", K + "heart": "You know %s by heart. You don't have to say it any more.", K + "line": "Level %s of %s. %s more to the next", K + "line.heart": "By heart",
 "talk.ssbleach.archivist.ask.spells": "Can you teach me a spell?",
 T + "shelf": "Shh. Yes. They're on the shelf behind me, the one with the rope across it. You say them, and they happen. If you only mutter, they only half happen. Which one?", T + "more": "And there are %s more behind those, for when you're stronger. No, I'm not telling you what they do.",
 T + "later": "You've had everything I dare hand you. Come back when you've gone up a rank. I'll dust the others.", T + "all": "That's the whole shelf. You've got all of it. I've never had anybody finish the shelf before. I don't quite know what to do with the rope.",
 T + "facts": "It takes %s essence, and it rests for %s seconds.", T + "free": "The first one's free. It always is.", T + "price": "Fumi wants %s Mask Shards and %s Reishi Dust for the copying.",
 T + "poor": "I'm sorry. The ink's made of dust and the paper's sized with mask, and I can't do it without. Come back when you've got enough.", T + "first": "There. Now, hold down the key, say the words, and let go when you've finished. Not in here! Outside. Point it at something you don't like.", T + "taught": "That's yours now. Say it often. They get used to you.",
 T + "ask.learn": "Teach me that one.", T + "ask.shelf": "Let me see the others.", T + "ask.back": "Something else."}
for k, ((n, *_), d, say) in S.items(): TEXT[K + k] = n; TEXT[K + k + ".desc"] = d; TEXT.update({K + f"{k}.say.{i}": s for i, s in enumerate(say)})
F = lambda f, t: {"type": "flag", "tag": "ssbleach", "flag": f, "text": t}
QUESTS = [("say_it_properly", "Say It Properly", "Fumi keeps a shelf in the archive with a rope across it. Ask her to teach you what's on it. The first one's free.", "It was only a small light. It went straight through the fence, though, and the fence behind that.", "sleeper", "minecraft:enchanted_book", [F("spell", "Learn a spell from Fumi")], {"items": [{"item": "ssbleach:reishi_dust", "count": 8}]}, "around_town", 9047),
 ("by_heart", "By Heart", "Say the same spell often enough, and one day you'll find that you don't have to.", "You only thought it. The birds went up all the same.", "awakened", "minecraft:enchanted_book", [F("by_heart", "Know a spell by heart")], {"coins": 200, "items": [{"item": "ssbleach:grain_of_zero", "count": 1}]}, "say_it_properly", 9048)]
for n, t, d, done, *_ in QUESTS: TEXT.update({f"quest.ssbleach.{n}.title": t, f"quest.ssbleach.{n}.desc": d, f"quest.ssbleach.{n}.done": done})
sec = lambda r: f"{r:g} seconds"
def ways(w): return [f"- **No. {n[2]}, {n[0]}** ({n[3]}; {n[4]} essence, {sec(n[5])}): {d}" for n, d, _ in S.values() if n[1] == w]
CHAPTER = {"id": "ssbleach_spells", "title": "Spells", "icon": "minecraft:enchanted_book", "entries": [
  entry("How to Say One", "**Hold Left Alt.** The words appear, one after another. **Let go** and it happens.", "", "- Let go early and it only half works. Say all of it and it works in full.", "- **Scroll** while you're holding it to choose another spell.", "- You're slower while you're speaking, and a hard blow makes you lose your place.", "- They work with any race, Aspect or weapon, even an empty hand.", "", "You can change the key in Controls."),
  entry("Learning Them", "Ask **Fumi**, in the Seireitei's archive. The first one's free. The others cost Mask Shards and Reishi Dust, and each needs a rank.", "", "**They get better as you use them.** After 8, 25, 60 and 120 times they're quicker to say, cheaper, and stronger. At the last level you know it **by heart**: it works in full without being said at all. Muttering doesn't count.", "", "**/ssbleach spells** shows how well you know each one."),
  entry("Breaking", "For things that ought to stop.", "", *ways("breaking")), entry("Binding", "For things that ought to stay.", "", *ways("binding")), entry("Mending", "For people who ought to be all right.", "", *ways("mending")),
 ]}
def build(res):
    D = os.path.join(res, "data/ssbleach/quests")
    for n, _, _, _, rank, icon, obj, rew, need, order in QUESTS: json.dump({"type": "story", "order": order, "requires": ["ssbleach:" + need], "min_rank": rank, "icon": icon, "objectives": obj, "rewards": rew}, open(os.path.join(D, n + ".json"), "w", encoding="utf-8"), ensure_ascii=False, indent=2)
