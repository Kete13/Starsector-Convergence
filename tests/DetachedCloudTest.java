import kete.convergence.world.*;
import com.fs.starfarer.api.campaign.SectorEntityToken;
import org.lwjgl.util.vector.Vector2f;
import java.lang.reflect.*;

/** Verify separate gas lanes and the intervening gaps through the compiled terrain lookup. */
public class DetachedCloudTest {
    public static void main(String[] args) throws Exception {
        Vector2f pos=new Vector2f(0,0);
        SectorEntityToken token=(SectorEntityToken)Proxy.newProxyInstance(SectorEntityToken.class.getClassLoader(),
            new Class<?>[]{SectorEntityToken.class},(p,m,a)->m.getName().equals("getLocation")?pos:null);
        int gaps=0, lanes=0;
        for(int image:new int[]{9,10}) {
            MistStorm cloud=new MistStorm();cloud.init(token,null);cloud.configure(image,0);cloud.setOpacity(1);cloud.setOrbitRadius(24000);cloud.setAngle(0);
            Field mirrored=MistStorm.class.getDeclaredField("mirrored");mirrored.setAccessible(true);mirrored.setBoolean(cloud,false);
            for(int col=16;col<176;col++) {
                float u=col/191f;int intervals=0;boolean was=false;
                for(int row=1;row<127;row++) {
                    float v=row/127f;boolean gas=OrbitalArc.hasGas(u,v,image);
                    float x=OrbitalArc.x(u,v,24000,image),y=OrbitalArc.y(u,v,24000,image);
                    if(cloud.containsGas(x,y)!=gas)throw new AssertionError("Footprint round trip "+image);
                    if(gas&&!was)intervals++;
                    was=gas;
                }
                if(intervals>1) {lanes+=intervals;gaps+=intervals-1;}
            }
        }
        if(gaps<10)throw new AssertionError("Detached lanes were filled in");
        System.out.println("Detached lane/gap and compiled footprint round trips passed: "+lanes+" lanes, "+gaps+" gaps.");
    }
}
