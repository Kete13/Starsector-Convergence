package kete.convergence;

import com.fs.starfarer.api.Global;
import kete.convergence.research.ResearchConfig;
import kete.convergence.world.FleetBuilder;
import kete.convergence.world.FleetKind;
import kete.convergence.world.SettledSpace;
import kete.convergence.world.SpawnConfig;
import lunalib.lunaSettings.LunaSettings;
import lunalib.lunaSettings.LunaSettingsListener;
import org.apache.log4j.Logger;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Reads the LunaLib settings menu (data/config/LunaSettings.csv) into SpawnConfig
 * and ResearchConfig. Only loaded when LunaLib is enabled (see LunaBridge).
 * Field ids must match tools/generate_luna_settings.py.
 */
public final class LunaOverrides implements LunaSettingsListener {
    private static final Logger log = Global.getLogger(LunaOverrides.class);
    private static final String MOD = ConvIds.MOD_ID;

    static void listen() {
        if (!LunaSettings.hasSettingsListenerOfClass(LunaOverrides.class)) {
            LunaSettings.addSettingsListener(new LunaOverrides());
        }
    }

    @Override
    public void settingsChanged(String modID) {
        if (MOD.equals(modID)) apply();
    }

    private static float f(String id, float current) {
        Double d = LunaSettings.getDouble(MOD, id);
        return d == null ? current : d.floatValue();
    }

    private static int i(String id, int current) {
        Integer v = LunaSettings.getInt(MOD, id);
        return v == null ? current : v;
    }

    private static boolean b(String id, boolean current) {
        Boolean v = LunaSettings.getBoolean(MOD, id);
        return v == null ? current : v;
    }

    private static List<String> list(String id, List<String> current) {
        String s = LunaSettings.getString(MOD, id);
        if (s == null) return current;
        List<String> out = new ArrayList<>();
        for (String part : s.split(",")) {
            if (!part.trim().isEmpty()) out.add(part.trim());
        }
        return out.isEmpty() ? current : out;
    }

    static void apply() {
        // Encounters
        // test mode isn't in the menu (a saved value from an older version is ignored); only spawning.json sets it
        SpawnConfig.minDistanceLY = f("conv_minDistanceLY", SpawnConfig.minDistanceLY);
        SpawnConfig.fullDistanceLY = f("conv_fullDistanceLY", SpawnConfig.fullDistanceLY);
        SpawnConfig.maxActiveFleets = i("conv_maxActiveFleets", SpawnConfig.maxActiveFleets);
        SpawnConfig.systemsRemnantMultiplier = f("conv_systems_remnantMultiplier", SpawnConfig.systemsRemnantMultiplier);
        SpawnConfig.systemsMinCount = i("conv_systems_minCount", SpawnConfig.systemsMinCount);
        SpawnConfig.systemsMinSpacingLY = f("conv_systems_minSpacingLY", SpawnConfig.systemsMinSpacingLY);
        SpawnConfig.systemsSalvageSiteBonus = f("conv_systems_salvageSiteBonus", SpawnConfig.systemsSalvageSiteBonus);
        SpawnConfig.systemsDerelictThemeBonus = f("conv_systems_derelictThemeBonus", SpawnConfig.systemsDerelictThemeBonus);
        SpawnConfig.residentSleepers = new float[]{
                i("conv_cs_sleepersMin", Math.round(SpawnConfig.residentSleepers[0])),
                i("conv_cs_sleepersMax", Math.round(SpawnConfig.residentSleepers[1]))};
        SpawnConfig.residentImpostorChance = f("conv_cs_impostorChance", SpawnConfig.residentImpostorChance);
        SpawnConfig.regrowDays = f("conv_cs_regrowDays", SpawnConfig.regrowDays);
        SpawnConfig.entryChance = f("conv_entry_chance", SpawnConfig.entryChance);
        SpawnConfig.entryCooldownDays = f("conv_entry_cooldownDays", SpawnConfig.entryCooldownDays);
        SpawnConfig.sleeperWeight = f("conv_entry_sleeperWeight", SpawnConfig.sleeperWeight);
        SpawnConfig.impostorWeight = f("conv_entry_impostorWeight", SpawnConfig.impostorWeight);
        SpawnConfig.salvageConvergenceSystemChance = f("conv_salvage_convergenceSystemChance", SpawnConfig.salvageConvergenceSystemChance);
        SpawnConfig.salvageChance = f("conv_salvage_unclaimedChance", SpawnConfig.salvageChance);
        SpawnConfig.salvageCooldownDays = f("conv_salvage_cooldownDays", SpawnConfig.salvageCooldownDays);
        SpawnConfig.ambushMist = b("conv_salvage_mist", SpawnConfig.ambushMist);
        SpawnConfig.ambushMistRadius = f("conv_salvage_mistRadius", SpawnConfig.ambushMistRadius);
        SpawnConfig.ambushMistDays = f("conv_salvage_mistDays", SpawnConfig.ambushMistDays);

        // Fleets
        SpawnConfig.salvageFP = new float[]{f("conv_salvage_fpMin", SpawnConfig.salvageFP[0]), f("conv_salvage_fpMax", SpawnConfig.salvageFP[1])};
        SpawnConfig.sleeperFP = new float[]{f("conv_sleeper_fpMin", SpawnConfig.sleeperFP[0]), f("conv_sleeper_fpMax", SpawnConfig.sleeperFP[1])};
        SpawnConfig.sleeperLifetimeDays = f("conv_sleeper_lifetimeDays", SpawnConfig.sleeperLifetimeDays);
        SpawnConfig.impostorFP = new float[]{f("conv_impostor_fpMin", SpawnConfig.impostorFP[0]), f("conv_impostor_fpMax", SpawnConfig.impostorFP[1])};
        SpawnConfig.maxShipsPerFleet = i("conv_maxShipsPerFleet", SpawnConfig.maxShipsPerFleet);
        SpawnConfig.civilianWeight = f("conv_civilianWeight", SpawnConfig.civilianWeight);
        for (FleetKind kind : FleetKind.values()) {
            Map<AssimilationStage, Float> mix = SpawnConfig.stageMix.get(kind);
            if (mix == null) continue;
            for (AssimilationStage st : new AssimilationStage[]{AssimilationStage.TAKEN, AssimilationStage.BOUND, AssimilationStage.CONVERGED}) {
                Float cur = mix.get(st);
                mix.put(st, f("conv_mix_" + kind.key() + "_" + st.key(), cur == null ? 0f : cur));
            }
        }

        // Impostors
        SpawnConfig.impostorLifetimeDays = f("conv_impostor_lifetimeDays", SpawnConfig.impostorLifetimeDays);
        SpawnConfig.impostorDetectChance = f("conv_impostor_detectChance", SpawnConfig.impostorDetectChance);
        SpawnConfig.impostorRevealRange = f("conv_impostor_revealRange", SpawnConfig.impostorRevealRange);
        for (Map.Entry<String, Float> e : SpawnConfig.disguiseFactions.entrySet()) {
            e.setValue(f("conv_disguise_" + e.getKey(), e.getValue()));
        }
        SpawnConfig.impostorNames = list("conv_impostor_names", SpawnConfig.impostorNames);
        SpawnConfig.factionDisguiseNames = list("conv_impostor_factionNames", SpawnConfig.factionDisguiseNames);
        SpawnConfig.liveryWeight = f("conv_impostor_liveryWeight", SpawnConfig.liveryWeight);
        String markers = LunaSettings.getString(MOD, "conv_impostor_hullMarkers");
        if (markers != null && !markers.trim().isEmpty()) {
            SpawnConfig.factionHullMarkers.clear();
            for (String part : markers.split(";")) {
                String[] kv = part.split(":", 2);
                if (kv.length != 2 || kv[0].trim().isEmpty()) continue;
                List<String> suffixes = new ArrayList<>();
                for (String sfx : kv[1].trim().split("\\s+")) {
                    if (!sfx.isEmpty()) suffixes.add(sfx);
                }
                SpawnConfig.factionHullMarkers.put(kv[0].trim(), suffixes);
            }
        }

        // Academy
        ResearchConfig.captainChance = f("conv_captainChance", ResearchConfig.captainChance);
        ResearchConfig.lostCaptainChance = f("conv_lostCaptainChance", ResearchConfig.lostCaptainChance);
        ResearchConfig.researchDays = f("conv_researchDays", ResearchConfig.researchDays);
        ResearchConfig.rehabDays = f("conv_rehabDays", ResearchConfig.rehabDays);
        ResearchConfig.rehabCostPerCaptain = i("conv_rehabCostPerCaptain", ResearchConfig.rehabCostPerCaptain);
        ResearchConfig.freedLevel = i("conv_freedLevel", ResearchConfig.freedLevel);
        ResearchConfig.freedSkills = list("conv_freedSkills", ResearchConfig.freedSkills);
        ResearchConfig.hybridDays = f("conv_hybridDays", ResearchConfig.hybridDays);
        ResearchConfig.hybridCostPerFP = i("conv_hybridCostPerFP", ResearchConfig.hybridCostPerFP);
        ResearchConfig.rehabFitChance = f("conv_rehabFitChance", ResearchConfig.rehabFitChance);
        ResearchConfig.lossWeightDeath = f("conv_lossWeightDeath", ResearchConfig.lossWeightDeath);
        ResearchConfig.lossWeightMadness = f("conv_lossWeightMadness", ResearchConfig.lossWeightMadness);
        ResearchConfig.lossWeightDespair = f("conv_lossWeightDespair", ResearchConfig.lossWeightDespair);
        ResearchConfig.captainsPerNode = Math.max(1, i("conv_captainsPerNode", ResearchConfig.captainsPerNode));
        ResearchConfig.crewChancePerCaptain = f("conv_crewChancePerCaptain", ResearchConfig.crewChancePerCaptain);
        ResearchConfig.crewChancePerSpareSlot = f("conv_crewChancePerSpareSlot", ResearchConfig.crewChancePerSpareSlot);
        ResearchConfig.costMultFrigate = f("conv_costMultFrigate", ResearchConfig.costMultFrigate);
        ResearchConfig.costMultDestroyer = f("conv_costMultDestroyer", ResearchConfig.costMultDestroyer);
        ResearchConfig.costMultCruiser = f("conv_costMultCruiser", ResearchConfig.costMultCruiser);
        ResearchConfig.costMultCapital = f("conv_costMultCapital", ResearchConfig.costMultCapital);
        ResearchConfig.nodesFrigate = i("conv_nodesFrigate", ResearchConfig.nodesFrigate);
        ResearchConfig.nodesDestroyer = i("conv_nodesDestroyer", ResearchConfig.nodesDestroyer);
        ResearchConfig.nodesCruiser = i("conv_nodesCruiser", ResearchConfig.nodesCruiser);
        ResearchConfig.nodesCapital = i("conv_nodesCapital", ResearchConfig.nodesCapital);
        ResearchConfig.nodeDropConverged = f("conv_nodeDropConverged", ResearchConfig.nodeDropConverged);
        ResearchConfig.nodeDropBound = f("conv_nodeDropBound", ResearchConfig.nodeDropBound);
        ResearchConfig.nodeDropTaken = f("conv_nodeDropTaken", ResearchConfig.nodeDropTaken);

        // Lattice
        String[] stageKeys = {"taken", "bound", "converged"};
        AssimilationStage[] stages = {AssimilationStage.TAKEN, AssimilationStage.BOUND, AssimilationStage.CONVERGED};
        for (int k = 0; k < stages.length; k++) {
            LatticeConfig.Stage c = LatticeConfig.stage(stages[k]);
            String p = "conv_lat_" + stageKeys[k] + "_";
            c.hullRegenPerSecond = f(p + "hullRegenPerSecond", c.hullRegenPerSecond);
            c.reserve = f(p + "reserve", c.reserve);
            c.armorRegenPerSecond = f(p + "armorRegenPerSecond", c.armorRegenPerSecond);
            c.repairRatePercent = f(p + "repairRatePercent", c.repairRatePercent);
            c.explosionDamageMult = f(p + "explosionDamageMult", c.explosionDamageMult);
            c.explosionRadiusMult = f(p + "explosionRadiusMult", c.explosionRadiusMult);
            c.maxCRPenalty = f(p + "maxCRPenalty", c.maxCRPenalty);
            c.suppliesPercent = f(p + "suppliesPercent", c.suppliesPercent);
            c.peakTimePercent = f(p + "peakTimePercent", c.peakTimePercent);
            c.crDecayPercent = f(p + "crDecayPercent", c.crDecayPercent);
            c.crewLossPercent = f(p + "crewLossPercent", c.crewLossPercent);
            c.weaponMalfunctionChance = f(p + "weaponMalfunctionChance", c.weaponMalfunctionChance);
        }
        LatticeConfig.hybridHullRegenPerSecond = f("conv_hyb_hullRegenPerSecond", LatticeConfig.hybridHullRegenPerSecond);
        LatticeConfig.hybridReserve = f("conv_hyb_reserve", LatticeConfig.hybridReserve);
        LatticeConfig.reserveRecoveryMult = f("conv_reserve_recoveryMult", LatticeConfig.reserveRecoveryMult);
        LatticeConfig.reserveArmorCost = f("conv_reserve_armorCost", LatticeConfig.reserveArmorCost);
        LatticeConfig.reserveStarvedBonusMult = f("conv_reserve_starvedBonusMult", LatticeConfig.reserveStarvedBonusMult);
        LatticeConfig.hybridArmorRegenPerSecond = f("conv_hyb_armorRegenPerSecond", LatticeConfig.hybridArmorRegenPerSecond);
        LatticeConfig.hybridArmorPercent = f("conv_hyb_armorPercent", LatticeConfig.hybridArmorPercent);
        LatticeConfig.hybridFluxDissipationPercent = f("conv_hyb_fluxDissipationPercent", LatticeConfig.hybridFluxDissipationPercent);
        String pers = LunaSettings.getString(MOD, "conv_cap_personality");
        if (pers != null && !pers.trim().isEmpty()) LatticeConfig.captainPersonality = pers.trim().toLowerCase();
        LatticeConfig.levelTaken = i("conv_cap_levelTaken", LatticeConfig.levelTaken);
        LatticeConfig.levelBound = i("conv_cap_levelBound", LatticeConfig.levelBound);
        LatticeConfig.levelConverged = i("conv_cap_levelConverged", LatticeConfig.levelConverged);
        LatticeConfig.neverRetreat = b("conv_cap_neverRetreat", LatticeConfig.neverRetreat);

        for (kete.convergence.research.SeveredCrew.Dept d : kete.convergence.research.SeveredCrew.Dept.values()) {
            String key = "conv_sc_" + d.name().toLowerCase(java.util.Locale.ROOT);
            Float cur = kete.convergence.research.SeveredCrew.DEPT_VALUES.get(d);
            kete.convergence.research.SeveredCrew.DEPT_VALUES.put(d, f(key, cur == null ? 0f : cur));
        }
        kete.convergence.research.SeveredCrew.register();

        // cached values that depend on these
        FleetBuilder.invalidate();
        SettledSpace.invalidate();
        log.info("Convergence: LunaLib settings applied" + (SpawnConfig.testMode ? " (TEST MODE)" : ""));
    }
}
