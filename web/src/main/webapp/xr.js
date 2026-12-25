// Standard Quest Touch / xr-standard gamepad layout: trigger 0, squeeze 1,
 // thumbstick click 3, lower face button (X/A) 4. Squeeze events also work
 // when a browser does not expose a reliable Gamepad squeeze button.
function brachiQuestButtons(source,eventGrip,previousSqueeze) {
    var b=source.gamepad&&source.gamepad.buttons||[];
    function pressed(i){return !!(b[i]&&(b[i].pressed||b[i].value>=.55));}
    var squeeze=!!(b[1]&&(b[1].pressed||b[1].value>=(previousSqueeze ? .30 : .45)));
    return {squeeze:squeeze,grip:!!eventGrip||squeeze||pressed(4),toe:pressed(0),restart:pressed(3)};
}
if(typeof module!=='undefined'&&module.exports)module.exports={brachiQuestButtons:brachiQuestButtons};
if(typeof window!=='undefined') window.installBrachiXr = function(bridge) {
        var gl=bridge.gl;document.documentElement.dataset.gameReady="true";document.documentElement.dataset.gameMode="webgl";
        var button=document.getElementById('xr'),status=document.getElementById('status'),session=null;
        if(!window.navigator.xr){status.textContent='3D game ready — VR unavailable';return;}
        window.navigator.xr.isSessionSupported('immersive-vr').then(function(ok){
            button.disabled=!ok;status.textContent=ok?'3D game ready — Quest / WebXR':'3D game ready';
        }).catch(function(){status.textContent='WebXR support could not be checked';});
        var last=0,foot=[false,false],restart=false;
        button.onclick=function(){
            if(session){session.end();return;}
            window.navigator.xr.requestSession('immersive-vr',{optionalFeatures:['local-floor']}).then(async function(s){
                session=s;
                try{
                    if(gl.makeXRCompatible)await gl.makeXRCompatible();
                    s.updateRenderState({depthNear:.06,depthFar:3500,baseLayer:new window.XRWebGLLayer(s,gl)});
                    var ref;
                    try{ref=await s.requestReferenceSpace('local-floor');}catch(e){ref=await s.requestReferenceSpace('local');}
                    bridge.setXr(true);
                    button.textContent='Exit VR';last=0;foot=[false,false];restart=false;
                    var squeezeEvents=new WeakMap(),analog=new WeakMap(),attached=[false,false],sourceBySide=[null,null];
                    s.addEventListener('squeezestart',function(e){squeezeEvents.set(e.inputSource,true);});
                    s.addEventListener('squeezeend',function(e){squeezeEvents.set(e.inputSource,false);});
                    s.addEventListener('inputsourceschange',function(e){
                        for(var k=0;k<e.removed.length;k++){squeezeEvents.delete(e.removed[k]);analog.delete(e.removed[k]);}
                    });
                    s.addEventListener('end',function(){session=null;bridge.setXr(false);gl.bindFramebuffer(gl.FRAMEBUFFER,null);button.textContent='Enter VR';});
                    var draw=function(time,frame){
                        if(!session)return;s.requestAnimationFrame(draw);
                        var pose=frame.getViewerPose(ref);if(!pose)return;
                        var position=pose.transform.position,q=pose.transform.orientation;
                        // Rotate local -Z by orientation quaternion.
                        var dx=-2*(q.x*q.z+q.w*q.y),dy=-2*(q.y*q.z-q.w*q.x),dz=-(1-2*(q.x*q.x+q.y*q.y));
                        var dt=last?Math.min(.05,(time-last)/1000):.016;last=time;
                        bridge.update(dt,position.x,position.y,position.z,dx,dy,dz);
                        var restartNow=false;
                        for(var i=0;i<s.inputSources.length;i++){
                            var src=s.inputSources[i];if(src.handedness!=='left'&&src.handedness!=='right')continue;
                            var side=src.handedness==='left'?0:1;
                            if(sourceBySide[side]!==src){sourceBySide[side]=src;foot[side]=false;attached[side]=false;}
                            var space=src.gripSpace||src.targetRaySpace,p=space&&frame.getPose(space,ref);
                            if(!p)continue;
                            var buttons=brachiQuestButtons(src,squeezeEvents.get(src),analog.get(src));
                            analog.set(src,buttons.squeeze);
                            var pt=p.transform.position;
                            var state=bridge.hand(side,pt.x,pt.y,pt.z,buttons.grip,buttons.toe,buttons.toe&&!foot[side]);
                            if(state===2&&!attached[side]){
                                try{
                                    var h=src.gamepad&&src.gamepad.hapticActuators&&src.gamepad.hapticActuators[0];
                                    if(h&&h.pulse)Promise.resolve(h.pulse(.45,45)).catch(function(){});
                                }catch(e){}
                            }
                            attached[side]=state===2;
                            foot[side]=buttons.toe;
                            restartNow=restartNow||buttons.restart;
                        }
                        if(restartNow&&!restart)bridge.restart();restart=restartNow;
                        var layer=s.renderState.baseLayer;gl.bindFramebuffer(gl.FRAMEBUFFER,layer.framebuffer);
                        gl.disable(gl.SCISSOR_TEST);gl.clearColor(.095,.12,.15,1);gl.depthMask(true);gl.clear(gl.COLOR_BUFFER_BIT|gl.DEPTH_BUFFER_BIT);
                        for(var j=0;j<pose.views.length;j++){
                            var v=pose.views[j],vp=layer.getViewport(v);
                            bridge.eye(Array.from(v.projectionMatrix),Array.from(v.transform.inverse.matrix),vp.x,vp.y,vp.width,vp.height);
                        }
                    };
                    s.requestAnimationFrame(draw);
                }catch(e){status.textContent='VR setup failed: '+e.message;session=null;bridge.setXr(false);s.end();}
            }).catch(function(e){status.textContent='VR start failed: '+e.message;});
        };
};
