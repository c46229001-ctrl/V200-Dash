package local.v200;
import java.io.IOException;

/** Offline-testable core opening sequence, not a complete J2534/ELM implementation.
 * Exchange must handle framing, deadlines and unrelated incoming traffic.
 * No socket, Android, licensing or vehicle-message code is included.
 */
public final class V200Session {
    public interface Exchange { V200ReplyFrame.Reply exchange(byte[] request) throws IOException; }
    public enum State { NEW, OPENING, IDENTIFIED, CONFIGURED, READY, CONNECTED, CLOSED, FAILED }
    private final Exchange exchange;
    private int nextSequence;
    private State state=State.NEW;
    private String firmware;
    private int channel,protocol;
    public V200Session(Exchange exchange,int initialSequence){
        if(exchange==null)throw new IllegalArgumentException("Exchange required");
        this.exchange=exchange;nextSequence=initialSequence;
    }
    public synchronized State state(){return state;}
    public synchronized String firmware(){return firmware;}
    public synchronized int protocol(){if(state!=State.CONNECTED)throw new IllegalStateException("Channel not connected");return protocol;}
    public synchronized void clearReceive()throws IOException{
        if(state!=State.CONNECTED)throw new IllegalStateException("Channel not connected");
        try{int seq=nextSequence++;send(V200Requests.clearReceive(seq,channel),seq);}
        catch(IOException|RuntimeException e){fail(e);throw e;}
    }
    public synchronized int batteryMillivolts()throws IOException{
        if(state!=State.READY && state!=State.CONNECTED)throw new IllegalStateException("Device not open");
        try{int seq=nextSequence++;byte[] b=send(V200Requests.readBattery(seq),seq).body();
            if(b.length<12)throw new IOException("Missing battery voltage");int mv=V200RequestFrame.get32(b,8);
            if(mv<0 || mv>100000)throw new IOException("Invalid battery voltage");return mv;
        }catch(IOException|RuntimeException e){fail(e);throw e;}
    }
    public synchronized void open(int runMode) throws IOException {
        if(state!=State.NEW)throw new IllegalStateException("Session already used");
        if(runMode<1 || runMode>3)throw new IllegalArgumentException("Run mode must be 1..3");
        state=State.OPENING;
        try {
            int seq=nextSequence++;
            if(!"AUTEL:SAE J2534".equals(send(V200Requests.open(seq),seq).text()))
                throw new IOException("Unexpected V200 session identity");
            state=State.IDENTIFIED;seq=nextSequence++;
            send(V200Requests.configureRunMode(seq,runMode),seq);state=State.CONFIGURED;
            seq=nextSequence++;firmware=send(V200Requests.readFirmwareVersion(seq),seq).text();
            state=State.READY;
        }catch(IOException | RuntimeException e){fail(e);throw e;}
    }
    public synchronized void connect(int channel,int protocol,int flags,int baud) throws IOException {
        if(state!=State.READY)throw new IllegalStateException("Session not ready");
        if(baud<=0)throw new IllegalArgumentException("Positive baud required");
        try{int seq=nextSequence++;send(V200Requests.connect(seq,channel,protocol,flags,baud),seq);this.channel=channel;this.protocol=protocol;state=State.CONNECTED;}
        catch(IOException | RuntimeException e){fail(e);throw e;}
    }
    public synchronized int write(java.util.List<V200Diagnostics.Message> messages,int timeoutMillis) throws IOException {
        if(state!=State.CONNECTED)throw new IllegalStateException("Channel not connected");
        if(messages==null)throw new IllegalArgumentException("Messages required");
        for(V200Diagnostics.Message m:messages)if(m==null || m.protocol!=protocol)throw new IllegalArgumentException("Message protocol differs from channel");
        int seq=nextSequence;byte[] request=V200Diagnostics.write(seq,channel,timeoutMillis,messages);nextSequence++;
        try{int written=V200Diagnostics.written(exchangeChecked(request,seq),messages.size());
            if(written!=messages.size())throw new IOException("Incomplete write; session cannot be reused");return written;}
        catch(IOException | RuntimeException e){fail(e);throw e;}
    }
    public synchronized V200Diagnostics.ReadResult read(int maximum,int timeoutMillis) throws IOException {
        if(state!=State.CONNECTED)throw new IllegalStateException("Channel not connected");
        int seq=nextSequence;byte[] request=V200Diagnostics.read(seq,channel,maximum,timeoutMillis);nextSequence++;
        try{return V200Diagnostics.received(exchangeChecked(request,seq),maximum);}
        catch(IOException | RuntimeException e){fail(e);throw e;}
    }
    private V200ReplyFrame.Reply send(byte[] request,int sequence) throws IOException {
        V200ReplyFrame.Reply reply=exchangeChecked(request,sequence);reply.requireSuccess();return reply;
    }
    public synchronized int startFilter(int type,V200Diagnostics.Message mask,V200Diagnostics.Message pattern,V200Diagnostics.Message flow)throws IOException{
        if(state!=State.CONNECTED)throw new IllegalStateException("Channel not connected");
        if(mask==null || mask.protocol!=protocol)throw new IllegalArgumentException("Filter protocol differs from channel");
        int seq=nextSequence;byte[] request=V200Requests.startFilter(seq,channel,type,mask,pattern,flow);nextSequence++;
        try{byte[] b=send(request,seq).body();if(b.length<12)throw new IOException("Missing filter identifier");return V200RequestFrame.get32(b,8);}
        catch(IOException|RuntimeException e){fail(e);throw e;}
    }
    public synchronized void stopFilter(int id)throws IOException{
        if(state!=State.CONNECTED)throw new IllegalStateException("Channel not connected");
        try{int seq=nextSequence++;send(V200Requests.stopFilter(seq,channel,id),seq);}
        catch(IOException|RuntimeException e){fail(e);throw e;}
    }
    public synchronized void disconnect()throws IOException{
        if(state!=State.CONNECTED)throw new IllegalStateException("Channel not connected");
        try{int seq=nextSequence++;send(V200Requests.disconnect(seq,channel),seq);state=State.READY;}
        catch(IOException|RuntimeException e){fail(e);throw e;}
    }
    /** Protocol close only. Caller owns socket closure, especially after FAILED. */
    public synchronized void close()throws IOException{
        if(state==State.CLOSED)return;
        if(state==State.NEW){state=State.CLOSED;return;}
        if(state==State.FAILED)throw new IllegalStateException("Failed session: close underlying transport");
        try{if(state==State.CONNECTED)disconnect();int seq=nextSequence++;send(V200Requests.close(seq),seq);state=State.CLOSED;}
        catch(IOException|RuntimeException e){fail(e);throw e;}
    }
    private void fail(Exception cause){
        state=State.FAILED;
        // Close the attached transport on terminal framing/setup/write failures.
        if(exchange instanceof java.io.Closeable)try{((java.io.Closeable)exchange).close();}
        catch(IOException close){cause.addSuppressed(close);}
    }
    private V200ReplyFrame.Reply exchangeChecked(byte[] request,int sequence) throws IOException {
        V200ReplyFrame.Reply reply=exchange.exchange(request);
        if(reply==null)throw new IOException("Missing reply");
        reply.requireSequence(sequence);return reply;
    }
}

