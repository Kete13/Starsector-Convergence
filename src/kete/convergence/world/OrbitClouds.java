package kete.convergence.world;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.*;
import com.fs.starfarer.api.util.Misc;
import java.util.*;

/** Saved orbital nurseries: bounded encounter windows, then a cooldown and exit latch. */
public final class OrbitClouds {
    private static final String KEY = "conv_orbital_clouds";
    private static final String SEEDED = "conv_orbital_clouds_seeded";
    private final List<Node> nodes = new ArrayList<>();
    private static final class Node {
        SectorEntityToken cloud, star;
        boolean debug, armed = true;
        float age;
        Long triggered;
        float nextSpawn;
        int spawned;
        final List<Child> children = new ArrayList<>();
    }
    private static final class Child {
        CampaignFleetAPI fleet;
        long born;
    }
    public static OrbitClouds get() {
        Object saved = Global.getSector().getPersistentData().get(KEY);
        if (saved instanceof OrbitClouds) return (OrbitClouds)saved;
        OrbitClouds result = new OrbitClouds();
        Global.getSector().getPersistentData().put(KEY, result);
        return result;
    }
    public void advance(float amount) {
        CampaignFleetAPI player = Global.getSector().getPlayerFleet();
        if (player == null || Global.getSector().isPaused()) return;
        LocationAPI loc = player.getContainingLocation();
        if (SpawnConfig.orbitClouds && loc instanceof StarSystemAPI) {
            StarSystemAPI system = (StarSystemAPI)loc;
            if (system.hasTag(ConvergenceFleetManager.SYSTEM_TAG) && !system.hasTag(SEEDED) && system.getStar() != null) {
                for (int i = 0; i < SpawnConfig.orbitCloudCount; i++) add(system, false, false);
                system.addTag(SEEDED);
            }
        }
        Iterator<Node> it = nodes.iterator();
        while (it.hasNext()) {
            Node n = it.next();
            if (n.cloud == null || !n.cloud.isAlive()) { it.remove(); continue; }
            float days = Global.getSector().getClock().convertToDays(amount);
            n.age += days;
            MistStorm plugin = (MistStorm)n.cloud.getCustomPlugin();
            plugin.setOpacity(Math.min(1f, n.age / 0.25f));
            float dx = n.star.getLocation().x - n.cloud.getLocation().x;
            float dy = n.star.getLocation().y - n.cloud.getLocation().y;
            plugin.setAngle((float)Math.toDegrees(Math.atan2(dy, dx)));
            cleanupChildren(n);
            if (n.cloud.getContainingLocation() != loc) continue;
            if (!SpawnConfig.orbitClouds && !n.debug) continue;
            float distance = Misc.getDistance(n.cloud, player);
            if (distance > SpawnConfig.orbitTriggerRange * 1.5f) n.armed = true;
            float elapsed = n.triggered == null ? Float.MAX_VALUE : Global.getSector().getClock().getElapsedDaysSince(n.triggered);
            if (CloudWindow.trigger(distance <= SpawnConfig.orbitTriggerRange, n.armed, elapsed, SpawnConfig.orbitCooldownDays)) {
                start(n);
                elapsed = 0f;
            }
            if (!CloudWindow.spawn(n.triggered != null, elapsed, SpawnConfig.orbitWindowDays, n.spawned,
                    SpawnConfig.orbitMaxFleets, distance <= SpawnConfig.orbitTriggerRange * 1.5f, n.nextSpawn)) continue;
            CampaignFleetAPI f = ConvergenceFleetManager.get().spawnFromOrbit(n.cloud);
            n.nextSpawn = elapsed + 0.2f;
            if (f != null) {
                n.spawned++;
                Child child = new Child(); child.fleet = f;
                child.born = Global.getSector().getClock().getTimestamp(); n.children.add(child);
                f.getStats().getSensorStrengthMod().modifyMult("conv_orbit_tracking", 20f);
                f.getStats().getSensorRangeMod().modifyFlat("conv_orbit_tracking", 10000f);
            }
        }
    }
    private void start(Node n) {
        n.triggered = Global.getSector().getClock().getTimestamp();
        n.spawned = 0; n.nextSpawn = 0f; n.armed = false;
        ((MistStorm)n.cloud.getCustomPlugin()).triggerFlash();
        Global.getSector().getCampaignUI().addMessage("Drive signatures are forming inside the orbiting cloud.");
    }
    private void cleanupChildren(Node n) {
        Iterator<Child> it = n.children.iterator();
        while (it.hasNext()) {
            Child c = it.next();
            if (!c.fleet.isAlive() || c.fleet.isEmpty() || Global.getSector().getClock().getElapsedDaysSince(c.born) >= 2f) {
                c.fleet.getStats().getSensorStrengthMod().unmodify("conv_orbit_tracking");
                c.fleet.getStats().getSensorRangeMod().unmodify("conv_orbit_tracking");
                it.remove();
            }
        }
    }
    public String add(StarSystemAPI system, boolean debug, boolean nearby) {
        if (system == null || system.getStar() == null) return "An orbiting cloud requires a system with a star.";
        SectorEntityToken star = system.getStar();
        Random rng = new Random();
        float angle = rng.nextFloat() * 360f;
        float radius = Math.max(star.getRadius() + 1800f, 3500f + rng.nextFloat() * 3500f);
        if (nearby) {
            CampaignFleetAPI p = Global.getSector().getPlayerFleet();
            radius = Math.max(star.getRadius() + 1800f, Misc.getDistance(star, p));
            angle = (float)Math.toDegrees(Math.atan2(p.getLocation().y - star.getLocation().y, p.getLocation().x - star.getLocation().x));
        }
        SectorEntityToken entity = system.addCustomEntity(null, "Orbiting Convergence cloud", "conv_mist_storm", "neutral");
        entity.setCircularOrbit(star, angle, radius, 100f + rng.nextFloat() * 80f);
        MistStorm plugin = (MistStorm)entity.getCustomPlugin();
        plugin.setup(700f, rng); plugin.configure(7, 3);
        Node node = new Node(); node.cloud = entity; node.star = star; node.debug = debug; nodes.add(node);
        return "Orbiting crescent added. Approach within " + Math.round(SpawnConfig.orbitTriggerRange) + " units; window "
                + SpawnConfig.orbitWindowDays + "d, maximum " + SpawnConfig.orbitMaxFleets + " fleets, cooldown " + SpawnConfig.orbitCooldownDays + "d.";
    }
    public String status() {
        StringBuilder out = new StringBuilder();
        for (Node n : nodes) if (n.cloud.getContainingLocation() == Global.getSector().getCurrentLocation()) {
            float elapsed = n.triggered == null ? -1 : Global.getSector().getClock().getElapsedDaysSince(n.triggered);
            out.append(n.debug ? "Debug" : "Natural").append(" crescent: spawned=").append(n.spawned)
                .append(", window remaining=").append(elapsed < 0 ? "untriggered" : Math.max(0, SpawnConfig.orbitWindowDays - elapsed))
                .append(", cooldown remaining=").append(elapsed < 0 ? 0 : Math.max(0, SpawnConfig.orbitCooldownDays - elapsed))
                .append(", exit latch=").append(!n.armed).append('\n');
        }
        return out.length() == 0 ? "No orbiting clouds in this location." : out.toString();
    }
    public void clearDebug() {
        Iterator<Node> it = nodes.iterator();
        while (it.hasNext()) {
            Node n = it.next(); if (!n.debug) continue;
            for (Child c : n.children) {
                c.fleet.getStats().getSensorStrengthMod().unmodify("conv_orbit_tracking");
                c.fleet.getStats().getSensorRangeMod().unmodify("conv_orbit_tracking");
            }
            if (n.cloud.getContainingLocation() != null) n.cloud.getContainingLocation().removeEntity(n.cloud);
            it.remove();
        }
    }
}
