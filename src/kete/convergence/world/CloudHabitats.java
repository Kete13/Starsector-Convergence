package kete.convergence.world;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.*;
import com.fs.starfarer.api.util.Misc;
import java.util.*;

/** Scattered persistent clouds and fleet attraction/retention. Saved with the sector. */
public final class CloudHabitats {
    private static final String KEY = "conv_cloud_habitats";
    private static final String SEEDED = "conv_scattered_clouds_v1";
    private Long lastTick;
    private final Random rng = new Random();
    public static CloudHabitats get() {
        Object old = Global.getSector().getPersistentData().get(KEY);
        if (old instanceof CloudHabitats) return (CloudHabitats)old;
        CloudHabitats result = new CloudHabitats();Global.getSector().getPersistentData().put(KEY,result);return result;
    }
    public void advance(ConvergenceFleetManager manager) {
        if (Global.getSector().isPaused()) return;
        CampaignFleetAPI player = Global.getSector().getPlayerFleet();
        if (player == null) return;
        LocationAPI loc = player.getContainingLocation();
        if (loc instanceof StarSystemAPI && loc.hasTag(ConvergenceFleetManager.SYSTEM_TAG) && SpawnConfig.scatteredClouds) {
            StarSystemAPI system = (StarSystemAPI)loc;
            if (!system.hasTag(SEEDED) && system.getStar() != null) {
                int count = 3 + rng.nextInt(4);
                for (int i=0;i<count;i++) {
                    float angle=rng.nextFloat()*(float)(Math.PI*2);
                    float distance=Math.max(system.getStar().getRadius()+3500f,6000f+rng.nextFloat()*15000f);
                    float x=system.getStar().getLocation().x+(float)Math.cos(angle)*distance;
                    float y=system.getStar().getLocation().y+(float)Math.sin(angle)*distance;
                    manager.addHabitat(system,x,y,900f+rng.nextFloat()*900f,rng);
                }
                system.addTag(SEEDED);
            }
        }
        if (lastTick != null && elapsed(lastTick)<0.05f) return;
        lastTick=now();
        List<SectorEntityToken> clouds=manager.habitatClouds(loc);
        for (TrackedFleet t:new ArrayList<>(manager.fleets())) {
            CampaignFleetAPI fleet=t.fleet;
            if (t.disguised || fleet==null || !fleet.isAlive() || fleet.getContainingLocation()!=loc || fleet.getBattle()!=null) continue;
            if (!t.cloudBirthChecked) {
                t.cloudBirthChecked=true;
                if (t.homeCloud==null) for(SectorEntityToken candidate:clouds) {
                    MistStorm gas=MistStorm.of(candidate);
                    if(gas!=null && gas.containsGas(fleet.getLocation().x,fleet.getLocation().y)) {
                        manager.bindToCloud(fleet,candidate,gas.gasPhaseNear(fleet.getLocation().x,fleet.getLocation().y));break;
                    }
                }
            }
            if(t.preferredCloud!=null && t.preferredCloud.getContainingLocation()!=loc) {
                t.preferredCloud=null;t.cloudWaypoint=null;
            }
            boolean withdrawing=fleet.getCurrentAssignment()!=null
                    && fleet.getCurrentAssignment().getAssignment()==FleetAssignment.GO_TO_LOCATION_AND_DESPAWN;
            if (t.homeCloud!=null) {
                MistStorm home=MistStorm.of(t.homeCloud);
                if (home==null || !t.homeCloud.isAlive() || t.homeCloud.getContainingLocation()!=loc) {
                    t.homeCloud=null;t.cloudWaypoint=null;continue;
                }
                if(t.cloudWaypoint==null)t.cloudWaypoint=loc.createToken(fleet.getLocation());
                t.cloudWaypoint.getLocation().set(home.gasPoint(t.cloudPhase));
                if(withdrawing)continue;
                if(t.cloudBornAt==null)t.cloudBornAt=now();
                if(elapsed(t.cloudBornAt)>=10f) {
                    fleet.clearAssignments();
                    fleet.addAssignment(FleetAssignment.GO_TO_LOCATION_AND_DESPAWN,t.cloudWaypoint,8f,"returning to the cloud");
                    continue;
                }
                boolean inside=home.containsGas(fleet.getLocation().x,fleet.getLocation().y);
                boolean targetInside=home.containsGas(player.getLocation().x,player.getLocation().y);
                boolean attack=CloudLayout.mayChase(inside,targetInside,player.isVisibleToSensorsOf(fleet));
                SectorEntityToken target=attack?player:t.cloudWaypoint;
                FleetAssignment order=attack?FleetAssignment.INTERCEPT:FleetAssignment.GO_TO_LOCATION;
                if(fleet.getCurrentAssignment()==null || fleet.getCurrentAssignment().getAssignment()!=order
                        || fleet.getCurrentAssignment().getTarget()!=target) {
                    fleet.clearAssignments();
                    fleet.addAssignment(order,target,2f,attack?"defending the cloud":"remaining within the cloud");
                }
                continue;
            }
            // Actual ambushes and active pursuits keep their objectives; cloud preference affects residents at leisure.
            if(withdrawing || t.kind==FleetKind.AMBUSH || clouds.isEmpty())continue;
            if(fleet.getCurrentAssignment()!=null && fleet.getCurrentAssignment().getAssignment()==FleetAssignment.INTERCEPT)continue;
            if(t.preferredCloud!=null && t.cloudWaypoint!=null && MistStorm.of(t.preferredCloud)!=null) {
                t.cloudWaypoint.getLocation().set(MistStorm.of(t.preferredCloud).gasPoint(t.cloudPhase));
            }
            if(t.cloudOrderAt!=null && elapsed(t.cloudOrderAt)<2f)continue;
            t.cloudOrderAt=now();
            if(rng.nextFloat()>0.7f)continue;
            SectorEntityToken chosen=null;float best=Float.MAX_VALUE;
            for(SectorEntityToken cloud:clouds) {
                MistStorm p=MistStorm.of(cloud);if(p==null)continue;
                float score=Misc.getDistance(fleet.getLocation(),p.gasPoint(0.5f))*(0.6f+rng.nextFloat()*0.8f);
                if(score<best){best=score;chosen=cloud;}
            }
            if(chosen==null)continue;
            t.preferredCloud=chosen;t.cloudPhase=rng.nextFloat();
            if(t.cloudWaypoint==null)t.cloudWaypoint=loc.createToken(fleet.getLocation());
            t.cloudWaypoint.getLocation().set(MistStorm.of(chosen).gasPoint(t.cloudPhase));
            fleet.addAssignmentAtStart(FleetAssignment.GO_TO_LOCATION,t.cloudWaypoint,2f,"seeking the clouds",null);
        }
    }
    private static long now(){return Global.getSector().getClock().getTimestamp();}
    private static float elapsed(long stamp){return Global.getSector().getClock().getElapsedDaysSince(stamp);}
}
