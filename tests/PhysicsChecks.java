package workshop;
import java.util.Random;
import org.joml.Vector3f;
public final class PhysicsChecks {
    static void check(boolean b,String message){if(!b)throw new AssertionError(message);}
    static final Random random=new Random(32);
    static int poses,links;
    static void mounts(Rig r,boolean two){
        Mount m=new Mount();
        check(r.mass()>0&&r.length()>0&&Float.isFinite(r.centre()),"mass");
        for(int d:new int[]{-1,1})for(float pitch:new float[]{-1.17f,0,1.17f})
            for(float yaw:new float[]{-.9f,0,.9f})for(int pose=0;pose<3;pose++){
                boolean gun=r.rearY()!=8;
                m.rotation.identity().rotateY(yaw).rotateX(pitch);
                m.rear.set(-3.7f*d,pose==1?-2:2,-6.55f).rotate(m.rotation).add(0,2,0);
                m.rotation.rotateY(-.32f*d).rotateX(gun?.2f:-1.1f).rotateY(1.5707964f).rotateX(3.141593f);
                float fx=gun&&pose==2?8.55f:r.frontX(),fy=gun&&pose==2?-2.64f:r.frontY();
                m.fit(r,fx,fy,two,-5.8f*d,2,0,5.8f*d,2,0);
                check(m.rear.distance(-5.8f*d,2,0)<Mount.LIMIT+.025f,"rear reach");
                if(two)check(m.front.distance(5.8f*d,2,0)<Mount.LIMIT+.025f,"front reach");
                Vector3f point=new Vector3f((fx-8)*m.scale,(fy-8)*m.scale,0).rotate(m.rotation).add(m.origin);
                check(point.distance(m.front)<.0001f,"grip anchor");
                poses++;
            }
    }
    static void chain(Rig r){
        Dynamics d=new Dynamics(r);
        for(int t=0;t<900;t++){
            boolean rest=t>680;
            d.tick(r,rest?0:random.nextFloat()*720-360,rest?0:random.nextFloat()*180-90,rest?0:1,rest?-85:random.nextFloat()*200-100,rest?0:random.nextFloat()*500-250);
            for(int i=0;i<=r.segments();i++){
                var c=d.chain;float a=c.angle(i,.44f),b=c.side(i,.44f);
                check(Math.abs(a)<=125.01&&Math.abs(b)<=34.01,"angular limit");
                if(i>0)check(Math.abs(a-c.angle(i-1,.44f))<=32.01,"fold");
                if(t>885)check(Math.abs(c.rate[i])<.01&&Math.abs(c.lateral[i])<.01,"damping");
                if(t>885)check(Math.abs(a+85)<.2,"gravity");
                if(i==r.segments())continue;
                double u=Math.toRadians(a),v=Math.toRadians(b);
                double x=Dynamics.STEP*Math.cos(u)*Math.cos(v),y=Dynamics.STEP*Math.sin(u)*Math.cos(v),z=-Dynamics.STEP*Math.sin(v);
                check(Math.abs(Math.sqrt(x*x+y*y+z*z)-Dynamics.STEP)<1e-5,"stretch");links++;
            }
        }
    }
    public static void main(String[] args){
        for(int i=0;i<Kit.COUNT;i+=i<5184?1:293)mounts(Rig.gun(Kit.decode(i)),true);
        for(int i=0;i<Blade.COUNT;i++){
            var b=Blade.decode(i);Rig r=Rig.blade(b);mounts(r,b.two());if(b.link()>0&&i%11==0)chain(r);
        }
        check(Rig.gun(Kit.decode(0)).aimRate()>Rig.gun(Kit.decode(Kit.COUNT-1)).aimRate(),"weight");
        System.out.println("OK: "+poses+" mount trials; "+links+" segment lengths; limits, damping and weight");
    }
}
