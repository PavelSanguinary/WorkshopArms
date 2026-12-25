package workshop;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import java.util.ArrayList;
import static workshop.Factory.*;

final class FactoryScreen extends Studio {
    final boolean press;
    final ArrayList<Integer> list=new ArrayList<>();
    int page,batch=1;
    FactoryScreen(BlockPos p,boolean a){super(p);press=a;for(int i=0;i<jobs.size();i++)if(jobs.get(i).ammo()==a)list.add(i);}
    void send(int mode){PacketDistributor.sendToServer(new Order(7,pos,list.get(selected),batch,mode));}
    int pages(){return (list.size()+8)/9;}
    void nav(int n){page=Math.floorMod(page+n,pages());selected=page*9;}
    public void render(GuiGraphics g,int x,int y,float dt){
        if(!(minecraft.level.getBlockEntity(pos) instanceof Factory f)||minecraft.player.distanceToSqr(pos.getCenter())>36){onClose();return;}
        cursor(x,y);g.fill(0,0,width,height,0xad060b10);
        var ps=g.pose();ps.pushPose();ps.translate(ox,oy,0);ps.scale(scale,scale,1);
        rect(g,0,0,500,298,BG);rect(g,0,0,4,26,ACC);
        label(g,press?"WA   /   ПРЕСС БОЕПРИПАСОВ":"WA   /   СТАНОК ДЕТАЛЕЙ",12,9,ACC);
        label(g,"ОЧЕРЕДЬ  "+f.queue.size()+" / 32",338,9,DIM);btn(g,"×",470,4,24,18,false);
        for(int j=0;j<9&&page*9+j<list.size();j++){
            int index=page*9+j,v=31+25*j;
            ItemStack s=jobs.get(list.get(index)).result();
            rect(g,6,v,181,23,selected==index?0xff493825:in(6,v,181,23)?BORDER:TILE);
            g.renderItem(s,10,v+3);label(g,font.plainSubstrByWidth(s.getHoverName().getString(),151),31,v+7,selected==index?ACC:TXT);
        }
        btn(g,"‹",6,262,36,25,false);btn(g,"›",151,262,36,25,false);middle(g,(page+1)+" / "+pages(),45,270,103,DIM);
        Job j=jobs.get(list.get(selected));ItemStack product=j.result();
        rect(g,193,31,301,127,TILE);g.renderItem(product,200,36);
        label(g,font.plainSubstrByWidth(product.getHoverName().getString(),257),222,40,TXT);
        String key=j.key();
        String note=key.startsWith("ammo")?Ammo.info[key.contains("_")?Integer.parseInt(key.substring(6)):0]:"Материалы   •   на "+batch+" партий";
        label(g,note,201,56,ACC);
        int row=0;
        for(var a:j.cost().entrySet()){
            var it=ingredient(a.getKey());int v=70+17*row++,have=f.count(it),need=a.getValue()*batch;
            int bag=minecraft.player.getInventory().countItem(it);
            g.renderItem(new ItemStack(it),199,v);label(g,font.plainSubstrByWidth(it.getDescription().getString(),175),221,v+4,TXT);
            label(g,have+" + "+bag+" / "+need,402,v+4,have+bag>=need?OK:BAD);
        }
        label(g,"Станок + рюкзак / нужно",201,144,DIM);
        boolean boosted=MedicalGear.full(minecraft.player)==11;
        label(g,"×"+(batch*j.count())+" • "+Math.round(WorkQueue.duration(j.ticks(),boosted?HealthNet.display[121]:0)*batch/2f)/10f+" с",391,144,ACC);
        int n=0;for(int b:new int[]{1,4,8,16})btn(g,"×"+b,193+38*n++,164,35,20,batch==b);
        btn(g,"В очередь",348,164,146,20,true);
        String state=f.queue.isEmpty()?"Готов":f.status==1?"Ждём сырьё":f.status==2?"Нет места":"Работа";
        label(g,state,194,193,f.status>0?BAD:OK);
        for(int i=0;i<Math.min(10,f.queue.size());i++)g.renderItem(jobs.get(f.queue.get(i)).result(),292+i*18,188);
        if(f.queue.size()>10)label(g,"+",482,193,ACC);
        rect(g,194,207,300,3,BORDER);
        if(!f.queue.isEmpty())rect(g,194,207,Math.min(300,3*f.progress/f.job().ticks()),3,ACC);
        btn(g,"Догрузить",194,215,74,19,false);btn(g,"Сырьё назад",271,215,78,19,false);
        btn(g,"Повтор",352,215,65,19,f.loop);btn(g,"Очистить",420,215,74,19,false);
        for(int i=0;i<13;i++){
            int u=194+i*21+(i>=9?19:0);rect(g,u,241,20,20,i>=9?0xff21423e:TILE);
            var st=f.stock.getStackInSlot(i);g.renderItem(st,u+2,243);g.renderItemDecorations(font,st,u+2,243);
        }
        label(g,"Вход • 9 ячеек",194,273,DIM);btn(g,"Забрать выпуск",381,267,113,21,false);
        ps.popPose();
    }
    @Override public boolean mouseScrolled(double x,double y,double dx,double dy){nav(dy<0?1:-1);return true;}
    public boolean mouseClicked(double x,double y,int button){
        cursor(x,y);if(button!=0)return false;
        if(in(470,4,24,18))onClose();
        else if(in(6,262,36,25))nav(-1);
        else if(in(151,262,36,25))nav(1);
        else if(in(6,31,181,225)&&page*9+(my-31)/25<list.size())selected=page*9+(my-31)/25;
        else if(in(193,164,152,20))batch=new int[]{1,4,8,16}[(mx-193)/38];
        else if(in(348,164,146,20))send(0);
        else if(in(194,215,74,19))send(5);
        else if(in(271,215,78,19))send(2);
        else if(in(352,215,65,19))send(4);
        else if(in(420,215,74,19))send(3);
        else if(in(381,267,113,21))send(1);
        return true;
    }
}
