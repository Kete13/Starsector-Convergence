package kete.convergence.campaign;

import java.util.ArrayList;
import java.util.List;

/**
 * What the Convergence remembers about one ship: which hull it originally was,
 * its original name, and every stage change. The current stage itself is read
 * from the hull (see ShipAssimilation), so the two can never disagree.
 */
public class ShipRecord {
    public final String memberId;
    public final String originalBaseHullId;
    public final String originalShipName;
    /** Where the ship came from, e.g. "Hegemony patrol, Jangala". Free text for now. */
    public String origin;
    public final List<StageEvent> history = new ArrayList<>();

    public ShipRecord(String memberId, String originalBaseHullId, String originalShipName) {
        this.memberId = memberId;
        this.originalBaseHullId = originalBaseHullId;
        this.originalShipName = originalShipName;
    }
}
