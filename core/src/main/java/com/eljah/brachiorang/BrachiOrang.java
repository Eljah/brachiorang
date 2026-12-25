package com.eljah.brachiorang;
import com.badlogic.gdx.*;
import com.badlogic.gdx.graphics.*;
import com.badlogic.gdx.graphics.g2d.*;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.*;
import com.badlogic.gdx.utils.ScreenUtils;

/** Shared LibGDX game. The browser adapter can drive the same scene with XR eyes and grips. */
public final class BrachiOrang extends ApplicationAdapter {
    public final World world=new World();
    private Scene scene; private PerspectiveCamera cam; private SpriteBatch ui; private BitmapFont font;private ShapeRenderer shapes;
    private boolean xr=false,third=true,xrFrameDirty; private float yaw=0,pitch=-.12f,walkTimer=0,gaitOrigin=Float.NaN;
    private final XrHands xrHands=new XrHands(world);
    private float xrDt,xrHx,xrHy,xrHz;
    private final Matrix4 xrInverse=new Matrix4();
    private int width,height;
    private int smokeFrames=-1; private boolean renderedFrame;
    private int rehearsal;private float rehearsalTime,rehearsalPitch=43f,rehearsalMaxX;
    private final XrRehearsal.Hand demoHand=new XrRehearsal.Hand();
    public void setRehearsal(int scenario,float degrees){rehearsal=scenario;rehearsalPitch=MathUtils.clamp(degrees,0,89);}
    public float rehearsalMaxX(){return rehearsalMaxX;}
    public void setSmokeFrames(int n){smokeFrames=n;}
    @Override public void create(){
        scene=new Scene(world);cam=new PerspectiveCamera(67, Gdx.graphics.getWidth(),Gdx.graphics.getHeight());cam.near=.06f;cam.far=3500;
        ui=new SpriteBatch();font=new BitmapFont();shapes=new ShapeRenderer();resize(Gdx.graphics.getWidth(),Gdx.graphics.getHeight());
        Gdx.input.setInputProcessor(new InputAdapter(){
            int lastX,lastY;
            @Override public boolean touchDown(int x,int y,int pointer,int button){
                lastX=x;lastY=y;
                if(y>height*.80f){int i=Math.min(5,x*6/Math.max(1,width));action(i);return true;}return true;
            }
            @Override public boolean touchDragged(int x,int y,int pointer){
                if(y<height*.8f){yaw+=(x-lastX)*.006f;pitch=MathUtils.clamp(pitch-(y-lastY)*.006f,-1.45f,1.40f);}lastX=x;lastY=y;return true;
            }
        });
        if(rehearsal>0)setXr(true);
    }
    public void setXr(boolean enabled){xr=enabled;gaitOrigin=Float.NaN;xrHands.begin();xrFrameDirty=false;scene.xrHands=enabled?xrHands:null;scene.handKnown[0]=scene.handKnown[1]=false;scene.firstPerson=enabled||!third;}
    public boolean isXr(){return xr;}
    public boolean isReady(){return renderedFrame;}
    private void action(int i){switch(i){case 0:world.swing(0);break;case 1:world.swing(1);break;case 2:world.releaseBoth();break;case 3:world.step(.18f,.1f);break;case 4:world.foot(0);break;case 5:world.foot(1);break;default:break;}}
    private boolean key(int key){return Gdx.input.isKeyJustPressed(key);}
    private void input(float dt){
        if(key(Input.Keys.Q))action(0);if(key(Input.Keys.E))action(1);if(key(Input.Keys.SPACE))action(2);
        if(key(Input.Keys.T))world.boardTransport();if(key(Input.Keys.Z))action(4);if(key(Input.Keys.X))action(5);if(key(Input.Keys.R))world.respawn();if(key(Input.Keys.V))third=!third;
        if(Gdx.input.isKeyPressed(Input.Keys.LEFT))yaw-=dt*1.6f;if(Gdx.input.isKeyPressed(Input.Keys.RIGHT))yaw+=dt*1.6f;
        if(Gdx.input.isKeyPressed(Input.Keys.UP))pitch=Math.min(1.4f,pitch+dt);if(Gdx.input.isKeyPressed(Input.Keys.DOWN))pitch=Math.max(-1.4f,pitch-dt);
        world.facing.set(MathUtils.cos(yaw),0,MathUtils.sin(yaw));
        walkTimer+=dt;if(Gdx.input.isKeyPressed(Input.Keys.W)&&walkTimer>.22f){action(3);walkTimer=0;}
        if(Gdx.input.isKeyPressed(Input.Keys.S)&&walkTimer>.22f){world.facing.scl(-1);action(3);world.facing.scl(-1);walkTimer=0;}
    }
    @Override public void render(){
        if(rehearsal>0){renderRehearsal();return;}
        if(xr)return;
        float dt=Gdx.graphics.getDeltaTime();input(dt);world.tick(dt);if(world.lost)pitch=Math.max(-1.48f,pitch-dt*.55f);scene.firstPerson=!third;scene.update();
        Gdx.gl.glViewport(0,0,width,height);ScreenUtils.clear(.095f,.12f,.15f,1,true);
        Vector3 gaze=new Vector3(MathUtils.cos(yaw)*MathUtils.cos(pitch),MathUtils.sin(pitch),MathUtils.sin(yaw)*MathUtils.cos(pitch));
        cam.position.set(world.body).add(0,.58f,0);
        if(third)cam.position.mulAdd(world.facing,-3.1f).add(0,.62f,-.95f);
        Quaternion tangent=Shell.orientation(cam.position.x,cam.position.z,new Quaternion());
        Shell.point(cam.position,cam.position);cam.direction.set(tangent.transform(gaze));cam.up.set(tangent.transform(new Vector3(Vector3.Y)));cam.update();
        scene.draw(cam);hud();renderedFrame=true;
        if(smokeFrames>0 && --smokeFrames==0)Gdx.app.exit();
    }
    private void renderRehearsal(){
        float dt=MathUtils.clamp(Gdx.graphics.getDeltaTime(),.001f,.05f);
        if(rehearsalTime>=XrRehearsal.DURATION||key(Input.Keys.R)){xrRestart();rehearsalTime=0;}
        if(Gdx.input.isKeyPressed(Input.Keys.UP))rehearsalPitch=Math.min(89,rehearsalPitch+dt*45);
        if(Gdx.input.isKeyPressed(Input.Keys.DOWN))rehearsalPitch=Math.max(0,rehearsalPitch-dt*45);
        // Same entry points and view matrix as a genuine WebXR frame.
        float angle=rehearsalPitch*MathUtils.degreesToRadians;
        xrUpdate(dt,0,XrRehearsal.HEAD_Y,0,0,MathUtils.sin(angle),-MathUtils.cos(angle));
        for(int side=0;side<2;side++){
            XrRehearsal.hand(rehearsalTime,side,rehearsal,demoHand);
            xrHand(side,demoHand.x,demoHand.y,demoHand.z,demoHand.tracked,true,demoHand.grip,false);
        }
        xrFinishFrame();
        rehearsalMaxX=Math.max(rehearsalMaxX,world.body.x);
        Gdx.gl.glViewport(0,0,width,height);ScreenUtils.clear(.095f,.12f,.15f,1,true);
        Matrix4 p=new Matrix4().setToProjection(.06f,3500,90f,(float)width/Math.max(1,height));
        Matrix4 v=new Matrix4().translate(0,XrRehearsal.HEAD_Y,0).rotate(Vector3.X,rehearsalPitch).inv();
        xrEye(p.val,v.val,0,0,width,height);
        rehearsalTime+=dt;renderedFrame=true;
        if(smokeFrames>0&&--smokeFrames==0)Gdx.app.exit();
    }
    /** XR frame: reference pose in metres, heading converted from WebXR -Z to world +X. */
    public void xrUpdate(float dt,float hx,float hy,float hz,float dx,float dy,float dz){
        if(!xr)return;
        world.facing.set(-dz,0,dx).nor();if(world.facing.isZero())world.facing.x=1;
        if(Float.isNaN(gaitOrigin))gaitOrigin=hy;
        if(Math.abs(hy-gaitOrigin)>.045f){world.step(Math.abs(hy-gaitOrigin),dt);gaitOrigin=hy;}
        xrDt=dt;xrHx=hx;xrHy=hy;xrHz=hz;xrFrameDirty=true;xrHands.beginFrame(hx,hy,hz);
    }
    /** A controller may send buttons even if its position is unavailable. */
    public void xrHand(int side,float x,float y,float z,boolean tracked,boolean buttonsKnown,boolean gripButton,boolean footPressed){
        if(!xr||side<0||side>1)return;
        xrHands.sample(side,x,y,z,tracked,buttonsKnown,gripButton,footPressed);
    }
    public int xrGripState(int side){return xrHands.state(side);}
    public void xrRestart(){world.respawn();xrHands.begin();}
    public void xrFinishFrame(){
        if(!xrFrameDirty)return;
        xrHands.finish(xrDt);
        for(int s=0;s<2;s++){scene.handKnown[s]=xrHands.visible(s);scene.hands[s].set(xrHands.palms[s]);}
        XrView.inverse(world,xrHands.eyePosition(new Vector3()),xrHx,xrHy,xrHz,xrInverse);
        scene.firstPerson=true;scene.update();xrFrameDirty=false;
    }
    public void xrEye(float[] projection,float[] view,int x,int y,int w,int h){
        xrFinishFrame();
        Gdx.gl.glViewport(x,y,w,h);
        cam.projection.set(projection);cam.view.set(view).mul(xrInverse);cam.combined.set(cam.projection).mul(cam.view);
        cam.invProjectionView.set(cam.combined).inv();cam.frustum.update(cam.invProjectionView);
        Matrix4 inv=new Matrix4(cam.view).inv();cam.position.set(0,0,0).mul(inv);
        cam.direction.set(0,0,-1).rot(inv).nor();cam.up.set(0,1,0).rot(inv).nor();
        scene.draw(cam);
        // In-world instructions on a small panel facing the viewer, no separate XR UI framework.
        Gdx.gl.glDisable(GL20.GL_DEPTH_TEST);
        Matrix4 panel=new Matrix4(inv).translate(-.9f,.38f,-1.7f).scale(.0017f,.0017f,.0017f);
        ui.setProjectionMatrix(cam.combined);ui.setTransformMatrix(panel);ui.begin();
        font.setColor(Color.WHITE);font.draw(ui,rehearsal>0?"XR REHEARSAL (simulated) | "+headline():headline(),0,0);font.draw(ui,world.message,0,-28);font.draw(ui,"Hold trigger or side grip; release to let go",0,-58);font.draw(ui,goal(),0,-88);font.draw(ui,world.household.summary(),0,-116);
        font.setColor(Scene.LEFT_READY);
        font.draw(ui,"L: "+xrHands.label(0)+" / "+XrView.direction(xrHands.palms[0],cam.view,cam.projection),0,-144);
        font.setColor(Scene.RIGHT_READY);
        font.draw(ui,"R: "+xrHands.label(1)+" / "+XrView.direction(xrHands.palms[1],cam.view,cam.projection),0,-170);
        font.setColor(Color.WHITE);
        font.draw(ui,"Body x: "+(Math.round(world.body.x*100)/100f)+" m | Spread hands to move",0,-196);
        font.draw(ui,"X/A: feet | Rock to walk | Stick click: restart",0,-222);
        ui.end();Gdx.gl.glEnable(GL20.GL_DEPTH_TEST);
    }
    String headline(){return world.finished?"DAY COMPLETE":world.lost?"FALLING TOWARD THE LIGHT — restart":world.training<6?"TRAINING "+(world.training+1)+"/6":world.current().title;}
    String goal(){if(world.training<6){String[] s=xr?new String[]{"Reach a lit hold; hold trigger or side grip to grab","Keep rear grip held; reach forward with other hand","Release both grips above the floor","Rock head height to walk","X/A: pick up bottle","Same X/A: put bottle down"}:new String[]{"Q / E: alternate hands","Q / E: transfer the other hand","SPACE: let go above the floor","W: walk by rocking","Z or X: pick up a bottle","Same foot: put it down"};return s[world.training];} if(world.finished)return "Everyday life continues.";World.Task t=world.current();if(world.delivered>=t.count)return "Use either foot at "+t.delivery+"m: "+t.use+"  "+world.work+"/"+t.operations;return (world.cargo[0]||world.cargo[1]?"Delivery "+t.delivery+"m: "+t.use:"Pick up "+t.item+" at "+t.pickup+"m")+"  ("+world.delivered+"/"+t.count+")";}
    void hud(){
        Gdx.gl.glDisable(GL20.GL_DEPTH_TEST);Matrix4 ortho=new Matrix4().setToOrtho2D(0,0,width,height);
        shapes.setProjectionMatrix(ortho);shapes.begin(ShapeRenderer.ShapeType.Filled);shapes.setColor(.065f,.08f,.09f,1);shapes.rect(0,height-138,width,138);shapes.rect(0,0,width,height*.12f);
        for(int i=0;i<6;i++){shapes.setColor(i==0&&world.grip[0]!=null||i==1&&world.grip[1]!=null?.11f:.18f,.27f,.27f,1);shapes.rect(i*width/6f+3,4,width/6f-6,height*.12f-8);}
        shapes.end();ui.setProjectionMatrix(ortho);ui.setTransformMatrix(new Matrix4().idt());ui.begin();
        font.setColor(Color.valueOf("E3B77A"));font.getData().setScale(1.45f);font.draw(ui,"BRACHIORANG  /  "+headline(),18,height-15);
        font.getData().setScale(1);font.setColor(Color.WHITE);font.draw(ui,goal(),18,height-48);font.draw(ui,world.message,18,height-69);
        font.draw(ui,"Position "+((int)(world.body.x*10)/10f)+" m  |  "+(world.grounded?"FLOOR":world.grip[0]!=null||world.grip[1]!=null?"HANGING":"FALLING")+"  |  Arrows: look | V: camera | T: board | R: restart",18,height-91);
        font.draw(ui,world.household.summary(),18,height-113);
        String[] labels={"Q  LEFT HAND","E  RIGHT HAND","SPACE  RELEASE","W  WALK","Z  LEFT FOOT","X  RIGHT FOOT"};
        font.getData().setScale(width<750?.76f:1f);for(int i=0;i<labels.length;i++){font.setColor(i==0&&world.grip[0]!=null||i==1&&world.grip[1]!=null||i==4&&world.cargo[0]||i==5&&world.cargo[1]?Color.valueOf("72E1CB"):Color.WHITE);font.draw(ui,labels[i],i*width/6f+10,height*.065f);}
        font.getData().setScale(1);ui.end();
    }
    @Override public void resize(int w,int h){width=Math.max(1,w);height=Math.max(1,h);if(cam!=null){cam.viewportWidth=width;cam.viewportHeight=height;cam.update();}}
    @Override public void dispose(){scene.dispose();ui.dispose();font.dispose();shapes.dispose();}
}
