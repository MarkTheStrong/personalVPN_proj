------------------------
Made By Mark vandenBosch
------------------------

# My VPN Command List:

----------------------------------------------
## Microsoft Batch Files Option
- this is mainly for Windows Users


-> Launcher (*I recommend starting with this*)

    ```bash
    .\scripts\launcher.bat
    ```
-> Individual Batch files

    ```bash
    .\scripts\compile.bat               #Compiles the files
    .\scripts\start_Server.bat          #Starts the vpn server side 
    .\scripts\start_Client.bat          #Starts the vpn client side
    .\scripts\run_Test.bat              #Runs the integration test
    ```

**please Note that default port numbers are 8443 you might need to change if in use 

----------------------------------------------

## Manual commands
- If you want to run it manually or you run on a linux or mac based system

-> Compile the project

    ```bash
    javac -d out client/*.java server/*.java common/*.java tests/*.java
    ```

-> Starting the server (replace the 8443 with the desired port) 

    ```bash
    java -cp out server.tlsServer 8443
    ```
-> Starting the client (again relace the 8443 with the right port)

    ```bash
    java -cp out client.tlsClient localhost 8443
    ```
-> Running the integration tests: (note this auto starts the server)

    ```bash
    java -cp out tests.fullTunnelIntegrationTest
    ```

## Important Notes *** 

-  Ensure that certificate files are properlyu configured in the cert/directory
-  Run the compile first if you havent compiled the project
-  Server must be running before starting the client (except for integration tests)
-  Use different command windows for server and client 