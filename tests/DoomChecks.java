package workshop;
import java.util.HashSet;
import net.minecraft.core.BlockPos;
public class DoomChecks {
    public static void main(String[] args){
        assert Doom7.inRange(0)&&Doom7.inRange(10000)&&!Doom7.inRange(10000.01);
        var o=Doom7.OFFSETS;var unique=new HashSet<>(o);
        int count=0,last=-1;
        for(var p:o){
            int d=p.getX()*p.getX()+p.getY()*p.getY()+p.getZ()*p.getZ();
            assert d<=400&&d>=last;last=d;
        }
        for(int x=-20;x<=20;x++)for(int y=-20;y<=20;y++)for(int z=-20;z<=20;z++){
            boolean inside=x*x+y*y+z*z<=400;
            assert unique.contains(new BlockPos(x,y,z))==inside;
            if(inside)count++;
        }
        assert unique.size()==o.size()&&count==o.size();
        for(int n=1;n<=Doom7.MAX_JOBS;n++){
            assert n*(Doom7.BLOCK_BUDGET/n)<=256;
            assert n*(Doom7.ENTITY_BUDGET/n)<=48;
            assert Doom7.BLOCK_BUDGET/n>0;
        }
        assert Sun7.power(0)==160&&Sun7.power(9)==80&&Sun7.power(18)==0;
        System.out.println("OK: "+count+" unique crater cells, 100-block sphere boundary, global budgets, normal blast unchanged");
    }
}
