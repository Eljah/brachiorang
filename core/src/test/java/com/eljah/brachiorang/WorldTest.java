package com.eljah.brachiorang;
import org.junit.Test;
import com.badlogic.gdx.math.Vector3;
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
  w.body.x=6;w.foot(0);assertEquals(0,w.taskIndex);assertFalse(w.cargo[0]);
  for(int i=0;i<4;i++)w.foot(0);assertEquals(1,w.taskIndex);assertEquals(1f,w.household.fed,.001f);
 }
 @Test public void radialGravityAndShellGeometry(){
  Vector3 p=Shell.point(new Vector3(480,3,120),new Vector3());
  assertEquals(World.RADIUS+3,p.dst(World.SUN),.005f);
  Vector3 down=Shell.inward(p,new Vector3());assertEquals(1,down.len(),.001f);
  assertTrue(down.dot(new Vector3(p).sub(World.SUN))<0);
 }
 @Test public void constraintsAndIndependentRelease(){
  World w=new World();assertTrue(w.swing(1));World.Hold right=w.grip[1];
  for(int i=0;i<240;i++)w.tick(.009f);
  for(int s=0;s<2;s++)assertTrue(new Vector3(w.body).add(0,.28f,s==0?-.44f:.44f).dst(w.grip[s].p)<=World.ARM_LIMIT+.015f);
  w.release(0);assertSame(right,w.grip[1]);
  w.velocity.x=1;w.release(1);assertEquals(1,w.velocity.x,.01f);
 }
 @Test public void twoFeetDoNotDuplicateSingleItem(){
  World w=new World();w.training=6;w.body.x=3;w.foot(0);w.foot(1);
  assertTrue(w.cargo[0]);assertFalse(w.cargo[1]);
 }
 @Test public void breadRequiresTravel(){
  World w=new World();w.training=6;w.taskIndex=7;w.body.x=68;w.foot(0);assertFalse(w.cargo[0]);
  w.household.cableCrossed=true;w.foot(0);assertTrue(w.cargo[0]);
 }
 @Test public void householdProgressPersists(){
  Household h=new Household();h.delivered(3);for(int i=0;i<100;i++)h.tick(.1f);assertTrue(h.stoveTemperature>12);
  h.delivered(4);assertEquals(20,h.pension);h.completed(4);assertTrue(h.telephonePaid);assertEquals(0,h.pension);
  h.delivered(6);h.delivered(6);h.completed(6);assertEquals(2,h.juice);assertEquals(0,h.fruit);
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
