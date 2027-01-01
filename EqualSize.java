package local.v200;

import java.util.Arrays;
import java.util.Comparator;

/** Fit a common long edge while keeping the current left/right and top/bottom order. */
final class EqualSize {
    static final class Box {
        final float[] center,extent,result;
        final boolean fixed;
        Box(float x,float y,float width,float height,boolean fixed){
            this.fixed=fixed;
            center=new float[]{x,y};
            result=center.clone();
            float divisor=fixed?1:Math.max(width,height);
            extent=new float[]{width/divisor,height/divisor};
        }
        float half(int axis,float side){return extent[axis]*(fixed?1:side)*.5f;}
    }
    private final Box[][] order;
    private final float bottom;
    EqualSize(Box[] boxes,float bottom){
        this.bottom=bottom;
        order=new Box[][]{boxes.clone(),boxes.clone()};
        Arrays.sort(order[0],Comparator.comparingDouble(b->b.center[0]));
        Arrays.sort(order[1],Comparator.comparingDouble(b->b.center[1]));
    }
    private boolean separate(Box a,Box b,int axis,float side){
        if(a.fixed&&b.fixed)return false;
        float dx=Math.abs(a.center[0]-b.center[0])/(a.half(0,side)+b.half(0,side)+8);
        float dy=Math.abs(a.center[1]-b.center[1])/(a.half(1,side)+b.half(1,side)+8);
        return axis==(dx>=dy?0:1);
    }
    private boolean axis(int axis,float side){
        Box[] list=order[axis];
        float[] limit=new float[list.length];
        // Reserve room for later neighbors, then move each center only as far as needed.
        for(int i=list.length-1;i>=0;i--){
            Box a=list[i];
            float half=a.half(axis,side);
            float high=(axis==0?1194:bottom)-half;
            for(int j=i+1;j<list.length;j++){
                Box b=list[j];
                if(separate(a,b,axis,side))high=Math.min(high,limit[j]-half-b.half(axis,side)-8);
            }
            if(a.fixed&&high<a.center[axis]-.01f)return false;
            limit[i]=a.fixed?a.center[axis]:high;
        }
        for(int i=0;i<list.length;i++){
            Box a=list[i];
            float half=a.half(axis,side);
            float low=(axis==0?6:52)+half;
            for(int j=0;j<i;j++){
                Box b=list[j];
                if(separate(a,b,axis,side))low=Math.max(low,b.result[axis]+half+b.half(axis,side)+8);
            }
            if(low>limit[i]+.01f)return false;
            a.result[axis]=Math.min(limit[i],Math.max(low,a.center[axis]));
        }
        return true;
    }
    private boolean fits(float side){return axis(0,side)&&axis(1,side);}
    float fit(float requested){
        if(fits(requested))return requested;
        for(int side=(int)Math.floor(requested);side>=88;side--)
            if(fits(side))return side;
        return 0;
    }
}
