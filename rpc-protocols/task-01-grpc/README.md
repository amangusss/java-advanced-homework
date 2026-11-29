# Task 1 - gRPC

A Ping/Pong gRPC server on port **8080** and two clients (Java and Python) generated from **one shared proto file**:
[`proto-api/src/main/proto/ping.proto`](proto-api/src/main/proto/ping.proto).

```
Request   {"message": "Ping"}
Response  {"message": "Pong", "timestamp": <epoch millis>}
```

| Module | What it is |
|---|---|
| `proto-api` | `ping.proto` and the generated Java messages / stubs (`protobuf-maven-plugin`, `protoc` 3.25.9, gRPC 1.85.0) |
| `server` | `PingServer` (port 8080, optional first argument overrides it) + `PingServiceImpl`, covered by an in-process test |
| `java-client` | `PingClient`: blocking stub, sends `Ping`, prints the response |
| `python-client` | `client.py`: stubs are generated from the same `ping.proto` with `grpcio-tools` |

## Build

```
mvn verify
```

> On a machine whose user-profile path contains a parenthesis, surefire cannot start its forked JVM; run the tests
> in-process: `mvn verify -DforkCount=0`.

## Run

```
# 1. install the modules so the clients can resolve proto-api
mvn install -DskipTests

# 2. start the server (terminal 1)
mvn exec:java -pl server

# 3. Java client (terminal 2)
mvn exec:java -pl java-client

# 4. Python client (terminal 2)
cd python-client
python -m venv .venv
.venv/Scripts/pip install -r requirements.txt          # Linux/macOS: .venv/bin/pip
mkdir generated
.venv/Scripts/python -m grpc_tools.protoc -I../proto-api/src/main/proto --python_out=generated --grpc_python_out=generated ping.proto
.venv/Scripts/python client.py                         # Linux/macOS: .venv/bin/python
```

Both clients accept an optional `host:port` argument (default `localhost:8080`).

## Result

```
server:         gRPC server started, listening on port 8080
                Received: Ping
                Received: Ping
java-client:    Java client received: Pong (timestamp=1795966368348)
python-client:  Python client received: Pong (timestamp=1795966360514)
```
