package local.v200;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.nio.charset.StandardCharsets;

public final class V200SessionTest {
    static int checks;
    static void check(boolean value,String message){checks++;if(!value)throw new AssertionError(message);}
    interface Attempt{void run() throws Exception;}
    static void rejects(Attempt a,String label) throws Exception {
        boolean rejected=false;try{a.run();}catch(IOException | IllegalArgumentException | IllegalStateException e){rejected=true;}
        check(rejected,label);
    }
    static byte[] hex(String h){return V200RequestFrameTest.hex(h);}
    static Map<String,byte[]> fixtures(Path p) throws Exception {
        Map<String,byte[]> r=new LinkedHashMap<>();for(String l:Files.readAllLines(p)){String[] v=l.split("\t");r.put(v[0],hex(v[1]));}return r;
    }
    static byte[] reply(int seq,int status,String text){
        byte[] str=text==null?new byte[0]:(text+"\0").getBytes(StandardCharsets.US_ASCII);
        byte[] p=new byte[20+str.length];V200RequestFrame.put32(p,0,8+str.length);
        V200RequestFrame.put32(p,12,status);System.arraycopy(str,0,p,20,str.length);
        return V200RequestFrame.encode(p,seq);
    }
    static void fixCrc(byte[] f){V200RequestFrame.put32(f,f.length-4,V200RequestFrame.crc32c(f,16,f.length-20));}
    public static void main(String[] args) throws Exception {
        Path root=Paths.get(args[0]);int seq=0x12345678;
        byte[] live=hex("5555aaaa3c0000005c79cca0edce764b280000005c79cca0ffffffff0000000000000000415554454c3a534145204a32353334008888777776156c0d");
        check("AUTEL:SAE J2534".equals(V200ReplyFrame.decode(live).text()),"Captured V200 identity with inclusive length");
        Map<String,byte[]> requests=fixtures(root.resolve("session-request-vectors.tsv"));
        check(Arrays.equals(requests.get("open"),V200Requests.open(seq)),"Independent open request bytes");
        check(Arrays.equals(requests.get("runmode"),V200Requests.configureRunMode(seq,2)),"Independent run-mode request bytes");
        check(Arrays.equals(requests.get("connect"),V200Requests.connect(seq,0x12340001,6,0,500000)),"Independent connect request bytes");
        Map<String,byte[]> replies=fixtures(root.resolve("reply-vectors.tsv"));
        for(byte[] f:replies.values()){
            V200ReplyFrame.Reply r=V200ReplyFrame.decode(f);r.requireSequence(seq);check(r.sequence==seq,"Reply correlation");
            for(int i=0;i<f.length;i++){final byte[] bad=f.clone();bad[i]^=1;rejects(()->V200ReplyFrame.decode(bad),"Every byte protected by validation");}
            for(int n=0;n<f.length;n++){final byte[] shortFrame=Arrays.copyOf(f,n);rejects(()->V200ReplyFrame.read(new ByteArrayInputStream(shortFrame)),"Every truncation rejected");}
            InputStream fragmented=new ByteArrayInputStream(f){public synchronized int read(byte[] b,int o,int l){return super.read(b,o,Math.min(l,1));}};
            check(V200ReplyFrame.read(fragmented).sequence==seq,"Bytewise fragmentation");
        }
        check(V200ReplyFrame.decode(replies.get("identity")).text().equals("AUTEL:SAE J2534"),"Session identity");
        check(V200ReplyFrame.decode(replies.get("version")).text().equals("V1.45"),"Version text");
        rejects(()->V200ReplyFrame.decode(replies.get("error")).requireSuccess(),"Device error propagated");
        check(V200ReplyFrame.decode(replies.get("unknown_tag")).unresolvedTag==0x1234,"Unknown tag preserved");
        byte[] noTerminator=replies.get("version").clone();noTerminator[noTerminator.length-5]=65;fixCrc(noTerminator);
        rejects(()->V200ReplyFrame.decode(noTerminator).text(),"Reject unterminated text");
        byte[] shortStatus=replies.get("ok").clone();V200RequestFrame.put32(shortStatus,16,4);fixCrc(shortStatus);
        V200ReplyFrame.Reply shortReply=V200ReplyFrame.decode(shortStatus);
        check(shortReply.trailing().length==4,"Preserve unused payload bytes");
        rejects(()->shortReply.status(),"Short status words rejected");
        byte[] independentOuter=replies.get("ok").clone();V200RequestFrame.put32(independentOuter,8,1);
        V200RequestFrame.put32(independentOuter,12,V200RequestFrame.MAGIC+independentOuter.length+1);
        V200ReplyFrame.decode(independentOuter).requireSequence(seq);check(true,"Native correlation uses inner sequence");
        InputStream zeroRead=new ByteArrayInputStream(replies.get("ok")){
            boolean first=true;public synchronized int read(byte[] b,int o,int l){if(first){first=false;return 0;}return super.read(b,o,l);}};
        check(V200ReplyFrame.read(zeroRead).sequence==seq,"Zero-read fallback");
        byte[] badLength=replies.get("ok").clone();V200RequestFrame.put32(badLength,16,Integer.MAX_VALUE);fixCrc(badLength);
        rejects(()->V200ReplyFrame.decode(badLength),"Valid CRC with invalid body length");
        byte[] log=replies.get("ok").clone();V200RequestFrame.put32(log,20,0x22223333);V200RequestFrame.put32(log,24,0x7f987654);fixCrc(log);
        rejects(()->V200ReplyFrame.decode(log),"Firmware logs not command replies");
        V200ReplyFrame.Reply special=V200ReplyFrame.decode(reply(0x04123456,0,null));
        check(special.hasSpecialSequence(),"Special sequence recognized");rejects(()->special.requireSequence(seq),"Special sequence not silently correlated");
        byte[] two=new byte[replies.get("ok").length*2];System.arraycopy(replies.get("ok"),0,two,0,two.length/2);System.arraycopy(replies.get("ok"),0,two,two.length/2,two.length/2);
        ByteArrayInputStream joined=new ByteArrayInputStream(two);V200ReplyFrame.read(joined);V200ReplyFrame.read(joined);check(joined.available()==0,"Coalesced frames");
        List<Integer> commands=new ArrayList<>();
        V200Session session=new V200Session(req->{
            V200RequestFrame.Request q=V200RequestFrame.decode(req);int command=V200RequestFrame.get32(q.payload(),16);commands.add(command);
            return V200ReplyFrame.decode(reply(q.sequence,0,command==0?"AUTEL:SAE J2534":command==11?"V1.45":null));
        },seq);
        rejects(()->session.connect(1,6,0,500000),"Cannot connect before open");
        session.open(2);check(session.state()==V200Session.State.READY,"Opening sequence reached ready");check("V1.45".equals(session.firmware()),"Version stored");
        session.connect(0x12340001,6,0,500000);check(session.state()==V200Session.State.CONNECTED,"Channel acknowledged");
        check(commands.equals(Arrays.asList(0,0x10004,11,2)),"Core command order");rejects(()->session.open(2),"No duplicate opening");
        for(int failAt=0;failAt<4;failAt++){
            final int failure=failAt;int[] count={0};
            V200Session broken=new V200Session(req->{V200RequestFrame.Request q=V200RequestFrame.decode(req);int n=count[0]++;
                if(n==failure)throw new EOFException("Synthetic timeout/truncation");
                return V200ReplyFrame.decode(reply(q.sequence,0,n==0?"AUTEL:SAE J2534":n==2?"V1.45":null));},seq);
            rejects(()->{broken.open(2);broken.connect(1,6,0,500000);},"Failure at each exchange");
            check(broken.state()==V200Session.State.FAILED,"Failure cannot become ready");check(count[0]==failure+1,"Stop after failure");
        }
        for(int scenario=0;scenario<3;scenario++){
            final int mode=scenario;
            V200Session broken=new V200Session(req->{V200RequestFrame.Request q=V200RequestFrame.decode(req);
                return V200ReplyFrame.decode(reply(q.sequence+(mode==0?1:0),mode==1?8:0,mode==2?"OTHER":"AUTEL:SAE J2534"));},seq);
            rejects(()->broken.open(2),"Reject stale/error/wrong identity");check(broken.state()==V200Session.State.FAILED,"Fail closed");
        }
        for(int failAt=1;failAt<4;failAt++){
            final int failure=failAt;int[] count={0};
            V200Session broken=new V200Session(req->{V200RequestFrame.Request q=V200RequestFrame.decode(req);int n=count[0]++;
                return V200ReplyFrame.decode(reply(q.sequence,n==failure?8:0,n==0?"AUTEL:SAE J2534":n==2?"V1.45":null));},seq);
            rejects(()->{broken.open(2);broken.connect(1,6,0,500000);},"Adapter rejects each remaining step");
            check(broken.state()==V200Session.State.FAILED,"Adapter failure propagated");check(count[0]==failure+1,"No commands after adapter rejection");
        }
        System.out.println("PASS: "+checks+" reply/session offline checks; synthetic fixtures only; no hardware I/O.");
    }
}

