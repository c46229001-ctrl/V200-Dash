package local.v200;

import java.util.Arrays;

/** Factory positions, ranges and source identities. The same signal can have a
 * different factory tile on different pages (engine hours on Cooling and Fuel). */
final class GaugeCatalog {
    static final int FUEL_LEVEL=68, BRAKE=83, PEDAL=84, FUEL_PRESSURE=85, FUEL_TIME=86, EV_TIME=87, COUNT=88;
    // Custom page IDs already start at 6. Keep the new tab outside that namespace.
    static final int ENGINE=Integer.MAX_VALUE;
    static int pageId(int index){return index==6?ENGINE:index;}
    static boolean builtIn(int page){return page==ENGINE||(page>=0&&page<6);}
    static int initialStyle(int page,int id){
        if(id==FUEL_TIME||id==EV_TIME)return 24;
        if(id==FUEL_PRESSURE)return 17;
        if(page!=ENGINE)return 0;
        switch(id){
            case 67:case 18:case 56:case 20:return 4;
            case 34:return 13;
            case 52:case 77:case 81:case 82:case PEDAL:return 16;
            default:return 17;
        }
    }
    static final String[] PAGES={"Cooling","Tires","Battery","Heater","Drive","Fuel","Engine"};
    static final int BOX=0,GAUGE=1,PILOT=2;
    private static final GaugeCatalog[][] byPage=new GaugeCatalog[PAGES.length][COUNT];
    private static final GaugeCatalog[] first=new GaugeCatalog[COUNT];
    private static final int[][] ids=new int[PAGES.length][COUNT];
    private static final int[] counts=new int[PAGES.length];
    final int id,kind,x,y,size,dec,min,max;
    final String name,unit;
    private GaugeCatalog(int page,int kind,int id,int x,int y,int size,String name,String unit,int dec,int min,int max){
        this.kind=kind;this.id=id;this.x=x;this.y=y;this.size=size;
        this.name=name;this.unit=unit;this.dec=dec;this.min=min;this.max=max;
        byPage[page][id]=this;
        if(first[id]==null)first[id]=this;
        ids[page][counts[page]++]=id;
    }
    static GaugeCatalog find(int page,int id){
        if(id<0||id>=first.length)return null;
        GaugeCatalog original=builtIn(page)?byPage[page==ENGINE?6:page][id]:null;
        return original!=null?original:first[id];
    }
    static int[] defaults(int page){
        if(!builtIn(page))return new int[0];
        if(page==ENGINE)return Arrays.stream(library(page)).filter(id->id!=82).toArray();
        return library(page);
    }
    static int[] library(int page){
        if(page==ENGINE)page=6;
        return Arrays.copyOf(ids[page],counts[page]);
    }
    static String title(int id){return id>=0&&id<titles.length?titles[id]:null;}
    static double displayValue(int id,double raw){
        if(!Double.isFinite(raw))return Double.NaN;
        // Fuel and Drive have separate tile IDs for the same generator power signal.
        if(id==16||id==24)return raw==0?0:-raw;
        return raw;
    }
    private static final String[] titles={
        "Battery charge (%)","Battery health (%)","Battery capacity (Ah)","Battery remaining (Ah)",
        "Minimum cell voltage (V)","Maximum cell voltage (V)","Cell voltage spread (mV)","Pack voltage (V)",
        "Maximum battery temperature (°C)","Minimum battery temperature (°C)",
        "Front shaft power (kW)","Rear shaft power (kW)","Front torque (lb-ft)","Rear torque (lb-ft)",
        "Engine temperature · Heater (°C)","Heater temperature difference (°C)",
        "Generator power · Fuel (kW)","Generator speed (rpm)","Engine load · Fuel (%)","DC-DC 12 V output current (A)",
        "Fuel flow (L/hr)","Engine load + speed · Drive (% / rpm)","Clutch indicator","Heater power (W)",
        "Generator power · Drive (kW)",
        "Front left tire (psi)","Front right tire (psi)","Rear left tire (psi)","Rear right tire (psi)",
        "AC compressor (kW)","Front left tire (°C)","Rear left tire (°C)","Front right tire (°C)","Rear right tire (°C)",
        "Engine hours (h)","Heater inlet (°C)","Heater outlet (°C)","Heater target (°C)",
        "Battery current (A)","Battery power (kW)","Battery max in (kW)","Battery max out (kW)",
        "Stop indicator · Drive","Run indicator · Drive","Stop indicator · Heater","Run indicator · Heater",
        "Battery contactor","12V battery (V)","DC target voltage (V)",
        "Radiator cooling fan 1","Radiator cooling fan 2","Radiator fan switching","Radiator fan duty cycle (%)",
        "Generator oil temperature (°C)","Heater water pump drive (%)","Hottest battery module (°C)",
        "Engine coolant · Cooling (°C)","Coolant pump run command","Coolant pump power supply",
        "Coolant pump duty cycle (%)","Front drive coolant pump (rpm)","Rear drive coolant pump (rpm)",
        "Front motor inverter coolant (°C)","Rear motor inverter coolant (°C)",
        "Cabin blower level (step)","Cabin blower target (step)","Fuel used (L)","Engine speed (rpm)","Fuel level (%)",
        "Intake air temperature (°C)","Intake manifold pressure (kPa)","Mass air flow (g/s)",
        "Throttle plate position (%)","Ignition advance (°)","Injector drive time (ms)",
        "Short-term fuel trim (%)","Long-term fuel trim (%)","Engine ECU voltage (V)",
        "Idle speed target (rpm)","Knock retard (°)","Variable valve timing angle (°)",
        "Purge valve command (%)","Throttle servo duty (%)","PHEV stop lamp ON circuit","Accelerator pedal position (%)","Fuel rail pressure (PSIA)","Estimated fuel time left (h)","Estimated EV time left (h)"
    };
    static { cooling(0);tires(1);battery(2);heater(3);drive(4);fuel(5);engine(6); }
    private static void box(int page,int id,int x,int y,int size,String name,String unit,int dec){
        new GaugeCatalog(page,BOX,id,x,y,size,name,unit,dec,0,0);
    }
    private static void gauge(int page,int id,int x,int y,int size,String name,String unit,int dec,int min,int max){
        new GaugeCatalog(page,GAUGE,id,x,y,size,name,unit,dec,min,max);
    }
    private static void pilot(int page,int id,int x,int y,String name){
        new GaugeCatalog(page,PILOT,id,x,y,0,name,"",0,0,0);
    }
    private static void cooling(int page){
        box(page,49,150,143,168,"Radiator/Cooling Fan 1","",0);
        box(page,50,450,143,168,"Radiator/Cooling Fan 2","",0);
        box(page,51,750,143,168,"Radiator Fan/Switching","",0);
        box(page,52,1050,143,168,"Radiator Fan/Duty Cycle","Command %",1);
        box(page,53,300,326,168,"Generator/Oil Temp","°C",1);
        box(page,55,600,326,168,"Battery Pack/Hottest Module","Temp °C",1);
        box(page,56,900,326,168,"Engine/Coolant Temp","°C",1);
        box(page,57,150,509,168,"Coolant Pump/Run Command","",0);
        box(page,58,450,509,168,"Coolant Pump/Power Supply","",0);
        box(page,59,750,509,168,"Coolant Pump/Duty Cycle","Command %",1);
        box(page,34,1050,509,168,"Engine hours","hours",2);
        box(page,60,150,692,168,"Front Drive/Coolant Pump","Speed rpm",0);
        box(page,61,450,692,168,"Rear Drive/Coolant Pump","Speed rpm",0);
        box(page,62,750,692,168,"Front Motor/Inverter Loop","Coolant °C",1);
        box(page,63,1050,692,168,"Rear Motor/Inverter Loop","Coolant °C",1);
    }
    private static void battery(int page){
        int[] ids={0,1,2,3,7,4,5,6,8,9,38,39,40,41,46,47,19,48};
        String[] labels={"Charge","Health","Capacity","Remaining","Pack","Cell Min","Cell Max","Spread","Max Temp","Min Temp","Current","Power","Max In","Max Out","Contactor","12V Batt","DC-DC","DC Target"};
        String[] units={"%","%","Ah","Ah","V","V","V","mV","°C","°C","A","kW","kW","kW","","V","A","V"};
        int[] decimals={1,1,1,1,1,3,3,0,0,0,0,2,2,2,0,1,0,2};
        for(int j=0;j<ids.length;j++)box(page,ids[j],140+230*(j%5+(j>=15?1:0)),144+183*(j/5),162,labels[j],units[j],decimals[j]);

    }
    private static void tires(int page){
        String[] labels={"Front left","Front right","Rear left","Rear right"};
        int[] ids={30,32,31,33};
        for(int i=0;i<4;i++){
            int x=i%2==0?370:830,y=i<2?233:605;
            box(page,25+i,x,y,302,labels[i],"psi",0);
            box(page,ids[i],i%2==0?111:1089,y,169,"Temp","°C",0);
        }
    }
    private static void heater(int page){
        gauge(page,23,235,195,282,"Heater","W",0,0,5000);
        gauge(page,29,600,195,282,"AC Comp.","kW",3,0,10);
        gauge(page,14,965,195,282,"Engine","°C",0,-40,120);
        pilot(page,44,875,382,"STOP");pilot(page,45,1055,382,"RUN");
        box(page,35,180,535,158,"Inlet","°C",0);
        box(page,36,460,535,158,"Outlet","°C",0);
        box(page,37,740,535,158,"Target","°C",0);
        box(page,15,1020,535,158,"Temp Diff","°C",0);
        box(page,64,235,707,154,"Cabin Blower/Current Level","ECU step",0);
        box(page,65,600,707,154,"Cabin Blower/Target Level","ECU step",0);
        box(page,54,965,707,154,"Heater Water/Pump Drive","Command",0);
    }
    private static void drive(int page){
        gauge(page,10,220,204,294,"Front shaft","kW",1,-30,70);
        gauge(page,24,600,204,294,"Generator","kW",1,-80,80);
        gauge(page,11,980,204,294,"Rear shaft","kW",1,-30,70);
        pilot(page,BRAKE,160,407,"BRAKE");pilot(page,42,380,407,"STOP");pilot(page,43,600,407,"RUN");pilot(page,22,820,407,"CLUTCH");
        gauge(page,12,220,636,294,"Front torque","lb-ft",1,-50,100);
        gauge(page,21,600,636,294,"Load %","RPM",0,0,100);
        gauge(page,13,980,636,294,"Rear torque","lb-ft",1,-50,100);
    }
    private static void engine(int page){
        // Four main dials, two rows of numeric instruments and a row of LED bars.
        gauge(page,67,150,182,260,"Engine","rpm",0,0,8000);
        gauge(page,18,450,182,260,"Engine load","%",1,0,100);
        gauge(page,56,750,182,260,"Coolant","°C",0,-40,120);
        gauge(page,20,1050,182,260,"Fuel flow","L/hr",2,0,40);

        gauge(page,69,100,406,172,"Intake air","°C",0,-40,120);
        gauge(page,70,300,406,172,"Manifold","kPa",1,0,130);
        gauge(page,71,500,406,172,"Air flow","g/s",2,0,150);
        gauge(page,72,700,406,172,"Throttle","%",1,0,100);
        gauge(page,73,900,406,172,"Ignition","°",0,-20,60);
        gauge(page,74,1100,406,172,"Injector","ms",2,0,20);

        gauge(page,75,100,586,172,"Short trim","%",1,-50,50);
        gauge(page,76,300,586,172,"Long trim","%",1,-50,50);
        gauge(page,79,500,586,172,"Knock retard","°",1,0,90);
        gauge(page,80,700,586,172,"Valve timing","°",1,-80,80);
        gauge(page,78,900,586,172,"Idle target","rpm",0,0,2000);
        box(page,34,1100,586,172,"Engine hours","hours",2);

        gauge(page,52,150,737,260,"Fan duty","%",1,0,100);
        gauge(page,81,450,737,260,"Purge","%",1,0,100);
        gauge(page,PEDAL,750,737,260,"Pedal","%",1,0,100);
        gauge(page,77,1050,737,260,"ECU volts","V",2,0,20);
        // Optional meter in the picker, retained for existing custom layouts.
        gauge(page,82,750,737,260,"Servo duty","%",1,0,100);
    }
    private static void fuel(int page){
        gauge(page,16,220,212,285,"Generator","kW",1,-80,80);
        gauge(page,17,600,212,285,"Generator","rpm",0,0,10000);
        gauge(page,18,980,212,285,"Engine load","%",1,0,100);
        box(page,20,128,525,225,"Fuel flow","L/hr",3);
        box(page,66,364,525,225,"Fuel used","L",3);
        gauge(page,FUEL_LEVEL,600,525,225,"Fuel level","%",1,0,100);
        box(page,34,836,525,225,"Engine hours","hours",2);
        box(page,67,1072,525,225,"Engine","rpm",0);
        gauge(page,FUEL_PRESSURE,600,716,148,"Fuel pressure","PSIA",1,0,100);
        gauge(page,FUEL_TIME,836,716,148,"Fuel time left","h",2,0,24);
        gauge(page,EV_TIME,1072,716,148,"EV time left","h",2,0,12);
    }
}
