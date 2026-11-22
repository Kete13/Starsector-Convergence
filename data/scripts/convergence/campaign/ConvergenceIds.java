package data.scripts.convergence.campaign;

/** String ids shared by scripts, rules.csv and data files. */
public final class ConvergenceIds {

    public static final String MOD_ID = "kete_convergence";
    public static final String FACTION_ID = "convergence";

    /** Key in SectorAPI.getPersistentData() for {@link ConvergenceData}. */
    public static final String PERSISTENT_DATA_KEY = "kete_convergence_data";

    public static final String PORTRAIT_SETS_CSV = "data/config/convergence/portrait_sets.csv";

    // settings.json keys (see data/config/settings.json)
    public static final String SETTING_SPAWN_TEST_ENCOUNTER = "convergence_spawnTestEncounter";
    public static final String SETTING_VERBOSE_LOGGING = "convergence_verboseLogging";

    // memory keys, readable from rules.csv as $entity.<key without $> / $person.<key without $>
    public static final String MEM_ENCOUNTER = "$convergence_encounter";
    public static final String MEM_CAPTAIN_ID = "$convergence_captainId";
    public static final String MEM_CAPTAIN_STAGE = "$convergence_captainStage";
    public static final String MEM_SHIP_STAGE = "$convergence_shipStage";
    public static final String MEM_PERSON_STAGE = "$convergence_stage";
    public static final String MEM_MAKE_HOSTILE = "$makeHostile";

    /** Tag added to the encounter fleet and its star system. */
    public static final String TAG_ENCOUNTER = "convergence_encounter";

    // the prototype encounter's captain
    public static final String TEST_CAPTAIN_ID = "convergence_captain_vera_okonkwo";
    public static final String TEST_PORTRAIT_SET = "vera_okonkwo";

    private ConvergenceIds() {
    }
}
