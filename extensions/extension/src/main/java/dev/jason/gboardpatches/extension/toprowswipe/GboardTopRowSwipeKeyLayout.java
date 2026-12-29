package dev.jason.gboardpatches.extension.toprowswipe;

/**
 * Fixed 27-key Latin QWERTY layout used by switchable custom keyboard profiles.
 *
 * New profiles follow physical keyboard row order: Q-P (0-9), A-Ñ (10-19),
 * and Z-M (20-26). Legacy 25-action profiles keep their original X-N mapping.
 */
public final class GboardTopRowSwipeKeyLayout {
    public static final int ACTION_COUNT = 27;
    public static final int LEGACY_ACTION_COUNT = 25;

    private static final String[] LABELS = {
            "q", "w", "e", "r", "t", "y", "u", "i", "o", "p",
            "a", "s", "d", "f", "g", "h", "j", "k", "l", "ñ",
            "z", "x", "c", "v", "b", "n", "m"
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

    /** Maps a new-layout label to its unchanged slot in a legacy 25-action profile. */
    public static int legacyActionIndexForLabel(String label) {
        int actionIndex = indexForLabel(label);
        if (actionIndex < 0) return -1;
        if (actionIndex < 20) return actionIndex;
        if (actionIndex >= 21 && actionIndex <= 25) return actionIndex - 1;
        return -1;
    }

    /** Returns the original physical label stored at a legacy profile action index. */
    public static String legacyLabelAt(int actionIndex) {
        if (actionIndex < 0 || actionIndex >= LEGACY_ACTION_COUNT) return null;
        return LABELS[actionIndex < 20 ? actionIndex : actionIndex + 1];
    }

    /**
     * Gboard 18.8.3 SoftKeyDef.d IDs accepted by the existing English-QWERTY patch.
     * The Ñ key is handled separately because it is not part of the A-Z allowlist.
     */
    public static boolean isEnglishQwertyKeyId(int keyViewId) {
        switch (keyViewId) {
            case 0x7f0b17df:
            case 0x7f0b17ee:
            case 0x7f0b17f0:
            case 0x7f0b17f7:
            case 0x7f0b17fb:
            case 0x7f0b180e:
            case 0x7f0b1810:
            case 0x7f0b181b:
            case 0x7f0b1820:
            case 0x7f0b1831:
            case 0x7f0b1833:
            case 0x7f0b1837:
            case 0x7f0b183b:
            case 0x7f0b183f:
            case 0x7f0b1848:
            case 0x7f0b185d:
            case 0x7f0b185f:
            case 0x7f0b1860:
            case 0x7f0b1865:
            case 0x7f0b186e:
            case 0x7f0b1878:
            case 0x7f0b188b:
            case 0x7f0b188d:
            case 0x7f0b1890:
            case 0x7f0b1891:
            case 0x7f0b1895:
            case 0x7f0b18bc:
            case 0x7f0b18cc:
            case 0x7f0b18d1:
            case 0x7f0b18df:
            case 0x7f0b18ed:
            case 0x7f0b1903:
            case 0x7f0b1907:
            case 0x7f0b1916:
            case 0x7f0b191c:
            case 0x7f0b192d:
            case 0x7f0b1931:
            case 0x7f0b1939:
            case 0x7f0b1946:
            case 0x7f0b194d:
            case 0x7f0b1959:
            case 0x7f0b196f:
            case 0x7f0b1976:
            case 0x7f0b197a:
            case 0x7f0b1985:
            case 0x7f0b19ad:
            case 0x7f0b19ce:
            case 0x7f0b19e3:
            case 0x7f0b19e6:
            case 0x7f0b19eb:
            case 0x7f0b19ee:
            case 0x7f0b19f5:
                return true;
            default:
                return false;
        }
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
