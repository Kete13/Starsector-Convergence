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
        boolean debug, scattered, armed = true;
        float age;
        float radius;
        int geometryVersion;
        Long triggered;
        float nextSpawn;
        int spawned;
        /** Fleets this window sends (rolled at its start; 0 in older saves, meaning orbitMaxFleets). */
        int cap;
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
        for (SectorEntityToken cloud : ConvergenceFleetManager.get().scatteredHabitatClouds(loc)) registerScattered(cloud);
        if (SpawnConfig.orbitClouds && loc instanceof StarSystemAPI) {
            StarSystemAPI system = (StarSystemAPI)loc;
            if (system.hasTag(ConvergenceFleetManager.SYSTEM_TAG) && !system.hasTag("conv_orbit_layout_v2") && system.getStar() != null) {
                List<Node> natural=new ArrayList<>();
                for(Node n:nodes)if(!n.debug && !n.scattered && n.cloud!=null && n.cloud.isAlive() && n.cloud.getContainingLocation()==system)natural.add(n);
                Random random=new Random();
                int target=CloudLayout.count(random,SpawnConfig.orbitCloudMinCount,SpawnConfig.orbitCloudMaxCount);
                while(natural.size()<target) {
                    int before=nodes.size();add(system,false,false);
                    if(nodes.size()==before)break;
                    natural.add(nodes.get(nodes.size()-1));
                }
                for(int i=0;i<natural.size();i++) {
                    Node n=natural.get(i);
                    float angle=(float)Math.toDegrees(Math.atan2(n.cloud.getLocation().y-n.star.getLocation().y,n.cloud.getLocation().x-n.star.getLocation().x));
                    n.radius=CloudLayout.radius(system.getStar().getRadius(),i,random);
                    n.cloud.setCircularOrbit(n.star,angle,n.radius,period(n.radius));n.geometryVersion=1;
                }
                system.addTag(SEEDED);system.addTag("conv_orbit_layout_v2");
            }
        }

        // Existing systems receive the new art without recreating clouds or resetting encounters.
        if (SpawnConfig.orbitClouds && loc instanceof StarSystemAPI && loc.hasTag(ConvergenceFleetManager.SYSTEM_TAG)
                && !loc.hasTag("conv_orbit_art_v4")) {
            int index = 0;
            for (Node n : nodes) if (!n.debug && !n.scattered && n.cloud != null && n.cloud.isAlive()
                    && n.cloud.getContainingLocation() == loc) {
                MistStorm plugin = MistStorm.of(n.cloud);
                if (plugin != null) { plugin.configure(9 + index++ % 2, -1); plugin.setOrbitRadius(n.radius); }
            }
            if (index > 0) loc.addTag("conv_orbit_art_v4");
        }

        Iterator<Node> it = nodes.iterator();
        while (it.hasNext()) {
            Node n = it.next();
            if (n.cloud == null || !n.cloud.isAlive() || (!n.scattered && n.star == null) || MistStorm.of(n.cloud) == null) { it.remove(); continue; }
            MistStorm plugin = MistStorm.of(n.cloud);
            plugin.ensureMapTerrain();
            if (!n.scattered) {
            float days = Global.getSector().getClock().convertToDays(amount);
            n.age += days;
            if (n.geometryVersion < 1) {
                float oldAngle = (float)Math.toDegrees(Math.atan2(n.cloud.getLocation().y - n.star.getLocation().y,
                        n.cloud.getLocation().x - n.star.getLocation().x));
                n.radius = Math.max(n.star.getRadius() + 5000f, Math.max(10000f, Misc.getDistance(n.star, n.cloud)));
                n.cloud.setCircularOrbit(n.star, oldAngle, n.radius, period(n.radius));
                n.geometryVersion = 1;
                plugin.configure(7, -1);
            }
            plugin.setOrbitRadius(n.radius);
            plugin.setOpacity(Math.min(1f, n.age / 0.25f));
            float dx = n.star.getLocation().x - n.cloud.getLocation().x;
            float dy = n.star.getLocation().y - n.cloud.getLocation().y;
            plugin.setAngle((float)Math.toDegrees(Math.atan2(-dy, -dx)) - 90f);
            }
            for(Child child:n.children)if(child!=null && child.fleet!=null && child.fleet.isAlive())
                ConvergenceFleetManager.get().bindToCloud(child.fleet,n.cloud,0.5f);
            cleanupChildren(n);
            if (n.cloud.getContainingLocation() != loc) continue;
            if (n.scattered ? !SpawnConfig.scatteredClouds : (!SpawnConfig.orbitClouds && !n.debug)) continue;
            float distance = plugin.proximityDistance(player.getLocation().x,player.getLocation().y);
            if (distance > SpawnConfig.orbitTriggerRange * 1.5f) n.armed = true;
            float elapsed = n.triggered == null ? Float.MAX_VALUE : Global.getSector().getClock().getElapsedDaysSince(n.triggered);
            if (CloudWindow.trigger(distance <= SpawnConfig.orbitTriggerRange, n.armed, elapsed, SpawnConfig.orbitCooldownDays)) {
                start(n);
                elapsed = 0f;
            }
            int cap = n.cap > 0 ? n.cap : SpawnConfig.orbitMaxFleets;
            if (!CloudWindow.spawn(n.triggered != null, elapsed, SpawnConfig.orbitWindowDays, n.spawned,
                    cap, distance <= SpawnConfig.orbitTriggerRange * 1.5f, n.nextSpawn)) continue;
            CampaignFleetAPI f = ConvergenceFleetManager.get().spawnFromCloud(n.cloud);
            // spaced so every wave fits in the window
            n.nextSpawn = elapsed + Math.min(0.2f, SpawnConfig.orbitWindowDays / (cap + 1));
            if (f != null) {
                n.spawned++;
                Child child = new Child(); child.fleet = f;
                child.born = Global.getSector().getClock().getTimestamp(); n.children.add(child);
                f.getStats().getSensorStrengthMod().modifyMult("conv_orbit_tracking", 20f);
                f.getStats().getSensorRangeMod().modifyFlat("conv_orbit_tracking", 10000f);
            }
        }
    }
    /** Idempotent registration also upgrades scattered clouds already present in saved games. */
    private void registerScattered(SectorEntityToken cloud) {
        if (cloud == null || MistStorm.of(cloud) == null) return;
        for (Node n : nodes) if (n.cloud == cloud) return;
        Node node = new Node();node.cloud=cloud;node.scattered=true;node.geometryVersion=1;
        nodes.add(node);
    }

    private void start(Node n) {
        n.triggered = Global.getSector().getClock().getTimestamp();
        n.spawned = 0; n.nextSpawn = 0f; n.armed = false;
        n.cap = SpawnConfig.rollCloudFleets(new java.util.Random());
        MistStorm plugin = MistStorm.of(n.cloud);
        if (plugin != null) plugin.triggerFlash();
        Global.getSector().getCampaignUI().addMessage(n.scattered ? "Drive signatures are forming inside the cloud." : "Drive signatures are forming inside the orbiting cloud.");
    }
    private void cleanupChildren(Node n) {
        Iterator<Child> it = n.children.iterator();
        while (it.hasNext()) {
            Child c = it.next();
            if (c == null || c.fleet == null) { it.remove(); continue; }
            if (!c.fleet.isAlive() || c.fleet.isEmpty() || Global.getSector().getClock().getElapsedDaysSince(c.born) >= 2f) {
                c.fleet.getStats().getSensorStrengthMod().unmodify("conv_orbit_tracking");
                c.fleet.getStats().getSensorRangeMod().unmodify("conv_orbit_tracking");
                it.remove();
            }
        }
    }
    public String add(StarSystemAPI system, boolean debug, boolean nearby) {
        return add(system,debug,nearby,0);
    }
    public String add(StarSystemAPI system, boolean debug, boolean nearby, int image) {
        if (system == null || system.getStar() == null) return "An orbiting cloud requires a system with a star.";
        SectorEntityToken star = system.getStar();
        Random rng = new Random();
        float angle = rng.nextFloat() * 360f;
        float radius = Math.max(star.getRadius() + 5000f, 10000f + rng.nextFloat() * 6000f);
        if (nearby) {
            CampaignFleetAPI p = Global.getSector().getPlayerFleet();
            if (p == null) return "No player fleet.";
            radius = Math.max(star.getRadius() + 5000f, Math.max(10000f, Misc.getDistance(star, p)));
            angle = (float)Math.toDegrees(Math.atan2(p.getLocation().y - star.getLocation().y, p.getLocation().x - star.getLocation().x));
        }
        SectorEntityToken entity = system.addCustomEntity(null, "Orbiting Convergence cloud", "conv_mist_storm", "neutral");
        entity.setCircularOrbit(star, angle, radius, period(radius));
        MistStorm plugin = MistStorm.of(entity);
        if (plugin == null) {
            system.removeEntity(entity);
            return "The storm entity could not be created (conv_mist_storm missing from custom_entities.json?).";
        }
        plugin.setup(700f, rng);
        int variant = image >= 7 && image <= 10 ? image : 7 + rng.nextInt(4);
        plugin.ensureMapTerrain(); plugin.configure(variant, 3); plugin.setOrbitRadius(radius);
        plugin.setAngle(angle - 90f);
        Node node = new Node(); node.cloud = entity; node.star = star; node.debug = debug; node.radius = radius; node.geometryVersion = 1; nodes.add(node);
        return Math.round(Math.toDegrees(OrbitalArc.halfAngle(variant))*2) + "-degree orbital storm added: radius " + Math.round(radius) + ", chord " + Math.round(OrbitalArc.width(radius, variant)) + ". Approach within " + Math.round(SpawnConfig.orbitTriggerRange) + " units; window "
                + SpawnConfig.orbitWindowDays + "d, " + SpawnConfig.orbitFleetsPerWindow + " fleets on average, cooldown " + SpawnConfig.orbitCooldownDays + "d.";
    }
    private static float period(float radius) { return 180f * (float)Math.pow(radius / 12000f, 1.5); }

    public List<SectorEntityToken> clouds(LocationAPI location) {
        List<SectorEntityToken> result=new ArrayList<>();
        for(Node n:nodes)if(!n.debug && !n.scattered && n.cloud!=null && n.cloud.isAlive() && n.cloud.getContainingLocation()==location)result.add(n.cloud);
        return result;
    }

    public String status() {
        StringBuilder out = new StringBuilder();
        for (Node n : nodes) if (n.cloud.getContainingLocation() == Global.getSector().getCurrentLocation()) {
            float elapsed = n.triggered == null ? -1 : Global.getSector().getClock().getElapsedDaysSince(n.triggered);
            out.append(n.debug ? "Debug" : "Natural").append(n.scattered ? " scattered cloud R=" : " orbital storm R=").append(Math.round(n.radius)).append(", spawned=").append(n.spawned)
                .append(", window remaining=").append(elapsed < 0 ? "untriggered" : Math.max(0, SpawnConfig.orbitWindowDays - elapsed))
                .append(", cooldown remaining=").append(elapsed < 0 ? 0 : Math.max(0, SpawnConfig.orbitCooldownDays - elapsed))
                .append(", exit latch=").append(!n.armed).append('\n');
        }
        return out.length() == 0 ? "No spawning clouds in this location." : out.toString();
    }
    public void clearDebug() {
        Iterator<Node> it = nodes.iterator();
        while (it.hasNext()) {
            Node n = it.next(); if (!n.debug) continue;
            for (Child c : n.children) {
                if (c == null || c.fleet == null) continue;
                c.fleet.getStats().getSensorStrengthMod().unmodify("conv_orbit_tracking");
                c.fleet.getStats().getSensorRangeMod().unmodify("conv_orbit_tracking");
            }
            if (n.cloud.getContainingLocation() != null) n.cloud.getContainingLocation().removeEntity(n.cloud);
            it.remove();
        }
    }
}
