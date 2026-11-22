// COMPILE-CHECK STUB ONLY - mirrors the Starsector 0.98.5a API signature used by this mod. Not shipped.
package com.fs.starfarer.api.campaign;
import java.util.*;
public interface SectorAPI {
  Map<String,Object> getPersistentData();
  FactionAPI getFaction(String factionId);
  List<FactionAPI> getAllFactions();
  CampaignFleetAPI getPlayerFleet();
  StarSystemAPI getStarSystem(String name);
  List<StarSystemAPI> getStarSystems();
}
