package local.v200;
import java.util.*;
import java.util.function.LongSupplier;

/** Session-local backoff for repeated empty read replies. Never caches values. */
public final class V200NoDataBackoff {
    private static final long RETRY_NANOS=60000000000L;
    private static final int LIMIT=512;
    private static final class Entry { int misses; long since; }
    private final Map<String,Entry> entries=new LinkedHashMap<>();
    private final LongSupplier clock;
    public V200NoDataBackoff(){this(System::nanoTime);}
    V200NoDataBackoff(LongSupplier clock){this.clock=clock;}
    public static String key(int protocol,int header,Integer rx,byte[] request,int timeout){
        return protocol+":"+header+":"+rx+":"+Arrays.toString(request)+":"+timeout;
    }
    public boolean skip(String key){
        Entry e=entries.get(key);
        return e!=null && e.misses>=3 && clock.getAsLong()-e.since<RETRY_NANOS;
    }
    public void completed(String key,boolean empty){
        if(!empty){entries.remove(key);return;}
        Entry e=entries.get(key);
        if(e==null){
            if(entries.size()>=LIMIT)entries.remove(entries.keySet().iterator().next());
            e=new Entry();entries.put(key,e);
        }
        e.misses=Math.min(3,e.misses+1);e.since=clock.getAsLong();
    }
    public void clear(){entries.clear();}
}

