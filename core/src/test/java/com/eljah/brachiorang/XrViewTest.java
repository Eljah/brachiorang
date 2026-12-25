package com.eljah.brachiorang;

import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.GdxNativesLoader;
import org.junit.BeforeClass;
import org.junit.Test;
import static org.junit.Assert.*;

public class XrViewTest {
    private static final float DT=1f/72, EPS=.004f;
    @BeforeClass public static void natives(){GdxNativesLoader.load();}
    /** Uses the exact rehearsal trace and the exact matrix mapping used for each VR eye. */
    private static final class Simulation {
        final World w=new World();final XrHands xr=new XrHands(w);
        final XrRehearsal.Hand h=new XrRehearsal.Hand();
        final Matrix4 projection=new Matrix4().setToProjection(.06f,3500,90f,1);
        final Vector3 eye=new Vector3();
        final int scenario;
        Simulation(int scenario){this.scenario=scenario;}
        void frame(float t){
            xr.beginFrame(0,XrRehearsal.HEAD_Y,0);
            for(int s=0;s<2;s++){
                XrRehearsal.hand(t,s,scenario,h);
                xr.sample(s,h.x,h.y,h.z,h.tracked,true,h.grip,false);
            }
            xr.finish(DT);
        }
        Matrix4 view(float pitch){
            return new Matrix4().translate(0,XrRehearsal.HEAD_Y,0).rotate(Vector3.X,pitch).inv()
                .mul(XrView.inverse(w,xr.eyePosition(eye),0,XrRehearsal.HEAD_Y,0,new Matrix4()));
        }
        Vector3 cameraSpace(int s,float pitch){
            return Shell.point(xr.palms[s],new Vector3()).mul(view(pitch));
        }
    }
    @Test public void shellDoesNotQuantizeSmallMovementsAtPlanetRadius(){
        Vector3 a=Shell.point(new Vector3(1.15f,3,0),new Vector3());
        for(int i=1;i<=300;i++){
            Vector3 b=Shell.point(new Vector3(1.15f+.005f*i,3,0),new Vector3());
            assertEquals("5 mm chart step must be smooth",.005f*300.75f/300f,b.dst(a),.00003f);
            a=b;
        }
    }
    @Test public void fixedRightHandLeavesForwardViewWhileLeftEnters(){
        Simulation s=new Simulation(XrRehearsal.NORMAL);s.frame(0);
        assertNotNull(s.w.grip[1]);assertNull(s.w.grip[0]);
        Vector3 fixed=new Vector3(s.xr.palms[1]);float start=s.w.body.x;
        float previous=s.w.body.x;
        for(int i=1;i<=216;i++){
            s.frame(i*DT);
            assertEquals(fixed.x,s.xr.palms[1].x,EPS);
            assertEquals(fixed.y,s.xr.palms[1].y,EPS);
            assertTrue("smooth forward camera movement",s.w.body.x>=previous-EPS);
            assertTrue("no large frame jump",s.w.body.x-previous<.02f);
            previous=s.w.body.x;
        }
        assertEquals(.575f,s.w.body.x-start,EPS);
        // For horizontal gaze, the rear wrist is geometrically BEHIND the eye.
        assertTrue(s.cameraSpace(1,0).z>0);
        // Look ahead and up: the free wrist is inside the headset's
        // approximate 90-degree frustum, unlike the rear wrist.
        assertEquals("IN VIEW",XrView.direction(s.xr.palms[0],s.view(45),s.projection));
        assertNotEquals("IN VIEW",XrView.direction(s.xr.palms[1],s.view(45),s.projection));
        // Reproduce the low-forward-reach / near-vertical-gaze case:
        // wrist is still moving in the world, but exits the bottom of view.
        s.xr.beginFrame(0,XrRehearsal.HEAD_Y,0);
        for(int side=0;side<2;side++){
            XrRehearsal.hand(3f,side,1,s.h);
            s.xr.sample(side,s.h.x,s.h.y-(side==0?.55f:0),s.h.z,true,true,s.h.grip,false);
        }
        s.xr.finish(DT);
        assertEquals("LOOK DOWN",XrView.direction(s.xr.palms[0],s.view(85),s.projection));
        assertTrue(s.xr.visible(0));
    }
    @Test public void eitherOccludedHandStillAllowsVisibleHandToMoveBody(){
        for(int scenario:new int[]{XrRehearsal.FREE_OCCLUDED,XrRehearsal.REAR_OCCLUDED}){
            Simulation s=new Simulation(scenario);s.frame(0);
            for(int i=1;i<=88;i++)s.frame(i*DT);
            float before=s.w.body.x;boolean freeLost=scenario==XrRehearsal.FREE_OCCLUDED;
            assertFalse(s.xr.known[freeLost?0:1]);assertTrue(s.xr.visible(0));
            for(int i=89;i<=152;i++)s.frame(i*DT);
            assertTrue("occlusion must not freeze the other hand: "+scenario,s.w.body.x>before+.06f);
            float last=s.w.body.x;s.frame(153*DT);s.frame(154*DT);s.frame(155*DT);
            assertTrue("restore without teleport",Math.abs(s.w.body.x-last)<.1f);
            for(int i=156;i<=216;i++)s.frame(i*DT);
            assertEquals(1.725f,s.w.body.x,.08f);
            assertNotNull(s.w.grip[1]);
        }
    }
    @Test public void rehearsalCompletesTwoRealHandoversInAllScenarios(){
        for(int scenario=1;scenario<=3;scenario++){
            Simulation s=new Simulation(scenario);
            for(int i=0;i<=590;i++)s.frame(i*DT);
            assertEquals("scenario "+scenario,2,s.w.training);assertNotNull(s.w.grip[1]);assertNull(s.w.grip[0]);assertFalse(s.w.lost);
            assertTrue("forward movement "+s.w.body.x,s.w.body.x>2.75f);
        }
    }
}
