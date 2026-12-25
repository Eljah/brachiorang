package com.eljah.brachiorang;

import com.badlogic.gdx.math.Vector3;
import org.junit.Test;
import static org.junit.Assert.*;

public class XrHandsTest {
    // Feed reference-space poses (metres), just as WebXR sends them to the game.
    private static final float HX=.2f, HY=1.63f, HZ=-.1f;
    private static int offset(XrHands xr,int side,float x,float y,float z,boolean press){
        float scale=XrHands.ARM_SCALE;
        return xr.sample(side,HX,HY,HZ,HX+z/scale,HY+(y-.58f)/scale,HZ-x/scale,press,false);
    }
    private static int at(XrHands xr,int side,Vector3 p,boolean press){
        Vector3 d=new Vector3(p).sub(xr.world.body);
        return offset(xr,side,d.x,d.y,d.z,press);
    }
    private static World.Hold hold(World w,int row,int side){
        for(World.Hold h:w.holds)if(!h.moving&&h.side==side&&Math.abs(h.p.x-row*1.15f)<.01f)return h;
        throw new AssertionError("Missing hold");
    }
    private static void settle(XrHands xr,int side,float x,float y,float z){
        for(int i=0;i<85;i++){
            offset(xr,side,x,y,z,true);
            xr.world.tick(1f/72);xr.refresh();
        }
    }
    @Test public void holdingButtonBeforeContactEventuallyLatches(){
        World w=new World();XrHands xr=new XrHands(w);
        assertEquals(0,offset(xr,1,0,0,0,true));assertNull(w.grip[1]);
        World.Hold target=hold(w,2,1);
        assertEquals(1,at(xr,1,target.p,false));
        // Squeeze early, keep squeezing while raising the controller.
        offset(xr,1,0,0,0,true);
        assertEquals(2,at(xr,1,target.p,true));assertSame(target,w.grip[1]);
        assertNull("Initial support is replaced by the first actual grip",w.grip[0]);
        for(int i=0;i<10;i++)assertEquals(2,offset(xr,1,.1f,1.4f,.5f,true));
        assertSame(target,w.grip[1]);
    }
    @Test public void eitherHandCanGrabEitherRowButCannotStealAnAnchor(){
        World w=new World();XrHands xr=new XrHands(w);World.Hold old=w.grip[0];
        assertEquals(2,at(xr,0,old.p,true));
        assertNotEquals(2,at(xr,1,old.p,true));assertSame(old,w.grip[0]);
        World.Hold cross=hold(w,2,0);
        assertEquals(2,at(xr,1,cross.p,true));assertSame(cross,w.grip[1]);
        assertSame(old,w.grip[0]);
        offset(xr,0,0,0,0,false);assertNull(w.grip[0]);assertSame(cross,w.grip[1]);
        offset(xr,1,0,0,0,true);assertSame(cross,w.grip[1]);
        offset(xr,1,0,0,0,false);assertNull(w.grip[1]);
    }
    @Test public void physicalControllerTraceAdvancesOverSixConsecutiveTransfers(){
        World w=new World();XrHands xr=new XrHands(w);
        World.Hold first=w.grip[0];assertEquals(2,at(xr,0,first.p,true));
        float start=w.body.x;int rear=0;
        for(int row=2;row<=7;row++){
            int front=1-rear;World.Hold old=w.grip[rear],next=hold(w,row,front);
            // Free hand approaches with squeeze already held, rear hand never releases.
            offset(xr,front,0,.2f,0,true);
            assertEquals("row "+row+" body "+w.body,2,at(xr,front,next.p,true));
            assertSame(old,w.grip[rear]);assertSame(next,w.grip[front]);
            // Release rear hand ONLY after catching the forward hand.
            offset(xr,rear,0,.2f,0,false);
            assertNull(w.grip[rear]);assertSame(next,w.grip[front]);
            // Pull the physical forward controller backward, leaving the anchor fixed.
            settle(xr,front,-.35f,1.35f,front==0?-.40f:.40f);
            assertFalse(w.lost);assertSame(next,w.grip[front]);
            assertTrue("Body should advance with the stroke: "+w.body,w.body.x>next.p.x-.18f);
            rear=front;
        }
        assertTrue(w.body.x>start+6f);assertEquals(2,w.training);
    }
    @Test public void missingTrackingRetainsAnchorAndCanReleaseOnRecovery(){
        World w=new World();XrHands xr=new XrHands(w);
        World.Hold left=w.grip[0];at(xr,0,left.p,true);
        World.Hold right=hold(w,2,1);at(xr,1,right.p,true);
        xr.missing(0);w.tick(.05f);
        assertFalse(xr.known[0]);assertSame(left,w.grip[0]);assertSame(right,w.grip[1]);
        offset(xr,0,0,0,0,false);assertNull(w.grip[0]);assertSame(right,w.grip[1]);
    }
    @Test public void canReattachFromFloorWithRaisedPhysicalController(){
        World w=new World();XrHands xr=new XrHands(w);
        at(xr,0,w.grip[0].p,true);
        offset(xr,0,0,0,0,false);
        for(int i=0;i<100;i++)w.tick(.016f);
        assertTrue(w.grounded);
        // Controller about 75 cm over the player's real head.
        World.Hold target=hold(w,1,0);
        assertEquals(2,offset(xr,0,target.p.x-w.body.x,.58f+.75f*XrHands.ARM_SCALE,target.p.z-w.body.z,true));
        assertSame(target,w.grip[0]);
    }
}
