package workshop;

/** Shared 20-tick material curves, adapted from the Techguns laser/BIO two-pass model. */
final class DeathTimeline {
    static final int BODY_TICKS=20, FX_TICKS=52;
    static float clamp(double f){return (float)Math.clamp(f,0,1);}
    static float progress(double age){return clamp(age/BODY_TICKS);}
    static int color(float r,float g,float b,float a){
        return (Math.round(clamp(a)*255)<<24)|(Math.round(clamp(r)*255)<<16)
            |(Math.round(clamp(g)*255)<<8)|Math.round(clamp(b)*255);
    }
    static int body(boolean plasma,double age){
        float p=progress(age),a=(1-p)*(1-p);
        if(plasma)return color(1-p*p,1,1-p*p,a);
        // Starts hot and then darkens to charcoal before disappearing.
        float charred=1-.91f*clamp(p*2.1);
        return color(charred,charred*(1-.48f*p),charred*(1-.7f*p),a);
    }
    static int overlay(boolean plasma,double age){
        float p=progress(age);
        float pulse=(float)(.5+.5*Math.sin((Math.sqrt(p)+.75)*2*Math.PI));
        float a=clamp((.24+.76*pulse)*(1-p)*Math.min(1,.32+p*7));
        return plasma?color(.65f,1,.65f,a):color(1,.85f,.6f,a);
    }
    static float expansion(boolean plasma,double age){return plasma?1+.22f*progress(age):1;}
    static float fade(double age,double life){
        if(age<0||age>=life)return 0;
        double p=age/life;return clamp(Math.min(p*5,(1-p)*1.35));
    }
}
