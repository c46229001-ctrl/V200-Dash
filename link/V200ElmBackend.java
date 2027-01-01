package local.v200;
import java.io.*;
import java.util.*;

/** Direct session-backed CAN 11-bit backend. No server or external bridge.
 * Standard OBD mapping plus explicit Outlander read-data routes.
 */
public final class V200ElmBackend implements V200Elm.Backend {
    private final V200Session session;

    private final V200NoDataBackoff noData=new V200NoDataBackoff();
    private int currentProtocol=0,channel=0x56320000;
    private final List<Integer> filters=new ArrayList<>();
    private final LinkedHashMap<Integer,Integer> active=new LinkedHashMap<>();
    private boolean clean;
    private long nextStart;
    private int interval=100,minimumPause;
    long slept;
    boolean deferred;
    void setPace(int millis,int pause){
        interval=Math.max(0,Math.min(PagePace.MAX_MS,millis));
        minimumPause=Math.max(0,Math.min(PagePace.MAX_MS,pause));
        slept=0;deferred=false;
    }
    private void pace(int n){
        long t=android.os.SystemClock.elapsedRealtime();
        long delay=PagePace.waitMillis(nextStart,t,minimumPause);
        if(delay>0){slept+=delay;android.os.SystemClock.sleep(delay);}
        long now=android.os.SystemClock.elapsedRealtime();
        nextStart=Math.max(nextStart,now-Math.min(55,interval*n/5))+(long)interval*n;
    }
    synchronized byte[][] group(List<int[]> rows,boolean bluetooth)throws IOException{
        int n=rows.size();
        if(n<2||n>3)throw new IOException("Group size");
        int[] rx=new int[n];byte[][] out=new byte[n][];
        List<V200Diagnostics.Message> msgs=new ArrayList<>();
        Set<Integer> unique=new HashSet<>();
        for(int j=0;j<n;j++){
            int h=rows.get(j)[0],pid=rows.get(j)[1];
            byte[] q={(byte)(pid>>8),(byte)pid};
            V200ReadPolicy.check(q,50,1);
            if(h==0x7df||(q[0]!=0x21&&pid!=0x0104&&pid!=0x010c))throw new IOException("Invalid group");
            rx[j]=route(h,null,q);
            if(!unique.add(rx[j]))throw new IOException("Repeated ECU");
            byte[] d=Arrays.copyOf(address(h),6);d[4]=q[0];d[5]=q[1];
            msgs.add(new V200Diagnostics.Message(6,0,0x40,0,0,d));
        }
        for(int j=0;j<n;j++)configure(6,rows.get(j)[0],rx[j]);
        if(!clean)session.clearReceive();
        clean=false;pace(n);
        long start=android.os.SystemClock.elapsedRealtime();
        boolean frontGen=n==3&&rx[0]==0x756&&rx[1]==0x73d&&rx[2]==0x7e8;
        int records=bluetooth?DriveRounds.records(rows):0;
        boolean drive=records>0;
        boolean shafts=frontGen||(n==3&&rx[0]==0x756&&rx[1]==0x7e8&&rx[2]==0x754);
        // Avoid overlapping the two long motor replies. The short engine
        // query runs between them. Responses still require exact ECU and PID.
        boolean generator=n==2&&rx[0]==0x7ea&&rx[1]==0x73d;
        if(drive&&frontGen){
            // Put short RPM between long replies in a single Bluetooth write.
            session.write(Arrays.asList(msgs.get(0),msgs.get(2),msgs.get(1)),200);
        }else if(shafts){
            session.write(Collections.singletonList(msgs.get(0)),200);
            long delay=44-(android.os.SystemClock.elapsedRealtime()-start);
            if(delay>0)android.os.SystemClock.sleep(delay);
            session.write(Collections.singletonList(msgs.get(frontGen?2:1)),200);
            delay=120-(android.os.SystemClock.elapsedRealtime()-start);
            if(delay>0)android.os.SystemClock.sleep(delay);
            session.write(Collections.singletonList(msgs.get(frontGen?1:2)),200);
        }else session.write(msgs,200);
        int received=0;
        for(int attempt=0;attempt<4 && received<n;attempt++){
            // Two motor transfers plus the engine reply produce up to eight
            // adapter records including progress. Clutch and generator use six.
            int count=drive?records:shafts?8:generator?6:2*n;
            if(attempt>0&&(drive||shafts||generator))count=1;
            V200Diagnostics.ReadResult block=session.read(count,attempt==0?(drive?220:shafts||generator?125:76):65);
            for(V200Diagnostics.Message m:block.messages){
                byte[] d=m.data();int end=m.extraDataIndex==0?d.length:m.extraDataIndex;
                if(m.protocol!=6||m.rxStatus!=0||end<=6||d[0]!=0||d[1]!=0)continue;
                int id=(d[2]&255)*256+(d[3]&255);
                for(int j=0;j<n;j++){
                    int pid=rows.get(j)[1];
                    if(id==rx[j]&&out[j]==null&&(d[4]&255)==64+(pid>>8)&&(d[5]&255)==(pid&255)){
                        out[j]=Arrays.copyOfRange(d,6,end);received++;
                    }
                }
            }
            if((attempt>0&&block.messages.isEmpty())||android.os.SystemClock.elapsedRealtime()-start>450)break;
        }
        clean=received==n;
        if(!clean)android.util.Log.w("VGroup","received="+received+"/"+n);
        return out;
    }
    void pageChanged()throws IOException{removeFilters();}
    private void drop(int rx)throws IOException{
        Integer id=active.get(rx);
        if(id!=null){session.stopFilter(id);active.remove(rx);filters.remove(id);clean=false;}
    }
    private int routeHeader=-1,routeResponse=-1;
    private boolean engineRpmKnown,engineStopped;
    public V200ElmBackend(V200Session session){if(session==null)throw new IllegalArgumentException();this.session=session;}
    // Deliberate vehicle-specific restriction, enforced below the ELM parser too.
    public boolean supportsProtocol(int p){return p==6;}
    private void ready()throws IOException{if(session.state()==V200Session.State.NEW)session.open(2);
        if(session.state()!=V200Session.State.READY && session.state()!=V200Session.State.CONNECTED)throw new IOException("V200 session unavailable");}
    private void configure(int p,int header,int response)throws IOException{
        if(!supportsProtocol(p))throw new IOException("Unsupported ELM protocol");ready();
        if(session.state()!=V200Session.State.CONNECTED)session.connect(++channel,6,0,500000);
        if(response<0)throw new IOException("Exact response required");
        if(header==0x7df)drop(0x7ea);
        if(!active.containsKey(response)){
            if(active.size()>=6)drop(active.keySet().iterator().next());
            int id=session.startFilter(3,message(-1),message(response),message(header==0x7df?response-8:header));
            active.put(response,id);filters.add(id);clean=false;
        }
        routeHeader=header;routeResponse=response;
        currentProtocol=p;
    }
    // J2534-1 7.2.9: filter records share TxFlags/DataSize and use an exact
    // four-byte mask. Padding must apply to automatic FC, not only WRITE.
    // Exp6 mixed 0/0/0x40; exp7 used 0/0/0. Neither completed a BMU reply.
    // Consistent padding is an offline candidate, not hardware validation.
    private static V200Diagnostics.Message message(int id){return new V200Diagnostics.Message(6,0,0x40,0,0,address(id));}
    private static byte[] address(int id){return new byte[]{(byte)(id>>>24),(byte)(id>>>16),(byte)(id>>>8),(byte)id};}
    public synchronized List<V200Elm.Response> query(int protocol,int header,Integer receiveId,byte[] request,int timeout,int maximum)throws IOException{
        V200ReadPolicy.check(request,timeout,maximum);
        int response=route(header,receiveId,request);
        if(!supportsProtocol(protocol))throw new IOException("Unsupported ELM protocol");
        // Last boundary guard, including legacy protocol-discovery/fallback callers.
        if(request.length==2 && request[0]==1 && request[1]==13){
            V200Trace.log("SPEED POLL excluded before adapter I/O");return Collections.emptyList();
        }
        ready();
        int service=request[0]&255;
        boolean backoffEligible=service==1 || service==0x21 || service==0x22;
        String pollKey=V200NoDataBackoff.key(protocol,header,receiveId,request,timeout);
        if(backoffEligible && noData.skip(pollKey)){
            deferred=true;
            V200Trace.log("POLL BACKOFF tx="+Integer.toHexString(header)+" request="+Arrays.toString(request)+" retryWithin=60s");
            return Collections.emptyList();
        }
        // One request in flight. Pace starts rather than delaying after every reply.
        configure(protocol,header,response==-2 && receiveId!=null?receiveId:response);
        try {
        if(!clean)session.clearReceive();
        clean=false;
        pace(1);
        byte[] data=Arrays.copyOf(address(header),4+request.length);System.arraycopy(request,0,data,4,request.length);
        // ISO15765_FRAME_PAD. This is a protocol flag, not an ELM presentation setting.
        if(session.write(Collections.singletonList(new V200Diagnostics.Message(6,0,0x40,0,0,data)),timeout)!=1)throw new IOException("Request not sent");
        List<V200Elm.Response> result=V200ResponseCollector.collect(session,response,receiveId,request,timeout,maximum);

        if((header==0x7df || header==0x7e0) && request.length==2 && service==1 && (request[1]&255)==12){
            for(V200Elm.Response item:result){
                byte[] d=item.data();
                if(d.length>=4 && (d[0]&255)==0x41 && (d[1]&255)==12){
                    boolean stopped=d[2]==0 && d[3]==0;
                    if(engineRpmKnown && engineStopped && !stopped)noData.clear();
                    engineRpmKnown=true;engineStopped=stopped;break;
                }
            }
        }
        clean=result.size()==1&&result.get(0).data().length>request.length&&header!=0x7df;
        if(backoffEligible)noData.completed(pollKey,result.isEmpty());
        return result;
        }finally{
            if(session.state()!=V200Session.State.CONNECTED)clean=false;
        }
    }
    public synchronized int voltageMillivolts()throws IOException{ready();return session.batteryMillivolts();}
    public boolean supportsRawCan(){return false;}
    public synchronized List<V200Elm.Response> queryCan(int p,int h,Integer rx,byte[] request,int timeout,int max,boolean caf,boolean cfc)throws IOException{
        if(!caf || !cfc)throw new IOException("Raw CAN disabled pending bench validation");
        return query(p,h,rx,request,timeout,max);
    }
    private static int route(int header,Integer rx,byte[] request)throws IOException{
        if(request.length==0)throw new IOException("Empty diagnostic request");
        int response=OutlanderRouting.response(header,request);
        if(response==-1 || (rx!=null && !matches(rx,response,null)))throw new IOException("Unsupported diagnostic route");
        return response;
    }
    private static boolean matches(int id,int response,Integer rx){return (rx==null || rx==id) && (response==-2?id>=0x7e8 && id<=0x7ef:id==response);}
    private void removeFilters()throws IOException{
        clean=false;active.clear();
        while(!filters.isEmpty()){session.stopFilter(filters.get(0));filters.remove(0);}
    }
    public synchronized void disconnect()throws IOException{

        engineRpmKnown=false;engineStopped=false;

        noData.clear();
        if(session.state()==V200Session.State.FAILED)throw new IOException("V200 session failed; close transport before reconnecting");
        if(session.state()==V200Session.State.CONNECTED){removeFilters();session.disconnect();}currentProtocol=0;filters.clear();routeHeader=-1;routeResponse=-1;
    }
    public synchronized void close()throws IOException{disconnect();session.close();}
}

