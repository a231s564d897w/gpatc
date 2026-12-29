package dev.jason.gboardpatches.extension.toprowswipe;

/**
 * Fixed 25-key Latin QWERTY layout used by switchable custom keyboard profiles.
 *
 * Indices are stable and correspond to the configured action order:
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
        String normalized = java.text.Normalizer.normalize(
                label.trim(), java.text.Normalizer.Form.NFKC)
                .toLowerCase(java.util.Locale.ROOT);
        int lineBreak = normalized.indexOf('\n');
        if (lineBreak >= 0) {
            normalized = normalized.substring(0, lineBreak).trim();
        }
        int tab = normalized.indexOf('\t');
        if (tab >= 0) {
            normalized = normalized.substring(0, tab).trim();
        }
        normalized = normalized.replace("\u200b", "").replace("\ufeff", "");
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

    /** Returns the mapped keyboard row, or -1 for an invalid action index. */
    public static int rowForActionIndex(int actionIndex) {
        return actionIndex >= 0 && actionIndex < ACTION_COUNT ? actionIndex / 10 : -1;
    }

    /** Returns the mapped keyboard column, or -1 for an invalid action index. */
    public static int columnForActionIndex(int actionIndex) {
        return actionIndex >= 0 && actionIndex < ACTION_COUNT ? actionIndex % 10 : -1;
    }
}
