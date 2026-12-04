package lunalib.lunaSettings;
/** Compile-only stand-in matching LunaLib 2.1.0's @JvmStatic signatures. Not shipped. */
public final class LunaSettings {
    public static Double getDouble(String modId, String fieldId) { return null; }
    public static Float getFloat(String modId, String fieldId) { return null; }
    public static Boolean getBoolean(String modId, String fieldId) { return null; }
    public static Integer getInt(String modId, String fieldId) { return null; }
    public static String getString(String modId, String fieldId) { return null; }
    public static void addSettingsListener(LunaSettingsListener l) {}
    public static boolean hasSettingsListenerOfClass(Class<?> c) { return false; }
}
