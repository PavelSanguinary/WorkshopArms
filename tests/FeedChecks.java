package workshop;
public class FeedChecks {
    public static void main(String[] args){
        int ok=0,bad=0,min=999,max=0;
        for(int body=0;body<8;body++)for(int b=0;b<3;b++)for(int m=0;m<2;m++)
        for(int len=0;len<3;len++)for(int grip=0;grip<3;grip++)for(int tip=0;tip<3;tip++)for(int stock=0;stock<2;stock++){
            Kit base=new Kit(b,m,stock,1,tip,grip,0,0,body,len,0,0);
            Kit prev=null;
            for(int f:new int[]{2,0,1,3,4,5}){
                Kit k=base.with(1,f);
                if(!k.equals(Kit.decode(k.code()))||k.category()!=base.category())throw new AssertionError(k);
                if(k.cap()==0){bad++;continue;}
                if(k.range()<100||k.cap()>200||f>=4&&k.category()!=7)throw new AssertionError(k);
                if(prev!=null&&(k.cap()<=prev.cap()||k.reload()<=prev.reload()||k.weight()<=prev.weight()||Rig.gun(k).aimRate()>=Rig.gun(prev).aimRate()))throw new AssertionError(k);
                int low,high;
                if(f==3){low=40;high=50;}
                else if(f>=4){low=50;high=70;}
                else{
                    low=switch(k.category()){case 1->16;case 2->20;case 4,8->30;case 6->20;default->26;};
                    high=switch(k.category()){case 1->24;case 2->30;case 6->31;case 4,8->40;case 7->39;default->36;};
                }
                if(k.reload()<low||k.reload()>high)throw new AssertionError("reload duration "+k+" "+k.reload());
                prev=k;ok++;min=Math.min(min,k.range());max=Math.max(max,k.range());
            }
        }
        for(int duration=16;duration<=70;duration++){
            if(Feed.remaining(duration,100,95)!=duration||Feed.remaining(duration,100,100)!=duration||
                    Feed.remaining(duration,100,101)!=duration-1||Feed.remaining(duration,100,100+duration)!=0||
                    Feed.remaining(duration,100,100+duration+5)!=0)throw new AssertionError("reload clock");
        }
        System.out.println("Feed: "+ok+" compatible, "+bad+" incompatible. Blocks "+min+".."+max);
    }
}
