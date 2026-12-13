#include "battle_lab.h"
#include <QtCore/QFile>
#include <QtCore/QDataStream>
#include <QtCore/QDateTime>

static gunny::Bytes mask(const QString& name) {
    QFile file(name);if(!file.open(QIODevice::ReadOnly))throw std::runtime_error("Missing terrain mask");
    QByteArray bytes=file.readAll();return gunny::Bytes(bytes.constData(),bytes.constData()+bytes.size());
}
BattleLab::BattleLab():map(1),weapon(0),wind(0),active(0),cameraX(0),cameraY(0),blastX(0),blastY(0),blastAge(-1),craterR(0),shots(0),impacts(0),powered(false),flying(false),dirty(false) {}
bool BattleLab::readWeapon(const QString& root,QString& error) {
    QFile file(root+QString("/weapon-native-%1.dat").arg(weapon));
    if(!file.open(QIODevice::ReadOnly)){error="Missing native weapon metadata";return false;}
    QDataStream in(&file);quint32 magic;quint16 count;in>>magic>>count;
    if(magic!=0x474e4131 || count<1 || count>64){error="Invalid weapon metadata";return false;}
    pages.clear();regions.clear();
    for(int i=0;i<count;++i){quint16 length;in>>length;if(length<1||length>100){error="Invalid texture name";return false;}
        QByteArray name(length,0);if(in.readRawData(name.data(),length)!=length){error="Truncated texture name";return false;}
        QString value=QString::fromLatin1(name);if(value.contains('/')||value.contains('\\')){error="Invalid texture path";return false;}pages.append(value);}
    for(int s=0;s<8;++s){in>>count;if(count<1||count>256){error="Invalid frame count";return false;}sections[s].clear();for(int i=0;i<count;++i){quint16 index;in>>index;sections[s].append(index);}}
    in>>count;if(count<1||count>1024){error="Invalid region count";return false;}
    for(int i=0;i<count;++i){quint16 page,x,y,w,h;qint16 dx,dy;in>>page>>x>>y>>w>>h>>dx>>dy;
        if(page>=pages.size()||x+w>1024||y+h>1024){error="Invalid weapon region";return false;}
        Region r;r.page=page;r.x=x;r.y=y;r.w=w;r.h=h;r.dx=dx;r.dy=dy;regions.append(r);}
    for(int s=0;s<8;++s)for(int i=0;i<sections[s].size();++i)if(sections[s][i]>=regions.size()){error="Invalid weapon frame index";return false;}
    if(in.status()!=QDataStream::Ok){error="Truncated weapon pack";return false;}return true;
}
bool BattleLab::readMap(const QString& root,QString& error) {
    try {terrain.load(mask(root+QString("/collision%1.dat").arg(map)),mask(root+QString("/hard%1.dat").arg(map)),map);}
    catch(const std::exception& e){error=e.what();return false;}
    QFile file(root+QString("/spawn%1.dat").arg(map));if(!file.open(QIODevice::ReadOnly)){error="Missing spawn table";return false;}
    QDataStream in(&file);quint32 magic;quint16 count;in>>magic>>count;
    if(magic!=0x47535031||count<1||count>512){error="Invalid spawn table";return false;}
    QVector<int> left,right;
    for(int i=0;i<count;++i){quint32 packed;in>>packed;int x=packed&1023,y=(packed>>10)&511;
        if(x<12||x>=588||y<40||y>=318||packed>>20){error="Invalid spawn coordinates";return false;}
        if(x<240)left.append(packed);else if(x>360)right.append(packed);}
    if(in.status()!=QDataStream::Ok||left.isEmpty()||right.isEmpty()){error="No practice spawn points";return false;}
    gunny::Random random(static_cast<uint32_t>(QDateTime::currentMSecsSinceEpoch()));
    int picks[2]={left[random.next(left.size())],right[random.next(right.size())]};
    for(int i=0;i<2;++i){actors[i]=gunny::Actor();actors[i].x=picks[i]&1023;actors[i].y=(picks[i]>>10)&511;actors[i].face=i?-1:1;actors[i].weapon=weapon;}
    strips.clear();flying=false;blastAge=-1;shots=impacts=0;dirty=false;active=0;camera();return true;
}
bool BattleLab::prepare(const QString& root,bool reset,QString& error) {
    if(!readWeapon(root,error))return false;
    for(int i=0;i<2;++i){actors[i].weapon=weapon;actors[i].angle=gunny::clamp(actors[i].angle,gunny::minAngle(weapon),gunny::maxAngle(weapon));}
    return (!reset&&!strips.isEmpty())||readMap(root,error);
}
QSet<QString> BattleLab::assets() const {
    QSet<QString> result;result.insert(QString("bg%1").arg(map));
    for(int i=0;i<10;++i)result.insert(QString("land%1-%2").arg(map).arg(i));
    result.insert("hero-idle-0");result.insert("hero-idle-1");
    // Only sections used by the lab are resident; source art for all sections is retained.
    for(int section=powered?1:0;section<8;section+=2)if(section!=4&&section!=5)
        for(int i=0;i<sections[section].size();++i)result.insert(pages[regions[sections[section][i]].page]);
    return result;
}
void BattleLab::accept(const QString& name,const QImage& image) {
    const QString prefix=QString("land%1-").arg(map);
    if(name.startsWith(prefix)){bool ok=false;int tile=name.mid(prefix.size()).toInt(&ok);if(ok&&tile>=0&&tile<10&&!strips.contains(tile))strips.insert(tile,image.convertToFormat(QImage::Format_ARGB32));}
}
const BattleLab::Region& BattleLab::region(int section,int frame) const {const QVector<int>& list=sections[section];return regions[list[frame%list.size()]];}
void BattleLab::fire() {if(!idle())return;gunny::Actor& u=actors[active];ball=gunny::launch(u,u.angle,u.power,powered);flying=true;blastAge=-1;++shots;}
void BattleLab::tick() {
    if(blastAge>=0){if(++blastAge>=25)blastAge=-1;}
    for(int sub=0;sub<5&&flying;++sub) {
        gunny::advance(ball,wind);int x=ball.x/256,y=ball.y/256;bool hit=terrain.solid(x,y);
        for(int i=0;i<2;++i)if(i!=active||ball.age>24){int dx=x-actors[i].x,dy=y-actors[i].y+12;if(dx*dx+dy*dy<70)hit=true;}
        if(hit){flying=false;blastX=x;blastY=y;blastAge=0;++impacts;craterR=gunny::craterRadius(ball);terrain.crater(x,y,craterR);
            for(QMap<int,QImage>::iterator it=strips.begin();it!=strips.end();++it)
                terrain.craterPixels(reinterpret_cast<uint32_t*>(it.value().bits()),120,660,it.key()*120,x,y,craterR);
            dirty=true;
        }else if(x<-25||x>625||y>365||ball.age>1600)flying=false;
    }
    camera();
}
void BattleLab::camera() {int x=flying?ball.x/256:blastAge>=0?blastX:actors[active].x,y=flying?ball.y/256:blastAge>=0?blastY:actors[active].y;
    cameraX=gunny::clamp(x-160,0,280);cameraY=gunny::clamp(y-135,0,90);}
void BattleLab::nextMap() {map=map==0?1:map==1?40:0;}
void BattleLab::nextWeapon() {do{weapon=(weapon+1)%20;}while(!gunny::validWeapon(weapon));}
