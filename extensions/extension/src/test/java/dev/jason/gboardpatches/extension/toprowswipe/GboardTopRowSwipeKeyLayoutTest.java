package dev.jason.gboardpatches.extension.toprowswipe;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public final class GboardTopRowSwipeKeyLayoutTest {
    @Test
    public void mapsAllTwentySevenLatinKeysInPhysicalRowOrder() {
        String[] expected = {
                "q", "w", "e", "r", "t", "y", "u", "i", "o", "p",
                "a", "s", "d", "f", "g", "h", "j", "k", "l", "ñ",
                "z", "x", "c", "v", "b", "n", "m"
        };
        assertEquals(27, GboardTopRowSwipeKeyLayout.ACTION_COUNT);
        for (int i = 0; i < expected.length; i++) {
            assertEquals(i, GboardTopRowSwipeKeyLayout.indexForLabel(expected[i]));
            assertEquals(expected[i], GboardTopRowSwipeKeyLayout.labelAt(i));
        }
        assertEquals(20, GboardTopRowSwipeKeyLayout.indexForLabel("z"));
        assertEquals(26, GboardTopRowSwipeKeyLayout.indexForLabel("m"));
    }

    @Test
    public void retainsLegacyTwentyFiveActionMapping() {
        assertEquals(25, GboardTopRowSwipeKeyLayout.LEGACY_ACTION_COUNT);
        assertEquals(20, GboardTopRowSwipeKeyLayout.legacyActionIndexForLabel("x"));
        assertEquals(24, GboardTopRowSwipeKeyLayout.legacyActionIndexForLabel("n"));
        assertEquals(-1, GboardTopRowSwipeKeyLayout.legacyActionIndexForLabel("z"));
        assertEquals(-1, GboardTopRowSwipeKeyLayout.legacyActionIndexForLabel("m"));
        assertEquals("x", GboardTopRowSwipeKeyLayout.legacyLabelAt(20));
        assertEquals("n", GboardTopRowSwipeKeyLayout.legacyLabelAt(24));
        assertEquals(null, GboardTopRowSwipeKeyLayout.legacyLabelAt(25));
    }

    @Test
    public void ignoresUnmappedLabelsAndInvalidIndices() {
        assertEquals(-1, GboardTopRowSwipeKeyLayout.indexForLabel(null));
        assertEquals(-1, GboardTopRowSwipeKeyLayout.indexForLabel("ab"));
        assertEquals(null, GboardTopRowSwipeKeyLayout.labelAt(-1));
        assertEquals(null, GboardTopRowSwipeKeyLayout.labelAt(27));
        assertEquals(-1, GboardTopRowSwipeKeyLayout.rowForActionIndex(-1));
        assertEquals(-1, GboardTopRowSwipeKeyLayout.columnForActionIndex(27));
        assertEquals(0, GboardTopRowSwipeKeyLayout.indexForLabel("Q"));
        assertEquals(19, GboardTopRowSwipeKeyLayout.indexForLabel("Ñ"));
        assertEquals(0, GboardTopRowSwipeKeyLayout.indexForLabel("q\nQ"));
        assertEquals(-1, GboardTopRowSwipeKeyLayout.indexForLabel("Shift"));
    }

    @Test
    public void limitsAlphabetKeysToKnownGboardQwertyMetadataIds() {
        assertTrue(GboardTopRowSwipeKeyLayout.isEnglishQwertyKeyId(0x7f0b17df));
        assertTrue(GboardTopRowSwipeKeyLayout.isEnglishQwertyKeyId(0x7f0b19f5));
        assertFalse(GboardTopRowSwipeKeyLayout.isEnglishQwertyKeyId(0));
        assertFalse(GboardTopRowSwipeKeyLayout.isEnglishQwertyKeyId(0x7f0b17de));
    }

    @Test
    public void mapsRowsAndColumnsWithoutSwipeSemantics() {
        for (int i = 0; i < 10; i++) {
            assertEquals(0, GboardTopRowSwipeKeyLayout.rowForActionIndex(i));
            assertEquals(i, GboardTopRowSwipeKeyLayout.columnForActionIndex(i));
        }
        for (int i = 10; i < 20; i++) {
            assertEquals(1, GboardTopRowSwipeKeyLayout.rowForActionIndex(i));
            assertEquals(i - 10, GboardTopRowSwipeKeyLayout.columnForActionIndex(i));
        }
        for (int i = 20; i < 27; i++) {
            assertEquals(2, GboardTopRowSwipeKeyLayout.rowForActionIndex(i));
            assertEquals(i - 20, GboardTopRowSwipeKeyLayout.columnForActionIndex(i));
        }
    }
}
