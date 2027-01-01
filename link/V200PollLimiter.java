package local.v200;
import java.io.*;
import java.util.concurrent.TimeUnit;
/** Software request pacing, not a claim about safe vehicle bus load. */
public final class V200PollLimiter {
    interface Clock {long now();void pause(long nanos)throws InterruptedException;}
    private final Clock clock;private boolean used;private long last;
    V200PollLimiter(Clock clock){this.clock=clock;}
    public V200PollLimiter(){this(new Clock(){public long now(){return System.nanoTime();}
        public void pause(long n)throws InterruptedException{TimeUnit.NANOSECONDS.sleep(n);}});}
    public synchronized void acquire()throws IOException {
        try{if(Thread.currentThread().isInterrupted())throw new InterruptedException();
            if(used){long remaining;while((remaining=100000000L-(clock.now()-last))>0)clock.pause(remaining);}
            last=clock.now();used=true;
        }catch(InterruptedException e){Thread.currentThread().interrupt();throw new InterruptedIOException("Diagnostic polling interrupted");}
    }
    public synchronized void completed(){last=clock.now();used=true;}
}

