package workshop;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import java.util.*;
import static workshop.Studio.*;
import static workshop.Trauma.*;
import static workshop.Prognosis.*;

final class HealthScreen extends Screen {
    int selected,mx,my;
    boolean effects,editing,adjusting;
    int woundType,severity=50;
    boolean creative(){return minecraft.player!=null&&minecraft.player.isCreative();}
    int tabs(){return creative()?3:2;}
    int tabWidth(){return creative()?82:124;}
    float scale,x0,y0;
    static final int[][] POS={{58,52,40,40},{58,94,40,60},{100,94,19,60},{37,94,19,60},{79,156,19,44},{58,156,19,44},{79,202,19,16},{58,202,19,16}};
    HealthScreen(){super(Component.literal("Здоровье"));}
    protected void init(){
        scale=Math.min(width/574f,height/350f);
        x0=(width-564*scale)/2;y0=(height-340*scale)/2;
        for(int i=0;i<8;i++)if(damage(HealthNet.body,i)>damage(HealthNet.body,selected))selected=i;
    }
    public boolean isPauseScreen(){return false;}
    boolean inside(int x,int y,int w,int h){return mx>=x&&mx<x+w&&my>=y&&my<y+h;}
    void print(GuiGraphics g,String s,int x,int y,int c){g.drawString(font,s,x,y,c,false);}
    void fit(GuiGraphics g,String s,int x,int y,int w,int c){
        float f=Math.min(1,w/(float)Math.max(1,font.width(s)));
        var ps=g.pose();ps.pushPose();ps.translate(x,y,0);ps.scale(f,f,1);print(g,s,0,0,c);ps.popPose();
    }
    void cursor(double x,double y){mx=(int)((x-x0)/scale);my=(int)((y-y0)/scale);}
    int color(int n){return 0xff000000|Math.min(245,74+n*3)<<16|Math.max(63,211-n*2)<<8|Math.max(64,158-n);}
    int count(int id){return minecraft.player.getInventory().countItem(Workshop.part(meds[id]));}
    boolean medic(){return MedicalGear.full(minecraft.player)==10;}
    static String causeName(int[] d,int z){
        int a=z*10,k=0;
        for(int i=1;i<7;i++)if(d[a+i]>d[a+k])k=i;
        return zones[z]+" • "+wounds[d[a+4]>0?4:k];
    }
    static String state(int[] d,int z){
        int a=z*10;
        if(d[a+4]>0)return d[a+BLEED]>0?"Перелом + кровь":"Перелом";
        if(d[a+BLEED]>0)return "Кровотечение";
        return grade(damage(d,z));
    }
    public void render(GuiGraphics g,int x,int y,float dt){
        cursor(x,y);g.fill(0,0,width,height,0xb0091014);
        var ps=g.pose();ps.pushPose();ps.translate(x0,y0,0);ps.scale(scale,scale,1);
        int[] d=HealthNet.body;var p=minecraft.player;
        g.fill(0,0,564,340,BG);g.fill(0,0,4,27,OK);g.fill(8,32,149,332,TILE);
        print(g,"WA   /   ЗДОРОВЬЕ",13,10,TXT);
        print(g,"HP  "+number(p.getHealth())+" / "+number(p.getMaxHealth()),157,10,OK);
        if(!creative()){editing=false;adjusting=false;}
        for(int i=0;i<tabs();i++){
            int u=287+i*tabWidth();boolean active=editing?i==2:effects?i==1:i==0;
            g.fill(u,4,u+tabWidth()-3,25,active?BORDER:TILE);
            fit(g,i==0?"Раны и лечение":i==1?"Штрафы и сроки":"Редактор",u+5,10,tabWidth()-12,active?ACC:TXT);
        }
        print(g,"×",548,10,TXT);
        print(g,"СОСТОЯНИЕ",17,38,DIM);
        InventoryScreen.renderEntityInInventoryFollowsMouse(g,8,49,148,220,88,.06f,78,120,p);
        g.flush();ps.pushPose();ps.translate(0,0,400);
        int bleeding=0,broken=0;
        for(int z=0;z<8;z++){
            int[] a=POS[z];int u=a[0],v=a[1],w=a[2],h=a[3],n=damage(d,z),c=color(n);
            int top=32+38*z;
            boolean on=inside(u,v,w,h)||inside(154,top,128,34);
            g.fill(u,v,u+w,v+h,(c&0xffffff)|(on?0xa0000000:0x64000000));
            if(z==selected||on)g.renderOutline(u,v,w,h,z==selected?ACC:TXT);
            g.fill(154,top,282,top+34,z==selected?0xff44392b:on?BORDER:TILE);
            fit(g,zones[z],160,top+4,83,z==selected?ACC:TXT);
            String hp=(100-n)+"%";print(g,hp,276-font.width(hp),top+4,c);
            boolean fracture=d[z*10+4]>0,blood=d[z*10+BLEED]>0;
            if(fracture)broken++;if(blood)bleeding++;
            print(g,state(d,z),160,top+16,blood?BAD:fracture?ACC:n==0?DIM:c);
            g.fill(160,top+28,276,top+30,BORDER);g.fill(160,top+28,160+(100-n)*116/100,top+30,c);
            if(blood)print(g,"!",u+2,v+3,BAD);
            if(fracture)print(g,"П",u+w-8,v+3,ACC);
        }
        print(g,"!  Кровотечения  "+bleeding,15,230,bleeding>0?BAD:DIM);
        print(g,"П  Переломы  "+broken,15,245,broken>0?ACC:DIM);
        if(d[PAIN]>0)print(g,"Боль снята "+time(d[PAIN]),15,262,OK);
        if(d[NAUSEA]>0)print(g,"Тошнота "+time(d[NAUSEA]),15,277,BAD);
        int penalty=worst(d,selected,selected+1);
        String impact=selected==0?(d[NAUSEA]>0?"Тошнота":"Нет дезориентации"):
            penalty==0?"Нет штрафа зоны":selected==1?"Истощение +"+number(penalty*.008)+"/с":
            selected<4?"Атака −"+number(penalty*.5)+"%":"Ходьба −"+number(penalty*.5)+"%";
        fit(g,impact,15,298,127,penalty>0?ACC:TXT);print(g,"H • закрыть",15,315,DIM);
        if(editing&&creative())editor(g,d);else if(effects)penalties(g,d);else treatment(g,d);
        ps.popPose();ps.popPose();
    }
    void editor(GuiGraphics g,int[] d){
        g.fill(287,32,556,332,TILE);
        print(g,"РЕДАКТОР • ТВОРЧЕСКИЙ РЕЖИМ",294,39,ACC);
        fit(g,"Зона: "+zones[selected]+"  •  "+(100-damage(d,selected))+"%",294,55,253,OK);
        print(g,"Тип ранения",294,73,DIM);
        for(int i=0;i<=BLEED;i++){
            int u=294+i%2*131,v=86+i/2*18;
            button(g,u,v,126,16,i==BLEED?"Кровотечение":wounds[i],i==woundType?OK:TXT,i==woundType);
        }
        String label=woundType==BLEED?"Длительность крови: "+severity+" с":"Тяжесть: "+severity+" / 100";
        print(g,label,294,164,ACC);
        g.fill(295,179,548,184,BORDER);
        int knob=295+(severity-1)*252/99;
        g.fill(295,179,knob+1,184,OK);g.fill(knob-2,175,knob+3,188,ACC);
        button(g,294,196,254,23,"Нанести повреждение",BAD,false);
        button(g,294,224,254,23,"Лечить выбранную зону",OK,false);
        button(g,294,252,254,23,"Полное лечение (включая HP)",OK,false);
        button(g,294,280,254,23,"Случайные повреждения (3 зоны)",ACC,false);
        fit(g,woundType==BLEED?"Кровотечение создаёт порез, если зона здорова":"Выбранная рана получит заданную тяжесть",294,308,252,DIM);
        fit(g,"Зональные правки не меняют общие HP",294,319,252,DIM);
    }
    void button(GuiGraphics g,int x,int y,int w,int h,String label,int color,boolean active){
        g.fill(x,y,x+w,y+h,active?0xff1c3837:inside(x,y,w,h)?BORDER:BG);
        if(active)g.renderOutline(x,y,w,h,color);
        fit(g,label,x+5,y+(h-8)/2,w-10,color);
    }
    void adjustSeverity(){
        severity=Math.clamp(1+Math.round((mx-295)*99f/252),1,100);
    }
    void editAction(int action){
        PacketDistributor.sendToServer(new HealthNet.Edit(action,selected,woundType,severity));
    }
    void treatment(GuiGraphics g,int[] d){
        int a=selected*10,n=damage(d,selected);boolean med=medic();int[] cfg=HealthNet.display;
        int eta=eta(d,selected,cfg,med);
        g.fill(287,32,556,151,TILE);
        fit(g,zones[selected]+"  "+(100-n)+"%   /   "+grade(n),294,38,255,ACC);
        int row=0;
        for(int i=0;i<7;i++)if(d[a+i]>0){
            int q=d[a+i];fit(g,wounds[i]+"  "+q+" • "+(q<35?"лёгк.":q<70?"тяж.":"крит."),294+row%2*130,52+row/2*11,127,i==4?BAD:TXT);row++;
        }
        if(n==0)print(g,"Повреждений нет",294,55,OK);
        String timers=(d[a+BLEED]>0?"Кровь "+time(d[a+BLEED])+"  ":"")+(d[a+BRACE]>0?"Шина "+time(d[a+BRACE])+"  ":"")+(d[a+REGEN]>0?"Реген. "+time(d[a+REGEN]):"");
        fit(g,timers,294,97,255,d[a+BLEED]>0?BAD:OK);
        var gear=minecraft.player.getItemBySlot(Health.slot(selected));
        String label=gear.getItem() instanceof MedicalGear m&&fits(selected,m.set)?gear.getHoverName().getString():"Нет зональной брони";
        boolean frozen=minecraft.player.isCreative()||minecraft.player.isSpectator();
        fit(g,n==0?label:frozen?"Таймеры на паузе в этом режиме":rate(d,selected,cfg,med),294,110,256,DIM);
        int next=next(d,selected,cfg,med);
        fit(g,n==0?"Лечение не требуется":frozen?"Перейди в выживание":eta<0?"Нужен препарат для заживления":"До 100% ≈ "+time(eta)+"  •  Шаг "+time(next),294,124,255,eta<0?BAD:OK);
        g.fill(294,139,550,143,BORDER);g.fill(294,139,294+256*(100-n)/100,143,color(n));
        print(g,"ЛЕЧЕНИЕ",291,157,ACC);
        fit(g,d[COOLDOWN]>0?"Повтор через "+time(d[COOLDOWN]):"Бирюзовый • подходит",371,157,179,DIM);
        int hover=-1;
        for(int i=0;i<14;i++){
            int u=287+i%2*136,v=170+i/2*21,k=count(i);
            boolean on=inside(u,v,133,20),ok=k>0||minecraft.player.getAbilities().instabuild,can=can(d,selected,i);
            g.fill(u,v,u+133,v+19,on?BORDER:can?0xff1c3837:TILE);
            if(can)g.fill(u,v,u+2,v+19,OK);
            g.renderItem(new ItemStack(Workshop.part(meds[i])),u+3,v+1);
            fit(g,names[i],u+21,v+6,87,can?TXT:DIM);
            String amount=k>99?"99+":""+k;print(g,amount,u+128-font.width(amount),v+6,ok?OK:DIM);
            if(on)hover=i;
        }
        fit(g,d[a+BLEED]>0?"Сначала бинт или гемостатик":"ЛКМ по препарату • применить",292,321,255,d[a+BLEED]>0?BAD:DIM);
        if(hover>=0)preview(g,d,hover,med);
    }
    void preview(GuiGraphics g,int[] d,int id,boolean med){
        int[] cfg=HealthNet.display,after=d.clone();int a=selected*10;
        boolean valid=can(d,selected,id),stock=count(id)>0||minecraft.player.getAbilities().instabuild;
        float factor=med?1+cfg[127]*.01f:1;
        if(valid)apply(after,selected,id,factor,cfg);
        int gain=damage(d,selected)-damage(after,selected);
        int cd=Math.round(cfg[87]/(med?1+cfg[120]*.01f:1));
        var lines=new ArrayList<String>();
        lines.add(names[id]+"  /  "+zones[selected]);
        lines.add(uses[id]);
        lines.add(!valid?"Не подходит для этой зоны":!stock?"Подходит • нет в рюкзаке":d[COOLDOWN]>0?"Подходит • подожди "+time(d[COOLDOWN]):"Подходит • нажми для лечения");
        lines.add("Сразу  •  повтор через "+time(cd));
        int power=Math.round(cfg[54+id]*factor);
        if(id==12)lines.add("Регенерация +"+cfg[66]+" на рану за секунду");
        else if(power>0)lines.add("До "+power+" ед. на подходящую рану");
        lines.add("Зона +"+gain+" п.п.  •  HP до +"+number(gain*.045));
        if(valid){
            if(d[a+BLEED]>after[a+BLEED])lines.add(after[a+BLEED]==0?"Остановит кровотечение":"Кровь ещё "+time(after[a+BLEED]));
            if(after[a+BRACE]>0&&(id==2||id==6))lines.add("Фиксация на "+time(after[a+BRACE]));
            if(id==8)lines.add("Ослабит штрафы на "+time(after[PAIN]));
            if(id==12)lines.add("Действует "+time(after[a+REGEN]));
            if(d[NAUSEA]>after[NAUSEA])lines.add("Снимет тошноту");
            int lo=selected<2?selected:selected<4?2:4,hi=lo<2?lo+1:lo==2?4:8;
            int pre=worst(d,lo,hi),post=worst(after,lo,hi);
            if(pre>post){
                if(lo==4&&pre>=30&&post<30)lines.add("Снимет запрет бега");
                if(lo!=0)lines.add((post==0?"Снимет":"Уменьшит")+(lo==4?" штрафы движения":lo==2?" штрафы рук":" расход сил"));
            }
            if(damage(after,selected)>0)lines.add(rate(after,selected,cfg,med));
            int eta=eta(after,selected,cfg,med);
            lines.add(eta==0?"Полное восстановление сразу":eta<0?"Нужен ещё один препарат":"До 100% ≈ "+time(eta));
        }else lines.add("Без применения и расхода");
        int y=327-lines.size()*14;
        g.fill(8,y-9,282,333,0xff101a21);g.renderOutline(8,y-9,282,333,BORDER);
        for(int j=0;j<lines.size();j++)fit(g,lines.get(j),16,y+j*14,256,j==0?ACC:j==2?valid?OK:BAD:TXT);
    }
    record Row(String text,int color){}
    final List<Row> rows=new ArrayList<>();
    int[] cached;boolean wasMedic;
    void row(String text,int c){rows.add(new Row(text,c));}
    void penalties(GuiGraphics g,int[] d){
        boolean med=medic();int[] cfg=HealthNet.display;
        if(cached!=d||wasMedic!=med){
            cached=d;wasMedic=med;rows.clear();
            if(d[NAUSEA]>0){
                row(causeName(d,0)+" • тошнота "+time(d[NAUSEA]),BAD);
                row("Сила "+d[STRENGTH]+"% • обезболивающее / меднабор",TXT);
            }
            for(int lo:new int[]{2,4,1}){
                int hi=lo==2?4:lo==4?8:2,n=worst(d,lo,hi);
                if(n==0)continue;
                int z=cause(d,lo,hi);
                row(causeName(d,z)+"  •  ≈ "+time(duration(d,lo,hi,1,cfg,med)),ACC);
                if(lo==2){
                    row("Атака −"+number(n*.5)+"%  •  Время зарядки +"+number(n*.6)+"%",TXT);
                    row("Разброс +"+number(n*.42)+" ед.  •  Цикл удара +"+number(n*.6)+"%",TXT);
                }else if(lo==4){
                    row("Скорость −"+number(n*.5)+"%  •  Сила прыжка −"+number(n*.7)+"%",TXT);
                    if(n>=30)row("Бег запрещён ≈ "+time(duration(d,lo,hi,30,cfg,med)),BAD);
                }else row("Бег • истощение +"+number(n*.008)+" ед./с",TXT);
                row("До 18 ед. травмы • "+(d[z*10+4]>0?"шина или меднабор":"лечение раны"),DIM);
            }
            int bleed=0;
            for(int z=0;z<8;z++)bleed=Math.max(bleed,d[z*10+BLEED]);
            if(bleed>0){
                row("Кровопотеря • до 1 HP за 5 с, ещё "+time(bleed),BAD);
                row("Бинт / гемостатик на каждую зону",TXT);
                String line="";
                for(int z=0;z<8;z++)if(d[z*10+BLEED]>0){
                    String s=zones[z]+" "+d[z*10+BLEED]+" с  ";
                    if(font.width(line+s)>255){row(line,DIM);line="";}line+=s;
                }
                row(line,DIM);
            }
            if(rows.isEmpty())row("Активных штрафов нет",OK);
        }
        g.fill(287,32,556,332,TILE);
        print(g,"ПОСЛЕДСТВИЯ РАНЕНИЙ",296,41,ACC);
        int step=Math.min(15,238/rows.size());
        int y=60;for(Row r:rows){fit(g,r.text,296,y,251,r.color);y+=step;}
        fit(g,minecraft.player.isCreative()||minecraft.player.isSpectator()?"Пауза • значения для выживания":"Штрафы ран без веса и бонусов брони",296,303,252,DIM);
        fit(g,"Сроки без новых ран • ЛКМ по зоне для лечения",296,317,251,DIM);
    }
    public boolean mouseClicked(double x,double y,int button){
        if(button!=0)return false;cursor(x,y);
        if(inside(538,0,26,27)){onClose();return true;}
        if(inside(287,4,245,22)){
            int tab=(mx-287)/tabWidth();
            effects=tab==1;editing=creative()&&tab==2;return true;
        }
        for(int z=0;z<8;z++){
            int[] a=POS[z];if(inside(a[0],a[1],a[2],a[3])||inside(154,32+z*38,128,34)){selected=z;effects=false;return true;}
        }
        if(editing&&creative()){
            for(int i=0;i<=BLEED;i++)if(inside(294+i%2*131,86+i/2*18,126,16)){woundType=i;return true;}
            if(inside(294,175,255,14)){adjusting=true;adjustSeverity();return true;}
            for(int i=0;i<4;i++)if(inside(294,196+i*28,254,23)){editAction(i);return true;}
            return false;
        }
        if(effects)return true;
        var d=HealthNet.body;
        for(int i=0;i<14;i++)if(inside(287+i%2*136,170+i/2*21,133,20)){
            if(can(d,selected,i)&&d[COOLDOWN]==0&&(count(i)>0||minecraft.player.getAbilities().instabuild))
                PacketDistributor.sendToServer(new HealthNet.Use(selected,i));
            return true;
        }
        return false;
    }
    public boolean mouseDragged(double x,double y,int button,double dx,double dy){
        if(button==0&&adjusting&&editing&&creative()){cursor(x,y);adjustSeverity();return true;}
        return super.mouseDragged(x,y,button,dx,dy);
    }
    public boolean mouseReleased(double x,double y,int button){
        if(button==0&&adjusting){adjusting=false;return true;}
        return super.mouseReleased(x,y,button);
    }
    public boolean keyPressed(int key,int scan,int mods){
        if(Client.HEALTH.matches(key,scan)){onClose();return true;}
        return super.keyPressed(key,scan,mods);
    }
}
