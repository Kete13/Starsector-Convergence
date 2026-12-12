package kete.convergence.world;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.CampaignFleetAPI;
import com.fs.starfarer.api.campaign.FactionAPI;
import com.fs.starfarer.api.characters.PersonAPI;
import com.fs.starfarer.api.combat.ShipHullSpecAPI;
import com.fs.starfarer.api.combat.ShipVariantAPI;
import com.fs.starfarer.api.fleet.FleetMemberType;
import com.fs.starfarer.api.loading.WeaponSlotAPI;
import com.fs.starfarer.api.loading.VariantSource;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import com.fs.starfarer.api.impl.campaign.ids.Factions;
import com.fs.starfarer.api.impl.campaign.ids.MemFlags;
import kete.convergence.AssimilationStage;
import kete.convergence.CaptainIdentityTable;
import kete.convergence.ConvIds;
import kete.convergence.ReskinTable;
import kete.convergence.StageHullTable;
import kete.convergence.campaign.CaptainAssimilation;
import kete.convergence.campaign.CaptainIdentity;
import kete.convergence.campaign.LatticeCaptains;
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
        /** The stage variant this ship really is. */
        final String variantId;
        /** The hull an impostor shows: a vanilla hull or skin, or another mod's reskin. */
        final String disguiseHullId;
        /** That hull with a vanilla loadout, or null if there is none. */
        final ShipVariantAPI disguise;
        /** The faction whose livery the disguise hull carries, or null for a plain hull. */
        final String liveryFaction;
        final AssimilationStage stage;
        final int fp;
        final boolean civilian;
        /** Another mod's reskin: only useful as a disguise (it reveals into the same stage hull as its base). */
        final boolean reskin;

        Candidate(String variantId, String disguiseHullId, ShipVariantAPI disguise, String liveryFaction,
                  AssimilationStage stage, int fp, boolean civilian, boolean reskin) {
            this.variantId = variantId;
            this.disguiseHullId = disguiseHullId;
            this.disguise = disguise;
            this.liveryFaction = liveryFaction;
            this.stage = stage;
            this.fp = fp;
            this.civilian = civilian;
            this.reskin = reskin;
        }
    }

    private static List<Candidate> pool;

    private FleetBuilder() {}

    /** Rebuild the candidate pool next time (after settings change). */
    public static void invalidate() {
        pool = null;
    }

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
                String disguiseId = DISGUISE_PREFIX + e.baseHullId;
                ShipVariantAPI disguise = Global.getSettings().doesVariantExist(disguiseId)
                        ? Global.getSettings().getVariant(disguiseId) : null;
                p.add(new Candidate(variant, e.baseHullId, disguise, SpawnConfig.liveryFaction(e.baseHullId),
                        st, spec.getFleetPoints(), spec.isCivilianNonCarrier(), false));
            }
        }
        // other mods' reskins: same stages as their vanilla base, but the impostor shows the reskin
        for (ReskinTable.Reskin r : ReskinTable.active()) {
            StageHullTable.Entry e = StageHullTable.all().get(r.baseHullId);
            ShipVariantAPI disguise = reskinDisguise(r);
            if (e == null || disguise == null) continue;
            for (AssimilationStage st : stages) {
                String hull = e.hullFor(st);
                if (hull == null || !Global.getSettings().doesVariantExist(hull + VARIANT_SUFFIX)) continue;
                ShipHullSpecAPI spec = Global.getSettings().getHullSpec(hull);
                p.add(new Candidate(hull + VARIANT_SUFFIX, r.hullId, disguise, r.factionId.isEmpty() ? null : r.factionId,
                        st, spec.getFleetPoints(), spec.isCivilianNonCarrier(), true));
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
        return build(kind, remoteness, disguised, rng, null);
    }

    /** What a Convergence system's challenge rating, or an ambush, asks of a fleet. */
    public static final class Spec {
        /** Challenge rating 1..3 of the system the fleet belongs to; 0 for none. */
        public int rating;
        /** Fleet-point budget; 0 or less to use the kind's (or the rating's) range. */
        public float budget;
        /** Most ships; 0 or less to use the rating's (or the default) limit. */
        public int maxShips;
        public boolean skipTestOnslaught;

        public Spec(int rating, float budget, int maxShips) {
            this.rating = rating;
            this.budget = budget;
            this.maxShips = maxShips;
        }
    }

    /** The fleet-points of the warships in the player's fleet: what an ambush is sized against. */
    public static float playerFleetRating() {
        CampaignFleetAPI pf = Global.getSector().getPlayerFleet();
        float fp = 0f;
        if (pf != null) {
            for (FleetMemberAPI m : pf.getFleetData().getMembersListCopy()) {
                if (!m.isCivilian()) fp += m.getFleetPointCost();
            }
        }
        return fp;
    }

    public static Built build(FleetKind kind, float remoteness, boolean disguised, Random rng, Spec spec) {
        if (pool().isEmpty()) {
            // nothing to build with: the stage hulls or their variants didn't load
            kete.convergence.Guard.notice("no-ships", "The Convergence: no Convergence ships could be loaded, so no "
                    + "Convergence fleets will appear. Details are in starsector.log.");
            return null;
        }
        int rating = spec == null ? 0 : spec.rating;
        SpawnConfig.Rating rt = rating > 0 ? SpawnConfig.rating(rating) : null;
        float[] fpRange = kind == FleetKind.SLEEPER ? (rt != null ? rt.sleeperFP : SpawnConfig.sleeperFP)
                : kind == FleetKind.IMPOSTOR ? (rt != null ? rt.impostorFP : SpawnConfig.impostorFP) : SpawnConfig.salvageFP;
        float budget = spec != null && spec.budget > 0f ? spec.budget
                : (fpRange[0] + (fpRange[1] - fpRange[0]) * remoteness) * (0.85f + 0.3f * rng.nextFloat());
        int maxShips = spec != null && spec.maxShips > 0 ? spec.maxShips : rt != null ? rt.maxShips : SpawnConfig.maxShipsPerFleet;

        String factionId = disguised ? SpawnConfig.pickDisguiseFaction(rng) : ConvIds.FACTION;
        boolean asIndependent = Factions.INDEPENDENT.equals(factionId);
        String name = !disguised ? "Convergence"
                : asIndependent ? SpawnConfig.impostorNames.get(rng.nextInt(SpawnConfig.impostorNames.size()))
                : SpawnConfig.factionDisguiseNames.isEmpty() ? "Patrol"
                : SpawnConfig.factionDisguiseNames.get(rng.nextInt(SpawnConfig.factionDisguiseNames.size()));
        CampaignFleetAPI fleet = Global.getFactory().createEmptyFleet(factionId, name, true);
        // independents read "Survey Expedition"; faction disguises read e.g. "Hegemony Patrol"
        fleet.setNoFactionInName(!disguised || asIndependent);

        Map<AssimilationStage, Float> mix = rt != null ? rt.mix : SpawnConfig.stageMix.get(kind);
        float remaining = budget;
        int ships = 0;
        boolean hasOnslaught = false;
        Map<String, String> swaps = new HashMap<>();
        // every fleet has at least minConvergedPerFleet Converged ships (spawning.json), even over its budget
        for (int i = 0; i < SpawnConfig.minConvergedPerFleet && ships < Math.max(maxShips, SpawnConfig.minConvergedPerFleet); i++) {
            Candidate c = convergedCandidate(rng, remaining, disguised ? factionId : null);
            if (c == null) break;
            addShip(fleet, c, disguised, swaps, rng);
            hasOnslaught |= isOnslaught(c);
            remaining -= c.fp;
            ships++;
        }
        while (ships < maxShips) {
            Candidate c = pick(rng, mix, remaining, disguised ? factionId : null);
            if (c == null) break;
            addShip(fleet, c, disguised, swaps, rng);
            hasOnslaught |= isOnslaught(c);
            remaining -= c.fp;
            ships++;
        }
        // test mode (mod settings): every fleet carries at least one Onslaught, so the Academy lead can be tested at once
        if (SpawnConfig.testMode && !hasOnslaught && (spec == null || !spec.skipTestOnslaught)) {
            Candidate o = onslaughtCandidate(rng, disguised ? factionId : null);
            if (o != null) {
                addShip(fleet, o, disguised, swaps, rng);
                ships++;
            }
        }
        if (ships == 0) {
            addShip(fleet, cheapest(mix, disguised ? factionId : null), disguised, swaps, rng);
            ships = 1;
        }
        fleet.getFleetData().sort();
        FleetMemberAPI flagship = fleet.getFleetData().getMembersListCopy().get(0);
        fleet.getFleetData().setFlagship(flagship);

        // every ship has a captain: an ordinary person of the Sector, taken. A disguised
        // fleet's captains still answer as their faction and show their own faces.
        String origin = disguised ? factionId : null;
        Map<String, String> real = disguised ? swaps : null;
        PersonAPI captain = LatticeCaptains.create(LatticeCaptains.stageOf(flagship, real), origin, disguised, rng);
        LatticeCaptains.assign(flagship, captain);
        LatticeCaptains.crew(fleet.getFleetData().getMembersListCopy(), origin, disguised, real, rng);
        CaptainIdentity identity = CaptainAssimilation.identityOf(captain);
        identity.origin = disguised ? "Commanding the " + name : null;
        AssimilationStage captainStage = LatticeCaptains.stageOf(flagship, real);
        fleet.setCommander(captain);

        fleet.getMemoryWithoutUpdate().set(MEM_CONVERGENCE, true);
        fleet.getMemoryWithoutUpdate().set(MEM_KIND, kind.key());
        if (!disguised) {
            applyRevealedFlags(fleet, kind);
            fleet.setName(revealedName(ships));
        } else {
            // attacking what looks like a patrol must not cost the player standing with that faction
            fleet.getMemoryWithoutUpdate().set(MemFlags.MEMORY_KEY_NO_REP_IMPACT, true);
        }
        // unrecoverable until the Galatia Academy has calmed the lattice
        kete.convergence.research.ResearchState.get().applyRecoveryLock(fleet);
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
        FleetMemberAPI m;
        if (disguised) {
            m = Global.getFactory().createFleetMember(FleetMemberType.SHIP, c.disguise.clone());
            fleet.getFleetData().addFleetMember(m);
            swaps.put(m.getId(), c.variantId);
        } else {
            m = fleet.getFleetData().addFleetMember(c.variantId);
        }
        String shipName = fleet.getFaction().pickRandomShipName(rng);
        if (shipName != null) m.setShipName(shipName);
        m.getRepairTracker().setCR(m.getRepairTracker().getMaxCR());
    }

    /**
     * A Converged ship for the guaranteed minimum: one that fits the budget left if any (weighted as usual),
     * else the cheapest. A disguised fleet takes one that suits its disguise, else any with a look-alike hull
     * that carries no other faction's livery; null if there is no Converged ship at all.
     */
    private static Candidate convergedCandidate(Random rng, float remaining, String disguise) {
        Candidate c = pickOfStage(rng, AssimilationStage.CONVERGED, remaining, disguise);
        if (c != null) return c;
        Candidate best = null, loose = null;
        for (Candidate o : pool()) {
            if (o.stage != AssimilationStage.CONVERGED) continue;
            if (disguise == null) {
                if (o.reskin) continue;
                if (best == null || o.fp < best.fp) best = o;
            } else if (disguiseWeight(o, disguise) > 0f) {
                if (best == null || o.fp < best.fp) best = o;
            } else if (o.disguise != null && (o.liveryFaction == null || o.liveryFaction.equals(disguise))) {
                if (loose == null || o.fp < loose.fp) loose = o;
            }
        }
        return best != null ? best : loose;
    }

    /** A plain Convergence Onslaught (not the XIV or another mod's reskin) of any stage. */
    private static boolean isOnslaught(Candidate c) {
        return !c.reskin && "onslaught".equals(c.disguiseHullId);
    }

    /** A random Onslaught candidate that suits the disguise (or any, for a revealed fleet); null if none. */
    private static Candidate onslaughtCandidate(Random rng, String disguise) {
        List<Candidate> fits = new ArrayList<>();
        for (Candidate c : pool()) {
            if (!isOnslaught(c)) continue;
            if (disguise != null && disguiseWeight(c, disguise) <= 0f) continue;
            fits.add(c);
        }
        return fits.isEmpty() ? null : fits.get(rng.nextInt(fits.size()));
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
            if (disguise == null && c.reskin) continue;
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
        if (c.disguise == null) return 0f;
        if (c.liveryFaction != null) return c.liveryFaction.equals(faction) ? SpawnConfig.liveryWeight : 0f;
        FactionAPI f = Global.getSector().getFaction(faction);
        return f != null && f.knowsShip(c.disguiseHullId) ? 1f : 0f;
    }

    /**
     * A reskin with the vanilla loadout of its base hull's disguise: each weapon
     * goes in the same slot if the reskin still has that slot with the same type
     * and size; hullmods, vents, capacitors and wings carry over.
     */
    private static ShipVariantAPI reskinDisguise(ReskinTable.Reskin r) {
        String templateId = DISGUISE_PREFIX + r.baseHullId;
        if (!Global.getSettings().doesVariantExist(templateId)) return null;
        try {
            ShipVariantAPI t = Global.getSettings().getVariant(templateId);
            ShipHullSpecAPI spec = Global.getSettings().getHullSpec(r.hullId);
            ShipVariantAPI v = Global.getSettings().createEmptyVariant(r.hullId + "_conv_disguise", spec);
            for (String slotId : t.getFittedWeaponSlots()) {
                WeaponSlotAPI ts = t.getHullSpec().getWeaponSlotAPI(slotId);
                WeaponSlotAPI rs = spec.getWeaponSlotAPI(slotId);
                if (ts == null || rs == null || !rs.isWeaponSlot() || rs.isBuiltIn() || rs.isDecorative()
                        || rs.isSystemSlot() || rs.getWeaponType() != ts.getWeaponType() || rs.getSlotSize() != ts.getSlotSize()) {
                    continue;
                }
                v.addWeapon(slotId, t.getWeaponId(slotId));
            }
            for (String mod : t.getNonBuiltInHullmods()) v.addMod(mod);
            v.setNumFluxVents(t.getNumFluxVents());
            v.setNumFluxCapacitors(t.getNumFluxCapacitors());
            List<String> wings = t.getFittedWings();
            for (int i = 0; i < spec.getFighterBays() && i < wings.size(); i++) {
                if (wings.get(i) != null) v.setWingId(i, wings.get(i));
            }
            v.autoGenerateWeaponGroups();
            v.setSource(VariantSource.REFIT);
            return v;
        } catch (RuntimeException ex) {
            log.warn("Convergence: couldn't build a disguise for reskin " + r.hullId, ex);
            return null;
        }
    }

    private static Candidate cheapest(Map<AssimilationStage, Float> mix, String disguise) {
        Candidate best = null;
        for (Candidate c : pool()) {
            Float w = mix.get(c.stage);
            if (w == null || w <= 0f) continue;
            if (disguise != null && disguiseWeight(c, disguise) <= 0f) continue;
            if (disguise == null && c.reskin) continue;
            if (best == null || c.fp < best.fp) best = c;
        }
        return best != null ? best : pool().get(0);
    }
}
