#ifndef GUNNY_GAME_KEYS_H
#define GUNNY_GAME_KEYS_H
#include <QtGui/QKeyEvent>

// S60 physical scan codes are not character codes. 0x61, for example,
// is a function key, not a lowercase 'a'. Only use the known letter range.
inline int gunnyPhysicalLetter(quint32 scan) {
    if(scan>='A'&&scan<='Z')return int(scan-'A'+'a');
    if(scan==0x05)return ' '; // EStdKeySpace
    return 0;
}
inline int gunnyAsciiLetter(int k) {
    if(k>='A'&&k<='Z')return k-'A'+'a';
    return k>='a'&&k<='z'?k:0;
}
inline bool gunnyPrintable(int k) {return k>=32&&k<0x10000&&k!=127&&!(k>=0x80&&k<0xa0)&&!(k>=0xd800&&k<=0xdfff);}
inline int gunnyKey(const QKeyEvent* e,bool symbian,bool editing) {
    const int k=e->key();
    // Special keys must not accidentally be interpreted as printable text.
    switch(k){
    case Qt::Key_Up:return -1;case Qt::Key_Down:return -2;
    case Qt::Key_Left:return -3;case Qt::Key_Right:return -4;
    case Qt::Key_Select:case Qt::Key_Return:case Qt::Key_Enter:return -5;
    case Qt::Key_Context1:case Qt::Key_F1:return -6;
    case Qt::Key_Context2:case Qt::Key_Escape:case Qt::Key_F2:return -7;
    case Qt::Key_Backspace:case Qt::Key_Delete:return -8;
    case Qt::Key_Shift:case Qt::Key_Control:case Qt::Key_Alt:case Qt::Key_AltGr:
    case Qt::Key_Meta:case Qt::Key_CapsLock:case Qt::Key_NumLock:return 0;
    }
    const int text=e->text().isEmpty()?0:e->text()[0].unicode();
    if(!editing){
        if(symbian){const int physical=gunnyPhysicalLetter(e->nativeScanCode());if(physical)return physical;}
        const int letter=gunnyAsciiLetter(k);if(letter)return letter;
        const int textLetter=gunnyAsciiLetter(text);if(textLetter)return textLetter;
        if(symbian){const int nativeLetter=gunnyAsciiLetter(int(e->nativeVirtualKey()));if(nativeLetter)return nativeLetter;}
    }
    // Preserve text from the system for login/chat; some Qt/S60 builds
    // return an empty text() even though key() contains a printable ASCII key.
    if(gunnyPrintable(text))return text;
    // Prefer the translated native character to Qt's uppercase key enum.
    if(symbian&&e->nativeVirtualKey()>=32&&e->nativeVirtualKey()<0xf800&&gunnyPrintable(int(e->nativeVirtualKey())))return int(e->nativeVirtualKey());
    if(editing&&k>='A'&&k<='Z')return (e->modifiers()&Qt::ShiftModifier)?k:k-'A'+'a';
    if(k>=32&&k<=126)return k;
    return 0;
}
inline quint32 gunnyKeyIdentity(const QKeyEvent* e) {
    if(e->nativeScanCode())return e->nativeScanCode();
    const int letter=gunnyAsciiLetter(e->key());
    if(letter)return quint32(letter)|0x80000000u;
    if(e->key()&&e->key()!=Qt::Key_unknown)return quint32(e->key())|0x80000000u;
    if(e->nativeVirtualKey())return e->nativeVirtualKey()|0x40000000u;
    const int text=e->text().isEmpty()?0:e->text()[0].unicode();
    const int normalized=gunnyAsciiLetter(text);
    return quint32(normalized?normalized:text)|0x20000000u;
}
#endif
