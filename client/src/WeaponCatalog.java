/** Stable weapon IDs: existing saves keep 0..9; new weapons occupy 10..19. */
final class WeaponCatalog {
 static final int COUNT=20,BAG_SLOTS=475,MASK=(1<<COUNT)-1;
 static final int[] SHOP={0,3,5,9,2,4,7,1,10,11,12,13,14};
 static final int[] ACTIVE={0,3,5,9,2,4,7,1,8,10,11,12,13,14,15,16,17,18,19};
 static final String[] NAMES={"Lựu đạn","Pháo","Tủ thuốc","Lu gạch","Tủ lạnh","Phi tiêu","Cung","Giỏ đồ","VIP Thương Cổ","Sấm sét","Búa phá đá","Tên nỏ","AK-48","Túi vũ khí","Túc cầu","Boomerang","Kiếm Thánh","Bazooka","Ná Thần","Búa Minotaure"};
 static final int[] PRICES={0,650,950,450,550,800,1100,700,600,1200,180,220,300,250,280,0,0,0,0,0};
 static boolean valid(int id){return id>=0&&id<COUNT&&id!=6;}
 static boolean sold(int id){return valid(id)&&id!=8&&id<15;}
 static boolean reward(int id){return id==8||id>=15&&id<COUNT;}
 // Original 130 forge slots stay stable; ForgeRules maps the appended slots.
 static int bagValue(int kind,int item){return kind==1&&item>=10?MaleSuitCatalog.BAG_BASE+item-10:kind==7?MaleFaceCatalog.BAG_BASE+item-1:kind==5&&item>=10?MaleEyesCatalog.BAG_BASE+item-10:kind==4&&item>=10?MaleHairCatalog.BAG_BASE+item-10:kind==6&&item>=10?GlassCatalog.BAG_BASE+item-10:kind==3&&item>=10?HatCatalog.BAG_BASE+item-10:kind==2&&item>=10?80+item-10:kind==0&&item>=10?70+item-10:kind*10+item;}
 static int bagKind(int value){return value>=MaleSuitCatalog.BAG_BASE?1:value>=MaleFaceCatalog.BAG_BASE?7:value>=MaleEyesCatalog.BAG_BASE?5:value>=MaleHairCatalog.BAG_BASE?4:value>=GlassCatalog.BAG_BASE?6:value>=HatCatalog.BAG_BASE?3:value>=80?2:value>=70?0:value/10;}
 static int bagItem(int value){return value>=MaleSuitCatalog.BAG_BASE?value-MaleSuitCatalog.BAG_BASE+10:value>=MaleFaceCatalog.BAG_BASE?value-MaleFaceCatalog.BAG_BASE+1:value>=MaleEyesCatalog.BAG_BASE?value-MaleEyesCatalog.BAG_BASE+10:value>=MaleHairCatalog.BAG_BASE?value-MaleHairCatalog.BAG_BASE+10:value>=GlassCatalog.BAG_BASE?value-GlassCatalog.BAG_BASE+10:value>=HatCatalog.BAG_BASE?value-HatCatalog.BAG_BASE+10:value>=80?value-80+10:value>=70?value-70+10:value%10;}
}
