// COMPILE-CHECK STUB ONLY - mirrors the Starsector 0.98.5a API signature used by this mod. Not shipped.
package com.fs.starfarer.api;
public interface SettingsAPI {
  org.json.JSONArray getMergedSpreadsheetDataForMod(String idColumn, String path, String masterMod) throws java.io.IOException, org.json.JSONException;
  void loadTexture(String filename) throws java.io.IOException;
  boolean doesVariantExist(String variantId);
  boolean optBoolean(String key, boolean defaultValue);
}
