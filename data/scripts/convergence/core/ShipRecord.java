package data.scripts.convergence.core;

import java.io.Serializable;

/**
 * Persistent per-ship state, keyed by the fleet member id (which Starsector
 * keeps stable across saves). The hull id is recorded so the original vessel
 * can always be identified, whatever its stage.
 */
public class ShipRecord implements Serializable {

    private static final long serialVersionUID = 1L;

    private String memberId;
    private final String hullId;
    private final String originalShipName;
    private String stage;
    private String previousStage;
    private int transitions;

    public ShipRecord(String memberId, String hullId, String originalShipName, String stage) {
        if (memberId == null || memberId.length() == 0) {
            throw new IllegalArgumentException("Ship record needs a fleet member id");
        }
        this.memberId = memberId;
        this.hullId = hullId;
        this.originalShipName = originalShipName;
        this.stage = AssimilationStage.isValid(stage) ? stage : AssimilationStage.ORIGINAL;
    }

    public String getMemberId() {
        return memberId;
    }

    void setMemberId(String memberId) {
        this.memberId = memberId;
    }

    public String getHullId() {
        return hullId;
    }

    public String getOriginalShipName() {
        return originalShipName;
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
