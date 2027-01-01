package local.v200;
import java.util.Arrays;
public final class LoadTest {
 public static void main(String[] args){
   double[] readings=new double[68];
   for(int raw=0;raw<256;raw++){
     Arrays.fill(readings,Double.NaN);
     Decode.apply(0x7e0,0x0104,new byte[]{(byte)raw},readings);
     if(Math.abs(readings[21]-raw/255.0*100)>1e-8||readings[21]!=readings[18])throw new AssertionError(raw);
   }
   Decode.apply(0x7e0,0x0104,new byte[0],readings);
   if(!Double.isNaN(readings[21]))throw new AssertionError("missing data");
   System.out.println("All 256 engine load inputs and missing payload passed.");
 }
}
