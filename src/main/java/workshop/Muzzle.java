package workshop;
/** Centre in the original model before barrel scaling, in sixteenths of a block. */
final class Muzzle {
    static float x(Kit k){return 17+3*k.b()+(k.tip()==2?5.31f:k.tip()==1?2.66f:1.37f);}
    static final float Y=9.3f;
}
