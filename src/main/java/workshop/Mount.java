package workshop;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Mount in model pixels. Keep the grip separation constant, even at the reach limit. */
final class Mount {
    static final float LIMIT=11.12f;
    final Vector3f rear=new Vector3f(),front=new Vector3f(),origin=new Vector3f(),offset=new Vector3f();
    final Quaternionf rotation=new Quaternionf();
    float scale;
    void fit(Rig rig,float sx,float sy,boolean both,float ax,float ay,float az,float bx,float by,float bz){
        scale=rig.scale()*1.14f;
        // Reachable grip separation for the two shoulder spheres.
        offset.set(sx-rig.rearX(),sy-rig.rearY(),0).rotate(rotation);
        float dx=ax-bx,dy=ay-by,dz=az-bz;
        float dot=dx*offset.x+dy*offset.y+dz*offset.z,n=offset.lengthSquared();
        if(both&&n>.0001f)scale=Math.min(scale,((float)Math.sqrt(dot*dot+n*(4*LIMIT*LIMIT-dx*dx-dy*dy-dz*dz))-dot)/n);
        offset.set((sx-rig.rearX())*scale,(sy-rig.rearY())*scale,0).rotate(rotation);
        for(int i=0;i<8;i++){
            boolean moved=limit(rear,ax,ay,az);
            if(both)moved|=limit(rear,bx-offset.x,by-offset.y,bz-offset.z);
            if(!moved)break;
        }
        if(both&&rear.distanceSquared(ax,ay,az)>LIMIT*LIMIT+.001f)
            rear.set((ax+bx-offset.x)*.5f,(ay+by-offset.y)*.5f,(az+bz-offset.z)*.5f);
        front.set(rear).add(offset);
        origin.set((8-rig.rearX())*scale,(8-rig.rearY())*scale,0).rotate(rotation).add(rear);
    }
    // Z support function of the oriented assembly, relative to the main grip.
    // The bounds below cover the rotated end caps in assets.py as well as the trim variants.
    final Vector3f forward=new Vector3f(),up=new Vector3f(),across=new Vector3f();
    private float face;
    private float ceiling(float x0,float x1,float y0,float y1,float half){
        float highZ=Math.max(x0*forward.z,x1*forward.z)+Math.max(y0*up.z,y1*up.z)+half*Math.abs(across.z);
        float highY=Math.min(x0*forward.y,x1*forward.y)+Math.min(y0*up.y,y1*up.y)-half*Math.abs(across.y);
        // Body + sleeve margin, and the swept extent of the head only for parts above the collar.
        float head=Math.clamp((2.9f-rear.y-highY)*.41f,0f,1f);
        return -2.55f-(face-2.55f)*head-highZ;
    }
    float stockScale;
    float clearance(Kit k,float ext,float drop){
        float back=switch(k.body()){case 5->-7.1f;case 7->-4.8f;case 2,3->-3.4f;case 4->-2.8f;default->-1.8f;};
        float body=ceiling(back,9.8f,-2.4f,7.35f,2.3f);
        float optic=ceiling(k.sight()==2?-2.4f:-.65f,10.2f,6.5f,
            switch(k.sight()){case 0->8.6f;case 1->11.3f;case 2->15.4f;default->12.2f;},k.sight()==2?3f:2.2f);
        float magazine=ceiling(k.body()==5?-6.6f:k.body()==1?-1.9f:3.1f,9.4f,-5.9f-drop,2.6f-drop,k.feed()==5?2.72f:k.feed()==3?2.41f:2.1f);
        float limit=Math.min(body,Math.min(optic,magazine));
        if(k.body()!=1){
            float length=k.furniture()==0?9.95f:8.1f*(k.s()==0?.82f:1);
            limit=Math.min(limit,ceiling(-1.58f-length*ext,-1.3f,.45f,6.9f,1.55f));
        }
        return limit;
    }
    // Work in body coordinates. The head rotates the barrel, never the shoulder pivot.
    void firearm(Kit k,Rig r,int side,float pitch,float yaw,float ads,float run,float reload,float kick,
                 float bob,float sway,float transfer,float drop,float sx,float sy,
                 float ax,float ay,float az,float bx,float by,float bz){
        // Protract the support shoulder inside the sleeve. Both limbs retain vanilla length.
        bz-=1.5f;
        bx-=side*.85f;
        float calm=1-ads;
        float neck=ads*Math.clamp((.88f-Math.max(Math.abs(yaw),Math.abs(pitch)))/.38f,0f,1f);
        float turn=Math.clamp(yaw*(.16f+.21f*ads)*side-.99f*calm-.31f*ads+.09f*neck-.24f*run-.18f*reload,-1.23f,-.22f);
        float angle=Math.clamp((.22f+.014f*r.tilt())*calm+.24f*run+.17f*reload+pitch*(.23f+.31f*ads)*(1-.55f*reload)-kick,-.34f,.60f);
        face=4.35f+1.64f*Math.abs((float)Math.sin(2*yaw))+Math.min(1.65f,Math.max(0,pitch*4));
        float rearY=ay+5.4f+calm*(k.sight()==2?1.2f:0)-ads*4.35f+neck*2+run+reload+bob*13-kick*4;
        float rearX=-side*(3.9f-2.05f*ads+1.2f*neck+run*.62f)+sway*12;
        float rearZ=az-5.85f+.93f*calm+kick*3;
        // Slide only on a bare handguard, never move an attached grip independently.
        if(k.grip()==0&&k.decor()!=3&&k.body()!=1)
            sx-=(1-transfer)*Math.max(0,r.frontX()-10.8f)*(.62f+.36f*ads);
        // Fold into the chest carry at extreme angles rather than shrinking the rifle.
        float lo=0,hi=1.6f,trial=hi;
        for(int i=0;i<10;i++){
            float reach=Math.min(1,trial);
            float lean=1-reach;
            rotation.identity().rotateZ(side*(-.08f*calm-.48f*reload)*reach)
                .rotateY(side*(turn*reach-1.23f*lean))
                .rotateX(angle*reach+.08f*lean).rotateY((float)Math.PI/2).rotateX((float)Math.PI);
            scale=(.52f+Math.max(0,trial-1)*(r.scale()*.93f-.52f)/.6f)*Math.min(1,trial*8);
            forward.set(scale,0,0).rotate(rotation);
            up.set(0,scale,0).rotate(rotation);
            across.set(0,0,scale).rotate(rotation);
            offset.set(forward).mul(sx-r.rearX()).fma(sy-r.rearY(),up);
            if(k.body()==1&&k.decor()!=3)offset.x+=side*2.75f*(1-transfer);
            if(k.body()==5)offset.x+=side*2.35f*transfer;
            rear.set(rearX*reach-side*(2.5f-2.1f*transfer)*lean,rearY*reach+(7.3f-2.7f*transfer)*lean,rearZ*reach-4.6f*lean);
            for(int j=0;j<3;j++){
                float z=clearance(k,.23f,drop);
                rear.z=Math.min(rear.z,z);
                float cx=bx-offset.x,cy=by-offset.y,dz=rear.z+offset.z-bz;
                float radius=Math.max(0,LIMIT*LIMIT-dz*dz);
                float dx=rear.x-cx,dy=rear.y-cy;
                if(dx*dx+dy*dy>radius){
                    float shrink=(float)Math.sqrt(radius/(dx*dx+dy*dy));
                    rear.x=cx+dx*shrink;
                    rear.y=cy+dy*shrink;
                }
                rear.x=side*Math.min(-1.18f+reload*.9f,rear.x*side);
                if(!limit(rear,ax,ay,az)&&j>0)break;
            }
            rear.z=Math.min(rear.z,clearance(k,.23f,drop));
            if(i==9)break;
            if(rear.distanceSquared(ax,ay,az)<=LIMIT*LIMIT+.01f&&
                rear.distanceSquared(bx-offset.x,by-offset.y,bz-offset.z)<=LIMIT*LIMIT+.01f){
                lo=trial;
                if(i==0)break;
            }else hi=trial;
            trial=i==8?lo:(lo+hi)*.5f;
        }
        stockScale=1;
        if(k.body()!=1&&rear.z>clearance(k,1,drop)){
            float a=.23f,b=1;
            for(int i=0;i<7;i++){
                float mid=(a+b)*.5f;
                if(rear.z<=clearance(k,mid,drop))a=mid;else b=mid;
            }
            stockScale=a;
        }
        front.set(rear).add(offset);
        origin.set(rear).fma(8-r.rearX(),forward).fma(8-r.rearY(),up);
    }
    // The view faces -Z. Convert the eye-space stroke to model coordinates once.
    // Find a shoulder-reachable grip, keeping the haft in front and a long tail outside.
    private static boolean limit(Vector3f p,float x,float y,float z){
        float d=p.distanceSquared(x,y,z);
        if(d<=LIMIT*LIMIT)return false;
        float k=LIMIT/(float)Math.sqrt(d);
        p.set(x+(p.x-x)*k,y+(p.y-y)*k,z+(p.z-z)*k);
        return true;
    }
}
