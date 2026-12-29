package workshop;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import java.util.*;

final class ArmorShapes implements IClientItemExtensions {
    final Map<Integer,HumanoidModel<?>> models=new HashMap<>();
    static void install(RegisterClientExtensionsEvent event){
        event.registerItem(instance,Workshop.PARTS.values().stream().map(v->v.get()).filter(v->v instanceof MedicalGear).toArray(Item[]::new));
    }
    @Override public HumanoidModel<?> getHumanoidArmorModel(LivingEntity e,ItemStack st,EquipmentSlot slot,HumanoidModel<?> base){
        int set=((MedicalGear)st.getItem()).set;
        boolean slim=e instanceof net.minecraft.client.player.AbstractClientPlayer p&&p.getSkin().model()==net.minecraft.client.resources.PlayerSkin.Model.SLIM;
        return lookup(set,slot,slim);
    }
    static final ArmorShapes instance=new ArmorShapes();
    HumanoidModel<?> lookup(int set,EquipmentSlot slot,boolean slim){
        return models.computeIfAbsent(set*20+slot.ordinal()+(slim?10:0),k->make(set,slot,slim));
    }
    static void box(PartDefinition p,String id,int material,float x,float y,float z,int w,int h,int d){
        p.addOrReplaceChild(id,CubeListBuilder.create().texOffs(material%5*48,material/5*64+Math.floorMod(id.hashCode(),2)*26).addBox(x,y,z,w,h,d),PartPose.ZERO);
    }
    static HumanoidModel<LivingEntity> make(int n,EquipmentSlot slot,boolean slim){
        boolean heavy=n==5||n==7||n==9;
        MeshDefinition mesh=new MeshDefinition();
        for(String name:new String[]{"head","hat","body","left_arm","right_arm","left_leg","right_leg"})mesh.getRoot().addOrReplaceChild(name,CubeListBuilder.create(),PartPose.ZERO);
        var root=mesh.getRoot();var h=root.getChild("head");var b=root.getChild("body");
        root.addOrReplaceChild("hat",CubeListBuilder.create(),PartPose.ZERO);
        if(slot==EquipmentSlot.LEGS)LegCoverage.add(root);
        if(n>=Tech.FIRST){
            TechArmor.build(root,n,slot,slim);
            return new HumanoidModel<>(LayerDefinition.create(mesh,256,128).bakeRoot());
        }
        if(n==5||n==7){
            AlphaArmor.build(root,n,slot,slim);
            return new HumanoidModel<>(LayerDefinition.create(mesh,256,128).bakeRoot());
        }
        if(slot==EquipmentSlot.HEAD){
            // Open face, layered crown and temples. No second vanilla helmet shell.
            box(h,"crown",0,-4.5f,-9,-4.5f,9,2,9);
            box(h,"nape",3,-4.5f,-7,3.55f,9,n==6?3:7,1);
            box(h,"brow",heavy?4:3,-4.5f,-7,-4.58f,9,1,1);
            for(int side:new int[]{-1,1}){
                float x=side*4.08f-.5f;
                box(h,"temple"+side,0,x,-7,-3.5f,1,n==6?3:n==1?7:5,7);
                if(n>=6){
                    box(h,"comm"+side,2,side*4.95f-.5f,-5,-1.5f,1,3,3);
                    box(h,"cap"+side,4,side*5.13f-.5f,-4,-1,1,1,2);
                    box(h,"guide"+side,3,side*3-1,-9.25f,-3,2,1,6);
                }
                if(n==0||n==4)box(h,"flap"+side,0,x,-3,-2,1,4,6);
                if(n==5||n==7||n==9)box(h,"cheek"+side,4,side*3.5f-1,-4,-4.9f,2,4,2);
                if(n==3)box(h,"seam"+side,3,side*2-.5f,-9.2f,-4,1,1,8);
            }
            if(n==7||n==9)box(h,"window",5,-3,-5,-4.65f,6,2,1);
            if(n==8)box(h,"bracket",4,-1,-8,-5,2,3,2);
            if(n==10){box(h,"plus1",1,-2,-9.1f,-2,4,1,1);box(h,"plus2",1,-.5f,-9.15f,-3.5f,1,1,4);}
            switch(n){
                case 0->{box(h,"ruff",0,-5,-6,-5,10,2,6);for(int i:new int[]{-4,2})box(h,"ear"+i,1,i,-10,-2,2,2,2);}
                case 1->{box(h,"hood",0,-4,-10,-3,8,2,6);box(h,"fold",1,-3,-9,4,6,5,2);}
                case 2->{for(int i:new int[]{-1,1}){box(h,"horn"+i,1,i*5-1,-11,-2,2,6,2);box(h,"tusk"+i,1,i*3-1,-4,-5.5f,2,4,1);}}
                case 3->{box(h,"band",1,-5,-6,-5,10,1,5);box(h,"cap",0,-4,-10,-4,8,2,7);}
                case 4->{box(h,"coif",0,-5,-4,2,10,6,3);box(h,"nose",1,-.5f,-5,-5.3f,1,4,1);}
                case 5->{box(h,"crest",1,-1,-12,-4,2,3,8);box(h,"jaw",0,-4,-3,-6,8,3,2);box(h,"visor",2,-4,-5,-5.6f,8,1,1);}
                case 6->{box(h,"peak",0,-5,-6,-7,10,1,5);box(h,"lens",1,1,-5,-6,3,2,2);}
                case 7->{box(h,"shield",2,-5,-6,-6,10,3,1);box(h,"mask",0,-3,-3,-7,6,4,3);for(int i:new int[]{-4,2})box(h,"filter"+i,1,i,-2,-7.5f,2,2,2);}
                case 8->{box(h,"optics",0,-3,-7,-6,6,2,3);for(int i:new int[]{-3,1})box(h,"lens"+i,1,i,-6,-8,2,2,3);}
                case 9->{box(h,"visor",1,-5,-5,-6,10,2,2);box(h,"guard",0,-3,-2,-6,6,3,2);}
                case 10->{box(h,"light",1,-2,-7,-6,4,2,2);box(h,"radio",0,4,-6,-2,2,5,4);}
                case 11->{box(h,"brim",1,-5,-5,-7,10,1,6);box(h,"ridge",0,-1,-10,-4,2,2,8);box(h,"glass",2,-4,-4,-6,8,3,1);}
            }
        }else if(slot==EquipmentSlot.CHEST){
            box(b,"lining",3,-4,.25f,-2.24f,8,11,4);
            box(b,"rear",0,-4,1,1.8f,8,10,1);
            box(b,"bib",0,-4,.5f,-2.8f,8,n==6?6:9,1);
            box(b,"belt",2,-4.5f,9.8f,-2.95f,9,2,6);
            box(b,"clasp",4,-1,10.25f,-3.3f,2,1,1);
            for(int side:new int[]{-1,1}){
                float x=side*3-1;
                box(b,"strap"+side,3,x,-.22f,-3,2,1,6);
                box(b,"strapFront"+side,3,x,.7f,-3.05f,2,6,1);
                box(b,"lock"+side,4,x,2,-3.21f,2,1,1);
                box(b,"side"+side,0,side*4-.5f,1,-2.5f,1,9,5);
                if(n==0)for(int j=0;j<3;j++)box(b,"tuft"+side+j,j%2,side*(j+1)-.5f,1,-3.9f,1,4-j,1);
                if(n==1||n==6)box(b,"utility"+side,3,x,8,-4,2,3,2);
                if(n==4||n==5)for(int j=0;j<3;j++)box(b,"lame"+side+j,j==2?4:0,x,6+j*1.5f,-3.35f-j*.18f,2,2,1);
            }
            if(n==1)for(int j=0;j<7;j++)box(b,"baldric"+j,3,-4+j,1+j,-3.38f,2,2,1);
            if(n==2)box(b,"sternum",1,-.5f,1,-3.9f,1,8,1);
            if(n==3)for(int j=0;j<4;j++)box(b,"toggle"+j,4,-1,1+2*j,-3.18f,2,1,1);
            if(n==4)box(b,"badge",1,-1,2,-3.4f,2,3,1);
            if(n==5)for(int j=0;j<3;j++)box(b,"gorget"+j,4,-3+j,.22f+j,-4.1f,6-2*j,1,1);
            if(n==0)box(b,"collar",0,-5,-1,-3.5f,10,3,7);
            if(n==1)box(b,"quiver",0,0,-2,3,4,14,3);
            if(n==2)for(int i=0;i<4;i++)box(b,"rib"+i,1,-4,2+2*i,-3.7f,8,1,1);
            if(n==3)box(b,"sash",1,-5,8,-3.1f,10,2,6);
            if(n==4)box(b,"tabard",0,-2,0,-3.2f,4,13,1);
            if(n==5){box(b,"cuirass",0,-4,1,-4,8,7,2);box(b,"keel",1,-1,1,-4.6f,2,8,1);}
            if(n>=6){
                int packs=n==6?2:n==7?4:3;
                for(int i=0;i<packs;i++)box(b,"pouch"+i,0,-packs+i*2,7,-4.4f,2,4,2);
                box(b,"panel",n==6?3:4,-3,1,-3.55f,6,5,1);
                for(int i=0;i<packs;i++){
                    box(b,"flap"+i,3,-packs+i*2,7,-4.7f,2,1,1);
                    box(b,"pin"+i,4,-packs+i*2+.5f,8,-4.66f,1,1,1);
                }
                if(n==6)for(int j=0;j<3;j++)box(b,"round"+j,1,-3+2*j,3,-3.84f,1,2,1);
                if(n==7)for(int j=0;j<3;j++)box(b,"shield"+j,0,-4+j,1+2*j,-4-j*.22f,8-2*j,2,1);
                if(n==8)for(int j=0;j<3;j++)box(b,"web"+j,2,-3,1.7f+1.5f*j,-3.85f,6,1,1);
                if(n==9)box(b,"rank",1,-1,2,-4.2f,2,1,1);
                if(n==10){box(b,"crossA",1,-.5f,1.5f,-3.9f,1,4,1);box(b,"crossB",1,-2,3,-3.92f,4,1,1);}
                if(n==11)for(int j=0;j<3;j++)box(b,"tool"+j,j%2,-3+2*j,2,-4,1,j+2,1);
                if(n==7){box(b,"neck",0,-5,-1,-4,10,2,7);box(b,"tank",0,-4,0,3,8,11,4);}
                if(n==8||n==6){box(b,"radio",0,-4,1,3,4,7,3);box(b,"antenna",2,-4,-4,4,1,6,1);}
                if(n==9)for(int i=0;i<3;i++)box(b,"plate"+i,0,-4,1+2*i,-4,8,1,1);
                if(n==10){box(b,"bag",0,-4,1,3,8,9,4);box(b,"vertical",1,-1,1,7,2,7,1);box(b,"horizontal",1,-3,3,7.05f,6,2,1);}
                if(n==11){box(b,"unit",0,-3,0,3,6,11,4);for(int i=0;i<3;i++)box(b,"vent"+i,1,-2,2+2*i,7,4,1,1);}
            }
            for(int s:new int[]{-1,1}){
                var arm=root.getChild(s<0?"right_arm":"left_arm");
                int w=slim?3:4;
                float center=s*(slim?.5f:1f),outer=center+s*w*.5f-.5f;
                if(n!=1&&n!=6)box(arm,"sleeve",3,center-(w+1)*.5f,-2.35f,-2.5f,w+1,n==4?8:5,5);
                if(heavy||n==0||n==2||n==8){
                    box(arm,"dome",0,center-(w+1)*.5f,-3,-3,w+1,2,6);
                    int lobes=n==7?4:n==5?3:2;
                    for(int i=0;i<lobes;i++)box(arm,"lobe"+i,i==lobes-1?1:0,outer+s*(1.03f-.17f*i),-2+1.42f*i,-2.7f,1,2,5);
                }
                if(n==2)for(int i=0;i<2;i++)box(arm,"spike"+i,1,outer,-4,-2+3*i,1,2,1);
                if(n==10){box(arm,"band",0,outer+s*.54f,-2,-2,1,4,4);box(arm,"v",1,outer+s*.7f,-1.65f,-.5f,1,3,1);box(arm,"h",1,outer+s*.72f,-.6f,-1.5f,1,1,3);}
                if(n==11||n==8)box(arm,"tool",1,outer+s*.62f,3,-1.5f,1,3,3);
                box(arm,"cuff",n==1?3:2,center-(w+1)*.5f,5,-2.55f,w+1,2,5);
                box(arm,"bracer",n==6?3:0,outer+s*.6f,3,-2,1,4,4);
                if(n>=6)box(arm,"readout",s<0?5:1,outer+s*.83f,4,-1,1,1,2);
            }
        }else{
            for(int s:new int[]{-1,1}){
                var l=root.getChild(s<0?"right_leg":"left_leg");
                float edge=s*2.17f-.5f, foot=s*.18f-2;
                if(slot==EquipmentSlot.FEET){
                    box(l,"sole",2,foot,11.25f,-3,4,1,6);
                    box(l,"upper",3,foot,8.6f,-2.52f,4,3,5);
                    box(l,"toe",heavy?4:0,foot,10,-3.54f,4,2,2);
                    box(l,"collar",n==0?1:0,foot,8,-2.65f,4,1,5);
                    if(n>=6||n==5)box(l,"latch",1,edge+s*.45f,9,-1,1,1,2);
                }else{
                    box(l,"thigh",3,foot,0,-2.27f,4,5,5);
                    box(l,"side",0,edge,.1f,-2.1f,1,n==4?6:4,4);
                    if(n==1||n>=6){box(l,"holster",2,edge+s*.55f,1,-1.5f,1,3,3);box(l,"tab",n==11?1:3,edge+s*.72f,1,-1.5f,1,1,3);}
                    box(l,"shin",3,foot,5,-2.32f,4,4,5);
                    if(n==0||n==3||n==4)box(l,"binding",1,foot,4,-2.55f,4,1,1);
                    else{
                        box(l,"knee",2,foot,4,-2.78f,4,3,1);
                        box(l,"guard",n==2?1:0,-1.5f,4.35f,-3.28f,3,heavy?3:2,1);
                        if(heavy)box(l,"ridge",4,-1,7,-2.84f,2,2,1);
                    }
                }
            }
        }
        return new HumanoidModel<>(LayerDefinition.create(mesh,256,128).bakeRoot());
    }
}
