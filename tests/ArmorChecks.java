package workshop;
import net.minecraft.world.entity.EquipmentSlot;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelPart;
public class ArmorChecks {
 public static void main(String[] args){
  int[] count={0};
  for(int n=0;n<4;n++)assert Harness.build(n).getAllParts().count()>1;
  for(int set=0;set<12;set++){
   assert Sets.value(set)==Sets.defaults[set];
   if(Sets.extra(set)>=0)assert Sets.value(Sets.extra(set))==Sets.defaults[Sets.extra(set)];
  }
  assert Math.abs(Sets.up(11)-1.4f)<.0001f;
  int[] wounds=new int[Trauma.SIZE];wounds[0]=80;
  Trauma.apply(wounds,0,7,Sets.up(17));assert wounds[0]==22;
  System.out.println("OK: harness layers, full set defaults, medic power");

  for(int n=0;n<12;n++)for(boolean slim:new boolean[]{false,true})for(EquipmentSlot slot:new EquipmentSlot[]{EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.FEET}){
   var model=ArmorShapes.make(n,slot,slim);
   int before=count[0];
   for(var part:new ModelPart[]{model.head,model.body,model.leftArm,model.rightArm,model.leftLeg,model.rightLeg}){
    for(float angle:new float[]{0,-1.57f,.6f,-.6f,-2.1f,.33f}){
     part.xRot=angle;
     part.visit(new PoseStack(),(pose,path,id,c)->{
       assert pose.pose().isFinite()&&c.minX<c.maxX&&c.minY<c.maxY&&c.minZ<c.maxZ;
       count[0]++;
     });
    }
   }
   assert count[0]>before;
  }
  System.out.println("OK: 96 armor models, 6 rotations, "+count[0]+" transformed cubes");
 }
}
