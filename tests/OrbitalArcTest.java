import kete.convergence.world.OrbitalArc;

public class OrbitalArcTest {
    private static void near(float actual,float expected,float tolerance,String why) {
        if(Math.abs(actual-expected)>tolerance)throw new AssertionError(why+": "+actual+" vs "+expected);
    }
    public static void main(String[] args) {
        for(int image:new int[]{7,8,9,10}) for(float radius:new float[]{10000,12000,16000,25000}) {
            for(int i=0;i<=100;i++) {
                float u=i/100f,v=OrbitalArc.centre(u,image);
                float x=OrbitalArc.x(u,v,radius,image),y=OrbitalArc.y(u,v,radius,image);
                near((float)Math.hypot(x,y+radius),radius,.01f,"Centreline on orbit");
            }
            float left=OrbitalArc.x(0,OrbitalArc.centre(0,image),radius,image);
            float right=OrbitalArc.x(1,OrbitalArc.centre(1,image),radius,image);
            near(right-left,OrbitalArc.width(radius,image),.01f,"45 degree chord width");
            near(OrbitalArc.distance(0,0,0,radius,radius,0,image),0,.01f,"Midpoint proximity");
            float tx=radius*(float)Math.cos(OrbitalArc.halfAngle(image)),ty=radius*(float)Math.sin(OrbitalArc.halfAngle(image));
            near(OrbitalArc.distance(0,0,0,radius,tx,ty,image),0,.01f,"End proximity");
            near(OrbitalArc.distance(0,0,0,radius,radius+1400,0,image),1400,.01f,"Outside radial proximity");
            near(OrbitalArc.distance(0,0,(float)Math.PI,radius,-radius,0,image),0,.01f,"Angle wrap");
            if(OrbitalArc.distance(0,0,0,radius,-radius,0,image)<radius)throw new AssertionError("Opposite side incorrectly triggers");
        }
        System.out.println("45/65/60/22-degree radius/chord and midpoint/end/wrap proximity checks passed.");
    }
}
