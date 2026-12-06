package kete.convergence;

public final class ConvIds {
    private ConvIds() {}

    public static final String MOD_ID = "convergence";
    public static final String FACTION = "convergence";

    public static final String STAGE_HULLS_CSV = "data/config/convergence/stage_hulls.csv";
    public static final String CAPTAIN_IDENTITIES_CSV = "data/config/convergence/captain_identities.csv";

    public static final String REGISTRY_KEY = "convergence_registry";

    /** Stage hullmod ids, indexed by stage level (index 0 unused). */
    public static final String[] LATTICE_MODS = {null, "conv_lattice_1", "conv_lattice_2", "conv_lattice_3"};

    /** Suffix vanilla appends to the hull id of a default D-hull. */
    public static final String D_HULL_SUFFIX = "_default_D";

    /** Captain Ilyra Sable's personal Severed Onslaught, and its name. */
    public static final String VIGIL_HULL = "conv_unbroken_vigil";
    public static final String VIGIL_NAME = "Unbroken Vigil";
}
