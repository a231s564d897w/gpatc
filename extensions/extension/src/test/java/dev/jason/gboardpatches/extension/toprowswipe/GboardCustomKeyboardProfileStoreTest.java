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
    public void acceptsLegacyAndNewCompletePlainTextProfiles() {
        assertTrue(GboardCustomKeyboardProfileStore.isCompleteKeyboardProfile(
                actions(25, false, false)));
        assertTrue(GboardCustomKeyboardProfileStore.isCompleteKeyboardProfile(
                actions(27, false, false)));
        assertTrue(GboardCustomKeyboardProfileStore.isCompleteKeyboardProfile(
                actions(30, false, false)));
    }

    @Test
    public void rejectsIncompleteTwentyFourAndTwentySixActionProfiles() {
        assertFalse(GboardCustomKeyboardProfileStore.isCompleteKeyboardProfile(
                actions(24, false, false)));
        assertFalse(GboardCustomKeyboardProfileStore.isCompleteKeyboardProfile(
                actions(26, false, false)));
    }

    @Test
    public void acceptsCompleteJavaScriptProfilesWithoutPlainTextCommitValues() {
        assertTrue(GboardCustomKeyboardProfileStore.isCompleteKeyboardProfile(
                scriptActions(25, false)));
        assertTrue(GboardCustomKeyboardProfileStore.isCompleteKeyboardProfile(
                scriptActions(27, false)));
        assertFalse(GboardCustomKeyboardProfileStore.isCompleteKeyboardProfile(
                scriptActions(27, true)));
    }

    @Test
    public void rejectsPlainTextActionsWithEmptyCommitValues() {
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


    @Test
    public void snippetsAndScriptsCodecRoundTripsTwelveCompleteKeyboardProfiles() {
        List<GboardTopRowSwipeSettings.ActionGroup> groups = new ArrayList<>();
        List<SlotText> allActions = new ArrayList<>();
        for (int groupIndex = 0;
                groupIndex < GboardTopRowSwipeSettings.MAX_GROUP_COUNT;
                groupIndex++) {
            String groupId = groupIndex == 0
                    ? GboardTopRowSwipeSettings.DEFAULT_GROUP_ID
                    : "keyboard_" + groupIndex;
            String groupName = groupIndex == 0 ? "" : "Keyboard " + groupIndex;
            groups.add(new GboardTopRowSwipeSettings.ActionGroup(groupId, groupName));
            for (int keyIndex = 0;
                    keyIndex < GboardTopRowSwipeKeyLayout.ACTION_COUNT;
                    keyIndex++) {
                String value = groupId + "_key_" + keyIndex;
                allActions.add(new SlotText(
                        value,
                        groupId,
                        value,
                        value,
                        false,
                        "",
                        GboardTopRowSwipeSettings.DEFAULT_TIMEOUT_MS));
            }
        }

        String json = GboardTopRowSwipeSettingsPreviewData.serializeActionsJson(
                allActions,
                groups,
                GboardTopRowSwipeSettings.DEFAULT_TIMEOUT_MAX_MS);
        List<SlotText> parsed = GboardTopRowSwipeSettingsPreviewData.parseActionsJson(
                json,
                groups,
                GboardTopRowSwipeSettings.DEFAULT_TIMEOUT_MAX_MS);

        assertEquals(
                GboardTopRowSwipeSettings.MAX_GROUP_COUNT
                        * GboardTopRowSwipeKeyLayout.ACTION_COUNT,
                parsed.size());
        assertEquals("default_key_0", parsed.get(0).id);
        assertEquals("keyboard_11_key_26", parsed.get(parsed.size() - 1).id);
    }

    @Test
    public void editorPathPreservesIntentionalWhitespaceInKeyboardCalloutActions() {
        SlotText edited = GboardTopRowSwipeSettings.resolveEditedSlot(
                "GOLD",
                "Enemy Gold has, with an air of inherited entitlement, ",
                "GOLD",
                "Enemy Gold has, with an air of inherited entitlement, ",
                true);

        assertEquals(
                "Enemy Gold has, with an air of inherited entitlement, ",
                edited.commitText);
    }

    @Test
    public void snippetsAndScriptsCodecPreservesPlainTextActionWhitespace() {
        List<GboardTopRowSwipeSettings.ActionGroup> groups = List.of(
                new GboardTopRowSwipeSettings.ActionGroup("mlbb_keyboard", "MLBB Keyboard"));
        List<SlotText> allActions = new ArrayList<>();
        for (int index = 0; index < GboardTopRowSwipeKeyLayout.ACTION_COUNT; index++) {
            allActions.add(new SlotText(
                    "key_" + index,
                    "mlbb_keyboard",
                    "KEY" + index,
                    "callout fragment " + index + " ",
                    false,
                    "",
                    GboardTopRowSwipeSettings.DEFAULT_TIMEOUT_MS));
        }

        String json = GboardTopRowSwipeSettingsPreviewData.serializeActionsJson(
                allActions,
                groups,
                GboardTopRowSwipeSettings.DEFAULT_TIMEOUT_MAX_MS);
        List<SlotText> parsed = GboardTopRowSwipeSettingsPreviewData.parseActionsJson(
                json,
                groups,
                GboardTopRowSwipeSettings.DEFAULT_TIMEOUT_MAX_MS);

        assertEquals("callout fragment 0 ", parsed.get(0).commitText);
        assertEquals("callout fragment 24 ", parsed.get(24).commitText);
        assertEquals("callout fragment 26 ", parsed.get(26).commitText);
        assertTrue(GboardCustomKeyboardProfileStore.isCompleteKeyboardProfile(parsed));
    }

    private static List<SlotText> scriptActions(int count, boolean emptyScript) {
        List<SlotText> result = new ArrayList<>();
        for (int index = 0; index < count; index++) {
            result.add(new SlotText(
                    "script-action-" + index,
                    "profile",
                    "Key " + index,
                    "",
                    true,
                    emptyScript && index == 0 ? "" : "return 'value-" + index + "';",
                    GboardTopRowSwipeSettings.DEFAULT_TIMEOUT_MS));
        }
        return result;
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
