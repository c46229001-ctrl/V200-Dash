package local.v200;

import android.app.*;
import android.bluetooth.*;
import android.content.*;
import android.os.*;
import android.util.Log;
import android.view.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;

/** Owns the only V200 connection, independently of the visible activity. */
public final class DashService extends Service {
    private static final ExecutorService IO=Executors.newSingleThreadExecutor();
    // Publish page and layout together. The UI never mutates a published array.
    private static final class Selection {
        final int page;
        final int[] ids;
        Selection(int page,int[] ids){this.page=page;this.ids=ids;}
    }
    private volatile Selection selection;
    private volatile Dash dash;
    private volatile int epoch;
    private volatile boolean reset;
    private SharedPreferences saved;
    private final FuelWindow[] windows={new FuelWindow(15),new FuelWindow(45),new FuelWindow(90)};
    private final FuelWindow[] batteryWindows={new FuelWindow(15),new FuelWindow(45),new FuelWindow(90)};
    private final Handler ui=new Handler(Looper.getMainLooper());

    final class LocalBinder extends Binder {
        DashService service(){return DashService.this;}
    }
    private final LocalBinder binder=new LocalBinder();
    private boolean reading;
    private static final String CHANNEL="vehicle_readings";
    private final BroadcastReceiver screen=new BroadcastReceiver(){
        @Override public void onReceive(Context c,Intent intent){
            updateScreen(getSystemService(PowerManager.class).isInteractive());
        }
    };
    @Override public void onCreate(){
        super.onCreate();
        saved=getSharedPreferences("meters",0);
        int page=getSharedPreferences("dash",0).getInt("page",0);
        selection=new Selection(page,LayoutEditor.savedIds(this,page));
        NotificationChannel channel=new NotificationChannel(CHANNEL,"Dashboard connection",NotificationManager.IMPORTANCE_LOW);
        channel.setShowBadge(false);
        getSystemService(NotificationManager.class).createNotificationChannel(channel);
        IntentFilter filter=new IntentFilter(Intent.ACTION_SCREEN_ON);
        filter.addAction(Intent.ACTION_SCREEN_OFF);
        registerReceiver(screen,filter);
        boolean awake=getSystemService(PowerManager.class).isInteractive();
        startForeground(1,notification(awake));
        updateScreen(awake);
    }
    private Notification notification(boolean awake){
        Intent open=Intent.makeMainActivity(new ComponentName(this,Main.class));
        PendingIntent tap=PendingIntent.getActivity(this,0,open,PendingIntent.FLAG_IMMUTABLE);
        return new Notification.Builder(this,CHANNEL)
            .setSmallIcon(getApplicationInfo().icon).setContentTitle("V200 Dash")
            .setContentText(awake?"Monitoring the V200 · Tap to open":"Readings paused while the screen is off")
            .setContentIntent(tap).setOnlyAlertOnce(true).setShowWhen(false).setOngoing(true).build();
    }
    private void updateScreen(boolean awake){
        if(awake==reading)return;
        reading=awake;
        int id=++epoch;
        getSystemService(NotificationManager.class).notify(1,notification(awake));
        Log.i("DashService",awake?"Starting vehicle reads":"Pausing vehicle reads");
        if(awake)IO.execute(()->{if(id==epoch)new Monitor(id).run();});
    }
    @Override public int onStartCommand(Intent intent,int flags,int startId){return START_STICKY;}
    @Override public IBinder onBind(Intent intent){return binder;}
    @Override public void onDestroy(){
        unregisterReceiver(screen);epoch++;dash=null;super.onDestroy();
    }
    void attach(Dash view){
        dash=view;
        updateSelection(view);
    }
    void updateSelection(Dash view){
        int[] ids=view.visibleIds();
        Selection old=selection;
        if(ids!=null&&(old.page!=view.page||!Arrays.equals(old.ids,ids)))
            selection=new Selection(view.page,ids);
    }
    void detach(Dash view){
        if(dash!=view)return;
        dash=null;
        if(view.editor.active())selection=new Selection(view.page,LayoutEditor.savedIds(this,view.page));
        else updateSelection(view);
    }
    void resetTrip(){reset=true;}
    private static long now(){return SystemClock.elapsedRealtime();}
    private static double word(byte[] b,double scale){
        if(b==null||b.length<2)return Double.NaN;
        int raw=(b[0]&255)*256+(b[1]&255);
        return raw==65535?Double.NaN:raw*scale;
    }
    private BluetoothDevice adapter(){
        BluetoothAdapter a=BluetoothAdapter.getDefaultAdapter();
        if(a!=null&&a.isEnabled()){
            for(BluetoothDevice d:a.getBondedDevices())
                if("YOUR_PAIRED_V200_NAME".equalsIgnoreCase(d.getName()))return d;
        }
        return null;
    }
    private final class Monitor {
        final int id;
        final double[] v=new double[GaugeCatalog.COUNT];
        final long[] at=new long[GaugeCatalog.COUNT];
        final V200FuelTotal fuel;
        double offset;
        long hours,lastRunning,nextRPM,nextFuel,nextDirect,lastSave,lastResponse;
        String mode;
        int current=-1,cursor;
        Selection active;
        int[] meters;
        boolean needRpm,needFlow,driveLayout,needLevel,needMaf,needInjection;
        long nextLevel,nextPressure;
        boolean needPressure,pressureChecked;
        void pressure(Link link)throws IOException{
            int id=GaugeCatalog.FUEL_PRESSURE;
            int[] r=Decode.routes[id];
            if(!pressureChecked&&Decode.railUnavailable(link.read(r[0],0x0140))){
                Log.i("FuelRail","ECU does not advertise 0159. Skipping until reconnect.");
                pressureChecked=true;
                nextPressure=Long.MAX_VALUE;
                return;
            }
            byte[] data=link.read(r[0],r[1]);
            if(data==null&&!pressureChecked)data=link.read(0x7df,r[1]);
            v[id]=Double.NaN;
            Decode.apply(r[0],r[1],data,v);
            boolean ok=Double.isFinite(v[id]);
            if(ok)at[id]=lastResponse=now();
            pressureChecked=true;
            nextPressure=now()+(ok?500:60000);
        }
        final List<int[]> plan=new ArrayList<>();
        Monitor(int id){
            this.id=id;
            // Start missing counters at zero and retain saved readings.
            hours=saved.getLong("ms",0L);
            offset=Double.parseDouble(saved.getString("offset","0"));
            fuel=new V200FuelTotal(Double.parseDouble(saved.getString("litres","0")),
                Double.parseDouble(saved.getString("estimated","0")),saved.getLong("unknown",0L));
        }
        void save(){
            saved.edit().putLong("ms",hours).putString("offset",Double.toString(offset))
                .putString("litres",Double.toString(fuel.litres())).putString("estimated",Double.toString(fuel.estimatedLitres()))
                .putLong("unknown",fuel.unknownMs()).commit();lastSave=now();
        }
        void sampleFuel(long time,Double rate,boolean estimated){
            fuel.sample(time,rate,estimated);
            for(FuelWindow window:windows)window.sample(time,rate);
        }
        void show(String status){
            if(dash==null)return;
            long t=now();double[] copy=v.clone();
            for(int i=0;i<copy.length;i++)if(at[i]==0||t-at[i]>(i==GaugeCatalog.BRAKE?1250:(i>=42&&i<=45?3000:15000)))copy[i]=Double.NaN;
            Double rate=fuel.rate(t);
            copy[20]=rate==null?Double.NaN:rate;
            copy[34]=hours/3600000.0;copy[66]=fuel.litres()-offset;
            FuelWindow.Reading[] times=new FuelWindow.Reading[windows.length];
            for(int i=0;i<times.length;i++)times[i]=windows[i].estimate(t,copy[GaugeCatalog.FUEL_LEVEL]);
            FuelWindow.Reading[] ev=new FuelWindow.Reading[batteryWindows.length];
            for(int i=0;i<ev.length;i++)ev[i]=batteryWindows[i].battery(t,t-at[67]<=6000?copy[67]:Double.NaN,copy[2],copy[3]);
            long[] samples=at.clone();
            samples[GaugeCatalog.EV_TIME]=at[38];
            samples[GaugeCatalog.FUEL_TIME]=Math.max(at[20],at[GaugeCatalog.FUEL_LEVEL]);
            ui.post(()->{if(id==epoch&&dash!=null)dash.render(copy,status,samples,times,ev);});
        }
        final TransportChoice transport=new TransportChoice();
        String preferred(){return Link.preferred(getApplicationContext(),transport);}
        void run(){
            int wait=2;
            while(id==epoch){
                Arrays.fill(v,Double.NaN);Arrays.fill(at,0);
                lastRunning=lastResponse=nextRPM=nextFuel=nextDirect=0;
                String path=preferred();
                String target=path.isEmpty()?"Bluetooth":"USB";
                show("Connecting · "+target);
                boolean switching=false;
                try(Link link=new Link(DashService.this,path.isEmpty()?adapter():null,path)){
                    mode=link.mode;
                    Log.i("Dash","Connected via "+mode);
                    pacing.reconnected();
                    current=-1;active=null;pressureChecked=false;nextPressure=0;
                    show(mode+" · Waiting for data");
                    long start=now();
                    while(id==epoch){
                        // Switch only between reads. try-with-resources finishes the old
                        // session and closes the port before the next Link can open.
                        if(!preferred().equals(path)){
                            switching=true;
                            show(path.isEmpty()?"Switching to USB":"Switching to Bluetooth");
                            break;
                        }
                        if(reset){reset=false;offset=fuel.litres();save();}
                        Selection requested=selection;
                        if(requested==null){SystemClock.sleep(50);continue;}
                        if(active!=requested){link.pageChanged();select(requested);}
                        // One complete pass includes every visible meter, even derived totals.
                        // The adapter paces actual requests. No timer delays page refreshes.
                        boolean startPass=cursor==0;
                        if(startPass){
                            interval=pacing.interval(current,mode.equals("Bluetooth"));
                            link.setPace(interval,pacing.pause(current,mode.equals("Bluetooth")));
                            cycleStart=now();answered=0;
                        }
                        if(startPass&&needPressure&&now()>=nextPressure)pressure(link);
                        if(startPass&&needLevel&&now()>=nextLevel){
                            double level=Decode.fuelLevel(link.read(0x7e0,0x012f));
                            if(!Double.isFinite(level))level=Decode.fuelLevel(link.read(0x7df,0x012f));
                            if(Double.isFinite(level)){
                                v[GaugeCatalog.FUEL_LEVEL]=level;
                                at[GaugeCatalog.FUEL_LEVEL]=lastResponse=now();
                            }
                            nextLevel=now()+(Double.isFinite(level)?1000:5000);
                        }
                        // Totals continue even with no tiles or a long custom page.
                        // The fast Drive groups already include their own RPM read.
                        if(!fastDrive()){
                            if((startPass&&needRpm)||now()>=nextRPM){
                                rpm(link);
                                if(needRpm)show(mode+(lastResponse>0?" · Live":" · Waiting for data"));
                            }
                            if((startPass&&(needFlow||needMaf||needInjection))||now()>=nextFuel)flow(link,startPass);
                        }
                        if(active!=selection||id!=epoch)continue;
                        poll(link);
                        if(fastDrive()&&cursor==(serial.contains(current)?3:1)&&(needFlow||now()>=nextFuel)){
                            show(mode+(lastResponse>0?" · Live":" · Waiting for data"));flow(link,false);
                        }
                        // Pages with only RPM, hours or fuel finish a pass above
                        // without a separate ECU group. A blank page has no rate.
                        if(meters.length>0&&cursor==groups.size()){
                            measure(link.waited(),link.deferred());cursor=0;
                        }
                        if(lastResponse!=0)wait=2;
                        boolean live=lastResponse>0&&now()-lastResponse<10000;
                        show(mode+(live?" · Live":" · Waiting for data"));
                        if(now()-Math.max(start,lastResponse)>45000)throw new IOException("No ECU response");
                        if(now()-lastSave>=5000)save();
                        if(now()-lastResponse>3000)SystemClock.sleep(35);
                    }
                }catch(Exception e){
                    // Connection failures use the separate reconnect timer.
                    Log.w("Dash",target+" connection ended",e);
                    if(!path.isEmpty())transport.failed(path);
                    switching=!path.equals(preferred());
                }finally{fuel.disconnect();for(FuelWindow window:windows)window.disconnect();resetBatterySample();save();}
                if(id!=epoch)return;
                if(switching){wait=2;continue;}
                Arrays.fill(v,Double.NaN);
                for(int n=wait;n>0&&id==epoch;n--){
                    if(!preferred().equals(path))break;
                    show("V200 offline · Retry in "+n+"s");
                    for(int j=0;j<10&&id==epoch;j++)SystemClock.sleep(100);
                }
                wait=Math.min(30,wait*2);
            }
        }
        long cycleStart;
        final long[] previous=new long[GaugeCatalog.COUNT];
        int passes;
        int interval=100;
        final PagePace pacing=new PagePace();
        boolean splitPending;
        void measure(long waited,boolean deferred){
            long t=now(),gap=0; int fresh=0;
            for(int i:meters){
                if(at[i]>previous[i]&&at[i]>=cycleStart){
                    fresh++;
                    if(previous[i]!=0)gap=Math.max(gap,at[i]-previous[i]);
                    previous[i]=at[i];
                }
            }
            passes++;
            boolean missed=fresh!=meters.length||answered!=expected;
            int next=pacing.finish(current,mode.equals("Bluetooth"),missed,deferred);
            if(next!=interval)Log.i("DashPace","page="+current+" old="+interval+" new="+next);
            if(passes<=300||fresh!=meters.length)
                Log.i("DashRate","page="+current+" ms="+(t-cycleStart)+" replies="+answered+"/"+expected
                    +" fresh="+fresh+"/"+meters.length+" gap="+gap+" pass="+passes+" pace="+interval+" wait="+waited);
            if(current==4&&passes<=300)Log.i("Shaft","mode="+strategy+" cycle="+passes+" ms="+(t-cycleStart)+" received="+answered+"/"+expected);
            if(splitPending){
                serial.add(current);
                Log.w("Dash","Repeated incomplete group, switching page to individual reads");
                select(active);
            }
        }
        final ArrayList<List<int[]>> groups=new ArrayList<>();
        final Set<Integer> serial=new HashSet<>();
        final Map<Integer,Integer> misses=new HashMap<>();
        void planGroups(){
            groups.clear();
            ArrayList<int[]> pending=new ArrayList<>(plan);
            if(driveLayout){
                boolean brake=plan.contains(Decode.routes[GaugeCatalog.BRAKE]);
                groups.addAll(DriveRounds.create(brake,serial.contains(current)));
                expected=12;
                return;
            }
            // The V200 grouped transport only accepts mode 21, load and RPM.
            for(int id:new int[]{72,GaugeCatalog.PEDAL})
                if(pending.remove(Decode.routes[id]))groups.add(Collections.singletonList(Decode.routes[id]));
            while(!pending.isEmpty()){
                Map<Integer,Integer> count=new HashMap<>();
                for(int[] r:pending)count.put(r[0],count.getOrDefault(r[0],0)+1);
                pending.sort((a,b)->count.get(b[0])-count.get(a[0]));
                Set<Integer> used=new HashSet<>();List<int[]> g=new ArrayList<>();
                for(int[] r:pending)if(used.add(r[0])){g.add(r);if(serial.contains(current)||current==5||g.size()==3)break;}
                groups.add(g);pending.removeAll(g);
            }
        }
        int answered,expected,strategy;
        long frontAt,rearAt;
        boolean fastDrive(){return driveLayout;}
        void select(Selection chosen){
            active=chosen;
            int p=chosen.page;
            splitPending=false;cycleStart=0;answered=0;passes=0;Arrays.fill(previous,0);misses.clear();nextRPM=0;nextFuel=0;
            current=p;cursor=0;plan.clear();
            Set<Integer> seen=new HashSet<>();
            BitSet visible=new BitSet(v.length);
            for(int i:chosen.ids)if(i>=0&&i<v.length)visible.set(i);
            if(visible.get(21))visible.set(67); // Combined load and RPM instrument.
            // Poll the tank separately so it never counts as a missed fast gauge.
            needPressure=visible.get(GaugeCatalog.FUEL_PRESSURE);
            visible.clear(GaugeCatalog.FUEL_PRESSURE);
            if(visible.get(GaugeCatalog.EV_TIME)){
                visible.clear(GaugeCatalog.EV_TIME);
                visible.set(38); // Pack reply also supplies charge, capacity and remaining Ah.
            }
            boolean needTime=visible.get(GaugeCatalog.FUEL_TIME);
            visible.clear(GaugeCatalog.FUEL_TIME);
            needLevel=needTime||visible.get(GaugeCatalog.FUEL_LEVEL);
            visible.clear(GaugeCatalog.FUEL_LEVEL);
            nextLevel=0;
            needFlow=needTime||visible.get(20)||visible.get(66);
            needMaf=visible.get(71);
            needInjection=visible.get(73)||visible.get(74);
            needRpm=needFlow||visible.get(34)||visible.get(67)||!visible.get(42,46).isEmpty();
            meters=new int[visible.cardinality()];
            int index=0;
            for(int i=visible.nextSetBit(0);i>=0;i=visible.nextSetBit(i+1)){
                meters[index++]=i;
                // flow() shares these requests with the fuel estimator.
                if(i==71||i==73||i==74)continue;
                int[] r=i<Decode.routes.length?Decode.routes[i]:null;
                if(r!=null&&seen.add((r[0]<<16)|r[1]))plan.add(r);
            }
            // Keep the tuned double shaft pass if the actual ECU requests match,
            // including when users swap in other tiles backed by the same PIDs.
            driveLayout=!needMaf&&!needInjection&&(p==4||p>=6)&&seen.size()==(plan.contains(Decode.routes[GaugeCatalog.BRAKE])?6:5);
            if(driveLayout)for(int i:new int[]{10,11,21,22,24}){
                int[] r=Decode.routes[i];
                if(!seen.contains((r[0]<<16)|r[1]))driveLayout=false;
            }
            expected=plan.size()+(needMaf?1:0)+(needInjection?1:0);strategy=fastDrive()?4:0;frontAt=rearAt=0;
            planGroups();
            Log.i("Dash","Page "+p+" · "+plan.size()+" queries");
        }
        void poll(Link l)throws IOException{
            if(groups.isEmpty()){if(meters.length==0)SystemClock.sleep(200);return;}
            List<int[]> g=groups.get(cursor++);
            if(g.size()==1){
                int[] r=g.get(0);accept(r,l.read(r[0],r[1]));return;
            }
            byte[][] results;
            try{results=l.group(g);}catch(IOException e){serial.add(current);throw e;}
            boolean full=true;
            for(int j=0;j<g.size();j++){accept(g.get(j),results[j]);if(results[j]==null)full=false;}
            int key=cursor-1;
            int retries=full?0:misses.getOrDefault(key,0)+1;
            misses.put(key,retries);
            if(retries>=2)splitPending=true;
        }
        void resetBatterySample(){
            for(FuelWindow window:batteryWindows)window.disconnect();
        }
        void accept(int[] r,byte[] data){
            boolean pack=r[0]==0x761&&r[1]==0x2101;
            if(data==null||data.length==0){
                if(pack)resetBatterySample();
                if(r[1]==0x010c)recordRpm(Double.NaN);
                return;
            }
            answered++;
            if(r[1]==0x010c){recordRpm(word(data,.25));return;}
            double[] out=new double[GaugeCatalog.COUNT];Arrays.fill(out,Double.NaN);
            Decode.apply(r[0],r[1],data,out);
            if(pack){
                long time=now();
                double rpm=time-at[67]<=6000?v[67]:Double.NaN;
                for(FuelWindow window:batteryWindows)window.sampleBattery(time,rpm,out[38]);
            }
            lastResponse=now();
            int count=0;
            for(int i=0;i<out.length;i++)if(Double.isFinite(out[i])){
                v[i]=out[i];at[i]=lastResponse;count++;
            }
            if(current==4&&passes<300&&(r[0]==0x755||r[0]==0x753)){
                boolean front=r[0]==0x755;
                int i=front?10:11;
                if(Double.isFinite(out[i])){
                    long prev=front?frontAt:rearAt;
                    if(prev!=0)Log.i("Shaft","mode="+strategy+" pass="+(passes+1)+" side="+(front?"F":"R")+" ms="+(lastResponse-prev));
                    if(front)frontAt=lastResponse;else rearAt=lastResponse;
                }
            }
            if(passes==0)Log.i("Dash",String.format(Locale.US,"%03X %04X · %d gauges",r[0],r[1],count));
        }
        void rpm(Link l)throws IOException{
            double rpm=word(l.read(0x7e0,0x010c),0.25);
            if(!Double.isFinite(rpm))rpm=word(l.read(0x7df,0x010c),0.25);
            recordRpm(rpm);
        }
        void recordRpm(double rpm){

            long t=now();
            if(Double.isFinite(rpm)){
                lastResponse=at[67]=t;v[67]=rpm;
                Arrays.fill(at,42,46,t);
                if(rpm>0&&lastRunning>0&&t-lastRunning<=15000)hours+=t-lastRunning;
                if((current==4||current==5)&&cursor<3)Log.i("MeterSample","rpm valid");
                at[34]=t;
                if(rpm==0){sampleFuel(t,0.0,false);at[20]=at[66]=t;}
                else if(lastRunning==0){sampleFuel(t,null,false);nextFuel=0;}
            }else v[67]=Double.NaN;
            if(rpm!=0)resetBatterySample();
            Decode.engineLights(rpm,v);
            lastRunning=rpm>0?t:0;
            nextRPM=t+4500;
        }
        void flow(Link l,boolean startPass)throws IOException{
            boolean due=(startPass&&needFlow)||now()>=nextFuel;
            if(due)nextFuel=now()+2200;
            boolean estimate=due&&!(v[67]==0&&now()-at[67]<6500);
            if(estimate&&now()>=nextDirect){
                double direct=word(l.read(0x7e0,0x015e),0.05);
                if(Double.isFinite(direct)){sampleFuel(now(),direct,false);at[20]=at[66]=now();estimate=false;}
                else nextDirect=now()+60000;
            }
            // Visible readings still update with the engine off or direct fuel data.
            byte[] air=estimate||(startPass&&needMaf)?l.read(0x7e0,0x0110):null;
            long t=now();
            if(startPass&&needMaf)accept(Decode.routes[71],air);
            byte[] injection=estimate||(startPass&&needInjection)?l.read(0x7e0,0x2105):null;
            if(startPass&&needInjection)accept(Decode.routes[73],injection);
            if(!estimate)return;
            double maf=word(air,0.01);
            Double rate=null;
            if(injection!=null&&injection.length>=2&&(injection[1]&255)!=255){
                if(injection[1]==0)rate=0.0;
                else if(maf>0&&now()-t<=8000)rate=maf*3600/(14.7*745);
            }
            sampleFuel(now(),rate,true);if(rate!=null)at[20]=at[66]=now();
        }
    }
}

