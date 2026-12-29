package workshop;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.model.geom.PartPose;
import com.mojang.blaze3d.vertex.PoseStack;

/** Offline preview of real baked geometry with a contrasting mock skin overlay. */
public class LegPoseCatalog {
 public static void main(String[] args)throws Exception{
  Catalog buf=new Catalog();
  for(int n=0;n<16;n++)for(float[] p:LeggingChecks.POSES){
   var m=ArmorShapes.make(n,EquipmentSlot.LEGS,false);
   m.body.xRot=p[2];m.body.y=p[2]>0?3.2f:0;
   m.leftLeg.setPos(1.9f,p[2]>0?12.2f:12,p[2]>0?4:0);
   m.rightLeg.setPos(-1.9f,p[2]>0?12.2f:12,p[2]>0?4:0);
   m.leftLeg.xRot=p[0];m.rightLeg.xRot=p[1];
   for(var part:new net.minecraft.client.model.geom.ModelPart[]{m.body,m.leftLeg,m.rightLeg})part.render(new PoseStack(),buf,0,0);
   Catalog.put(Float.NaN);
   var mesh=new MeshDefinition();
   var root=mesh.getRoot();
   root.addOrReplaceChild("body",CubeListBuilder.create().addBox(-4.25f,9.5f,-2.25f,8.5f,2.75f,4.5f),PartPose.ZERO);
   for(String leg:new String[]{"left_leg","right_leg"})root.addOrReplaceChild(leg,CubeListBuilder.create().addBox(-2,-0f,-2,4,12,4,new CubeDeformation(.25f)),PartPose.ZERO);
   var skin=LayerDefinition.create(mesh,256,128).bakeRoot();
   skin.getChild("body").copyFrom(m.body);skin.getChild("left_leg").copyFrom(m.leftLeg);skin.getChild("right_leg").copyFrom(m.rightLeg);
   skin.render(new PoseStack(),buf,0,0);
   Catalog.put(Float.NaN);
  }
  Catalog.data.flush();
 }
}
