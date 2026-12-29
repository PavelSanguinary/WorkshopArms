package workshop;
import net.minecraft.world.entity.EquipmentSlot;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.model.geom.ModelPart;
import java.io.*;
public class Catalog implements VertexConsumer{
 static DataOutputStream data=new DataOutputStream(new BufferedOutputStream(System.out));
 public VertexConsumer addVertex(float x,float y,float z){put(x*16);put(y*16);put(z*16);return this;}
 public VertexConsumer setNormal(float x,float y,float z){return this;}
 public VertexConsumer setUv(float x,float y){put(x*256);put(y*128);return this;}
 public VertexConsumer setUv1(int x,int y){return this;}
 public VertexConsumer setUv2(int x,int y){return this;}
 public VertexConsumer setColor(int r,int g,int b,int a){return this;}
 static void put(float f){try{data.writeFloat(f);}catch(Exception e){throw new RuntimeException(e);}}
 public static void main(String[] args)throws Exception{
  Catalog buf=new Catalog();
  boolean tech=args.length>0&&args[0].equals("tech");
  for(int n=tech?12:0;n<(tech?16:12);n++)for(EquipmentSlot slot:new EquipmentSlot[]{EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.FEET}){
   var m=ArmorShapes.make(n,slot,false);m.leftArm.setPos(5,2,0);m.rightArm.setPos(-5,2,0);
   m.leftLeg.setPos(1.9f,12,0);m.rightLeg.setPos(-1.9f,12,0);
   for(var part:new ModelPart[]{m.head,m.body,m.leftArm,m.rightArm,m.leftLeg,m.rightLeg})part.render(new PoseStack(),buf,0,0);
   put(Float.NaN);
  }data.flush();
 }
}
