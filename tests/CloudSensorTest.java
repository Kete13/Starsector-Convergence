import kete.convergence.world.*;
import kete.convergence.ConvIds;
import com.fs.starfarer.api.campaign.*;
import com.fs.starfarer.api.campaign.rules.MemoryAPI;
import com.fs.starfarer.api.fleet.MutableFleetStatsAPI;
import com.fs.starfarer.api.combat.StatBonus;
import com.fs.starfarer.api.impl.campaign.terrain.NebulaTerrainPlugin;
import java.lang.reflect.*;
import java.util.*;

public class CloudSensorTest {
    static class NativeNebula extends NebulaTerrainPlugin {
        @Override public boolean containsEntity(SectorEntityToken e){return true;}
        @Override public String getModId(){return "nebula_stat_mod";}
    }
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    private static Object proxy(Class<?> type,InvocationHandler handler){return Proxy.newProxyInstance(type.getClassLoader(),new Class<?>[]{type},handler);}
    public static void main(String[] args) {
        List<CampaignTerrainAPI> terrains=new ArrayList<>();
        CampaignTerrainAPI nativeTerrain=(CampaignTerrainAPI)proxy(CampaignTerrainAPI.class,(p,m,a)->m.getName().equals("getPlugin")?new NativeNebula():null);
        terrains.add(nativeTerrain);terrains.add(nativeTerrain);
        LocationAPI loc=(LocationAPI)proxy(LocationAPI.class,(p,m,a)->m.getName().equals("getTerrainCopy")?terrains:null);
        for(boolean disguised:new boolean[]{false,true}) {
            StatBonus range=new StatBonus();range.modifyMult("nebula_stat_mod_1",0.5f);
            FactionAPI faction=(FactionAPI)proxy(FactionAPI.class,(p,m,a)->m.getName().equals("getId")?(disguised?"independent":ConvIds.FACTION):null);
            MemoryAPI memory=(MemoryAPI)proxy(MemoryAPI.class,(p,m,a)->m.getName().equals("getBoolean")?disguised:null);
            MutableFleetStatsAPI stats=(MutableFleetStatsAPI)proxy(MutableFleetStatsAPI.class,(p,m,a)->{
                if(m.getName().equals("getDetectedRangeMod"))return range;
                if(m.getName().equals("addTemporaryModMult")){((StatBonus)a[4]).modifyMult((String)a[1],(Float)a[3]);return null;}
                if(m.getName().equals("removeTemporaryMod")){range.unmodify((String)a[0]);return null;}
                return null;
            });
            CampaignFleetAPI fleet=(CampaignFleetAPI)proxy(CampaignFleetAPI.class,(p,m,a)->{
                if(m.getName().equals("getFaction"))return faction;
                if(m.getName().equals("getMemoryWithoutUpdate"))return memory;
                if(m.getName().equals("getStats"))return stats;
                if(m.getName().equals("getContainingLocation"))return loc;
                return null;
            });
            check(CloudAffinity.isConverged(fleet),"Recognise faction and disguised Converged fleets");
            CloudAffinity.ignoreCloudSensors(fleet);
            check(Math.abs(range.computeEffective(100)-100)<0.001f,"Cancel native nebula once, without double-counting overlaps");
            terrains.clear();range.unmodify("nebula_stat_mod_1");CloudAffinity.ignoreCloudSensors(fleet);
            check(Math.abs(range.computeEffective(100)-100)<0.001f,"Remove immunity counter outside overlapping nebula");
            terrains.add(nativeTerrain);terrains.add(nativeTerrain);
        }
        System.out.println("Converged/disguised cloud sensor immunity, duplicate terrain and cleanup checks passed.");
    }
}
