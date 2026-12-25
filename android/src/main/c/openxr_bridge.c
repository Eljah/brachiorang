/* OpenXR 1.0 Android / GLES3. Java owns the game and scene; this bridge owns
 * only session lifecycle, action spaces, per-eye swapchains and projection. */
#include <jni.h>
#include <android/log.h>
#include <EGL/egl.h>
#include <GLES3/gl3.h>
#include <math.h>
#include <string.h>
#include <stdlib.h>
#include <stdio.h>
#define XR_USE_PLATFORM_ANDROID
#define XR_USE_GRAPHICS_API_OPENGL_ES
#include <openxr/openxr.h>
#include <openxr/openxr_platform.h>
#define TAG "BrachiXR"
#define LOG(...) __android_log_print(ANDROID_LOG_ERROR,TAG,__VA_ARGS__)
#define TRY(expr) do {XrResult r=(expr);if(XR_FAILED(r)){LOG("%s failed (%d)",#expr,r);goto fail;}}while(0)
#define EYES 2
typedef struct {XrSwapchain chain; uint32_t width,height,count; XrSwapchainImageOpenGLESKHR *images; GLuint framebuffer,depth;} Eye;
static XrInstance instance=XR_NULL_HANDLE;
static XrSession session=XR_NULL_HANDLE;
static XrSystemId systemId=XR_NULL_SYSTEM_ID;
static XrSpace local=XR_NULL_HANDLE, viewSpace=XR_NULL_HANDLE, handSpace[2];
static XrActionSet actionSet=XR_NULL_HANDLE;
static XrAction poseAction=XR_NULL_HANDLE, gripAction=XR_NULL_HANDLE, triggerAction=XR_NULL_HANDLE, toeAction=XR_NULL_HANDLE, restartAction=XR_NULL_HANDLE;
static XrPath handPath[2];
static Eye eyes[EYES];
static int running, ready, oldToe[2], oldGrip[2], oldRestart;
static XrTime lastTime;
static jobject activityRef;
static JavaVM *vm;
static XrPosef identityPose(void){XrPosef p={0};p.orientation.w=1;return p;}
static void shutdown(JNIEnv *env){
    for(int i=0;i<EYES;i++){
        Eye *e=&eyes[i];if(e->framebuffer)glDeleteFramebuffers(1,&e->framebuffer);if(e->depth)glDeleteRenderbuffers(1,&e->depth);
        if(e->chain)xrDestroySwapchain(e->chain);free(e->images);memset(e,0,sizeof *e);
        if(handSpace[i])xrDestroySpace(handSpace[i]);handSpace[i]=XR_NULL_HANDLE;
    }
    if(viewSpace)xrDestroySpace(viewSpace);viewSpace=XR_NULL_HANDLE;
    if(local)xrDestroySpace(local);local=XR_NULL_HANDLE;
    if(session)xrDestroySession(session);session=XR_NULL_HANDLE;
    if(actionSet)xrDestroyActionSet(actionSet);actionSet=XR_NULL_HANDLE;
    poseAction=gripAction=triggerAction=toeAction=restartAction=XR_NULL_HANDLE;
    if(instance)xrDestroyInstance(instance);instance=XR_NULL_HANDLE;
    if(activityRef)(*env)->DeleteGlobalRef(env,activityRef);activityRef=NULL;
    running=ready=oldRestart=oldToe[0]=oldToe[1]=oldGrip[0]=oldGrip[1]=0;lastTime=0;
}
static int action(XrActionType type,const char *name,const char *label,XrAction *out){
    XrActionCreateInfo a={XR_TYPE_ACTION_CREATE_INFO};
    a.actionType=type;a.countSubactionPaths=2;a.subactionPaths=handPath;
    snprintf(a.actionName,sizeof a.actionName,"%s",name);snprintf(a.localizedActionName,sizeof a.localizedActionName,"%s",label);
    XrResult r=xrCreateAction(actionSet,&a,out);if(XR_FAILED(r)){LOG("Create action %s: %d",name,r);return 0;}return 1;
}
static int bindings(void){
    XrPath profile;TRY(xrStringToPath(instance,"/interaction_profiles/oculus/touch_controller",&profile));
    XrActionSuggestedBinding b[10];int j=0;const char *side[]={"left","right"};
    const char *components[]={"grip/pose","squeeze/value","trigger/value","thumbstick/click"};
    XrAction a[]={poseAction,gripAction,triggerAction,restartAction};
    for(int i=0;i<2;i++)for(int k=0;k<4;k++){
        char path[128];snprintf(path,sizeof path,"/user/hand/%s/input/%s",side[i],components[k]);
        TRY(xrStringToPath(instance,path,&b[j].binding));b[j++].action=a[k];
    }
    // Lower face buttons are the feet, leaving both physical triggers for hands.
    TRY(xrStringToPath(instance,"/user/hand/left/input/x/click",&b[j].binding));b[j++].action=toeAction;
    TRY(xrStringToPath(instance,"/user/hand/right/input/a/click",&b[j].binding));b[j++].action=toeAction;
    XrInteractionProfileSuggestedBinding s={XR_TYPE_INTERACTION_PROFILE_SUGGESTED_BINDING};
    s.interactionProfile=profile;s.countSuggestedBindings=j;s.suggestedBindings=b;
    TRY(xrSuggestInteractionProfileBindings(instance,&s));return 1;
fail:return 0;
}
JNIEXPORT jboolean JNICALL Java_com_eljah_brachiorang_android_QuestLauncher_nativeInit(JNIEnv *env,jclass cls,jobject activity){
    (void)cls;shutdown(env);(*env)->GetJavaVM(env,&vm);activityRef=(*env)->NewGlobalRef(env,activity);
    PFN_xrInitializeLoaderKHR initLoader=NULL;
    TRY(xrGetInstanceProcAddr(XR_NULL_HANDLE,"xrInitializeLoaderKHR",(PFN_xrVoidFunction*)&initLoader));
    if(!initLoader)goto fail;
    XrLoaderInitInfoAndroidKHR loader={XR_TYPE_LOADER_INIT_INFO_ANDROID_KHR};loader.applicationVM=vm;loader.applicationContext=activityRef;
    TRY(initLoader((const XrLoaderInitInfoBaseHeaderKHR*)&loader));
    XrInstanceCreateInfoAndroidKHR androidInfo={XR_TYPE_INSTANCE_CREATE_INFO_ANDROID_KHR};androidInfo.applicationVM=vm;androidInfo.applicationActivity=activityRef;
    const char *ext[]={XR_KHR_ANDROID_CREATE_INSTANCE_EXTENSION_NAME,XR_KHR_OPENGL_ES_ENABLE_EXTENSION_NAME};
    XrInstanceCreateInfo ci={XR_TYPE_INSTANCE_CREATE_INFO};ci.next=&androidInfo;
    strcpy(ci.applicationInfo.applicationName,"BrachiOrang");strcpy(ci.applicationInfo.engineName,"LibGDX");ci.applicationInfo.applicationVersion=2;ci.applicationInfo.engineVersion=1;ci.applicationInfo.apiVersion=XR_MAKE_VERSION(1,0,0);
    ci.enabledExtensionCount=2;ci.enabledExtensionNames=ext;
    TRY(xrCreateInstance(&ci,&instance));
    XrSystemGetInfo si={XR_TYPE_SYSTEM_GET_INFO};si.formFactor=XR_FORM_FACTOR_HEAD_MOUNTED_DISPLAY;TRY(xrGetSystem(instance,&si,&systemId));
    PFN_xrGetOpenGLESGraphicsRequirementsKHR requirements=NULL;
    TRY(xrGetInstanceProcAddr(instance,"xrGetOpenGLESGraphicsRequirementsKHR",(PFN_xrVoidFunction*)&requirements));
    XrGraphicsRequirementsOpenGLESKHR req={XR_TYPE_GRAPHICS_REQUIREMENTS_OPENGL_ES_KHR};TRY(requirements(instance,systemId,&req));
    EGLDisplay display=eglGetCurrentDisplay();EGLContext context=eglGetCurrentContext();
    if(display==EGL_NO_DISPLAY||context==EGL_NO_CONTEXT){LOG("No LibGDX EGL context");goto fail;}
    EGLint configID=0,count=0;EGLConfig config=NULL;
    if(!eglQueryContext(display,context,EGL_CONFIG_ID,&configID))goto fail;
    EGLint attrs[]={EGL_CONFIG_ID,configID,EGL_NONE};if(!eglChooseConfig(display,attrs,&config,1,&count)||count<1)goto fail;
    XrGraphicsBindingOpenGLESAndroidKHR egl={XR_TYPE_GRAPHICS_BINDING_OPENGL_ES_ANDROID_KHR};
    egl.display=display;egl.config=config;egl.context=context;
    XrSessionCreateInfo sc={XR_TYPE_SESSION_CREATE_INFO};sc.next=&egl;sc.systemId=systemId;TRY(xrCreateSession(instance,&sc,&session));
    XrReferenceSpaceCreateInfo sp={XR_TYPE_REFERENCE_SPACE_CREATE_INFO};sp.poseInReferenceSpace=identityPose();
    sp.referenceSpaceType=XR_REFERENCE_SPACE_TYPE_LOCAL;TRY(xrCreateReferenceSpace(session,&sp,&local));
    sp.referenceSpaceType=XR_REFERENCE_SPACE_TYPE_VIEW;TRY(xrCreateReferenceSpace(session,&sp,&viewSpace));
    TRY(xrStringToPath(instance,"/user/hand/left",&handPath[0]));TRY(xrStringToPath(instance,"/user/hand/right",&handPath[1]));
    XrActionSetCreateInfo as={XR_TYPE_ACTION_SET_CREATE_INFO};strcpy(as.actionSetName,"household");strcpy(as.localizedActionSetName,"Household controls");
    TRY(xrCreateActionSet(instance,&as,&actionSet));
    if(!action(XR_ACTION_TYPE_POSE_INPUT,"hand_pose","Hand pose",&poseAction)||
       !action(XR_ACTION_TYPE_FLOAT_INPUT,"hand_grip","Attach hand",&gripAction)||
       !action(XR_ACTION_TYPE_FLOAT_INPUT,"hand_trigger","Attach hand (index)",&triggerAction)||
       !action(XR_ACTION_TYPE_BOOLEAN_INPUT,"foot_grip","Foot grab",&toeAction)||
       !action(XR_ACTION_TYPE_BOOLEAN_INPUT,"restart","Restart",&restartAction)||!bindings())goto fail;
    XrSessionActionSetsAttachInfo attach={XR_TYPE_SESSION_ACTION_SETS_ATTACH_INFO};attach.countActionSets=1;attach.actionSets=&actionSet;TRY(xrAttachSessionActionSets(session,&attach));
    for(int i=0;i<2;i++){XrActionSpaceCreateInfo ac={XR_TYPE_ACTION_SPACE_CREATE_INFO};ac.action=poseAction;ac.subactionPath=handPath[i];ac.poseInActionSpace=identityPose();TRY(xrCreateActionSpace(session,&ac,&handSpace[i]));}
    uint32_t nviews=0;TRY(xrEnumerateViewConfigurationViews(instance,systemId,XR_VIEW_CONFIGURATION_TYPE_PRIMARY_STEREO,0,&nviews,NULL));
    if(nviews!=2)goto fail;XrViewConfigurationView cfg[2]={{XR_TYPE_VIEW_CONFIGURATION_VIEW},{XR_TYPE_VIEW_CONFIGURATION_VIEW}};
    TRY(xrEnumerateViewConfigurationViews(instance,systemId,XR_VIEW_CONFIGURATION_TYPE_PRIMARY_STEREO,2,&nviews,cfg));
    uint32_t nf=0;TRY(xrEnumerateSwapchainFormats(session,0,&nf,NULL));
    if(nf==0||nf>128)goto fail;int64_t formats[128];TRY(xrEnumerateSwapchainFormats(session,nf,&nf,formats));
    int64_t format=0;for(uint32_t i=0;i<nf;i++)if(formats[i]==GL_RGBA8){format=formats[i];break;}
    if(!format)for(uint32_t i=0;i<nf;i++)if(formats[i]==GL_SRGB8_ALPHA8){format=formats[i];break;}
    if(!format){LOG("No supported color swapchain format");goto fail;}
    for(int i=0;i<2;i++){
        Eye *e=&eyes[i];e->width=cfg[i].recommendedImageRectWidth;e->height=cfg[i].recommendedImageRectHeight;
        XrSwapchainCreateInfo sw={XR_TYPE_SWAPCHAIN_CREATE_INFO};sw.usageFlags=XR_SWAPCHAIN_USAGE_COLOR_ATTACHMENT_BIT|XR_SWAPCHAIN_USAGE_SAMPLED_BIT;sw.format=format;
        sw.width=e->width;sw.height=e->height;sw.sampleCount=1;sw.faceCount=1;sw.arraySize=1;sw.mipCount=1;
        TRY(xrCreateSwapchain(session,&sw,&e->chain));TRY(xrEnumerateSwapchainImages(e->chain,0,&e->count,NULL));
        e->images=calloc(e->count,sizeof *e->images);if(!e->images||!e->count)goto fail;
        for(uint32_t j=0;j<e->count;j++)e->images[j].type=XR_TYPE_SWAPCHAIN_IMAGE_OPENGL_ES_KHR;
        TRY(xrEnumerateSwapchainImages(e->chain,e->count,&e->count,(XrSwapchainImageBaseHeader*)e->images));
        glGenFramebuffers(1,&e->framebuffer);glGenRenderbuffers(1,&e->depth);glBindRenderbuffer(GL_RENDERBUFFER,e->depth);glRenderbufferStorage(GL_RENDERBUFFER,GL_DEPTH_COMPONENT24,e->width,e->height);
    }
    ready=1;__android_log_print(ANDROID_LOG_INFO,TAG,"OpenXR native session initialized");return JNI_TRUE;
fail:shutdown(env);return JNI_FALSE;
}
static int events(void){
    XrEventDataBuffer event={XR_TYPE_EVENT_DATA_BUFFER};XrResult result;
    while((result=xrPollEvent(instance,&event))==XR_SUCCESS){
        if(event.type==XR_TYPE_EVENT_DATA_INSTANCE_LOSS_PENDING)return -1;
        if(event.type==XR_TYPE_EVENT_DATA_SESSION_STATE_CHANGED){
            XrEventDataSessionStateChanged *s=(XrEventDataSessionStateChanged*)&event;
            if(s->state==XR_SESSION_STATE_READY&&!running){XrSessionBeginInfo b={XR_TYPE_SESSION_BEGIN_INFO};b.primaryViewConfigurationType=XR_VIEW_CONFIGURATION_TYPE_PRIMARY_STEREO;if(XR_FAILED(xrBeginSession(session,&b)))return -1;running=1;}
            else if(s->state==XR_SESSION_STATE_STOPPING&&running){xrEndSession(session);running=0;lastTime=0;}
            else if(s->state==XR_SESSION_STATE_EXITING||s->state==XR_SESSION_STATE_LOSS_PENDING)return -1;
        }
        event=(XrEventDataBuffer){XR_TYPE_EVENT_DATA_BUFFER};
    }
    return result==XR_EVENT_UNAVAILABLE?0:-1;
}
static float actionFloat(XrAction action,int i,int *known){
    XrActionStateGetInfo g={XR_TYPE_ACTION_STATE_GET_INFO};g.action=action;g.subactionPath=handPath[i];XrActionStateFloat st={XR_TYPE_ACTION_STATE_FLOAT};
    *known=XR_SUCCEEDED(xrGetActionStateFloat(session,&g,&st))&&st.isActive;return *known?st.currentState:0;
}
static int actionBool(XrAction action,int i){
    XrActionStateGetInfo g={XR_TYPE_ACTION_STATE_GET_INFO};g.action=action;g.subactionPath=handPath[i];XrActionStateBoolean st={XR_TYPE_ACTION_STATE_BOOLEAN};
    return XR_SUCCEEDED(xrGetActionStateBoolean(session,&g,&st))&&st.isActive&&st.currentState;
}
static int valid(XrSpaceLocation *p){return (p->locationFlags&(XR_SPACE_LOCATION_POSITION_VALID_BIT|XR_SPACE_LOCATION_ORIENTATION_VALID_BIT))==(XR_SPACE_LOCATION_POSITION_VALID_BIT|XR_SPACE_LOCATION_ORIENTATION_VALID_BIT);}
static void projection(XrFovf f,float *o){
    float l=tanf(f.angleLeft),r=tanf(f.angleRight),b=tanf(f.angleDown),t=tanf(f.angleUp),n=.06f,far=3500;
    memset(o,0,16*sizeof(float));o[0]=2/(r-l);o[5]=2/(t-b);o[8]=(r+l)/(r-l);o[9]=(t+b)/(t-b);o[10]=-(far+n)/(far-n);o[11]=-1;o[14]=-2*far*n/(far-n);
}
static void view(XrPosef p,float *o){
    float x=-p.orientation.x,y=-p.orientation.y,z=-p.orientation.z,w=p.orientation.w;
    memset(o,0,16*sizeof(float));o[0]=1-2*(y*y+z*z);o[1]=2*(x*y+z*w);o[2]=2*(x*z-y*w);
    o[4]=2*(x*y-z*w);o[5]=1-2*(x*x+z*z);o[6]=2*(y*z+x*w);
    o[8]=2*(x*z+y*w);o[9]=2*(y*z-x*w);o[10]=1-2*(x*x+y*y);o[15]=1;
    o[12]=-(o[0]*p.position.x+o[4]*p.position.y+o[8]*p.position.z);
    o[13]=-(o[1]*p.position.x+o[5]*p.position.y+o[9]*p.position.z);
    o[14]=-(o[2]*p.position.x+o[6]*p.position.y+o[10]*p.position.z);
}
JNIEXPORT jint JNICALL Java_com_eljah_brachiorang_android_QuestLauncher_nativeFrame(JNIEnv *env,jclass cls,jobject game){
    (void)cls;if(!ready||events()<0)return -1;if(!running)return 0;
    jclass gameClass=(*env)->GetObjectClass(env,game);
    jmethodID update=(*env)->GetMethodID(env,gameClass,"xrUpdate","(FFFFFFF)V");
    jmethodID hand=(*env)->GetMethodID(env,gameClass,"xrHand","(IFFFZZZZ)V");
    jmethodID restart=(*env)->GetMethodID(env,gameClass,"xrRestart","()V");
    jmethodID eye=(*env)->GetMethodID(env,gameClass,"xrEye","([F[FIIII)V");
    if(!update||!hand||!restart||!eye)return -1;
    XrFrameWaitInfo wi={XR_TYPE_FRAME_WAIT_INFO};XrFrameState fs={XR_TYPE_FRAME_STATE};
    if(XR_FAILED(xrWaitFrame(session,&wi,&fs)))return -1;
    XrFrameBeginInfo bi={XR_TYPE_FRAME_BEGIN_INFO};if(XR_FAILED(xrBeginFrame(session,&bi)))return -1;
    XrCompositionLayerProjection layer={XR_TYPE_COMPOSITION_LAYER_PROJECTION};XrCompositionLayerProjectionView pv[2]={{XR_TYPE_COMPOSITION_LAYER_PROJECTION_VIEW},{XR_TYPE_COMPOSITION_LAYER_PROJECTION_VIEW}};
    layer.space=local;layer.viewCount=2;layer.views=pv;
    const XrCompositionLayerBaseHeader *layers[1]={(const XrCompositionLayerBaseHeader*)&layer};int drawn=0,fatal=0;
    if(fs.shouldRender){
        XrViewLocateInfo li={XR_TYPE_VIEW_LOCATE_INFO};li.viewConfigurationType=XR_VIEW_CONFIGURATION_TYPE_PRIMARY_STEREO;li.displayTime=fs.predictedDisplayTime;li.space=local;
        XrViewState vs={XR_TYPE_VIEW_STATE};XrView v[2]={{XR_TYPE_VIEW},{XR_TYPE_VIEW}};uint32_t count=0;
        XrSpaceLocation head={XR_TYPE_SPACE_LOCATION};
        if(XR_FAILED(xrLocateViews(session,&li,&vs,2,&count,v))||count!=2||
           (vs.viewStateFlags&(XR_VIEW_STATE_ORIENTATION_VALID_BIT|XR_VIEW_STATE_POSITION_VALID_BIT))!=(XR_VIEW_STATE_ORIENTATION_VALID_BIT|XR_VIEW_STATE_POSITION_VALID_BIT)||
           XR_FAILED(xrLocateSpace(viewSpace,local,fs.predictedDisplayTime,&head))||!valid(&head))goto end;
        XrQuaternionf q=head.pose.orientation;XrVector3f p=head.pose.position;
        float dt=lastTime?(float)((fs.predictedDisplayTime-lastTime)*1e-9):.014f;lastTime=fs.predictedDisplayTime;dt=fmaxf(0,fminf(.05f,dt));
        (*env)->CallVoidMethod(env,game,update,dt,p.x,p.y,p.z,-2*(q.x*q.z+q.w*q.y),-2*(q.y*q.z-q.w*q.x),-(1-2*(q.x*q.x+q.y*q.y)));
        XrActiveActionSet aa={actionSet,XR_NULL_PATH};XrActionsSyncInfo sync={XR_TYPE_ACTIONS_SYNC_INFO};sync.countActiveActionSets=1;sync.activeActionSets=&aa;
        if(XR_SUCCEEDED(xrSyncActions(session,&sync))){
            int reset=0;
            for(int i=0;i<2;i++){
                XrSpaceLocation h={XR_TYPE_SPACE_LOCATION};int toe=actionBool(toeAction,i),squeezeKnown,triggerKnown;
                float squeeze=actionFloat(gripAction,i,&squeezeKnown),trigger=actionFloat(triggerAction,i,&triggerKnown);
                int buttonsKnown=squeezeKnown||triggerKnown;
                int grip=squeeze>(oldGrip[i]?.30f:.45f)||trigger>.55f;
                if(buttonsKnown)oldGrip[i]=grip;
                // Position must be tracked, not merely predicted/valid; buttons
                // are still sent when the controller is occluded.
                int tracked=XR_SUCCEEDED(xrLocateSpace(handSpace[i],local,fs.predictedDisplayTime,&h))&&valid(&h)&&
                    (h.locationFlags&XR_SPACE_LOCATION_POSITION_TRACKED_BIT);
                (*env)->CallVoidMethod(env,game,hand,i,tracked?h.pose.position.x:0.f,tracked?h.pose.position.y:0.f,tracked?h.pose.position.z:0.f,
                    (jboolean)tracked,(jboolean)buttonsKnown,(jboolean)grip,(jboolean)(toe&&!oldToe[i]));
                oldToe[i]=toe;reset|=actionBool(restartAction,i);
            }
            if(reset&&!oldRestart)(*env)->CallVoidMethod(env,game,restart);oldRestart=reset;
        }
        GLint oldfb=0;glGetIntegerv(GL_FRAMEBUFFER_BINDING,&oldfb);drawn=1;
        for(int i=0;i<2;i++){
            Eye *e=&eyes[i];uint32_t index=0;XrSwapchainImageAcquireInfo ai={XR_TYPE_SWAPCHAIN_IMAGE_ACQUIRE_INFO};
            XrSwapchainImageWaitInfo sw={XR_TYPE_SWAPCHAIN_IMAGE_WAIT_INFO};sw.timeout=XR_INFINITE_DURATION;XrSwapchainImageReleaseInfo ri={XR_TYPE_SWAPCHAIN_IMAGE_RELEASE_INFO};
            if(XR_FAILED(xrAcquireSwapchainImage(e->chain,&ai,&index))||XR_FAILED(xrWaitSwapchainImage(e->chain,&sw))){drawn=0;fatal=1;break;}
            glBindFramebuffer(GL_FRAMEBUFFER,e->framebuffer);glFramebufferTexture2D(GL_FRAMEBUFFER,GL_COLOR_ATTACHMENT0,GL_TEXTURE_2D,e->images[index].image,0);
            glFramebufferRenderbuffer(GL_FRAMEBUFFER,GL_DEPTH_ATTACHMENT,GL_RENDERBUFFER,e->depth);
            if(glCheckFramebufferStatus(GL_FRAMEBUFFER)!=GL_FRAMEBUFFER_COMPLETE){drawn=0;fatal=1;}
            if(drawn){
                glViewport(0,0,e->width,e->height);glDisable(GL_SCISSOR_TEST);glDepthMask(GL_TRUE);glClearColor(.095f,.12f,.15f,1);glClear(GL_COLOR_BUFFER_BIT|GL_DEPTH_BUFFER_BIT);
                float pr[16],vi[16];projection(v[i].fov,pr);view(v[i].pose,vi);
                jfloatArray arrP=(*env)->NewFloatArray(env,16),arrV=(*env)->NewFloatArray(env,16);
                (*env)->SetFloatArrayRegion(env,arrP,0,16,pr);(*env)->SetFloatArrayRegion(env,arrV,0,16,vi);
                (*env)->CallVoidMethod(env,game,eye,arrP,arrV,0,0,(jint)e->width,(jint)e->height);
                (*env)->DeleteLocalRef(env,arrP);(*env)->DeleteLocalRef(env,arrV);
                if((*env)->ExceptionCheck(env)){drawn=0;fatal=1;}
                glFlush();
            }
            glBindFramebuffer(GL_FRAMEBUFFER,oldfb);if(XR_FAILED(xrReleaseSwapchainImage(e->chain,&ri))){drawn=0;fatal=1;}
            pv[i].pose=v[i].pose;pv[i].fov=v[i].fov;pv[i].subImage.swapchain=e->chain;pv[i].subImage.imageRect.extent.width=e->width;pv[i].subImage.imageRect.extent.height=e->height;
            if(fatal)break;
        }
    }
end:;
    XrFrameEndInfo ei={XR_TYPE_FRAME_END_INFO};ei.displayTime=fs.predictedDisplayTime;ei.environmentBlendMode=XR_ENVIRONMENT_BLEND_MODE_OPAQUE;ei.layerCount=drawn?1:0;ei.layers=drawn?layers:NULL;
    if(XR_FAILED(xrEndFrame(session,&ei)))fatal=1;
    (*env)->DeleteLocalRef(env,gameClass);return fatal?-1:drawn;
}
JNIEXPORT void JNICALL Java_com_eljah_brachiorang_android_QuestLauncher_nativeShutdown(JNIEnv *env,jclass cls){(void)cls;shutdown(env);}
