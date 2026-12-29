package dev.jason.gboardpatches.patches.gboard.features.toprowswipe

import dev.jason.gboardpatches.patches.gboard.shared.GboardGestureFamilyFeature
import dev.jason.gboardpatches.patches.gboard.shared.gboardGestureFamilyFeaturePatch

internal val gboardTopRowCustomKeyboardGesturePatch = gboardGestureFamilyFeaturePatch(
    description = "Dispatch QuickJS actions when mapped custom keyboard keys are pressed.",
    feature = GboardGestureFamilyFeature.CUSTOM_KEYBOARD_PRESS,
)
