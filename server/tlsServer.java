package server;

import javax.net.ssl.*;

import java.io.FileInputStream;
import java.security.KeyStore;
import java.security.cert.X509Certificate;
import java.util.Collection;
import java.util.List;
import java.util.Properties;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import common.tunnelLogger;



// implements tls vpn server with mutual auth and establishes tunneling
// uses compression and connection monitoring
public class tlsServer {
    
    //port number
    private final int port;
    //thread pools
    private ExecutorService pool;
 


    public tlsServer (int port){
        this.port = port;
    }


    // starts the server, sets up ssl context, and listens for clients
    public void start(){
        try{

            // ------------------
            //load configs and thread pool
            // ------------------


            Properties config = new Properties();
            config.load(new FileInputStream(
                "cert/server.properties"));

            int maxThreads = Integer.parseInt(
                config.getProperty("server.maxThreads","50"));
            
            pool= Executors.newFixedThreadPool(maxThreads);

            // ------------------
            // shutdown task
            // ------------------

            Runtime.getRuntime().addShutdownHook(new Thread(()->{
                tunnelLogger.info("Server shutting down...");
                pool.shutdown();
            })
            );



            // ------------------
            //  making a ssl context
            // ------------------
            
            SSLContext context= createSSLContext();

            // ------------------
            //  creating the TLS server socket
            // ------------------

            SSLServerSocketFactory factory = 
                context.getServerSocketFactory();
    

            // ------------------
            //  for gui
            // ------------------

            monitorWindow monitor =
                new monitorWindow(true);


            // ------------------
            //  creating sockets
            // ------------------
        
                
            try (SSLServerSocket serverSocket= 
                    (SSLServerSocket) factory.createServerSocket(port)){
                serverSocket.setEnabledProtocols(new String[]{"TLSv1.3"}
            );

            // need client certificate for mutual authentication
            serverSocket.setNeedClientAuth(true);
                tunnelLogger.info(
                "mTLS Server listening on port: " +port
            );

            // accepting the client when true asn working
            while (true) {
                SSLSocket socket = (SSLSocket) serverSocket.accept();

                try {

                    socket.startHandshake();

                    validateClientCertificate(socket);


                    tunnelLogger.info(
                        "Accepting Client: "
                        + socket.getRemoteSocketAddress());


                    monitor.connectionOpened();
                    
                    pool.submit(new clientHandler(socket,monitor));
            
                }catch (Exception e){
                    tunnelLogger.error("TLS validation failed: "
                        + e.getMessage());
                    socket.close();
                
                    }
                }
            }
             
        }catch (Exception e){
            tunnelLogger.error("TLS validation failed: "+ e.getMessage());
        }


    }
    


    /**----------------
     * name: createSSLContext
     * @return - configured sslcontext
     * @throws Exception - if ssl context creation fails
     * desc: creates an SSL context with mutual authentication
     *       using the keystore and truststore
    -------------------*/

    private SSLContext createSSLContext() throws Exception{

        // load certificate configuration from properties file
        Properties config = new Properties();
        try (FileInputStream fis = new FileInputStream("cert/server.properties")) {
            config.load(fis);
        }

        String ksPath = config.getProperty("server.keystore", "cert/server.p12");
        String ksPassword = config.getProperty("server.keystore.password", "password");
        String tsPath = config.getProperty("server.truststore", "cert/server-truststore.p12");
        String tsPassword = config.getProperty("server.truststore.password", "password");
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


    /**---------------
     * name: validateClientCertificate
     * @param socket - the ssl socket to validate
     * @throws Exception - if validation fails
     * desc: validates the client's certificate using SAN for mutual authentication
    -------------------*/
    private void validateClientCertificate(SSLSocket socket) throws Exception{

        SSLSession session = socket.getSession();

        X509Certificate clientCertificate =
            (X509Certificate) session.getPeerCertificates()[0];
        
        
        // checks expration explicitly
        clientCertificate.checkValidity();

        // validating SAN
        Collection<List<?>> sanList=
            clientCertificate.getSubjectAlternativeNames();
        
        boolean authorized= false;
        // starting off false

        if (sanList != null){
            for(List<?> entry:sanList){

            int type = (Integer) entry.get(0);
            Object value = entry.get(1);

            if (type==2 && "approved-client.internal".equals(value)){
                authorized = true;
                break;
            }

        }
        } if (!authorized){
            throw new SSLException("Required SAN not found in client certificate");
        } 
        tunnelLogger.info("Client SAN validated: approved-client.internal");


    }
    
    /**---------------
     * name: main
     * @param args - command line argurments: <port>
     * desc: entry point for the server, starts the server on the specified port
    ------------------*/
        public static void main(String[] args) {
        
        if (args.length > 1) {
            System.out.println("Usage: java tlsServer. tlsServer <port>");
            System.exit(1);
            
        } int port = Integer.parseInt(args[0]);
        new tlsServer(port).start();
    }
}
