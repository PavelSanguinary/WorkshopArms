package workshop;

import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Geometry in model pixels. Multi-emitter barrels use a real aperture per shot. */
final class TechMuzzle {
    static Vector3f point(Kit k,long shot){
        float x,y,z=8;
        switch(k.rifle()){
            case SPECTRUM -> {x=20.24f;y=9.29f;}
            case PHOENIX -> {x=21.54f;y=9.315f;}
            case RESONANCE -> {x=19.2f;y=9.3f;}
            case RAIL -> {x=23.4f;y=9.3f;z=(shot&1)==0?6.98f:9.02f;}
            case EMP -> {x=22.45f;y=9.3f;z=(shot&1)==0?5.95f:10.05f;}
            case SUPPORT -> {x=22.51f;int n=Math.floorMod(shot/Math.max(1,k.delay()),4);
                y=n<2?8.45f:10.15f;z=(n&1)==0?7.06f:8.94f;}
            case SCATTER -> {x=20.01f;y=9.3f;z=(shot&1)==0?7.06f:8.94f;}
            default -> throw new IllegalStateException();
        }
        return new Vector3f((x+3*k.b()-8)/16,(y-8)/16,(z-8)/16);
    }
    /** Convert world-relative vertices between the actual render model-view/projection pairs.
     * Matrices include vanilla camera and bob transforms. Do not rotate view space twice. */
    static Vector3f between(Vector3f point,Matrix4f fromView,Matrix4f fromProjection,
                           Matrix4f toView,Matrix4f toProjection){
        // Double precision prevents cancellation at the distant end of a hitscan beam.
        var source=new org.joml.Matrix4d(fromProjection).mul(new org.joml.Matrix4d(fromView));
        var target=new org.joml.Matrix4d(toProjection).mul(new org.joml.Matrix4d(toView)).invert();
        var clip=source.transform(new org.joml.Vector4d(point.x,point.y,point.z,1));
        target.transform(clip);
        if(Math.abs(clip.w)<1e-10)return new Vector3f(Float.NaN);
        return new Vector3f((float)(clip.x/clip.w),(float)(clip.y/clip.w),(float)(clip.z/clip.w));
    }
    static Vector3f reproject(Vector3f position,Matrix4f source,Matrix4f target){
        return between(position,new Matrix4f(),source,new Matrix4f(),target);
    }
    static boolean aligned(net.minecraft.world.phys.Vec3 origin,net.minecraft.world.phys.Vec3 end,
                           net.minecraft.world.phys.Vec3 look){
        var dir=end.subtract(origin);
        return dir.lengthSqr()<.0001||dir.normalize().dot(look.normalize())>=.996194698; // five degrees
    }
}
