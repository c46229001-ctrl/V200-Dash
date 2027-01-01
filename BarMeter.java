package local.v200;

import android.graphics.*;
import java.util.Locale;

/** Direct-drawn 101-element bargraphs and seven-segment readout. */
final class BarMeter {
    private static final int IVORY=0xffececde, MUTED=0xffb6b9b5;
    private static final int[] MASK={63,6,91,79,102,109,125,7,127,111};
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path bar=new Path();
    private final Shader trim=new LinearGradient(-77,-98,55,108,new int[]{0xff828387,0xff464749,0xff0b0c0e,0xff343638,0xff171719},null,Shader.TileMode.CLAMP);
    private final Shader finish=new LinearGradient(0,-100,0,100,new int[]{0xff313438,0xff191b1d,0xff111315},null,Shader.TileMode.CLAMP);
    private final Shader face=new RadialGradient(-23,-65,154,0xff202122,0xff070809,Shader.TileMode.CLAMP);
    private final Shader glass=new LinearGradient(0,-12,0,12,new int[]{0xff280e11,0xff100506,0xff170708},null,Shader.TileMode.CLAMP);
    BarMeter(){
        p.setTypeface(Typeface.create("sans-serif-condensed",Typeface.BOLD));
        p.setTextAlign(Paint.Align.CENTER);
        bar.moveTo(-4.8f,0);bar.lineTo(-3.6f,-1.15f);bar.lineTo(3.6f,-1.15f);bar.lineTo(4.8f,0);
        bar.lineTo(3.6f,1.15f);bar.lineTo(-3.6f,1.15f);bar.close();
    }
    private void rect(Canvas c,float x,float y,float w,float h,float r,int color){
        p.setColor(color);c.drawRoundRect(x-w/2,y-h/2,x+w/2,y+h/2,r,r,p);
    }
    private void text(Canvas c,String s,float x,float y,float size,float width,int color){
        p.setColor(color);p.setTextSize(size);p.setTextScaleX(1);
        p.setTextScaleX(Math.min(1,width/Math.max(1,p.measureText(s))));
        c.drawText(s,x,y-.5f*(p.ascent()+p.descent()),p);
        p.setTextScaleX(1);
    }
    private void screw(Canvas c,float x,float y){
        c.save();c.translate(x,y);c.rotate(-28);
        p.setColor(0xff4f5154);c.drawCircle(0,.45f,4,p);
        p.setColor(0xff050506);c.drawCircle(0,0,3.9f,p);
        p.setColor(0xff333639);c.drawCircle(0,0,3.1f,p);
        rect(c,0,0,5.7f,1.3f,.4f,0xff070708);c.restore();
    }
    private void led(Canvas c,double value,int dec,float x,float y,float width,float height){
        String s=Double.isFinite(value)?String.format(Locale.US,"%."+Math.max(0,Math.min(4,dec))+"f",value==0?0:value):"---";
        int len=s.length()*14-(s.indexOf('.')<0?0:10)-3;
        c.save();c.translate(x,y);
        rect(c,0,.5f,width+2,height+2,2.2f,0xff494647);
        rect(c,0,0,width+1,height+1,2,0xff010101);
        c.save();c.scale(width/64,height/26);p.setShader(glass);rect(c,0,0,64,26,1,Color.WHITE);p.setShader(null);c.restore();
        float scale=Math.min(height/26,(width-3)/(len+2));
        c.scale(scale,scale);c.skew(-.047f,0);c.translate(-len*.5f+5.5f,0);
        for(int i=0;i<s.length();i++){
            char ch=s.charAt(i);
            if(ch=='.'){p.setColor(0xffff4131);c.drawCircle(-5.3f,9,1.45f,p);c.translate(4,0);continue;}
            int m=ch=='-'?64:MASK[ch-'0'];
            for(int j=0;j<7;j++){
                boolean mid=j%3==0;
                boolean lit=(m&(1<<j))!=0;
                c.save();c.translate(mid?0:j<3?5:-5,j==0?-10:j==3?10:j==6?0:(j==1||j==5)?-5:5);
                if(!mid)c.rotate(90);
                p.setColor(lit?0xffff3829:0xff351013);c.drawPath(bar,p);
                if(lit)rect(c,0,0,6.9f,.58f,.24f,0xffff8067);
                c.restore();
            }
            c.translate(14,0);
        }
        c.restore();
    }
    private final float[][] strips=new float[3][];
    private final Paint stripPaint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private float[] strip(int mode){
        if(strips[mode-14]!=null)return strips[mode-14];
        float[] lines=new float[101*4];
        for(int i=0;i<=100;i++){
            float t=i/100f,x,y,dx,dy;
            if(mode==14){
                double angle=Math.toRadians(-128+256*t);
                float u=(float)Math.sin(angle),v=-(float)Math.cos(angle);
                x=57.5f*u;y=57.5f*v;dx=5.5f*u;dy=5.5f*v;
            }else if(mode==15){
                x=-21;y=50-124*t;dx=5.5f;dy=0;
            }else{
                x=-82+164*t;y=-6;dx=0;dy=5.5f;
            }
            int j=i*4;
            lines[j]=x-dx;lines[j+1]=y-dy;lines[j+2]=x+dx;lines[j+3]=y+dy;
        }
        return strips[mode-14]=lines;
    }
    private void band(Canvas c,float[] lines,int a,int b,float width,int color){
        stripPaint.setColor(color);
        stripPaint.setStrokeWidth(width);
        c.drawLines(lines,4*Math.min(a,b),4*(1+Math.abs(b-a)),stripPaint);
    }
    private void array(Canvas c,int id,int mode,double min,double max,double value,double travel){
        boolean round=mode==14,vertical=mode==15;
        int steps=GaugeStyles.barDivisions(id,mode,min,max);
        float[] lines=strip(mode);
        float w=round?1.87f:vertical?.89f:1.19f;
        band(c,lines,0,100,w,0xff27302b);
        double fraction=DialRange.fraction(value,min,max);
        if(Double.isFinite(fraction)){
            int a=(int)Math.round(100*DialRange.zero(min,max));
            double position=Double.isFinite(travel)?travel:fraction;
            int b=(int)Math.round(100*position);
            boolean negative=position<DialRange.zero(min,max);
            int color=negative?0xffffac2c:0xff50ff61,core=negative?0xffffdc81:0xffa1ffa1;
            band(c,lines,a,b,w*1.65f,negative?0x35ff8100:0x3024ff41);
            band(c,lines,a,b,w,color);
            band(c,lines,a,b,w*.38f,core);
        }
        for(int k=0;k<=steps*5;k++){
            float t=k/(steps*5f),angle=-128+256*t;
            boolean major=k%5==0;
            String label=major?DialRange.tick(min,max,k,steps*5):"";
            float length=major?6:2.8f;
            if(round){
                c.save();c.rotate(angle);
                rect(c,0,-65.5f-length/2,major?1.2f:.65f,length,0,IVORY);c.restore();
                if(major){
                    double r=Math.toRadians(angle);
                    text(c,label,(float)Math.sin(r)*79,-(float)Math.cos(r)*79,10,Math.abs(Math.sin(r))>.8?20:26,IVORY);
                }
            }else if(vertical){
                float y=50-124*t;
                rect(c,-13+length/2,y,length,major?1.05f:.55f,0,IVORY);
                if(major)text(c,label,12,y,Math.min(10.8f,122f/steps),34,IVORY);
            }else{
                float x=-82+164*t;
                rect(c,x,-13.5f-length/2,major?1.05f:.55f,length,0,IVORY);
                if(major)text(c,label,x,-26,10.5f,Math.min(27f,133f/steps),IVORY);
            }
        }
    }
    void draw(Canvas c,int id,int style,String name,String unit,int dec,double min,double max,double value,double rpm,boolean load,String limits,double travel){
        boolean vertical=style==15,horizontal=style==16;
        float x=vertical?42:100,y=horizontal?42:100;
        String title=load?"ENGINE LOAD":name.replace('/',' ').toUpperCase(Locale.US);
        String second=load?(Double.isFinite(rpm)?Long.toString(Math.round(rpm)):"—")+" RPM":"V200";
        boolean unavailable=id==GaugeCatalog.FUEL_PRESSURE&&!Double.isFinite(value);
        if(unavailable)second="UNAVAILABLE";
        if(load){dec=1;unit="%";}
        c.save();
        p.setShader(trim);rect(c,0,0,2*x,2*y,7,Color.WHITE);p.setShader(null);
        rect(c,0,0,2*x-3,2*y-3,6,0xff050607);
        p.setShader(finish);rect(c,0,0,2*x-6,2*y-6,5,Color.WHITE);p.setShader(null);
        screw(c,-x+10,y-10);screw(c,x-10,y-10);
        if(style==14){
            screw(c,-89,-89);screw(c,89,-89);
            p.setShader(trim);p.setColor(Color.WHITE);c.drawCircle(0,0,94,p);p.setShader(null);
            p.setColor(0xff020304);c.drawCircle(0,0,92,p);
            p.setShader(face);c.drawCircle(0,0,90,p);p.setShader(null);
            array(c,id,style,min,max,value,travel);
            text(c,title,0,-27,11.8f,76,IVORY);
            led(c,value,dec,0,-2,83,30);
            text(c,unit,0,27,16,65,IVORY);text(c,second,0,62,load?13:10,78,MUTED);
        }else if(vertical){
            rect(c,0,-12,68,140,2,0xff0a0c0d);
            array(c,id,style,min,max,value,travel);
            text(c,title,0,-90,10.5f,57,IVORY);
            if(unavailable)text(c,second,0,73,10,66,0xffff8067);
            else led(c,value,dec,0,73,66,24);
            text(c,unit,load?-20:0,91,10,load?10:52,IVORY);
            if(load)text(c,second,8,91,9,39,MUTED);
        }else if(horizontal){
            rect(c,0,-15,184,36,2,0xff0a0c0d);
            array(c,id,style,min,max,value,travel);
            text(c,title,-62,16,11,58,IVORY);text(c,unit,62,16,13,51,IVORY);
            if(unavailable)text(c,second,0,21,10,61,0xffff8067);
            else led(c,value,dec,0,21,61,25);
            if(load)text(c,second,-59,28,9,47,MUTED);
        }else{
            screw(c,-90,-90);screw(c,90,-90);
            rect(c,0,0,172,146,4,0xff07080a);
            text(c,title,0,-52,18,146,IVORY);
            led(c,value,dec,0,-4,158,62);
            text(c,unit,0,49,22,145,IVORY);
            text(c,limits!=null&&!load?limits:second,0,85,load?15:limits==null?11:14,135,MUTED);
        }
        c.restore();
    }
}

