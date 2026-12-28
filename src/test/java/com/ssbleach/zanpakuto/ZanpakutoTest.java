package com.ssbleach.zanpakuto;

import static org.junit.jupiter.api.Assertions.*;

import java.util.EnumMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ZanpakutoTest {
    private static byte[] answers(int n) {
        byte[] a = new byte[Quiz.QUESTIONS];
        for (int i = 0; i < a.length; i++, n /= Quiz.ANSWERS) {
            a[i] = (byte) (n % Quiz.ANSWERS);
        }
        return a;
    }

    @Test
    void everyAnswerSheetMakesABladeAndEveryElementIsReachableFairly() {
        int all = (int) Math.pow(Quiz.ANSWERS, Quiz.QUESTIONS);
        Map<Element, Integer> seen = new EnumMap<>(Element.class);
        Map<Style, Integer> styles = new EnumMap<>(Style.class);
        Random r = new Random(1);
        for (int i = 0; i < all; i++) {
            Zanpakuto z = Zanpakuto.forge(answers(i), r.nextLong(), n -> false);
            seen.merge(z.element(), 1, Integer::sum);
            assertEquals(answers(i)[4], z.style().ordinal() % 4);
            styles.merge(z.style(), 1, Integer::sum);
            assertEquals(answers(i)[5], z.trait().ordinal());
            assertTrue(z.phrase().endsWith(", " + z.name()), z.phrase());
            assertTrue(z.bonusDamage() >= 0 && z.bonusDamage() <= 2);
        }
        assertEquals(Element.values().length, seen.size(), seen.toString());
        assertEquals(8, styles.size(), styles.toString());
        styles.forEach((s, n) -> assertTrue(n > all * 0.09 && n < all * 0.16, s + " " + styles));
        seen.forEach((e, n) -> assertTrue(n > all * 0.06 && n < all * 0.2, e + " " + seen));
    }

    @Test
    void sameAnswersAndSeedGiveTheSameBlade() {
        assertEquals(Zanpakuto.forge(answers(77), 5, n -> false), Zanpakuto.forge(answers(77), 5, n -> false));
    }

    @Test
    void noTwoBladesShareANameEvenWhenEveryoneAnswersTheSame() {
        Set<String> taken = new HashSet<>();
        for (int i = 0; i < 1200; i++) { // far past the 80 plain names one element has
            assertTrue(taken.add(Zanpakuto.forge(answers(0), i * 8L, taken::contains).name()));
        }
    }

    @Test
    void bladesOfOneKindStillLookDifferent() {
        Set<String> taken = new HashSet<>();
        Set<Design> looks = new HashSet<>();
        Set<Object> patterns = new HashSet<>();
        for (int i = 0; i < 300; i++) { // everyone gives the same answers
            Zanpakuto z = Zanpakuto.forge(answers(0), i * 7919L, taken::contains);
            taken.add(z.name());
            Design d = Design.of(z);
            assertEquals(d, Design.of(z));
            looks.add(d);
            patterns.add(java.util.List.of(d.grain(), d.carving(), d.cut(), d.weave()));
        }
        assertEquals(300, looks.size());
        assertTrue(patterns.size() > 240, "patterns: " + patterns.size());
    }

    @Test
    void badAnswersAreRefused() {
        assertFalse(Quiz.valid(null));
        assertFalse(Quiz.valid(new byte[5]));
        assertFalse(Quiz.valid(new byte[]{0, 0, 0, 0, 0, 4}));
        assertFalse(Quiz.valid(new byte[]{0, -1, 0, 0, 0, 0}));
        assertThrows(IllegalArgumentException.class, () -> Zanpakuto.forge(new byte[2], 0, n -> false));
    }

    @Test
    void aBladeCanLearnItsOtherShikaiAndGoBack() {
        for (int i = 0; i < 400; i++) {
            Zanpakuto z = Zanpakuto.forge(answers(i * 7 % 4096), i * 7919L, n -> false), other = z.retaught(), back = other.retaught();
            assertEquals(z.style().twin(), other.style());
            assertNotEquals(z.phrase(), other.phrase());
            assertTrue(other.phrase().endsWith(", " + z.name()), other.phrase());
            assertEquals(z.style(), back.style());
            assertEquals(z.name(), other.name());
            assertEquals(z.temper(), other.temper());
            assertEquals(Manifest.of(z), Manifest.of(other));
        }
    }

    @Test
    void everyKindOfBankaiTurnsUpAndHasAName() throws Exception {
        String words = java.nio.file.Files.readString(java.nio.file.Path.of("src/main/resources/assets/ssbleach/lang/en_us.json"));
        Map<String, Integer> kinds = new java.util.HashMap<>();
        Random r = new Random(4);
        for (int i = 0; i < 6400; i++) {
            Zanpakuto z = Zanpakuto.forge(answers(r.nextInt(4096)), r.nextLong(), n -> r.nextInt(3) > 0);
            kinds.merge(Manifest.key(z), 1, Integer::sum);
        }
        assertEquals(32, kinds.size(), kinds.toString());
        kinds.forEach((k, n) -> {
            assertTrue(words.contains('"' + k + '"'), k);
            assertTrue(words.contains('"' + k.replace("bankai.", "true.") + '"'), k);
            assertTrue(n > 80, k + " " + n);
        });
    }

    @Test
    void bladesAreNotAllAsLong() {
        Set<Integer> sizes = new HashSet<>();
        for (int i = 0; i < 300; i++) {
            float s = Design.of(Zanpakuto.forge(answers(i), i * 7919L, n -> false)).size();
            assertTrue(s >= Design.SHORT && s <= Design.LONG, "" + s);
            sizes.add(Math.round(s * 100));
        }
        assertTrue(sizes.size() > 20, sizes.toString());
    }
}
