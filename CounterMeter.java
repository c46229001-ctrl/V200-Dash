package local.v200;

import android.graphics.*;


/** Type 240 inspired mechanical registers. Positions match the desktop preview. */
final class CounterMeter {
    private static final int INK=0xff21211e;
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private static Shader grad(float a,float b,float d,float e,int... colors){
        return new LinearGradient(a,b,d,e,colors,null,Shader.TileMode.CLAMP);
    }
    private final Shader rim=grad(-65,-90,70,90,0xff949493,0xff212426,0xff080909,0xff4a4d50,0xff101114),
        plate=grad(-50,-90,55,87,0xff37393c,0xff191b1c,0xff080909),
        china=grad(-42,-74,28,70,0xffd5d0c0,0xfffffdf3,0xfff8f5eb,0xffe1dccb),
        screwHead=grad(-2,-5,2,5,0xffa8aaac,0xff42484c,0xff15181b),
        recess=grad(0,-22,0,22,0xff5a554e,0xff252625,0xffd1cdbd),
        black=grad(0,-18,0,18,0xff030404,0xff26292a,0xff111313,0xff020303),
        light=grad(0,-18,0,18,0xff77766f,0xfffffdf2,0xffeeeae1,0xff969286),
        glass=grad(0,-17,0,17,0x6b000000,0x0affffff,0x00ffffff,0x6b000000);
    CounterMeter(){
        p.setTextAlign(Paint.Align.CENTER);
        p.setTypeface(Typeface.create("sans-serif-condensed",Typeface.BOLD));
    }
    private void box(Canvas c,float x,float y,float w,float h,float r,int s){
        p.setColor(s);c.drawRoundRect(x,y,x+w,y+h,r,r,p);
    }
    private void box(Canvas c,float x,float y,float w,float h,float r,Shader s){
        p.setColor(Color.WHITE);p.setShader(s);c.drawRoundRect(x,y,x+w,y+h,r,r,p);p.setShader(null);
    }
    private void disk(Canvas c,float r,int s){p.setColor(s);c.drawCircle(0,0,r,p);}
    private void disk(Canvas c,float r,Shader s){
        p.setColor(Color.WHITE);p.setShader(s);c.drawCircle(0,0,r,p);p.setShader(null);
    }
    private void text(Canvas c,String s,float x,float y,float h,float w,int color){
        p.setColor(color);p.setTextSize(h);p.setTextScaleX(Math.min(1,w/Math.max(1,p.measureText(s))));
        c.drawText(s,x,y-(p.ascent()+p.descent())*.5f,p);p.setTextScaleX(1);
    }
    private void screw(Canvas c,float x,float y){
        c.save();c.translate(x,y);disk(c,6.6f,0xff050606);disk(c,5.2f,screwHead);
        c.rotate(-37);box(c,-4.1f,-.8f,8.2f,1.6f,.4f,0xff050607);c.restore();
    }
    void draw(Canvas c,int style,String name,String unit,int dec,int min,int max,
              double value,double rpm,boolean load){
        c.save();
        boolean big=style==13,round=style==12;
        if(big){
            box(c,-99,-95,198,190,6,rim);box(c,-97,-93,194,186,5,plate);
            box(c,-94,-90,188,141,3,0xff050606);box(c,-91,-87,182,134,2,china);
            for(int i=0;i<8;i++){
                box(c,-93,55+4.5f*i,186,3.6f,1.5f,0xff070809);
                box(c,-92,55+4.5f*i,184,1,0,0xff404244);
            }
            screw(c,-82,72);screw(c,82,72);
            box(c,-50,62,100,21,2,0xff080909);box(c,-49,63,98,19,1,0xff202224);
            text(c,"V200   /   240",0,73,10,87,0xffcfcfc8);
        }else{
            if(round){
                disk(c,99,rim);disk(c,97,plate);
                screw(c,0,-91);screw(c,-79,45.5f);screw(c,79,45.5f);
            }else{
                box(c,-99,-99,198,198,12,rim);box(c,-97,-97,194,194,10,plate);
                screw(c,-80,-80);screw(c,76,-76);screw(c,-80,80);screw(c,80,80);
                disk(c,90,rim);disk(c,88,0xff141718);
            }
            disk(c,84,rim);disk(c,82,0xff050606);disk(c,78,china);
            disk(c,73,0xffaaa697);disk(c,72.2f,china);
        }
        int cy=big?-19:0;
        text(c,"ENGINE",0,cy-40,big?18:15,big?163:109,INK);
        box(c,-24,cy-29,48,.85f,0,0xff968e80);
        text(c,"HOURS",0,cy+38,17,big?154:112,INK);
        if(!big)text(c,"V 2 0 0",0,cy+55,9,52,0xff676153);
        boolean valid=Double.isFinite(value)&&value>=0&&value*10<9007199254740991L;
        double ticks=valid?value*10:0;
        long whole=(long)ticks;
        // The last 8% of each tenth moves the drum and any carrying wheels.
        float motion=(float)Math.max(0,(ticks-whole-.92)/.08);
        String next=Long.toString(whole+1);
        next="000000".substring(0,Math.max(0,6-next.length()))+next;
        String s=valid?Long.toString(whole):"------";
        s="000000".substring(0,Math.max(0,(motion>0?next.length():6)-s.length()))+s;
        c.translate(0,cy);if(big)c.scale(1.18f,1.14f);
        box(c,-70,-22,140,44,3,recess);
        box(c,-68,-20,136,40,2,0xff050606);
        float pitch=128f/s.length();
        for(int i=0;i<s.length();i++){
            boolean frac=i==s.length()-1;
            float x=-66+i*pitch+(frac?4:0);
            box(c,x+.6f,-18,pitch-1.2f,36,1,frac?light:black);
            float dy=s.charAt(i)!=next.charAt(i)?36*motion:0;
            int color=frac?0xffae1f15:0xfffffdf0;
            c.save();c.clipRect(x+.6f,-18,x+pitch-.6f,18);
            text(c,s.substring(i,i+1),x+pitch/2,.5f-dy,29,pitch-4,color);
            if(dy>0)text(c,next.substring(i,i+1),x+pitch/2,36.5f-dy,29,pitch-4,color);
            c.restore();
            if(frac&&valid){p.setColor(0xfffff7e0);c.drawCircle(x-2,10.5f,2.1f,p);}
        }
        box(c,-66,-17,132,34,1,glass);
        c.restore();
    }
}

