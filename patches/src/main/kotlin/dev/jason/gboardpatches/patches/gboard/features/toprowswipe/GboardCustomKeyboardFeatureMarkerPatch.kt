package dev.jason.gboardpatches.patches.gboard.features.toprowswipe

import app.morphe.patcher.patch.resourcePatch
import dev.jason.gboardpatches.patches.gboard.features.featureflags.applyFeatureMarker
import dev.jason.gboardpatches.patches.shared.Constants.COMPATIBILITY_GBOARD

internal const val CUSTOM_KEYBOARD_FEATURE_MARKER =
    "dev.jason.gboardpatches.feature.custom_keyboard"

internal val gboardCustomKeyboardFeatureMarkerPatch = resourcePatch(
    description = "Marks the independently selectable Custom Keyboard feature in the target APK.",
) {
    compatibleWith(COMPATIBILITY_GBOARD)
    finalize { applyFeatureMarker(CUSTOM_KEYBOARD_FEATURE_MARKER) }
}
