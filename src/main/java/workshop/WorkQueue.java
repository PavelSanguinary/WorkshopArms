package workshop;
import java.util.*;
/** Each batch keeps its own operator when several players use the same machine. */
final class WorkQueue {
    record Batch(int job,UUID owner){}
    private final ArrayList<Batch> batches=new ArrayList<>(32);
    int size(){return batches.size();}
    boolean isEmpty(){return batches.isEmpty();}
    void clear(){batches.clear();}
    int get(int i){return batches.get(i).job();}
    UUID owner(int i){return batches.get(i).owner();}
    int frequency(int id){int n=0;for(var b:batches)if(b.job()==id)n++;return n;}
    boolean offer(int id,UUID owner,int count){
        if(count<1||count>16||size()+count>32)return false;
        for(int i=0;i<count;i++)batches.add(new Batch(id,owner));
        return true;
    }
    void finish(boolean repeat){Batch b=batches.remove(0);if(repeat)batches.add(b);}
    int[] ids(){return batches.stream().mapToInt(Batch::job).toArray();}
    static int duration(int ticks,boolean engineer){return duration(ticks,engineer?Sets.value(11):0);}
    static int duration(int ticks,int bonus){return (ticks*100+99+bonus)/(100+bonus);}
}
