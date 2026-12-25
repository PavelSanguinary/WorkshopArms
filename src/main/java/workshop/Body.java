package workshop;
import net.minecraft.world.phys.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import java.util.function.Predicate;

/** World axes at yaw zero: +X is the wearer's left, +Z is forward. */
final class Body {
    record Hit(int zone,Vec3 point,Box box){
        Hit(int zone,Vec3 point){this(zone,point,null);}
        @Override public String toString(){return zone+"@"+point;}
    }
    record Target(Entity entity,Hit hit){
        Entity getEntity(){return entity;}
        Vec3 getLocation(){return hit.point;}
    }
    record Box(Vec3 center,Vec3 left,Vec3 up,Vec3 front,double w,double h,double d){
        Vec3 corner(int n){
            return center.add(left.scale((n&1)==0?-w:w)).add(up.scale((n&2)==0?-h:h)).add(front.scale((n&4)==0?-d:d));
        }
        double enter(Vec3 start,Vec3 delta){
            double lo=0,hi=1;
            double x=start.x-center.x,y=start.y-center.y,z=start.z-center.z;
            for(int i=0;i<3;i++){
                Vec3 axis=i==0?left:i==1?up:front;
                double r=i==0?w:i==1?h:d;
                double p=x*axis.x+y*axis.y+z*axis.z,v=axis.dot(delta);
                if(Math.abs(v)<1e-10){if(Math.abs(p)>r+1e-8)return Double.POSITIVE_INFINITY;continue;}
                double a=(-r-p)/v,b=(r-p)/v;
                lo=Math.max(lo,Math.min(a,b));hi=Math.min(hi,Math.max(a,b));
                if(lo>hi+1e-10)return Double.POSITIVE_INFINITY;
            }
            return lo;
        }
    }
    final Box[] boxes=new Box[8];
    final Vec3 left,up,forward;
    final double unit;
    Vec3 vertical(double a){return up.scale(Math.cos(a)).add(forward.scale(Math.sin(a)));}
    void box(int z,Vec3 origin,double x,double y,double f,double w,double h,double d,double pitch){
        Vec3 u=vertical(pitch),v=vertical(pitch+Math.PI/2);
        boxes[z]=new Box(origin.add(left.scale(x*unit)).add(u.scale(y*unit)).add(v.scale(f*unit)),left,u,v,w*unit/2,h*unit/2,d*unit/2);
    }
    Body(Vec3 base,double yaw,double height,double scale,boolean crouch,boolean prone,boolean seated,double stride,double armAim){
        unit=scale*1.8/32;
        left=new Vec3(Math.cos(yaw),0,Math.sin(yaw));
        Vec3 dir=new Vec3(-Math.sin(yaw),0,Math.cos(yaw));
        up=prone?dir:new Vec3(0,1,0);forward=prone?new Vec3(0,-1,0):dir;
        double lean=crouch?.48:0;
        Vec3 skull=prone?base.add(0,height*.5,0).add(up.scale(11*unit)):base.add(0,height-4*unit,0).add(dir.scale(crouch?2*unit:0));
        Vec3 shoulder=skull.subtract(up.scale(4*unit));
        Vec3 hip=shoulder.subtract(vertical(lean).scale(12*unit));
        box(0,skull,0,0,0,8,8,8,0);
        box(1,shoulder,0,-6,0,8,12,4.7,lean);
        for(int side=0;side<2;side++){
            int sign=side==0?1:-1;
            double arm=armAim!=0?armAim:prone?-2.65+sign*stride*.35:sign*stride-.18*lean;
            box(2+side,shoulder,sign*6,-6,0,4,12,4,arm);
            double leg=seated?-1.35:-sign*stride;
            double length=prone||seated?12:Math.max(6,(hip.y-base.y)/unit);
            double shoe=Math.min(3.6,length*.36);
            box(4+side,hip,sign*2,-(length-shoe)/2,0,4,length-shoe,4,leg);
            box(6+side,hip,sign*2,-length+shoe/2,.28,4,shoe,4.56,leg);
        }
    }
    static Body of(Player p){
        boolean prone=p.isVisuallySwimming()||p.isFallFlying()||p.isSleeping()||p.getPose()==Pose.SWIMMING;
        double speed=Math.min(1,Math.max(p.getDeltaMovement().horizontalDistance(),Math.hypot(p.getX()-p.xo,p.getZ()-p.zo))*4);
        double stride=Math.cos(p.walkAnimation.position()*.6662)*Math.max(speed*.6,p.walkAnimation.speed())*(p.isSprinting()?.91:.68);
        double aim=p.getMainHandItem().getItem() instanceof Gun&&!prone?Math.clamp(-1.22+p.getXRot()*.01745,-2.7,-.15):0;
        double yaw=Math.toRadians(p.yBodyRot);
        if(p.isSleeping()&&p.getBedOrientation()!=null)yaw=Math.toRadians(p.getBedOrientation().toYRot());
        return new Body(p.position(),yaw,p.getBbHeight(),p.getScale(),p.isCrouching()&&!prone,prone,p.isPassenger(),stride,aim);
    }
    Hit cast(Vec3 start,Vec3 end){
        Vec3 delta=end.subtract(start);double min=Double.POSITIVE_INFINITY;int zone=-1;
        for(int i=0;i<8;i++){
            double t=boxes[i].enter(start,delta);
            if(t<min){min=t;zone=i;}
        }
        return zone<0?null:new Hit(zone,start.add(delta.scale(min)),boxes[zone]);
    }
    Hit nearest(Vec3 point){
        double best=Double.POSITIVE_INFINITY;int zone=1;Vec3 chosen=point;
        for(int i=0;i<8;i++){
            Box b=boxes[i];Vec3 r=point.subtract(b.center);
            Vec3 q=b.center.add(b.left.scale(Math.clamp(r.dot(b.left),-b.w,b.w)))
                .add(b.up.scale(Math.clamp(r.dot(b.up),-b.h,b.h))).add(b.front.scale(Math.clamp(r.dot(b.front),-b.d,b.d)));
            double d=q.distanceToSqr(point);if(d<best){zone=i;best=d;chosen=q;}
        }
        return new Hit(zone,chosen,boxes[zone]);
    }
    static Target trace(Player shooter,Vec3 start,Vec3 end,Predicate<Entity> allowed,double padding){
        return trace(shooter,start,end,allowed,padding,null);
    }
    static Target trace(Player shooter,Vec3 start,Vec3 end,Predicate<Entity> allowed,double padding,java.util.Map<Player,Body> batch){
        Target best=null;double max=start.distanceToSqr(end);
        for(Entity e:shooter.level().getEntities(shooter,new AABB(start,end).inflate(1.25),allowed)){
            Hit hit;
            if(e instanceof Player p)hit=(batch==null?of(p):batch.computeIfAbsent(p,Body::of)).cast(start,end);
            else{
                AABB bb=e.getBoundingBox().inflate(padding);
                Vec3 point=bb.contains(start)?start:bb.clip(start,end).orElse(null);
                hit=point==null?null:new Hit(-1,point);
            }
            if(hit!=null&&hit.point.distanceToSqr(start)<max){max=hit.point.distanceToSqr(start);best=new Target(e,hit);}
        }
        return best;
    }
}
