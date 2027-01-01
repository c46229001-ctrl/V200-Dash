package local.v200;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Scale endpoints affect the display only. */
final class DialRange {
    static double parse(String raw){
        String s=raw.trim().replace(',','.').replace('−','-');
        if(!s.matches("[+-]?(?:[0-9]+(?:[.][0-9]*)?|[.][0-9]+)"))return Double.NaN;
        double n=Double.parseDouble(s);
        return Double.isFinite(n)?n:Double.NaN;
    }
    static boolean valid(double low,double high){
        return Double.isFinite(low)&&Double.isFinite(high)&&low<high&&Double.isFinite(high-low)
            &&(high-low)/100>Math.max(Math.ulp(low),Math.ulp(high));
    }
    static String format(double n){
        if(n==(int)n)return Integer.toString((int)n);
        return BigDecimal.valueOf(n).stripTrailingZeros().toPlainString();
    }
    static String tick(double lo,double hi,int i,int divisions){
        if(i==0)return format(lo);
        if(i==divisions)return format(hi);
        double step=(hi-lo)/divisions;
        double x=lo+step*i;
        if(x==(int)x)return Integer.toString((int)x);
        int places=Math.max(1,2-(int)Math.floor(Math.log10(step)));
        return BigDecimal.valueOf(x).setScale(places,RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
    }
    static double fraction(double value,double low,double high){
        if(!Double.isFinite(value)||!(high>low))return Double.NaN;
        return Math.max(0,Math.min(1,(value-low)/(high-low)));
    }
    static double zero(double low,double high){
        return Math.max(0,Math.min(1,-low/(high-low)));
    }
}
