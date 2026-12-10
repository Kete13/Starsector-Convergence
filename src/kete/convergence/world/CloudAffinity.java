package kete.convergence.world;

import com.fs.starfarer.api.campaign.CampaignFleetAPI;
import kete.convergence.ConvIds;

/** Identify the actual faction, including ships whose transponders are still disguised. */
public final class CloudAffinity {
    private CloudAffinity() {}
    public static boolean isConverged(CampaignFleetAPI fleet) {
        return fleet != null && ((fleet.getFaction() != null && ConvIds.FACTION.equals(fleet.getFaction().getId()))
                || fleet.getMemoryWithoutUpdate().getBoolean(FleetBuilder.MEM_CONVERGENCE));
    }
    /** Cancel only nebula visibility penalties while in Convergence gas, including overlapping natural nebulae. */
    public static void ignoreCloudSensors(CampaignFleetAPI fleet) {
        if (!isConverged(fleet)) return;
        java.util.Set<String> seen = new java.util.HashSet<>();
        float counter = 1f;
        if (fleet.getContainingLocation() != null) {
            for (com.fs.starfarer.api.campaign.CampaignTerrainAPI t : fleet.getContainingLocation().getTerrainCopy()) {
                if (t.getPlugin() instanceof com.fs.starfarer.api.impl.campaign.terrain.NebulaTerrainPlugin
                        && !(t.getPlugin() instanceof MistTerrain) && t.getPlugin().containsEntity(fleet)) {
                    com.fs.starfarer.api.impl.campaign.terrain.NebulaTerrainPlugin n =
                            (com.fs.starfarer.api.impl.campaign.terrain.NebulaTerrainPlugin)t.getPlugin();
                    if (seen.add(n.getModId())) counter /= com.fs.starfarer.api.impl.campaign.terrain.NebulaTerrainPlugin.VISIBLITY_MULT;
                }
            }
        }
        if (counter > 1f) fleet.getStats().addTemporaryModMult(0.1f,"conv_cloud_sight","Convergence cloud sight",counter,
                fleet.getStats().getDetectedRangeMod());
        else {
            fleet.getStats().removeTemporaryMod("conv_cloud_sight");
            fleet.getStats().getDetectedRangeMod().unmodify("conv_cloud_sight");
        }
    }
}
