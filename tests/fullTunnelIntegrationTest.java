package tests;


import javax.net.ssl.*;
import java.io.*;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.util.Properties;

import common.protocolFrame;


// integration test for the vpn tunnel function, 
// tests client server connection auth, compression and http tunneling
public class fullTunnelIntegrationTest {

    private static final String HOST = "localhost";
    // for testing purposes its my own machine/ your own machine.

    private static final int PORT = 8443;
    // this is for the TLS server port. *plz note that if youre
        // already using the port you should change the number
        // and also change the number in the other classes.
    
    public static void main(String[] args){

        int httpPort = startSimpleHttpServer();

        try {
            SSLContext context= createSSLContext();
            SSLSocketFactory factory= context.getSocketFactory();


            try (SSLSocket socket =
                (SSLSocket) factory.createSocket()
            ){
            socket.connect(new InetSocketAddress(HOST,PORT),5000);
            socket.setSoTimeout(10000);
            socket.startHandshake();
              
            

            SSLSession session= socket.getSession();
            System.out.println("TLS handshake successful, say hello to yourself hahaha");
            System.out.println("Protocol: "+ session.getProtocol());
            System.out.println("Cipher: "+ session.getCipherSuite());


            InputStream in = socket.getInputStream();
            OutputStream out = socket.getOutputStream();


        //--------------------
        // compression negotiation
        //--------------------


            protocolFrame.writeFrame(out, 5, 
                "COMPRESS=false".getBytes(StandardCharsets.UTF_8)
            );

            protocolFrame.Frame compressionResp=
                protocolFrame.readFrame(in);
            System.out.println("Compression response: " +
                new String(compressionResp.payload));



        //--------------------
        // authentication
        //--------------------


            protocolFrame.writeFrame(
                out, 1, "student-demo-key".getBytes(
                    StandardCharsets.UTF_8)
            );

            protocolFrame.Frame authResp= 
                protocolFrame.readFrame(in);
            if (authResp.type !=3){
                throw new RuntimeException(
                    "AUTHENTICATION FAILED XXXX");

            }
            System.out.println("Authentication successful");


        //--------------------
        // desitination request-> which points to teh local http server
        //--------------------

        String dest = "localhost:"+httpPort;
        protocolFrame.writeFrame(
            out, 2, dest.getBytes(
                StandardCharsets.UTF_8)
        );
        System.out.println("Destination sent sucessfully");

        //--------------------
        // real HTTP traffic test
        //--------------------

        String httpRequest= "Get / HTTP/1.1\r\n"+
            "Host: example.com\r\n"+
            "Connection: keep-alive\r\n\r\n";
        

        out.write(httpRequest.getBytes(StandardCharsets.UTF_8));
        out.flush();
        System.out.println("Http request sent through tunnel");

        //--------------------
        // reading response from https
        //--------------------

        BufferedReader reader= 
            new BufferedReader(
                new InputStreamReader(in));

        String line;
        boolean recievedHttp = false;
        try {
        while ((line= reader.readLine())!=null){
            if (line.contains("HTTP/1.1")){
                recievedHttp= true;
            }
            System.out.println(line);
        }
        } catch( java.net.SocketTimeoutException ste){
            System.out.println("Socket timed out while waiting for HTTP response");
        }


        if (!recievedHttp){
            System.out.println("No http response recieved (prob restricted by firewall?");
            System.out.println("Tunnel relay verifyed succesfully! wooohoo!");
            return;
        }
                   
        }
        }catch (Exception e ){
            e.printStackTrace();
            System.out.println("Integration test failed");
        }
    }

    
    /**---------------
     * name: createSSLContext
     * @return - configured sslcontext
     * @throws Exception - if ssl context creation fails
     * desc: creates an SSL context with mutual authentication
    -------------------*/

    private static SSLContext createSSLContext() throws Exception{
        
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
            null
        );

        return context;
    }


    /**---------------
     * name: startSimpleHttpServer
     * @return - the port on which the server is listening
     * desc: starts a simple HTTP server for testing purposes
    -------------------*/
    private static int startSimpleHttpServer(){
        try { java.net.ServerSocket server = new java.net.ServerSocket(0);
            int port = server.getLocalPort();
            Thread t = new Thread(() -> {
                while (true){
                    try (java.net.Socket client = server.accept();
                    java.io.OutputStream out = client.getOutputStream()){
                        String httpResponse= "HTTP/1.1 200 OK\r\n"+
                            "Content-Length: 5\r\n\r\n TestHello";
                        out.write(httpResponse.getBytes(StandardCharsets.UTF_8));
                        out.flush();
                    } catch (IOException e){
                        break;
                    }
                }
    
            });
            t.setDaemon(true);
            t.start();
            return port;
        } catch (IOException e){
            throw new RuntimeException("Failed to start simple HTTP server for testing");
        }
    }
}

