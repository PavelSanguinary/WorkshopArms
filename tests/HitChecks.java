package workshop;
import net.minecraft.world.phys.Vec3;
public class HitChecks {
 static int checks;
 static void ray(Body body,Vec3 start,Vec3 end,int expected){
    var h=body.cast(start,end);
    if((h==null?-1:h.zone())!=expected)throw new AssertionError("expected "+expected+" got "+h+" from "+start+" to "+end);
    if(h!=null)assert h.point().distanceTo(start)<=start.distanceTo(end)+1e-6;
    checks++;
 }
 public static void main(String[] args){
    for(int deg=0;deg<360;deg+=5)for(int pose=0;pose<5;pose++){
        Vec3 base=new Vec3(31000+deg*.17,64+pose*.18,-29000+deg*.12);
        var b=new Body(base,Math.toRadians(deg),pose==1?1.5:pose==2?.6:1.8,1,pose==1,pose==2,false,pose==3?.47:0,pose==4?-1.2:0);
        for(int z=0;z<8;z++){
            var box=b.boxes[z];var target=box.center();
            for(int s:new int[]{-1,1}){
                Vec3 origin=target.add(box.front().scale(s*box.d()*1.01));
                ray(b,origin,target,z);
                if(pose<2){
                    ray(b,target.add(box.front().scale(s*120)),target,z);
                    ray(b,target.add(box.front().scale(s*2.4)),target,z);
                }
            }
            if(pose==0||pose==1){
                int near=z==1?(pose==1?1:2):z==3?2:z==5?4:z==7?6:z;
                ray(b,target.add(b.left.scale(8)),target,near);
                ray(b,target.add(b.left.scale(-8)),target,near<2?near:near+1);
            }
        }
        ray(b,base.add(0,5,0),base.add(0,6,0),-1);
    }
    Body b=new Body(Vec3.ZERO,0,1.8,1,false,false,false,0,0);
    double[] heights={1.62,1.05,.96,.96,.45,.45,.1,.1};
    double[] x={0,0,.33,-.33,.12,-.12,.12,-.12};
    for(int i=0;i<8;i++){
        ray(b,new Vec3(x[i],heights[i],8),new Vec3(x[i],heights[i],-8),i);
        ray(b,new Vec3(x[i],heights[i],8),new Vec3(x[i],heights[i],1),-1);
    }
    System.out.println("OK: "+checks+" directed rays, 72 headings, front/back/side, crouch, stride, swim, aim, translated bases");
    int found=0;long begin=System.nanoTime();
    for(int i=0;i<10000;i++){
        Vec3 start=new Vec3(.12,1.1,-10),end=new Vec3(.12,1.1,100);
        for(int j=0;j<16;j++){
            Body moving=new Body(new Vec3((j%3)*.25,0,j*5),i*.01,1.8,1,false,false,false,Math.sin(i*.15)*.51,0);
            if(moving.cast(start,end)!=null)found++;
        }
    }
    System.out.printf("Synthetic only: 160000 moving body builds + casts in %.1f ms, %d intersections%n",(System.nanoTime()-begin)/1e6,found);
 }
}
