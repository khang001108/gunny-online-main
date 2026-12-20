/** Original embedded audio plus explicit per-pet source-SFX assignments for silent movies. */
final class PetFullSounds {
 static final int[] EVENTS={600,601,602,603,604,605,606,607,608,609,610,611,612,613,614,615,616,617,618,619,620,621,622,623,624,624,624,625,625,625,626,626,626,627,628,628,628,629,629,629,630,630,630,632,632,632,631,631,631,633,633,633,635,635,635,634,634,634,636,637,638,639,640,641,642};
 static final int[] SOURCE={502,501,495,500,498,504,506,505,509,499,522,507,494,491,489,488,487,493,552};
 static int source(int event){return event>=624&&event<=642?SOURCE[event-624]:event;}
 static int event(int species,int level){if(species<4&&level<40)return PetPcCatalog.ATTACK_AUDIO[species];return EVENTS[PetFullTimings.MOVIES[species][PetPcCatalog.form(level)]];}
 static int event(int species,int level,int skill){
  int original=event(species,level);if(original>0)return original;
  // Silent source movies use existing game SFX, not invented pet voices.
  if(PetCombat.basic(skill))return PetPcCatalog.ATTACK_AUDIO[0];
  int[] elements=PetFullCombat.elements(skill);
  for(int i=0;i<elements.length;i++)if(PetFullCombat.category(PetFullCombat.kind(PetFullCombat.spec(elements[i])))==4)return WeaponSound.SUPPORT_IMPACT;
  return WeaponSound.PROP_ACTIVATE;
 }
 static int duration(int event){switch(event){case 600:return 653;case 601:return 653;case 602:return 653;case 603:return 653;case 604:return 653;case 605:return 653;case 606:return 653;case 607:return 653;case 608:return 653;case 609:return 653;case 610:return 653;case 611:return 653;case 612:return 653;case 613:return 1880;case 614:return 1906;case 615:return 653;case 616:return 1880;case 617:return 1906;case 618:return 653;case 619:return 653;case 620:return 653;case 621:return 1175;case 622:return 1175;case 623:return 1175;case 624:return 2003;case 625:return 1167;case 626:return 1313;case 627:return 1490;case 628:return 2943;case 629:return 582;case 630:return 679;case 631:return 1114;case 632:return 1074;case 633:return 1124;case 634:return 1002;case 635:return 968;case 636:return 1695;case 637:return 1061;case 638:return 843;case 639:return 2540;case 640:return 1966;case 641:return 2080;case 642:return 366;default:return 200;}}
}
