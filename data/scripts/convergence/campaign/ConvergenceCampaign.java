package data.scripts.convergence.campaign;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.CampaignFleetAPI;
import com.fs.starfarer.api.campaign.FactionAPI;
import com.fs.starfarer.api.campaign.FleetAssignment;
import com.fs.starfarer.api.campaign.LocationAPI;
import com.fs.starfarer.api.campaign.PlanetAPI;
import com.fs.starfarer.api.campaign.RepLevel;
import com.fs.starfarer.api.campaign.SectorEntityToken;
import com.fs.starfarer.api.campaign.StarSystemAPI;
import com.fs.starfarer.api.campaign.rules.MemoryAPI;
import com.fs.starfarer.api.characters.FullName;
import com.fs.starfarer.api.characters.PersonAPI;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import com.fs.starfarer.api.fleet.FleetMemberType;
import com.fs.starfarer.api.impl.campaign.ids.Personalities;
import com.fs.starfarer.api.impl.campaign.ids.Ranks;
import com.fs.starfarer.api.util.Misc;
import data.scripts.convergence.core.AssimilationStage;
import data.scripts.convergence.core.AssimilationState;
import data.scripts.convergence.core.CaptainIdentity;
import data.scripts.convergence.core.CaptainRecord;
import data.scripts.convergence.core.PortraitSet;
import data.scripts.convergence.core.ShipRecord;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import org.lwjgl.util.vector.Vector2f;

/**
 * Campaign-side logic for Milestone 1: faction hostility, the prototype
 * captain, the single rare encounter, and applying stored stages to the live
 * fleet member and person.
 *
 * All state lives in {@link ConvergenceData}; this class only holds static
 * methods and constants, so nothing here leaks between campaigns.
 */
public final class ConvergenceCampaign {

    /** Tried in order; the "_Hull" variant always exists for a vanilla hull. */
    public static final String[] TEST_VARIANTS = new String[] {
        "champion_Assault", "champion_Elite", "champion_Support", "champion_Hull"
    };
    public static final String TEST_SHIP_NAME = "ISS Long Vigil";
    public static final String TEST_FLEET_NAME = "Unidentified Signal";

    public static final String TEST_CAPTAIN_FIRST = "Vera";
    public static final String TEST_CAPTAIN_LAST = "Okonkwo";
    public static final String TEST_CAPTAIN_HISTORY =
            "Independent survey captain. Commanded the ISS Long Vigil on a charting contract "
            + "to the outer Sector and was listed as missing with all hands.";
    public static final String TEST_CAPTAIN_FALLBACK_PORTRAIT =
            "graphics/portraits/convergence/convergence_captain_vera_original.png";

    /** The prototype starts in the state the design calls out: a newly Taken captain aboard a Converged ship. */
    public static final String TEST_CAPTAIN_INITIAL_STAGE = AssimilationStage.TAKEN;
    public static final String TEST_SHIP_INITIAL_STAGE = AssimilationStage.CONVERGED;

    /** Minimum distance from Corvus, in light-years, for the remote encounter. */
    private static final float MIN_DISTANCE_FROM_CORE_LY = 12f;
    private static final float UNITS_PER_LY = 2000f;

    private ConvergenceCampaign() {
    }

    // ---- lifecycle ----------------------------------------------------------

    /** Called from the mod plugin on every game load, including new games. */
    public static void onGameLoad(boolean newGame) {
        ConvergenceData data = ConvergenceData.get();
        ensureFactionHostility();
        ensureTestCaptain(data);

        boolean spawn = Global.getSettings().optBoolean(ConvergenceIds.SETTING_SPAWN_TEST_ENCOUNTER, true);
        if (!data.isEncounterCreated() && spawn) {
            spawnTestEncounterRemote();
        }
        reapplyAll();
        ConvergenceLog.info("Game loaded (newGame=" + newGame + "). " + summaryLine(data));
    }

    // ---- faction ------------------------------------------------------------

    /** The Convergence is hostile to everyone, including factions added by other mods. */
    public static void ensureFactionHostility() {
        FactionAPI convergence = Global.getSector().getFaction(ConvergenceIds.FACTION_ID);
        if (convergence == null) {
            ConvergenceLog.warn("Faction '" + ConvergenceIds.FACTION_ID + "' not found; check data/world/factions/factions.csv");
            return;
        }
        List factions = Global.getSector().getAllFactions();
        for (Iterator it = factions.iterator(); it.hasNext();) {
            FactionAPI other = (FactionAPI) it.next();
            if (other.getId().equals(convergence.getId())) continue;
            convergence.setRelationship(other.getId(), RepLevel.VENGEFUL);
        }
    }

    // ---- captain identity -------------------------------------------------

    public static CaptainRecord ensureTestCaptain(ConvergenceData data) {
        AssimilationState state = data.getState();
        if (state.hasCaptain(ConvergenceIds.TEST_CAPTAIN_ID)) {
            return state.getCaptain(ConvergenceIds.TEST_CAPTAIN_ID);
        }
        String original = TEST_CAPTAIN_FALLBACK_PORTRAIT;
        PortraitSet set = PortraitConfig.get().get(ConvergenceIds.TEST_PORTRAIT_SET);
        if (set != null && set.getOriginalPath() != null) original = set.getOriginalPath();

        CaptainIdentity identity = new CaptainIdentity(
                ConvergenceIds.TEST_CAPTAIN_ID, TEST_CAPTAIN_FIRST, TEST_CAPTAIN_LAST,
                CaptainIdentity.FEMALE, ConvergenceIds.TEST_PORTRAIT_SET, original, TEST_CAPTAIN_HISTORY);
        CaptainRecord record = state.registerCaptain(identity, TEST_CAPTAIN_INITIAL_STAGE);
        ConvergenceLog.info("Registered captain " + identity + " at " + record.getStage());
        return record;
    }

    private static PersonAPI createCaptainPerson(CaptainRecord record) {
        CaptainIdentity identity = record.getIdentity();
        PersonAPI person = Global.getFactory().createPerson();
        person.setId(identity.getId());
        person.setFaction(ConvergenceIds.FACTION_ID);
        FullName.Gender gender = identity.isFemale() ? FullName.Gender.FEMALE : FullName.Gender.MALE;
        person.setName(new FullName(identity.getFirstName(), identity.getLastName(), gender));
        person.setRankId(Ranks.SPACE_CAPTAIN);
        person.setPostId(Ranks.POST_FLEET_COMMANDER);
        person.setPersonality(Personalities.STEADY);
        person.getStats().setLevel(3);
        applyCaptainStage(person, record);
        return person;
    }

    // ---- encounter ------------------------------------------------------------

    /** Spawns (or respawns) the encounter in a remote, uninhabited system. */
    public static CampaignFleetAPI spawnTestEncounterRemote() {
        StarSystemAPI system = pickRemoteSystem(new Random());
        if (system == null) {
            ConvergenceLog.warn("No suitable remote system found for the test encounter.");
            return null;
        }
        SectorEntityToken anchor = pickOrbitTarget(system);
        Vector2f pos = new Vector2f(anchor.getLocation().x + anchor.getRadius() + 400f, anchor.getLocation().y);
        return spawnTestEncounter(system, pos, anchor);
    }

    /** Debug spawn: places the encounter a short distance from the player fleet. */
    public static CampaignFleetAPI spawnTestEncounterNearPlayer() {
        CampaignFleetAPI player = Global.getSector().getPlayerFleet();
        LocationAPI loc = player.getContainingLocation();
        Vector2f pos = new Vector2f(player.getLocation().x + 1200f, player.getLocation().y);
        SectorEntityToken anchor = loc.createToken(pos.x, pos.y);
        return spawnTestEncounter(loc, pos, anchor);
    }

    public static CampaignFleetAPI spawnTestEncounter(LocationAPI loc, Vector2f pos, SectorEntityToken orbitTarget) {
        ConvergenceData data = ConvergenceData.get();
        AssimilationState state = data.getState();
        CaptainRecord captainRecord = ensureTestCaptain(data);

        despawnEncounter(data);

        CampaignFleetAPI fleet = Global.getFactory().createEmptyFleet(ConvergenceIds.FACTION_ID, TEST_FLEET_NAME, true);
        FleetMemberAPI member = Global.getFactory().createFleetMember(FleetMemberType.SHIP, pickVariant());
        member.setShipName(TEST_SHIP_NAME);

        PersonAPI captain = createCaptainPerson(captainRecord);
        member.setCaptain(captain);
        fleet.getFleetData().addFleetMember(member);
        member.setFlagship(true);
        fleet.setCommander(captain);
        member.getRepairTracker().setCR(member.getRepairTracker().getMaxCR());

        // Re-use the existing ship record on respawn so the vessel keeps its stage and identity.
        String oldMemberId = data.getEncounterShipMemberId();
        ShipRecord shipRecord;
        if (oldMemberId != null && state.hasShip(oldMemberId)) {
            shipRecord = state.rekeyShip(oldMemberId, member.getId());
        } else {
            shipRecord = state.registerShip(member.getId(), member.getHullSpec().getHullId(),
                    TEST_SHIP_NAME, TEST_SHIP_INITIAL_STAGE);
        }

        fleet.setNoFactionInName(true);
        fleet.setTransponderOn(false);
        fleet.addTag(ConvergenceIds.TAG_ENCOUNTER);
        MemoryAPI mem = fleet.getMemoryWithoutUpdate();
        mem.set(ConvergenceIds.MEM_ENCOUNTER, true);
        mem.set(ConvergenceIds.MEM_CAPTAIN_ID, captainRecord.getId());
        mem.set(ConvergenceIds.MEM_MAKE_HOSTILE, true);

        loc.addEntity(fleet);
        fleet.setLocation(pos.x, pos.y);
        fleet.addAssignment(FleetAssignment.ORBIT_PASSIVE, orbitTarget, 1000000f, "drifting");
        fleet.forceSync();

        data.setEncounterFleet(fleet);
        data.setEncounterCaptainId(captainRecord.getId());
        data.setEncounterShipMemberId(member.getId());
        data.setEncounterLocationName(loc.getName());
        data.setEncounterCreated(true);

        applyToFleet(fleet);
        ConvergenceLog.info("Spawned test encounter in " + loc.getName() + " at (" + (int) pos.x + ", " + (int) pos.y
                + "): " + shipRecord.getOriginalShipName() + " [" + shipRecord.getStage() + "] commanded by "
                + captainRecord.getIdentity() + " [" + captainRecord.getStage() + "]");
        return fleet;
    }

    public static void despawnEncounter(ConvergenceData data) {
        CampaignFleetAPI fleet = data.getEncounterFleet();
        if (fleet != null && fleet.isAlive()) {
            fleet.despawn();
            ConvergenceLog.info("Despawned previous encounter fleet.");
        }
        data.setEncounterFleet(null);
    }

    private static String pickVariant() {
        for (int i = 0; i < TEST_VARIANTS.length; i++) {
            if (Global.getSettings().doesVariantExist(TEST_VARIANTS[i])) return TEST_VARIANTS[i];
        }
        return TEST_VARIANTS[TEST_VARIANTS.length - 1];
    }

    /**
     * Prefers uninhabited systems with Domain-era ruins or derelicts, far from
     * the core, avoiding Remnant and hidden systems.
     */
    private static StarSystemAPI pickRemoteSystem(Random random) {
        Vector2f core = new Vector2f(0f, 0f);
        StarSystemAPI corvus = Global.getSector().getStarSystem("Corvus");
        if (corvus != null) core = corvus.getLocation();

        List preferred = new ArrayList();
        List acceptable = new ArrayList();
        List fallback = new ArrayList();
        for (Iterator it = Global.getSector().getStarSystems().iterator(); it.hasNext();) {
            StarSystemAPI system = (StarSystemAPI) it.next();
            if (pickOrbitTargetOrNull(system) == null) continue;
            if (system.hasTag("theme_hidden") || system.hasTag("theme_remnant")) continue;
            if (system.hasTag("theme_core") || system.hasTag("theme_core_populated")) continue;
            if (!Misc.getMarketsInLocation(system).isEmpty()) continue;
            fallback.add(system);
            if (distanceLy(core, system.getLocation()) < MIN_DISTANCE_FROM_CORE_LY) continue;
            acceptable.add(system);
            if (system.hasTag("theme_ruins") || system.hasTag("theme_derelict")) preferred.add(system);
        }
        List pool = !preferred.isEmpty() ? preferred : (!acceptable.isEmpty() ? acceptable : fallback);
        if (pool.isEmpty()) return null;
        return (StarSystemAPI) pool.get(random.nextInt(pool.size()));
    }

    private static float distanceLy(Vector2f a, Vector2f b) {
        float dx = a.x - b.x;
        float dy = a.y - b.y;
        return (float) Math.sqrt(dx * dx + dy * dy) / UNITS_PER_LY;
    }

    private static SectorEntityToken pickOrbitTarget(StarSystemAPI system) {
        SectorEntityToken t = pickOrbitTargetOrNull(system);
        if (t != null) return t;
        return system.createToken(0f, 0f);
    }

    private static SectorEntityToken pickOrbitTargetOrNull(StarSystemAPI system) {
        for (Iterator it = system.getPlanets().iterator(); it.hasNext();) {
            PlanetAPI planet = (PlanetAPI) it.next();
            if (!planet.isStar()) return planet;
        }
        return null;
    }

    // ---- stage changes ------------------------------------------------------

    /** Changes only the captain's stage; the ship is untouched. */
    public static boolean setCaptainStage(String captainId, String stage) {
        AssimilationState state = ConvergenceData.get().getState();
        boolean changed = state.setCaptainStage(captainId, stage);
        if (changed) {
            CaptainRecord r = state.getCaptain(captainId);
            ConvergenceLog.info("Captain " + r.getIdentity() + ": " + r.getPreviousStage() + " -> " + r.getStage());
            reapplyAll();
        }
        return changed;
    }

    /** Changes only the ship's stage; the captain is untouched. */
    public static boolean setShipStage(String memberId, String stage) {
        AssimilationState state = ConvergenceData.get().getState();
        boolean changed = state.setShipStage(memberId, stage);
        if (changed) {
            ShipRecord r = state.getShip(memberId);
            ConvergenceLog.info("Ship " + r.getOriginalShipName() + " (" + memberId + "): "
                    + r.getPreviousStage() + " -> " + r.getStage());
            reapplyAll();
        }
        return changed;
    }

    /** Pushes stored stages onto live fleets: the encounter fleet and, for later recovery work, the player's. */
    public static void reapplyAll() {
        ConvergenceData data = ConvergenceData.get();
        CampaignFleetAPI fleet = data.getEncounterFleet();
        if (fleet != null && fleet.isAlive()) applyToFleet(fleet);
        CampaignFleetAPI player = Global.getSector().getPlayerFleet();
        if (player != null) applyToFleet(player);
    }

    private static void applyToFleet(CampaignFleetAPI fleet) {
        AssimilationState state = ConvergenceData.get().getState();
        List members = fleet.getFleetData().getMembersListCopy();
        for (Iterator it = members.iterator(); it.hasNext();) {
            FleetMemberAPI member = (FleetMemberAPI) it.next();
            ShipRecord ship = state.getShip(member.getId());
            PersonAPI captain = member.getCaptain();
            CaptainRecord captainRecord = captain == null ? null : state.getCaptain(captain.getId());
            if (captainRecord != null) applyCaptainStage(captain, captainRecord);

            if (member.isFlagship() && fleet.getMemoryWithoutUpdate().getBoolean(ConvergenceIds.MEM_ENCOUNTER)) {
                MemoryAPI mem = fleet.getMemoryWithoutUpdate();
                if (ship != null) mem.set(ConvergenceIds.MEM_SHIP_STAGE, ship.getStage());
                if (captainRecord != null) mem.set(ConvergenceIds.MEM_CAPTAIN_STAGE, captainRecord.getStage());
            }
        }
        // The commander is not always a member's captain (e.g. after combat losses); keep them in sync too.
        PersonAPI commander = fleet.getCommander();
        if (commander != null) {
            CaptainRecord r = state.getCaptain(commander.getId());
            if (r != null) applyCaptainStage(commander, r);
        }
    }

    /**
     * Applies a captain's stage to their person: portrait and a memory flag.
     * The name and original identity are never changed here.
     */
    private static void applyCaptainStage(PersonAPI person, CaptainRecord record) {
        String portrait = PortraitConfig.get().resolve(record.getIdentity(), record.getStage());
        if (portrait != null) person.setPortraitSprite(portrait);
        person.getMemoryWithoutUpdate().set(ConvergenceIds.MEM_PERSON_STAGE, record.getStage());
    }

    // ---- reporting ------------------------------------------------------------

    public static List statusLines() {
        ConvergenceData data = ConvergenceData.get();
        List lines = new ArrayList();
        lines.add(summaryLine(data));
        CampaignFleetAPI fleet = data.getEncounterFleet();
        if (fleet != null && fleet.isAlive()) {
            LocationAPI loc = fleet.getContainingLocation();
            lines.add("Encounter fleet: '" + fleet.getName() + "' in " + (loc == null ? "?" : loc.getName())
                    + " at (" + (int) fleet.getLocation().x + ", " + (int) fleet.getLocation().y + ")");
        } else if (data.isEncounterCreated()) {
            lines.add("Encounter fleet: no longer present (last seen in " + data.getEncounterLocationName() + ")");
        } else {
            lines.add("Encounter fleet: not spawned");
        }
        lines.addAll(data.getState().describe());
        return lines;
    }

    private static String summaryLine(ConvergenceData data) {
        AssimilationState state = data.getState();
        return "Convergence: " + state.getCaptainIds().size() + " captain(s), " + state.getShipIds().size()
                + " ship(s), encounter " + (data.isEncounterCreated() ? "created in " + data.getEncounterLocationName() : "not created");
    }
}
