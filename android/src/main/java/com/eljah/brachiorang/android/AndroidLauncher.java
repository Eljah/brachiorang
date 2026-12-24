package com.eljah.brachiorang.android;
import android.os.Bundle;
import com.badlogic.gdx.backends.android.AndroidApplication;
import com.badlogic.gdx.backends.android.AndroidApplicationConfiguration;
import com.eljah.brachiorang.BrachiOrang;
public class AndroidLauncher extends AndroidApplication {
    @Override public void onCreate(Bundle saved){
        super.onCreate(saved);
        AndroidApplicationConfiguration config=new AndroidApplicationConfiguration();
        config.useImmersiveMode=true;config.useAccelerometer=false;config.useCompass=false;
        initialize(new BrachiOrang(),config);
    }
}
