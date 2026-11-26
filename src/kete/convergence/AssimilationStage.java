package kete.convergence;

/**
 * The four assimilation states. Ships and captains each carry their own stage;
 * neither one changes the other.
 */
public enum AssimilationStage {
    ORIGINAL(0, "", "Original"),
    TAKEN(1, "I", "The Taken"),
    BOUND(2, "II", "The Bound"),
    CONVERGED(3, "III", "The Converged");

    public final int level;
    public final String numeral;
    public final String displayName;

    AssimilationStage(int level, String numeral, String displayName) {
        this.level = level;
        this.numeral = numeral;
        this.displayName = displayName;
    }

    /** Short lowercase key used in data files and debug commands. */
    public String key() {
        return name().toLowerCase();
    }

    public AssimilationStage next() {
        return this == CONVERGED ? CONVERGED : values()[ordinal() + 1];
    }

    public AssimilationStage previous() {
        return this == ORIGINAL ? ORIGINAL : values()[ordinal() - 1];
    }

    /** Parses "taken", "2", "ii" etc. Returns null if not recognised. */
    public static AssimilationStage parse(String s) {
        if (s == null) return null;
        String t = s.trim().toLowerCase();
        for (AssimilationStage st : values()) {
            if (t.equals(st.key()) || t.equals(String.valueOf(st.level))
                    || (!st.numeral.isEmpty() && t.equals(st.numeral.toLowerCase()))) {
                return st;
            }
        }
        return null;
    }
}
