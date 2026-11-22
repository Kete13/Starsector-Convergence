// COMPILE-CHECK STUB ONLY - mirrors the Starsector 0.98.5a API signature used by this mod. Not shipped.
package com.fs.starfarer.api.fleet;
import com.fs.starfarer.api.characters.PersonAPI;
public interface FleetMemberAPI {
  String getId();
  void setShipName(String name);
  void setCaptain(PersonAPI commander); PersonAPI getCaptain();
  void setFlagship(boolean isFlagship); boolean isFlagship();
  RepairTrackerAPI getRepairTracker();
  com.fs.starfarer.api.combat.ShipHullSpecAPI getHullSpec();
}
