package common;
import java.io.IOException;
import java.io.OutputStream;

/**--------------
 * Name: countingOutputStream
 * @param out - the underlying OutputStream to wrap
 * desc: an OutputStream that counts the number of bytes written
 *       used for monitoring data trans stats
-----------------*/
public class countingOutputStream extends OutputStream{

    private final OutputStream out;
    private long bytesWritten = 0;

    public countingOutputStream(OutputStream out){
        this.out=out;
    }

    // writes a single bytes and incr the count
    @Override
    public void write(int b) throws IOException{
        out.write(b);
        bytesWritten++;
    }
    /**--------------
     * Name write
     * @param b - the byte array to write
     * @param off - the offset in the byte array to start writing from
     * @param len - the number of bytes to write
     * @throws IOException - if writing fails
     * desc: overrides the write method to write a byte array 
     *       and update the byte count accordingly
    -----------------*/
    @Override
    public void write(byte[]b,int off,int len)throws IOException{

        out.write(b,off,len);
        bytesWritten+=len;
    }

    // flsuh the stream
    @Override
    public void flush() throws IOException{
        out.flush();
    }
    //closes the stream
    @Override
    public void close() throws IOException{
        out.close();
    }
    //gets total bytes written returns the count 
    public long getBytesWritten(){
        return bytesWritten;
    }
    
}
