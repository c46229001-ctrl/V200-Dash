package local.v200;
import java.io.*;
import java.util.concurrent.*;

/** Per-exchange deadline. Expiry closes the underlying Bluetooth socket, which
 * must unblock its streams. A timeout permanently invalidates this connection.
 */
public final class V200DeadlineExchange implements V200Session.Exchange,Closeable {
    private final V200Session.Exchange delegate;private final Closeable transport;private final long timeoutMs;
    private final ScheduledExecutorService timer=Executors.newSingleThreadScheduledExecutor(r->{Thread t=new Thread(r,"V200-deadline");t.setDaemon(true);return t;});
    private volatile boolean closed;
    public V200DeadlineExchange(V200Session.Exchange delegate,Closeable transport,long timeoutMs){
        if(delegate==null || transport==null || timeoutMs<1)throw new IllegalArgumentException();this.delegate=delegate;this.transport=transport;this.timeoutMs=timeoutMs;
    }
    public synchronized V200ReplyFrame.Reply exchange(byte[] request)throws IOException{
        if(closed)throw new IOException("V200 connection closed");
        final Object gate=new Object();final boolean[] done={false},expired={false};
        ScheduledFuture<?> alarm=timer.schedule(()->{synchronized(gate){if(done[0])return;expired[0]=true;closed=true;}
            try{transport.close();}catch(IOException ignored){}},timeoutMs,TimeUnit.MILLISECONDS);
        try{V200ReplyFrame.Reply r=delegate.exchange(request);synchronized(gate){done[0]=true;if(expired[0])throw new java.net.SocketTimeoutException("V200 exchange deadline exceeded");}return r;}
        finally{synchronized(gate){done[0]=true;}alarm.cancel(false);}
    }
    public void close()throws IOException{closed=true;timer.shutdownNow();transport.close();}
}

