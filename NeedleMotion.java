package local.v200;

/** Position is a fraction of the dial travel. Telemetry is never interpolated. */
final class NeedleMotion {
    static final long SWEEP_MS=600;
    private double start,target=Double.NaN;
    private long since;
    private boolean moving;
    boolean moving(){return moving;}
    void reset(){target=Double.NaN;moving=false;}

    private double position(long now){
        double t=Math.max(0,Math.min(1,(now-since)/(double)SWEEP_MS));
        if(t>=1)return target;
        return start+(target-start)*t*t*(3-2*t);
    }
    double sample(double fraction,long now){
        if(!Double.isFinite(fraction)){reset();return Double.NaN;}
        double next=Math.max(0,Math.min(1,fraction));
        if(!Double.isFinite(target)){start=target=next;since=now;}
        if(next!=target){
            start=position(now);
            target=next;
            since=now;
        }
        moving=start!=target&&now-since<SWEEP_MS;
        return moving?position(now):target;
    }
}
