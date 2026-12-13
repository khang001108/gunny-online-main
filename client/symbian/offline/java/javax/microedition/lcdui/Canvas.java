package javax.microedition.lcdui;
public abstract class Canvas extends Displayable {
    public static final int UP=1,LEFT=2,RIGHT=5,DOWN=6,FIRE=8,GAME_A=9,GAME_B=10,GAME_C=11,GAME_D=12,KEY_NUM0=48,KEY_NUM1=49,KEY_NUM2=50,KEY_NUM3=51,KEY_NUM4=52,KEY_NUM5=53,KEY_NUM6=54,KEY_NUM7=55,KEY_NUM8=56,KEY_NUM9=57,KEY_STAR=42,KEY_POUND=35;
    protected abstract void paint(Graphics g);
    protected void keyPressed(int k){}protected void keyReleased(int k){}protected void keyRepeated(int k){}
    protected void pointerPressed(int x,int y){}protected void pointerReleased(int x,int y){}protected void pointerDragged(int x,int y){}
    protected void showNotify(){}protected void hideNotify(){}
    public void setFullScreenMode(boolean f){}public void repaint(){}public void repaint(int x,int y,int w,int h){}public void serviceRepaints(){}
    public boolean hasPointerEvents(){return true;}public boolean hasPointerMotionEvents(){return true;}public boolean hasRepeatEvents(){return true;}public boolean isDoubleBuffered(){return true;}
    public int getGameAction(int k){return k==-1?UP:k==-2?DOWN:k==-3?LEFT:k==-4?RIGHT:k==-5?FIRE:0;}
    public int getKeyCode(int a){return a==UP?-1:a==DOWN?-2:a==LEFT?-3:a==RIGHT?-4:a==FIRE?-5:0;}
    public String getKeyName(int k){return k<0?"Key "+k:String.valueOf((char)k);}
    public final void nativePaint(Graphics g){paint(g);}public final void nativeKey(int kind,int k){if(kind==0)keyPressed(k);else if(kind==1)keyReleased(k);else keyRepeated(k);}
    public final void nativePointer(int kind,int x,int y){if(kind==0)pointerPressed(x,y);else if(kind==1)pointerReleased(x,y);else pointerDragged(x,y);}
    public final void nativeShow(boolean show){if(show)showNotify();else hideNotify();}
}
