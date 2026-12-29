package workshop;
import java.util.*;
import net.minecraft.client.*;
import net.minecraft.client.gui.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;
@SuppressWarnings("resource")
final class GearClient extends Screen{
    static final KeyMapping[] keys={new KeyMapping("WA • Экипировка",75,"key.categories.gameplay"),new KeyMapping("WA • Ранец",74,"key.categories.gameplay"),new KeyMapping("WA • Оптика",78,"key.categories.gameplay")};
    static final Map<UUID,Gear.State> states=new HashMap<>();
    static boolean pressed;
    static void accept(Gear.State s){states.put(s.id(),s);}
    static Gear.State self(){var p=Minecraft.getInstance().player;return p==null?null:states.get(p.getUUID());}
    static void send(int code){PacketDistributor.sendToServer(new Order(9,BlockPos.ZERO,code,0));}
    static void init(IEventBus bus){
        bus.addListener((RegisterKeyMappingsEvent e)->{for(var k:keys)e.register(k);});
        bus.addListener((EntityRenderersEvent.AddLayers e)->{for(var skin:e.getSkins())if(e.getSkin(skin) instanceof net.minecraft.client.renderer.entity.player.PlayerRenderer r)r.addLayer(new Harness(r));});
        var local=NeoForge.EVENT_BUS;
        local.addListener((ClientPlayerNetworkEvent.LoggingOut e)->{states.clear();pressed=false;});
        local.addListener((ItemTooltipEvent e)->{
            if(e.getItemStack().getItem() instanceof MedicalGear g&&g.set<Tech.FIRST&&Minecraft.getInstance().player!=null)
                e.getToolTip().add(Component.literal(MedicalGear.full(Minecraft.getInstance().player)==g.set?"§aАктивен • 4/4":"§7Неактивен • нужен весь комплект"));
            if(Gear.index(e.getItemStack().getItem())>=0)e.getToolTip().add(Component.literal("§bK • установить и зарядить"));
        });
        local.addListener((ClientTickEvent.Post e)->{
            var m=Minecraft.getInstance();if(m.player==null)return;
            while(keys[0].consumeClick())if(m.screen==null)m.setScreen(new GearClient());
            for(int i=1;i<3;i++)while(keys[i].consumeClick())if(m.screen==null)send(i+1);
            var s=self();boolean on=m.screen==null&&s!=null&&s.bit(1)&&m.options.keyJump.isDown();
            if(on!=pressed||on&&m.player.tickCount%4==0)send(on?4:5);pressed=on;
        });
        local.addListener((RenderGuiEvent.Post e)->{
            var m=Minecraft.getInstance();var s=self();if(m.player==null||s==null||m.options.hideGui)return;
            var g=e.getGuiGraphics();int w=g.guiWidth(),h=g.guiHeight();
            if(s.bit(2)&&m.options.getCameraType().isFirstPerson()){
                g.fill(0,0,w,h,0x2000de79);
                for(int i=0;i<7;i++){int c=((7-i)*12<<24)|0x003b27;g.fill(i,i,w-i,i+1,c);g.fill(i,h-1-i,w-i,h-i,c);g.fill(i,i,i+1,h-i,c);g.fill(w-1-i,i,w-i,h-i,c);}
            }
            for(int i=0;i<2;i++){int n=i==0?s.jet():s.eyes();if(n<0)continue;
                int y=h-74+i*19;g.fill(5,y,85,y+17,0xbb081319);
                int c=s.bit(1<<i)?0xff66e4bf:0xffc1ced4;
                g.drawString(m.font,(i==0?"J ТЯГА ":"N ПНВ ")+pct(n,i)+"%",9,y+3,c);
                g.fill(9,y+13,9+72*n/Gear.cap[i],y+15,n<Gear.cap[i]/10?0xffff794c:c);
            }
        });
    }
    static int pct(int n,int i){return (100*n+Gear.cap[i]-1)/Gear.cap[i];}
    GearClient(){super(Component.literal("Экипировка"));}
    public boolean isPauseScreen(){return false;}
    int x,y;
    public void render(GuiGraphics g,int mx,int my,float dt){
        var p=minecraft.player;var s=self();if(p==null||s==null)return;
        x=(width-306)/2;y=(height-212)/2;
        g.fill(0,0,width,height,0x99101920);g.fill(x,y,x+306,y+212,0xff101b23);
        g.fill(x,y,x+3,y+22,0xffffb44b);g.drawString(font,"WA   /   ЭКИПИРОВКА",x+10,y+7,0xffffc76a);
        g.drawString(font,"ESC  ×",x+262,y+7,0xffb6ccd4);
        g.fill(x+7,y+25,x+104,y+157,0xff21323c);
        InventoryScreen.renderEntityInInventoryFollowsMouse(g,x+7,y+25,x+104,y+157,49,.06f,mx,my,p);
        for(int i=0;i<2;i++){
            int n=i==0?s.jet():s.eyes(),v=y+25+i*68;
            g.fill(x+109,v,x+299,v+64,0xff20313c);
            g.renderItem(new ItemStack(Workshop.part(Gear.ids[i])),x+114,v+5);
            g.drawString(font,i==0?"Реактивный ранец":"Ночная оптика",x+134,v+8,0xffedf5ff);
            g.drawString(font,n<0?"Свободно":pct(n,i)+"%  •  "+(s.bit(1<<i)?"ВКЛ":"ВЫКЛ")+"  •  "+n/20+" с",x+116,v+24,0xff83ddce);
            for(int j=0;j<3;j++){int u=x+113+j*61;
                g.fill(u,v+39,u+58,v+59,j>0&&n<0?0xff18242e:0xff375260);
                g.drawCenteredString(font,j==0?(n<0?"Надеть":"Снять"):j==1?(i==0?"J  Тяга":"N  ПНВ"):"+25%",u+29,v+45,j>0&&n<0?0xff708087:0xfff7e1b7);
            }
        }
        int f=MedicalGear.full(p);
        g.drawString(font,f>=Tech.FIRST?"4/4  •  Зональная защита":f<0?"Бонус неактивен • собери 4 части":"4/4  •  "+Sets.line(f)+(Sets.extra(f)<0?"":"   /   "+Sets.line(Sets.extra(f))),x+9,y+164,0xff94e6b9);
        g.drawString(font,"Зарядка  +25% за 1 красную пыль",x+9,y+180,0xffefba73);
        g.drawString(font,"Пробел • взлёт    Shift • без тяги вперёд",x+9,y+194,0xffadc4cd);
    }
    public boolean mouseClicked(double a,double b,int button){
        if(button!=0)return false;
        if(self()==null)return false;
        if(a>=x+260&&a<x+306&&b>=y&&b<y+23){onClose();return true;}
        for(int i=0;i<2;i++)for(int j=0;j<3;j++){
            int u=x+113+j*61,v=y+64+i*68;
            if(a>=u&&a<u+58&&b>=v&&b<v+20){send(i+(j==0?0:j==1?2:6));return true;}
        }return false;
    }
}
