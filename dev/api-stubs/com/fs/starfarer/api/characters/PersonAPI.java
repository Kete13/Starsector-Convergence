// COMPILE-CHECK STUB ONLY - mirrors the Starsector 0.98.5a API signature used by this mod. Not shipped.
package com.fs.starfarer.api.characters;
import com.fs.starfarer.api.campaign.rules.MemoryAPI;
public interface PersonAPI {
  void setId(String id); String getId();
  void setFaction(String factionId);
  void setName(FullName name); FullName getName();
  void setRankId(String rank); void setPostId(String postId);
  void setPersonality(String personality);
  MutableCharacterStatsAPI getStats();
  void setPortraitSprite(String portraitSprite); String getPortraitSprite();
  MemoryAPI getMemoryWithoutUpdate();
}
