package kete.convergence.world;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.CampaignFleetAPI;
import com.fs.starfarer.api.campaign.FactionAPI;
import com.fs.starfarer.api.characters.PersonAPI;
import com.fs.starfarer.api.combat.ShipHullSpecAPI;
import com.fs.starfarer.api.combat.ShipVariantAPI;
import com.fs.starfarer.api.loading.VariantSource;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import com.fs.starfarer.api.impl.campaign.ids.Factions;
import com.fs.starfarer.api.impl.campaign.ids.MemFlags;
import kete.convergence.AssimilationStage;
import kete.convergence.CaptainIdentityTable;
import kete.convergence.ConvIds;
import kete.convergence.StageHullTable;
import kete.convergence.campaign.CaptainAssimilation;
import kete.convergence.campaign.CaptainIdentity;
import org.apache.log4j.Logger;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Builds Convergence fleets out of stage-hull variants, by fleet-point budget
 * and the stage mix for the fleet kind. The ships are recognisable modern hulls
 * of the Sector; the captain is an ordinary person bound to a captain identity.
 */
public final class FleetBuilder {
    private static final Logger log = Global.getLogger(FleetBuilder.class);
    /** Variant id suffix of the (temporary) generated loadouts. */
    private static final String VARIANT_SUFFIX = "_test";
    /** Prefix of the vanilla-hull disguise variants impostors show until revealed. */
    private static final String DISGUISE_PREFIX = "conv_disguise_";

    public static final String MEM_CONVERGENCE = "$convergence";
    public static final String MEM_KIND = "$conv_kind";

    private static final class Candidate {
        final String variantId;
        /** The vanilla hull (or vanilla skin) this stage hull was made from. */
        final String baseHullId;
        /** The original hull's look-alike, or null if there is none. */
        final String disguiseVariantId;
        final AssimilationStage stage;
        final int fp;
        final boolean civilian;

        Candidate(String variantId, String baseHullId, String disguiseVariantId, AssimilationStage stage, int fp, boolean civilian) {
            this.variantId = variantId;
            this.baseHullId = baseHullId;
            this.disguiseVariantId = disguiseVariantId;
            this.stage = stage;
            this.fp = fp;
            this.civilian = civilian;
        }
    }

    private static List<Candidate> pool;

    private FleetBuilder() {}

    private static List<Candidate> pool() {
        if (pool != null) return pool;
        List<Candidate> p = new ArrayList<>();
        AssimilationStage[] stages = {AssimilationStage.TAKEN, AssimilationStage.BOUND, AssimilationStage.CONVERGED};
        for (StageHullTable.Entry e : StageHullTable.all().values()) {
            for (AssimilationStage st : stages) {
                String hull = e.hullFor(st);
                if (hull == null) continue;
                String variant = hull + VARIANT_SUFFIX;
                if (!Global.getSettings().doesVariantExist(variant)) continue;
                ShipHullSpecAPI spec = Global.getSettings().getHullSpec(hull);
                if (spec.getFleetPoints() <= 0) continue;
                String disguise = DISGUISE_PREFIX + e.baseHullId;
                if (!Global.getSettings().doesVariantExist(disguise)) disguise = null;
                p.add(new Candidate(variant, e.baseHullId, disguise, st, spec.getFleetPoints(), spec.isCivilianNonCarrier()));
            }
        }
        log.info("Convergence: fleet builder has " + p.size() + " stage-hull variants");
        pool = p;
        return pool;
    }

    /** The result of building a fleet: the fleet and the stage its captain will show. */
    public static final class Built {
        public final CampaignFleetAPI fleet;
        public final PersonAPI captain;
        public final CaptainIdentity identity;
        public final AssimilationStage captainStage;
        /** Disguised fleets: fleet member id -> the stage variant it really is. */
        public final Map<String, String> swaps;

        Built(CampaignFleetAPI fleet, PersonAPI captain, CaptainIdentity identity, AssimilationStage captainStage,
              Map<String, String> swaps) {
            this.fleet = fleet;
            this.captain = captain;
            this.identity = identity;
            this.captainStage = captainStage;
            this.swaps = swaps;
        }
    }

    /**
     * @param remoteness 0..1 from SettledSpace; scales the fleet-point budget
     * @param disguised  true for impostors: built under the independent faction,
     *                   captain shows their original face until revealed
     */
    public static Built build(FleetKind kind, float remoteness, boolean disguised, Random rng) {
        float[] fpRange = kind == FleetKind.SLEEPER ? SpawnConfig.sleeperFP
                : kind == FleetKind.IMPOSTOR ? SpawnConfig.impostorFP : SpawnConfig.salvageFP;
        float budget = (fpRange[0] + (fpRange[1] - fpRange[0]) * remoteness) * (0.85f + 0.3f * rng.nextFloat());

        String factionId = disguised ? SpawnConfig.pickDisguiseFaction(rng) : ConvIds.FACTION;
        boolean asIndependent = Factions.INDEPENDENT.equals(factionId);
        String name = !disguised ? "Convergence"
                : asIndependent ? SpawnConfig.impostorNames.get(rng.nextInt(SpawnConfig.impostorNames.size()))
                : SpawnConfig.factionDisguiseNames.get(rng.nextInt(SpawnConfig.factionDisguiseNames.size()));
        CampaignFleetAPI fleet = Global.getFactory().createEmptyFleet(factionId, name, true);
        // independents read "Survey Expedition"; faction disguises read e.g. "Hegemony Patrol"
        fleet.setNoFactionInName(!disguised || asIndependent);

        Map<AssimilationStage, Float> mix = SpawnConfig.stageMix.get(kind);
        float remaining = budget;
        int ships = 0;
        Map<String, String> swaps = new HashMap<>();
        while (ships < SpawnConfig.maxShipsPerFleet) {
            Candidate c = pick(rng, mix, remaining, disguised ? factionId : null);
            if (c == null) break;
            addShip(fleet, c, disguised, swaps, rng);
            remaining -= c.fp;
            ships++;
        }
        if (ships == 0) {
            addShip(fleet, cheapest(mix, disguised ? factionId : null), disguised, swaps, rng);
            ships = 1;
        }
        fleet.getFleetData().sort();
        FleetMemberAPI flagship = fleet.getFleetData().getMembersListCopy().get(0);
        fleet.getFleetData().setFlagship(flagship);

        // the captain: an ordinary person of the Sector (of the disguise's faction), taken
        FactionAPI origin = Global.getSector().getFaction(disguised ? factionId : Factions.INDEPENDENT);
        PersonAPI captain = origin.createRandomPerson(rng);
        // a disguised captain still answers as an independent; revealed captains belong to the Convergence
        captain.setFaction(disguised ? factionId : ConvIds.FACTION);
        String portraitSet = randomPortraitSet(rng);
        CaptainIdentity identity = CaptainAssimilation.bind(captain, portraitSet);
        identity.origin = disguised ? "Commanding the " + name : null;
        AssimilationStage captainStage = disguised
                ? StageHullTable.stageOf(Global.getSettings().getVariant(swaps.get(flagship.getId())).getHullSpec().getHullId())
                : StageOf.member(flagship);
        if (captainStage == AssimilationStage.ORIGINAL) captainStage = AssimilationStage.TAKEN;
        if (!disguised) {
            CaptainAssimilation.setStage(captain, identity, captainStage, "spawned as " + kind.key());
        }
        fleet.setCommander(captain);
        flagship.setCaptain(captain);

        fleet.getMemoryWithoutUpdate().set(MEM_CONVERGENCE, true);
        fleet.getMemoryWithoutUpdate().set(MEM_KIND, kind.key());
        if (!disguised) {
            applyRevealedFlags(fleet, kind);
            fleet.setName(revealedName(ships));
        } else {
            // attacking what looks like a patrol must not cost the player standing with that faction
            fleet.getMemoryWithoutUpdate().set(MemFlags.MEMORY_KEY_NO_REP_IMPACT, true);
        }
        fleet.getFleetData().syncIfNeeded();
        fleet.forceSync();
        log.info("Convergence: built " + kind.key() + (disguised ? " (disguised)" : "") + " fleet, "
                + ships + " ships, " + fleet.getFleetPoints() + " FP (budget " + Math.round(budget) + ")");
        return new Built(fleet, captain, identity, captainStage, swaps);
    }

    /**
     * Turns a disguised fleet's ships into what they really are: each member gets
     * its stage variant (stage hull and Convergence or vanilla weapons). The fleet
     * entity, its position, its ships' names and the captain stay the same.
     */
    public static void unmask(CampaignFleetAPI fleet, Map<String, String> swaps) {
        for (FleetMemberAPI m : fleet.getFleetData().getMembersListCopy()) {
            String target = swaps.get(m.getId());
            if (target == null || !Global.getSettings().doesVariantExist(target)) continue;
            ShipVariantAPI v = Global.getSettings().getVariant(target).clone();
            v.setSource(VariantSource.REFIT);
            m.setVariant(v, false, true);
            m.updateStats();
            m.getRepairTracker().setCR(m.getRepairTracker().getMaxCR());
        }
        fleet.getFleetData().syncIfNeeded();
        fleet.forceSync();
        fleet.updateFleetView();
    }

    public static String revealedName(int ships) {
        return ships <= 3 ? "Convergence Drift" : ships <= 6 ? "Convergence Gathering" : "Convergence Host";
    }

    /** Hostile, aggressive, fights to the last; the Convergence doesn't retreat or negotiate. */
    public static void applyRevealedFlags(CampaignFleetAPI fleet, FleetKind kind) {
        fleet.getMemoryWithoutUpdate().set(MemFlags.MEMORY_KEY_MAKE_HOSTILE, true);
        fleet.getMemoryWithoutUpdate().set(MemFlags.MEMORY_KEY_MAKE_AGGRESSIVE, true);
        fleet.getMemoryWithoutUpdate().set(MemFlags.FLEET_FIGHT_TO_THE_LAST, true);
        fleet.getMemoryWithoutUpdate().set(MemFlags.MEMORY_KEY_NO_REP_IMPACT, true);
        fleet.getMemoryWithoutUpdate().set(MemFlags.MEMORY_KEY_NO_JUMP, true);
        if (kind != FleetKind.SLEEPER) {
            fleet.getMemoryWithoutUpdate().set(MemFlags.MEMORY_KEY_MAKE_ALWAYS_PURSUE, true);
        }
    }

    private static void addShip(CampaignFleetAPI fleet, Candidate c, boolean disguised, Map<String, String> swaps, Random rng) {
        FleetMemberAPI m = fleet.getFleetData().addFleetMember(disguised ? c.disguiseVariantId : c.variantId);
        if (disguised) swaps.put(m.getId(), c.variantId);
        String shipName = fleet.getFaction().pickRandomShipName(rng);
        if (shipName != null) m.setShipName(shipName);
        m.getRepairTracker().setCR(m.getRepairTracker().getMaxCR());
    }

    private static Candidate pick(Random rng, Map<AssimilationStage, Float> mix, float remaining, String disguise) {
        AssimilationStage stage = pickStage(rng, mix);
        Candidate c = pickOfStage(rng, stage, remaining, disguise);
        if (c != null) return c;
        // nothing of that stage fits: try the other stages that have weight
        for (AssimilationStage st : mix.keySet()) {
            if (st == stage || mix.get(st) <= 0f) continue;
            c = pickOfStage(rng, st, remaining, disguise);
            if (c != null) return c;
        }
        return null;
    }

    private static AssimilationStage pickStage(Random rng, Map<AssimilationStage, Float> mix) {
        float total = 0f;
        for (float w : mix.values()) total += Math.max(0f, w);
        float r = rng.nextFloat() * total;
        for (Map.Entry<AssimilationStage, Float> e : mix.entrySet()) {
            r -= Math.max(0f, e.getValue());
            if (r <= 0f) return e.getKey();
        }
        return AssimilationStage.TAKEN;
    }

    private static Candidate pickOfStage(Random rng, AssimilationStage stage, float remaining, String disguise) {
        List<Candidate> fits = new ArrayList<>();
        List<Float> weights = new ArrayList<>();
        float total = 0f;
        for (Candidate c : pool()) {
            if (c.stage != stage || c.fp > remaining) continue;
            float w = c.civilian ? SpawnConfig.civilianWeight : 1f;
            if (disguise != null) {
                float fw = disguiseWeight(c, disguise);
                if (fw <= 0f) continue;
                w *= fw;
            }
            fits.add(c);
            weights.add(w);
            total += w;
        }
        if (fits.isEmpty()) return null;
        float r = rng.nextFloat() * total;
        for (int i = 0; i < fits.size(); i++) {
            r -= weights.get(i);
            if (r <= 0f) return fits.get(i);
        }
        return fits.get(fits.size() - 1);
    }

    /**
     * How well a ship suits a disguise as the given faction: 0 if it would give
     * the disguise away (no look-alike, another faction's livery, or a hull the
     * faction doesn't field), liveryWeight for the faction's own livery, else 1.
     */
    private static float disguiseWeight(Candidate c, String faction) {
        if (c.disguiseVariantId == null) return 0f;
        String livery = SpawnConfig.liveryFaction(c.baseHullId);
        if (livery != null) return livery.equals(faction) ? SpawnConfig.liveryWeight : 0f;
        FactionAPI f = Global.getSector().getFaction(faction);
        return f != null && f.knowsShip(c.baseHullId) ? 1f : 0f;
    }

    private static Candidate cheapest(Map<AssimilationStage, Float> mix, String disguise) {
        Candidate best = null;
        for (Candidate c : pool()) {
            Float w = mix.get(c.stage);
            if (w == null || w <= 0f) continue;
            if (disguise != null && disguiseWeight(c, disguise) <= 0f) continue;
            if (best == null || c.fp < best.fp) best = c;
        }
        return best != null ? best : pool().get(0);
    }

    private static String randomPortraitSet(Random rng) {
        List<String> ids = new ArrayList<>(CaptainIdentityTable.all().keySet());
        return ids.isEmpty() ? null : ids.get(rng.nextInt(ids.size()));
    }

    /** Small helper so this class doesn't depend on ShipAssimilation's details. */
    private static final class StageOf {
        static AssimilationStage member(FleetMemberAPI m) {
            return StageHullTable.stageOf(m.getHullSpec().getHullId());
        }
    }
}
