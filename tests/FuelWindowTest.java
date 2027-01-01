package local.v200;
public final class FuelWindowTest {
    static void near(double x,double y){if(!(Math.abs(x-y)<1e-6))throw new AssertionError(x+" != "+y);}
    public static void main(String[] args){
        FuelWindow w=new FuelWindow();
        for(int i=0;i<=900;i++)w.sample(i*1000,4.0);
        near(w.estimate(900000,50).hours,4.75);
        assert FuelWindow.clock(4.75).equals("04:45");
        assert FuelWindow.clock(Double.NaN).equals("--:--");
        assert !Double.isFinite(w.estimate(900000,Double.NaN).hours);
        for(int i=901;i<=1350;i++)w.sample(i*1000,0.0);
        near(w.estimate(1350000,50).hours,19.0*900/(4*450.5));
        near(w.estimate(1350500,50).hours,19.0*899.5/(4*450));
        for(int i=1351;i<=1801;i++)w.sample(i*1000,0.0);
        assert w.estimate(1801000,50).detail.equals("NO FUEL USE");
        near(w.estimate(1801000,0).hours,0);
        w.disconnect();assert !Double.isFinite(w.estimate(1801001,50).hours);
        w.sample(3000000,2.0);
        assert !Double.isFinite(w.estimate(3000000,50).hours);
        w.sample(3005000,2.0);w.sample(3020000,2.0);
        for(int i=1;i<=5;i++)w.sample(3020000+5000*i,2.0);
        near(w.estimate(3045000,100).hours,19);
        assert !Double.isFinite(w.estimate(3056000,100).hours);
        for(int minutes:new int[]{15,45,90}){
            FuelWindow history=new FuelWindow(minutes);
            for(int i=0;i<=5400;i++)history.sample(i*1000L,2+i/900.0);
            near(history.estimate(5400000,50).hours,19/(8-minutes/30.0));
        }
        near(FuelWindow.litres(74.9),28.462);
        near(FuelWindow.litres(100),38);
        assert Double.isNaN(FuelWindow.litres(Double.NaN));
        FuelWindow ev=new FuelWindow(15);
        for(int i=0;i<=30;i++)ev.sampleBattery(i*1000L,0,-10);
        near(FuelWindow.usableAh(30.2,14.4),4.4);
        near(FuelWindow.usableAh(38,14.4),4.4);
        near(FuelWindow.usableAh(30.2,9.9),0);
        assert Double.isNaN(FuelWindow.usableAh(30.2,Double.NaN));
        near(ev.battery(30000,0,30.2,14.4).hours,.44);
        near(ev.battery(30000,0,38,10).hours,0);
        near(ev.battery(30000,0,30,9).hours,0);
        assert !Double.isFinite(ev.battery(30000,1200,30,16).hours);
        ev.sampleBattery(31000,1200,-80);
        for(int i=32;i<=62;i++)ev.sampleBattery(i*1000L,0,4);
        near(ev.battery(62000,0,30,16).hours,2);
        assert !Double.isFinite(ev.battery(73000,0,30,16).hours);
        for(int i=80;i<=120;i++)ev.sampleBattery(i*1000L,0,10);
        assert ev.battery(120000,0,30,16).detail.equals("NO NET DRAW");
        System.out.println("Litres, 10 Ah EV reserve, engine exclusion, regen and stale current passed");
        System.out.println("38 L, EV, partial interval, 15-minute expiry, stale and disconnected data passed");
    }
}
