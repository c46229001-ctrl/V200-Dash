package local.v200;
import java.io.*;
import java.util.Arrays;
import java.nio.charset.StandardCharsets;

/** Non-raw reply reconstruction from driver 0x100051d0 and 0x10003450.
 * Validated against static code, NOT adapter captures. No Bluetooth APIs.
 */
public final class V200ReplyFrame {
    private V200ReplyFrame() {}
    public static Reply decode(byte[] frame) throws IOException {
        if(frame==null || frame.length<32 || frame.length>V200RequestFrame.MAX_FRAME_BYTES)
            throw new IOException("Invalid reply size");
        int total=V200RequestFrame.get32(frame,4), outer=V200RequestFrame.get32(frame,8);
        if(V200RequestFrame.get32(frame,0)!=V200RequestFrame.MAGIC || total!=frame.length)
            throw new IOException("Invalid reply magic or length");
        if(V200RequestFrame.get32(frame,12)!=V200RequestFrame.MAGIC+total+outer)
            throw new IOException("Reply header sum mismatch");
        // Native receiver computes the residue over the payload INCLUDING its CRC.
        if(V200RequestFrame.crc32c(frame,16,total-16)!=0)
            throw new IOException("Reply CRC mismatch");
        int seq=V200RequestFrame.get32(frame,20), tag=V200RequestFrame.get32(frame,24);
        if(seq==0x22223333 && tag==0x7f987654)
            throw new IOException("Firmware log packet is not a command reply");
        int length=V200RequestFrame.get32(frame,16);
        int available=total-32;
        // Some adapter firmware counts its 12-byte inner header in this field.
        // Earlier synthetic fixtures used a body-only count.
        if(length==total-20)length-=12;
        if(length<0 || length>available) throw new IOException("Reply body length exceeds frame");
        return new Reply(outer,seq,tag,Arrays.copyOfRange(frame,28,28+length),
                Arrays.copyOfRange(frame,28+length,total-4));
    }
    /** Strict reader: consumes one frame; malformed/raw traffic requires caller recovery.
     * Transport must enforce timeouts. This method cannot time out a blocking stream.
     */
    public static Reply read(InputStream input) throws IOException {
        byte[] h=new byte[16]; readFully(input,h,0,16);
        V200Trace.bytes("RX header",h,0,h.length);
        int total=V200RequestFrame.get32(h,4);
        if(V200RequestFrame.get32(h,0)!=V200RequestFrame.MAGIC || total<32
                || total>V200RequestFrame.MAX_FRAME_BYTES
                || V200RequestFrame.get32(h,12)!=V200RequestFrame.MAGIC+total+V200RequestFrame.get32(h,8))
            throw new IOException("Invalid reply header");
        byte[] f=Arrays.copyOf(h,total);readFully(input,f,16,total-16);V200Trace.bytes("RX body",f,16,total-16);return decode(f);
    }
    private static void readFully(InputStream in,byte[] b,int off,int len) throws IOException {
        while(len>0){int n=in.read(b,off,len);if(n<0)throw new EOFException("Truncated reply");
            if(n==0){int v=in.read();if(v<0)throw new EOFException("Truncated reply");b[off++]=(byte)v;len--;}
            else{off+=n;len-=n;}}
    }
    public static final class Reply {
        public final int outerSequence,sequence,unresolvedTag;
        private final byte[] body,trailing;
        private Reply(int outer,int seq,int tag,byte[] b,byte[] t){outerSequence=outer;sequence=seq;unresolvedTag=tag;body=b;trailing=t;}
        public byte[] body(){return body.clone();}
        public byte[] trailing(){return trailing.clone();}
        /** The native driver also accepts this value; session code deliberately does not
         * correlate it automatically because its semantics are unresolved. */
        public boolean hasSpecialSequence(){return sequence==0x04123456;}
        public void requireSequence(int expected) throws IOException {
            if(sequence!=expected)throw new IOException("Unmatched reply sequence");
        }
        public int status() throws IOException {requireStatus();return V200RequestFrame.get32(body,0);}
        public int detail() throws IOException {requireStatus();return V200RequestFrame.get32(body,4);}
        private void requireStatus() throws IOException {if(body.length<8)throw new IOException("Missing reply status words");}
        public void requireSuccess() throws IOException {
            if(status()!=0)throw new IOException("V200 status="+Integer.toUnsignedString(status())+", detail="+Integer.toUnsignedString(detail()));
        }
        /** Strict NUL-terminated ASCII after the two status words. */
        public String text() throws IOException {
            requireSuccess();int end=8;
            while(end<body.length && body[end]!=0){if((body[end]&255)>127)throw new IOException("Non-ASCII reply text");end++;}
            if(end==body.length)throw new IOException("Unterminated reply text");
            return new String(body,8,end-8,StandardCharsets.US_ASCII);
        }
    }
}

