package workshop;
import java.util.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.CustomData;

record Kit(int b,int m,int s,int sight,int tip,int grip,int rail,int paint,int body,int length,int furniture,int decor,int feed){
    Kit(int b,int m,int s,int sight,int tip,int grip,int rail,int paint,int body,int length,int furniture,int decor){this(b,m,s,sight,tip,grip,rail,paint,body,length,furniture,decor,m);}
    static final int[] CAP={10,8,5};
    static final int[] DAMAGE={5,7,11};
    static final int[] RANGE={150,165,180};
    static final int[] DELAY={5,8,15};
    static final int COUNT=5184*8*3*4*4;
    static final int[] N={3,6,2,4,3,3,3,4,8,3,4,4};
    static final String[] GROUP={"Ствол","Магазин","Приклад","Прицел","Дульник","Рукоять","Цевьё","Окраска","Корпус","Длина","Обвес","Модуль"};
    static final String[][] LABEL={
        {"Искра","Вектор","Утёс"},{"Штат.","Удлин.","Комп.","Бараб.","Короб","XL"},{"Рамочный","Полевой"},
        {"Механика","Коллиматор","Оптика 3×","Голограф."},{"Без насадки","Тормоз","Глушитель"},
        {"Без рукояти","Прямая","Угловая"},{"Короткое","Спорт","Защитное"},
        {"Графит","Песок","Олива","Мороз"},
        {"База","Пист.","ПП","АК","AR","Буллпап","Помпа","Тяж."},
        {"Штатная","Короткая","Длинная"},{"Базовый","Орех","Телескоп","Тактика"},{"Нет","ЛЦУ","Сошки","Подствол"}};
    static final String[][] HINT={
        {"Быстрый темп","Баланс","Высокий урон"},{"Штатный","Длинный","Лёгкий","Барабан","Лента","Большой"},{"Меньше вес","Выше точность"},
        {"Без линзы","Красная точка","Зум 3×","Круг и точка"},{"Обычный звук","Меньше отдача","Тише выстрел"},
        {"Без бонуса","Выше точность","Быстрая смена"},{"Базовое","Выше темп","Выше точность"},
        {"Тёмная сталь","Тёплый тон","Лесной тон","Светлый тон"},
        {"Карабин","Лёгкий","Темп","Штурм.","Точный","Компакт","Дробь","Опора"},
        {"Баланс","Быстрее","Дальность"},{"Обычный","Дерево","Лёгкий","Полимер"},{"Чистый","Точность","Упор","G • заряд"}};
    static final String[] PREFIX={"barrel","mag","stock","sight","tip","grip","rail","paint","frame","tube","trim","aux"};
    static Kit decode(int code){
        int extra=code/COUNT;code%=COUNT;
        int pack=code/5184,n=code%5184;
        int paint=n%4,rail=n/4%3,grip=n/12%3,tip=n/36%3;
        int core=n<3888?n/324:(n-3888)/108;
        return new Kit(core/4,core/2%2,core%2,n<3888?n/108%3:3,tip,grip,rail,paint,pack%8,pack/8%3,pack/24%4,pack/96,extra==0?core/2%2:extra-1);
    }
    int val(int j){return switch(j){case 0->b;case 1->feed;case 2->s;case 3->sight;case 4->tip;case 5->grip;case 6->rail;case 7->paint;case 8->body;case 9->length;case 10->furniture;default->decor;};}
    boolean tech(){return body>=8;}
    Tech.Rifle rifle(){return Tech.Rifle.values()[body-8];}
    int code(){
        if(tech())return Arsenal.encode(this);
        int core=b*4+m*2+s;
        int head=sight<3?core*3+sight:36+core;
        return (feed==m?0:feed+1)*COUNT+(body+8*length+24*furniture+96*decor)*5184+head*108+tip*36+grip*12+rail*4+paint;
    }
    Kit with(int j,int n){
        if(val(j)==n)return this;
        int[] v=new int[12];for(int i=0;i<12;i++)v[i]=i==j?n:val(i);
        if(tech()&&v[8]!=8&&v[8]!=12)v[11]=0;
        return new Kit(v[0],m,v[2],v[3],v[4],v[5],v[6],v[7],v[8],v[9],v[10],v[11],v[1]);
    }
    int category(){if(tech())return 0;return body==7&&length==2&&m==0?8:body;}
    boolean laser(){return tech()&&rifle().kind==Tech.Kind.LASER;}
    boolean boosted(){return decor==1&&laser();}
    float techKick(){return Math.max(1,kick()-grip-rail)*(boosted()?3.5f:1f);}
    int damage(){if(tech())return rifle().power*(boosted()?2:1);return category()==6?3:Math.max(2,DAMAGE[b]+switch(category()){case 1,2->-2;case 8->4;case 7->-1;default->0;});}
    float barrelScale(){return (length==1?.70f:length==2?1.29f:1)*(body==1?.49f:body==2?.8f:1);}
    float sightHeight(){return switch(sight){case 0->12.5f;case 1->13.6f;case 2->16.1f;default->14f;};}
    String key(int j){
        if(tech())return Arsenal.key(this,j);
        if(j>2&&val(j)==0)return "";
        return PREFIX[j]+(j==1?Integer.toString(b):"")+val(j);
    }
    int cap(){if(tech())return rifle().capacity+feed*Math.max(1,rifle().capacity/2);var row=Feed.rows[category()];return feed<row.length?row[feed][b]:0;}
    float weight(){return Feed.shell[feed]+cap()*(.005f+.0013f*b);}
    float drop(){return Feed.travel[feed];}
    Kit otherHeavy(){return new Kit(b,1-m,s,sight,tip,grip,rail,paint,body,length,furniture,decor,feed);}
    int delay(){if(tech())return rifle().interval;return Math.max(2,(switch(category()){case 1->6;case 2->3;case 3,4,5->5;case 6->18;case 7->4;case 8->24;default->DELAY[b];})-(rail==1?1:0));}
    int reload(){if(tech())return rifle().reload+feed*10;return Feed.ticks(this);}
    int accuracy(){return Math.min(99,(category()==6?21:category()==8?87:category()==4?78:category()==1?65:category()==2?63:69)+(tech()?0:decor==1?4:decor==2?6:0)+15*s+(grip==1?10:0)+(rail==2?7:0));}
    int kick(){return Math.max(1,(4+2*b)-(tip==1?3:0)-s);}
    int range(){
        if(tech())return rifle().range+b*Math.max(1,rifle().range/5);
        int base=switch(category()){case 1->110;case 2->130;case 3->160;case 4->200;case 5->155;case 6->110;case 7->175;case 8->225;default->150;};
        int bonus=(category()==1||category()==6?6:category()==2?10:15)*b;
        return Math.max(100,base+bonus+(length==1?-15:length==2?20:0)-(tip==2?5:0));
    }
    float zoom(){return sight==2?3f:1f;}
    static Kit from(ItemStack st){
        if(!(st.getItem() instanceof Gun g))return decode(0);
        int n=st.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag().getInt("kit");
        if(g instanceof EnergyRifle energy){
            Kit custom=Arsenal.read(n);
            return custom!=null&&custom.rifle()==energy.spec?custom:Arsenal.stock(energy.spec.ordinal());
        }
        Kit k=decode(n>=0&&n<7*COUNT?n:0);
        if(k.m!=g.m)k=k.otherHeavy();
        k=k.with(0,g.b).with(2,g.s);
        return k.cap()==0?k.with(1,0):k;
    }
    List<String> changes(Kit old){
        var list=new ArrayList<String>();
        for(int j=0;j<N.length;j++)if(!key(j).isEmpty()&&(old==null||!key(j).equals(old.key(j))))list.add(key(j));
        return list;
    }
}
