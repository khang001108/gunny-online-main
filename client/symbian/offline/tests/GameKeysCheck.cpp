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
    printf("PASS GameKeysCheck: %d physical-letter, Fn, text-entry and special-key cases\n",checks);
}
