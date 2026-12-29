package workshop;
import net.minecraft.core.particles.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.*;
import java.util.*;
import java.util.function.Supplier;

final class Fx {
    static final DeferredRegister<ParticleType<?>> TYPES=DeferredRegister.create(Registries.PARTICLE_TYPE,Workshop.ID);
    static final DeferredRegister<SoundEvent> AUDIO=DeferredRegister.create(Registries.SOUND_EVENT,Workshop.ID);
    static final Map<String,Supplier<SoundEvent>> sounds=new HashMap<>();
    static DeferredHolder<ParticleType<?>,SimpleParticleType> effect(String name){
        return TYPES.register(name,()->new SimpleParticleType(false){});
    }
    static final DeferredHolder<ParticleType<?>,SimpleParticleType> FLASH=effect("flash"),SMOKE=effect("smoke"),TRACE=effect("trace"),SPARK=effect("spark");
    private static void registerTech(String key){
        sounds.put(key,AUDIO.register(key,()->SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(Workshop.ID,key))));
    }
    static void init(IEventBus bus){
        for(String name:new String[]{"bulletwood", "bulletstone", "bulletmetal", "bulletflesh", "chain", "hitwood", "hitstone", "hitmetal", "hitflesh", "hitheavy", "axe0", "axe1", "flail0", "flail1", "hammer0", "hammer1", "mag0", "mag1", "mag2", "equip0", "equip1", "equip2", "empty0", "empty1", "empty2", "fire0", "fire1", "fire2", "fire3", "fire4", "fire5", "fire6", "fire7", "fire8", "mute0", "mute1", "mute2", "mute3", "mute4", "mute5", "mute6", "mute7", "mute8", "load0", "load1", "load2", "cut0", "cut1", "stab0", "stab1", "bash0", "bash1", "miss0", "miss1", "boom0", "boom1", "boom2", "boom3", "boom4", "boom5", "launch0", "launch1", "launch2", "launch3", "launch4", "launch5","dagger0","dagger1","great0","great1","glaive0","glaive1","staff0","staff1","hitglass","bulletglass","hitsoil","bulletsoil","hitsand","bulletsand"}){
            for(int i=-1;i<4;i++){
                String key=i<0?name:name+"_v"+i;
                sounds.put(key,AUDIO.register(key,()->SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(Workshop.ID,key))));
            }
        }
        sounds.put("thrust",AUDIO.register("thrust",()->SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(Workshop.ID,"thrust"))));
        for(var r:Tech.Rifle.values())registerTech("tg_"+r.id);
        registerTech("drive_cut");registerTech("drive_spin");registerTech("tg_windup");registerTech("tg_death_laser");registerTech("tg_death_plasma");
        AUDIO.register(bus);TYPES.register(bus);
    }
    // A compact shuffle per sound and emitter. Weak keys release all state on disconnect.
    private static final WeakHashMap<net.minecraft.world.entity.player.Player,Map<String,Integer>> last=new WeakHashMap<>();
    static SoundEvent sound(net.minecraft.world.entity.player.Player p,String k){
        var bank=last.computeIfAbsent(p,x->new HashMap<>());
        int prior=bank.getOrDefault(k,-1);
        int index=p.getRandom().nextInt(prior<0?4:3);
        if(prior>=0&&index>=prior)index++;
        bank.put(k,index);
        return sounds.get(k+"_v"+index).get();
    }
    static SoundEvent sound(String k){return sounds.get(k).get();}
}
