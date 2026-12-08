import kete.convergence.world.*;
import com.fs.starfarer.api.campaign.SectorEntityToken;
import org.lwjgl.util.vector.Vector2f;
import java.lang.reflect.*;
import java.util.*;

public class ScatteredCloudSpawnTest {
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    public static void main(String[] args)throws Exception {
        final MistStorm storm=new MistStorm();final Vector2f position=new Vector2f(150,-80);
        SectorEntityToken cloud=(SectorEntityToken)Proxy.newProxyInstance(SectorEntityToken.class.getClassLoader(),
                new Class<?>[]{SectorEntityToken.class},(p,m,a)->{
            if(m.getName().equals("getCustomPlugin"))return storm;
            if(m.getName().equals("getLocation"))return position;
            if(m.getName().equals("isAlive"))return true;
            return null;
        });
        storm.init(cloud,null);storm.setup(1000,new Random(62));storm.configure(1,3);storm.setOpacity(1);
        check(storm.proximityDistance(position.x,position.y)==0,"Cloud centre is close");
        check(storm.proximityDistance(position.x+4000,position.y)>2100,"Outside exit threshold");
        check(storm.getOrbitRadius()==0,"Scattered spawner needs no orbital radius");
        OrbitClouds spawner=new OrbitClouds();
        Method add=OrbitClouds.class.getDeclaredMethod("registerScattered",SectorEntityToken.class);add.setAccessible(true);
        add.invoke(spawner,cloud);add.invoke(spawner,cloud);
        Field nodes=OrbitClouds.class.getDeclaredField("nodes");nodes.setAccessible(true);
        List<?> list=(List<?>)nodes.get(spawner);check(list.size()==1,"Register saved cloud only once");
        Object node=list.get(0);Field kind=node.getClass().getDeclaredField("scattered");kind.setAccessible(true);
        check(kind.getBoolean(node),"Separate scattered clouds from orbital layout count");
        Field star=node.getClass().getDeclaredField("star");star.setAccessible(true);check(star.get(node)==null,"Scattered spawner has no star dependency");
        check(CloudWindow.trigger(true,true,Float.MAX_VALUE,30),"First approach triggers");
        check(CloudWindow.spawn(true,0,.5f,0,2,true,0),"First wave");
        check(CloudWindow.spawn(true,.2f,.5f,1,2,true,.2f),"Second wave");
        check(!CloudWindow.spawn(true,.3f,.5f,2,2,true,.2f),"Two-wave cap");
        check(!CloudWindow.spawn(true,.5f,.5f,0,2,true,0),"Exact cutoff");
        check(!CloudWindow.trigger(true,true,29.9f,30),"Cooldown");
        check(!CloudWindow.trigger(true,false,31,30),"Require exit/re-entry");
        System.out.println("Scattered-cloud registration, no orbit dependency, proximity and shared wave limits passed.");
    }
}
