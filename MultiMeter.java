package local.v200;
import android.graphics.*;
import java.util.Locale;

final class MultiMeter {
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final EdgeMeter led=new EdgeMeter();
    private static final int W=0xfff1edde,G=0xff59ecc1,A=0xffffc35b,R=0xffff3829;
    private final Shader metal=new LinearGradient(-100,-90,80,95,new int[]{0xff85878a,0xff34383b,0xff090b0c,0xff454849},null,Shader.TileMode.CLAMP);
    MultiMeter(){p.setTypeface(Typeface.create("sans-serif-condensed",Typeface.BOLD));p.setTextAlign(Paint.Align.CENTER);}
    private void box(Canvas c,float x,float y,float w,float h,float r,int color){
        p.setColor(color);c.drawRoundRect(x,y,x+w,y+h,r,r,p);
    }
    private void label(Canvas c,String s,float x,float y,float size,float width,int color){
        p.setTextSize(size);p.setColor(color);p.setTextScaleX(Math.min(1,width/Math.max(1,p.measureText(s))));
        c.drawText(s,x,y-(p.ascent()+p.descent())*.5f,p);p.setTextScaleX(1);
    }
    private void row(Canvas c,double v,float x,float y,float scale,int dec){
        c.save();c.translate(x,y);c.scale(scale,scale);led.readout(c,v,dec,0);c.restore();
    }
    private int mark(int index,int steps,double q,double travel,boolean alt){
        int off=0xff293032;
        if(!Double.isFinite(q))return off;
        int end=(int)Math.round((Double.isFinite(travel)?travel:q)*steps);
        if(index>end)return off;
        double f=index/(double)steps;
        return alt?A:f>.89?R:f>.72?A:G;
    }
    private String num(double v,int dec){return Double.isFinite(v)?String.format(Locale.US,"%."+dec+"f",v):"—";}
    private String tick(double min,double max,int i){return DialRange.tick(min,max,i,4);}
    private void frame(Canvas c){
        p.setShader(metal);box(c,-99,-99,198,198,10,W);p.setShader(null);
        box(c,-96,-96,192,192,8,0xff080909);box(c,-91,-91,182,182,6,0xff151a1e);
        for(int x=-86;x<=86;x+=172)for(int y=-86;y<=86;y+=172){
            box(c,x-5,y-5,10,10,5,0xff4b4e50);box(c,x-4,y-4,8,8,4,0xff0a0b0c);box(c,x-3,y-.6f,6,1.2f,0,0xff747578);
        }
    }
    private static final String[] PERIODS={"15m","45m","90m"};
    private static final int PITCH=52, ROW=57;
    static int periodAt(float x,float y){
        if(Math.abs(y-ROW)>22||Math.abs(x)>PITCH*1.5f)return -1;
        return Math.min(2,(int)(x/PITCH+1.5f));
    }
    void timeLeft(Canvas c,boolean ev,double hours,String amount,String detail,int selected,int pressed){
        frame(c);
        label(c,ev?"EV TIME LEFT":"FUEL TIME LEFT",0,-76,17,148,W);
        box(c,-85,-60,170,144,5,0xff05090a);
        box(c,-81,-56,162,136,3,0xffaec5a6);
        label(c,FuelWindow.clock(hours),0,-34,41,150,0xff1d3127);
        label(c,"HOURS    :    MINUTES",0,-10,10,144,0xff203329);
        label(c,amount,0,7,20,150,0xff13291e);
        label(c,detail,0,26,13,151,0xff203329);
        int active=pressed>=0?pressed:selected;
        for(int i=0;i<3;i++){
            float x=(i-1)*PITCH;
            boolean on=i==active;
            box(c,x-24,ROW-17,48,34,3,on?Color.BLACK:0xff536850);
            if(!on)box(c,x-23,ROW-16,46,32,2,0xffaec5a6);
            label(c,PERIODS[i],x,ROW,17,43,on?0xffaec5a6:0xff1d3127);
        }
    }
    void draw(Canvas c,int style,String name,String unit,int dec,double min,double max,double value,double rpm,boolean load,double high,double low,double currentTravel,double peakTravel){
        double q=DialRange.fraction(value,min,max),peak=DialRange.fraction(high,min,max);
        frame(c);
        String title=name.toUpperCase(Locale.US),units=unit+(load?"   "+num(rpm,0)+" RPM":"");
        if(style==18){
            for(int k=0;k<=72;k++){
                c.save();c.rotate(-132+264*k/72f);
                box(c,-1.85f,-85,3.7f,12,.6f,mark(k,72,q,currentTravel,false));
                box(c,-1.55f,-70,3.1f,7,.4f,mark(k,72,peak,peakTravel,true));c.restore();
            }
            for(int i=0;i<=4;i++){
                double a=Math.toRadians(-132+66*i);
                label(c,tick(min,max,i),54*(float)Math.sin(a),-54*(float)Math.cos(a),9,24,W);
            }
            label(c,title,0,-23,11,70,W);row(c,value,0,1,1.25f,dec);label(c,units,0,29,13,82,W);label(c,"INNER  ·  HIGH",0,72,10,87,A);
            return;
        }
        label(c,title,0,-76,14,139,W);
        if(style==19||style==20||style==23){
            boolean gate=style==23;
            if(style!=20){
                for(int k=0;k<=38;k++){
                    float y=34-k*2.45f;
                    box(c,gate?-57:-41,y,gate?51:25,1.95f,.4f,mark(k,38,q,currentTravel,false));
                    if(!gate)box(c,16,y,25,1.95f,.4f,mark(k,38,peak,peakTravel,true));
                }
                for(int i=0;i<=4;i++)label(c,tick(min,max,i),gate?20:0,35-i*23.3f,10,29,W);
                if(gate){
                    if(Double.isFinite(q))box(c,-64,33-93*(float)Math.max(0,Math.min(1,q)),64,4,1,W);
                    label(c,"LEVEL",53,-11,10,32,W);
                }else{label(c,"NOW",-29,47,9,32,G);label(c,"HIGH",29,47,9,32,A);}
            }else{
                for(int k=0;k<=47;k++){
                    float x=-73+k*3.05f;
                    box(c,x,-41,2.3f,19,.5f,mark(k,47,q,currentTravel,false));box(c,x,2,2.3f,19,.5f,mark(k,47,peak,peakTravel,true));
                }
                for(int i=0;i<=4;i++)label(c,tick(min,max,i),-72+i*36,-10,10,32,W);
                label(c,"NOW",0,-53,9,50,G);label(c,"HIGH",0,34,9,50,A);
            }
            row(c,value,-19,68,1.24f,dec);label(c,units,48,68,13,49,W);
        }else{
            if(style==24){
                box(c,-83,-57,166,97,4,0xff05090a);box(c,-79,-53,158,89,3,0xffaec5a6);
                label(c,num(value,dec),0,-22,48,144,0xff1d3127);
                label(c,"LO  "+num(low,dec)+"     HI  "+num(high,dec),0,19,13,146,0xff203329);
            }else{
                boolean three=style==22;
                for(int i=0;i<(three?3:2);i++){
                    float y=three?-43+i*44:-32+i*61;
                    label(c,i==0?"NOW":i==1?"HIGH":"LOW",-57,y,11,39,i==0?W:i==1?A:G);
                    row(c,i==0?value:i==1?high:low,23,y,three?1.44f:1.6f,dec);
                }
            }
            label(c,units,0,style==24?61:76,14,124,W);
        }
    }
}

