package common;
import java.io.*;


/**--------------
 * Name: protocolFrame
 * desc: frame-based protocol for encode decode messages,
 *       each frame has byte type, 4 byte length, and payload
-----------------*/
public class protocolFrame {


    /**----------------
     * Name: writeFrame
     * @param out - the OutputStream to write the frame to
     * @param type - the frame type ident
     * @param payload - the frame payload as a byte array
     * @throws IOException - if writing to the stream fails
     * desc: encodes a frame with the given type and payload, writes it to the output stream
    -------------------*/
    public static void writeFrame(OutputStream out, int type, byte[] payload)
        throws IOException{

            DataOutputStream dOs= new DataOutputStream(out);

            dOs.writeByte(type);
            dOs.writeInt(payload.length);
            dOs.write(payload);
            dOs.flush();
        }

    /**----------------
     * Name: readFrame
     * @param in - the InputStream to read the frame from
     * @return a Frame object containing the type and payload
     * @throws IOException - if reading from the stream fails or frame is malformed
     * desc: reads fram returns decoded frame object
    -------------------*/
    public static Frame readFrame(InputStream in)
        throws IOException {
            DataInputStream dIs = new DataInputStream(in);

            int type = dIs.readUnsignedByte();
            int len = dIs.readInt();

            if (len <0 || len > 1_000_000)
                throw new IOException("Bad frame length");

            byte[] data= dIs.readNBytes(len);

            if (data.length != len)
                throw new IOException("Short frame read");

            return new Frame(type,data);
        }


    
    /**--------------
     * Name: Frame- constructor
     * @param t frame type identifier
     * @param p frame payload as a byte array
    -----------------*/
    public static class Frame {
        public final int type;
        public final byte[] payload;


        public Frame(int t, byte[] p){
            type= t;
            payload= p;
        }
    }
    
}
