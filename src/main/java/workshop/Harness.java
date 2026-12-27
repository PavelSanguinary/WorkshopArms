package workshop;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.resources.ResourceLocation;

final class Harness extends RenderLayer<AbstractClientPlayer,PlayerModel<AbstractClientPlayer>>{
    static final ResourceLocation texture=ResourceLocation.fromNamespaceAndPath(Workshop.ID,"textures/gear.png");
    final ModelPart[] parts=new ModelPart[4];
    Harness(PlayerRenderer parent){
        super(parent);
        for(int n=0;n<4;n++)parts[n]=build(n);
    }
    static ModelPart build(int n){
            MeshDefinition mesh=new MeshDefinition();var r=mesh.getRoot();
            if(n==0){
                box(r,"spine",0,-3,1,0,6,10,3);box(r,"rib",2,-1,2,3,2,7,1);
                for(int i=0;i<3;i++)box(r,"bar"+i,1,-1,3+2*i,4,2,1,1);
                for(int s:new int[]{-1,1}){
                    int x=s*4-2;
                    box(r,"tank"+s,0,x,1,0,4,9,5);
                    box(r,"lid"+s,1,x+.5f,0,.5f,3,1,4);
                    for(int y:new int[]{2,8})box(r,"band"+s+y,2,x-.15f,y,-.1f,4,1,6);
                    box(r,"vent"+s,2,x+.5f,10,.5f,3,2,4);
                    box(r,"nozzle"+s,1,x,12,0,4,1,5);
                }
            }else if(n==1){
                box(r,"bridge",0,-4,-6,-2,8,2,2);box(r,"mount",2,-1,-8,-1,2,2,3);
                for(int s:new int[]{-1,1})box(r,"lens"+s,2,s*2-1.5f,-5.5f,-4,3,3,3);
            }else if(n==2){
                for(int s:new int[]{-1,1})box(r,"glow"+s,3,s*2-1,-5,-4.1f,2,2,1);
            }else for(int s:new int[]{-1,1})box(r,"fire"+s,3,s*4-1.5f,13,.5f,3,1,4);
            return LayerDefinition.create(mesh,128,64).bakeRoot();
    }
    static void box(PartDefinition r,String id,int i,float x,float y,float z,int w,int h,int d){
        r.addOrReplaceChild(id,CubeListBuilder.create().texOffs(i*32,0).addBox(x,y,z,w,h,d),PartPose.ZERO);
    }
    public void render(PoseStack ps,MultiBufferSource buf,int light,AbstractClientPlayer p,float a,float b,float c,float d,float e,float f){
        var s=GearClient.states.get(p.getUUID());if(s==null||p.isInvisible())return;
        var out=buf.getBuffer(RenderType.entityCutoutNoCull(texture));
        if(s.jet()>=0){
            ps.pushPose();getParentModel().body.translateAndRotate(ps);
            var chest=p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST);
            int n=chest.getItem() instanceof MedicalGear m?m.set:-1;
            float z=switch(n){case 7,10,11,14,15->8.1f;case 12,13->5.6f;case 6,8,1->6.2f;default->chest.isEmpty()?2.5f:3.6f;};
            ps.translate(0,0,z/16);parts[0].render(ps,out,light,655360);if(s.bit(4))parts[3].render(ps,out,15728880,655360);ps.popPose();
        }
        if(s.eyes()>=0){
            ps.pushPose();getParentModel().head.translateAndRotate(ps);
            ps.translate(0,0,p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD).isEmpty()?-.26f:-.39f);
            parts[1].render(ps,out,light,655360);if(s.bit(2))parts[2].render(ps,out,15728880,655360);ps.popPose();
        }
    }
}
