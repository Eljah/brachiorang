package com.eljah.brachiorang.desktop;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.eljah.brachiorang.BrachiOrang;
public final class DesktopLauncher {
    public static void main(String[] args) {
        Lwjgl3ApplicationConfiguration c = new Lwjgl3ApplicationConfiguration();
        c.setTitle("BrachiOrang — Life beneath the shell"); c.setWindowedMode(1280, 720); c.useVsync(true);
        BrachiOrang game=new BrachiOrang();
        if(args.length>0 && "--smoke".equals(args[0]))game.setSmokeFrames(30);
        if(args.length>0 && "--xrtest".equals(args[0]))game.setRehearsal(1,43);
        new Lwjgl3Application(game, c);
    }
}
