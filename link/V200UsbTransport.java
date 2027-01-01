package local.v200;
import android.hardware.usb.*;
import java.io.*;
public final class V200UsbTransport implements Closeable {
 private final UsbDeviceConnection connection;private final UsbInterface iface;private final UsbEndpoint in,out;private volatile boolean closed;

 static UsbDevice find(UsbManager manager){for(UsbDevice d:manager.getDeviceList().values())if(d.getVendorId()==42405&&d.getProductId()==9539)return d;return null;}


 V200UsbTransport(UsbManager m,UsbDevice d)throws IOException{
  iface=d.getInterface(0);UsbEndpoint input=null,output=null;
  for(int i=0;i<iface.getEndpointCount();i++){UsbEndpoint e=iface.getEndpoint(i);if(e.getType()!=UsbConstants.USB_ENDPOINT_XFER_BULK)continue;if(e.getDirection()==UsbConstants.USB_DIR_IN)input=e;else output=e;}
  if(input==null||output==null)throw new IOException("V200 USB endpoints missing");in=input;out=output;
  connection=m.openDevice(d);if(connection==null)throw new IOException("V200 USB open failed");try{if(!connection.claimInterface(iface,true))throw new IOException("V200 USB interface busy");}catch(IOException|RuntimeException e){connection.close();throw e;}
 }
 public InputStream input(){return new InputStream(){final byte[] buffer=new byte[16384];int at,count;
  public int read()throws IOException{byte[] b=new byte[1];return read(b,0,1)<0?-1:b[0]&255;}
  public synchronized int read(byte[] b,int off,int len)throws IOException{if(len==0)return 0;if(closed)throw new IOException("V200 USB closed");if(at==count){count=connection.bulkTransfer(in,buffer,buffer.length,4500);at=0;if(count<=0)throw new IOException("V200 USB read timed out/disconnected");}int n=Math.min(len,count-at);System.arraycopy(buffer,at,b,off,n);at+=n;return n;}
 };}
 public OutputStream output(){return new OutputStream(){public void write(int b)throws IOException{write(new byte[]{(byte)b});}public synchronized void write(byte[] b,int off,int len)throws IOException{while(len>0){if(closed)throw new IOException("V200 USB closed");int n=connection.bulkTransfer(out,b,off,Math.min(len,16384),4500);if(n<=0)throw new IOException("V200 USB write failed");off+=n;len-=n;}}};}
 public void close(){if(closed)return;closed=true;try{connection.releaseInterface(iface);}finally{connection.close();}}
}

