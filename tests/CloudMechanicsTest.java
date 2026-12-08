import kete.convergence.world.CloudMotion;
import kete.convergence.world.CloudWindow;

/** Standalone checks; compile with CloudMotion.java and CloudWindow.java, no game required. */
public class CloudMechanicsTest {
    private static void check(boolean value, String why) { if (!value) throw new AssertionError(why); }
    public static void main(String[] args) {
        check(CloudWindow.trigger(true, true, Float.MAX_VALUE, 30), "First approach must trigger");
        check(!CloudWindow.trigger(true, false, 31, 30), "Staying nearby cannot rearm");
        check(!CloudWindow.trigger(true, true, 29.99f, 30), "Re-entry must respect cooldown");
        check(CloudWindow.trigger(true, true, 30, 30), "Exit/re-entry can trigger after cooldown");
        check(!CloudWindow.trigger(false, true, 31, 30), "Remote clouds must not trigger");
        check(CloudWindow.spawn(true, 0, .5f, 0, 2, true, 0), "Initial wave");
        check(!CloudWindow.spawn(true, .1f, .5f, 1, 2, true, .2f), "Wave spacing");
        check(CloudWindow.spawn(true, .2f, .5f, 1, 2, true, .2f), "Second wave");
        check(!CloudWindow.spawn(true, .3f, .5f, 2, 2, true, .2f), "Hard fleet cap");
        check(!CloudWindow.spawn(true, .5f, .5f, 0, 2, true, 0), "Exact cutoff boundary");
        check(!CloudWindow.spawn(true, 2, .5f, 0, 2, true, 0), "No delayed catch-up waves");
        check(!CloudWindow.spawn(true, .2f, .5f, 0, 2, false, 0), "Player leaving stops waves");
        check(!CloudWindow.spawn(false, 0, .5f, 0, 2, true, 0), "No waves without trigger");
        float minJacobian=Float.MAX_VALUE;
        for (int mode=0;mode<4;mode++) for(int t=0;t<=120;t+=3) for(int i=0;i<=32;i++) for(int j=0;j<=32;j++) {
            float u=i/32f,v=j/32f,h=.0001f;
            float x=CloudMotion.x(u,v,t,mode), y=CloudMotion.y(u,v,t,mode);
            check(Float.isFinite(x)&&Float.isFinite(y), "Finite vertices");
            check(Math.abs(x)<.034f && Math.abs(y)<.027f,"Displacement must preserve dense coverage");
            if(mode==0)check(x==0&&y==0,"Still mode");
            float xu=1+(CloudMotion.x(u+h,v,t,mode)-CloudMotion.x(u-h,v,t,mode))/(2*h);
            float xv=(CloudMotion.x(u,v+h,t,mode)-CloudMotion.x(u,v-h,t,mode))/(2*h);
            float yu=(CloudMotion.y(u+h,v,t,mode)-CloudMotion.y(u-h,v,t,mode))/(2*h);
            float yv=1+(CloudMotion.y(u,v+h,t,mode)-CloudMotion.y(u,v-h,t,mode))/(2*h);
            float determinant=xu*yv-xv*yu;minJacobian=Math.min(minJacobian,determinant);
            check(determinant>.5f,"No mesh folds or collapse");
            check(Math.abs(CloudMotion.x(u,v,t+.01,mode)-x)<.001f,"Smooth motion in time");
        }
        System.out.println("Cloud timer/caps and mesh checks passed; minimum Jacobian="+minJacobian);
    }
}
