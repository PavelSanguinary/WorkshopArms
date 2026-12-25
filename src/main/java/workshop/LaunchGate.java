package workshop;

/** The trigger edge is independent of client frame rate and time spent holding the button. */
final class LaunchGate {
    static boolean trigger(int mode,boolean press){
        return mode>=0&&mode<=4&&press==(mode>=3);
    }
    static boolean needsCharge(int mode){return mode==3||mode==5;}
    static boolean ready(int mode,boolean cooldown,boolean spectator,boolean creative,boolean hasCharge){
        return !cooldown&&!spectator&&(creative||!needsCharge(mode)||hasCharge);
    }
    static int cooldown(int mode){return mode<3?23:mode==3?60:40;}
}
