package local.v200;
import java.io.*;
import java.util.*;
import java.util.function.LongSupplier;

/** Collect complete ISO-TP messages across bounded read batches, never raw frames. */
public final class V200ResponseCollector {
    public static List<V200Elm.Response> collect(V200Session session,int response,Integer rx,byte[] request,int timeout,int maximum)throws IOException {
        return collect(session,response,rx,request,timeout,maximum,System::nanoTime);
    }
    static List<V200Elm.Response> collect(V200Session session,int response,Integer rx,byte[] request,int timeout,int maximum,LongSupplier clock)throws IOException {
        long start=clock.getAsLong(),budget=Math.max(timeout,1000)*1000000L;
        List<V200Elm.Response> results=new ArrayList<>();Set<Integer> pending=new HashSet<>(),completed=new HashSet<>();
        for(int batch=0;batch<8;batch++){
            long remaining=budget-(clock.getAsLong()-start);
            if(remaining<=0)break;
            int wait=batch==0?timeout:(int)Math.min(75,(remaining+999999)/1000000);
            V200Diagnostics.ReadResult read=session.read(batch==0?Math.min(64,maximum+1):maximum,wait);
            for(V200Diagnostics.Message m:read.messages){
                byte[] d=m.data();if(m.protocol!=6 || d.length<4 || d[0]!=0 || d[1]!=0)continue;
                int id=((d[2]&255)<<8)|(d[3]&255);
                if((rx!=null && id!=rx) || (response==-2?(id<0x7e8 || id>0x7ef):id!=response) || completed.contains(id))continue;
                // Captured V200 status-2 records contain only a response address.
                // They are progress notifications, never PID bytes or CAN frames.
                if(m.rxStatus==2){pending.add(id);continue;}
                if(m.rxStatus!=0 || d.length<5)continue;
                int end=m.extraDataIndex==0?d.length:m.extraDataIndex;if(end<5)continue;
                int service=request[0]&255;
                if((d[4]&255)==0x7f){
                    if(end<7 || (d[5]&255)!=service)continue;
                    if((d[6]&255)==0x78){pending.add(id);continue;}
                }else{
                    if((d[4]&255)!=((service+0x40)&255))continue;
                    int echo=(service==0x22 || service==2)?2:(service==1 || service==9 || service==0x21)?1:0;
                    if(request.length<1+echo || end<5+echo)continue;
                    boolean same=true;for(int i=0;i<echo;i++)if(d[5+i]!=request[1+i])same=false;if(!same)continue;
                }
                results.add(new V200Elm.Response(id,Arrays.copyOfRange(d,4,end)));pending.remove(id);completed.add(id);
                if(results.size()>=maximum)return results;
            }
            // Do not lengthen every silent PID query. Only observed progress
            // merits another read; neither a marker nor NRC 78 extends the deadline.
            if(pending.isEmpty())break;
        }
        return results;
    }
}

