package data.scripts.convergence.campaign;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.CampaignFleetAPI;
import data.scripts.convergence.core.AssimilationState;
import java.util.Map;

/**
 * Campaign-level container stored in the sector's persistent data, and so
 * written into every save. Everything that must survive save/load lives here
 * (or in memory flags on the fleet and person themselves).
 */
public class ConvergenceData {

    private AssimilationState state = new AssimilationState();

    private boolean encounterCreated = false;

    private CampaignFleetAPI encounterFleet;
    private String encounterLocationName;
    private String encounterCaptainId;
    private String encounterShipMemberId;

    public static ConvergenceData get() {
        Map data = Global.getSector().getPersistentData();
        Object existing = data.get(ConvergenceIds.PERSISTENT_DATA_KEY);
        if (existing instanceof ConvergenceData) {
            ConvergenceData d = (ConvergenceData) existing;
            if (d.state == null) d.state = new AssimilationState();
            return d;
        }
        ConvergenceData created = new ConvergenceData();
        data.put(ConvergenceIds.PERSISTENT_DATA_KEY, created);
        return created;
    }

    public AssimilationState getState() {
        return state;
    }

    public boolean isEncounterCreated() {
        return encounterCreated;
    }

    public void setEncounterCreated(boolean encounterCreated) {
        this.encounterCreated = encounterCreated;
    }

    public CampaignFleetAPI getEncounterFleet() {
        return encounterFleet;
    }

    public void setEncounterFleet(CampaignFleetAPI encounterFleet) {
        this.encounterFleet = encounterFleet;
    }

    public String getEncounterLocationName() {
        return encounterLocationName;
    }

    public void setEncounterLocationName(String encounterLocationName) {
        this.encounterLocationName = encounterLocationName;
    }

    public String getEncounterCaptainId() {
        return encounterCaptainId;
    }

    public void setEncounterCaptainId(String encounterCaptainId) {
        this.encounterCaptainId = encounterCaptainId;
    }

    public String getEncounterShipMemberId() {
        return encounterShipMemberId;
    }

    public void setEncounterShipMemberId(String encounterShipMemberId) {
        this.encounterShipMemberId = encounterShipMemberId;
    }
}
