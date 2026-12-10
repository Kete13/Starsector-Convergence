import kete.convergence.world.*;
import com.fs.starfarer.api.campaign.SectorEntityToken;
import org.lwjgl.util.vector.Vector2f;
import java.lang.reflect.*;
import java.util.*;

public class CloudHabitatTest {
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    public static void main(String[] args)throws Exception {
        Random r=new Random(9381);boolean two=false,three=false;
        for(int trial=0;trial<1000;trial++) {
            int count=CloudLayout.count(r,2,3);check(count>=2&&count<=3,"2–3 orbital clouds");two|=count==2;three|=count==3;
            for(float star:new float[]{500,12000}) {
                float previous=0;
                for(int i=0;i<count;i++) {
                    float radius=CloudLayout.radius(star,i,r);
                    check(radius>=star+5000 && radius>=10000,"Clear stellar surface");
                    if(i>0)check(radius-previous>2400,"Distinct radius bands");previous=radius;
                }
            }
        }
        check(two&&three,"Both cloud counts occur");
        check(CloudLayout.mayChase(true,true,true),"Defend inside home cloud");
        check(!CloudLayout.mayChase(false,true,true),"Return when fleet outside");
        check(!CloudLayout.mayChase(true,false,true),"Do not chase target into empty space");
        check(!CloudLayout.mayChase(true,true,false),"Respect sensor visibility");
        Vector2f pos=new Vector2f(1234,-567);
        SectorEntityToken token=(SectorEntityToken)Proxy.newProxyInstance(SectorEntityToken.class.getClassLoader(),
            new Class<?>[]{SectorEntityToken.class},(p,m,a)->m.getName().equals("getLocation")?pos:null);
        for(int image=1;image<=10;image++) for(boolean flip:new boolean[]{false,true}) for(int style=0;style<4;style++) {
            MistStorm gas=new MistStorm();gas.init(token,null);gas.setup(1200,new Random(62));gas.configure(image,style);
            gas.setOpacity(1);gas.setAngle(127);if(image>=7)gas.setOrbitRadius(18000);
            Field mirror=MistStorm.class.getDeclaredField("mirrored");mirror.setAccessible(true);mirror.setBoolean(gas,flip);
            for(int i=0;i<=10;i++) {
                Vector2f point=gas.gasPoint(i/10f);
                check(gas.containsGas(point.x,point.y),"Fleet waypoint must stay in gas: sprite="+image+" mirror="+flip+" style="+style+" phase="+i);
            }
        }
        System.out.println("2–3 cloud counts, stellar clearance/radius separation, pursuit leash and mirrored animated gas waypoints passed.");
    }
}
