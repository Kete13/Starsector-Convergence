import kete.convergence.world.*;
import com.fs.starfarer.api.campaign.*;
import com.fs.starfarer.api.impl.campaign.ids.Tags;
import org.lwjgl.util.vector.Vector2f;
import java.lang.reflect.*;
import java.util.*;

public class CloudMapLightningTest {
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    private static Object proxy(Class<?> type,InvocationHandler handler){return Proxy.newProxyInstance(type.getClassLoader(),new Class<?>[]{type},handler);}
    static class MapSpy extends MistStorm {
        float factor,alpha;int calls;
        @Override public void renderOnSystemMap(float f,float a){factor=f;alpha=a;calls++;}
    }
    public static void main(String[] args)throws Exception {
        check(LightningShape.width(0,false)<.02f&&LightningShape.width(1,false)<.02f,"Fine channel endpoints");
        check(LightningShape.width(.5f,false)>.99f,"Preserve bright central channel");
        check(LightningShape.width(0,true)<.6f&&LightningShape.width(1,true)<.02f,"Thin fork root and fine tip");
        float previous=1;
        for(int i=0;i<=100;i++){float w=LightningShape.width(i/100f,true);check(w<=previous,"Fork narrows smoothly");previous=w;}
        MistStorm lightning=new MistStorm();
        Method bolt=MistStorm.class.getDeclaredMethod("jagged",float.class,float.class,float.class,float.class,float.class,int.class);bolt.setAccessible(true);
        bolt.invoke(lightning,0f,0f,900f,0f,120f,5);
        Field geometry=MistStorm.class.getDeclaredField("bolts");geometry.setAccessible(true);
        List<float[]> segments=(List<float[]>)geometry.get(lightning);
        check(segments.size()==32,"Keep jagged resolution");
        check(segments.get(0)[4]<.02f&&segments.get(31)[5]<.02f,"Widths reach actual compiled geometry");
        for(int i=1;i<32;i++)check(Math.abs(segments.get(i-1)[5]-segments.get(i)[4])<.00001,"No width discontinuity");
        MapSpy spy=new MapSpy();Vector2f cloudPos=new Vector2f(1234,-900),mapPos=new Vector2f();
        boolean[] alive={true},removed={false};Set<String> tags=new HashSet<>();
        LocationAPI loc=(LocationAPI)proxy(LocationAPI.class,(p,m,a)->{if(m.getName().equals("removeEntity"))removed[0]=true;return null;});
        SectorEntityToken cloud=(SectorEntityToken)proxy(SectorEntityToken.class,(p,m,a)->{
            if(m.getName().equals("getLocation"))return cloudPos;
            if(m.getName().equals("getCustomPlugin"))return spy;
            if(m.getName().equals("isAlive"))return alive[0];
            if(m.getName().equals("getContainingLocation"))return alive[0]?loc:null;
            return null;
        });
        SectorEntityToken terrain=(SectorEntityToken)proxy(SectorEntityToken.class,(p,m,a)->{
            if(m.getName().equals("getLocation"))return mapPos;
            if(m.getName().equals("addTag"))tags.add((String)a[0]);
            if(m.getName().equals("getContainingLocation"))return loc;
            return null;
        });
        StormMapTerrain map=new StormMapTerrain();map.init("conv_storm_map",terrain,cloud);
        check(tags.contains(Tags.NON_CLICKABLE),"Map helper remains non-clickable");
        check(mapPos.equals(cloudPos),"Initial map position");
        check(map.getActiveLayers().equals(java.util.EnumSet.of(com.fs.starfarer.api.campaign.CampaignEngineLayers.TERRAIN_8))&&!map.containsEntity(cloud)&&!map.hasTooltip(),"Draws the storm in TERRAIN_8 only (the storm entity itself is hidden); no drag or click tooltip");
        map.renderOnMap(.025f,.6f);check(spy.calls==1&&spy.factor==.025f&&spy.alpha==.6f,"Pass map zoom and alpha to actual cloud renderer");
        cloudPos.set(3456,780);map.advance(1);check(mapPos.equals(cloudPos),"Follow orbital motion");
        alive[0]=false;map.advance(1);check(removed[0],"Remove helper when cloud disappears");
        map.renderOnMap(1,1);check(spy.calls==1,"No ghost map cloud after removal");
        System.out.println("Lightning endpoint/branch taper, compiled geometry and map zoom/position/lifecycle checks passed.");
    }
}
