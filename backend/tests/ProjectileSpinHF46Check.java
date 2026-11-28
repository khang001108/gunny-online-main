/** Regression: direction, restored ordinary spin, slow group and stable POW scissors. */
public final class ProjectileSpinHF46Check {
    static int checks;
    static void ok(boolean b,String msg){if(!b)throw new AssertionError(msg);checks++;}
    public static void main(String[] args){
        Battle.Ball b=new Battle.Ball();
        int[][] cardinal={{1024,0,0},{0,-1024,4},{-1024,0,8},{0,1024,12}};
        for(int w=0;w<10;w++)for(int p=0;p<2;p++){
            b.weapon=w;b.powered=p!=0;
            if(!Battle.nativeWeapon(w))continue;
            boolean direction=w==9||w==2||w==8&&p==0||p==1&&w==0;
            int step=w==1||w==7||p==1&&(w==3||w==4||w==8)?10:2;
            ok(Battle.directionalProjectile(w,b.powered)==direction,"direction policy");
            ok(Battle.projectileSpinStep(w,b.powered)==step,"spin policy");
            for(int[] v:cardinal){b.vx=v[0];b.vy=v[1];
                for(int age=0;age<=1600;age++){
                    b.age=age;b.x=12345;b.y=45678;b.damage=120;b.radius=15;
                    int f=direction?v[2]:age/step%16;
                    ok(Battle.visualFrame(b)==f,"native frame");
                    int fallback=direction?(w==2?(f+11)%16:f)/2:step==10?f/2:age/8%8;
                    ok(Battle.ballFrame(b)==fallback,"fallback frame");
                    int rows=w==9||w==2&&p==1?5:1;
                    int atlasDir=w==2&&p==0?(f+11)%16:f;
                    int row=w==2&&p==1?0:age/2%rows;
                    ok(Battle.projectileAtlasFrame(b,rows)==atlasDir+row*16,"atlas frame/row");
                    ok(b.age==age&&b.x==12345&&b.y==45678&&b.vx==v[0]&&b.vy==v[1]&&b.damage==120&&b.radius==15,"visual policy cannot mutate physics");
                }
            }
        }
        b.weapon=6;b.powered=false;
        for(int[] v:cardinal){b.vx=v[0];b.vy=v[1];ok(Battle.visualFrame(b)==v[2]/2,"bow unchanged");}
        Battle.Ball fridge=new Battle.Ball();fridge.weapon=4;fridge.powered=true;
        Battle.Ball spear=new Battle.Ball();spear.weapon=8;spear.powered=true;
        for(int age=0;age<=4000;age++){
            fridge.age=spear.age=age;
            ok(Battle.visualFrame(spear)==Battle.visualFrame(fridge),"POW spear exactly matches POW fridge rotation");
            ok(Battle.projectileAtlasFrame(spear,1)==Battle.projectileAtlasFrame(fridge,1),"POW atlas directions stay synchronized");
        }
        System.out.println("PASS ProjectileSpinHF46Check: "+checks+" checks");
    }
}
