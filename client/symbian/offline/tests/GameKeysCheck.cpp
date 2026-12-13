#include "game_keys.h"
#include <stdio.h>
#include <stdlib.h>
static int checks;
static void check(bool ok){if(!ok){fprintf(stderr,"Key check failed %d\n",checks);exit(1);}++checks;}
int main(){
    const char* text="qwe1234567890*+#@!?.,;:()[]=";
    for(int i=0;i<26;i++){
        QKeyEvent* e=QKeyEvent::createExtendedKeyEvent(QEvent::KeyPress,text[i],Qt::NoModifier,'A'+i,text[i],0,QString(QChar(text[i])));
        check(gunnyKey(e,true,false)=='a'+i);
        check(gunnyKey(e,true,true)==text[i]);delete e;
    }
    for(int fn=0;fn<2;fn++){
        QKeyEvent* e=QKeyEvent::createExtendedKeyEvent(QEvent::KeyPress,Qt::Key_1,fn?Qt::AltModifier:Qt::NoModifier,'R','1',fn,QString("1"));
        check(gunnyKey(e,true,false)=='r');check(gunnyKey(e,true,true)=='1');delete e;
    }
    QKeyEvent soft(QEvent::KeyPress,Qt::Key_F2,Qt::NoModifier);
    check(gunnyKey(&soft,true,false)==-7);
    QKeyEvent* f2=QKeyEvent::createExtendedKeyEvent(QEvent::KeyPress,Qt::Key_F2,Qt::NoModifier,0x61,0,0);
    check(gunnyKey(f2,true,false)==-7);delete f2;
    QKeyEvent pc(QEvent::KeyPress,Qt::Key_P,Qt::ShiftModifier,"P");
    check(gunnyKey(&pc,false,false)=='p');check(gunnyKey(&pc,false,true)=='P');
    QKeyEvent arrow(QEvent::KeyRelease,Qt::Key_Up,Qt::NoModifier);
    check(gunnyKey(&arrow,true,false)==-1);
    // Qt/S60 can send lowercase key(), an empty text(), or no scan.
    for(int i=0;i<26;i++){
        QKeyEvent lower(QEvent::KeyPress,'a'+i,Qt::NoModifier);
        check(gunnyKey(&lower,true,false)=='a'+i);
        check(gunnyKey(&lower,true,true)=='a'+i);
        QKeyEvent upper(QEvent::KeyRelease,'A'+i,Qt::ShiftModifier);
        check(gunnyKeyIdentity(&lower)==gunnyKeyIdentity(&upper));
        check(gunnyPhysicalLetter('A'+i)=='a'+i);
    }
    QKeyEvent number(QEvent::KeyPress,Qt::Key_4,Qt::NoModifier);
    check(gunnyKey(&number,true,false)=='4');check(gunnyKey(&number,true,true)=='4');
    QKeyEvent del(QEvent::KeyPress,Qt::Key_Delete,Qt::NoModifier);
    check(gunnyKey(&del,true,false)==-8);check(gunnyKey(&del,true,true)==-8);
    QKeyEvent shift(QEvent::KeyPress,Qt::Key_Shift,Qt::ShiftModifier);
    check(gunnyKey(&shift,true,false)==0);
    QKeyEvent* fallback=QKeyEvent::createExtendedKeyEvent(QEvent::KeyPress,Qt::Key_unknown,Qt::NoModifier,0,'P',0,QString());
    check(gunnyKey(fallback,true,false)=='p');check(gunnyKey(fallback,true,true)=='P');delete fallback;
    QKeyEvent* release=QKeyEvent::createExtendedKeyEvent(QEvent::KeyRelease,Qt::Key_R,Qt::NoModifier,'R',0,0,QString());
    QKeyEvent* press=QKeyEvent::createExtendedKeyEvent(QEvent::KeyPress,Qt::Key_1,Qt::AltModifier,'R','1',0,QString("1"));
    check(gunnyKeyIdentity(press)==gunnyKeyIdentity(release));delete release;delete press;
    check(gunnyPhysicalLetter(0x05)==' ');check(gunnyPhysicalLetter(0x61)==0);check(gunnyPhysicalLetter(0)==0);
    QKeyEvent emptyUpper(QEvent::KeyPress,Qt::Key_P,Qt::NoModifier);
    check(gunnyKey(&emptyUpper,true,true)=='p');
    QKeyEvent emptyShift(QEvent::KeyPress,Qt::Key_P,Qt::ShiftModifier);
    check(gunnyKey(&emptyShift,true,true)=='P');
    QKeyEvent* nativeText=QKeyEvent::createExtendedKeyEvent(QEvent::KeyPress,Qt::Key_P,Qt::NoModifier,'P','p',0,QString());
    check(gunnyKey(nativeText,true,true)=='p');delete nativeText;
    QKeyEvent symbol(QEvent::KeyPress,'@',Qt::NoModifier,"@");
    check(gunnyKey(&symbol,true,false)=='@');check(gunnyKey(&symbol,true,true)=='@');
    printf("PASS GameKeysCheck: %d physical-letter, Fn, fallback, text-entry and special-key cases\n",checks);
}
