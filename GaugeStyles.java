package local.v200;

/** Stable preference IDs. A style needs a matching signal, including on restore. */
final class GaugeStyles {
    // Display bounds only. Values, units and precision still come from the dashboard.
    static final class Scale {
        final int min,max;
        final String label,unit;
        Scale(int min,int max,String label,String unit){
            this.min=min;this.max=max;this.label=label;this.unit=unit;
        }
    }
    private static final Scale[] scales=new Scale[GaugeCatalog.COUNT];
    private static void range(int min,int max,int... ids){
        for(int id:ids)scales[id]=new Scale(min,max,null,null);
    }
    static {
        range(0,100,0,1,6);
        range(0,50,2,3);
        range(0,5,4,5);
        range(0,150,19);
        range(0,400,7);
        range(-40,120,8,9);
        range(-40,40,15);
        range(-40,120,35,36,37);
        scales[54]=new Scale(0,100,"Pump drive","%");
        scales[64]=new Scale(0,40,"Blower level","step");
        scales[65]=new Scale(0,40,"Blower target","step");
        range(0,40,20);
        range(0,100,66);
        scales[67]=new Scale(0,8000,"Engine speed","rpm");
        scales[34]=new Scale(0,10000,"Engine hours","h");
        range(-400,400,38);
        range(-160,160,39);
        range(0,80,40,41);
        range(0,20,47,48);
        range(0,60,25,26,27,28);
        scales[30]=new Scale(-40,120,"FL temp","°C");
        scales[31]=new Scale(-40,120,"RL temp","°C");
        scales[32]=new Scale(-40,120,"FR temp","°C");
        scales[33]=new Scale(-40,120,"RR temp","°C");
        scales[52]=new Scale(0,100,"Fan duty","%");
        scales[53]=new Scale(-40,160,"Gen oil","°C");
        scales[55]=new Scale(-40,120,"Pack hottest","°C");
        scales[56]=new Scale(-40,120,"Eng coolant","°C");
        scales[59]=new Scale(0,100,"Pump duty","%");
        scales[60]=new Scale(0,10000,"Front pump","rpm");
        scales[61]=new Scale(0,10000,"Rear pump","rpm");
        scales[62]=new Scale(-40,120,"Front loop","°C");
        scales[63]=new Scale(-40,120,"Rear loop","°C");
    }
    static Scale scale(int id){return id>=0&&id<scales.length?scales[id]:null;}
    static int dialDivisions(int id,double span){
        if((id==16||id==24)&&span==80)return 8;
        return span==5?5:span==60||span==150?6:span==160||span==320||span==800?8:10;
    }
    static int barDivisions(int id,int style,double min,double max){
        // Inlet, outlet and target use ten-degree labels on the linear LED scales.
        double count=(max-min)/10;
        if((id==16||id==24)&&count==8)return 8;
        if(id>=35&&id<=37&&(style==15||style==16)&&count>=1&&count<=20&&count==Math.rint(count))
            return (int)count;
        return divisions(min,max);
    }
    static int divisions(double min,double max){
        if(min==-30)return 10;
        if(min==-50||max==60)return 6;
        if(max==10000)return 4;
        if(min==-40&&max==160)return 5;
        return min<0?8:5;
    }
    static boolean accepts(int id,int style){
        if(style==0)return true;
        if(style<1||style>24)return false;
        if(id==34&&style>=11&&style<=13)return true;
        if(style>=10&&style<=13||style==23)return false; // no AC phase or gate sensor
        if(style==9)return id==18||id==21; // calculated load, percentage
        if(scale(id)!=null||id>=69&&id<=82||id==GaugeCatalog.PEDAL||id==GaugeCatalog.FUEL_PRESSURE||id==GaugeCatalog.FUEL_TIME||id==GaugeCatalog.EV_TIME)return true;
        switch(id){
            case 10:case 11:case 12:case 13:case 14:case 16:case 17:
            case 68:case 18:case 21:case 23:case 24:case 29:return true;
            default:return false;
        }
    }
}
