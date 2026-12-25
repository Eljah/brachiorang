package com.eljah.brachiorang.web;
import com.badlogic.gdx.ApplicationListener;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.gwt.*;
import com.eljah.brachiorang.BrachiOrang;
import com.google.gwt.core.client.JsArrayNumber;
import com.google.gwt.user.client.Timer;
import com.google.gwt.user.client.Window;
import com.google.gwt.user.client.ui.Widget;
import com.google.gwt.user.client.ui.RootPanel;
public final class WebLauncher extends GwtApplication {
    private BrachiOrang game;
    private CanvasGame compat;
    private int glVersion;
    @Override public void onModuleLoad(){
        glVersion=probeGl();
        if("compat".equals(Window.Location.getParameter("mode"))||glVersion==0){
            RootPanel root=RootPanel.get("game");root.clear();root.add(compatibility());return;
        }
        super.onModuleLoad();
    }
    private Widget compatibility(){if(compat==null)compat=new CanvasGame();return compat.start();}
    @Override public Widget getNoWebGLSupportWidget(){return compatibility();}
    private static native int probeGl() /*-{
        for(var i=2;i>=1;i--){
            try {
                var c=$doc.createElement('canvas');
                var gl=c.getContext(i===2?'webgl2':'webgl',{alpha:false,xrCompatible:true});
                if(!gl&&i===1)gl=c.getContext('experimental-webgl');
                if(gl){
                    var ext=gl.getExtension('WEBGL_lose_context');if(ext)ext.loseContext();
                    return i;
                }
            }catch(e){}
        }
        return 0;
    }-*/;
    @Override public GwtApplicationConfiguration getConfig(){
        GwtApplicationConfiguration c=new GwtApplicationConfiguration();c.padVertical=56;c.padHorizontal=0;c.xrCompatible=true;c.useGL30=glVersion>=2;c.disableAudio=true;c.rootPanel=RootPanel.get("game");return c;
    }
    @Override public ApplicationListener createApplicationListener(){
        game=new BrachiOrang();
        boolean demo="1".equals(Window.Location.getParameter("xrtest"));
        if(demo){
            String occlusion=Window.Location.getParameter("occlusion"),pitch=Window.Location.getParameter("pitch");
            int scenario="free".equals(occlusion)?2:"rear".equals(occlusion)?3:1;
            float degrees=43;
            if(pitch!=null)try{degrees=Float.parseFloat(pitch);}catch(NumberFormatException ignored){}
            if(Float.isNaN(degrees)||Float.isInfinite(degrees))degrees=43;
            game.setRehearsal(scenario,degrees);
        }
        if(demo)new Timer(){@Override public void run(){if(game.isReady())publishRehearsal(game);}}.scheduleRepeating(250);
        new Timer(){@Override public void run(){if(compat!=null){cancel();return;}if(game.isReady()&&Gdx.graphics instanceof GwtGraphics){cancel();installXr(game,(GwtGraphics)Gdx.graphics);}}}.scheduleRepeating(500);
        return game;
    }
    private static native void publishRehearsal(BrachiOrang game) /*-{
        $doc.documentElement.dataset.xrMaxX=game.@com.eljah.brachiorang.BrachiOrang::rehearsalMaxX()();
    }-*/;
    static float[] array(JsArrayNumber a){float[] f=new float[a.length()];for(int i=0;i<f.length;i++)f[i]=(float)a.get(i);return f;}
    static void eye(BrachiOrang b,JsArrayNumber projection,JsArrayNumber view,int x,int y,int w,int h){b.xrEye(array(projection),array(view),x,y,w,h);}
    private static native void installXr(BrachiOrang game,GwtGraphics graphics) /*-{
        $wnd.installBrachiXr({
            gl: graphics.@com.badlogic.gdx.backends.gwt.GwtGraphics::getContext()(),
            setXr: $entry(function(on){game.@com.eljah.brachiorang.BrachiOrang::setXr(Z)(on);}),
            update: $entry(function(dt,hx,hy,hz,dx,dy,dz){game.@com.eljah.brachiorang.BrachiOrang::xrUpdate(FFFFFFF)(dt,hx,hy,hz,dx,dy,dz);}),
            hand: $entry(function(s,x,y,z,t,k,g,f){game.@com.eljah.brachiorang.BrachiOrang::xrHand(IFFFZZZZ)(s,x,y,z,t,k,g,f);}),
            finish: $entry(function(){game.@com.eljah.brachiorang.BrachiOrang::xrFinishFrame()();}),
            gripState: $entry(function(s){return game.@com.eljah.brachiorang.BrachiOrang::xrGripState(I)(s);}),
            restart: $entry(function(){game.@com.eljah.brachiorang.BrachiOrang::xrRestart()();}),
            eye: $entry(function(p,v,x,y,w,h){@com.eljah.brachiorang.web.WebLauncher::eye(Lcom/eljah/brachiorang/BrachiOrang;Lcom/google/gwt/core/client/JsArrayNumber;Lcom/google/gwt/core/client/JsArrayNumber;IIII)(game,p,v,x,y,w,h);})
        });
    }-*/;
}
