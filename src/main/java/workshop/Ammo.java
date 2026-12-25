package workshop;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.entity.player.Player;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.ClipContext;
import static workshop.Workshop.*;

final class Ammo {
    static final String[] names={"Обычные","Усиленные","Бронебойные","Разрывные","Зажигательные","Экспансивные","Трассирующие"};
    static final String[] info={"Базовый урон • 16 шт.","Урон +20%, отдача +25%","Пробитие 45%, урон −8%","Радиус 2,5 • урон −18%","Огонь 4 с • урон −12%","Без брони +35%, в броню −25%","Светящийся след • урон −5%"};
    static String key(int b,int type){return "ammo"+b+(type==0?"":"_"+type);}
    static int type(ItemStack s){return Math.clamp(s.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag().getInt("ammoType"),0,6);}
    static float factor(int t,boolean armor){return switch(t){case 1->1.2f;case 2->.92f;case 3->.82f;case 4->.88f;case 5->armor?.75f:1.35f;case 6->.95f;default->1f;};}
    static void switchType(Player p,ItemStack st,Gun g){
        int current=type(st),next=current;
        for(int i=1;i<=7;i++){
            int n=(current+i)%7;
            if(p.isCreative()||n==0||p.getInventory().countItem(part(key(g.b,n)))>0){next=n;break;}
        }
        if(next==current){p.displayClientMessage(Component.literal("Нет других патронов этого калибра"),true);return;}
        int amount=g.rounds(st),selected=next;
        CustomData.update(DataComponents.CUSTOM_DATA,st,t->{t.putInt("rounds",0);t.putInt("ammoType",selected);});
        if(!p.isCreative())while(amount>0){int n=Math.min(64,amount);amount-=n;p.getInventory().placeItemBackInInventory(new ItemStack(part(key(g.b,current)),n));}
        p.displayClientMessage(Component.literal(names[next]+" • R зарядить"),true);
    }
    static void effects(ServerLevel level,Player p,int t,Vec3 start,Vec3 end,boolean contact){
        if(t!=3||!contact)return;
        level.sendParticles(ParticleTypes.EXPLOSION,end.x,end.y,end.z,1,0,0,0,0);
        Vec3 origin=end.subtract(end.subtract(start).normalize().scale(.12));
        for(LivingEntity e:level.getEntitiesOfClass(LivingEntity.class,new AABB(origin,origin).inflate(2.5))){
            if(e.isSpectator()||e instanceof Player q&&q!=p&&!p.canHarmPlayer(q))continue;
            double distance=e.getBoundingBox().getCenter().distanceTo(origin);
            if(distance>=2.5||level.clip(new ClipContext(origin,e.getBoundingBox().getCenter(),ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,p)).getType()!=HitResult.Type.MISS)continue;
            e.hurt(level.damageSources().explosion(p,p),(float)(4*(1-distance/2.5)));
        }
    }
}
