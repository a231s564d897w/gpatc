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
    public void onlyTopRowKeysToggleBetweenStockAndCustomPages() {
        for (int i = 0; i < 10; i++) {
            assertTrue(GboardTopRowSwipeKeyLayout.isSwipeToggleKey(i));
        }
        for (int i = 10; i < 25; i++) {
            assertFalse(GboardTopRowSwipeKeyLayout.isSwipeToggleKey(i));
        }
    }
}
