package local.v200;
import android.graphics.*;
import java.util.*;
/** Pixel checks against each scale, checking the sweep and rejecting white markers. */
public final class AllBarsTest {
    static final BarMeter bar=new BarMeter();
    static final MultiMeter multi=new MultiMeter();
    static final Bitmap bmp=Bitmap.createBitmap(800,800,Bitmap.Config.ARGB_8888);
    static final Canvas c=new Canvas(bmp);
    static int errors,frames,segments;
    static int pixel(double x,double y){
        return bmp.getPixel(400+(int)Math.floor(4*x),400+(int)Math.floor(4*y));
    }
    static void check(int style,int id,double lo,double hi,double value,double high,double travel){
        boolean dual=style>=18;
        int steps=dual?(style==18?72:style==19?38:47):100;
        frames++;
        if(dual)multi.draw(c,style,"Test","%",1,lo,hi,value,0,false,high,lo,travel,1-travel);
        else bar.draw(c,id,style,"Test","%",1,lo,hi,value,0,false,null,travel);
        for(int row=0;row<(dual?2:1);row++){
            double v=row==0?value:high;
            int zero=dual?0:(int)Math.round(steps*(Math.max(lo,Math.min(hi,0))-lo)/(hi-lo));
            int end=(int)Math.round(steps*(row==0?travel:1-travel));
            for(int k=0;k<=steps;k++){
                double x,y,t=k/(double)steps;
                if(style==14||style==18){
                    double angle=Math.toRadians((style==14?128:132)*(2*t-1));
                    double radius=style==14?57.5:row==0?79:66.5;
                    x=radius*Math.sin(angle);y=-radius*Math.cos(angle);
                }else if(style==15){x=-21;y=50-124*t;}
                else if(style==16){x=-82+164*t;y=-6;}
                else if(style==19){x=row==0?-28:28;y=34.975-k*2.45;}
                else {x=-71.85+k*3.05;y=row==0?-31.5:11.5;}
                int color=pixel(x,y);
                boolean lit=Math.max(Color.red(color),Color.green(color))>130;
                boolean white=Math.min(Color.red(color),Math.min(Color.green(color),Color.blue(color)))>225;
                boolean expected=Double.isFinite(v)&&k>=Math.min(zero,end)&&k<=Math.max(zero,end);
                segments++;
                if(expected!=lit||white){
                    if(errors++<10)System.out.println("Mismatch style="+style+" id="+id+" v="+v+" step="+k+" end="+end+" zero="+zero+" color="+Integer.toHexString(color));
                }
            }
        }
    }
    public static void main(String[] args){
        c.translate(400,400);c.scale(4,4);
        for(int style:new int[]{14,15,16,18,19,20}){
            int count=0,before=errors;
            for(int id=0;id<GaugeCatalog.COUNT;id++){
                if(!GaugeStyles.accepts(id,style))continue;
                GaugeCatalog g=GaugeCatalog.find(0,id);
                GaugeStyles.Scale s=GaugeStyles.scale(id);
                double lo=s==null?g.min:s.min,hi=s==null?g.max:s.max;
                if(id==17)lo=-10000;
                if(!(hi>lo))throw new AssertionError(id);
                check(style,id,lo,hi,hi,hi,.8);
                check(style,id,lo,hi,lo,hi,1);
                count++;
            }
            for(int pct=0;pct<=100;pct++)check(style,84,0,100,pct,100,1-pct/100.);
            if(style>=18)for(int pct=0;pct<=100;pct++)check(style,84,0,100,0,pct,pct/100.);
            NeedleMotion motion=new NeedleMotion();
            motion.sample(.8,0);
            for(int t=0;t<=1200;t+=20){
                double p=motion.sample(1,1+t);
                if(t>=600&&p!=1)throw new AssertionError("Sustained full scale");
                check(style,84,0,100,100,100,p);
            }
            for(int i=0;i<8;i++)check(style,84,0,100,100,100,Math.min(1,.8+i*.05));
            for(double v:new double[]{-150,-30,-20,0,17,50,70,88,100,160,Double.NaN}){
                check(style,10,-30,70,v,70,1);
                check(style,35,40,100,v,88,0);
                check(style,35,0,100,v,100,1);
            }
            for(int pct=100;pct>=0;pct-=5)check(style,16,0,80,.8*pct,80,1);
            check(style,84,0,100,Double.NaN,Double.NEGATIVE_INFINITY,0);
            System.out.println("style="+style+" gauges="+count+" errors="+(errors-before));
        }
        System.out.println("frames="+frames+" segments="+segments+" errors="+errors);
        if(errors!=0)throw new AssertionError("Bar pixel mismatch");
    }
}
