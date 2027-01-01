package local.v200;

import java.util.Arrays;

public final class EngineTest {
    static final double[] values=new double[Decode.routes.length];
    static void read(int pid,int... bytes){
        Arrays.fill(values,Double.NaN);
        byte[] data=new byte[bytes.length];
        for(int i=0;i<bytes.length;i++)data[i]=(byte)bytes[i];
        Decode.apply(0x7e0,pid,data,values);
    }
    static void check(int id,double expected){
        if(!(Math.abs(values[id]-expected)<1e-6))
            throw new AssertionError(id+" expected "+expected+" got "+values[id]);
    }
    static void absent(int id){
        if(!Double.isNaN(values[id]))throw new AssertionError("Unexpected reading "+id);
    }
    public static void main(String[] args){
        read(0x2102,60,130);check(69,20);check(56,90);check(14,90);
        read(0x2103,0xca,0,0x24,0,0);check(70,101);
        read(0x0110,0x04,0xd2);check(71,12.34);
        read(0x0111,204);check(72,80);
        read(0x2105,17,11);check(73,-3);check(74,2.75);
        read(0x2107,0,128,137,0,0);check(75,0);check(76,180.0/51);
        read(0x2107,0,77,179);check(75,-20);check(76,20);
        read(0x2101,204,0,0,0,102);check(77,14.4);check(78,800);
        read(0x2108,0,51);check(79,18);
        read(0x210a,0,0,112);check(80,-10);
        read(0x210f,153);check(81,60);
        for(int i=0;i<256;i++){Arrays.fill(values,Double.NaN); Decode.apply(0x7e2,0x2112,new byte[]{0,0,(byte)i},values);check(83,(i>>1)&1);}
        Arrays.fill(values,Double.NaN); Decode.apply(0x7e2,0x2112,new byte[2],values);absent(83);
        read(0x2112,0,0,51);check(82,20);absent(83);absent(58);
        read(0x2105,30,255);check(73,10);absent(74);
        read(0x2107,0,128);check(75,0);absent(76);
        read(0x0110,1);absent(71);
        read(0x2101,170);check(77,12);absent(78);
        for(double rpm:new double[]{0,0.25,800,4200,0,-1,Double.NaN}){
            Decode.engineLights(rpm,values);
            Decode.apply(0x73c,0x2102,new byte[]{0,0,80,1},values);
            for(int id=42;id<=45;id++){
                if(Decode.routes[id]!=null)throw new AssertionError("Extra request "+id);
                if(!(rpm>=0))absent(id);
                else check(id,((id%2==1)==(rpm>0))?1:0);
            }
        }
        read(0x0111,29);
        Decode.apply(0x7e0,0x015a,new byte[]{(byte)128},values);
        check(84,128*100.0/255);check(72,29*100.0/255);
        Decode.apply(0x7e0,0x2105,new byte[]{40,20},values);check(84,128*100.0/255);check(73,20);
        assert Arrays.stream(GaugeCatalog.defaults(GaugeCatalog.ENGINE)).anyMatch(i->i==84);
        assert Arrays.stream(GaugeCatalog.defaults(GaugeCatalog.ENGINE)).noneMatch(i->i==82);
        System.out.println("Engine telemetry and Drive / Heater lights passed");
    }
}
