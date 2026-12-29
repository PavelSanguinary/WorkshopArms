package workshop;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.world.entity.EquipmentSlot;

public class AlphaChecks {
    public static void main(String[] args) {
        Set<String> registered=new HashSet<>(), used=new HashSet<>();
        AkModels.register(registered);
        for(int i=0;i<4;i++)registered.add("frame3_"+i);
        int count=0;
        for(int code=3*5184;code<Kit.COUNT;code+=8*5184){
            for(int j=0;j<5184;j++){
                Kit base=Kit.decode(code+j);
                assert base.body()==3;
                for(int f=0; f<Feed.rows[3].length; f++){
                    Kit k=Kit.decode(base.code()+(f+1)*Kit.COUNT);
                    String[] layers=AkModels.layers(k);
                    assert layers.length==10 && layers[2].equals("ak/mag"+f);
                    assert layers[9].isEmpty()==(k.sight()!=0);
                    assert layers[7].isEmpty()==(k.decor()==0);
                    assert layers[8].isEmpty()==(k.furniture()==0);
                    for(String layer:layers)if(!layer.isEmpty())used.add(layer);
                    count++;
                }
            }
        }
        assert registered.equals(used);
        for(String key:registered){
            if(AlphaChecks.class.getResource("/assets/workshoparms/models/module/"+key+".json")==null)
                throw new AssertionError(key);
        }
        assert Trauma.armor[5].equals("plate") && Trauma.armor[7].equals("heavy");
        for(int set:new int[]{5,7})for(boolean slim:new boolean[]{false,true}){
            for(EquipmentSlot slot:new EquipmentSlot[]{EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.FEET}){
                var m=ArmorShapes.make(set,slot,slim);
                assert (m.head.getAllParts().count()==1)==(slot!=EquipmentSlot.HEAD);
                assert (m.body.getAllParts().count()==1)==(slot!=EquipmentSlot.CHEST&&slot!=EquipmentSlot.LEGS);
                assert (m.leftArm.getAllParts().count()==1)==(slot!=EquipmentSlot.CHEST);
                assert (m.rightArm.getAllParts().count()==1)==(slot!=EquipmentSlot.CHEST);
                assert (m.leftLeg.getAllParts().count()==1)==(slot!=EquipmentSlot.FEET&&slot!=EquipmentSlot.LEGS);
                assert (m.rightLeg.getAllParts().count()==1)==(m.leftLeg.getAllParts().count()==1);
            }
        }
        System.out.println("OK: "+count+" AK selections, "+used.size()+" models, both skins and armor slots");
    }
}
