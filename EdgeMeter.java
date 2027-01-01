package local.v200;

import android.graphics.*;
import java.util.Locale;

/** Narrow edgewise instruments in the same 200-unit local coordinates as Dash. */
final class EdgeMeter {
    private static final int IVORY=0xfff6f1dc, INK=0xff151718, RED=0xffed2617;
    private static final int[] MASK={63,6,91,79,102,109,125,7,127,111};
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path pointer=new Path();
    private final Shader rim=new LinearGradient(-60,-72,67,82,
            new int[]{0xff818181,0xff393b3d,0xff101112,0xff525557},null,Shader.TileMode.CLAMP);

    EdgeMeter(){
        p.setTypeface(Typeface.create("sans-serif-condensed",Typeface.BOLD));
        p.setTextAlign(Paint.Align.CENTER);
        pointer.moveTo(-11,-4);pointer.lineTo(0,-2);pointer.lineTo(14,0);
        pointer.lineTo(0,2);pointer.lineTo(-11,4);pointer.close();
    }
    private void label(Canvas c,String s,float x,float y,float size,float width,int color){
        p.setColor(color);p.setTextSize(size);
        p.setTextScaleX(Math.min(1,width/Math.max(1,p.measureText(s))));
        c.drawText(s,x,y-(p.ascent()+p.descent())*.5f,p);
        p.setTextScaleX(1);
    }
    private void segment(Canvas c,int mask,int bit,float x,float y,boolean vertical){
        p.setColor((mask&bit)==0?0xff320d0c:0xffff3725);
        float dx=vertical?.93f:3.45f,dy=vertical?3.45f:.93f;
        c.drawRoundRect(x-dx,y-dy,x+dx,y+dy,.55f,.55f,p);
    }
    void readout(Canvas c,double value,int precision,float y){
        p.setColor(0xff565454);c.drawRoundRect(-34,y-12,34,y+12,2,2,p);
        p.setColor(0xff0e0304);c.drawRoundRect(-33,y-11,33,y+11,1,1,p);
        String s=Double.isFinite(value)?String.format(Locale.US,"%."+precision+"f",value):"---";
        int dot=s.indexOf('.');
        float w=(s.length()-(dot>=0?1:0))*12+(dot>=0?3:0);
        c.save();c.translate(0,y);c.scale(Math.min(1,63/w),1);c.translate(-w/2+6,0);
        for(int i=0;i<s.length();i++){
            char ch=s.charAt(i);
            if(ch=='.'){
                p.setColor(0xffff3725);c.drawCircle(-4.5f,7.5f,1.15f,p);
                c.translate(3,0);continue;
            }
            int m=ch=='-'?64:MASK[ch-'0'];
            segment(c,m,1,0,-8,false);segment(c,m,2,4,-4,true);
            segment(c,m,4,4,4,true);segment(c,m,8,0,8,false);
            segment(c,m,16,-4,4,true);segment(c,m,32,-4,-4,true);
            segment(c,m,64,0,0,false);
            c.translate(12,0);
        }
        c.restore();
    }
    void draw(Canvas c,int style,String name,String unit,int dec,double min,double max,
              double value,double rpm,boolean load,double travel){
        boolean vertical=style==5;
        float x=vertical?42:100,y=vertical?100:42;
        p.setShader(rim);c.drawRoundRect(-x,-y,x,y,6,6,p);p.setShader(null);
        p.setColor(0xff070809);c.drawRoundRect(-x+2,-y+2,x-2,y-2,5,5,p);
        p.setColor(0xff1b1c1e);c.drawRoundRect(-x+4,-y+4,x-4,y-4,4,4,p);
        for(int sign=-1;sign<=1;sign+=2){
            float sx=(x-9)*sign,sy=y-9;
            p.setColor(0xff050505);c.drawCircle(sx,sy,3.7f,p);
            p.setColor(0xff7b7c7c);p.setStrokeWidth(1);c.drawLine(sx-2,sy+1,sx+2,sy-1,p);
        }
        String title=load?"ENGINE LOAD %":name.replace('/',' ').toUpperCase(Locale.US);
        String units=load?"RPM":unit;
        String percent=load&&Double.isFinite(value)?String.format(Locale.US,"%.1f%%",value):"—";
        if(vertical){
            label(c,title,0,-90,9,60,IVORY);
            p.setColor(IVORY);c.drawRoundRect(-27,-82,27,61,2,2,p);
            label(c,units,28,79,10,19,IVORY);
            if(load)label(c,percent,0,94,8,53,IVORY);
        }else{
            label(c,title,-52,load?19:24,10,74,IVORY);
            p.setColor(IVORY);c.drawRoundRect(-89,-32,89,8,2,2,p);
            label(c,units,70,24,12,28,IVORY);
            if(load)label(c,percent,-52,32,9,51,IVORY);
        }
        int divisions=GaugeStyles.divisions(min,max);
        float start=vertical?53:-80,end=vertical?-74:80;
        if(min<0){
            float zero=start+(end-start)*(float)DialRange.zero(min,max);
            p.setColor(0xff157861);
            if(vertical)c.drawRect(24,zero,27,start,p);
            else c.drawRect(start,5,zero,8,p);
        }
        for(int i=0;i<=divisions*5;i++){
            float q=i/(divisions*5f),pos=start+q*(end-start);
            boolean major=i%5==0;
            p.setStrokeWidth(major?1.25f:.6f);p.setColor(INK);
            if(vertical)c.drawLine(23,pos,major?10:16,pos,p);
            else c.drawLine(pos,4,pos,major?-9:-3,p);
            if(major){
                String n=DialRange.tick(min,max,i,divisions*5);
                if(vertical)label(c,n,-9,pos,10.5f,30,INK);
                else label(c,n,pos,-20,10.5f,Math.min(25,142f/divisions),INK);
            }
        }
        if(Double.isFinite(value)&&max>min){
            float fraction=(float)travel;
            float pos=start+fraction*(end-start);
            c.save();
            if(vertical){c.translate(18,pos);c.rotate(180);}
            else {c.translate(pos,0);c.rotate(-90);}
            p.setColor(RED);c.drawPath(pointer,p);c.restore();
        }
        c.save();
        if(vertical){c.translate(-7,79);c.scale(.8f,.85f);}else c.translate(19,24);
        readout(c,load?rpm:value,load?0:dec,0);
        c.restore();
    }
}
