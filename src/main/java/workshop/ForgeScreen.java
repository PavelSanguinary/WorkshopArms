package workshop;
import com.mojang.math.Axis;
import com.mojang.blaze3d.platform.Lighting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.*;
import net.neoforged.neoforge.network.PacketDistributor;
import static workshop.Workshop.*;
import static workshop.Blade.*;

final class ForgeScreen extends Studio {
    Blade prior,current,initial;
    ForgeScreen(BlockPos p){super(p);}
    @Override protected void init(){
        super.init();
        if(current!=null)return;
        prior=Blade.read(minecraft.player.getMainHandItem());
        current=initial=prior==null?Blade.decode(3):prior;
    }
    @Override public void render(GuiGraphics g,int x,int y,float partial){
        cursor(x,y);g.fill(0,0,width,height,0xad060b10);
        var ps=g.pose();ps.pushPose();ps.translate(ox,oy,0);ps.scale(scale,scale,1);
        rect(g,-1,-1,502,300,BORDER);rect(g,0,0,500,298,BG);
        rect(g,0,0,4,26,ACC);label(g,"WA  /  3.5",12,9,ACC);label(g,"БЛИЖНИЙ БОЙ",79,9,TXT);
        btn(g,"Огнестрел",214,4,116,18,false);btn(g,"Сброс",336,4,54,18,false);
        btn(g,help?"Назад":"Рецепты",394,4,72,18,false);btn(g,"×",470,4,24,18,false);
        if(help){guide(g);ps.popPose();return;}
        rect(g,6,27,331,135,0xff182329);
        for(int a=11;a<337;a+=15)rect(g,a,27,1,135,0xff202f37);
        for(int a=34;a<162;a+=15)rect(g,6,a,331,1,0xff202f37);
        label(g,current.title()+"  /  "+font.plainSubstrByWidth(current.label(),210),14,34,ACC);
        label(g,"Хват",12,148,ACC);
        for(int i=0;i<3;i++){
            int u=44+57*i;
            String name=i==0?"Авто":i==1?"Одна":"Две";
            if(current.allowed(i))btn(g,name,u,143,54,17,current.gripMode()==i);
            else middle(g,"—",u,148,54,DIM);
        }
        label(g,current.two()?"Двумя руками":"Одной рукой",225,148,TXT);
        g.flush();g.enableScissor(7,45,336,141);
        ps.pushPose();ps.translate(168,92,130);
        float z=(current.tail()>0?74:current.size()>1?95:122)*zoom;ps.scale(z,-z,z);
        ps.mulPose(Axis.XP.rotationDegrees(pitch));ps.mulPose(Axis.YP.rotationDegrees(yaw));
        ps.mulPose(Axis.ZP.rotationDegrees(8+current.link()*18));
        Lighting.setupFor3DItems();
        Client.blade(current,new ItemStack(MELEE.get()),ps,g.bufferSource(),LightTexture.FULL_BRIGHT,OverlayTexture.NO_OVERLAY);
        g.flush();ps.popPose();g.disableScissor();
        rect(g,341,27,153,135,TILE);
        label(g,"ХАРАКТЕРИСТИКИ",350,35,ACC);
        stat(g,52,"Урон",current.damage(),initial.damage(),11,false);
        label(g,"Ударов/с   "+current.speed()/10f,350,71,TXT);
        label(g,"Дистанция  "+(30+current.reach())/10f+" бл.",350,87,TXT);
        var style=current.style();
        label(g,"Цикл "+style.duration(false)/20f+" с",350,101,ACC);
        label(g,"ПКМ "+style.charge()/20f+" с",350,115,TXT);
        int cap=Wear.max(current);
        int wear=prior==null?0:Wear.convert(Wear.used(minecraft.player.getMainHandItem()),Wear.max(prior),cap);
        label(g,"Прочность "+Wear.display(wear,cap),350,147,wear>=cap?BAD:OK);
        int a=350;
        for(Item it:current.delta(prior)){g.renderItem(new ItemStack(it),a,129);a+=23;}
        for(int j=0;j<5;j++){
            int bx=6+98*j;
            rect(g,bx,166,95,29,j==selected?0xff413528:in(bx,166,95,29)?BORDER:TILE);
            label(g,GROUP[j],bx+6,170,j==selected?ACC:DIM);
            label(g,j==3?font.plainSubstrByWidth(current.label(),80):NAMES[j][current.value(j)],bx+6,182,TXT);
        }
        int cols=columns(),w=492/cols;
        for(int i=0;i<NAMES[selected].length;i++)btn(g,NAMES[selected][i],6+(i%cols)*w,199+(i/cols)*24,w-4,21,i==current.value(selected)&&(selected!=3||current.donor()==null));
        if(NAMES[selected].length<=3)label(g,"Палка + цепь = нунчаки     •     Палица + цепь = кистень",11,231,DIM);
        if(selected==3){
            var donor=minecraft.player.getOffhandItem();
            btn(g,"Свой",6+4*w,199,w-4,21,current.donor()!=null);
            if(suitable(donor))g.renderItem(donor,6+4*w+36,225);
            else middle(g,"Вторая рука",6+4*w,230,w-4,DIM);
        }
        Item need=current.missing(minecraft.player,prior);
        boolean same=current.equals(prior);
        label(g,need!=null?"Нужно • "+need.getDescription().getString():same?"Измени деталь или хват":"Все детали в наличии",10,258,need==null?OK:BAD);
        label(g,selected==3?"Свой • 1 обычный предмет во второй руке (F)":"ЛКМ — лёгкий   •   Зажми и отпусти ПКМ — тяжёлый",10,275,DIM);
        if(in(44,143,54,17)||in(101,143,54,17)||in(158,143,54,17)){
            rect(g,6,269,330,21,BG);
            label(g,!current.allowed(1)?"Слишком тяжёлое или длинное для одной руки":
                !current.allowed(2)?"Недостаточно места для второй руки":"Смена хвата не расходует детали",10,275,ACC);
        }
        if(same&&prior!=null&&wear>0){
            rect(g,6,253,487,39,BG);
            label(g,font.plainSubstrByWidth("Ремонт • 1 × "+prior.label()+"  (+25%)",315),10,258,ACC);
            label(g,"Для переделки выбери другую деталь",10,275,DIM);
            btn(g,"РЕМОНТ",342,257,152,33,true);
        }else btn(g,prior==null?"СОБРАТЬ":"ПРИМЕНИТЬ",342,257,152,33,need==null&&!same);
        ps.popPose();
    }
    int columns(){return selected==1?6:NAMES[selected].length>=8?5:3;}
    void guide(GuiGraphics g){
        String[] lines={"Сделай рукоять и основу на обычном верстаке. Рецепты без формы.",
        "Рукоять с обмоткой — палка и нить. Кожаная — палка и кроличья шкурка.",
        "Древко — две палки и нить. Железо в списке ниже означает самородки.",
        "Меч — кремень и 2 железа. Катана — кремень, железо и нить.",
        "Топор — кремень, железо и палка. Палица — булыжник и 2 железа.",
        "Кинжал — кремень и железо. Вторая палка — палка и железо.",
        "В станке выбери соединение. Для цепного оружия нужны 1 или 2 обычные цепи.",
        "Материал расходуется по одной штуке. Дуб — доски, камень — булыжник.",
        "Металлы — слитки. Также подходят осколок аметиста, алмаз и обсидиан.",
        "Свой материал • возьми обычный складываемый предмет во вторую руку (F).",
        "Нажми «Материал», затем «Свой». Станок использует 1 предмет."};
        for(int i=0;i<lines.length;i++)label(g,lines[i],12,39+i*23,i==0||i==6?ACC:TXT);
    }
    @Override public boolean mouseClicked(double x,double y,int button){
        cursor(x,y);
        if(button==1){pitch=10;yaw=-13;zoom=1;return true;}
        if(button!=0)return false;
        if(in(470,4,24,18)){onClose();return true;}
        if(in(214,4,116,18)){minecraft.setScreen(new Studio(pos));return true;}
        if(in(394,4,72,18)){help=!help;return true;}
        if(help)return true;
        if(in(342,257,152,33)&&current.equals(prior)&&Wear.used(minecraft.player.getMainHandItem())>0){
            PacketDistributor.sendToServer(new Order(8,pos,0,prior.snapshot()));onClose();return true;
        }
        if(in(336,4,54,18)){current=initial;pitch=10;yaw=-13;zoom=1;return true;}
        for(int i=0;i<3;i++)if(in(44+57*i,143,54,17)){
            if(current.allowed(i))current=current.grip(i);return true;
        }
        if(in(6,27,331,135)){drag=true;return true;}
        for(int j=0;j<5;j++)if(in(6+j*98,166,95,29)){selected=j;return true;}
        int cols=columns(),w=492/cols;
        if(selected==3&&in(6+4*w,199,w-4,45)){
            var material=minecraft.player.getOffhandItem();
            if(suitable(material))current=current.custom(material.getItem());
            return true;
        }
        for(int i=0;i<NAMES[selected].length;i++)if(in(6+i%cols*w,199+i/cols*24,w-4,21)){current=current.with(selected,i);return true;}
        if(in(342,257,152,33)&&!current.equals(prior)&&current.missing(minecraft.player,prior)==null){
            PacketDistributor.sendToServer(new Order(3,pos,current.request(prior),prior==null?-1:prior.snapshot(),current.gripMode()));onClose();
        }
        return true;
    }
}
