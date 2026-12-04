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
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Puts Convergence fleets into the world and runs their disguises.
 *
 * Spawns:
 *  - after a salvage operation in remote space (ambush, revealed);
 *  - on entering a remote star system: a sleeper at a derelict/salvage site,
 *    or an impostor that looks like an independent fleet.
 * Impostors close on the player and reveal themselves on a lucky sensor check,
 * at close range, or when the player opens comms with them.
 *
 * Saved with the game (registered once, kept in the sector's persistent data).
 */
public class ConvergenceFleetManager implements EveryFrameScript {
    private static final Logger log = Global.getLogger(ConvergenceFleetManager.class);
    private static final String KEY = "convergence_fleet_manager";

    private final List<TrackedFleet> fleets = new ArrayList<>();
    private long lastSalvageSpawn = Long.MIN_VALUE;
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
        return false;
    }

    @Override
    public void advance(float amount) {
        CampaignFleetAPI player = Global.getSector().getPlayerFleet();
        if (player == null) return;

        cleanup();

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
    }

    // ------------------------------------------------------------------ triggers

    /** After a salvage operation's loot screen (not after battles). */
    public void onSalvage(InteractionDialogAPI dialog) {
        SectorEntityToken target = dialog == null ? null : dialog.getInteractionTarget();
        if (target == null || target instanceof CampaignFleetAPI) return;
        if (fleets.size() >= SpawnConfig.maxActiveFleets) return;
        if (!cooledDown(lastSalvageSpawn, SpawnConfig.salvageCooldownDays)) return;
        float r = SettledSpace.remoteness(target);
        if (r <= 0f) return;
        Random rng = new Random();
        if (rng.nextFloat() >= SpawnConfig.chance(SpawnConfig.salvageChance * r)) return;

        FleetBuilder.Built b = FleetBuilder.build(FleetKind.AMBUSH, r, false, rng);
        float angle = rng.nextFloat() * 360f;
        float dist = 900f + rng.nextFloat() * 400f;
        target.getContainingLocation().spawnFleet(target, cos(angle) * dist, sin(angle) * dist, b.fleet);
        CampaignFleetAPI player = Global.getSector().getPlayerFleet();
        b.fleet.addAssignment(FleetAssignment.INTERCEPT, player, 20f, "converging");
        b.fleet.addAssignment(FleetAssignment.GO_TO_LOCATION_AND_DESPAWN, target, 60f, "withdrawing");
        track(b, FleetKind.AMBUSH, false);
        lastSalvageSpawn = now();

        dialog.getTextPanel().addPara("As the salvage teams finish, your sensors pick up drive signatures "
                + "lighting one by one in the dark nearby. The transponders belong to ships that were reported "
                + "missing. They are coming towards you.", Misc.getNegativeHighlightColor());
        message("Unknown fleet emerging near the salvage site: " + b.fleet.getName());
    }

    private void onEnterSystem(StarSystemAPI system, CampaignFleetAPI player) {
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
            spawnSleeper(system, sites.get(rng.nextInt(sites.size())), r, rng);
        } else {
            spawnImpostor(system, r, rng);
        }
        lastEntrySpawn = now();
    }

    private void spawnSleeper(StarSystemAPI system, SectorEntityToken site, float r, Random rng) {
        FleetBuilder.Built b = FleetBuilder.build(FleetKind.SLEEPER, r, false, rng);
        float angle = rng.nextFloat() * 360f;
        float dist = 150f + rng.nextFloat() * 150f;
        system.spawnFleet(site, cos(angle) * dist, sin(angle) * dist, b.fleet);
        b.fleet.setTransponderOn(false);
        b.fleet.addAssignment(FleetAssignment.DEFEND_LOCATION, site, SpawnConfig.sleeperLifetimeDays, "lying dormant");
        b.fleet.addAssignment(FleetAssignment.GO_TO_LOCATION_AND_DESPAWN, system.getCenter(), 60f, "drifting");
        track(b, FleetKind.SLEEPER, false);
        log.info("Convergence: sleeper fleet at " + site.getName() + " in " + system.getName());
    }

    private void spawnImpostor(StarSystemAPI system, float r, Random rng) {
        FleetBuilder.Built b = FleetBuilder.build(FleetKind.IMPOSTOR, r, true, rng);
        float angle = rng.nextFloat() * 360f;
        float dist = 4000f + rng.nextFloat() * 3000f;
        system.spawnFleet(system.getCenter(), cos(angle) * dist, sin(angle) * dist, b.fleet);
        b.fleet.setTransponderOn(true);
        b.fleet.addAssignment(FleetAssignment.PATROL_SYSTEM, system.getCenter(), SpawnConfig.impostorLifetimeDays, "travelling");
        b.fleet.addAssignment(FleetAssignment.GO_TO_LOCATION_AND_DESPAWN, system.getCenter(), 60f, "travelling");
        track(b, FleetKind.IMPOSTOR, true);
        log.info("Convergence: impostor '" + b.fleet.getName() + "' in " + system.getName());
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
        if (!(target instanceof CampaignFleetAPI)) return;
        for (TrackedFleet t : fleets) {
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

        CaptainIdentity id = ConvergenceRegistry.get().getCaptain(t.identityId);
        if (t.captain != null) t.captain.setFaction(ConvIds.FACTION);
        if (id != null && t.captain != null) {
            CaptainAssimilation.setStage(t.captain, id, t.captainStage, "revealed (" + how.name().toLowerCase() + ")");
        }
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
    }

    // --------------------------------------------------------------- helpers

    private void track(FleetBuilder.Built b, FleetKind kind, boolean disguised) {
        fleets.add(new TrackedFleet(b.fleet, kind, b.captain, b.identity.identityId, b.captainStage, disguised, b.swaps));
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
