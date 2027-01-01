package local.v200;
public final class GaugeStylesTest {
    public static void main(String[] args){
        for(int id=0;id<GaugeCatalog.COUNT;id++){
            int expected=id==16||id==24?8:10;
            if(GaugeStyles.dialDivisions(id,80)!=expected)throw new AssertionError("Dial "+id);
        }
        for(int id=35;id<=37;id++)for(int style:new int[]{15,16}){
            if(GaugeStyles.barDivisions(id,style,40,80)!=4||
               GaugeStyles.barDivisions(id,style,-40,120)!=16||
               GaugeStyles.barDivisions(id,style,0,100)!=10)throw new AssertionError(id);
        }
        if(GaugeStyles.barDivisions(54,15,0,100)!=5)throw new AssertionError("Pump drive");
        for(int id:new int[]{16,24})for(int style=14;style<=16;style++)
            if(GaugeStyles.barDivisions(id,style,0,80)!=8)throw new AssertionError("Generator "+id);
        int total=0;
        for(int id=0;id<GaugeCatalog.COUNT;id++)for(int style=-1;style<=25;style++){
            boolean ordinary=(id<=21||id>=23&&id<=41||id==47||id==48||id>=52&&id<=56||id>=59&&id<=82||id==84||id==85||id==86||id==87);
            boolean expected=style==0 || (id==34&&style>=11&&style<=13)
                || ((id==18||id==21)&&style==9)
                || (ordinary&&(style>=1&&style<=8||style>=14&&style<=22||style==24));
            if(GaugeStyles.accepts(id,style)!=expected)throw new AssertionError(id+" / "+style);
            total++;
        }
        int added=0;
        for(int id=0;id<GaugeCatalog.COUNT;id++){
            GaugeStyles.Scale s=GaugeStyles.scale(id);
            if(s==null)continue;
            if(s.max<=s.min||(s.max-s.min)%GaugeStyles.divisions(s.min,s.max)!=0)
                throw new AssertionError("Scale "+id);
            added++;
        }
        if(added!=45)throw new AssertionError("Box gauges "+added);
        System.out.println("Passed "+total+" gauge and style checks");
    }
}
