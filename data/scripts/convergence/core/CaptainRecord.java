package data.scripts.convergence.core;

import java.io.Serializable;

/** Persistent per-captain state: the fixed original identity plus the current stage. */
public class CaptainRecord implements Serializable {

    private static final long serialVersionUID = 1L;

    private final CaptainIdentity identity;
    private String stage;
    private String previousStage;
    private int transitions;

    public CaptainRecord(CaptainIdentity identity, String stage) {
        if (identity == null) throw new IllegalArgumentException("identity is required");
        this.identity = identity;
        this.stage = AssimilationStage.isValid(stage) ? stage : AssimilationStage.ORIGINAL;
        this.previousStage = null;
        this.transitions = 0;
    }

    public CaptainIdentity getIdentity() {
        return identity;
    }

    public String getId() {
        return identity.getId();
    }

    public String getStage() {
        return stage;
    }

    public String getPreviousStage() {
        return previousStage;
    }

    public int getTransitions() {
        return transitions;
    }

    /** @return true if the stage actually changed. */
    boolean setStage(String newStage) {
        if (!AssimilationStage.isValid(newStage)) {
            throw new IllegalArgumentException("Not an assimilation stage: " + newStage);
        }
        if (newStage.equals(stage)) return false;
        previousStage = stage;
        stage = newStage;
        transitions++;
        return true;
    }
}
