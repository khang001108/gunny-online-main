/** PvP card rewards. Kind 1: solo, kind 0: private match, kind 2: team. */
final class PvpCardRules {
 static final int COINS=0,STONE1=1,STONE2=4,STONE3=5,EXP_CARD=8,VIP1=9;
 static int type(int kind,int roll){if(kind!=2)return COINS;return roll<50?COINS:roll<75?STONE1:roll<85?STONE2:roll<90?STONE3:roll<98?EXP_CARD:VIP1;}
 static int min(int kind,int type){return type==COINS?(kind==0?200:100):type==EXP_CARD?100:1;}
 static int max(int kind,int type){return type==COINS?(kind==0?800:500):type==STONE1?5:type==STONE2||type==STONE3?3:type==EXP_CARD?200:1;}
 static int amount(int kind,int type,int roll){return type==EXP_CARD?(roll%2==0?100:200):min(kind,type)+roll%(max(kind,type)-min(kind,type)+1);}
 static boolean valid(int kind,int type,int amount){return kind>=0&&kind<=2&&(type==COINS||kind==2&&(type==STONE1||type==STONE2||type==STONE3||type==EXP_CARD||type==VIP1))&&amount>=min(kind,type)&&amount<=max(kind,type)&&(type!=EXP_CARD||amount==100||amount==200);}
}
