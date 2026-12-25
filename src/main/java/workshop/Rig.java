package workshop;

/** Model coordinates in sixteenths of a block. Masses are gameplay weights. */
record Rig(float mass,float length,float centre,float rearX,float rearY,float frontX,float frontY,
           int segments,float thrust,float scale){
    static final float[] EDGE_LENGTH={16.5f,18.56f,7,7.3f,9.5f,10.2f,14,18,13,1.6f,8.5f};
    static final float[] EDGE_WEIGHT={.88f,.67f,1.28f,1.46f,.45f,.51f,.55f,.92f,1.24f,.18f,2.1f};
    static final float[] DENSITY={.63f,1.03f,1.12f,1.17f,1.36f,.91f,.79f,1.31f};
    static Rig gun(Kit k){
        float barrel=.42f+.19f*k.b(),mag=k.weight();
        float muzzle=k.tip()==2?.34f:k.tip()*.13f;
        float stock=.22f+.23f*k.s(),optics=.06f+k.sight()*.16f;
        float rail=.16f+.06f*k.rail()+.05f*k.grip();
        float end=17+3*k.b()+(k.tip()==2?5.3f:k.tip()==1?2.7f:1.4f);
        end=10+(end-10)*k.barrelScale();
        barrel*=k.barrelScale();
        rail+=k.decor()==3?.75f:k.decor()*.09f;
        if(k.body()==1)stock=0;else if(k.furniture()==1)stock+=.16f;else if(k.furniture()==2)stock*=.74f;
        float length=end+(k.body()==1?0:8.9f);
        float mass=(k.body()==1?.48f:k.body()==7?1.52f:1)+stock+barrel+mag+optics+rail+muzzle;
        float centre=(5.6f-4.8f*stock+(end+10)*.5f*barrel+8.6f*mag+5.8f*optics+13*rail+(end-1)*muzzle)/mass;
        float fx=k.grip()==0?13.35f+.88f*k.b()+.24f*k.rail():k.grip()==1?12.48f:13.38f;
        float fy=k.grip()==0?6.52f:k.grip()==1?4.87f:5.59f;
        fx=10+(fx-10)*k.barrelScale();
        if(k.decor()==3){fx=13;fy=5.8f;}
        if(k.body()==1&&k.decor()!=3){fx=3.5f;fy=3.1f;}
        return new Rig(mass,length,centre,2.58f,4.2f,fx,fy,0,0,Math.clamp(.67f-(length-27)*.003f,.61f,.69f));
    }
    static Rig blade(Blade b){
        float haft=b.span(),base=haft*(b.haft()>=5?.063f:.032f),chain=.21f*b.link();
        float size=EDGE_LENGTH[b.head()],weight=EDGE_WEIGHT[b.head()]*DENSITY[b.metal()];
        float tail=b.tail()==0?0:EDGE_WEIGHT[b.rearHead()]*DENSITY[b.metal()];
        float mass=base+weight+chain+tail,len=haft+4*b.link()+size+(b.tail()==0?0:EDGE_LENGTH[b.rearHead()]);
        float centre=(tail*(-haft)+base*(4-.5f*haft)+chain*(4+b.link()*2)+weight*(4+4*b.link()+size*.48f))/mass;
        float thrust=Math.clamp((12-size)/4f,0f,1f)*Math.clamp((.8f-weight)*2.8f,0f,1f);
        if(b.head()==6)thrust=1;else if(b.size()>0&&b.head()==7)thrust=.4f;
        if(b.link()!=0||Moves.blunt(b.head()))thrust=0;
        return new Rig(mass,len,centre,5.62f-haft,8,b.size()==0?2.04f:Math.min(.15f,5.62f-haft+7.6f),8,b.link()*3,thrust,
            Math.clamp(.85f-(len-17)*.003f,.72f,.86f));
    }
    float load(){if(rearY==8)return Math.clamp((mass*.52f+length*.023f+Math.abs(centre-rearX)*.052f-.75f)*.43f,.04f,1f);return Math.clamp((mass*.39f+length*.023f+Math.abs(centre-rearX)*.052f-.75f)*.32f,.04f,1f);}
    float eyeRelief(Kit k){
        // Rear aperture and front rim define the clear cone. Keep the long muzzle below it.
        float edge=9.5f+(7+3*k.b()+(k.tip()==2?5.31f:k.tip()==1?2.66f:1.37f))*k.barrelScale();
        float handguard=9.5f+(4.25f+2*k.b()+.55f*k.rail())*k.barrelScale();
        float needed=Math.max((2.02f*edge-5.46f*3.4f)/3.44f,(2.02f*handguard-4.93f*3.4f)/2.91f);
        return Math.max(.213f,needed*scale/16);
    }
    float aimRate(){return .30f-.145f*load();}
    float recovery(){return 6.6f+5.4f*load();}
    float tilt(){return Math.clamp((centre-rearX)*.45f,0,7);}
}
