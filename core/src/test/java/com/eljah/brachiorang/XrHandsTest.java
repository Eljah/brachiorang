package com.eljah.brachiorang;

import com.badlogic.gdx.math.Vector3;
import org.junit.Test;
import static org.junit.Assert.*;

public class XrHandsTest {
    private static final float DT=1f/72, EPS=.003f;
    /** Actual reference-space position of each simulated controller, in metres. */
    private static final class Trace {
        final World w=new World();
        final XrHands xr=new XrHands(w);
        final Vector3 head=new Vector3(.2f,1.63f,-.1f);
        final Vector3[] pos={new Vector3(),new Vector3()};
        final boolean[] grip={false,false},tracked={true,true},input={true,true};
        Trace(){
            aim(0,new Vector3(1.15f,World.CEILING,-.56f));
            aim(1,new Vector3(1.15f,World.CEILING,.56f));
        }
        void aim(int side,Vector3 target){
            Vector3 d=new Vector3(target).sub(w.body);
            float k=XrHands.ARM_SCALE;
            pos[side].set(head.x+d.z/k,head.y+(d.y-.58f)/k,head.z-d.x/k);
        }
        void move(int side,Vector3 worldDelta){
            float k=XrHands.ARM_SCALE;
            pos[side].add(worldDelta.z/k,worldDelta.y/k,-worldDelta.x/k);
        }
        void frame(){frame(false);}
        void frame(boolean reversed){
            xr.beginFrame(head.x,head.y,head.z);
            for(int i=0;i<2;i++){
                int s=reversed?1-i:i;Vector3 p=pos[s];
                xr.sample(s,p.x,p.y,p.z,tracked[s],input[s],grip[s],false);
            }
            xr.finish(DT);
        }
        void startRight(){grip[1]=true;frame();assertSame(hold(w,1,1),w.grip[1]);assertNull(w.grip[0]);}
        void extendTo(int free,Vector3 target,boolean moveBoth){
            Vector3 d=new Vector3(target).sub(xr.palms[free]);
            if(moveBoth){move(free,new Vector3(d).scl(.5f));move(1-free,new Vector3(d).scl(-.5f));}
            else move(free,d);
            frame();
        }
        void midpoint(){
            Vector3 mid=new Vector3(xr.palms[0]).add(xr.palms[1]).scl(.5f);
            assertEquals(mid.x,w.body.x,EPS);assertEquals(mid.z,w.body.z,EPS);
            float y=mid.y-XrHands.HANG_DROP;
            if(w.floorAt(mid.x,mid.z))y=Math.max(y,World.BODY_HEIGHT);
            assertEquals(y,w.body.y,EPS);
        }
    }
    private static World.Hold hold(World w,int row,int side){
        for(World.Hold h:w.holds)if(!h.moving&&h.side==side&&Math.abs(h.p.x-row*1.15f)<.01f)return h;
        throw new AssertionError("Missing hold");
    }
    private static void vec(Vector3 a,Vector3 b){assertEquals(a.x,b.x,EPS);assertEquals(a.y,b.y,EPS);assertEquals(a.z,b.z,EPS);}

    @Test public void onlyMovingTheFreeHandMovesTheBodyHalfAsFar(){
        Trace t=new Trace();t.startRight();
        World.Hold anchor=t.w.grip[1];Vector3 fixed=new Vector3(anchor.p),start=new Vector3(t.w.body),left=new Vector3(t.xr.palms[0]);
        t.move(0,new Vector3(.8f,.2f,-.1f));t.frame();
        assertSame(anchor,t.w.grip[1]);vec(fixed,t.xr.palms[1]);
        vec(new Vector3(left).add(.8f,.2f,-.1f),t.xr.palms[0]);
        assertEquals(.40f,t.w.body.x-start.x,EPS);t.midpoint();
        // No spring or drift after physical motion stops.
        Vector3 still=new Vector3(t.w.body);
        for(int i=0;i<150;i++)t.frame();
        vec(still,t.w.body);
    }
    @Test public void spreadingBothControllersMovesTheBodyByHalfTheChangeInSpan(){
        Trace t=new Trace();t.startRight();
        float x=t.w.body.x;Vector3 anchor=new Vector3(t.xr.palms[1]);
        t.move(1,new Vector3(-.4f,0,0));t.move(0,new Vector3(.6f,0,0));t.frame();
        assertEquals(x+.5f,t.w.body.x,EPS);vec(anchor,t.xr.palms[1]);t.midpoint();
        // Merely changing head pose cannot change the span in room space.
        Vector3 old=new Vector3(t.w.body);t.head.add(.25f,.05f,.1f);t.frame();vec(old,t.w.body);
    }
    @Test public void sixAlternatingReachesAreKinematicAndDoNotRequirePullingTheFrontHandBack(){
        Trace t=new Trace();t.startRight();float start=t.w.body.x;int rear=1;
        for(int row=2;row<=7;row++){
            int front=1-rear;World.Hold old=t.w.grip[rear],next=hold(t.w,row,front);
            Vector3 fixed=new Vector3(old.p),before=new Vector3(t.w.body),delta=new Vector3(next.p).sub(t.xr.palms[front]);
            t.extendTo(front,next.p,true);
            assertSame(old,t.w.grip[rear]);assertNull(t.w.grip[front]);
            vec(fixed,t.xr.palms[rear]);vec(next.p,t.xr.palms[front]);
            assertEquals(before.x+delta.x*.5f,t.w.body.x,EPS);t.midpoint();
            // Catch without releasing rear, even when physical controller order is reversed.
            t.grip[front]=true;t.frame(row%2==0);
            assertSame(next,t.w.grip[front]);assertSame(old,t.w.grip[rear]);t.midpoint();
            Vector3 two=new Vector3(t.w.body);
            t.grip[rear]=false;t.frame(row%2!=0);
            assertNull(t.w.grip[rear]);assertSame(next,t.w.grip[front]);vec(two,t.w.body);
            vec(fixed,t.xr.palms[rear]);t.midpoint();assertFalse(t.w.lost);
            rear=front;
        }
        assertTrue(t.w.body.x>start+6f);assertEquals(2,t.w.training);
    }
    @Test public void catchAndReleaseInSameFrameIsIndependentOfSamplingOrder(){
        for(boolean reverse:new boolean[]{false,true}){
            Trace t=new Trace();t.startRight();World.Hold next=hold(t.w,2,0);
            t.extendTo(0,next.p,false);
            t.grip[0]=true;t.grip[1]=false;t.frame(reverse);
            assertSame(next,t.w.grip[0]);assertNull(t.w.grip[1]);t.midpoint();
        }
    }
    @Test public void bothHandsRemainFixedDespitePhysicalMovement(){
        Trace t=new Trace();t.startRight();t.extendTo(0,hold(t.w,2,0).p,false);
        t.grip[0]=true;t.frame();Vector3 body=new Vector3(t.w.body),l=new Vector3(t.xr.palms[0]),r=new Vector3(t.xr.palms[1]);
        t.move(0,new Vector3(.3f,-.5f,.2f));t.move(1,new Vector3(-.4f,.1f,-.2f));
        for(int i=0;i<20;i++)t.frame();
        vec(l,t.xr.palms[0]);vec(r,t.xr.palms[1]);vec(body,t.w.body);t.midpoint();
    }
    @Test public void rearHandHiddenStillAnchorsAndAcceptsButtons(){
        Trace t=new Trace();t.startRight();
        World.Hold old=t.w.grip[1];float start=t.w.body.x;
        t.tracked[1]=false;t.move(0,new Vector3(.8f,0,0));t.frame();
        assertFalse(t.xr.known[1]);assertSame(old,t.w.grip[1]);assertEquals(2,t.xr.state(1));
        assertEquals(start+.4f,t.w.body.x,EPS);t.midpoint();
        // Reacquisition far from the last measured pose is not a teleport.
        Vector3 body=new Vector3(t.w.body);t.move(1,new Vector3(-1.3f,0,0));t.tracked[1]=true;t.frame();vec(body,t.w.body);
        t.tracked[1]=false;t.extendTo(0,hold(t.w,2,0).p,false);t.grip[0]=true;t.frame();
        assertSame(hold(t.w,2,0),t.w.grip[0]);assertSame(old,t.w.grip[1]);
        t.grip[1]=false;t.frame();assertNull(t.w.grip[1]);assertNotNull(t.w.grip[0]);
    }
    @Test public void lostButtonsDoNotReleaseAndBlindFreeHandCannotCatch(){
        Trace t=new Trace();t.startRight();World.Hold old=t.w.grip[1];
        t.input[1]=false;t.tracked[1]=false;t.grip[1]=false;t.frame();
        assertSame(old,t.w.grip[1]);
        t.tracked[0]=false;t.grip[0]=true;t.move(0,new Vector3(1.15f,0,0));t.frame();assertNull(t.w.grip[0]);
        t.input[1]=true;t.frame();assertNull(t.w.grip[1]);
    }
    @Test public void holdingBeforeContactCatchesAndEitherHandCanUseEitherRow(){
        Trace t=new Trace();t.startRight();World.Hold next=hold(t.w,2,1);
        t.extendTo(0,new Vector3(next.p).add(0,-1.1f,0),false);
        t.grip[0]=true;t.frame();assertNull(t.w.grip[0]);
        t.extendTo(0,next.p,false);assertSame(next,t.w.grip[0]);assertSame(hold(t.w,1,1),t.w.grip[1]);
    }
    @Test public void releasingBothFallsToFloorAndCanReachUpAgain(){
        Trace t=new Trace();t.startRight();t.frame();
        t.grip[1]=false;t.frame();
        for(int i=0;i<130;i++)t.frame();
        assertTrue(t.w.grounded);assertNull(t.w.grip[1]);
        World.Hold target=hold(t.w,1,0);
        t.aim(0,target.p);t.grip[0]=true;t.frame();
        assertSame(target,t.w.grip[0]);t.midpoint();
    }
    @Test public void stationaryControllersStayAttachedToMovingVehicle(){
        Trace t=new Trace();t.w.releaseBoth();t.w.body.set(t.w.rideX,2,0);t.xr.begin();
        World.Hold target=t.w.holds.get(t.w.holds.size()-1);
        t.aim(1,target.p);t.aim(0,new Vector3(target.p).add(0,0,-1.12f));t.grip[1]=true;t.frame();
        assertSame(target,t.w.grip[1]);float initial=t.w.body.x,ax=target.p.x;
        for(int i=0;i<180;i++)t.frame();
        assertEquals(target.p.x-ax,t.w.body.x-initial,EPS);vec(target.p,t.xr.palms[1]);t.midpoint();
    }
}
