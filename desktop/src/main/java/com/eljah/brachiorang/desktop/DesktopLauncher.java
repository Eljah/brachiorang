package com.eljah.brachiorang.desktop;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.eljah.brachiorang.BrachiOrang;
public final class DesktopLauncher {
    public static void main(String[] args) {
        Lwjgl3ApplicationConfiguration c = new Lwjgl3ApplicationConfiguration();
        c.setTitle("BrachiOrang — Life beneath the shell"); c.setWindowedMode(1280, 720); c.useVsync(true);
        new Lwjgl3Application(new BrachiOrang(), c);
    }
}
