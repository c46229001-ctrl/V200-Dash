package local.v200;
import java.io.IOException;
import java.util.*;

/** Recovered non-raw PassThruWriteMsgs/ReadMsgs wire records.
 * Protocol/flag meanings are not guessed here. Static reconstruction only.
 */
public final class V200Diagnostics {
    public static final int MAX_DATA=0x1020;
    private V200Diagnostics(){}
    public static final class Message {
        public final int protocol,rxStatus,txFlags,timestamp,extraDataIndex;
        private final byte[] data;
        public Message(int protocol,int rxStatus,int txFlags,int timestamp,int extraDataIndex,byte[] data){
            if(data==null || data.length>MAX_DATA || extraDataIndex<0 || extraDataIndex>data.length)
                throw new IllegalArgumentException("Invalid diagnostic data/index");
            this.protocol=protocol;this.rxStatus=rxStatus;this.txFlags=txFlags;this.timestamp=timestamp;this.extraDataIndex=extraDataIndex;this.data=data.clone();
        }
        public byte[] data(){return data.clone();}
        int recordSize(){return (28+data.length+3)&~3;}
        void put(byte[] p,int offset){
            int[] words={recordSize(),protocol,rxStatus,txFlags,timestamp,data.length,extraDataIndex};
            for(int i=0;i<words.length;i++)V200RequestFrame.put32(p,offset+4*i,words[i]);
            System.arraycopy(data,0,p,offset+28,data.length);
        }
    }
    public static byte[] write(int seq,int channel,int timeoutMillis,List<Message> messages){
        if(messages==null || messages.isEmpty() || timeoutMillis<0)throw new IllegalArgumentException("Messages and nonnegative timeout required");
        int length=28, dataTotal=0;
        for(Message m:messages){if(m==null)throw new IllegalArgumentException("Null message");dataTotal+=m.data.length;
            length+=m.recordSize();if(dataTotal>MAX_DATA || length>V200RequestFrame.MAX_FRAME_BYTES-20)throw new IllegalArgumentException("Write batch too large");}
        byte[] p=header(length,channel,5,messages.size(),timeoutMillis);
        int offset=28;for(Message m:messages){m.put(p,offset);offset+=m.recordSize();}
        return V200RequestFrame.encode(p,seq);
    }
    public static byte[] read(int seq,int channel,int maximum,int timeoutMillis){
        if(maximum<1 || maximum>(V200RequestFrame.MAX_FRAME_BYTES-44)/28 || timeoutMillis<0)
            throw new IllegalArgumentException("Invalid read count/timeout");
        return V200RequestFrame.encode(header(28,channel,4,maximum,timeoutMillis),seq);
    }
    private static byte[] header(int len,int channel,int command,int count,int timeout){
        byte[] p=new byte[len];int[] w={len,0,channel,0,command,count,timeout};
        for(int i=0;i<w.length;i++)V200RequestFrame.put32(p,i*4,w[i]);return p;
    }
    public static int written(V200ReplyFrame.Reply reply,int requested) throws IOException {
        reply.requireSuccess();byte[] b=reply.body();if(b.length<12)throw new IOException("Missing write count");
        int n=V200RequestFrame.get32(b,8);if(n<0 || n>requested)throw new IOException("Invalid write count");return n;
    }
    public static ReadResult received(V200ReplyFrame.Reply reply,int requested) throws IOException {
        int status=reply.status(),detail=reply.detail();byte[] b=reply.body();
        if(status!=0 && status!=9 && status!=16)reply.requireSuccess();
        if(b.length<12)throw new IOException("Missing read count");
        int count=V200RequestFrame.get32(b,8);
        if(count<0 || count>requested || count>(b.length-12)/28 || (status==16 && count!=0))throw new IOException("Invalid read count");
        List<Message> result=new ArrayList<>();int offset=12;
        for(int n=0;n<count;n++){
            if(offset>b.length-28)throw new IOException("Truncated message header");
            int size=V200RequestFrame.get32(b,offset),length=V200RequestFrame.get32(b,offset+20),extra=V200RequestFrame.get32(b,offset+24);
            if(size<28 || (size&3)!=0 || size>b.length-offset || length<0 || length>MAX_DATA || length>size-28
                    || extra<0 || extra>length)throw new IOException("Invalid diagnostic record");
            result.add(new Message(V200RequestFrame.get32(b,offset+4),V200RequestFrame.get32(b,offset+8),
                    V200RequestFrame.get32(b,offset+12),V200RequestFrame.get32(b,offset+16),extra,Arrays.copyOfRange(b,offset+28,offset+28+length)));
            offset+=size;
        }
        return new ReadResult(status,detail,result,Arrays.copyOfRange(b,offset,b.length));
    }
    public static final class ReadResult {
        public final int status,detail;
        public final List<Message> messages;
        private final byte[] trailing;
        ReadResult(int s,int d,List<Message> m,byte[] t){status=s;detail=d;messages=Collections.unmodifiableList(m);trailing=t;}
        public boolean timedOut(){return status==9;}
        public byte[] trailing(){return trailing.clone();}
    }
}

