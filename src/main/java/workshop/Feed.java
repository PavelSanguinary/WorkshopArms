package workshop;
final class Feed {
    // Compact, service and extended loads vary by receiver and ammunition.
    static final int[][][] rows={
      {{30,30,25},{45,45,40},{20,18,15},{80,75,65}},
      {{20,18,15},{30,28,25},{12,10,8}},
      {{30,30,30},{50,45,40},{20,20,20},{80,70,60}},
      {{30,30,30},{45,45,40},{20,20,18},{90,80,70}},
      {{15,15,12},{20,20,18},{10,10,10}},
      {{30,30,30},{45,45,40},{20,20,18},{80,75,60}},
      {{8,8,7},{12,12,10},{6,6,5}},
      {{40,35,30},{55,50,45},{25,20,20},{90,85,75},{100,100,100},{200,180,150}},
      {{15,12,10},{20,18,16},{10,8,7}}
    };
    static final float[] shell={.16f,.24f,.085f,.43f,.66f,.89f};
    static final float[] travel={4.6f,6.5f,3.5f,6.3f,6.45f,6.6f};
    // Base reload duration in game ticks (20 ticks/second): compact, service, extended.
    // Keep the existing stock/grip modifiers and let Health.reload apply medical/gear effects.
    private static final int[][] reloadTicks={
      {28,31,35}, // base carbine
      {18,20,23}, // pistol
      {24,26,29}, // SMG
      {28,32,35}, // assault rifle
      {32,36,39}, // precision rifle
      {28,32,35}, // bullpup
      {24,27,30}, // shotgun
      {30,34,38}, // heavy receiver
      {32,36,39}  // long rifle
    };
    static int ticks(Kit k){
        int n=k.cap();
        int base=switch(k.feed()){
            case 2->reloadTicks[k.category()][0];
            case 0->reloadTicks[k.category()][1];
            case 1->reloadTicks[k.category()][2];
            case 3->42+Math.clamp((n-60)/5,0,6);
            case 4->55;
            default->62+Math.clamp((n-150)/10,0,5);
        };
        return base+k.s()-(k.grip()==2?2:0);
    }
    static int remaining(int duration,long started,long now){
        return duration-(int)Math.clamp(now-started,0,duration);
    }
}
