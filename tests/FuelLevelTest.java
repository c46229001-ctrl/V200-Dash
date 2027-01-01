package local.v200;
public final class FuelLevelTest {
    public static void main(String[] args){
        for(int i=0;i<256;i++){
            double pct=Decode.fuelLevel(new byte[]{(byte)i});
            if(!Double.isFinite(pct)||Math.abs(pct-i/2.55)>1e-9)throw new AssertionError(i);
        }
        if(!Double.isNaN(Decode.fuelLevel(null))||!Double.isNaN(Decode.fuelLevel(new byte[0]))||
           !Double.isNaN(Decode.fuelLevel(new byte[2])))throw new AssertionError("Invalid frame");
        System.out.println("Captured 41 2F 70 -> "+Decode.fuelLevel(new byte[]{0x70})+"%");
    }
}
