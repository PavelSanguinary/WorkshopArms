package workshop;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import com.mojang.blaze3d.vertex.PoseStack;

final class BossVisuals extends MobRenderer<Boss7,BossVisuals.Rig>{
    private final ResourceLocation sheet;
    static void init(IEventBus bus){
        bus.addListener((EntityRenderersEvent.RegisterRenderers e)->{
            for(int i=0;i<6;i++){
                final int id=i;
                e.registerEntityRenderer(Boss7.TYPES.get(id).get(),ctx->new BossVisuals(ctx,id));
            }
        });
    }
    BossVisuals(EntityRendererProvider.Context ctx,int n){
        super(ctx,new Rig(n),Boss7.WIDTH[n]*.49f);
        sheet=ResourceLocation.fromNamespaceAndPath("waboss","textures/entity/"+Boss7.IDS[n]+".png");
    }
    @Override public ResourceLocation getTextureLocation(Boss7 mob){return sheet;}
    @Override protected void scale(Boss7 mob,PoseStack ps,float dt){
        float s=Boss7.HEIGHT[mob.kind]*16/(mob.kind==1?38:mob.kind==2?31:34);
        ps.scale(s,s,s);
    }
    static final class Rig extends HierarchicalModel<Boss7>{
        final ModelPart base,head,chest,arms[]=new ModelPart[2],legs[]=new ModelPart[2],halo;
        private static PartDefinition box(PartDefinition parent,String name,int mat,float x,float y,float z,int w,int h,int d,float px,float py,float pz){
            return parent.addOrReplaceChild(name,CubeListBuilder.create().texOffs(0,mat*32).addBox(x,y,z,w,h,d),PartPose.offset(px,py,pz));
        }
        Rig(int n){
            MeshDefinition mesh=new MeshDefinition();var r=mesh.getRoot();
            boolean tank=n==1||n==0, mutant=n==2, ghost=n==5, reactor=n==3;
            int bodyW=tank?14:mutant?13:n==4?9:11;
            var torso=box(r,"torso",0,-bodyW*.5f,0,-4,bodyW,12,8,0,0,0);
            box(torso,"spine",1,-4,1,3,8,10,4,0,0,0);
            box(torso,"belt",1,-bodyW*.5f-.5f,10,-4.5f,bodyW+1,2,9,0,0,0);
            box(torso,"reactor",2,-2,3,-5,4,4,2,0,0,0);
            var skull=box(r,"head",0,-4,-8,-4,8,8,8,0,0,mutant?-4:0);
            box(skull,"eye",2,-3,-5,-4.5f,6,2,1,0,0,0);
            box(skull,"jaw",1,-3,-2.8f,-5,6,3,2,0,0,0);
            var orbit=r.addOrReplaceChild("wheel",CubeListBuilder.create(),PartPose.offset(0,3,0));
            for(int j=0;j<2;j++){
                int sign=2*j-1;
                var arm=box(r,"arm"+j,1,-2,-2,-2,4,14,4,sign*(bodyW*.5f+2),2,0);
                box(arm,"shoulder",0,-3,-3,-3,6,5,6,0,0,0);
                var leg=box(r,"leg"+j,1,-2.5f,0,-2.5f,5,ghost?6:12,5,sign*3,12,0);
                box(leg,"boot",0,-2.8f,ghost?4:7,-3.5f,6,ghost?2:5,6,0,0,0);
                if(mutant){
                    box(arm,"fist",0,-3,8,-3,6,8,6,0,0,0);
                    for(int k=0;k<3;k++)box(arm,"claw"+k,3,-2+k*2,14,-4,1,5,2,0,0,0);
                    box(skull,"horn"+j,3,sign*4-1,-10,-1,2,5,2,0,0,0);
                }else if(reactor||ghost){
                    box(arm,"coil",2,-2.5f,7,-2.5f,5,2,5,0,0,0);
                    for(int k=0;k<3;k++)box(orbit,"node"+j+"_"+k,k==1?2:3,sign*(k==1?14:11)-1,-11+9*k,-1,3,4,3,0,0,0);
                }else{
                    if(n!=0||j==0){
                        box(arm,"cannon",0,-2.5f,7,-3,5,n==1?12:j==0?10:7,6,0,0,0);
                        box(arm,"muzzle",2,-1.5f,n==1?19:j==0?17:14,-1.5f,3,1,3,0,0,0);
                    }
                    if(n==1){
                        box(torso,"pod"+j,1,sign*8-3,-7,1,6,10,7,0,0,0);
                        box(torso,"port"+j,3,sign*8-2,-6,0,4,4,2,0,0,0);
                    }
                }
            }
            if(n==4){
                box(skull,"cap",3,-5,-9,-6,10,2,11,0,0,0);
                box(torso,"cloak",3,-5,0,6,10,17,1,0,0,0);
            }
            if(n==0)box(torso,"pack",2,-2,2,6,4,7,2,0,0,0);
            if(n==1)box(skull,"antenna",2,-.5f,-14,1,1,7,1,0,0,0);
            if(ghost)box(skull,"crest",3,-1,-12,-1,2,5,2,0,0,0);
            base=LayerDefinition.create(mesh,64,128).bakeRoot();
            head=base.getChild("head");chest=base.getChild("torso");halo=base.getChild("wheel");
            for(int j=0;j<2;j++){arms[j]=base.getChild("arm"+j);legs[j]=base.getChild("leg"+j);}
        }
        @Override public ModelPart root(){return base;}
        @Override public void setupAnim(Boss7 b,float walk,float amount,float age,float yaw,float pitch){
            float shot=Math.clamp((b.flash-age)/9,0,1),wind=Math.clamp((b.charge-age)/14,0,1);
            base.y=b.kind==5?(float)Math.sin(age*.14)*1.3f:0;
            head.yRot=yaw*.0174533f;head.xRot=pitch*.0174533f;
            chest.xRot=b.kind==2?.29f:shot*.09f;
            halo.zRot=age*(b.kind==5?.066f:.032f)*(1+b.phase()*.45f);
            for(int j=0;j<2;j++){
                float cycle=(float)Math.cos(walk*.65+j*Math.PI)*amount;
                legs[j].xRot=b.kind==5?-.25f:cycle;
                arms[j].xRot=switch(b.kind){
                    case 2->-cycle*.9f-(b.onGround()?wind:1.8f)+shot*.5f;
                    case 3,5->-.4f-wind-shot*1.4f;
                    case 4->j==b.weapon?-1.57f+head.xRot-shot*.28f:-.23f-cycle*.6f;
                    default->j==0||b.kind==1?-1.57f+head.xRot-shot*.25f:-cycle;
                };
                arms[j].zRot=(j==0?1:-1)*(b.kind==5?.75f+wind:b.kind==3?.39f+shot:.05f);
            }
        }
    }
}
