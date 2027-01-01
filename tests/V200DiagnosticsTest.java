package local.v200;
import java.io.*;
import java.nio.file.*;
import java.util.*;
public final class V200DiagnosticsTest {
    static int checks;
    static void check(boolean b,String m){checks++;if(!b)throw new AssertionError(m);}
    interface Attempt{void run()throws Exception;}
    static void rejects(Attempt a,String m)throws Exception{boolean b=false;try{a.run();}catch(IOException|IllegalArgumentException|IllegalStateException e){b=true;}check(b,m);}
    static byte[] h(String s){return V200RequestFrameTest.hex(s);}
    static V200ReplyFrame.Reply body(byte[] b)throws IOException{
        byte[] p=new byte[12+b.length];V200RequestFrame.put32(p,0,b.length);System.arraycopy(b,0,p,12,b.length);
        return V200ReplyFrame.decode(V200RequestFrame.encode(p,0x12345678));
    }
    public static void main(String[] args)throws Exception{
        Map<String,byte[]> f=V200SessionTest.fixtures(Paths.get(args[0],"diagnostic-vectors.tsv"));int seq=0x12345678;
        byte[] original=h("000007df010c");V200Diagnostics.Message m1=new V200Diagnostics.Message(6,0,0,0,0,original);
        original[0]=99;check(m1.data()[0]==0,"Input data copied");byte[] escaped=m1.data();escaped[0]=99;check(m1.data()[0]==0,"Output data copied");
        V200Diagnostics.Message m2=new V200Diagnostics.Message(6,0,0,0,0,h("000007df010d"));
        check(Arrays.equals(V200Diagnostics.write(seq,0x12340001,100,Arrays.asList(m1,m2)),f.get("write")),"Independent write golden bytes");
        check(Arrays.equals(V200Diagnostics.read(seq,0x12340001,2,100),f.get("read")),"Independent read golden bytes");
        check(V200Diagnostics.written(V200ReplyFrame.decode(f.get("ack")),2)==2,"Write count");
        rejects(()->V200Diagnostics.written(V200ReplyFrame.decode(f.get("ack")),1),"Impossible write count");
        V200Diagnostics.ReadResult partial=V200Diagnostics.received(V200ReplyFrame.decode(f.get("partial")),2);
        check(partial.timedOut() && partial.messages.size()==1,"Preserve partial timeout results");
        check(Arrays.equals(partial.messages.get(0).data(),h("000007e8410c1af8")),"Diagnostic response data");
        check(partial.messages.get(0).timestamp==1234,"Timestamp preserved");
        check(V200Diagnostics.received(V200ReplyFrame.decode(f.get("empty")),2).messages.isEmpty(),"Empty buffer");
        byte[] b=V200ReplyFrame.decode(f.get("partial")).body();
        for(int i=0;i<b.length;i++){byte[] shortBody=Arrays.copyOf(b,i);rejects(()->V200Diagnostics.received(body(shortBody),2),"Truncated diagnostic record");}
        for(int offset:new int[]{8,12,32,36}){byte[] bad=b.clone();V200RequestFrame.put32(bad,offset,Integer.MAX_VALUE);
            rejects(()->V200Diagnostics.received(body(bad),2),"Invalid record count/size/data/index");}
        byte[] unaligned=b.clone();V200RequestFrame.put32(unaligned,12,35);rejects(()->V200Diagnostics.received(body(unaligned),2),"Unaligned record size");
        rejects(()->V200Diagnostics.write(seq,1,1,Arrays.asList(new V200Diagnostics.Message(6,0,0,0,0,new byte[4096]),m1,
                new V200Diagnostics.Message(6,0,0,0,0,new byte[64]))),"Native total data cap");
        rejects(()->V200Diagnostics.read(seq,1,Integer.MAX_VALUE,0),"Unbounded read count");
        rejects(()->V200Diagnostics.read(seq,1,1,-1),"Negative timeout");
        List<Integer> commands=new ArrayList<>();
        V200Session session=new V200Session(req->{
            V200RequestFrame.Request q=V200RequestFrame.decode(req);int command=V200RequestFrame.get32(q.payload(),16);commands.add(command);
            if(command==4 || command==5){byte[] r=f.get(command==4?"partial":"ack").clone();
                V200RequestFrame.put32(r,8,q.sequence);V200RequestFrame.put32(r,12,V200RequestFrame.MAGIC+r.length+q.sequence);V200RequestFrame.put32(r,20,q.sequence);V200SessionTest.fixCrc(r);return V200ReplyFrame.decode(r);}
            return V200ReplyFrame.decode(V200SessionTest.reply(q.sequence,0,command==0?"AUTEL:SAE J2534":command==11?"V1.45":null));
        },seq);
        rejects(()->session.read(1,0),"Read requires connected channel");session.open(2);session.connect(0x12340001,6,0,500000);
        check(session.write(Arrays.asList(m1,m2),100)==2,"Session integrated write");
        check(session.read(2,100).messages.size()==1,"Session integrated read");
        check(session.state()==V200Session.State.CONNECTED,"Partial timeout preserves connection");
        check(commands.equals(Arrays.asList(0,0x10004,11,2,5,4)),"End-to-end replay command order");
        rejects(()->session.write(Arrays.asList(new V200Diagnostics.Message(5,0,0,0,0,new byte[1])),100),"Reject channel protocol mismatch");
        check(session.state()==V200Session.State.CONNECTED,"Local invalid request does not corrupt session");
        System.out.println("PASS: "+checks+" diagnostic offline checks; synthetic fixtures only; no hardware I/O.");
    }
}

