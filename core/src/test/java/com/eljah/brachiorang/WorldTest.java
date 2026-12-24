package com.eljah.brachiorang;
import org.junit.Test;
import static org.junit.Assert.*;
public class WorldTest {
 @Test public void alternatingGripsAdvanceAndRetainOtherHand(){
  World w=new World(); World.Hold first=w.grip[0]; assertNotNull(first);
  assertTrue(w.swing(1));assertSame(first,w.grip[0]);
  for(int i=0;i<100;i++)w.tick(.016f); assertTrue(w.swing(0));
  assertNotNull(w.grip[1]); assertEquals(2,w.training);
  for(int i=0;i<100;i++)w.tick(.016f);assertTrue(w.body.x>1.5f);
 }
 @Test public void floorAndVoidAreDifferent(){
  World w=new World();w.releaseBoth();for(int i=0;i<100;i++)w.tick(.016f);assertTrue(w.grounded);
  w.body.set(53,2,0);w.releaseBoth();for(int i=0;i<300;i++)w.tick(.016f);assertTrue(w.lost);
  w.respawn();assertFalse(w.lost);assertNotNull(w.grip[0]);
 }
 @Test public void footCargoAndDelivery(){
  World w=new World();w.training=6;w.body.x=3;w.foot(0);assertTrue(w.cargo[0]);w.foot(0);assertEquals(0,w.taskIndex);
  w.body.x=6;w.foot(0);assertEquals(1,w.taskIndex);assertFalse(w.cargo[0]);
 }
 @Test public void rockingRequiresActualMotion(){
  World w=new World();w.training=6;w.taskIndex=1;w.body.set(5,World.BODY_HEIGHT,0);w.releaseBoth();w.grounded=true;w.foot(1);w.body.x=6;
  w.foot(1);assertEquals(1,w.taskIndex);
  for(int i=0;i<20;i++)w.step(.12f,.1f);
  w.foot(1);assertEquals(2,w.taskIndex);
 }
 @Test public void monorailAndLiftHaveMovingHolds(){
  World w=new World();World.Hold lift=null,rail=null;
  for(World.Hold h:w.holds){if(h.vehicle==2)rail=h;if(h.vehicle==3)lift=h;}
  assertNotNull(lift);assertNotNull(rail);float y=lift.p.y,x=rail.p.x;
  for(int i=0;i<100;i++)w.tick(.016f);assertTrue(lift.p.y>y);assertTrue(rail.p.x>x);
 }
 @Test public void cableMovesAttachedPlayer(){
  World w=new World();World.Hold moving=w.holds.get(w.holds.size()-2);w.body.set(moving.p.x,2,0);w.grip[0]=moving;w.grip[1]=null;
  float x=w.body.x;for(int i=0;i<180;i++)w.tick(.016f);assertTrue(w.body.x>x+1);
 }
}
