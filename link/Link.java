package local.v200;

import android.app.PendingIntent;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothSocket;
import android.content.*;
import android.hardware.usb.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;

/** Single worker only. Close before changing transports. */
public final class Link implements Closeable {
    public final String mode;
    private final V200DeadlineExchange wire;
    private final V200ElmBackend backend;
    private static final UUID SERIAL = UUID.fromString("00001101-0000-1000-8000-00805f9b34fb");
    private boolean closed;

    // Permission is asynchronous. Continue reading over Bluetooth while Android asks.
    static String preferred(Context c,TransportChoice choice) {
        try {
            UsbManager m=(UsbManager)c.getSystemService(Context.USB_SERVICE);
            UsbDevice d=m==null?null:V200UsbTransport.find(m);
            if(d==null)return choice.choose("",false);
            boolean allowed=m.hasPermission(d);
            String selected=choice.choose(d.getDeviceName(),allowed);
            if(!allowed&&choice.ask()){
                Intent i=new Intent(c.getPackageName()+".V200_GRANT").setPackage(c.getPackageName());
                PendingIntent intent=PendingIntent.getBroadcast(c,d.getDeviceId(),i,
                    PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_ONE_SHOT);
                m.requestPermission(d,intent);
            }
            return selected;
        } catch(RuntimeException e){
            android.util.Log.w("V200","Cannot inspect USB",e);
            return "";
        }
    }

    public Link(Context c, BluetoothDevice device, String path) throws IOException {
        if (!path.isEmpty()) {
            UsbManager manager=(UsbManager)c.getSystemService(Context.USB_SERVICE);
            UsbDevice d=V200UsbTransport.find(manager);
            if(d==null||!path.equals(d.getDeviceName())||!manager.hasPermission(d))
                throw new IOException("USB removed or permission changed");
            V200UsbTransport port=new V200UsbTransport(manager,d);
            mode = "USB";
            wire = new V200DeadlineExchange(new V200StreamExchange(port.input(),port.output()),port,5000);
        } else {
            if(device == null) throw new IOException("Pair V200 or connect USB");
            mode = "Bluetooth";
            BluetoothSocket socket = device.createRfcommSocketToServiceRecord(SERIAL);
            try {
                // Bound connection attempts even when the adapter is switching modes.
                ScheduledExecutorService timeout=Executors.newSingleThreadScheduledExecutor();
                java.util.concurrent.atomic.AtomicBoolean dialing=new java.util.concurrent.atomic.AtomicBoolean(true);
                try {
                    timeout.schedule(()->{
                        if(dialing.compareAndSet(true,false))try{socket.close();}catch(IOException ignored){}
                    },8,TimeUnit.SECONDS);
                    socket.connect();
                    if(!dialing.compareAndSet(true,false))throw new IOException("Bluetooth dial timeout");
                } finally {dialing.set(false);timeout.shutdownNow();}
                wire = new V200DeadlineExchange(new V200StreamExchange(socket.getInputStream(),
                    socket.getOutputStream()),socket,5000);
            } catch (IOException | RuntimeException e) {
                try { socket.close(); } catch (IOException ignored) {}
                throw e;
            }
        }
        backend = new V200ElmBackend(new V200Session(wire,new java.security.SecureRandom().nextInt()));
    }

    byte[][] group(List<int[]> rows)throws IOException{return backend.group(rows,mode.equals("Bluetooth"));}
    void setPace(int millis,int pause){boolean bt=mode.equals("Bluetooth");backend.setPace(bt?millis:100,bt?pause:0);}
    boolean deferred(){return backend.deferred;}
    long waited(){return backend.slept;}
    void pageChanged()throws IOException{backend.pageChanged();}
    public synchronized byte[] read(int header,int pid) throws IOException {
        if (closed) throw new IOException("V200 link closed");
        if (pid < 0x100) throw new IOException("Expected service and PID");
        byte[] request = pid > 0xffff ? new byte[]{(byte)(pid>>>16),(byte)(pid>>>8),(byte)pid}
            : new byte[]{(byte)(pid>>>8),(byte)pid};
        int service = request[0]&255;
        if (pid > 0xffffff || (service!=1 && service!=0x21 && service!=0x22))
            throw new IOException("Only dashboard reads allowed");
        Integer rx = header==0x7df ? Integer.valueOf(0x7e8) : null;
        for (V200Elm.Response reply : backend.query(6,header,rx,request,85,1)) {
            byte[] data=reply.data();
            if (data.length>request.length && (data[0]&255)==service+64)
                return Arrays.copyOfRange(data, request.length, data.length);
        }
        return null;
    }

    public synchronized void close() {
        if(closed) return;
        closed=true;
        try { backend.close(); }
        catch (IOException | RuntimeException e) { android.util.Log.w("V200","Session close unconfirmed",e); }
        finally {
            try { wire.close(); }
            catch(IOException e) { android.util.Log.w("V200","Transport close failed",e); }
        }
    }
}
