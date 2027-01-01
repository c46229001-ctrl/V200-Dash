package local.v200;

import java.util.ArrayDeque;
import java.util.Locale;

/** Rolling window of measured time. Never bridge a disconnect or count missing samples as EV time. */
final class FuelWindow {
    static final double TANK_L=38.0;
    private final long WINDOW;
    FuelWindow(){this(15);}
    FuelWindow(int minutes){WINDOW=minutes*60000L;}
    private static final class Span {
        final long from,to;
        final double a,b;
        Span(long from,long to,double a,double b){this.from=from;this.to=to;this.a=a;this.b=b;}
        double integral(long start){
            double first=a+(b-a)*(start-from)/(to-from);
            return (first+b)*.5*(to-start);
        }
    }
    private final ArrayDeque<Span> spans=new ArrayDeque<>();
    private long last=-1, duration;
    private double previous=Double.NaN,integral;
    void disconnect(){last=-1;previous=Double.NaN;}
    void sample(long time,Double rate){
        add(time,rate==null||rate<0||rate>3276.7?Double.NaN:rate);
    }
    // The pack reports negative amps during discharge and positive on regeneration.
    void sampleBattery(long time,double rpm,double amps){
        if(rpm!=0||!Double.isFinite(amps)||Math.abs(amps)>400){disconnect();return;}
        add(time,-amps);
    }
    private void add(long time,double next){
        if(time<=last)return;
        
        if(last>=0&&time-last<=V200FuelTotal.MAX_GAP_MS&&Double.isFinite(previous)&&Double.isFinite(next)){
            Span s=new Span(last,time,previous,next);
            spans.addLast(s);duration+=time-last;integral+=s.integral(last);
        }
        last=time;previous=next;trim(time);
    }
    private void trim(long time){
        long cutoff=time-WINDOW;
        while(!spans.isEmpty()&&spans.peekFirst().to<=cutoff){
            Span s=spans.removeFirst();duration-=s.to-s.from;integral-=s.integral(s.from);
        }
        if(spans.isEmpty()){duration=0;integral=0;}
    }
    static final class Reading {
        final double hours;
        final String detail;
        Reading(double h,String line){hours=h;detail=line;}
    }
    static double litres(double percent){
        return percent>=0&&percent<=100?TANK_L*percent/100:Double.NaN;
    }
    private static final int RESERVE_AH=10;
    static double usableAh(double capacity,double remaining){
        if(!(capacity>0&&capacity<=100&&remaining>=0&&remaining<=capacity+0.2))return Double.NaN;
        return Math.max(0,remaining-RESERVE_AH);
    }
    Reading battery(long now,double rpm,double capacity,double remaining){
        trim(now);
        double usable=usableAh(capacity,remaining);
        if(!Double.isFinite(usable))return new Reading(Double.NaN,"WAITING FOR PACK");
        if(usable==0)return new Reading(0,"AT "+RESERVE_AH+" Ah RESERVE");
        if(!Double.isFinite(rpm))return new Reading(Double.NaN,"WAITING FOR RPM");
        if(rpm!=0)return new Reading(Double.NaN,"ENGINE RUNNING");
        return calculate(now,usable,true);
    }
    Reading estimate(long now,double level){
        trim(now);
        if(!Double.isFinite(level)||level<0||level>100)return new Reading(Double.NaN,"WAITING FOR LEVEL");
        if(level==0)return new Reading(0,"TANK READS EMPTY");
        return calculate(now,litres(level),false);
    }
    private Reading calculate(long now,double amount,boolean battery){
        if(last<0||!Double.isFinite(previous)||now-last>V200FuelTotal.MAX_GAP_MS)
            return new Reading(Double.NaN,battery?"WAITING FOR DRAW":"WAITING FOR FLOW");
        long ms=duration;
        double sum=integral;
        Span first=spans.peekFirst();
        if(first!=null&&first.from<now-WINDOW){
            ms-=now-WINDOW-first.from;
            sum+=first.integral(now-WINDOW)-first.integral(first.from);
        }
        if(ms<30000)return new Reading(Double.NaN,"COLLECTING DATA");
        double avg=sum/ms;
        if(avg<1e-8)return new Reading(Double.NaN,battery?"NO NET DRAW":"NO FUEL USE");
        if(amount/avg>=1000)return new Reading(Double.NaN,"VERY LOW USE");
        String label=battery?String.format(Locale.US,"%.1f A  ·  TO %d Ah",avg,RESERVE_AH):String.format(Locale.US,"%.1f min  ·  %.2f L/h",ms/60000.0,avg);
        return new Reading(amount/avg,label);
    }
    static String clock(double hours){
        if(!Double.isFinite(hours)||hours<0)return "--:--";
        long minutes=(long)Math.floor(hours*60+1e-7);
        if(minutes>=60000)return "--:--";
        return String.format(Locale.US,"%02d:%02d",minutes/60,minutes%60);
    }
}
