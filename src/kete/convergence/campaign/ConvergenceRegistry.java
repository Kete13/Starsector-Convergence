package kete.convergence.campaign;

import com.fs.starfarer.api.Global;
import kete.convergence.ConvIds;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * All Convergence state that has to survive saving and loading.
 * Stored in the sector's persistent data, so it contains only plain data
 * (ids and strings), never live game objects.
 */
public class ConvergenceRegistry {
    /** Fleet member id to ship record. */
    private final Map<String, ShipRecord> ships = new LinkedHashMap<>();
    /** Identity id to captain identity. */
    private final Map<String, CaptainIdentity> captains = new LinkedHashMap<>();
    /** Person id to identity id, for looking up whoever is in a ship's chair. */
    private final Map<String, String> identityByPerson = new LinkedHashMap<>();

    private int nextGeneratedId = 1;

    public static ConvergenceRegistry get() {
        Map<String, Object> data = Global.getSector().getPersistentData();
        Object o = data.get(ConvIds.REGISTRY_KEY);
        if (o instanceof ConvergenceRegistry) return (ConvergenceRegistry) o;
        ConvergenceRegistry r = new ConvergenceRegistry();
        data.put(ConvIds.REGISTRY_KEY, r);
        return r;
    }

    public ShipRecord getShip(String memberId) {
        return ships.get(memberId);
    }

    public void putShip(ShipRecord r) {
        ships.put(r.memberId, r);
    }

    public Map<String, ShipRecord> ships() {
        return ships;
    }

    public CaptainIdentity getCaptain(String identityId) {
        return captains.get(identityId);
    }

    public CaptainIdentity getCaptainForPerson(String personId) {
        String id = identityByPerson.get(personId);
        return id == null ? null : captains.get(id);
    }

    public void putCaptain(CaptainIdentity c) {
        captains.put(c.identityId, c);
        if (c.personId != null) identityByPerson.put(c.personId, c.identityId);
    }

    public void linkPerson(CaptainIdentity c, String personId) {
        if (c.personId != null) identityByPerson.remove(c.personId);
        c.personId = personId;
        if (personId != null) identityByPerson.put(personId, c.identityId);
    }

    public Map<String, CaptainIdentity> captains() {
        return captains;
    }

    /** Unique id for a victim who is not one of the authored identities. */
    public String generateIdentityId() {
        return "conv_victim_" + (nextGeneratedId++);
    }
}
