package kete.convergence.world;

import com.fs.starfarer.api.EveryFrameScript;
import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.CampaignFleetAPI;
import com.fs.starfarer.api.campaign.FleetAssignment;
import com.fs.starfarer.api.campaign.InteractionDialogAPI;
import com.fs.starfarer.api.campaign.LocationAPI;
import com.fs.starfarer.api.campaign.SectorEntityToken;
import com.fs.starfarer.api.campaign.SectorEntityToken.VisibilityLevel;
import com.fs.starfarer.api.campaign.StarSystemAPI;
import com.fs.starfarer.api.impl.campaign.ids.Tags;
import com.fs.starfarer.api.util.Misc;
import kete.convergence.ConvIds;
import kete.convergence.campaign.CaptainAssimilation;
import kete.convergence.campaign.CaptainIdentity;
import kete.convergence.campaign.ConvergenceRegistry;
import org.apache.log4j.Logger;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Puts Convergence fleets into the world and runs their disguises.
 *
 * Like the Remnant, the Convergence lives in a set of remote "Convergence
 * systems", chosen once per save to match the number of active Remnant
 * systems. Entering one populates it (sleepers at derelicts, sometimes an
 * impostor) unless Convergence fleets are already there; a cleared system
 * regrows after a while. Elsewhere encounters are rare strays:
 *  - after salvaging a derelict, station, probe etc. in any unclaimed,
 *    non-Remnant system (ambush, revealed; likeliest in Convergence systems);
 *  - on entering another remote system: a sleeper or an impostor.
 * Impostors close on the player and reveal themselves on a lucky sensor check,
 * at close range, or when the player opens comms with them.
 *
 * Saved with the game (registered once, kept in the sector's persistent data).
 */
public class ConvergenceFleetManager implements EveryFrameScript {
    private static final Logger log = Global.getLogger(ConvergenceFleetManager.class);
    private static final String KEY = "convergence_fleet_manager";

    public static final String SYSTEM_TAG = "conv_system";

    private final List<TrackedFleet> fleets = new ArrayList<>();
    /** Ambush nebulae still to clear. Null in saves from before they existed. */
    private List<Mist.Cloud> mists;
    /** This save's Convergence systems; chosen on the first frame. */
    private final List<StarSystemAPI> systems = new ArrayList<>();
    private boolean systemsChosen;
    /** When each Convergence system was last populated. */
    private final Map<StarSystemAPI, Long> lastSeeded = new HashMap<>();
    private long lastSalvageSpawn = Long.MIN_VALUE;
    /** A salvage site the player opened a dialog with; checked once the dialog closes. */
    private SectorEntityToken pendingSalvage;
    /** Where that site was: a salvaged site is removed and no longer knows. */
    private LocationAPI pendingSalvageLocation;
    private long lastEntrySpawn = Long.MIN_VALUE;
    private LocationAPI lastLocation;

    /** The sector's manager, created and registered on first use. */
    public static ConvergenceFleetManager get() {
        Map<String, Object> data = Global.getSector().getPersistentData();
        Object o = data.get(KEY);
        if (o instanceof ConvergenceFleetManager) return (ConvergenceFleetManager) o;
        ConvergenceFleetManager m = new ConvergenceFleetManager();
        data.put(KEY, m);
        Global.getSector().addScript(m);
        return m;
    }

    @Override
    public boolean isDone() {
        return false;
    }

    @Override
    public boolean runWhilePaused() {
        return true;  // so a salvage ambush can follow the dialog at once; everything else waits for unpause
    }

    @Override
    public void advance(float amount) {
        kete.convergence.Guard.run("Convergence fleets", () -> advanceGuarded(amount));
    }

    private void advanceGuarded(float amount) {
        CampaignFleetAPI player = Global.getSector().getPlayerFleet();
        if (player == null) return;

        if (pendingSalvage != null && !Global.getSector().getCampaignUI().isShowingDialog()) {
            SectorEntityToken site = pendingSalvage;
            LocationAPI where = pendingSalvageLocation;
            pendingSalvage = null;
            pendingSalvageLocation = null;
            if (!site.isAlive() || site.isExpired() || site.hasTag(Tags.FADING_OUT_AND_EXPIRING)
                    || site.getContainingLocation() == null) {
                onSalvaged(where);
            }
        }
        if (Global.getSector().isPaused()) return;

        if (!systemsChosen) {
            systemsChosen = true;
            chooseSystems();
            assignRatings();
        }
        if (!testChecked) {
            testChecked = true;
            assignRatings(); // saves rated before ratings followed distance are re-rated once
            testSystems();
        }
        cleanup();
        // its own guard, so a storm failure can't switch off the whole fleet manager
        kete.convergence.Guard.run("orbital storms", () -> OrbitClouds.get().advance(amount));
        kete.convergence.Guard.run("cloud habitats", () -> CloudHabitats.get().advance(this));

        LocationAPI loc = player.getContainingLocation();
        if (loc != lastLocation) {
            lastLocation = loc;
            if (loc instanceof StarSystemAPI) onEnterSystem((StarSystemAPI) loc, player);
        }

        for (TrackedFleet t : new ArrayList<>(fleets)) {
            if (t.disguised && t.fleet.getContainingLocation() == loc) updateImpostor(t, player);
        }
    }

    private void cleanup() {
        Iterator<TrackedFleet> it = fleets.iterator();
        while (it.hasNext()) {
            TrackedFleet t = it.next();
            if (!t.fleet.isAlive() || t.fleet.isEmpty()) it.remove();
        }
        if (mists != null) {
            Iterator<Mist.Cloud> m = mists.iterator();
            while (m.hasNext()) {
                Mist.Cloud c = m.next();
                if (c == null) { m.remove(); continue; }
                kete.convergence.Guard.run("the ambush mist", c::update);
                MistStorm visual = MistStorm.of(c.visual);
                if (visual != null) visual.ensureMapTerrain();
                if (c.due()) {
                    c.clear();
                    m.remove();
                }
            }
        }
    }

    /** Start dispersal only for the cloud attached to a fleet in this battle. */
    public void onMistBattleFinished(com.fs.starfarer.api.campaign.BattleAPI battle) {
        if (battle == null || !battle.isPlayerInvolved() || mists == null) return;
        List<CampaignFleetAPI> enemies = new ArrayList<>(battle.getNonPlayerSideSnapshot());
        enemies.addAll(battle.getNonPlayerSide());
        for (Mist.Cloud cloud : mists) {
            if (cloud != null && cloud.ambusher != null && enemies.contains(cloud.ambusher)) cloud.endBattle();
        }
    }

    public CampaignFleetAPI spawnFromCloud(SectorEntityToken cloud) {
        CampaignFleetAPI player = Global.getSector().getPlayerFleet();
        if (player == null || cloud == null || player.getContainingLocation() != cloud.getContainingLocation()
                || fleets.size() >= SpawnConfig.maxActiveFleets) return null;
        if (!(cloud.getContainingLocation() instanceof StarSystemAPI)) return null; // cloud encounters belong to star systems
        MistStorm storm = MistStorm.of(cloud);
        if (storm == null) return null;
        Random rng = new Random();
        StarSystemAPI system = (StarSystemAPI) cloud.getContainingLocation();
        int rating = ratingOf(system);
        // anywhere from a small fleet up to the fleets that live in this system at its threat rating
        float[] resident = rating > 0 ? SpawnConfig.rating(rating).impostorFP : SpawnConfig.impostorFP;
        int residentShips = rating > 0 ? SpawnConfig.rating(rating).maxShips : SpawnConfig.maxShipsPerFleet;
        float r = Math.max(0.5f, SettledSpace.remoteness(system.getCenter()));
        float residentFP = resident[0] + (resident[1] - resident[0]) * r;
        float t = rng.nextFloat();
        float budget = Math.max(SpawnConfig.cloudSmallFP,
                SpawnConfig.cloudSmallFP + (residentFP - SpawnConfig.cloudSmallFP) * t) * (0.9f + 0.2f * rng.nextFloat());
        int maxShips = Math.max(1, Math.round(SpawnConfig.cloudSmallShips
                + Math.max(0, residentShips - SpawnConfig.cloudSmallShips) * t));
        FleetBuilder.Spec request = new FleetBuilder.Spec(rating, budget, maxShips);
        request.skipTestOnslaught = true;
        FleetBuilder.Built b = FleetBuilder.build(FleetKind.AMBUSH, 1f, false, rng, request);
        if (b == null) return null;
        LocationAPI loc = cloud.getContainingLocation();
        float phase = rng.nextFloat();
        org.lwjgl.util.vector.Vector2f point = storm.gasPoint(phase);
        loc.spawnFleet(cloud, point.x - cloud.getLocation().x, point.y - cloud.getLocation().y, b.fleet);
        track(b, FleetKind.AMBUSH, false);
        bindToCloud(b.fleet, cloud, phase);
        return b.fleet;
    }

    public void bindToCloud(CampaignFleetAPI fleet, SectorEntityToken cloud, float phase) {
        for (TrackedFleet t : fleets) if (t.fleet == fleet && t.homeCloud == null) {
            t.homeCloud = cloud; t.cloudPhase = phase;
            t.cloudBornAt = now();
            fleet.getMemoryWithoutUpdate().unset(com.fs.starfarer.api.impl.campaign.ids.MemFlags.MEMORY_KEY_MAKE_ALWAYS_PURSUE);
            fleet.clearAssignments();
            MistStorm gas = MistStorm.of(cloud);
            if (gas != null && cloud.getContainingLocation() != null) {
                t.cloudWaypoint = cloud.getContainingLocation().createToken(gas.gasPoint(phase));
                fleet.addAssignment(FleetAssignment.GO_TO_LOCATION, t.cloudWaypoint, 2f, "remaining within the cloud");
            }
            return;
        }
    }

    public SectorEntityToken addHabitat(StarSystemAPI system, float x, float y, float radius, Random rng) {
        Mist.Cloud cloud = Mist.add(system, x, y, radius, Float.MAX_VALUE, rng);
        if (cloud == null) return null;
        cloud.habitat = true;
        if (mists == null) mists = new ArrayList<>();
        mists.add(cloud);
        return cloud.visual;
    }

    public List<SectorEntityToken> scatteredHabitatClouds(LocationAPI location) {
        List<SectorEntityToken> result = new ArrayList<>();
        if (mists != null) for (Mist.Cloud c : mists) {
            if (c != null && c.habitat && !c.debug && c.visual != null && c.visual.isAlive() && c.where == location) result.add(c.visual);
        }
        return result;
    }

    public List<SectorEntityToken> habitatClouds(com.fs.starfarer.api.campaign.LocationAPI loc) {
        List<SectorEntityToken> result = new ArrayList<>();
        if (mists != null) for (Mist.Cloud c : mists) {
            if (c != null && !c.debug && c.visual != null && c.visual.isAlive() && c.where == loc && !c.due()) result.add(c.visual);
        }
        result.addAll(OrbitClouds.get().clouds(loc));
        return result;
    }

    public String debugCloud(String action, int image, int style) {
        CampaignFleetAPI player = Global.getSector().getPlayerFleet();
        if (player == null) return "No player fleet.";
        LocationAPI loc = player.getContainingLocation();
        if ("orbit".equals(action)) return OrbitClouds.get().add(loc instanceof StarSystemAPI ? (StarSystemAPI)loc : null, true, true, image);
        if ("status".equals(action)) {
            int scattered = 0;
            if (mists != null) for (Mist.Cloud c : mists) if (c != null && c.habitat && c.where == loc) scattered++;
            return "Scattered persistent clouds: " + scattered + "\n" + OrbitClouds.get().status();
        }
        if ("clear".equals(action)) {
            if (mists != null) {
                Iterator<Mist.Cloud> it = mists.iterator();
                while (it.hasNext()) { Mist.Cloud c = it.next(); if (c != null && c.debug) { c.clear(); it.remove(); } }
            }
            OrbitClouds.get().clearDebug();
            return "Debug clouds removed; natural clouds and fleets retained.";
        }
        if ("spawn".equals(action)) {
            Mist.Cloud c;
            if (image >= 7 && loc != null && !loc.isHyperspace()) {
                c = new Mist.Cloud(null, loc, Global.getSector().getClock().getTimestamp(), 10f);
                c.visual = loc.addCustomEntity(null, null, "conv_mist_storm", "neutral");
                c.visual.getLocation().set(player.getLocation());
                MistStorm made = MistStorm.of(c.visual);
                if (made != null) made.setup(840f, new Random());
            } else c = Mist.add(loc, player.getLocation().x, player.getLocation().y, 840f, 10f, new Random());
            if (c == null) return "Debug mist needs a normal star system.";
            c.debug = true;
            MistStorm made = MistStorm.of(c.visual);
            if (made == null) { c.clear(); return "The storm entity could not be created."; }
            made.configure(image, style);
            made.ensureMapTerrain();
            if (mists == null) mists = new ArrayList<>();
            mists.add(c);
            return "Debug cloud " + image + " spawned, motion=" + style + ". Fade-in: 0.25d.";
        }
        Mist.Cloud selected = null;
        if (mists != null) for (Mist.Cloud c : mists) if (c != null && c.debug && c.where == loc) selected = c;
        if (selected == null) return "Spawn a debug cloud first.";
        MistStorm plugin = MistStorm.of(selected.visual);
        if (plugin == null) return "That debug cloud has no storm attached.";
        if ("motion".equals(action) || "sprite".equals(action)) plugin.configure(image, style);
        else if ("flash".equals(action)) plugin.triggerFlash();
        else if ("lighting".equals(action)) plugin.lighting(image);
        else if ("fade".equals(action)) selected.endBattle();
        return "Debug cloud updated: " + action;
    }

    // ------------------------------------------------------------------ triggers

    /**
     * After the player salvaged a site (derelict ship, station, probe...): the site
     * was used up during the dialog. Ambushes happen only in unclaimed space:
     * never in Remnant systems or systems with a market.
     */
    private void onSalvaged(LocationAPI loc) {
        CampaignFleetAPI pf = Global.getSector().getPlayerFleet();
        if (loc == null || pf.getContainingLocation() != loc) return;
        boolean home = loc instanceof StarSystemAPI && systems.contains((StarSystemAPI) loc);
        if (!home) {
            if (fleets.size() >= SpawnConfig.maxActiveFleets) return;
            if (!cooledDown(lastSalvageSpawn, SpawnConfig.salvageCooldownDays)) return;
            if (loc instanceof StarSystemAPI) {
                StarSystemAPI sys = (StarSystemAPI) loc;
                if (sys.hasTag(Tags.THEME_REMNANT) || sys.hasTag(Tags.THEME_CORE)
                        || !Global.getSector().getEconomy().getMarkets(sys).isEmpty()) return;
            }
        }
        float r = SettledSpace.remoteness(pf);  // the player is right by the site
        Random rng = new Random();
        float chance = home ? SpawnConfig.salvageConvergenceSystemChance : SpawnConfig.salvageChance * (1f + r);
        if (rng.nextFloat() >= SpawnConfig.chance(chance)) return;

        // Roll a fresh budget against the player's warship fleet score for each ambush.
        float playerScore = FleetBuilder.playerFleetRating();
        if (playerScore <= 0f) return;
        float multiplier = SpawnConfig.ambushRatingMin
                + rng.nextFloat() * (SpawnConfig.ambushRatingMax - SpawnConfig.ambushRatingMin);
        float budget = multiplier * playerScore;
        int rating = loc instanceof StarSystemAPI ? ratingOf((StarSystemAPI) loc) : 0;
        FleetBuilder.Built b = FleetBuilder.build(FleetKind.AMBUSH, r, false, rng,
                new FleetBuilder.Spec(rating, budget, SpawnConfig.ambushMaxShips));
        if (b == null) return;
        float angle = rng.nextFloat() * 360f;
        float dist = 900f + rng.nextFloat() * 400f;
        // the site is gone; spawn relative to the player, who is right next to where it was
        loc.spawnFleet(pf, cos(angle) * dist, sin(angle) * dist, b.fleet);
        // a nebula forms around the player, and the ambush comes out of it straight at them
        boolean mist = false;
        if (SpawnConfig.ambushMist) {
            try {
                Mist.Cloud cloud = Mist.add(loc, pf.getLocation().x, pf.getLocation().y,
                        SpawnConfig.ambushMistRadius, SpawnConfig.ambushMistDays, rng);
                if (cloud != null) {
                    if (mists == null) mists = new ArrayList<>();
                    cloud.ambusher = b.fleet;
                    mists.add(cloud);
                    mist = true;
                }
            } catch (RuntimeException ex) {
                log.warn("Convergence: couldn't raise the ambush nebula", ex);
            }
        }
        b.fleet.clearAssignments();
        b.fleet.addAssignment(FleetAssignment.INTERCEPT, pf, 20f, "converging");
        b.fleet.addAssignment(FleetAssignment.GO_TO_LOCATION_AND_DESPAWN,
                loc instanceof StarSystemAPI ? ((StarSystemAPI) loc).getCenter() : pf, 60f, "withdrawing");
        track(b, FleetKind.AMBUSH, false);
        lastSalvageSpawn = now();

        message(mist
                ? "As the salvage teams finish, a mist blooms out of nothing around your fleet and swallows the stars. Drive signatures "
                        + "light one by one in it. The transponders belong to ships reported missing. They are coming towards you."
                : "As the salvage teams finish, drive signatures light one by one in the dark nearby. "
                        + "The transponders belong to ships reported missing. They are coming towards you.");
    }

    private void onEnterSystem(StarSystemAPI system, CampaignFleetAPI player) {
        if (systems.contains(system)) {
            migrateResidentSleepers(system);
            populate(system);
            return;
        }
        if (fleets.size() >= SpawnConfig.maxActiveFleets) return;
        if (!cooledDown(lastEntrySpawn, SpawnConfig.entryCooldownDays)) return;
        if (system.hasTag(Tags.THEME_HIDDEN) || system.hasTag(Tags.SYSTEM_CUT_OFF_FROM_HYPER)) return;
        float r = SettledSpace.remoteness(player);
        if (r <= 0f) return;
        Random rng = new Random();
        if (rng.nextFloat() >= SpawnConfig.chance(SpawnConfig.entryChance * r)) return;

        List<SectorEntityToken> sites = new ArrayList<>();
        for (SectorEntityToken e : system.getEntitiesWithTag(Tags.SALVAGEABLE)) {
            if (!(e instanceof CampaignFleetAPI)) sites.add(e);
        }
        float sw = sites.isEmpty() ? 0f : SpawnConfig.sleeperWeight;
        float iw = SpawnConfig.impostorWeight;
        if (sw + iw <= 0f) return;
        boolean sleeper = rng.nextFloat() * (sw + iw) < sw;
        if (sleeper) {
            spawnSleeper(system, sites.get(rng.nextInt(sites.size())), r, rng, 0);
        } else {
            spawnImpostor(system, r, rng, 0, true);
        }
        lastEntrySpawn = now();
    }

    // ------------------------------------------------------ Convergence systems

    /** Picks this save's Convergence systems: as many as active Remnant systems, remote, spread out. */
    private void chooseSystems() {
        int remnant = 0;
        List<StarSystemAPI> pool = new ArrayList<>();
        List<Float> weights = new ArrayList<>();
        for (StarSystemAPI sys : Global.getSector().getStarSystems()) {
            if (sys.hasTag(Tags.THEME_REMNANT)) {
                if (!sys.hasTag(Tags.THEME_REMNANT_NO_FLEETS) && !sys.hasTag(Tags.THEME_REMNANT_DESTROYED)) remnant++;
                continue;
            }
            if (sys.hasTag(SYSTEM_TAG)) {  // already chosen in this save (e.g. by an older version)
                systems.add(sys);
                continue;
            }
            if (sys.hasTag(Tags.THEME_HIDDEN) || sys.hasTag(Tags.SYSTEM_CUT_OFF_FROM_HYPER) || sys.hasTag(Tags.THEME_CORE)
                    || sys.getHyperspaceAnchor() == null || SettledSpace.isSettled(sys)
                    || !Global.getSector().getEconomy().getMarkets(sys).isEmpty()) continue;
            float r = SpawnConfig.testMode ? 1f : SettledSpace.remoteness(sys.getCenter());
            if (r <= 0f) continue;
            int sites = 0;
            for (SectorEntityToken e : sys.getEntitiesWithTag(Tags.SALVAGEABLE)) {
                if (!(e instanceof CampaignFleetAPI)) sites++;
            }
            float w = r * (1f + SpawnConfig.systemsSalvageSiteBonus * Math.min(sites, 6));
            if (sys.hasTag(Tags.THEME_DERELICT) || sys.hasTag(Tags.THEME_RUINS)) w *= SpawnConfig.systemsDerelictThemeBonus;
            pool.add(sys);
            weights.add(w);
        }
        int target = Math.max(SpawnConfig.systemsMinCount, Math.round(remnant * SpawnConfig.systemsRemnantMultiplier));
        Random rng = new Random();
        while (systems.size() < target && !pool.isEmpty()) {
            float total = 0f;
            for (float w : weights) total += w;
            float roll = rng.nextFloat() * total;
            int i = 0;
            for (; i < pool.size() - 1; i++) {
                roll -= weights.get(i);
                if (roll <= 0f) break;
            }
            StarSystemAPI pick = pool.remove(i);
            weights.remove(i);
            if (tooClose(pick)) continue;
            pick.addTag(SYSTEM_TAG);
            systems.add(pick);
        }
        StringBuilder names = new StringBuilder();
        for (StarSystemAPI sys : systems) names.append(names.length() > 0 ? ", " : "").append(sys.getName());
        log.info("Convergence: " + systems.size() + " Convergence system(s) for " + remnant
                + " active Remnant system(s): " + names);
    }

    /** Not saved: checked once per session. */
    private transient boolean testChecked;
    private static final String TEST_TAG = "conv_test_system";

    /**
     * Test mode: every unclaimed system (no markets, not core, Remnant, hidden or cut off) becomes a Convergence
     * system for testing, rated like the rest. Turning test mode off hands them back on the next load; the ones
     * picked normally stay.
     */
    private void testSystems() {
        if (SpawnConfig.testMode) {
            int added = 0;
            for (StarSystemAPI sys : Global.getSector().getStarSystems()) {
                if (sys.hasTag(SYSTEM_TAG) || sys.hasTag(Tags.THEME_REMNANT) || sys.hasTag(Tags.THEME_HIDDEN)
                        || sys.hasTag(Tags.SYSTEM_CUT_OFF_FROM_HYPER) || sys.hasTag(Tags.THEME_CORE)
                        || sys.getHyperspaceAnchor() == null || !Global.getSector().getEconomy().getMarkets(sys).isEmpty()) continue;
                sys.addTag(SYSTEM_TAG);
                sys.addTag(TEST_TAG);
                if (!systems.contains(sys)) systems.add(sys);
                added++;
            }
            if (added > 0) {
                assignRatings();
                log.info("Convergence: TEST MODE: " + added + " more system(s) made Convergence systems");
                message("Test mode: " + added + " unclaimed systems are now Convergence systems.");
            }
        } else {
            int removed = 0;
            for (StarSystemAPI sys : Global.getSector().getStarSystems()) {
                if (!sys.hasTag(TEST_TAG)) continue;
                sys.removeTag(TEST_TAG);
                sys.removeTag(SYSTEM_TAG);
                systems.remove(sys);
                removed++;
            }
            if (removed > 0) log.info("Convergence: test mode off: " + removed + " test system(s) handed back");
        }
    }

    private boolean tooClose(StarSystemAPI sys) {
        for (StarSystemAPI other : systems) {
            if (Misc.getDistanceLY(sys.getHyperspaceAnchor(), other.getHyperspaceAnchor()) < SpawnConfig.systemsMinSpacingLY) return true;
        }
        return false;
    }

    public List<StarSystemAPI> systems() {
        return systems;
    }

    // ------------------------------------------------------------ challenge ratings

    private static final String MEM_RATING = "$conv_rating";

    /** A Convergence system's challenge rating, 1 to 3; 0 for any other system. Kept in the system's own memory. */
    public static int ratingOf(StarSystemAPI sys) {
        if (sys == null || !sys.hasTag(SYSTEM_TAG)) return 0;
        return sys.getMemoryWithoutUpdate().getInt(MEM_RATING);
    }

    /**
     * Gives every Convergence system without one a rating of 1 to 3, spread as evenly as possible:
     * each new system takes whichever rating is least used so far (ties at random). Older saves are
     * covered too: their systems get theirs the first time this runs.
     */
    /** Set on a system once its rating comes from its distance (older saves are re-rated once). */
    private static final String MEM_RATED_BY_DISTANCE = "$conv_ratedByDistance";

    /**
     * Threat rating by distance from the core worlds: systems just past where the Convergence starts appearing are
     * low (1), systems at the edge of known space are high (3). Distance is measured from the nearest settled
     * system, from minDistanceLY up to the furthest reachable system in the Sector, and split into thirds (by
     * default; "ratingSplits" in spawning.json). Rated once and kept, so a later colony nearby doesn't change it;
     * saves rated the old way are re-rated once, and any beacon already raised is updated to match.
     */
    private void assignRatings() {
        float edge = -1f;
        for (StarSystemAPI sys : systems) {
            if (sys == null || sys.getMemoryWithoutUpdate().getBoolean(MEM_RATED_BY_DISTANCE)) continue;
            if (edge < 0f) edge = edgeOfKnownSpaceLY();
            int old = ratingOf(sys);
            int rating = ratingByDistance(SettledSpace.distanceLY(sys.getCenter()), edge);
            sys.getMemoryWithoutUpdate().set(MEM_RATING, rating);
            sys.getMemoryWithoutUpdate().set(MEM_RATED_BY_DISTANCE, true);
            log.info("Convergence: " + sys.getName() + " has challenge rating " + rating
                    + (old > 0 && old != rating ? " (was " + old + ")" : ""));
            if (old > 0 && old != rating) WarningBeacons.relevel(sys, rating);
        }
    }

    /** The distance (LY) from settled space of the furthest system a fleet could reach. */
    private static float edgeOfKnownSpaceLY() {
        float edge = 0f;
        for (StarSystemAPI sys : Global.getSector().getStarSystems()) {
            if (sys.getHyperspaceAnchor() == null || sys.hasTag(Tags.THEME_HIDDEN)
                    || sys.hasTag(Tags.SYSTEM_CUT_OFF_FROM_HYPER)) continue;
            float d = SettledSpace.distanceLY(sys.getCenter());
            if (d < 1e6f && d > edge) edge = d;
        }
        return edge;
    }

    /** 1 near minDistanceLY, 3 near the edge of known space. */
    static int ratingByDistance(float distanceLY, float edgeLY) {
        float span = Math.max(0.01f, edgeLY - SpawnConfig.minDistanceLY);
        float t = Math.max(0f, Math.min(1f, (distanceLY - SpawnConfig.minDistanceLY) / span));
        if (t < SpawnConfig.ratingSplits[0]) return 1;
        if (t < SpawnConfig.ratingSplits[1]) return 2;
        return 3;
    }

    private void migrateResidentSleepers(StarSystemAPI system) {
        Random random=new Random();
        for(TrackedFleet old:new ArrayList<>(fleets)) {
            if(old.kind!=FleetKind.SLEEPER || old.fleet.getContainingLocation()!=system || old.fleet.getBattle()!=null)continue;
            CampaignFleetAPI replacement=spawnImpostor(system,Math.max(0.5f,SettledSpace.remoteness(system.getCenter())),random,ratingOf(system));
            if(replacement!=null){system.removeEntity(old.fleet);fleets.remove(old);}
        }
    }

    /** Fills a Convergence system with its residents if none are there and it has had time to regrow. */
    private void populate(StarSystemAPI system) {
        for (TrackedFleet t : fleets) {
            if (t.fleet.getContainingLocation() == system) return;
        }
        Long last = lastSeeded.get(system);
        if (last != null && !cooledDown(last, SpawnConfig.regrowDays)) return;
        Random rng = new Random();
        float r = Math.max(0.5f, SettledSpace.remoteness(system.getCenter()));
        // the system's challenge rating decides how many, how big and how far along
        int rating = ratingOf(system);
        float[] residentCounts = rating > 0 ? SpawnConfig.rating(rating).sleepers : SpawnConfig.residentSleepers;
        float impostorChance = rating > 0 ? SpawnConfig.rating(rating).impostorChance : SpawnConfig.residentImpostorChance;
        int lo = Math.round(residentCounts[0]);
        int hi = Math.round(residentCounts[1]);
        int n = lo + (hi > lo ? rng.nextInt(hi - lo + 1) : 0);
        for (int i = 0; i < n; i++) {
            spawnImpostor(system, r, rng, rating);
        }
        if (rng.nextFloat() < SpawnConfig.chance(impostorChance)) spawnImpostor(system, r, rng, rating);
        lastSeeded.put(system, now());
        log.info("Convergence: populated Convergence system " + system.getName() + " (rating " + rating + ") with " + n + " resident impostor(s)");
    }

    private void spawnSleeper(StarSystemAPI system, SectorEntityToken site, float r, Random rng, int rating) {
        FleetBuilder.Built b = FleetBuilder.build(FleetKind.SLEEPER, r, false, rng, rating > 0 ? new FleetBuilder.Spec(rating, 0f, 0) : null);
        if (b == null) return;
        float angle = rng.nextFloat() * 360f;
        float dist = 150f + rng.nextFloat() * 150f;
        system.spawnFleet(site, cos(angle) * dist, sin(angle) * dist, b.fleet);
        b.fleet.setTransponderOn(false);
        b.fleet.addAssignment(FleetAssignment.DEFEND_LOCATION, site, SpawnConfig.sleeperLifetimeDays, "lying dormant");
        b.fleet.addAssignment(FleetAssignment.GO_TO_LOCATION_AND_DESPAWN, system.getCenter(), 60f, "drifting");
        track(b, FleetKind.SLEEPER, false);
        log.info("Convergence: sleeper fleet at " + site.getName() + " in " + system.getName());
    }

    private CampaignFleetAPI spawnImpostor(StarSystemAPI system,float r,Random rng,int rating) {
        return spawnImpostor(system,r,rng,rating,false);
    }
    private CampaignFleetAPI spawnImpostor(StarSystemAPI system, float r, Random rng, int rating,boolean arrivalCloud) {
        FleetBuilder.Built b = FleetBuilder.build(FleetKind.IMPOSTOR, r, true, rng, rating > 0 ? new FleetBuilder.Spec(rating, 0f, 0) : null);
        if (b == null) return null;
        float angle = rng.nextFloat() * 360f;
        float dist = 4000f + rng.nextFloat() * 3000f;
        system.spawnFleet(system.getCenter(), cos(angle) * dist, sin(angle) * dist, b.fleet);
        if(arrivalCloud) {
            try {
                Mist.Cloud cloud=Mist.add(system,b.fleet.getLocation().x,b.fleet.getLocation().y,450f,3f,rng);
                if(cloud!=null){if(mists==null)mists=new ArrayList<>();mists.add(cloud);}
            } catch(RuntimeException ex){log.warn("Convergence: remote impostor cloud unavailable",ex);}
        }
        b.fleet.setTransponderOn(true);
        b.fleet.addAssignment(FleetAssignment.PATROL_SYSTEM, system.getCenter(), SpawnConfig.impostorLifetimeDays, "travelling");
        b.fleet.addAssignment(FleetAssignment.GO_TO_LOCATION_AND_DESPAWN, system.getCenter(), 60f, "travelling");
        track(b, FleetKind.IMPOSTOR, true);
        log.info("Convergence: impostor '" + b.fleet.getName() + "' in " + system.getName());
        return b.fleet;
    }

    // ------------------------------------------------------------- impostors

    private void updateImpostor(TrackedFleet t, CampaignFleetAPI player) {
        CampaignFleetAPI f = t.fleet;
        if (!t.closing) {
            // move towards the player as an ordinary, friendly-looking fleet
            f.clearAssignments();
            f.addAssignment(FleetAssignment.INTERCEPT, player, SpawnConfig.impostorLifetimeDays, "approaching");
            f.addAssignment(FleetAssignment.GO_TO_LOCATION_AND_DESPAWN, player.getContainingLocation() instanceof StarSystemAPI
                    ? ((StarSystemAPI) player.getContainingLocation()).getCenter() : player, 60f, "travelling");
            t.closing = true;
        }
        if (!t.detectionRolled && f.getVisibilityLevelToPlayerFleet().ordinal() >= VisibilityLevel.COMPOSITION_DETAILS.ordinal()) {
            t.detectionRolled = true;
            if (new Random().nextFloat() < SpawnConfig.impostorDetectChance) {
                reveal(t, Reveal.SENSORS);
                return;
            }
        }
        float gap = Misc.getDistance(f, player) - f.getRadius() - player.getRadius();
        if (gap < SpawnConfig.impostorRevealRange) reveal(t, Reveal.PROXIMITY);
    }

    /** Called when the player opens an interaction dialog with anything. */
    public void onInteraction(InteractionDialogAPI dialog) {
        SectorEntityToken target = dialog == null ? null : dialog.getInteractionTarget();
        if (target == null) return;
        if (!(target instanceof CampaignFleetAPI)) {
            // a salvage site: remember it, and see after the dialog whether it was salvaged (used up)
            if (target.hasTag(Tags.SALVAGEABLE) && !target.hasTag(Tags.DEBRIS_FIELD)) {
                pendingSalvage = target;
                pendingSalvageLocation = target.getContainingLocation();
            }
            return;
        }
        for (TrackedFleet t : fleets) {
            if (t.fleet == target) WarningBeacons.ensure(Global.getSector().getPlayerFleet().getContainingLocation());
            if (t.fleet == target && t.disguised) {
                reveal(t, Reveal.COMMS);
                dialog.getTextPanel().addPara("The comm channel opens on silence. The bridge on the screen is lit "
                        + "a dull red, and the figure in the captain's chair does not blink. On your sensor display the "
                        + "other fleet's hull profiles shift and redraw themselves.", Misc.getNegativeHighlightColor());
                return;
            }
        }
    }

    private enum Reveal { SENSORS, PROXIMITY, COMMS }

    private void reveal(TrackedFleet t, Reveal how) {
        CampaignFleetAPI f = t.fleet;
        String oldName = f.getName();
        t.disguised = false;
        FleetBuilder.unmask(f, t.swaps);
        f.setFaction(ConvIds.FACTION, true);
        f.setNoFactionInName(false);
        f.setName(FleetBuilder.revealedName(f.getFleetData().getMembersListCopy().size()));
        FleetBuilder.applyRevealedFlags(f, t.kind);
        f.clearAssignments();
        CampaignFleetAPI player = Global.getSector().getPlayerFleet();
        f.addAssignment(FleetAssignment.INTERCEPT, player, 20f, "converging");
        f.addAssignment(FleetAssignment.GO_TO_LOCATION_AND_DESPAWN, player.getContainingLocation() instanceof StarSystemAPI
                ? ((StarSystemAPI) player.getContainingLocation()).getCenter() : player, 60f, "withdrawing");

        // every captain drops the act: Convergence faction, and the face of their ship's stage
        kete.convergence.campaign.LatticeCaptains.reveal(f.getFleetData().getMembersListCopy(),
                "revealed (" + how.name().toLowerCase() + ")");
        switch (how) {
            case SENSORS:
                message("Sensor analysis: the " + oldName + "'s drive signatures don't match its transponder. It is a Convergence fleet.");
                break;
            case PROXIMITY:
                message("The " + oldName + "'s transponder cuts out. Its ships are not what they claimed to be.");
                break;
            default:
                message("The " + oldName + " is a Convergence fleet.");
        }
        log.info("Convergence: impostor '" + oldName + "' revealed by " + how);
        WarningBeacons.ensure(player.getContainingLocation());
    }

    // --------------------------------------------------------------- helpers

    private void track(FleetBuilder.Built b, FleetKind kind, boolean disguised) {
        fleets.add(new TrackedFleet(b.fleet, kind, b.captain, b.identity.identityId, b.captainStage, disguised, b.swaps));
    }

    /**
     * Fleets from before every Convergence ship had a captain: crew the empty ships
     * (older saves). Disguised fleets' captains stay disguised until revealed.
     */
    public void crewFleets() {
        java.util.Random rng = new java.util.Random();
        int n = 0;
        for (TrackedFleet t : fleets) {
            if (t.fleet == null || !t.fleet.isAlive()) continue;
            String origin = t.disguised ? t.fleet.getFaction().getId() : null;
            n += kete.convergence.campaign.LatticeCaptains.crew(t.fleet.getFleetData().getMembersListCopy(),
                    origin, t.disguised, t.disguised ? t.swaps : null, rng).size();
            // fleets built before the captain-first fix spawned with the untended (penalised) CR
            for (com.fs.starfarer.api.fleet.FleetMemberAPI m : t.fleet.getFleetData().getMembersListCopy()) {
                kete.convergence.campaign.LatticeCaptains.topUp(m);
            }
        }
        if (n > 0) log.info("Convergence: gave " + n + " captain(s) to existing Convergence ships");
    }

    public List<TrackedFleet> fleets() {
        return fleets;
    }

    private static long now() {
        return Global.getSector().getClock().getTimestamp();
    }

    private static boolean cooledDown(long since, float days) {
        if (since == Long.MIN_VALUE) return true;
        return Global.getSector().getClock().getElapsedDaysSince(since) >= SpawnConfig.cooldown(days);
    }

    private static void message(String text) {
        Global.getSector().getCampaignUI().addMessage(text, Misc.getNegativeHighlightColor());
    }

    private static float cos(float deg) {
        return (float) Math.cos(Math.toRadians(deg));
    }

    private static float sin(float deg) {
        return (float) Math.sin(Math.toRadians(deg));
    }
}
