import javax.microedition.lcdui.*;
import nativegunny.Host;
/** Native input adapter uses the existing game popup, fields and command handlers. */
final class NativeForms {
    private static NativePopup popup;
    private static Displayable owner;
    private static int selected;
    private static String[] choices;
    private static Item item(Displayable d){
        if(owner!=d){owner=d;selected=0;}
        if(d instanceof TextBox)return ((TextBox)d).field;
        if(d instanceof Form){Form f=(Form)d;int n=0;for(int i=0;i<f.size();i++)if(f.get(i) instanceof TextField||f.get(i) instanceof ChoiceGroup){if(n++==selected)return f.get(i);}}
        return null;
    }
    private static String shown(TextField f,String value){if((f.getConstraints()&TextField.PASSWORD)==0)return value;StringBuffer out=new StringBuffer();for(int i=0;i<value.length();i++)out.append('*');return out.toString();}
    private static int command(Displayable d,boolean cancel){if(d==null)return 0;for(int i=0;i<d.commands.size();i++){int type=((Command)d.commands.elementAt(i)).getCommandType();boolean back=type==Command.CANCEL||type==Command.BACK||type==Command.EXIT;if(back==cancel)return i;}return 0;}
    static String text(GunnyMIDlet app,Graphics screen,int part,int index,String value){
        Displayable d=Display.getDisplay(app).getCurrent();Item current=item(d);
        if(part==0)return d==null?"":d.title;
        if(part==1&&d instanceof Alert)return ((Alert)d).value;
        if(part==2&&current instanceof TextField){TextField f=(TextField)current;if(value!=null)f.setString(value);return f.getString();}
        if(part==3&&d!=null&&index<d.commands.size())return ((Command)d.commands.elementAt(index)).getLabel();
        if(part==6)return current instanceof TextField?Integer.toString(((TextField)current).getMaxSize()):"0";
        if(part==8)return d!=null&&!(d instanceof Canvas)?"1":"0";
        if(part==12||part==13)return Integer.toString(command(d,part==12));
        if(part==14)return d instanceof Form?"1":"0";
        if(part==15&&current instanceof TextField){int type=((TextField)current).getConstraints()&65535;return type==TextField.NUMERIC||type==TextField.PHONENUMBER||type==TextField.DECIMAL?"1":"0";}
        if(part==10&&d instanceof Form){Form f=(Form)d;int count=0;for(int i=0;i<f.size();i++)if(f.get(i) instanceof TextField||f.get(i) instanceof ChoiceGroup)count++;if(count>0)selected=(selected+index+count)%count;return "";}
        if(part==11&&current instanceof ChoiceGroup){ChoiceGroup c=(ChoiceGroup)current;if(c.size()>0)c.setSelectedIndex((c.getSelectedIndex()+index+c.size())%c.size(),true);return "";}
        if(part==5&&popup!=null&&choices!=null)return Integer.toString(popup.choiceAt(choices,index>>>16,index&65535));
        if(part==4&&app!=null&&app.game!=null&&d!=null){
            PhoneCanvas canvas=app.game;if(popup==null)popup=new NativePopup(canvas);
            choices=new String[d.commands.size()];for(int i=0;i<choices.length;i++)choices[i]=((Command)d.commands.elementAt(i)).getLabel();if(choices.length==0)choices=new String[]{"Đóng"};
            String message=d instanceof Alert?((Alert)d).value:current instanceof TextField?shown((TextField)current,value==null?"":value)+"_":"";
            if(d instanceof Form){Form f=(Form)d;StringBuffer body=new StringBuffer();for(int i=0;i<f.size();i++){Item field=f.get(i);if(field instanceof TextField){TextField t=(TextField)field;body.append(field==current?"> ":"  ").append(field.label).append(": ").append(shown(t,field==current&&value!=null?value:t.getString())).append(field==current?"_":"").append('\n');}else if(field instanceof ChoiceGroup){ChoiceGroup c=(ChoiceGroup)field;body.append(field==current?"> ":"  ").append(field.label).append(": ").append(c.size()>0?(String)c.items.elementAt(c.getSelectedIndex()):"").append('\n');}}
                body.append("↑↓: Chọn mục  ←→: Đổi lựa chọn");message=body.toString();}
            Graphics previous=canvas.g;canvas.g=screen;try{popup.render(d.title,message,choices,command(d,false));Host.flush();}finally{canvas.g=previous;}return "";
        }
        return "";
    }
    static void check(){Displayable previous=Display.current;try{Form form=new Form("Native form");ChoiceGroup choice=new ChoiceGroup("Network",Choice.EXCLUSIVE);choice.append("A",null);choice.append("B",null);TextField field=new TextField("Address","ab",3,TextField.PASSWORD);form.append(choice);form.append(field);form.addCommand(new Command("OK",Command.OK,0));form.addCommand(new Command("Back",Command.BACK,1));Display.current=form;
        if(!text(null,null,6,0,null).equals("0"))throw new IllegalStateException("Native choice field");text(null,null,11,1,null);text(null,null,10,1,null);if(choice.getSelectedIndex()!=1||!text(null,null,6,0,null).equals("3"))throw new IllegalStateException("Native form navigation");text(null,null,2,0,"abc");if(!field.getString().equals("abc")||!shown(field,"abc").equals("***")||!text(null,null,12,0,null).equals("1"))throw new IllegalStateException("Native form input/cancel");
    }finally{Display.current=previous;owner=null;selected=0;}}
}
