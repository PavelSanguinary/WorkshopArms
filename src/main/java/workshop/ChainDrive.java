package workshop;
import net.minecraft.world.item.*;
import net.minecraft.world.entity.*;
import net.minecraft.sounds.SoundSource;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import static workshop.Workshop.*;

/** Vanilla melee timing, durability and sweep. The powered teeth engage only on contact. */
final class ChainDrive extends SwordItem {
    private final boolean axe;
    ChainDrive(Properties p,boolean axe){
        super(Tiers.NETHERITE,p.attributes(SwordItem.createAttributes(Tiers.NETHERITE,axe?10:7,axe?-3.05f:-2.55f)));
        this.axe=axe;
    }
    static void init(){
        for(String key:new String[]{"chain_sabre","chain_cleaver"})
            PARTS.put(key,ITEMS.registerItem(key,p->new ChainDrive(p,key.endsWith("cleaver")),new Item.Properties()));
        NeoForge.EVENT_BUS.addListener((AttackEntityEvent e)->{
            Player user=e.getEntity();
            if(user.level() instanceof ServerLevel level&&user.getMainHandItem().getItem() instanceof ChainDrive c
               &&user.getAttackStrengthScale(.5f)>.85f)
                level.playSound(null,user.blockPosition(),Fx.sound("drive_spin"),SoundSource.PLAYERS,.6f,c.axe?.83f:1.1f);
        });
    }
    @Override public boolean hurtEnemy(ItemStack stack,LivingEntity target,LivingEntity user){
        if(user.level() instanceof ServerLevel level){
            level.playSound(null,target.blockPosition(),Fx.sound("drive_cut"),SoundSource.PLAYERS,.75f,axe?.8f:1.05f);
            level.sendParticles(ParticleTypes.CRIT,target.getX(),target.getY(.55),target.getZ(),axe?10:6,.2,.22,.2,.12);
            if(axe)target.knockback(.35,user.getX()-target.getX(),user.getZ()-target.getZ());
        }
        return super.hurtEnemy(stack,target,user);
    }
}
