// COMPILE-CHECK STUB ONLY - mirrors the Starsector 0.98.5a API signature used by this mod. Not shipped.
package com.fs.starfarer.api.campaign;
import java.util.List;
public interface LocationAPI {
  String getName();
  void addEntity(SectorEntityToken entity);
  SectorEntityToken createToken(float x, float y);
  boolean hasTag(String tag);
  org.lwjgl.util.vector.Vector2f getLocation();
  List<PlanetAPI> getPlanets();
}
