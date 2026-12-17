import java.io.IOException;
import javax.microedition.lcdui.Image;

/** Same original portrait composition, prepared during Loading on every runtime. */
final class PowPortraitCache {
    final PhoneCanvas c;
    final Image[] images = new Image[6];
    final long[] keys = new long[6];
    int loads;
    PowPortraitCache(PhoneCanvas canvas) { c = canvas; }

    private long appearance(int actor) {
        int sex, skin, mask; int[] parts = null;
        if (c.onlineBattle()) {
            sex=c.net.sex[actor];skin=c.net.skin[actor];mask=c.net.visualMask(actor);parts=c.net.look[actor];
        } else if (actor==0) {
            sex=c.gender;skin=c.skin;mask=c.visualMask();parts=c.look;
        } else if (c.localBotIds[actor]>=0) {
            int bot=c.localBotIds[actor];sex=c.botSex(bot);skin=c.botSkin(bot);
            mask=BotRoster.mask(bot);parts=BotRoster.look(bot);
        } else {
            sex=c.actorSex[actor];skin=c.actorSkin[actor];mask=0;
        }
        long key=sex;key=key*31+(c.onlineBattle()?c.net.custom[actor]?1:0:actor==0&&c.customLook?1:0);key=key*31+skin;key=key*31+mask;
        if(parts!=null)for(int i=0;i<parts.length;i++)key=key*31+parts[i];
        return key;
    }
    Image get(int actor) throws IOException {
        if(actor<0||actor>=images.length)return c.createPowPortrait(actor);
        long key=appearance(actor);
        if(images[actor]!=null&&keys[actor]==key)return images[actor];
        Image image=c.createPowPortrait(actor);loads++;
        images[actor]=image;keys[actor]=key;return image;
    }
    void prepare() {
        // At most 192 KiB on E72, 768 KiB on E6. Keep room for source images
        // and two temporary composition buffers on limited Java ME heaps.
        long reserve=(c.s==1?512L:1536L)*1024;
        for(int i=0;i<c.game.unitCount&&i<images.length;i++)if(c.game.units[i].npc==0) {
            if(Runtime.getRuntime().freeMemory()<reserve+80L*100*c.s*c.s*12)break;
            try{get(i);}catch(IOException missing){}catch(OutOfMemoryError low){break;}
        }
        if(!c.lite&&c.fxRadial==null)try{c.fxRadial=c.combatEffect("pow-radial");}catch(OutOfMemoryError low){}
    }
    void release() { for(int i=0;i<images.length;i++)images[i]=null; }
}
