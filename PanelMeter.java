package local.v200;

import android.graphics.*;
import java.util.Locale;

/** Panel faces. Every scale and pointer uses the instrument's actual range. */
final class PanelMeter {
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path=new Path();
    private Canvas c;
    PanelMeter(){
        p.setTypeface(Typeface.create("sans-serif-condensed",Typeface.BOLD));
        p.setTextAlign(Paint.Align.CENTER);
    }
    private void disk(float x,float y,float r,int color){p.setColor(color);c.drawCircle(x,y,r,p);}
    private void box(float x,float y,float w,float h,float r,int color){
        p.setColor(color);c.drawRoundRect(x,y,x+w,y+h,r,r,p);
    }
    private void grad(float x,float y,float w,float h,float r,int a,int b){
        p.setShader(new LinearGradient(x,y,x+w*.25f,y+h,a,b,Shader.TileMode.CLAMP));
        box(x,y,w,h,r,Color.WHITE);p.setShader(null);
    }
    private void arc(float y,float r,float a,float sweep,float w,int color){
        p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(w);p.setColor(color);
        c.drawArc(-r,y-r,r,y+r,a-90,sweep,false,p);p.setStyle(Paint.Style.FILL);
    }
    private void ring(float y,float r,float w,int color){arc(y,r,0,360,w,color);}
    private void line(float x,float y,float u,float v,float w,int color){
        p.setColor(color);p.setStrokeWidth(w);c.drawLine(x,y,u,v,p);
    }
    private void label(String s,float x,float y,float size,float maxWidth,int color){
        p.setTextSize(size);p.setColor(color);p.setTextScaleX(Math.min(1,maxWidth/Math.max(1,p.measureText(s))));
        c.drawText(s,x,y-(p.ascent()+p.descent())/2,p);p.setTextScaleX(1);
    }
    private void tri(float x,float y,float u,float v,float a,float b,int color){
        path.rewind();path.moveTo(x,y);path.lineTo(u,v);path.lineTo(a,b);path.close();
        p.setColor(color);c.drawPath(path,p);
    }
    private void turn(float y,float angle){c.save();c.translate(0,y);c.rotate(angle);}
    private void back(){c.restore();}
    private void bolt(float x,float y,float r,float a){
        disk(x,y,r+1,0xff080808);disk(x,y,r,0xff797a78);disk(x,y+.6f,r-.8f,0xff252728);
        c.save();c.translate(x,y);c.rotate(a);line(-r*.8f,0,r*.8f,0,1.7f,0xff050607);back();
    }
    void draw(Canvas canvas,int style,String name,String unit,int dec,double min,double max,double value,double rpm,boolean load,double travel){
        c=canvas;
        boolean ok=Double.isFinite(value);
        String title=load?"ENGINE LOAD":name.toUpperCase(Locale.US);
        String units=load?"%":unit;
        String number=load?(Double.isFinite(rpm)?Long.toString(Math.round(rpm)):"—"):
            ok?String.format(Locale.US,"%."+dec+"f",value):"—";
        String extra=load?"RPM":"V 2 0 0";
        String reading=number+" "+(load?"RPM":units);
        float angle=(float)(travel-.5)*(style==10?246:style==8?72:86);
        boolean round=style==8,sync=style==10,motor=style==9;
        int ink=0xff171c1c,red=0xffac2f20,steel=0xff868885;
        int pivot=sync?-6:round?46:44;
        int sweep=sync?246:round?72:86;
        int r=sync?79:round?96:103;
        int labels=sync?65:r+12;
        int count=(max-min==160?4:max-min==150?6:5)*10;
        if(round){
            disk(0,0,99,0xff08090a);
            for(int i=0;i<180;i++){
                turn(0,i*2);line(0,-98,0,-90,1.4f,0xff303336);back();
            }
            ring(0,91,3,0xff535557);ring(0,88,4,0xff101113);
            disk(0,0,85,0xffa69d89);disk(0,0,82,0xfffffae9);
            ring(0,82,1,0xffdbceae);
        }else{
            box(-99,-99,198,198,sync?15:6,0xff080a0c);
            grad(-98,-98,196,194,sync?14:5,0xff818488,0xff141619);
            box(-95,-95,190,188,sync?12:3,0xff101215);
            if(sync){
                for(int i=0;i<4;i++)bolt(i%2==0?-80:80,i<2?-80:80,5,i*41);
                disk(0,0,93,0xff080a0d);ring(0,93,1,steel);
                disk(0,0,89,0xffb1b1a5);disk(0,0,87,0xfff6f4e8);
            }else{
                grad(-92,-92,184,130,3,0xffacaba4,0xfff8f6ef);
                grad(-90,-88,180,123,2,motor?0xffeadfca:0xffedf1ee,motor?0xfffff8e7:0xffffffff);
                for(int i=0;i<3;i++)line(-89,-87+i,89,-87+i,1,0x24000000);
            }
        }
        if(motor){
            arc(pivot,r-3,-43,55,6,0xff419575);
            arc(pivot,r-3,12,13,6,0xffe1a73a);
            arc(pivot,r-3,25,18,6,0xffcc3824);
        }
        arc(pivot,r,-sweep/2,sweep,0.9f,ink);
        for(int i=0;i<=count;i++){
            float a=-sweep/2+1f*sweep*i/count;
            
            boolean zero=min*count+(max-min)*i==0,major=i%10==0;
            turn(pivot,a);
            line(0,-r,0,-r+(major||zero?10:i%5==0?7:4),zero?1.8f:major?1.35f:0.65f,ink);
            if(major){
                turn(-labels,-a);
                label(DialRange.tick(min,max,i,count),0,0,sync?11:13,round?22:26,ink);back();
            }
            back();
        }
        if(sync){
            line(0,-92,0,-86,3,red);
            arc(-6,44,-78,58,1.6f,ink);arc(-6,44,20,58,1.6f,ink);
            tri(-44,-13,-44,-22,-37,-20,ink);tri(44,-13,44,-22,37,-20,ink);
            label("−",-33,0,14,18,ink);label("+",33,0,14,18,ink);
        }
        if(ok){
            turn(pivot,angle);
            line(1,2,1,-r,2,0x38000000);
            int pointer=style==7?ink:red;
            tri(-2,1,2,1,0,-r-3,pointer);
            line(0,-r+21,0,-r-2,1.2f,pointer);
            if(sync){
                tri(0,-r-3,-5,-r+13,5,-r+13,red);
                line(0,0,0,17,4,ink);
                disk(0,19,5,ink);
            }
            back();
        }
        if(sync){
            disk(0,-6,10,ink);bolt(0,-6,6,32);
            label(title,0,46,11,97,ink);
            label(reading,0,61,15,95,ink);
            label(extra,0,75,8,67,ink);
        }else if(round){
            disk(0,0,17,0xfffffae9);label(units,0,0,15,32,ink);
            box(-66,19,132,30,6,0xff111214);
            for(int i=0;i<8;i++)line(-56+i*2,49+i*4,56-i*2,49+i*4,5,0xff111214);
            disk(0,68,18,0xff111214);
            label(title,0,29,11,111,0xffe7e3d4);
            label(number,0,45,19,94,0xfffffaf0);
            if(load)label(extra,0,60,10,75,0xfff0eee2);
            bolt(0,load?74:67,load?6:10,28);
        }else{
            disk(0,-1,19,motor?0xfffaf1df:0xfff9fbfa);
            label(units,0,-1,19,38,ink);
            line(-87,23,87,23,1,0xffadaea7);
            grad(-92,24,184,66,2,0xff383b3c,0xff101214);
            for(int i=-87;i<88;i+=3)line(i,26,i,87,1,0xff101112);
            box(-64,29,128,55,4,0xff060708);
            grad(-63,30,126,53,3,0xff292c2e,0xff121416);
            label(title,0,41,12,118,0xfff5f1e9);
            label(number,0,60,22,115,motor?0xffffb463:0xfff7f6ed);
            label(extra,0,76,9,92,0xffb9c3c6);
            bolt(-77,56,7,12);bolt(77,56,7,54);
        }
    
        c=null;
    }
}
