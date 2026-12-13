#ifndef GUNNY_GAME_KEYS_H
#define GUNNY_GAME_KEYS_H
#include <QtGui/QKeyEvent>

// Symbian's FEP can report the numeric legend (R -> 1) even without Fn.
// Controls use positional scan codes; editors keep the translated text.
inline int gunnyKey(const QKeyEvent* e,bool symbian,bool editing) {
    if(symbian&&!editing){
        const quint32 scan=e->nativeScanCode();
        if(scan>='A'&&scan<='Z')return int(scan-'A'+'a');
        if(scan==0x05)return ' ';
    }
    switch(e->key()){
    case Qt::Key_Up:return -1;case Qt::Key_Down:return -2;
    case Qt::Key_Left:return -3;case Qt::Key_Right:return -4;
    case Qt::Key_Select:case Qt::Key_Return:case Qt::Key_Enter:return -5;
    case Qt::Key_Context1:case Qt::Key_F1:return -6;
    case Qt::Key_Context2:case Qt::Key_Escape:case Qt::Key_F2:return -7;
    case Qt::Key_Backspace:return -8;
    }
    if(!editing&&e->key()>=Qt::Key_A&&e->key()<=Qt::Key_Z)
        return e->key()-Qt::Key_A+'a';
    return e->text().isEmpty()?0:e->text()[0].unicode();
}
#endif
