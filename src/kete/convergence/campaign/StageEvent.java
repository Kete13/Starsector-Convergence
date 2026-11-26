package kete.convergence.campaign;

import kete.convergence.AssimilationStage;

/** One stage change in a ship's or captain's history. Saved with the game. */
public class StageEvent {
    public final long timestamp;
    public final AssimilationStage from;
    public final AssimilationStage to;
    public final String reason;

    public StageEvent(long timestamp, AssimilationStage from, AssimilationStage to, String reason) {
        this.timestamp = timestamp;
        this.from = from;
        this.to = to;
        this.reason = reason;
    }

    @Override
    public String toString() {
        return from.key() + " -> " + to.key() + " (" + reason + ")";
    }
}
