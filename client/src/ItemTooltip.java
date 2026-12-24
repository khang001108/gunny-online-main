import javax.microedition.lcdui.Image;
import java.util.Vector;

/** Shared item information panel; coloured numbers use a compact bitmap atlas. */
final class ItemTooltip {
    static final int YELLOW=0, RED=1, PINK=2, GREEN=3, BLUE=4, PURPLE=5, ORANGE=6;
    static final String SYMBOLS="0123456789.,%+-/°";
    final PhoneCanvas c;
    Image source,panel,purple,orange,green,numberArt;
    final Image[] strength=new Image[16];
    int width,height;
    int[] lastBox=new int[4];
    String cachedDescription;
    int cachedWidth;
    String[] rows;
    byte[][] rowColors;

    ItemTooltip(PhoneCanvas owner){c=owner;}
    void releaseArt(){
        source=panel=purple=orange=green=numberArt=null;
        for(int i=0;i<strength.length;i++)strength[i]=null;
        cachedDescription=null;rows=null;rowColors=null;
    }
    void prepare(){
        if(source==null){
            source=c.combatRoomArt("item752-tooltip");
            numberArt=c.combatRoomArt("tooltip-colors");
            orange=numberArt!=null?numberArt:c.army.image(ArmyFont.SMALL,ArmyFont.ORANGE);
            green=c.army.image(ArmyFont.SMALL,ArmyFont.GREEN);
        }
    }
    int[] bounds(int[] anchor,int kind){
        if(c.mode==18||c.mode==8&&c.wideLayout!=null){int h=kind==0?150:134;return new int[]{48,((c.wideLayout==null?240:180)-h)/2,224,h};}
        int right=316-(anchor[0]+anchor[2]+4),left=anchor[0]-8;
        boolean after=right>=138;
        int w=Math.min(180,after?right:left),h=kind==0?150:134;
        w=Math.max(128,w);
        int x=after?anchor[0]+anchor[2]+4:anchor[0]-4-w;
        return new int[]{Battle.clamp(x,4,316-w),Battle.clamp(anchor[1],c.mode==18&&c.wideLayout!=null?4:38,(c.mode==18&&c.wideLayout!=null?176:226)-h),w,h};
    }
    void colored(String text,int x,int y,Image font){c.army.draw(text,x,y,ArmyFont.SMALL,font);}
    void paintPanel(int[] b){
        if(panel==null||width!=b[2]||height!=b[3]){
            width=b[2];height=b[3];panel=NativeUi.fit(source,width*c.s,height*c.s,5*c.s);
        }
        c.img(panel,b[0],b[1]);
    }
    static boolean digit(char ch){return ch>='0'&&ch<='9';}
    static boolean has(String s,String key){return s.indexOf(key)>=0;}
    static int numberColor(String before,String after){
        // The immediately following unit takes precedence over the sentence topic.
        String a=after.toLowerCase().trim(),p=before.toLowerCase();
        if(a.startsWith("hp")||a.startsWith("máu"))return GREEN;
        if(a.startsWith("tl")||a.startsWith("thể lực")||a.startsWith("hộ giáp")||a.startsWith("giáp")||a.startsWith("phòng thủ"))return BLUE;
        if(a.startsWith("sát thương")||a.startsWith("công"))return RED;
        if(a.startsWith("chí mạng")||a.startsWith("may mắn"))return PINK;
        if(a.startsWith("lượt")||a.startsWith("giây")||a.startsWith("phút"))return PURPLE;
        if(a.startsWith("exp")||a.startsWith("xu")||a.startsWith("tiền")||a.startsWith("cái")||a.startsWith("đá")||a.startsWith("viên")||a.startsWith("tia")||a.startsWith("lần"))return YELLOW;
        if(has(p,"có:")||has(p,"giá:")||has(p,"đổi")||has(p,"nhận")||has(p,"lv")||has(p,"vip"))return YELLOW;
        if(has(p,"chí mạng")||has(p,"may mắn"))return PINK;
        if(has(p,"thể lực")||has(p,"phòng thủ")||has(p,"giáp")||has(p,"thủ:"))return BLUE;
        if(has(p,"sát thương")||has(p,"công:"))return RED;
        if(has(p,"hồi")||has(p,"hp")||has(p,"máu"))return GREEN;
        if(has(p,"lượt")||has(p,"hiệu lực")||has(p,"thời gian"))return PURPLE;
        return YELLOW;
    }
    static byte[] classify(String text){
        byte[] result=new byte[text.length()];
        for(int i=0;i<result.length;i++)result[i]=-1;
        for(int i=0;i<text.length();){
            char ch=text.charAt(i);
            if(!digit(ch)&&!((ch=='+'||ch=='-')&&i+1<text.length()&&digit(text.charAt(i+1)))){i++;continue;}
            int start=i++;
            while(i<text.length()){
                char n=text.charAt(i);
                if(digit(n)||n=='%'||n=='°'){i++;continue;}
                if((n=='.'||n==','||n=='-'||n=='/')&&i+1<text.length()&&digit(text.charAt(i+1))){i++;continue;}
                break;
            }
            int color=numberColor(text.substring(0,start),text.substring(i));
            for(int j=start;j<i;j++)result[j]=(byte)color;
        }
        return result;
    }
    void numberText(String value,int x,int y,int color){
        if(numberArt==null){c.pcText(value,x,y);return;}
        for(int i=0;i<value.length();i++){
            char ch=value.charAt(i);int col=SYMBOLS.indexOf(ch);
            if(col>=0)c.part(numberArt,col*13,165+color*11,13,11,x,y,false);
            else c.pcText(value.substring(i,i+1),x,y);
            x+=c.army.advance(ch,ArmyFont.SMALL);
        }
    }
    void drawRow(String row,byte[] colors,int x,int y){
        int start=0;
        while(start<row.length()){
            int end=start+1,color=colors[start];
            while(end<row.length()&&colors[end]==color)end++;
            String span=row.substring(start,end);
            if(color<0)c.pcText(span,x,y);else numberText(span,x,y,color);
            x+=c.pcWidth(span);start=end;
        }
    }
    void layout(String description,int w){
        if(description.equals(cachedDescription)&&cachedWidth==w&&rows!=null)return;
        cachedDescription=description;cachedWidth=w;
        Vector lines=new Vector(),styles=new Vector();
        int start=0;
        while(start<description.length()){
            int end=start;
            while(end<description.length()){
                char ch=description.charAt(end++);
                if(ch=='\n'||ch==';'||(ch=='.'&&(end==description.length()||description.charAt(end)==' ')))break;
            }
            String sentence=description.substring(start,end).trim();start=end;
            if(sentence.length()==0)continue;
            byte[] colors=classify(sentence);
            int at=0;
            while(at<sentence.length()){
                while(at<sentence.length()&&sentence.charAt(at)==' ')at++;
                if(at==sentence.length())break;
                int to=at,pixels=0,space=-1;
                while(to<sentence.length()){
                    char ch=sentence.charAt(to);int step=c.army.advance(ch,ArmyFont.SMALL);
                    if(to>at&&pixels+step>w)break;
                    if(ch==' ')space=to;
                    pixels+=step;to++;
                }
                if(to<sentence.length()&&space>at)to=space;
                String row=sentence.substring(at,to);byte[] color=new byte[row.length()];
                System.arraycopy(colors,at,color,0,color.length);lines.addElement(row);styles.addElement(color);at=to;
            }
        }
        rows=new String[lines.size()];rowColors=new byte[lines.size()][];
        for(int i=0;i<rows.length;i++){rows[i]=(String)lines.elementAt(i);rowColors[i]=(byte[])styles.elementAt(i);}
    }
    void goods(String title,String category,String description,int[] anchor){
        prepare();
        int[] b=bounds(anchor,2);b[2]=Math.max(180,b[2]);layout(description,b[2]-16);
        if(rows.length>13){b[2]=216;layout(description,b[2]-16);}
        boolean compactRoom=c.wideLayout!=null&&(c.mode==8||c.net.waiting.classic360());
        int count=Math.min(compactRoom||c.mode==18&&c.wideLayout!=null?10:14,rows.length);b[3]=Math.max(88,51+count*12);
        b[0]=Battle.clamp(anchor[0]+anchor[2]+4+b[2]<=316?anchor[0]+anchor[2]+4:anchor[0]-4-b[2],4,316-b[2]);
        b[1]=Battle.clamp(anchor[1],4,(compactRoom||c.mode==18&&c.wideLayout!=null?176:236)-b[3]);lastBox=b;
        paintPanel(b);int x=b[0]+8,y=b[1]+8;
        colored(c.pcShort(title,width-16),x,y,orange);
        String cat="Loại: "+category;c.pcText(c.pcShort(cat,width-16),x,y+16);
        c.line(x,y+29,b[0]+width-8,y+29,0x777777);
        for(int i=0;i<count;i++){
            if(i==count-1&&rows.length>count){c.pcText(c.pcShort(rows[i]+"...",width-16),x,y+36+i*12);}
            else if(rows[i].equals("Chủ động")||rows[i].equals("Bị động"))colored(rows[i],x,y+36+i*12,c.army.image(ArmyFont.SMALL,rows[i].equals("Chủ động")?ArmyFont.ORANGE:ArmyFont.GREEN));else drawRow(rows[i],rowColors[i],x,y+36+i*12);
        }
    }
    void draw(int kind,int item,int[] anchor){draw(kind,item,anchor,c.inventory.owns(kind,item)?"Đã sở hữu":"Chưa sở hữu");}
    void jewelry(int catalog,int rank,int[] anchor,String footer){
        if(catalog<0||catalog>=JewelryCatalog.COUNT)return;
        prepare();int[] b=bounds(anchor,2);b[2]=Math.max(180,b[2]);b[3]=158;
        int screen=c.wideLayout!=null&&(c.mode==8||c.mode==18)?180:240;
        b[0]=Battle.clamp(anchor[0]+anchor[2]+4+b[2]<=316?anchor[0]+anchor[2]+4:anchor[0]-4-b[2],4,316-b[2]);
        b[1]=Battle.clamp(anchor[1],4,screen-4-b[3]);lastBox=b;paintPanel(b);
        int x=b[0]+8,y=b[1]+8,category=JewelryCatalog.CAT[catalog];
        colored(c.pcShort(JewelryCatalog.NAMES[catalog]+" +"+rank,width-16),x,y,orange);
        c.pcText("Loại hình: "+(category==9?"Nhẫn":category==8?"Vòng tay":"Dây chuyền"),x,y+17);
        c.line(x,y+30,b[0]+width-8,y+30,0x73716c);
        String[] labels={"Công","Thủ","Nhanh","May","HP"};
        for(int i=0;i<5;i++){
            int base=JewelryCatalog.stat(catalog,0,i),bonus=JewelryCatalog.stat(catalog,rank,i)-base;
            String prefix=labels[i]+": ",value=""+base+(i==4?"%":"");int row=y+37+i*14;
            c.pcText(prefix,x,row);numberText(value,x+c.pcWidth(prefix),row,i==0?RED:i==3?PINK:i==4?GREEN:BLUE);
            if(bonus!=0)numberText(" +"+bonus+(i==4?"%":""),x+c.pcWidth(prefix+value)+3,row,GREEN);
        }
        c.pcText("Yêu cầu Lv"+JewelryCatalog.LEVEL[catalog],x,y+111);
        c.pcText(c.pcShort(footer,width-16),x,y+129);
    }
    void stat(String label,int value,int bonus,int x,int y){
        int color=label.equals("Công")?RED:label.equals("Thủ")?BLUE:PINK;
        String prefix=label+": ",base=""+value;
        c.pcText(prefix,x,y);numberText(base,x+c.pcWidth(prefix),y,color);
        if(bonus>0){int px=x+c.pcWidth(prefix+base)+3;c.pcText("(",px,y);numberText("+"+bonus,px+c.pcWidth("("),y,color);c.pcText(")",px+c.pcWidth("(+"+bonus),y);}
    }
    void draw(int kind,int item,int[] anchor,String footer){draw(kind,item,anchor,footer,c.gender,ForgeRules.rank(c.economy.ranks(),c.gender,kind,item));}
    void draw(int kind,int item,int[] anchor,String footer,int sex,int rank){
        prepare();int[] b=bounds(anchor,kind);lastBox=b;paintPanel(b);int x=b[0]+8,y=b[1]+8;
        colored(c.pcShort(c.bag.itemName(kind,item),width-16),x,y,orange);
        c.pcText(c.pcShort("Loại hình: "+(kind==0?"Vũ khí":PhoneCanvas.BAG_TABS[kind]),width-16),x,y+17);
        int stats=y+35;
        if(kind==0){String angle=Battle.weaponMinAngle(item)+"° ~ "+Battle.weaponMaxAngle(item)+"°";c.pcText("Góc: ",x,y+31);numberText(angle,x+c.pcWidth("Góc: "),y+31,YELLOW);stats+=15;}
        c.line(x,stats-5,b[0]+width-9,stats-5,0x73716c);
        stat("Công",ItemRules.attack(sex,kind,item),ForgeRules.statBonus(sex,kind,item,rank,0),x,stats);
        stat("Thủ",ItemRules.defense(sex,kind,item),ForgeRules.statBonus(sex,kind,item,rank,1),x,stats+15);
        stat("May",ItemRules.luck(sex,kind,item),ForgeRules.statBonus(sex,kind,item,rank,2),x,stats+30);
        if(rank>0&&rank<strength.length){if(strength[rank]==null)strength[rank]=c.combatRoomArt("strength780-"+rank);c.img(strength[rank],b[0]+width-58,stats+38);}
        if(footer.equals("Chưa sở hữu"))colored(c.pcShort(footer,width-16),x,stats+64,orange);else c.pcText(c.pcShort(footer,width-16),x,stats+64);
    }
}
