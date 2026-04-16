package server;

import javax.swing.*;
import java.awt.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;


/**--------------
 * Gui class to monitor tls client activity irt. 
 * shows rt connections, data transfer rates, compression ratios, etc.
-----------------*/
public class monitorWindow extends JFrame{

    private final AtomicLong rawUp= new AtomicLong();
    private final AtomicLong rawDown= new AtomicLong();
    private final AtomicLong compressedUp = new AtomicLong(); 
    private final AtomicLong compressedDown = new AtomicLong(); 

    // compression lable = rawBytes
    private final AtomicInteger activeConnections = new AtomicInteger();


        // ------------------
        // labels
        // ------------------

    private final JLabel upLabel;
    private final JLabel downLabel;
    private final JLabel upSpeedLabel;
    private final JLabel downSpeedLabel;
    private final JLabel ratioLabel;
    private final JLabel connectionLabel;
    private final JLabel timeLabel;
    // total upload/download bytes, current upload/download speed, 
    // compression ratio, active connections, elapsed time
    

    
    private long startTime;
    private long lastUpCompressed= 0;// prev compressed upload count for speed calc
    private long lastDownCompressed= 0;// prev compressed download count for speed calc


    private final boolean compressEnabled;

    /**
     * constructs the monitor window
     * @param compressEnabled - whether compress enabled or not
     */
    public monitorWindow(boolean compressEnabled){

        this.compressEnabled= compressEnabled;

        setTitle("TLS Client Monitor");
        setSize(900,450);
        setLayout(new GridLayout(7,1));
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);


        // ------------------
        // defaults for labels
        // ------------------

        upLabel = new JLabel("Upload: 0 B");
        downLabel= new JLabel("Download: 0 B");
        upSpeedLabel= new JLabel("Upload Speed: 0 B/s");
        downSpeedLabel = new JLabel("Download Speed: 0 B/s");
        ratioLabel= new JLabel("Compression Ratio: N/A");
        connectionLabel = new JLabel("Active Connections: 0");
        timeLabel = new JLabel("Time: 0 sec");

        // ------------------
        // adding labels
        // ------------------
        add(upLabel);
        add(downLabel);
        add(upSpeedLabel);
        add(downSpeedLabel);
        add(ratioLabel);
        add(connectionLabel);
        add(timeLabel);

        startTime= System.currentTimeMillis();

        Timer t = new Timer(1000, e-> updateStats());
        t.start();
        setVisible(true);


    }


    // updates the statistic display with current trans rates and tots.
    private void updateStats(){
        long seconds = (System.currentTimeMillis()-startTime)/1000;
        timeLabel.setText("Time: "+ seconds + " sec");

        long currentUpCompressed=compressedUp.get();
        long currentDownCompressed= compressedDown.get();

        long upSpeed= currentUpCompressed-lastUpCompressed;
        long downSpeed= currentDownCompressed-lastDownCompressed;

        lastUpCompressed=currentUpCompressed;
        lastDownCompressed=currentDownCompressed;

        upSpeedLabel.setText("Upload Speed: " + upSpeed+ " /s");
        downSpeedLabel.setText("Download Speed "+ downSpeed+ " /s");

        long totalRaw = rawUp.get() + rawDown.get();
        long totalCompressed= compressedUp.get() + compressedDown.get();

        if (compressEnabled && totalRaw >0){
            double ratio = (double)(totalCompressed/totalRaw);
            ratioLabel.setText(String.format("Compression Ratio: %.2f",ratio));
        }


    }

    
    
    //formats bytes into normal readable string format ( returns in B,KB,MB,GB )
    private String formatBytes(long bytes){
        if (bytes <1024) return bytes+ " B";
        if (bytes < (1024 *1024)) return String.format("%.2f KB", bytes /1024.0);
        if (bytes < (1024 * 1024 *1024)) return String.format("%.2f MB", bytes / (1024.0 *1024.0));
        return String.format("%.2f Gb" ,bytes/ (1024*1024 * 1024))+ " ";
    }

    // adds raw upload bytes into stats
    public void addRawUp(long b){
        
        long v= rawUp.addAndGet(b);
        SwingUtilities.invokeLater(()->
            upLabel.setText("Uploaded: " +formatBytes(v))
        );

    }


    //adds raw download bytes into states
    public void addRawDown(long b){

        long v = rawDown.addAndGet(b);

        SwingUtilities.invokeLater(()->
            downLabel.setText("Downloaded: "+ formatBytes(v))
        );

    }

    //adds compressed upload bytes 
    public void addCompressedUp(long b){
      compressedUp.addAndGet(b);
    
    }

    // adds compressed download bytes
    public void addCompressedDown(long b){
      compressedDown.addAndGet(b);
    
    }



    // active connection count
    public void connectionOpened(){
        int v = activeConnections.incrementAndGet();
        SwingUtilities.invokeLater(()->
            connectionLabel.setText("Active Connections: " +v)
        );
    }



    //decrements active connection count
     public void connectionClosed(){
        int v = activeConnections.decrementAndGet();
        SwingUtilities.invokeLater(()->
            connectionLabel.setText("Active Connections: " +v)
        );
    }


    
}
