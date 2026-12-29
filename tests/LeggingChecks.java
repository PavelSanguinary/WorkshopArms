package workshop;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.client.model.geom.ModelPart;
import com.mojang.blaze3d.vertex.*;
import org.joml.Vector4f;
import java.util.*;

/** Geometry check in model-local space after applying actual humanoid bone transforms. */
public class LeggingChecks implements VertexConsumer {
 final List<float[]> vertices=new ArrayList<>();
 public VertexConsumer addVertex(float x,float y,float z){vertices.add(new float[]{x,y,z});return this;}
 public VertexConsumer setNormal(float x,float y,float z){return this;}
 public VertexConsumer setUv(float x,float y){assert x>=0&&x<=1&&y>=0&&y<=1;return this;}
 public VertexConsumer setUv1(int u,int v){return this;}
 public VertexConsumer setUv2(int u,int v){return this;}
 public VertexConsumer setColor(int r,int g,int b,int a){return this;}
 static void check(ModelPart parent,String child,float[] min,float[] max){
  LeggingChecks sink=new LeggingChecks();PoseStack pose=new PoseStack();
  parent.translateAndRotate(pose);
  var inverse=new org.joml.Matrix4f(pose.last().pose()).invert();
  parent.getChild(child).render(pose,sink,0,0);
  assert sink.vertices.size()==24;
  float[] low={100,100,100},high={-100,-100,-100};
  for(float[] p:sink.vertices){
   Vector4f v=inverse.transform(new Vector4f(p[0],p[1],p[2],1));
   float[] xyz={v.x*16,v.y*16,v.z*16};
   for(int i=0;i<3;i++){low[i]=Math.min(low[i],xyz[i]);high[i]=Math.max(high[i],xyz[i]);}
  }
  for(int i=0;i<3;i++){assert low[i]<=min[i]+.0001f : child+Arrays.toString(low);assert high[i]>=max[i]-.0001f : child+Arrays.toString(high);}
 }
 // Idle, walking, running, crouching, jumped, riding; opposing leg swings, both phases.
 static final float[][] POSES={{0,0,0},{.65f,-.65f,0},{-.65f,.65f,0},{1.25f,-1.25f,0},{-1.25f,1.25f,0},{.35f,-.35f,.5f},{-.35f,.35f,.5f},{-.3f,.45f,0},{-1.41f,-1.41f,0}};
 public static void main(String[] args){
  int total=0;
  for(int n=0;n<16;n++)for(boolean slim:new boolean[]{false,true}){
   var m=ArmorShapes.make(n,EquipmentSlot.LEGS,slim);
   for(float[] p:POSES){
    m.body.xRot=p[2];m.body.y=p[2]>0?3.2f:0;
    m.leftLeg.setPos(1.9f,p[2]>0?12.2f:12,p[2]>0?4:0);
    m.rightLeg.setPos(-1.9f,p[2]>0?12.2f:12,p[2]>0?4:0);
    m.leftLeg.xRot=p[0];m.rightLeg.xRot=p[1];
    check(m.body,"wa_pelvis",new float[]{-4.25f,9.5f,-2.25f},new float[]{4.25f,12.25f,2.25f});
    for(var leg:new ModelPart[]{m.leftLeg,m.rightLeg})
     check(leg,"wa_liner",new float[]{-2.25f,-.25f,-2.25f},new float[]{2.25f,12.25f,2.25f});
    total++;
   }
   for(var slot:new EquipmentSlot[]{EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.FEET}){
    var other=ArmorShapes.make(n,slot,slim);
    assert !other.body.hasChild("wa_pelvis");
    assert !other.leftLeg.hasChild("wa_liner")&&!other.rightLeg.hasChild("wa_liner");
   }
  }
  System.out.println("OK: "+total+" posed leggings, skin-overlay enclosure, UV bounds, slot isolation");
 }
}
