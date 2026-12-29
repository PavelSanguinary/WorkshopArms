package workshop;
import com.mojang.math.Axis;
import com.mojang.blaze3d.vertex.PoseStack;

import java.util.HashMap;
import net.minecraft.client.*;
import net.minecraft.client.renderer.*;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.client.extensions.common.*;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;
import static workshop.Workshop.*;

final class Client {
    static final KeyMapping AMMO=new KeyMapping("Workshop Arms • Патроны",66,"key.categories.gameplay");
    static final KeyMapping HEALTH=new KeyMapping("Workshop Arms • Здоровье",72,"key.categories.gameplay");
    static final KeyMapping RELOAD=new KeyMapping("key.workshoparms.reload",82,"key.categories.gameplay");
    static final KeyMapping OPTIC=new KeyMapping("key.workshoparms.optic",79,"key.categories.gameplay");
    static final KeyMapping AUX=new KeyMapping("key.workshoparms.aux",71,"key.categories.gameplay");
    static final KeyMapping EFFECTS=new KeyMapping("Workshop Arms • Эффекты",86,"key.categories.gameplay");
    static int delay;
    static boolean attackQueued,meleeHeld;
    static float recoil;
    static void init(IEventBus bus){
        VisualCare.init();TechView.init();DeathView.init();HitView.init(bus);GearClient.init(bus);bus.addListener(Client::extensions);
        bus.addListener(ArmorShapes::install);
        bus.addListener(Client::models);
        bus.addListener((RegisterKeyMappingsEvent e)->{e.register(AMMO);e.register(HEALTH);e.register(RELOAD);e.register(EFFECTS);e.register(OPTIC);e.register(AUX);});
        NeoForge.EVENT_BUS.addListener(Client::input);
        NeoForge.EVENT_BUS.addListener(Client::tick);
        bus.addListener(Dust::register);
        NeoForge.EVENT_BUS.addListener(View::fov);
        NeoForge.EVENT_BUS.addListener(View::hand);
        NeoForge.EVENT_BUS.addListener(View::hud);
        NeoForge.EVENT_BUS.addListener(View::cross);
    }
    static void factory(BlockPos p,boolean ammo){Minecraft.getInstance().setScreen(new FactoryScreen(p,ammo));}
    static void open(BlockPos p){var m=Minecraft.getInstance();m.setScreen(p!=null&&m.player.getMainHandItem().is(MELEE.get())?new ForgeScreen(p):new Studio(p));}
    static void extensions(RegisterClientExtensionsEvent e){
        e.registerItem(new IClientItemExtensions(){
            Renderer renderer;
            @Override public BlockEntityWithoutLevelRenderer getCustomRenderer(){
                if(renderer==null)renderer=new Renderer(Minecraft.getInstance());
                return renderer;
            }
        },java.util.stream.Stream.concat(GUNS.stream().map(x->x.get()),java.util.stream.Stream.concat(java.util.stream.Stream.of(MELEE.get()),java.util.Arrays.stream(Tech.Rifle.values()).map(r->part(r.id)))).toArray(Item[]::new));
    }
    private static final HashMap<String,ModelResourceLocation> IDS=new HashMap<>();
    static ModelResourceLocation id(String key){return IDS.computeIfAbsent(key,Client::location);}
    static ModelResourceLocation location(String key){
        return new ModelResourceLocation(ResourceLocation.fromNamespaceAndPath(ID,"module/"+key),ModelResourceLocation.STANDALONE_VARIANT);
    }
    static String[] layers(Kit k){
        if(k.tech())return Arsenal.layers(k);
        if(k.body()==3)return AkModels.layers(k);
        return new String[]{k.body()==0?"body"+k.paint():"frame"+k.body()+"_"+k.paint(),
            k.furniture()==0?"stock"+k.s()+k.paint():"trim"+k.furniture()+"s",
            k.feed()!=k.m()||k.furniture()==0?k.key(1):"trim"+k.furniture()+"m"+k.m(),
            "barrel"+k.b()+k.tip(),"sight"+k.sight(),"grip"+k.grip(),k.furniture()==0?"rail"+k.b()+k.rail()+k.paint():"trim"+k.furniture()+"r"+k.rail(),
            k.decor()==0?"":"aux"+k.decor(),k.furniture()==0?"":"trim"+k.furniture()+"g"};
    }
    static void models(ModelEvent.RegisterAdditional e){
        var names=new java.util.HashSet<String>();
        AkModels.register(names);Arsenal.register(names);
        for(int b=0;b<3;b++)for(int f=2;f<6;f++)names.add("mag"+b+f);
        for(int i=0;i<5184;i++)java.util.Collections.addAll(names,layers(Kit.decode(i)));
        for(int i=1;i<8;i++)for(int c=0;c<4;c++)names.add("frame"+i+"_"+c);
        for(int i=1;i<4;i++){
            names.add("trim"+i+"s");names.add("trim"+i+"g");names.add("aux"+i);
            for(int j=0;j<3;j++){names.add("trim"+i+"r"+j);if(j<2)names.add("trim"+i+"m"+j);}
        }
        java.util.Collections.addAll(names,"joint0","joint1","ext0","ext1");
        for(int i=0;i<Blade.COUNT;i++)java.util.Collections.addAll(names,bladeLayers(Blade.decode(i)));
        names.remove("");for(String n:names)e.register(id(n));
    }
    static boolean recovering(net.minecraft.world.entity.player.Player p){
        var s=Motion.state(p);
        return s.style!=null&&p.tickCount-s.release<s.style.duration(s.heavy)+Math.round(s.style.duration(s.heavy)*Health.arms(p)*.006f);
    }
    static void input(InputEvent.InteractionKeyMappingTriggered e){
        var m=Minecraft.getInstance();
        if(m.player!=null&&e.isAttack()&&m.player.getMainHandItem().getItem() instanceof Combat){
            if(m.player.isShiftKeyDown()&&m.hitResult instanceof net.minecraft.world.phys.BlockHitResult block&&block.getType()==net.minecraft.world.phys.HitResult.Type.BLOCK)return;
            e.setCanceled(true);e.setSwingHand(false);
            if(m.screen==null&&!m.player.isUsingItem()&&!meleeHeld){
                meleeHeld=true;var p=m.player;
                PacketDistributor.sendToServer(new Order(5,BlockPos.ZERO,Blade.read(p.getMainHandItem()).code(),p.getInventory().selected));
            }return;
        }
        if(m.player!=null&&e.isAttack()&&m.player.getMainHandItem().getItem() instanceof Gun){
            e.setCanceled(true);e.setSwingHand(false);
            if(m.screen==null)attackQueued=true;
        }
    }
    static void shoot(Minecraft mc,boolean load){
        var p=mc.player;
        if(p==null||p.isSpectator()||delay>0||View.reload>0||!mc.isWindowActive()||!mc.mouseHandler.isMouseGrabbed())return;
        var st=p.getMainHandItem();
        if(st.getItem() instanceof EnergyRifle rifle){
            int left=rifle.left(st);
            if(EnergyRifle.locked(st,p.level().getGameTime())||load&&left==Kit.from(st).cap())return;
            // Vanilla rotation packets are processed before the shot on the same connection.
            // Send the current aim before applying the local recoil.
            if(!load&&left>0&&rifle.spec.kind==Tech.Kind.LASER)
                p.connection.send(new net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Rot(
                    p.getYRot(),p.getXRot(),p.onGround()));
            PacketDistributor.sendToServer(new Order(load?1:0,BlockPos.ZERO,rifle.spec.ordinal(),p.getInventory().selected));
            Kit build=Kit.from(st);
            boolean empty=!p.getAbilities().instabuild&&p.getInventory().countItem(part(TechAmmo.of(rifle.spec).id))==0;
            delay=load||left==0?(empty?6:Math.max(1,Health.reload(p,build))):build.delay();
            if(!load&&left>0){recoil=.012f*build.techKick();p.setXRot(Math.max(-89.9f,p.getXRot()-recoil*12));}
            return;
        }
        if(!(st.getItem() instanceof Gun g))return;
        var k=Kit.from(st);
        PacketDistributor.sendToServer(new Order(load?1:0,BlockPos.ZERO,View.aim>.75f?1:0,0));
        if(load||(!p.getAbilities().instabuild&&g.rounds(st)==0)){
            if(g.rounds(st)<k.cap()&&(p.getAbilities().instabuild||p.getInventory().countItem(part(Ammo.key(g.b,Ammo.type(st))))>0)){
                // Predict immediately for responsive input; server Signal corrects the duration/start.
                delay=Math.max(1,Health.reload(p,k));
                View.beginReload(p,k.code(),delay,p.level().getGameTime());
            }else delay=8;
            return;
        }
        delay=k.delay();
        int full=MedicalGear.full(p);float kick=k.kick()*(Ammo.type(st)==1?1.25f:1)*(full==9||full==8?1-HealthNet.display[full==9?119:125]*.01f:1);
        recoil=kick*.012f*(1.12f-.24f*Motion.state(p).rig.load());
        p.setXRot(Math.max(-89.9f,p.getXRot()-kick*.17f));
    }
    static void tick(ClientTickEvent.Post e){
        var mc=Minecraft.getInstance();
        if(!mc.options.keyAttack.isDown())meleeHeld=false;
        View.update(mc);
        Motion.tick(mc);
        if(delay>0)delay--;
        if(mc.player!=null&&mc.screen==null&&mc.player.getMainHandItem().getItem() instanceof Gun&&recoil>.001f)
            mc.player.setXRot(Math.min(89.9f,mc.player.getXRot()+recoil*2.85f));
        recoil*=.61f;
        boolean tapped=attackQueued;attackQueued=false;
        if(mc.player==null||mc.screen!=null)return;
        if(HEALTH.consumeClick()){mc.setScreen(new HealthScreen());return;}
        while(AMMO.consumeClick())if(delay==0&&mc.player.getMainHandItem().getItem() instanceof Gun)PacketDistributor.sendToServer(new Order(6,BlockPos.ZERO,0,0));
        while(EFFECTS.consumeClick())ShotView.cycle(mc);
        while(AUX.consumeClick())if(mc.player.getMainHandItem().getItem() instanceof Gun&&Kit.from(mc.player.getMainHandItem()).decor()==3&&delay==0){
            PacketDistributor.sendToServer(new Order(4,BlockPos.ZERO,0,0));delay=10;recoil=.13f;
        }
        while(OPTIC.consumeClick()){
            View.localZoom=!View.localZoom;
            mc.player.displayClientMessage(net.minecraft.network.chat.Component.literal(View.localZoom?"3× • линза GPU":"3× • поле зрения"),true);
        }
        while(RELOAD.consumeClick())shoot(mc,true);
        if(tapped||mc.options.keyAttack.isDown())shoot(mc,false);
    }
    static void piece(String key,ItemStack stack,PoseStack ps,MultiBufferSource buffers,int light,int overlay){
        var mc=Minecraft.getInstance();
        var model=mc.getModelManager().getModel(id(key));
        mc.getItemRenderer().render(stack,ItemDisplayContext.NONE,false,ps,buffers,light,overlay,model);
    }
    static void draw(Kit kit,ItemStack stack,PoseStack ps,MultiBufferSource buffers,int light,int overlay){
        modules(kit,layers(kit),null,stack,ps,buffers,light,overlay,false);
    }
    static void modules(Kit k,String[] keys,Motion.Frame frame,ItemStack st,PoseStack ps,MultiBufferSource buf,int light,int overlay,boolean first){
        for(int i=0;i<keys.length;i++){
            if(keys[i].isEmpty()||i==1&&(first||k.body()==1)||i==5&&k.decor()==3)continue;
            ps.pushPose();
            if(i==1){
                float extension=(frame==null?1:frame.stockScale)*(k.furniture()!=0&&k.s()==0?.82f:1);
                ps.translate(-7/16f,0,0);ps.scale(extension,1,1);ps.translate(7/16f,0,0);
            }
            if(i==2){
                if(frame!=null)ps.translate(0,-frame.drop/16,0);
                if(k.body()==5)ps.translate(-.61,0,0);
                if(k.body()==1){ps.translate(-.36,.12,0);ps.scale(.68f,.82f,.77f);}
            }
            if(i==3||i==5||i==6||i==9){
                ps.translate(.125f,0,0);ps.scale(k.barrelScale(),1,1);ps.translate(-.125f,0,0);
            }
            piece(keys[i],st,ps,buf,light,overlay);
            if(k.tech()&&i==3&&frame!=null)TechView.capture(k,frame,ps,first);
            if(!k.tech()&&i==3&&frame!=null&&k.tip()!=2)ShotView.flash(k,frame,ps,buf);
            ps.popPose();
        }
    }
    static void assembled(Motion.State s,ItemStack st,PoseStack ps,MultiBufferSource buf,int light,int overlay,boolean first){
        modules(s.k,s.layers,s.frame,st,ps,buf,light,overlay,first);
    }
    static String[] bladeLayers(Blade b){
        return new String[]{"haft"+b.haft(),"link0","edge"+b.head()+"_"+b.metal(),b.tail()==0?"":"edge"+b.rearHead()+"_"+b.metal()};
    }
    static void blade(Blade b,ItemStack stack,PoseStack ps,MultiBufferSource buffers,int light,int overlay){
        String[] keys=bladeLayers(b);
        int span=b.span(),count=3*b.link();
        piece(keys[0],stack,ps,buffers,light,overlay);
        if(span==24){ps.pushPose();ps.translate(-.75f,0,0);piece(keys[0].equals("haft4")?"ext0":"ext1",stack,ps,buffers,light,overlay);ps.popPose();}
        if(!keys[3].isEmpty()){
            ps.pushPose();ps.translate((-8-span)/16f,0,0);ps.mulPose(Axis.ZP.rotationDegrees(180));
            piece(keys[3],stack,ps,buffers,light,overlay);ps.popPose();
        }
        piece("link0",stack,ps,buffers,light,overlay);
        ps.pushPose();
        ps.translate(-.25,0,0);
        for(int j=0;j<=count;j++){
            float theta=count==0?0:-12-5*j;
            ps.pushPose();
            ps.mulPose(Axis.ZP.rotationDegrees(theta));
            if(j==count)ps.translate(.25,0,0);
            piece(j==count?keys[2]:j%2==0?"joint0":"joint1",stack,ps,buffers,light,overlay);
            ps.popPose();
            if(j<count){
                double z=Math.toRadians(theta),step=Dynamics.STEP/16;
                ps.translate(step*Math.cos(z),step*Math.sin(z),0);
            }
        }
        ps.popPose();
    }
    static class Renderer extends BlockEntityWithoutLevelRenderer{
        Renderer(Minecraft m){super(m.getBlockEntityRenderDispatcher(),m.getEntityModels());}
        @Override public void renderByItem(ItemStack stack,ItemDisplayContext ctx,PoseStack ps,MultiBufferSource buffers,int light,int overlay){
            ps.pushPose();
            ps.translate(.5f,.5f,.5f);
            if(stack.is(MELEE.get())){
                Blade b=Blade.read(stack);
                Rig rig=Rig.blade(b);
                if(ctx.firstPerson()||ctx==ItemDisplayContext.THIRD_PERSON_RIGHT_HAND||ctx==ItemDisplayContext.THIRD_PERSON_LEFT_HAND){
                    float size=Math.min(1f,33f/rig.length());
                    ps.translate(-5.65f/16,0,0);
                    ps.scale(size,size,size);
                    ps.translate((8-rig.rearX())/16,0,0);
                }else{
                    float size=Math.min(1.4f,42f/rig.length());
                    ps.scale(size,size,size);
                    float left=4-b.span()-(b.tail()==0?0:Rig.EDGE_LENGTH[b.rearHead()]);
                    ps.translate((8-left-rig.length()/2)/16,0,0);
                }
                blade(b,stack,ps,buffers,light,overlay);
            }else draw(Kit.from(stack),stack,ps,buffers,light,overlay);
            ps.popPose();
        }
    }
}
