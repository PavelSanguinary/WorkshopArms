package workshop;

/** Shared, immutable test balance. Never index the legacy 128-int health packet with a tech ID. */
final class Tech {
    static final int FIRST=12;
    static boolean locked(long now,long ready){return now<ready;}
    enum Kind { BULLET, LASER, PLASMA, BLAST, MELEE }
    record Suit(int bullet,int laser,int plasma,int blast,int melee,int weight,int armorPoints) {
        int resist(Kind kind){
            return switch(kind){
                case BULLET -> bullet;
                case LASER -> laser;
                case PLASMA -> plasma;
                case BLAST -> blast;
                case MELEE -> melee;
            };
        }
    }
    static final Suit[] suits={
        new Suit(45,75,15,30,40,10,16),
        new Suit(55,65,35,45,50,12,20),
        new Suit(97,80,35,75,97,22,26),
        new Suit(99,88,60,85,99,32,30)
    };
    static Suit suit(int set){return suits[set-FIRST];}
    static float mitigation(int set,Kind kind,float wear,int penalty,boolean piercing){
        float condition=1-Math.clamp(wear,0f,1f)*penalty*.01f;
        return suit(set).resist(kind)*.01f*condition*(piercing?.55f:1f);
    }
    enum Rifle {
        SPECTRUM("spectrum",100,10,8,24,30,Kind.LASER),
        PHOENIX("phoenix",60,24,18,8,50,Kind.PLASMA),
        RESONANCE("resonance",12,4,20,8,40,Kind.MELEE),
        RAIL("railgun",140,30,30,4,60,Kind.BULLET),
        SUPPORT("energy_mg",80,7,4,80,80,Kind.LASER),
        SCATTER("plasma_shotgun",24,6,18,6,50,Kind.PLASMA),
        EMP("emp",35,0,80,3,60,null);
        final String id;
        final int range,power,interval,capacity,reload;
        final Kind kind;
        Rifle(String id,int range,int power,int interval,int capacity,int reload,Kind kind){
            this.id=id;this.range=range;this.power=power;this.interval=interval;
            this.capacity=capacity;this.reload=reload;this.kind=kind;
        }
        int remaining(int used){return capacity-Math.clamp(used,0,capacity);}
        int delay(boolean load,int left){return load||left==0?reload:interval;}
    }
}
