package local.v200;
public class PressureTest {
    public static void main(String[] args){
        assert Decode.railUnavailable(new byte[]{-2,16,-128,64});
        assert !Decode.railUnavailable(new byte[]{0,0,0,-128});
        assert !Decode.railUnavailable(null)&&!Decode.railUnavailable(new byte[3]);
        int id=GaugeCatalog.FUEL_PRESSURE;
        double[] v=new double[GaugeCatalog.COUNT];
        Decode.apply(0x7e0,0x159,new byte[]{0,40},v);
        assert Math.abs(v[id]-58.0151)<.001;
        Decode.apply(0x7e0,0x159,new byte[]{1,0},v);
        assert Math.abs(v[id]-371.297)<.01;
        for(byte[] invalid:new byte[][]{null,new byte[0],new byte[1],new byte[3]}){
            Decode.apply(0x7e0,0x159,invalid,v);
            assert Double.isNaN(v[id]);
        }
        assert java.util.Arrays.stream(GaugeCatalog.defaults(5)).anyMatch(i->i==id);
        System.out.println("Rail pressure tests passed");
    }
}
