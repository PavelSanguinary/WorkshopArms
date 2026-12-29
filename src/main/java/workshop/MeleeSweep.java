package workshop;

import java.util.*;
import java.util.function.Predicate;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;

/** One exact, server-side contact chosen inside a category-dependent cone.
 * Broad phase only supplies candidate shapes: every accepted hit is an actual
 * intersection with a body zone or entity bounds, visible from the attacker's eyes.
 */
final class MeleeSweep {
    record Shape(Body body,AABB bounds) {
        Body.Hit cast(Vec3 start,Vec3 end){
            if(body!=null)return body.cast(start,end);
            Vec3 point=bounds.contains(start)?start:bounds.clip(start,end).orElse(null);
            return point==null?null:new Body.Hit(-1,point);
        }
        void probes(Vec3 start,Vec3 dir,double range,List<Vec3> result){
            if(body!=null){
                for(Body.Box box:body.boxes){
                    Vec3 centre=box.center();
                    Vec3 projected=project(start,dir,range,centre);
                    result.add(closest(box,projected));
                    result.add(centre);
                    result.add(closest(box,start));
                }
            }else{
                Vec3 centre=bounds.getCenter();
                result.add(closest(bounds,project(start,dir,range,centre)));
                result.add(centre);
                result.add(closest(bounds,start));
            }
        }
    }
    record Contact(int index,Body.Hit hit){}
    record Probe(Vec3 dir,double cosine,double distance){}
    private static Vec3 project(Vec3 start,Vec3 dir,double range,Vec3 point){
        return start.add(dir.scale(Math.clamp(point.subtract(start).dot(dir),0,range)));
    }
    private static Vec3 closest(AABB b,Vec3 v){
        return new Vec3(Math.clamp(v.x,b.minX,b.maxX),Math.clamp(v.y,b.minY,b.maxY),Math.clamp(v.z,b.minZ,b.maxZ));
    }
    private static Vec3 closest(Body.Box b,Vec3 v){
        Vec3 delta=v.subtract(b.center());
        return b.center().add(b.left().scale(Math.clamp(delta.dot(b.left()),-b.w(),b.w())))
            .add(b.up().scale(Math.clamp(delta.dot(b.up()),-b.h(),b.h())))
            .add(b.front().scale(Math.clamp(delta.dot(b.front()),-b.d(),b.d())));
    }
    static boolean within(Vec3 delta,Vec3 forward,Vec3 right,Vec3 up,double horizontal,double vertical){
        double f=delta.dot(forward);
        if(f<=1e-9)return false;
        double x=delta.dot(right)/(f*Math.tan(Math.toRadians(horizontal)));
        double y=delta.dot(up)/(f*Math.tan(Math.toRadians(vertical)));
        return x*x+y*y<=1+1e-9;
    }
    private static Contact ray(Vec3 start,Vec3 dir,double range,List<Shape> shapes,Predicate<Vec3> visible){
        Vec3 end=start.add(dir.scale(range));
        double best=range*range+1e-9;
        Contact selected=null;
        for(int i=0;i<shapes.size();i++){
            Body.Hit hit=shapes.get(i).cast(start,end);
            if(hit==null)continue;
            double d=hit.point().distanceToSqr(start);
            if(d<best){best=d;selected=new Contact(i,hit);}
        }
        // Do not select a farther target along the same ray through a blocked one.
        return selected!=null&&visible.test(selected.hit.point())?selected:null;
    }
    static Contact find(Vec3 start,Vec3 look,double range,double horizontal,double vertical,List<Shape> shapes,Predicate<Vec3> visible){
        if(range<=0||shapes.isEmpty()||look.lengthSqr()<1e-12)return null;
        Vec3 forward=look.normalize();
        Contact direct=ray(start,forward,range,shapes,visible);
        if(direct!=null)return direct;
        Vec3 right=new Vec3(-forward.z,0,forward.x);
        right=right.lengthSqr()<1e-9?new Vec3(1,0,0):right.normalize();
        Vec3 up=right.cross(forward).normalize();
        List<Vec3> points=new ArrayList<>();
        for(Shape shape:shapes)shape.probes(start,forward,range,points);
        List<Probe> probes=new ArrayList<>();
        for(Vec3 point:points){
            Vec3 delta=point.subtract(start);
            if(!within(delta,forward,right,up,horizontal,vertical))continue;
            double distance=delta.length();
            if(distance<1e-9)continue;
            // The point may be beyond maximum reach; its near surface can still be in range.
            Vec3 dir=delta.scale(1/distance);
            probes.add(new Probe(dir,dir.dot(forward),distance));
        }
        probes.sort(Comparator.comparingDouble(Probe::cosine).reversed().thenComparingDouble(Probe::distance));
        for(Probe probe:probes){
            Contact hit=ray(start,probe.dir,range,shapes,visible);
            if(hit!=null)return hit;
        }
        return null;
    }
    static Body.Target trace(Player p,Vec3 start,Vec3 look,double range,Style style){
        // Snapshot entity geometry once per strike. It remains local to this server event.
        var level=p.level();
        var entities=level.getEntities(p,new AABB(start,start).inflate(range+1.25),
             e->e!=p&&e.isPickable()&&!e.isSpectator()&&!p.isPassengerOfSameVehicle(e));
        List<Shape> shapes=new ArrayList<>(entities.size());
        for(Entity entity:entities)shapes.add(new Shape(entity instanceof Player other?Body.of(other):null,entity.getBoundingBox()));
        Contact hit=find(start,look,range,style.sweepHorizontal(),style.sweepVertical(),shapes,
             point->level.clip(new ClipContext(start,point,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,p)).getType()==HitResult.Type.MISS);
        return hit==null?null:new Body.Target(entities.get(hit.index),hit.hit);
    }
}
