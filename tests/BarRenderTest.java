package local.v200;
import android.graphics.*;
public final class BarRenderTest {
    public static void main(String[] args){
        int errors=0; BarMeter bars=new BarMeter();
        Bitmap bitmap=Bitmap.createBitmap(800,800,Bitmap.Config.ARGB_8888);
        Canvas c=new Canvas(bitmap);
        c.translate(400,400);c.scale(4,4);
        for(int style:new int[]{16,15,14}){
            for(int value:new int[]{100,80,0,88}){
                for(int frame=0;frame<=60;frame++){
                double start=value==100?.8:value==0?1:0;
                start+=Math.min(1,frame/36.)*(value*.01-start);
                bars.draw(c,84,style,"Pedal","%",1,0,100,value,0,false,null,start);
                int last=-1;
                for(int i=0;i<=100;i++){
                    double angle=Math.toRadians(-128+256*i/100.);
                    double x=style==16?-82+1.64*i:style==15?-21:57.5*Math.sin(angle);
                    double y=style==16?-6:style==15?50-1.24*i:-57.5*Math.cos(angle);
                    int color=bitmap.getPixel(400+(int)Math.round(4*x),400+(int)Math.round(4*y));
                    if(Color.green(color)>140&&Color.red(color)<225)last=i;
                }
                if(frame==60)System.out.println("style="+style+" value="+value+" last lit="+last);
                if(Math.abs(last-Math.round(100*start))>0)errors++;
                }
            }
        }
        System.out.println("Mismatches="+errors);
    }
}
