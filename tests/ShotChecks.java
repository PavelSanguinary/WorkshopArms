package workshop;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import net.minecraft.world.phys.Vec3;

public class ShotChecks {
    public static void main(String[] args)throws Exception{
        int n=0;
        for(int b=0;b<3;b++)for(int tip=0;tip<3;tip++)for(int len=0;len<3;len++)for(int body=0;body<8;body++){
            Kit k=Kit.decode(0).with(0,b).with(4,tip).with(9,len).with(8,body);
            double end=17+3*b+(tip==0?1.21:tip==1?2.5:5.15)+.12+.04;
            double model=10+(end-10)*k.barrelScale();
            double anchor=8+2+(Muzzle.x(k)-8-2)*k.barrelScale();
            if(Math.abs(anchor-model)>.00001||Math.abs(Muzzle.Y-9.3)>.00001)throw new AssertionError(k);
            n++;
        }
        ShotFx.Ray r=new ShotFx.Ray(new Vec3(0,0,100),0);
        if(!r.nearby(Vec3.ZERO,new Vec3(0,0,99))||!r.nearby(Vec3.ZERO,new Vec3(20,0,50))||
            r.nearby(Vec3.ZERO,new Vec3(40,0,50))||r.nearby(Vec3.ZERO,new Vec3(0,0,132)))throw new AssertionError("visibility");
        if(args.length>0)for(int i=0;i<3;i++)make(i,new File(args[0],"flare"+i+".png"));
        System.out.println("OK: "+n+" local barrel anchors and observer distances");
    }
    // Pixel art in the UV plane. Left edge of each fan begins at the muzzle.
    static void make(int variant,File target)throws Exception{
        BufferedImage image=new BufferedImage(32,32,BufferedImage.TYPE_INT_ARGB);
        for(int y=0;y<32;y++)for(int x=0;x<32;x++){
            double u=x/31.,v=(y-15.5)/16.,a=Math.atan2(v,2*u-.65);
            double radius=Math.hypot(v,2*u-.65);
            double scallop=Math.pow(Math.max(0,Math.cos((4+variant)*a+.5*variant)),6);
            double flare=radius/(.45+.48*scallop+.055*Math.sin(a*15+x*.7));
            double stem=Math.abs(v)/(.16+.12*(1-u))+.91*u;
            double q=Math.min(flare,stem);
            int alpha=(int)Math.clamp((1-q)*337,0,255);
            int green=(int)Math.clamp(301-170*q,0,255),blue=(int)Math.clamp(292-310*q,0,255);
            image.setRGB(x,y,alpha<<24|255<<16|green<<8|blue);
        }
        ImageIO.write(image,"png",target);
    }
}
