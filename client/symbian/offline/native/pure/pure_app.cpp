// Direct Window Server events and surfaces. No Qt/Avkon application exists.
#include <w32std.h>
#include <coedef.h>
#include <apgwgnam.h>
#include <fbs.h>
#include <bitdev.h>
#include <math.h>
#include <e32debug.h>
#include <hwrmvibra.h>
#include "pure_host.h"
#include "pure_data_picker.h"
#include "../host_api.h"
#include "../native_keyboard.h"
#include "../raw_key_bridge.h"
#include "../symbian_timer.h"
#ifndef GUNNY_SOFTWARE
#include <EGL/egl.h>
#endif
using namespace Gunny;
namespace {
int savedArgc;char** savedArgv;std::string assetPath,profilePath,smokePath,onlinePath,rolePath,startupPath,dataConfigPath,dataRelative,configuredAsset;bool auditRequested=false,petAuditRequested=false,explicitPak=false,pickerNeeded=false;
static void startupStage(const std::string& value){
    trace(value);
    if(!startupPath.empty()){
        std::string line=value+"\n";
        writeFile(startupPath,line.data(),line.size(),true);
    }
}
#ifdef GUNNY_SOFTWARE
static bool startupReadySent=false,launchedByE72Starter=false;
static void signalStartupReady(){
    if(launchedByE72Starter&&!startupReadySent){startupReadySent=true;RProcess::Rendezvous(KErrNone);}
}
#else
static void signalStartupReady(){}
#endif
static void setLauncherFlag(){
#ifdef GUNNY_SOFTWARE
    launchedByE72Starter=true;
#endif
}
class GameControl;GameControl* control=0;
static Text form(int part,const Text* input=0,int index=0){
    // The E72 main thread has a strict stack limit. Keep the form's 16 KiB
    // UTF-16 buffer on the heap and use it directly for the returned text.
    Text result(8192,0);
    int n=gunny_form_text(part,index,input?input->data():0,input?input->size():0,&result[0],8192);
    result.resize(clamp(n,0,8192));return result;
}
class EventPump:public CActive {
 RWsSession& ws_;bool redraw_;void(*callback_)(void*,bool);void* context_;
 void RunL(){callback_(context_,redraw_);arm();}void DoCancel(){if(redraw_)ws_.RedrawReadyCancel();else ws_.EventReadyCancel();}
public:EventPump(RWsSession& ws,bool redraw,void(*callback)(void*,bool),void* context):CActive(EPriorityStandard),ws_(ws),redraw_(redraw),callback_(callback),context_(context){CActiveScheduler::Add(this);}~EventPump(){Cancel();}void arm(){if(redraw_)ws_.RedrawReady(&iStatus);else ws_.EventReady(&iStatus);SetActive();}
};
// Completion targets the GUI thread even when a Java worker requests audio/UI.
class GuiNotify:public CActive {
 RThread owner_;RMutex gate_;bool queued_;TCallBack callback_;
 void RunL(){gate_.Wait();queued_=false;iStatus=KRequestPending;SetActive();gate_.Signal();callback_.CallBack();}
 void DoCancel(){gate_.Wait();if(!queued_){queued_=true;TRequestStatus* status=&iStatus;owner_.RequestComplete(status,KErrCancel);}gate_.Signal();}
public:GuiNotify(TCallBack callback):CActive(EPriorityStandard),queued_(false),callback_(callback){User::LeaveIfError(owner_.Open(RThread().Id(),EOwnerProcess));User::LeaveIfError(gate_.CreateLocal());CActiveScheduler::Add(this);iStatus=KRequestPending;SetActive();}
 ~GuiNotify(){Cancel();owner_.Close();gate_.Close();}
 void signal(){gate_.Wait();if(!queued_){queued_=true;TRequestStatus* status=&iStatus;owner_.RequestComplete(status,KErrNone);}gate_.Signal();}
};
class GameControl:public Platform {
    RWsSession ws_;RWindowGroup group_;RWindow window_;CWsScreenDevice* screen_;CWindowGc* gc_;EventPump* events_;EventPump* redraws_;DataPicker* picker_;CAsyncCallBack* pickerRequest_;bool selectingAtStartup_;
    static void events(void* context,bool redraw){static_cast<GameControl*>(context)->event(redraw);}
    RWindow& Window(){return window_;}
    void DrawNow(bool invalidate=true){
        if(invalidate)window_.Invalidate();
#ifdef GUNNY_SOFTWARE
        else{
            // The synchronous frame may already have cleared a redraw event
            // queued by Invalidate(). Avoid a second framebuffer BitBlt.
            RRegion invalid;
            window_.GetInvalidRegion(invalid);
            bool empty=invalid.IsEmpty()&&!invalid.CheckError();
            invalid.Close();
            if(empty)return;
        }
#endif
        window_.BeginRedraw();gc_->Activate(window_);
        Draw(TRect(TPoint(0,0),TSize(GUNNY_WIDTH,GUNNY_HEIGHT)));
        gc_->Deactivate();window_.EndRedraw();ws_.Flush();
    }
    void event(bool redraw){if(redraw){TWsRedrawEvent e;ws_.GetRedraw(e);if(e.Handle()==3){if(picker_)picker_->draw(false);}else DrawNow(false);return;}TWsEvent e;ws_.GetEvent(e);int type=e.Type();if(type==EEventKeyDown||type==EEventKeyUp||type==EEventKey)key(*e.Key(),TEventCode(type));else if(type==EEventPointer){if(!picker_||!picker_->active()||e.Handle()==3)HandlePointerEventL(*e.Pointer());}else if(type==EEventFocusGained)foreground(true);else if(type==EEventFocusLost)foreground(false);}

    Host* host_;CHWRMVibra* vibra_;NativeFrameTimer timer_;CAsyncCallBack* starter_;GuiNotify* service_;GuiNotify* dialog_;
    CFbsBitmap* frame_;Bitmap frameView_;bool locked_,ready_,foreground_,nested_,checking_,dialogOpen_;TUint guiThread_;int nextTick_,reportAt_,frames_,trailStride_,updateMs_,drawMs_,gcMs_,presentMs_,smokeAt_,smokeStage_,auditIndex_,auditPhase_;
    RawKeyBridge keys_;std::map<int,CFont*> fonts_;Text dialogTitle_,dialogBody_,dialogValue_;bool dialogEditable_;int dialogBackground_,dialogMax_;
#ifndef GUNNY_SOFTWARE
    EGLDisplay display_;EGLContext context_;EGLSurface surface_;
#endif
    static TInt start(TAny* p){return static_cast<GameControl*>(p)->startGame();}
    static TInt services(TAny* p){GameControl* app=static_cast<GameControl*>(p);if(app->host_->stopped>=0)app->requestStop(app->host_->stopped);else app->host_->services();return 0;}
    static TInt dialog(TAny* p){static_cast<GameControl*>(p)->showDialog();return 0;}
    static TInt chooseData(TAny* p){
        GameControl* app=static_cast<GameControl*>(p);
        if(app->ready_&&!app->dialogOpen_&&app->picker_&&!app->picker_->active()){
            app->timer_.stop();app->keys_.clear();app->picker_->begin(false,
                configuredAsset.empty()?assetPath:configuredAsset,dataRelative,dataConfigPath);
        }
        return 0;
    }
    void finishDataPicker(){
        const std::string& path=picker_->chosen();
        if(!path.empty()){
            configuredAsset=path;
            if(selectingAtStartup_)assetPath=path;
        }
        keys_.clear();
        if(selectingAtStartup_)CActiveScheduler::Stop();
        else if(ready_&&nested_&&foreground_)timer_.start(1);
    }
    bool chooseStartupData(){
        selectingAtStartup_=true;picker_->begin(true,assetPath,dataRelative,dataConfigPath);
        signalStartupReady();
        CActiveScheduler::Start();selectingAtStartup_=false;
        return !picker_->chosen().empty();
    }
    static void frame(void* p){static_cast<GameControl*>(p)->tick();}
    CFont* font(int height,bool bold=false){int key=height*2+(bold?1:0);std::map<int,CFont*>::iterator it=fonts_.find(key);if(it!=fonts_.end())return it->second;TFontSpec spec(_L("Nokia Sans S60"),height);spec.iFontStyle.SetStrokeWeight(bold?EStrokeWeightBold:EStrokeWeightNormal);CFont* value=0;if(screen_->GetNearestFontInPixels(value,spec)!=KErrNone)return 0;fonts_[key]=value;return value;}
    int startGame(){ready_=true;startupStage("native_window_aot_start");gunny_aot_main(savedArgc,savedArgv);CActiveScheduler::Stop();return 0;}
    void paint(){
#ifndef GUNNY_SOFTWARE
        if(eglGetCurrentContext()!=context_&&!eglMakeCurrent(display_,surface_,surface_,context_)){trace("native_egl_make_current_failed "+number(eglGetError()));host_->failed=true;requestStop(20);return;}
#endif
        int started=host_->clock.elapsed();
        host_->begin();if(!host_->smoke.empty()&&!checking_){checking_=true;if(gunny_dispatch(8,0,0,0)<0){host_->failed=true;requestStop(8);}}if(host_->stopped<0)gunny_dispatch(1,0,0,0);paintDialog();host_->end();
        int drawn=host_->clock.elapsed();drawMs_+=drawn-started;
        // Outside Host::begin/end: finalizers may acquire the image mutex.
        gunny_dispatch(14,0,0,0);
        int collected=host_->clock.elapsed();gcMs_+=collected-drawn;
#ifdef GUNNY_SOFTWARE
        DrawNow();
#else
        // Present outside the Window Server BeginRedraw/EndRedraw transaction.
        // A GL frame must not invalidate and synchronously redraw the WS window.
        if(!eglSwapBuffers(display_,surface_)){trace("native_egl_swap_failed "+number(eglGetError()));host_->failed=true;requestStop(21);return;}
#endif
        presentMs_+=host_->clock.elapsed()-collected;
        ++frames_;
    }
    void tick(){if(!ready_||!foreground_||host_->stopped>=0||(picker_&&picker_->active()))return;int now=host_->clock.elapsed();if(now>=nextTick_){int period=clamp(gunny_dispatch(0,0,0,0),1,100);updateMs_+=host_->clock.elapsed()-now;nextTick_+=period;paint();int finished=host_->clock.elapsed();if(nextTick_<=finished)nextTick_=finished+clamp((finished-nextTick_)/4+3,3,10);}if(now-reportAt_>=5000){
        int interval=maximum(1,now-reportAt_);
        if(frames_>0){
            int fps=frames_*1000/interval;
            int stride=trailStride_;
            if(fps<15)stride=4;else if(fps<22)stride=maximum(2,stride);else if(fps>=27)stride=maximum(1,stride/2);
            if(stride!=trailStride_){trailStride_=stride;gunny_dispatch(15,stride,0,0);}
        }
        char line[768];sprintf(line,"native_frame mode=%d fps=%.1f decoded=%u upload_KiB=%u cache_KiB=%d decoded_KiB=%d pak_cache_KiB=%d pak_hits=%u pak_reads=%u pak_fail=%u raw_fail=%u gl_fail=%u images=%u pak_ms=%u png_ms=%u raw_ms=%u texture_ms=%u update_ms/frame=%d draw_ms/frame=%d gc_ms/frame=%d present_ms/frame=%d trail_stride=%d",gunny_dispatch(7,0,0,0),frames_*1000.0/maximum(1,now-reportAt_),unsigned(host_->decodes),unsigned(host_->uploads/1024),host_->renderer().bytes()/1024,host_->decodedBytes()/1024,host_->pakCacheBytes()/1024,unsigned(host_->pakCacheHits()),unsigned(host_->pakReadCalls()),unsigned(host_->pakReadFailures),unsigned(host_->rawReadFailures),unsigned(host_->gpuFailures),unsigned(host_->images().size()),unsigned(host_->pakReadUs/1000),unsigned(host_->pngDecodeUs/1000),unsigned(host_->rawReadUs/1000),unsigned(host_->textureUs/1000),updateMs_/maximum(1,frames_),drawMs_/maximum(1,frames_),gcMs_/maximum(1,frames_),presentMs_/maximum(1,frames_),trailStride_);trace(line);frames_=updateMs_=drawMs_=gcMs_=presentMs_=0;reportAt_=now;}if(!host_->smoke.empty()&&now>=smokeAt_)smoke();if(host_->stopped<0)timer_.start(clamp(nextTick_-int(host_->clock.elapsed()),1,100));}
    void smoke(){
        if(smokeStage_==33){host_->capture("pet-battle");if(gunny_dispatch(6,22,0,0)<0){requestStop(8);return;}smokeStage_=34;smokeAt_=host_->clock.elapsed()+1200;return;}
        if(smokeStage_==34){host_->capture("pet-cast");trace("native_pet_audit_passed");writeFile(host_->profile+"/smoke.result","PASS\n",5);requestStop(0);return;}
        if(smokeStage_==32){host_->capture("pet-"+number(auditIndex_));if(++auditIndex_>=81){smokeStage_=33;if(gunny_dispatch(6,21,0,0)<0){requestStop(8);return;}smokeAt_=host_->clock.elapsed()+6000;return;}if(gunny_dispatch(6,20,auditIndex_,0)<0){requestStop(8);return;}smokeAt_=host_->clock.elapsed()+1200;return;}
        static const int actions[]={0,1,2,3,3,3,4,4,4,6,11,5,5,10,7,8,9,16,9,17,19,18,12,14,12,15,12,15,12,13};
        static const int values[]={0,0,0,0,1,2,0,2,1,0,0,0,1,0,0,0,0,19,0,0,0,0,0,40,0,0,0,5,0,0};
        static const char* names[]={"sound","intro","home","bag","shop-equipment","shop-fashion","shop-props","forge-strengthen","forge-transfer","forge-refine","quests","achievements","rooms-free","rooms-team","dungeon-room","practice-room","practice-battle","practice-flight","minotaure-ready","minotaure-flight","bpow-zoom","bpow-checked","practice-side-two","home-return","bot-battle","home-after-bot","ant-cave","home-after-ants","tribal-boss","home-return-final","saved"};
        if(smokeStage_==31){int result=0;if(auditPhase_==0){++auditIndex_;if(auditIndex_<gunny_dispatch(7,9,0,0))result=gunny_dispatch(6,14,1000+auditIndex_,0);else{auditPhase_=1;auditIndex_=1;result=gunny_dispatch(6,15,1,0);}}else{++auditIndex_;if(auditIndex_<=6)result=gunny_dispatch(6,15,auditIndex_,0);else{trace("offline_audit_passed");requestStop(0);return;}}if(result<0){requestStop(8);return;}smokeAt_=host_->clock.elapsed()+5500;return;}
        host_->capture(names[smokeStage_]);if(smokeStage_==30){if(petAuditRequested){smokeStage_=32;auditIndex_=0;gunny_dispatch(6,20,0,0);smokeAt_=host_->clock.elapsed()+1200;return;}trace("offline_smoke_passed");writeFile(host_->profile+"/smoke.result","PASS\n",5);if(auditRequested){smokeStage_=31;auditIndex_=auditPhase_=0;gunny_dispatch(6,14,1000,0);smokeAt_=host_->clock.elapsed()+5500;}else requestStop(host_->failed?2:0);return;}int result=gunny_dispatch(6,actions[smokeStage_],values[smokeStage_],0);trace("offline_smoke_action "+number(smokeStage_)+" "+number(result));if(result<0){requestStop(3);return;}++smokeStage_;smokeAt_=host_->clock.elapsed()+((smokeStage_==16||smokeStage_==24||smokeStage_==26||smokeStage_==28)?6000:(smokeStage_==17||smokeStage_==19||smokeStage_==20)?700:1200);
    }
    void showDialog(){if(dialogOpen_||!ready_||form(8)!=ascii("1"))return;dialogTitle_=form(0);dialogBody_=form(1);dialogValue_=form(2);int maximumSize=atoi(utf8(form(6)).c_str());dialogMax_=maximumSize>0?minimum(511,maximumSize):511;dialogEditable_=maximumSize>0;if(!host_->online.empty()&&!dialogBody_.empty()){trace("native_online_alert "+utf8(dialogBody_));host_->failed=true;requestStop(19);return;}Bitmap background=host_->snapshot();if(!background.empty()){int args[]={background.width,background.height,1};dialogBackground_=host_->command(17,args,3,0,0,reinterpret_cast<int*>(background.data()),background.width*background.height,Text());}dialogOpen_=true;keys_.clear();}
    void finishDialog(bool accept){if(!dialogOpen_)return;if(accept&&dialogEditable_)form(2,&dialogValue_);dialogOpen_=false;if(dialogBackground_>0){int id=dialogBackground_;host_->command(19,&id,1,0,0,0,0,Text());dialogBackground_=0;}keys_.clear();int command=atoi(utf8(form(accept?13:12)).c_str());gunny_dispatch(5,command,0,0);}
    void paintDialog(){if(!dialogOpen_)return;State previous=host_->state;host_->state.target=0;host_->state.clip=Gunny::Rect(0,0,GUNNY_WIDTH,GUNNY_HEIGHT);if(dialogBackground_>0)host_->drawRegion(dialogBackground_,0,0,GUNNY_WIDTH,GUNNY_HEIGHT,0,0,0);form(4,&dialogValue_);host_->state=previous;}

public:
    GameControl():group_(ws_),window_(ws_),screen_(0),gc_(0),events_(0),redraws_(0),picker_(0),pickerRequest_(0),selectingAtStartup_(false),host_(0),vibra_(0),starter_(0),service_(0),dialog_(0),frame_(0),locked_(false),ready_(false),foreground_(true),nested_(false),checking_(false),dialogOpen_(false),guiThread_(TUint(RThread().Id())),nextTick_(0),reportAt_(0),frames_(0),trailStride_(1),updateMs_(0),drawMs_(0),gcMs_(0),presentMs_(0),smokeAt_(500),smokeStage_(0),auditIndex_(0),auditPhase_(0),dialogEditable_(false),dialogBackground_(0),dialogMax_(511)
#ifndef GUNNY_SOFTWARE
    ,display_(EGL_NO_DISPLAY),context_(EGL_NO_CONTEXT),surface_(EGL_NO_SURFACE)
#endif
    {control=this;}
    void ConstructL(){startupStage("native_window_connect");User::LeaveIfError(ws_.Connect());startupStage("native_ws_connected");group_=RWindowGroup(ws_);window_=RWindow(ws_);User::LeaveIfError(RFbsSession::Connect());startupStage("native_fbs_connected");screen_=new(ELeave)CWsScreenDevice(ws_);User::LeaveIfError(screen_->Construct(0));startupStage("native_screen_constructed");startupStage("native_screen_size "+number(screen_->SizeInPixels().iWidth)+"x"+number(screen_->SizeInPixels().iHeight));if(screen_->SizeInPixels().iWidth<GUNNY_WIDTH||screen_->SizeInPixels().iHeight<GUNNY_HEIGHT)User::Leave(KErrNotSupported);User::LeaveIfError(screen_->CreateContext(gc_));startupStage("native_gc_created");User::LeaveIfError(group_.Construct(1,ETrue));startupStage("native_group_created");CApaWindowGroupName* name=CApaWindowGroupName::NewLC(ws_);name->SetAppUid(TUid::Uid(GUNNY_WIDTH==320?0xE1247925:0xE1247924));name->SetCaptionL(_L("Gunny"));name->SetWindowGroupName(group_);CleanupStack::PopAndDestroy(name);group_.EnableReceiptOfFocus(ETrue);group_.SetOrdinalPosition(0);User::LeaveIfError(window_.Construct(group_,2));window_.SetExtent(TPoint(0,0),TSize(GUNNY_WIDTH,GUNNY_HEIGHT));window_.SetVisible(ETrue);window_.Activate();startupStage("native_window_ready");events_=new(ELeave)EventPump(ws_,false,events,this);redraws_=new(ELeave)EventPump(ws_,true,events,this);events_->arm();redraws_->arm();
        picker_=new(ELeave)DataPicker(ws_,*screen_,*gc_);picker_->constructL(group_);
        if(pickerNeeded&&!chooseStartupData())User::Leave(KErrCancel);
        startupStage("native_pak "+assetPath+" bytes="+number(fileSize(assetPath)));
#ifdef GUNNY_SOFTWARE
        frame_=new(ELeave)CFbsBitmap;
        TInt frameError=frame_->Create(TSize(GUNNY_WIDTH,GUNNY_HEIGHT),EColor16MU);
        if(frameError!=KErrNone){
            startupStage("native_frame32_error "+number(frameError));
            User::LeaveIfError(frame_->Create(TSize(GUNNY_WIDTH,GUNNY_HEIGHT),EColor64K));
            if(!frameView_.allocate(GUNNY_WIDTH,GUNNY_HEIGHT))User::Leave(KErrNoMemory);
        }
        startupStage("native_cpu_frame_mode "+number(frame_->DisplayMode()));
        lockFrame();frameView_.fill(0xff000000);unlockFrame();
#else
        display_=eglGetDisplay(EGL_DEFAULT_DISPLAY);
        if(display_==EGL_NO_DISPLAY||!eglInitialize(display_,0,0)){
            startupStage("native_egl_initialize_error "+number(eglGetError()));User::Leave(KErrNotSupported);
        }
        const EGLint contextAttributes[]={EGL_CONTEXT_CLIENT_VERSION,2,EGL_NONE};
        for(int pixelFormat=0;pixelFormat<2;pixelFormat++){
            const EGLint attributes[]={EGL_SURFACE_TYPE,EGL_WINDOW_BIT,EGL_RENDERABLE_TYPE,EGL_OPENGL_ES2_BIT,
                EGL_RED_SIZE,pixelFormat?5:8,EGL_GREEN_SIZE,pixelFormat?6:8,EGL_BLUE_SIZE,pixelFormat?5:8,
                EGL_DEPTH_SIZE,0,EGL_STENCIL_SIZE,0,EGL_NONE};
            EGLConfig config;EGLint found=0;
            if(!eglChooseConfig(display_,attributes,&config,1,&found)||!found){
                startupStage("native_egl_config_error "+number(eglGetError()));continue;
            }
            context_=eglCreateContext(display_,config,EGL_NO_CONTEXT,contextAttributes);
            if(context_!=EGL_NO_CONTEXT)
                surface_=eglCreateWindowSurface(display_,config,reinterpret_cast<EGLNativeWindowType>(&Window()),0);
            if(context_!=EGL_NO_CONTEXT&&surface_!=EGL_NO_SURFACE&&eglMakeCurrent(display_,surface_,surface_,context_)){
                startupStage(pixelFormat?"native_egl_rgb565":"native_egl_rgb888");break;
            }
            startupStage("native_egl_surface_error "+number(eglGetError()));
            if(surface_!=EGL_NO_SURFACE)eglDestroySurface(display_,surface_);
            if(context_!=EGL_NO_CONTEXT)eglDestroyContext(display_,context_);
            surface_=EGL_NO_SURFACE;context_=EGL_NO_CONTEXT;
        }
        if(context_==EGL_NO_CONTEXT||surface_==EGL_NO_SURFACE)User::Leave(KErrNotSupported);
        eglSwapInterval(display_,1);
#endif
        host_=new Host(*this);host_->smoke=smokePath;host_->online=onlinePath;host_->role=rolePath;host_->testing=!smokePath.empty()||!onlinePath.empty();std::string error;if(!host_->open(assetPath,profilePath,error)){
            startupStage("native_startup_failed "+error);
            if(!explicitPak&&error!="Cannot create profile directory"){
                if(!chooseStartupData())User::Leave(KErrCancel);
                if(!host_->open(assetPath,profilePath,error)){
                    startupStage("native_startup_failed "+error);User::Leave(KErrCorrupt);
                }
            }else User::Leave(KErrCorrupt);
        }if(!host_->initialize()){startupStage("native_renderer_initialize_failed");User::Leave(KErrNotSupported);}startupStage("native_renderer_initialized");timer_.callback(frame,this);starter_=new(ELeave)CAsyncCallBack(TCallBack(start,this),CActive::EPriorityStandard);service_=new(ELeave) GuiNotify(TCallBack(services,this));dialog_=new(ELeave) GuiNotify(TCallBack(dialog,this));pickerRequest_=new(ELeave)CAsyncCallBack(TCallBack(chooseData,this),CActive::EPriorityStandard);starter_->CallBack();}
    ~GameControl(){timer_.stop();vibration(0,0);delete vibra_;delete events_;delete redraws_;delete starter_;delete service_;delete dialog_;delete pickerRequest_;delete picker_;delete host_;for(std::map<int,CFont*>::iterator i=fonts_.begin();i!=fonts_.end();++i)screen_->ReleaseFont(i->second);unlockFrame();delete frame_;
#ifndef GUNNY_SOFTWARE
        if(display_!=EGL_NO_DISPLAY){eglMakeCurrent(display_,EGL_NO_SURFACE,EGL_NO_SURFACE,EGL_NO_CONTEXT);if(surface_!=EGL_NO_SURFACE)eglDestroySurface(display_,surface_);if(context_!=EGL_NO_CONTEXT)eglDestroyContext(display_,context_);eglTerminate(display_);}
#endif
        delete gc_;delete screen_;window_.Close();group_.Close();ws_.Close();RFbsSession::Disconnect();control=0;
    }
    void loop(){nested_=true;signalStartupReady();nextTick_=host_->clock.elapsed();timer_.start(1);CActiveScheduler::Start();nested_=false;timer_.stop();}
    void requestStop(int result){if(!host_)return;host_->stopped=result;if(!uiThread()){if(service_)service_->signal();return;}timer_.stop();if(nested_)CActiveScheduler::Stop();}
    void vibration(int duration,int intensity){
        if(duration<=0||intensity<=0||!foreground_){if(vibra_){TRAP_IGNORE(vibra_->StopVibraL());}return;}
        if(!vibra_){TRAPD(error,vibra_=CHWRMVibra::NewL());if(error!=KErrNone)return;}
        TRAPD(error,vibra_->StartVibraL(duration,intensity));
        if(error==KErrNotSupported){TRAP_IGNORE(vibra_->StartVibraL(Max(1,duration*intensity/100)));}
    }
    void requestDialog(){if(dialog_)dialog_->signal();}void requestDataLocation(){if(pickerRequest_&&uiThread())pickerRequest_->CallBack();}void wakeServices(){if(service_)service_->signal();}
    void lockFrame(){
#ifdef GUNNY_SOFTWARE
        if(frame_&&!locked_){
            frame_->LockHeap();locked_=true;
            if(frame_->DisplayMode()==EColor16MU)
                frameView_.attach(reinterpret_cast<uint32_t*>(frame_->DataAddress()),GUNNY_WIDTH,GUNNY_HEIGHT,CFbsBitmap::ScanLineLength(GUNNY_WIDTH,EColor16MU)/4,false);
        }
#endif
    }
    void unlockFrame(){
        if(locked_&&frame_){
#ifdef GUNNY_SOFTWARE
            if(frame_->DisplayMode()==EColor64K){
                unsigned char* destination=reinterpret_cast<unsigned char*>(frame_->DataAddress());
                int stride=CFbsBitmap::ScanLineLength(GUNNY_WIDTH,EColor64K);
                for(int y=0;y<GUNNY_HEIGHT;y++){
                    uint16_t* row=reinterpret_cast<uint16_t*>(destination+y*stride);
                    const uint32_t* source=frameView_.row(y);
                    for(int x=0;x<GUNNY_WIDTH;x++){
                        uint32_t p=source[x];
                        row[x]=uint16_t(((p>>8)&0xf800)|((p>>5)&0x07e0)|((p>>3)&0x001f));
                    }
                }
            }
#endif
            frame_->UnlockHeap();locked_=false;
        }
    }
    bool uiThread()const{return TUint(RThread().Id())==guiThread_;}
    Bitmap& framebuffer(){return frameView_;}
    int textWidth(const Text& text,int height,bool bold){CFont* f=font(height,bold);return f?f->TextWidthInPixels(TPtrC(text.data(),text.size())):int(text.size())*height/2;}
    Bitmap primitive(int op,const int* a,int height,int stroke,uint32_t color,const Text& text,Gunny::Rect& bounds){int x=a[1],y=a[2],w=a[3],h=a[4];if(op==31)bounds=Gunny::Rect(x,y,maximum(1,textWidth(text,height,false)+4),height*2);else if(op==28){int l=minimum(x,minimum(w,a[5])),t=minimum(y,minimum(h,a[6]));bounds=Gunny::Rect(l,t,maximum(x,maximum(w,a[5]))-l+1,maximum(y,maximum(h,a[6]))-t+1);}else bounds=Gunny::Rect(x,y,w+1,h+1);if(bounds.w<1||bounds.h<1||bounds.w>4096||bounds.h>4096)return Bitmap();CFbsBitmap* bitmap=new(ELeave) CFbsBitmap;if(bitmap->Create(TSize(bounds.w,bounds.h),EColor16MA)!=KErrNone){delete bitmap;return Bitmap();}bitmap->LockHeap();memset(bitmap->DataAddress(),0,CFbsBitmap::ScanLineLength(bounds.w,EColor16MA)*bounds.h);bitmap->UnlockHeap();CFbsBitmapDevice* device=0;CFbsBitGc* gc=0;TRAPD(error,device=CFbsBitmapDevice::NewL(bitmap));if(error||device->CreateContext(gc)!=KErrNone){delete device;delete bitmap;return Bitmap();}gc->SetOrigin(TPoint(-bounds.x,-bounds.y));TRgb ink(color);ink.SetAlpha(255);gc->SetPenColor(ink);gc->SetPenStyle(stroke?CGraphicsContext::EDottedPen:CGraphicsContext::ESolidPen);gc->SetBrushColor(ink);gc->SetBrushStyle(op==24||op==26||op==28?CGraphicsContext::ESolidBrush:CGraphicsContext::ENullBrush);TRect r(x,y,x+w+1,y+h+1);if(op==24||op==25)gc->DrawRoundRect(r,TSize(a[5]/2,a[6]/2));else if(op==26||op==27){double start=a[5]*3.141592653589793/180.0,end=(a[5]+a[6])*3.141592653589793/180.0;TPoint p0(x+w/2+int(cos(start)*w),y+h/2-int(sin(start)*h)),p1(x+w/2+int(cos(end)*w),y+h/2-int(sin(end)*h));if(abs(a[6])>=360)gc->DrawEllipse(r);else if(op==26)gc->DrawPie(r,p0,p1);else gc->DrawArc(r,p0,p1);}else if(op==28){TPoint points[]={TPoint(x,y),TPoint(w,h),TPoint(a[5],a[6])};gc->DrawPolygon(points,3);}else if(op==31){CFont* f=font(height);if(f){gc->UseFont(f);gc->DrawText(TPtrC(text.data(),text.size()),TPoint(x,y+f->AscentInPixels()));gc->DiscardFont();}}delete gc;delete device;Bitmap out(bounds.w,bounds.h);if(out.empty()){delete bitmap;return out;}bitmap->LockHeap();for(int yy=0;yy<bounds.h;yy++)memcpy(out.row(yy),reinterpret_cast<const unsigned char*>(bitmap->DataAddress())+yy*CFbsBitmap::ScanLineLength(bounds.w,EColor16MA),bounds.w*4);bitmap->UnlockHeap();delete bitmap;return out;}
    void Draw(const TRect&)const{
#ifdef GUNNY_SOFTWARE
        if(frame_&&!locked_)gc_->BitBlt(TPoint(0,0),frame_);
#else
        // Redraw events acknowledge the WS region only. GL presentation is in paint().
#endif
    }
    struct Sink {void operator()(int kind,int value){gunny_dispatch(2,kind,value,0);}};
    TKeyResponse key(const TKeyEvent& e,TEventCode type){
        if(picker_&&picker_->active()){
            if(type==EEventKey){
                int k=NativeKeyboard::handsetGameplay(e.iScanCode,e.iCode);
                if(picker_->key(k))finishDataPicker();
            }
            return EKeyWasConsumed;
        }
        if(dialogOpen_){if(type==EEventKey){int c=form(15)==ascii("1")?NativeKeyboard::numericEditor(e.iScanCode,e.iCode):NativeKeyboard::handsetEditor(e.iScanCode,e.iCode,e.iModifiers);if(form(14)==ascii("1")&&(e.iCode==EKeyUpArrow||e.iCode==EKeyDownArrow||e.iCode==EKeyLeftArrow||e.iCode==EKeyRightArrow)){if(dialogEditable_)form(2,&dialogValue_);bool vertical=e.iCode==EKeyUpArrow||e.iCode==EKeyDownArrow;int delta=e.iCode==EKeyUpArrow||e.iCode==EKeyLeftArrow?-1:1;form(vertical?10:11,0,delta);dialogValue_=form(2);int limit=atoi(utf8(form(6)).c_str());dialogEditable_=limit>0;dialogMax_=limit>0?minimum(511,limit):511;return EKeyWasConsumed;}if(c==-5||c==-6)finishDialog(true);else if(c==-7)finishDialog(false);else if(c==-8){if(dialogEditable_&&!dialogValue_.empty()){dialogValue_.erase(dialogValue_.size()-1);if(!dialogValue_.empty()&&dialogValue_[dialogValue_.size()-1]>=0xd800&&dialogValue_[dialogValue_.size()-1]<=0xdbff)dialogValue_.erase(dialogValue_.size()-1);}}else if(dialogEditable_&&c>=32&&c<65536&&dialogValue_.size()<unsigned(dialogMax_))dialogValue_+=static_cast<unsigned short>(c);}return EKeyWasConsumed;}if(!ready_||!nested_)return EKeyWasNotConsumed;int kind=type==EEventKeyDown?0:type==EEventKeyUp?1:type==EEventKey?2:-1;if(kind<0)return EKeyWasNotConsumed;bool editing=gunny_dispatch(7,10,0,0)>0;bool numeric=editing&&gunny_dispatch(7,11,0,0)>0;int p=NativeKeyboard::handsetPhysical(e.iScanCode),t=kind==2?(editing?(numeric?NativeKeyboard::numericEditor(e.iScanCode,e.iCode):NativeKeyboard::handsetEditor(e.iScanCode,e.iCode,e.iModifiers)):NativeKeyboard::handsetGameplay(e.iScanCode,e.iCode)):0;if(!editing&&t>='A'&&t<='Z')t+=32;if(!editing&&kind!=1)gunny_dispatch(13,e.iScanCode,e.iCode,p?p:t);Sink sink;return keys_.event(kind,e.iScanCode,p,t,numeric?NativeKeyboard::numericEditor(e.iScanCode,0):NativeKeyboard::handsetEditor(e.iScanCode,0,e.iModifiers),editing,e.iRepeats,sink)?EKeyWasConsumed:EKeyWasNotConsumed;}
    void foreground(bool value){if(foreground_==value)return;foreground_=value;if(!ready_)return;trace(value?"native_focus_gained":"native_focus_lost");if(!value){timer_.stop();vibration(0,0);keys_.clear();gunny_dispatch(12,0,0,0);}else if(nested_&&(!picker_||!picker_->active()))timer_.start(1);}
    void HandlePointerEventL(const TPointerEvent& e){
        if(picker_&&picker_->active()){
            if(e.iType==TPointerEvent::EButton1Up&&picker_->tap(e.iPosition.iX,e.iPosition.iY))finishDataPicker();
            return;
        }
        if(!ready_||!nested_)return;if(dialogOpen_){if(e.iType==TPointerEvent::EButton1Up){unsigned short out[8];int packed=(e.iPosition.iX/(GUNNY_WIDTH/320)<<16)|(e.iPosition.iY/(GUNNY_WIDTH/320)&65535);int n=gunny_form_text(5,packed,0,0,out,8);if(n==1&&out[0]=='0')finishDialog(true);else if(n==1&&out[0]=='1')finishDialog(false);}return;}int kind=e.iType==TPointerEvent::EButton1Down?0:e.iType==TPointerEvent::EButton1Up?1:e.iType==TPointerEvent::EDrag?2:-1;if(kind>=0)gunny_dispatch(3,kind,e.iPosition.iX,e.iPosition.iY);}
};
void runWindowL(){CActiveScheduler* scheduler=new(ELeave)CActiveScheduler;CActiveScheduler::Install(scheduler);GameControl* app=new GameControl;app->ConstructL();CActiveScheduler::Start();delete app;delete scheduler;}

}
extern "C" void gunny_native_exit(int status){if(Gunny::host){if(!status&&Gunny::host->failed)status=1;Gunny::trace("native_process_exit "+Gunny::number(status));std::string result=Gunny::number(status)+"\n";Gunny::writeFile(Gunny::host->profile+"/shutdown.result",result.data(),result.size());}
#ifdef GUNNY_SOFTWARE
// Older FP2 Open C thread teardown touches released TLS; end this process.
RProcess().Kill(status);
#endif
User::Exit(status);}
extern "C" void gunny_host_loop(){if(control)control->loop();}
extern "C" {void* gunny_gc_stack_bottom=0;}
int nativeMain(int argc,char** argv){RDebug::Print(_L("native_main"));savedArgc=argc;savedArgv=argv;gunny_gc_stack_bottom=&argc;RDebug::Print(_L("native_args"));TFileName executable=RProcess().FileName();Text name(executable.Ptr(),executable.Ptr()+executable.Length());std::string drive=utf8(name).substr(0,2),data=drive+(GUNNY_WIDTH==320?"/data/GunnyOfflineE72":"/data/GunnyOffline");assetPath=data+"/game.pak";profilePath=data+"/profile";
    explicitPak=false;
    for(int i=1;i<argc;i++){std::string arg=argv[i];if(arg=="--pak"&&i+1<argc){assetPath=argv[++i];explicitPak=true;}else if(arg=="--profile"&&i+1<argc)profilePath=argv[++i];else if(arg=="--smoke"&&i+1<argc)smokePath=argv[++i];else if(arg=="--online-check"&&i+1<argc)onlinePath=argv[++i];else if(arg=="--check-role"&&i+1<argc)rolePath=argv[++i];else if(arg=="--launcher")setLauncherFlag();else if(arg=="--audit")auditRequested=true;else if(arg=="--pet-audit")petAuditRequested=true;}dataConfigPath=data+"/data-location.txt";
    dataRelative=data.substr(3)+"/game.pak";
    if(!explicitPak){
        if(loadDataLocation(dataConfigPath,configuredAsset))assetPath=configuredAsset;
        else pickerNeeded=true;
    }
    if(makeDirectory(data)){
        startupPath=data+"/startup.log";
        const char* start="Gunny native startup\n";
        writeFile(startupPath,start,strlen(start));
    }
    if(explicitPak&&!exists(assetPath)){
        startupStage("native_pak_missing "+assetPath);
        User::InfoPrint(_L("Gunny: missing game.pak"));
        return KErrNotFound;
    }
    startupStage("native_window_start");
    TRAPD(result,runWindowL());
    startupStage("native_window_end "+number(result));
    if(result!=KErrNone&&result!=KErrCancel)User::InfoPrint(_L("Gunny: see startup.log"));
    return result;
}

GLDEF_C TInt E32Main(){
 CTrapCleanup* cleanup=CTrapCleanup::New();if(!cleanup)return KErrNoMemory;
 HBufC* command=HBufC::New(User::CommandLineLength());
 if(!command){delete cleanup;return KErrNoMemory;}
 TPtr text=command->Des();User::CommandLine(text);TLex lex(text);
 std::vector<std::string> args;args.push_back("Gunny");
 while(!lex.Eos()){TPtrC token=lex.NextToken();if(token.Length())args.push_back(utf8(Text(token.Ptr(),token.Ptr()+token.Length())));}
 delete command;
 std::vector<char*> pointers;for(size_t i=0;i<args.size();i++)pointers.push_back(const_cast<char*>(args[i].c_str()));pointers.push_back(0);TInt result=nativeMain(args.size(),&pointers[0]);delete cleanup;return result;
}
