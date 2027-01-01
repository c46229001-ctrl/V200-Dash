package local.v200;
import java.io.*;
import java.util.*;

/** Stateful ELM-style command layer. Supported CAN subset only; see command-coverage.txt.
 * Unsupported commands return ?, never a fabricated successful hardware action.
 */
public final class V200Elm {
    public interface Backend extends Closeable {
        default void background()throws IOException{}
        boolean supportsProtocol(int protocol);
        List<Response> query(int protocol,int header,Integer receiveId,byte[] request,int timeout,int maximum)throws IOException;
        int voltageMillivolts()throws IOException;
        void disconnect()throws IOException;
        default boolean supportsRawCan(){return false;}
        default List<Response> queryCan(int p,int h,Integer rx,byte[] request,int timeout,int max,boolean caf,boolean cfc)throws IOException{
            if(!caf || !cfc)throw new IOException("Raw CAN unavailable");return query(p,h,rx,request,timeout,max);
        }
    }
    public static final class Response {
        public final int id;private final byte[] data;
        public Response(int id,byte[] data){if(id<0 || id>0x7ff || data==null)throw new IllegalArgumentException();this.id=id;this.data=data.clone();}
        public byte[] data(){return data.clone();}
    }
}
