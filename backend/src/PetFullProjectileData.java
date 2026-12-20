/** Exact source ball links and exported frame counts. */
final class PetFullProjectileData {
 static int ball(int skill){switch(skill){
case 160:case 161:case 162:return 16;
case 465:case 466:case 467:return 180;
case 444:case 445:case 446:return 186;
case 514:case 515:case 516:return 187;
case 576:return 200;
case 25:case 26:case 27:return 10005;
case 34:case 35:case 36:return 10006;
case 28:case 29:case 30:return 10007;
case 31:case 32:case 33:return 10008;
case 91:case 92:return 10009;
case 103:case 104:case 105:return 10018;
case 124:case 125:case 126:return 10019;
case 143:case 144:case 145:return 10020;
case 178:case 179:case 180:return 10021;
case 195:case 196:case 197:return 10022;
case 363:case 364:case 365:return 10023;
case 774:case 775:case 776:return 11392;
case 828:case 829:case 830:return 11398;
case 883:case 884:case 885:return 11403;
case 1160:case 1161:case 1162:return 11412;
case 1224:case 1225:case 1226:return 11416;
case 1263:case 1264:case 1265:return 11417;
case 1297:return 11422;
case 1294:case 1295:case 1296:return 11423;
default:return -1;}}
 static final int[] IDS={16,180,186,187,200,10005,10006,10007,10008,10009,10018,10019,10020,10021,10022,10023,11392,11398,11403,11412,11416,11417,11422,11423};
 static final int[] BLAST={461,83,84,39,200,10005,10002,10003,10004,10003,10018,1,10020,10021,10022,10023,1100,1103,11403,11412,11416,11417,-1,11423};
 static final int[] SHOOT={314,354,354,354,323,269,314,314,314,314,323,314,314,314,314,314,314,354,354,223,314,314,273,223};
 static final int[] SOUND={502,552,552,552,522,488,502,502,502,502,522,502,502,502,502,502,502,552,552,493,502,502,494,493};
 static int index(int skill){int id=ball(skill);for(int i=0;i<IDS.length;i++)if(IDS[i]==id)return i;return -1;}
 static int count(int id,boolean impact){switch(id){
case 1:return impact?66:0;
case 16:return impact?0:1;
case 39:return impact?50:0;
case 83:return impact?39:0;
case 84:return impact?39:0;
case 180:return impact?0:1;
case 186:return impact?0:1;
case 187:return impact?0:5;
case 200:return impact?50:1;
case 461:return impact?51:0;
case 1100:return impact?50:0;
case 1103:return impact?17:0;
case 10002:return impact?49:0;
case 10003:return impact?47:0;
case 10004:return impact?20:0;
case 10005:return impact?50:1;
case 10006:return impact?0:1;
case 10007:return impact?0:1;
case 10008:return impact?0:1;
case 10009:return impact?0:1;
case 10018:return impact?38:1;
case 10019:return impact?0:1;
case 10020:return impact?50:1;
case 10021:return impact?66:1;
case 10022:return impact?16:1;
case 10023:return impact?34:1;
case 11392:return impact?0:1;
case 11398:return impact?0:1;
case 11403:return impact?27:1;
case 11412:return impact?23:1;
case 11416:return impact?20:4;
case 11417:return impact?31:1;
case 11422:return impact?0:25;
case 11423:return impact?27:1;
default:return 0;}}
 static int fps(int id,boolean impact){switch(id){
case 1:return impact?25:25;
case 16:return impact?25:25;
case 39:return impact?24:25;
case 83:return impact?25:25;
case 84:return impact?25:25;
case 180:return impact?25:25;
case 186:return impact?25:25;
case 187:return impact?25:25;
case 200:return impact?24:25;
case 461:return impact?24:25;
case 1100:return impact?25:25;
case 1103:return impact?24:25;
case 10002:return impact?24:25;
case 10003:return impact?24:25;
case 10004:return impact?25:25;
case 10005:return impact?24:24;
case 10006:return impact?25:24;
case 10007:return impact?25:24;
case 10008:return impact?25:24;
case 10009:return impact?25:25;
case 10018:return impact?24:24;
case 10019:return impact?25:25;
case 10020:return impact?25:25;
case 10021:return impact?25:25;
case 10022:return impact?24:24;
case 10023:return impact?25:24;
case 11392:return impact?25:25;
case 11398:return impact?25:25;
case 11403:return impact?25:25;
case 11412:return impact?24:12;
case 11416:return impact?24:24;
case 11417:return impact?24:25;
case 11422:return impact?25:25;
case 11423:return impact?25:25;
default:return 25;}}
}
