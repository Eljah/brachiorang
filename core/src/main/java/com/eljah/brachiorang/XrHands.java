package com.eljah.brachiorang;

import com.badlogic.gdx.math.Vector3;

/** Shared physical hand input for browser WebXR and native OpenXR. */
public final class XrHands {
    public static final float ARM_SCALE=1.8f;
    final World world;
    final boolean[] down=new boolean[2], known=new boolean[2], assist=new boolean[2];
    final Vector3[] offsets={new Vector3(),new Vector3()}, palms={new Vector3(),new Vector3()};
    final World.Hold[] candidate=new World.Hold[2];

    public XrHands(World world){this.world=world;begin();}
    /** A respawn/desktop attachment is temporary support until a real grip catches. */
    public void begin(){
        world.clearPulls();
        for(int s=0;s<2;s++){down[s]=known[s]=false;assist[s]=world.grip[s]!=null;candidate[s]=null;}
    }
    /** The reference-space forward (-Z) points along the district (+X). */
    public static Vector3 offset(float hx,float hy,float hz,float x,float y,float z,Vector3 out){
        return out.set(-(z-hz)*ARM_SCALE,.58f+(y-hy)*ARM_SCALE,(x-hx)*ARM_SCALE);
    }
    public int sample(int side,float hx,float hy,float hz,float x,float y,float z,boolean pressed,boolean footPressed){
        known[side]=true;
        offset(hx,hy,hz,x,y,z,offsets[side]);
        palms[side].set(world.body).add(offsets[side]);
        candidate[side]=world.xrCandidate(side,palms[side]);
        if(pressed){
            // Level-triggered: squeezing before reaching must work on a later frame.
            if((world.grip[side]==null||assist[side])&&world.attachXr(side,candidate[side])){
                assist[side]=false;
                // Never let go of a controller-owned anchor. Only remove spawn support.
                int other=1-side;
                if(assist[other]){world.release(other);assist[other]=false;}
            }
        }else if(down[side]&&!assist[side])world.release(side);
        down[side]=pressed;
        if(pressed&&!assist[side]&&world.grip[side]!=null)world.pull(side,palms[side]);
        else world.stopPull(side);
        if(footPressed)world.foot(side);
        return state(side);
    }
    /** Absent/occluded controller: keep its fixed anchor, but do not pull on a stale pose. */
    public void missing(int side){known[side]=false;candidate[side]=null;world.stopPull(side);}
    /** Rebase visual palms after physics has moved the body. */
    public void refresh(){
        for(int s=0;s<2;s++)if(known[s]){
            palms[s].set(world.body).add(offsets[s]);
            candidate[s]=world.xrCandidate(s,palms[s]);
        }
    }
    public int state(int side){
        if(world.grip[side]!=null&&!assist[side])return 2;
        return known[side]&&candidate[side]!=null?1:0;
    }
    public String label(int side){
        String state=!known[side]?"NO TRACKING":world.grip[side]!=null&&!assist[side]?"ATTACHED":candidate[side]!=null?"IN REACH":assist[side]?"START SUPPORT":"FREE";
        return state+" / "+(down[side]?"GRIP ON":"GRIP OFF");
    }
}
