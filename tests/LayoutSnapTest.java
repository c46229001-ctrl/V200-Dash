package local.v200;
public final class LayoutSnapTest {
    static void eq(float a,float b){if(Math.abs(a-b)>.001f||!Float.isFinite(a))throw new AssertionError(a+" != "+b);}
    public static void main(String[] args){
        LayoutSnap s=new LayoutSnap();
        s.begin(239,90,1110);s.align(true,0,246);s.grid(true,0,1,1);
        eq(s.result(),246);eq(s.xLine,246);
        s.begin(234,90,1110);s.align(true,-80,148);eq(s.result(),228);eq(s.xLine,148);
        s.begin(246,90,1110);s.align(true,80,330);eq(s.result(),250);eq(s.xLine,330);
        s.begin(156,90,1110);s.grid(false,0,1,1);eq(s.result(),160);eq(s.yLine,160);
        s.begin(168,90,1110);s.grid(true,0,1,1);eq(s.result(),168);
        s.begin(92,90,1110);s.align(true,0,88);eq(s.result(),92);
        s.begin(1.025f,.5f,2);s.resize(true,50,200,250,200);s.resize(false,74,180,254,200);
        eq(s.result(),1);eq(s.xLine,250);eq(s.yLine,254);
        s.begin(.98f,.5f,2);s.resize(false,300,-100,200,100);eq(s.result(),1);eq(s.yLine,200);
        s.begin(1.1f,.5f,2);s.resize(false,300,42,351,200);eq(s.result(),1.1f);
        s.begin(1.02f,.5f,1.03f);s.resize(true,80,100,184,100);eq(s.result(),1.02f);
        System.out.println("Layout snap checks passed");
    }
}
