package workshop;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.*;
import net.minecraft.core.particles.SimpleParticleType;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;

final class Dust extends TextureSheetParticle {
    final int kind;
    static void register(RegisterParticleProvidersEvent e){
        bind(e,Fx.FLASH.get(),0);bind(e,Fx.SMOKE.get(),1);bind(e,Fx.TRACE.get(),2);bind(e,Fx.SPARK.get(),3);
    }
    static void bind(RegisterParticleProvidersEvent e,SimpleParticleType t,int k){
        e.registerSpriteSet(t,set->(type,level,x,y,z,vx,vy,vz)->new Dust(level,x,y,z,vx,vy,vz,set,k));
    }
    Dust(ClientLevel world,double x,double y,double z,double vx,double vy,double vz,SpriteSet sprites,int k){
        super(world,x,y,z);
        kind=k;xd=vx;yd=vy;zd=vz;
        lifetime=switch(k){case 0->2;case 1->13+random.nextInt(8);case 2->2;default->2+random.nextInt(3);};
        quadSize=switch(k){case 0->.16f;case 1->.086f;case 2->VisualCare.width;default->.026f;};
        if(k==1){yd+=.029;alpha=.55f;}
        if(k==2){alpha=VisualCare.opacity;float b=VisualCare.brightness;setColor(b,b*.84f,b*.59f);}
        if(k==3)gravity=.38f;
        if(k!=2)roll=oRoll=random.nextFloat()*6.28f;
        hasPhysics=k==3;pickSprite(sprites);
    }
    @Override public void tick(){
        super.tick();float t=1f-age/(float)lifetime;
        if(kind==1){quadSize+=.011f;alpha=.5f*t*t;oRoll=roll;roll+=.035f;}else alpha=Math.max(0,t)*(kind==2?VisualCare.opacity:1);
    }
    @Override public void render(com.mojang.blaze3d.vertex.VertexConsumer out,net.minecraft.client.Camera camera,float tick){
        if(kind==2){
            var eye=camera.getPosition();var v=camera.getLookVector();
            double dx=xo+(x-xo)*tick-eye.x,dy=yo+(y-yo)*tick-eye.y,dz=zo+(z-zo)*tick-eye.z;
            if(!VisualCare.clear(dx,dy,dz,dx*v.x()+dy*v.y()+dz*v.z()))return;
        }
        super.render(out,camera,tick);
    }
    @Override protected int getLightColor(float t){return kind==1?super.getLightColor(t):15728880;}
    @Override public ParticleRenderType getRenderType(){return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;}
}
