package kete.convergence.research;

import com.fs.starfarer.api.characters.PersonAPI;
import kete.convergence.AssimilationStage;

/** A captain recovered from a Convergence ship: catatonic, not yet an officer. Saved with the game. */
public class WovenCaptain {
    public final PersonAPI person;
    public final String identityId;
    public final AssimilationStage stage;
    /** The ship they were woven into, for the record. */
    public final String fromShip;
    /** When this captain went into rehabilitation at the Academy (0: not yet, or an older save's batch). */
    public long rehabSince;
    /**
     * How rehabilitation ends for them: fit, dead, mad or broken (despair). Decided
     * when they go in, so reloading at collection doesn't change it.
     */
    public String rehabOutcome;
    /** Severed crew (CCC) to recover when this captain's batch is collected; rolled at hand-over. */
    public int crewOnCollect;

    public static final String FIT = "fit", DEAD = "dead", MAD = "mad", BROKEN = "broken";

    public WovenCaptain(PersonAPI person, String identityId, AssimilationStage stage, String fromShip) {
        this.person = person;
        this.identityId = identityId;
        this.stage = stage;
        this.fromShip = fromShip;
    }
}
