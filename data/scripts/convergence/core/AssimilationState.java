package data.scripts.convergence.core;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * All persistent assimilation data for one campaign. Stored in the sector's
 * persistent data, so it is written into the save by Starsector.
 *
 * Captain and ship stages are deliberately independent: nothing in this class
 * changes one when the other changes.
 *
 * No Starsector API types are referenced here, so the class can be unit tested
 * outside the game (see dev/).
 */
public class AssimilationState implements Serializable {

    private static final long serialVersionUID = 1L;

    /** captain identity id -> CaptainRecord */
    private final Map captains = new HashMap();
    /** fleet member id -> ShipRecord */
    private final Map ships = new HashMap();

    // ---- captains -------------------------------------------------------

    /**
     * Registers a captain. If a captain with the same identity id already
     * exists, the existing record (and its original identity) is kept and
     * returned unchanged; identities are never overwritten.
     */
    public CaptainRecord registerCaptain(CaptainIdentity identity, String initialStage) {
        CaptainRecord existing = (CaptainRecord) captains.get(identity.getId());
        if (existing != null) return existing;
        CaptainRecord record = new CaptainRecord(identity, initialStage);
        captains.put(identity.getId(), record);
        return record;
    }

    public CaptainRecord getCaptain(String identityId) {
        return (CaptainRecord) captains.get(identityId);
    }

    public boolean hasCaptain(String identityId) {
        return captains.containsKey(identityId);
    }

    /**
     * @return true if the stage changed.
     * @throws IllegalArgumentException for an unknown captain or invalid stage.
     */
    public boolean setCaptainStage(String identityId, String stage) {
        CaptainRecord record = getCaptain(identityId);
        if (record == null) throw new IllegalArgumentException("Unknown captain: " + identityId);
        return record.setStage(stage);
    }

    public List getCaptainIds() {
        List ids = new ArrayList(captains.keySet());
        Collections.sort(ids);
        return ids;
    }

    // ---- ships ----------------------------------------------------------

    public ShipRecord registerShip(String memberId, String hullId, String originalShipName, String initialStage) {
        ShipRecord existing = (ShipRecord) ships.get(memberId);
        if (existing != null) return existing;
        ShipRecord record = new ShipRecord(memberId, hullId, originalShipName, initialStage);
        ships.put(memberId, record);
        return record;
    }

    public ShipRecord getShip(String memberId) {
        return (ShipRecord) ships.get(memberId);
    }

    public boolean hasShip(String memberId) {
        return ships.containsKey(memberId);
    }

    public boolean setShipStage(String memberId, String stage) {
        ShipRecord record = getShip(memberId);
        if (record == null) throw new IllegalArgumentException("Unknown ship: " + memberId);
        return record.setStage(stage);
    }

    /**
     * Moves a ship record to a new fleet member id, keeping its stage and
     * original name. Used when a debug respawn recreates the same vessel.
     */
    public ShipRecord rekeyShip(String oldMemberId, String newMemberId) {
        ShipRecord record = (ShipRecord) ships.remove(oldMemberId);
        if (record == null) return null;
        record.setMemberId(newMemberId);
        ships.put(newMemberId, record);
        return record;
    }

    public List getShipIds() {
        List ids = new ArrayList(ships.keySet());
        Collections.sort(ids);
        return ids;
    }

    // ---- reporting --------------------------------------------------------

    public List describe() {
        List lines = new ArrayList();
        lines.add("Captains: " + captains.size());
        for (Iterator it = getCaptainIds().iterator(); it.hasNext();) {
            CaptainRecord c = getCaptain((String) it.next());
            lines.add("  " + c.getIdentity() + " - " + AssimilationStage.displayName(c.getStage())
                    + " (transitions: " + c.getTransitions() + ")");
        }
        lines.add("Ships: " + ships.size());
        for (Iterator it = getShipIds().iterator(); it.hasNext();) {
            ShipRecord s = getShip((String) it.next());
            lines.add("  " + s.getOriginalShipName() + " (" + s.getHullId() + ", member " + s.getMemberId()
                    + ") - " + AssimilationStage.displayName(s.getStage())
                    + " (transitions: " + s.getTransitions() + ")");
        }
        return lines;
    }
}
