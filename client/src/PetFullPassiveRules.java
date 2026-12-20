/** Additional source passive events; units use the existing mobile attack/guard model. */
final class PetFullPassiveRules {
 static boolean has(Battle.Unit u,int id){return PetCombat.has(u.pet,id);}
 static void bind(Battle b,int actor){Battle.Unit u=b.units[actor];int attack=has(u,135)?300:has(u,134)?100:0,damage=has(u,188)?200:has(u,187)?100:0;for(int i=0;i<b.unitCount;i++)if(b.ally(actor,i))b.units[i].attackBonus+=attack+damage;}
 static int incoming(Battle b,int source,int target,int damage,boolean crit){Battle.Unit u=b.units[target];PetCombat.Data p=u.pet;
  if(p!=null){if(b.dungeonStage==0&&(has(u,521)||has(u,522)))damage=Math.min(damage,u.maxHp*(has(u,522)?20:30)/100);
   int mino=has(u,568)?25:has(u,567)?20:has(u,566)?15:has(u,619)?20:has(u,618)?15:has(u,617)?10:0;damage=Math.max(0,damage-u.hp*mino/1000);
   int reduction=has(u,271)?20:has(u,270)?10:has(u,1266)?15:0;damage=damage*(100-reduction)/100;
   if(crit){int pct=has(u,1271)?30:has(u,1270)?15:0;damage=reduceCrit(b,source,damage,pct);}
  }
  if(crit)for(int i=0;i<b.unitCount;i++)if(b.ally(target,i)&&(has(b.units[i],201)||has(b.units[i],202))){damage=reduceCrit(b,source,damage,has(b.units[i],202)?30:20);break;}
  return damage;
 }
 static int reduceCrit(Battle b,int source,int damage,int pct){if(pct<=0)return damage;int factor=CombatBalance.critical(10000,b.units[source].luck),base=damage*10000/Math.max(10000,factor);return base+(damage-base)*(100-pct)/100;}
 static void received(Battle b,int source,int target,int amount){Battle.Unit u=b.units[target];PetCombat.Data p=u.pet;if(p==null||amount<=0)return;int mp=has(u,156)||has(u,191)?2:has(u,174)?1:0;if(has(u,116))mp+=amount/3500;
  if(has(u,893)){int gain=Math.min(12-p.full.mpGained,amount*10/Math.max(1,u.maxHp)*3);p.full.mpGained+=gain;mp+=gain;}p.mp=Math.min(100,p.mp+mp);
  if(b.dungeonStage==0&&source!=target&&source>=0&&(has(u,170)||has(u,171))&&b.rand(100)<20)PetSpecialSkills.damage(b,target,source,u.hp*(has(u,171)?5:3)/100);
 }
 static void turn(Battle b,int actor){Battle.Unit u=b.units[actor];PetCombat.Data p=u.pet;if(p==null)return;
  if(has(u,528))p.mp=Math.min(100,p.mp+(u.maxHp-u.hp)*10/Math.max(1,u.maxHp)*2);
  int steal=has(u,209)?2:has(u,208)?1:0;if(steal>0)for(int i=0;i<b.unitCount;i++)if(!b.ally(actor,i)&&b.units[i].hp>0&&b.units[i].pet!=null){int n=Math.min(steal,b.units[i].pet.mp);b.units[i].pet.mp-=n;p.mp=Math.min(100,p.mp+n);}
  if(has(u,138))for(int i=0;i<b.unitCount;i++)if(i!=actor&&b.ally(actor,i)&&b.units[i].pet!=null)b.units[i].pet.mp=Math.min(100,b.units[i].pet.mp+10);
  if((has(u,451)&&u.hp*100<u.maxHp*40)||(has(u,472)&&u.hp*100<u.maxHp*30))u.invisible=Math.max(1,u.invisible);
 }
 static void activated(Battle b,int actor){PetCombat.Data p=b.units[actor].pet;if(p==null)return;for(int i=0;i<b.unitCount;i++)if(!b.ally(actor,i)&&b.units[i].pet!=null){Battle.Unit enemy=b.units[i];int pct=has(enemy,199)?50:has(enemy,198)?30:0;enemy.pet.mp=Math.min(100,enemy.pet.mp+p.mp*pct/100);}}
 static void pass(Battle.Unit u){if(u.pet==null)return;int id=has(u,448)?448:has(u,447)?447:has(u,469)?469:has(u,468)?468:0;if(id>0){PetCombat.Buff f=PetCombat.buff(u,6000+id,3);f.stacks=id==448?30:id==447?20:id==469?20:10;}}
}
