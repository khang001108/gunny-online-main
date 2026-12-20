import javax.microedition.rms.RecordStore;
/** Offline-only reset. Commit intent first; delete before creating any game objects next launch. */
final class OfflineReset {
 static final int CONFIRM=91;
 static final String MARKER="gunny-offline-reset";
 static final String[] STORES={"gunny-profile","gunny-v2","gunny-exp757","gunny-bag","gunny-wardrobe","gunny-economy780","gunny-offline-vip","gunny-gifts786","gunny-practice-quests","gunny-layout753","gunny-loadout-v2","gunny-angels-v1","gunny-gift-box-journal","gunny-forge-supplies2","gunny-forge-journal2","gunny-pet-offline-v1",JewelryLocal.STORE,JewelryLocal.JOURNAL};
 static boolean exists(String name){String[] stores=RecordStore.listRecordStores();if(stores!=null)for(int i=0;i<stores.length;i++)if(name.equals(stores[i]))return true;return false;}
 static void schedule() throws Exception {
  RecordStore rs=RecordStore.openRecordStore(MARKER,true);
  try{if(rs.getNumRecords()==0){byte[] b={1};rs.addRecord(b,0,b.length);}}finally{rs.closeRecordStore();}
 }
 static void applyPending() throws Exception {
  if(!exists(MARKER))return;
  RecordStore rs=RecordStore.openRecordStore(MARKER,false);boolean pending;
  try{pending=rs.getNumRecords()>0;}finally{rs.closeRecordStore();}
  if(pending){for(int i=0;i<STORES.length;i++)if(exists(STORES[i]))RecordStore.deleteRecordStore(STORES[i]);if(exists(PetLocal.JOURNAL))RecordStore.deleteRecordStore(PetLocal.JOURNAL);}
  // Keep the marker until every deletion succeeds, so retry is safe if interrupted.
  RecordStore.deleteRecordStore(MARKER);
 }
}
