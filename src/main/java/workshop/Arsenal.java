package workshop;

import java.util.Set;

/** Separate range so no legacy mixed-radix kit changes identity. */
final class Arsenal {
    static final int BASE=7*Kit.COUNT, STRIDE=2*2*2*4*3*3;
    static final int LIMIT=BASE+9*STRIDE;
    static final String[] names={"Спектр","Феникс","Резонанс","Пробой","Пулемёт","Дробовик","ЭМИ"};
    static final String[] groups={"Излучатель","Накопитель","Приклад","Прицел","Рукоять","Цевьё","Модуль"};
    static final int[] fields={0,1,2,3,5,6,11};
    static final String[][] options={{"Штатный","Длинный"},{"Штатный","Увеличенный"},Kit.LABEL[2],Kit.LABEL[3],Kit.LABEL[5],Kit.LABEL[6],{"Нет","Отдача"}};
    static int encode(Kit k){
        // Profiles 7 and 8 extend the legacy range without aliasing non-laser builds.
        int profile=k.boosted()?(k.rifle()==Tech.Rifle.SPECTRUM?7:8):k.body()-8;
        return BASE+(((((profile*2+k.b())*2+k.feed())*2+k.s())*4+k.sight())*3+k.grip())*3+k.rail();
    }
    static Kit read(int code){
        int i=code-BASE;
        if(code<BASE||code>=LIMIT)return null;
        int profile=i/STRIDE;
        int body=profile==7?8:profile==8?12:8+profile;
        return new Kit(i/144%2,0,i/36%2,i/9%4,0,i/3%3,i%3,0,body,0,0,profile>=7?1:0,i/72%2);
    }
    static Kit stock(int index){return read(BASE+index*STRIDE);}
    static String key(Kit k,int slot){
        return switch(slot){
            case 0 -> "emitter"+k.b();
            case 1 -> "cell"+k.feed();
            case 11 -> k.boosted()?"laser_recoil":"";
            case 8 -> "core_"+k.rifle().id;
            case 2,3,5,6 -> k.val(slot)==0&&slot!=2?"":Kit.PREFIX[slot]+k.val(slot);
            default -> "";
        };
    }
    static String[] layers(Kit k){
        String id="tech/"+k.rifle().id;
        return new String[]{id,"stock"+k.s()+"0","tech/cell"+k.feed(),id+k.b(),"sight"+k.sight(),
            "grip"+k.grip(),"rail0"+k.rail()+"0",k.boosted()?"tech/laser_recoil":"",""};
    }
    static void register(Set<String> names){
        for(var r:Tech.Rifle.values()){
            String id="tech/"+r.id;
            names.add(id);names.add(id+"0");names.add(id+"1");
        }
        names.add("tech/laser_recoil");names.add("tech/cell0");names.add("tech/cell1");
    }
}
