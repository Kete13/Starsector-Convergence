// COMPILE-CHECK STUB ONLY - mirrors the Starsector 0.98.5a API signature used by this mod. Not shipped.
package com.fs.starfarer.api;
import com.fs.starfarer.api.campaign.CampaignFleetAPI;
import com.fs.starfarer.api.characters.PersonAPI;
import com.fs.starfarer.api.fleet.*;
public interface FactoryAPI {
  PersonAPI createPerson();
  CampaignFleetAPI createEmptyFleet(String factionId, String name, boolean aiMode);
  FleetMemberAPI createFleetMember(FleetMemberType type, String variantOrWingId);
}
