package workshop;

import java.util.Arrays;
import java.util.Properties;
import net.minecraft.world.entity.EquipmentSlot;

public class TechChecks {
    public static void main(String[] args){
        int[][] expected={{45,75,15,30,40,10},{55,65,35,45,50,12},{97,80,35,75,97,22},{99,88,60,85,99,32}};
        int[] old=Trauma.config.clone();
        Trauma.configure(new Properties());
        assert Trauma.armor.length==16&&Trauma.config.length==128&&Arrays.equals(old,Trauma.config);
        for(int set=12;set<16;set++){
            assert Tech.suit(set).weight()==expected[set-12][5];
            var values=MedicalGear.defenses(set).values();
            assert values.size()==4&&values.stream().allMatch(v->v>0);
            assert values.stream().mapToInt(Integer::intValue).sum()==new int[]{16,20,26,30}[set-12];
            for(int zone=0;zone<8;zone++){
                assert Trauma.fits(zone,set);
                for(Tech.Kind kind:Tech.Kind.values()){
                    float value=Tech.mitigation(set,kind,0,60,false);
                    assert Math.abs(value-expected[set-12][kind.ordinal()]*.01f)<1e-5;
                    assert value<1 && value>Tech.mitigation(set,kind,1,60,false);
                    assert Math.abs(Tech.mitigation(set,kind,0,60,true)-.55f*value)<1e-5;
                }
            }
            for(boolean slim:new boolean[]{true,false})
            for(var slot:new EquipmentSlot[]{EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.FEET}){
                var model=ArmorShapes.make(set,slot,slim);
                boolean legs=slot==EquipmentSlot.LEGS||slot==EquipmentSlot.FEET;
                assert (model.head.getAllParts().count()>1)==(slot==EquipmentSlot.HEAD);
                assert (model.body.getAllParts().count()>1)==(slot==EquipmentSlot.CHEST||slot==EquipmentSlot.LEGS);
                assert (model.rightArm.getAllParts().count()>1)==(slot==EquipmentSlot.CHEST);
                assert (model.leftArm.getAllParts().count()>1)==(slot==EquipmentSlot.CHEST);
                assert (model.leftLeg.getAllParts().count()>1)==legs;
                assert (model.rightLeg.getAllParts().count()>1)==legs;
            }
        }
        assert !Trauma.fits(2,7);
        for(var rifle:new Tech.Rifle[]{Tech.Rifle.SPECTRUM,Tech.Rifle.PHOENIX}){
            boolean laser=rifle==Tech.Rifle.SPECTRUM;
            assert rifle.capacity==(laser?24:8)&&rifle.range==(laser?100:60)&&rifle.power==(laser?10:24);
            assert rifle.remaining(-1)==rifle.capacity&&rifle.remaining(999)==0;
            assert rifle.delay(false,0)==(laser?30:50)&&rifle.delay(true,1)==rifle.reload;
            for(int i=0;i<rifle.capacity;i++)assert rifle.delay(false,rifle.remaining(i))==(laser?8:18);
        }
        System.out.println("OK: 160 zonal ratings, 16/20/26/30 armor points and AP scaling, 32 meshes, legacy config and weapon timing");
    }
}
