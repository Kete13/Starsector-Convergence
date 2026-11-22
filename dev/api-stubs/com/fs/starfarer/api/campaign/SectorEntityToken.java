// COMPILE-CHECK STUB ONLY - mirrors the Starsector 0.98.5a API signature used by this mod. Not shipped.
package com.fs.starfarer.api.campaign;
import com.fs.starfarer.api.campaign.rules.MemoryAPI;
public interface SectorEntityToken {
  org.lwjgl.util.vector.Vector2f getLocation();
  float getRadius();
  void setLocation(float x, float y);
  LocationAPI getContainingLocation();
  MemoryAPI getMemoryWithoutUpdate();
  void addTag(String tag);
  String getName();
}
