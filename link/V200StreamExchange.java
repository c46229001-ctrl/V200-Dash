package local.v200;
import java.io.*;

/** In-process binary exchange for an already opened transport, including a future
 * Android BluetoothSocket's streams. No TCP server, bridge or device discovery.
 * Caller MUST enforce read/write deadlines and own/close the underlying socket.
 * Firmware log/raw packets are not yet routed and fail the exchange explicitly.
 */
public final class V200StreamExchange implements V200Session.Exchange {
    private final InputStream input;
    private final OutputStream output;
    public V200StreamExchange(InputStream input,OutputStream output){
        if(input==null || output==null)throw new IllegalArgumentException("Transport streams required");
        this.input=input;this.output=output;
    }
    public synchronized V200ReplyFrame.Reply exchange(byte[] request)throws IOException{
        int sequence=V200RequestFrame.decode(request).sequence;
        V200Trace.bytes("TX",request,0,request.length);
        output.write(request);output.flush();
        // Autel RP1210 Bluetooth receive path checks BOTH outer and inner sequence.
        // Bound discarded traffic so a busy/wrong adapter cannot loop indefinitely.
        for(int n=0;n<16;n++){
            V200ReplyFrame.Reply reply=V200ReplyFrame.read(input);
            if(reply.outerSequence==sequence && reply.sequence==sequence)return reply;
        }
        throw new IOException("Too many unrelated V200 replies");
    }
}

