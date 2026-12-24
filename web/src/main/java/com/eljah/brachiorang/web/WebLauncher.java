package com.eljah.brachiorang.web;
import com.badlogic.gdx.ApplicationListener;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.gwt.*;
import com.eljah.brachiorang.BrachiOrang;
import com.google.gwt.core.client.JsArrayNumber;
import com.google.gwt.user.client.Timer;
import com.google.gwt.user.client.ui.RootPanel;
public final class WebLauncher extends GwtApplication {
    private BrachiOrang game;
    @Override public GwtApplicationConfiguration getConfig(){
        GwtApplicationConfiguration c=new GwtApplicationConfiguration();c.padVertical=56;c.padHorizontal=0;c.xrCompatible=true;c.useGL30=true;c.disableAudio=true;c.rootPanel=RootPanel.get("game");return c;
    }
    @Override public ApplicationListener createApplicationListener(){
        game=new BrachiOrang();
        new Timer(){@Override public void run(){if(game.isReady()&&Gdx.graphics instanceof GwtGraphics){cancel();installXr(game,(GwtGraphics)Gdx.graphics);}}}.scheduleRepeating(500);
        return game;
    }
    static float[] array(JsArrayNumber a){float[] f=new float[a.length()];for(int i=0;i<f.length;i++)f[i]=(float)a.get(i);return f;}
    static void eye(BrachiOrang b,JsArrayNumber projection,JsArrayNumber view,int x,int y,int w,int h){b.xrEye(array(projection),array(view),x,y,w,h);}
    private static native void installXr(BrachiOrang game,GwtGraphics graphics) /*-{
        $wnd.installBrachiXr({
            gl: graphics.@com.badlogic.gdx.backends.gwt.GwtGraphics::getContext()(),
            setXr: $entry(function(on){game.@com.eljah.brachiorang.BrachiOrang::setXr(Z)(on);}),
            update: $entry(function(dt,hx,hy,hz,dx,dy,dz){game.@com.eljah.brachiorang.BrachiOrang::xrUpdate(FFFFFFF)(dt,hx,hy,hz,dx,dy,dz);}),
            hand: $entry(function(s,x,y,z,g,f,p){game.@com.eljah.brachiorang.BrachiOrang::xrHand(IFFFZZZ)(s,x,y,z,g,f,p);}),
            restart: $entry(function(){game.@com.eljah.brachiorang.BrachiOrang::xrRestart()();}),
            eye: $entry(function(p,v,x,y,w,h){@com.eljah.brachiorang.web.WebLauncher::eye(Lcom/eljah/brachiorang/BrachiOrang;Lcom/google/gwt/core/client/JsArrayNumber;Lcom/google/gwt/core/client/JsArrayNumber;IIII)(game,p,v,x,y,w,h);})
        });
    }-*/;
}
