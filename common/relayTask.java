package common;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.zip.GZIPOutputStream;

import server.monitorWindow;


/**--------------
 * Name: relayTask
 * desc: for bidirect data transfer between two streams, 
 *       with optional gzip compression and monitoring support
------------------*/
public class relayTask implements Runnable {

    private final InputStream in;
    private final OutputStream out;
    private final boolean compress;
    private final monitorWindow monitor;
    private final boolean isUpload;


    private long rawBytes=0;
    private long compressedBytes=0;

    private countingOutputStream countingOut;



    /**--------------
     * constructor
     * @param in - the input stream to read data from
     * @param out - the output stream to write data to
     * @param compress - whether to compress the data
     * @param monitor - the monitor to update with transfer stats
     * @param isUpload - whether this is an upload task
     * @throws IOException - if an I/O error occurs
    -----------------*/
    public relayTask(InputStream in,
                    OutputStream out, 
                    boolean compress,
                    monitorWindow monitor,
                    boolean isUpload)throws IOException{
        this.in=in;
        this.compress = compress;
        this.isUpload=isUpload;
        this.monitor=monitor;

        countingOut =new countingOutputStream(out);
        this.out= compress ? new GZIPOutputStream(countingOut,true) : countingOut;

    }


    //gets total raw bytes trans,returns count
    public long getBytesTransferred(){
        return rawBytes;
    }



    // runs relay task, transferring data from in to out stream
    // updates monitor stats if monitor is provided, handles optional compression
    @Override
    public void run(){
        byte[] buffer = new byte[8192];
        int bytesRead;

        try{

            while ((bytesRead = in.read(buffer))!= -1){
                    
                rawBytes += bytesRead;
                //updating the number of bytes transfered
                

                if(monitor != null){
                    if(isUpload){
                        monitor.addRawUp(bytesRead);
                    }else{
                        monitor.addRawDown(bytesRead);
                    }
                }
                out.write(buffer,0,bytesRead);
                long currentCompressed= countingOut.getBytesWritten();
                long deltaCompressed= currentCompressed-compressedBytes;
                compressedBytes = currentCompressed;
            

            if(monitor !=null){
                if (isUpload){monitor.addCompressedUp(deltaCompressed);

                }else{
                    monitor.addCompressedDown(deltaCompressed);
                }
            }
        }

            if (compress && out instanceof GZIPOutputStream gz){
                gz.finish();
            }
             out.flush();

             compressedBytes = countingOut.getBytesWritten();
             if (monitor!= null){
                monitor.addCompressedUp(compressedBytes);
             }


        } catch (IOException e){
            System.err.println("RelayTask I/O error: " +e.getMessage());
            //connection is closed
        } finally{
            try{out.flush();} catch(IOException ignored){}
        }
    }
}

