package com.eljah.brachiorang.android;

import android.app.Activity;
import android.os.Bundle;
import android.util.Log;
import com.badlogic.gdx.ApplicationListener;
import com.badlogic.gdx.backends.android.AndroidApplication;
import com.badlogic.gdx.backends.android.AndroidApplicationConfiguration;
import com.eljah.brachiorang.BrachiOrang;

/** Native Quest entry point. OpenXR renders both eyes on LibGDX's GLES render thread. */
public final class QuestLauncher extends AndroidApplication {
    private static native boolean nativeInit(Activity activity);
    private static native int nativeFrame(BrachiOrang game);
    private static native void nativeShutdown();
    private boolean available;
    @Override protected void onCreate(Bundle state){
        super.onCreate(state);
        try{System.loadLibrary("openxr_loader");System.loadLibrary("brachioxr");available=true;}
        catch(UnsatisfiedLinkError e){Log.e("BrachiXR","Cannot load OpenXR bridge",e);}
        AndroidApplicationConfiguration cfg=new AndroidApplicationConfiguration();
        cfg.useGL30=true;cfg.useImmersiveMode=true;cfg.useWakelock=true;cfg.disableAudio=true;
        cfg.useAccelerometer=false;cfg.useCompass=false;
        initialize(new ApplicationListener(){
            final BrachiOrang game=new BrachiOrang();
            boolean active, attempted;
            public void create(){game.create();}
            public void resize(int w,int h){game.resize(w,h);}
            public void render(){
                if(!attempted&&available){
                    attempted=true;active=nativeInit(QuestLauncher.this);
                    if(active)game.setXr(true);
                }
                if(active){
                    int status=nativeFrame(game);
                    if(status<0){nativeShutdown();active=false;game.setXr(false);Log.e("BrachiXR","OpenXR session ended");}
                }else game.render();
            }
            public void pause(){if(active){nativeShutdown();active=false;game.setXr(false);}attempted=false;game.pause();}
            public void resume(){game.resume();}
            public void dispose(){if(active)nativeShutdown();game.dispose();}
        },cfg);
    }
}
