package workshop;
public final class GunPoseChecks {
    public static void main(String[] args){
        Mount m=new Mount(); int count=0,bad=0;
        float min=1,avg=0,max=0;
        for(int n=0;n<Kit.COUNT;n+=1021){
            for(int feed=0;feed<6;feed++){
            Kit k=Kit.decode(n).with(1,feed);
            if(k.cap()==0)continue;
            Rig r=Rig.gun(k);
            for(int d:new int[]{1,-1})for(float pitch:new float[]{-1,0,1})
            for(float yaw:new float[]{-.9f,0,.9f})for(int j=0;j<5;j++){
                float t=j==3?1:0,drop=t*k.drop();
                float sx=t==0?r.frontX():k.body()==5?-1.21f:k.body()==1?2.61f:8.55f;
                float sy=t==0?r.frontY():3.86f-drop;
                m.firearm(k,r,d,pitch,yaw,j==1?1:0,j==2?1:0,t,j==4?.13f:0,0,0,t,drop,sx,sy,-5.8f*d,2,0,5.8f*d,2,0);
                if(!(m.rear.z<=m.clearance(k,m.stockScale,drop)+.001f))throw new AssertionError("overlap");
                float dist=Math.max(m.rear.distance(-5.8f*d,2,0),m.front.distance(4.95f*d,2,-1.5f)); max=Math.max(dist,max);
                if(j==0&&pitch==0&&yaw==0){
                    float rimY=m.rear.y+(k.sight()==2?15.4f:k.sightHeight()-3.0f)*m.up.y;
                    if(rimY < -3.5f)throw new AssertionError("optic covers eyes "+k);
                }
                if(!(m.scale>=.48f)||!(dist<=Mount.LIMIT+.02f)){
                    bad++;
                    if(bad<=4)System.out.println(k+" "+j+" "+pitch+" "+yaw+" "+m.scale+" "+m.rear+" "+m.front+" "+dist);
                }
                min=Math.min(min,m.scale);avg+=m.scale;count++;
            }
        }
        }
        System.out.println(count+" poses, min "+min+" mean "+avg/count+" max reach "+max+" bad "+bad);
        if(bad>0)throw new AssertionError();
    }
}
