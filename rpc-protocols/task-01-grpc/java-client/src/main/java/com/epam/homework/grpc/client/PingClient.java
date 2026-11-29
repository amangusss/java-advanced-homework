package com.epam.homework.grpc.client;

import com.epam.homework.grpc.api.PingRequest;
import com.epam.homework.grpc.api.PingResponse;
import com.epam.homework.grpc.api.PingServiceGrpc;
import io.grpc.Grpc;
import io.grpc.InsecureChannelCredentials;
import io.grpc.ManagedChannel;
import io.grpc.StatusRuntimeException;

import java.util.concurrent.TimeUnit;

public class PingClient {

    private static final String DEFAULT_TARGET = "localhost:8080";
    private static final long DEADLINE_SECONDS = 5;

    public static void main(String[] args) throws InterruptedException {
        String target = args.length > 0 ? args[0] : DEFAULT_TARGET;

        ManagedChannel channel = Grpc.newChannelBuilder(target, InsecureChannelCredentials.create()).build();
        int exitCode = 0;
        try {
            PingServiceGrpc.PingServiceBlockingStub stub = PingServiceGrpc.newBlockingStub(channel)
                    .withDeadlineAfter(DEADLINE_SECONDS, TimeUnit.SECONDS);
            PingResponse response = stub.ping(PingRequest.newBuilder().setMessage("Ping").build());
            System.out.println("Java client received: " + response.getMessage()
                    + " (timestamp=" + response.getTimestamp() + ")");
        } catch (StatusRuntimeException e) {
            System.err.println("Ping to " + target + " failed: " + e.getStatus());
            exitCode = 1;
        } finally {
            channel.shutdown();
            if (!channel.awaitTermination(5, TimeUnit.SECONDS)) {
                channel.shutdownNow();
            }
        }
        if (exitCode != 0) {
            System.exit(exitCode);
        }
    }
}
