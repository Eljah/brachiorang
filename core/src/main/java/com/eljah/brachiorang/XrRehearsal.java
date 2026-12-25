package com.eljah.brachiorang;

/** Deterministic, continuous two-controller trace in REAL reference-space metres.
 * Replayed by the actual XR renderer and by regression tests (not a separate game).
 */
public final class XrRehearsal {
    public static final int NORMAL=1, FREE_OCCLUDED=2, REAR_OCCLUDED=3;
    public static final float DURATION=8.3f, HEAD_Y=1.63f;
    public static final class Hand {
        public float x,y,z;
        public boolean tracked,grip;
    }
    private XrRehearsal(){}
    private static float ramp(float t,float from,float to){
        float x=Math.max(0,Math.min(1,(t-from)/(to-from)));
        return x*x*(3-2*x);
    }
    public static Hand hand(float time,int side,int scenario,Hand out){
        float first=ramp(time,.8f,2.8f),second=ramp(time,4.3f,6.3f);
        out.x=side==0?-.31f:.31f;out.y=HEAD_Y+.60f;
        float step=1.15f/XrHands.ARM_SCALE;
        // Right really passes behind the HMD in the first reach, rather
        // than merely returning to the vertical line above the head.
        float rearBack=.45f,frontForward=step-rearBack;
        out.z=-.20f+(side==1?rearBack:-frontForward)*first+(side==1?-step:step)*second;
        out.grip=side==0?time>=3.25f&&time<7.3f:time<3.75f||time>=6.8f;
        out.tracked=!(time>1.15f&&time<2.15f&&((scenario==FREE_OCCLUDED&&side==0)||(scenario==REAR_OCCLUDED&&side==1)));
        return out;
    }
}
