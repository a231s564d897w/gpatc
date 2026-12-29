package dev.jason.gboardpatches.extension.toprowswipe;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.Test;

import dev.jason.gboardpatches.extension.toprowswipe.GboardTopRowSwipeSettings.SlotText;

public final class GboardCustomKeyboardProfileStoreTest {
    @Test
    public void acceptsProfilesWithTwentyFivePlainTextActions() {
        assertTrue(GboardCustomKeyboardProfileStore.isCompleteKeyboardProfile(
                actions(25, false, false)));
        assertTrue(GboardCustomKeyboardProfileStore.isCompleteKeyboardProfile(
                actions(30, false, false)));
    }

    @Test
    public void rejectsProfilesWithFewerThanTwentyFiveActions() {
        assertFalse(GboardCustomKeyboardProfileStore.isCompleteKeyboardProfile(
                actions(24, false, false)));
    }

    @Test
    public void rejectsScriptActionsAndEmptyCommitValues() {
        assertFalse(GboardCustomKeyboardProfileStore.isCompleteKeyboardProfile(
                actions(25, true, false)));
        assertFalse(GboardCustomKeyboardProfileStore.isCompleteKeyboardProfile(
                actions(25, false, true)));
    }

    @Test
    public void actionCapacityCanHoldOneFullProfilePerConfiguredGroup() {
        assertTrue(GboardTopRowSwipeSettings.MAX_ACTION_COUNT
                >= GboardTopRowSwipeSettings.MAX_GROUP_COUNT
                        * GboardTopRowSwipeKeyLayout.ACTION_COUNT);
    }

    @Test
    public void cyclesThroughProfilesThenReturnsToStockKeyboard() {
        List<GboardTopRowSwipeSettings.ActionGroup> groups = List.of(
                new GboardTopRowSwipeSettings.ActionGroup("work", "Work"),
                new GboardTopRowSwipeSettings.ActionGroup("code", "Code"));

        assertEquals("work", GboardCustomKeyboardProfileStore.nextProfileId(groups, ""));
        assertEquals("code", GboardCustomKeyboardProfileStore.nextProfileId(groups, "work"));
        assertEquals("", GboardCustomKeyboardProfileStore.nextProfileId(groups, "code"));
        assertEquals("work", GboardCustomKeyboardProfileStore.nextProfileId(groups, "stale"));
    }

    @Test
    public void emptyProfileListResolvesToStockKeyboard() {
        assertEquals("", GboardCustomKeyboardProfileStore.nextProfileId(List.of(), "work"));
    }

    private static List<SlotText> actions(int count, boolean script, boolean emptyCommit) {
        List<SlotText> result = new ArrayList<>();
        for (int index = 0; index < count; index++) {
            result.add(new SlotText(
                    "action-" + index,
                    "profile",
                    "Key " + index,
                    emptyCommit && index == 0 ? "" : "value-" + index,
                    script,
                    "",
                    GboardTopRowSwipeSettings.DEFAULT_TIMEOUT_MS));
        }
        return result;
    }
}
