package local.v200;

/** One unconstrained drag axis, or a single proportional resize with two possible guides. */
final class LayoutSnap {
    static final int STEP=40;
    static final float NEAR=8,GRID_NEAR=5;
    float xLine=Float.NaN,yLine=Float.NaN;
    private float wanted,low,high,best,distance;
    private int rank;

    void begin(float wanted,float low,float high){
        this.wanted=wanted;this.low=low;this.high=high;
        best=Math.max(low,Math.min(high,wanted));
        distance=Float.POSITIVE_INFINITY;rank=0;
        xLine=yLine=Float.NaN;
    }
    float result(){return best;}
    // The moving point has coordinate origin + factor * (center or scale).
    private void offer(boolean x,float origin,float factor,float line,int priority,float sensitivity){
        float candidate=(line-origin)/factor;
        if(candidate<low||candidate>high)return;
        float delta=Math.abs(candidate-wanted)*sensitivity;
        if(delta>(priority==1?GRID_NEAR:NEAR))return;
        if(priority<rank)return;
        if(priority==rank&&delta>=distance-.001f){
            if(Math.abs(candidate-best)*sensitivity<.01f){
                if(x&&Float.isNaN(xLine))xLine=line;
                if(!x&&Float.isNaN(yLine))yLine=line;
            }
            return;
        }
        rank=priority;distance=delta;best=candidate;
        xLine=x?line:Float.NaN;yLine=x?Float.NaN:line;
    }
    void grid(boolean x,float origin,float factor,float sensitivity){
        float line=Math.round((origin+factor*wanted)/STEP)*STEP;
        offer(x,origin,factor,line,1,sensitivity);
    }
    void align(boolean x,float offset,float target){
        offer(x,offset,1,target,2,1);
    }
    void resize(boolean x,float anchor,float factor,float target,float sensitivity){
        offer(x,anchor,factor,target,2,sensitivity);
    }
}
