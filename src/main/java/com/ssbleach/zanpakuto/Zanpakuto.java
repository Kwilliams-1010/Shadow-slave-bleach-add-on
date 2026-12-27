package com.ssbleach.zanpakuto;

import java.util.Random;
import java.util.function.Predicate;

/**
 * One soul's blade.
 *
 * @param name        its own name, which no other blade in the world has
 * @param meaning     the name in English
 * @param phrase      what the wielder says to release it
 * @param color       the tint of the blade
 * @param bonusDamage 0 to 2, luck of the forging
 * @param temper      how often a smith has hardened it; each time adds one damage
 * @param look        how often its design has been cut anew
 */
public record Zanpakuto(String name, String meaning, String phrase, Element element, Style style, Trait trait, int color, int bonusDamage, int temper, int look) {
    /** As hard as the smith in the Seireitei can make it. */
    public static final int SMITH_LIMIT = 6;

    private static final String[] ENDS = {"maru", "kiba", "tsume", "hime", "o", "dama", "bane", "giri", "hana", "ito", "kagami", "mon", "oni", "ryu", "tora", "kane"};
    private static final String[] ENDS_MEAN = {"Blade", "Fang", "Claw", "Princess", "King", "Soul", "Wing", "Severer", "Flower", "Thread", "Mirror", "Gate", "Demon", "Dragon", "Tiger", "Bell"};
    private static final String[] AGAIN = {"Ni", "San", "Shi", "Go", "Roku", "Nana", "Hachi", "Ku", "Ju"};
    private static final String[] OBJECTS = {"the quiet sky", "the long night", "the far horizon", "the empty throne", "the first snow", "the last light", "the sleeping river", "the broken gate"};

    /** Shapes a blade from the answers. The same answers and seed always give the same blade, unless its name is taken. */
    public static Zanpakuto forge(byte[] answers, long seed, Predicate<String> nameTaken) {
        if (!Quiz.valid(answers)) {
            throw new IllegalArgumentException("not a finished quiz");
        }
        Random r = new Random(seed);
        Element element = Quiz.element(answers, seed);
        Style style = Quiz.style(answers, seed);

        int names = element.nameCount() * ENDS.length;
        int start = r.nextInt(names);
        String name = null, meaning = null;
        for (int round = 0; name == null; round++) {
            String suffix = round == 0 ? "" : round <= AGAIN.length ? " " + AGAIN[round - 1] : " " + (round + 1);
            for (int i = 0; i < names && name == null; i++) {
                int at = (start + i * 37) % names; // 37 shares no factor with 80, so every name comes up once
                String n = join(element.name(at / ENDS.length), ENDS[at % ENDS.length]) + suffix;
                if (!nameTaken.test(n)) {
                    name = n;
                    meaning = element.meaning(at / ENDS.length) + " " + ENDS_MEAN[at % ENDS.length];
                }
            }
        }
        String phrase = style.verbs[r.nextInt(style.verbs.length)] + " " + OBJECTS[r.nextInt(OBJECTS.length)] + ", " + name;
        return new Zanpakuto(name, meaning, phrase, element, style, Quiz.trait(answers), tint(element.color, r), r.nextInt(3), 0, 0);
    }

    public Zanpakuto tempered() {
        return new Zanpakuto(name, meaning, phrase, element, style, trait, color, bonusDamage, temper + 1, look);
    }

    public Zanpakuto recut() {
        return new Zanpakuto(name, meaning, phrase, element, style, trait, color, bonusDamage, temper, look + 1);
    }

    /** The same blade, released the other way. What its owner says to it changes to match. */
    public Zanpakuto retaught() {
        Style s = style.twin();
        String after = phrase;
        for (String v : style.verbs) {
            if (phrase.startsWith(v + " ")) {
                after = s.verbs[Math.floorMod(name.hashCode(), s.verbs.length)] + phrase.substring(v.length());
            }
        }
        return new Zanpakuto(name, meaning, after, element, s, trait, color, bonusDamage, temper, look);
    }

    private static String join(String first, String end) {
        // "Hayate" + "o" reads better with a dash than as a run of vowels.
        return end.length() == 1 ? first + "-" + end : first + end;
    }

    /** A colour of its own within the element's family: the hue turns up to 25 degrees, and it can be softer or deeper. */
    private static int tint(int base, Random r) {
        float[] c = Design.hsv(base);
        float hue = c[0] + (r.nextFloat() - 0.5f) * 50 / 360f;
        return Design.rgb(hue, c[1] * (0.75f + 0.5f * r.nextFloat()) + 0.04f, c[2] * (0.8f + 0.3f * r.nextFloat()));
    }
}
