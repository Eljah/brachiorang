package com.eljah.brachiorang;
import com.badlogic.gdx.math.*;
/** Longitude/latitude in metres on the inside of a spherical shell. The local world
 * uses (arc-east, altitude outward, arc-north); physics works in this chart. */
public final class Shell {
    private Shell(){}
    public static Vector3 point(Vector3 local,Vector3 out){
        // LibGDX's fast trig lookup table quantizes angles. At R=1200m
        // that quantization is centimetres to decimetres of VR camera jitter.
        double longitude=(double)local.x/World.RADIUS, latitude=(double)local.z/World.RADIUS, r=(double)World.RADIUS+local.y;
        double c=Math.cos(latitude);
        return out.set((float)(r*Math.sin(longitude)*c),(float)(r*Math.cos(longitude)*c-World.RADIUS),(float)(r*Math.sin(latitude)));
    }
    public static Quaternion orientation(float x,float z,Quaternion out){
        return out.setFromAxisRad(Vector3.Z,-x/World.RADIUS).mul(new Quaternion().setFromAxisRad(Vector3.X,z/World.RADIUS));
    }
    /** Local tangent affine transform used for a headset and its two eyes. */
    public static Matrix4 tangent(float x,float z,Matrix4 out){
        Quaternion q=orientation(x,z,new Quaternion());
        Vector3 target=point(new Vector3(x,0,z),new Vector3());
        target.sub(new Vector3(x,0,z).rot(new Matrix4(q)));
        return out.set(target,q,new Vector3(1,1,1));
    }
    public static Vector3 inward(Vector3 position,Vector3 out){return out.set(World.SUN).sub(position).nor();}
}
