package local.v200;
public class ConverterTest {
    public static void main(String[] args){
        double[] v=new double[GaugeCatalog.COUNT];
        byte[] data={0,5,100,(byte)158,11,(byte)138,(byte)139,24};
        Decode.apply(0x765,0x2103,data,v);
        assert v[19]==24 && Math.abs(v[47]-13.8)<.001;
        assert GaugeCatalog.find(2,19).unit.equals("A");
        assert GaugeStyles.scale(19).max==150;
        Decode.apply(0x765,0x2103,new byte[7],v);
        assert Double.isNaN(v[19]);
        for(int i=35;i<=37;i++){
            assert GaugeStyles.barDivisions(i,15,0,100)==10;
            NeedleMotion n=new NeedleMotion();
            n.sample(.74,0);n.sample(.88,1);
            assert n.sample(.88,601)==.88;
        }
        System.out.println("DC output amps and 88 degree sweep passed");
    }
}
