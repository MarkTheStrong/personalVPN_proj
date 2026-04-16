------------------------
Made By Mark vandenBosch
Last Updated: March 2026
------------------------
# TLS VPN System

A beginner secure VPN tunneling system impemented in java using TLS 1.3 with mutual authentication, compression support, and real-time monitoring.

## Features

- **Mutual TLS Authentication**: Both client and server authentication each other using X.509 certification
- **Compression Support**: Optional GZIP compression for data transfer
-**Real-Time Monitoring**: GUI dashboard showing connection stats 
- **Connection Limiting**: Configurable per-IP connection limits for security 
- **Protocol framing**: Custom protocol framing for message exchange.
- **Logging**: A beginning logging system with listening support

## Architecture

The system consists of three main components:

### Client (`tlsClient`)
- Establishes TLS connection -> server
- Handles user input for destination and compression 
- Performs certificate validation
- Manages bidirectional data relay

### Server (`tlsServer`)
- Accepts TLS connecitons with mutual authentication
- Validates client certifications using SAN authenticiaton 
- Manages conneciton pooling and limits
- Provides monitoring GUI
- Routes traffic to target destinations

### Common Components
- `protocolFrame`: Handles messaging framing and parsing
- `relayTask`: Manages the data transfer between streams
- `tunnelLogger`: Centralized logging system
- `countingOutputStream`: Tracks data transfer statistics

## Requirements
- Minimum Java 11
- X.509 certificates for mutual authentication
- Configured keystores and trustores

## Certificate Setup

This system requries the following to be in the `cert/` directory:

### Server Certificates
- `server.p12`: server keystores containing private key and certificate
- `server-truststore.p12`: Trustore containing client CA certificates

### Client Certificates
- `client.p12`: Client keystore contained private key and certificate
- `client-truststore.p12`: Trustore containing server CA certificates

### Properties Files
- `cert/server.properties`: Server certificate configuration
- `cert/client.properties`: Client certificate configuration

## Instructions: Basic Start

### Users-> Windows: Using bash files

**Option 1: Interactive Launcher**
```bash
.\scripts\launcher.bat
```
this will provide a menu interface to compile, start server, start client, or run basic test.

**Option 2: Individual Batch files**
```bash
.\scripts\compile.bat           # Compile the project
.\scripts\start_server.bat      # Start vpn server 
.\scripts\start_client.bat      #Start vpn client
.\scripts\run_test.bat          #Run integration test
```
I've included this so that you can do specific actions without the launcher

### Manual Commands

#### Compiling 
```bash
javac -d out client/*.java server/*.java common/*.java tests/*.java
```
#### Starting server
```bash

# Terminal 1- Starting Serverside
java -cp out server.tlsServer 8443

# Terminal 2- Starting client
java -cp out client.tlsClient localhost 8443

# Test
java -cp out tests.fullTunnelIntegrationTest
```

## Project Structure:


⊢- scripts/
|   ⊢- launcher.bat
|   ⊢- compile.bat
|   ⊢- start_Server.bat
|   ⊢- start_Client.bat
|   ⊢- run_Test.bat
|   ⊢- README.md
|   L- commands.txt
⊢- cert/
|   ⊢- client.properties
|   L- server.properties
⊢- client/
|   L- tlsClient.java
⊢- common/
|   ⊢- countingOutputStream.java
|   ⊢- protocolFrame.java
|   ⊢- relayTask.java
|   L- tunnelLogger.java
⊢- server/
|   ⊢- clientHandler.java
|   ⊢- monitorWindow.java
|   L- tlsServer.java
⊢- tests/
|   L- fullTunnelIntegrationTest.java
L- out/

## Protocols
I made the system to have custom protocols with the following frame types:

 1: Authentication request
 2: Destination specification
 3: Authentication success
 4: Authentication failure
 5: Compression options
 6: Compression response
 7: Connection failure
 8: Connection success

## Security
The security of this VPN is beginner:
- **TLS 1.3**: Latest at the time
- **Mutual Authentication**: Needs both users to verify identity
- **Connection Limits**: prevents single IP address from abusing it
- **Secure Defaults**: TLS-only communication with no fallbacks

## Testing:
To test the VPN (`fullTunnelInterationTest`) was made. It starts a VPN server in the background and tests: TLS handshakes, authentication success, compression negotiation, and HTTP tunneling through the vpn

## Limitations:
Some of the limitations is that it uses single threaded clients, in memory connection tracking, and basic compression. To improve these I would eventually like to do multithreaded client support, Persistent stat storage, a more robust compression algorithm along with maybe web based monitoring and configuration file hot reloading. Of course I would also like to support Certificate rotation to make the program more secure. 