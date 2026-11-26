package kete.convergence.campaign;

import kete.convergence.AssimilationStage;

import java.util.ArrayList;
import java.util.List;

/**
 * A specific, recoverable person. Keeps who they were before assimilation so
 * that rescue can restore their name, history and original portrait.
 *
 * portraitSetId links to a row in captain_identities.csv; it may be null for a
 * victim who has no dedicated stage portraits yet.
 */
public class CaptainIdentity {
    public final String identityId;
    public String portraitSetId;
    public String personId;

    public String originalFirstName;
    public String originalLastName;
    /** Portrait the person had before assimilation, if known. Restored on recovery. */
    public String originalPortrait;
    /** Where they came from, e.g. "Survey captain, missing near Tia-Tangeri". */
    public String origin;

    public AssimilationStage stage = AssimilationStage.ORIGINAL;
    public final List<StageEvent> history = new ArrayList<>();

    public CaptainIdentity(String identityId) {
        this.identityId = identityId;
    }
}
