package dev.jason.gboardpatches.extension.toprowswipe;

/**
 * Fixed 25-key Latin QWERTY action layout for the restored Swipeable Top Row.
 *
 * Indices are stable and correspond to the action list:
 * Q-P (0-9), A-L plus Ñ (10-19), and X-N (20-24).
 */
public final class GboardTopRowSwipeKeyLayout {
    public static final int ACTION_COUNT = 25;

    private static final String[] LABELS = {
            "q", "w", "e", "r", "t", "y", "u", "i", "o", "p",
            "a", "s", "d", "f", "g", "h", "j", "k", "l", "ñ",
            "x", "c", "v", "b", "n"
    };

    private GboardTopRowSwipeKeyLayout() {
    }

    /** Returns the action index for a mapped Latin key label, or -1 if unmapped. */
    public static int indexForLabel(String label) {
        if (label == null) return -1;
        String normalized = label.trim().toLowerCase(java.util.Locale.ROOT);
        if (normalized.length() != 1) return -1;
        for (int index = 0; index < LABELS.length; index++) {
            if (LABELS[index].equals(normalized)) return index;
        }
        return -1;
    }

    /** Returns the canonical lowercase label, or null for an invalid index. */
    public static String labelAt(int actionIndex) {
        return actionIndex >= 0 && actionIndex < LABELS.length ? LABELS[actionIndex] : null;
    }

    /** Horizontal stock/custom page toggling is limited to Q-P. */
    public static boolean isSwipeToggleKey(int actionIndex) {
        return actionIndex >= 0 && actionIndex < 10;
    }
}
