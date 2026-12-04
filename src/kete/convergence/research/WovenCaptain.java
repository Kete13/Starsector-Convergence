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

    public WovenCaptain(PersonAPI person, String identityId, AssimilationStage stage, String fromShip) {
        this.person = person;
        this.identityId = identityId;
        this.stage = stage;
        this.fromShip = fromShip;
    }
}
