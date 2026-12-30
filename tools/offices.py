"""The add-on's own Aspects, and the zanpakutō as a Memory: their text and guide pages. All original."""
import os
from world import entry
RANKS = ["Dormant", "Awakened", "Ascended", "Transcendent", "Supreme"]
# id: name, rank, desc, flaw, flaw text, short flaw, path, [(ability, name, text)] * 5, (bankai, name, text, [guide lines])
# Seven of these had other names until 2.11.0 (Lamplighter, Gravekeeper, Kite Runner, Bell Ringer, Thornwright, Weighmaster, Wordless), and they keep those ids, so that nobody who has one loses it.
ASPECTS = {
 "lamplighter": ("Starcaller", "Dormant", "You know every star by name. Say one, and it comes down.",
  "No Sky Above", "With a roof over your head, you deal 15% less damage. Your Bankai lifts this.", "you deal less damage under a roof.", "Stars that fall where you look, burn where they land, and carry you from one to the next. Weaker under a roof.",
  [("set_a_lamp", "Call One Down", "A star falls where you look. It hits as it lands, then burns enemies beside it for 7 seconds."),
   ("follow_the_light", "Chase the Star", "Takes you to one of your own fallen stars, up to 40 blocks away. It picks the one you look at, and gives you back a heart."),
   ("warm_circle", "A Star's Warmth", "A small star lands beside you and stays warm for 7 seconds. It heals you and other players near it, and slows enemies."),
   ("spilled_oil", "Burning Tail", "A star skims the ground in front of you, as far as 9 blocks. What it passes over stays alight."),
   ("every_lamp_lit", "Meteor Shower", "Stars fall around you in four rings, and then the biggest one comes down.")],
  ("lane_of_a_thousand_lamps", "Night of Falling Stars", "They don't wait to be called any more.", ["A star falls on somebody near you every 2 seconds", "Every star on the ground throws fire at enemies near it", "20% faster, 3 more attack damage and 6 more armor"])),
 "gravekeeper": ("Plaguekeeper", "Dormant", "Whatever you've got, they're about to catch it.",
  "It Has You Too", "You're always 10% slower. In return you take 12% less damage.", "you're a little slower than everyone else.", "Slow and very hard to kill. Rots everyone near it, and what they catch goes on hurting.",
  [("spadeful", "Black Breath", "You breathe out in front of you. It hurts, blinds and slows, and whoever breathes it in is sick for 4 seconds. Everything you do spreads it."),
   ("dig_in", "Come Apart", "You come apart into flies for nearly 2 seconds, and hardly anything can hurt you. Then you're back, and that hurts everybody close by."),
   ("open_plot", "Sickbed", "The ground rots where you look, and holds everyone on it for 3 seconds."),
   ("a_row_of_stones", "Outbreak", "Boils burst under the 6 nearest enemies you can see, one after another."),
   ("full_yard", "Black Death", "It breaks out all around you. Everybody is held, and then everybody is hit. You heal for each of them.")],
  ("the_yard_remembers", "No Survivors", "Nothing moves you, and nobody near you is well.", ["It breaks out under an enemy every second and a half", "Whoever you defeat bursts, gives it to the others, and heals you 2 hearts", "12 more armor, 4 more attack damage, and nothing knocks you back"])),
 "kite_runner": ("Headtaker", "Awakened", "Gravity does the work. All you do is let go of the rope.",
  "Your Neck Is Out Too", "Enemies deal 15% more damage to you. Falling never hurts you at all.", "enemies hurt you more, but falls don't.", "Fast, high up and merciless: falling blades, more damage from the air, and more still to whoever's nearly dead.",
  [("razor_line", "Clean Cut", "One wide cut that flies out in front of you, very fast. All your hits do 20% more to enemies with less than a fifth of their health."),
   ("catch_the_wind", "Up the Rope", "The blade goes down and you go up, and then you're let down gently. You deal 20% more damage while you're off the ground."),
   ("reel_in", "Next in Line", "Chains the enemy you look at, up to 22 blocks away, and drags it to you, under the blade."),
   ("tailspin", "Swinging Blade", "A great blade goes out spinning and comes back, and cuts the whole way."),
   ("high_wind", "Off With Their Heads", "Everyone within 13 blocks is hauled up on a rope. Then every blade in the place comes down.")],
  ("a_hundred_strings", "A Hundred Hanging Blades", "They're all up there, and none of the ropes are new.", ["Blades drop on enemies within 11 blocks, over and over", "You jump far higher", "35% faster, 25% faster swings and 3 more attack damage"])),
 "bell_ringer": ("Banshee", "Awakened", "Everybody hears you. It's the last thing most of them hear.",
  "Everybody Hears", "Each time you use an ability, every enemy within 28 blocks that wasn't after anyone comes after you.", "using an ability calls every enemy nearby.", "Screams that hit everything around you, and one that answers a blow. Everybody nearby will hear you.",
  [("toll", "Shriek", "One scream. It hits everyone within 6 blocks and throws them back. Every 5th blow of your sword screams too."),
   ("echo", "Left Crying", "Leaves a face where you look. It screams by itself, five times."),
   ("hush", "Lose Your Voice", "Takes the breath out of everyone in front of you: they're weaker, slower, and lose track of who they were after."),
   ("answer", "Scream Back", "Listen for two and a half seconds. The next blow does 80% less to you, and what comes back hits everyone around."),
   ("last_bell", "Death Wail", "The biggest of them opens her mouth where you look, and doesn't close it for a while.")],
  ("one_note_forever", "The Scream That Never Stopped", "Every 2 seconds, and never quite silence in between.", ["A scream every 2 seconds, each louder and wider than the last", "8 more armor and 5 more attack damage", "10% faster"])),
 "thornwright": ("Bloodspinner", "Ascended", "The silk isn't red. It's what goes through it.",
  "Nothing Is Free", "Your abilities cost health as well as essence. They never take the last of it.", "your abilities cost health too.", "A spider. Hits hard and pays for it in blood, then drinks it back. Strongest when badly hurt.",
  [("prick", "One Bite", "Legs close on the enemy you look at. It costs a little under a heart."),
   ("through_the_hedge", "Skitter", "Dash 11 blocks and leave web the whole way, and it cuts. It costs half a heart."),
   ("bloodroot", "Red Web", "A web holds everyone where you look, and drinks from them for you. It costs a heart."),
   ("red_harvest", "All Eight Legs", "They come up in front of you, all of them. The less health you have left, the harder they hit. It costs a heart."),
   ("garden_of_debts", "Feeding Time", "It takes a quarter of your health, then spreads outward in five waves and pays you back.")],
  ("the_house_that_grew", "Nest of Blood", "You're in the middle of the web, wherever you stand.", ["Legs and webs come up around you and hurt everyone within 6 blocks", "Your sword heals you for a quarter of what it deals", "Whoever strikes you is bitten for it", "6 more attack damage, 5 more armor and 15% faster"])),
 "wirewalker": ("Wirewalker", "Ascended", "You string lightning from one person to the next, the way others string lamps.",
  "Don't Get Wet", "In water or rain, you take 25% more damage.", "you take more damage in water and rain.", "Lightning that jumps between enemies, and a wire to ride. Stay out of the rain.",
  [("live_wire", "Live Wire", "Lightning from you to an enemy, and on to 3 more, a little weaker each time."),
   ("ride_the_wire", "Ride the Wire", "You're beside the enemy you look at, up to 22 blocks away, before the light has gone."),
   ("static_net", "Static Net", "A net of wires where you look, for 5 seconds. Everyone in it is hurt and can hardly walk."),
   ("grounding", "Grounding", "For 4 seconds you take half the damage. Then what you soaked up goes back out."),
   ("the_whole_grid", "The Whole Grid", "Lightning all around you for 4 seconds, wherever you go.")],
  ("city_without_a_switch", "City Without a Switch", "Every wire is live, and you're standing in the middle of them.", ["Lightning leaves you every second and jumps between enemies", "A blow of your sword jumps to 3 others", "30% faster, 30% faster swings and 3 more attack damage"])),
 "tidewright": ("Tidewright", "Supreme", "The moon does the pulling. You tell it when.",
  "Day Work", "By day, under the open sky, you deal 20% less damage. At night you deal 15% more. In worlds where the time never changes, neither happens.", "you're weaker by day and stronger at night.", "Pulls them in, throws them out, and brings the moon down. Best at night.",
  [("tide", "Tide", "The tide comes in: everyone within 10 blocks is pulled to you. Use it again and it goes out, much harder."),
   ("moonstep", "Moonstep", "Dash 13 blocks. The moon you leave behind bursts."),
   ("two_crescents", "Two Crescents", "Two crescents go round you for 6 seconds and cut whatever they reach."),
   ("drowned_light", "Drowned Light", "Moonlight falls where you look for 4 seconds. It hurts and slows enemies, and heals you if you stand in it."),
   ("moonfall", "Moonfall", "The moon comes down where you look, and everyone near is dragged under it first.")],
  ("the_second_moon", "The Second Moon", "A moon of your own. In, and out, and in.", ["Every 2 seconds the tide comes in, or goes out", "You jump higher and fall slowly", "Day and night stop mattering", "25% faster, 6 more attack damage and 6 more armor"])),
 "weighmaster": ("Singularity", "Sacred", "Everything falls towards something. From now on, that's you.",
  "Nothing Left to Pull", "Enemies with less than a quarter of their health take 25% less damage from you. Your Bankai lifts this.", "you deal less damage to enemies who are nearly gone.", "A black hole. The bigger they are, the harder it crushes. Slow to finish what's nearly dead.",
  [("weigh", "Crush", "A black hole opens inside the enemy you look at. It hits harder the more health they have left."),
   ("put_it_down", "Hard Landing", "Dash 9 blocks and land ten times as heavy."),
   ("even_hands", "Shared Orbit", "Ties you to the enemy you look at for 7 seconds. You take half of what hits you, and it takes the rest."),
   ("take_the_measure", "Nothing Escapes", "Drags in everyone within 11 blocks. Those with more health than you are hit much harder. The others are held."),
   ("the_last_weight", "Black Sun", "It opens over whoever has the most health left, pulls everybody in, and shuts. Everyone else gets about half.")],
  ("court_of_even_hands", "Event Horizon", "Whoever has the most left falls in first.", ["Every second, the enemy with the most health is crushed and slowed", "You take 20% less damage", "10 more armor and 7 more attack damage, and you're hard to push"])),
 "wordless": ("Void Eater", "Divine", "It was here before anything else was, and it has never once been full.",
  "Hard to Fill", "Your essence comes back 35% slower.", "your essence comes back slower.", "Eats whatever protects them, then uses it: all eight elements. Your essence comes back slowly.",
  [("strike_out", "Take a Bite", "It bites clean through whatever's in front of you. Whatever was helping the ones it hits stops helping."),
   ("between_the_lines", "Swallow the Distance", "Dash 16 blocks, straight through people. Each of them is bitten once."),
   ("the_margin", "Nothing but Teeth", "Mouths open in a ring around you for 6 seconds. Arrows are swallowed, enemies inside are slowed and hurt, and you take less damage."),
   ("borrowed_names", "What It Ate", "All eight elements come back up, one after another, on whoever is nearest."),
   ("full_stop", "Swallow Whole", "A mouth opens under everyone within 15 blocks. Then it shuts.")],
  ("a_page_with_nothing_on_it", "It Eats the Sky", "It starts at the top and works down.", ["Every second or so it bites somebody, and hits them with an element it ate", "30% faster, 20% faster swings, 7 more attack damage and 8 more armor"])),
 "impaler": ("Impaler", "Dormant", "Iron comes up under people. That's all it is, and it's enough.",
  "It Only Reaches So Far", "Enemies who are up in the air take 25% less damage from you. Your Bankai lifts this.", "you deal less damage to enemies in the air.", "Iron spikes, wherever somebody happens to be standing. Weaker against whatever flies.",
  [("skewer", "Skewer", "A cluster of spikes comes up where you look, and throws whoever was there into the air."),
   ("up_on_a_spike", "Up on a Spike", "One comes up under you and throws you forward. Where you land, a whole ring of them comes up."),
   ("iron_fence", "Iron Fence", "A ring of spikes around you for 5 seconds. It hurts and pushes back whoever comes near, and you take less damage inside."),
   ("row_after_row", "Row After Row", "Three rows of spikes run out in front of you for 16 blocks."),
   ("forest_of_stakes", "Forest of Stakes", "Five rings of spikes, and then one more each, for everybody.")],
  ("field_of_iron", "Field of Iron", "There isn't a safe place to put a foot.", ["Every second, spikes come up under the 2 nearest enemies", "9 more armor and 4 more attack damage", "You're hard to push"])),
 "swordstorm": ("Swordstorm", "Awakened", "It was only ever a question of having enough swords.",
  "Not One Shield", "Arrows and everything else that's shot at you hurt 40% more.", "arrows and other shots hurt you more.", "Flying swords, and a lot of them. They find people behind walls. Keep away from archers.",
  [("first_volley", "First Volley", "Three swords come out of the air beside you and into whoever's in front of you."),
   ("ride_the_blade", "Ride the Blade", "Dash 14 blocks. Swords come down the whole way behind you."),
   ("circling_steel", "Circling Steel", "Five swords go round you for 6 seconds and cut whoever comes close."),
   ("nowhere_to_hide", "Nowhere to Hide", "Swords rain on up to 6 enemies within 18 blocks. Walls don't matter."),
   ("ten_thousand_swords", "Ten Thousand Swords", "It rains swords all around you, and then the big ones come down.")],
  ("sky_full_of_swords", "A Sky Full of Swords", "They come down by themselves now.", ["Two swords a second fall on enemies near you", "30% faster swings, 20% faster and 4 more attack damage"])),
 "hydra": ("Hydra", "Ascended", "Cut one off, and see what happens.",
  "Burn the Stumps", "Fire hurts you 50% more.", "fire hurts you more.", "Acid, fangs and too many heads. The more they hit it, the more it bites. Keep away from fire.",
  [("spit", "Spit", "Acid where you look. It goes on burning whoever stands in it for 4 seconds."),
   ("shed_skin", "Shed Skin", "Dash 12 blocks out of your own skin, and leave everything bad you had behind in it. Then the skin bursts."),
   ("two_grow_back", "Two Grow Back", "For 8 seconds you take 20% less damage, and everybody who hits you is bitten by a new head and heals you."),
   ("every_head_bites", "Every Head Bites", "Eight bites, shared out between the 4 nearest enemies."),
   ("nine_heads", "Nine Heads", "All nine come up around you and bite, and then they drown the place in acid.")],
  ("swamp_that_breathes", "The Swamp That Breathes", "One of them is always hungry.", ["A head bites an enemy near you every second or less", "You heal a heart every 2 seconds", "10 more hearts, 6 more armor and 4 more attack damage"])),
 "puppeteer": ("Puppeteer", "Ascended", "Nobody's fighting you. They only think they are.",
  "An Empty Stage", "With only one enemy near you, you deal 12% less damage. Your Bankai lifts this.", "you deal less damage when there's only one enemy.", "Strings people up and has them fight each other. It needs a crowd.",
  [("one_string", "One String", "Yanks the enemy you look at off its feet, and into whoever's next to it."),
   ("change_places", "Change Places", "You and the enemy you look at swap places. It's stuck there for a second. The biggest enemies stay put, and you go behind them."),
   ("dance", "Dance", "Up to 4 enemies in front of you dance for 2 and a half seconds, and it hurts."),
   ("fight_each_other", "Fight Each Other", "For 6 seconds, enemies within 13 blocks go for each other and not for you. Bosses don't, but the others still go for them."),
   ("last_act", "Last Act", "Everyone within 14 blocks is hauled up on strings. Then somebody cuts them.")],
  ("everybodys_strings", "Everybody's Strings", "The whole place is a stage, and it's yours.", ["Every second, two enemies are thrown at each other", "20% faster, 4 more attack damage and 6 more armor"])),
 "bone_colossus": ("Bone Colossus", "Sacred", "Whatever's buried under here is enormous, and it's on your side.",
  "Old Bones", "One blow that takes more than a quarter of your health takes 25% more.", "very hard blows hurt you even more.", "Giant hands and giant ribs out of the ground. Very hard to kill, unless it's all at once.",
  [("bone_hand", "Bone Hand", "A giant hand comes up and closes on the enemy you look at, and holds it for a second."),
   ("one_stride", "One Stride", "Dash 11 blocks, and land the way something that size would."),
   ("rib_cage", "Rib Cage", "Ribs close around you for 6 seconds. You take half damage while you stay inside, and enemies in there are hurt."),
   ("back_of_the_hand", "Back of the Hand", "It sweeps everybody in front of you away."),
   ("it_stands_up", "It Stands Up", "Three blows from below, and then both hands.")],
  ("giant_underneath", "The Giant Underneath", "It's awake.", ["Every 2 seconds or less, a hand comes down where the most enemies are", "14 more armor and 7 more attack damage, and nothing knocks you back"])),
 "night_terror": ("Night Terror", "Divine", "Everybody's had this one. Nobody's ever managed to say what it was.",
  "Somebody Turned the Light On", "In very bright light, you deal 12% less damage. Your Bankai lifts this.", "you deal less damage in very bright light.", "Claws and eyes out of the dark. It blinds people, and they forget who they were after.",
  [("something_moved", "Something Moved", "A claw comes out of the dark behind the enemy you look at. It can't see for a while."),
   ("behind_the_door", "Behind the Door", "You're behind the enemy you look at, up to 24 blocks away, and nobody sees you for 2 seconds."),
   ("cant_wake_up", "Can't Wake Up", "A dark place around you for 6 seconds. Enemies in it are blind, slow and hurt, and lose track of who they were after."),
   ("every_eye_open_now", "Everything Is Looking", "An eye opens in front of each of the 6 nearest enemies. They can't move. Then the claws come."),
   ("worst_night", "The Worst Night of Your Life", "The lights go out for everyone within 15 blocks. Five times something goes past, and then it stops going past.")],
  ("one_that_doesnt_sleep", "The One That Doesn't Sleep", "It's behind one of them. It was behind the last one too.", ["Every second, a claw takes an enemy within 14 blocks from behind", "30% faster, 20% faster swings, 8 more attack damage and 6 more armor"])),
 "chainwarden": ("Chainwarden", "Awakened", "Somebody has to mind the gate. Mostly that means going out to get the ones who'd like to leave.",
  "As Far as They Reach", "Enemies more than 10 blocks away take 20% less damage from you. Your Bankai lifts this.", "you deal less damage to enemies more than 10 blocks away.", "Red-hot chains. Pull them in, hold them there. Not much use from far away.",
  [("got_you", "Got You", "A burning chain catches the enemy you look at, up to 22 blocks away, and pulls it to you."),
   ("swing_across", "Swing Across", "Throw a chain at whatever you look at and go after it, up to 26 blocks. You hit everyone on the way and don't take fall damage."),
   ("shackles", "Shackles", "Chains come up where you look. Everyone in them is held for 2.5 seconds and burns."),
   ("drag_under", "Drag Under", "Chains the 6 nearest enemies, drags them together in front of you and slams them into the ground."),
   ("every_door_locked", "Every Door Locked", "Everyone within 14 blocks is chained where they stand. The chains get tighter 5 times, and then they go down.")],
  ("gate_is_shut", "The Gate Is Shut", "Nobody's leaving. You might as well get comfortable.", ["Every second, two enemies within 14 blocks are hit, burned and pulled towards you", "8 more armor and 5 more attack damage, and you're hard to push"])),
 "harvester": ("Harvester", "Supreme", "It isn't personal. It's only that time of the year.",
  "An Empty Barn", "You deal 8% less damage with no souls brought in. Every kill brings one in, up to 10, and each one gives you 2.5% more damage. You lose one every 15 seconds. Your Bankai lifts the 8%, and keeps the rest.", "you deal less damage until you've brought some souls in.", "A big scythe that comes back. Every kill makes the next one easier. Weak until it gets going.",
  [("wide_sweep", "Wide Sweep", "One long swing at everyone in front of you, up to 6 blocks away."),
   ("called_for", "Called For", "You're next to the enemy you look at, up to 22 blocks away, and you've already swung. It hits much harder below 30% health."),
   ("thrown_scythe", "Thrown Scythe", "It goes out turning, and then it comes back to you. It cuts everyone both ways."),
   ("bring_them_in", "Bring Them In", "Hooks everyone within 12 blocks, pulls them in and cuts them all at once. You heal for each one."),
   ("harvest_moon", "Harvest Moon", "Five swings, each wider than the last. Then one more that takes everyone within 15 blocks, and heals you for each of them.")],
  ("field_is_ready", "The Field Is Ready", "It's all grown. You can start wherever you like.", ["Every 1.2 seconds, the scythe goes round you by itself and cuts everyone within 7 blocks", "Kills heal you 4 instead of 1", "25% faster, 7 more attack damage and 5 more armor"])),
 "winterkill": ("Winterkill", "Transcendent", "There was one very cold day. For some people it still hasn't finished.",
  "Too Warm for It", "In hot places, like deserts and the Nether, you deal 20% less damage. Your Bankai lifts this.", "you deal less damage in hot places.", "Ice that people are inside of. Freeze them, then break it. Bad in a desert.",
  [("cold_snap", "Cold Snap", "Ice bursts up where you look. Everyone near it is hurt and slowed."),
   ("black_ice", "Black Ice", "Slide 13 blocks and leave ice behind you. Enemies who touch it are hurt once and stay slow."),
   ("frozen_solid", "Frozen Solid", "Shuts the enemy you look at in a block of ice for 2 seconds. Then it breaks, and everyone near gets some of it."),
   ("whiteout", "Whiteout", "A snowstorm goes with you for 5.5 seconds. Enemies within 9 blocks are hurt, slow and can't see."),
   ("absolute_zero", "Absolute Zero", "Everyone within 15 blocks stops, each in their own block of ice. Then all of it breaks at once.")],
  ("day_it_never_thawed", "The Day It Never Thawed", "Everything's still exactly where it was that day.", ["Every second, two enemies within 13 blocks freeze, get hurt and slow down", "10 more armor, 6 more attack damage and 10% faster"])),
 "leviathan": ("Leviathan", "Sacred", "It's been down there a very long time. It only came up because you asked.",
  "A Long Way From Home", "On dry land you deal 7% less damage. Your Bankai lifts this. In water or in the rain, or against someone in water, you always deal 15% more.", "you deal less damage on dry land, and more in water or rain.", "Something from the bottom of the sea, a few arms at a time. Much better when it's wet.",
  [("first_arm", "First Arm", "An arm comes up under the enemy you look at, squeezes, and leaves it very slow."),
   ("undertow", "Undertow", "Dash 11 blocks and take everyone within 7 blocks along. More arms are waiting where you stop."),
   ("crushing_depth", "Crushing Depth", "For 5 seconds, it's the bottom of the sea where you look. Enemies there are crushed, and can hardly move or swing."),
   ("it_comes_up", "It Comes Up", "You get a moment's warning, where you look. Then so do they."),
   ("deep_water", "Deep Water", "A whirlpool drags in everyone within 15 blocks while arms come up all over it. Then the rest of it comes up.")],
  ("thousand_fathoms", "A Thousand Fathoms", "There's a lot of sea over you now, and you're not alone in it.", ["Every 1.3 seconds, arms grab two enemies within 14 blocks", "You breathe water and swim very fast", "10 more hearts, 10 more armor and 7 more attack damage"])),
 "faultwalker": ("Faultwalker", "Transcendent", "Wherever you've been standing, it's cracked now. You used to think that was a coincidence.",
  "Both Feet on It", "While you're off the ground, you deal 25% less damage. Your Bankai lifts this.", "you deal less damage while you're off the ground.", "Earthquakes. Splits the ground and throws people about. Has to keep its feet down.",
  [("hairline", "Hairline Crack", "The ground splits in a line in front of you, 12 blocks long."),
   ("upheaval", "Upheaval", "The ground throws you up and forward. It hurts everyone where you leave and more where you land."),
   ("sinkhole", "Sinkhole", "The ground gives way where you look for 3.5 seconds. Enemies are held at first, and keep sliding back to the middle."),
   ("tremor", "Tremor", "Four waves go out from you, each further than the last. Anyone close to the ground is hurt, slowed and knocked up."),
   ("big_one", "The Big One", "Everything within 15 blocks shakes 6 times. Then it opens, from one end to the other.")],
  ("nothing_stays_put", "Nothing Stays Put", "The ground's made up its mind to leave.", ["Every 1.3 seconds, the ground breaks and hurts everyone within 8 blocks", "Nothing pushes you", "12 more armor and 6 more attack damage"])),
 "faceless": ("Faceless", "Supreme", "You've been a lot of people. They'd all like it back.",
  "Nobody Underneath", "While you have more than 95% of your health, you take 40% more damage. Your Bankai doesn't lift this.", "you take more damage while you're almost unhurt.", "Takes other people's faces, and whatever's good about them. The first hit always hurts.",
  [("take_a_face", "Take a Face", "Rips the face off the enemy you look at. You get its good effects, it gets weaker, and you heal a little."),
   ("somebody_else", "Somebody Else", "Dash 12 blocks, unseen for 3 seconds, and leave your face behind. Enemies go to look at it. Then it breaks."),
   ("borrowed_strength", "Borrowed Strength", "Wear the face of the strongest enemy within 18 blocks for 8 seconds. You deal 20% more damage, take 20% less and heal. It gets weak and slow."),
   ("turn_around", "Look at Me", "A mask looks right at each of the 6 nearest enemies. They can't move or see. Then the masks break."),
   ("nobody_left_to_be", "Nobody Left to Be", "Masks stand all round you, and everyone within 15 blocks loses their face, bit by bit. Then there's one big one.")],
  ("thousand_faces", "A Thousand Faces", "You can stop looking for the real one.", ["Every second, an enemy within 13 blocks loses its face and its good effects, and you heal 1", "25% faster, 15% faster swings, 6 more attack damage and 7 more armor"])),
}
OLD = {"Byakuya": "Transcendent", "Hitsugaya": "Transcendent", "Ichigo": "Supreme", "Yamamoto": "Sacred", "Aizen": "Divine"}
TEXT = {"ability.ssbleach.harvester.souls": "Souls brought in: %s of %s", "ability.ssbleach.follow_the_light.none": "None of your stars have fallen nearby.",
 "memory.ssbleach.relic_zanpakuto": "Your Zanpakutō", "memory.ssbleach.relic_zanpakuto.desc": "Your own blade, kept in your soul. Summon it when you need it. It grows as you use it, like any other Memory, and it can't be traded or broken up.",
 "zanpakuto.ssbleach.away": "You put your zanpakutō away. It stays away until you call it.", "zanpakuto.ssbleach.drawn": "Your zanpakutō answers.", "zanpakuto.ssbleach.not_here": "You don't have it with you.", "zanpakuto.ssbleach.not_now": "Not in this form.",
 "zanpakuto.ssbleach.memory": "Your zanpakutō is a Memory now. Open your Soul Sea to summon it or put it away.",
 "zanpakuto.ssbleach.memory.full": "Your zanpakutō is a Memory now, but your soul has no room, so it's waiting in your vault. Until you make room and take it out, the sword stays a sword you carry.",
 "zanpakuto.ssbleach.grown": "Grown: %1$s more damage, and its Shikai, Bankai and arts hit %2$s%% harder",
 "item.ssbleach.asauchi.weak": "This Aspect is %1$s. Your soul has to be %2$s or higher before a blade can give you that.",
 "item.ssbleach.asauchi.ask.lose.own": "You'll lose your current Aspect, %s, and its abilities. This one fights with your own zanpakutō, and the Asauchi is used up.",
 "item.ssbleach.asauchi.ask.none.own": "This Aspect fights with your own zanpakutō. The Asauchi is used up.",
 "item.ssbleach.asauchi.desc": "A blade with no name yet. Right-click to let it change your Aspect. How rare an Aspect it can give depends on your own rank.",
 "item.ssbleach.grain_of_zero.desc": "Right-click to change from one of this add-on's Aspects to another.", "item.ssbleach.grain_of_zero.none": "It only works for someone who carries one of this add-on's Aspects."}
for k, (name, rank, desc, fn, ft, fs, path, ab, (b, bn, bt, bl)) in ASPECTS.items():
    TEXT.update({f"aspect.ssbleach.{k}": name, f"aspect.ssbleach.{k}.desc": desc, f"aspect.ssbleach.{k}.flaw": fn, f"aspect.ssbleach.{k}.flaw.desc": ft, f"flaw.ssbleach.{k}": f"{fn}: {fs}", f"item.ssbleach.asauchi.path.{k}": path, f"transformation.ssbleach.{b}": bn, f"transformation.ssbleach.{b}.desc": bt})
    for i, n, t in ab: TEXT[f"ability.ssbleach.{i}"] = n; TEXT[f"ability.ssbleach.{i}.desc"] = t
def ranked(r): return ", ".join([n for n, q in OLD.items() if q == r] + [v[0] for v in ASPECTS.values() if v[1] == r])
CHAPTER = {"id": "ssbleach_offices", "title": "Aspects by Rank", "icon": "ssbleach:asauchi", "entries": [
  entry("Every Aspect", f"This add-on has {len(OLD) + len(ASPECTS)} Aspects, spread over all of Shadow Slave's seven ranks. When the Spell gives you an Aspect it picks a rank first, and the higher ranks come up much less often. **/aspects** lists the chances.", "", *[f"- **{r}:** {ranked(r)}" for r in RANKS + ["Sacred", "Divine"]], "", "Of the ones below, the higher ones also hit a little harder. If you already have an Aspect, nothing changes."),
  entry("Choosing One", "An **Asauchi** lets you choose, and so does a **Grain of Zero** if you already have one of these. Either can give you an Aspect up to two ranks above your own soul: at Dormant that's anything up to Ascended, and at Supreme it's all of them.", "", "Ichigo, Byakuya, Hitsugaya, Yamamoto and Aizen each come with a sword. All the others fight with **your own zanpakutō**: all their abilities hit 15% harder while you hold it."),
  *[entry(f"{name} ({rank})", desc, "", *[f"{j + 1}. **{n}** ({RANKS[j]}): {t}" for j, (i, n, t) in enumerate(ab)], "", f"**Bankai, {bn}** (Transcendent):", *[f"- {l}" for l in bl], "", f"**Flaw, {fn}:** {ft}") for k, (name, rank, desc, fn, ft, fs, path, ab, (b, bn, bt, bl)) in ASPECTS.items()],
]}
MEMORY = entry("A Memory of Your Own", "Once you're part of the Spell, your zanpakutō is one of your **Memories**. Open your **Soul Sea** to summon it or put it away. You don't have to carry it, you can't drop it, and nobody can take it.", "", "- **It levels up.** Defeat things with it in your hand, or feed it soul shards in the Soul Sea. At level 5 you can reforge it to the next tier, and there are eight. Each new tier has to be opened by a chapter of the story first: see **The Road**.", "- **Every level** gives it 0.6 more damage, and its Shikai, Bankai and arts hit 2% harder. Tiers count as five levels. It gains enchantments and small bonuses too, like any other Memory.", "- Everything it could do before, it still does.", "- It can't be traded or broken up.", "- It takes one Memory slot. If your soul is full, it waits in your vault, and you carry the sword as before until you make room.", "", "**/ssbleach zanpakuto** calls it too.")

def star(path):
    """A star on its way down, for the one who calls them."""
    import cv2, numpy as np
    y, x = (np.mgrid[0:512, 0:512] + 0.5) / 512; a, b = 0.35, 0.65; px, py = x - a, y - b; along, across = (px - py) / 2 ** 0.5, (px + py) / 2 ** 0.5; t = np.clip(1 - along / 0.74, 0, 1) * (along > 0)
    tail = np.exp(-(across / (0.014 + 0.105 * t ** 1.4)) ** 2) * t ** 0.8; core = np.exp(-(across / (0.008 + 0.045 * t ** 2)) ** 2) * t ** 1.6; r, th = np.hypot(px, py), np.arctan2(py, px)
    edge = 0.115 + 0.16 * np.abs(np.cos(2 * th)) ** 7 + 0.05 * np.abs(np.sin(2 * th)) ** 7; body = np.clip((edge - r) * 90, 0, 1); lit = np.clip(1.1 - r / 0.26, 0, 1); halo = np.exp(-(r / 0.22) ** 2)
    mix = lambda p, q, k: p + (np.array(q, float) - p) * np.clip(k, 0, 1)[..., None]; c = mix(np.full((512, 512, 3), (240.0, 116, 40)), (255, 214, 130), core); c = mix(c, (255, 200, 104), halo); c = mix(c, (255, 236, 176), body); c = mix(c, (255, 255, 250), body * lit); al = np.clip(np.maximum(np.maximum(0.95 * tail, core), np.maximum(body, 0.6 * halo)), 0, 1)
    p = cv2.resize(np.dstack([c * al[..., None], al * 255]).astype(np.float32), (128, 128), interpolation=cv2.INTER_AREA); k = np.maximum(p[..., 3:] / 255, 1e-3); cv2.imwrite(path, np.dstack([np.clip(p[..., 2::-1] / k, 0, 255), p[..., 3]]).astype(np.uint8))
def hole(path):
    """Nothing, with everything else going round it."""
    import cv2, numpy as np
    y, x = (np.mgrid[0:512, 0:512] + 0.5) / 256 - 1; u, v = x * 0.95 + y * 0.31, y * 0.95 - x * 0.31; R = np.hypot(x, y); d = np.hypot(u, v / 0.24); st = 0.7 + 0.3 * np.sin(d * 34); disc = np.clip((d - 0.50) * 14, 0, 1) * np.clip((0.97 - d) * 5, 0, 1) * st; ring = np.exp(-((R - 0.47) / 0.045) ** 2); front = (v > 0) | (R > 0.43); disc = disc * front; black = np.clip((0.44 - R) * 60, 0, 1); halo = 0.55 * np.exp(-((R - 0.45) / 0.16) ** 2)
    heat = np.clip(1.25 - (d - 0.45) * 2.1 - 0.35 * u, 0, 1)[..., None]; hot = np.array((230.0, 90, 40)) * (1 - heat) + np.array((255.0, 238, 206)) * heat; c = np.full((512, 512, 3), (150.0, 100, 255)); mix = lambda p, q, k: p + (np.asarray(q, float) - p) * np.clip(k, 0, 1)[..., None]; c = mix(c, (255, 214, 160), ring); c = mix(c, (6, 4, 12), black); c = mix(c, hot, disc * 1.2); al = np.clip(np.maximum.reduce([halo, ring, black, disc * 1.2]), 0, 1)
    p = cv2.resize(np.dstack([c * al[..., None], al * 255]).astype(np.float32), (128, 128), interpolation=cv2.INTER_AREA); k = np.maximum(p[..., 3:] / 255, 1e-3); cv2.imwrite(path, np.dstack([np.clip(p[..., 2::-1] / k, 0, 255), p[..., 3]]).astype(np.uint8))
PICTURE = {"lamplighter": ("star", (255, 198, 90)), "gravekeeper": ("boil", (150, 176, 66)), "kite_runner": ("guillotine", (206, 214, 226)), "bell_ringer": ("wail", (166, 236, 230)), "thornwright": ("legs", (200, 44, 66)), "wirewalker": ("storm", (247, 226, 107)), "tidewright": ("moon", (196, 210, 255)), "weighmaster": ("hole", (64, 48, 116)), "wordless": ("maw", (226, 78, 156)),
 "impaler": ("spikes", (176, 178, 190)), "swordstorm": ("sword", (190, 212, 245)), "hydra": ("serpents", (72, 176, 120)), "puppeteer": ("puppet", (240, 188, 132)), "bone_colossus": ("bonehand", (240, 228, 196)), "night_terror": ("eye", (74, 66, 130)),
 "chainwarden": ("chains", (255, 140, 84)), "harvester": ("scythe", (224, 214, 176)), "winterkill": ("tomb", (190, 230, 250)), "leviathan": ("tentacles", (70, 170, 190)), "faultwalker": ("fault", (206, 150, 100)), "faceless": ("mask", (246, 236, 220))}
def icons(seen, out):
    """Little pictures of what each one is known for, cut out of the views of the sculpts that shapes.py leaves behind."""
    import cv2, numpy as np
    for k, (n, c) in PICTURE.items():
        if n == "hole": hole(f"{out}/office_{k}.png"); continue
        if n == "star": star(f"{out}/office_{k}.png"); continue
        im = cv2.imread(f"{seen}/art_{n}_24.png").astype(np.float32); there = np.any(im != 96, 2); lit = np.all(im >= 250, 2)
        rgb = np.where(lit[..., None], im, im * np.array(c[::-1], np.float32) / 255 * 1.12); a = there.astype(np.float32)
        ys, xs = np.nonzero(there); m = max(np.ptp(ys), np.ptp(xs)) / 2 * 1.06; cy, cx = (ys.min() + ys.max()) / 2, (xs.min() + xs.max()) / 2; M = np.float32([[128 / (2 * m), 0, 64 - cx * 64 / m], [0, 128 / (2 * m), 64 - cy * 64 / m]])
        big = cv2.warpAffine(np.dstack([rgb * a[..., None], a * 255]), np.float32(M * 4), (512, 512), flags=cv2.INTER_LINEAR); s = cv2.resize(big, (128, 128), interpolation=cv2.INTER_AREA); al = s[..., 3:] / 255
        cv2.imwrite(f"{out}/office_{k}.png", np.dstack([np.clip(s[..., :3] / np.maximum(al, 1e-3), 0, 255), s[..., 3]]).astype(np.uint8))
if __name__ == "__main__":
    import sys
    icons(sys.argv[2], sys.argv[1] + "/assets/ssbleach/textures/gui")
