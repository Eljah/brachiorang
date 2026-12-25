package com.eljah.brachiorang;

import com.badlogic.gdx.math.Vector3;

/**
 * Kinematic brachiation, shared by WebXR and OpenXR.
 *
 * One fixed hand: freePalm = anchor + calibrated hand span. Body is the
 * midpoint of the two palms, lowered by the torso's hanging distance.
 * Two fixed hands: both anchors define the midpoint. No pulling spring.
 *
 * Span increments are measured in the tracking reference space (not
 * relative to the head). Only consecutive reliable poses contribute.
 * Losing sight of the supporting hand freezes its contribution, never
 * its button or the virtual anchor. Recovery does not teleport the body.
 */
public final class XrHands {
    public static final float ARM_SCALE=1.8f, HANG_DROP=1.40f, MAX_SPAN=3.60f;
    final World world;
    final boolean[] down=new boolean[2], known=new boolean[2], assist=new boolean[2];
    final boolean[] previousKnown=new boolean[2], havePose=new boolean[2], inputKnown=new boolean[2], foot=new boolean[2];
    final Vector3[] measured={new Vector3(),new Vector3()}, delta={new Vector3(),new Vector3()}, palms={new Vector3(),new Vector3()};
    final Vector3 head=new Vector3(), span=new Vector3(), previousBody=new Vector3();
    final Vector3 spanBias=new Vector3(), eyeOffset=new Vector3(0,.58f,0);
    private boolean biasKnown;
    final World.Hold[] candidate=new World.Hold[2];
    private int spanAnchor=-1;

    public XrHands(World world){this.world=world;begin();}
    /** A respawn/desktop attachment is temporary support until a real grip catches. */
    public void begin(){
        spanAnchor=-1;span.setZero();spanBias.setZero();biasKnown=false;eyeOffset.set(0,.58f,0);
        for(int s=0;s<2;s++){
            down[s]=known[s]=previousKnown[s]=havePose[s]=inputKnown[s]=foot[s]=false;
            assist[s]=world.grip[s]!=null;candidate[s]=null;delta[s].setZero();
        }
    }
    private static Vector3 chart(float x,float y,float z,Vector3 out){
        return out.set(-z*ARM_SCALE,y*ARM_SCALE,x*ARM_SCALE);
    }
    public void beginFrame(float hx,float hy,float hz){
        chart(hx,hy,hz,head);
        for(int s=0;s<2;s++){
            previousKnown[s]=known[s];known[s]=inputKnown[s]=foot[s]=false;delta[s].setZero();
        }
    }
    private static boolean finite(float f){return !Float.isNaN(f)&&!Float.isInfinite(f);}
    /** Positions and digital input are independent: a blind controller can still release. */
    public void sample(int side,float x,float y,float z,boolean tracked,boolean buttonsKnown,boolean pressed,boolean footPressed){
        inputKnown[side]=buttonsKnown;
        if(buttonsKnown)down[side]=pressed;
        foot[side]=footPressed;
        if(tracked&&finite(x)&&finite(y)&&finite(z)){
            Vector3 pose=chart(x,y,z,new Vector3());
            if(previousKnown[side])delta[side].set(pose).sub(measured[side]);
            measured[side].set(pose);known[side]=havePose[side]=true;
        }
    }
    private boolean fixed(int s){return world.grip[s]!=null&&!assist[s];}
    private int anchor(){return fixed(0)?(fixed(1)?2:0):(fixed(1)?1:-1);}
    private void freePalm(int s){
        if(havePose[s])palms[s].set(measured[s]).sub(head).add(world.body).add(eyeOffset);
        else palms[s].set(world.body).add(.52f,1.10f,s==0?-.47f:.47f);
    }
    private void midpoint(){
        world.body.set(palms[0]).add(palms[1]).scl(.5f).add(0,-HANG_DROP,0);
        if(world.floorAt(world.body.x,world.body.z))world.body.y=Math.max(World.BODY_HEIGHT,world.body.y);
        world.grounded=false;
    }
    /** Camera follows the same midpoint as the torso, with a head offset
     * calibrated from the real HMD and wrists at the first catch. */
    public Vector3 eyePosition(Vector3 out){return out.set(world.body).add(eyeOffset);}
    private void calibrateEye(){
        Vector3 eye=new Vector3();int count=0;
        for(int s=0;s<2;s++)if(known[s]){
            eye.add(new Vector3(palms[s]).add(head).sub(measured[s]));count++;
        }
        if(count==0)return;
        eyeOffset.set(eye.scl(1f/count)).sub(world.body);
        Vector3 horizontal=new Vector3(eyeOffset.x,0,eyeOffset.z).limit(.75f);
        eyeOffset.x=horizontal.x;eyeOffset.z=horizontal.z;
        eyeOffset.y=Math.max(.32f,Math.min(1.35f,eyeOffset.y));
    }
    private void solve(int a,boolean applyMotion,float dt){
        if(a<0){
            for(int s=0;s<2;s++)freePalm(s);
            spanAnchor=-1;biasKnown=false;
        }else if(a==2){
            for(int s=0;s<2;s++)palms[s].set(world.grip[s].p);
            spanAnchor=-1;biasKnown=false;midpoint();
        }else{
            int free=1-a;
            // Recalibrate on handover, using the two CURRENT virtual palms;
            // the released wrist starts where its old anchor was, not at a
            // new position dictated by a slightly different physical span.
            if(spanAnchor!=a){
                span.set(palms[free]).sub(world.grip[a].p);
                spanAnchor=a;biasKnown=havePose[a]&&havePose[free];
                if(biasKnown)spanBias.set(span).sub(measured[free]).add(measured[a]);
            }else if(applyMotion){
                // Each tracked controller contributes independently. A blind
                // free hand must NOT stop the still-tracked rear hand's stroke.
                span.add(delta[free]).sub(delta[a]);
                if(known[free]&&known[a]){
                    if(!biasKnown){
                        spanBias.set(span).sub(measured[free]).add(measured[a]);biasKnown=true;
                    }else if(previousKnown[free]&&previousKnown[a]){
                        // On recovery the first new pose supplies no delta.
                        // Restore the calibrated separation smoothly afterwards,
                        // instead of permanently leaving a wrist at a stale pose.
                        Vector3 expected=new Vector3(measured[free]).sub(measured[a]).add(spanBias);
                        span.add(expected.sub(span).limit(2.0f*Math.max(0,dt)));
                    }
                }
            }
            palms[a].set(world.grip[a].p);
            palms[free].set(span).limit(MAX_SPAN).add(palms[a]);
            midpoint();
        }
    }
    private void candidates(){
        for(int s=0;s<2;s++)candidate[s]=known[s]&&!fixed(s)?world.xrCandidate(s,palms[s]):null;
    }
    /** Evaluate BOTH controllers in one frame, catch before release, then update both eyes. */
    public void finish(float dt){
        int before=anchor();
        previousBody.set(world.body);
        world.tick(dt,before>=0);
        if(before<0)eyeOffset.lerp(new Vector3(0,.58f,0),Math.min(1f,Math.max(0,dt)*4f));
        if(world.lost||world.finished){if(before<0)solve(before,false,dt);candidates();return;}
        solve(before,true,dt);candidates();
        for(int s=0;s<2;s++){
            if(!fixed(s)&&known[s]&&inputKnown[s]&&down[s]&&world.attachXr(s,candidate[s])){
                int other=1-s;
                boolean first=before<0&&!fixed(other);
                assist[s]=false;
                if(first){
                    // First contact aligns the whole wrist coordinate frame to
                    // the fixed anchor, retaining the real two-hand separation.
                    palms[other].add(new Vector3(world.grip[s].p).sub(palms[s]));
                }
                palms[s].set(world.grip[s].p);
                if(assist[other]){world.release(other);assist[other]=false;}
                // A second grab can never take the very same anchor.
                if(candidate[other]==world.grip[s])candidate[other]=null;
            }
        }
        // Resolve the new geometry before releasing anything: the new front
        // anchor stays fixed and the old hand can be released in this frame.
        int caught=anchor();
        if(caught>=0){solve(caught,false,dt);if(before<0)calibrateEye();}
        if(caught>=0){
            // Frame velocity is used only when the last hand lets go. The
            // transport velocity is added by World.release(), not twice.
            if(dt>0)world.xrVelocity(previousBody,dt);
        }
        for(int s=0;s<2;s++)if(fixed(s)&&inputKnown[s]&&!down[s])world.release(s);
        int after=anchor();
        if(after>=0)solve(after,false,dt);
        else if(caught>=0){spanAnchor=-1;} // never move the body on last release
        candidates();
        for(int s=0;s<2;s++)if(foot[s])world.foot(s);
    }
    public boolean visible(int side){return known[side]||anchor()>=0;}
    public int state(int side){
        if(fixed(side))return 2;
        return known[side]&&candidate[side]!=null?1:0;
    }
    public String label(int side){
        String state=fixed(side)?"ATTACHED":candidate[side]!=null?"IN REACH":assist[side]?"START SUPPORT":"FREE";
        return state+" / "+(down[side]?"GRIP ON":"GRIP OFF")+(known[side]?"":" / OCCLUDED")+(inputKnown[side]?"":" / NO INPUT");
    }
}
