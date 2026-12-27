"""The road through the story: which door wants what, and what each chapter opens for the blade. Ladder.java holds the rules."""
from world import entry
ROAD = [ # deed, where, rank asked at its door, what it gives
 ("Defeat Grand Fisher", "Hueco Mundo", "Awakened", "blade tier 2 and its element art"),
 ("Defeat Shirotsuno", "the Forest of Menos", "Ascended", "blade tier 3 and its weapon art"),
 ("Defeat Kazoe", "the Court of Zero", "Transcendent", "blade tier 4 and Bankai"),
 ("Defeat Meridian", "the Long Watch", "Supreme", "blade tier 5 and its last act"),
 ("Defeat Omoshi", "the Plummet", "Supreme", "blade tier 6"),
 ("Pass the five trials and go through the great door", "the Falling Palace", "Sacred", "blade tier 7"),
 ("Answer the voice behind the great door", "the Falling Palace", "Sacred", "blade tier 8"),
]
TEXT = {
 "item.ssbleach.hell_butterfly.rank": "It flies through you as if you weren't there. You need a soul core first: survive the First Nightmare.",
 "item.ssbleach.garganta_key.captain": "It won't turn. Captain Amane in the Seireitei should know who's going out there first.",
 "item.ssbleach.garganta_key.report": "The sand won't give way. Captain Amane is still waiting to hear about Grand Fisher.",
 "talk.ssbleach.gatekeeper.run.zero": "Somebody's still counting down there, and the stitches keep time with it. Deal with Kazoe, and then we'll see how fast you are.",
 "talk.ssbleach.gatekeeper.run.rank": "It would have you sewn up before your second step. Come back when you're Transcendent.",
 "story.ssbleach.shut": "You're not ready for this place: %s", "story.ssbleach.head": "Your road: %1$s of %2$s chapters done. Each one also makes all your powers hit harder.",
 "story.ssbleach.line.done": "%1$s. %2$s. Done.", "story.ssbleach.line.now": "%1$s. %2$s, in %3$s. Gives: %4$s.", "story.ssbleach.line.later": "%1$s. %2$s, in %3$s. Gives: %4$s.",
 "story.ssbleach.set": "%1$s now counts as having finished %2$s of %3$s chapters.",
 "zanpakuto.ssbleach.story": "Your blade isn't ready to show you that. First: %s.", "zanpakuto.ssbleach.after": ". First: %s", "zanpakuto.ssbleach.tier": "To reach its next tier: %s",
 "zanpakuto.ssbleach.held": "Your blade won't go any further yet, and your soul shards are back in your bag. First: %s.",
}
for i, (deed, where, rank, gives) in enumerate(ROAD, 1): TEXT[f"story.ssbleach.deed.{i}"] = deed; TEXT[f"story.ssbleach.where.{i}"] = where; TEXT[f"story.ssbleach.gives.{i}"] = gives
CHAPTER = {"id": "ssbleach_road", "title": "The Road", "icon": "ssbleach:garganta_key", "entries": [
  entry("One Road", "Every area is locked until you have the **rank** for it and have finished the **chapter before it**. There's no way round: if something else drops you into a locked area, you're sent straight home.", "", "Finishing a chapter opens the next area, lets your zanpakutō grow another tier, and makes all your powers hit harder.", "", "Type **/ssbleach story** to see how far you are and what comes next."),
  entry("The Doors", "What each area asks for before it lets you in.", "", "- **The Seireitei:** Dormant", "- **Hueco Mundo:** Awakened, and you've met Captain Amane", "- **The Forest of Menos:** Ascended, and you've beaten Grand Fisher and told the Captain", "- **The Court of Zero:** Transcendent, and you've beaten Shirotsuno", "- **The Seam:** Transcendent, and you've beaten Kazoe", "- **The Long Watch:** Supreme, and you've finished the Seam", "- **The Plummet:** Supreme, and you've beaten Meridian", "- **The Falling Palace:** Sacred, and you've beaten Omoshi", "", "If you've already been somewhere, its story lock stays open for you. You still need the rank."),
  entry("What Each Chapter Gives", "Your blade starts at tier 1 with its Shikai. You need the rank for each power as well.", "", *[f"{i}. **{d}** ({w}): {g}" for i, (d, w, r, g) in enumerate(ROAD, 1)], "", "**Power:** everything you do with this add-on's Aspects, races and your zanpakutō starts at 120% and gains 10% with each chapter, up to 190%.", "", "**Bosses** get tougher and hit harder along the road as well, and every extra player nearby makes them a third tougher again. Their weak spots are worth as much as ever, so go for those.", "", "Tiers come from reforging at level 5 in your Soul Sea. If you try to reforge past where you are in the story, the blade goes back and so do your soul shards."),
]}
