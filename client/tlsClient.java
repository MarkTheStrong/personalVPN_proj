package client;

import javax.net.ssl.*;

import common.protocolFrame;
import common.relayTask;
import common.tunnelLogger;

import java.io.*;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.security.cert.Certificate;
import java.security.cert.X509Certificate;
import java.util.Collection;
import java.util.List;
import java.util.Properties;
import java.util.zip.GZIPInputStream;

//imports

/** ---------------
* Name: tlsClient
* desc: A TLS vpn client implemention, connects securely through to a TLS server'
*       It supports mutual authentication, compression, and tunneling to target destination.
-------------------*/

public class tlsClient {

    private static final String AUTH_TOKEN = "student-demo-key"; // for the authenticator token
    private static final int CONNECT_TIMEOUT_MS = 5000;
    private static final int READ_TIMEOUT_MS= 10000;

    private final String host; 
    private final int port;
    // the host and port of the TLS server to connect to, set through the constructor


    /** --------------
    * Name: tlsClient
    * @param host - the TLS server host
    * @param port - the TLS server port
    * desc: constructor to initialize the TLS client with the server's host and port
    ------------------*/

    public tlsClient(String host, int port){

        this.host = host;
        this.port = port;

    }

    
    /** --------------
    * Name: start
    * desc: starts the TLS client and establishes a secure connection to the server
    ------------------*/
    public void start() {

        tunnelLogger.info(
            "Starting TLS client to "+host +":"+port);



        try{
            // creats sllcontext with mutual tls auth
            SSLContext context = createSSLContext();
            SSLSocketFactory factory = context.getSocketFactory();

            // creating a initial tcp connection->server
            Socket tcpSocket = new Socket();
            tcpSocket.connect(
                new InetSocketAddress(host,port),
                CONNECT_TIMEOUT_MS
            );

            // wraps the tcp sock in a ssl soc for encryption and auth.
            // also sets up the console reader for user input
            try (SSLSocket socket = 
                    (SSLSocket) factory.createSocket(tcpSocket,host,port,true);
                BufferedReader console =
                    new BufferedReader(new InputStreamReader(System.in))
            ){

        //--------------------
        // TLS setup
        //--------------------

                //only allow TLSv1.3 for security,
               
                socket.setEnabledProtocols(
                    new String[]{"TLSv1.3"});
                socket.setSoTimeout(READ_TIMEOUT_MS); //sets read timeout to prevent hanging if server doesn't respond

                // Enable hostname verification to prevent Man-in-middle
                SSLParameters params= 
                    socket.getSSLParameters();
                params.setEndpointIdentificationAlgorithm("HTTPS");
                socket.setSSLParameters(params);

                socket.startHandshake();

                //aditional manual validation of server certificiate
                validateServerCerttificate(socket);

                InputStream rawIn = socket.getInputStream();
                OutputStream rawOut = socket.getOutputStream();


        //--------------------
        // compression option
        //--------------------

                //compression negotiaion
                System.out.print("Enable compression? (true/false): ");
                boolean compress= 
                    Boolean.parseBoolean(console.readLine().trim()
            
                );
                protocolFrame.writeFrame(
                    rawOut, 5, (
                        "COMPRESS=" +compress).getBytes(
                            StandardCharsets.UTF_8)
                
                );
                protocolFrame.Frame optResp = 
                    protocolFrame.readFrame(rawIn);
                
                if (optResp.type!=6){
                    System.out.println("Server rejected options");
                    return;
                }

                //changes it to 1-0 
                System.out.println("Server options: "+ new String(
                    optResp.payload, StandardCharsets.UTF_8)
                );

        //--------------------
        // destiniation input
        //--------------------


                // dest input
                System.out.print("Destination (host:port): ");
                String dest = console.readLine().trim();

                if(!dest.contains(":")){
                    System.out.println("Bad destination format");
                    return;
                }
        //--------------------
        // authentication
        //--------------------

                protocolFrame.writeFrame(
                    rawOut, 1, AUTH_TOKEN.getBytes(
                        StandardCharsets.UTF_8));

                protocolFrame.Frame authResp = 
                    protocolFrame.readFrame(rawIn);
                if (authResp.type !=3){
                    System.out.println("Auth failed");
                    return;
                }



        //--------------------
        // destination
        //--------------------


                protocolFrame.writeFrame(
                    rawOut, 2, dest.getBytes(StandardCharsets.UTF_8));

                //reading response for auth
                protocolFrame.Frame connectResp= protocolFrame.readFrame(rawIn);
                if (connectResp.type !=7){
                    System.out.println("Connection to destination failed: "+ new String(
                        connectResp.payload, StandardCharsets.UTF_8)
                    );
                    return;
                
                } else if (connectResp.type ==8){
                    System.out.println("Unexpected response from server "
                    );
                    return;
                }

                System.out.println(
                    "Tunneling established");
                System.out.println(
                    "Type raw requests: ");

        // -------------------
        // Applying decompression
        // -------------------

                InputStream tunnelIn = compress ? new GZIPInputStream(rawIn) : rawIn;

        

        // -------------------
        // Relay threads
        // -------------------


        relayTask consoleToServer = 
                new relayTask(System.in, rawOut, compress,null,true);
        relayTask serverToConsole=
                new relayTask(tunnelIn, System.out, false,null,false);


                Thread t1 = new Thread(consoleToServer);
                Thread t2 = new Thread(serverToConsole);


                t1.start();
                t2.start();

                t1.join();
                t2.join();
            } catch (Exception e){
                e.printStackTrace();
            }
        }catch (Exception e){
                e.printStackTrace();}
    }



        

    /** --------------
     * Name: createSSLContext
     * @return SSLContext - the initialized SSLContext with key and trust managers
     * @throws Exception - if ssl context fails
     * desc: creates and initializes the SSLContext (client), 
     *       loads the keystore and truststore for mutual auth
    ------------------*/

    private SSLContext createSSLContext() throws Exception{
        // load certificate configuration from properties file
        Properties config = new Properties();
        try (FileInputStream fis = new FileInputStream("cert/client.properties")) {
            config.load(fis);
        }

        String ksPath = config.getProperty("client.keystore", "cert/client.p12");
        String ksPassword = config.getProperty("client.keystore.password", "password");
        String tsPath = config.getProperty("client.truststore", "cert/client-truststore.p12");
        String tsPassword = config.getProperty("client.truststore.password", "password");
        // all of the passwords paths needed for the keystore and truststore

        //--------------------
        // keystore
        //--------------------

        KeyStore keyStore = KeyStore.getInstance("PKCS12");
        try (FileInputStream fis = new FileInputStream(ksPath)) {
            keyStore.load(fis, ksPassword.toCharArray());
        }

        KeyManagerFactory kmf =
            KeyManagerFactory.getInstance("SunX509");
        kmf.init(keyStore, ksPassword.toCharArray());

        //--------------------
        // truststore -adds mutual authentication
        //--------------------

        KeyStore trustStore = KeyStore.getInstance("PKCS12");
        try (FileInputStream fis = new FileInputStream(tsPath)) {
            trustStore.load(fis, tsPassword.toCharArray());
        }

        TrustManagerFactory tmf = 
            TrustManagerFactory.getInstance("SunX509");
        tmf.init(trustStore);

        SSLContext context = 
            SSLContext.getInstance("TLSv1.3");
        
        context.init(kmf.getKeyManagers(),
            tmf.getTrustManagers(),
            null);

        return context;
    }


    /**--------------
     * Name: validateServerCertificate
     * @param socket - the SSLSocket after handshake is completed
     * @throws Exception - if validation fails
     * desc: performs additional man validation of certificate, checks server cert
     *       san against expected host
    -----------------*/
    private void validateServerCerttificate(SSLSocket socket)throws Exception{
        SSLSession session= socket.getSession();
        Certificate[] cert= session.getPeerCertificates();

        if (cert.length==0){
            throw new SSLException("No server certificate presented");

        }
        X509Certificate serverCertificate= (X509Certificate) cert[0];

        Collection<List<?>> sanList= serverCertificate.getSubjectAlternativeNames();

        boolean matchFound=false;

        if (sanList!= null){
            for(List<?>sanItem:sanList){
                Integer type= (Integer) sanItem.get(0);
                String value= sanItem.get(1).toString();

                if(type==2 && value.equalsIgnoreCase(host)){
                    matchFound=true;
                    break;
                }
            }
        }
        if(!matchFound){
            throw new SSLException("Server certificate San does not match expected host: "+host);
        }

        
    }

    /**--------------
     * name: main
     * @param args - expects 2 arguments: server host and port
     * desc: entry point of the TLS client
    -----------------*/
    public static void main(String[] args) {
        if (args.length != 2) {
            System.out.println("Usage: java tlsClient <host> <port>");
            System.exit(1);
        }

        String host = args[0];
        int port = Integer.parseInt(args[1]);

        tlsClient client = new tlsClient(host, port);
        client.start();
    }


    

}
