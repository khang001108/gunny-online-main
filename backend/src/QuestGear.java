/** Snapshot of owned equipment, never counts duplicate copies or unowned forge slots. */
final class QuestGear {
 final int[] values=new int[QuestData.COUNT];
 void item(int kind,int rank){
  if(kind==0)values[QuestData.OWNED]++;
  else if(kind==1||kind==2||kind==3||kind==6)values[QuestData.GEAR_OWNED]++;
  else values[QuestData.FASHION_OWNED]++;
  int metric=kind==0?QuestData.WEAPON_RANK:kind==2?QuestData.CLOTH_RANK:kind==3?QuestData.HAT_RANK:kind==6?QuestData.GLASS_RANK:-1;
  if(metric>=0){values[metric]=Math.max(values[metric],rank);if(rank>=5)values[QuestData.GEAR_PLUS5]++;}
 }
 void apply(QuestBook b){b.gauge(QuestData.OWNED,values[QuestData.OWNED]);for(int i=QuestData.GEAR_OWNED;i<QuestData.COUNT;i++)b.gauge(i,values[i]);}
}
