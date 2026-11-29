package com.epam.homework.grpc.server;

import com.epam.homework.grpc.api.PingRequest;
import com.epam.homework.grpc.api.PingResponse;
import com.epam.homework.grpc.api.PingServiceGrpc;
import io.grpc.stub.StreamObserver;

public class PingServiceImpl extends PingServiceGrpc.PingServiceImplBase {

    static final String REPLY = "Pong";

    @Override
    public void ping(PingRequest request, StreamObserver<PingResponse> responseObserver) {
        System.out.println("Received: " + request.getMessage());
        PingResponse response = PingResponse.newBuilder()
                .setMessage(REPLY)
                .setTimestamp(System.currentTimeMillis())
                .build();
        responseObserver.onNext(response);
        responseObserver.onCompleted();
    }
}
