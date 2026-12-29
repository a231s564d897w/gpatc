package dev.jason.gboardpatches.extension.toprowswipe;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import dev.jason.gboardpatches.extension.toprowswipe.GboardTopRowSwipeSettings.ActionGroup;
import dev.jason.gboardpatches.extension.toprowswipe.GboardTopRowSwipeSettings.SlotText;

/** Treats 27-action groups, plus legacy 25-action groups, as custom keyboard profiles. */
public final class GboardCustomKeyboardProfileStore {
    private static final String PREF_KEY_ACTIVE_GROUP_ID =
            GboardTopRowSwipeSettings.PREF_PREFIX + "active_keyboard_group_id";
    private static final Object CACHE_LOCK = new Object();
    private static SharedPreferences observedPreferences;
    private static String cachedProfileGroupId;
    private static List<ProfileAction> cachedProfileActions;

    public static final class ProfileAction {
        public final SlotText action;
        public final int globalIndex;

        ProfileAction(SlotText action, int globalIndex) {
            this.action = action;
            this.globalIndex = globalIndex;
        }
    }

    private static final SharedPreferences.OnSharedPreferenceChangeListener CACHE_INVALIDATOR =
            (preferences, key) -> {
                synchronized (CACHE_LOCK) {
                    if (preferences == observedPreferences) {
                        cachedProfileGroupId = null;
                        cachedProfileActions = null;
                    }
                }
            };

    private GboardCustomKeyboardProfileStore() {
    }

    public static boolean hasProfiles(Context context) {
        return profileCount(context) > 0;
    }

    public static int profileCount(Context context) {
        return availableProfiles(context).size();
    }

    public static String activeProfileName(Context context) {
        String activeId = activeProfileId(context);
        if (activeId.isEmpty()) {
            return "";
        }
        for (ActionGroup group : availableProfiles(context)) {
            if (group != null && activeId.equals(group.id)) {
                return group.name == null || group.name.trim().isEmpty()
                        ? group.id : group.name.trim();
            }
        }
        return "";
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
        String currentId = readActiveGroupId(preferences);
        String nextId = nextProfileId(profiles, currentId);
        preferences.edit().putString(PREF_KEY_ACTIVE_GROUP_ID, nextId).apply();
        return nextId;
    }

    public static String activeProfileId(Context context) {
        if (context == null) {
            return "";
        }
        SharedPreferences preferences = GboardTopRowSwipeSettingsStore.preferences(context);
        return readActiveGroupId(preferences);
    }

    /** Resolves the configured action for a physical QWERTY key in the active profile. */
    public static SlotText actionForLabel(Context context, String keyLabel) {
        ProfileAction entry = profileActionForLabel(context, keyLabel);
        return entry != null ? entry.action : null;
    }

    /** Resolves a profile action and its index in the shared Snippets & Scripts action store. */
    public static ProfileAction profileActionForLabel(Context context, String keyLabel) {
        int actionIndex = GboardTopRowSwipeKeyLayout.indexForLabel(keyLabel);
        if (actionIndex < 0 || context == null) {
            return null;
        }
        SharedPreferences preferences = GboardTopRowSwipeSettingsStore.preferences(context);
        if (preferences == null) {
            return null;
        }
        String activeGroupId = readActiveGroupId(preferences);
        if (activeGroupId.isEmpty()) {
            return null;
        }

        List<ProfileAction> actions = cachedActionsForGroup(preferences, activeGroupId);
        if (actions.size() == GboardTopRowSwipeKeyLayout.LEGACY_ACTION_COUNT) {
            int legacyIndex = GboardTopRowSwipeKeyLayout.legacyActionIndexForLabel(keyLabel);
            return legacyIndex >= 0 && legacyIndex < actions.size()
                    ? actions.get(legacyIndex) : null;
        }
        return actions.size() > actionIndex ? actions.get(actionIndex) : null;
    }

    /**
     * SoftKey binding runs once per key view. Cache the selected group's ordered actions so
     * parsing the full Snippets & Scripts JSON does not happen for every individual key.
     */
    private static String readActiveGroupId(SharedPreferences preferences) {
        if (preferences == null) {
            return "";
        }
        try {
            String value = preferences.getString(PREF_KEY_ACTIVE_GROUP_ID, "");
            return value != null ? value : "";
        } catch (ClassCastException ignored) {
            return "";
        }
    }

    private static List<ProfileAction> cachedActionsForGroup(
            SharedPreferences preferences, String groupId) {
        synchronized (CACHE_LOCK) {
            if (observedPreferences != preferences) {
                if (observedPreferences != null) {
                    observedPreferences.unregisterOnSharedPreferenceChangeListener(CACHE_INVALIDATOR);
                }
                observedPreferences = preferences;
                observedPreferences.registerOnSharedPreferenceChangeListener(CACHE_INVALIDATOR);
                cachedProfileGroupId = null;
                cachedProfileActions = null;
            }
            if (groupId.equals(cachedProfileGroupId) && cachedProfileActions != null) {
                return cachedProfileActions;
            }

            List<ProfileAction> groupActions = new ArrayList<>();
            List<SlotText> allActions = GboardTopRowSwipeSettingsStore.readActions(preferences);
            for (int globalIndex = 0; globalIndex < allActions.size(); globalIndex++) {
                SlotText action = allActions.get(globalIndex);
                if (action != null && groupId.equals(action.groupId)) {
                    groupActions.add(new ProfileAction(action, globalIndex));
                }
            }
            if (!isCompleteKeyboardProfileEntries(groupActions)) {
                groupActions.clear();
            }
            cachedProfileGroupId = groupId;
            cachedProfileActions = Collections.unmodifiableList(groupActions);
            return cachedProfileActions;
        }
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

    static String nextProfileId(List<ActionGroup> profiles, String currentId) {
        if (profiles == null || profiles.isEmpty()) {
            return "";
        }
        int currentIndex = -1;
        for (int index = 0; index < profiles.size(); index++) {
            ActionGroup group = profiles.get(index);
            if (group != null && group.id.equals(currentId)) {
                currentIndex = index;
                break;
            }
        }
        for (int index = currentIndex + 1; index < profiles.size(); index++) {
            ActionGroup group = profiles.get(index);
            if (group != null) {
                return group.id;
            }
        }
        return "";
    }

    static boolean isCompleteKeyboardProfile(List<SlotText> actions) {
        if (actions == null) {
            return false;
        }
        int requiredCount = requiredProfileActionCount(actions.size());
        if (requiredCount < 0) {
            return false;
        }
        for (int index = 0; index < requiredCount; index++) {
            if (!isValidKeyboardAction(actions.get(index))) {
                return false;
            }
        }
        return true;
    }

    private static boolean isCompleteKeyboardProfileEntries(List<ProfileAction> actions) {
        if (actions == null) {
            return false;
        }
        int requiredCount = requiredProfileActionCount(actions.size());
        if (requiredCount < 0) {
            return false;
        }
        for (int index = 0; index < requiredCount; index++) {
            ProfileAction entry = actions.get(index);
            if (entry == null || !isValidKeyboardAction(entry.action)) {
                return false;
            }
        }
        return true;
    }

    private static int requiredProfileActionCount(int actionCount) {
        if (actionCount == GboardTopRowSwipeKeyLayout.LEGACY_ACTION_COUNT) {
            return GboardTopRowSwipeKeyLayout.LEGACY_ACTION_COUNT;
        }
        return actionCount >= GboardTopRowSwipeKeyLayout.ACTION_COUNT
                ? GboardTopRowSwipeKeyLayout.ACTION_COUNT : -1;
    }

    private static boolean isValidKeyboardAction(SlotText action) {
        if (action == null || action.displayText == null || action.displayText.trim().isEmpty()) {
            return false;
        }
        if (action.isJavaScript) {
            return action.scriptText != null && !action.scriptText.trim().isEmpty()
                    && action.timeoutMs > 0;
        }
        return action.commitText != null && !action.commitText.trim().isEmpty();
    }
}
