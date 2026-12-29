package dev.jason.gboardpatches.patches.gboard.features.toprowswipe

import dev.jason.gboardpatches.patches.gboard.shared.GboardSoftKeyFamilyFeature
import dev.jason.gboardpatches.patches.gboard.shared.gboardSoftKeyFamilyFeaturePatch

internal val gboardTopRowCustomKeyboardSoftKeyPatch = gboardSoftKeyFamilyFeaturePatch(
    description = "Apply the selected 25-key custom keyboard profile during SoftKey binding.",
    feature = GboardSoftKeyFamilyFeature.CUSTOM_KEYBOARD,
)
