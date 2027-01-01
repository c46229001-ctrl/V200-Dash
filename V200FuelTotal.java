package local.v200;
/** Page-independent integration. Times are monotonic milliseconds, rates litres/hour. */
public final class V200FuelTotal {
    public static final long MAX_GAP_MS=10000;
    private double litres, estimatedLitres;
    private long unknownMs, last=-1;
    private Double previous;
    private boolean estimated;
    public V200FuelTotal(double litres,double estimatedLitres,long unknownMs){
        if(!Double.isFinite(litres)||!Double.isFinite(estimatedLitres)||litres<0||estimatedLitres<0||estimatedLitres>litres||unknownMs<0)
            throw new IllegalArgumentException("Invalid saved fuel total");
        this.litres=litres;this.estimatedLitres=estimatedLitres;this.unknownMs=unknownMs;
    }
    public synchronized void sample(long now,Double lph,boolean estimate){
        if(lph!=null && (!Double.isFinite(lph)||lph<0||lph>3276.7))lph=null;
        if(last>=0 && now<=last)return; // duplicate/out-of-order samples cannot add fuel
        if(last>=0){long dt=now-last;
            if(dt<=MAX_GAP_MS && previous!=null && lph!=null && estimated==estimate){
                double volume=(previous+lph)*0.5*dt/3600000.0;
                litres+=volume;if(estimate)estimatedLitres+=volume;
            }else unknownMs+=dt;
        }
        last=now;previous=lph;estimated=estimate;
    }
    public synchronized void disconnect(){last=-1;previous=null;}
    public synchronized Double rate(long now){return last>=0 && now>=last && now-last<=MAX_GAP_MS?previous:null;}
    public synchronized double litres(){return litres;}
    public synchronized double estimatedLitres(){return estimatedLitres;}
    public synchronized long unknownMs(){return unknownMs;}
    public synchronized boolean estimated(){return estimated;}
}

