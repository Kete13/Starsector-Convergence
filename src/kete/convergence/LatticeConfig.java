package kete.convergence;

import com.fs.starfarer.api.Global;
import org.apache.log4j.Logger;
import org.json.JSONObject;

import java.util.EnumMap;
import java.util.Map;

/** Values from data/config/convergence/lattice.json: stage hullmods, hybrids and Convergence captains. */
public final class LatticeConfig {
    /** Minimum crew required, as a multiple of the hull's own, for every lattice state (taken, bound, converged, hybrid). */
    public static final float MIN_CREW_MULT = 0.5f;

    private static final Logger log = Global.getLogger(LatticeConfig.class);
    public static final String PATH = "data/config/convergence/lattice.json";

    /** One stage's lattice. Percent values are percent; fractions are 0..1. */
    public static final class Stage {
        public float hullRegenPerSecond, reserve, armorRegenPerSecond, repairRatePercent;
        public float explosionDamageMult, explosionRadiusMult;
        public float maxCRPenalty, suppliesPercent, peakTimePercent, crDecayPercent, crewLossPercent, weaponMalfunctionChance;

        Stage(float hullRegen, float reserveFraction, float armorRegen, float repair, float explDmg, float explRad,
              float maxCR, float supplies, float peak, float crDecay, float crew, float malfunction) {
            hullRegenPerSecond = hullRegen;
            reserve = reserveFraction;
            armorRegenPerSecond = armorRegen;
            repairRatePercent = repair;
            explosionDamageMult = explDmg;
            explosionRadiusMult = explRad;
            maxCRPenalty = maxCR;
            suppliesPercent = supplies;
            peakTimePercent = peak;
            crDecayPercent = crDecay;
            crewLossPercent = crew;
            weaponMalfunctionChance = malfunction;
        }

        void read(JSONObject j) {
            if (j == null) return;
            hullRegenPerSecond = (float) j.optDouble("hullRegenPerSecond", hullRegenPerSecond);
            reserve = (float) j.optDouble("reserve", reserve);
            armorRegenPerSecond = (float) j.optDouble("armorRegenPerSecond", armorRegenPerSecond);
            repairRatePercent = (float) j.optDouble("repairRatePercent", repairRatePercent);
            explosionDamageMult = (float) j.optDouble("explosionDamageMult", explosionDamageMult);
            explosionRadiusMult = (float) j.optDouble("explosionRadiusMult", explosionRadiusMult);
            maxCRPenalty = (float) j.optDouble("maxCRPenalty", maxCRPenalty);
            suppliesPercent = (float) j.optDouble("suppliesPercent", suppliesPercent);
            peakTimePercent = (float) j.optDouble("peakTimePercent", peakTimePercent);
            crDecayPercent = (float) j.optDouble("crDecayPercent", crDecayPercent);
            crewLossPercent = (float) j.optDouble("crewLossPercent", crewLossPercent);
            weaponMalfunctionChance = (float) j.optDouble("weaponMalfunctionChance", weaponMalfunctionChance);
        }
    }

    public static final Map<AssimilationStage, Stage> stages = new EnumMap<>(AssimilationStage.class);

    static {
        stages.put(AssimilationStage.TAKEN, new Stage(0.18f, 0.33f, 0.6f, 25f, 1.5f, 1.25f, 0.40f, 75f, -30f, 75f, 37.5f, 0.015f));
        stages.put(AssimilationStage.BOUND, new Stage(0.36f, 0.66f, 1.2f, 50f, 2.5f, 1.5f, 0.50f, 150f, -52.5f, 150f, 75f, 0.045f));
        stages.put(AssimilationStage.CONVERGED, new Stage(0.6f, 1f, 1.8f, 100f, 4f, 2f, 0.60f, 300f, -75f, 300f, 150f, 0.075f));
    }

    /** NPC Convergence ships only: their shields take this fraction more damage. */
    public static float npcShieldWeakness = 0.25f;

    // hybrids (Symbiotic Lattice)
    public static float hybridHullRegenPerSecond = 0.12f;
    public static float hybridReserve = 1f;
    public static float hybridArmorRegenPerSecond = 0.3f;
    public static float hybridArmorPercent = 5f;
    public static float hybridFluxDissipationPercent = 25f;

    // The lattice reserve (LatticeReserve): stage sizes are each Stage's "reserve", Severed ships' is hybridReserve
    /** Multiplier on the ship's CR recovery rate for refilling the reserve between battles. */
    public static float reserveRecoveryMult = 1f;
    /** Restoring the whole armour grid costs this fraction of maximum hull from the reserve. */
    public static float reserveArmorCost = 0.5f;
    /** The lattice's combat bonuses are multiplied by this once the reserve runs dry. */
    public static float reserveStarvedBonusMult = 0.7f;

    // Convergence weapons (built into Bound and Converged hulls): extra hull and armour damage, and a burn
    /** Damage multiplier on hits that reach armour or hull (shield hits are unchanged). */
    public static float weaponHullArmorMult = 1.25f;
    /** Burn applied by each such hit: this fraction of the hit's damage again, spread over the duration. */
    public static float weaponBurnFraction = 0.4f;
    public static float weaponBurnSeconds = 5f;
    /** Burns on one target are capped at this multiple of the largest single burn. */
    public static float weaponBurnStackCap = 4f;

    /** Peak performance time added to the first three stages, in seconds (applies whether or not the lattice is tended). */
    public static float stagePeakTimeBonusSeconds = 300f;

    // captains
    public static String captainPersonality = "reckless";
    public static int levelTaken = 1;
    public static int levelBound = 3;
    public static int levelConverged = 5;
    public static boolean neverRetreat = true;
    /** Share (0..1) of the lattice's other penalties a freed captain's Lattice Rapport removes; the CR penalty is removed outright. */
    public static float freedMitigation = 0.4f;

    private LatticeConfig() {}

    public static Stage stage(AssimilationStage st) {
        Stage s = stages.get(st);
        return s != null ? s : stages.get(AssimilationStage.TAKEN);
    }

    public static int captainLevel(AssimilationStage st) {
        switch (st) {
            case CONVERGED: return levelConverged;
            case BOUND: return levelBound;
            default: return levelTaken;
        }
    }

    public static void load() {
        try {
            JSONObject j = Global.getSettings().getMergedJSONForMod(PATH, ConvIds.MOD_ID);
            JSONObject st = j.optJSONObject("stages");
            if (st != null) {
                for (Map.Entry<AssimilationStage, Stage> e : stages.entrySet()) e.getValue().read(st.optJSONObject(e.getKey().key()));
            }
            JSONObject h = j.optJSONObject("hybrid");
            if (h != null) {
                hybridHullRegenPerSecond = (float) h.optDouble("hullRegenPerSecond", hybridHullRegenPerSecond);
                hybridReserve = (float) h.optDouble("reserve", hybridReserve);
                hybridArmorRegenPerSecond = (float) h.optDouble("armorRegenPerSecond", hybridArmorRegenPerSecond);
                hybridArmorPercent = (float) h.optDouble("armorPercent", hybridArmorPercent);
                hybridFluxDissipationPercent = (float) h.optDouble("fluxDissipationPercent", hybridFluxDissipationPercent);
            }
            npcShieldWeakness = (float) j.optDouble("npcShieldWeakness", npcShieldWeakness);
            JSONObject rv = j.optJSONObject("reserve");
            if (rv != null) {
                reserveRecoveryMult = (float) rv.optDouble("recoveryMult", reserveRecoveryMult);
                reserveArmorCost = (float) rv.optDouble("armorCost", reserveArmorCost);
                reserveStarvedBonusMult = (float) rv.optDouble("starvedBonusMult", reserveStarvedBonusMult);
            }
            JSONObject w = j.optJSONObject("weapons");
            if (w != null) {
                weaponHullArmorMult = (float) w.optDouble("hullArmorDamageMult", weaponHullArmorMult);
                weaponBurnFraction = (float) w.optDouble("burnFraction", weaponBurnFraction);
                weaponBurnSeconds = (float) w.optDouble("burnSeconds", weaponBurnSeconds);
                weaponBurnStackCap = (float) w.optDouble("burnStackCap", weaponBurnStackCap);
            }
            stagePeakTimeBonusSeconds = (float) j.optDouble("stagePeakTimeBonusSeconds", stagePeakTimeBonusSeconds);
            JSONObject sc = j.optJSONObject("severedCrew");
            if (sc != null) {
                for (kete.convergence.research.SeveredCrew.Dept d : kete.convergence.research.SeveredCrew.Dept.values()) {
                    String k = d.name().toLowerCase(java.util.Locale.ROOT);
                    if (sc.has(k)) kete.convergence.research.SeveredCrew.DEPT_VALUES.put(d, (float) sc.optDouble(k));
                }
            }
            JSONObject c = j.optJSONObject("captains");
            if (c != null) {
                captainPersonality = c.optString("personality", captainPersonality);
                levelTaken = c.optInt("levelTaken", levelTaken);
                levelBound = c.optInt("levelBound", levelBound);
                levelConverged = c.optInt("levelConverged", levelConverged);
                neverRetreat = c.optBoolean("neverRetreat", neverRetreat);
                freedMitigation = Math.max(0f, Math.min(1f, (float) c.optDouble("freedMitigation", freedMitigation)));
            }
        } catch (Exception ex) {
            log.error("Convergence: could not load " + PATH + ", using defaults", ex);
            kete.convergence.Guard.notice("config:" + PATH, "The Convergence couldn't read " + PATH + " and is using its default lattice settings. "
                    + "Details are in starsector.log.");
        }
    }
}
