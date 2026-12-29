package dev.jason.gboardpatches.extension.toprowswipe;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import dev.jason.gboardpatches.extension.toprowswipe.GboardTopRowSwipeSettings.ActionGroup;
import dev.jason.gboardpatches.extension.toprowswipe.GboardTopRowSwipeSettings.SlotText;

/** Treats Snippets & Scripts groups containing 25 text actions as custom keyboard profiles. */
public final class GboardCustomKeyboardProfileStore {
    private static final String PREF_KEY_ACTIVE_GROUP_ID =
            GboardTopRowSwipeSettings.PREF_PREFIX + "active_keyboard_group_id";

    private GboardCustomKeyboardProfileStore() {
    }

    public static boolean hasProfiles(Context context) {
        return !availableProfiles(context).isEmpty();
    }

    /** Cycles through all complete profiles and then returns to Gboard's stock key actions. */
    public static String advanceActiveProfile(Context context) {
        if (context == null) {
            return "";
        }
        SharedPreferences preferences = GboardTopRowSwipeSettingsStore.preferences(context);
        if (preferences == null) {
            return "";
        }

        List<ActionGroup> profiles = availableProfiles(context);
        String currentId = preferences.getString(PREF_KEY_ACTIVE_GROUP_ID, "");
        int currentIndex = -1;
        for (int index = 0; index < profiles.size(); index++) {
            if (profiles.get(index).id.equals(currentId)) {
                currentIndex = index;
                break;
            }
        }

        int nextIndex = currentIndex + 1;
        String nextId = nextIndex >= 0 && nextIndex < profiles.size()
                ? profiles.get(nextIndex).id : "";
        preferences.edit().putString(PREF_KEY_ACTIVE_GROUP_ID, nextId).apply();
        return nextId;
    }

    public static String activeProfileId(Context context) {
        if (context == null) {
            return "";
        }
        SharedPreferences preferences = GboardTopRowSwipeSettingsStore.preferences(context);
        return preferences != null
                ? preferences.getString(PREF_KEY_ACTIVE_GROUP_ID, "") : "";
    }

    /** Resolves the configured action for a physical QWERTY key in the active profile. */
    public static SlotText actionForLabel(Context context, String keyLabel) {
        int actionIndex = GboardTopRowSwipeKeyLayout.indexForLabel(keyLabel);
        if (actionIndex < 0) {
            return null;
        }
        String activeGroupId = activeProfileId(context);
        if (activeGroupId.isEmpty()) {
            return null;
        }
        List<SlotText> actions = actionsForGroup(context, activeGroupId);
        if (!isCompleteKeyboardProfile(actions) || actionIndex >= actions.size()) {
            return null;
        }
        return actions.get(actionIndex);
    }

    private static List<ActionGroup> availableProfiles(Context context) {
        if (context == null) {
            return Collections.emptyList();
        }
        List<ActionGroup> groups = GboardTopRowSwipeSettings.readGroups(context);
        List<SlotText> actions = GboardTopRowSwipeSettings.readActions(context);
        if (groups == null || actions == null || groups.isEmpty()) {
            return Collections.emptyList();
        }
        List<ActionGroup> result = new ArrayList<>();
        for (ActionGroup group : groups) {
            if (group == null) {
                continue;
            }
            List<SlotText> groupActions = new ArrayList<>();
            for (SlotText action : actions) {
                if (action != null && group.id.equals(action.groupId)) {
                    groupActions.add(action);
                }
            }
            if (isCompleteKeyboardProfile(groupActions)) {
                result.add(group);
            }
        }
        return result;
    }

    private static List<SlotText> actionsForGroup(Context context, String groupId) {
        List<SlotText> result = new ArrayList<>();
        List<SlotText> actions = GboardTopRowSwipeSettings.readActions(context);
        if (actions == null) {
            return result;
        }
        for (SlotText action : actions) {
            if (action != null && groupId.equals(action.groupId)) {
                result.add(action);
            }
        }
        return result;
    }

    static boolean isCompleteKeyboardProfile(List<SlotText> actions) {
        if (actions == null || actions.size() < GboardTopRowSwipeKeyLayout.ACTION_COUNT) {
            return false;
        }
        for (int index = 0; index < GboardTopRowSwipeKeyLayout.ACTION_COUNT; index++) {
            SlotText action = actions.get(index);
            if (action == null || action.isJavaScript
                    || action.commitText == null || action.commitText.isEmpty()) {
                return false;
            }
        }
        return true;
    }
}
