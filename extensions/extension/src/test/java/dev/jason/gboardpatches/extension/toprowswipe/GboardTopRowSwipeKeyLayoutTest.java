package dev.jason.gboardpatches.extension.toprowswipe;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public final class GboardTopRowSwipeKeyLayoutTest {
    @Test
    public void mapsAllTwentyFiveLatinKeysInStableOrder() {
        String[] expected = {
                "q", "w", "e", "r", "t", "y", "u", "i", "o", "p",
                "a", "s", "d", "f", "g", "h", "j", "k", "l", "ñ",
                "x", "c", "v", "b", "n"
        };
        assertEquals(25, GboardTopRowSwipeKeyLayout.ACTION_COUNT);
        for (int i = 0; i < expected.length; i++) {
            assertEquals(i, GboardTopRowSwipeKeyLayout.indexForLabel(expected[i]));
            assertEquals(expected[i], GboardTopRowSwipeKeyLayout.labelAt(i));
        }
    }

    @Test
    public void ignoresUnmappedKeysAndInvalidIndices() {
        assertEquals(-1, GboardTopRowSwipeKeyLayout.indexForLabel("z"));
        assertEquals(-1, GboardTopRowSwipeKeyLayout.indexForLabel("m"));
        assertEquals(-1, GboardTopRowSwipeKeyLayout.indexForLabel(null));
        assertEquals(-1, GboardTopRowSwipeKeyLayout.indexForLabel("ab"));
        assertEquals(null, GboardTopRowSwipeKeyLayout.labelAt(-1));
        assertEquals(null, GboardTopRowSwipeKeyLayout.labelAt(25));
    }

    @Test
    public void limitsAlphabetKeysToKnownGboardQwertyMetadataIds() {
        assertTrue(GboardTopRowSwipeKeyLayout.isEnglishQwertyKeyId(0x7f0b17df));
        assertTrue(GboardTopRowSwipeKeyLayout.isEnglishQwertyKeyId(0x7f0b19f5));
        assertFalse(GboardTopRowSwipeKeyLayout.isEnglishQwertyKeyId(0));
        assertFalse(GboardTopRowSwipeKeyLayout.isEnglishQwertyKeyId(0x7f0b17de));
    }

    @Test
    public void mapsTheThreeKeyboardRowsWithoutSwipeSemantics() {
        for (int i = 0; i < 10; i++) {
            assertEquals(0, GboardTopRowSwipeKeyLayout.rowForActionIndex(i));
            assertEquals(i, GboardTopRowSwipeKeyLayout.columnForActionIndex(i));
        }
        for (int i = 10; i < 20; i++) {
            assertEquals(1, GboardTopRowSwipeKeyLayout.rowForActionIndex(i));
            assertEquals(i - 10, GboardTopRowSwipeKeyLayout.columnForActionIndex(i));
        }
        for (int i = 20; i < 25; i++) {
            assertEquals(2, GboardTopRowSwipeKeyLayout.rowForActionIndex(i));
            assertEquals(i - 20, GboardTopRowSwipeKeyLayout.columnForActionIndex(i));
        }
        assertEquals(-1, GboardTopRowSwipeKeyLayout.rowForActionIndex(-1));
        assertEquals(-1, GboardTopRowSwipeKeyLayout.columnForActionIndex(25));
        assertEquals(0, GboardTopRowSwipeKeyLayout.indexForLabel("Q"));
        assertEquals(19, GboardTopRowSwipeKeyLayout.indexForLabel("Ñ"));
        assertEquals(0, GboardTopRowSwipeKeyLayout.indexForLabel("q\nQ"));
        assertEquals(-1, GboardTopRowSwipeKeyLayout.indexForLabel("Shift"));
    }
}
