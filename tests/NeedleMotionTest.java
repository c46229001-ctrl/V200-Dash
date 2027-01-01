package local.v200;
public class NeedleMotionTest {
    public static void main(String[] args){
        NeedleMotion n=new NeedleMotion();
        assert n.sample(-1,0)==0&&!n.moving();
        assert n.sample(2,10)==0&&n.moving();
        double last=0;
        for(int i=1;i<=600;i++){
            double p=n.sample(1,10+i);
            assert p>=last&&p<=1;
            if(i==300)assert p==.5;
            last=p;
        }
        assert last==1&&!n.moving();
        assert n.sample(0,700)==1;
        assert n.sample(0,1000)==.5;
        assert n.sample(.9,1000)==.5;
        assert n.sample(.9,1600)==.9&&!n.moving();
        assert Double.isNaN(n.sample(Double.NaN,1710))&&!n.moving();
        assert n.sample(.2,1720)==.2;
        n.reset();
        assert n.sample(.8,1730)==.8;
        assert n.sample(0,1740)==.8&&n.sample(0,5000)==0;
        n.reset();
        assert NeedleMotion.SWEEP_MS==600;
        assert n.sample(0,0)==0;
        assert n.sample(1,10)==0;
        assert n.sample(1,310)==.5;
        assert n.sample(0,310)==.5;
        assert n.sample(0,610)==.25;
        assert n.sample(0,910)==0&&!n.moving();
        System.out.println("Needle sweep, reversal, gap and reset passed");
    }
}
