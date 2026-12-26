"""Byakuya and Hitsugaya: their text, guide pages and particle files."""
import json, os
from world import entry
TEXT = {
 "quest.shadowslave.dimension.ssbleach.hueco_mundo": "Hueco Mundo", "quest.shadowslave.dimension.ssbleach.seireitei": "the Seireitei",
 "item.ssbleach.senbonzakura": "Senbonzakura", "memory.ssbleach.senbonzakura": "Senbonzakura", "memory.ssbleach.senbonzakura.desc": "A slim, pale blade that would rather be petals. In Byakuya's hands, Scatter is wider and cuts 30% harder.",
 "item.ssbleach.hyorinmaru": "Hyōrinmaru", "memory.ssbleach.hyorinmaru": "Hyōrinmaru", "memory.ssbleach.hyorinmaru.desc": "Cold to hold, even through the wrap. In Hitsugaya's hands, whatever freezes stays frozen half again as long.",
 "effect.ssbleach.frozen": "Frozen",
 "aspect.ssbleach.byakuya": "Byakuya", "aspect.ssbleach.byakuya.desc": "A sword that falls apart into a thousand petals, each one a blade. They go where you look. You hardly have to move.",
 "aspect.ssbleach.byakuya.flaw": "No Room for Petals", "aspect.ssbleach.byakuya.flaw.desc": "If an enemy is within 3 blocks while you use Scatter, the petals cut you too: half a heart every half second. They never take your last heart. Your Bankai lifts this.",
 "flaw.ssbleach.byakuya": "No Room for Petals: Scatter cuts you too when an enemy is close.", "aspect.ssbleach.byakuya.cut": "They're too close. The petals are cutting you.",
 "ability.ssbleach.scatter": "Scatter", "ability.ssbleach.scatter.desc": "Your blade comes apart. For up to 5 seconds a swarm of petals flies where you look, as far as 24 blocks, and cuts everything it covers. Whoever is in the middle of it is cut hardest. Press again to call it back.",
 "ability.ssbleach.petal_guard": "Petal Guard", "ability.ssbleach.petal_guard.desc": "For 6 seconds petals circle in front of you and stop every blow from that side, until they've taken all they can.",
 "ability.ssbleach.sokatsui": "Sōkatsui", "ability.ssbleach.sokatsui.desc": "Press to gather, press again to let go: a blast of blue fire that bursts on the first thing it meets and sets it alight.",
 "ability.ssbleach.senkei": "Senkei", "ability.ssbleach.senkei.desc": "Look at one enemy and shut it inside a ring of swords for 8 seconds. It can't leave, and the swords go through it one after another.", "ability.ssbleach.senkei.nobody": "Look at the one you want to trap.",
 "transformation.ssbleach.senbonzakura_kageyoshi": "Senbonzakura Kageyoshi", "transformation.ssbleach.senbonzakura_kageyoshi.desc": "Rows of great swords rise and break into a storm of petals that circles you and cuts whatever comes near.",
 "aspect.ssbleach.hitsugaya": "Hitsugaya", "aspect.ssbleach.hitsugaya.desc": "Ice answers you. It flies as a dragon, stands as a wall and spreads under your enemies' feet, and what it touches stops moving.",
 "aspect.ssbleach.hitsugaya.flaw": "Thaw", "aspect.ssbleach.hitsugaya.flaw.desc": "In deserts, other hot places and the Nether, your ice does 40% less damage and lasts half as long.",
 "flaw.ssbleach.hitsugaya": "Thaw: heat weakens your ice.", "aspect.ssbleach.hitsugaya.hot": "It's too hot here. Your ice is weaker.",
 "ability.ssbleach.ice_dragon": "Ice Dragon", "ability.ssbleach.ice_dragon.desc": "Press to gather, press again to let it go. A dragon of ice flies up to 34 blocks, bending toward where you look, and freezes everything it passes through.",
 "ability.ssbleach.ice_wall": "Ice Wall", "ability.ssbleach.ice_wall.desc": "Raise a curved wall of ice in front of you for 10 seconds. Nothing walks or shoots through it until it breaks.", "ability.ssbleach.ice_wall.no_ground": "There's no ground here for the ice to hold.",
 "ability.ssbleach.frozen_ground": "Frozen Ground", "ability.ssbleach.frozen_ground.desc": "Frost spreads 7 blocks around you and stays for 10 seconds. Enemies on it can barely move, and the cold keeps hurting them.",
 "ability.ssbleach.hyoten_hyakkaso": "Hyōten Hyakkasō", "ability.ssbleach.hyoten_hyakkaso.desc": "Snow falls around you for 8 seconds. An enemy touched by it three times is frozen inside a flower of ice.", "ability.ssbleach.hyoten_hyakkaso.on": "It starts to snow.",
 "transformation.ssbleach.daiguren_hyorinmaru": "Daiguren Hyōrinmaru", "transformation.ssbleach.daiguren_hyorinmaru.desc": "Wings of ice. You jump high, glide down, hit harder and freeze what your sword touches, until the wings run out.",
 "item.ssbleach.asauchi.path.ichigo": "Fast, with heavy slashes from far away. The Hollow inside can take over when you're badly hurt.", "item.ssbleach.asauchi.path.byakuya": "Petals that cut wherever you look. Keep enemies at a distance, or they cut you too.", "item.ssbleach.asauchi.path.hitsugaya": "Ice that freezes, blocks and slows. Weaker in the heat and the Nether.",
}
BLADES = [
  entry("Byakuya", "A rare Aspect: he fights from a distance and hardly moves.", "", "1. **Scatter** (Dormant): petals fly where you look for up to 5 seconds. Press again to stop.", "2. **Flash Step** (Awakened): dash where you look.", "3. **Petal Guard** (Ascended): stops blows from the front for 6 seconds.", "4. **Sōkatsui** (Transcendent): charge, then release a blast of blue fire.", "5. **Senkei** (Supreme): traps the enemy you're looking at in a ring of swords."),
  entry("Byakuya: No Room for Petals", "His flaw. If an enemy is within 3 blocks while you use Scatter, the petals cut you as well.", "", "Flash Step away first, or use Petal Guard until there's room. In Bankai the petals leave you alone."),
  entry("Hitsugaya", "A rare Aspect: he decides who gets to move.", "", "1. **Ice Dragon** (Dormant): charge, then release a dragon you can steer with your eyes. It freezes what it hits.", "2. **Flash Step** (Awakened): dash where you look.", "3. **Ice Wall** (Ascended): a wall that stops enemies and arrows for 10 seconds.", "4. **Frozen Ground** (Transcendent): slows and hurts everything around you.", "5. **Hyōten Hyakkasō** (Supreme): snow that freezes whatever it touches three times.", "", "**Bosses can't be frozen solid.** They slow down instead."),
  entry("Hitsugaya: Thaw", "His flaw. In deserts, other hot places and the Nether, his ice does 40% less damage and lasts half as long.", "", "Hueco Mundo's White Desert is cold. It only looks hot."),
  entry("Senbonzakura and Hyōrinmaru", "Memories that come with the Asauchi, and sometimes drop from Winged Hollows and Grand Fisher.", "", "- **Senbonzakura**, held by Byakuya: Scatter is wider and cuts 30% harder.", "- **Hyōrinmaru**, held by Hitsugaya: whatever freezes stays frozen half again as long.", "", "Anyone else can use them as good swords."),
]
BANKAI = [
  entry("Senbonzakura Kageyoshi", "Byakuya's transformation, from Transcendent.", "", "- A storm of petals circles you and cuts everything within 6 blocks", "- Scatter is wider and hits 40% harder, and no longer cuts you", "- 15% faster, 4 more attack damage and 6 more armor", "", "It costs 45 essence to start and 4 a second to hold, and lasts up to a minute."),
  entry("Daiguren Hyōrinmaru", "Hitsugaya's transformation, from Transcendent.", "", "- Wings of ice: jump high and glide down. Sneak to drop faster.", "- Your ice hits 35% harder, and Ice Wall and Frozen Ground are bigger", "- A full swing of your sword freezes for a moment", "- 20% faster, 5 more attack damage and 4 more armor", "", "The wings grow clearer as they run out, after 45 seconds at most. It costs 45 essence to start and 3.5 a second."),
]
def build(res):
    p = os.path.join(res, "assets/ssbleach/particles"); os.makedirs(p, exist_ok=True)
    for n in ("glow", "petal", "flake"): json.dump({"textures": ["ssbleach:" + n]}, open(os.path.join(p, n + ".json"), "w"))
