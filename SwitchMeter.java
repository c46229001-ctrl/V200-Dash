package local.v200;

import android.graphics.*;
import android.util.LruCache;
import java.util.Locale;

/** Switchboard faces. Cache the fixed dial separately from telemetry and pointer. */
final class SwitchMeter {
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final LruCache<String,Bitmap> faces=new LruCache<>(20);
    private final RectF bounds=new RectF(0,0,500,500);
    private final Path needle=new Path(),hub=new Path(),bar=new Path();
    private static final int[] MASK={63,6,91,79,102,109,125,7,127,111};
    private static final int[] X={11,22,22,11,0,0,11}, Y={0,11,32,43,32,11,21};
    private static Shader gradient(float x,float y,float u,float v,int... colors){
        return new LinearGradient(x,y,u,v,colors,null,Shader.TileMode.CLAMP);
    }
    private final Shader light=gradient(183,250,316,250,0xffe1dccd,0xfffffdf3,0xfff6f2e7,0xffd4cfc3),
        dark=gradient(183,250,316,250,0xff161717,0xff343839,0xff151718),
        led=gradient(0,273,0,331,0xff260e10,0xff080405,0xff150506);
    SwitchMeter(){
        p.setTextAlign(Paint.Align.CENTER);
        p.setTypeface(Typeface.create("sans-serif-condensed",Typeface.BOLD));
        needle.moveTo(-8,4);needle.lineTo(-5,-145);needle.lineTo(-2,-178);needle.lineTo(-1,-222);
        needle.lineTo(1,-222);needle.lineTo(2,-178);needle.lineTo(5,-145);needle.lineTo(8,4);needle.close();
        hub.arcTo(new RectF(182,182,318,318),170,200);
        hub.lineTo(296,350);hub.lineTo(204,350);hub.close();
        bar.moveTo(-9.6f,0);bar.lineTo(-7,-2.6f);bar.lineTo(7,-2.6f);
        bar.lineTo(9.6f,0);bar.lineTo(7,2.6f);bar.lineTo(-7,2.6f);bar.close();
    }
    private void label(Canvas c,String s,float x,float y,float size,float width,int color){
        p.setColor(color);p.setTextSize(size);
        p.setTextScaleX(Math.min(1f,width/Math.max(1,p.measureText(s))));
        c.drawText(s,x,y-(p.ascent()+p.descent())/2,p);p.setTextScaleX(1);
    }
    private void circle(Canvas c,float x,float y,float radius,int color){
        p.setColor(color);c.drawCircle(x,y,radius,p);
    }
    private void arc(Canvas c,int radius,float start,float sweep,float width,int color){
        p.setStyle(Paint.Style.STROKE);p.setColor(color);p.setStrokeWidth(width);
        c.drawArc(250-radius,250-radius,250+radius,250+radius,start,sweep,false,p);
        p.setStyle(Paint.Style.FILL);
    }
    private Bitmap face(boolean black,boolean digital,double min,double max,int ink,int base,int divisions){
        Bitmap b=Bitmap.createBitmap(500,500,Bitmap.Config.ARGB_8888);
        Canvas c=new Canvas(b);
        p.setColor(Color.WHITE);
        p.setShader(gradient(0,0,0,495,0xff858789,0xff343538,0xff0d0e10,0xff040405));
        c.drawRoundRect(2,2,498,498,40,40,p);
        p.setShader(gradient(18,0,490,455,0xff46474a,0xff222429,0xff16171a,0xff232324));
        c.drawRoundRect(7,7,493,488,36,36,p);
        p.setShader(gradient(0,10,0,488,0xff060708,0xff101010,0xff636567));
        c.drawCircle(250,251,239,p);p.setShader(null);
        circle(c,250,250,235,0xff030405);
        p.setShader(new RadialGradient(250,250,228,new int[]{base,base,black?0xff292d30:0xffbeb8ac},
            new float[]{0,.93f,1},Shader.TileMode.CLAMP));
        c.drawCircle(250,250,228,p);p.setShader(null);
        arc(c,182,-216,252,2,black?0xff6e7370:0xffb1ab9e);
        if(digital&&min<0)arc(c,222,-215,250f*(float)DialRange.zero(min,max),8,0xff157861);
        if(digital)arc(c,222,10,25,8,0xffaf3124);
        double span=max-min;
        int count=5*divisions;
        for(int i=0;i<=count;i++){
            boolean major=i%5==0;
            float a=-125f+250f*i/count;
            double k=min+span*i/count;
            c.save();c.rotate(a,250,250);p.setColor(ink);
            p.setStrokeWidth(major?(k==0?4.6f:3.2f):1.5f);
            c.drawLine(250,major?65:62,250,major?32:45,p);c.restore();
            if(major){
                double r=Math.toRadians(a);
                label(c,DialRange.tick(min,max,i,count),250+157*(float)Math.sin(r),250-157*(float)Math.cos(r),30,60,ink);
            }
        }
        for(int i=0;i<4;i++){
            c.save();c.translate(i%2==0?51:449,i<2?51:449);c.rotate(i*42-18);
            circle(c,0,1,18,0xff525359);circle(c,0,0,17,0xff08090a);
            p.setShader(gradient(-10,-10,9,12,0xff878887,0xff272729,0xff050505));
            c.drawCircle(0,0,14,p);p.setShader(null);
            p.setColor(0xff090a0b);p.setStrokeWidth(4);c.drawLine(-10,0,10,0,p);c.drawLine(0,-8,0,8,p);c.restore();
        }
        c.save();
        Path clip=new Path();clip.addCircle(250,250,228,Path.Direction.CW);c.clipPath(clip);
        p.setShader(gradient(0,411,0,472,0xff393b3c,0xff030405,0xff222326));
        c.drawOval(66,416,434,534,p);p.setShader(null);
        for(int i=0;i<3;i++){
            int w=112-18*i;
            p.setColor(0xff5d6061);p.setStrokeWidth(2);c.drawLine(250-w,435+i*14,250+w,435+i*14,p);
        }
        circle(c,250,448,21,0xff080808);circle(c,250,448,17,0xff27272a);
        p.setColor(Color.BLACK);p.setStrokeWidth(4);c.drawLine(240,448,260,448,p);
        c.restore();return b;
    }
    private void display(Canvas c,double v,int dec){
        p.setColor(0xff88867e);c.drawRoundRect(169,271,331,333,8,8,p);
        p.setShader(led);c.drawRoundRect(171,273,329,331,7,7,p);p.setShader(null);
        String s=Double.isFinite(v)?String.format(Locale.US,"%."+dec+"f",Math.abs(v)<.5*Math.pow(10,-dec)?0:v):"----";
        int point=s.indexOf('.');
        int slots=Math.max(4,s.length()-(point>=0?1:0));
        float width=32*slots-10+(point>=0?11:0);
        c.save();c.translate(250,281);c.scale(Math.min(1,140/width),1);c.skew(-.055f,0);c.translate(1-width/2,0);
        for(int i=s.length()-(point>=0?1:0)-slots;i<s.length();i++){
            char ch=i<0?' ':s.charAt(i);
            if(ch=='.'){circle(c,0,41,3.4f,0xffff3929);c.translate(11,0);continue;}
            int m=ch==' '?0:ch=='-'?64:MASK[ch-'0'];
            for(int j=0;j<7;j++){
                c.save();c.translate(X[j],Y[j]);if(j%3!=0)c.rotate(90);
                p.setColor((m&(1<<j))!=0?0xffff3426:0xff310e10);c.drawPath(bar,p);c.restore();
            }
            c.translate(32,0);
        }
        c.restore();
    }
    void draw(Canvas c,int id,int style,String name,String unit,int dec,double min,double max,double value,double rpm,boolean load,double travel){
        boolean black=style==2||style==4,digital=style>=3,ok=Double.isFinite(value);
        int ink=black?0xfff2f0df:0xff191814,base=black?0xff14181a:digital?0xffe7e7dc:0xfffaf6e9;
        int divisions=GaugeStyles.dialDivisions(id,max-min);
        String key=style+"/"+min+"/"+max+"/"+divisions;
        Bitmap b=faces.get(key);
        if(b==null){b=face(black,digital,min,max,ink,base,divisions);faces.put(key,b);}
        c.save();c.translate(-100,-100);c.scale(.4f,.4f);p.setColor(Color.WHITE);c.drawBitmap(b,null,bounds,p);
        if(ok){
            int color=black?0xffff663b:digital?0xffac2018:0xff161513;
            c.save();c.translate(250,250);c.rotate((float)(-125+250*travel));
            p.setColor(color);c.drawPath(needle,p);circle(c,0,-163,6.5f,color);circle(c,0,-163,3,base);c.restore();
        }
        p.setShader(black?dark:light);c.drawPath(hub,p);p.setShader(null);
        if(load&&digital){
            label(c,"ENGINE LOAD",250,213,20,109,ink);
            label(c,ok?String.format(Locale.US,"%.1f%%",value):"—",250,245,34,121,ink);
            display(c,rpm,0);
            label(c,"RPM",250,362,30,130,ink);
            label(c,"V200",250,395,17,195,ink);
            c.restore();return;
        }
        label(c,load?"%":unit,250,243,39,105,ink);
        String extra=load?(Double.isFinite(rpm)?Long.toString(Math.round(rpm)):"—")+" RPM":"V200";
        if(digital)display(c,value,dec);
        else label(c,ok?"V200":"NO DATA",250,285,18,100,ink);
        label(c,load?"ENGINE LOAD":name.toUpperCase(Locale.US),250,366,28,217,ink);
        label(c,load||digital?extra:"",250,395,load?24:17,195,ink);
        c.restore();
    }
}
