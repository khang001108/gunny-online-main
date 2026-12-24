#ifndef GUNNY_PURE_DATA_PICKER_H
#define GUNNY_PURE_DATA_PICKER_H

#include <w32std.h>
#include <fbs.h>
#include "pure_host.h"

namespace Gunny {

inline bool loadDataLocation(const std::string& config,std::string& path){
    Bytes bytes;
    if(!readFile(config,bytes,1024)&&!readFile(config+".bak",bytes,1024))return false;
    if(bytes.empty())return false;
    std::string candidate(bytes.begin(),bytes.end());
    if(candidate.size()<4||candidate[1]!=':'||candidate[2]!='/'||candidate.find('\0')!=std::string::npos||
       utf16(candidate).size()>KMaxFileName||!exists(candidate))return false;
    path=candidate;
    return true;
}

inline bool saveDataLocation(const std::string& config,const std::string& path){
    std::string temp=config+".tmp",backup=config+".bak";
    if(!writeFile(temp,path.data(),path.size()))return false;
    bool previous=exists(config);
    if(previous){
        removeFile(backup);
        if(!renameFile(config,backup)){removeFile(temp);return false;}
    }
    if(!renameFile(temp,config)){
        if(previous)renameFile(backup,config);
        removeFile(temp);
        return false;
    }
    removeFile(backup);
    return true;
}

class DataPicker {
    struct Entry {
        std::string path;bool folder;
        Entry(const std::string& p,bool f):path(p),folder(f){}
    };
    struct TextRun {
        Text text;int x,y;
        TextRun(const Text& t,int X,int Y):text(t),x(X),y(Y){}
    };
    enum {Scale=GUNNY_WIDTH/320,Width=256,Height=204,RowTop=66,RowHeight=18,Rows=5};
    RWsSession& ws_;
    RWindow window_;
    CWsScreenDevice& screen_;
    CWindowGc& gc_;
    CFont* fallbackFont_;
    CFbsBitmap* surface_;
    Bitmap paper_,canvas_,button_,row_,pathField_,close_,up_,down_,glow_,fontAtlas_;
    std::map<unsigned short,int> glyphs_;
    std::vector<int> advances_;
    std::vector<TextRun> fallbackText_;
    std::vector<Entry> entries_;
    std::string current_,relative_,config_,folder_,status_,chosen_;
    int selected_,first_;
    bool active_,initial_,saved_;

    void add(const std::string& path,bool folder){
        for(size_t i=0;i<entries_.size();i++)if(entries_[i].path==path)return;
        entries_.push_back(Entry(path,folder));
    }
    std::string uiDirectory() const {return config_.substr(0,config_.find_last_of('/'))+"/picker-ui/";}
    void logFolder(int error,size_t folders,size_t files,const std::string& diagnostic){
        std::string message="path="+folder_+" folders="+number(folders)+" pak="+number(files)+" error="+number(error)+" "+diagnostic+"\n";
        std::string log=config_.substr(0,config_.find_last_of('/'))+"/picker.log";
        writeFile(log,message.data(),message.size(),fileSize(log)<32768);
    }
    void list(){
        entries_.clear();selected_=first_=0;
        int error=KErrNone;
        if(folder_.empty()){
            if(!current_.empty()&&exists(current_))add(current_,false);
            std::vector<std::string> drives=mountedDataDrives();
            for(size_t i=0;i<drives.size();i++){
                std::string pak=drives[i]+relative_;
                if(exists(pak))add(pak,false);
            }
            for(size_t i=0;i<drives.size();i++)add(drives[i],true);
        }else{
            std::vector<std::string> folders,files;
            std::string diagnostic;
            error=browseDataFolder(folder_,folders,files,&diagnostic);
            logFolder(error,folders.size(),files.size(),diagnostic);
            for(size_t i=0;i<files.size();i++)add(folder_+files[i],false);
            for(size_t i=0;i<folders.size();i++)add(folder_+folders[i]+"/",true);
        }
        if(!entries_.empty())status_="Chọn thư mục hoặc file PAK";
        else if(error!=KErrNone)status_="Không đọc được thư mục ("+number(error)+")";
        else status_=folder_.empty()?"Không có ổ dữ liệu":"Thư mục không có PAK hoặc thư mục con";
    }
    bool parent(){
        if(folder_.empty())return false;
        std::string previous=folder_;
        size_t at=folder_.rfind('/',folder_.size()-2);
        folder_=at==std::string::npos?"":folder_.substr(0,at+1);
        list();
        for(size_t i=0;i<entries_.size();i++)if(entries_[i].path==previous){
            selected_=i;first_=maximum(0,selected_-Rows+1);break;
        }
        draw();return true;
    }
    bool accept(){
        if(saved_)return close();
        if(entries_.empty()){list();draw();return false;}
        Entry item=entries_[selected_];
        if(item.folder){folder_=item.path;list();draw();return false;}
        Pak pak;std::string error;Bytes screen;
        if(!pak.open(item.path,error)||!pak.bytes("screen.dat",0,screen)||screen.size()!=1||
           screen[0]!=(GUNNY_WIDTH==320?1:2)){
            status_="PAK hỏng hoặc sai phiên bản máy";draw();return false;
        }
        if(!saveDataLocation(config_,item.path)){
            status_="Không thể lưu đường dẫn";draw();return false;
        }
        chosen_=item.path;
        if(initial_)return close();
        saved_=true;status_="Đã lưu. Mở lại game để áp dụng.";
        draw();return false;
    }
    void move(int delta){
        if(entries_.empty()||saved_)return;
        selected_=clamp(selected_+delta,0,int(entries_.size())-1);
        if(selected_<first_)first_=selected_;
        if(selected_>=first_+Rows)first_=selected_-Rows+1;
        draw();
    }
    std::string label(const Entry& entry)const{
        if(folder_.empty()&&entry.folder)return "Ổ "+entry.path;
        return folder_.empty()?entry.path:entry.path.substr(folder_.size());
    }
    Bitmap loadArt(const std::string& name){
        Bytes bytes;
        if(!readFile(uiDirectory()+name+".png",bytes,2*1024*1024)||bytes.empty())return Bitmap();
        return pngDecode(&bytes[0],bytes.size());
    }
    // Repeat the same border/header sizing used by NativeUi.popupFrame.
    Bitmap fitFrame(const Bitmap& source){
        int w=Width*Scale,h=Height*Scale,edge=6*Scale,header=25*Scale;
        if(source.empty()||source.width<=edge*2||source.height<=header+edge)return Bitmap();
        Bitmap result(w,h);if(result.empty())return result;
        for(int y=0;y<h;y++){
            int sy=y<header?y:y>=h-edge?source.height-h+y:header+(y-header)*(source.height-header-edge)/(h-header-edge);
            for(int x=0;x<w;x++){
                int sx=x<edge?x:x>=w-edge?source.width-w+x:edge+(x-edge)*(source.width-edge*2)/(w-edge*2);
                result.row(y)[x]=source.row(sy)[sx];
            }
        }
        return result;
    }
    Bitmap fit(const Bitmap& source,int width,int height,int border){
        if(source.empty())return Bitmap();
        int w=width*Scale,h=height*Scale;
        int edge=minimum(border*Scale,minimum(minimum(source.width,source.height),minimum(w,h))/2-1);
        if(edge<0)return Bitmap();
        Bitmap result(w,h);if(result.empty())return result;
        for(int y=0;y<h;y++){
            int sy=y<edge?y:y>=h-edge?source.height-h+y:edge+(y-edge)*(source.height-2*edge)/(h-2*edge);
            for(int x=0;x<w;x++){
                int sx=x<edge?x:x>=w-edge?source.width-w+x:edge+(x-edge)*(source.width-2*edge)/(w-2*edge);
                result.row(y)[x]=source.row(sy)[sx];
            }
        }
        return result;
    }
    // NativePopup.fittedButton keeps the caps, filling only the central strip.
    Bitmap fitButton(const Bitmap& source,int width){
        int w=width*Scale,cap=8*Scale;
        if(source.empty()||source.width<cap*2||w<cap*2)return Bitmap();
        Bitmap result(w,source.height);if(result.empty())return result;
        for(int y=0;y<result.height;y++)for(int x=0;x<w;x++){
            int sx=x<cap?x:x>=w-cap?source.width-(w-x):source.width/2;
            result.row(y)[x]=source.row(y)[sx];
        }
        return result;
    }
    void loadFont(){
        fontAtlas_=loadArt("army-small-white");
        Bytes data;
        if(fontAtlas_.empty()||!readFile(uiDirectory()+"army-font.dat",data,8192)||data.size()<6||be32(&data[0])!=0x41463234)return;
        size_t count=data[4]*256+data[5];
        if(count<32||data.size()!=6+count*5||fontAtlas_.width<16*13*Scale||fontAtlas_.height<int((count+15)/16)*11*Scale)return;
        for(size_t i=0;i<count;i++){
            size_t at=6+i*5;
            int advance=data[at+2];
            if(advance<1||advance>13){glyphs_.clear();advances_.clear();return;}
            glyphs_[data[at]*256+data[at+1]]=i;
            advances_.push_back(advance);
        }
    }
    void loadUi(){
        paper_.allocate(Width*Scale,Height*Scale);canvas_.allocate(Width*Scale,Height*Scale);
        paper_.fill(0xff302419);
        Bitmap frame=fitFrame(loadArt("settings743-popup"));
        if(!frame.empty())blit(paper_,frame,Rect(0,0,paper_.width,paper_.height),0,0);
        else{
            fillRect(paper_,Rect(0,0,paper_.width,paper_.height),Rect(0,0,paper_.width,paper_.height),0xffd9ad72);
            fillRect(paper_,Rect(0,0,paper_.width,25*Scale),Rect(0,0,paper_.width,paper_.height),0xff624023);
        }
        button_=fitButton(loadArt("popup751-button"),76);
        pathField_=fit(loadArt("auth714-input"),236,21,4);
        row_=fit(loadArt("settingspc-section"),216,17,3);
        close_=loadArt("bag715-close");up_=loadArt("invite-up");down_=loadArt("invite-down");
        glow_=loadArt("hud-select-glow");loadFont();
        surface_=new CFbsBitmap;
        if(!surface_){releaseArt();return;}
        TSize size(Width*Scale,Height*Scale);
        if(surface_->Create(size,EColor16MU)!=KErrNone&&surface_->Create(size,EColor64K)!=KErrNone){releaseArt();return;}
        if(paper_.empty()||canvas_.empty())releaseArt();
    }
    void releaseArt(){
        delete surface_;surface_=0;
        paper_=canvas_=button_=row_=pathField_=close_=up_=down_=glow_=fontAtlas_=Bitmap();
        advances_.clear();glyphs_.clear();fallbackText_.clear();
    }
    Rect clip()const{return Rect(0,0,Width*Scale,Height*Scale);}
    void image(const Bitmap& art,int x,int y){
        if(!art.empty())blit(canvas_,art,clip(),x*Scale,y*Scale);
    }
    void piece(const Bitmap& art,int sx,int sy,int w,int h,int x,int y){
        if(!art.empty())blitRegion(canvas_,art,Rect(sx*Scale,sy*Scale,w*Scale,h*Scale),clip(),x*Scale,y*Scale);
    }
    void box(int x,int y,int w,int h,uint32_t color){
        fillRect(canvas_,Rect(x*Scale,y*Scale,w*Scale,h*Scale),clip(),color);
    }
    void selection(int x,int y,int w,int h){
        if(glow_.empty()){
            box(x,y,w,1,0xffffd34b);box(x,y+h-1,w,1,0xffffd34b);
            box(x,y,1,h,0xffffd34b);box(x+w-1,y,1,h,0xffffd34b);return;
        }
        // Same 6px corners and repeated 16px edges as drawSelectionGlowPhase.
        piece(glow_,0,0,6,6,x,y);piece(glow_,22,0,6,6,x+w-6,y);
        piece(glow_,0,22,6,6,x,y+h-6);piece(glow_,22,22,6,6,x+w-6,y+h-6);
        for(int dx=6;dx<w-6;dx+=16){
            int n=minimum(16,w-6-dx);
            piece(glow_,6,0,n,6,x+dx,y);piece(glow_,6,22,n,6,x+dx,y+h-6);
        }
        for(int dy=6;dy<h-6;dy+=16){
            int n=minimum(16,h-6-dy);
            piece(glow_,0,6,6,n,x,y+dy);piece(glow_,22,6,6,n,x+w-6,y+dy);
        }
    }
    int glyph(unsigned short ch)const{
        std::map<unsigned short,int>::const_iterator it=glyphs_.find(ch);
        return it==glyphs_.end()?31:it->second;
    }
    int width(const Text& value)const{
        if(advances_.empty())return fallbackFont_->TextWidthInPixels(TPtrC(value.data(),value.size()))/Scale;
        int result=0;
        for(size_t i=0;i<value.size();i++)result+=advances_[glyph(value[i])];
        return result;
    }
    void text(const std::string& value,int x,int y,int maxWidth,bool center=false,bool tail=false){
        Text letters=utf16(value);
        if(width(letters)>maxWidth){
            Text dots=ascii("...");
            while(!letters.empty()&&width(letters)+width(dots)>maxWidth){
                if(tail)letters.erase(0,1);else letters.erase(letters.size()-1);
            }
            letters=tail?dots+letters:letters+dots;
        }
        if(center)x-=width(letters)/2;
        if(advances_.empty()){fallbackText_.push_back(TextRun(letters,x,y));return;}
        for(size_t i=0;i<letters.size();i++){
            int index=glyph(letters[i]);
            piece(fontAtlas_,index%16*13,index/16*11,13,11,x,y);
            x+=advances_[index];
        }
    }
    void button(int x,int y,const std::string& label){
        if(button_.empty())box(x,y,76,22,0xffb8721c);else image(button_,x,y);
        text(label,x+38,y+5,66,true);
    }
    void fallbackLine(const std::string& value,int x,int y,int maxWidth){
        Text letters=utf16(value);
        while(!letters.empty()&&fallbackFont_->TextWidthInPixels(TPtrC(letters.data(),letters.size()))>maxWidth*Scale)
            letters.erase(letters.size()-1);
        gc_.SetPenStyle(CGraphicsContext::ESolidPen);gc_.SetPenColor(KRgbWhite);
        gc_.DrawText(TPtrC(letters.data(),letters.size()),TPoint(x*Scale,y*Scale+fallbackFont_->AscentInPixels()));
    }
    void fallbackBox(int x,int y,int w,int h,TRgb color){
        gc_.SetPenStyle(CGraphicsContext::ENullPen);gc_.SetBrushStyle(CGraphicsContext::ESolidBrush);gc_.SetBrushColor(color);
        gc_.DrawRect(TRect(x*Scale,y*Scale,(x+w)*Scale,(y+h)*Scale));
    }
    void drawFallback(bool invalidate){
        if(invalidate)window_.Invalidate();
        window_.BeginRedraw();gc_.Activate(window_);gc_.UseFont(fallbackFont_);
        fallbackBox(0,0,Width,Height,TRgb(121,83,46));
        fallbackBox(0,0,Width,25,TRgb(70,44,26));
        fallbackLine("Đường dẫn dữ liệu",12,7,Width-44);fallbackLine("X",Width-20,7,16);
        fallbackLine(saved_?chosen_:folder_.empty()?"Chọn ổ đĩa":folder_,15,34,226);
        fallbackLine(status_,12,51,Width-24);
        if(!saved_)for(int row=0;row<Rows&&first_+row<int(entries_.size());row++){
            int i=first_+row,y=RowTop+row*RowHeight;
            if(i==selected_)fallbackBox(10,y,216,17,TRgb(164,111,40));
            fallbackLine(label(entries_[i]),15,y+3,206);
        }
        if(saved_){fallbackBox(90,174,76,22,TRgb(164,111,40));fallbackLine("OK",117,179,50);}
        else{
            fallbackBox(36,174,76,22,TRgb(164,111,40));fallbackLine(folder_.empty()?"Hủy":"Quay lại",42,179,68);
            fallbackBox(144,174,76,22,TRgb(164,111,40));fallbackLine(entries_.empty()?"Thử lại":entries_[selected_].folder?"Mở":"Chọn",150,179,68);
        }
        gc_.DiscardFont();gc_.Deactivate();window_.EndRedraw();ws_.Flush();
    }
    void upload(){
        surface_->LockHeap();
        unsigned char* dest=reinterpret_cast<unsigned char*>(surface_->DataAddress());
        int stride=CFbsBitmap::ScanLineLength(canvas_.width,surface_->DisplayMode());
        for(int y=0;y<canvas_.height;y++){
            const uint32_t* source=canvas_.row(y);
            if(surface_->DisplayMode()==EColor16MU)memcpy(dest+y*stride,source,canvas_.width*4);
            else{
                uint16_t* row=reinterpret_cast<uint16_t*>(dest+y*stride);
                for(int x=0;x<canvas_.width;x++){
                    uint32_t p=source[x];row[x]=uint16_t(((p>>8)&0xf800)|((p>>5)&0x07e0)|((p>>3)&0x001f));
                }
            }
        }
        surface_->UnlockHeap();
    }
public:
    DataPicker(RWsSession& ws,CWsScreenDevice& screen,CWindowGc& gc):
        ws_(ws),window_(ws),screen_(screen),gc_(gc),fallbackFont_(0),surface_(0),selected_(0),first_(0),
        active_(false),initial_(false),saved_(false){}
    ~DataPicker(){releaseArt();if(fallbackFont_)screen_.ReleaseFont(fallbackFont_);window_.Close();}
    void constructL(RWindowGroup& group){
        User::LeaveIfError(window_.Construct(group,3));
        window_.SetExtent(TPoint((GUNNY_WIDTH-Width*Scale)/2,(GUNNY_HEIGHT-Height*Scale)/2),TSize(Width*Scale,Height*Scale));
        window_.SetVisible(EFalse);window_.Activate();
        TFontSpec spec(_L("Nokia Sans S60"),11*Scale);
        User::LeaveIfError(screen_.GetNearestFontInPixels(fallbackFont_,spec));
    }
    bool active()const{return active_;}
    const std::string& chosen()const{return chosen_;}
    void begin(bool initial,const std::string& current,const std::string& relative,const std::string& config){
        initial_=initial;current_=current;relative_=relative;config_=config;
        folder_.clear();chosen_.clear();saved_=false;active_=true;
        releaseArt();loadUi();list();
        window_.SetOrdinalPosition(0);window_.SetVisible(ETrue);draw();
    }
    bool close(){
        if(!active_)return false;
        active_=false;window_.SetVisible(EFalse);ws_.Flush();releaseArt();return true;
    }
    bool key(int key){
        if(key==-5||key==-6||key==-4||key==32)return accept();
        if(key==-7||key==-3||key==-8){if(saved_||!parent())return close();return false;}
        if(key==-1)move(-1);else if(key==-2)move(1);
        return false;
    }
    bool tap(int px,int py){
        if(px<0||py<0||px>=Width*Scale||py>=Height*Scale)return false;
        int x=px/Scale,y=py/Scale;
        if(x>=Width-27&&y<26)return close();
        if(y>=174&&y<198){
            if(saved_)return close();
            if(x>=144&&x<220)return accept();
            if(x>=36&&x<112){if(!parent())return close();return false;}
        }
        if(!saved_&&y>=RowTop&&y<RowTop+Rows*RowHeight){
            if(x>=Width-26){
                if(y<RowTop+Rows*RowHeight/2)move(-Rows);else move(Rows);
            }else if(x>=10){
                int index=first_+(y-RowTop)/RowHeight;
                if(index<int(entries_.size())){selected_=index;return accept();}
            }
        }
        return false;
    }
    void draw(bool invalidate=true){
        if(!active_){
            if(!invalidate){window_.BeginRedraw();window_.EndRedraw();ws_.Flush();}
            return;
        }
        if(!surface_||paper_.empty()||canvas_.empty()){drawFallback(invalidate);return;}
        memcpy(canvas_.data(),paper_.data(),paper_.size());fallbackText_.clear();
        text("Đường dẫn dữ liệu",Width/2,8,Width-54,true);
        image(close_,Width-26,5);
        if(pathField_.empty())box(10,29,236,21,0xff866a44);else image(pathField_,10,29);
        text(saved_?chosen_:folder_.empty()?"Chọn ổ đĩa":folder_,15,34,226,false,true);
        text(status_,Width/2,51,Width-20,true);
        if(saved_)button(90,174,"OK");
        else{
            for(int row=0;row<Rows&&first_+row<int(entries_.size());row++){
                int index=first_+row,y=RowTop+row*RowHeight;
                if(row_.empty())box(10,y,216,17,0xff805f3d);else image(row_,10,y);
                if(index==selected_)selection(9,y-1,218,19);
                text(label(entries_[index]),15,y+3,206,false,!entries_[index].folder&&folder_.empty());
            }
            if(first_>0)image(up_,234,RowTop+8);
            if(first_+Rows<int(entries_.size()))image(down_,234,RowTop+Rows*RowHeight-21);
            if(!entries_.empty())text(number(selected_+1)+"/"+number(entries_.size()),Width/2,159,100,true);
            button(36,174,folder_.empty()?"Hủy":"Quay lại");
            button(144,174,entries_.empty()?"Thử lại":entries_[selected_].folder?"Mở":"Chọn");
        }
        upload();
        if(invalidate)window_.Invalidate();
        window_.BeginRedraw();gc_.Activate(window_);
        gc_.BitBlt(TPoint(0,0),surface_);
        if(!fallbackText_.empty()){
            gc_.UseFont(fallbackFont_);gc_.SetPenStyle(CGraphicsContext::ESolidPen);gc_.SetPenColor(KRgbWhite);
            for(size_t i=0;i<fallbackText_.size();i++){
                TextRun& t=fallbackText_[i];
                gc_.DrawText(TPtrC(t.text.data(),t.text.size()),TPoint(t.x*Scale,t.y*Scale+fallbackFont_->AscentInPixels()));
            }
            gc_.DiscardFont();
        }
        gc_.Deactivate();window_.EndRedraw();ws_.Flush();
    }
};

}
#endif
