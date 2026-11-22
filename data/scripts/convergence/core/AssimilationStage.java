package data.scripts.convergence.core;

/**
 * The four approved assimilation states, shared by ships and captains.
 *
 * Stages are stored as plain String constants rather than a Java enum so that
 * this class compiles under Starsector's built-in (Janino) script compiler and
 * serialises into saves as readable text.
 */
public final class AssimilationStage {

    public static final String ORIGINAL = "ORIGINAL";
    public static final String TAKEN = "TAKEN";
    public static final String BOUND = "BOUND";
    public static final String CONVERGED = "CONVERGED";

    private static final String[] ORDER = new String[] {ORIGINAL, TAKEN, BOUND, CONVERGED};
    private static final String[] DISPLAY = new String[] {
        "Original", "Stage I - The Taken", "Stage II - The Bound", "Stage III - The Converged"
    };

    private AssimilationStage() {
    }

    public static int count() {
        return ORDER.length;
    }

    public static String byIndex(int index) {
        if (index < 0 || index >= ORDER.length) return null;
        return ORDER[index];
    }

    /** @return 0 (Original) to 3 (Converged), or -1 if the value is not a stage. */
    public static int index(String stage) {
        if (stage == null) return -1;
        for (int i = 0; i < ORDER.length; i++) {
            if (ORDER[i].equals(stage)) return i;
        }
        return -1;
    }

    public static boolean isValid(String stage) {
        return index(stage) >= 0;
    }

    /**
     * Lenient parser for debug commands and config files. Accepts stage names
     * ("bound", "the bound"), numbers 0-3 and Roman numerals I-III.
     *
     * @return the canonical stage constant, or null if the text is not a stage.
     */
    public static String parse(String raw) {
        if (raw == null) return null;
        String s = raw.trim().toUpperCase();
        if (s.startsWith("THE ")) s = s.substring(4).trim();
        if (s.startsWith("STAGE ")) s = s.substring(6).trim();
        if (s.length() == 0) return null;

        if (isValid(s)) return s;
        if (s.equals("0") || s.equals("NONE") || s.equals("ORIG")) return ORIGINAL;
        if (s.equals("1") || s.equals("I")) return TAKEN;
        if (s.equals("2") || s.equals("II")) return BOUND;
        if (s.equals("3") || s.equals("III")) return CONVERGED;
        return null;
    }

    /** Next stage, clamped at Converged. */
    public static String next(String stage) {
        int i = index(stage);
        if (i < 0) return TAKEN;
        return ORDER[Math.min(i + 1, ORDER.length - 1)];
    }

    /** Previous stage, clamped at Original. */
    public static String previous(String stage) {
        int i = index(stage);
        if (i <= 0) return ORIGINAL;
        return ORDER[i - 1];
    }

    public static String displayName(String stage) {
        int i = index(stage);
        if (i < 0) return "Unknown";
        return DISPLAY[i];
    }

    public static boolean isAssimilated(String stage) {
        return index(stage) > 0;
    }
}
