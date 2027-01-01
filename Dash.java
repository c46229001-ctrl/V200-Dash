package local.v200;

import android.content.Context;
import android.graphics.*;
import android.view.*;
import java.util.*;

/** Landscape instrument pages. Render snapshots are copied on the UI thread. */
public class Dash extends View {
    public int page;
    final LayoutEditor editor=new LayoutEditor(this);
    private final SwitchMeter switchMeter=new SwitchMeter();
    private final EdgeMeter edgeMeter=new EdgeMeter();
    
    private final PanelMeter panelMeter=new PanelMeter();
    private final CounterMeter counterMeter=new CounterMeter();
    private final BarMeter barMeter=new BarMeter();
    private final MultiMeter multiMeter=new MultiMeter();
    private final int touchSlop;
    private final NeedleMotion[] needles=new NeedleMotion[2*GaugeCatalog.COUNT];
    private boolean animating;
    private long frameTime, nextPulse;
    private double travel(int id,double fraction){
        NeedleMotion n=needles[id];
        if(n==null)needles[id]=n=new NeedleMotion();
        double result=n.sample(fraction,frameTime);
        animating|=n.moving();
        return result;
    }
    void face(Canvas c,int id,int style,String name,String unit,int dec,double min,double max,double a,double rpm,boolean load,double high,double low,double travel,double peak){
        if(style>=18)multiMeter.draw(c,style,name,unit,dec,min,max,a,rpm,load,high,low,travel,peak);
        else if(style>=14)barMeter.draw(c,id,style,name,unit,dec,min,max,a,rpm,load,null,travel);
        else if(style>=11&&style<=13)counterMeter.draw(c,style,"Engine","hours",1,0,0,a,Double.NaN,false);
        else if(style>=7)panelMeter.draw(c,style,name,unit,dec,min,max,a,rpm,load,travel);
        else if(style>=5)edgeMeter.draw(c,style,name,unit,dec,min,max,a,rpm,load,travel);
        else switchMeter.draw(c,id,style,name,unit,dec,min,max,a,rpm,load,travel);
    }
    Runnable onResetFuel;
    private LayoutEditor.Tile held;
    private boolean handledHold;
    private final Runnable longPress=()->{
        LayoutEditor.Tile a=held;
        held=null;
        if(a==null||editor.active()||!hasWindowFocus()||!isAttachedToWindow())return;
        handledHold=true;
        performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
        editor.startSelection(a);
    };
    private void cancelHold(){
        if(pressedAverage>=0){pressedAverage=-1;invalidate();}
        if(held!=null)removeCallbacks(longPress);
        held=null;
    }
    @Override protected void onDetachedFromWindow(){cancelHold();super.onDetachedFromWindow();}
    @Override public void onWindowFocusChanged(boolean focus){
        if(!focus)cancelHold();
        super.onWindowFocusChanged(focus);
    }
    private final DashboardPages pages;
    private final double[] v=new double[GaugeCatalog.COUNT], lo=new double[GaugeCatalog.COUNT], hi=new double[GaugeCatalog.COUNT];
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Typeface face=Typeface.create("sans-serif-condensed",Typeface.NORMAL);
    private String status="";
    private float x0,y0;
    private static final int W=0xfffafafa,Y=0xffffff00,G=0xff42ff71,R=0xffff514e,M=0xffb7bec7,B=0xff62caff;
    private static final Shader bezel=new LinearGradient(-94,-93,100,90,
        new int[]{0xfffcfcfc,0xff8c8c8c,0xffffffff,0xff676767,0xfffafafa},null,Shader.TileMode.CLAMP);
    private static final Shader glass=new LinearGradient(0,-85,0,74,
        new int[]{0xff828282,0xff454545,0xff101010,0xff070707},new float[]{0,.29f,.63f,1},Shader.TileMode.CLAMP);
    private static final Shader background=new RadialGradient(415,10,960,0xff363739,0xff101112,Shader.TileMode.CLAMP);
    private static final Shader[] lenses={
        lens(0xffaaaaaa,0xff6a6a6a,0xff272727),lens(0xff266845,0xff103b26,0xff03170e),
        lens(0xffffffff,0xff1aff4d,0xff00742b),lens(0xff82362c,0xff501512,0xff210806),
        lens(0xffffffff,0xffff392b,0xff970503)};
    private static Shader lens(int a,int b,int c){return new RadialGradient(-8,-8,45,new int[]{a,b,c},new float[]{0,.49f,1},Shader.TileMode.CLAMP);}
    public Dash(Context c){
        super(c);
        evAverage=c.getSharedPreferences("dash",0).getInt("evAverageIndex",0);
        average=c.getSharedPreferences("dash",0).getInt("fuelAverageIndex",0);
        touchSlop=ViewConfiguration.get(c).getScaledTouchSlop();
        Arrays.fill(v,Double.NaN);Arrays.fill(lo,Double.POSITIVE_INFINITY);Arrays.fill(hi,Double.NEGATIVE_INFINITY);
        pages=new DashboardPages(this);
        page=pages.restored();
        editor.setPage(page);
        p.setTypeface(face);p.setTextAlign(Paint.Align.CENTER);
        setClickable(true);setContentDescription("V200 dashboard. Swipe left or right to change pages.");
    }
    private final long[] stamp=new long[GaugeCatalog.COUNT],until=new long[GaugeCatalog.COUNT];
    private void pulse(Canvas c,int id,float x,float y,float radius){
        long remaining=until[id]-android.os.SystemClock.uptimeMillis();
        if(remaining<=0||!Double.isFinite(v[id]))return;
        p.setColor(0xff071309);c.drawCircle(x,y,radius+1.2f,p);
        p.setColor(0xff369d50);c.drawCircle(x,y,radius,p);
        nextPulse=Math.min(nextPulse,remaining+1);
    }
    private int average,evAverage;
    private FuelWindow.Reading[] fuelTimes,evTimes;
    private int pressedAverage=-1;
    private int averageAt(LayoutEditor.Tile tile,float x,float y){
        if(tile==null||(tile.id!=GaugeCatalog.FUEL_TIME&&tile.id!=GaugeCatalog.EV_TIME)||tile.style!=24)return -1;
        float scale=200f/(tile.right()-tile.left());
        return MultiMeter.periodAt((x-tile.x)*scale,(y-tile.y)*scale);
    }
    private void chooseAverage(int id,int index){
        boolean ev=id==GaugeCatalog.EV_TIME;
        if(ev)evAverage=index;else average=index;
        getContext().getSharedPreferences("dash",0).edit().putInt(ev?"evAverageIndex":"fuelAverageIndex",index).apply();
        FuelWindow.Reading[] times=ev?evTimes:fuelTimes;
        v[id]=times==null?Double.NaN:times[index].hours;
        lo[id]=Double.POSITIVE_INFINITY;
        hi[id]=Double.NEGATIVE_INFINITY;
        invalidate();
    }
    public void render(double[] values,String s,long[] samples,FuelWindow.Reading[] times,FuelWindow.Reading[] ev){
        fuelTimes=times;
        evTimes=ev;
        values[GaugeCatalog.FUEL_TIME]=times[average].hours;
        values[GaugeCatalog.EV_TIME]=ev[evAverage].hours;
        long t=android.os.SystemClock.uptimeMillis();
        for(int i=0;i<samples.length;i++){
            if(samples[i]>stamp[i])until[i]=t+135;
            stamp[i]=samples[i];
            if(stamp[i]==0)until[i]=0;
        }
        status=s==null?"":s;
        for(int i=0;i<v.length;i++){
            double a=i<values.length?GaugeCatalog.displayValue(i,values[i]):Double.NaN;
            v[i]=a;
            if(!Double.isFinite(a)&&needles[i]!=null)needles[i].reset();
            if(Double.isFinite(a)){lo[i]=Math.min(lo[i],a);hi[i]=Math.max(hi[i],a);}
        }
        invalidate();
    }
    void select(int id){
        for(NeedleMotion n:needles)if(n!=null)n.reset();
        page=id;editor.setPage(page);
        getContext().getSharedPreferences("dash",0).edit().putInt("page",page).apply();
        setContentDescription("V200 "+pages.name(page));invalidate();
    }
    @Override public boolean onTouchEvent(MotionEvent e){
        if(editor.selecting())return editor.selectionTouch(e);
        if(editor.active()){cancelHold();return editor.touch(e);}
        float x=e.getX()*1200/Math.max(1,getWidth()), y=e.getY()*800/Math.max(1,getHeight());
        int touched=pressedAverage;
        LayoutEditor.Tile touchedTile=held;
        switch(e.getActionMasked()){
            case MotionEvent.ACTION_DOWN:
                cancelHold();handledHold=false;x0=x;y0=y;
                held=editor.gaugeAt(x,y);
                pressedAverage=averageAt(held,x,y);
                if(pressedAverage>=0)invalidate();
                else if(held!=null)postDelayed(longPress,ViewConfiguration.getLongPressTimeout());
                break;
            case MotionEvent.ACTION_MOVE:
                if(pressedAverage>=0){
                    if(averageAt(held,x,y)!=pressedAverage)cancelHold();
                }else if(held!=null&&(Math.hypot((x-x0)*getWidth()/1200f,(y-y0)*getHeight()/800f)>touchSlop
                    ||!held.contains(x,y)))cancelHold();
                break;
            case MotionEvent.ACTION_POINTER_DOWN:
            case MotionEvent.ACTION_CANCEL:
                cancelHold();handledHold=true;return true;
            case MotionEvent.ACTION_UP:
                cancelHold();if(handledHold)return true;break;
        }
        if(e.getActionMasked()==MotionEvent.ACTION_UP){
            float dx=x-x0,dy=y-y0;
            if(Math.abs(dx)>60&&Math.abs(dx)>Math.abs(dy))select(pages.next(dx<0?1:-1));
            else if(Math.abs(dx)<25&&Math.abs(dy)<25){
                performClick();
                if(touched>=0&&touchedTile==editor.gaugeAt(x,y)&&touched==averageAt(touchedTile,x,y)){
                    chooseAverage(touchedTile.id,touched);
                    return true;
                }
                if(y<48&&x>=214&&x<325)pages.show();
                else if(y<48&&x>=325&&x<=478)editor.begin();
                else if(y<48&&x>=486)pages.tap(x);
            }
        }
        return true;
    }
    @Override public boolean performClick(){super.performClick();return true;}
    private void txt(Canvas c,String s,float x,float y,float sz,float width,int color){
        p.setColor(color);p.setTextScaleX(1);p.setTextSize(sz);
        p.setTextScaleX(Math.min(1,width/Math.max(1,p.measureText(s))));
        c.drawText(s,x,y,p);p.setTextScaleX(1);
    }
    private static String f(double a,int dec){
        if(!Double.isFinite(a))return "—";
        if(dec==0)return Long.toString(Math.round(a));
        return String.format(Locale.US,"%."+dec+"f",a==0?0:a);
    }
    private void panel(Canvas c,int id,float x,float y,float size){
        LayoutEditor.Tile tile=editor.panel(id,x,y,size);
        if(c!=null)housing(c,tile,size);
    }
    private void housing(Canvas c,LayoutEditor.Tile tile,float size){
        size*=tile.scale;
        c.save();c.translate(tile.x,tile.y);c.scale(size/200,size/200);
        if(tile.style!=0)return;
        p.setColor(0xff030303);c.drawRoundRect(-102,-101,102,103,14,14,p);
        p.setShader(bezel);c.drawRoundRect(-100,-100,100,100,13,13,p);
        p.setShader(null);p.setColor(0xff070707);c.drawRoundRect(-97,-97,97,97,11,11,p);
        p.setShader(glass);c.drawRoundRect(-84,-84,84,89,10,10,p);p.setShader(null);
    }
    private void lamp(Canvas c,float x,float y,float radius,boolean valid,boolean on,boolean red,boolean halo){
        c.save();c.translate(x,y);c.scale(radius/32,radius/32);
        if(halo&&valid&&on){
            for(int r=48;r>=33;r-=3){p.setColor(red?0x18ff2411:0x151aff44);c.drawCircle(0,0,r,p);}
        }
        p.setColor(0xff030303);c.drawCircle(0,0,35,p);
        p.setColor(halo&&valid&&on?(red?0xffff948d:0xff9affae):0xffaeaeae);c.drawCircle(0,0,32,p);
        p.setColor(0xff111111);c.drawCircle(0,0,30,p);p.setColor(W);
        p.setShader(lenses[!valid?0:(red?3:1)+(on?1:0)]);c.drawCircle(0,0,28,p);p.setShader(null);c.restore();
    }
    private void box(Canvas c,int id,int x,int y,int size,String name,String unit,int dec){
        GaugeStyles.Scale range=GaugeStyles.scale(id);
        if(range!=null){
            String title=range.label==null?name:range.label;
            String units=range.unit==null?unit:range.unit;
            LayoutEditor.Tile tile=editor.gauge(id,x,y,size,title);
            editor.configure(tile,units,dec,range.min,range.max);
            if(c==null)return;
            housing(c,tile,size);
            if(drawStyled(c,tile,false))return;
        }else{
            panel(c,id,x,y,size);
            if(c==null)return;
        }
        double a=v[id];boolean ok=Double.isFinite(a);
        int split=name.indexOf('/');
        if(split>=0){
            txt(c,name.substring(0,split),0,-64,28,180,W);
            txt(c,name.substring(split+1),0,-34,28,180,W);
        }else txt(c,name,0,-48,35,171,W);
        boolean contact=id==46;
        int caption=W;
        if(contact||id==49||id==50||id==51||id==57||id==58){
            boolean on=contact?a==4:a==1;
            lamp(c,0,contact?0:9,40,ok,on,false,true);
            unit=!ok?"NO DATA":contact?(on?"CLOSED":a==1?"OPEN":"MIXED"):(on?"Relay ON":"Relay OFF");
            caption=!ok?M:on?G:W;
        }else{
            int color=!ok?M:id==41?R:id==40?G:(id==38||id==39)?(a<0?R:a>0?G:Y):Y;
            if(id==54){unit=ok?(a>0?"Command ON":"Command OFF"):"Command";if(a>0)caption=G;}
            txt(c,f(a,dec)+(id==54&&ok?"%":""),0,split<0?27:33,split<0?83:69,166,color);
        }
        pulse(c,id,88,-88,4.6f);
        txt(c,unit,0,76,split<0?34:28,176,caption);
        c.restore();
    }
    private boolean drawStyled(Canvas c,LayoutEditor.Tile tile,boolean load){
        int style=tile.style,id=tile.id;
        if(style==0)return false;
        if(style==24&&(id==GaugeCatalog.FUEL_TIME||id==GaugeCatalog.EV_TIME)){
            boolean ev=id==GaugeCatalog.EV_TIME;
            int period=ev?evAverage:average;
            FuelWindow.Reading[] times=ev?evTimes:fuelTimes;
            String detail=times==null?"COLLECTING DATA":times[period].detail;
            double left=ev?FuelWindow.usableAh(v[2],v[3]):FuelWindow.litres(v[GaugeCatalog.FUEL_LEVEL]);
            String amount=f(left,1)+(ev?" Ah LEFT":" L LEFT");
            multiMeter.timeLeft(c,ev,v[id],amount,detail,period,held==tile?pressedAverage:-1);
        }else if(style==17&&tile.custom)barMeter.draw(c,id,style,tile.gaugeName,tile.unit,tile.dec,tile.min,tile.max,v[id],v[67],load,tile.limits,Double.NaN);
        else face(c,id,style,tile.gaugeName,tile.unit,tile.dec,tile.min,tile.max,v[id],v[67],load,hi[id],lo[id],
                (style<=10||style>=14&&style<=16||style>=18&&style<=20||style==23)
                    ?travel(id,(v[id]-tile.min)/(tile.max-tile.min)):Double.NaN,
                style>=18&&style<=20&&Double.isFinite(hi[id])
                    ?travel(GaugeCatalog.COUNT+id,(hi[id]-tile.min)/(tile.max-tile.min)):Double.NaN);
        boolean vert=style==5||style==15,horiz=style==6||style==16;
        float dotX=vert?34:horiz?90:65;
        float dotY=horiz?-32:vert?-90:-89;
        pulse(c,id,dotX,dotY,2.8f);
        if(load)pulse(c,67,-dotX,dotY,2.8f);
        c.restore();return true;
    }
    private void gauge(Canvas c,int id,int x,int y,int size,String name,String unit,int dec,int min,int max){
        boolean load=id==21;
        if(load){name="Engine load";unit="%";dec=1;}
        LayoutEditor.Tile tile=editor.gauge(id,x,y,size,name);
        editor.configure(tile,unit,dec,id==17?-10000:min,max);
        if(c==null)return;
        housing(c,tile,size);
        double a=v[id];
        if(drawStyled(c,tile,load))return;
        for(int i=0;i<=20;i++){
            double ang=Math.PI*(1+i/20.0);float u=(float)Math.cos(ang),w=(float)Math.sin(ang);
            p.setColor(W);p.setStrokeWidth(i%5==0?1.5f:.7f);float t=i%5==0?77:81;
            c.drawLine(85*u,85*w,t*u,t*w,p);
            if(i%5==0){
                int num=min<0?(i<=10?min*(10-i)/10:max*(i-10)/10):max*i/20;
                txt(c,tile.custom?DialRange.tick(tile.min,tile.max,i,20):Integer.toString(num),62*u,62*w+4,14,40,W);
            }
        }
        if(Double.isFinite(a)){
            double z=tile.custom?(a-tile.min)/(tile.max-tile.min):min<0?.5+.5*a/(a<0?-min:max):a/max;
            c.save();c.rotate((float)(180*travel(id,z)));
            p.setColor(R);p.setStrokeWidth(4);c.drawLine(-86,0,-47,0,p);
            p.setColor(W);p.setStrokeWidth(2);c.drawLine(-85,0,-47,0,p);c.restore();
        }
        if(load){
            final float valueSize=31f;
            txt(c,"Engine load",0,-31,15,90,W);
            txt(c,Double.isFinite(a)?f(a,1)+"%":"—",0,-2,valueSize,116,Double.isFinite(a)?Y:M);
            txt(c,f(v[67],0)+" RPM",0,30,valueSize,145,Double.isFinite(v[67])?Y:M);
        }else txt(c,name,0,-23,17,103,W);
        pulse(c,id,87,-87,3.2f);
        if(load)pulse(c,67,79,20,3.2f);
        else{
            txt(c,f(a,dec),0,9,35,90,Double.isFinite(a)?Y:M);
            txt(c,unit,0,30,17,140,W);
        }
        txt(c,(load?"Max load  ":"Highest Value  ")+f(hi[id],Math.max(dec,1))+(load?"%":""),0,load?55:52,16,166,W);
        txt(c,(load?"Min load  ":"Lowest Value  ")+f(lo[id],Math.max(dec,1))+(load?"%":""),0,load?75:73,16,166,W);
        c.restore();
    }
    private void pilot(Canvas c,int id,int x,int y,String title){
        if(c==null){
            Canvas scratch=new Canvas();
            editor.pilot(scratch,id,x,y);
            scratch.restore();return;
        }
        double a=v[id];boolean ok=Double.isFinite(a),clutch=id==22,brake=id==GaugeCatalog.BRAKE,red=clutch?a<=.05:brake||id==42||id==44;
        boolean active=clutch||a==1;
        editor.pilot(c,id,x,y);
        // Keep the Drive indicator rim identical in every state.
        lamp(c,x,y,31,ok,active,red,page!=4);
        pulse(c,id,x+30,y-29,4);
        txt(c,title,x,y+58,page==4?21:25,page==4?74:108,!ok?M:active?(red?R:G):W);
        c.restore();
    }
    int[] visibleIds(){return editor.visibleIds();}
    private void drawTiles(Canvas c){
        int[] ids=visibleIds();
        if(ids==null)ids=GaugeCatalog.defaults(page);
        for(int id:ids){
            GaugeCatalog g=GaugeCatalog.find(page,id);
            if(g==null)continue;
            switch(g.kind){
                case GaugeCatalog.BOX:box(c,id,g.x,g.y,g.size,g.name,g.unit,g.dec);break;
                case GaugeCatalog.GAUGE:gauge(c,id,g.x,g.y,g.size,g.name,g.unit,g.dec,g.min,g.max);break;
                case GaugeCatalog.PILOT:pilot(c,id,g.x,g.y,g.name);break;
            }
        }
    }
    // Register geometry and saved settings before the editor places or restores a tile.
    void prepareTiles(){
        drawTiles(null);
    }
    @Override protected void onDraw(Canvas c){
        c.save();c.scale(getWidth()/1200f,getHeight()/800f);
        p.setColor(W);p.setShader(background);c.drawRect(0,0,1200,800,p);p.setShader(null);
        p.setColor(0xff090b0d);c.drawRect(0,0,1200,43,p);
        p.setTextAlign(Paint.Align.LEFT);txt(c,status,14,30,23,194,0xffe2e7eb);p.setTextAlign(Paint.Align.CENTER);
        p.setColor(0xff213745);c.drawRoundRect(217,4,322,39,9,9,p);
        txt(c,"Pages +",269,29,21,96,B);
        float width=714f/pages.columns();
        for(int i=0;i<pages.columns();i++){
            int id=pages.tab(i);
            if(id<0)break;
            float x=486+width*(i+.5f);
            String label=pages.name(id);
            if(label.length()>16)label=label.substring(0,label.offsetByCodePoints(0,Math.min(15,label.codePointCount(0,label.length()))))+"…";
            if(id==page){p.setColor(B);c.drawRect(x-width/2+10,39,x+width/2-10,43,p);}
            txt(c,label,x,29,23,width-14,id==page?B:M);
        }
        editor.setPage(page);
        editor.grid(c);
        frameTime=getDrawingTime();animating=false;nextPulse=Long.MAX_VALUE;
        drawTiles(c);
        if(animating)postInvalidateOnAnimation();
        else if(nextPulse!=Long.MAX_VALUE)postInvalidateDelayed(nextPulse);
        editor.overlay(c,pages.name(page));
        c.restore();
    }
}


