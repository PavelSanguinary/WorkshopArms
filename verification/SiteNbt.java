import java.nio.file.*;
import java.util.*;
import net.minecraft.nbt.*;
public class SiteNbt {
 public static void main(String[] args)throws Exception{
  try(var paths=Files.list(Path.of(args[0]))){
   int count=0;
   for(var f:paths.filter(p->p.toString().endsWith(".nbt")).toList()){
    var n=NbtIo.readCompressed(f,NbtAccounter.unlimitedHeap());
    var blocks=n.getList("blocks",10);var palette=n.getList("palette",10);
    assert n.getList("entities",10).size()==7;
    assert n.getInt("DataVersion")==3955;
    int caches=0;
    for(Tag entry:blocks){
     CompoundTag b=(CompoundTag)entry;int index=b.getInt("state");
     assert index>=0&&index<palette.size();
     assert b.getList("pos",3).size()==3;
     if(b.contains("nbt")){assert b.getCompound("nbt").getString("LootTable").startsWith("workshoparms:chests/");caches++;}
    }
    assert caches==5;
    System.out.println(f.getFileName()+" OK: "+blocks.size()+" blocks, 7 entities, 5 caches");
    count++;
   }
   assert count==6;
  }
 }
}
