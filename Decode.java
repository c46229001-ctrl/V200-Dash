package local.v200;

/**
 * Read data only. These route and scale definitions adapt the owner's 2018 Outlander
 * dashboard including OBDb contributors' Mitsubishi-Outlander-PHEV definitions,
 * https://github.com/OBDb/Mitsubishi-Outlander-PHEV, CC BY-SA 4.0
 * https://creativecommons.org/licenses/by-sa/4.0/ . Adapted definitions under the same terms.
 * Indices follow the saved dashboard. Payload begins after service and PID echoes.
 */
public final class Decode {
    private Decode() {}
    public static final int[][] routes = {
        {0x761, 0x2101}, // 0 Charge
        {0x761, 0x2101}, // 1 Health
        {0x761, 0x2101}, // 2 Capacity
        {0x761, 0x2101}, // 3 Remaining
        {0x761, 0x2101}, // 4 Cell Min
        {0x761, 0x2101}, // 5 Cell Max
        {0x761, 0x2101}, // 6 Spread
        {0x761, 0x2101}, // 7 Pack
        {0x761, 0x2101}, // 8 Max Temp
        {0x761, 0x2101}, // 9 Min Temp
        {0x755, 0x2102}, // 10 Front shaft
        {0x753, 0x2102}, // 11 Rear shaft
        {0x755, 0x2102}, // 12 Front torque
        {0x753, 0x2102}, // 13 Rear torque
        {0x7E0, 0x2102}, // 14 Engine
        {0x6CC, 0x2110}, // 15 Temp Diff
        {0x73C, 0x2102}, // 16 Generator
        {0x73C, 0x2102}, // 17 Generator
        {0x7E0, 0x0104}, // 18 Engine load
        {0x765, 0x2103}, // 19 DC-DC
        null, // 20 Fuel Flow
        {0x7E0, 0x0104}, // 21 Engine load
        {0x7E2, 0x2126}, // 22 Clutch
        {0x6CC, 0x2110}, // 23 Heater
        {0x73C, 0x2102}, // 24 Generator
        {0x600, 0x2123}, // 25 front left
        {0x600, 0x2126}, // 26 front right
        {0x600, 0x2124}, // 27 rear left
        {0x600, 0x2125}, // 28 rear right
        {0x724, 0x2110}, // 29 AC Comp.
        {0x600, 0x2123}, // 30 Temp. F/L
        {0x600, 0x2124}, // 31 Temp. R/L
        {0x600, 0x2126}, // 32 Temp. F/R
        {0x600, 0x2125}, // 33 Temp. R/R
        null, // 34 Engine Hr.
        {0x6CC, 0x2110}, // 35 Inlet
        {0x6CC, 0x2110}, // 36 Outlet
        {0x6CC, 0x2111}, // 37 Target
        {0x761, 0x2101}, // 38 Current
        {0x761, 0x2101}, // 39 Power
        {0x761, 0x2101}, // 40 Max In
        {0x761, 0x2101}, // 41 Max Out
        null, // 42 Engine Stop from shared RPM
        null, // 43 Engine Run from shared RPM
        null, // 44 Engine Stop from shared RPM
        null, // 45 Engine Run from shared RPM
        {0x7E2, 0x2101}, // 46 Contactor
        {0x765, 0x2103}, // 47 12V Batt
        {0x765, 0x2103}, // 48 DC Target
        {0x7E2, 0x2102}, // 49 Rad Fan 1
        {0x7E2, 0x2102}, // 50 Rad Fan 2
        {0x7E2, 0x2112}, // 51 Fan Switch
        {0x7E0, 0x210E}, // 52 Radiator
        {0x73C, 0x2102}, // 53 Gen Oil
        {0x688, 0x2125}, // 54 Water Pump
        {0x761, 0x2101}, // 55 Batt Peak
        {0x7E0, 0x2102}, // 56 Eng Coolant
        {0x7E2, 0x2102}, // 57 Water Pump
        {0x7E2, 0x2112}, // 58 Pump Power
        {0x7E2, 0x2126}, // 59 Water Pump
        {0x755, 0x2101}, // 60 Front Drive
        {0x753, 0x2101}, // 61 Rear Drive
        {0x755, 0x2101}, // 62 Front Drive
        {0x753, 0x2101}, // 63 Rear Drive
        {0x688, 0x2122}, // 64 Fan Now
        {0x688, 0x2122}, // 65 Fan Target
        null, // 66 Fuel used
        null, // 67 Engine RPM
        null, // 68 Tank level
        {0x7E0, 0x2102}, // 69 Intake air
        {0x7E0, 0x2103}, // 70 Manifold pressure
        {0x7E0, 0x0110}, // 71 Mass air flow
        {0x7E0, 0x0111}, // 72 Throttle position
        {0x7E0, 0x2105}, // 73 Ignition advance
        {0x7E0, 0x2105}, // 74 Injector drive time
        {0x7E0, 0x2107}, // 75 Short term fuel trim
        {0x7E0, 0x2107}, // 76 Long term fuel trim
        {0x7E0, 0x2101}, // 77 ECU voltage
        {0x7E0, 0x2101}, // 78 Target idle RPM
        {0x7E0, 0x2108}, // 79 Knock retard
        {0x7E0, 0x210A}, // 80 VVT phase
        {0x7E0, 0x210F}, // 81 Purge valve
        {0x7E0, 0x2112}, // 82 Throttle servo
        {0x7E2, 0x2112}, // 83 PHEV_D7440000 MUT 2202 Stop lamp ON circuit, C bit 1
        {0x7E0, 0x015A}, // 84 Relative accelerator pedal position
        {0x7E0, 0x0159}, // 85 Fuel rail absolute pressure
        null, // 86 Fuel time left, calculated locally
        null, // 87 EV time left, calculated locally
    };

    // In the 0140 bitmap the high bit of byte four represents PID 59.
    static boolean railUnavailable(byte[] mask){
        return mask!=null&&mask.length==4&&(mask[3]&0x80)==0;
    }

    // Mode 01 PID 2F. The transport strips the service and PID echoes.
    static double fuelLevel(byte[] payload){
        return payload!=null&&payload.length==1?(payload[0]&255)*100.0/255:Double.NaN;
    }
    private static double u(byte[] d, int off) {
        return d != null && d.length > off ? d[off] & 255 : Double.NaN;
    }
    private static double word(byte[] d, int off) {
        return 256 * u(d,off) + u(d,off+1);
    }
    private static double flag(byte[] d, int off, int bit) {
        return d != null && d.length > off ? (d[off] >> bit) & 1 : Double.NaN;
    }
    private static double limited(double val, double max) {
        return val <= max ? val : Double.NaN;
    }
    private static double rpm(byte[] d) {
        return limited(word(d,2),40000) - 20000;
    }
    private static double torque(byte[] d) {
        return word(d,0) / 10 - 1000;
    }
    // Drive and Heater use the same engine sample, even if the generator is spinning.
    static void engineLights(double rpm,double[] values){
        boolean valid=Double.isFinite(rpm)&&rpm>=0;
        values[42]=values[44]=valid?(rpm==0?1:0):Double.NaN;
        values[43]=values[45]=valid?(rpm>0?1:0):Double.NaN;
    }
    public static void apply(int header,int pid,byte[] data,double[] values) {
        for (int i=0; i<routes.length && i<values.length; ++i) {
            int[] route=routes[i];
            if (route!=null && header==route[0] && pid==route[1]) {
                values[i]=read(i,data);
            }
        }
    }
    private static double read(int i,byte[] d) {
        switch (i) {
            case 0: return u(d,0)/2 - 5;
            case 1: return word(d,27)/10/38*100; // Capacity relative to 38 Ah
            case 2: return word(d,27)/10;
            case 3: return word(d,29)/10;
            case 4: return word(d,5)/1000;
            case 5: return word(d,2)/1000;
            case 6: return word(d,33);
            case 7: return word(d,8)/10;
            case 8: case 55: return u(d,10)-70;
            case 9: return u(d,12)-70;
            case 10: case 11: case 16: case 24: return torque(d)*rpm(d)/9549.296586;
            case 12: case 13: return torque(d)*0.737562149277;
            case 14: case 56: return u(d,1)-40;
            case 15: return u(d,3)-u(d,2);
            case 17: return rpm(d);
            case 18: case 21: return u(d,0)*100/255;
            case 19: return u(d,7); // OBC 2103, MUT byte 9, 12 V output amps
            case 22: return limited(u(d,12),254)*0.005;
            case 23: return u(d,0)*40;
            case 25: case 26: case 27: case 28: return u(d,8)/5;
            case 29: return u(d,4)*0.04;
            case 30: case 31: case 32: case 33: return u(d,9)-50;
            case 35: return u(d,2)-40;
            case 36: return u(d,3)-40;
            case 37: return u(d,1);
            // Retain the saved dashboard's current sign convention.
            case 38: return word(d,14)-400;
            case 39: return (word(d,14)-400)*word(d,8)/10000;
            case 40: return u(d,31)/4;
            case 41: return u(d,32)/4;
            case 46: return 1+flag(d,1,5)+2*flag(d,1,6); // 1 open, 4 closed, 2/3 mixed
            case 47: return u(d,5)*0.1;
            case 48: return word(d,1)*0.01;
            case 49: case 51: return flag(d,0,1);
            case 50: return flag(d,0,0);
            case 52: return u(d,0)*100/255;
            case 53: return u(d,15)-40;
            case 54: return limited(u(d,2),100);
            case 57: return flag(d,1,7);
            case 58: return flag(d,0,7);
            case 59: return u(d,9)*100/255;
            case 60: case 61: return u(d,7)*50;
            case 62: case 63: return u(d,4)-40;
            case 64: return limited(u(d,0),31);
            case 65: return limited(u(d,1),31);
            case 69: return u(d,0)-40;
            case 70: return word(d,0)/512;
            case 71: return word(d,0)/100;
            case 72: return u(d,0)*100/255;
            case 73: return u(d,0)-20;
            case 74: return limited(u(d,1),254)/4;
            case 75: return (u(d,1)-128)*20/51;
            case 76: return (u(d,2)-128)*20/51;
            case 77: return u(d,0)*18/255;
            case 78: return u(d,4)*2000/255;
            case 79: return u(d,1)*90/255;
            case 80: return u(d,2)/1.6-80;
            case 81: return u(d,0)*100/255;
            case 83: return flag(d,2,1);
            case 84: return u(d,0)*100/255;
            case 85: return d!=null&&d.length==2?word(d,0)*10/6.894757293168:Double.NaN;
            case 82: return u(d,2)*100/255;
            default: return Double.NaN;
        }
    }
}
