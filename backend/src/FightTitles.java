import java.io.*;
import java.util.concurrent.atomic.AtomicInteger;
/** Online titles are emitted only by the authoritative server. */
final class FightTitles extends CombatTracker {
    static final int MAGIC=0x46544331,HISTORY=16;
    private static final AtomicInteger NEXT_STREAM=new AtomicInteger();
    final int[] serials=new int[HISTORY],ticks=new int[HISTORY],actors=new int[HISTORY],titles=new int[HISTORY];
    int stream,serial,count;
    FightTitles(Battle battle){super(battle);reset();}
    public void reset(){super.reset();stream=NEXT_STREAM.incrementAndGet();serial=count=0;}
    protected void onTitle(int actor,int title,int turn){super.onTitle(actor,title,turn);int slot=serial%HISTORY;serials[slot]=++serial;ticks[slot]=clock;actors[slot]=actor;titles[slot]=title;if(count<HISTORY)count++;}
    static void write(DataOutputStream out,FightTitles source)throws IOException {
        out.writeInt(MAGIC);out.writeInt(source==null?0:source.stream);out.writeInt(source==null?0:source.clock);
        out.writeInt(source==null?0:source.serial);out.writeByte(source==null?0:source.count);
        if(source!=null)for(int id=source.serial-source.count+1;id<=source.serial;id++){
            int slot=(id-1)%HISTORY;out.writeInt(source.serials[slot]);out.writeInt(source.ticks[slot]);
            out.writeByte(source.actors[slot]);out.writeByte(source.titles[slot]);
        }
    }
}
