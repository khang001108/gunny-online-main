#ifndef GUNNY_BATTLE_LAB_H
#define GUNNY_BATTLE_LAB_H
#include "battle_core.h"
#include <QtCore/QSet>
#include <QtCore/QStringList>
#include <QtCore/QMap>
#include <QtCore/QVector>
#include <QtGui/QImage>

class BattleLab {
public:
    struct Region {int page,x,y,w,h,dx,dy;};
    gunny::Terrain terrain;gunny::Actor actors[2];gunny::Ball ball;
    QVector<Region> regions;QVector<int> sections[8];QStringList pages;
    QMap<int,QImage> strips;
    int map,weapon,wind,active,cameraX,cameraY,blastX,blastY,blastAge,craterR,shots,impacts;
    bool powered,flying,dirty;
    BattleLab();
    bool prepare(const QString& root,bool reset,QString& error);
    QSet<QString> assets() const;
    void accept(const QString& name,const QImage& image);
    void fire();
    void tick();
    void camera();
    void nextMap();
    void nextWeapon();
    bool idle() const {return !flying && blastAge<0;}
    const Region& region(int section,int frame) const;
private:
    bool readWeapon(const QString& root,QString& error);
    bool readMap(const QString& root,QString& error);
};
#endif
