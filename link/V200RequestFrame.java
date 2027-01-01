package local.v200;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;

/** Offline reconstruction of VCIV200432.dll's NON-RAW request envelope.
 * Source routine 0x10003130, DLL SHA256 recorded in README.txt.
 * NOT a verified Bluetooth protocol, response decoder, or vehicle command API.
 * Pure Java; no network, Bluetooth, USB, or Android APIs.
 */
public final class V200RequestFrame {
    public static final int MAGIC = 0xAAAA5555;
    // Conservative local allocation policy, not a claimed protocol maximum.
    public static final int MAX_FRAME_BYTES = 16384;
    private V200RequestFrame() {}

    public static int crc32c(byte[] bytes, int offset, int length) {
        if (offset < 0 || length < 0 || offset > bytes.length - length)
            throw new IndexOutOfBoundsException();
        // Vendor loop starts at zero and has NO final complement.
        int crc = 0;
        for (int i = offset; i < offset + length; i++) {
            crc ^= bytes[i] & 255;
            for (int bit = 0; bit < 8; bit++)
                crc = (crc >>> 1) ^ ((crc & 1) != 0 ? 0x82F63B78 : 0);
        }
        return crc;
    }

    public static byte[] encode(byte[] requestPayload, int sequence) {
        if (requestPayload == null || requestPayload.length < 8
                || requestPayload.length > MAX_FRAME_BYTES - 20)
            throw new IllegalArgumentException("Request payload must be 8..16364 bytes");
        byte[] frame = new byte[requestPayload.length + 20];
        put32(frame, 0, MAGIC);
        put32(frame, 4, frame.length);
        put32(frame, 8, sequence);
        put32(frame, 12, MAGIC + frame.length + sequence);
        System.arraycopy(requestPayload, 0, frame, 16, requestPayload.length);
        put32(frame, 20, sequence); // Native encoder overwrites payload offset +4.
        put32(frame, frame.length - 4, crc32c(frame, 16, requestPayload.length));
        return frame;
    }

    public static Request decode(byte[] frame) throws IOException {
        if (frame == null || frame.length < 28 || frame.length > MAX_FRAME_BYTES)
            throw new IOException("Invalid request frame size");
        int total = get32(frame, 4), seq = get32(frame, 8);
        if (get32(frame, 0) != MAGIC || total != frame.length)
            throw new IOException("Invalid request magic or length");
        if (get32(frame, 12) != MAGIC + total + seq)
            throw new IOException("Header sum mismatch");
        if (get32(frame, 20) != seq)
            throw new IOException("Payload sequence mismatch");
        if (get32(frame, total - 4) != crc32c(frame, 16, total - 20))
            throw new IOException("Payload CRC mismatch");
        return new Request(seq, Arrays.copyOfRange(frame, 16, total - 4));
    }

    /** Reads one outgoing-format frame from a capture/replay stream.
     * It intentionally does not resynchronize corrupted data or parse replies.
     */
    public static Request read(InputStream input) throws IOException {
        byte[] header = new byte[16];
        readFully(input, header, 0, 16);
        int total = get32(header, 4);
        if (get32(header, 0) != MAGIC || total < 28 || total > MAX_FRAME_BYTES)
            throw new IOException("Invalid request header");
        byte[] frame = Arrays.copyOf(header, total);
        readFully(input, frame, 16, total - 16);
        return decode(frame);
    }

    private static void readFully(InputStream in, byte[] data, int off, int len) throws IOException {
        while (len > 0) {
            int n = in.read(data, off, len);
            if (n < 0) throw new java.io.EOFException("Truncated request frame");
            if (n == 0) {
                int value = in.read();
                if (value < 0) throw new java.io.EOFException("Truncated request frame");
                data[off++] = (byte)value; len--;
            } else { off += n; len -= n; }
        }
    }
    static int get32(byte[] data, int offset) {
        return (data[offset] & 255) | ((data[offset+1] & 255) << 8)
                | ((data[offset+2] & 255) << 16) | ((data[offset+3] & 255) << 24);
    }
    static void put32(byte[] data, int offset, int value) {
        for (int n=0;n<4;n++) data[offset+n]=(byte)(value >>> (8*n));
    }
    public static final class Request {
        public final int sequence;
        private final byte[] payload;
        private Request(int sequence, byte[] payload) { this.sequence=sequence; this.payload=payload; }
        public byte[] payload() { return payload.clone(); }
    }
}

