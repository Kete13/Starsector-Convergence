import kete.convergence.world.MistStorm;
import kete.convergence.world.OrbitalArc;
import com.fs.starfarer.api.campaign.SectorEntityToken;
import com.fs.starfarer.api.impl.campaign.ids.Tags;
import org.lwjgl.util.vector.Vector2f;
import java.lang.reflect.*;
import java.util.*;

/** Tests actual compiled plugin placement/hit detection without starting the game or OpenGL. */
public class StormFootprintTest {
    private static void check(boolean ok,String message) { if(!ok)throw new AssertionError(message); }
    public static void main(String[] args) throws Exception {
        final Set<String> tags = new HashSet<>();
        final float[] radius = {100};
        final Vector2f position = new Vector2f(1234,-567);
        SectorEntityToken token = (SectorEntityToken)Proxy.newProxyInstance(SectorEntityToken.class.getClassLoader(),
                new Class<?>[]{SectorEntityToken.class}, (proxy,m,a) -> {
            if(m.getName().equals("getLocation")) return position;
            if(m.getName().equals("addTag")) {tags.add((String)a[0]);return null;}
            if(m.getName().equals("setRadius")) {radius[0]=(Float)a[0];return null;}
            if(m.getName().equals("getRadius")) return radius[0];
            if(m.getName().equals("hashCode")) return System.identityHashCode(proxy);
            if(m.getName().equals("equals"))return proxy==a[0];
            return null;
        });
        MistStorm plugin=new MistStorm();plugin.init(token,null);
        check(tags.contains(Tags.NON_CLICKABLE),"Runtime non-clickable tag");
        plugin.setOpacity(1);
        for(int image:new int[]{7,8,9,10}) {
        plugin.configure(image,0);
        for(float r:new float[]{10000,16000}) for(float angle:new float[]{0,45,90,179,-90}) {
            plugin.setOrbitRadius(r);plugin.setAngle(angle);
            double a=Math.toRadians(angle);
            for(int i=10;i<=90;i+=5) {
                float u=i/100f,v=OrbitalArc.centre(u,image);
                float x=OrbitalArc.x(u,v,r,image),y=OrbitalArc.y(u,v,r,image);
                float wx=position.x+(float)(x*Math.cos(a)-y*Math.sin(a));
                float wy=position.y+(float)(x*Math.sin(a)+y*Math.cos(a));
                check(plugin.containsGas(wx,wy),"Gas on rotated orbit must slow fleets: u="+u);
                float ox=x*(r+r*.8f)/r,oy=(y+r)*(r+r*.8f)/r-r;
                check(!plugin.containsGas(position.x+(float)(ox*Math.cos(a)-oy*Math.sin(a)),
                        position.y+(float)(ox*Math.sin(a)+oy*Math.cos(a))),"Empty outer space unaffected");
            }
            check(!plugin.containsGas(position.x+(float)(r*Math.sin(a)),position.y-(float)(r*Math.cos(a))),"Star/hollow unaffected");
        }
        }
        plugin.setOpacity(0);check(!plugin.containsGas(position.x,position.y),"Invisible cloud has no drag");
        // A pre-fix saved entity must also be repaired on first render/advance.
        Field saved=MistStorm.class.getDeclaredField("selectionFixed");saved.setAccessible(true);saved.set(plugin,false);
        tags.clear();radius[0]=100;
        Method repair=MistStorm.class.getDeclaredMethod("hideSelection");repair.setAccessible(true);repair.invoke(plugin);
        check(tags.contains(Tags.NON_CLICKABLE),"Saved entity migration");
        System.out.println("Cloud clickability, saved selection repair and rotated gas-footprint tests passed.");
    }
}
