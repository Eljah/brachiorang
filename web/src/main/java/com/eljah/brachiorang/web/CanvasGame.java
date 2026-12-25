package com.eljah.brachiorang.web;

import com.eljah.brachiorang.World;
import com.google.gwt.animation.client.AnimationScheduler;
import com.google.gwt.canvas.client.Canvas;
import com.google.gwt.canvas.dom.client.Context2d;
import com.google.gwt.dom.client.Document;
import com.google.gwt.dom.client.Element;
import com.google.gwt.user.client.Window;
import com.google.gwt.user.client.ui.HTMLPanel;
import com.google.gwt.user.client.ui.Widget;

/**
 * Hardware-independent Canvas2D renderer. Only the projection and input adapter
 * differ: all movement, anchors, transport, training and chores use core World.
 */
final class CanvasGame {
    final World world=new World();
    final HTMLPanel panel=new HTMLPanel(
        "<section class='compat-hud'><strong id='compat-title'></strong><span id='compat-goal'></span><span id='compat-message'></span><span id='compat-family'></span></section>"+
        "<div id='canvas-host'></div><div class='compat-controls' aria-label='Game controls'>"+
        "<button data-action='left'>← Face left</button><button data-action='right'>Face right →</button>"+
        "<button data-action='q'>Q · Left hand</button><button data-action='e'>E · Right hand</button>"+
        "<button data-action='space'>Space · Release</button><button data-action='w'>W · Walk / rock</button>"+
        "<button data-action='z'>Z · Left foot</button><button data-action='x'>X · Right foot</button>"+
        "<button data-action='t'>T · Board</button><button data-action='r'>R · Restart</button></div>");
    final Canvas canvas=Canvas.createIfSupported();
    Context2d ctx;
    float camera=1, cameraY=2, walkTime=0;
    double last=-1;
    int w,h; double scale,originX,originY;
    boolean walk,back;
    Widget start(){
        if(canvas==null)return new com.google.gwt.user.client.ui.Label("Canvas is unavailable. Enable browser graphics or use the Downloads page.");
        canvas.getElement().setAttribute("aria-label","BrachiOrang playable world");
        canvas.getElement().setAttribute("id","compat-canvas");
        panel.add(canvas,"canvas-host");ctx=canvas.getContext2d();
        // Native event handlers allow keyboard and touch to drive exactly the same actions.
        new com.google.gwt.user.client.Timer(){@Override public void run(){
            bind(CanvasGame.this);
            setStatus("Compatibility mode · playable without WebGL");
            tick(.016f);render();
            AnimationScheduler.get().requestAnimationFrame(new AnimationScheduler.AnimationCallback(){
                @Override public void execute(double time){
                    float dt=last<0?.016f:(float)Math.min(.06,Math.max(0,(time-last)/1000));last=time;
                    tick(dt);render();
                    AnimationScheduler.get().requestAnimationFrame(this);
                }});
        }}.schedule(1);
        return panel;
    }
    private static native void bind(CanvasGame game) /*-{
        var keys={'KeyQ':'q','KeyE':'e','Space':'space','KeyW':'w','KeyS':'s','KeyZ':'z','KeyX':'x','KeyT':'t','KeyR':'r','ArrowLeft':'left','ArrowRight':'right'};
        $wnd.addEventListener('keydown',$entry(function(event){
            var act=keys[event.code];if(!act)return;event.preventDefault();
            if(!event.repeat)game.@com.eljah.brachiorang.web.CanvasGame::action(Ljava/lang/String;)(act);
            if(act==='w'||act==='s')game.@com.eljah.brachiorang.web.CanvasGame::held(Ljava/lang/String;Z)(act,true);
        }));
        $wnd.addEventListener('keyup',$entry(function(event){var act=keys[event.code];if(act==='w'||act==='s')game.@com.eljah.brachiorang.web.CanvasGame::held(Ljava/lang/String;Z)(act,false);}));
        $wnd.addEventListener('blur',$entry(function(){game.@com.eljah.brachiorang.web.CanvasGame::held(Ljava/lang/String;Z)('w',false);game.@com.eljah.brachiorang.web.CanvasGame::held(Ljava/lang/String;Z)('s',false);}));
        var root=$doc.querySelector('.compat-controls');
        root.addEventListener('click',$entry(function(e){var b=e.target.closest('button[data-action]');if(b)game.@com.eljah.brachiorang.web.CanvasGame::action(Ljava/lang/String;)(b.dataset.action);}));
        root.addEventListener('pointerdown',$entry(function(e){var b=e.target.closest('button[data-action]');if(b&&b.dataset.action==='w'){game.@com.eljah.brachiorang.web.CanvasGame::held(Ljava/lang/String;Z)('w',true);b.setPointerCapture(e.pointerId);}}));
        var release=$entry(function(){game.@com.eljah.brachiorang.web.CanvasGame::held(Ljava/lang/String;Z)('w',false);});
        root.addEventListener('pointerup',release);root.addEventListener('pointercancel',release);
    }-*/;
    private static native void setStatus(String message) /*-{
        $doc.getElementById('status').textContent=message;
        $doc.getElementById('xr').disabled=true;
        $doc.documentElement.dataset.gameMode='canvas2d';
    }-*/;
    private static native void ready(int stage, float position) /*-{
        $doc.documentElement.dataset.gameReady='true';
        $doc.documentElement.dataset.training=String(stage);
        $doc.documentElement.dataset.position=String(position);
    }-*/;
    private static native int chromeHeight() /*-{
        var h=0;
        ['header','.compat-hud','.compat-controls'].forEach(function(s){var e=$doc.querySelector(s);if(e)h+=e.getBoundingClientRect().height;});
        return Math.ceil(h);
    }-*/;
    void held(String k,boolean b){if("w".equals(k))walk=b;else if("s".equals(k))back=b;}
    void action(String k){
        switch(k){
            case "left":world.facing.set(-1,0,0);break;
            case "right":world.facing.set(1,0,0);break;
            case "q":world.swing(0);break;case "e":world.swing(1);break;
            case "space":world.releaseBoth();break;
            case "w":world.step(.18f,.1f);break;
            case "s":world.facing.scl(-1);world.step(.18f,.1f);world.facing.scl(-1);break;
            case "z":world.foot(0);break;case "x":world.foot(1);break;
            case "t":world.boardTransport();break;case "r":world.respawn();break;
            default:break;
        }
    }
    void tick(float dt){
        if(walk||back){walkTime+=dt;if(walkTime>.22f){action(walk?"w":"s");walkTime=0;}}
        else walkTime=0;
        world.tick(dt);
        camera+=(world.body.x-camera)*Math.min(1,dt*7);
        cameraY+=(Math.max(-15,world.body.y)-cameraY)*Math.min(1,dt*5);
    }
    void info(String id,String value){Element e=Document.get().getElementById(id);if(e!=null)e.setInnerText(value);}
    double x(float v){return originX+(v-camera)*scale;}
    double y(float v){return originY-v*scale;}
    void rect(double x,double y,double width,double height,String color){ctx.setFillStyle(color);ctx.fillRect(x,y,width,height);}
    void line(double a,double b,double c,double d,double width,String color){ctx.setStrokeStyle(color);ctx.setLineWidth(width);ctx.beginPath();ctx.moveTo(a,b);ctx.lineTo(c,d);ctx.stroke();}
    void circle(double x,double y,double radius,String color){ctx.setFillStyle(color);ctx.beginPath();ctx.arc(x,y,radius,0,Math.PI*2);ctx.fill();}
    void label(String s,double px,double py,String color){ctx.setFillStyle(color);ctx.setFont("13px sans-serif");ctx.fillText(s,px,py);}
    void render(){
        int nw=Math.max(300,Window.getClientWidth()), nh=Math.max(180,Window.getClientHeight()-chromeHeight()-1);
        if(nw!=w||nh!=h){w=nw;h=nh;canvas.setCoordinateSpaceWidth(w);canvas.setCoordinateSpaceHeight(h);canvas.setWidth(w+"px");canvas.setHeight(h+"px");}
        scale=Math.min(76,Math.min(w/12.5,h/5.8));originX=w*.40;originY=h*.63+cameraY*scale*.20;
        rect(0,0,w,h,"#25323a");
        // Central light under the suspended district, atmospheric depth and ruined facades.
        com.google.gwt.canvas.dom.client.CanvasGradient sky=ctx.createLinearGradient(0,0,0,h);
        sky.addColorStop(0,"#25323a");sky.addColorStop(.55,"#637d7b");sky.addColorStop(1,"#e9b877");ctx.setFillStyle(sky);ctx.fillRect(0,0,w,h);
        circle(w*.83,h*1.13,h*.39,"#f7d38b");
        for(int i=-4;i<15;i++){
            float bx=(float)(i*9+3);double px=x(bx)-camera*.1;
            if(px<-400||px>w+400)continue;
            rect(px,0,scale*4.4,Math.max(10,y(3.5f)),i%2==0?"#515b58":"#5c6560");
            for(int k=0;k<4;k++)for(int j=0;j<3;j++)rect(px+scale*(.32+j*1.4),8+k*21,scale*.65,13,"#333d40");
        }
        for(World.Zone z:world.rooms){
            double a=x(z.start),b=x(z.end);if(b<0||a>w)continue;
            double roof=y(World.CEILING+.08f),floor=y(0);
            rect(a,roof,b-a,floor-roof,"#898a7e");
            rect(a+2,roof+3,b-a-4,Math.max(0,floor-roof-6),"#555d57");
            for(float j=z.start+.35f;j<z.end-.3f;j+=1.35f){
                double px=x(j);rect(px,roof+scale*.65,scale*.87,scale*1.35,"#9eaa9a");
                rect(px+2,roof+scale*.65+2,scale*.87-4,scale*1.35-4,"#46595c");
                line(px+scale*.43,roof+scale*.65,px+scale*.43,roof+scale*2,.9,"#b7b1a0");
                rect(px,roof+scale*2.25,scale*.48,scale*.11,"#76634d");
            }
            rect(a,roof-5,b-a,9,"#b2a995");rect(a,floor,b-a,9,"#b2a995");
            label(z.name,Math.max(a+5,8),roof-13,"#f4e2c2");
        }
        line(x(46.2f),y(4),x(65),y(4),3,"#6f5d48");
        for(World.Hold grip:world.holds){
            double px=x(grip.p.x),py=y(grip.p.y)+(grip.side==0?-2:2);
            if(px<0||px>w)continue;
            boolean attached=world.grip[grip.side]==grip;
            line(px,py-10,px,py,2,"#523f31");circle(px,py,attached?5:3,attached?"#83e4c6":"#f5c970");
        }
        double cx=x(world.rideX),cy=y(World.CEILING);
        rect(cx-scale*.45,cy-10,scale*.9,10,"#8f6246");
        line(cx,cy-10,cx,cy-22,3,"#4c4037");
        // Other marked moving fixtures; both are driven by the same core simulation.
        rect(x(world.monorailX)-scale*.42,y(World.CEILING)-14,scale*.84,9,"#718b89");
        rect(x(25)-scale*.28,y(world.liftY)-14,scale*.56,9,"#a5936a");
        if(world.training>=6&&!world.finished){World.Task t=world.current();boolean delivery=world.delivered>=t.count||world.cargo[0]||world.cargo[1];float target=delivery?t.delivery:t.pickup;
            double px=x(target);if(px<12)px=12;if(px>w-12)px=w-12;
            circle(px,y(2.85f),9,"#eac678");label(delivery?"DELIVER":"PICK UP",Math.max(5,px-24),y(2.85f)-16,"#fff2d2");
        }
        double bx=x(world.body.x),by=y(world.body.y),r=scale*.24;
        // Articulated character: two independently anchored arms, elbows, knees, feet.
        for(int s=0;s<2;s++){
            World.Hold a=world.grip[s];double shoulderX=bx+(s==0?-r*.55:r*.55),shoulderY=by-r*.5;
            double handX=a==null?shoulderX+world.facing.x*r*.65:x(a.p.x),handY=a==null?by+r*.70:y(a.p.y);
            double elbowX=(shoulderX+handX)*.5+(s==0?-r:r)*.58,elbowY=(shoulderY+handY)*.5;
            line(shoulderX,shoulderY,elbowX,elbowY,r*.85,"#a75d36");line(elbowX,elbowY,handX,handY,r*.64,"#c77f49");circle(handX,handY,r*.34,a!=null?"#83e4c6":"#80513c");
        }
        circle(bx,by+r*.05,r*1.1,"#a7653b");rect(bx-r*.7,by-r*.2,r*1.4,r*1.0,"#4f5149");
        circle(bx,by-r*1.25,r*.78,"#bf7d4d");circle(bx+world.facing.x*r*.34,by-r*1.16,r*.50,"#745141");
        for(int s=0;s<2;s++){double fx=bx+(s==0?-r*.9:r*.9),fy=world.grounded?y(0)-r*.18:by+r*2;
            double kneeY=(by+r*.7+fy)*.5;
            line(bx+(s==0?-r*.3:r*.3),by+r*.7,fx,kneeY,r*.6,"#97613d");
            line(fx,kneeY,fx+world.facing.x*r*.48,fy,r*.45,"#bb7a48");
            if(world.cargo[s])rect(fx-r*.45,fy-r*.1,r*.9,r*.58,"#e4c17c");
        }
        if(world.lost){rect(0,h*.30,w,h*.21,"#283338");label("FALLING TOWARD THE LIGHT — press R to restart",Math.max(10,w*.5-170),h*.41,"#fff2c5");}
        String[] training={"Alternate Q / E to grab the next holds","Transfer the other hand","Space releases both hands above the floor","Hold W to walk by rocking","Z or X: pick up a practice bottle","Press the same foot again to put it down"};
        info("compat-title",world.finished?"Day complete":world.lost?"Falling toward the inner sun":world.training<6?"Training "+(world.training+1)+"/6":world.current().title);
        info("compat-goal",world.training<6?training[world.training]:world.finished?"The family is safe.":goal());
        info("compat-message",world.message+" · "+((int)(world.body.x*10)/10f)+" m · "+(world.grounded?"On floor":"Hanging / falling"));
        info("compat-family",world.household.summary());
        ready(world.training,world.body.x);
    }
    String goal(){World.Task t=world.current();if(world.delivered>=t.count)return "Use either foot at "+t.delivery+" m: "+t.use+" "+world.work+"/"+t.operations;
        return (world.cargo[0]||world.cargo[1]?"Deliver to "+t.delivery+" m: "+t.use:"Pick up "+t.item+" at "+t.pickup+" m")+" ("+world.delivered+"/"+t.count+")";}
}
