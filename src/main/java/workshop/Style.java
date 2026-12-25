package workshop;

/** Gameplay times in simulation ticks, lengths in model pixels. */
record Style(int prep,int wind,int active,int follow,int rest,int charge,int damage,int reach,
             float load,float back,float edge,boolean pole,boolean chain,boolean two,int head) {
    private static final int[] BASE={5,5,8,6,2,3,5,6,7,2,10};
    private static final int[] RETURN={7,8,10,8,4,5,7,9,10,5,13};
    private static final int[] POWER={5,5,7,6,3,3,5,6,7,3,8};
    private static final int[] MATERIAL={0,1,1,2,1,2,3,3};
    static Style of(Blade b,Rig r){
        int h=b.head();boolean two=b.two(r),chain=b.link()!=0;
        float leverage=Math.abs(r.centre()-r.rearX());
        float weight=Math.clamp(.145f*r.mass()+.006f*r.length()+.012f*leverage-.19f,.04f,1f);
        float back=r.rearX()+b.span()-4+(b.tail()==0?0:Rig.EDGE_LENGTH[b.rearHead()]);
        float edge=4-r.rearX()+Rig.EDGE_LENGTH[h]+b.link()*4;
        int start=(chain?10:BASE[h])+Math.round(weight*5)+(two?2:0)+(b.size()==3?1:0);
        int active=(chain?6:h==4?2:h==9?3:4)+(weight>.66f?1:0);
        int recovery=(chain?14:RETURN[h])+Math.round(weight*4)+(two?1:0);
        int prep=Math.max(1,start/4),finish=Math.max(2,recovery/3);
        int damage=POWER[h]+MATERIAL[b.metal()]+(weight>.61?1:0)+(two&&h!=9?1:0);
        int reach=Math.clamp(Math.round((edge-16)*.36f)+(h==6?5:h==4?-3:0)+(chain?3:0)+(two&&h!=4?1:0),-5,16);
        return new Style(prep,start-prep,active,finish,recovery-finish,start+Math.max(5,start/2),damage,reach,
                         weight,back,edge,b.size()>0,chain,two,h);
    }
    int impact(boolean heavy){return (heavy?0:prep+wind)+(active+1)/2;}
    int duration(boolean heavy){
        int original=(heavy?0:prep+wind)+active+follow+rest+(heavy?Math.max(4,rest/2):0);
        return Math.max(2,Math.round(original*.75f));
    }
    // Half-angles of the forgiving attack cone, measured from the crosshair.
    // Thrusts are deliberately narrower than arcing strikes.
    int sweepHorizontal(){return switch(category()){
        case 0->14;case 1->25;case 2->32;case 3->28;case 4->22;
        case 5->12;case 6->30;case 7->26;default->34;
    };}
    int sweepVertical(){return switch(category()){
        case 0->20;case 1,2,3,6->23;case 4,7,8->24;default->15;
    };}
    int category(){
        if(chain)return 8;
        return switch(head){
            case 4->0; case 0,1->two?2:1; case 2->3; case 6->5;
            case 7,8->6; case 9->7; case 5->pole?7:4; default->4;
        };
    }
    int count(){return Moves.LIGHT_COUNTS[category()];}
    String action(int variant){return switch(category()){
        case 0->"dagger";case 1->"cut";case 2->"great";case 3->"axe";
        case 4->head==10?"hammer":"bash";case 5->"stab";case 6->"glaive";
        case 7->"staff";default->"flail";
    };}
    int speed(){return Math.round(200f/duration(false));}
}
