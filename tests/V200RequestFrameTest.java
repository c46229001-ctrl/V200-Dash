package local.v200;
import java.io.*;
import java.nio.file.*;
import java.util.*;

public final class V200RequestFrameTest {
    static int checks;
    static void check(boolean value, String message) {
        checks++; if (!value) throw new AssertionError(message);
    }
    static byte[] hex(String value) {
        byte[] result=new byte[value.length()/2];
        for(int i=0;i<result.length;i++) result[i]=(byte)Integer.parseInt(value.substring(i*2,i*2+2),16);
        return result;
    }
    interface Attempt { void run() throws IOException; }
    static void rejects(Attempt attempt, String label) throws IOException {
        boolean rejected=false;
        try { attempt.run(); } catch(IOException e) { rejected=true; }
        check(rejected,label);
    }
    public static void main(String[] args) throws Exception {
        Path root=Paths.get(args[0]);
        List<String> table=Files.readAllLines(root.resolve("crc-table.txt"));
        for(int n=0;n<256;n++) check(V200RequestFrame.crc32c(new byte[]{(byte)n},0,1)==(int)Long.parseLong(table.get(n),16),"Native CRC table entry "+n);
        for(String line:Files.readAllLines(root.resolve("request-vectors.tsv"))) {
            String[] parts=line.split("\t"); int seq=(int)Long.parseLong(parts[0],16);
            byte[] input=hex(parts[1]), before=input.clone(), expected=hex(parts[2]);
            byte[] encoded=V200RequestFrame.encode(input,seq);
            check(Arrays.equals(encoded,expected),"Vendor-table reference frame");
            check(Arrays.equals(input,before),"Caller payload unchanged");
            V200RequestFrame.Request decoded=V200RequestFrame.decode(encoded);
            check(decoded.sequence==seq,"Sequence preserved");
            byte[] wanted=input.clone(); V200RequestFrame.put32(wanted,4,seq);
            check(Arrays.equals(decoded.payload(),wanted),"Native payload sequence overwrite");
            InputStream fragmented=new ByteArrayInputStream(encoded) {
                public synchronized int read(byte[] b,int off,int len) {return super.read(b,off,Math.min(len,3));}
            };
            check(Arrays.equals(V200RequestFrame.read(fragmented).payload(),wanted),"Fragmented stream");
            for(int offset:new int[]{0,4,8,12,16,20,encoded.length-1}) {
                byte[] bad=encoded.clone(); bad[offset]^=1;
                rejects(()->V200RequestFrame.decode(bad),"Corruption at "+offset);
            }
            rejects(()->V200RequestFrame.read(new ByteArrayInputStream(Arrays.copyOf(encoded,encoded.length-1))),"Truncation");
        }
        byte[] excessive=new byte[16];V200RequestFrame.put32(excessive,0,V200RequestFrame.MAGIC);V200RequestFrame.put32(excessive,4,Integer.MAX_VALUE);
        rejects(()->V200RequestFrame.read(new ByteArrayInputStream(excessive)),"Reject allocation from untrusted size");
        byte[] sample=V200RequestFrame.encode(new byte[8],7);
        InputStream zeroRead=new ByteArrayInputStream(sample) {
            boolean first=true;
            public synchronized int read(byte[] b,int off,int len) {if(first){first=false;return 0;}return super.read(b,off,len);}
        };
        check(V200RequestFrame.read(zeroRead).sequence==7,"Zero-read handling");
        V200RequestFrame.Request version=V200RequestFrame.decode(V200Requests.readFirmwareVersion(0x12345678));
        byte[] versionPayload=version.payload();
        check(versionPayload.length==20,"ReadVersion payload length");
        check(V200RequestFrame.get32(versionPayload,0)==20,"ReadVersion internal length");
        check(V200RequestFrame.get32(versionPayload,4)==0x12345678,"ReadVersion sequence");
        check(V200RequestFrame.get32(versionPayload,8)==-1,"ReadVersion channel sentinel");
        check(V200RequestFrame.get32(versionPayload,12)==0,"ReadVersion reserved word");
        check(V200RequestFrame.get32(versionPayload,16)==11,"ReadVersion command");
        System.out.println("PASS: "+checks+" offline checks; no hardware or Bluetooth I/O.");
    }
}

