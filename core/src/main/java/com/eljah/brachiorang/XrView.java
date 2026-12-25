package com.eljah.brachiorang;

import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector3;

/** One camera mapping for real XR and the repeatable desktop/browser rehearsal. */
public final class XrView {
    private XrView(){}
    public static Matrix4 inverse(World w,Vector3 eye,float hx,float hy,float hz,Matrix4 out){
        Matrix4 chart=new Matrix4().translate(eye.x,eye.y-hy,eye.z)
            .rotate(Vector3.Y,-90).translate(-hx,0,-hz);
        return out.set(Shell.tangent(w.body.x,w.body.z,new Matrix4()).mul(chart)).inv();
    }
    public static String direction(Vector3 palm,Matrix4 view,Matrix4 projection){
        Vector3 p=Shell.point(palm,new Vector3()).mul(view);
        if(p.z>=-.06f)return "BEHIND";
        p.prj(projection);
        if(Math.abs(p.x)<=1f&&Math.abs(p.y)<=1f)return "IN VIEW";
        if(Math.abs(p.y)>=Math.abs(p.x))return p.y>0?"LOOK UP":"LOOK DOWN";
        return p.x<0?"LOOK LEFT":"LOOK RIGHT";
    }
}
