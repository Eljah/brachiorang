package com.eljah.brachiorang.ios;
import com.badlogic.gdx.backends.iosrobovm.IOSApplication;
import com.badlogic.gdx.backends.iosrobovm.IOSApplicationConfiguration;
import com.eljah.brachiorang.BrachiOrang;
import org.robovm.apple.foundation.NSAutoreleasePool;
import org.robovm.apple.uikit.UIApplication;
public class IosLauncher extends IOSApplication.Delegate {
 @Override protected IOSApplication createApplication(){return new IOSApplication(new BrachiOrang(),new IOSApplicationConfiguration());}
 public static void main(String[] args){try(NSAutoreleasePool pool=new NSAutoreleasePool()){UIApplication.main(args,null,IosLauncher.class);}}
}
