package workshop;

import java.util.ArrayList;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

final class ReloadAudio {
    private record Cue(ServerPlayer player,ItemStack stack,long at,SoundEvent sound,float pitch){}
    private static final ArrayList<Cue> pending=new ArrayList<>();
    static void init(){
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e)->pending.clear());
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e)->pending.removeIf(c->{
            var p=c.player;
            if(p.isRemoved()||!p.isAlive()||p.getMainHandItem()!=c.stack)return true;
            if(p.level().getGameTime()<c.at)return false;
            play(p,c.sound,c.pitch);
            return true;
        }));
    }
    private static void play(ServerPlayer p,SoundEvent sound,float pitch){
        p.level().playSound(null,p.getX(),p.getY(),p.getZ(),sound,SoundSource.PLAYERS,.43f,pitch);
    }
    static void start(Player player,ItemStack stack,int ticks,Kit kit){
        if(!(player instanceof ServerPlayer p))return;
        pending.removeIf(c->c.player==p);
        float pitch=kit.tech()?1.35f:1.17f-.11f*Gun.family(kit);
        long now=p.level().getGameTime();
        play(p,SoundEvents.IRON_TRAPDOOR_OPEN,pitch*1.18f);
        pending.add(new Cue(p,stack,now+ticks*3/5,SoundEvents.IRON_TRAPDOOR_CLOSE,pitch));
        pending.add(new Cue(p,stack,now+ticks*9/10,SoundEvents.TRIPWIRE_CLICK_ON,pitch*1.23f));
    }
}
