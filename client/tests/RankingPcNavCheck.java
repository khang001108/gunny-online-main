public class RankingPcNavCheck {
 public static void main(String[] args) {
  Ranking793 r=new Ranking793(null);int checks=0;
  for(int count=0;count<=128;count++)for(int i=0;i<Math.max(1,count);i++){
   for(int delta=-1;delta<=1;delta+=2){r.count=count;r.selected=i;r.page(delta);int p=Math.max(0,Math.min(Math.max(0,(count-1)/6),i/6+delta));int expected=p==i/6?i:Math.min(count-1,p*6+i%6);if(r.selected!=expected)throw new AssertionError(count+":"+i+":"+delta);checks++;}
   if(count>0){for(int row=0;row<6;row++){int target=i/6*6+row;if(target==i)continue;r.count=count;r.selected=i;r.pointer(180,52+26*row+10);if(r.selected!=(target<count?target:i))throw new AssertionError("row hit");checks++;}}
  }
  r.opened=true;r.pointer(290,15);if(r.opened)throw new AssertionError("close");checks++;
  System.out.println("PASS "+checks+" navigation checks");
 }
}
