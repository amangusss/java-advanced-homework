import sys
from pathlib import Path

# grpc_tools generates `import ping_pb2` (absolute), so the output folder must be on sys.path
sys.path.insert(0, str(Path(__file__).parent / "generated"))

import grpc  # noqa: E402

import ping_pb2  # noqa: E402
import ping_pb2_grpc  # noqa: E402

DEFAULT_TARGET = "localhost:8080"


def main() -> None:
    target = sys.argv[1] if len(sys.argv) > 1 else DEFAULT_TARGET
    with grpc.insecure_channel(target) as channel:
        stub = ping_pb2_grpc.PingServiceStub(channel)
        response = stub.Ping(ping_pb2.PingRequest(message="Ping"), timeout=5)
    print(f"Python client received: {response.message} (timestamp={response.timestamp})")


if __name__ == "__main__":
    main()
