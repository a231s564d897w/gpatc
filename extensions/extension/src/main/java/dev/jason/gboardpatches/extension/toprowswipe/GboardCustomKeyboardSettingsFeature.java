package dev.jason.gboardpatches.extension.toprowswipe;

import android.content.Context;

import java.util.Arrays;
import java.util.Collections;

import dev.jason.gboardpatches.extension.settings.GboardPatchesFeatureAvailability;
import dev.jason.gboardpatches.extension.settings.GboardPatchesSettingsContract;

/** Settings entry for managing profiles used by the independent Custom Keyboard patch. */
public final class GboardCustomKeyboardSettingsFeature
        implements GboardPatchesSettingsContract.Feature {
    private final GboardTopRowSwipeActionsFeature profilesFeature;

    public GboardCustomKeyboardSettingsFeature(Context context) {
        profilesFeature = new GboardTopRowSwipeActionsFeature(context);
    }

    @Override
    public String getEntryTitle() {
        return "Custom Keyboard";
    }

    @Override
    public String getEntrySummary() {
        return "Manage full QWERTY keyboard profiles and the toolbar profile switcher.";
    }

    @Override
    public boolean isAvailable(Context context) {
        return GboardPatchesFeatureAvailability.hasFeature(
                context, GboardPatchesFeatureAvailability.FEATURE_CUSTOM_KEYBOARD);
    }

    @Override
    public GboardPatchesSettingsContract.Screen buildScreen(
            GboardPatchesSettingsContract.FeatureHost host) {
        Context context = host != null ? host.getContext() : null;
        if (context == null) {
            return new GboardPatchesSettingsContract.Screen(
                    getEntryTitle(),
                    getEntryTitle(),
                    "Keyboard profiles",
                    "The settings host is unavailable.",
                    Collections.emptyList(),
                    Collections.singletonList(
                            new GboardPatchesSettingsContract.Section(
                                    "Profiles",
                                    Collections.singletonList(
                                            new GboardPatchesSettingsContract.DetailRow(
                                                    "Unavailable",
                                                    "Open this page from Gboard settings.",
                                                    false)))),
                    GboardPatchesSettingsContract.RefreshPolicy.none(),
                    GboardPatchesSettingsContract.PanelStyle.FLAT);
        }

        GboardTopRowSwipeSettings.ensureDefaults(context);
        int profileCount = GboardCustomKeyboardProfileStore.profileCount(context);
        String profileSummary = profileCount == 0
                ? "No complete profiles yet. Create a group with 27 text or JavaScript actions."
                : profileCount + " complete profile" + (profileCount == 1 ? "" : "s")
                        + ". The toolbar switcher cycles through these profiles, then returns to Gboard.";

        return new GboardPatchesSettingsContract.Screen(
                getEntryTitle(),
                getEntryTitle(),
                "Keyboard profiles",
                "Create and manage full QWERTY action profiles.",
                Collections.emptyList(),
                Arrays.asList(
                        new GboardPatchesSettingsContract.Section(
                                "Layout",
                                Collections.singletonList(
                                        new GboardPatchesSettingsContract.DetailRow(
                                                "27-key QWERTY layout",
                                                "Q W E R T Y U I O P\n"
                                                        + "A S D F G H J K L Ñ\n"
                                                        + "Z X C V B N M",
                                                true,
                                                true))),
                        new GboardPatchesSettingsContract.Section(
                                "Profiles",
                                Arrays.asList(
                                        new GboardPatchesSettingsContract.DetailRow(
                                                "Legacy profile support",
                                                "Existing 25-action profiles retain their original X-N mapping; Z and M keep Gboard's stock actions.",
                                                true),
                                        new GboardPatchesSettingsContract.NavigationRow(
                                                "Manage keyboard profiles",
                                                profileSummary,
                                                Integer.toString(profileCount),
                                                true,
                                                () -> GboardPatchesSettingsContract.openFeature(
                                                        host, profilesFeature))))),
                GboardPatchesSettingsContract.RefreshPolicy.none(),
                GboardPatchesSettingsContract.PanelStyle.FLAT);
    }
}
