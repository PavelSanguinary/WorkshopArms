package workshop;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.math.Axis;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import static workshop.Workshop.*;
import static workshop.Kit.*;

class Studio extends Screen {
    static final int BG=0xff10171c, TILE=0xff1c282f, BORDER=0xff34454e, TXT=0xffeff4ef,
        DIM=0xffa1b4bc, ACC=0xfff5bc58, OK=0xff70debd, BAD=0xffff8874;
    final BlockPos pos;
    Kit old,k,start;
    boolean help,drag,patterns;
    int node;
    int selected,mx,my;
    float scale,ox,oy,yaw=-13,pitch=10,zoom=1;
    Studio(BlockPos p){
        super(Component.literal("Мастерская"));
        pos=p;help=p==null;
    }
    @Override protected void init(){
        scale=Math.min(width/508f,height/306f);
        ox=(width-500*scale)/2;oy=(height-298*scale)/2;
        if(k!=null)return;
        var hand=minecraft.player.getMainHandItem();
        old=hand.getItem() instanceof Gun?Kit.from(hand):null;
        k=old==null?Kit.decode(0):old;
        if(old==null&&!minecraft.player.getAbilities().instabuild){
            for(int i=0;i<3;i++)for(int j=0;j<N[i];j++)
                if(k.with(i,j).cap()>0&&have(k.with(i,j).key(i))){k=k.with(i,j);break;}
        }
        start=k;
    }
    boolean have(String id){
        return id.isEmpty()||minecraft.player.getAbilities().instabuild||minecraft.player.getInventory().countItem(part(id))>0;
    }
    boolean available(Kit kit,int i){return have(kit.key(i))||(old!=null&&kit.key(i).equals(old.key(i)));}
    boolean in(int x,int y,int w,int h){return mx>=x&&my>=y&&mx<x+w&&my<y+h;}
    void rect(GuiGraphics g,int x,int y,int w,int h,int c){if(w>0&&h>0)g.fill(x,y,x+w,y+h,c);}
    void label(GuiGraphics g,String text,int x,int y,int color){g.drawString(font,text,x,y,color,false);}
    void middle(GuiGraphics g,String t,int x,int y,int w,int color){label(g,t,x+(w-font.width(t))/2,y,color);}
    void btn(GuiGraphics g,String t,int x,int y,int w,int h,boolean active){
        rect(g,x,y,w,h,active?ACC:in(x,y,w,h)?BORDER:TILE);
        middle(g,t,x,y+(h-8)/2,w,active?BG:TXT);
    }
    void cursor(double x,double y){mx=(int)Math.floor((x-ox)/scale);my=(int)Math.floor((y-oy)/scale);}
    @Override public boolean isPauseScreen(){return false;}
    @Override public void render(GuiGraphics g,int x,int y,float partial){
        cursor(x,y);
        g.fill(0,0,width,height,0xad060b10);
        var ps=g.pose();ps.pushPose();ps.translate(ox,oy,0);ps.scale(scale,scale,1);
        rect(g,-1,-1,502,300,BORDER);rect(g,0,0,500,298,BG);
        rect(g,0,0,4,26,ACC);
        label(g,"WA  /  4.0",12,9,ACC);
        if(help)label(g,"СПРАВОЧНИК",79,9,TXT);
        else {
            btn(g,patterns?"Назад":"Образцы",79,4,63,18,patterns);
            btn(g,k.tech()?"Обычное":"Техно",145,4,60,18,k.tech());
        }
        if(!help)btn(g,"Ближний бой",214,4,116,18,false);
        if(!help)btn(g,"Сброс",336,4,54,18,false);
        if(pos!=null)btn(g,help?"Назад":"Рецепты",394,4,72,18,false);
        btn(g,"×",470,4,24,18,false);
        if(help)manual(g);else if(patterns){
            label(g,"Выбери основу. Любую деталь можно заменить до сборки.",16,35,TXT);
            for(int i=0;i<Patterns.KITS.length;i++){
                int bx=12+240*(i%2),by=54+31*(i/2);
                var sample=Patterns.KITS[i];
                btn(g,Patterns.NAMES[i]+"  /  "+CAL[sample.b()],bx,by,232,26,sample.equals(k));
            }
            label(g,"Выбор меняет предпросмотр. Расход деталей — только при сборке.",16,278,ACC);
        }else main(g);
        ps.popPose();
    }
    // Hotspots are attached to the side view. Hide them when inspecting the other faces.
    int pointX(int j){
        return switch(j){
            case 0 -> 221+k.b()*19;
            case 1 -> 172;
            case 2 -> 71;
            case 3 -> 145;
            case 4 -> 247+k.b()*20+k.tip()*7;
            case 5 -> 198;
            case 6 -> 193;
            default -> 128;
        };
    }
    int pointY(int j){return switch(j){case 1,5,7->135;case 3->44;default->60;};}
    boolean showPoints(){return !drag&&Math.abs(yaw+13)<1&&Math.abs(pitch-10)<1&&Math.abs(zoom-1)<.01;}
    int pointed(){
        if(showPoints())for(int i=0;i<8;i++)if(in(pointX(i)-7,pointY(i)-7,15,15))return i;
        return -1;
    }
    void points(GuiGraphics g){
        if(!showPoints())return;
        int hover=pointed();
        g.pose().pushPose();g.pose().translate(0,0,280);
        for(int i=0;i<8;i++){
            int x=pointX(i),y=pointY(i);
            boolean active=selected==i||hover==i;
            int c=active?ACC:!available(k,i)?BAD:0xff80939b;
            int length=switch(i){case 1->6;case 3->4;case 5->14;case 7->21;default->14;};
            rect(g,x,y<90?y+6:y-length-6,1,length,c);
            rect(g,x-6,y-6,13,13,c);
            if(!active)rect(g,x-5,y-5,11,11,BG);
            middle(g,Integer.toString(i+1),x-6,y-4,13,active?BG:TXT);
        }
        if(hover>=0)label(g,GROUP[hover]+" / "+LABEL[hover][k.val(hover)],186,34,ACC);
        g.pose().popPose();
    }
    void main(GuiGraphics g){
        rect(g,6,27,331,135,0xff182329);
        for(int x=11;x<337;x+=15)rect(g,x,27,1,135,0xff202f37);
        for(int y=34;y<162;y+=15)rect(g,6,y,331,1,0xff202f37);
        label(g,k.tech()?Arsenal.names[k.body()-8]:NAME[k.b()]+"  /  "+CAL[k.b()],14,34,TXT);
        if(k.body()!=7||k.length()!=2)label(g,k.tech()?"Вращай мышью • Колесо — масштаб":showPoints()?"Номер — деталь  •  Вращай мышью  •  Колесо — масштаб":"ПКМ по модели — вернуть вид сбоку",14,147,DIM);
        g.flush();
        g.enableScissor(7,28,336,161);
        var ps=g.pose();ps.pushPose();
        ps.translate(167,97,125);
        float z=112*zoom;
        ps.scale(z,-z,z);
        ps.mulPose(Axis.XP.rotationDegrees(pitch));
        ps.mulPose(Axis.YP.rotationDegrees(yaw));
        Lighting.setupFor3DItems();
        Client.draw(k,new ItemStack(gun(k.b(),k.m(),k.s())),ps,g.bufferSource(),LightTexture.FULL_BRIGHT,OverlayTexture.NO_OVERLAY);
        g.flush();ps.popPose();g.disableScissor();if(k.tech()){technology(g);return;}points(g);
        rect(g,341,27,153,135,TILE);
        label(g,"ХАРАКТЕРИСТИКИ",350,34,ACC);
        var ref=old==null?start:old;
        if(k.body()==7&&k.length()==2)btn(g,k.m()==0?"Снайпер • сменить":"Пулемёт • сменить",205,139,123,19,true);
        if(selected==1){
            Kit preview=k;
            for(int j=0;j<6;j++)if(in(6+j*82,220,78,30))preview=k.with(1,j);
            Kit base=old==null?start:old;
            if(preview!=k)base=k;
            if(preview.cap()==0)label(g,"Несовместимо",350,55,BAD);
            else{
                var a=Rig.gun(preview);var b=Rig.gun(base);
                stat(g,49,"Патроны",preview.cap(),base.cap(),200,false);
                stat(g,65,"Маг. г",Math.round(preview.weight()*1000),Math.round(base.weight()*1000),2500,true);
                stat(g,81,"Вес г",Math.round(a.mass()*1000),Math.round(b.mass()*1000),8000,true);
                stat(g,97,"Смена мс",preview.reload()*50,base.reload()*50,6500,true);
                stat(g,113,"Прицел мс",Math.round(50/a.aimRate()),Math.round(50/b.aimRate()),350,true);
                stat(g,129,"Инерция %",Math.round(a.load()*100),Math.round(b.load()*100),100,true);
                label(g,"Подходит • "+preview.reload()/20f+" с",350,147,OK);
            }
        }else{
        stat(g,49,k.body()==6?"Дробь ×6":"Урон",k.damage(),ref.damage(),12,false);
        stat(g,65,"Дальность",k.range(),ref.range(),275,false);
        stat(g,81,"Выстр./мин",1200/k.delay(),1200/ref.delay(),300,false);
        stat(g,97,"Точность",k.accuracy(),ref.accuracy(),100,false);
        stat(g,113,"Отдача",k.kick(),ref.kick(),8,true);
        stat(g,129,"Ёмкость",k.cap(),ref.cap(),200,false);
        label(g,"Зарядка  "+k.reload()/20f+" с",350,147,TXT);
        }
        for(int i=0;i<N.length;i++){
            int x=6+(i%6)*82,y=166+(i/6)*26;
            boolean active=selected==i,ok=available(k,i);
            rect(g,x,y,79,24,active?0xff3a342a:in(x,y,79,24)?BORDER:TILE);
            rect(g,x,y,2,24,!ok?BAD:active?ACC:BORDER);
            label(g,(i+1)+"  "+GROUP[i],x+6,y+3,active?ACC:DIM);
            label(g,font.plainSubstrByWidth(LABEL[i][k.val(i)],56),x+6,y+13,TXT);
            if(!ok)label(g,"!",x+70,y+3,BAD);
            else if(!k.key(i).isEmpty())g.renderItem(new ItemStack(part(k.key(i))),x+62,y+6);
        }
        int w=492/N[selected];
        for(int j=0;j<N[selected];j++){
            int x=6+j*w; Kit option=k.with(selected,j);
            boolean ok=available(option,selected),on=j==k.val(selected);
            rect(g,x,220,w-4,30,in(x,220,w-4,30)?BORDER:TILE);
            if(on)rect(g,x,248,w-4,2,ACC);
            String t=LABEL[selected][j];
            if(selected==0)t+=" · "+CAL[j];
            if(selected==1)t+=option.cap()==0?" —":" "+option.cap();
            middle(g,t,x,225,w-4,on?ACC:TXT);
            middle(g,option.cap()==0?"Не подходит":!ok?"Нет детали":HINT[selected][j],x,237,w-4,ok&&option.cap()>0?DIM:BAD);
        }
        String missing="";
        for(int i=0;i<N.length;i++)if(!available(k,i)){missing=GROUP[i]+" / "+LABEL[i][k.val(i)];break;}
        boolean same=k.equals(old);
        label(g,!missing.isEmpty()?"Нужно • "+missing:same?"Выбери деталь для замены":"Все детали в наличии",10,260,missing.isEmpty()?OK:BAD);
        label(g,old==null?"ЛКМ огонь • ПКМ прицел • R зарядка • O оптика • G модуль":"Снятые детали и патроны вернутся в инвентарь",10,276,DIM);
        btn(g,old==null?"СОБРАТЬ":"ПРИМЕНИТЬ",342,257,152,33,missing.isEmpty()&&!same);
    }
    void technology(GuiGraphics g){
        rect(g,341,27,153,135,TILE);
        label(g,"ТЕХНОЛОГИИ",350,34,ACC);
        label(g,"Урон   "+(k.rifle()==Tech.Rifle.EMP?"ЭМИ":k.damage()+(k.rifle()==Tech.Rifle.SCATTER?" × 6":" HP")),350,53,TXT);
        label(g,"Дальность   "+k.range()+" бл.",350,70,TXT);
        label(g,"Заряд   "+k.cap(),350,87,TXT);
        label(g,"Интервал   "+k.delay()/20f+" с",350,104,TXT);
        label(g,"Перезарядка   "+k.reload()/20f+" с",350,121,TXT);
        label(g,"Отдача   "+k.techKick(),350,138,TXT);
        for(int i=0;i<7;i++)btn(g,Arsenal.names[i],6+70*i,166,68,22,k.body()==8+i);
        if(!k.laser()&&node==6)node=0;
        int step=k.laser()?70:82;
        for(int i=0;i<(k.laser()?7:6);i++){
            int x=6+step*i;
            btn(g,Arsenal.groups[i],x,192,step-2,26,node==i);
            if(!available(k,Arsenal.fields[i]))rect(g,x,215,step-2,2,BAD);
        }
        int field=Arsenal.fields[node];
        for(int i=0;i<Arsenal.options[node].length;i++)
            btn(g,Arsenal.options[node][i],6+122*i,222,119,25,k.val(field)==i);
        if(node==6)label(g,"Урон +100%   •   Отдача +250%",260,230,ACC);
        String miss=k.changes(old).stream().filter(key->!have(key)).findFirst().orElse("");
        label(g,miss.isEmpty()?"ЛКМ • выстрел   ПКМ • прицел   R • зарядка":"Нужно • "+part(miss).getDescription().getString(),10,263,miss.isEmpty()?OK:BAD);
        label(g,"Снятые детали возвращаются в выживании",10,279,DIM);
        btn(g,old==null?"СОБРАТЬ":"ПРИМЕНИТЬ",342,257,152,33,miss.isEmpty()&&!k.equals(old));
    }
    void stat(GuiGraphics g,int y,String title,int val,int prev,int max,boolean inverse){
        int color=val==prev?TXT:(val>prev)!=inverse?OK:BAD;
        label(g,title,350,y,DIM);
        String value=""+val+(val==prev?"":" ("+(val>prev?"+":"")+(val-prev)+")");
        label(g,value,485-font.width(value),y,color);
        rect(g,350,y+10,135,2,BORDER);
        rect(g,350,y+10,Math.min(135,135*val/max),2,val==prev?0xff90aaae:color);
    }
    void manual(GuiGraphics g){
        String[][] rows={
            {"ПРОИЗВОДСТВО","УПРАВЛЕНИЕ"},
            {"Станок деталей • ресурс в заготовку","Выбери деталь в каталоге слева."},
            {"Сплав → заготовка → механизм","Задай число партий и нажми «В очередь»."},
            {"Корпуса требуют механизма.","Сырьё берётся из рюкзака."},
            {"Стволы требуют заготовки.","«Догрузить» • добавить недостающее."},
            {"Магазины делают на станке деталей.","«Забрать выпуск» • готовые изделия."},
            {"Пресс • гильзы и патроны","«Повтор» • циклическая очередь."},
            {"Сначала выбери гильзы.","Подача и выгрузка через воронки."},
            {"Далее выбери калибр и тип.","B • смена патрона со снятием остатка."},
            {"Собери оружие на прежнем столе.","R • зарядить выбранные патроны."},
            {"Рецепты станков есть в книге.","H • здоровье. ПКМ с лекарством • авто."}
        };
        for(int j=0;j<2;j++){
            rect(g,6+j*246,28,242,198,TILE);
            for(int i=0;i<rows.length;i++)label(g,rows[i][j],11+j*246,36+i*16,i==0?ACC:TXT);
        }
        label(g,"Станок деталей и пресс создаются на верстаке. Состав компонентов смотри на станке.",10,236,DIM);
        label(g,"ПКМ по станку с оружием — замена модулей. С пустой рукой — новая сборка.",10,252,TXT);
        label(g,"Выбери узел, затем вариант под ним. Для первого оружия нужны ствол, магазин и приклад.",10,266,TXT);
        label(g,"ЛКМ огонь • ПКМ прицел • R зарядка • O оптика • G подствол • V эффекты",10,282,ACC);
    }
    @Override public boolean mouseClicked(double x,double y,int button){
        cursor(x,y);
        if(button==1&&!help&&in(6,27,331,135)){pitch=10;yaw=-13;zoom=1;return true;}
        if(button!=0)return false;
        if(in(470,4,24,18)){onClose();return true;}
        if(pos!=null&&in(394,4,72,18)){help=!help;return true;}
        if(help)return true;
        if(in(214,4,116,18)){minecraft.setScreen(new ForgeScreen(pos));return true;}
        if(in(336,4,54,18)){k=start;patterns=false;pitch=10;yaw=-13;zoom=1;return true;}
        if(in(145,4,60,18)){
            if(old==null){k=k.tech()?start:Arsenal.stock(0);patterns=false;selected=0;}
            else minecraft.player.displayClientMessage(Component.literal("Для нового семейства открой станок с пустой рукой"),true);
            return true;
        }
        if(k.tech()){
            if(in(6,27,331,135)){drag=true;return true;}
            for(int i=0;i<7;i++)if(in(6+70*i,166,68,22))k=k.with(8,8+i);
            if(!k.laser()&&node==6)node=0;
            int step=k.laser()?70:82;
            for(int i=0;i<(k.laser()?7:6);i++)if(in(6+step*i,192,step-2,26))node=i;
            for(int j=0;j<Arsenal.options[node].length;j++)if(in(6+122*j,222,119,25))k=k.with(Arsenal.fields[node],j);
            if(in(342,257,152,33)&&!k.equals(old)&&k.changes(old).stream().allMatch(this::have)){
                PacketDistributor.sendToServer(new Order(2,pos,k.code(),old==null?-1:old.code()));onClose();
            }
            return true;
        }
        if(in(79,4,63,18)){patterns=!patterns;return true;}
        if(patterns){
            for(int i=0;i<Patterns.KITS.length;i++)if(in(12+240*(i%2),54+31*(i/2),232,26)){
                k=Patterns.KITS[i];patterns=false;selected=8;zoom=1;return true;
            }
            return true;
        }
        if(k.body()==7&&k.length()==2&&in(205,139,123,19)){
            k=k.otherHeavy();if(k.cap()==0)k=k.with(1,0);selected=1;return true;
        }
        if(pointed()>=0){selected=pointed();return true;}
        if(in(6,27,331,135)){drag=true;return true;}
        for(int i=0;i<N.length;i++)if(in(6+i%6*82,166+i/6*26,79,24)){selected=i;return true;}
        int w=492/N[selected];
        for(int j=0;j<N[selected];j++)if(in(6+j*w,220,w-4,30)){Kit n=k.with(selected,j);if(n.cap()>0)k=n;else if(selected!=1)k=n.with(1,0);return true;}
        if(in(342,257,152,33)&&!k.equals(old)&&k.changes(old).stream().allMatch(this::have)){
            PacketDistributor.sendToServer(new Order(2,pos,k.code(),old==null?-1:old.code()));
            onClose();
        }
        return true;
    }
    @Override public boolean mouseReleased(double x,double y,int b){drag=false;return true;}
    @Override public boolean mouseDragged(double x,double y,int b,double dx,double dy){
        if(!drag)return false;
        yaw+=(float)dx/scale;pitch=Math.clamp(pitch+(float)dy/scale,-80f,80f);return true;
    }
    @Override public boolean mouseScrolled(double x,double y,double dx,double dy){
        cursor(x,y);if(help||!in(6,27,331,135))return false;
        zoom=Math.clamp(zoom+.1f*(float)dy,.6f,1.8f);return true;
    }
}
