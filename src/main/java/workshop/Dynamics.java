package workshop;

/** Fixed 20 Hz input, three damped integration steps per tick for a flexible joint. */
final class Dynamics {
    static final float STEP=4f/3f;
    static float clamp(float v,float max){return Math.clamp(v,-max,max);}
    static float mix(float a,float b,float t){return a+(b-a)*t;}
    static final class Spring {
        float value,last,speed;
        void tick(float target,float load){
            last=value;
            float k=.38f-.24f*load;
            speed=(speed+(target-value)*k)*(.54f+.075f*load);
            value+=speed;
        }
        float at(float t){return mix(last,value,t);}
    }
    static final class Chain {
        // Angles describe each direction, never a displacement. A link cannot stretch.
        final float[] theta=new float[7],prev=new float[7],rate=new float[7];
        final float[] yaw=new float[7],oldYaw=new float[7],lateral=new float[7];
        final int count;
        Chain(int count){
            this.count=count;
            for(int i=0;i<=count;i++)prev[i]=theta[i]=-Math.min(105,87+6*i);
        }
        void tick(float gravity,float kick,float turn,float load){
            if(count==0)return;
            System.arraycopy(theta,0,prev,0,count+1);
            System.arraycopy(yaw,0,oldYaw,0,count+1);
            for(int step=0;step<3;step++)for(int j=0;j<=count;j++){
                float parent=j==0?theta[j]:theta[j-1],side=j==0?0:yaw[j-1];
                float child=j==count?theta[j]:theta[j+1];
                float inertia=(1-.37f*load)*(j==count?.64f:1);
                float pull=(gravity-theta[j])*(.045f+.009f/(count+1))+(parent-theta[j])*.032f+(child-theta[j])*.022f;
                rate[j]=clamp((rate[j]+inertia*(pull+clamp(kick,45)*.052f))*.86f,15);
                float desired=theta[j]+rate[j];
                float bend=j==0?160:32;
                // Keep links outside the haft capsule, including the attached head.
                theta[j]=Math.clamp(parent+clamp(desired-parent,bend),-125f,100f);
                if(Math.abs(theta[j]-desired)>.001f)rate[j]*=.32f;
                lateral[j]=clamp((lateral[j]+(side-yaw[j])*.091f-yaw[j]*.036f+clamp(turn,30)*.045f)*.81f,5);
                yaw[j]=clamp(side+clamp(yaw[j]+lateral[j]-side,17),34);
            }
        }
        float angle(int i,float t){return mix(prev[i],theta[i],t);}
        float side(int i,float t){return mix(oldYaw[i],yaw[i],t);}
    }
    final Spring horizontal=new Spring(),vertical=new Spring(),stride=new Spring();
    final Chain chain;
    float phase,prevPhase;
    Dynamics(Rig rig){chain=new Chain(rig.segments());}
    void tick(Rig rig,float turn,float pitch,float walking,float gravity,float impulse){
        float weight=rig.load();
        horizontal.tick(clamp(turn,24)*(.2f+.31f*weight),weight);
        vertical.tick(clamp(pitch,18)*(.18f+.28f*weight),weight);
        stride.tick(Math.clamp(walking,0f,1f),weight);
        prevPhase=phase;phase+=.32f+.35f*stride.value-.08f*weight;
        float walk=(float)Math.sin(phase)*stride.value;
        chain.tick(gravity,impulse+pitch*.43f+walk*6,turn+walk*5,weight);
    }
}
