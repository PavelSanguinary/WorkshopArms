package workshop;

import java.util.Set;

/** Separate range so no legacy mixed-radix kit changes identity. */
final class Arsenal {
    static final int BASE=7*Kit.COUNT, STRIDE=2*2*2*4*3*3;
    static final String[] names={"Спектр","Феникс","Резонанс","Пробой","Пулемёт","Дробовик","ЭМИ"};
    static final String[] groups={"Излучатель","Накопитель","Приклад","Прицел","Рукоять","Цевьё"};
    static final int[] fields={0,1,2,3,5,6};
    static final String[][] options={{"Штатный","Длинный"},{"Штатный","Увеличенный"},Kit.LABEL[2],Kit.LABEL[3],Kit.LABEL[5],Kit.LABEL[6]};
    static int encode(Kit k){
        return BASE+((((((k.body()-8)*2+k.b())*2+k.feed())*2+k.s())*4+k.sight())*3+k.grip())*3+k.rail();
    }
    static Kit read(int code){
        int i=code-BASE;
        if(i<0||i>=STRIDE*names.length)return null;
        return new Kit(i/144%2,0,i/36%2,i/9%4,0,i/3%3,i%3,0,8+i/STRIDE,0,0,0,i/72%2);
    }
    static Kit stock(int index){return read(BASE+index*STRIDE);}
    static String key(Kit k,int slot){
        return switch(slot){
            case 0 -> "emitter"+k.b();
            case 1 -> "cell"+k.feed();
            case 8 -> "core_"+k.rifle().id;
            case 2,3,5,6 -> k.val(slot)==0&&slot!=2?"":Kit.PREFIX[slot]+k.val(slot);
            default -> "";
        };
    }
    static String[] layers(Kit k){
        String id="tech/"+k.rifle().id;
        return new String[]{id,"stock"+k.s()+"0","tech/cell"+k.feed(),id+k.b(),"sight"+k.sight(),
            "grip"+k.grip(),"rail0"+k.rail()+"0","",""};
    }
    static void register(Set<String> names){
        for(var r:Tech.Rifle.values()){
            String id="tech/"+r.id;
            names.add(id);names.add(id+"0");names.add(id+"1");
        }
        names.add("tech/cell0");names.add("tech/cell1");
    }
}
