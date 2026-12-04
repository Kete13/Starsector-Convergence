package kete.convergence.world;

import com.fs.starfarer.api.campaign.CampaignFleetAPI;
import com.fs.starfarer.api.characters.PersonAPI;
import kete.convergence.AssimilationStage;

/** One live Convergence fleet the manager looks after. Saved with the game. */
public class TrackedFleet {
    public final CampaignFleetAPI fleet;
    public final FleetKind kind;
    public final PersonAPI captain;
    public final String identityId;
    public final AssimilationStage captainStage;

    /** Impostors start disguised; everything else starts revealed. */
    public boolean disguised;
    /** The one-off sensor check has been made (impostors only). */
    public boolean detectionRolled;
    /** Impostor has been told to close on the player. */
    public boolean closing;

    public TrackedFleet(CampaignFleetAPI fleet, FleetKind kind, PersonAPI captain, String identityId,
                        AssimilationStage captainStage, boolean disguised) {
        this.fleet = fleet;
        this.kind = kind;
        this.captain = captain;
        this.identityId = identityId;
        this.captainStage = captainStage;
        this.disguised = disguised;
    }
}
