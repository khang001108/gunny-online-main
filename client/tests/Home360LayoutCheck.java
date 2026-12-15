/** Host-side geometry regression; does not require the proprietary asset seed. */
public final class Home360LayoutCheck {
    private static int checks;
    private static void check(boolean value, String message) {
        checks++;
        if (!value) throw new AssertionError(message);
    }
    public static void main(String[] args) {
        check(Home360Art.x(0)==40 && Home360Art.x(320)==280,"centered island");
        check(Home360Art.y(0)==0 && Home360Art.y(240)==180,"full-height island");
        check(Home360Art.scaled(640)==480 && Home360Art.scaled(480)==360,"uniform scale");
        int[] ids={2,5,6,7};
        for(int i=0;i<ids.length;i++) {
            int id=ids[i];
            check(Home360Art.building(Home360Art.x(HomeScreen.X[id]),Home360Art.y(HomeScreen.Y[id]))==id,"building centre "+id);
        }
        for(int x=0;x<320;x++) for(int y=0;y<240;y++) {
            int xx=Home360Art.x(x), yy=Home360Art.y(y);
            check(xx>=40&&xx<280&&yy>=0&&yy<180,"viewport bounds");
            check(Math.abs(Home360Art.sourceX(xx)-x)<=2&&Math.abs(Home360Art.sourceY(yy)-y)<=2,"inverse transform");
        }
        for(int y=0;y<180;y++) {
            check(Home360Art.building(39,y)==-1,"left sky");
            check(Home360Art.building(280,y)==-1,"right sky");
        }
        check(Home360Art.TOOL_BOTTOM==177,"toolbar bottom margin");
        check(Home360Art.building(160,180)==-1,"outside viewport");
        System.out.println("Home360LayoutCheck: "+checks+" checks passed");
    }
}
