package com.eljah.brachiorang;

import com.badlogic.gdx.math.Vector3;
import java.util.ArrayList;
import java.util.List;

/** Local tangent frame on the interior shell: +Y is outward, -Y inward. */
public final class World {
    public static final float CEILING=3.65f, RADIUS=1200f, REACH=2.40f, BODY_HEIGHT=1.15f;
    public static final Vector3 SUN=new Vector3(0,-RADIUS,0);
    public static final class Hold {
        public final Vector3 p; public final int side; public final boolean moving; public final int vehicle;
        Hold(float x,float y,float z,int side,boolean moving){this(x,y,z,side,moving?1:0);}
        Hold(float x,float y,float z,int side,int vehicle){p=new Vector3(x,y,z);this.side=side;this.vehicle=vehicle;this.moving=vehicle!=0;}
    }
    public static final class Zone {
        public final String name; public final float start,end;
        Zone(String name,float start,float end){this.name=name;this.start=start;this.end=end;}
    }
    public static final class Task {
        public final String title,item,use; public final float pickup,delivery; public final int count;
        Task(String title,String item,String use,float pickup,float delivery,int count){this.title=title;this.item=item;this.use=use;this.pickup=pickup;this.delivery=delivery;this.count=count;}
    }
    public final List<Hold> holds=new ArrayList<Hold>();
    public final Zone[] rooms={new Zone("Family flat",0,8),new Zone("Laundry balcony",10,15),new Zone("Wood depot",17,23),new Zone("Pension & telephone",25,32),new Zone("Fruit terrace",34,41),new Zone("Cable station",43,48),new Zone("Bread district",65,73),new Zone("Water & repairs",76,84)};
    public final Task[] tasks={
        new Task("Feed the little one","bottle","feed",3,6,1),
        new Task("Rock the baby to sleep","blanket","rock",5,6,1),
        new Task("Bring in the washing","linen","hang",13,6,2),
        new Task("Keep the stove warm","firewood","fuel stove",21,4,2),
        new Task("Collect the pension and pay the phone bill","pension envelope","pay telephone",27,30,1),
        new Task("Apricots for the family","apricots","fill basket",36,39,2),
        new Task("Press pomegranate juice","pomegranates","press juice",37,40,2),
        new Task("Ride the cablecar for bread","bread","bring home",68,6,1),
        new Task("Fetch water for tea","water jug","fill kettle",78,4,1),
        new Task("Fix the broken railing","wire coil","repair railing",81,45,1)};
    public final Vector3 body=new Vector3(), velocity=new Vector3(), facing=new Vector3(1,0,0);
    public final Hold[] grip=new Hold[2]; public final boolean[] cargo=new boolean[2];
    public int training=0, taskIndex=0, delivered=0, falls=0; public boolean lost=false, grounded=false, finished=false;
    public float clock=0, rideX=46.2f, monorailX=75, liftY=3.65f, rocking=0, careProgress=0; public String message="Learn to alternate your hands.";
    private final Vector3 checkpoint=new Vector3(1,2,0);
    private int lastHand=-1;
    public World(){
        for(int i=0;i<=74;i++){
            float x=i*1.15f; if(x>47.1f && x<65.1f)continue;
            for(int s=0;s<2;s++)holds.add(new Hold(x,CEILING,s==0?-.56f:.56f,s,false));
        }
        for(int s=0;s<2;s++){
            holds.add(new Hold(monorailX,CEILING,s==0?-.56f:.56f,s,2));
            holds.add(new Hold(25,liftY,s==0?-.56f:.56f,s,3));
        }
        for(int s=0;s<2;s++)holds.add(new Hold(rideX,CEILING,s==0?-.56f:.56f,s,true));
        respawn();
    }
    public void respawn(){body.set(checkpoint);velocity.setZero();lost=false;grounded=false;grip[0]=nearest(0,new Vector3(body.x,CEILING,-.56f),3);grip[1]=null;message="Find a hold, then transfer the other hand.";}
    public Zone roomAt(float x){for(Zone z:rooms)if(x>=z.start && x<=z.end)return z;return null;}
    public boolean floorAt(float x,float z){return roomAt(x)!=null&&Math.abs(z)<2.7f;}
    public Hold nearest(int hand,Vector3 target,float tolerance){
        Hold best=null;float d=tolerance*tolerance;
        for(Hold h:holds){if(h.side!=hand)continue;float dd=h.p.dst2(target);if(dd<d&&h.p.dst(body)<REACH+.25f){best=h;d=dd;}}
        return best;
    }
    /** Controller pose is in world space. Grip action toggles a fixed world-space attachment. */
    public boolean grabAt(int hand,Vector3 target){
        if(lost||finished)return false;
        if(grip[hand]!=null){release(hand);return false;}
        Hold h=nearest(hand,target,.65f);
        if(h==null){message="No reachable handhold.";return false;}
        return latch(hand,h);
    }
    /** Non-XR assist: swing the indicated hand in the direction of gaze. */
    public boolean swing(int hand){
        if(lost||finished)return false;
        if(grip[hand]!=null)release(hand);
        float dir=facing.x>=0?1:-1;
        Hold other=grip[1-hand];
        float start=other==null?body.x:other.p.x;
        Vector3 target=new Vector3(start+dir*1.15f,CEILING,hand==0?-.56f:.56f);
        Hold h=nearest(hand,target,1.30f);
        if(h==null){message="Reach another hold or wait for the cablecar.";return false;}
        return latch(hand,h);
    }
    private boolean latch(int hand,Hold h){
        grip[hand]=h;grounded=false;
        if(lastHand!=hand && training<2){training++; lastHand=hand;}
        if(training==2)message="Good! Release both hands inside this room (Space).";
        else message=(hand==0?"Left":"Right")+" hand attached.";
        return true;
    }
    public void release(int hand){grip[hand]=null;}
    public void releaseBoth(){release(0);release(1);}
    /** Accessible desktop shortcut; XR users physically grip the gold holds. */
    public boolean boardTransport(){
        if(lost||finished)return false;
        Hold nearest=null;float d=REACH;
        for(Hold h:holds)if(h.moving&&body.dst(h.p)<d){nearest=h;d=body.dst(h.p);}
        if(nearest==null){message="Wait for a vehicle at the station.";return false;}
        for(Hold h:holds)if(h.vehicle==nearest.vehicle)grip[h.side]=h;
        message="Attached to the "+(nearest.vehicle==1?"cablecar":nearest.vehicle==2?"monorail":"floorless lift")+". Transfer a hand to a stationary grip to exit.";
        return true;
    }
    /** Head-height swing detector. A synthetic cadence is used by non-VR controls. */
    public void step(float amplitude,float seconds){
        if(!grounded||lost||finished||amplitude<.035f)return;
        if(training>=6&&taskIndex==1&&Math.abs(body.x-current().delivery)<2.1f&&(cargo[0]||cargo[1])){careProgress=Math.min(2.0f,careProgress+amplitude);message=careProgress>=2?"The baby is asleep. Put down the blanket.":"Rocking the baby…";return;}
        float stride=Math.min(.45f,amplitude*2.5f);
        body.mulAdd(facing,stride);body.z=Math.max(-2.35f,Math.min(2.35f,body.z));
        if(training==3){rocking+=stride;if(rocking>.65f){training=4;message="Use either foot to pick up the practice bottle (Z/X).";}}
    }
    public Task current(){return tasks[Math.min(taskIndex,tasks.length-1)];}
    /** Each foot independently carries exactly one item. */
    public void foot(int side){
        if(lost||finished)return;
        if(training<4){message="Complete the hand and walking exercises first.";return;}
        if(training==4){
            if(!cargo[side]){cargo[side]=true;training=5;message="Press that foot button again to put the practice bottle down.";}
            return;
        }
        if(training==5){if(cargo[side]){cargo[side]=false;training=6;message="Training complete. Time to care for your family.";}return;}
        Task t=current();
        if(!cargo[side]){
            if(Math.abs(body.x-t.pickup)>2.1f){message="Move closer to "+t.item+" at "+t.pickup+" m.";return;}
            cargo[side]=true;message="Carrying "+t.item+" with "+(side==0?"left":"right")+" foot.";
        }else{
            if(Math.abs(body.x-t.delivery)>2.1f){message="Deliver to "+t.use+" at "+t.delivery+" m.";return;}
            if(taskIndex==1&&careProgress<2.0f){message="Rock in place by walking or moving your head until the child settles.";return;}
            cargo[side]=false;delivered++;message=t.use+" ("+delivered+"/"+t.count+")";
            if(delivered>=t.count){delivered=0; careProgress=0;cargo[0]=cargo[1]=false; taskIndex++; checkpoint.set(body.x,2,0);
                if(taskIndex>=tasks.length){finished=true;message="The family is warm, fed and safe. Day complete.";}
                else message="Completed. Next: "+current().title;}
        }
    }
    public void tick(float dt){
        dt=Math.min(.05f,Math.max(0,dt));clock+=dt;
        float old=rideX,oldRail=monorailX,oldLift=liftY; rideX=55.6f-9.4f*(float)Math.cos(clock*.22f);
        monorailX=75+2.4f*(float)Math.sin(clock*.42f);liftY=CEILING+2.4f*(1-(float)Math.cos(clock*.35f))*.5f;
        for(Hold h:holds){if(h.vehicle==1)h.p.x=rideX;else if(h.vehicle==2)h.p.x=monorailX;else if(h.vehicle==3)h.p.y=liftY;}
        if(lost||finished)return;
        int moving=0;float tx=0,ty=0;for(Hold h:grip)if(h!=null){moving++;if(h.vehicle==1)tx+=rideX-old;else if(h.vehicle==2)tx+=monorailX-oldRail;else if(h.vehicle==3)ty+=liftY-oldLift;}
        if(moving>0){body.x+=tx/moving;body.y+=ty/moving;}
        int n=(grip[0]!=null?1:0)+(grip[1]!=null?1:0);
        if(n>0){
            Vector3 mean=new Vector3();for(Hold h:grip)if(h!=null)mean.add(h.p);mean.scl(1f/n);
            Vector3 target=new Vector3(mean.x,mean.y-1.75f,mean.z*.25f);
            body.lerp(target,Math.min(1,dt*6f));velocity.setZero(); grounded=false;
        }else{
            Vector3 gravity=new Vector3(SUN).sub(body).nor().scl(9.81f);
            velocity.mulAdd(gravity,dt);body.mulAdd(velocity,dt);
            if(floorAt(body.x,body.z)&&body.y<=BODY_HEIGHT && body.y>-.5f){body.y=BODY_HEIGHT;velocity.setZero();grounded=true;
                if(training==2){training=3;message="Rock your body to walk in the direction of your gaze (W).";}}
            else grounded=false;
            if(body.y<-22){lost=true;falls++;cargo[0]=cargo[1]=false;message="You have fallen toward the inner sun. Restart from the last safe room.";}
        }
    }
}
