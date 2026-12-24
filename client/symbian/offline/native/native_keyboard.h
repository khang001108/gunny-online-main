#ifndef GUNNY_NATIVE_KEYBOARD_H
#define GUNNY_NATIVE_KEYBOARD_H
// Native TKeyEvent values from e32keys.h. No Qt key enum is used here.
// Like the CS16 CCoeControl route, physical positions control the game;
// unlike an action-only game, our editor must wait for OS-translated iCode.
#ifdef __SYMBIAN32__
#include <e32keys.h>
typedef char gunny_scan_enter_matches[(EStdKeyEnter==3&&EStdKeyDevice3==0xa7)?1:-1];
typedef char gunny_key_enter_matches[(EKeyDevice3==0xf845&&EKeyDevice0==0xf842&&EKeyDevice1==0xf843)?1:-1];
#endif
namespace NativeKeyboard {
enum {AltMask=0x1c,CtrlMask=0xe0,ShiftMask=0x700,FnMask=0x3800,Caps=0x4000};
inline bool printable(unsigned c){return c>=32&&c<0xf800&&c!=127&&!(c>=0x80&&c<0xa0)&&!(c>=0xd800&&c<=0xdfff);}
inline int physical(unsigned s){switch(s){
case 0x10:return -1;case 0x11:return -2;case 0x0e:return -3;case 0x0f:return -4;
case 3:case 0x88:case 0xa7:return -5;case 0xa4:case 0x60:return -6;case 4:case 0xa5:case 0x61:return -7;
case 1:case 0x0d:return -8;case 5:case 32:return ' ';
case 0x79:return ',';case 0x7a:return '.';case 0x7b:return '/';case 0x7c:return '\\';case 0x7d:return ';';case 0x7e:return '\'';case 0x7f:return '#';case 0x80:return '[';case 0x81:return ']';case 0x82:return '-';case 0x83:return '=';
case 0x92:return '0';}
if(s>='A'&&s<='Z')return s+('a'-'A');if(s>='0'&&s<='9')return s;if(s>=0x89&&s<=0x91)return '1'+s-0x89;return 0;}
inline int translated(unsigned c){switch(c){case 0xf809:return -1;case 0xf80a:return -2;case 0xf807:return -3;case 0xf808:return -4;case 13:case 0xf845:return -5;case 0xf842:case 0xf816:return -6;case 27:case 0xf843:case 0xf817:return -7;case 8:case 127:return -8;}return printable(c)?int(c):0;}
inline int fallback(unsigned scan,unsigned mods){int p=physical(scan);if(p<1||mods&(AltMask|CtrlMask|FnMask))return 0;bool shift=(mods&ShiftMask)!=0;
if(p>='a'&&p<='z')return (shift!=((mods&Caps)!=0))?p-32:p;
if(shift){const char* plain="1234567890,./\\;'[]-=";const char* upper="!@#$%^&*()<>?|:\"{}_+";for(int i=0;plain[i];i++)if(p==plain[i])return upper[i];}
return p;}
// Some S60 keyboard layouts emit the number/symbol layer for bare letter
// strokes in a raw Window Server client. Restore the letter only when its
// physical scan is known and no explicit alternate-input modifier is present.
// Preserve translated Unicode, dedicated numeric keys and Fn/NumLock input.
inline int qwertyLetter(int key){
    switch(key){
    case '1':return 'r';case '2':return 't';case '3':return 'y';case '*':return 'u';
    case '4':return 'f';case '5':return 'g';case '6':return 'h';case '#':return 'j';
    case '7':return 'v';case '8':return 'b';case '9':return 'n';case '0':return ' ';
    default:return key;
    }
}
inline int handsetPhysical(unsigned scan){
    if(scan==0x85||scan=='*')return 'u';
    if(scan==0x7f||scan=='#')return 'j';
    int value=physical(scan);
    return qwertyLetter(value);
}
inline int handsetGameplay(unsigned scan,unsigned code){
    int value=handsetPhysical(scan);
    if(value)return value;
    int translatedValue=translated(code);
    if(translatedValue>='A'&&translatedValue<='Z')translatedValue+=32;
    return qwertyLetter(translatedValue);
}
inline int handsetEditor(unsigned scan,unsigned code,unsigned mods){
    int physicalValue=handsetPhysical(scan),value=translated(code);
    if(mods&(AltMask|CtrlMask|FnMask|0x8000u|0x40000u))return value?value:physical(scan);
    if(physicalValue==' '||physicalValue>='a'&&physicalValue<='z'){
        if(value>=0x80&&value<0xf800)return value;
        if(physicalValue==' ')return ' ';
        return ((mods&ShiftMask)!=0)!=((mods&Caps)!=0)?physicalValue-32:physicalValue;
    }
    return value?value:physicalValue;
}
inline int numericEditor(unsigned scan,unsigned code){
    int value=translated(code);
    if(value<0||value>='0'&&value<='9'||value=='+'||value=='-'||value=='.'||value=='*'||value=='#')return value;
    int key=handsetPhysical(scan);
    const char* letters="rtyufghjvbn ",*digits="123*456#7890";
    for(int i=0;letters[i];i++)if(key==letters[i])return digits[i];
    return 0;
}
inline int editorKey(unsigned scan,unsigned code,unsigned mods){
    const int p=physical(scan),t=translated(code);
    const unsigned alternate=AltMask|CtrlMask|FnMask|0x8000u|0x40000u;
    if(p>='a'&&p<='z'&&!(mods&alternate)&&(!t||(t>=32&&t<127&&!(t>='a'&&t<='z')&&!(t>='A'&&t<='Z'))))return fallback(scan,mods);
    return t;
}
}
#endif
