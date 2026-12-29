"""Bankai clashes: what's said, and the page about them."""
C = "clash.ssbleach."
TEXT = {C+"title": "Bankai Clash", C+"title.won": "The sky is yours", C+"title.lost": "Shattered", C+"title.even": "Neither", C+"power": "%s",
 C+"bar": "%1$s against %2$s", C+"begins": "Bankai clash! %1$s's %2$s against %3$s's %4$s.", C+"won": "%1$s goes through %2$s. %3$s takes the sky.",
 C+"even": "Neither of them gives. Both Bankai shatter.", C+"left": "%1$s has left the clash. %2$s wins it.", C+"count": "Clashes won: %s",
 C+"meridian": "The Long Watch", C+"on": "Your Bankai will clash with others again.", C+"off": "Your Bankai won't clash with anybody. /ssbleach clashes on brings it back."}
TEXT.update({"quality.ssbleach.auto": "automatic", "quality.ssbleach.low": "low", "quality.ssbleach.medium": "medium", "quality.ssbleach.high": "high", "quality.ssbleach.is": "Bleach graphics: %1$s (drawing at %2$s now). /bleachgraphics low, medium, high or auto changes it.",
 "quality.ssbleach.set": "Bleach graphics: %s.", "quality.ssbleach.lowered": "The game was struggling, so Bleach graphics are at %s now. /bleachgraphics high puts them back."})
def entry(t, *l): return {"title": t, "lines": list(l)}
ENTRY = entry("Bankai Clashes", "When two players in **Bankai** come within 12 blocks of each other, the two worlds push against each other, and the stronger one goes through. There's nothing to press.", "",
 "**What counts:** your rank, how far you are in the story, your blade's level and rarity or your Aspect's rank, a true Bankai, and how much **health** and **essence** you have left. Hurt people lose clashes.", "",
 "- **Lose:** your Bankai shatters and has to rest, and you lose 45% of your full health.", "- **Win:** yours stays open.", "- **Even** (within 3%): both shatter, and each loses 15%.", "",
 "Nothing else can hurt you while it lasts. Leaving counts as losing. Teammates and people in your squad don't clash with you unless you've hit each other. **/ssbleach clashes off** keeps you out of all of them.", "",
 "**Captain Meridian** of the Long Watch does it too, once she's past half her health. Win, and she's dazzled.")

SMOOTH = entry("If It Runs Slowly", "**/bleachgraphics** sets how much of this add-on's scenery is drawn. It only changes your own screen, and nothing about the fight.", "", "- **auto:** starts high, and goes down by itself if your computer can't keep up during a Bankai. This is how it comes.", "- **high:** everything", "- **medium:** half-size pictures, fewer sparks, a smaller piece of ground", "- **low:** quarter-size pictures, a quarter of the sparks, and nothing far away. For old computers and laptops.", "", "**/bankaiworld off** leaves out the sky and the ground altogether, and **/ssbleach scenes off** the camera. Together with **low**, a Bankai is hardly any work at all.")
