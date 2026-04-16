package server;

import java.io.*;
import java.net.Socket;
import java.net.SocketException;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ConcurrentHashMap;
import java.util.zip.GZIPInputStream;

import common.protocolFrame;
import common.relayTask;
import common.tunnelLogger;

// imports

/**--------------
 * Name: clientHandler
 * desc: handles a single client connection, 
 *       including authentication, 
 *       destination parsing, 
 *       and setting up relay tasks for data 
 *       transfer between client and target server
-----------------*/
public class clientHandler implements Runnable {

    private static final String AUTH_TOKEN = "student-demo-key";
    // authenticator tokens

    private static final ConcurrentHashMap<String,Integer> 
        connectionCounts= new ConcurrentHashMap<>();
    private static final int MAX_PER_IP = 5;


    private final Socket clientsSocket;
    private final monitorWindow monitor;


    /**
     * constructs clienthandler
     * @param clientSocket - client socket to handle
     * @param monitor - gui monitor to update with connection stats
     */
    public clientHandler(Socket clientSocket, monitorWindow monitor) {
        this.clientsSocket = clientSocket;
        this.monitor=monitor;
    }

    @Override
    public void run() {


        String ip= clientsSocket.getInetAddress().getHostAddress();
        // users Ip

        try{
        clientsSocket.setSoTimeout(0);
        //disabling timout for client socket

        }catch(SocketException e){
            tunnelLogger.error("Failed to set clietn socket timeout for "+
            ip + " : "+ e.getMessage());
        }
        
        connectionCounts.merge(ip, 1,Integer::sum);
        //calculates the count of connections from diff ip

        if(connectionCounts.get(ip)> MAX_PER_IP){
            tunnelLogger.warn("LIMIT "+ ip);
            closeClient();
            decrementIp(ip);

            return;
        }

        Socket targetSocket = null;
        relayTask c2t= null;
        relayTask t2c = null;


        
        try (
            InputStream clientIn = clientsSocket.getInputStream();
            OutputStream clientOut = clientsSocket.getOutputStream();
               
    ) { 

        //--------------------
        // Options frames (for compression negotiation)
        //--------------------


        protocolFrame.Frame opt=
            protocolFrame.readFrame(clientIn);
        
        boolean compress = false; //default compression

        if (opt.type == 5){
            //parse compression options
            String s = new String(opt.payload, StandardCharsets.UTF_8);
        compress= s.contains("COMPRESS=true");

        //sends back servers compression conf frame type 6
        protocolFrame.writeFrame
            (clientOut, 6, (
                "COMPRESS="+compress).getBytes(
                    StandardCharsets.UTF_8));

        }

        //--------------------
        // authentication Frame
        //--------------------

        // reads auth frame from client exects type 1
        protocolFrame.Frame auth = 
            protocolFrame.readFrame(clientIn);
        
        if (auth.type != 1){
            tunnelLogger.warn("Expected AUTH FRAME from "+ip);
            return;
        }

        //extract and validate auth token
        String token = 
            new String(auth.payload, StandardCharsets.UTF_8);
        
        if (!AUTH_TOKEN.equals(token)){
            tunnelLogger.warn("Authentication failed from "+ip);
            //frame type 4 auth failure
            protocolFrame.writeFrame(
                clientOut, 4, 
                "AUTH_FAIL".getBytes(StandardCharsets.UTF_8));
            return;

        }

        // if sending auth success response frame type 3!
        protocolFrame.writeFrame(
            clientOut, 3, "OK".getBytes(StandardCharsets.UTF_8));



        //--------------------
        // destination frame
        //--------------------


        // reads destination frame from client expects type 2
        protocolFrame.Frame destFrame= 
            protocolFrame.readFrame(clientIn);
        
        if (destFrame.type != 2){
            tunnelLogger.warn("Expected Destination frame from "+ip);
            return;}


        // parse dest string-> format: host:port)
        String destination = new String(
            destFrame.payload, StandardCharsets.UTF_8);
        
        
        String[] parts = destination.split(":",2);

        
        if (parts.length !=2){
           tunnelLogger.warn("Invalid destination format from "+ip);
            return;
        }

        String host = parts[0];
        
        // parse and val port number
        int port; 
        try{
            port = Integer.parseInt(parts[1]);

        } catch(NumberFormatException e){
             tunnelLogger.warn("Invalid port from "+ip);
            return;
            // not a number
        }

        if (port <1 || port>65535){
             tunnelLogger.warn("Bad port, out of range 1-65535 from "+ip);
            return;
            // bad numbering
        }


        tunnelLogger.info("Tunneling ... " + host + ":" + port);


        //--------------------
        // connecting to target
        //--------------------


        //attempts to connect to target dest
        targetSocket = new Socket();
        try {
            targetSocket.connect(
                new java.net.InetSocketAddress(
                    host,port), 5000);// 5 sec timeout
        } catch (IOException e){
            tunnelLogger.warn("Connection to target failed for "+host+" : "+
                port + " : "+
                e.getMessage());
                //connection failure is type 7
            protocolFrame.writeFrame(
                clientOut, 7, (
                    "CONNECT_FAIL: "+
                     e.getMessage()).getBytes(
                        StandardCharsets.UTF_8));
            return;
        }
        targetSocket.setSoTimeout(30000); 
        // read timeout on targetsocket set to 30 sec


        // type 8 frame successful
        protocolFrame.writeFrame(
            clientOut, 8, "CONNECTED".getBytes(StandardCharsets.UTF_8));
        // success woohoo
            


        //--------------------
        // relay's
        //--------------------

        InputStream targetIn= targetSocket.getInputStream();
        OutputStream targetOut= targetSocket.getOutputStream();

        //applies decompression to client if not enabled
        InputStream processedClientIn= compress ? new GZIPInputStream(clientIn):clientIn;

        //client -> target with compression if enabled
        c2t = 
            new relayTask(processedClientIn, targetOut,false,monitor,true);
           
        //target -> client with decompression if needed
        t2c = 
            new relayTask(targetIn, clientOut,compress,monitor,false);
            

        //starts both relay threads for cocurrent bidrectional transfer
        Thread t1 = new Thread(c2t);
        Thread t2 = new Thread(t2c);

        t1.start();
        t2.start();

        //wait for both trheads to complete closes when either side closes connection
        t1.join();
        t2.join();

        
        //--------------------
        // Logging results
        //--------------------

        long uploaded = c2t.getBytesTransferred();
        long downloaded = t2c.getBytesTransferred();

        tunnelLogger.info("Tunnel closed | IP=" + ip + 
            " | up=" + uploaded +
            " | down=" + downloaded );

    } catch (Exception e){
        tunnelLogger.error("Client error from " +
            ip+ " : "+ e.getMessage());

    } finally{
        //closes target socket if open
        try {
            if (targetSocket != null) targetSocket.close();

        } catch(IOException ignored){}//ignored cleanup errors
        //updates window with connection closed 
        if (monitor!= null){
            monitor.connectionClosed();
        }

        closeClient();
        decrementIp(ip);
    }
}

//closes client
private void closeClient(){
    try{
        clientsSocket.close();
    } catch(IOException ignored){}
}


/** decrements the connection count for the given IP address 
@param ip- the IP address to descrement
*/
private void decrementIp(String ip){
    connectionCounts.computeIfPresent(ip, (k,v) -> v <= 1 ? null : v-1);

}

}