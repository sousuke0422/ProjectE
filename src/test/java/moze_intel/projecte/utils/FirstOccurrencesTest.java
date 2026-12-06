package moze_intel.projecte.utils;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Random;

import org.junit.jupiter.api.Test;

class FirstOccurrencesTest {

    /** Stands in for an item stack: item, damage and NBT make the identity, the size does not. */
    private static final class Stack {

        final int item;
        final int damage;
        final String tag;
        int size;

        Stack(int item, int damage, String tag, int size) {
            this.item = item;
            this.damage = damage;
            this.tag = tag;
            this.size = size;
        }
    }

    private static boolean areEqual(Stack s1, Stack s2) {
        return s1.item == s2.item && s1.damage == s2.damage && Objects.equals(s1.tag, s2.tag);
    }

    private static final FirstOccurrences.Identity<Stack> IDENTITY = new FirstOccurrences.Identity<Stack>() {

        @Override
        public Object keyOf(Stack stack) {
            // Deliberately coarse, so stacks that differ only in the tag share a key.
            return Arrays.asList(stack.item, stack.damage);
        }

        @Override
        public boolean isSame(Stack first, Stack other) {
            return areEqual(first, other);
        }
    };

    /** The merge loop the knowledge used before. */
    private static void mergeByComparingAll(List<Stack> list) {
        for (int i = 0; i < list.size(); i++) {
            Stack s = list.get(i);
            for (int j = i + 1; j < list.size(); j++) {
                Stack s1 = list.get(j);
                if (areEqual(s, s1)) {
                    s.size += s1.size;
                    s1.size = 0;
                }
            }
        }
    }

    private static void mergeByFirstOccurrence(List<Stack> list) {
        int[] firsts = FirstOccurrences.find(list, IDENTITY);
        for (int i = 0; i < firsts.length; i++) {
            if (firsts[i] != i) {
                Stack s = list.get(firsts[i]);
                Stack s1 = list.get(i);
                s.size += s1.size;
                s1.size = 0;
            }
        }
    }

    private static int[] sizes(List<Stack> list) {
        int[] sizes = new int[list.size()];
        for (int i = 0; i < sizes.length; i++) {
            sizes[i] = list.get(i).size;
        }
        return sizes;
    }

    @Test
    void emptyList() {
        assertArrayEquals(new int[0], FirstOccurrences.find(Collections.<Stack>emptyList(), IDENTITY));
    }

    @Test
    void pointsAtTheFirstEqualElement() {
        List<Stack> list = Arrays.asList(
            new Stack(1, 0, null, 1),
            new Stack(2, 0, null, 1),
            new Stack(1, 0, null, 1),
            new Stack(1, 0, "a", 1),
            new Stack(1, 1, null, 1),
            new Stack(1, 0, "a", 1),
            new Stack(1, 0, null, 1),
            new Stack(1, 0, "b", 1));

        assertArrayEquals(new int[] { 0, 1, 0, 3, 4, 3, 0, 7 }, FirstOccurrences.find(list, IDENTITY));
    }

    @Test
    void mergesLikeComparingEveryPair() {
        Random rand = new Random(99L);
        String[] tags = { null, "a", "b" };

        for (int round = 0; round < 2000; round++) {
            List<Stack> expected = new ArrayList<>();
            List<Stack> actual = new ArrayList<>();
            int count = rand.nextInt(60);
            for (int i = 0; i < count; i++) {
                int item = rand.nextInt(5);
                int damage = rand.nextInt(3);
                String tag = tags[rand.nextInt(tags.length)];
                // Sizes of zero and below exist in old saves and must behave the same.
                int size = rand.nextInt(6) - 1;
                expected.add(new Stack(item, damage, tag, size));
                actual.add(new Stack(item, damage, tag, size));
            }

            mergeByComparingAll(expected);
            mergeByFirstOccurrence(actual);

            assertArrayEquals(sizes(expected), sizes(actual));
        }
    }
}
