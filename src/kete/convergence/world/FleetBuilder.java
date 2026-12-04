package kete.convergence.world;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.CampaignFleetAPI;
import com.fs.starfarer.api.campaign.FactionAPI;
import com.fs.starfarer.api.characters.PersonAPI;
import com.fs.starfarer.api.combat.ShipHullSpecAPI;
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

    public static final String MEM_CONVERGENCE = "$convergence";
    public static final String MEM_KIND = "$conv_kind";

    private static final class Candidate {
        final String variantId;
        final AssimilationStage stage;
        final int fp;
        final boolean civilian;

        Candidate(String variantId, AssimilationStage stage, int fp, boolean civilian) {
            this.variantId = variantId;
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
                p.add(new Candidate(variant, st, spec.getFleetPoints(), spec.isCivilianNonCarrier()));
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

        Built(CampaignFleetAPI fleet, PersonAPI captain, CaptainIdentity identity, AssimilationStage captainStage) {
            this.fleet = fleet;
            this.captain = captain;
            this.identity = identity;
            this.captainStage = captainStage;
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

        String factionId = disguised ? Factions.INDEPENDENT : ConvIds.FACTION;
        String name = disguised
                ? SpawnConfig.impostorNames.get(rng.nextInt(SpawnConfig.impostorNames.size()))
                : "Convergence";
        CampaignFleetAPI fleet = Global.getFactory().createEmptyFleet(factionId, name, true);
        fleet.setNoFactionInName(disguised);

        Map<AssimilationStage, Float> mix = SpawnConfig.stageMix.get(kind);
        float remaining = budget;
        int ships = 0;
        while (ships < SpawnConfig.maxShipsPerFleet) {
            Candidate c = pick(rng, mix, remaining);
            if (c == null) break;
            addShip(fleet, c, rng);
            remaining -= c.fp;
            ships++;
        }
        if (ships == 0) {
            addShip(fleet, cheapest(mix), rng);
        }
        fleet.getFleetData().sort();
        FleetMemberAPI flagship = fleet.getFleetData().getMembersListCopy().get(0);
        fleet.getFleetData().setFlagship(flagship);

        // the captain: an ordinary person of the Sector, taken
        FactionAPI indep = Global.getSector().getFaction(Factions.INDEPENDENT);
        PersonAPI captain = indep.createRandomPerson(rng);
        // a disguised captain still answers as an independent; revealed captains belong to the Convergence
        captain.setFaction(disguised ? Factions.INDEPENDENT : ConvIds.FACTION);
        String portraitSet = randomPortraitSet(rng);
        CaptainIdentity identity = CaptainAssimilation.bind(captain, portraitSet);
        identity.origin = disguised ? "Commanding the " + name : null;
        AssimilationStage captainStage = StageOf.member(flagship);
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
        }
        fleet.getFleetData().syncIfNeeded();
        fleet.forceSync();
        log.info("Convergence: built " + kind.key() + (disguised ? " (disguised)" : "") + " fleet, "
                + ships + " ships, " + fleet.getFleetPoints() + " FP (budget " + Math.round(budget) + ")");
        return new Built(fleet, captain, identity, captainStage);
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

    private static void addShip(CampaignFleetAPI fleet, Candidate c, Random rng) {
        FleetMemberAPI m = fleet.getFleetData().addFleetMember(c.variantId);
        String shipName = fleet.getFaction().pickRandomShipName(rng);
        if (shipName != null) m.setShipName(shipName);
        m.getRepairTracker().setCR(m.getRepairTracker().getMaxCR());
    }

    private static Candidate pick(Random rng, Map<AssimilationStage, Float> mix, float remaining) {
        AssimilationStage stage = pickStage(rng, mix);
        Candidate c = pickOfStage(rng, stage, remaining);
        if (c != null) return c;
        // nothing of that stage fits: try the other stages that have weight
        for (AssimilationStage st : mix.keySet()) {
            if (st == stage || mix.get(st) <= 0f) continue;
            c = pickOfStage(rng, st, remaining);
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

    private static Candidate pickOfStage(Random rng, AssimilationStage stage, float remaining) {
        List<Candidate> fits = new ArrayList<>();
        float total = 0f;
        for (Candidate c : pool()) {
            if (c.stage != stage || c.fp > remaining) continue;
            fits.add(c);
            total += c.civilian ? SpawnConfig.civilianWeight : 1f;
        }
        if (fits.isEmpty()) return null;
        float r = rng.nextFloat() * total;
        for (Candidate c : fits) {
            r -= c.civilian ? SpawnConfig.civilianWeight : 1f;
            if (r <= 0f) return c;
        }
        return fits.get(fits.size() - 1);
    }

    private static Candidate cheapest(Map<AssimilationStage, Float> mix) {
        Candidate best = null;
        for (Candidate c : pool()) {
            Float w = mix.get(c.stage);
            if (w == null || w <= 0f) continue;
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
