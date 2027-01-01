package local.v200;
/** Recovered request builders for offline analysis only.
 * No connection code. The appropriate session initialization is still unverified.
 */
public final class V200Requests {
    private V200Requests() {}
    /** Default session name read directly from driver .rdata at 0x1002e450. */
    public static byte[] open(int sequence) {
        byte[] name="J2534-1:MAXI FLASH PRO1".getBytes(java.nio.charset.StandardCharsets.US_ASCII);
        byte[] payload=header((20+name.length+1+3)&~3, -1, 0, 0);
        System.arraycopy(name,0,payload,20,name.length);
        return V200RequestFrame.encode(payload,sequence);
    }
    /** PassThruOpen -> Ioctl 0x10004: SCONFIG_LIST {1, [{0, runMode}]}.
     * Driver default is 2; it may override this from oem_run_mode.txt.
     */
    public static byte[] configureRunMode(int sequence, int runMode) {
        if(runMode<1 || runMode>3) throw new IllegalArgumentException("Run mode must be 1..3");
        byte[] p=header(32,-1,1,0x10004);
        V200RequestFrame.put32(p,20,1);
        V200RequestFrame.put32(p,24,0);
        V200RequestFrame.put32(p,28,runMode);
        return V200RequestFrame.encode(p,sequence);
    }
    /** Channel identifier is chosen by the host, not returned by the adapter. */
    public static byte[] connect(int sequence,int channel,int protocol,int flags,int baud) {
        if(baud<=0) throw new IllegalArgumentException("Positive baud required");
        byte[] p=header(32,channel,0,2);
        V200RequestFrame.put32(p,20,protocol);
        V200RequestFrame.put32(p,24,flags);
        V200RequestFrame.put32(p,28,baud);
        return V200RequestFrame.encode(p,sequence);
    }
    private static byte[] header(int length,int channel,int kind,int command) {
        byte[] p=new byte[length];
        V200RequestFrame.put32(p,0,length);
        V200RequestFrame.put32(p,8,channel);
        V200RequestFrame.put32(p,12,kind);
        V200RequestFrame.put32(p,16,command);
        return p;
    }
    public static byte[] disconnect(int sequence,int channel){return V200RequestFrame.encode(header(20,channel,0,3),sequence);}
    /** Recovered zero-input Ioctl form; explicit methods restrict scope. */
    public static byte[] clearReceive(int sequence,int channel){return V200RequestFrame.encode(header(20,channel,1,8),sequence);}
    public static byte[] readBattery(int sequence){return V200RequestFrame.encode(header(20,-1,1,3),sequence);}
    public static byte[] close(int sequence){return V200RequestFrame.encode(header(20,-1,0,1),sequence);}
    public static byte[] stopFilter(int sequence,int channel,int filter){
        byte[] p=header(24,channel,0,9);V200RequestFrame.put32(p,20,filter);return V200RequestFrame.encode(p,sequence);
    }
    /** Native PassThruStartMsgFilter limits each mask/pattern/flow data to 12 bytes. */
    public static byte[] startFilter(int sequence,int channel,int type,V200Diagnostics.Message mask,
            V200Diagnostics.Message pattern,V200Diagnostics.Message flow){
        if(type<1 || type>3 || mask==null || pattern==null || (type==3)!=(flow!=null))throw new IllegalArgumentException("Invalid filter arguments");
        V200Diagnostics.Message[] records=flow==null?new V200Diagnostics.Message[]{mask,pattern}:new V200Diagnostics.Message[]{mask,pattern,flow};
        int length=24;for(V200Diagnostics.Message m:records){
            if(m.data().length>12 || m.protocol!=mask.protocol || m.txFlags!=mask.txFlags || m.data().length!=mask.data().length)
                throw new IllegalArgumentException("Filter records must share protocol, flags and data size");
            length+=m.recordSize();
        }
        byte[] p=header(length,channel,0,8);V200RequestFrame.put32(p,20,type);int offset=24;
        for(V200Diagnostics.Message m:records){m.put(p,offset);offset+=m.recordSize();}return V200RequestFrame.encode(p,sequence);
    }
    /** VCIV200432.dll PassThruReadVersion @ 0x10013600.
     * Sequence is inserted by V200RequestFrame.encode.
     */
    public static byte[] readFirmwareVersion(int sequence) {
        byte[] payload = new byte[20];
        V200RequestFrame.put32(payload, 0, 20);
        V200RequestFrame.put32(payload, 8, -1);
        V200RequestFrame.put32(payload, 12, 0);
        V200RequestFrame.put32(payload, 16, 0x0b);
        return V200RequestFrame.encode(payload, sequence);
    }
}

