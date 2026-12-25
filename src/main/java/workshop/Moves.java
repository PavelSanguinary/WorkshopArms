package workshop;
final class Moves {
    static final float POWER=1.65f;
    static boolean blunt(int head){return head==3||head==5||head==9||head==10;}
    static float ease(float v){float x=Math.clamp(v,0f,1f);return x*x*(3-2*x);}
    static boolean charged(Style style,int ticks){return ticks>=style.charge();}
    static float swing(float t){return (float)Math.sin(Math.PI*ease(t));}

    static final int[] LIGHT_COUNTS={3,3,4,3,3,3,4,3,3};
    static int step(Style style,int previous,int elapsedAfterRecovery,boolean same){
        return same&&elapsedAfterRecovery>=0&&elapsedAfterRecovery<=15?(previous+1)%style.count():0;
    }
}
