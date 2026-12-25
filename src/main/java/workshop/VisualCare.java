package workshop;
import java.nio.file.*;
import java.util.Properties;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.minecraft.client.Minecraft;

final class VisualCare {
    static float start=6,width=.008f,brightness=.68f,opacity=.4f,nausea=.65f;
    static float option(Properties p,String key,float fallback,float lo,float hi){
        float n=fallback;
        try{n=Float.parseFloat(p.getProperty(key,""+fallback));}catch(Exception ignore){}
        n=Math.clamp(Float.isFinite(n)?n:fallback,lo,hi);
        p.setProperty(key,""+n);return n;
    }
    static void init(){
        Path file=FMLPaths.CONFIGDIR.get().resolve("workshoparms/visual.properties");
        Properties p=new Properties();
        try{
            if(Files.exists(file))try(var in=Files.newInputStream(file)){p.load(in);}
            start=option(p,"trace.startBlocks",6,5,256);
            width=option(p,"trace.halfWidth",.008f,.001f,.018f);
            brightness=option(p,"trace.brightness",.68f,0,1);
            opacity=option(p,"trace.opacity",.4f,0,1);
            nausea=option(p,"head.distortion",.65f,0,1);
            if(!Files.exists(file)){Files.createDirectories(file.getParent());try(var out=Files.newOutputStream(file)){p.store(out,"Workshop Arms client visual settings");}}
        }catch(Exception ex){System.getLogger("WA").log(System.Logger.Level.WARNING,"Visual settings",ex);}
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.player.ItemTooltipEvent e)->{
            var player=e.getEntity();
            if(player==null||!(e.getItemStack().getItem() instanceof Supply med))return;
            if(med.id==Supply.CREATIVE_FULL)return;
            int[] cfg=HealthNet.display,d=HealthNet.body;
            boolean specialist=MedicalGear.full(player)==10;
            float factor=specialist?1+cfg[127]*.01f:1;
            int cd=Math.round(cfg[87]/(specialist&&med.id>=0?1+cfg[120]*.01f:1));
            var out=e.getToolTip();
            out.add(net.minecraft.network.chat.Component.literal("§7Сразу • интервал "+cd+" с"));
            if(med.id<0){
                out.add(net.minecraft.network.chat.Component.literal("§bСейчас +"+Prognosis.number(Math.min(6*factor,player.getMaxHealth()-player.getHealth()))+" HP"));
                return;
            }
            int target=Trauma.choose(d,med.id);
            if(target<0){out.add(net.minecraft.network.chat.Component.literal("§7Сейчас нет подходящих травм"));return;}
            int[] after=d.clone();
            Trauma.apply(after,target,med.id,factor,cfg);
            int gain=Trauma.damage(d,target)-Trauma.damage(after,target);
            out.add(net.minecraft.network.chat.Component.literal("§b"+Trauma.zones[target]+" • +"+gain+" п.п. • до +"+Prognosis.number(gain*.045)+" HP"));
            int eta=Prognosis.eta(after,target,cfg,specialist);
            if(eta!=0)out.add(net.minecraft.network.chat.Component.literal("§7"+Prognosis.rate(after,target,cfg,specialist)));
            out.add(net.minecraft.network.chat.Component.literal("§7До 100% • "+Prognosis.time(eta)));
        });
        NeoForge.EVENT_BUS.addListener((ViewportEvent.ComputeCameraAngles e)->{
            int[] d=HealthNet.body;
            var mc=Minecraft.getInstance();
            if(d[Trauma.NAUSEA]<=0||mc.player==null||e.getCamera().getEntity()!=mc.player||mc.screen!=null||nausea==0)return;
            double phase=(mc.player.tickCount+e.getPartialTick())*.18;
            double strength=nausea*mc.options.screenEffectScale().get()*d[Trauma.STRENGTH]*.01*Math.min(1,d[Trauma.NAUSEA]*.6);
            e.setRoll(e.getRoll()+(float)(Math.sin(phase)*strength*3));
        });
        NeoForge.EVENT_BUS.addListener((RenderGuiEvent.Post e)->{
            int n=HealthNet.body[Trauma.NAUSEA];var m=Minecraft.getInstance();
            if(n>0&&m.player!=null&&!m.options.hideGui&&m.screen==null)
                e.getGuiGraphics().drawString(m.font,"Тошнота • "+n+" с",8,e.getGuiGraphics().guiHeight()-91,0xffefbd74);
        });
    }
    static boolean clear(double dx,double dy,double dz,double dot){
        double len=dx*dx+dy*dy+dz*dz;
        return len>4&&dot>0&&dot*dot<len*.996;
    }
}
