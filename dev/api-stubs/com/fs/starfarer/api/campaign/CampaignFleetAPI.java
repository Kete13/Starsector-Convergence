// COMPILE-CHECK STUB ONLY - mirrors the Starsector 0.98.5a API signature used by this mod. Not shipped.
package com.fs.starfarer.api.campaign;
import com.fs.starfarer.api.characters.PersonAPI;
import com.fs.starfarer.api.fleet.FleetDataAPI;
public interface CampaignFleetAPI extends SectorEntityToken {
  FleetDataAPI getFleetData();
  void setCommander(PersonAPI commander);
  PersonAPI getCommander();
  void setNoFactionInName(boolean noFactionInName);
  void setTransponderOn(boolean transponderOn);
  void addAssignment(FleetAssignment assignment, SectorEntityToken target, float maxDurationInDays, String actionText);
  void forceSync();
  boolean isAlive();
  void despawn();
}
