/** Native head Property1 chooses full B or hat A hair; the uncovered red headband preserves full hair. */
final class HairArt {
 static final boolean[][] TRIM={{true,true,true,true,true,false,true,false,true,true,false,true,false,true,false,true,true,false,true,true,true,true,true,false,true,true,false,true,true,true,true,true,true,true,true,false,true},{true,true,true,true,true,true,true,false,false,false,false,false,true,false,true,false,false,false,true,true,true,true,false,false,true,true,false,false,true,false,true,true,false,false,false,true,false}};
 static boolean trimmed(int sex,int mask,int hat){return (mask&8)!=0&&sex>=0&&sex<2&&hat>=0&&hat<TRIM[sex].length&&TRIM[sex][hat];}
}
