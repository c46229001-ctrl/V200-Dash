package local.v200;

import java.util.*;

/** Largest common long edge in an ordered layout of rows or columns. */
final class AutoSize {
    static final float GAP=8, LEFT=6, TOP=52, WIDTH=1188;
    static final class Box {
        final float w,h;
        float x,y,scale;
        Box(float w,float h){this.w=w;this.h=h;}
        float ratio(boolean vertical){return (vertical?h:w)/Math.max(w,h);}
    }
    private final Box[] boxes;
    private final float[] cost;
    private final int[] start,penalty;
    private final float[] thickness;
    private AutoSize(Box[] b){
        boxes=b;
        int n=b.length+1;
        cost=new float[n];start=new int[n];penalty=new int[n];thickness=new float[n];
    }
    // For each prefix, find the least total cross-axis space, preferring balanced lines.
    private float pack(float size,boolean vertical,float length){
        for(int end=1;end<=boxes.length;end++){
            cost[end]=Float.POSITIVE_INFINITY;
            float used=-GAP,depth=0;
            for(int i=end-1;i>=0;i--){
                used+=GAP+size*boxes[i].ratio(vertical);
                if(used>length+.001f)break;
                depth=Math.max(depth,size*boxes[i].ratio(!vertical));
                float sum=cost[i]+depth+(i==0?0:GAP);
                int balance=penalty[i]+(end-i)*(end-i);
                if(sum<cost[end]||(sum==cost[end]&&balance<penalty[end])){
                    cost[end]=sum;penalty[end]=balance;start[end]=i;thickness[end]=depth;
                }
            }
        }
        return cost[boxes.length];
    }
    private void arrange(float size,boolean vertical,float length,float across){
        float used=pack(size,vertical,length);
        int lines=0;
        for(int end=boxes.length;end>0;end=start[end])lines++;
        float free=(across-used)/lines;
        float edge=across-free/2;
        for(int end=boxes.length;end>0;end=start[end]){
            int first=start[end];
            float total=-GAP;
            for(int i=first;i<end;i++)total+=GAP+size*boxes[i].ratio(vertical);
            float extra=(length-total)/(end-first),cursor=extra/2;
            for(int i=first;i<end;i++){
                Box b=boxes[i];
                float span=size*b.ratio(vertical);
                float along=cursor+span/2,cross=edge-thickness[end]/2;
                b.x=LEFT+(vertical?cross:along);
                b.y=TOP+(vertical?along:cross);
                b.scale=size/Math.max(b.w,b.h);
                cursor+=span+GAP+extra;
            }
            edge-=thickness[end]+GAP+free;
        }
    }
    static int fit(Box[] tiles,Box[] lights,float bottom){
        if(tiles.length==0)return 0;
        AutoSize layout=new AutoSize(tiles);
        float height=bottom-TOP,lightW=0,lightH=0;
        for(Box light:lights){
            lightW=Math.max(lightW,light.w);lightH=Math.max(lightH,light.h);
        }
        int best=0;
        boolean columns=false,rail=true;
        for(int direction=0;direction<(lights.length==0?1:2);direction++){
            boolean right=direction==0;
            float w=WIDTH-(right&&lights.length>0?lightW+GAP:0);
            float h=height-(!right?lightH+GAP:0);
            for(int axis=0;axis<2;axis++){
                boolean vertical=axis==1;
                int low=best,high=(int)Math.max(w,h);
                while(low<high){
                    int mid=(low+high+1)/2;
                    if(layout.pack(mid,vertical,vertical?h:w)<=(vertical?w:h)+.001f)low=mid;
                    else high=mid-1;
                }
                if(low>best){best=low;columns=vertical;rail=right;}
            }
        }
        if(best<88)return 0;
        float w=WIDTH,h=height;
        if(lights.length>0){
            float along=rail?height:WIDTH;
            float depth=rail?lightW:lightH;
            // Give the lamps unused space without reducing the chosen gauge size.
            float available=rail?WIDTH:height;
            int lo=(int)depth,hi=(int)(available-GAP);
            while(lo<hi){
                int mid=(lo+hi+1)/2;
                float a=rail?WIDTH-GAP-mid:WIDTH,b=rail?height:height-GAP-mid;
                if(layout.pack(best,columns,columns?b:a)<=(columns?a:b)+.001f)lo=mid;
                else hi=mid-1;
            }
            float sum=0;
            for(Box b:lights)sum+=rail?b.h:b.w;
            float scale=Math.min(lo/depth,(along-lights.length*GAP)/sum);
            float strip=scale*depth,space=(along-scale*sum)/lights.length;
            float at=space/2;
            for(Box b:lights){
                float span=scale*(rail?b.h:b.w);
                b.scale=scale;
                b.x=LEFT+(rail?WIDTH-strip/2:at+span/2);
                b.y=TOP+(rail?at+span/2:height-strip/2);
                at+=span+space;
            }
            if(rail)w-=strip+GAP;else h-=strip+GAP;
        }
        layout.arrange(best,columns,columns?h:w,columns?w:h);
        return best;
    }
}
