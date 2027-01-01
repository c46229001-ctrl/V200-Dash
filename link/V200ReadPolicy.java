package local.v200;
import java.io.IOException;
/** Dashboard/read-only scope, checked before any adapter I/O. */
public final class V200ReadPolicy {
    public static void check(byte[] request,int timeout,int maximum)throws IOException {
        if(request==null || request.length==0 || timeout<0 || timeout>1020 || maximum<1 || maximum>64)
            throw new IOException("Invalid diagnostic request bounds");
        int service=request[0]&255, length=request.length;
        boolean read=(service==1 || service==9 || service==0x21)?length==2:
            (service==2 || service==0x22)?length==3:
            (service==3 || service==7 || service==10)?length==1:false;
        if(!read)throw new IOException("Only supported read-data requests are allowed");
    }
}

